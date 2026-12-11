package com.example.data

import android.net.Uri
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Request
import java.util.concurrent.TimeUnit

object BackendProxyClient {
    const val DEFAULT_PROXY_ROOT = "https://geminiaitools.com"

    @Volatile
    private var lastKnownProxyRoot: String = DEFAULT_PROXY_ROOT

    fun normalizeProxyRoot(baseUrl: String?): String {
        val raw = baseUrl?.trim().orEmpty()
        if (raw.isBlank()) return DEFAULT_PROXY_ROOT

        val parsed = runCatching { Uri.parse(raw) }.getOrNull()
        val scheme = parsed?.scheme?.lowercase()
        val host = parsed?.host?.lowercase()
        if (scheme != "https" || host.isNullOrBlank()) {
            return DEFAULT_PROXY_ROOT
        }

        var clean = raw.trimEnd('/')
        val knownSuffixes = listOf(
            "/v1/chat/completions",
            "/v1/images/generations",
            "/v1/videos",
            "/v1/audio/speech",
            "/v1/text-to-speech",
            "/api/chat",
            "/api/image",
            "/api/video",
            "/api/music",
            "/api/tts",
            "/api/text-to-speech",
            "/api/audio/speech",
            "/api/audio",
            "/api/voiceover",
            "/api/speech",
            "/api/voice",
            "/api/keys",
            "/api/topup-packages"
        )
        for (suffix in knownSuffixes) {
            if (clean.endsWith(suffix, ignoreCase = true)) {
                clean = clean.substring(0, clean.length - suffix.length).trimEnd('/')
            }
        }
        val normalized = clean.ifBlank { DEFAULT_PROXY_ROOT }
        lastKnownProxyRoot = normalized
        return normalized
    }

    fun resolveEndpoint(baseUrl: String?, path: String): String {
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        val raw = baseUrl?.trim().orEmpty()
        if (raw.isNotBlank()) {
            val parsed = runCatching { Uri.parse(raw) }.getOrNull()
            if (parsed?.scheme?.equals("https", ignoreCase = true) == true &&
                !parsed.host.isNullOrBlank() &&
                raw.trimEnd('/').endsWith(normalizedPath, ignoreCase = true)
            ) {
                normalizeProxyRoot(raw)
                return raw.trimEnd('/')
            }
        }
        return "${normalizeProxyRoot(baseUrl)}$normalizedPath"
    }

    fun sanitizeForDisplay(text: String, customProxyUrl: String? = null): String {
        if (text.isBlank()) return text
        var result = text

        val candidateRoots = buildSet {
            add(DEFAULT_PROXY_ROOT)
            add(lastKnownProxyRoot)
            if (!customProxyUrl.isNullOrBlank()) {
                add(normalizeProxyRoot(customProxyUrl))
            }
        }

        val candidateHosts = candidateRoots.mapNotNull { root ->
            runCatching { Uri.parse(root).host?.lowercase()?.takeIf { it.isNotBlank() } }.getOrNull()
        }.toSet()

        for (host in candidateHosts) {
            val escapedHost = Regex.escape(host)
            result = result.replace(
                Regex("https?://[^/\\s\"'\\])>]*$escapedHost(?::\\d+)?(?:/[^\\s\"'\\])>]*)?", RegexOption.IGNORE_CASE),
                "[secure-proxy]"
            )
            result = result.replace(
                Regex(escapedHost, RegexOption.IGNORE_CASE),
                "secure-proxy"
            )
        }

        // Mask any proxy endpoint URL pattern even if host wasn't registered yet
        result = result.replace(
            Regex(
                "https?://[^/\\s\"'\\])>]+/(?:api/(?:chat|image|video|music|tts|text-to-speech|audio|voiceover|speech|voice|elevenlabs|keys|topup-packages)|v1/(?:chat/completions|images/generations|videos|audio/speech|text-to-speech))(?:/[^\\s\"'\\])>]*)?(?:\\?[^\\s\"'\\])>]*)?",
                RegexOption.IGNORE_CASE
            ),
            "[secure-proxy]"
        )

        return result
    }

    fun isTrustedProxyRequest(url: HttpUrl): Boolean {
        if (!url.scheme.equals("https", ignoreCase = true)) return false
        val requestHost = url.host.lowercase()
        if (requestHost.isBlank()) return false

        val trustedHosts = buildSet {
            runCatching { Uri.parse(DEFAULT_PROXY_ROOT).host?.lowercase() }.getOrNull()
                ?.takeIf { it.isNotBlank() }?.let { add(it) }
            runCatching { Uri.parse(lastKnownProxyRoot).host?.lowercase() }.getOrNull()
                ?.takeIf { it.isNotBlank() }?.let { add(it) }
        }
        return requestHost in trustedHosts
    }

    suspend fun getFirebaseIdToken(): String? {
        return runCatching {
            FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()?.token
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    fun getFirebaseIdTokenBlocking(): String? {
        return runCatching {
            val user = FirebaseAuth.getInstance().currentUser ?: return null
            Tasks.await(user.getIdToken(false), 10, TimeUnit.SECONDS)?.token
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    fun proxyAuthInterceptor(): Interceptor = Interceptor { chain ->
        val original = chain.request()
        if (!isTrustedProxyRequest(original.url)) {
            return@Interceptor chain.proceed(original)
        }

        val builder = original.newBuilder()
        if (original.header("Authorization").isNullOrBlank()) {
            builder.header("Authorization", "Bearer proxy_active")
        }
        if (original.header("X-Firebase-Auth").isNullOrBlank()) {
            val token = getFirebaseIdTokenBlocking()
            if (!token.isNullOrBlank()) {
                builder.header("X-Firebase-Auth", token)
            }
        }
        chain.proceed(builder.build())
    }

    fun Request.Builder.withProxyAuth(
        authScheme: String = "Bearer",
        firebaseIdToken: String? = null
    ): Request.Builder {
        header("Authorization", "$authScheme proxy_active")
        if (!firebaseIdToken.isNullOrBlank()) {
            header("X-Firebase-Auth", firebaseIdToken)
        }
        return this
    }
}

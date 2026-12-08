package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.Inet4Address
import java.net.InetAddress
import java.nio.charset.Charset
import java.util.concurrent.TimeUnit

data class WebPageReadResult(
    val url: String,
    val finalUrl: String = url,
    val title: String = "",
    val metaDescription: String = "",
    val textContent: String = "",
    val isSuccess: Boolean = false,
    val errorMessage: String = ""
)

object WebPageReaderService {

    private const val MAX_URLS_PER_MESSAGE = 2
    private const val MAX_REDIRECTS = 3
    private const val MAX_RAW_BYTES = 1_500_000
    private const val SINGLE_PAGE_CHAR_LIMIT = 12_000
    private const val MULTI_PAGE_CHAR_LIMIT = 7_500

    private val urlPattern = Regex(
        """\b((?:https?://|www\.)[^\s<>"{}|\\^`\[\]]+)""",
        RegexOption.IGNORE_CASE
    )

    private val baseClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    fun extractUrls(text: String, maxUrls: Int = MAX_URLS_PER_MESSAGE): List<String> {
        if (text.isBlank()) return emptyList()
        val found = linkedSetOf<String>()
        urlPattern.findAll(text).forEach { match ->
            var candidate = match.groupValues[1].trim()
            while (candidate.isNotEmpty() && candidate.last() in charArrayOf('.', ',', ';', ':', '!', '?', ')', ']', '}', '"', '\'')) {
                candidate = candidate.dropLast(1)
            }
            if (candidate.startsWith("www.", ignoreCase = true)) {
                candidate = "https://$candidate"
            }
            val parsed = candidate.toHttpUrlOrNull()
            if (parsed != null && (parsed.scheme == "http" || parsed.scheme == "https")) {
                found.add(parsed.toString())
                if (found.size >= maxUrls) return found.toList()
            }
        }
        return found.toList()
    }

    suspend fun fetchWebPages(urls: List<String>): List<WebPageReadResult> = withContext(Dispatchers.IO) {
        if (urls.isEmpty()) return@withContext emptyList()
        val charLimit = if (urls.size > 1) MULTI_PAGE_CHAR_LIMIT else SINGLE_PAGE_CHAR_LIMIT
        coroutineScope {
            urls.take(MAX_URLS_PER_MESSAGE).map { url ->
                async { fetchSinglePage(url, charLimit) }
            }.awaitAll()
        }
    }

    private fun fetchSinglePage(rawUrl: String, charLimit: Int): WebPageReadResult {
        var currentUrl = rawUrl.toHttpUrlOrNull()
            ?: return WebPageReadResult(url = rawUrl, errorMessage = "Invalid website URL format.")

        for (hop in 0..MAX_REDIRECTS) {
            val resolvedAddresses = validateAndResolvePublicHost(currentUrl)
                ?: return WebPageReadResult(
                    url = rawUrl,
                    finalUrl = currentUrl.toString(),
                    errorMessage = "Blocked or unreachable private/invalid host (${currentUrl.host})."
                )

            val pinnedDns = object : Dns {
                override fun lookup(hostname: String): List<InetAddress> {
                    return if (hostname.equals(currentUrl.host, ignoreCase = true)) {
                        resolvedAddresses
                    } else {
                        Dns.SYSTEM.lookup(hostname)
                    }
                }
            }

            val hopClient = baseClient.newBuilder()
                .dns(pinnedDns)
                .build()

            val request = Request.Builder()
                .url(currentUrl)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept", "text/html,application/xhtml+xml,text/plain,application/json;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9,id;q=0.8")
                .get()
                .build()

            try {
                hopClient.newCall(request).execute().use { response ->
                    if (response.code in 300..399) {
                        val location = response.header("Location")?.trim().orEmpty()
                        if (location.isBlank() || hop == MAX_REDIRECTS) {
                            return WebPageReadResult(
                                url = rawUrl,
                                finalUrl = currentUrl.toString(),
                                errorMessage = "Too many redirects or missing redirect target."
                            )
                        }
                        val nextUrl = currentUrl.resolve(location)
                            ?: return WebPageReadResult(
                                url = rawUrl,
                                finalUrl = currentUrl.toString(),
                                errorMessage = "Invalid redirect URL."
                            )
                        currentUrl = nextUrl
                        return@use
                    }

                    if (!response.isSuccessful) {
                        return WebPageReadResult(
                            url = rawUrl,
                            finalUrl = currentUrl.toString(),
                            errorMessage = "HTTP ${response.code} (${response.message.ifBlank { "Request blocked or unavailable" }})."
                        )
                    }

                    val body = response.body ?: return WebPageReadResult(
                        url = rawUrl,
                        finalUrl = currentUrl.toString(),
                        errorMessage = "Empty response from website."
                    )

                    val mediaType = body.contentType()
                    val mimeType = mediaType?.let { "${it.type}/${it.subtype}".lowercase() }.orEmpty()
                    val isSupportedText = mimeType.isBlank() ||
                        mimeType.startsWith("text/") ||
                        mimeType.contains("html") ||
                        mimeType.contains("xml") ||
                        mimeType.contains("json")

                    if (!isSupportedText) {
                        return WebPageReadResult(
                            url = rawUrl,
                            finalUrl = currentUrl.toString(),
                            errorMessage = "Unsupported non-text content type ($mimeType)."
                        )
                    }

                    val rawBytes = readCappedBytes(body.byteStream(), MAX_RAW_BYTES)
                    val charset: Charset = mediaType?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
                    val rawText = String(rawBytes, charset)

                    if (mimeType == "text/plain" || mimeType.contains("json")) {
                        val cleanedPlain = rawText.trim().take(charLimit)
                        if (cleanedPlain.isBlank()) {
                            return WebPageReadResult(
                                url = rawUrl,
                                finalUrl = currentUrl.toString(),
                                errorMessage = "Website returned empty text content."
                            )
                        }
                        return WebPageReadResult(
                            url = rawUrl,
                            finalUrl = currentUrl.toString(),
                            title = currentUrl.host,
                            textContent = cleanedPlain,
                            isSuccess = true
                        )
                    }

                    val title = extractHtmlTitle(rawText)
                    val metaDescription = extractMetaDescription(rawText)
                    val readableText = extractReadableTextFromHtml(rawText).take(charLimit)

                    if (readableText.isBlank() && metaDescription.isBlank() && title.isBlank()) {
                        return WebPageReadResult(
                            url = rawUrl,
                            finalUrl = currentUrl.toString(),
                            errorMessage = "No readable text found (the site may require client-side JavaScript rendering)."
                        )
                    }

                    return WebPageReadResult(
                        url = rawUrl,
                        finalUrl = currentUrl.toString(),
                        title = title,
                        metaDescription = metaDescription,
                        textContent = readableText,
                        isSuccess = true
                    )
                }
            } catch (e: Exception) {
                return WebPageReadResult(
                    url = rawUrl,
                    finalUrl = currentUrl.toString(),
                    errorMessage = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Failed to connect to website."
                )
            }
        }

        return WebPageReadResult(url = rawUrl, errorMessage = "Too many redirects.")
    }

    private fun validateAndResolvePublicHost(url: HttpUrl): List<InetAddress>? {
        if (url.scheme != "http" && url.scheme != "https") return null
        if (url.username.isNotEmpty() || url.password.isNotEmpty()) return null
        val host = url.host.trim().lowercase()
        if (host.isBlank() ||
            host == "localhost" ||
            host.endsWith(".localhost") ||
            host.endsWith(".local") ||
            host.endsWith(".internal")
        ) {
            return null
        }

        val addresses = runCatching { InetAddress.getAllByName(host).toList() }.getOrNull()
        if (addresses.isNullOrEmpty()) return null
        if (addresses.any { !isPublicAddress(it) }) return null
        return addresses
    }

    private fun isPublicAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) {
            return false
        }

        val bytes = address.address
        if (address is Inet4Address && bytes.size == 4) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            // 0.0.0.0/8, 100.64.0.0/10 (CGNAT), 192.0.0.0/24, 192.0.2.0/24, 198.18.0.0/15, 224.0.0.0/4+
            if (b0 == 0 || b0 >= 224) return false
            if (b0 == 100 && b1 in 64..127) return false
            if (b0 == 198 && (b1 == 18 || b1 == 19)) return false
        } else if (bytes.size == 16) {
            // IPv6 Unique Local Address (fc00::/7)
            val firstByte = bytes[0].toInt() and 0xFE
            if (firstByte == 0xFC) return false
        }
        return true
    }

    private fun readCappedBytes(stream: java.io.InputStream, maxBytes: Int): ByteArray {
        val buffer = ByteArray(8192)
        val out = java.io.ByteArrayOutputStream()
        var total = 0
        while (total < maxBytes) {
            val read = stream.read(buffer, 0, minOf(buffer.size, maxBytes - total))
            if (read <= 0) break
            out.write(buffer, 0, read)
            total += read
        }
        return out.toByteArray()
    }

    private fun extractHtmlTitle(html: String): String {
        val match = Regex("<title[^>]*>([\\s\\S]*?)</title>", RegexOption.IGNORE_CASE).find(html)
        return decodeHtmlEntities(match?.groupValues?.getOrNull(1).orEmpty())
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun extractMetaDescription(html: String): String {
        val patterns = listOf(
            Regex("""<meta[^>]+(?:name|property)\s*=\s*["'](?:description|og:description|twitter:description)["'][^>]*content\s*=\s*["']([^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+content\s*=\s*["']([^"']+)["'][^>]*(?:name|property)\s*=\s*["'](?:description|og:description|twitter:description)["'][^>]*>""", RegexOption.IGNORE_CASE)
        )
        for (pattern in patterns) {
            val match = pattern.find(html)
            val raw = match?.groupValues?.getOrNull(1).orEmpty()
            if (raw.isNotBlank()) {
                return decodeHtmlEntities(raw).replace(Regex("\\s+"), " ").trim()
            }
        }
        return ""
    }

    private fun extractReadableTextFromHtml(html: String): String {
        var cleaned = html
            .replace(Regex("<!--[\\s\\S]*?-->"), " ")
            .replace(Regex("<script\\b[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<style\\b[^>]*>[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<noscript\\b[^>]*>[\\s\\S]*?</noscript>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<svg\\b[^>]*>[\\s\\S]*?</svg>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<template\\b[^>]*>[\\s\\S]*?</template>", RegexOption.IGNORE_CASE), " ")

        // Preserve paragraph/heading/list boundaries before stripping tags
        cleaned = cleaned
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</(?:p|div|h[1-6]|li|tr|blockquote|section|article|header|footer|pre)>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<li\\b[^>]*>", RegexOption.IGNORE_CASE), "\n• ")
            .replace(Regex("<[^>]+>"), " ")

        cleaned = decodeHtmlEntities(cleaned)

        return cleaned
            .lines()
            .map { line -> line.replace(Regex("[ \\t\\x0B\\f\\r]+"), " ").trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private fun decodeHtmlEntities(input: String): String {
        if (input.isBlank() || !input.contains('&')) return input
        var text = input
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace("&hellip;", "...")
            .replace("&rsquo;", "'")
            .replace("&lsquo;", "'")
            .replace("&rdquo;", "\"")
            .replace("&ldquo;", "\"")

        text = Regex("&#(\\d+);").replace(text) { m ->
            val code = m.groupValues[1].toIntOrNull()
            if (code != null && code in 32..0x10FFFF) String(Character.toChars(code)) else m.value
        }
        text = Regex("&#x([0-9a-fA-F]+);").replace(text) { m ->
            val code = m.groupValues[1].toIntOrNull(16)
            if (code != null && code in 32..0x10FFFF) String(Character.toChars(code)) else m.value
        }
        return text
    }
}

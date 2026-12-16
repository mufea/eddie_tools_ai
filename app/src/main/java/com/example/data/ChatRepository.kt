package com.example.data

import com.example.data.BackendProxyClient.withProxyAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

enum class Role {
    USER, MODEL
}

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val role: Role,
    val text: String,
    val isBookmarked: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
    val localImagePaths: List<String> = emptyList()
)

data class FluxSchnellInput(
    val numInferenceSteps: Int = 4,
    val imageSize: String = "landscape_4_3",
    val customWidth: Int = 1280,
    val customHeight: Int = 720,
    val seed: Int? = null,
    val guidanceScale: Double = 3.5,
    val syncMode: Boolean = false,
    val numImages: Int = 1,
    val enableSafetyChecker: Boolean = true,
    val outputFormat: String = "jpeg",
    val acceleration: String = "none"
)

data class FluxProV11Input(
    val imageSize: String = "landscape_4_3",
    val customWidth: Int = 1280,
    val customHeight: Int = 720,
    val seed: Int? = null,
    val syncMode: Boolean = false,
    val numImages: Int = 1,
    val outputFormat: String = "jpeg",
    val safetyTolerance: String = "2",
    val enhancePrompt: Boolean = false
)

data class Flux2FlexInput(
    val imageSize: String = "landscape_4_3",
    val customWidth: Int = 1280,
    val customHeight: Int = 720,
    val seed: Int? = null,
    val safetyTolerance: String = "2",
    val enableSafetyChecker: Boolean = true,
    val outputFormat: String = "jpeg",
    val syncMode: Boolean = false,
    val guidanceScale: Double = 3.5,
    val numInferenceSteps: Int = 28
)

data class NanoBananaContextPart(
    val id: String = java.util.UUID.randomUUID().toString(),
    val type: String,
    val text: String = "",
    val mimeType: String = "",
    val dataUri: String = "",
    val fileName: String = "",
    val thoughtSignature: String = ""
)

data class NanoBananaProInput(
    val numImages: Int = 1,
    val seed: Int? = null,
    val aspectRatio: String = "1:1",
    val outputFormat: String = "png",
    val safetyTolerance: String = "4",
    val syncMode: Boolean = false,
    val systemPrompt: String = "",
    val resolution: String = "1K",
    val limitGenerations: Boolean = true,
    val enableWebSearch: Boolean = false,
    val thinkingLevel: String? = null,
    val includeThoughts: Boolean? = null,
    val temperature: Float? = null,
    val topP: Float? = null,
    val maxOutputTokens: Int? = null,
    val returnHistory: Boolean = false,
    val useHistory: Boolean = true,
    val historyJson: String = "",
    val contextParts: List<NanoBananaContextPart> = emptyList()
)

data class NanoBanana21Input(
    val numImages: Int = 1,
    val seed: Int? = null,
    val aspectRatio: String = "auto",
    val outputFormat: String = "png",
    val safetyTolerance: String = "4",
    val syncMode: Boolean = false,
    val systemPrompt: String = "",
    val resolution: String = "1K",
    val limitGenerations: Boolean = true,
    val enableWebSearch: Boolean = false,
    val thinkingLevel: String = "medium"
)

data class IdeogramV2Input(
    val aspectRatio: String = "1:1",
    val enablePromptExpansion: Boolean = true,
    val seed: Int? = null,
    val style: String = "auto",
    val syncMode: Boolean = false,
    val enableSafetyChecker: Boolean = true,
    val negativePrompt: String = ""
)

data class OpenAiImageInput(
    val size: String = "auto",
    val customWidth: Int = 1536,
    val customHeight: Int = 1024,
    val quality: String = "auto",
    val background: String = "auto",
    val outputFormat: String = "png",
    val outputCompression: Int = 100,
    val moderation: String = "auto",
    val complexity: String = "high",
    val n: Int = 1
)

data class FalImageGenerationResult(
    val imageUrls: List<String>,
    val description: String = "",
    val historyJson: String = ""
)

class ChatRepository {
    private val defaultSystemInstruction = "You are Prof Eddie, a helpful and expert AI Assistant. Please use English by default or the user's requested language, with Markdown formatting for easy reading."
    
    // Lazy HTTP client to preserve resources
    private val client by lazy {
        OkHttpClient.Builder()
            .addInterceptor(BackendProxyClient.proxyAuthInterceptor())
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    suspend fun testProxyConnectivity(baseUrl: String = BackendProxyClient.DEFAULT_PROXY_ROOT): Pair<Boolean, String> {
        return withContext(Dispatchers.IO) {
            try {
                val rootUrl = BackendProxyClient.normalizeProxyRoot(baseUrl)
                val firebaseToken = BackendProxyClient.getFirebaseIdToken()

                // 1. First test root health check
                try {
                    val rootRequest = Request.Builder()
                        .url(rootUrl)
                        .withProxyAuth("Bearer", firebaseToken)
                        .get()
                        .build()
                    client.newCall(rootRequest).execute().use { rootResp ->
                        if (rootResp.isSuccessful) {
                            val body = rootResp.body?.string() ?: ""
                            return@withContext Pair(true, "Proxy server is ONLINE! (HTTP ${rootResp.code}) $body")
                        }
                    }
                } catch (_: Exception) {}

                // 2. Test chat endpoint
                val targetUrl = BackendProxyClient.resolveEndpoint(baseUrl, "/api/chat")

                val jsonBody = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", "ping")))
                    }))
                    put("messages", JSONArray().put(JSONObject().apply {
                        put("role", "user")
                        put("content", "ping")
                    }))
                    put("prompt", "ping")
                }
                val request = Request.Builder()
                    .url(targetUrl)
                    .header("Content-Type", "application/json")
                    .withProxyAuth("Bearer", firebaseToken)
                    .post(jsonBody.toString().toRequestBody("application/json".toMediaTypeOrNull()))
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string() ?: ""
                    if (response.isSuccessful && !body.contains("API key not valid", ignoreCase = true)) {
                        Pair(true, "Proxy server is ONLINE and functional! (HTTP ${response.code})")
                    } else if (body.contains("API key not valid", ignoreCase = true) || body.contains("API_KEY_INVALID", ignoreCase = true)) {
                        Pair(true, "Proxy Reachable (HTTP ${response.code}), but upstream API key on proxy server needs attention.")
                    } else {
                        Pair(true, "Proxy Reachable (HTTP ${response.code}): ${body.take(100)}")
                    }
                }
            } catch (e: Exception) {
                Pair(false, "Failed to connect to proxy: ${BackendProxyClient.sanitizeForDisplay(e.localizedMessage.orEmpty(), baseUrl)}")
            }
        }
    }

    private fun extractFirstNonBlankField(
        json: JSONObject,
        fields: List<String>,
        ignoreValues: Set<String> = setOf("null", "proxy_active")
    ): String {
        fun findIn(obj: JSONObject): String? {
            for (field in fields) {
                if (!obj.has(field) || obj.isNull(field)) continue
                val raw = obj.opt(field)?.toString()?.trim().orEmpty()
                if (raw.isNotBlank() && ignoreValues.none { raw.equals(it, ignoreCase = true) }) {
                    return raw
                }
            }
            return null
        }

        findIn(json)?.let { return it }
        for (nestedName in listOf("data", "config", "model", "result", "keys")) {
            val nested = json.optJSONObject(nestedName) ?: continue
            findIn(nested)?.let { return it }
        }
        return ""
    }

    private fun parseCostPer250Words(raw: String): Double? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        if (trimmed.equals("free", ignoreCase = true) || trimmed.equals("gratis", ignoreCase = true)) {
            return 0.0
        }
        val normalized = trimmed.replace(",", ".")
        val match = Regex("""\d+(?:\.\d+)?""").find(normalized) ?: return null
        return match.value.toDoubleOrNull()?.takeIf { it >= 0.0 }
    }

    private fun fetchProxyKeyMetadataValue(
        rootUrl: String,
        firebaseToken: String?,
        keyParam: String,
        candidateFields: List<String>
    ): String {
        return try {
            val encodedKey = java.net.URLEncoder.encode(keyParam, "UTF-8")
            val targetUrl = "$rootUrl/api/keys?model=$encodedKey"
            val request = Request.Builder()
                .url(targetUrl)
                .header("User-Agent", "ChatAssistant-App/1.0")
                .withProxyAuth("Bearer", firebaseToken)
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return ""
                val bodyStr = response.body?.string().orEmpty().trim()
                if (!bodyStr.startsWith("{")) return ""
                val json = JSONObject(bodyStr)
                extractFirstNonBlankField(json, candidateFields)
            }
        } catch (_: Exception) {
            ""
        }
    }

    suspend fun fetchDynamicModelConfigsFromProxy(
        baseUrl: String = BackendProxyClient.DEFAULT_PROXY_ROOT,
        params: List<String>
    ): Result<Map<String, Map<String, String>>> {
        return withContext(Dispatchers.IO) {
            try {
                val rootUrl = BackendProxyClient.normalizeProxyRoot(baseUrl)
                val firebaseToken = BackendProxyClient.getFirebaseIdToken()

                val entries: List<Pair<String, Map<String, String>>?> = coroutineScope {
                    params.map { param ->
                        async<Pair<String, Map<String, String>>?> {
                            try {
                                val encodedModel = java.net.URLEncoder.encode(param, "UTF-8")
                                val targetUrl = "$rootUrl/api/keys?model=$encodedModel"
                                val request = Request.Builder()
                                    .url(targetUrl)
                                    .header("User-Agent", "ChatAssistant-App/1.0")
                                    .withProxyAuth("Bearer", firebaseToken)
                                    .get()
                                    .build()

                                var resolvedTargetModel = ""
                                var resolvedModelId = ""
                                var resolvedDescription = ""
                                var resolvedRawCost = ""
                                var hasResponse = false

                                client.newCall(request).execute().use { response ->
                                    if (response.isSuccessful) {
                                        val bodyStr = response.body?.string().orEmpty().trim()
                                        if (bodyStr.startsWith("{")) {
                                            hasResponse = true
                                            val json = JSONObject(bodyStr)
                                            val rawTargetModel = extractFirstNonBlankField(
                                                json,
                                                listOf("targetModel", "target_model")
                                            )
                                            val rawModelId = extractFirstNonBlankField(
                                                json,
                                                listOf("modelId", "model_id", "id")
                                            )

                                            // Support optional pipe-delimited value: "model-id|description|costPer250Words"
                                            val packedValue = when {
                                                rawTargetModel.contains("|") -> rawTargetModel
                                                rawModelId.contains("|") -> rawModelId
                                                else -> ""
                                            }
                                            if (packedValue.isNotBlank()) {
                                                val parts = packedValue.split("|").map { it.trim() }
                                                val cleanId = parts.getOrNull(0).orEmpty()
                                                resolvedTargetModel = cleanId.ifBlank { rawTargetModel }
                                                resolvedModelId = if (rawModelId.contains("|")) cleanId else rawModelId.ifBlank { cleanId }
                                                resolvedDescription = parts.getOrNull(1).orEmpty()
                                                resolvedRawCost = parts.getOrNull(2).orEmpty()
                                            } else {
                                                resolvedTargetModel = rawTargetModel
                                                resolvedModelId = rawModelId
                                            }

                                            if (resolvedDescription.isBlank()) {
                                                resolvedDescription = extractFirstNonBlankField(
                                                    json,
                                                    listOf(
                                                        "description",
                                                        "subtitle",
                                                        "desc",
                                                        "modelDescription",
                                                        "model_description",
                                                        "summary"
                                                    )
                                                )
                                            }
                                            if (resolvedRawCost.isBlank()) {
                                                resolvedRawCost = extractFirstNonBlankField(
                                                    json,
                                                    listOf(
                                                        "costPer250Words",
                                                        "cost_per_250_words",
                                                        "cost250Words",
                                                        "cost_250_words",
                                                        "cost250",
                                                        "cost_250",
                                                        "creditCostPer250Words",
                                                        "credit_cost_per_250_words",
                                                        "creditsPer250Words",
                                                        "credits_per_250_words",
                                                        "creditPrice",
                                                        "credit_price",
                                                        "creditCost",
                                                        "credit_cost",
                                                        "tokenCostPer250Words",
                                                        "token_cost_per_250_words",
                                                        "tokensPer250Words",
                                                        "tokens_per_250_words",
                                                        "tokenPrice",
                                                        "token_price",
                                                        "tokenCost",
                                                        "token_cost",
                                                        "cost",
                                                        "price"
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }

                                // Fallback: query companion description & cost keys on /api/keys?model=... in parallel
                                val descDeferred = async {
                                    if (resolvedDescription.isNotBlank()) {
                                        resolvedDescription
                                    } else {
                                        val descFields = listOf(
                                            "description",
                                            "subtitle",
                                            "desc",
                                            "modelDescription",
                                            "model_description",
                                            "value",
                                            "targetModel",
                                            "modelId",
                                            "key"
                                        )
                                        fetchProxyKeyMetadataValue(rootUrl, firebaseToken, "${param}_DESC", descFields)
                                            .ifBlank {
                                                fetchProxyKeyMetadataValue(rootUrl, firebaseToken, "${param}_DESCRIPTION", descFields)
                                            }
                                    }
                                }

                                val costDeferred = async {
                                    if (resolvedRawCost.isNotBlank()) {
                                        resolvedRawCost
                                    } else {
                                        val costFields = listOf(
                                            "costPer250Words",
                                            "cost_per_250_words",
                                            "cost250Words",
                                            "cost_250_words",
                                            "cost250",
                                            "cost_250",
                                            "creditCost",
                                            "creditPrice",
                                            "tokenCost",
                                            "tokenPrice",
                                            "cost",
                                            "price",
                                            "value",
                                            "targetModel",
                                            "modelId",
                                            "key"
                                        )
                                        fetchProxyKeyMetadataValue(rootUrl, firebaseToken, "${param}_COST_250", costFields)
                                            .ifBlank {
                                                fetchProxyKeyMetadataValue(rootUrl, firebaseToken, "${param}_COST", costFields)
                                            }
                                            .ifBlank {
                                                fetchProxyKeyMetadataValue(rootUrl, firebaseToken, "${param}_PRICE", costFields)
                                            }
                                    }
                                }

                                val finalDescription = descDeferred.await().trim()
                                val finalRawCost = costDeferred.await().trim()
                                val parsedCost = parseCostPer250Words(finalRawCost)

                                if (hasResponse || finalDescription.isNotBlank() || finalRawCost.isNotBlank()) {
                                    val entryMap = buildMap<String, String> {
                                        put("targetModel", resolvedTargetModel)
                                        put("modelId", resolvedModelId)
                                        put("description", finalDescription)
                                        put("rawCost", finalRawCost)
                                        if (parsedCost != null) {
                                            put("costPer250Words", parsedCost.toString())
                                        }
                                    }
                                    Pair(param, entryMap)
                                } else {
                                    null
                                }
                            } catch (_: Exception) {
                                null
                            }
                        }
                    }.awaitAll()
                }

                val resultMap = entries.filterNotNull().toMap()
                if (resultMap.isEmpty()) {
                    Result.failure(Exception("Failed to fetch model configuration from proxy."))
                } else {
                    Result.success(resultMap)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    data class TopUpPackage(
        val id: String,
        val name: String,
        val tokens: Int,
        val price: String,
        val description: String,
        val badge: String? = null
    )

    private fun parseTopUpPackageObject(obj: JSONObject, index: Int): TopUpPackage? {
        val id = obj.optString("id", "pack_${index + 1}").trim().ifBlank { "pack_${index + 1}" }
        val directName = obj.optString("name", obj.optString("title", "")).trim()
        val directTokens = obj.optInt("credits", obj.optInt("tokens", obj.optInt("amount", 0)))
        val directPrice = obj.optString("price", obj.optString("priceLabel", "")).trim()
        val directDesc = obj.optString("description", obj.optString("desc", "")).trim()
        val directBadge = obj.optString("badge", "").trim().takeIf {
            it.isNotBlank() && !it.equals("null", ignoreCase = true)
        }
        if (directName.isNotBlank() && directTokens > 0 && directPrice.isNotBlank()) {
            return TopUpPackage(
                id = id,
                name = directName,
                tokens = directTokens,
                price = directPrice,
                description = directDesc.ifBlank { "+$directTokens credits for chat & AI studio" },
                badge = directBadge
            )
        }

        // Also support targetModel / modelId pipe format: "Starter Pack|250|$0.99|Deskripsi|POPULAR"
        val packed = obj.optString("targetModel", obj.optString("modelId", "")).trim()
        if (packed.contains("|")) {
            val parts = packed.split("|").map { it.trim() }
            if (parts.size >= 3) {
                val pName = parts[0]
                val pTokens = parts[1].filter { it.isDigit() }.toIntOrNull() ?: 0
                val pPrice = parts[2]
                val pDesc = parts.getOrNull(3).orEmpty().ifBlank { "+$pTokens credits for chat & AI studio" }
                val pBadge = parts.getOrNull(4)?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                if (pName.isNotBlank() && pTokens > 0 && pPrice.isNotBlank()) {
                    return TopUpPackage(
                        id = id,
                        name = pName,
                        tokens = pTokens,
                        price = pPrice,
                        description = pDesc,
                        badge = pBadge
                    )
                }
            }
        }
        return null
    }

    suspend fun fetchTopUpPackagesFromProxy(
        baseUrl: String = BackendProxyClient.DEFAULT_PROXY_ROOT
    ): Result<List<TopUpPackage>> {
        return withContext(Dispatchers.IO) {
            try {
                val rootUrl = BackendProxyClient.normalizeProxyRoot(baseUrl)
                val firebaseToken = BackendProxyClient.getFirebaseIdToken()
                val candidateUrls = listOf(
                    "$rootUrl/api/topup-packages",
                    "$rootUrl/api/keys?model=TOPUP_PACKAGES"
                )

                for (targetUrl in candidateUrls) {
                    try {
                        val request = Request.Builder()
                            .url(targetUrl)
                            .header("User-Agent", "ChatAssistant-App/1.0")
                            .withProxyAuth("Bearer", firebaseToken)
                            .get()
                            .build()

                        client.newCall(request).execute().use { response ->
                            if (!response.isSuccessful) return@use
                            val bodyStr = response.body?.string().orEmpty().trim()
                            if (bodyStr.isBlank()) return@use

                            val packagesArray = when {
                                bodyStr.startsWith("[") -> JSONArray(bodyStr)
                                bodyStr.startsWith("{") -> {
                                    val json = JSONObject(bodyStr)
                                    json.optJSONArray("packages")
                                        ?: json.optJSONArray("data")
                                        ?: json.optJSONArray("items")
                                        ?: json.optJSONArray("topupPackages")
                                }
                                else -> null
                            }

                            if (packagesArray != null && packagesArray.length() > 0) {
                                val parsed = mutableListOf<TopUpPackage>()
                                for (i in 0 until packagesArray.length()) {
                                    val obj = packagesArray.optJSONObject(i) ?: continue
                                    parseTopUpPackageObject(obj, i)?.let { parsed.add(it) }
                                }
                                if (parsed.isNotEmpty()) {
                                    return@withContext Result.success(parsed.take(5))
                                }
                            }
                        }
                    } catch (_: Exception) {
                        // Try next candidate URL
                    }
                }

                // Fallback: query TOPUP_PACK_1..5 individually via /api/keys?model=
                val queriedPackages = mutableListOf<TopUpPackage>()
                for (i in 0 until 5) {
                    val param = "TOPUP_PACK_${i + 1}"
                    val targetUrl = "$rootUrl/api/keys?model=$param"
                    try {
                        val request = Request.Builder()
                            .url(targetUrl)
                            .header("User-Agent", "ChatAssistant-App/1.0")
                            .withProxyAuth("Bearer", firebaseToken)
                            .get()
                            .build()

                        client.newCall(request).execute().use { response ->
                            if (!response.isSuccessful) return@use
                            val bodyStr = response.body?.string().orEmpty().trim()
                            if (!bodyStr.startsWith("{")) return@use
                            val json = JSONObject(bodyStr)
                            parseTopUpPackageObject(json, i)?.let { pkg ->
                                queriedPackages.add(pkg)
                            }
                        }
                    } catch (_: Exception) {
                        // Continue querying remaining packs
                    }
                }

                if (queriedPackages.isNotEmpty()) {
                    Result.success(queriedPackages.take(5))
                } else {
                    Result.failure(Exception("Top-up packages from the proxy are not available yet."))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    private fun isLikelyElevenLabsApiKey(value: String): Boolean {
        val v = value.trim()
        if (v.length < 20) return false
        if (v.contains(' ') || v.contains('|') || v.contains('\n')) return false
        val lower = v.lowercase()
        if (lower in setOf("proxy_active", "null", "none", "undefined", "active", "configured")) return false
        if (lower.startsWith("http://") || lower.startsWith("https://")) return false
        return v.startsWith("sk_", ignoreCase = true) ||
            v.startsWith("xi_", ignoreCase = true) ||
            Regex("^[a-fA-F0-9]{32}$").matches(v) ||
            (v.length >= 28 && Regex("^[A-Za-z0-9_-]+$").matches(v))
    }

    private fun extractElevenLabsKeyFromJson(bodyStr: String): String? {
        if (bodyStr.isBlank()) return null
        val trimmed = bodyStr.trim()
        if (!trimmed.startsWith("{")) return null
        return runCatching {
            val json = JSONObject(trimmed)
            val candidateKeys = listOf(
                "ELEVENLABS_API_KEY",
                "elevenlabs_api_key",
                "elevenLabsApiKey",
                "elevenlabsKey",
                "apiKey",
                "api_key",
                "key",
                "value",
                "secret",
                "token",
                "targetModel",
                "target_model",
                "modelId",
                "model_id"
            )
            for (field in candidateKeys) {
                val value = json.optString(field, "").trim()
                if (isLikelyElevenLabsApiKey(value)) {
                    return@runCatching value
                }
            }
            for (nestedName in listOf("keys", "data", "result", "config")) {
                val nested = json.optJSONObject(nestedName) ?: continue
                for (field in candidateKeys) {
                    val value = nested.optString(field, "").trim()
                    if (isLikelyElevenLabsApiKey(value)) {
                        return@runCatching value
                    }
                }
            }
            null
        }.getOrNull()
    }

    suspend fun fetchElevenLabsApiKeyFromProxy(
        baseUrl: String = BackendProxyClient.DEFAULT_PROXY_ROOT
    ): String? {
        return withContext(Dispatchers.IO) {
            val rootUrl = BackendProxyClient.normalizeProxyRoot(baseUrl)
            val firebaseToken = BackendProxyClient.getFirebaseIdToken()
            val candidateUrls = listOf(
                "$rootUrl/api/keys?model=ELEVENLABS_API_KEY",
                "$rootUrl/api/keys?model=ELEVENLABS_KEY",
                "$rootUrl/api/keys?model=ELEVEN_API_KEY",
                "$rootUrl/api/keys?key=ELEVENLABS_API_KEY",
                "$rootUrl/api/keys"
            )

            for (targetUrl in candidateUrls) {
                try {
                    val request = Request.Builder()
                        .url(targetUrl)
                        .header("User-Agent", "ChatAssistant-App/1.0")
                        .withProxyAuth("Bearer", firebaseToken)
                        .get()
                        .build()

                    client.newCall(request).execute().use { response ->
                        if (response.isSuccessful) {
                            val bodyStr = response.body?.string().orEmpty()
                            val extracted = extractElevenLabsKeyFromJson(bodyStr)
                            if (!extracted.isNullOrBlank()) {
                                return@withContext extracted
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Try next candidate endpoint
                }
            }
            null
        }
    }

    suspend fun fetchApiKeysFromProxy(baseUrl: String = BackendProxyClient.DEFAULT_PROXY_ROOT): Result<Map<String, String>> {
        val (connected, statusMessage) = testProxyConnectivity(baseUrl)
        return if (connected) {
            Result.success(emptyMap())
        } else {
            Result.failure(Exception(statusMessage))
        }
    }

    suspend fun sendMessage(
        history: List<ChatMessage>,
        newPrompt: String,
        model: String,
        provider: String,
        customSystemInstruction: String? = null,
        providerKeys: Map<String, String> = emptyMap(),
        providerUrls: Map<String, String> = emptyMap()
    ): String {
        return withContext(Dispatchers.IO) {
            val systemText = customSystemInstruction?.ifBlank { null } ?: defaultSystemInstruction

            val resolvedModel = model.trim()

            // Sanitize conversation history to prevent models from seeing and mimicking 
            // system-level Token Usage or Pemakaian Token status notifications previously written to DB
            val sanitizedHistory = history.map { msg ->
                val cleanIdx = listOf(
                    msg.text.indexOf("\n\n---\n*Deducted Price:"),
                    msg.text.indexOf("\n\n---\n*🪙")
                ).filter { it != -1 }.minOrNull() ?: -1
                val cleanText = if (cleanIdx != -1) msg.text.substring(0, cleanIdx) else msg.text
                msg.copy(text = cleanText)
            }

            val normalizedProvider = provider.lowercase().trim()
            val customUrl = when (normalizedProvider) {
                "openai" -> providerUrls["OpenAI"] ?: providerUrls["openai"]
                "gemini", "google" -> providerUrls["Gemini"] ?: providerUrls["gemini"] ?: providerUrls["Google"] ?: providerUrls["google"]
                "deepseek" -> providerUrls["DeepSeek"] ?: providerUrls["Deepseek"] ?: providerUrls["deepseek"]
                "claude", "anthropic" -> providerUrls["Claude"] ?: providerUrls["Anthropic"] ?: providerUrls["claude"] ?: providerUrls["anthropic"]
                "xai" -> providerUrls["XAI"] ?: providerUrls["Xai"] ?: providerUrls["xai"]
                else -> providerUrls[provider] ?: providerUrls[normalizedProvider]
            }?.trim()?.ifBlank { null }

            val targetModel = when (normalizedProvider) {
                "openai" -> when (resolvedModel.lowercase()) {
                    "openai", "" -> "gpt-4o-mini"
                    "gpt" -> "gpt-4o"
                    else -> resolvedModel
                }
                "gemini", "google" -> if (resolvedModel.isNotBlank() && !resolvedModel.equals("gemini", ignoreCase = true) && !resolvedModel.equals("google", ignoreCase = true)) resolvedModel else "gemini-4-hydrogen"
                "deepseek" -> if (resolvedModel.isNotBlank() && !resolvedModel.equals("deepseek", ignoreCase = true)) resolvedModel else "deepseek-chat"
                "claude", "anthropic" -> if (resolvedModel.isNotBlank() && !resolvedModel.equals("claude", ignoreCase = true) && !resolvedModel.equals("anthropic", ignoreCase = true)) resolvedModel else "claude-3-7-sonnet-20250219"
                "xai" -> if (resolvedModel.isNotBlank() && !resolvedModel.equals("openai", ignoreCase = true) && !resolvedModel.equals("xai", ignoreCase = true)) resolvedModel else "grok-beta"
                else -> if (resolvedModel.isNotBlank()) resolvedModel else "gpt-4o-mini"
            }

            callOpenAiCompatible(
                history = sanitizedHistory,
                newPrompt = newPrompt,
                model = targetModel,
                systemText = systemText,
                baseUrl = BackendProxyClient.normalizeProxyRoot(customUrl),
                provider = normalizedProvider.ifBlank { "openai" }
            )
        }
    }

    suspend fun sendMessageStreaming(
        history: List<ChatMessage>,
        newPrompt: String,
        model: String,
        provider: String,
        customSystemInstruction: String? = null,
        providerKeys: Map<String, String> = emptyMap(),
        providerUrls: Map<String, String> = emptyMap(),
        onPartialText: suspend (String) -> Unit
    ): String {
        return withContext(Dispatchers.IO) {
            val systemText = customSystemInstruction?.ifBlank { null } ?: defaultSystemInstruction
            val resolvedModel = model.trim()

            val sanitizedHistory = history.map { msg ->
                val cleanIdx = listOf(
                    msg.text.indexOf("\n\n---\n*Deducted Price:"),
                    msg.text.indexOf("\n\n---\n*🪙")
                ).filter { it != -1 }.minOrNull() ?: -1
                val cleanText = if (cleanIdx != -1) msg.text.substring(0, cleanIdx) else msg.text
                msg.copy(text = cleanText)
            }

            val normalizedProvider = provider.lowercase().trim()
            val customUrl = when (normalizedProvider) {
                "openai" -> providerUrls["OpenAI"] ?: providerUrls["openai"]
                "gemini", "google" -> providerUrls["Gemini"] ?: providerUrls["gemini"] ?: providerUrls["Google"] ?: providerUrls["google"]
                "deepseek" -> providerUrls["DeepSeek"] ?: providerUrls["Deepseek"] ?: providerUrls["deepseek"]
                "claude", "anthropic" -> providerUrls["Claude"] ?: providerUrls["Anthropic"] ?: providerUrls["claude"] ?: providerUrls["anthropic"]
                "xai" -> providerUrls["XAI"] ?: providerUrls["Xai"] ?: providerUrls["xai"]
                else -> providerUrls[provider] ?: providerUrls[normalizedProvider]
            }?.trim()?.ifBlank { null }

            val targetModel = when (normalizedProvider) {
                "openai" -> when (resolvedModel.lowercase()) {
                    "openai", "" -> "gpt-4o-mini"
                    "gpt" -> "gpt-4o"
                    else -> resolvedModel
                }
                "gemini", "google" -> if (resolvedModel.isNotBlank() && !resolvedModel.equals("gemini", ignoreCase = true) && !resolvedModel.equals("google", ignoreCase = true)) resolvedModel else "gemini-4-hydrogen"
                "deepseek" -> if (resolvedModel.isNotBlank() && !resolvedModel.equals("deepseek", ignoreCase = true)) resolvedModel else "deepseek-chat"
                "claude", "anthropic" -> if (resolvedModel.isNotBlank() && !resolvedModel.equals("claude", ignoreCase = true) && !resolvedModel.equals("anthropic", ignoreCase = true)) resolvedModel else "claude-3-7-sonnet-20250219"
                "xai" -> if (resolvedModel.isNotBlank() && !resolvedModel.equals("openai", ignoreCase = true) && !resolvedModel.equals("xai", ignoreCase = true)) resolvedModel else "grok-beta"
                else -> if (resolvedModel.isNotBlank()) resolvedModel else "gpt-4o-mini"
            }

            callOpenAiCompatibleStreaming(
                history = sanitizedHistory,
                newPrompt = newPrompt,
                model = targetModel,
                systemText = systemText,
                baseUrl = BackendProxyClient.normalizeProxyRoot(customUrl),
                provider = normalizedProvider.ifBlank { "openai" },
                onPartialText = onPartialText
            )
        }
    }

    suspend fun emitProgressiveText(
        fullText: String,
        onPartialText: suspend (String) -> Unit
    ) {
        if (fullText.isBlank()) return
        val totalLen = fullText.length
        // Scale chunk size slightly for very long answers so reveal stays brisk and fluid
        val targetChunkChars = when {
            totalLen > 4000 -> 48
            totalLen > 1800 -> 28
            totalLen > 600 -> 16
            else -> 10
        }
        var cursor = 0
        while (cursor < totalLen) {
            var next = (cursor + targetChunkChars).coerceAtMost(totalLen)
            // Snap cleanly forward to end of current word when nearby
            if (next < totalLen) {
                val spaceIdx = fullText.indexOf(' ', next)
                if (spaceIdx != -1 && spaceIdx - next <= 8) {
                    next = spaceIdx + 1
                }
            }
            cursor = next
            onPartialText(fullText.substring(0, cursor))
            if (cursor < totalLen) {
                delay(18L)
            }
        }
    }

    private fun buildChatPayloadJson(
        history: List<ChatMessage>,
        newPrompt: String,
        model: String,
        systemText: String,
        provider: String,
        stream: Boolean
    ): JSONObject {
        return JSONObject().apply {
            put("provider", provider)
            put("model", model)
            // Reasoning models (such as GPT-5.5, o1, o3-mini) strictly require temperature = 1.
            // Explicitly specifying 1 prevents proxy defaults (such as 0.7) from causing HTTP 400.
            put("temperature", 1)
            if (stream) {
                put("stream", true)
            }

            val messagesArray = JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", systemText)
                })

                history.forEach { msg ->
                    put(JSONObject().apply {
                        put("role", if (msg.role == Role.USER) "user" else "assistant")
                        put("content", msg.text)
                    })
                }

                put(JSONObject().apply {
                    put("role", "user")
                    put("content", newPrompt)
                })
            }

            put("messages", messagesArray)
        }
    }

    private fun resolveChatTargetUrl(baseUrl: String): String {
        val clean = baseUrl.trim().trimEnd('/')
        return when {
            clean.endsWith("/v1/chat/completions", ignoreCase = true) -> clean
            clean.endsWith("/v1", ignoreCase = true) -> "$clean/chat/completions"
            else -> BackendProxyClient.resolveEndpoint(clean, "/api/chat")
        }
    }

    private fun extractResponseTextFromJson(resStr: String): String {
        return try {
            val responseJson = JSONObject(resStr)
            if (responseJson.has("choices")) {
                val choices = responseJson.getJSONArray("choices")
                if (choices.length() > 0) {
                    val first = choices.getJSONObject(0)
                    first.optJSONObject("message")?.optString("content")
                        ?.takeIf { it.isNotEmpty() }
                        ?: first.optJSONObject("delta")?.optString("content")
                        ?: first.optString("text", "")
                            .ifBlank { "Empty choices returned from API server." }
                } else {
                    "Empty choices returned from API server."
                }
            } else if (responseJson.has("candidates")) {
                val candidates = responseJson.optJSONArray("candidates")
                val content = candidates?.optJSONObject(0)?.optJSONObject("content")
                val parts = content?.optJSONArray("parts")
                if (parts != null && parts.length() > 0) {
                    parts.getJSONObject(0).optString("text", "No response text generated.")
                } else {
                    "Empty response from API server."
                }
            } else if (responseJson.has("error")) {
                val err = responseJson.optJSONObject("error")
                val errMsg = err?.optString("message") ?: responseJson.optString("error")
                "API Error: $errMsg"
            } else {
                val directText = listOf("text", "reply", "response", "answer", "content", "output")
                    .firstNotNullOfOrNull { key ->
                        responseJson.optString(key, "").trim().takeIf { it.isNotBlank() }
                    }
                directText ?: "Unexpected response: ${resStr.take(200)}"
            }
        } catch (_: Exception) {
            resStr.take(2000).ifBlank { "Empty response from API server." }
        }
    }

    private fun extractSseDeltaText(payload: String): String {
        val trimmed = payload.trim()
        if (trimmed.isEmpty() || trimmed == "[DONE]") return ""
        return try {
            val json = JSONObject(trimmed)
            if (json.has("choices")) {
                val choices = json.optJSONArray("choices")
                val first = choices?.optJSONObject(0)
                val delta = first?.optJSONObject("delta")
                val deltaContent = delta?.optString("content", "")
                if (!deltaContent.isNullOrEmpty()) return deltaContent
                val messageContent = first?.optJSONObject("message")?.optString("content", "")
                if (!messageContent.isNullOrEmpty()) return messageContent
                val plainText = first?.optString("text", "")
                if (!plainText.isNullOrEmpty()) return plainText
            }
            // Anthropic SSE event delta
            val anthropicDelta = json.optJSONObject("delta")?.optString("text", "")
            if (!anthropicDelta.isNullOrEmpty()) return anthropicDelta
            val contentBlockText = json.optJSONObject("content_block")?.optString("text", "")
            if (!contentBlockText.isNullOrEmpty()) return contentBlockText
            // Gemini SSE chunk
            val candidates = json.optJSONArray("candidates")
            val parts = candidates?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
            if (parts != null && parts.length() > 0) {
                val geminiText = parts.optJSONObject(0)?.optString("text", "")
                if (!geminiText.isNullOrEmpty()) return geminiText
            }
            // Generic delta/token fields
            listOf("delta", "token", "text", "content", "reply", "response")
                .firstNotNullOfOrNull { key ->
                    val v = json.opt(key)
                    if (v is String && v.isNotEmpty()) v else null
                } ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    private suspend fun callOpenAiCompatibleStreaming(
        history: List<ChatMessage>,
        newPrompt: String,
        model: String,
        systemText: String,
        baseUrl: String,
        provider: String = "openai",
        onPartialText: suspend (String) -> Unit
    ): String {
        return try {
            val firebaseToken = BackendProxyClient.getFirebaseIdToken()
            val jsonBody = buildChatPayloadJson(
                history = history,
                newPrompt = newPrompt,
                model = model,
                systemText = systemText,
                provider = provider,
                stream = true
            )
            val targetUrl = resolveChatTargetUrl(baseUrl)
            val requestBody = jsonBody.toString().toRequestBody("application/json".toMediaTypeOrNull())
            val request = Request.Builder()
                .url(targetUrl)
                .withProxyAuth("Bearer", firebaseToken)
                .header("Content-Type", "application/json")
                .header("Accept", "text/event-stream, application/json")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errCode = response.code
                    val errBody = response.body?.string() ?: "Failed to connect to the API server."
                    // If backend rejects stream=true cleanly with 400/404/422/501, retry standard non-streaming call
                    if (errCode in setOf(400, 404, 422, 501)) {
                        val fallbackText = callOpenAiCompatible(
                            history = history,
                            newPrompt = newPrompt,
                            model = model,
                            systemText = systemText,
                            baseUrl = baseUrl,
                            provider = provider
                        )
                        emitProgressiveText(fallbackText, onPartialText)
                        return fallbackText
                    }
                    return "HTTP Error $errCode: $errBody"
                }

                val body = response.body ?: return "Empty response from API server."
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                val looksLikeStreamHeader = contentType.contains("text/event-stream") ||
                    contentType.contains("ndjson") ||
                    contentType.contains("stream")

                val reader = java.io.BufferedReader(java.io.InputStreamReader(body.byteStream(), Charsets.UTF_8))
                val firstLine = reader.readLine()
                if (firstLine == null) {
                    return "Empty response from API server."
                }

                val trimmedFirst = firstLine.trimStart()
                val isSseBody = looksLikeStreamHeader ||
                    trimmedFirst.startsWith("data:") ||
                    trimmedFirst.startsWith("event:")

                if (!isSseBody) {
                    // Server ignored stream=true and returned a regular JSON response; read & reveal smoothly
                    val rawRest = reader.readText()
                    val fullJson = firstLine + rawRest
                    val parsedText = extractResponseTextFromJson(fullJson)
                    emitProgressiveText(parsedText, onPartialText)
                    return parsedText
                }

                val accumulated = StringBuilder()
                var lastEmitTimeMs = 0L
                val rawBufferForError = StringBuilder()

                suspend fun processSseLine(line: String): Boolean {
                    val clean = line.trimEnd('\r')
                    if (clean.isBlank() || clean.startsWith(":") || clean.startsWith("event:") || clean.startsWith("id:") || clean.startsWith("retry:")) {
                        return false
                    }
                    val dataStr = if (clean.startsWith("data:")) {
                        clean.removePrefix("data:").trimStart()
                    } else {
                        clean
                    }
                    if (dataStr == "[DONE]") {
                        return true
                    }
                    if (rawBufferForError.length < 4000) {
                        rawBufferForError.append(dataStr)
                    }
                    val delta = extractSseDeltaText(dataStr)
                    if (delta.isNotEmpty()) {
                        accumulated.append(delta)
                        val now = System.currentTimeMillis()
                        if (now - lastEmitTimeMs >= 26L || delta.contains('\n')) {
                            lastEmitTimeMs = now
                            onPartialText(accumulated.toString())
                        }
                    }
                    return false
                }

                var done = processSseLine(firstLine)
                while (!done) {
                    val nextLine = reader.readLine() ?: break
                    done = processSseLine(nextLine)
                }

                val finalStr = accumulated.toString()
                if (finalStr.isNotBlank()) {
                    onPartialText(finalStr)
                    return finalStr
                }

                // Fallback if SSE stream contained an error JSON or empty deltas
                val rawFallback = rawBufferForError.toString().trim()
                if (rawFallback.startsWith("{")) {
                    val extracted = extractResponseTextFromJson(rawFallback)
                    emitProgressiveText(extracted, onPartialText)
                    return extracted
                }

                val fallbackText = callOpenAiCompatible(
                    history = history,
                    newPrompt = newPrompt,
                    model = model,
                    systemText = systemText,
                    baseUrl = baseUrl,
                    provider = provider
                )
                emitProgressiveText(fallbackText, onPartialText)
                fallbackText
            }
        } catch (e: Exception) {
            "Failed to make API request: ${BackendProxyClient.sanitizeForDisplay(e.localizedMessage.orEmpty(), baseUrl)}"
        }
    }

    private suspend fun callOpenAiCompatible(
        history: List<ChatMessage>,
        newPrompt: String,
        model: String,
        systemText: String,
        baseUrl: String,
        provider: String = "openai"
    ): String {
        return try {
            val firebaseToken = BackendProxyClient.getFirebaseIdToken()
            val jsonBody = buildChatPayloadJson(
                history = history,
                newPrompt = newPrompt,
                model = model,
                systemText = systemText,
                provider = provider,
                stream = false
            )

            val targetUrl = resolveChatTargetUrl(baseUrl)

            val requestBody = jsonBody.toString().toRequestBody("application/json".toMediaTypeOrNull())
            val request = Request.Builder()
                .url(targetUrl)
                .withProxyAuth("Bearer", firebaseToken)
                .header("Content-Type", "application/json")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return "HTTP Error ${response.code}: ${response.body?.string() ?: "Failed to connect to the API server."}"
                }
                val resStr = response.body?.string() ?: return "Empty response from API server."
                extractResponseTextFromJson(resStr)
            }
        } catch (e: Exception) {
            "Failed to make API request: ${BackendProxyClient.sanitizeForDisplay(e.localizedMessage.orEmpty(), baseUrl)}"
        }
    }

    suspend fun sendSimpleRequest(
        prompt: String,
        systemText: String,
        provider: String = "OpenAI",
        model: String = "gpt-4o-mini",
        providerKeys: Map<String, String> = emptyMap(),
        providerUrls: Map<String, String> = emptyMap()
    ): String {
        return withContext(Dispatchers.IO) {
            val normalizedProvider = when (val raw = provider.lowercase().trim()) {
                "google" -> "gemini"
                else -> raw
            }
            val customUrl = when (normalizedProvider) {
                "gemini" -> providerUrls["Gemini"] ?: providerUrls["gemini"] ?: providerUrls["Google"] ?: providerUrls["google"]
                "anthropic", "claude" -> providerUrls["Anthropic"] ?: providerUrls["Claude"] ?: providerUrls["anthropic"] ?: providerUrls["claude"]
                "deepseek" -> providerUrls["DeepSeek"] ?: providerUrls["Deepseek"] ?: providerUrls["deepseek"]
                "xai", "grok" -> providerUrls["Xai"] ?: providerUrls["XAI"] ?: providerUrls["xai"]
                else -> providerUrls["OpenAI"] ?: providerUrls["openai"]
            }?.trim()?.ifBlank { null }
                ?: providerUrls[provider]?.trim()?.ifBlank { null }
                ?: BackendProxyClient.DEFAULT_PROXY_ROOT
            val targetModel = when (model) {
                "gpt5.5", "gpt-5.5" -> "gpt-5.5"
                "openai", "" -> if (normalizedProvider == "gemini") "gemini-4-hydrogen" else "gpt-5-mini"
                else -> model
            }
            callOpenAiCompatible(
                history = emptyList(),
                newPrompt = prompt,
                model = targetModel,
                systemText = systemText,
                baseUrl = BackendProxyClient.normalizeProxyRoot(customUrl),
                provider = normalizedProvider.ifBlank { "openai" }
            )
        }
    }

    suspend fun sendVisionRequest(
        bitmap: android.graphics.Bitmap,
        prompt: String,
        provider: String = "OpenAI",
        model: String = "gpt-4o-mini",
        providerKeys: Map<String, String> = emptyMap(),
        providerUrls: Map<String, String> = emptyMap()
    ): String {
        return sendMultiVisionRequest(
            bitmaps = listOf(bitmap),
            prompt = prompt,
            provider = provider,
            model = model,
            providerKeys = providerKeys,
            providerUrls = providerUrls
        )
    }

    suspend fun sendMultiVisionRequest(
        bitmaps: List<android.graphics.Bitmap>,
        prompt: String,
        provider: String = "OpenAI",
        model: String = "gpt-4o-mini",
        providerKeys: Map<String, String> = emptyMap(),
        providerUrls: Map<String, String> = emptyMap()
    ): String {
        if (bitmaps.isEmpty()) return "No images provided for analysis."
        return withContext(Dispatchers.IO) {
            val quality = if (bitmaps.size > 1) 72 else 80
            val encodedImages = bitmaps.take(4).map { bmp ->
                val scaled = scaleBitmapIfNeeded(bmp, if (bitmaps.size > 1) 896 else 1024)
                val outputStream = java.io.ByteArrayOutputStream()
                scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, quality, outputStream)
                android.util.Base64.encodeToString(outputStream.toByteArray(), android.util.Base64.NO_WRAP)
            }

            val normalizedProvider = when (val raw = provider.lowercase().trim().ifBlank { "openai" }) {
                "google" -> "gemini"
                else -> raw
            }
            val customUrl = when (normalizedProvider) {
                "gemini" -> providerUrls["Gemini"] ?: providerUrls["gemini"] ?: providerUrls["Google"] ?: providerUrls["google"]
                "anthropic", "claude" -> providerUrls["Anthropic"] ?: providerUrls["Claude"] ?: providerUrls["anthropic"] ?: providerUrls["claude"]
                "deepseek" -> providerUrls["DeepSeek"] ?: providerUrls["Deepseek"] ?: providerUrls["deepseek"]
                "xai", "grok" -> providerUrls["Xai"] ?: providerUrls["XAI"] ?: providerUrls["xai"]
                else -> providerUrls["OpenAI"] ?: providerUrls["openai"]
            }?.trim()?.ifBlank { null }
                ?: providerUrls[provider]?.trim()?.ifBlank { null }
                ?: BackendProxyClient.DEFAULT_PROXY_ROOT
            val cleanUrl = BackendProxyClient.normalizeProxyRoot(customUrl).trimEnd('/')
            val resolvedUrl = when {
                cleanUrl.endsWith("/v1/chat/completions", ignoreCase = true) -> cleanUrl
                cleanUrl.endsWith("/v1", ignoreCase = true) -> "$cleanUrl/chat/completions"
                else -> BackendProxyClient.resolveEndpoint(cleanUrl, "/api/chat")
            }
            val firebaseToken = BackendProxyClient.getFirebaseIdToken()
            val resolvedModel = if (model.isBlank()) "gpt-4o-mini" else model

            try {
                val jsonBody = JSONObject().apply {
                    put("provider", normalizedProvider)
                    put("model", resolvedModel)
                    put("temperature", 1)
                    val messagesArray = JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "system")
                            put(
                                "content",
                                if (encodedImages.size > 1) {
                                    "You are an expert AI Vision & Multi-Image Analyzer. Compare, synthesize, and extract details across all ${encodedImages.size} attached images accurately."
                                } else {
                                    "You are an expert AI Vision & Image Analyzer. Analyze images thoroughly and answer accurately."
                                }
                            )
                        })
                        put(JSONObject().apply {
                            put("role", "user")
                            val contentArray = JSONArray().apply {
                                put(JSONObject().apply {
                                    put("type", "text")
                                    put("text", prompt)
                                })
                                encodedImages.forEach { base64Data ->
                                    put(JSONObject().apply {
                                        put("type", "image_url")
                                        put("image_url", JSONObject().apply {
                                            put("url", "data:image/jpeg;base64,$base64Data")
                                        })
                                    })
                                }
                            }
                            put("content", contentArray)
                        })
                    }
                    put("messages", messagesArray)
                }

                val requestBody = jsonBody.toString().toRequestBody("application/json".toMediaTypeOrNull())
                val request = Request.Builder()
                    .url(resolvedUrl)
                    .withProxyAuth("Bearer", firebaseToken)
                    .header("Content-Type", "application/json")
                    .post(requestBody)
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext "HTTP Error ${response.code}: ${response.body?.string() ?: "Failed to connect to proxy server."}"
                    }
                    val resStr = response.body?.string() ?: return@withContext "Empty response from proxy server."
                    val responseJson = JSONObject(resStr)
                    if (responseJson.has("choices")) {
                        val choices = responseJson.getJSONArray("choices")
                        if (choices.length() > 0) {
                            choices.getJSONObject(0).getJSONObject("message").getString("content")
                        } else {
                            "Empty choices returned from proxy server."
                        }
                    } else if (responseJson.has("candidates")) {
                        val parts = responseJson.optJSONArray("candidates")
                            ?.optJSONObject(0)
                            ?.optJSONObject("content")
                            ?.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            parts.getJSONObject(0).optString("text", "No response text generated.")
                        } else {
                            "Empty response from proxy server."
                        }
                    } else if (responseJson.has("error")) {
                        val err = responseJson.optJSONObject("error")
                        val errMsg = err?.optString("message") ?: responseJson.optString("error")
                        "API Error: $errMsg"
                    } else {
                        listOf("text", "reply", "response", "answer", "content", "output")
                            .firstNotNullOfOrNull { key ->
                                responseJson.optString(key, "").trim().takeIf { it.isNotBlank() }
                            } ?: "Unexpected response: ${resStr.take(200)}"
                    }
                }
            } catch (e: Exception) {
                "Error Vision Proxy API: ${BackendProxyClient.sanitizeForDisplay(e.localizedMessage.orEmpty(), customUrl)}"
            }
        }
    }

    private fun scaleBitmapIfNeeded(
        bitmap: android.graphics.Bitmap,
        maxDimension: Int
    ): android.graphics.Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDimension && h <= maxDimension) return bitmap
        val ratio = minOf(maxDimension.toFloat() / w, maxDimension.toFloat() / h)
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return android.graphics.Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    suspend fun generateOpenAiImage(
        prompt: String,
        model: String,
        size: String = "1024x1024",
        aspectRatio: String = "1:1",
        openAiImageInput: OpenAiImageInput? = null,
        customApiKey: String? = null,
        customBaseUrl: String? = null
    ): String {
        return generateOpenAiImages(
            prompt = prompt,
            model = model,
            size = size,
            aspectRatio = aspectRatio,
            openAiImageInput = openAiImageInput,
            customApiKey = customApiKey,
            customBaseUrl = customBaseUrl
        ).firstOrNull() ?: ""
    }

    suspend fun generateOpenAiImages(
        prompt: String,
        model: String,
        size: String = "auto",
        aspectRatio: String = "1:1",
        openAiImageInput: OpenAiImageInput? = null,
        customApiKey: String? = null,
        customBaseUrl: String? = null
    ): List<String> {
        return withContext(Dispatchers.IO) {
            val firebaseToken = BackendProxyClient.getFirebaseIdToken()
            val resolvedUrl = BackendProxyClient.resolveEndpoint(customBaseUrl, "/v1/images/generations")
            val actualModelName = model.trim()
            val modelLower = actualModelName.lowercase()
            val isGptImage26 = modelLower.contains("2.6")
            val isGptImage25Or26 = isGptImage26 || modelLower.contains("2.5")

            val opts = openAiImageInput ?: OpenAiImageInput(
                size = when (aspectRatio.trim()) {
                    "16:9", "21:9", "3:2", "1536:1024", "1536x1024" -> "1536x1024"
                    "9:16", "9:21", "2:3", "4:5", "1024:1536", "1024x1536" -> "1024x1536"
                    "1024:1024", "1:1", "1024x1024" -> "1024x1024"
                    "auto" -> "auto"
                    else -> size.ifBlank { "1024x1024" }
                }
            )

            val resolvedSize = if (opts.size.equals("custom", ignoreCase = true) && isGptImage25Or26) {
                val snappedW = ((opts.customWidth.coerceIn(256, 3840) + 8) / 16) * 16
                val snappedH = ((opts.customHeight.coerceIn(256, 3840) + 8) / 16) * 16
                "${snappedW.coerceIn(256, 3840)}x${snappedH.coerceIn(256, 3840)}"
            } else if (!isGptImage25Or26 && opts.size == "1536x864") {
                "1536x1024"
            } else if (!isGptImage25Or26 && opts.size == "864x1536") {
                "1024x1536"
            } else {
                opts.size.ifBlank { "auto" }
            }

            val resolvedFormat = when (opts.outputFormat.trim().lowercase()) {
                "jpeg", "jpg" -> "jpeg"
                "webp" -> "webp"
                else -> "png"
            }
            val mimeSubtype = if (resolvedFormat == "jpeg") "jpeg" else resolvedFormat

            val resolvedQuality = opts.quality.trim().lowercase().let { q ->
                if (!isGptImage25Or26 && (q == "xhigh" || q == "max")) "high"
                else if (q in listOf("auto", "low", "medium", "high", "xhigh", "max")) q
                else "auto"
            }

            val resolvedBackground = opts.background.trim().lowercase().let { bg ->
                if (bg == "transparent" && resolvedFormat == "jpeg") "auto"
                else if (bg in listOf("auto", "transparent", "opaque")) bg
                else "auto"
            }

            val resolvedModeration = opts.moderation.trim().lowercase().let { m ->
                if (m in listOf("auto", "low")) m else "auto"
            }

            val resolvedComplexity = opts.complexity.trim().lowercase().let { c ->
                if (c in listOf("low", "medium", "high")) c else "high"
            }

            val jsonBody = JSONObject().apply {
                put("provider", "openai")
                put("model", actualModelName)
                put("prompt", prompt.take(32000))
                put("n", opts.n.coerceIn(1, 10))
                put("size", resolvedSize)
                put("quality", resolvedQuality)
                put("background", resolvedBackground)
                put("output_format", resolvedFormat)
                if (resolvedFormat == "jpeg" || resolvedFormat == "webp") {
                    put("output_compression", opts.outputCompression.coerceIn(0, 100))
                }
                put("moderation", resolvedModeration)
                if (isGptImage26) {
                    put("complexity", resolvedComplexity)
                }
            }

            val requestBody = jsonBody.toString().toRequestBody("application/json".toMediaTypeOrNull())

            val request = Request.Builder()
                .url(resolvedUrl)
                .withProxyAuth("Bearer", firebaseToken)
                .header("Content-Type", "application/json")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    throw IllegalStateException("OpenAI Error ${response.code}: ${BackendProxyClient.sanitizeForDisplay(bodyStr, customBaseUrl)}")
                }
                val responseJson = JSONObject(bodyStr)
                val collectedUrls = mutableListOf<String>()
                val urlKeys = listOf("url", "image_url", "imageUrl", "b64_json", "image", "uri")

                fun extractElement(elem: Any?) {
                    if (elem is String && elem.isNotBlank()) {
                        collectedUrls.add(elem.trim())
                    } else if (elem is JSONObject) {
                        for (key in urlKeys) {
                            val value = elem.optString(key)
                            if (!value.isNullOrBlank()) {
                                if (key == "b64_json" && !value.startsWith("data:")) {
                                    collectedUrls.add("data:image/$mimeSubtype;base64,${value.trim()}")
                                } else {
                                    collectedUrls.add(value.trim())
                                }
                                break
                            }
                        }
                    }
                }

                // 1. Try OpenAI standard "data" array
                val dataArray = responseJson.optJSONArray("data")
                if (dataArray != null && dataArray.length() > 0) {
                    for (i in 0 until dataArray.length()) {
                        extractElement(dataArray.opt(i))
                    }
                    if (collectedUrls.isNotEmpty()) return@withContext collectedUrls
                }

                // 1.1 Try "data" as a single JSON object (common in some custom gateways)
                val dataObj = responseJson.optJSONObject("data")
                if (dataObj != null) {
                    extractElement(dataObj)
                    if (collectedUrls.isNotEmpty()) return@withContext collectedUrls
                }

                // 2. Try root level keys (direct url/image representation)
                val rootKeys = listOf("url", "image_url", "imageUrl", "image", "uri")
                for (key in rootKeys) {
                    val value = responseJson.optString(key)
                    if (!value.isNullOrBlank()) {
                        return@withContext listOf(value.trim())
                    }
                }

                // 3. Try "images" array (popular on many proxy setups)
                val imagesArray = responseJson.optJSONArray("images")
                if (imagesArray != null && imagesArray.length() > 0) {
                    for (i in 0 until imagesArray.length()) {
                        extractElement(imagesArray.opt(i))
                    }
                    if (collectedUrls.isNotEmpty()) return@withContext collectedUrls
                }

                // 3.1 Try "images" as a single JSON object
                val imagesObj = responseJson.optJSONObject("images")
                if (imagesObj != null) {
                    extractElement(imagesObj)
                    if (collectedUrls.isNotEmpty()) return@withContext collectedUrls
                }

                // 3.2 Try "output" field structure (used by Replicate/RunPod translation proxies)
                val outputValue = responseJson.opt("output")
                if (outputValue != null) {
                    if (outputValue is String && outputValue.isNotBlank()) {
                        return@withContext listOf(outputValue.trim())
                    } else if (outputValue is JSONArray && outputValue.length() > 0) {
                        for (i in 0 until outputValue.length()) {
                            extractElement(outputValue.opt(i))
                        }
                        if (collectedUrls.isNotEmpty()) return@withContext collectedUrls
                    } else if (outputValue is JSONObject) {
                        extractElement(outputValue)
                        if (collectedUrls.isNotEmpty()) return@withContext collectedUrls
                    }
                }

                // 4. Failing all, build highly detailed exception
                val availableKeys = mutableListOf<String>()
                val keysIterator = responseJson.keys()
                while (keysIterator.hasNext()) {
                    availableKeys.add(keysIterator.next())
                }
                throw IllegalStateException("Could not find image URL/b64 in response. Available root keys: $availableKeys. Response: $bodyStr")
            }
        }
    }

    suspend fun generateOpenAiVideo(
        prompt: String,
        model: String,
        aspectRatio: String = "16:9",
        resolution: String = "1080p",
        duration: String = "5s",
        style: String = "",
        customApiKey: String? = null,
        customBaseUrl: String? = null,
        webhookUrl: String? = null,
        onLogMessage: (String) -> Unit = {}
    ): String {
        return withContext(Dispatchers.IO) {
            val firebaseToken = BackendProxyClient.getFirebaseIdToken()
            val resolvedUrl = BackendProxyClient.resolveEndpoint(customBaseUrl, "/v1/videos")

            val actualModelName = when (model.trim().lowercase()) {
                "sora 2", "sora-2" -> "sora-2"
                "sora 2 pro", "sora-2-pro", "sora 2 (25 tokens)", "sora 2 pro (125 tokens)", "sora 2 (25 credits)", "sora 2 pro (125 credits)" -> "sora-2-pro"
                else -> model.trim()
            }

            val secondsParam = duration.filter { it.isDigit() }.ifBlank { "8" }

            val styleDescription = when (style.trim().lowercase()) {
                "realistic drone" -> "shot from a commercial drone, high-altitude aerial view, sweeping pan, incredibly realistic landscape textures, 4k resolution, cinematic lighting"
                "cinematic 3d" -> "cinematic 3D scene, highly detailed CGI, volumetric lighting, photorealistic textures, dramatic depth of field, Octane render style"
                "cyberpunk neon" -> "cyberpunk retrofuturistic style, glowing neon lights, rain-slicked city streets, high contrast dark atmosphere, purple and cyan color grading, ultra-detailed textures"
                "anime epic" -> "epic anime cinematic visual style, gorgeous hand-drawn aesthetics, vibrant illustrative colors, dynamic backlighting, highly expressive movement, high-quality anime studio production"
                "vintage kodachrome 35mm" -> "shot on classic 35mm Kodachrome film, rich warm vintage colors, subtle film grain, nostalgic 1970s aesthetic, realistic soft analog lighting"
                "imax sci-fi" -> "ultra-wide IMAX cinematography, grand science fiction scale, majestic futuristic machinery, dramatic cosmic lighting, deep shadows, stellar VFX quality"
                "steampunk brass" -> "steampunk aesthetic, rich brass and copper details, atmospheric steam and smoke, intricate clockwork gears, warm amber light, Victorian era futuristic machinery"
                "fantasy unreal engine 5" -> "epic dark fantasy scene rendered in Unreal Engine 5, hyper-detailed ruins, ambient magical glow, realistic foliage, volumetric fog, lifelike textures, path tracing"
                "moody film noir" -> "film noir style, high-contrast monochrome black and white, dramatic chiascuro lighting, dark urban shadows, moody atmospheric fog, detective cinema aesthetic"
                "claymation stop-motion" -> "claymation, detailed stop-motion puppet style, clay texture, slightly choppy hand-crafted organic motion, playful and charmful miniatures"
                "water color aesthetic" -> "gorgeous watercolor art style, hand-painted textures, soft bleeding colors on textured paper, elegant fluid brush strokes, peaceful and artistic visual feel"
                "cosmic retrowave" -> "outrun retrowave synthwave aesthetic, horizontal laser grid, neon wireframe mountains, glowing wireframe wire, futuristic retro sunset, magenta and purple glowing colors"
                else -> if (style.isNotBlank()) "style of $style" else ""
            }
            val finalPrompt = if (styleDescription.isNotBlank()) {
                "$prompt, $styleDescription"
            } else {
                prompt
            }

            val resolvedSize = when {
                aspectRatio.trim().contains("x") -> aspectRatio.trim()
                aspectRatio.trim() == "16:9" -> "1024x576"
                aspectRatio.trim() == "9:16" -> "576x1024"
                aspectRatio.trim() == "21:9" -> "1024x440"
                aspectRatio.trim() == "1:1" -> "1024x1024"
                else -> "1024x576"
            }

            val postBody = JSONObject().apply {
                put("provider", "openai")
                put("model", actualModelName)
                put("prompt", finalPrompt)
                put("seconds", secondsParam)
                put("size", resolvedSize)
                if (!webhookUrl.isNullOrBlank()) {
                    put("webhook", webhookUrl.trim())
                    put("webhook_url", webhookUrl.trim())
                }
            }.toString()
            
            onLogMessage("> Starting generation via secure backend proxy...\n> Sending POST request to secure video endpoint...\n")

            val requestBody = postBody.toRequestBody("application/json".toMediaTypeOrNull())
            val request = Request.Builder()
                .url(resolvedUrl)
                .withProxyAuth("Bearer", firebaseToken)
                .header("Content-Type", "application/json")
                .post(requestBody)
                .build()

            var videoId = ""
            var status = ""
            
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    throw IllegalStateException("Start generation failed (HTTP ${response.code}): ${BackendProxyClient.sanitizeForDisplay(bodyStr, customBaseUrl)}")
                }
                
                val responseJson = JSONObject(bodyStr)
                videoId = responseJson.optString("id")
                    .ifBlank { responseJson.optString("task_id") }
                    .ifBlank { responseJson.optString("job_id") } ?: ""
                status = responseJson.optString("status")
                    .ifBlank { responseJson.optString("state") } ?: ""
                
                if (videoId.isBlank()) {
                    throw IllegalStateException("API did not return a valid video ID/job ID. Response: $bodyStr")
                }
                
                onLogMessage("> Start generation response received.\n> Saved videoId = \"$videoId\"\n> Initial Status: $status\n")
            }

            if (!webhookUrl.isNullOrBlank()) {
                onLogMessage("> Webhook [$webhookUrl] is registered. Bypassing local polling.\n")
                return@withContext "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4?webhook=registered&job_id=$videoId"
            }

            onLogMessage("> Generating video...\n> This may take 1-5 minutes.\n")

            var completed = false
            var elapsedSeconds = 0
            val maxWaitSeconds = 600 // 10 minutes timeout
            val pollUrl = "$resolvedUrl/$videoId"
            
            while (!completed && elapsedSeconds < maxWaitSeconds) {
                delay(10000L) // Poll every 10 seconds as requested
                elapsedSeconds += 10
                
                onLogMessage("> Polling status: GET /v1/videos/$videoId (elapsed: ${elapsedSeconds}s)...\n")
                
                val pollRequest = Request.Builder()
                    .url(pollUrl)
                    .withProxyAuth("Bearer", firebaseToken)
                    .header("Content-Type", "application/json")
                    .get()
                    .build()
                
                try {
                    client.newCall(pollRequest).execute().use { pollResponse ->
                        val pollBody = pollResponse.body?.string() ?: ""
                        if (pollResponse.isSuccessful) {
                            val pollJson = JSONObject(pollBody)
                            status = pollJson.optString("status")
                                .ifBlank { pollJson.optString("state") }
                                .lowercase().trim()
                            
                            onLogMessage("> Response: status is \"$status\"\n")
                            
                            if (status == "completed" || status == "succeeded" || status == "success") {
                                completed = true
                            } else if (status == "failed" || status == "error") {
                                throw IllegalStateException("Video generation failed at API side: $pollBody")
                            }
                        } else {
                            onLogMessage("> Poll HTTP failure (${pollResponse.code}), will retry...\n")
                        }
                    }
                } catch (e: Exception) {
                    if (e is IllegalStateException) throw e
                    onLogMessage("> Transient polling error: ${BackendProxyClient.sanitizeForDisplay(e.message.orEmpty(), customBaseUrl)}. Retrying...\n")
                }
            }
            
            if (!completed) {
                throw IllegalStateException("Video generation timed out after 600 seconds.")
            }

            val contentUrl = "$resolvedUrl/$videoId/content"
            onLogMessage("> Video completed! Calling content endpoint: GET /v1/videos/$videoId/content\n")
            onLogMessage("> Downloading MP4...\n")
            
            val contentRequest = Request.Builder()
                .url(contentUrl)
                .withProxyAuth("Bearer", firebaseToken)
                .get()
                .build()
                
            client.newCall(contentRequest).execute().use { contentResponse ->
                if (!contentResponse.isSuccessful) {
                    throw IllegalStateException("Failed to download video content. HTTP ${contentResponse.code}")
                }
                
                val contentType = contentResponse.header("Content-Type") ?: ""
                val bodyBytes = contentResponse.body?.bytes()
                if (bodyBytes == null || bodyBytes.isEmpty()) {
                    throw IllegalStateException("Content endpoint returned empty response body.")
                }
                
                var finalBytes = bodyBytes
                if (contentType.contains("application/json") || (bodyBytes.size < 2000 && String(bodyBytes).trim().startsWith("{"))) {
                    try {
                        val bodyStr = String(bodyBytes)
                        val contentJson = JSONObject(bodyStr)
                        val actualUrl = contentJson.optString("url")
                            .ifBlank { contentJson.optString("download_url") }
                            .ifBlank { contentJson.optString("video_url") }
                        if (!actualUrl.isNullOrBlank()) {
                            onLogMessage("> Nested download URL detected: $actualUrl\n")
                            val secondaryRequest = Request.Builder().url(actualUrl).get().build()
                            client.newCall(secondaryRequest).execute().use { secRes ->
                                if (secRes.isSuccessful) {
                                    finalBytes = secRes.body?.bytes() ?: bodyBytes
                                }
                            }
                        }
                    } catch (e: Exception) {
                        // ignore and use original bodyBytes
                    }
                }
                
                val cacheDir = com.example.AppContextProvider.context.cacheDir
                val outputFile = java.io.File(cacheDir, "sora_$videoId.mp4")
                java.io.FileOutputStream(outputFile).use { fos ->
                    fos.write(finalBytes)
                }
                
                onLogMessage("> Download completed successfully! Saved as local MP4.\n")
                return@withContext "file://${outputFile.absolutePath}"
            }
        }
    }

    suspend fun generateFalImage(
        prompt: String,
        endpointUrl: String = "fal-ai/flux/schnell",
        aspectRatio: String = "1:1",
        fluxSchnellInput: FluxSchnellInput? = null,
        fluxProV11Input: FluxProV11Input? = null,
        flux2FlexInput: Flux2FlexInput? = null,
        nanoBananaProInput: NanoBananaProInput? = null,
        nanoBanana21Input: NanoBanana21Input? = null,
        ideogramV2Input: IdeogramV2Input? = null,
        customApiKey: String? = null,
        customBaseUrl: String? = null
    ): String {
        return generateFalImages(
            prompt = prompt,
            endpointUrl = endpointUrl,
            aspectRatio = aspectRatio,
            fluxSchnellInput = fluxSchnellInput,
            fluxProV11Input = fluxProV11Input,
            flux2FlexInput = flux2FlexInput,
            nanoBananaProInput = nanoBananaProInput,
            nanoBanana21Input = nanoBanana21Input,
            ideogramV2Input = ideogramV2Input,
            customApiKey = customApiKey,
            customBaseUrl = customBaseUrl
        ).firstOrNull().orEmpty()
    }

    suspend fun generateFalImages(
        prompt: String,
        endpointUrl: String = "fal-ai/flux/schnell",
        aspectRatio: String = "1:1",
        fluxSchnellInput: FluxSchnellInput? = null,
        fluxProV11Input: FluxProV11Input? = null,
        flux2FlexInput: Flux2FlexInput? = null,
        nanoBananaProInput: NanoBananaProInput? = null,
        nanoBanana21Input: NanoBanana21Input? = null,
        ideogramV2Input: IdeogramV2Input? = null,
        customApiKey: String? = null,
        customBaseUrl: String? = null
    ): List<String> {
        return generateFalImagesWithMeta(
            prompt = prompt,
            endpointUrl = endpointUrl,
            aspectRatio = aspectRatio,
            fluxSchnellInput = fluxSchnellInput,
            fluxProV11Input = fluxProV11Input,
            flux2FlexInput = flux2FlexInput,
            nanoBananaProInput = nanoBananaProInput,
            nanoBanana21Input = nanoBanana21Input,
            ideogramV2Input = ideogramV2Input,
            customApiKey = customApiKey,
            customBaseUrl = customBaseUrl
        ).imageUrls
    }

    suspend fun generateFalImagesWithMeta(
        prompt: String,
        endpointUrl: String = "fal-ai/flux/schnell",
        aspectRatio: String = "1:1",
        fluxSchnellInput: FluxSchnellInput? = null,
        fluxProV11Input: FluxProV11Input? = null,
        flux2FlexInput: Flux2FlexInput? = null,
        nanoBananaProInput: NanoBananaProInput? = null,
        nanoBanana21Input: NanoBanana21Input? = null,
        ideogramV2Input: IdeogramV2Input? = null,
        customApiKey: String? = null,
        customBaseUrl: String? = null
    ): FalImageGenerationResult {
        return withContext(Dispatchers.IO) {
            val firebaseToken = BackendProxyClient.getFirebaseIdToken()
            val resolvedProxyUrl = BackendProxyClient.resolveEndpoint(customBaseUrl, "/api/image")

            val modelPath = endpointUrl.trim()
                .removePrefix("https://queue.fal.run/")
                .removePrefix("https://fal.run/")
                .substringBefore("?")
                .trim('/')
                .ifBlank { "fal-ai/flux/schnell" }

            val isFluxSchnell = modelPath == "fal-ai/flux/schnell"
            val isFluxProV11 = modelPath == "fal-ai/flux-pro/v1.1"
            val isFlux2Flex = modelPath == "fal-ai/flux-2-flex"
            val isNanoBananaPro = modelPath == "fal-ai/nano-banana-pro"
            val isNanoBanana21 = modelPath == "google/nano-banana-2.1" ||
                modelPath == "fal-ai/nano-banana-2.1" ||
                modelPath == "fal-ai/nano-banana-2"
            val isIdeogramV2 = modelPath == "fal-ai/ideogram/v2" ||
                modelPath == "ideogram-v2"

            val jsonBody = JSONObject().apply {
                put("provider", "fal")
                put("model", modelPath)
                put("prompt", prompt)
                if (isFluxSchnell) {
                    val opts = fluxSchnellInput ?: FluxSchnellInput()
                    put("num_inference_steps", opts.numInferenceSteps.coerceIn(1, 50))
                    if (opts.imageSize.equals("custom", ignoreCase = true)) {
                        put("image_size", JSONObject().apply {
                            put("width", opts.customWidth.coerceIn(256, 2048))
                            put("height", opts.customHeight.coerceIn(256, 2048))
                        })
                    } else {
                        val validEnum = opts.imageSize.trim().takeIf {
                            it in setOf(
                                "square_hd",
                                "square",
                                "portrait_4_3",
                                "portrait_16_9",
                                "landscape_4_3",
                                "landscape_16_9"
                            )
                        } ?: "landscape_4_3"
                        put("image_size", validEnum)
                    }
                    opts.seed?.let { put("seed", it) }
                    put("guidance_scale", opts.guidanceScale.coerceIn(0.0, 20.0))
                    put("sync_mode", opts.syncMode)
                    put("num_images", opts.numImages.coerceIn(1, 4))
                    put("enable_safety_checker", opts.enableSafetyChecker)
                    val safeFormat = if (opts.outputFormat.equals("png", ignoreCase = true)) "png" else "jpeg"
                    put("output_format", safeFormat)
                    val safeAcceleration = opts.acceleration.lowercase().takeIf {
                        it in setOf("none", "regular", "high")
                    } ?: "none"
                    put("acceleration", safeAcceleration)
                } else if (isFluxProV11) {
                    val opts = fluxProV11Input ?: FluxProV11Input()
                    if (opts.imageSize.equals("custom", ignoreCase = true)) {
                        put("image_size", JSONObject().apply {
                            put("width", opts.customWidth.coerceIn(256, 2048))
                            put("height", opts.customHeight.coerceIn(256, 2048))
                        })
                    } else {
                        val validEnum = opts.imageSize.trim().takeIf {
                            it in setOf(
                                "square_hd",
                                "square",
                                "portrait_4_3",
                                "portrait_16_9",
                                "landscape_4_3",
                                "landscape_16_9"
                            )
                        } ?: "landscape_4_3"
                        put("image_size", validEnum)
                    }
                    opts.seed?.let { put("seed", it) }
                    put("sync_mode", opts.syncMode)
                    put("num_images", opts.numImages.coerceIn(1, 4))
                    val safeFormat = if (opts.outputFormat.equals("png", ignoreCase = true)) "png" else "jpeg"
                    put("output_format", safeFormat)
                    val safeTolerance = opts.safetyTolerance.trim().takeIf {
                        it in setOf("1", "2", "3", "4", "5", "6")
                    } ?: "2"
                    put("safety_tolerance", safeTolerance)
                    put("enhance_prompt", opts.enhancePrompt)
                } else if (isFlux2Flex) {
                    val opts = flux2FlexInput ?: Flux2FlexInput()
                    if (opts.imageSize.equals("custom", ignoreCase = true)) {
                        put("image_size", JSONObject().apply {
                            put("width", opts.customWidth.coerceIn(256, 2048))
                            put("height", opts.customHeight.coerceIn(256, 2048))
                        })
                    } else {
                        val validEnum = opts.imageSize.trim().takeIf {
                            it in setOf(
                                "square_hd",
                                "square",
                                "portrait_4_3",
                                "portrait_16_9",
                                "landscape_4_3",
                                "landscape_16_9"
                            )
                        } ?: "landscape_4_3"
                        put("image_size", validEnum)
                    }
                    opts.seed?.let { put("seed", it) }
                    val safeTolerance = opts.safetyTolerance.trim().takeIf {
                        it in setOf("1", "2", "3", "4", "5")
                    } ?: "2"
                    put("safety_tolerance", safeTolerance)
                    put("enable_safety_checker", opts.enableSafetyChecker)
                    val safeFormat = if (opts.outputFormat.equals("png", ignoreCase = true)) "png" else "jpeg"
                    put("output_format", safeFormat)
                    put("sync_mode", opts.syncMode)
                    put("guidance_scale", opts.guidanceScale.coerceIn(0.0, 20.0))
                    put("num_inference_steps", opts.numInferenceSteps.coerceIn(1, 60))
                } else if (isNanoBananaPro) {
                    val opts = nanoBananaProInput ?: NanoBananaProInput()
                    put("num_images", opts.numImages.coerceIn(1, 4))
                    opts.seed?.let { put("seed", it) }
                    val validAspectRatios = setOf(
                        "auto", "21:9", "16:9", "3:2", "4:3", "5:4",
                        "1:1", "4:5", "3:4", "2:3", "9:16",
                        "4:1", "1:4", "8:1", "1:8"
                    )
                    val safeAspect = opts.aspectRatio.trim().takeIf { it in validAspectRatios } ?: "1:1"
                    put("aspect_ratio", safeAspect)

                    val safeFormat = opts.outputFormat.trim().lowercase().takeIf {
                        it in setOf("jpeg", "png", "webp")
                    } ?: "png"
                    put("output_format", safeFormat)

                    val safeTolerance = opts.safetyTolerance.trim().takeIf {
                        it in setOf("1", "2", "3", "4", "5", "6")
                    } ?: "4"
                    put("safety_tolerance", safeTolerance)

                    put("sync_mode", opts.syncMode)

                    if (opts.systemPrompt.isNotBlank()) {
                        put("system_prompt", opts.systemPrompt.trim())
                    }

                    val safeResolution = opts.resolution.trim().uppercase().takeIf {
                        it in setOf("1K", "2K", "4K")
                    } ?: "1K"
                    put("resolution", safeResolution)

                    put("limit_generations", opts.limitGenerations)
                    put("enable_web_search", opts.enableWebSearch)

                    if (opts.returnHistory) {
                        put("return_history", true)
                    }
                    if (opts.useHistory && opts.historyJson.isNotBlank()) {
                        try {
                            val historyArr = JSONArray(opts.historyJson.trim())
                            if (historyArr.length() > 0) {
                                put("history", historyArr)
                            }
                        } catch (_: Exception) {
                        }
                    }
                    if (opts.contextParts.isNotEmpty()) {
                        val contextArr = JSONArray()
                        var imageCount = 0
                        opts.contextParts.forEach { part ->
                            when (part.type) {
                                "text" -> if (part.text.isNotBlank()) {
                                    contextArr.put(JSONObject().apply {
                                        put("type", "text")
                                        put("text", part.text)
                                    })
                                }
                                "image" -> if (part.dataUri.isNotBlank() && imageCount < 14) {
                                    imageCount++
                                    contextArr.put(JSONObject().apply {
                                        put("type", "image")
                                        put("image_url", part.dataUri)
                                        if (part.mimeType.isNotBlank()) {
                                            put("mime_type", part.mimeType)
                                        }
                                    })
                                }
                                "document" -> if (part.dataUri.isNotBlank()) {
                                    contextArr.put(JSONObject().apply {
                                        put("type", "document")
                                        put("file_url", part.dataUri)
                                        put("mime_type", part.mimeType.ifBlank { "application/pdf" })
                                    })
                                }
                                "signature" -> if (part.thoughtSignature.isNotBlank()) {
                                    contextArr.put(JSONObject().apply {
                                        put("type", "signature")
                                        put("thought_signature", part.thoughtSignature)
                                    })
                                }
                            }
                        }
                        if (contextArr.length() > 0) {
                            put("context", contextArr)
                        }
                    }
                    opts.thinkingLevel?.trim()?.takeIf { it.equals("high", ignoreCase = true) }?.let {
                        put("thinking_level", "high")
                    }
                    opts.includeThoughts?.let {
                        put("include_thoughts", it)
                    }
                    opts.temperature?.let {
                        put("temperature", it.toDouble().coerceIn(0.0, 2.0))
                    }
                    opts.topP?.let {
                        put("top_p", it.toDouble().coerceIn(0.0, 1.0))
                    }
                    opts.maxOutputTokens?.takeIf { it > 0 }?.let {
                        put("max_output_tokens", it)
                    }
                } else if (isNanoBanana21) {
                    val opts = nanoBanana21Input ?: NanoBanana21Input()
                    put("num_images", opts.numImages.coerceIn(1, 4))
                    opts.seed?.let { put("seed", it) }
                    val validAspectRatios = setOf(
                        "auto", "21:9", "16:9", "3:2", "4:3", "5:4",
                        "1:1", "4:5", "3:4", "2:3", "9:16",
                        "4:1", "1:4", "8:1", "1:8"
                    )
                    val safeAspect = opts.aspectRatio.trim().takeIf { it in validAspectRatios } ?: "auto"
                    put("aspect_ratio", safeAspect)

                    val safeFormat = opts.outputFormat.trim().lowercase().takeIf {
                        it in setOf("jpeg", "png", "webp")
                    } ?: "png"
                    put("output_format", safeFormat)

                    val safeTolerance = opts.safetyTolerance.trim().takeIf {
                        it in setOf("1", "2", "3", "4", "5", "6")
                    } ?: "4"
                    put("safety_tolerance", safeTolerance)

                    put("sync_mode", opts.syncMode)

                    if (opts.systemPrompt.isNotBlank()) {
                        put("system_prompt", opts.systemPrompt.trim())
                    }

                    val safeResolution = opts.resolution.trim().uppercase().takeIf {
                        it in setOf("1K", "2K", "4K")
                    } ?: "1K"
                    put("resolution", safeResolution)

                    put("limit_generations", opts.limitGenerations)
                    put("enable_web_search", opts.enableWebSearch)

                    val safeThinking = opts.thinkingLevel.trim().lowercase().takeIf {
                        it in setOf("minimal", "medium", "high")
                    } ?: "medium"
                    put("thinking_level", safeThinking)
                } else if (isIdeogramV2) {
                    val opts = ideogramV2Input ?: IdeogramV2Input()
                    val validAspectRatios = setOf(
                        "10:16", "16:10", "9:16", "16:9", "4:3", "3:4", "1:1", "1:3", "3:1", "3:2", "2:3"
                    )
                    val safeAspect = opts.aspectRatio.trim().takeIf { it in validAspectRatios } ?: "1:1"
                    put("aspect_ratio", safeAspect)
                    put("enable_prompt_expansion", opts.enablePromptExpansion)
                    opts.seed?.let { put("seed", it) }
                    val validStyles = setOf("auto", "general", "realistic", "design", "render_3D", "anime")
                    val safeStyle = opts.style.trim().takeIf { it in validStyles } ?: "auto"
                    put("style", safeStyle)
                    put("sync_mode", opts.syncMode)
                    put("enable_safety_checker", opts.enableSafetyChecker)
                    if (opts.negativePrompt.isNotBlank()) {
                        put("negative_prompt", opts.negativePrompt.trim())
                    }
                } else {
                    val resolvedImageSize = when (aspectRatio.trim()) {
                        "16:9" -> "16:9"
                        "9:16" -> "9:16"
                        "3:2", "1536:1024" -> "3:2"
                        "2:3", "1024:1536" -> "2:3"
                        "4:5" -> "4:5"
                        "21:9" -> "21:9"
                        "9:21" -> "9:21"
                        else -> "square_hd"
                    }
                    put("image_size", resolvedImageSize)
                    put("sync_mode", true)
                }
            }

            val requestBody = jsonBody.toString().toRequestBody("application/json".toMediaTypeOrNull())

            val request = Request.Builder()
                .url(resolvedProxyUrl)
                .withProxyAuth("Key", firebaseToken)
                .header("Content-Type", "application/json")
                .post(requestBody)
                .build()

            fun extractImageUrls(json: JSONObject): List<String> {
                val urls = mutableListOf<String>()
                val imagesArray = json.optJSONArray("images")
                if (imagesArray != null) {
                    for (idx in 0 until imagesArray.length()) {
                        val u = imagesArray.optJSONObject(idx)?.optString("url").orEmpty()
                        if (u.isNotBlank()) urls.add(u)
                    }
                }
                if (urls.isEmpty()) {
                    val directUrl = json.optString("url").ifBlank { json.optString("image_url") }
                    if (directUrl.isNotBlank()) urls.add(directUrl)
                }
                return urls
            }

            fun extractMetaResult(json: JSONObject, urls: List<String>): FalImageGenerationResult {
                val description = json.optString("description").trim()
                val historyArr = json.optJSONArray("history")
                val historyStr = if (historyArr != null && historyArr.length() > 0) historyArr.toString() else ""
                return FalImageGenerationResult(
                    imageUrls = urls,
                    description = description,
                    historyJson = historyStr
                )
            }

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    throw IllegalStateException("Fal.ai Proxy Error ${response.code}: ${BackendProxyClient.sanitizeForDisplay(bodyStr, customBaseUrl)}")
                }
                val responseJson = JSONObject(bodyStr)

                // If the response yielded immediate image data, return all URLs + metadata
                val immediateUrls = extractImageUrls(responseJson)
                if (immediateUrls.isNotEmpty()) {
                    return@withContext extractMetaResult(responseJson, immediateUrls)
                }

                // If immediate results are not present but queue details are provided, poll via backend proxy
                val statusUrl = responseJson.optString("status_url")
                val responseUrl = responseJson.optString("response_url")

                if (statusUrl.isNotBlank() && responseUrl.isNotBlank()) {
                    var completed = false
                    var attempts = 0
                    val maxAttempts = 60 // Wait up to 60 seconds

                    while (!completed && attempts < maxAttempts) {
                        delay(1000)
                        attempts++

                        val pollStatusUrl = "$resolvedProxyUrl?statusUrl=" + java.net.URLEncoder.encode(statusUrl, "UTF-8")
                        val statusRequest = Request.Builder()
                            .url(pollStatusUrl)
                            .withProxyAuth("Key", firebaseToken)
                            .get()
                            .build()

                        client.newCall(statusRequest).execute().use { statusResponse ->
                            if (statusResponse.isSuccessful) {
                                val statusBody = statusResponse.body?.string() ?: ""
                                val statusJson = JSONObject(statusBody)
                                val status = statusJson.optString("status")
                                if (status == "COMPLETED") {
                                    completed = true
                                } else if (status == "FAILED") {
                                    throw IllegalStateException("Fal.ai Queue Job Failed: ${BackendProxyClient.sanitizeForDisplay(statusBody, customBaseUrl)}")
                                }
                            }
                        }
                    }

                    if (completed) {
                        val pollResultUrl = "$resolvedProxyUrl?statusUrl=" + java.net.URLEncoder.encode(responseUrl, "UTF-8")
                        val resultRequest = Request.Builder()
                            .url(pollResultUrl)
                            .withProxyAuth("Key", firebaseToken)
                            .get()
                            .build()

                        client.newCall(resultRequest).execute().use { resultResponse ->
                            val resultBody = resultResponse.body?.string() ?: ""
                            if (!resultResponse.isSuccessful) {
                                throw IllegalStateException("Failed to fetch final Fal.ai results: ${BackendProxyClient.sanitizeForDisplay(resultBody, customBaseUrl)}")
                            }
                            val resultJson = JSONObject(resultBody)
                            val finalUrls = extractImageUrls(resultJson)
                            if (finalUrls.isNotEmpty()) {
                                return@withContext extractMetaResult(resultJson, finalUrls)
                            } else {
                                throw IllegalStateException("No images found in completed Fal.ai response: ${BackendProxyClient.sanitizeForDisplay(resultBody, customBaseUrl)}")
                            }
                        }
                    } else {
                        throw IllegalStateException("Fal.ai Generation timed out after 60 seconds.")
                    }
                } else {
                    throw IllegalStateException("No image generated by Fal.ai. Response: ${BackendProxyClient.sanitizeForDisplay(bodyStr, customBaseUrl)}")
                }
            }
        }
    }

    suspend fun generateStabilityImage(
        prompt: String,
        model: String = "core",
        aspectRatio: String = "1024:1024",
        customApiKey: String? = null,
        customBaseUrl: String? = null
    ): String {
        return withContext(Dispatchers.IO) {
            val firebaseToken = BackendProxyClient.getFirebaseIdToken()
            val resolvedProxyUrl = BackendProxyClient.resolveEndpoint(customBaseUrl, "/api/image")

            // Resolve endpoint based on model selection
            val modelLower = model.lowercase()
            val endpointPath = when {
                modelLower.startsWith("sd3") || modelLower.contains("stable") -> "sd3"
                modelLower == "ultra" -> "ultra"
                else -> "core"
            }

            // Map aspect ratio string to Stability AI expected values ("1:1", "16:9", "21:9", "3:2", "2:3", "4:5", "5:4", "9:16", "9:21")
            val resolvedAspectRatio = when (aspectRatio.trim()) {
                "1536:1024" -> "3:2"
                "1024:1536" -> "2:3"
                "16:9" -> "16:9"
                "9:16" -> "9:16"
                "21:9" -> "21:9"
                "9:21" -> "9:21"
                "3:2" -> "3:2"
                "2:3" -> "2:3"
                "4:5" -> "4:5"
                "5:4" -> "5:4"
                "1:1" -> "1:1"
                else -> {
                    if (aspectRatio.contains(":")) {
                        val parts = aspectRatio.split(":")
                        if (parts.size == 2) {
                            val w = parts[0].toIntOrNull() ?: 1024
                            val h = parts[1].toIntOrNull() ?: 1024
                            if (w > h) "3:2" else if (h > w) "2:3" else "1:1"
                        } else {
                            "1:1"
                        }
                    } else {
                        "1:1"
                    }
                }
            }

            val stabilityModel = if (endpointPath == "sd3") {
                when {
                    modelLower.contains("sd3-turbo") -> "sd3-turbo"
                    modelLower.contains("sd3-medium") -> "sd3-medium"
                    modelLower.contains("sd3-large-turbo") -> "sd3-large-turbo"
                    modelLower.contains("sd3-large") -> "sd3-large"
                    modelLower.contains("sd3.5-large-turbo") -> "sd3.5-large-turbo"
                    modelLower.contains("sd3.5-large") -> "sd3.5-large"
                    modelLower.contains("sd3.5-medium") -> "sd3.5-medium"
                    else -> "sd3-large"
                }
            } else {
                endpointPath
            }

            val jsonBody = JSONObject().apply {
                put("provider", "stability")
                put("endpoint", endpointPath)
                put("model", stabilityModel)
                put("prompt", prompt)
                put("output_format", "png")
                put("aspect_ratio", resolvedAspectRatio)
                if (endpointPath == "sd3") {
                    put("mode", "text-to-image")
                }
            }

            val requestBody = jsonBody.toString().toRequestBody("application/json".toMediaTypeOrNull())

            val request = Request.Builder()
                .url(resolvedProxyUrl)
                .withProxyAuth("Bearer", firebaseToken)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (!response.isSuccessful) {
                    val bodyStr = response.body?.string() ?: ""
                    throw IllegalStateException("Stability AI Proxy Error ${response.code}: ${BackendProxyClient.sanitizeForDisplay(bodyStr, customBaseUrl)}")
                }

                if (contentType.startsWith("image/")) {
                    val bytes = response.body?.bytes()
                        ?: throw IllegalStateException("Stability AI returned an empty image body.")
                    val cacheDir = com.example.AppContextProvider.context.cacheDir
                    val file = java.io.File(cacheDir, "stability_img_${System.currentTimeMillis()}_${java.util.UUID.randomUUID()}.png")
                    java.io.FileOutputStream(file).use { out ->
                        out.write(bytes)
                    }
                    return@withContext "file://${file.absolutePath}"
                }

                val bodyStr = response.body?.string() ?: ""
                val responseJson = JSONObject(bodyStr)
                val base64ImageBytes = responseJson.optString("image", "")
                    .ifBlank { responseJson.optString("b64_json", "") }
                if (base64ImageBytes.isNotBlank()) {
                    val cleanB64 = base64ImageBytes.substringAfter("base64,", base64ImageBytes)
                    val bytes = android.util.Base64.decode(cleanB64, android.util.Base64.DEFAULT)
                    val cacheDir = com.example.AppContextProvider.context.cacheDir
                    val file = java.io.File(cacheDir, "stability_img_${System.currentTimeMillis()}_${java.util.UUID.randomUUID()}.png")
                    java.io.FileOutputStream(file).use { out ->
                        out.write(bytes)
                    }
                    return@withContext "file://${file.absolutePath}"
                }

                val directUrl = responseJson.optString("url")
                    .ifBlank { responseJson.optString("image_url") }
                    .ifBlank { responseJson.optJSONArray("images")?.optJSONObject(0)?.optString("url").orEmpty() }
                    .ifBlank { responseJson.optJSONArray("data")?.optJSONObject(0)?.optString("url").orEmpty() }
                if (directUrl.isNotBlank()) {
                    return@withContext directUrl
                }

                throw IllegalStateException("No image returned by Stability AI. Response: $bodyStr")
            }
        }
    }

    suspend fun downloadFile(urlStr: String, destinationFile: java.io.File): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                if (urlStr.startsWith("data:", ignoreCase = true)) {
                    val cleanB64 = urlStr.substringAfter("base64,", "")
                    if (cleanB64.isBlank()) return@withContext false
                    val decoded = android.util.Base64.decode(cleanB64, android.util.Base64.DEFAULT)
                    destinationFile.parentFile?.mkdirs()
                    destinationFile.writeBytes(decoded)
                    return@withContext true
                }
                if (urlStr.startsWith("file://")) {
                    val srcPath = android.net.Uri.parse(urlStr).path ?: return@withContext false
                    val srcFile = java.io.File(srcPath)
                    if (!srcFile.exists()) return@withContext false
                    destinationFile.parentFile?.mkdirs()
                    if (srcFile.canonicalPath != destinationFile.canonicalPath) {
                        srcFile.inputStream().use { input ->
                            destinationFile.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                    }
                    return@withContext true
                }
                val request = Request.Builder()
                    .url(urlStr)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        android.util.Log.e("ChatRepository", "downloadFile failed: HTTP ${response.code}")
                        return@withContext false
                    }
                    val body = response.body ?: return@withContext false
                    destinationFile.parentFile?.mkdirs()
                    destinationFile.outputStream().use { output ->
                        body.byteStream().use { input ->
                            input.copyTo(output)
                        }
                    }
                    true
                }
            } catch (e: Exception) {
                android.util.Log.e("ChatRepository", "downloadFile Exception: ${e.message}", e)
                false
            }
        }
    }

    private fun resolveImageToDataUrlOrKeep(imageUrl: String): String {
        if (imageUrl.startsWith("content://") || imageUrl.startsWith("file://")) {
            try {
                val context = com.example.AppContextProvider.context
                val uri = android.net.Uri.parse(imageUrl)
                val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    val bytes = inputStream.readBytes()
                    val base64Str = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                    return "data:$mimeType;base64,$base64Str"
                }
            } catch (e: Exception) {
                android.util.Log.e("ChatRepository", "resolveImageToDataUrlOrKeep Error", e)
            }
        }
        return imageUrl
    }

    private fun resolveAudioToDataUrlOrKeep(audioUrl: String, maxBytes: Long = 15L * 1024L * 1024L): String {
        if (audioUrl.startsWith("content://") || audioUrl.startsWith("file://")) {
            val context = com.example.AppContextProvider.context
            val uri = android.net.Uri.parse(audioUrl)
            val mimeType = context.contentResolver.getType(uri) ?: "audio/mpeg"
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                val bytes = inputStream.readBytes()
                if (bytes.size.toLong() > maxBytes) {
                    throw IllegalArgumentException("Audio file exceeds maximum ${(maxBytes / (1024 * 1024))} MB limit.")
                }
                val base64Str = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                return "data:$mimeType;base64,$base64Str"
            } ?: throw IllegalStateException("Unable to read selected audio file.")
        }
        return audioUrl
    }

    private fun saveBase64VideoDataUriToFile(rawVideoOrDataUri: String): String {
        val cleanB64 = if (rawVideoOrDataUri.startsWith("data:", ignoreCase = true)) {
            rawVideoOrDataUri.substringAfter("base64,", "")
        } else {
            rawVideoOrDataUri
        }
        if (cleanB64.isBlank()) {
            throw IllegalStateException("Empty base64 video payload received.")
        }
        val bytes = android.util.Base64.decode(cleanB64, android.util.Base64.DEFAULT)
        val videosDir = java.io.File(com.example.AppContextProvider.context.filesDir, "generated_videos")
        if (!videosDir.exists()) {
            videosDir.mkdirs()
        }
        val outFile = java.io.File(
            videosDir,
            "minimax_h3_${System.currentTimeMillis()}_${java.util.UUID.randomUUID()}.mp4"
        )
        outFile.writeBytes(bytes)
        return "file://${outFile.absolutePath}"
    }

    private fun extractVideoOutputUrlOrSaveBase64(json: JSONObject): String? {
        val videoObj = json.optJSONObject("video")
        val candidateUrl = videoObj?.optString("url")
            ?.ifBlank { videoObj.optString("data") }
            ?.ifBlank { json.optString("video_url") }
            ?.ifBlank { json.optString("url") }
            ?: json.optString("video_url").ifBlank { json.optString("url") }
        if (candidateUrl.isNotBlank()) {
            return if (candidateUrl.startsWith("data:", ignoreCase = true)) {
                saveBase64VideoDataUriToFile(candidateUrl)
            } else {
                candidateUrl
            }
        }
        val b64Fallback = json.optString("video_base64")
            .ifBlank { json.optString("b64_video") }
            .ifBlank { json.optString("data") }
        if (b64Fallback.isNotBlank() && !b64Fallback.startsWith("{")) {
            return saveBase64VideoDataUriToFile(b64Fallback)
        }
        return null
    }

    suspend fun generateFalVideo(
        prompt: String,
        imageUrl: String?,
        mode: String,
        aspectRatio: String,
        duration: String,
        model: String,
        resolution: String = "720p",
        generateAudio: Boolean = true,
        customApiKey: String? = null,
        negativePrompt: String = "blur, distort, and low quality",
        cfgScale: Float = 0.5f,
        shotType: String = "customize",
        multiPromptJson: String? = null,
        seed: Int? = null,
        enhancePrompt: Boolean = true,
        autoFix: Boolean = true,
        safetyTolerance: Int = 4,
        endImageUrl: String? = null,
        elementsJson: String? = null,
        voiceIds: List<String>? = null,
        startImageUrl: String? = null,
        bitrateMode: String = "standard",
        endUserId: String = "aistudio-user-default",
        pixverseMultiClip: Boolean = false,
        pixverseThinkingType: String = "auto",
        style: String = "",
        lumaLoop: Boolean = false,
        lumaHdr: Boolean = false,
        lumaExrExport: Boolean = false,
        lumaKeyframes: List<String> = emptyList(),
        lumaKeyframeIndexes: List<Int> = emptyList(),
        lumaEnableSafetyChecker: Boolean = true,
        soraDeleteVideo: Boolean = true,
        soraModelSnapshot: String = "sora-2",
        soraDetectAndBlockIp: Boolean = false,
        soraCharacterIds: List<String>? = null,
        alibabaAudioUrl: String? = null,
        alibabaMultiShots: Boolean = true,
        alibabaVideoUrl: String? = null,
        alibabaEnableThinking: Boolean = false,
        hunyuanInferenceSteps: Int = 28,
        hunyuanFrames: Int = 121,
        referenceImageUrls: List<String> = emptyList(),
        seedanceCodec: String = "auto",
        seedanceOutputFormat: String = "mp4",
        seedanceReturnLastFrame: Boolean = false,
        seedanceDraft: Boolean = false,
        minimaxPromptExpansionMode: String = "balanced",
        minimaxSyncMode: Boolean = false,
        minimaxTargetAudioUrl: String? = null,
        minimaxLorasJson: String? = null,
        heygenVoice: String = "",
        heygenTalkingStyle: String = "stable",
        heygenExpression: String = "",
        heygenCaption: Boolean = false,
        heygenMotionExpressiveness: String = "default",
        heygenPromptEnhancement: String = "quality",
        ltxFps: Int = 25,
        ltxCameraMotion: String = "none",
        ltxNumFrames: Int = 121,
        ltxLorasJson: String? = null,
        customBaseUrl: String? = null,
        onLogMessage: (String) -> Unit = {}
    ): String {
        return withContext(Dispatchers.IO) {
            val firebaseToken = BackendProxyClient.getFirebaseIdToken()
            val resolvedProxyUrl = BackendProxyClient.resolveEndpoint(customBaseUrl, "/api/video")

            val actualModel = if (model.lowercase().trim().startsWith("fal-ai/")) {
                model.trim()
            } else {
                when (model.lowercase().trim()) {
                    "veo3" -> "fal-ai/veo3"
                    "veo3-fast" -> "fal-ai/veo3/fast"
                    "veo3.1" -> "fal-ai/veo3.1"
                    "veed" -> "fal-ai/veed"
                    "kling" -> "fal-ai/kling"
                    "kling-video" -> "fal-ai/kling-video"
                    "luma-dream-machine" -> "fal-ai/luma-dream-machine"
                    "luma/agent/ray/v3.2/text-to-video" -> "fal-ai/luma/agent/ray/v3.2/text-to-video"
                    "luma/agent/ray/v3.2/image-to-video" -> "fal-ai/luma/agent/ray/v3.2/image-to-video"
                    "minimax" -> "fal-ai/minimax"
                    "haiper" -> "fal-ai/haiper"
                    "xai/grok-imagine-video/text-to-video" -> "fal-ai/xai/grok-imagine-video/text-to-video"
                    "xai/grok-imagine-video/image-to-video" -> "fal-ai/xai/grok-imagine-video/image-to-video"
                    "xai/grok-imagine-video/v1.5/image-to-video" -> "fal-ai/xai/grok-imagine-video/v1.5/image-to-video"
                    "xai/grok-imagine-video/v1.5/reference-to-video" -> "fal-ai/xai/grok-imagine-video/v1.5/reference-to-video"
                    "xai/grok-imagine-video/reference-to-video" -> "fal-ai/xai/grok-imagine-video/reference-to-video"
                    "klingv21" -> "fal-ai/kling/v2.1/image-to-video"
                    "klingimage" -> "fal-ai/kling/v1.6/image-to-video"
                    "kling v2.6 standard" -> "fal-ai/kling/v2.6/standard"
                    "kling v2.6 pro" -> "fal-ai/kling-video/v2.6/pro/text-to-video"
                    "kling v3 standard" -> "fal-ai/kling-video/v3/standard/text-to-video"
                    "kling v3 pro" -> "fal-ai/kling-video/v3/pro/text-to-video"
                    "fal-ai/kling-video/o3/4k/text-to-video" -> "fal-ai/kling-video/o3/4k/text-to-video"
                    "fal-ai/kling-video/o3/4k/reference-to-video", "kling o3 4k reference" -> "fal-ai/kling-video/o3/4k/reference-to-video"
                    "fal-ai/kling-video/o3/standard/text-to-video" -> "fal-ai/kling-video/o3/standard/text-to-video"
                    "fal-ai/kling-video/o3/standard/image-to-video" -> "fal-ai/kling-video/o3/standard/image-to-video"
                    "fal-ai/kling-video/o3/standard/reference-to-video", "kling o3 standard reference" -> "fal-ai/kling-video/o3/standard/reference-to-video"
                    "fal-ai/kling-video/o3/pro/text-to-video" -> "fal-ai/kling-video/o3/pro/text-to-video"
                    "fal-ai/kling-video/o3/pro/image-to-video" -> "fal-ai/kling-video/o3/pro/image-to-video"
                    "fal-ai/kling-video/o3/pro/reference-to-video", "kling o3 pro reference" -> "fal-ai/kling-video/o3/pro/reference-to-video"
                    "fal-ai/kling-video/v3/4k/text-to-video" -> "fal-ai/kling-video/v3/4k/text-to-video"
                    "fal-ai/kling-video/v3/4k/image-to-video" -> "fal-ai/kling-video/v3/4k/image-to-video"
                    "kling-video/v3/turbo/pro/text-to-video" -> "fal-ai/kling-video/v3/turbo/pro/text-to-video"
                    "kling-video/v3/turbo/standard/text-to-video" -> "fal-ai/kling-video/v3/turbo/standard/text-to-video"
                    "kling-2.5-turbo/pro/text-to-video" -> "fal-ai/kling-video/v2.5-turbo/pro/text-to-video"
                    "kling-2.5-turbo/standard/image-to-video" -> "fal-ai/kling-2.5-turbo/standard/image-to-video"
                    "kling/v4/flash/text-to-video" -> "kling/v4/flash/text-to-video"
                    "kling/v4/flash/image-to-video" -> "kling/v4/flash/image-to-video"
                    "v4 flash", "kling v4 flash" -> if (mode == "Text to Video") "kling/v4/flash/text-to-video" else "kling/v4/flash/image-to-video"
                    "kling/v4/text-to-video" -> "kling/v4/text-to-video"
                    "kling/v4/image-to-video" -> "kling/v4/image-to-video"
                    "kling v4" -> if (mode == "Text to Video") "kling/v4/text-to-video" else "kling/v4/image-to-video"
                    "fal-ai/kling-video/o1/image-to-video", "kling o1" -> "fal-ai/kling-video/o1/image-to-video"
                    "fal-ai/kling-video/o1/standard/image-to-video", "kling o1 standard" -> "fal-ai/kling-video/o1/standard/image-to-video"
                    "fal-ai/kling-video/o1/reference-to-video", "kling o1 reference" -> "fal-ai/kling-video/o1/reference-to-video"
                    "fal-ai/kling-video/o1/standard/reference-to-video", "kling o1 standard reference" -> "fal-ai/kling-video/o1/standard/reference-to-video"
                    "fal-ai/kling-video/ai-avatar/v2/standard", "kling avatar v2 standard" -> "fal-ai/kling-video/ai-avatar/v2/standard"
                    "fal-ai/kling-video/ai-avatar/v2/pro", "kling avatar v2 pro" -> "fal-ai/kling-video/ai-avatar/v2/pro"
                    "fal-ai/kling-video/v1/standard/ai-avatar", "kling avatar v1 standard" -> "fal-ai/kling-video/v1/standard/ai-avatar"
                    "fal-ai/kling-video/v1/pro/ai-avatar", "kling avatar v1 pro" -> "fal-ai/kling-video/v1/pro/ai-avatar"
                    "sora 2" -> "fal-ai/sora-2"
                    "sora 2 pro" -> "fal-ai/sora-2-pro"
                    "bytedance/seedance-2.5/flash/text-to-video" -> "bytedance/seedance-2.5/flash/text-to-video"
                    "bytedance/seedance-2.5/flash/image-to-video" -> "bytedance/seedance-2.5/flash/image-to-video"
                    "bytedance/seedance-2.5/us/text-to-video" -> "bytedance/seedance-2.5/us/text-to-video"
                    "bytedance/seedance-2.5/us/image-to-video" -> "bytedance/seedance-2.5/us/image-to-video"
                    "bytedance/seedance-2.0/fast/text-to-video" -> "bytedance/seedance-2.0/fast/text-to-video"
                    "bytedance/seedance-2.0/fast/image-to-video" -> "bytedance/seedance-2.0/fast/image-to-video"
                    "bytedance/seedance-2.0/us/text-to-video" -> "bytedance/seedance-2.0/us/text-to-video"
                    "bytedance/seedance-2.0/us/image-to-video" -> "bytedance/seedance-2.0/us/image-to-video"
                    "minimax/h3/text-to-video", "h3" -> "minimax/h3/text-to-video"
                    "minimax/h3/text-to-video/lora", "h3 lora" -> "minimax/h3/text-to-video/lora"
                    "minimax/h3/image-to-video" -> "minimax/h3/image-to-video"
                    "minimax/h3/image-to-video/lora" -> "minimax/h3/image-to-video/lora"
                    "heygen/avatar-6/turbo/image-to-video" -> "heygen/avatar-6/turbo/image-to-video"
                    "heygen/avatar-6/image-to-video" -> "heygen/avatar-6/image-to-video"
                    "heygen/heygen-video/image-to-video" -> "heygen/heygen-video/image-to-video"
                    "fal-ai/heygen/avatar4/image-to-video" -> "fal-ai/heygen/avatar4/image-to-video"
                    "lightricks/ltx-2.5/text-to-video/pro" -> "lightricks/ltx-2.5/text-to-video/pro"
                    "lightricks/ltx-2.5/text-to-video/fast" -> "lightricks/ltx-2.5/text-to-video/fast"
                    else -> {
                        if (model.contains("/")) "fal-ai/$model" else "fal-ai/veo3.1/lite"
                    }
                }
            }

            if (actualModel.startsWith("fal-ai/veo3") || actualModel.contains("veo3")) {
                val client = FalVeo3Client()
                return@withContext client.generateVideoAsync(
                    prompt = prompt,
                    imageUrl = imageUrl,
                    mode = mode,
                    aspectRatio = aspectRatio,
                    duration = duration,
                    resolution = resolution,
                    generateAudio = generateAudio,
                    model = actualModel,
                    customApiKey = null,
                    seed = seed,
                    autoFix = autoFix,
                    enhancePrompt = enhancePrompt,
                    negativePrompt = negativePrompt,
                    safetyTolerance = safetyTolerance,
                    proxyUrl = resolvedProxyUrl,
                    onLog = onLogMessage
                )
            }

            if (actualModel.contains("kling")) {
                val client = FalKlingQueueClient()
                return@withContext client.generateVideoAsync(
                    prompt = prompt,
                    imageUrl = imageUrl,
                    mode = mode,
                    aspectRatio = aspectRatio,
                    duration = duration,
                    modelId = actualModel,
                    customApiKey = null,
                    negativePrompt = negativePrompt,
                    cfgScale = cfgScale,
                    generateAudio = generateAudio,
                    shotType = shotType,
                    multiPromptJson = multiPromptJson,
                    endImageUrl = endImageUrl,
                    elementsJson = elementsJson,
                    voiceIds = voiceIds,
                    startImageUrl = startImageUrl,
                    resolution = resolution,
                    hdr = lumaHdr,
                    middleImageUrls = referenceImageUrls,
                    enableSafetyChecker = autoFix,
                    audioUrl = alibabaAudioUrl,
                    proxyUrl = resolvedProxyUrl,
                    onLogMessage = onLogMessage
                )
            }

            val isImageToVideo = mode == "Image to Video" && !imageUrl.isNullOrBlank()
            val resolvedFalModelId = when {
                actualModel.lowercase().trim().contains("happy-horse/v1.1/reference-to-video") ->
                    "alibaba/happy-horse/v1.1/reference-to-video"
                actualModel.lowercase().trim().contains("happy-horse/reference-to-video") ->
                    "alibaba/happy-horse/reference-to-video"
                actualModel.lowercase().trim().contains("happy-horse/v1.1/image-to-video") ->
                    "alibaba/happy-horse/v1.1/image-to-video"
                actualModel.lowercase().trim().contains("happy-horse/v1.1") ->
                    if (isImageToVideo) "alibaba/happy-horse/v1.1/image-to-video" else "alibaba/happy-horse/v1.1/text-to-video"
                actualModel.lowercase().trim().contains("happy-horse") ->
                    if (isImageToVideo) "alibaba/happy-horse/image-to-video" else "alibaba/happy-horse/text-to-video"
                actualModel.lowercase().trim().contains("wan-3.0-prime/image-to-video") ->
                    "alibaba/wan-3.0-prime/image-to-video"
                actualModel.lowercase().trim().contains("wan-3.0-prime") ->
                    if (isImageToVideo) "alibaba/wan-3.0-prime/image-to-video" else "alibaba/wan-3.0-prime/text-to-video"
                actualModel.lowercase().trim().contains("wan-3.0/image-to-video") ->
                    "alibaba/wan-3.0/image-to-video"
                actualModel.lowercase().trim().contains("wan-3.0") ->
                    if (isImageToVideo) "alibaba/wan-3.0/image-to-video" else "alibaba/wan-3.0/text-to-video"
                actualModel.lowercase().trim().contains("sora-2-pro") ->
                    if (isImageToVideo) "fal-ai/sora-2/image-to-video/pro" else "fal-ai/sora-2/text-to-video/pro"
                actualModel.lowercase().trim().contains("sora-2") ->
                    if (isImageToVideo) "fal-ai/sora-2/image-to-video" else "fal-ai/sora-2/text-to-video"
                actualModel.contains("pixverse") -> actualModel
                else -> actualModel
            }

            onLogMessage("> Preparing FalAI request body...\n")
            
            val isHunyuan15 = actualModel.contains("hunyuan-video-v1.5")
            val isByteDance = actualModel.contains("bytedance")
            val isPixVerse = actualModel.contains("pixverse")
            val isGrokImagine = actualModel.contains("grok-imagine-video")
            val isLumaRay = actualModel.contains("luma/agent/ray") || actualModel.contains("luma-dream-machine")
            val isAlibaba = actualModel.contains("happy-horse") || actualModel.contains("wan-3.0")
            val isSora2 = actualModel.lowercase().trim().contains("sora-2")
            val isMinimaxH3 = actualModel.equals("minimax/h3/text-to-video", ignoreCase = true) ||
                actualModel.equals("minimax/h3/text-to-video/lora", ignoreCase = true) ||
                actualModel.equals("minimax/h3/image-to-video", ignoreCase = true) ||
                actualModel.equals("minimax/h3/image-to-video/lora", ignoreCase = true)
            val isMinimaxHailuo = actualModel.contains("minimax/hailuo-02") || actualModel.contains("minimax/hailuo-2.3")
            val isHeygen = actualModel.lowercase().contains("heygen")
            val isLtx = actualModel.lowercase().contains("lightricks/ltx-2.5") ||
                actualModel.lowercase().contains("ltx-2.3")
            
            val jsonBody = JSONObject().apply {
                if (isLtx) {
                    val mLowerLtx = actualModel.lowercase().trim()
                    put("prompt", prompt.trim())
                    when {
                        mLowerLtx.contains("ltx-2.5") -> {
                            val isFast = mLowerLtx.contains("/fast")
                            val resToUse = if (isFast) {
                                when (resolution.lowercase().trim()) {
                                    "720p", "1080p", "1440p", "4k" -> resolution.lowercase().trim()
                                    "2160p" -> "4k"
                                    else -> "720p"
                                }
                            } else {
                                if (resolution.equals("1080p", ignoreCase = true)) "1080p" else "720p"
                            }
                            put("resolution", resToUse)

                            val aspectToUse = if (aspectRatio.trim() == "9:16") "9:16" else "16:9"
                            put("aspect_ratio", aspectToUse)

                            val durClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val maxDur = if (isFast && (resToUse == "720p" || resToUse == "1080p")) 20 else 10
                            val durVal = (durClean.toIntOrNull() ?: 6).coerceIn(6, maxDur)
                            put("duration", durVal)

                            put("fps", ltxFps)
                            put("generate_audio", generateAudio)

                            if (ltxCameraMotion.isNotBlank() && !ltxCameraMotion.equals("none", ignoreCase = true)) {
                                put("camera_motion", ltxCameraMotion.trim())
                            }
                        }
                        mLowerLtx.contains("ltx-2.3-quality") -> {
                            val resToUse = when (resolution.lowercase().trim()) {
                                "720p", "1080p", "1440p", "4k" -> resolution.lowercase().trim()
                                "2160p" -> "4k"
                                else -> "720p"
                            }
                            put("resolution", resToUse)

                            val aspectToUse = if (aspectRatio.trim() == "9:16") "9:16" else "16:9"
                            put("aspect_ratio", aspectToUse)

                            val durClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val durVal = (durClean.toIntOrNull() ?: 6).coerceIn(6, 20)
                            put("duration", durVal)

                            put("fps", ltxFps)
                            put("generate_audio", generateAudio)
                            if (seed != null) {
                                put("seed", seed)
                            }
                            put("enable_safety_checker", autoFix)

                            if (mLowerLtx.endsWith("/lora") && !ltxLorasJson.isNullOrBlank()) {
                                runCatching { org.json.JSONArray(ltxLorasJson) }.getOrNull()?.let { lorasArr ->
                                    if (lorasArr.length() > 0) {
                                        put("loras", lorasArr)
                                    }
                                }
                            }
                        }
                        else -> {
                            // fal-ai/ltx-2.3-22b/distilled/text-to-video, .../distilled/.../lora, .../text-to-video/lora
                            val videoSize = when (aspectRatio.lowercase().trim()) {
                                "landscape_16_9", "portrait_16_9", "landscape_4_3", "portrait_4_3", "square_hd", "square" ->
                                    aspectRatio.lowercase().trim()
                                "9:16" -> "portrait_16_9"
                                "4:3" -> "landscape_4_3"
                                "3:4" -> "portrait_4_3"
                                "1:1" -> "square_hd"
                                else -> "landscape_16_9"
                            }
                            put("video_size", videoSize)
                            put("num_frames", ltxNumFrames.coerceIn(25, 481))
                            put("fps", ltxFps)
                            put("generate_audio", generateAudio)
                            if (seed != null) {
                                put("seed", seed)
                            }
                            put("enable_safety_checker", autoFix)

                            if (mLowerLtx.endsWith("/lora") && !ltxLorasJson.isNullOrBlank()) {
                                runCatching { org.json.JSONArray(ltxLorasJson) }.getOrNull()?.let { lorasArr ->
                                    if (lorasArr.length() > 0) {
                                        put("loras", lorasArr)
                                    }
                                }
                            }
                        }
                    }
                } else if (isHeygen) {
                    val mLowerHeygen = actualModel.lowercase().trim()
                    if (imageUrl.isNullOrBlank()) {
                        throw Exception("Portrait or starting image (image_url) is required for HeyGen Image-to-Video.")
                    }
                    onLogMessage("> Resolving source image for HeyGen...\n")
                    val resolvedImg = resolveImageToDataUrlOrKeep(imageUrl.trim())
                    put("image_url", resolvedImg)
                    onLogMessage("> image_url bound successfully.\n")

                    when {
                        mLowerHeygen.contains("avatar-6") -> {
                            val audioInput = alibabaAudioUrl?.trim().orEmpty()
                            if (audioInput.isBlank()) {
                                throw Exception("Speech audio (audio_url) is required for HeyGen Avatar 6.")
                            }
                            onLogMessage("> Resolving speech audio_url for HeyGen Avatar 6...\n")
                            val resolvedAudio = resolveAudioToDataUrlOrKeep(audioInput, maxBytes = 50L * 1024L * 1024L)
                            put("audio_url", resolvedAudio)
                            onLogMessage("> audio_url bound successfully.\n")

                            val resToUse = if (resolution.equals("2k", ignoreCase = true)) "2k" else "1080p"
                            put("resolution", resToUse)

                            if (prompt.trim().isNotBlank()) {
                                put("motion_prompt", prompt.trim())
                            }
                            val expVal = if (heygenMotionExpressiveness.equals("less", ignoreCase = true)) "less" else "default"
                            put("motion_expressiveness", expVal)
                            put("enable_safety_checker", autoFix)
                        }
                        mLowerHeygen.contains("heygen-video") -> {
                            put("prompt", prompt.trim())
                            val durClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val durVal = (durClean.toIntOrNull() ?: 5).coerceIn(5, 15)
                            put("duration", durVal)

                            val resToUse = when (resolution.lowercase().trim()) {
                                "480p", "768p", "1080p", "2k" -> resolution.lowercase().trim()
                                else -> "768p"
                            }
                            put("resolution", resToUse)

                            val enhVal = when (heygenPromptEnhancement.lowercase().trim()) {
                                "disabled", "turbo", "quality" -> heygenPromptEnhancement.lowercase().trim()
                                else -> "quality"
                            }
                            put("prompt_enhancement", enhVal)
                            if (seed != null) {
                                put("seed", seed)
                            }
                        }
                        else -> {
                            // fal-ai/heygen/avatar4/image-to-video
                            val audioInput = alibabaAudioUrl?.trim().orEmpty()
                            if (audioInput.isNotBlank()) {
                                onLogMessage("> Resolving custom audio_url for HeyGen Avatar 4...\n")
                                val resolvedAudio = resolveAudioToDataUrlOrKeep(audioInput, maxBytes = 50L * 1024L * 1024L)
                                put("audio_url", resolvedAudio)
                                onLogMessage("> audio_url bound successfully (overrides prompt & voice).\n")
                            }
                            if (prompt.trim().isNotBlank()) {
                                put("prompt", prompt.trim())
                            }
                            if (audioInput.isBlank() && heygenVoice.trim().isNotBlank()) {
                                put("voice", heygenVoice.trim())
                            }
                            val aspectToUse = when (aspectRatio.lowercase().trim()) {
                                "auto", "16:9", "9:16", "4:5", "5:4", "1:1" -> aspectRatio.lowercase().trim()
                                else -> "16:9"
                            }
                            put("aspect_ratio", aspectToUse)

                            val resToUse = when (resolution.lowercase().trim()) {
                                "360p", "480p", "540p", "720p", "1080p" -> resolution.lowercase().trim()
                                else -> "720p"
                            }
                            put("resolution", resToUse)

                            val styleVal = if (heygenTalkingStyle.equals("expressive", ignoreCase = true)) "expressive" else "stable"
                            put("talking_style", styleVal)
                            if (heygenExpression.trim().isNotBlank()) {
                                put("expression", heygenExpression.trim())
                            }
                            put("caption", heygenCaption)
                        }
                    }
                } else if (isHunyuan15) {
                    put("prompt", prompt)
                    put("negative_prompt", negativePrompt)
                    put("num_inference_steps", hunyuanInferenceSteps)
                    if (seed != null) {
                        put("seed", seed)
                    }
                    val aspectToUse = when (aspectRatio) {
                        "16:9", "9:16" -> aspectRatio
                        else -> "16:9"
                    }
                    put("aspect_ratio", aspectToUse)
                    val resToUse = if (resolution.isNotBlank()) resolution else "480p"
                    put("resolution", resToUse)
                    put("num_frames", hunyuanFrames)
                    put("enable_prompt_expansion", enhancePrompt)
                    if (isImageToVideo) {
                        if (!imageUrl.isNullOrBlank()) {
                            onLogMessage("> Resolving reference image to web-compatible format...\n")
                            val resolvedImg = resolveImageToDataUrlOrKeep(imageUrl)
                            onLogMessage("> Image size/format resolved successfully! Binding to payload.\n")
                            put("image_url", resolvedImg)
                        }
                    }
                } else if (isMinimaxH3) {
                    put("prompt", prompt)

                    val durClean = duration.replace("s", "").replace(" seconds", "").trim()
                    val durVal = (durClean.toIntOrNull() ?: 5).coerceAtLeast(1)
                    put("duration", durVal)

                    val resToUse = when (resolution.uppercase().trim()) {
                        "480P", "768P", "2K", "4K" -> resolution.uppercase().trim()
                        else -> "2K"
                    }
                    put("resolution", resToUse)

                    if (seed != null) {
                        put("seed", seed)
                    }
                    put("enable_safety_checker", autoFix)
                    put("sync_mode", minimaxSyncMode)

                    val expansionMode = when (minimaxPromptExpansionMode.lowercase().trim()) {
                        "disabled", "fast", "balanced", "quality" -> minimaxPromptExpansionMode.lowercase().trim()
                        else -> "balanced"
                    }
                    put("prompt_expansion_mode", expansionMode)

                    if (!minimaxTargetAudioUrl.isNullOrBlank()) {
                        onLogMessage("> Resolving target_audio_url for MiniMax H3...\n")
                        val resolvedAudio = resolveAudioToDataUrlOrKeep(minimaxTargetAudioUrl.trim(), maxBytes = 15L * 1024L * 1024L)
                        put("target_audio_url", resolvedAudio)
                        onLogMessage("> target_audio_url bound successfully.\n")
                    }

                    val isH3I2V = actualModel.equals("minimax/h3/image-to-video", ignoreCase = true) ||
                        actualModel.equals("minimax/h3/image-to-video/lora", ignoreCase = true)
                    val isH3Lora = actualModel.equals("minimax/h3/text-to-video/lora", ignoreCase = true) ||
                        actualModel.equals("minimax/h3/image-to-video/lora", ignoreCase = true)

                    if (isH3I2V) {
                        if (!imageUrl.isNullOrBlank()) {
                            onLogMessage("> Resolving image_url for MiniMax H3 Image-to-Video...\n")
                            val resolvedImg = resolveImageToDataUrlOrKeep(imageUrl.trim())
                            put("image_url", resolvedImg)
                            onLogMessage("> image_url bound successfully.\n")
                        }
                        if (!endImageUrl.isNullOrBlank()) {
                            onLogMessage("> Resolving end_image_url for MiniMax H3 Image-to-Video...\n")
                            val resolvedEndImg = resolveImageToDataUrlOrKeep(endImageUrl.trim())
                            put("end_image_url", resolvedEndImg)
                            onLogMessage("> end_image_url bound successfully.\n")
                        }
                        if (isH3Lora) {
                            val aspectToUse = when (aspectRatio.trim()) {
                                "adaptive", "21:9", "16:9", "4:3", "1:1", "3:4", "9:16" -> aspectRatio.trim()
                                else -> "adaptive"
                            }
                            put("aspect_ratio", aspectToUse)
                        }
                    } else {
                        val aspectToUse = when (aspectRatio.trim()) {
                            "21:9", "16:9", "4:3", "1:1", "3:4", "9:16" -> aspectRatio.trim()
                            else -> "16:9"
                        }
                        put("aspect_ratio", aspectToUse)
                    }

                    if (isH3Lora && !minimaxLorasJson.isNullOrBlank()) {
                        runCatching { org.json.JSONArray(minimaxLorasJson) }.getOrNull()?.let { lorasArr ->
                            if (lorasArr.length() > 0) {
                                put("loras", lorasArr)
                            }
                        }
                    }
                } else if (isMinimaxHailuo) {
                    put("prompt", prompt)
                    
                    if (!imageUrl.isNullOrBlank()) {
                        onLogMessage("> Resolving reference image to web-compatible format...\n")
                        val resolvedImg = resolveImageToDataUrlOrKeep(imageUrl)
                        onLogMessage("> Image size/format resolved successfully! Binding to payload.\n")
                        put("image_url", resolvedImg)
                    }
                    
                    put("prompt_optimizer", enhancePrompt)
                    
                    if (actualModel == "fal-ai/minimax/hailuo-2.3/standard/image-to-video" || actualModel == "fal-ai/minimax/hailuo-2.3/standard/text-to-video") {
                        val durClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val durVal = durClean.toIntOrNull() ?: 6
                        put("duration", durVal)
                    } else if (actualModel == "fal-ai/minimax/hailuo-02/standard/text-to-video" || actualModel == "fal-ai/minimax/hailuo-02/pro/text-to-video") {
                        val durClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val durVal = durClean.toIntOrNull() ?: 6
                        put("duration", durVal)
                    } else if (!actualModel.contains("/pro/")) {
                        val durClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val durVal = durClean.toIntOrNull() ?: 6
                        put("duration", durVal)
                        
                        val resToUse = if (resolution.uppercase().trim() == "512P") "512P" else "768P"
                        put("resolution", resToUse)
                    }
                    
                    if (!actualModel.contains("hailuo-2.3") && actualModel != "fal-ai/minimax/hailuo-02/standard/text-to-video" && actualModel != "fal-ai/minimax/hailuo-02/pro/text-to-video" && !endImageUrl.isNullOrBlank()) {
                        onLogMessage("> Resolving reference end image to web-compatible format...\n")
                        val resolvedEndImg = resolveImageToDataUrlOrKeep(endImageUrl)
                        put("end_image_url", resolvedEndImg)
                    }
                } else if (isSora2) {
                    put("prompt", prompt)
                    
                    val aspectToUse = when (aspectRatio) {
                        "9:16", "16:9", "auto" -> aspectRatio
                        else -> "auto"
                    }
                    put("aspect_ratio", aspectToUse)
                    
                    val resToUse = when (resolution) {
                        "720p", "auto" -> resolution
                        "1080p", "true_1080p" -> {
                            if (actualModel.lowercase().trim().contains("sora-2-pro")) resolution else "auto"
                        }
                        else -> "auto"
                    }
                    put("resolution", resToUse)
                    
                    val durClean = duration.replace("s", "").replace(" seconds", "").trim()
                    val durToUse = when (durClean) {
                        "4", "8", "12", "16", "20" -> durClean
                        else -> "4"
                    }
                    put("duration", durToUse)
                    
                    put("delete_video", soraDeleteVideo)
                    
                    if (!actualModel.lowercase().trim().contains("sora-2-pro")) {
                        put("model", soraModelSnapshot)
                    }
                    
                    put("detect_and_block_ip", soraDetectAndBlockIp)
                    
                    val charIdsArray = org.json.JSONArray()
                    soraCharacterIds?.forEach { charIdsArray.put(it) }
                    put("character_ids", charIdsArray)
                    
                    if (isImageToVideo) {
                        onLogMessage("> Resolving reference image to web-compatible format...\n")
                        val resolvedImg = resolveImageToDataUrlOrKeep(imageUrl!!)
                        onLogMessage("> Image size/format resolved successfully! Binding to payload.\n")
                        put("image_url", resolvedImg)
                    }
                } else if (isGrokImagine) {
                    val isGrokRefToVideo = actualModel.contains("reference-to-video")
                    val isGrokV15 = actualModel.contains("/v1.5/")
                    put("prompt", prompt)

                    val durClean = duration.replace("s", "").replace(" seconds", "").trim()
                    val durVal = if (isGrokRefToVideo) {
                        (durClean.toIntOrNull() ?: 6).coerceIn(1, 15)
                    } else {
                        durClean.toIntOrNull() ?: 6
                    }
                    put("duration", durVal)

                    val resToUse = when {
                        isGrokRefToVideo -> if (resolution.equals("480p", ignoreCase = true)) "480p" else "720p"
                        isGrokV15 && resolution in setOf("480p", "720p", "1080p") -> resolution
                        resolution in setOf("480p", "720p") -> resolution
                        else -> "720p"
                    }
                    put("resolution", resToUse)

                    val aspectToUse = when (aspectRatio) {
                        "16:9", "4:3", "3:2", "1:1", "2:3", "3:4", "9:16" -> aspectRatio
                        else -> "16:9"
                    }
                    put("aspect_ratio", aspectToUse)

                    if (isGrokRefToVideo) {
                        val refList = referenceImageUrls.ifEmpty { listOfNotNull(imageUrl) }.take(7)
                        if (refList.isEmpty()) {
                            throw Exception("At least 1 reference image (reference_image_urls) is required for xAI Grok Reference-to-Video. Please select or upload 1-7 reference images.")
                        }
                        val refArray = org.json.JSONArray()
                        refList.forEachIndexed { idx, rawUrl ->
                            onLogMessage("> Resolving reference image ${idx + 1}/${refList.size} (<IMAGE_${idx}>)...\n")
                            refArray.put(resolveImageToDataUrlOrKeep(rawUrl))
                        }
                        put("reference_image_urls", refArray)
                        onLogMessage("> Bound ${refList.size} reference image(s) to reference_image_urls.\n")
                    } else if (isImageToVideo) {
                        onLogMessage("> Resolving reference image to web-compatible format...\n")
                        val resolvedImg = resolveImageToDataUrlOrKeep(imageUrl!!)
                        onLogMessage("> Image size/format resolved successfully! Binding to payload.\n")
                        put("image_url", resolvedImg)
                    }
                } else if (isAlibaba) {
                    val isHappyHorse11I2V = actualModel.contains("happy-horse/v1.1/image-to-video") || (isImageToVideo && actualModel.contains("happy-horse/v1.1") && !actualModel.contains("reference-to-video"))
                    if (prompt.isNotBlank() || !isHappyHorse11I2V) {
                        put("prompt", prompt)
                    }
                    val durClean = duration.replace("s", "").replace(" seconds", "").trim()
                    if (actualModel.contains("happy-horse/v1.1")) {
                        val durVal = (durClean.toIntOrNull() ?: 5).coerceIn(3, 15)
                        put("duration", durVal)

                        if (!isHappyHorse11I2V) {
                            val aspectToUse = when (aspectRatio) {
                                "16:9", "9:16", "1:1", "4:3", "3:4", "21:9", "9:21", "5:4", "4:5" -> aspectRatio
                                else -> "16:9"
                            }
                            put("aspect_ratio", aspectToUse)
                        }

                        val resToUse = when (resolution) {
                            "720p", "1080p" -> resolution
                            else -> "1080p"
                        }
                        put("resolution", resToUse)

                        if (seed != null) {
                            put("seed", seed)
                        }
                        put("enable_safety_checker", autoFix)
                    } else if (actualModel.contains("happy-horse")) {
                        val isHappyHorseRef = actualModel.contains("happy-horse/reference-to-video")
                        val durVal = (durClean.toIntOrNull() ?: 5).coerceIn(3, 15)
                        put("duration", durVal)
                        
                        if (!isImageToVideo || isHappyHorseRef) {
                            val aspectToUse = when (aspectRatio) {
                                "16:9", "9:16", "1:1", "4:3", "3:4" -> aspectRatio
                                else -> "16:9"
                            }
                            put("aspect_ratio", aspectToUse)
                        }
                        
                        val resToUse = when (resolution) {
                            "720p", "1080p" -> resolution
                            else -> "1080p"
                        }
                        put("resolution", resToUse)
                        
                        if (seed != null) {
                            put("seed", seed)
                        }
                        put("enable_safety_checker", autoFix)
                    } else if (actualModel.contains("wan-3.0")) {
                        val resToUse = when (resolution) {
                            "480p", "720p", "1080p" -> resolution
                            else -> "1080p"
                        }
                        put("resolution", resToUse)

                        val aspectToUse = when (aspectRatio) {
                            "adaptive", "16:9", "4:3", "1:1", "3:4", "9:16" -> aspectRatio
                            else -> "adaptive"
                        }
                        put("aspect_ratio", aspectToUse)

                        if (durClean.equals("Smart (Auto)", ignoreCase = true) || durClean.equals("smart", ignoreCase = true) || durClean.equals("null", ignoreCase = true)) {
                            put("duration", JSONObject.NULL)
                        } else {
                            val durVal = durClean.toIntOrNull() ?: 5
                            put("duration", durVal)
                        }

                        put("audio", generateAudio)
                        put("enable_prompt_expansion", enhancePrompt)
                        put("enable_thinking", alibabaEnableThinking)
                        if (seed != null) {
                            put("seed", seed)
                        }
                        put("enable_safety_checker", autoFix)
                    } else {
                        val durationStr = if (durClean == "10") "10s" else "5s"
                        put("duration", durationStr)
                        val aspectToUse = when (aspectRatio) {
                            "16:9", "9:16", "1:1", "4:3", "3:4", "21:9" -> aspectRatio
                            else -> "16:9"
                        }
                        put("aspect_ratio", aspectToUse)
                    }
                    
                    if (actualModel.contains("wan-3.0/image-to-video") || actualModel.contains("wan-3.0-prime/image-to-video") || (isImageToVideo && actualModel.contains("wan-3.0"))) {
                        val startImg = startImageUrl?.takeIf { it.isNotBlank() } ?: imageUrl
                        if (startImg.isNullOrBlank()) {
                            val wanName = if (actualModel.contains("wan-3.0-prime")) "Wan 3.0 Prime" else "Wan 3.0"
                            throw Exception("Start image (start_image_url) is required for $wanName Image-to-Video. Please select or upload a reference image.")
                        }
                        onLogMessage("> Resolving start frame image to web-compatible format...\n")
                        val resolvedStartImg = resolveImageToDataUrlOrKeep(startImg)
                        onLogMessage("> Start image resolved successfully! Binding to payload as start_image_url.\n")
                        put("start_image_url", resolvedStartImg)
                        if (!endImageUrl.isNullOrBlank()) {
                            onLogMessage("> Resolving end frame image to web-compatible format...\n")
                            val resolvedEndImg = resolveImageToDataUrlOrKeep(endImageUrl)
                            onLogMessage("> End image resolved successfully! Binding to payload as end_image_url.\n")
                            put("end_image_url", resolvedEndImg)
                        }
                    } else if (actualModel.contains("happy-horse/v1.1/reference-to-video") || actualModel.contains("happy-horse/reference-to-video")) {
                        val refList = referenceImageUrls.ifEmpty { listOfNotNull(imageUrl) }.take(9)
                        if (refList.isEmpty()) {
                            val modelLabel = if (actualModel.contains("happy-horse/v1.1")) "Happy Horse v1.1 Reference" else "Happy Horse Reference"
                            throw Exception("At least 1 reference image (image_urls) is required for $modelLabel. Please select or upload 1-9 reference images.")
                        }
                        val imgUrlsArray = org.json.JSONArray()
                        refList.forEachIndexed { idx, rawUrl ->
                            onLogMessage("> Resolving reference image ${idx + 1}/${refList.size} (character${idx + 1})...\n")
                            imgUrlsArray.put(resolveImageToDataUrlOrKeep(rawUrl))
                        }
                        put("image_urls", imgUrlsArray)
                        onLogMessage("> Bound ${refList.size} reference image(s) to image_urls.\n")
                    } else if (actualModel.contains("happy-horse/v1.1/image-to-video") || isImageToVideo) {
                        if (imageUrl.isNullOrBlank()) {
                            throw Exception("First frame image (image_url) is required for Happy Horse v1.1 Image-to-Video. Please select or upload a reference image.")
                        }
                        onLogMessage("> Resolving reference image to web-compatible format...\n")
                        val resolvedImg = resolveImageToDataUrlOrKeep(imageUrl)
                        onLogMessage("> Image size/format resolved successfully! Binding to payload.\n")
                        put("image_url", resolvedImg)
                    }
                } else if (isLumaRay) {
                    put("prompt", prompt)

                    val aspectToUse = when (aspectRatio) {
                        "3:4", "4:3", "1:1", "9:16", "16:9", "21:9" -> aspectRatio
                        else -> "16:9"
                    }
                    put("aspect_ratio", aspectToUse)

                    val resToUse = when (resolution) {
                        "540p", "720p", "1080p" -> resolution
                        else -> "540p"
                    }
                    put("resolution", resToUse)

                    val durClean = duration.replace("s", "").replace(" seconds", "").trim()
                    val isLumaI2V = actualModel.contains("luma/agent/ray/v3.2/image-to-video")

                    if (isLumaI2V) {
                        val usingKeyframes = lumaKeyframes.isNotEmpty()
                        if (usingKeyframes) {
                            if (lumaKeyframes.size !in 1..64) {
                                throw Exception("Luma Ray 3.2 keyframes must contain between 1 and 64 images.")
                            }
                            if (lumaKeyframes.size != lumaKeyframeIndexes.size) {
                                throw Exception("Luma Ray 3.2 keyframes and keyframe_indexes must have the same length.")
                            }
                            val durToUse = if (durClean == "10" || durClean == "10s") "10s" else "5s"
                            val maxFrame = if (durToUse == "10s") 240 else 120
                            if (lumaKeyframeIndexes.any { it < 0 || it > maxFrame }) {
                                throw Exception("Luma Ray 3.2 keyframe_indexes must be between 0 and $maxFrame for $durToUse.")
                            }
                            if (lumaKeyframeIndexes.distinct().size != lumaKeyframeIndexes.size) {
                                throw Exception("Luma Ray 3.2 keyframe_indexes must be unique.")
                            }

                            val kfArray = org.json.JSONArray()
                            lumaKeyframes.forEachIndexed { idx, rawKf ->
                                onLogMessage("> Resolving keyframe ${idx + 1}/${lumaKeyframes.size} (frame ${lumaKeyframeIndexes[idx]})...\n")
                                kfArray.put(resolveImageToDataUrlOrKeep(rawKf))
                            }
                            val kfIdxArray = org.json.JSONArray()
                            lumaKeyframeIndexes.forEach { kfIdxArray.put(it) }

                            val effectiveHdr = lumaHdr && (resToUse == "720p" || resToUse == "1080p")
                            put("duration", durToUse)
                            put("loop", false)
                            put("hdr", effectiveHdr)
                            put("exr_export", lumaExrExport && effectiveHdr)
                            put("keyframes", kfArray)
                            put("keyframe_indexes", kfIdxArray)
                            put("enable_safety_checker", lumaEnableSafetyChecker)
                            onLogMessage("> Bound ${lumaKeyframes.size} keyframes and keyframe_indexes to payload.\n")
                        } else {
                            if (imageUrl.isNullOrBlank()) {
                                throw Exception("First frame image (image_url) or keyframes is required for Luma Ray 3.2 Image-to-Video.")
                            }
                            val hasEndImage = !endImageUrl.isNullOrBlank()
                            val effectiveLoop = lumaLoop && !lumaHdr && !hasEndImage
                            val effectiveHdr = lumaHdr && (resToUse == "720p" || resToUse == "1080p") && !effectiveLoop

                            put("duration", "5s")
                            put("loop", effectiveLoop)
                            put("hdr", effectiveHdr)
                            put("exr_export", lumaExrExport && effectiveHdr)
                            put("enable_safety_checker", lumaEnableSafetyChecker)

                            onLogMessage("> Resolving first frame image to web-compatible format...\n")
                            val resolvedImg = resolveImageToDataUrlOrKeep(imageUrl)
                            onLogMessage("> First frame resolved successfully! Binding to image_url.\n")
                            put("image_url", resolvedImg)

                            if (hasEndImage) {
                                onLogMessage("> Resolving last frame image to web-compatible format...\n")
                                val resolvedEndImg = resolveImageToDataUrlOrKeep(endImageUrl!!)
                                onLogMessage("> Last frame resolved successfully! Binding to end_image_url.\n")
                                put("end_image_url", resolvedEndImg)
                            }
                        }
                    } else {
                        val durToUse = if (durClean == "10" || durClean == "10s") "10s" else "5s"
                        put("duration", durToUse)
                        put("loop", lumaLoop)
                        put("hdr", lumaHdr)
                        put("exr_export", lumaExrExport)
                        if (actualModel.contains("luma/agent/ray/v3.2")) {
                            put("enable_safety_checker", lumaEnableSafetyChecker)
                        }
                        if (isImageToVideo && !imageUrl.isNullOrBlank()) {
                            onLogMessage("> Resolving reference image to web-compatible format...\n")
                            val resolvedImg = resolveImageToDataUrlOrKeep(imageUrl)
                            onLogMessage("> Image size/format resolved successfully! Binding to payload.\n")
                            put("image_url", resolvedImg)
                            if (!endImageUrl.isNullOrBlank()) {
                                onLogMessage("> Resolving reference end image to web-compatible format...\n")
                                val resolvedEndImg = resolveImageToDataUrlOrKeep(endImageUrl)
                                onLogMessage("> End image resolved successfully! Binding to payload as end_image_url.\n")
                                put("end_image_url", resolvedEndImg)
                            }
                        }
                    }
                } else if (isByteDance) {
                    val modelLower = actualModel.lowercase()
                    val isSeedance25FlashModel = modelLower.contains("seedance-2.5/flash")
                    val isSeedance25UsModel = modelLower.contains("seedance-2.5/us")
                    val isSeedance25Model = isSeedance25FlashModel || isSeedance25UsModel
                    val isSeedance20FastModel = modelLower.contains("seedance-2.0/fast")
                    val isSeedance20UsModel = modelLower.contains("seedance-2.0/us")
                    put("prompt", prompt)

                    val resVal = if (isSeedance25FlashModel || isSeedance20FastModel) {
                        if (resolution.equals("480p", ignoreCase = true)) "480p" else "720p"
                    } else if (isSeedance25UsModel || isSeedance20UsModel) {
                        when (resolution.lowercase().trim()) {
                            "480p", "720p", "1080p", "4k" -> resolution.lowercase().trim()
                            else -> "720p"
                        }
                    } else if (resolution.isNotBlank()) {
                        resolution
                    } else {
                        "720p"
                    }
                    put("resolution", resVal)
                    if (isSeedance25UsModel) {
                        put("draft", seedanceDraft)
                    }

                    val maxSeedanceDuration = if (isSeedance25Model) 30 else 15
                    val durClean = duration.lowercase().replace("seconds", "").replace("s", "").trim()
                    val durVal = if (durClean == "auto" || durClean.toIntOrNull() in 4..maxSeedanceDuration) {
                        durClean
                    } else {
                        "auto"
                    }
                    put("duration", durVal)

                    val aspectVal = if (isImageToVideo && (isSeedance25FlashModel || isSeedance25UsModel)) {
                        "auto"
                    } else if (isSeedance20FastModel || isSeedance20UsModel) {
                        when (aspectRatio.lowercase().trim()) {
                            "auto", "21:9", "16:9", "4:3", "1:1", "3:4", "9:16" -> aspectRatio.lowercase().trim()
                            else -> "auto"
                        }
                    } else if (aspectRatio.isBlank()) {
                        "auto"
                    } else {
                        aspectRatio
                    }
                    put("aspect_ratio", aspectVal)

                    put("generate_audio", generateAudio)
                    val bitrateVal = if (bitrateMode.equals("high", ignoreCase = true)) "high" else "standard"
                    put("bitrate_mode", bitrateVal)
                    if (isSeedance25Model || isSeedance20FastModel || isSeedance20UsModel) {
                        val codecVal = when (seedanceCodec.trim()) {
                            "H264", "H265", "auto" -> seedanceCodec.trim()
                            else -> "auto"
                        }
                        put("codec", codecVal)
                        if (isSeedance25Model) {
                            val formatVal = when (seedanceOutputFormat.lowercase().trim()) {
                                "mp4", "mov" -> seedanceOutputFormat.lowercase().trim()
                                else -> "mp4"
                            }
                            put("output_format", formatVal)
                        }
                        put("return_last_frame", seedanceReturnLastFrame)
                    }
                    put("end_user_id", endUserId)

                    if (isImageToVideo) {
                        if (imageUrl.isNullOrBlank()) {
                            throw Exception("Starting frame image (image_url) is required for Image-to-Video. Please select or upload a reference image.")
                        }
                        onLogMessage("> Resolving reference image to web-compatible format...\n")
                        val resolvedImg = resolveImageToDataUrlOrKeep(imageUrl)
                        onLogMessage("> Image size/format resolved successfully! Binding to payload.\n")
                        put("image_url", resolvedImg)
                        if (!endImageUrl.isNullOrBlank()) {
                            onLogMessage("> Resolving ending frame image to web-compatible format...\n")
                            val resolvedEndImg = resolveImageToDataUrlOrKeep(endImageUrl)
                            onLogMessage("> Ending frame image resolved successfully! Binding to payload as end_image_url.\n")
                            put("end_image_url", resolvedEndImg)
                        }
                    }
                } else if (isPixVerse) {
                    if (actualModel.contains("/v6/") || actualModel == "fal-ai/pixverse/v5.5/text-to-video" || actualModel == "fal-ai/pixverse/v5.6/image-to-video" || actualModel == "fal-ai/pixverse/v5.6/text-to-video" || actualModel == "fal-ai/pixverse/c1/image-to-video") {
                        put("prompt", prompt)
                        if (actualModel != "fal-ai/pixverse/v5.6/image-to-video" && actualModel != "fal-ai/pixverse/v6/image-to-video" && actualModel != "fal-ai/pixverse/c1/image-to-video") {
                            val aspectToUse = when (aspectRatio) {
                                "16:9", "4:3", "1:1", "3:4", "9:16", "2:3", "3:2", "21:9" -> aspectRatio
                                else -> "16:9"
                            }
                            put("aspect_ratio", aspectToUse)
                        }
                        
                        val resToUse = when (resolution) {
                            "360p", "540p", "720p", "1080p" -> resolution
                            else -> "720p"
                        }
                        put("resolution", resToUse)
                        
                        val durClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val durVal = durClean.toIntOrNull() ?: 5
                        put("duration", durVal)
                        
                        if (actualModel != "fal-ai/pixverse/c1/image-to-video") {
                            put("negative_prompt", negativePrompt)
                            
                            val styleClean = style.lowercase().trim().replace(" ", "_")
                            val validStyles = listOf("anime", "3d_animation", "clay", "comic", "cyberpunk")
                            if (styleClean in validStyles) {
                                put("style", styleClean)
                            }
                            
                            put("generate_multi_clip_switch", pixverseMultiClip)
                            put("thinking_type", pixverseThinkingType)
                        }
                        
                        if (seed != null) {
                            put("seed", seed)
                        }
                        
                        put("generate_audio_switch", generateAudio)

                        if (isImageToVideo) {
                            onLogMessage("> Resolving reference image for PixVerse...\n")
                            val resolvedImg = resolveImageToDataUrlOrKeep(imageUrl!!)
                            onLogMessage("> Image size/format resolved successfully! Binding to PixVerse payload.\n")
                            put("image_url", resolvedImg)
                        }
                    } else {
                        put("prompt", prompt)
                        val aspectToUse = when (aspectRatio) {
                            "16:9", "9:16", "1:1", "4:3", "3:4", "21:9" -> aspectRatio
                            else -> "16:9"
                        }
                        put("aspect_ratio", aspectToUse)
                        
                        val durClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val durationStr = if (durClean.contains("8") || durClean.contains("12")) "8s" else "5s"
                        put("duration", durationStr)
                        
                        if (isImageToVideo) {
                            onLogMessage("> Resolving reference image for PixVerse...\n")
                            val resolvedImg = resolveImageToDataUrlOrKeep(imageUrl!!)
                            onLogMessage("> Image size/format resolved successfully! Binding to PixVerse payload.\n")
                            put("image_url", resolvedImg)
                        }
                    }

                } else {
                    val durationSecs = if (duration.contains("8")) "8s" else "5s"
                    val aspectToUse = when (aspectRatio) {
                        "16:9", "9:16", "1:1", "4:3", "3:4" -> aspectRatio
                        else -> "16:9"
                    }
                    put("prompt", prompt)
                    put("duration", durationSecs)
                    put("aspect_ratio", aspectToUse)
                    
                    if (isImageToVideo) {
                        onLogMessage("> Resolving reference image to web-compatible format...\n")
                        val resolvedImg = resolveImageToDataUrlOrKeep(imageUrl!!)
                        onLogMessage("> Image size/format resolved successfully! Binding to payload.\n")
                        put("image_url", resolvedImg)
                    }
                }
            }

            jsonBody.put("provider", "fal")
            jsonBody.put("model", resolvedFalModelId)

            onLogMessage("> Connecting to secure video proxy for model $resolvedFalModelId...\n")
            val requestBody = jsonBody.toString().toRequestBody("application/json".toMediaTypeOrNull())
            
            val request = Request.Builder()
                .url(resolvedProxyUrl)
                .withProxyAuth("Key", firebaseToken)
                .header("Content-Type", "application/json")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    throw IllegalStateException("Video API Error ${response.code}: ${BackendProxyClient.sanitizeForDisplay(bodyStr, customBaseUrl)}")
                }
                val responseJson = JSONObject(bodyStr)
                
                val statusUrl = responseJson.optString("status_url")
                val responseUrl = responseJson.optString("response_url")
                
                if (statusUrl.isNotBlank() && responseUrl.isNotBlank()) {
                    onLogMessage("> Submission successful! Request ID: ${responseJson.optString("request_id")}\n")
                    onLogMessage("> Active queue position: ${responseJson.optInt("queue_position", 0)}\n")
                    onLogMessage("> Starting proxy-routed polling...\n")
                    
                    var completed = false
                    var attempts = 0
                    val maxAttempts = 300 // Wait up to 5 minutes
                    
                    while (!completed && attempts < maxAttempts) {
                        delay(2000) // Poll every 2 seconds to not spam
                        attempts++
                        
                        val pollStatusUrl = "$resolvedProxyUrl?statusUrl=" + java.net.URLEncoder.encode(statusUrl, "UTF-8")

                        val statusRequest = Request.Builder()
                            .url(pollStatusUrl)
                            .withProxyAuth("Key", firebaseToken)
                            .get()
                            .build()
                        
                        client.newCall(statusRequest).execute().use { statusResponse ->
                            if (statusResponse.isSuccessful) {
                                val statusBody = statusResponse.body?.string() ?: ""
                                val statusJson = JSONObject(statusBody)
                                val status = statusJson.optString("status")
                                val queuePosition = statusJson.optInt("queue_position", -1)
                                
                                val posLog = if (queuePosition >= 0) " (Queue position: $queuePosition)" else ""
                                onLogMessage("> Generation Status: $status$posLog\n")
                                
                                if (status == "COMPLETED") {
                                    completed = true
                                } else if (status == "FAILED") {
                                    throw IllegalStateException("Video Queue Job Failed: $statusBody")
                                }
                            } else {
                                onLogMessage("> Warning: status polling returned HTTP ${statusResponse.code}. Retrying...\n")
                            }
                        }
                    }
                    
                    if (completed) {
                        onLogMessage("> Fetching completed video outputs...\n")
                        val pollResultUrl = "$resolvedProxyUrl?statusUrl=" + java.net.URLEncoder.encode(responseUrl, "UTF-8")

                        val resultRequest = Request.Builder()
                            .url(pollResultUrl)
                            .withProxyAuth("Key", firebaseToken)
                            .get()
                            .build()
                        
                        client.newCall(resultRequest).execute().use { resultResponse ->
                            val resultBody = resultResponse.body?.string() ?: ""
                            if (!resultResponse.isSuccessful) {
                                throw IllegalStateException("Failed to fetch final Fal.ai results: $resultBody")
                            }
                            val resultJson = JSONObject(resultBody)
                            
                            val draftId = resultJson.optString("draft_id")
                            if (draftId.isNotBlank()) {
                                onLogMessage("> Draft preview generated! draft_id: $draftId (valid for 14 days)\n")
                            }
                            val lastFrameObj = resultJson.optJSONObject("last_frame")
                            val lastFrameUrl = lastFrameObj?.optString("url")
                                ?.ifBlank { resultJson.optString("last_frame_url") }
                                ?: resultJson.optString("last_frame_url")
                            if (lastFrameUrl.isNotBlank()) {
                                onLogMessage("> Last frame image returned: $lastFrameUrl\n")
                            }

                            val extractedVideoUrl = extractVideoOutputUrlOrSaveBase64(resultJson)
                            if (!extractedVideoUrl.isNullOrBlank()) {
                                return@withContext extractedVideoUrl
                            }
                            
                            throw IllegalStateException("No video URL found in completed Fal.ai response: $resultBody")
                        }
                    } else {
                        throw IllegalStateException("Fal.ai video generation timed out after 5 minutes.")
                    }
                } else {
                    // Try direct video output if sync mode was used
                    val extractedDirectUrl = extractVideoOutputUrlOrSaveBase64(responseJson)
                    if (!extractedDirectUrl.isNullOrBlank()) {
                        return@withContext extractedDirectUrl
                    }
                    throw IllegalStateException("Failed to parse async status/response URLs from Fal.ai: $bodyStr")
                }
            }
        }
    }

    suspend fun generateElevenLabsMusic(
        prompt: String,
        genre: String,
        duration: String,
        tempo: String,
        model: String = "music_v2_5",
        customApiKey: String? = null,
        customBaseUrl: String? = null,
        onLogMessage: (String) -> Unit = {}
    ): String {
        val parsedSeconds = duration.lowercase().replace("s", "").trim().toIntOrNull() ?: 15
        val musicLengthMs = (parsedSeconds * 1000).coerceIn(3000, 600000)
        val fullPrompt = buildString {
            append(prompt.trim())
            if (genre.isNotBlank()) append(". Genre: $genre")
            if (tempo.isNotBlank()) append(". Tempo: $tempo")
        }.take(4100)

        return executeElevenLabsMusicRequest(
            model = model,
            logSummary = "Length: ${musicLengthMs}ms",
            buildPrimaryPayload = { useDirect ->
                JSONObject().apply {
                    if (!useDirect) {
                        put("provider", "elevenlabs")
                    }
                    put("model_id", resolveElevenLabsModelId(model))
                    put("prompt", fullPrompt)
                    put("music_length_ms", musicLengthMs)
                }
            },
            buildProxyFallbackPayload = null,
            customApiKey = customApiKey,
            customBaseUrl = customBaseUrl,
            onLogMessage = onLogMessage
        )
    }

    suspend fun generateElevenLabsCompositionPlanMusic(
        chunks: List<MusicCompositionChunk>,
        model: String = "music_v2_5",
        customApiKey: String? = null,
        customBaseUrl: String? = null,
        onLogMessage: (String) -> Unit = {}
    ): String {
        val validation = ElevenLabsMusicSpec.validatePlan(chunks)
        if (!validation.isValid) {
            throw IllegalArgumentException(validation.errors.first())
        }
        val totalMs = validation.totalDurationMs.coerceIn(
            ElevenLabsMusicSpec.MIN_TOTAL_DURATION_MS,
            ElevenLabsMusicSpec.MAX_TOTAL_DURATION_MS
        )
        val resolvedModelId = resolveElevenLabsModelId(model)
        val compositionPlanJson = ElevenLabsMusicSpec.toCompositionPlanJson(chunks)

        return executeElevenLabsMusicRequest(
            model = resolvedModelId,
            logSummary = "Chunks: ${chunks.size} | Total Length: ${totalMs}ms",
            buildPrimaryPayload = { useDirect ->
                JSONObject().apply {
                    if (!useDirect) {
                        put("provider", "elevenlabs")
                    }
                    put("model_id", resolvedModelId)
                    put("composition_plan", compositionPlanJson)
                }
            },
            buildProxyFallbackPayload = {
                JSONObject().apply {
                    put("provider", "elevenlabs")
                    put("model_id", resolvedModelId)
                    put("prompt", ElevenLabsMusicSpec.toStructuredPromptFallback(chunks))
                    put("music_length_ms", totalMs)
                }
            },
            customApiKey = customApiKey,
            customBaseUrl = customBaseUrl,
            onLogMessage = onLogMessage
        )
    }

    private fun resolveElevenLabsModelId(model: String): String {
        return when (model.trim()) {
            "Eleven Music v1", "music_v1" -> "music_v1"
            "Eleven Music v2", "music_v2" -> "music_v2"
            "Eleven Music v2.5", "music_v2_5" -> "music_v2_5"
            else -> "music_v2_5"
        }
    }

    private suspend fun executeElevenLabsMusicRequest(
        model: String,
        logSummary: String,
        buildPrimaryPayload: (useDirectElevenLabs: Boolean) -> JSONObject,
        buildProxyFallbackPayload: (() -> JSONObject)?,
        customApiKey: String?,
        customBaseUrl: String?,
        onLogMessage: (String) -> Unit
    ): String {
        return withContext(Dispatchers.IO) {
            val rootProxyUrl = BackendProxyClient.normalizeProxyRoot(customBaseUrl)
            val firebaseToken = BackendProxyClient.getFirebaseIdToken()
            val resolvedProxyUrl = BackendProxyClient.resolveEndpoint(rootProxyUrl, "/api/music")
            val resolvedModelId = resolveElevenLabsModelId(model)
            val resolvedApiKey = customApiKey?.trim()?.takeIf { it.isNotBlank() && it != "proxy_active" }

            val useDirectElevenLabs = !resolvedApiKey.isNullOrBlank()
            val targetUrl = if (useDirectElevenLabs) {
                "https://api.elevenlabs.io/v1/music?output_format=mp3_44100_128"
            } else {
                resolvedProxyUrl
            }

            onLogMessage(
                if (useDirectElevenLabs) {
                    "> ELEVENLABS_API_KEY resolved.\n" +
                        "> Endpoint: POST https://api.elevenlabs.io/v1/music?output_format=mp3_44100_128\n"
                } else {
                    "> Proxy key kept server-side; routing via secure backend proxy (provider: elevenlabs)\n"
                }
            )
            onLogMessage("> Model ID: $resolvedModelId | $logSummary\n")

            val musicClient = client.newBuilder()
                .readTimeout(180, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build()

            fun extractElevenLabsError(rawBody: String, fallback: String): String {
                return try {
                    val errJson = JSONObject(rawBody)
                    val detail = errJson.opt("detail")
                    when (detail) {
                        is JSONObject -> {
                            val status = detail.optString("status", "")
                            val msg = detail.optString("message", "")
                            listOf(status, msg).filter { it.isNotBlank() }.joinToString(": ")
                                .ifBlank { rawBody }
                        }
                        is org.json.JSONArray -> detail.toString()
                        is String -> detail
                        else -> errJson.optString("message", errJson.optString("error", rawBody))
                    }.ifBlank { fallback }
                } catch (_: Exception) {
                    rawBody.ifBlank { fallback }
                }
            }

            fun saveAudioBytesToLocalFile(bytes: ByteArray): String {
                if (bytes.size < 128) {
                    val previewText = runCatching { String(bytes) }.getOrDefault("")
                    throw IllegalStateException("Invalid audio payload (${bytes.size} bytes): $previewText")
                }
                val headStr = runCatching { String(bytes, 0, minOf(bytes.size, 64)).trimStart().lowercase() }.getOrDefault("")
                if (headStr.startsWith("<!doctype") || headStr.startsWith("<html")) {
                    throw IllegalStateException("Server returned HTML instead of audio data.")
                }
                if (headStr.startsWith("{") && headStr.contains("\"error\"")) {
                    throw IllegalStateException("Server returned JSON error instead of audio: ${extractElevenLabsError(String(bytes), "Unknown error")}")
                }
                val ext = when {
                    bytes.size >= 4 && bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() -> "wav"
                    bytes.size >= 4 && bytes[0] == 'O'.code.toByte() && bytes[1] == 'g'.code.toByte() && bytes[2] == 'g'.code.toByte() && bytes[3] == 'S'.code.toByte() -> "ogg"
                    bytes.size >= 4 && bytes[0] == 'f'.code.toByte() && bytes[1] == 'L'.code.toByte() && bytes[2] == 'a'.code.toByte() && bytes[3] == 'C'.code.toByte() -> "flac"
                    bytes.size >= 8 && bytes[4] == 'f'.code.toByte() && bytes[5] == 't'.code.toByte() && bytes[6] == 'y'.code.toByte() && bytes[7] == 'p'.code.toByte() -> "m4a"
                    else -> "mp3"
                }
                val musicDir = java.io.File(com.example.AppContextProvider.context.filesDir, "generated_music")
                if (!musicDir.exists()) {
                    musicDir.mkdirs()
                }
                val outFile = java.io.File(
                    musicDir,
                    "elevenlabs_${System.currentTimeMillis()}_${java.util.UUID.randomUUID()}.$ext"
                )
                java.io.FileOutputStream(outFile).use { out ->
                    out.write(bytes)
                }
                onLogMessage("> Saved ${bytes.size} bytes (.$ext) locally for playback.\n")
                return "file://${outFile.absolutePath}"
            }

            fun buildPostRequest(payloadJson: JSONObject): Request {
                val requestBody = payloadJson.toString().toRequestBody("application/json".toMediaTypeOrNull())
                val requestBuilder = Request.Builder()
                    .url(targetUrl)
                    .header("Content-Type", "application/json")
                    .header("Accept", "audio/mpeg, audio/*, application/json")
                    .post(requestBody)

                if (useDirectElevenLabs) {
                    requestBuilder.header("xi-api-key", resolvedApiKey!!)
                } else {
                    requestBuilder.withProxyAuth("Bearer", firebaseToken)
                }
                return requestBuilder.build()
            }

            fun handleSuccessfulResponse(rawBytes: ByteArray, contentType: String): String {
                if (contentType.contains("application/json") || (rawBytes.isNotEmpty() && rawBytes[0] == '{'.code.toByte())) {
                    val jsonStr = runCatching { String(rawBytes) }.getOrDefault("")
                    val json = JSONObject(jsonStr)
                    val nestedData = json.optJSONObject("data") ?: json.optJSONObject("result")
                    val remoteUrl = json.optString("url")
                        .ifBlank { json.optString("audioUrl") }
                        .ifBlank { json.optString("audio_url") }
                        .ifBlank { nestedData?.optString("url").orEmpty() }
                        .ifBlank { nestedData?.optString("audioUrl").orEmpty() }
                        .ifBlank { nestedData?.optString("audio_url").orEmpty() }

                    if (remoteUrl.startsWith("data:", ignoreCase = true)) {
                        val cleanB64 = remoteUrl.substringAfter("base64,", "")
                        if (cleanB64.isNotBlank()) {
                            val decodedBytes = android.util.Base64.decode(cleanB64, android.util.Base64.DEFAULT)
                            return saveAudioBytesToLocalFile(decodedBytes)
                        }
                    }

                    if (remoteUrl.startsWith("http://", ignoreCase = true) || remoteUrl.startsWith("https://", ignoreCase = true)) {
                        onLogMessage("> Received music URL from proxy; caching audio locally...\n")
                        val localFromUrl = runCatching {
                            val dlReq = Request.Builder().url(remoteUrl).get().build()
                            musicClient.newCall(dlReq).execute().use { dlResp ->
                                if (dlResp.isSuccessful) {
                                    dlResp.body?.bytes()?.let { saveAudioBytesToLocalFile(it) }
                                } else null
                            }
                        }.getOrNull()
                        return localFromUrl ?: remoteUrl
                    }

                    val audioBase64 = json.optString("audio_base64")
                        .ifBlank { json.optString("audio") }
                        .ifBlank { json.optString("b64_json") }
                        .ifBlank { nestedData?.optString("audio_base64").orEmpty() }
                        .ifBlank { nestedData?.optString("audio").orEmpty() }
                    if (audioBase64.isNotBlank()) {
                        val cleanB64 = audioBase64.substringAfter("base64,", audioBase64)
                        val decodedBytes = android.util.Base64.decode(cleanB64, android.util.Base64.DEFAULT)
                        return saveAudioBytesToLocalFile(decodedBytes)
                    }

                    if (json.has("detail") || json.has("error") || json.optBoolean("success", true).not()) {
                        val errMsg = extractElevenLabsError(jsonStr, "Unknown music proxy error")
                        throw IllegalStateException("ElevenLabs Proxy Error: $errMsg")
                    }

                    throw IllegalStateException("Unexpected JSON response from music proxy: ${jsonStr.take(300)}")
                }

                return saveAudioBytesToLocalFile(rawBytes)
            }

            onLogMessage("> Sending music composition request ($resolvedModelId)...\n")

            val primaryRequest = buildPostRequest(buildPrimaryPayload(useDirectElevenLabs))
            musicClient.newCall(primaryRequest).execute().use { response ->
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string().orEmpty()
                    val parsedMsg = extractElevenLabsError(errorBody, response.message)

                    val shouldRetryWithProxyPrompt = !useDirectElevenLabs &&
                        buildProxyFallbackPayload != null &&
                        (response.code == 422 || response.code == 400) &&
                        (parsedMsg.contains("prompt", ignoreCase = true) ||
                            parsedMsg.contains("composition_plan", ignoreCase = true) ||
                            parsedMsg.contains("music_length_ms", ignoreCase = true))

                    if (shouldRetryWithProxyPrompt) {
                        onLogMessage("> Proxy does not forward composition_plan directly; retrying with structured chunk prompt...\n")
                        val fallbackReq = buildPostRequest(buildProxyFallbackPayload!!.invoke())
                        musicClient.newCall(fallbackReq).execute().use { fbResp ->
                            val fbContentType = fbResp.header("Content-Type").orEmpty().lowercase()
                            if (!fbResp.isSuccessful) {
                                val fbErrBody = fbResp.body?.string().orEmpty()
                                val fbParsed = extractElevenLabsError(fbErrBody, fbResp.message)
                                throw IllegalStateException("ElevenLabs Error HTTP ${fbResp.code}: ${BackendProxyClient.sanitizeForDisplay(fbParsed, customBaseUrl)}")
                            }
                            val fbBody = fbResp.body ?: throw IllegalStateException("Backend proxy returned an empty response body.")
                            return@withContext handleSuccessfulResponse(fbBody.bytes(), fbContentType)
                        }
                    }

                    val hint = when (response.code) {
                        404 -> " (Endpoint POST /api/music is not active on the proxy or URL not found)"
                        422 -> " (Parameters rejected by ElevenLabs — check composition_plan chunk fields & duration_ms limits)"
                        401, 403 -> " (Invalid ElevenLabs API key or account is not subscribed to Music API)"
                        else -> ""
                    }
                    throw IllegalStateException("ElevenLabs Error HTTP ${response.code}: ${BackendProxyClient.sanitizeForDisplay(parsedMsg, customBaseUrl)}$hint")
                }

                val body = response.body ?: throw IllegalStateException("Backend proxy returned an empty response body.")
                handleSuccessfulResponse(body.bytes(), contentType)
            }
        }
    }

    suspend fun fetchElevenLabsVoices(
        customApiKey: String? = null,
        customBaseUrl: String? = null
    ): List<ElevenLabsVoicePreset> {
        val rootProxy = BackendProxyClient.normalizeProxyRoot(customBaseUrl)
        val resolvedKey = customApiKey?.trim()?.takeIf { it.isNotBlank() && it != "proxy_active" }
            ?: fetchElevenLabsApiKeyFromProxy(rootProxy)
        return ElevenLabsTtsClient.fetchVoices(
            baseClient = client,
            elevenLabsApiKey = resolvedKey,
            proxyBaseUrl = rootProxy
        )
    }

    suspend fun fetchElevenLabsVoicesByRegion(
        languageCode: String?,
        accent: String? = null,
        searchQuery: String? = null,
        customApiKey: String? = null,
        customBaseUrl: String? = null
    ): List<ElevenLabsVoicePreset> {
        val rootProxy = BackendProxyClient.normalizeProxyRoot(customBaseUrl)
        val resolvedKey = customApiKey?.trim()?.takeIf { it.isNotBlank() && it != "proxy_active" }
            ?: fetchElevenLabsApiKeyFromProxy(rootProxy)
        return ElevenLabsTtsClient.fetchSharedVoicesForCountry(
            baseClient = client,
            elevenLabsApiKey = resolvedKey,
            proxyBaseUrl = rootProxy,
            languageCode = languageCode,
            accent = accent,
            searchQuery = searchQuery,
            pageSize = 24
        )
    }

    suspend fun generateElevenLabsTts(
        segments: List<VoiceoverSpeechSegmentInput>,
        modelId: String = "eleven_multilingual_v2",
        speed: Float = 1.0f,
        stability: Float = 0.50f,
        similarityBoost: Float = 0.75f,
        styleExaggeration: Float = 0.15f,
        useSpeakerBoost: Boolean = true,
        outputFormat: String = "mp3_44100_128",
        customApiKey: String? = null,
        customBaseUrl: String? = null,
        isPreview: Boolean = false,
        onLogMessage: (String) -> Unit = {}
    ): String {
        val rootProxy = BackendProxyClient.normalizeProxyRoot(customBaseUrl)
        val resolvedKey = customApiKey?.trim()?.takeIf { it.isNotBlank() && it != "proxy_active" }
            ?: fetchElevenLabsApiKeyFromProxy(rootProxy)
        return ElevenLabsTtsClient.synthesizeSpeechSegments(
            baseClient = client,
            segments = segments,
            modelId = modelId,
            speed = speed,
            stability = stability,
            similarityBoost = similarityBoost,
            styleExaggeration = styleExaggeration,
            useSpeakerBoost = useSpeakerBoost,
            outputFormat = outputFormat,
            customApiKey = resolvedKey,
            proxyBaseUrl = rootProxy,
            isPreview = isPreview,
            onLogMessage = onLogMessage
        )
    }

    suspend fun executeAiGraphicsTool(
        proxyBaseUrl: String,
        tool: com.example.ui.graphics.AiGraphicsTool,
        sourceBitmap: android.graphics.Bitmap,
        params: com.example.ui.graphics.AiGraphicsParametersState,
        brushStrokes: List<com.example.ui.graphics.AiBrushStroke>,
        cachedSubjectCutout: android.graphics.Bitmap?,
        onProgressLog: (String) -> Unit
    ): AiGraphicsExecutionResult {
        return AiGraphicsClient.executeTool(
            client = client,
            proxyBaseUrl = proxyBaseUrl,
            tool = tool,
            sourceBitmap = sourceBitmap,
            params = params,
            brushStrokes = brushStrokes,
            cachedSubjectCutout = cachedSubjectCutout,
            onProgressLog = onProgressLog
        )
    }
}

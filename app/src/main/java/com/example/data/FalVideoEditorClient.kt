package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.AppContextProvider
import com.example.data.BackendProxyClient.withProxyAuth
import com.example.ui.video.AiVideoBgReplaceMode
import com.example.ui.video.AiVideoEditMode
import com.example.ui.video.AiVideoEditorCatalog
import com.example.ui.video.AiVideoEditorParametersState
import com.example.ui.video.StabilityVideoAssistMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class VideoMetadataSnapshot(
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val sizeBytes: Long = -1L,
    val keyframeBitmap: Bitmap? = null
)

data class AiVideoEditExecutionResult(
    val outputVideoUrl: String,
    val localCachedFilePath: String? = null,
    val secondaryOutputUrl: String? = null,
    val secondaryOutputLabel: String? = null,
    val requestId: String,
    val modelUsed: String,
    val stabilityReferenceFramePath: String? = null,
    val summaryNote: String
)

private data class RetrievedVideoOutputs(
    val primaryUrl: String,
    val secondaryUrl: String? = null,
    val secondaryLabel: String? = null
)

data class VideoEditorQueueSubmitResponse(
    val requestId: String,
    val statusUrl: String,
    val responseUrl: String
)

class FalVideoEditorClient {

    private val tag = "FalVideoEditorClient"

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(BackendProxyClient.proxyAuthInterceptor())
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()

    companion object {
        private const val MAX_VIDEO_UPLOAD_BYTES = 28L * 1024L * 1024L // 28 MB safe upload ceiling
        private const val POLL_INTERVAL_MS = 5000L
        private const val MAX_TIMEOUT_MS = 10L * 60L * 1000L
    }

    suspend fun inspectVideoMetadata(
        context: Context,
        sourceUrlOrUri: String
    ): VideoMetadataSnapshot = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            var sizeBytes = -1L
            when {
                sourceUrlOrUri.startsWith("content://") -> {
                    val uri = Uri.parse(sourceUrlOrUri)
                    runCatching {
                        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                            sizeBytes = afd.length
                        }
                    }
                    retriever.setDataSource(context, uri)
                }
                sourceUrlOrUri.startsWith("file://") -> {
                    val file = File(sourceUrlOrUri.removePrefix("file://"))
                    if (file.exists()) sizeBytes = file.length()
                    retriever.setDataSource(file.absolutePath)
                }
                !sourceUrlOrUri.startsWith("http://") && !sourceUrlOrUri.startsWith("https://") -> {
                    val file = File(sourceUrlOrUri)
                    if (file.exists()) {
                        sizeBytes = file.length()
                        retriever.setDataSource(file.absolutePath)
                    } else {
                        return@withContext VideoMetadataSnapshot()
                    }
                }
                else -> {
                    retriever.setDataSource(sourceUrlOrUri, emptyMap())
                }
            }

            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
            val targetTimeUs = if (durMs > 400L) (durMs / 2L) * 1000L else 0L
            val rawFrame = runCatching {
                retriever.getFrameAtTime(targetTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }.getOrNull()
            val boundedFrame = rawFrame?.let { clampBitmapMaxDim(it, 1024) }

            VideoMetadataSnapshot(
                durationMs = durMs,
                width = w,
                height = h,
                sizeBytes = sizeBytes,
                keyframeBitmap = boundedFrame
            )
        } catch (e: Exception) {
            Log.w(tag, "inspectVideoMetadata partial/failed: ${e.message}")
            VideoMetadataSnapshot()
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun previewStabilityFrameAssist(
        sourceVideoUrl: String,
        params: AiVideoEditorParametersState,
        proxyBaseUrl: String,
        onLog: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val context = AppContextProvider.context
        val firebaseToken = BackendProxyClient.getFirebaseIdToken()
        val metadata = inspectVideoMetadata(context, sourceVideoUrl)
        val keyframe = metadata.keyframeBitmap
            ?: throw IllegalStateException("Could not extract a video keyframe for Stability AI preview.")

        val modeToRun = if (params.stabilityAssistMode == StabilityVideoAssistMode.OFF) {
            StabilityVideoAssistMode.STYLE_KEYFRAME
        } else {
            params.stabilityAssistMode
        }

        val result = runStabilityFrameAssist(
            keyframe = keyframe,
            params = params.copy(stabilityAssistMode = modeToRun),
            proxyBaseUrl = proxyBaseUrl,
            firebaseToken = firebaseToken,
            onLog = onLog
        )
        result.first
    }

    suspend fun editVideoAsync(
        sourceVideoUrl: String,
        params: AiVideoEditorParametersState,
        referenceImageUrl: String? = null,
        proxyBaseUrl: String,
        onRequestIdReceived: (String) -> Unit = {},
        onLog: (String) -> Unit
    ): AiVideoEditExecutionResult = withContext(Dispatchers.IO) {
        coroutineContext.ensureActive()
        val context = AppContextProvider.context
        val firebaseToken = BackendProxyClient.getFirebaseIdToken()
        val modelSpec = AiVideoEditorCatalog.findModel(params.selectedMode, params.selectedModelId)

        onLog("> [AI Video Editor] Mode: ${params.selectedMode.title} | Model: ${modelSpec.displayName} (${modelSpec.id})\n")

        // Step 1: Optional complementary Stability AI keyframe restyle / polish
        var stabilityFramePath: String? = null
        var stabilityFrameDataUrl: String? = null
        if (params.selectedMode.supportsStabilityAssist && params.stabilityAssistMode != StabilityVideoAssistMode.OFF) {
            onLog("> [Stability AI] Extracting representative video keyframe for ${params.stabilityAssistMode.label}...\n")
            val meta = inspectVideoMetadata(context, sourceVideoUrl)
            val keyframe = meta.keyframeBitmap
            if (keyframe != null) {
                val (savedPath, dataUrl) = runStabilityFrameAssist(
                    keyframe = keyframe,
                    params = params,
                    proxyBaseUrl = proxyBaseUrl,
                    firebaseToken = firebaseToken,
                    onLog = onLog
                )
                stabilityFramePath = savedPath
                stabilityFrameDataUrl = dataUrl
            } else {
                onLog("> [Stability AI] Keyframe extraction skipped for remote stream; continuing with Fal.ai pipeline.\n")
            }
        }

        coroutineContext.ensureActive()

        // Step 2: Prepare video URL / upload data URI cleanly
        val preparedVideoUrl = resolveVideoToProxyInput(context, sourceVideoUrl, onLog)
        val resolvedPrimaryRef = when {
            !referenceImageUrl.isNullOrBlank() -> resolveImageToDataUrlOrKeep(context, referenceImageUrl)
            !stabilityFrameDataUrl.isNullOrBlank() -> stabilityFrameDataUrl
            else -> null
        }
        val resolvedAllRefImages = buildList {
            if (!resolvedPrimaryRef.isNullOrBlank()) add(resolvedPrimaryRef)
            params.additionalReferenceImageUrls
                .take((modelSpec.maxReferenceImages - 1).coerceAtLeast(0))
                .forEach { extra ->
                    val encoded = resolveImageToDataUrlOrKeep(context, extra)
                    if (encoded.isNotBlank() && !contains(encoded)) add(encoded)
                }
        }
        if (resolvedAllRefImages.size > 1) {
            onLog("> [Multi-Reference] Attached ${resolvedAllRefImages.size} reference images for ${modelSpec.displayName}.\n")
        }

        coroutineContext.ensureActive()

        // Step 3: Submit to Fal.ai async queue via BackendProxyClient
        val submitRes = submitToQueue(
            modelId = modelSpec.id,
            preparedVideoUrl = preparedVideoUrl,
            resolvedRefImageUrl = resolvedPrimaryRef,
            resolvedAllRefImages = resolvedAllRefImages,
            stabilityGuideUrl = stabilityFrameDataUrl,
            params = params,
            firebaseToken = firebaseToken,
            proxyBaseUrl = proxyBaseUrl,
            onLog = onLog
        )

        persistRequestId(submitRes.requestId)
        onRequestIdReceived(submitRes.requestId)

        // Step 4: Poll every 5s (IN_QUEUE, IN_PROGRESS, COMPLETED, FAILED, 10m timeout)
        pollStatus(
            statusUrl = submitRes.statusUrl,
            firebaseToken = firebaseToken,
            proxyBaseUrl = proxyBaseUrl,
            onLog = onLog
        )

        coroutineContext.ensureActive()

        // Step 5: Retrieve final edited video URL(s)
        val retrieved = retrieveResult(
            responseUrl = submitRes.responseUrl,
            firebaseToken = firebaseToken,
            proxyBaseUrl = proxyBaseUrl,
            onLog = onLog
        )

        // Step 6: Cache a local copy if accessible so Before/After playback & offline export work smoothly
        val cachedLocalPath = cacheEditedVideoLocally(context, retrieved.primaryUrl, onLog)

        AiVideoEditExecutionResult(
            outputVideoUrl = cachedLocalPath ?: retrieved.primaryUrl,
            localCachedFilePath = cachedLocalPath,
            secondaryOutputUrl = retrieved.secondaryUrl,
            secondaryOutputLabel = retrieved.secondaryLabel,
            requestId = submitRes.requestId,
            modelUsed = modelSpec.id,
            stabilityReferenceFramePath = stabilityFramePath,
            summaryNote = "${params.selectedMode.title} completed via ${modelSpec.displayName}" +
                if (stabilityFramePath != null) " + Stability AI (${params.stabilityModel})" else ""
        )
    }

    private suspend fun runStabilityFrameAssist(
        keyframe: Bitmap,
        params: AiVideoEditorParametersState,
        proxyBaseUrl: String,
        firebaseToken: String?,
        onLog: (String) -> Unit
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val context = AppContextProvider.context
        val resolvedProxyUrl = BackendProxyClient.resolveEndpoint(proxyBaseUrl, "/api/image")
        val modelLower = params.stabilityModel.lowercase()
        val endpointPath = when {
            modelLower.startsWith("sd3") -> "sd3"
            modelLower == "ultra" -> "ultra"
            else -> "core"
        }

        val jpegBytes = ByteArrayOutputStream().use { baos ->
            keyframe.compress(Bitmap.CompressFormat.JPEG, 92, baos)
            baos.toByteArray()
        }
        val inputDataUri = "data:image/jpeg;base64," + Base64.encodeToString(jpegBytes, Base64.NO_WRAP)

        val effectivePrompt = buildString {
            if (params.stabilityAssistMode == StabilityVideoAssistMode.FRAME_UPSCALE_POLISH) {
                append("ultra sharp 4K photorealistic frame restoration, crisp edges, clean textures, natural lighting")
                if (params.prompt.isNotBlank()) append(", ${params.prompt.trim()}")
            } else {
                append(params.prompt.trim().ifBlank { params.stylePreset })
                if (params.selectedMode == AiVideoEditMode.STYLE_TRANSFER && !params.prompt.contains(params.stylePreset, ignoreCase = true)) {
                    append(", ${params.stylePreset}")
                }
            }
        }

        val payload = JSONObject().apply {
            put("provider", "stability")
            put("endpoint", endpointPath)
            put("model", params.stabilityModel)
            put("mode", "image-to-image")
            put("image", inputDataUri)
            put("image_url", inputDataUri)
            put("strength", params.stabilityStrength.coerceIn(0.25f, 0.90f).toDouble())
            put("prompt", effectivePrompt)
            if (params.negativePrompt.isNotBlank()) {
                put("negative_prompt", params.negativePrompt.trim())
            }
            put("output_format", "png")
        }

        val request = Request.Builder()
            .url(resolvedProxyUrl)
            .withProxyAuth("Bearer", firebaseToken)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaTypeOrNull()))
            .build()

        onLog("> [Stability AI] Dispatching ${params.stabilityModel} frame guidance to $resolvedProxyUrl...\n")

        httpClient.newCall(request).execute().use { response ->
            val contentType = response.header("Content-Type").orEmpty().lowercase()
            if (!response.isSuccessful) {
                val errBody = response.body?.string().orEmpty()
                val safeErr = BackendProxyClient.sanitizeForDisplay(errBody, proxyBaseUrl)
                throw IllegalStateException("Stability AI Assist Error (${response.code}): $safeErr")
            }

            val outDir = File(context.filesDir, "edited_videos").apply { mkdirs() }
            val outFile = File(outDir, "stability_guide_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.png")

            val outBytes: ByteArray = if (contentType.startsWith("image/")) {
                response.body?.bytes() ?: throw IllegalStateException("Stability AI returned empty image.")
            } else {
                val bodyStr = response.body?.string().orEmpty()
                val json = JSONObject(bodyStr)
                val b64 = json.optString("image", "").ifBlank { json.optString("b64_json", "") }
                if (b64.isNotBlank()) {
                    Base64.decode(b64.substringAfter("base64,", b64), Base64.DEFAULT)
                } else {
                    val imgUrl = json.optString("url")
                        .ifBlank { json.optString("image_url") }
                        .ifBlank { json.optJSONArray("images")?.optJSONObject(0)?.optString("url").orEmpty() }
                    if (imgUrl.isBlank()) {
                        throw IllegalStateException("Stability AI returned no image URL or base64 payload.")
                    }
                    downloadBytesFromUrl(imgUrl)
                }
            }

            FileOutputStream(outFile).use { it.write(outBytes) }
            val dataUrl = "data:image/png;base64," + Base64.encodeToString(outBytes, Base64.NO_WRAP)
            onLog("> [Stability AI] Enhanced reference frame ready (${outFile.name}).\n")
            return@withContext outFile.absolutePath to dataUrl
        }
    }

    private suspend fun submitToQueue(
        modelId: String,
        preparedVideoUrl: String,
        resolvedRefImageUrl: String?,
        resolvedAllRefImages: List<String>,
        stabilityGuideUrl: String?,
        params: AiVideoEditorParametersState,
        firebaseToken: String?,
        proxyBaseUrl: String,
        onLog: (String) -> Unit
    ): VideoEditorQueueSubmitResponse {
        val submitUrl = BackendProxyClient.resolveEndpoint(proxyBaseUrl, "/api/video")

        // Bria/BiRefNet only remove backgrounds; if user picked AI Scene Prompt Swap, route to FLUX.3 Edit Video
        val initialModelId = if (
            params.selectedMode == AiVideoEditMode.BG_REMOVE_REPLACE &&
            params.bgReplaceMode == AiVideoBgReplaceMode.AI_PROMPT_SCENE &&
            (modelId.contains("bria/") || modelId.contains("birefnet"))
        ) {
            onLog("> [Fal Routing] Routing AI scene backdrop prompt swap to blackforestlabs/flux-3/edit-video...\n")
            "blackforestlabs/flux-3/edit-video"
        } else {
            modelId
        }

        val candidates = buildList {
            add(initialModelId)
            val alt = if (initialModelId.startsWith("fal-ai/")) {
                initialModelId.removePrefix("fal-ai/")
            } else {
                "fal-ai/$initialModelId"
            }
            if (alt.isNotBlank() && alt != initialModelId) {
                add(alt)
            }
            // If decart/lucy-2-5/realtime is rejected on queue endpoint, cleanly fall back to async decart/lucy-restyle
            if (initialModelId.equals("decart/lucy-2-5/realtime", ignoreCase = true)) {
                add("decart/lucy-restyle")
            }
            // If legacy luma-dream-machine namespace returns 404 on Fal, seamlessly fall back to luma/agent/ray/v3.2/reframe
            if (initialModelId.contains("luma-dream-machine", ignoreCase = true) && initialModelId.contains("reframe", ignoreCase = true)) {
                add("luma/agent/ray/v3.2/reframe")
            }
        }

        var lastError: Exception? = null
        for ((idx, candidateModel) in candidates.withIndex()) {
            onLog("> [Fal Video Queue] Submitting job to $candidateModel via secure proxy...\n")

            val requestJson = buildQueueRequestJson(
                targetModelId = candidateModel,
                preparedVideoUrl = preparedVideoUrl,
                resolvedRefImageUrl = resolvedRefImageUrl,
                resolvedAllRefImages = resolvedAllRefImages,
                stabilityGuideUrl = stabilityGuideUrl,
                params = params
            )

            val request = Request.Builder()
                .url(submitUrl)
                .withProxyAuth("Key", firebaseToken)
                .header("Content-Type", "application/json")
                .post(requestJson.toString().toRequestBody("application/json".toMediaTypeOrNull()))
                .build()

            try {
                val responseBody = executeWithExponentialBackoff(request, "Fal Video Editor Submit", onLog)
                val responseJson = JSONObject(responseBody)

                // Handle synchronous instant-return endpoints gracefully if proxy resolves immediately
                val immediateUrl = extractVideoUrlFromJson(responseJson)
                val requestId = responseJson.optString("request_id")
                if (requestId.isBlank() && !immediateUrl.isNullOrBlank()) {
                    val syntheticId = "sync-${UUID.randomUUID().toString().take(8)}"
                    return VideoEditorQueueSubmitResponse(
                        requestId = syntheticId,
                        statusUrl = "SYNC_DONE:$immediateUrl",
                        responseUrl = "SYNC_DONE:$immediateUrl"
                    )
                }

                if (requestId.isBlank()) {
                    val safeBody = BackendProxyClient.sanitizeForDisplay(responseBody, proxyBaseUrl)
                    throw IllegalStateException("Video editor queue submission failed (missing request_id): $safeBody")
                }

                val statusUrl = responseJson.optString("status_url").ifBlank {
                    "https://queue.fal.run/$candidateModel/requests/$requestId/status"
                }
                val responseUrl = responseJson.optString("response_url").ifBlank {
                    "https://queue.fal.run/$candidateModel/requests/$requestId"
                }

                onLog("> [Fal Video Queue] Queued! Request ID: $requestId\n")
                return VideoEditorQueueSubmitResponse(requestId, statusUrl, responseUrl)
            } catch (e: IllegalStateException) {
                lastError = e
                val msg = e.message.orEmpty()
                val isRouteFallbackable = msg.contains("HTTP 404", ignoreCase = true) ||
                    msg.contains("HTTP 405", ignoreCase = true) ||
                    msg.contains("not found", ignoreCase = true) ||
                    msg.contains("realtime", ignoreCase = true)
                if (isRouteFallbackable && idx < candidates.lastIndex) {
                    val nextModel = candidates[idx + 1]
                    onLog("> [Endpoint Fallback] $candidateModel unavailable on queue; trying $nextModel...\n")
                    continue
                }
                throw e
            }
        }
        throw lastError ?: IllegalStateException("Video editor queue submission failed.")
    }

    private fun buildQueueRequestJson(
        targetModelId: String,
        preparedVideoUrl: String,
        resolvedRefImageUrl: String?,
        resolvedAllRefImages: List<String>,
        stabilityGuideUrl: String?,
        params: AiVideoEditorParametersState
    ): JSONObject {
        val effectivePrompt = buildEffectivePrompt(params)
        val parsedSeed = params.seed.trim().toIntOrNull()
        val mLower = targetModelId.lowercase()
        val isWanRef = mLower.contains("wan/") && mLower.contains("reference-to-video")
        val isHappyWan = mLower.contains("happy-wan")
        val isRecastPro = mLower.contains("recast-pro")
        val isKlingO3_4k = mLower.contains("kling-video/o3/4k")
        val isGrokImagine = mLower.contains("xai/grok-imagine-video")
        val isLucy25 = mLower.contains("decart/lucy-2-5")
        val isSeedanceRef = mLower.contains("seedance") && mLower.contains("reference-to-video")
        val isLumaRay = mLower.contains("luma/") || mLower.contains("luma-dream-machine")
        val isLtxAlphaGen = mLower.contains("ltx-2.5/alpha-gen")
        val isLtxReframe = mLower.contains("ltx-2.5/reframe")
        val isLumaFlashReframe = mLower.contains("ray-2-flash/reframe")
        val isMiniMaxReframe = mLower.contains("minimax/h3-max/reframe-video")

        val normalizedResolution = when {
            isLumaRay && params.resolution.equals("480p", ignoreCase = true) -> "540p"
            isLumaRay && params.resolution.equals("4K", ignoreCase = true) -> "1080p"
            (isHappyWan || isRecastPro) && params.resolution.equals("4K", ignoreCase = true) -> "1080p"
            (isGrokImagine || isLucy25) && (params.resolution.equals("1080p", ignoreCase = true) || params.resolution.equals("4K", ignoreCase = true)) -> "720p"
            else -> params.resolution
        }

        return JSONObject().apply {
            put("provider", "fal")
            put("model", targetModelId)

            if (isWanRef || isSeedanceRef) {
                put("video_urls", JSONArray().apply { put(preparedVideoUrl) })
            } else {
                put("video_url", preparedVideoUrl)
            }

            when (params.selectedMode) {
                AiVideoEditMode.PROMPT_EDIT -> {
                    when {
                        isHappyWan -> {
                            put("prompt", effectivePrompt)
                            if (normalizedResolution != "auto") put("resolution", normalizedResolution)
                            put("audio", params.keepOriginalAudio)
                            put("enable_safety_checker", true)
                            if (resolvedAllRefImages.isNotEmpty()) {
                                val refsArr = JSONArray().apply { resolvedAllRefImages.forEach { put(it) } }
                                put("reference_image_urls", refsArr)
                                put("image_urls", refsArr)
                                if (resolvedAllRefImages.size == 1) {
                                    put("image_url", resolvedAllRefImages.first())
                                }
                            }
                        }
                        isGrokImagine -> {
                            put("prompt", effectivePrompt)
                            if (normalizedResolution != "auto") put("resolution", normalizedResolution)
                            put("enable_safety_checker", true)
                        }
                        isLucy25 -> {
                            put("prompt", effectivePrompt)
                            put("enhance_prompt", true)
                            if (normalizedResolution != "auto") put("resolution", normalizedResolution)
                            if (resolvedAllRefImages.isNotEmpty()) {
                                put("image_url", resolvedAllRefImages.first())
                            }
                        }
                        isKlingO3_4k -> {
                            val basePrompt = effectivePrompt.ifBlank { "Apply seamless 4K video edit preserving motion and identity" }
                            val finalPrompt = if (resolvedAllRefImages.isNotEmpty() &&
                                !basePrompt.contains("@Element", ignoreCase = true) &&
                                !basePrompt.contains("@Image", ignoreCase = true)
                            ) {
                                "Using @Element1, $basePrompt"
                            } else {
                                basePrompt
                            }
                            put("prompt", finalPrompt)
                            put("keep_audio", params.keepOriginalAudio)
                            if (resolvedAllRefImages.isNotEmpty()) {
                                put("elements", JSONArray().apply {
                                    put(JSONObject().apply {
                                        put("frontal_image_url", resolvedAllRefImages.first())
                                        if (resolvedAllRefImages.size > 1) {
                                            put("reference_image_urls", JSONArray().apply {
                                                resolvedAllRefImages.drop(1).forEach { put(it) }
                                            })
                                        }
                                    })
                                })
                                put("image_urls", JSONArray().apply {
                                    resolvedAllRefImages.forEach { put(it) }
                                })
                            }
                        }
                        else -> {
                            val finalPrompt = when {
                                (isWanRef || isSeedanceRef) && !effectivePrompt.contains("@Video1", ignoreCase = true) ->
                                    "Using @Video1, $effectivePrompt"
                                else -> effectivePrompt
                            }
                            put("prompt", finalPrompt)
                            if (params.negativePrompt.isNotBlank() && !isLumaRay) {
                                put("negative_prompt", params.negativePrompt.trim())
                            }
                            if (!isLumaRay && !isWanRef && !isSeedanceRef) {
                                put("strength", params.strength.coerceIn(0.15f, 0.95f).toDouble())
                            }
                            if (!isWanRef) {
                                put("keep_audio", params.keepOriginalAudio)
                            }
                            if (normalizedResolution != "auto") put("resolution", normalizedResolution)
                            if (!resolvedRefImageUrl.isNullOrBlank()) {
                                if (isSeedanceRef) {
                                    put("image_urls", JSONArray().apply { put(resolvedRefImageUrl) })
                                } else {
                                    put("image_url", resolvedRefImageUrl)
                                    put("reference_image_urls", JSONArray().apply { put(resolvedRefImageUrl) })
                                }
                            }
                        }
                    }
                }

                AiVideoEditMode.STYLE_TRANSFER -> {
                    val finalPrompt = when {
                        isWanRef && !effectivePrompt.contains("@Video1", ignoreCase = true) ->
                            "Restyle @Video1: $effectivePrompt"
                        else -> effectivePrompt
                    }
                    put("prompt", finalPrompt)
                    if (params.negativePrompt.isNotBlank()) put("negative_prompt", params.negativePrompt.trim())
                    if (!isWanRef) {
                        put("strength", params.strength.coerceIn(0.20f, 0.95f).toDouble())
                        put("keep_audio", params.keepOriginalAudio)
                    }
                    if (normalizedResolution != "auto") put("resolution", normalizedResolution)
                    val styleRef = resolvedRefImageUrl ?: stabilityGuideUrl
                    if (!styleRef.isNullOrBlank()) {
                        put("image_url", styleRef)
                        put("style_reference_url", styleRef)
                    }
                }

                AiVideoEditMode.OBJECT_SWAP -> {
                    when {
                        isRecastPro -> {
                            // fal-ai/recast-pro requires video_url + reference_image_urls (1..10 photos)
                            if (resolvedAllRefImages.isNotEmpty()) {
                                put("reference_image_urls", JSONArray().apply {
                                    resolvedAllRefImages.take(10).forEach { put(it) }
                                })
                            }
                        }
                        isKlingO3_4k -> {
                            val basePrompt = effectivePrompt.ifBlank { "Replace the target subject with @Element1 cleanly preserving motion and lighting" }
                            val finalPrompt = if (resolvedAllRefImages.isNotEmpty() &&
                                !basePrompt.contains("@Element", ignoreCase = true) &&
                                !basePrompt.contains("@Image", ignoreCase = true)
                            ) {
                                "Replace target subject with @Element1: $basePrompt"
                            } else {
                                basePrompt
                            }
                            put("prompt", finalPrompt)
                            put("keep_audio", params.keepOriginalAudio)
                            if (resolvedAllRefImages.isNotEmpty()) {
                                put("elements", JSONArray().apply {
                                    put(JSONObject().apply {
                                        put("frontal_image_url", resolvedAllRefImages.first())
                                        if (resolvedAllRefImages.size > 1) {
                                            put("reference_image_urls", JSONArray().apply {
                                                resolvedAllRefImages.drop(1).forEach { put(it) }
                                            })
                                        }
                                    })
                                })
                                put("image_urls", JSONArray().apply {
                                    resolvedAllRefImages.forEach { put(it) }
                                })
                            }
                        }
                        else -> {
                            put("prompt", effectivePrompt)
                            if (params.negativePrompt.isNotBlank()) put("negative_prompt", params.negativePrompt.trim())
                            if (!mLower.contains("recast")) {
                                put("strength", params.strength.coerceIn(0.20f, 0.95f).toDouble())
                            }
                            put("keep_audio", params.keepOriginalAudio)
                            if (!resolvedRefImageUrl.isNullOrBlank()) {
                                put("reference_image_urls", JSONArray().apply { put(resolvedRefImageUrl) })
                                if (!mLower.contains("recast")) {
                                    put("image_url", resolvedRefImageUrl)
                                }
                                if (mLower.contains("kling-video/o3") || mLower.contains("kling-video/o1")) {
                                    put("elements", JSONArray().apply {
                                        put(JSONObject().apply {
                                            put("frontal_image_url", resolvedRefImageUrl)
                                        })
                                    })
                                }
                            }
                        }
                    }
                }

                AiVideoEditMode.UPSCALE_ENHANCE -> {
                    when {
                        mLower.contains("bytedance-upscaler") -> {
                            val bdRes = when (params.resolution.lowercase()) {
                                "4k", "8k" -> "4k"
                                "2k" -> "2k"
                                else -> "1080p"
                            }
                            put("target_resolution", bdRes)
                            put("enhancement_preset", params.byteDancePreset)
                            put("enhancement_tier", params.byteDanceTier)
                        }
                        mLower.contains("topaz/upscale/video/generative") -> {
                            put("model", params.topazGenerativeModel)
                            put("upscale_factor", params.upscaleFactor.coerceIn(2, 4).toDouble())
                            put("H264_output", true)
                            put("enable_safety_checker", true)
                        }
                        mLower.contains("kandinsky/video-sr") -> {
                            // Kandinsky Video SR 2.0 requires string enum: "2", "2.25", or "4"
                            val kFactor = if (params.upscaleFactor >= 4) "4" else "2"
                            put("upscale_factor", kFactor)
                        }
                        mLower.contains("ltx-2.5/upscale") -> {
                            val ltxRes = when (params.resolution.uppercase()) {
                                "8K" -> "8K"
                                "4K" -> "4K"
                                else -> "1080p"
                            }
                            put("resolution", ltxRes)
                        }
                        else -> {
                            put("upscale_factor", params.upscaleFactor.coerceIn(2, 4))
                            if (mLower.contains("seedvr")) {
                                put("upscale_mode", "factor")
                                put("noise_scale", (1f - params.strength).coerceIn(0.05f, 0.6f).toDouble())
                            }
                            if (!stabilityGuideUrl.isNullOrBlank() && !mLower.contains("topaz") && !mLower.contains("seedvr")) {
                                put("reference_image_url", stabilityGuideUrl)
                            }
                        }
                    }
                }

                AiVideoEditMode.BG_REMOVE_REPLACE -> {
                    if (isLtxAlphaGen) {
                        // lightricks/ltx-2.5/alpha-gen requires only video_url and returns matte_video + cutout_video
                    } else if (mLower.contains("flux-3/edit-video")) {
                        val bgPrompt = effectivePrompt.ifBlank { "clean modern studio backdrop" }
                        put("prompt", "Replace the background behind the main subject with: $bgPrompt")
                        put("keep_audio", params.keepOriginalAudio)
                        if (!resolvedRefImageUrl.isNullOrBlank()) {
                            put("image_url", resolvedRefImageUrl)
                        }
                    } else if (mLower.contains("bria/")) {
                        // Bria expects capitalized named color enums and webm_vp9 when Transparent
                        when (params.bgReplaceMode) {
                            AiVideoBgReplaceMode.TRANSPARENT_CLEAN -> {
                                put("background_color", "Transparent")
                                put("output_container_and_codec", "webm_vp9")
                            }
                            AiVideoBgReplaceMode.SOLID_COLOR -> {
                                put("background_color", mapHexToBriaColorEnum(params.bgColorHex))
                                put("output_container_and_codec", "mp4_h264")
                            }
                            AiVideoBgReplaceMode.AI_PROMPT_SCENE -> {
                                put("background_color", "Green")
                                put("output_container_and_codec", "mp4_h264")
                            }
                        }
                    }
                    // Note: fal-ai/birefnet/v2/video and lightricks/ltx-2.5/alpha-gen require only video_url
                }

                AiVideoEditMode.REFRAME_EXPAND -> {
                    val ratio = if (params.aspectRatio == "auto") "9:16" else params.aspectRatio
                    when {
                        isMiniMaxReframe -> {
                            val mmRatio = if (ratio in setOf("16:9", "9:16", "1:1", "4:3", "3:4", "21:9", "9:21")) ratio else "9:16"
                            val mmRes = when (params.resolution.lowercase()) {
                                "480p" -> "480p"
                                "1080p", "4k", "8k", "2k" -> "1080p"
                                else -> "768p"
                            }
                            put("aspect_ratio", mmRatio)
                            put("resolution", mmRes)
                            if (effectivePrompt.isNotBlank()) put("prompt", effectivePrompt)
                            put("enable_safety_checker", true)
                        }
                        isLtxReframe -> {
                            val ltxRatio = if (ratio in setOf("1:1", "4:5", "5:4", "9:16", "16:9")) ratio else "9:16"
                            val ltxRes = if (params.resolution.equals("720p", true) || params.resolution.equals("480p", true)) "720p" else "1080p"
                            put("aspect_ratio", ltxRatio)
                            put("resolution", ltxRes)
                            put("enable_safety_checker", true)
                        }
                        isLumaFlashReframe -> {
                            val lumaRatio = if (ratio in setOf("16:9", "9:16", "1:1", "4:3", "3:4", "21:9", "9:21")) ratio else "9:16"
                            put("aspect_ratio", lumaRatio)
                            if (effectivePrompt.isNotBlank()) put("prompt", effectivePrompt)
                        }
                        else -> {
                            put("aspect_ratio", ratio)
                            if (effectivePrompt.isNotBlank()) put("prompt", effectivePrompt)
                            put("resolution", normalizedResolution)
                            if (!isLumaRay) {
                                put("keep_audio", params.keepOriginalAudio)
                            }
                        }
                    }
                }

                AiVideoEditMode.EXTEND_CLIP -> {
                    val basePrompt = effectivePrompt.ifBlank { "Continue the motion smoothly forward" }
                    when {
                        isHappyWan -> {
                            val happyPrompt = if (basePrompt.contains("Video 1", ignoreCase = true)) {
                                basePrompt
                            } else {
                                "Extend Video 1: $basePrompt"
                            }
                            val happyRes = when (params.resolution.lowercase()) {
                                "480p" -> "480p"
                                "720p", "768p" -> "720p"
                                else -> "1080p"
                            }
                            put("prompt", happyPrompt)
                            put("duration", params.extendSeconds.coerceIn(2, 45))
                            put("resolution", happyRes)
                            put("audio", params.keepOriginalAudio)
                            put("enable_safety_checker", true)
                            if (resolvedAllRefImages.isNotEmpty()) {
                                val refsArr = JSONArray().apply { resolvedAllRefImages.forEach { put(it) } }
                                put("reference_image_urls", refsArr)
                                put("image_urls", refsArr)
                            }
                        }
                        mLower.contains("ltx-2.3") -> {
                            val ltxRes = when (params.resolution.lowercase()) {
                                "1080p", "4k", "8k", "2k" -> "1080p"
                                "720p", "480p" -> "720p"
                                else -> "Auto"
                            }
                            val frameCount = (params.extendSeconds.coerceIn(2, 10) * 24) + 1
                            put("prompt", basePrompt)
                            put("extend_direction", "forward")
                            put("number_of_frames", frameCount)
                            put("resolution", ltxRes)
                            put("match_input_fps", true)
                            put("generate_audio", params.keepOriginalAudio)
                        }
                        mLower.contains("flux-3/extend-video") -> {
                            val fluxRes = if (params.resolution.equals("1080p", ignoreCase = true)) "1080p" else "720p"
                            val maxFluxSecs = if (mLower.contains("draft")) 15 else 20
                            put("prompt", basePrompt)
                            put("duration", params.extendSeconds.coerceIn(5, maxFluxSecs))
                            put("resolution", fluxRes)
                            if (params.aspectRatio != "auto") put("aspect_ratio", params.aspectRatio)
                            put("generate_audio", params.keepOriginalAudio)
                            put("safety_tolerance", 2)
                        }
                        mLower.contains("minimax/h3-max/extend-video") -> {
                            val mmRes = when (params.resolution.uppercase()) {
                                "480P" -> "480P"
                                "1080P" -> "1080P"
                                "2K", "4K", "8K" -> "2K"
                                else -> "768P"
                            }
                            put("prompt", basePrompt)
                            put("duration", params.extendSeconds.coerceIn(1, 15))
                            put("resolution", mmRes)
                            put("prompt_optimizer", true)
                            put("return_full_video", params.miniMaxExtendReturnFull)
                        }
                        else -> {
                            put("prompt", basePrompt)
                            put("duration", "${params.extendSeconds}s")
                            if (params.aspectRatio != "auto") put("aspect_ratio", params.aspectRatio)
                            put("resolution", normalizedResolution)
                            put("keep_audio", params.keepOriginalAudio)
                        }
                    }
                }
            }

            if (parsedSeed != null && !isGrokImagine && !isHappyWan && !isLtxAlphaGen && !isLtxReframe && !isLumaFlashReframe) {
                put("seed", parsedSeed)
            }
        }
    }

    private suspend fun pollStatus(
        statusUrl: String,
        firebaseToken: String?,
        proxyBaseUrl: String,
        onLog: (String) -> Unit
    ) {
        if (statusUrl.startsWith("SYNC_DONE:")) {
            onLog("> [Fal Video Queue] Completed synchronously!\n")
            return
        }

        onLog("> [Queue Polling] Checking job status every 5s (Max 10m)...\n")
        val startTime = System.currentTimeMillis()
        var completed = false

        while (!completed) {
            coroutineContext.ensureActive()
            if (System.currentTimeMillis() - startTime > MAX_TIMEOUT_MS) {
                throw IllegalStateException("AI Video editing timed out after 10 minutes.")
            }

            delay(POLL_INTERVAL_MS)
            coroutineContext.ensureActive()

            val resolvedProxy = BackendProxyClient.resolveEndpoint(proxyBaseUrl, "/api/video")
            val targetStatusUrl = "$resolvedProxy?statusUrl=" + URLEncoder.encode(statusUrl, "UTF-8")

            val statusRequest = Request.Builder()
                .url(targetStatusUrl)
                .withProxyAuth("Key", firebaseToken)
                .get()
                .build()

            try {
                val statusBody = executeWithExponentialBackoff(statusRequest, "Status Check", onLog)
                val statusJson = JSONObject(statusBody)
                val status = statusJson.optString("status", "").uppercase()
                val queuePosition = statusJson.optInt("queue_position", -1)
                val queueDetail = if (queuePosition >= 0) " (Queue Position: $queuePosition)" else ""
                onLog("> [Status] $status$queueDetail\n")

                when (status) {
                    "COMPLETED" -> completed = true
                    "FAILED" -> {
                        val rawErr = statusJson.optString("error", "Unknown Fal.ai video editing failure.")
                        val safeErr = BackendProxyClient.sanitizeForDisplay(rawErr, proxyBaseUrl)
                        throw IllegalStateException("Fal.ai Video Edit Failed: $safeErr")
                    }
                    "IN_QUEUE", "IN_PROGRESS" -> {
                        // Continue polling
                    }
                    else -> {
                        if (extractVideoUrlFromJson(statusJson) != null) {
                            completed = true
                        } else {
                            onLog("> [Status] Waiting on state '$status'...\n")
                        }
                    }
                }
            } catch (e: IllegalStateException) {
                if (e.message?.contains("Video Edit Failed", ignoreCase = true) == true) throw e
                val safeMsg = BackendProxyClient.sanitizeForDisplay(e.localizedMessage.orEmpty(), proxyBaseUrl)
                onLog("> [Polling Warning] $safeMsg. Retrying...\n")
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                val safeMsg = BackendProxyClient.sanitizeForDisplay(e.localizedMessage.orEmpty(), proxyBaseUrl)
                onLog("> [Polling Warning] $safeMsg. Retrying...\n")
            }
        }
    }

    private suspend fun retrieveResult(
        responseUrl: String,
        firebaseToken: String?,
        proxyBaseUrl: String,
        onLog: (String) -> Unit
    ): RetrievedVideoOutputs {
        if (responseUrl.startsWith("SYNC_DONE:")) {
            return RetrievedVideoOutputs(primaryUrl = responseUrl.removePrefix("SYNC_DONE:"))
        }

        val resolvedProxy = BackendProxyClient.resolveEndpoint(proxyBaseUrl, "/api/video")
        val targetResultUrl = "$resolvedProxy?statusUrl=" + URLEncoder.encode(responseUrl, "UTF-8")

        val resultRequest = Request.Builder()
            .url(targetResultUrl)
            .withProxyAuth("Key", firebaseToken)
            .get()
            .build()

        val resultBody = executeWithExponentialBackoff(resultRequest, "Retrieve Video Result", onLog)
        val resultJson = JSONObject(resultBody)

        val matteUrl = resultJson.optJSONObject("matte_video")?.optString("url")?.takeIf { it.isNotBlank() }
        val cutoutUrl = resultJson.optJSONObject("cutout_video")?.optString("url")?.takeIf { it.isNotBlank() }

        if (matteUrl != null && cutoutUrl != null) {
            onLog("> [Alpha Matte MP4] $matteUrl\n")
            onLog("> [ProRes 4444 + Alpha MOV] $cutoutUrl\n")
            return RetrievedVideoOutputs(
                primaryUrl = matteUrl,
                secondaryUrl = cutoutUrl,
                secondaryLabel = "ProRes 4444 Cutout (.mov)"
            )
        }

        val extracted = extractVideoUrlFromJson(resultJson)
            ?: throw IllegalStateException("Completed response missing output video URL.")
        onLog("> [Complete] Output video ready: $extracted\n")
        return RetrievedVideoOutputs(primaryUrl = extracted)
    }

    private fun extractVideoUrlFromJson(json: JSONObject): String? {
        json.optJSONObject("video")?.optString("url")?.takeIf { it.isNotBlank() }?.let { return it }
        json.optJSONObject("matte_video")?.optString("url")?.takeIf { it.isNotBlank() }?.let { return it }
        json.optJSONObject("cutout_video")?.optString("url")?.takeIf { it.isNotBlank() }?.let { return it }
        json.optJSONObject("output")?.optString("url")?.takeIf { it.isNotBlank() }?.let { return it }
        json.optJSONObject("output")?.optJSONObject("video")?.optString("url")?.takeIf { it.isNotBlank() }?.let { return it }
        json.optString("video_url").takeIf { it.isNotBlank() }?.let { return it }
        json.optString("url").takeIf { it.isNotBlank() }?.let { return it }
        return null
    }

    private suspend fun executeWithExponentialBackoff(
        request: Request,
        actionName: String,
        onLog: (String) -> Unit,
        maxRetries: Int = 3
    ): String = withContext(Dispatchers.IO) {
        var lastException: Exception? = null
        var currentDelayMs = 1500L

        for (attempt in 1..maxRetries) {
            coroutineContext.ensureActive()
            try {
                httpClient.newCall(request).execute().use { response ->
                    val responseBody = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        return@withContext responseBody
                    }
                    if (response.code >= 500 && attempt < maxRetries) {
                        throw IOException("Transient server error (${response.code})")
                    }
                    val safeBody = BackendProxyClient.sanitizeForDisplay(responseBody)
                    throw IllegalStateException("API returned HTTP ${response.code}: $safeBody")
                }
            } catch (e: IOException) {
                lastException = e
                if (attempt < maxRetries) {
                    val safeMsg = BackendProxyClient.sanitizeForDisplay(e.localizedMessage.orEmpty())
                    onLog("> [Connection Retry] $actionName ($safeMsg). Retrying in ${currentDelayMs / 1000}s...\n")
                    delay(currentDelayMs)
                    currentDelayMs *= 2
                }
            }
        }
        throw lastException ?: IllegalStateException("Failed $actionName after $maxRetries attempts.")
    }

    private fun resolveVideoToProxyInput(
        context: Context,
        videoUrlOrUri: String,
        onLog: (String) -> Unit
    ): String {
        val trimmed = videoUrlOrUri.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("data:")) {
            return trimmed
        }

        onLog("> [Upload Prep] Encoding local video clip for secure proxy upload...\n")
        val uri = when {
            trimmed.startsWith("content://") -> Uri.parse(trimmed)
            trimmed.startsWith("file://") -> Uri.fromFile(File(trimmed.removePrefix("file://")))
            else -> Uri.fromFile(File(trimmed))
        }

        val sizeBytes: Long = runCatching {
            if (uri.scheme == "content") {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            } else {
                File(uri.path.orEmpty()).length()
            }
        }.getOrDefault(-1L)

        if (sizeBytes > MAX_VIDEO_UPLOAD_BYTES) {
            val mb = String.format("%.1f", sizeBytes / (1024.0 * 1024.0))
            throw IllegalArgumentException(
                "Selected video ($mb MB) exceeds the 28 MB proxy upload limit. Please trim or pick a shorter clip."
            )
        }

        val mimeType = if (uri.scheme == "content") {
            context.contentResolver.getType(uri) ?: "video/mp4"
        } else {
            "video/mp4"
        }

        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > MAX_VIDEO_UPLOAD_BYTES) {
                    throw IllegalArgumentException("Video stream exceeds the 28 MB proxy upload limit.")
                }
                out.write(buf, 0, read)
            }
            out.toByteArray()
        } ?: throw IllegalStateException("Unable to read selected video file.")

        val mbStr = String.format("%.2f", bytes.size / (1024.0 * 1024.0))
        onLog("> [Upload Prep] Encoded $mbStr MB ($mimeType).\n")
        val base64Str = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return "data:$mimeType;base64,$base64Str"
    }

    private fun resolveImageToDataUrlOrKeep(context: Context, imageUrl: String): String {
        val trimmed = imageUrl.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("data:")) {
            return trimmed
        }
        return try {
            val uri = when {
                trimmed.startsWith("content://") -> Uri.parse(trimmed)
                trimmed.startsWith("file://") -> Uri.fromFile(File(trimmed.removePrefix("file://")))
                else -> Uri.fromFile(File(trimmed))
            }
            val mimeType = if (uri.scheme == "content") {
                context.contentResolver.getType(uri) ?: "image/jpeg"
            } else {
                "image/jpeg"
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.readBytes()
                "data:$mimeType;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
            } ?: trimmed
        } catch (e: Exception) {
            Log.e(tag, "Failed encoding reference image", e)
            trimmed
        }
    }

    private fun cacheEditedVideoLocally(
        context: Context,
        remoteUrl: String,
        onLog: (String) -> Unit
    ): String? {
        if (!remoteUrl.startsWith("http://") && !remoteUrl.startsWith("https://")) {
            return remoteUrl
        }
        return try {
            onLog("> [Local Cache] Caching edited MP4 for smooth Before/After playback...\n")
            val dir = File(context.filesDir, "edited_videos").apply { mkdirs() }
            val outFile = File(dir, "eddie_ai_edit_${System.currentTimeMillis()}.mp4")
            val req = Request.Builder().url(remoteUrl).get().build()
            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return null
                res.body?.byteStream()?.use { input ->
                    FileOutputStream(outFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }
            if (outFile.exists() && outFile.length() > 0L) outFile.absolutePath else null
        } catch (e: Exception) {
            Log.w(tag, "Video local cache skipped: ${e.message}")
            null
        }
    }

    private fun downloadBytesFromUrl(url: String): ByteArray {
        val req = Request.Builder().url(url).get().build()
        httpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("Failed downloading asset (${res.code})")
            return res.body?.bytes() ?: throw IOException("Empty asset response")
        }
    }

    private fun buildEffectivePrompt(params: AiVideoEditorParametersState): String {
        val raw = params.prompt.trim()
        return when (params.selectedMode) {
            AiVideoEditMode.STYLE_TRANSFER -> {
                if (raw.isBlank()) "Restyle the entire video into ${params.stylePreset} aesthetic while keeping motion consistent"
                else "$raw, in ${params.stylePreset} style"
            }
            AiVideoEditMode.UPSCALE_ENHANCE -> {
                raw.ifBlank { "High-resolution ${params.upscaleFactor}x video restoration, sharp crisp detail, zero artifacts" }
            }
            else -> raw
        }
    }

    private fun mapHexToBriaColorEnum(hex: String): String = when (hex.trim().uppercase()) {
        "#00FF00" -> "Green"
        "#0B0D12", "#000000" -> "Black"
        "#FFFFFF" -> "White"
        "#1565C0", "#0000FF" -> "Blue"
        "#FF6D00" -> "Orange"
        else -> "Green"
    }

    private fun clampBitmapMaxDim(bmp: Bitmap, maxDim: Int): Bitmap {
        val w = bmp.width
        val h = bmp.height
        val longest = maxOf(w, h)
        if (longest <= maxDim || longest <= 0) return bmp
        val ratio = maxDim.toFloat() / longest.toFloat()
        val nw = (w * ratio).toInt().coerceAtLeast(1)
        val nh = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bmp, nw, nh, true)
    }

    private fun persistRequestId(requestId: String) {
        try {
            val prefs = AppContextProvider.context.getSharedPreferences("FalVideoEditorPrefs", Context.MODE_PRIVATE)
            prefs.edit().putString("last_edit_request_id", requestId).apply()
        } catch (e: Exception) {
            Log.e(tag, "Failed saving requestId", e)
        }
    }
}

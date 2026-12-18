package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.util.Base64
import com.example.data.BackendProxyClient.withProxyAuth
import com.example.ui.graphics.AiBgReplaceMode
import com.example.ui.graphics.AiBgReplaceModel
import com.example.ui.graphics.AiBgRemoveModel
import com.example.ui.graphics.AiBrushStroke
import com.example.ui.graphics.AiEnhanceIntensity
import com.example.ui.graphics.AiEnhanceModel
import com.example.ui.graphics.AiExpandModel
import com.example.ui.graphics.AiGraphicsParametersState
import com.example.ui.graphics.AiGraphicsTool
import com.example.ui.graphics.AiInpaintModel
import com.example.ui.graphics.AiPrivacyBlurStyle
import com.example.ui.graphics.AiPrivacyModel
import com.example.ui.graphics.AiSmartCropModel
import com.example.ui.graphics.AiSmartCropRatio
import com.example.ui.graphics.AiSubjectPromptMode
import com.example.ui.graphics.AiSubjectSelectModel
import com.example.ui.graphics.AiUpscaleModel
import com.example.ui.graphics.DetectedPrivacyBox
import com.example.ui.graphics.GraphicsBitmapProcessor
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URL
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class AiGraphicsExecutionResult(
    val resultBitmap: Bitmap,
    val subjectCutoutBitmap: Bitmap? = null,
    val detectedBoxes: List<DetectedPrivacyBox> = emptyList(),
    val summaryNote: String
)

object AiGraphicsClient {

    private const val MAX_PROXY_IMAGE_DIM = 1536

    suspend fun executeTool(
        client: OkHttpClient,
        proxyBaseUrl: String,
        tool: AiGraphicsTool,
        sourceBitmap: Bitmap,
        params: AiGraphicsParametersState,
        brushStrokes: List<AiBrushStroke>,
        cachedSubjectCutout: Bitmap?,
        onProgressLog: (String) -> Unit
    ): AiGraphicsExecutionResult = withContext(Dispatchers.IO) {
        val firebaseToken = BackendProxyClient.getFirebaseIdToken()
        val rootProxy = BackendProxyClient.normalizeProxyRoot(proxyBaseUrl)

        val boundedSource = GraphicsBitmapProcessor.clampToMaxDimension(sourceBitmap, MAX_PROXY_IMAGE_DIM)

        when (tool) {
            AiGraphicsTool.BG_REMOVE -> {
                val model = params.bgRemoveModel
                if (model == AiBgRemoveModel.BRIA_GUIDED) {
                    require(params.bgRemoveGuidedPrompt.trim().isNotBlank()) {
                        "Enter a subject guidance prompt for Bria Guided (e.g., \"only the person\")."
                    }
                }
                onProgressLog("> Uploading image to secure proxy for AI Background Removal (${model.displayName})...\n")
                val cutout = requestSubjectCutout(
                    client = client,
                    rootProxy = rootProxy,
                    firebaseToken = firebaseToken,
                    source = boundedSource,
                    customEndpointSlug = "background-remove",
                    model = model,
                    guidedPrompt = params.bgRemoveGuidedPrompt,
                    extraOptions = JSONObject().apply {
                        put("model", model.endpoint)
                        put("refine_foreground", params.refineEdge)
                        put("alpha_matting", params.alphaMatting)
                        if (params.bgRemoveGuidedPrompt.isNotBlank()) {
                            put("prompt", params.bgRemoveGuidedPrompt.trim())
                        }
                    },
                    onProgressLog = onProgressLog
                )
                AiGraphicsExecutionResult(
                    resultBitmap = cutout,
                    subjectCutoutBitmap = cutout,
                    summaryNote = "Background removed with ${model.displayName} into transparent PNG (${cutout.width}×${cutout.height} px)."
                )
            }

            AiGraphicsTool.UPSCALE -> {
                val model = params.upscaleModel
                val scale = params.upscaleFactor.coerceIn(2, 4)
                val scaleLabel = when {
                    model == AiUpscaleModel.TOPAZ_TRANSPARENT -> "4x"
                    model.supportsScaleSelector -> "${scale}x"
                    else -> model.badge
                }
                val preserveSourceAlpha = (model == AiUpscaleModel.TOPAZ_TRANSPARENT || model == AiUpscaleModel.BRIA_EXACT) &&
                    boundedSource.hasAlpha()
                val sourceDataUri = bitmapToDataUri(boundedSource, usePng = preserveSourceAlpha)
                val cleanPrompt = params.upscalePrompt.trim()

                onProgressLog("> Running AI Smart Upscale (${model.displayName} · $scaleLabel)...\n")
                val dedicated = tryDedicatedGraphicsEndpoint(
                    client = client,
                    rootProxy = rootProxy,
                    firebaseToken = firebaseToken,
                    slug = "upscale",
                    payload = JSONObject().apply {
                        put("model", model.endpoint)
                        put("image_url", sourceDataUri)
                        put("scale", scale)
                        put("creativity", params.upscaleClarity.toDouble())
                        if (cleanPrompt.isNotBlank()) put("prompt", cleanPrompt)
                    },
                    onProgressLog = onProgressLog
                )
                val upscaled = dedicated ?: run {
                    val falPayload = JSONObject().apply {
                        put("provider", "fal")
                        put("model", model.endpoint)
                        put("image_url", sourceDataUri)
                        when (model) {
                            AiUpscaleModel.CLARITY -> {
                                put("upscale_factor", scale)
                                put("creativity", params.upscaleClarity.coerceIn(0.1f, 0.7f).toDouble())
                                put("resemblance", 0.75)
                                put(
                                    "prompt",
                                    cleanPrompt.ifBlank {
                                        "high resolution sharp photograph, crisp fine textures, zero artifacts"
                                    }
                                )
                            }
                            AiUpscaleModel.CREATIVE -> {
                                put("scale", scale)
                                put("creativity", params.upscaleClarity.coerceIn(0.1f, 0.7f).toDouble())
                                if (cleanPrompt.isNotBlank()) put("prompt", cleanPrompt)
                            }
                            AiUpscaleModel.IDEOGRAM -> {
                                if (cleanPrompt.isNotBlank()) put("prompt", cleanPrompt)
                            }
                            AiUpscaleModel.RECRAFT_CREATIVE,
                            AiUpscaleModel.RECRAFT_CRISP,
                            AiUpscaleModel.TOPAZ_TRANSPARENT -> Unit
                            AiUpscaleModel.TOPAZ_CREATIVE,
                            AiUpscaleModel.TOPAZ_PRECISION -> {
                                put("upscale_factor", scale)
                            }
                            AiUpscaleModel.TOPAZ_GENERATIVE -> {
                                put("upscale_factor", scale)
                                put("creativity", params.upscaleClarity.coerceIn(0.1f, 0.7f).toDouble())
                                if (cleanPrompt.isNotBlank()) put("prompt", cleanPrompt)
                            }
                            AiUpscaleModel.SEEDVR_SEAMLESS -> {
                                put("upscale_mode", "factor")
                                put("upscale_factor", scale)
                            }
                            AiUpscaleModel.BRIA_EXACT -> {
                                put("upscale_factor", scale)
                                put("preserve_alpha", true)
                            }
                            AiUpscaleModel.ESRGAN -> {
                                put("scale", scale)
                            }
                        }
                    }
                    runFalQueueImageJob(client, rootProxy, firebaseToken, falPayload, onProgressLog)
                }
                val finalOut = GraphicsBitmapProcessor.clampToMaxDimension(
                    upscaled,
                    GraphicsBitmapProcessor.MAX_WORKING_DIMENSION
                )
                AiGraphicsExecutionResult(
                    resultBitmap = finalOut,
                    summaryNote = "Upscaled with ${model.displayName} ($scaleLabel · ${finalOut.width}×${finalOut.height} px)."
                )
            }

            AiGraphicsTool.INPAINT -> {
                require(brushStrokes.any { !it.isEraser }) {
                    "Draw a brush mask over the object you want to remove first."
                }
                val model = params.inpaintModel
                onProgressLog("> Generating binary inpaint mask & uploading to ${model.displayName}...\n")
                val maskBmp = renderBinaryMaskBitmap(boundedSource.width, boundedSource.height, brushStrokes)
                val sourceDataUri = bitmapToDataUri(boundedSource, usePng = false)
                val maskDataUri = bitmapToDataUri(maskBmp, usePng = true)
                val promptText = params.inpaintPrompt.trim().ifBlank {
                    "seamless natural background continuation, clean empty area, photorealistic lighting and texture"
                }
                val dedicated = tryDedicatedGraphicsEndpoint(
                    client = client,
                    rootProxy = rootProxy,
                    firebaseToken = firebaseToken,
                    slug = "inpaint",
                    payload = JSONObject().apply {
                        put("model", model.endpoint)
                        put("image_url", sourceDataUri)
                        put("mask_url", maskDataUri)
                        if (model.supportsPrompt) {
                            put("prompt", promptText)
                        }
                    },
                    onProgressLog = onProgressLog
                )
                val outBmp = dedicated ?: run {
                    val falPayload = JSONObject().apply {
                        put("provider", "fal")
                        put("model", model.endpoint)
                        put("image_url", sourceDataUri)
                        put("mask_url", maskDataUri)
                        if (model.supportsPrompt) {
                            put("prompt", promptText)
                        }
                        if (model == AiInpaintModel.FLUX_FILL) {
                            put("output_format", "png")
                        }
                    }
                    runFalQueueImageJob(client, rootProxy, firebaseToken, falPayload, onProgressLog)
                }
                maskBmp.recycle()
                val restoredSize = ensureSameAspectOrDimensions(outBmp, boundedSource.width, boundedSource.height)
                AiGraphicsExecutionResult(
                    resultBitmap = restoredSize,
                    summaryNote = if (model.supportsPrompt && params.inpaintPrompt.isNotBlank()) {
                        "Masked area updated with ${model.displayName}."
                    } else {
                        "Object removed with ${model.displayName} cleanly."
                    }
                )
            }

            AiGraphicsTool.BG_REPLACE -> {
                val model = params.bgReplaceModel
                if (params.bgReplaceMode == AiBgReplaceMode.AI_PROMPT && model.isEndToEnd) {
                    val scenePrompt = params.bgReplacePrompt.trim().ifBlank {
                        "Clean studio photography backdrop with natural soft lighting"
                    }
                    val sourceDataUri = bitmapToDataUri(boundedSource, usePng = boundedSource.hasAlpha())
                    onProgressLog("> Running end-to-end Scene Swap (${model.displayName})...\n")
                    val dedicated = tryDedicatedGraphicsEndpoint(
                        client = client,
                        rootProxy = rootProxy,
                        firebaseToken = firebaseToken,
                        slug = "background-replace",
                        payload = JSONObject().apply {
                            put("model", model.endpoint)
                            put("image_url", sourceDataUri)
                            put("prompt", scenePrompt)
                        },
                        onProgressLog = onProgressLog
                    )
                    val outBmp = dedicated ?: run {
                        val falPayload = JSONObject().apply {
                            put("provider", "fal")
                            put("model", model.endpoint)
                            put("image_url", sourceDataUri)
                            put("prompt", scenePrompt)
                        }
                        runFalQueueImageJob(client, rootProxy, firebaseToken, falPayload, onProgressLog)
                    }
                    val restoredSize = ensureSameAspectOrDimensions(outBmp, boundedSource.width, boundedSource.height)
                    AiGraphicsExecutionResult(
                        resultBitmap = restoredSize,
                        subjectCutoutBitmap = cachedSubjectCutout,
                        summaryNote = "Scene swapped with ${model.displayName} (${restoredSize.width}×${restoredSize.height} px)."
                    )
                } else {
                    val cutout = cachedSubjectCutout ?: run {
                        onProgressLog("> Extracting foreground subject cutout...\n")
                        requestSubjectCutout(
                            client = client,
                            rootProxy = rootProxy,
                            firebaseToken = firebaseToken,
                            source = boundedSource,
                            customEndpointSlug = "background-remove",
                            extraOptions = JSONObject().put("refine_foreground", true),
                            onProgressLog = onProgressLog
                        )
                    }
                    val composited = when (params.bgReplaceMode) {
                        AiBgReplaceMode.SOLID_COLOR -> {
                            val bg = Bitmap.createBitmap(cutout.width, cutout.height, Bitmap.Config.ARGB_8888)
                            val c = Canvas(bg)
                            c.drawColor(params.bgReplaceColorArgb)
                            c.drawBitmap(cutout, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                            bg
                        }
                        AiBgReplaceMode.BLUR_ORIGINAL -> {
                            compositeForegroundOverBlurredBackground(
                                original = boundedSource,
                                cutout = cutout,
                                blurStrength = 18
                            )
                        }
                        AiBgReplaceMode.AI_PROMPT -> {
                            val scenePrompt = params.bgReplacePrompt.trim().ifBlank {
                                "Clean studio photography backdrop with natural soft lighting"
                            }
                            val dedicated = tryDedicatedGraphicsEndpoint(
                                client = client,
                                rootProxy = rootProxy,
                                firebaseToken = firebaseToken,
                                slug = "background-replace",
                                payload = JSONObject().apply {
                                    put("model", model.endpoint)
                                    put("image_url", bitmapToDataUri(boundedSource, usePng = false))
                                    put("prompt", scenePrompt)
                                },
                                onProgressLog = onProgressLog
                            )
                            if (dedicated != null) {
                                dedicated
                            } else {
                                onProgressLog("> Generating AI background scene via ${model.displayName}...\n")
                                val bgPayload = JSONObject().apply {
                                    put("provider", "fal")
                                    put("model", model.endpoint)
                                    put("prompt", "$scenePrompt, high detail photographic background, natural depth of field")
                                    put("image_size", if (cutout.width > cutout.height) "landscape_4_3" else if (cutout.height > cutout.width) "portrait_4_3" else "square_hd")
                                    when (model) {
                                        AiBgReplaceModel.FLUX_CUTOUT -> {
                                            put("num_inference_steps", 4)
                                            put("num_images", 1)
                                        }
                                        AiBgReplaceModel.FLUX_DEV -> {
                                            put("num_inference_steps", 28)
                                            put("num_images", 1)
                                        }
                                        AiBgReplaceModel.FLUX_PRO_1_1 -> {
                                            put("output_format", "jpeg")
                                        }
                                        AiBgReplaceModel.RECRAFT_V3 -> {
                                            put("style", "realistic_image")
                                        }
                                        else -> Unit
                                    }
                                }
                                val newBgRaw = runFalQueueImageJob(client, rootProxy, firebaseToken, bgPayload, onProgressLog)
                                val scaledBg = Bitmap.createScaledBitmap(newBgRaw, cutout.width, cutout.height, true)
                                val out = Bitmap.createBitmap(cutout.width, cutout.height, Bitmap.Config.ARGB_8888)
                                val canvas = Canvas(out)
                                canvas.drawBitmap(scaledBg, 0f, 0f, null)
                                canvas.drawBitmap(cutout, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                                if (scaledBg !== newBgRaw) scaledBg.recycle()
                                out
                            }
                        }
                    }
                    AiGraphicsExecutionResult(
                        resultBitmap = composited,
                        subjectCutoutBitmap = cutout,
                        summaryNote = if (params.bgReplaceMode == AiBgReplaceMode.AI_PROMPT) {
                            "Background replaced with ${model.displayName}."
                        } else {
                            "Background replaced (${params.bgReplaceMode.label})."
                        }
                    )
                }
            }

            AiGraphicsTool.EXPAND -> {
                require(params.expandTop || params.expandBottom || params.expandLeft || params.expandRight) {
                    "Select at least one direction (Top, Bottom, Left, or Right) to expand."
                }
                val model = params.expandModel
                val ratio = params.expandRatio.coerceIn(0.15f, 0.75f)
                val expandPrompt = params.expandPrompt.trim().ifBlank {
                    "seamless natural continuation of the scene, matching lighting, perspective, colors, and fine detail"
                }
                val padL = if (params.expandLeft) (boundedSource.width * ratio).roundToInt().coerceAtLeast(16) else 0
                val padR = if (params.expandRight) (boundedSource.width * ratio).roundToInt().coerceAtLeast(16) else 0
                val padT = if (params.expandTop) (boundedSource.height * ratio).roundToInt().coerceAtLeast(16) else 0
                val padB = if (params.expandBottom) (boundedSource.height * ratio).roundToInt().coerceAtLeast(16) else 0

                val outW = (boundedSource.width + padL + padR).coerceAtMost(2048)
                val outH = (boundedSource.height + padT + padB).coerceAtMost(2048)
                val scale = min(
                    outW.toFloat() / (boundedSource.width + padL + padR).toFloat(),
                    outH.toFloat() / (boundedSource.height + padT + padB).toFloat()
                )
                val drawSrcW = max(16, (boundedSource.width * scale).roundToInt())
                val drawSrcH = max(16, (boundedSource.height * scale).roundToInt())
                val ox = (padL * scale).roundToInt()
                val oy = (padT * scale).roundToInt()

                onProgressLog("> Running Outpaint (${model.displayName})...\n")
                val out = if (model.usesCanvasMask) {
                    val (paddedBmp, outpaintMask) = buildGenerativeExpandCanvasAndMask(boundedSource, params)
                    val sourceDataUri = bitmapToDataUri(paddedBmp, usePng = false)
                    val maskDataUri = bitmapToDataUri(outpaintMask, usePng = true)
                    val dedicated = tryDedicatedGraphicsEndpoint(
                        client = client,
                        rootProxy = rootProxy,
                        firebaseToken = firebaseToken,
                        slug = "generative-expand",
                        payload = JSONObject().apply {
                            put("model", model.endpoint)
                            put("image_url", sourceDataUri)
                            put("mask_url", maskDataUri)
                            put("prompt", expandPrompt)
                        },
                        onProgressLog = onProgressLog
                    )
                    val res = dedicated ?: run {
                        val falPayload = JSONObject().apply {
                            put("provider", "fal")
                            put("model", model.endpoint)
                            put("image_url", sourceDataUri)
                            put("mask_url", maskDataUri)
                            put("prompt", expandPrompt)
                            if (model == AiExpandModel.FLUX_FILL) {
                                put("output_format", "png")
                            }
                        }
                        runFalQueueImageJob(client, rootProxy, firebaseToken, falPayload, onProgressLog)
                    }
                    paddedBmp.recycle()
                    outpaintMask.recycle()
                    res
                } else {
                    val sourceDataUri = bitmapToDataUri(boundedSource, usePng = false)
                    val dedicated = tryDedicatedGraphicsEndpoint(
                        client = client,
                        rootProxy = rootProxy,
                        firebaseToken = firebaseToken,
                        slug = "generative-expand",
                        payload = JSONObject().apply {
                            put("model", model.endpoint)
                            put("image_url", sourceDataUri)
                            if (model.supportsPrompt && params.expandPrompt.isNotBlank()) {
                                put("prompt", expandPrompt)
                            }
                        },
                        onProgressLog = onProgressLog
                    )
                    dedicated ?: run {
                        val falPayload = JSONObject().apply {
                            put("provider", "fal")
                            put("model", model.endpoint)
                            put("image_url", sourceDataUri)
                            when (model) {
                                AiExpandModel.FLUX_2_PRO_OUTPAINT -> {
                                    put("expand_top", (padT * scale).roundToInt())
                                    put("expand_bottom", (padB * scale).roundToInt())
                                    put("expand_left", (padL * scale).roundToInt())
                                    put("expand_right", (padR * scale).roundToInt())
                                }
                                AiExpandModel.IMAGE_APPS_OUTPAINT -> {
                                    val activeCount = listOf(params.expandTop, params.expandBottom, params.expandLeft, params.expandRight).count { it }
                                    val dir = if (activeCount == 1) {
                                        when {
                                            params.expandTop -> "top"
                                            params.expandBottom -> "bottom"
                                            params.expandLeft -> "left"
                                            else -> "right"
                                        }
                                    } else {
                                        "center"
                                    }
                                    put("direction", dir)
                                    put("zoom", (1.0 + ratio.toDouble()))
                                }
                                AiExpandModel.BRIA_EXPAND -> {
                                    put("canvas_size", JSONArray().apply { put(outW); put(outH) })
                                    put("original_image_size", JSONArray().apply { put(drawSrcW); put(drawSrcH) })
                                    put("original_image_location", JSONArray().apply { put(ox); put(oy) })
                                    if (params.expandPrompt.isNotBlank()) {
                                        put("prompt", expandPrompt)
                                    }
                                }
                                AiExpandModel.IDEOGRAM_V3_REFRAME -> {
                                    val targetAspect = outW.toFloat() / max(1, outH).toFloat()
                                    val sizePreset = when {
                                        targetAspect >= 1.55f -> "landscape_16_9"
                                        targetAspect >= 1.15f -> "landscape_4_3"
                                        targetAspect <= 0.65f -> "portrait_16_9"
                                        targetAspect <= 0.85f -> "portrait_4_3"
                                        else -> "square_hd"
                                    }
                                    put("image_size", sizePreset)
                                    if (params.expandPrompt.isNotBlank()) {
                                        put("prompt", expandPrompt)
                                    }
                                }
                                else -> Unit
                            }
                        }
                        runFalQueueImageJob(client, rootProxy, firebaseToken, falPayload, onProgressLog)
                    }
                }
                AiGraphicsExecutionResult(
                    resultBitmap = GraphicsBitmapProcessor.clampToMaxDimension(out, 2048),
                    summaryNote = "Canvas expanded with ${model.displayName} (${out.width}×${out.height} px)."
                )
            }

            AiGraphicsTool.RESTORE -> {
                onProgressLog("> Running AI Photo Restoration (denoise, scratch repair & color balance)...\n")
                val restorePrompt = buildString {
                    append("restored vintage photograph, crisp facial & texture clarity, zero dust, zero scratches, zero motion blur")
                    if (params.restoreColorize) append(", natural vibrant authentic color restoration")
                }
                val dedicated = tryDedicatedGraphicsEndpoint(
                    client = client,
                    rootProxy = rootProxy,
                    firebaseToken = firebaseToken,
                    slug = "restore",
                    payload = JSONObject().apply {
                        put("image_url", bitmapToDataUri(boundedSource, usePng = false))
                        put("fix_scratches", params.restoreFixScratches)
                        put("colorize", params.restoreColorize)
                        put("strength", params.restoreStrength.toDouble())
                    },
                    onProgressLog = onProgressLog
                )
                val aiOut = dedicated ?: run {
                    val falPayload = JSONObject().apply {
                        put("provider", "fal")
                        put("model", "fal-ai/clarity-upscaler")
                        put("image_url", bitmapToDataUri(boundedSource, usePng = false))
                        put("upscale_factor", 1)
                        put("creativity", (params.restoreStrength * 0.45f).coerceIn(0.15f, 0.55f).toDouble())
                        put("resemblance", 0.85)
                        put("prompt", restorePrompt)
                    }
                    runFalQueueImageJob(client, rootProxy, firebaseToken, falPayload, onProgressLog)
                }
                AiGraphicsExecutionResult(
                    resultBitmap = aiOut,
                    summaryNote = "Photo restored with scratch/noise removal & clarity recovery."
                )
            }

            AiGraphicsTool.SUBJECT_SELECT -> {
                val model = params.subjectSelectModel
                if (model.promptMode == AiSubjectPromptMode.REQUIRED) {
                    require(params.subjectSelectPrompt.trim().isNotBlank()) {
                        "Enter a target subject prompt for ${model.displayName} (e.g., \"blue jacket\" or \"person on the left\")."
                    }
                }
                onProgressLog("> Detecting subject segmentation mask via ${model.displayName}...\n")
                val cutout = requestSubjectCutout(
                    client = client,
                    rootProxy = rootProxy,
                    firebaseToken = firebaseToken,
                    source = boundedSource,
                    customEndpointSlug = "subject-select",
                    subjectModel = model,
                    guidedPrompt = params.subjectSelectPrompt,
                    negativePrompt = params.subjectSelectNegativePrompt,
                    extraOptions = JSONObject().apply {
                        put("model", model.endpoint)
                        put("refine_foreground", true)
                        if (params.subjectSelectPrompt.isNotBlank()) {
                            put("prompt", params.subjectSelectPrompt.trim())
                        }
                        if (params.subjectSelectNegativePrompt.isNotBlank()) {
                            put("negative_prompt", params.subjectSelectNegativePrompt.trim())
                        }
                    },
                    onProgressLog = onProgressLog
                )
                val highlighted = renderSubjectHighlightPreview(boundedSource, cutout)
                AiGraphicsExecutionResult(
                    resultBitmap = highlighted,
                    subjectCutoutBitmap = cutout,
                    summaryNote = "Subject isolated with ${model.displayName}! Switch to Selective Adjust or Background Blur to use this mask instantly."
                )
            }

            AiGraphicsTool.PRIVACY_DETECT -> {
                require(params.privacyBlurFaces || params.privacyBlurPlates) {
                    "Enable at least Faces or License Plates detection."
                }
                val model = params.privacyModel
                if (model.isContourMask) {
                    onProgressLog("> Running ${model.displayName} pixel-contour privacy segmentation...\n")
                    runContourPrivacyBlur(
                        client = client,
                        rootProxy = rootProxy,
                        firebaseToken = firebaseToken,
                        source = boundedSource,
                        model = model,
                        blurFaces = params.privacyBlurFaces,
                        blurPlates = params.privacyBlurPlates,
                        style = params.privacyBlurStyle,
                        strength = params.privacyBlurStrength,
                        onProgressLog = onProgressLog
                    )
                } else {
                    onProgressLog("> Scanning image via ${model.displayName} for sensitive regions...\n")
                    val targetTypes = buildList {
                        if (params.privacyBlurFaces) add("face")
                        if (params.privacyBlurPlates) add("license_plate")
                    }
                    val boxes = when (model) {
                        AiPrivacyModel.GEMINI_VISION,
                        AiPrivacyModel.GPT_VISION,
                        AiPrivacyModel.CLAUDE_VISION -> {
                            val chatProvider = when (model) {
                                AiPrivacyModel.GPT_VISION -> "openai"
                                AiPrivacyModel.CLAUDE_VISION -> "anthropic"
                                else -> "gemini"
                            }
                            detectBoundingBoxesWithVision(
                                client = client,
                                rootProxy = rootProxy,
                                firebaseToken = firebaseToken,
                                source = boundedSource,
                                provider = chatProvider,
                                model = model.endpointOrId,
                                instruction = "Detect every ${targetTypes.joinToString(" and ")} in this image. " +
                                    "Return ONLY valid JSON array of objects: [{\"category\":\"face\"|\"license_plate\",\"label\":\"string\",\"ymin\":0-1000,\"xmin\":0-1000,\"ymax\":0-1000,\"xmax\":0-1000}]. " +
                                    "If none found, return [].",
                                onProgressLog = onProgressLog
                            ).filter { box ->
                                (params.privacyBlurFaces && box.category.contains("face", ignoreCase = true)) ||
                                    (params.privacyBlurPlates && box.category.contains("plate", ignoreCase = true))
                            }
                        }

                        AiPrivacyModel.FLORENCE_2 -> {
                            detectBoxesWithFlorence2(
                                client = client,
                                rootProxy = rootProxy,
                                firebaseToken = firebaseToken,
                                source = boundedSource,
                                detectFaces = params.privacyBlurFaces,
                                detectPlates = params.privacyBlurPlates,
                                onProgressLog = onProgressLog
                            )
                        }

                        AiPrivacyModel.MOONDREAM_3,
                        AiPrivacyModel.MOONDREAM_2 -> {
                            detectBoxesWithMoondream(
                                client = client,
                                rootProxy = rootProxy,
                                firebaseToken = firebaseToken,
                                source = boundedSource,
                                model = model,
                                detectFaces = params.privacyBlurFaces,
                                detectPlates = params.privacyBlurPlates,
                                onProgressLog = onProgressLog
                            )
                        }

                        AiPrivacyModel.MLKIT_ON_DEVICE -> {
                            buildList {
                                if (params.privacyBlurFaces) {
                                    onProgressLog("> Running 100% on-device Google ML Kit Face Detection...\n")
                                    addAll(detectFacesOnDeviceMlKit(boundedSource))
                                }
                                if (params.privacyBlurPlates) {
                                    onProgressLog("> Scanning license plates via Vision AI...\n")
                                    addAll(
                                        detectBoundingBoxesWithVision(
                                            client = client,
                                            rootProxy = rootProxy,
                                            firebaseToken = firebaseToken,
                                            source = boundedSource,
                                            provider = "gemini",
                                            model = "gemini-4-hydrogen",
                                            instruction = "Detect every license_plate in this image. " +
                                                "Return ONLY valid JSON array of objects: [{\"category\":\"license_plate\",\"label\":\"license_plate\",\"ymin\":0-1000,\"xmin\":0-1000,\"ymax\":0-1000,\"xmax\":0-1000}]. " +
                                                "If none found, return [].",
                                            onProgressLog = onProgressLog
                                        ).filter { it.category.contains("plate", ignoreCase = true) }
                                    )
                                }
                            }
                        }

                        AiPrivacyModel.SAM_3,
                        AiPrivacyModel.LANG_SAM -> emptyList()
                    }

                    val blurred = applyPrivacyBlurRegions(
                        source = boundedSource,
                        boxes = boxes,
                        style = params.privacyBlurStyle,
                        strength = params.privacyBlurStrength
                    )
                    val note = if (boxes.isEmpty()) {
                        "Scan finished (${model.displayName}): no faces or license plates detected."
                    } else {
                        "Detected & blurred ${boxes.size} region(s) via ${model.displayName} (${params.privacyBlurStyle.label})."
                    }
                    AiGraphicsExecutionResult(
                        resultBitmap = blurred,
                        detectedBoxes = boxes,
                        summaryNote = note
                    )
                }
            }

            AiGraphicsTool.SMART_CROP -> {
                val model = params.smartCropModel
                val ratio = params.smartCropRatio
                val focusPrompt = params.smartCropPrompt.trim()

                if (model.isGenerativeReframe) {
                    val dataUri = bitmapToDataUri(boundedSource, usePng = boundedSource.hasAlpha())
                    onProgressLog("> Running ${model.displayName} generative reframe to ${ratio.label}...\n")
                    val falPayload = JSONObject().apply {
                        put("provider", "fal")
                        put("model", model.endpointOrId)
                        put("image_url", dataUri)
                        when (model) {
                            AiSmartCropModel.IMAGE_EDITING_REFRAME -> {
                                put("aspect_ratio", ratio.label)
                                put("output_format", "jpeg")
                            }
                            AiSmartCropModel.IDEOGRAM_V3_REFRAME -> {
                                val imageSize = when (ratio) {
                                    AiSmartCropRatio.RATIO_1_1 -> "square_hd"
                                    AiSmartCropRatio.RATIO_4_5 -> "portrait_4_3"
                                    AiSmartCropRatio.RATIO_16_9 -> "landscape_16_9"
                                    AiSmartCropRatio.RATIO_9_16 -> "portrait_16_9"
                                }
                                put("image_size", imageSize)
                                if (focusPrompt.isNotBlank()) put("prompt", focusPrompt)
                            }
                            AiSmartCropModel.SMART_RESIZE -> {
                                val targetSize = when (ratio) {
                                    AiSmartCropRatio.RATIO_1_1 -> "1024x1024"
                                    AiSmartCropRatio.RATIO_4_5 -> "1024x1280"
                                    AiSmartCropRatio.RATIO_16_9 -> "1344x768"
                                    AiSmartCropRatio.RATIO_9_16 -> "768x1344"
                                }
                                put("target_sizes", JSONArray().put(targetSize))
                            }
                            else -> Unit
                        }
                    }
                    val reframed = runFalQueueImageJob(client, rootProxy, firebaseToken, falPayload, onProgressLog)
                    val finalOut = if (model == AiSmartCropModel.IDEOGRAM_V3_REFRAME && ratio == AiSmartCropRatio.RATIO_4_5) {
                        applySubjectAwareCrop(reframed, null, ratio.ratio).also {
                            if (it !== reframed) reframed.recycle()
                        }
                    } else {
                        reframed
                    }
                    AiGraphicsExecutionResult(
                        resultBitmap = finalOut,
                        summaryNote = "Reframed with ${model.displayName} at ${ratio.label} (${finalOut.width}×${finalOut.height} px)."
                    )
                } else {
                    onProgressLog("> Analyzing subject framing via ${model.displayName} (${ratio.label})...\n")
                    val boxes: List<DetectedPrivacyBox> = when (model) {
                        AiSmartCropModel.GEMINI_VISION,
                        AiSmartCropModel.GPT_VISION,
                        AiSmartCropModel.CLAUDE_VISION -> {
                            val chatProvider = when (model) {
                                AiSmartCropModel.GPT_VISION -> "openai"
                                AiSmartCropModel.CLAUDE_VISION -> "anthropic"
                                else -> "gemini"
                            }
                            val promptTarget = if (focusPrompt.isNotBlank()) {
                                "Detect the single primary subject matching \"$focusPrompt\" in this image."
                            } else {
                                "Detect the single primary focal subject in this image."
                            }
                            detectBoundingBoxesWithVision(
                                client = client,
                                rootProxy = rootProxy,
                                firebaseToken = firebaseToken,
                                source = boundedSource,
                                provider = chatProvider,
                                model = model.endpointOrId,
                                instruction = "$promptTarget " +
                                    "Return ONLY JSON array: [{\"category\":\"subject\",\"label\":\"subject\",\"ymin\":0-1000,\"xmin\":0-1000,\"ymax\":0-1000,\"xmax\":0-1000}].",
                                onProgressLog = onProgressLog
                            )
                        }

                        AiSmartCropModel.BIREFNET_SALIENCY -> {
                            val cutout = requestSubjectCutout(
                                client = client,
                                rootProxy = rootProxy,
                                firebaseToken = firebaseToken,
                                source = boundedSource,
                                customEndpointSlug = "subject-select",
                                subjectModel = AiSubjectSelectModel.BIREFNET_LIGHT,
                                extraOptions = JSONObject().put("refine_foreground", true),
                                onProgressLog = onProgressLog
                            )
                            val box = computeAlphaForegroundBox(cutout)
                            cutout.recycle()
                            listOfNotNull(box)
                        }

                        AiSmartCropModel.FLORENCE_2 -> {
                            val query = focusPrompt.ifBlank { "main foreground subject" }
                            detectQueryBoxesWithFlorence2(
                                client = client,
                                rootProxy = rootProxy,
                                firebaseToken = firebaseToken,
                                source = boundedSource,
                                query = query,
                                category = "subject",
                                onProgressLog = onProgressLog
                            )
                        }

                        AiSmartCropModel.MOONDREAM_3 -> {
                            val query = focusPrompt.ifBlank { "main foreground subject" }
                            detectQueryBoxesWithMoondream(
                                client = client,
                                rootProxy = rootProxy,
                                firebaseToken = firebaseToken,
                                source = boundedSource,
                                modelEndpoint = model.endpointOrId,
                                displayName = model.displayName,
                                isV2 = false,
                                query = query,
                                category = "subject",
                                onProgressLog = onProgressLog
                            )
                        }

                        AiSmartCropModel.MLKIT_PORTRAIT -> {
                            val faces = detectFacesOnDeviceMlKit(boundedSource)
                            if (faces.isEmpty()) {
                                emptyList()
                            } else {
                                val unionBox = DetectedPrivacyBox(
                                    label = "portrait",
                                    category = "subject",
                                    ymin = faces.minOf { it.ymin },
                                    xmin = faces.minOf { it.xmin },
                                    ymax = faces.maxOf { it.ymax },
                                    xmax = faces.maxOf { it.xmax }
                                )
                                listOf(unionBox)
                            }
                        }

                        AiSmartCropModel.IMAGE_EDITING_REFRAME,
                        AiSmartCropModel.IDEOGRAM_V3_REFRAME,
                        AiSmartCropModel.SMART_RESIZE -> emptyList()
                    }
                    val cropped = applySubjectAwareCrop(
                        source = boundedSource,
                        subjectBox = boxes.firstOrNull(),
                        targetRatio = ratio.ratio
                    )
                    val note = if (model == AiSmartCropModel.MLKIT_PORTRAIT && boxes.isEmpty()) {
                        "No portrait face detected locally; centered crop applied at ${ratio.label} (${cropped.width}×${cropped.height} px)."
                    } else {
                        "Subject-aware crop applied via ${model.displayName} at ${ratio.label} (${cropped.width}×${cropped.height} px)."
                    }
                    AiGraphicsExecutionResult(
                        resultBitmap = cropped,
                        detectedBoxes = boxes,
                        summaryNote = note
                    )
                }
            }

            AiGraphicsTool.SELECTIVE_ADJUST -> {
                val maskSourceBmp: Bitmap = if (params.selectiveUseSubjectMask) {
                    val cutout = cachedSubjectCutout ?: run {
                        val effectiveSubjectModel = if (
                            params.subjectSelectModel.promptMode == AiSubjectPromptMode.REQUIRED &&
                            params.subjectSelectPrompt.trim().isBlank()
                        ) {
                            AiSubjectSelectModel.BIREFNET_LIGHT
                        } else {
                            params.subjectSelectModel
                        }
                        onProgressLog("> Extracting AI Smart Subject Mask (${effectiveSubjectModel.displayName})...\n")
                        requestSubjectCutout(
                            client = client,
                            rootProxy = rootProxy,
                            firebaseToken = firebaseToken,
                            source = boundedSource,
                            customEndpointSlug = "subject-select",
                            subjectModel = effectiveSubjectModel,
                            guidedPrompt = params.subjectSelectPrompt,
                            negativePrompt = params.subjectSelectNegativePrompt,
                            extraOptions = JSONObject().apply {
                                put("model", effectiveSubjectModel.endpoint)
                                put("refine_foreground", true)
                            },
                            onProgressLog = onProgressLog
                        )
                    }
                    extractAlphaMaskBitmap(cutout, boundedSource.width, boundedSource.height)
                } else {
                    require(brushStrokes.any { !it.isEraser }) {
                        "Draw a brush mask on the canvas or enable 'Use AI Subject Mask' first."
                    }
                    onProgressLog("> Compositing selective adjustments on masked area...\n")
                    renderBinaryMaskBitmap(boundedSource.width, boundedSource.height, brushStrokes)
                }
                val adjusted = applySelectiveAdjustmentWithMask(
                    source = boundedSource,
                    maskBitmap = maskSourceBmp,
                    params = params
                )
                maskSourceBmp.recycle()
                AiGraphicsExecutionResult(
                    resultBitmap = adjusted,
                    subjectCutoutBitmap = cachedSubjectCutout,
                    summaryNote = "Selective adjustments applied cleanly to masked region."
                )
            }

            AiGraphicsTool.BG_BLUR_MASK -> {
                val cutout = cachedSubjectCutout ?: run {
                    val effectiveSubjectModel = if (
                        params.subjectSelectModel.promptMode == AiSubjectPromptMode.REQUIRED &&
                        params.subjectSelectPrompt.trim().isBlank()
                    ) {
                        AiSubjectSelectModel.BIREFNET_LIGHT
                    } else {
                        params.subjectSelectModel
                    }
                    onProgressLog("> Isolating foreground subject (${effectiveSubjectModel.displayName}) for Portrait Background Blur...\n")
                    requestSubjectCutout(
                        client = client,
                        rootProxy = rootProxy,
                        firebaseToken = firebaseToken,
                        source = boundedSource,
                        customEndpointSlug = "background-remove",
                        subjectModel = effectiveSubjectModel,
                        guidedPrompt = params.subjectSelectPrompt,
                        negativePrompt = params.subjectSelectNegativePrompt,
                        extraOptions = JSONObject().apply {
                            put("model", effectiveSubjectModel.endpoint)
                            put("refine_foreground", true)
                        },
                        onProgressLog = onProgressLog
                    )
                }
                val portrait = compositeForegroundOverBlurredBackground(
                    original = boundedSource,
                    cutout = cutout,
                    blurStrength = params.bgBlurStrength
                )
                AiGraphicsExecutionResult(
                    resultBitmap = portrait,
                    subjectCutoutBitmap = cutout,
                    summaryNote = "Background blurred (radius ${params.bgBlurStrength}) with crisp subject foreground."
                )
            }

            AiGraphicsTool.ENHANCE -> {
                val model = params.enhanceModel
                val cleanPrompt = params.enhancePrompt.trim()
                val sourceDataUri = bitmapToDataUri(boundedSource, usePng = false)
                onProgressLog("> Enhancing photo via ${model.displayName} (${params.enhanceIntensity.label})...\n")
                val creativity = when (params.enhanceIntensity) {
                    AiEnhanceIntensity.LOW -> 0.15
                    AiEnhanceIntensity.MEDIUM -> 0.30
                    AiEnhanceIntensity.HIGH -> 0.50
                }
                val dedicated = tryDedicatedGraphicsEndpoint(
                    client = client,
                    rootProxy = rootProxy,
                    firebaseToken = firebaseToken,
                    slug = "enhance",
                    payload = JSONObject().apply {
                        put("model", model.endpoint)
                        put("image_url", sourceDataUri)
                        put("intensity", params.enhanceIntensity.name.lowercase())
                        if (model.supportsRelightStyle) {
                            put("lighting_style", params.enhanceRelightStyle.apiValue)
                        }
                        if (model.supportsPrompt && cleanPrompt.isNotBlank()) {
                            put("prompt", cleanPrompt)
                        }
                    },
                    onProgressLog = onProgressLog
                )
                val out = dedicated ?: run {
                    val falPayload = JSONObject().apply {
                        put("provider", "fal")
                        put("model", model.endpoint)
                        put("image_url", sourceDataUri)
                        when (model) {
                            AiEnhanceModel.CLARITY -> {
                                put("upscale_factor", 1)
                                put("creativity", creativity)
                                put("resemblance", 0.85)
                                put(
                                    "prompt",
                                    cleanPrompt.ifBlank {
                                        "professional photo enhancement, balanced exposure, clean denoise, rich dynamic range, natural colors"
                                    }
                                )
                            }

                            AiEnhanceModel.CODEFORMER -> {
                                val fidelity = when (params.enhanceIntensity) {
                                    AiEnhanceIntensity.LOW -> 0.85
                                    AiEnhanceIntensity.MEDIUM -> 0.70
                                    AiEnhanceIntensity.HIGH -> 0.50
                                }
                                put("fidelity", fidelity)
                                put("upscale_factor", 1)
                                put("face_upscale", true)
                                put("background_enhance", true)
                                put("only_center_face", false)
                            }

                            AiEnhanceModel.TOPAZ_IMAGE_ENHANCE -> {
                                put("upscale_factor", 1.0)
                            }

                            AiEnhanceModel.RECRAFT_CRISP -> Unit

                            AiEnhanceModel.CREATIVE_ENHANCER -> {
                                put("scale", 1.0)
                                put("creativity", creativity)
                                put("resemblance", 0.85)
                                put(
                                    "prompt",
                                    cleanPrompt.ifBlank {
                                        "rich natural photograph enhancement, crisp micro-textures, balanced lighting and tone"
                                    }
                                )
                            }

                            AiEnhanceModel.IMAGE_RELIGHTING -> {
                                put("lighting_style", params.enhanceRelightStyle.apiValue)
                            }

                            AiEnhanceModel.ICLIGHT_V2 -> {
                                val steps = when (params.enhanceIntensity) {
                                    AiEnhanceIntensity.LOW -> 20
                                    AiEnhanceIntensity.MEDIUM -> 28
                                    AiEnhanceIntensity.HIGH -> 35
                                }
                                put(
                                    "prompt",
                                    cleanPrompt.ifBlank {
                                        "soft balanced studio lighting, natural skin tones, clean shadows and crisp highlights"
                                    }
                                )
                                put("num_inference_steps", steps)
                                put("output_format", "jpeg")
                            }

                            AiEnhanceModel.FLUX_KONTEXT_PRO -> {
                                val guidance = when (params.enhanceIntensity) {
                                    AiEnhanceIntensity.LOW -> 2.5
                                    AiEnhanceIntensity.MEDIUM -> 3.5
                                    AiEnhanceIntensity.HIGH -> 4.5
                                }
                                put(
                                    "prompt",
                                    cleanPrompt.ifBlank {
                                        "Enhance overall lighting balance, recover shadow and highlight details, improve color grading and clarity naturally while strictly keeping the subject, pose, face, and background unchanged."
                                    }
                                )
                                put("guidance_scale", guidance)
                            }
                        }
                    }
                    runFalQueueImageJob(client, rootProxy, firebaseToken, falPayload, onProgressLog)
                }
                val finalOut = GraphicsBitmapProcessor.clampToMaxDimension(
                    out,
                    GraphicsBitmapProcessor.MAX_WORKING_DIMENSION
                )
                val summarySuffix = when {
                    model.supportsRelightStyle -> params.enhanceRelightStyle.label
                    model.supportsIntensity -> "${params.enhanceIntensity.label} intensity"
                    else -> model.badge
                }
                AiGraphicsExecutionResult(
                    resultBitmap = finalOut,
                    summaryNote = "Enhanced with ${model.displayName} ($summarySuffix)."
                )
            }
        }
    }

    private suspend fun requestSubjectCutout(
        client: OkHttpClient,
        rootProxy: String,
        firebaseToken: String?,
        source: Bitmap,
        customEndpointSlug: String,
        model: AiBgRemoveModel = AiBgRemoveModel.BIREFNET_V2,
        subjectModel: AiSubjectSelectModel? = null,
        guidedPrompt: String = "",
        negativePrompt: String = "",
        extraOptions: JSONObject,
        onProgressLog: (String) -> Unit
    ): Bitmap {
        val imageDataUri = bitmapToDataUri(source, usePng = false)
        val dedicated = tryDedicatedGraphicsEndpoint(
            client = client,
            rootProxy = rootProxy,
            firebaseToken = firebaseToken,
            slug = customEndpointSlug,
            payload = JSONObject(extraOptions.toString()).apply {
                put("image_url", imageDataUri)
            },
            onProgressLog = onProgressLog
        )
        if (dedicated != null) return normalizeMaskOrCutoutToRgbaCutout(source, dedicated)

        val cleanPrompt = guidedPrompt.trim()
        val cleanNegative = negativePrompt.trim()
        val falPayload = JSONObject().apply {
            put("provider", "fal")
            put("image_url", imageDataUri)
            if (subjectModel != null) {
                put("model", subjectModel.endpoint)
                when (subjectModel) {
                    AiSubjectSelectModel.BIREFNET_LIGHT -> {
                        put("model_name", "General Use (Light)")
                        put("operating_resolution", "1024x1024")
                        put("output_format", "png")
                        put("refine_foreground", extraOptions.optBoolean("refine_foreground", true))
                    }
                    AiSubjectSelectModel.BIREFNET_PORTRAIT -> {
                        put("model_name", "Portrait")
                        put("operating_resolution", "2048x2048")
                        put("output_format", "png")
                        put("refine_foreground", extraOptions.optBoolean("refine_foreground", true))
                    }
                    AiSubjectSelectModel.BIREFNET_HEAVY -> {
                        put("model_name", "General Use (Heavy)")
                        put("operating_resolution", "2048x2048")
                        put("output_format", "png")
                        put("refine_foreground", extraOptions.optBoolean("refine_foreground", true))
                    }
                    AiSubjectSelectModel.SAM2 -> {
                        put("output_format", "png")
                        put("apply_mask", true)
                    }
                    AiSubjectSelectModel.BEN_V2,
                    AiSubjectSelectModel.IDEOGRAM -> Unit
                    AiSubjectSelectModel.RMBG3 -> {
                        if (cleanPrompt.isNotBlank()) {
                            put("prompt", cleanPrompt)
                        }
                    }
                    AiSubjectSelectModel.SAM3 -> {
                        put("prompt", cleanPrompt)
                    }
                    AiSubjectSelectModel.EVF_SAM2 -> {
                        put("prompt", cleanPrompt)
                        if (cleanNegative.isNotBlank()) {
                            put("negative_prompt", cleanNegative)
                        }
                        put("mask_only", true)
                        put("semantic_type", true)
                    }
                    AiSubjectSelectModel.LANG_SAM -> {
                        put("text_prompt", cleanPrompt)
                    }
                    AiSubjectSelectModel.BRIA_GUIDED -> {
                        put("prompt", cleanPrompt)
                    }
                }
            } else {
                put("model", model.endpoint)
                when (model) {
                    AiBgRemoveModel.BIREFNET_V2 -> {
                        put("model_name", "General Use (Light)")
                        put("operating_resolution", "1024x1024")
                        put("output_format", "png")
                        put("refine_foreground", extraOptions.optBoolean("refine_foreground", true))
                    }
                    AiBgRemoveModel.PIXELCUT,
                    AiBgRemoveModel.IDEOGRAM,
                    AiBgRemoveModel.BRIA,
                    AiBgRemoveModel.IMAGEUTILS -> Unit
                    AiBgRemoveModel.RMBG3 -> {
                        if (cleanPrompt.isNotBlank()) {
                            put("prompt", cleanPrompt)
                        }
                    }
                    AiBgRemoveModel.BRIA_GUIDED -> {
                        put("prompt", cleanPrompt)
                    }
                }
            }
        }
        val rawResult = runFalQueueImageJob(client, rootProxy, firebaseToken, falPayload, onProgressLog)
        return normalizeMaskOrCutoutToRgbaCutout(source, rawResult)
    }

    private fun normalizeMaskOrCutoutToRgbaCutout(source: Bitmap, rawOutput: Bitmap): Bitmap {
        val w = rawOutput.width
        val h = rawOutput.height
        val stepX = max(1, w / 24)
        val stepY = max(1, h / 24)
        var hasMeaningfulAlpha = false
        outer@ for (y in 0 until h step stepY) {
            for (x in 0 until w step stepX) {
                val a = (rawOutput.getPixel(x, y) ushr 24) and 0xFF
                if (a < 245) {
                    hasMeaningfulAlpha = true
                    break@outer
                }
            }
        }
        if (hasMeaningfulAlpha) return rawOutput

        val sw = source.width
        val sh = source.height
        val scaledMask = if (w != sw || h != sh) {
            Bitmap.createScaledBitmap(rawOutput, sw, sh, true)
        } else {
            rawOutput
        }
        val srcPix = IntArray(sw * sh)
        val maskPix = IntArray(sw * sh)
        source.getPixels(srcPix, 0, sw, 0, 0, sw, sh)
        scaledMask.getPixels(maskPix, 0, sw, 0, 0, sw, sh)
        val outPix = IntArray(sw * sh)
        for (i in outPix.indices) {
            val mp = maskPix[i]
            val r = (mp ushr 16) and 0xFF
            val g = (mp ushr 8) and 0xFF
            val b = mp and 0xFF
            val alpha = (0.299f * r + 0.587f * g + 0.114f * b).roundToInt().coerceIn(0, 255)
            outPix[i] = (alpha shl 24) or (srcPix[i] and 0x00FFFFFF)
        }
        if (scaledMask !== rawOutput) scaledMask.recycle()
        rawOutput.recycle()
        return Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888).apply {
            setPixels(outPix, 0, sw, 0, 0, sw, sh)
        }
    }

    private fun tryDedicatedGraphicsEndpoint(
        client: OkHttpClient,
        rootProxy: String,
        firebaseToken: String?,
        slug: String,
        payload: JSONObject,
        onProgressLog: (String) -> Unit
    ): Bitmap? {
        val url = "$rootProxy/api/graphics/$slug"
        val req = Request.Builder()
            .url(url)
            .withProxyAuth("Bearer", firebaseToken)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json, image/*")
            .post(payload.toString().toRequestBody("application/json".toMediaTypeOrNull()))
            .build()
        return try {
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404 || resp.code == 405) {
                    return null
                }
                val contentType = resp.header("Content-Type").orEmpty().lowercase()
                val rawBytes = resp.body?.bytes() ?: ByteArray(0)
                if (!resp.isSuccessful) {
                    val msg = runCatching { String(rawBytes) }.getOrDefault(resp.message)
                    throw IllegalStateException("AI Graphics HTTP ${resp.code}: ${BackendProxyClient.sanitizeForDisplay(msg, rootProxy)}")
                }
                if (contentType.startsWith("image/")) {
                    BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                } else {
                    val json = JSONObject(String(rawBytes))
                    val imgUrl = extractImageUrlFromJson(json)
                    if (imgUrl.isNotBlank()) downloadBitmapFromUrlOrDataUri(client, imgUrl) else null
                }
            }
        } catch (e: IllegalStateException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun runFalQueueImageJob(
        client: OkHttpClient,
        rootProxy: String,
        firebaseToken: String?,
        payload: JSONObject,
        onProgressLog: (String) -> Unit
    ): Bitmap {
        val resultJson = runFalQueueJsonJob(client, rootProxy, firebaseToken, payload, onProgressLog)
        val imgUrl = extractImageUrlFromJson(resultJson)
        if (imgUrl.isBlank()) {
            throw IllegalStateException("AI task completed but returned empty image output.")
        }
        onProgressLog("> Downloading high-res processed image...\n")
        return downloadBitmapFromUrlOrDataUri(client, imgUrl)
    }

    private suspend fun runFalQueueJsonJob(
        client: OkHttpClient,
        rootProxy: String,
        firebaseToken: String?,
        payload: JSONObject,
        onProgressLog: (String) -> Unit
    ): JSONObject {
        val postUrl = "$rootProxy/api/image"
        val req = Request.Builder()
            .url(postUrl)
            .withProxyAuth("Bearer", firebaseToken)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaTypeOrNull()))
            .build()

        var statusUrl = ""
        var responseUrl = ""
        var immediateJson: JSONObject? = null

        client.newCall(req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Proxy Error ${resp.code}: ${BackendProxyClient.sanitizeForDisplay(bodyStr, rootProxy)}")
            }
            val json = JSONObject(bodyStr)
            if (hasFalResultPayload(json)) {
                immediateJson = json
            } else {
                statusUrl = json.optString("status_url")
                responseUrl = json.optString("response_url")
            }
        }

        immediateJson?.let {
            onProgressLog("> AI task processed immediately!\n")
            return it
        }

        require(statusUrl.isNotBlank() || responseUrl.isNotBlank()) {
            "Proxy did not return an image or queue status URL."
        }

        val activeStatusUrl = statusUrl.ifBlank { responseUrl }
        var attempts = 0
        while (attempts < 45) {
            attempts++
            delay(1800)
            val pollUrl = "$rootProxy/api/image?statusUrl=${java.net.URLEncoder.encode(activeStatusUrl, "UTF-8")}"
            val pollReq = Request.Builder()
                .url(pollUrl)
                .withProxyAuth("Bearer", firebaseToken)
                .get()
                .build()
            client.newCall(pollReq).execute().use { pollResp ->
                val pollBody = pollResp.body?.string().orEmpty()
                if (!pollResp.isSuccessful) {
                    if (pollResp.code in 400..499 && pollResp.code != 429) {
                        throw IllegalStateException("AI Processing Error ${pollResp.code}: ${BackendProxyClient.sanitizeForDisplay(pollBody, rootProxy)}")
                    }
                    return@use
                }
                val json = JSONObject(pollBody)
                val status = json.optString("status").uppercase()
                if (status == "FAILED" || status == "ERROR") {
                    throw IllegalStateException("AI processing failed on cluster: ${BackendProxyClient.sanitizeForDisplay(pollBody, rootProxy)}")
                }
                if (hasFalResultPayload(json)) {
                    return json
                }
                if (status == "COMPLETED") {
                    val fetchTarget = responseUrl.ifBlank { json.optString("response_url") }
                    if (fetchTarget.isNotBlank()) {
                        val resUrl = "$rootProxy/api/image?statusUrl=${java.net.URLEncoder.encode(fetchTarget, "UTF-8")}"
                        val resReq = Request.Builder().url(resUrl).withProxyAuth("Bearer", firebaseToken).get().build()
                        client.newCall(resReq).execute().use { finalResp ->
                            val finalBody = finalResp.body?.string().orEmpty()
                            return JSONObject(finalBody)
                        }
                    }
                    return json
                } else if (attempts % 3 == 0) {
                    onProgressLog("> Processing on AI cluster ($status)...\n")
                }
            }
        }
        throw IllegalStateException("AI graphics processing timed out. Please retry.")
    }

    private fun hasFalResultPayload(json: JSONObject): Boolean {
        if (extractImageUrlFromJson(json).isNotBlank()) return true
        if (json.has("results") || json.has("objects")) return true
        val masks = json.optJSONArray("masks")
        return masks != null && masks.length() > 0
    }

    private fun detectFacesOnDeviceMlKit(source: Bitmap): List<DetectedPrivacyBox> {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .setMinFaceSize(0.03f)
            .build()
        val detector = FaceDetection.getClient(options)
        return try {
            val image = InputImage.fromBitmap(source, 0)
            val faces = Tasks.await(detector.process(image))
            val w = source.width.toFloat().coerceAtLeast(1f)
            val h = source.height.toFloat().coerceAtLeast(1f)
            faces.map { face ->
                val b = face.boundingBox
                val ymin = (b.top / h).coerceIn(0f, 1f)
                val xmin = (b.left / w).coerceIn(0f, 1f)
                val ymax = (b.bottom / h).coerceIn((ymin + 0.02f).coerceAtMost(1f), 1f)
                val xmax = (b.right / w).coerceIn((xmin + 0.02f).coerceAtMost(1f), 1f)
                DetectedPrivacyBox(
                    label = "face",
                    category = "face",
                    ymin = ymin,
                    xmin = xmin,
                    ymax = ymax,
                    xmax = xmax
                )
            }
        } finally {
            detector.close()
        }
    }

    private suspend fun detectBoxesWithFlorence2(
        client: OkHttpClient,
        rootProxy: String,
        firebaseToken: String?,
        source: Bitmap,
        detectFaces: Boolean,
        detectPlates: Boolean,
        onProgressLog: (String) -> Unit
    ): List<DetectedPrivacyBox> {
        val targets = buildList {
            if (detectFaces) add("human face" to "face")
            if (detectPlates) add("license plate" to "license_plate")
        }
        return buildList {
            targets.forEach { (query, cat) ->
                addAll(detectQueryBoxesWithFlorence2(client, rootProxy, firebaseToken, source, query, cat, onProgressLog))
            }
        }
    }

    private suspend fun detectQueryBoxesWithFlorence2(
        client: OkHttpClient,
        rootProxy: String,
        firebaseToken: String?,
        source: Bitmap,
        query: String,
        category: String,
        onProgressLog: (String) -> Unit
    ): List<DetectedPrivacyBox> {
        val visionSource = GraphicsBitmapProcessor.clampToMaxDimension(source, 1024)
        val dataUri = bitmapToDataUri(visionSource, usePng = false)
        val vw = visionSource.width.toFloat().coerceAtLeast(1f)
        val vh = visionSource.height.toFloat().coerceAtLeast(1f)

        onProgressLog("> Detecting \"$query\" via Florence-2 Large...\n")
        val payload = JSONObject().apply {
            put("provider", "fal")
            put("model", AiPrivacyModel.FLORENCE_2.endpointOrId)
            put("image_url", dataUri)
            put("text_input", query)
        }
        val json = runFalQueueJsonJob(client, rootProxy, firebaseToken, payload, onProgressLog)
        val bboxes = json.optJSONObject("results")?.optJSONArray("bboxes")
            ?: json.optJSONArray("bboxes")
            ?: JSONArray()
        return buildList {
            for (i in 0 until bboxes.length()) {
                val item = bboxes.optJSONObject(i) ?: continue
                val coords = item.optJSONArray("box_2d")
                    ?: item.optJSONArray("bbox")
                    ?: continue
                if (coords.length() < 4) continue
                val rawX1 = coords.optDouble(0, 0.0).toFloat()
                val rawY1 = coords.optDouble(1, 0.0).toFloat()
                val rawX2 = coords.optDouble(2, 0.0).toFloat()
                val rawY2 = coords.optDouble(3, 0.0).toFloat()
                val isNormalized = rawX2 <= 1.05f && rawY2 <= 1.05f
                val xmin = (if (isNormalized) rawX1 else rawX1 / vw).coerceIn(0f, 1f)
                val ymin = (if (isNormalized) rawY1 else rawY1 / vh).coerceIn(0f, 1f)
                val xmax = (if (isNormalized) rawX2 else rawX2 / vw).coerceIn((xmin + 0.02f).coerceAtMost(1f), 1f)
                val ymax = (if (isNormalized) rawY2 else rawY2 / vh).coerceIn((ymin + 0.02f).coerceAtMost(1f), 1f)
                add(
                    DetectedPrivacyBox(
                        label = item.optString("label", category),
                        category = category,
                        ymin = ymin,
                        xmin = xmin,
                        ymax = ymax,
                        xmax = xmax
                    )
                )
            }
        }
    }

    private suspend fun detectBoxesWithMoondream(
        client: OkHttpClient,
        rootProxy: String,
        firebaseToken: String?,
        source: Bitmap,
        model: AiPrivacyModel,
        detectFaces: Boolean,
        detectPlates: Boolean,
        onProgressLog: (String) -> Unit
    ): List<DetectedPrivacyBox> {
        val targets = buildList {
            if (detectFaces) add("human face" to "face")
            if (detectPlates) add("license plate" to "license_plate")
        }
        return buildList {
            targets.forEach { (query, cat) ->
                addAll(
                    detectQueryBoxesWithMoondream(
                        client = client,
                        rootProxy = rootProxy,
                        firebaseToken = firebaseToken,
                        source = source,
                        modelEndpoint = model.endpointOrId,
                        displayName = model.displayName,
                        isV2 = model == AiPrivacyModel.MOONDREAM_2,
                        query = query,
                        category = cat,
                        onProgressLog = onProgressLog
                    )
                )
            }
        }
    }

    private suspend fun detectQueryBoxesWithMoondream(
        client: OkHttpClient,
        rootProxy: String,
        firebaseToken: String?,
        source: Bitmap,
        modelEndpoint: String,
        displayName: String,
        isV2: Boolean,
        query: String,
        category: String,
        onProgressLog: (String) -> Unit
    ): List<DetectedPrivacyBox> {
        val visionSource = GraphicsBitmapProcessor.clampToMaxDimension(source, 1024)
        val dataUri = bitmapToDataUri(visionSource, usePng = false)
        onProgressLog("> Detecting \"$query\" via $displayName...\n")
        val payload = JSONObject().apply {
            put("provider", "fal")
            put("model", modelEndpoint)
            put("image_url", dataUri)
            if (isV2) {
                put("object", query)
            } else {
                put("prompt", query)
            }
        }
        val json = runFalQueueJsonJob(client, rootProxy, firebaseToken, payload, onProgressLog)
        val objs = json.optJSONArray("objects") ?: JSONArray()
        return buildList {
            for (i in 0 until objs.length()) {
                val obj = objs.optJSONObject(i) ?: continue
                val xmin = obj.optDouble("x_min", 0.0).toFloat().coerceIn(0f, 1f)
                val ymin = obj.optDouble("y_min", 0.0).toFloat().coerceIn(0f, 1f)
                val xmax = obj.optDouble("x_max", 0.0).toFloat().coerceIn((xmin + 0.02f).coerceAtMost(1f), 1f)
                val ymax = obj.optDouble("y_max", 0.0).toFloat().coerceIn((ymin + 0.02f).coerceAtMost(1f), 1f)
                add(
                    DetectedPrivacyBox(
                        label = category,
                        category = category,
                        ymin = ymin,
                        xmin = xmin,
                        ymax = ymax,
                        xmax = xmax
                    )
                )
            }
        }
    }

    private fun computeAlphaForegroundBox(cutout: Bitmap): DetectedPrivacyBox? {
        val w = cutout.width
        val h = cutout.height
        val pix = IntArray(w * h)
        cutout.getPixels(pix, 0, w, 0, 0, w, h)
        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                val a = (pix[rowOff + x] ushr 24) and 0xFF
                if (a >= 32) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX <= minX || maxY <= minY) return null
        val wf = w.toFloat().coerceAtLeast(1f)
        val hf = h.toFloat().coerceAtLeast(1f)
        val ymin = (minY / hf).coerceIn(0f, 1f)
        val xmin = (minX / wf).coerceIn(0f, 1f)
        val ymax = ((maxY + 1) / hf).coerceIn((ymin + 0.02f).coerceAtMost(1f), 1f)
        val xmax = ((maxX + 1) / wf).coerceIn((xmin + 0.02f).coerceAtMost(1f), 1f)
        return DetectedPrivacyBox(
            label = "subject",
            category = "subject",
            ymin = ymin,
            xmin = xmin,
            ymax = ymax,
            xmax = xmax
        )
    }

    private suspend fun runContourPrivacyBlur(
        client: OkHttpClient,
        rootProxy: String,
        firebaseToken: String?,
        source: Bitmap,
        model: AiPrivacyModel,
        blurFaces: Boolean,
        blurPlates: Boolean,
        style: AiPrivacyBlurStyle,
        strength: Float,
        onProgressLog: (String) -> Unit
    ): AiGraphicsExecutionResult {
        val dataUri = bitmapToDataUri(source, usePng = false)
        val targets = buildList {
            if (blurFaces) add("human face" to "face")
            if (blurPlates) add("license plate" to "license_plate")
        }
        val w = source.width
        val h = source.height
        val unionAlpha = IntArray(w * h)
        var maskCount = 0
        val fallbackBoxes = mutableListOf<DetectedPrivacyBox>()

        targets.forEach { (query, cat) ->
            onProgressLog("> Segmenting $query contours via ${model.displayName}...\n")
            val payload = JSONObject().apply {
                put("provider", "fal")
                put("model", model.endpointOrId)
                put("image_url", dataUri)
                if (model == AiPrivacyModel.LANG_SAM) {
                    put("text_prompt", query)
                } else {
                    put("prompt", query)
                }
            }
            val json = runFalQueueJsonJob(client, rootProxy, firebaseToken, payload, onProgressLog)
            val maskUrls = mutableListOf<String>()
            val masksArr = json.optJSONArray("masks")
            if (masksArr != null) {
                for (i in 0 until masksArr.length()) {
                    val mObj = masksArr.optJSONObject(i) ?: continue
                    val u = mObj.optString("url")
                    if (u.isNotBlank()) {
                        maskUrls.add(u)
                    } else {
                        val boxArr = mObj.optJSONArray("box")
                        if (boxArr != null && boxArr.length() >= 4) {
                            val b0 = boxArr.optDouble(0, 0.0).toFloat()
                            val b1 = boxArr.optDouble(1, 0.0).toFloat()
                            val b2 = boxArr.optDouble(2, 0.0).toFloat()
                            val b3 = boxArr.optDouble(3, 0.0).toFloat()
                            val isNorm = b2 <= 1.05f && b3 <= 1.05f
                            val ymin = (if (isNorm) b0 else b0 / h).coerceIn(0f, 1f)
                            val xmin = (if (isNorm) b1 else b1 / w).coerceIn(0f, 1f)
                            val ymax = (if (isNorm) b2 else b2 / h).coerceIn((ymin + 0.02f).coerceAtMost(1f), 1f)
                            val xmax = (if (isNorm) b3 else b3 / w).coerceIn((xmin + 0.02f).coerceAtMost(1f), 1f)
                            fallbackBoxes.add(
                                DetectedPrivacyBox(
                                    label = mObj.optString("label", cat),
                                    category = cat,
                                    ymin = ymin,
                                    xmin = xmin,
                                    ymax = ymax,
                                    xmax = xmax
                                )
                            )
                        }
                    }
                }
            }
            if (maskUrls.isEmpty()) {
                val singleUrl = extractImageUrlFromJson(json)
                if (singleUrl.isNotBlank()) {
                    maskUrls.add(singleUrl)
                }
            }
            maskUrls.forEach { url ->
                val bmp = downloadBitmapFromUrlOrDataUri(client, url)
                val scaled = if (bmp.width != w || bmp.height != h) {
                    Bitmap.createScaledBitmap(bmp, w, h, true).also { bmp.recycle() }
                } else {
                    bmp
                }
                val pix = IntArray(w * h)
                scaled.getPixels(pix, 0, w, 0, 0, w, h)
                val hasAlpha = checkHasTransparency(scaled)
                scaled.recycle()

                var contributed = false
                for (i in pix.indices) {
                    val c = pix[i]
                    val weight = if (hasAlpha) {
                        (c ushr 24) and 0xFF
                    } else {
                        val r = (c ushr 16) and 0xFF
                        val g = (c ushr 8) and 0xFF
                        val b = c and 0xFF
                        if (abs(r - g) < 18 && abs(g - b) < 18) {
                            (0.299f * r + 0.587f * g + 0.114f * b).roundToInt().coerceIn(0, 255)
                        } else {
                            0
                        }
                    }
                    if (weight > 24) contributed = true
                    if (weight > unionAlpha[i]) unionAlpha[i] = weight
                }
                if (contributed) maskCount++
            }
        }

        val hasAnyContourMask = unionAlpha.any { it > 24 }
        return if (hasAnyContourMask) {
            val blurred = applyPrivacyBlurWithContourMask(source, unionAlpha, style, strength)
            AiGraphicsExecutionResult(
                resultBitmap = blurred,
                detectedBoxes = fallbackBoxes,
                summaryNote = "Contour privacy blur applied via ${model.displayName} ($maskCount mask layer(s), ${style.label})."
            )
        } else if (fallbackBoxes.isNotEmpty()) {
            val blurred = applyPrivacyBlurRegions(source, fallbackBoxes, style, strength)
            AiGraphicsExecutionResult(
                resultBitmap = blurred,
                detectedBoxes = fallbackBoxes,
                summaryNote = "Detected & blurred ${fallbackBoxes.size} region(s) via ${model.displayName} (${style.label})."
            )
        } else {
            AiGraphicsExecutionResult(
                resultBitmap = source.copy(Bitmap.Config.ARGB_8888, true),
                summaryNote = "Scan finished (${model.displayName}): no faces or license plates detected."
            )
        }
    }

    private fun checkHasTransparency(bmp: Bitmap): Boolean {
        val stepX = max(1, bmp.width / 24)
        val stepY = max(1, bmp.height / 24)
        for (y in 0 until bmp.height step stepY) {
            for (x in 0 until bmp.width step stepX) {
                if (((bmp.getPixel(x, y) ushr 24) and 0xFF) < 245) return true
            }
        }
        return false
    }

    private fun detectBoundingBoxesWithVision(
        client: OkHttpClient,
        rootProxy: String,
        firebaseToken: String?,
        source: Bitmap,
        instruction: String,
        provider: String = "gemini",
        model: String = "gemini-4-hydrogen",
        onProgressLog: (String) -> Unit
    ): List<DetectedPrivacyBox> {
        val visionSource = GraphicsBitmapProcessor.clampToMaxDimension(source, 1024)
        val dataUri = bitmapToDataUri(visionSource, usePng = false)

        val contentArr = JSONArray().apply {
            put(JSONObject().put("type", "text").put("text", instruction))
            put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", dataUri)))
        }
        val messagesArr = JSONArray().apply {
            put(JSONObject().put("role", "user").put("content", contentArr))
        }
        val payload = JSONObject().apply {
            put("provider", provider)
            put("model", model)
            put("temperature", 0.1)
            put("messages", messagesArr)
        }
        val req = Request.Builder()
            .url("$rootProxy/api/chat")
            .withProxyAuth("Bearer", firebaseToken)
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaTypeOrNull()))
            .build()

        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Vision Detection Error ${resp.code}: ${BackendProxyClient.sanitizeForDisplay(raw, rootProxy)}")
            }
            val json = JSONObject(raw)
            val text = json.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            onProgressLog("> Vision AI bounding-box analysis received.\n")
            return parseBoundingBoxesJson(text)
        }
    }

    private fun parseBoundingBoxesJson(rawText: String): List<DetectedPrivacyBox> {
        val cleaned = rawText.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('[')
        val end = cleaned.lastIndexOf(']')
        if (start == -1 || end <= start) return emptyList()
        return try {
            val arr = JSONArray(cleaned.substring(start, end + 1))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val ymin = (obj.optDouble("ymin", 0.0) / 1000.0).toFloat().coerceIn(0f, 1f)
                    val xmin = (obj.optDouble("xmin", 0.0) / 1000.0).toFloat().coerceIn(0f, 1f)
                    val ymax = (obj.optDouble("ymax", 1000.0) / 1000.0).toFloat().coerceIn(ymin + 0.02f, 1f)
                    val xmax = (obj.optDouble("xmax", 1000.0) / 1000.0).toFloat().coerceIn(xmin + 0.02f, 1f)
                    add(
                        DetectedPrivacyBox(
                            label = obj.optString("label", "target"),
                            category = obj.optString("category", "face"),
                            ymin = ymin,
                            xmin = xmin,
                            ymax = ymax,
                            xmax = xmax
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun extractImageUrlFromJson(json: JSONObject): String {
        json.optJSONArray("images")?.optJSONObject(0)?.optString("url")?.takeIf { it.isNotBlank() }?.let { return it }
        json.optJSONArray("masks")?.optJSONObject(0)?.optString("url")?.takeIf { it.isNotBlank() }?.let { return it }
        json.optJSONObject("image")?.optString("url")?.takeIf { it.isNotBlank() }?.let { return it }
        json.optJSONObject("output")?.optString("url")?.takeIf { it.isNotBlank() }?.let { return it }
        json.optJSONObject("response")?.let { nested ->
            val fromNested = extractImageUrlFromJson(nested)
            if (fromNested.isNotBlank()) return fromNested
        }
        val directUrl = json.optString("url")
            .ifBlank { json.optString("image_url") }
            .ifBlank { json.optString("output_url") }
        if (directUrl.isNotBlank()) return directUrl
        val b64 = json.optString("image_base64").ifBlank { json.optString("b64_json") }
        if (b64.isNotBlank()) return if (b64.startsWith("data:")) b64 else "data:image/png;base64,$b64"
        return ""
    }

    private fun downloadBitmapFromUrlOrDataUri(client: OkHttpClient, urlOrData: String): Bitmap {
        if (urlOrData.startsWith("data:", ignoreCase = true)) {
            val b64 = urlOrData.substringAfter(",", "")
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IllegalStateException("Failed to decode base64 AI image.")
        }
        val req = Request.Builder().url(urlOrData).get().build()
        client.newCall(req).execute().use { resp ->
            val bytes = resp.body?.bytes()
            if (!resp.isSuccessful || bytes == null || bytes.isEmpty()) {
                throw IllegalStateException("Failed to download AI output image (HTTP ${resp.code}).")
            }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IllegalStateException("Downloaded AI image could not be decoded.")
        }
    }

    private fun bitmapToDataUri(bitmap: Bitmap, usePng: Boolean): String {
        val out = ByteArrayOutputStream()
        if (usePng) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            return "data:image/png;base64,$b64"
        }
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }

    private fun renderBinaryMaskBitmap(width: Int, height: Int, strokes: List<AiBrushStroke>): Bitmap {
        val mask = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(mask)
        canvas.drawColor(Color.BLACK)
        val longest = max(width, height).toFloat()

        strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (stroke.isEraser) Color.BLACK else Color.WHITE
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = (stroke.radiusNorm * longest * 2f).coerceAtLeast(8f)
            }
            if (stroke.points.size == 1) {
                val pt = stroke.points.first()
                paint.style = Paint.Style.FILL
                canvas.drawCircle(pt.x * width, pt.y * height, paint.strokeWidth / 2f, paint)
            } else {
                val path = Path().apply {
                    moveTo(stroke.points.first().x * width, stroke.points.first().y * height)
                    for (i in 1 until stroke.points.size) {
                        lineTo(stroke.points[i].x * width, stroke.points[i].y * height)
                    }
                }
                canvas.drawPath(path, paint)
            }
        }
        return mask
    }

    private fun extractAlphaMaskBitmap(cutout: Bitmap, width: Int, height: Int): Bitmap {
        val scaled = if (cutout.width != width || cutout.height != height) {
            Bitmap.createScaledBitmap(cutout, width, height, true)
        } else cutout
        val pix = IntArray(width * height)
        scaled.getPixels(pix, 0, width, 0, 0, width, height)
        val maskPix = IntArray(width * height)
        for (i in pix.indices) {
            val a = (pix[i] ushr 24) and 0xFF
            maskPix[i] = (0xFF shl 24) or (a shl 16) or (a shl 8) or a
        }
        if (scaled !== cutout) scaled.recycle()
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(maskPix, 0, width, 0, 0, width, height)
        }
    }

    private fun applySelectiveAdjustmentWithMask(
        source: Bitmap,
        maskBitmap: Bitmap,
        params: AiGraphicsParametersState
    ): Bitmap {
        val w = source.width
        val h = source.height
        val adjustedLayer = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val adjCanvas = Canvas(adjustedLayer)

        val satMatrix = ColorMatrix().apply { setSaturation(params.selectiveSaturation.coerceIn(0f, 2f)) }
        val c = params.selectiveContrast.coerceIn(0.4f, 2.2f)
        val b = params.selectiveBrightness.coerceIn(-120f, 120f)
        val translate = (-0.5f * c + 0.5f) * 255f + b
        val warmth = params.selectiveWarmth.coerceIn(-60f, 60f)
        val bcMatrix = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, translate + warmth * 0.8f,
                0f, c, 0f, 0f, translate + warmth * 0.25f,
                0f, 0f, c, 0f, translate - warmth * 0.8f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        satMatrix.postConcat(bcMatrix)
        adjCanvas.drawBitmap(
            source,
            0f,
            0f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = ColorMatrixColorFilter(satMatrix) }
        )

        val scaledMask = if (maskBitmap.width != w || maskBitmap.height != h) {
            Bitmap.createScaledBitmap(maskBitmap, w, h, true)
        } else maskBitmap

        val srcPix = IntArray(w * h)
        val adjPix = IntArray(w * h)
        val mskPix = IntArray(w * h)
        source.getPixels(srcPix, 0, w, 0, 0, w, h)
        adjustedLayer.getPixels(adjPix, 0, w, 0, 0, w, h)
        scaledMask.getPixels(mskPix, 0, w, 0, 0, w, h)

        val outPix = IntArray(w * h)
        for (i in outPix.indices) {
            val rawMask = ((mskPix[i] ushr 16) and 0xFF) / 255f
            val weight = if (params.selectiveInvertMask) 1f - rawMask else rawMask
            val sc = srcPix[i]
            val ac = adjPix[i]
            val sa = (sc ushr 24) and 0xFF
            val sr = (sc ushr 16) and 0xFF
            val sg = (sc ushr 8) and 0xFF
            val sb = sc and 0xFF

            val ar = (ac ushr 16) and 0xFF
            val ag = (ac ushr 8) and 0xFF
            val ab = ac and 0xFF

            val or = (sr + (ar - sr) * weight).roundToInt().coerceIn(0, 255)
            val og = (sg + (ag - sg) * weight).roundToInt().coerceIn(0, 255)
            val ob = (sb + (ab - sb) * weight).roundToInt().coerceIn(0, 255)
            outPix[i] = (sa shl 24) or (or shl 16) or (og shl 8) or ob
        }

        adjustedLayer.recycle()
        if (scaledMask !== maskBitmap) scaledMask.recycle()
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(outPix, 0, w, 0, 0, w, h)
        }
    }

    private fun compositeForegroundOverBlurredBackground(
        original: Bitmap,
        cutout: Bitmap,
        blurStrength: Int
    ): Bitmap {
        val w = original.width
        val h = original.height
        val blurredBg = fastDownscaleBlur(original, blurStrength.coerceIn(4, 24))
        val scaledCutout = if (cutout.width != w || cutout.height != h) {
            Bitmap.createScaledBitmap(cutout, w, h, true)
        } else cutout

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawBitmap(blurredBg, 0f, 0f, null)
        c.drawBitmap(scaledCutout, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        if (blurredBg !== original) blurredBg.recycle()
        if (scaledCutout !== cutout) scaledCutout.recycle()
        return out
    }

    private fun fastDownscaleBlur(src: Bitmap, radius: Int): Bitmap {
        val factor = (radius / 3f).coerceIn(2f, 8f)
        val smallW = max(16, (src.width / factor).roundToInt())
        val smallH = max(16, (src.height / factor).roundToInt())
        val small = Bitmap.createScaledBitmap(src, smallW, smallH, true)
        val small2 = Bitmap.createScaledBitmap(small, max(12, smallW / 2), max(12, smallH / 2), true)
        small.recycle()
        val up = Bitmap.createScaledBitmap(small2, src.width, src.height, true)
        small2.recycle()
        return up
    }

    private fun renderSubjectHighlightPreview(source: Bitmap, cutout: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val scaledCutout = if (cutout.width != w || cutout.height != h) {
            Bitmap.createScaledBitmap(cutout, w, h, true)
        } else cutout

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        // Dim background slightly, tint foreground mask subtly cyan-emerald so subject stands out crisply
        val dimPaint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(
                ColorMatrix().apply {
                    setScale(0.45f, 0.45f, 0.50f, 1f)
                }
            )
        }
        canvas.drawBitmap(source, 0f, 0f, dimPaint)

        val tintCutout = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val tintCanvas = Canvas(tintCutout)
        tintCanvas.drawBitmap(scaledCutout, 0f, 0f, null)
        tintCanvas.drawColor(Color.argb(65, 16, 185, 129), PorterDuff.Mode.SRC_ATOP)

        canvas.drawBitmap(scaledCutout, 0f, 0f, null)
        canvas.drawBitmap(tintCutout, 0f, 0f, null)
        tintCutout.recycle()
        if (scaledCutout !== cutout) scaledCutout.recycle()
        return out
    }

    private fun buildGenerativeExpandCanvasAndMask(
        source: Bitmap,
        params: AiGraphicsParametersState
    ): Pair<Bitmap, Bitmap> {
        val r = params.expandRatio.coerceIn(0.15f, 0.75f)
        val padL = if (params.expandLeft) (source.width * r).roundToInt() else 0
        val padR = if (params.expandRight) (source.width * r).roundToInt() else 0
        val padT = if (params.expandTop) (source.height * r).roundToInt() else 0
        val padB = if (params.expandBottom) (source.height * r).roundToInt() else 0

        val outW = (source.width + padL + padR).coerceAtMost(2048)
        val outH = (source.height + padT + padB).coerceAtMost(2048)
        val scale = min(
            outW.toFloat() / (source.width + padL + padR).toFloat(),
            outH.toFloat() / (source.height + padT + padB).toFloat()
        )
        val drawSrcW = max(16, (source.width * scale).roundToInt())
        val drawSrcH = max(16, (source.height * scale).roundToInt())
        val ox = (padL * scale).roundToInt()
        val oy = (padT * scale).roundToInt()

        val scaledSrc = Bitmap.createScaledBitmap(source, drawSrcW, drawSrcH, true)
        val padded = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        Canvas(padded).apply {
            drawColor(Color.rgb(22, 24, 29))
            drawBitmap(scaledSrc, ox.toFloat(), oy.toFloat(), null)
        }
        if (scaledSrc !== source) scaledSrc.recycle()

        val mask = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        Canvas(mask).apply {
            drawColor(Color.WHITE) // White = area to AI generate
            val keepPaint = Paint().apply { color = Color.BLACK; style = Paint.Style.FILL }
            // Keep 4px inner feather overlap
            val overlap = 4f
            drawRect(
                ox + overlap,
                oy + overlap,
                (ox + drawSrcW - overlap).coerceAtLeast(ox + 1f),
                (oy + drawSrcH - overlap).coerceAtLeast(oy + 1f),
                keepPaint
            )
        }
        return padded to mask
    }

    private fun applyPrivacyBlurRegions(
        source: Bitmap,
        boxes: List<DetectedPrivacyBox>,
        style: AiPrivacyBlurStyle,
        strength: Float
    ): Bitmap {
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        if (boxes.isEmpty()) return out
        val canvas = Canvas(out)
        val w = out.width
        val h = out.height

        boxes.forEach { box ->
            val x1 = (box.xmin * w).roundToInt().coerceIn(0, w - 2)
            val y1 = (box.ymin * h).roundToInt().coerceIn(0, h - 2)
            val x2 = (box.xmax * w).roundToInt().coerceIn(x1 + 2, w)
            val y2 = (box.ymax * h).roundToInt().coerceIn(y1 + 2, h)
            val bw = x2 - x1
            val bh = y2 - y1
            val region = Bitmap.createBitmap(out, x1, y1, bw, bh)
            val processed = when (style) {
                AiPrivacyBlurStyle.GAUSSIAN -> fastDownscaleBlur(region, (8 + strength * 16).roundToInt())
                AiPrivacyBlurStyle.PIXELATE -> {
                    val blocks = max(4, (14 - strength * 10).roundToInt())
                    val tiny = Bitmap.createScaledBitmap(region, blocks, max(4, (blocks * (bh.toFloat() / bw)).roundToInt()), false)
                    Bitmap.createScaledBitmap(tiny, bw, bh, false).also { tiny.recycle() }
                }
            }
            canvas.drawBitmap(processed, x1.toFloat(), y1.toFloat(), null)
            region.recycle()
            processed.recycle()
        }
        return out
    }

    private fun applyPrivacyBlurWithContourMask(
        source: Bitmap,
        maskAlpha: IntArray,
        style: AiPrivacyBlurStyle,
        strength: Float
    ): Bitmap {
        val w = source.width
        val h = source.height
        val blurredLayer = when (style) {
            AiPrivacyBlurStyle.GAUSSIAN -> fastDownscaleBlur(source, (10 + strength * 16).roundToInt())
            AiPrivacyBlurStyle.PIXELATE -> {
                val cols = max(18, (64 - strength * 42).roundToInt())
                val rows = max(18, (cols * (h.toFloat() / w)).roundToInt())
                val tiny = Bitmap.createScaledBitmap(source, cols, rows, false)
                Bitmap.createScaledBitmap(tiny, w, h, false).also { tiny.recycle() }
            }
        }
        val srcPix = IntArray(w * h)
        val blurPix = IntArray(w * h)
        source.getPixels(srcPix, 0, w, 0, 0, w, h)
        blurredLayer.getPixels(blurPix, 0, w, 0, 0, w, h)
        blurredLayer.recycle()

        val outPix = IntArray(w * h)
        for (i in outPix.indices) {
            val weight = (maskAlpha[i].coerceIn(0, 255)) / 255f
            if (weight <= 0.01f) {
                outPix[i] = srcPix[i]
            } else if (weight >= 0.99f) {
                outPix[i] = blurPix[i]
            } else {
                val sc = srcPix[i]
                val bc = blurPix[i]
                val sa = (sc ushr 24) and 0xFF
                val sr = (sc ushr 16) and 0xFF
                val sg = (sc ushr 8) and 0xFF
                val sb = sc and 0xFF
                val br = (bc ushr 16) and 0xFF
                val bg = (bc ushr 8) and 0xFF
                val bb = bc and 0xFF
                val r = (sr + (br - sr) * weight).roundToInt().coerceIn(0, 255)
                val g = (sg + (bg - sg) * weight).roundToInt().coerceIn(0, 255)
                val b = (sb + (bb - sb) * weight).roundToInt().coerceIn(0, 255)
                outPix[i] = (sa shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(outPix, 0, w, 0, 0, w, h)
        }
    }

    private fun applySubjectAwareCrop(
        source: Bitmap,
        subjectBox: DetectedPrivacyBox?,
        targetRatio: Float
    ): Bitmap {
        val w = source.width
        val h = source.height
        val imgRatio = w.toFloat() / h.toFloat()

        var cropW = w
        var cropH = h
        if (imgRatio > targetRatio) {
            cropW = (h * targetRatio).roundToInt().coerceIn(1, w)
        } else {
            cropH = (w / targetRatio).roundToInt().coerceIn(1, h)
        }

        val cx = subjectBox?.let { ((it.xmin + it.xmax) / 2f) * w } ?: (w / 2f)
        val cy = subjectBox?.let { ((it.ymin + it.ymax) / 2f) * h } ?: (h / 2f)

        val left = (cx - cropW / 2f).roundToInt().coerceIn(0, max(0, w - cropW))
        val top = (cy - cropH / 2f).roundToInt().coerceIn(0, max(0, h - cropH))
        return Bitmap.createBitmap(source, left, top, cropW, cropH)
    }

    private fun ensureSameAspectOrDimensions(bmp: Bitmap, targetW: Int, targetH: Int): Bitmap {
        return if (abs(bmp.width - targetW) <= 4 && abs(bmp.height - targetH) <= 4) {
            bmp
        } else {
            Bitmap.createScaledBitmap(bmp, targetW, targetH, true).also {
                if (it !== bmp) bmp.recycle()
            }
        }
    }
}

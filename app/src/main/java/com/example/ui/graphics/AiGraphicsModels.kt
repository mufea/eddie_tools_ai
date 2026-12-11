package com.example.ui.graphics

import android.graphics.Color as AndroidColor
import androidx.compose.ui.geometry.Offset

enum class AiGraphicsCategory(val label: String) {
    CORE("Core AI Tools"),
    MASKING("Smart Mask & Selection"),
    ENHANCE("Enhancement")
}

enum class AiGraphicsTool(
    val id: String,
    val title: String,
    val shortBadge: String,
    val category: AiGraphicsCategory,
    val description: String,
    val usesBrushMask: Boolean = false,
    val isProFeature: Boolean = false
) {
    BG_REMOVE(
        id = "background-remove",
        title = "Background Remove",
        shortBadge = "PNG Alpha",
        category = AiGraphicsCategory.CORE,
        description = "Auto-remove background into a clean transparent PNG with optional edge refinement."
    ),
    UPSCALE(
        id = "upscale",
        title = "Smart Upscale 2x / 4x",
        shortBadge = "Super-Res",
        category = AiGraphicsCategory.CORE,
        description = "AI detail enhancement upscaling at 2x or 4x resolution."
    ),
    INPAINT(
        id = "inpaint",
        title = "Object Removal & Inpaint",
        shortBadge = "Brush Mask",
        category = AiGraphicsCategory.CORE,
        description = "Paint over unwanted objects with the brush mask to seamlessly reconstruct the background.",
        usesBrushMask = true
    ),
    BG_REPLACE(
        id = "background-replace",
        title = "Background Replacement",
        shortBadge = "Scene Swap",
        category = AiGraphicsCategory.CORE,
        description = "Replace the background with an AI-generated scene, solid color, or studio blur."
    ),
    EXPAND(
        id = "generative-expand",
        title = "Generative Expand / Uncrop",
        shortBadge = "Outpaint",
        category = AiGraphicsCategory.CORE,
        description = "Extend canvas edges (top/bottom/left/right) with AI-synthesized scene continuation.",
        isProFeature = true
    ),
    RESTORE(
        id = "restore",
        title = "Photo Restoration",
        shortBadge = "De-Scratch",
        category = AiGraphicsCategory.CORE,
        description = "Repair old or damaged photos: remove scratches, grain, blur, and faded tones."
    ),
    SUBJECT_SELECT(
        id = "subject-select",
        title = "Smart Subject Selection",
        shortBadge = "1-Tap Mask",
        category = AiGraphicsCategory.MASKING,
        description = "Automatically detect and isolate the primary subject into a reusable cutout & mask."
    ),
    PRIVACY_DETECT(
        id = "privacy-detect",
        title = "Face & Plate Privacy Blur",
        shortBadge = "Vision AI",
        category = AiGraphicsCategory.MASKING,
        description = "Detect human faces and license plates with AI Vision and apply privacy blur."
    ),
    SMART_CROP(
        id = "smart-crop",
        title = "Smart Crop · Subject-Aware",
        shortBadge = "Auto Frame",
        category = AiGraphicsCategory.MASKING,
        description = "Subject-aware cropping that keeps your main subject centered in 1:1, 4:5, 16:9, or 9:16."
    ),
    SELECTIVE_ADJUST(
        id = "selective-adjust",
        title = "Selective Adjustment Mask",
        shortBadge = "Brush / Subject",
        category = AiGraphicsCategory.MASKING,
        description = "Apply brightness, contrast, saturation & warmth strictly inside your brush or subject mask.",
        usesBrushMask = true
    ),
    BG_BLUR_MASK(
        id = "background-blur",
        title = "Background Blur Mask",
        shortBadge = "Portrait Bokeh",
        category = AiGraphicsCategory.MASKING,
        description = "Automatically isolate the foreground subject and apply adjustable studio bokeh blur to the background."
    ),
    ENHANCE(
        id = "enhance",
        title = "AI Photo Enhancement",
        shortBadge = "1-Tap Pro",
        category = AiGraphicsCategory.ENHANCE,
        description = "One-tap denoise, sharpen, exposure & color balance with Low, Medium, or High intensity."
    )
}

enum class AiBgReplaceMode(val label: String) {
    AI_PROMPT("AI Scene Prompt"),
    SOLID_COLOR("Solid Color"),
    BLUR_ORIGINAL("Blurred Original")
}

enum class AiPrivacyBlurStyle(val label: String) {
    GAUSSIAN("Smooth Blur"),
    PIXELATE("Mosaic Pixelate")
}

enum class AiEnhanceIntensity(val label: String, val creditCost: Double) {
    LOW("Low", 3.0),
    MEDIUM("Medium", 5.0),
    HIGH("High", 7.0)
}

enum class AiSmartCropRatio(val label: String, val ratio: Float) {
    RATIO_1_1("1:1", 1f),
    RATIO_4_5("4:5", 4f / 5f),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_9_16("9:16", 9f / 16f)
}

data class AiBrushStroke(
    val points: List<Offset>, // Normalized 0f..1f coordinates on image
    val radiusNorm: Float = 0.04f,
    val opacity: Float = 1f,
    val isEraser: Boolean = false
)

data class DetectedPrivacyBox(
    val label: String,
    val category: String, // "face" or "license_plate" or "subject"
    val ymin: Float,
    val xmin: Float,
    val ymax: Float,
    val xmax: Float
)

data class AiGraphicsParametersState(
    // 1. Background Remove
    val refineEdge: Boolean = true,
    val alphaMatting: Boolean = true,

    // 2. Smart Upscale
    val upscaleFactor: Int = 2, // 2 or 4
    val upscaleClarity: Float = 0.35f,

    // 3. Object Removal / Inpainting
    val inpaintPrompt: String = "",

    // 4. Background Replacement
    val bgReplaceMode: AiBgReplaceMode = AiBgReplaceMode.AI_PROMPT,
    val bgReplacePrompt: String = "Modern minimalist sunlit studio interior with soft bokeh",
    val bgReplaceColorArgb: Int = AndroidColor.WHITE,

    // 5. Generative Expand / Uncrop
    val expandTop: Boolean = false,
    val expandBottom: Boolean = false,
    val expandLeft: Boolean = true,
    val expandRight: Boolean = true,
    val expandRatio: Float = 0.35f, // 0.25f, 0.35f, 0.5f
    val expandPrompt: String = "",

    // 6. Photo Restoration
    val restoreFixScratches: Boolean = true,
    val restoreColorize: Boolean = true,
    val restoreStrength: Float = 0.65f,

    // 8. Face & License Plate Privacy
    val privacyBlurFaces: Boolean = true,
    val privacyBlurPlates: Boolean = true,
    val privacyBlurStyle: AiPrivacyBlurStyle = AiPrivacyBlurStyle.GAUSSIAN,
    val privacyBlurStrength: Float = 0.75f,

    // 9. Smart Crop
    val smartCropRatio: AiSmartCropRatio = AiSmartCropRatio.RATIO_1_1,

    // 10. Selective Adjustment Mask
    val selectiveBrightness: Float = 20f,   // -100..100
    val selectiveContrast: Float = 1.15f,   // 0.5..2.0
    val selectiveSaturation: Float = 1.2f,  // 0.0..2.0
    val selectiveWarmth: Float = 0f,        // -50..50
    val selectiveInvertMask: Boolean = false,
    val selectiveUseSubjectMask: Boolean = false,

    // 11. Background Blur Mask
    val bgBlurStrength: Int = 14, // 4..24

    // 12. AI Photo Enhancement
    val enhanceIntensity: AiEnhanceIntensity = AiEnhanceIntensity.MEDIUM
)

object AiGraphicsTokenPricing {
    fun estimateCost(tool: AiGraphicsTool, params: AiGraphicsParametersState): Double {
        return when (tool) {
            AiGraphicsTool.BG_REMOVE -> 4.0
            AiGraphicsTool.UPSCALE -> if (params.upscaleFactor >= 4) 9.0 else 5.0
            AiGraphicsTool.INPAINT -> 8.0
            AiGraphicsTool.BG_REPLACE -> when (params.bgReplaceMode) {
                AiBgReplaceMode.AI_PROMPT -> 8.0
                AiBgReplaceMode.SOLID_COLOR, AiBgReplaceMode.BLUR_ORIGINAL -> 4.0
            }
            AiGraphicsTool.EXPAND -> 9.0
            AiGraphicsTool.RESTORE -> 6.5
            AiGraphicsTool.SUBJECT_SELECT -> 3.5
            AiGraphicsTool.PRIVACY_DETECT -> 2.0
            AiGraphicsTool.SMART_CROP -> 2.0
            AiGraphicsTool.SELECTIVE_ADJUST -> if (params.selectiveUseSubjectMask) 3.5 else 0.0
            AiGraphicsTool.BG_BLUR_MASK -> 4.0
            AiGraphicsTool.ENHANCE -> params.enhanceIntensity.creditCost
        }
    }
}

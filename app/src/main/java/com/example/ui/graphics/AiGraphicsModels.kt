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

enum class AiBgRemoveModel(
    val endpoint: String,
    val displayName: String,
    val badge: String,
    val description: String
) {
    BIREFNET_V2(
        endpoint = "fal-ai/birefnet/v2",
        displayName = "BiRefNet v2",
        badge = "Default",
        description = "General-purpose cutout with foreground edge refinement"
    ),
    PIXELCUT(
        endpoint = "pixelcut/background-removal",
        displayName = "Pixelcut",
        badge = "Product",
        description = "Fast e-commerce & product photography background removal"
    ),
    IDEOGRAM(
        endpoint = "fal-ai/ideogram/remove-background",
        displayName = "Ideogram",
        badge = "Precision",
        description = "Prompt-free fine edge & intricate detail preservation"
    ),
    BRIA(
        endpoint = "fal-ai/bria/background/remove",
        displayName = "Bria",
        badge = "RMBG 2.0",
        description = "Commercial-safe background removal for complex scenes"
    ),
    IMAGEUTILS(
        endpoint = "fal-ai/imageutils/rembg",
        displayName = "Imageutils",
        badge = "Fast",
        description = "Lightweight high-speed utility background removal"
    ),
    RMBG3(
        endpoint = "bria/rmbg-3",
        displayName = "Rmbg3",
        badge = "RMBG 3.0",
        description = "Advanced cutout for fine hair, mesh, blur & optional subject prompt"
    ),
    BRIA_GUIDED(
        endpoint = "bria/guided-remove-background",
        displayName = "Bria Guided",
        badge = "Guided",
        description = "Text-guided cutout: describe which object(s) to preserve"
    )
}

enum class AiUpscaleModel(
    val endpoint: String,
    val displayName: String,
    val badge: String,
    val description: String,
    val supportsScaleSelector: Boolean = true,
    val supportsCreativity: Boolean = false,
    val supportsPrompt: Boolean = false
) {
    CLARITY(
        endpoint = "fal-ai/clarity-upscaler",
        displayName = "Clarity",
        badge = "Default",
        description = "Balanced photorealistic upscaling with adjustable clarity & resemblance",
        supportsScaleSelector = true,
        supportsCreativity = true,
        supportsPrompt = true
    ),
    CREATIVE(
        endpoint = "fal-ai/creative-upscaler",
        displayName = "Creative",
        badge = "Creative",
        description = "Creative texture & fine detail enhancement upscaler",
        supportsScaleSelector = true,
        supportsCreativity = true,
        supportsPrompt = true
    ),
    IDEOGRAM(
        endpoint = "fal-ai/ideogram/upscale",
        displayName = "Ideogram",
        badge = "2x Detail",
        description = "Enhances image resolution up to 2x with optional prompt guidance",
        supportsScaleSelector = false,
        supportsCreativity = false,
        supportsPrompt = true
    ),
    RECRAFT_CREATIVE(
        endpoint = "fal-ai/recraft/upscale/creative",
        displayName = "Recraft Creative",
        badge = "Artistic",
        description = "Boosts resolution while refining small details and faces",
        supportsScaleSelector = false,
        supportsCreativity = false,
        supportsPrompt = false
    ),
    RECRAFT_CRISP(
        endpoint = "fal-ai/recraft/upscale/crisp",
        displayName = "Recraft Crisp",
        badge = "Crisp",
        description = "Sharp, clean lines and edge clarity without heavy hallucination",
        supportsScaleSelector = false,
        supportsCreativity = false,
        supportsPrompt = false
    ),
    TOPAZ_TRANSPARENT(
        endpoint = "topaz/upscale/image/transparent",
        displayName = "Topaz Transparent",
        badge = "4x Alpha",
        description = "Fixed 4x upscaling preserving transparent PNG alpha channels",
        supportsScaleSelector = false,
        supportsCreativity = false,
        supportsPrompt = false
    ),
    TOPAZ_CREATIVE(
        endpoint = "topaz/upscale/image/creative",
        displayName = "Topaz Creative",
        badge = "Bloom 2",
        description = "Creative Topaz Bloom detail enhancement for art & photography",
        supportsScaleSelector = true,
        supportsCreativity = false,
        supportsPrompt = false
    ),
    TOPAZ_PRECISION(
        endpoint = "topaz/upscale/image/precision",
        displayName = "Topaz Precision",
        badge = "Gigapixel",
        description = "Faithful non-generative Topaz photo upscaling true to original pixels",
        supportsScaleSelector = true,
        supportsCreativity = false,
        supportsPrompt = false
    ),
    TOPAZ_GENERATIVE(
        endpoint = "topaz/upscale/image/generative",
        displayName = "Topaz Generative",
        badge = "Wonder",
        description = "Generative Topaz reconstruction for low-resolution or soft images",
        supportsScaleSelector = true,
        supportsCreativity = true,
        supportsPrompt = true
    ),
    SEEDVR_SEAMLESS(
        endpoint = "fal-ai/seedvr/upscale/image/seamless",
        displayName = "Seedvr Seamless",
        badge = "Tileable",
        description = "Upscaler engineered to preserve seamless tiling & pattern edges",
        supportsScaleSelector = true,
        supportsCreativity = false,
        supportsPrompt = false
    ),
    BRIA_EXACT(
        endpoint = "bria/upscale/image/exact",
        displayName = "Bria Exact",
        badge = "Exact",
        description = "Strictly preserves original text, faces, colors & PNG alpha up to 4x",
        supportsScaleSelector = true,
        supportsCreativity = false,
        supportsPrompt = false
    ),
    ESRGAN(
        endpoint = "fal-ai/esrgan",
        displayName = "Esrgan",
        badge = "Fast",
        description = "Fast lightweight deep super-resolution upscaling",
        supportsScaleSelector = true,
        supportsCreativity = false,
        supportsPrompt = false
    )
}

enum class AiInpaintModel(
    val endpoint: String,
    val displayName: String,
    val badge: String,
    val description: String,
    val supportsPrompt: Boolean = false
) {
    FLUX_FILL(
        endpoint = "fal-ai/flux-pro/v1/fill",
        displayName = "FLUX.1 Fill",
        badge = "Default · Inpaint",
        description = "Generative inpainting & object removal with optional replacement prompt",
        supportsPrompt = true
    ),
    FLUX_GENERAL_INPAINT(
        endpoint = "fal-ai/flux-general/inpainting",
        displayName = "FLUX General",
        badge = "Inpaint",
        description = "Flexible prompt-driven FLUX inpainting for replacing or filling masked areas",
        supportsPrompt = true
    ),
    FAST_SDXL_INPAINT(
        endpoint = "fal-ai/fast-sdxl/inpainting",
        displayName = "Fast SDXL",
        badge = "Inpaint · Fast",
        description = "Lightweight, high-speed SDXL inpainting guided by prompt",
        supportsPrompt = true
    ),
    QWEN_IMAGE_EDIT_INPAINT(
        endpoint = "fal-ai/qwen-image-edit/inpaint",
        displayName = "Qwen Edit",
        badge = "Inpaint · Instruction",
        description = "Precise instruction-following mask editing powered by Qwen Image Edit",
        supportsPrompt = true
    ),
    FLUX_ERASE(
        endpoint = "fal-ai/flux-pro/v1/erase",
        displayName = "FLUX.1 Pro Erase",
        badge = "Erase",
        description = "High-precision FLUX object eraser cleanly without a prompt",
        supportsPrompt = false
    ),
    OBJECT_REMOVAL_MASK(
        endpoint = "fal-ai/object-removal/mask",
        displayName = "Object Removal",
        badge = "Natural",
        description = "Removes masked objects along with shadows and reflections naturally",
        supportsPrompt = false
    ),
    FINEGRAIN_ERASER(
        endpoint = "fal-ai/finegrain-eraser/mask",
        displayName = "Finegrain Eraser",
        badge = "Refined",
        description = "High-precision eraser for objects, lighting artifacts & reflections",
        supportsPrompt = false
    ),
    IDEOGRAM_OBJECT_REMOVAL(
        endpoint = "fal-ai/ideogram/object-removal",
        displayName = "Ideogram",
        badge = "Fast",
        description = "Fast prompt-free object removal with clean structural healing",
        supportsPrompt = false
    ),
    BRIA_ERASER(
        endpoint = "fal-ai/bria/eraser",
        displayName = "Bria Eraser",
        badge = "Commercial",
        description = "Commercially safe eraser tailored for product & ad retouching",
        supportsPrompt = false
    )
}

enum class AiBgReplaceModel(
    val endpoint: String,
    val displayName: String,
    val badge: String,
    val description: String,
    val isEndToEnd: Boolean
) {
    FLUX_CUTOUT(
        endpoint = "fal-ai/flux/schnell",
        displayName = "BiRefNet + FLUX",
        badge = "Default · Cutout",
        description = "Extracts subject cutout cleanly and composites over a fast FLUX background",
        isEndToEnd = false
    ),
    FLUX_DEV(
        endpoint = "fal-ai/flux/dev",
        displayName = "FLUX.1 Dev",
        badge = "Cutout · Studio",
        description = "Cutout + FLUX.1 Dev for richer studio lighting & background realism",
        isEndToEnd = false
    ),
    FLUX_PRO_1_1(
        endpoint = "fal-ai/flux-pro/v1.1",
        displayName = "FLUX.1.1 Pro",
        badge = "Cutout · Pro",
        description = "Cutout + FLUX 1.1 Pro for crisp photorealistic commercial backdrops",
        isEndToEnd = false
    ),
    RECRAFT_V3(
        endpoint = "fal-ai/recraft/v3/text-to-image",
        displayName = "Recraft V3",
        badge = "Cutout · Editorial",
        description = "Cutout + Recraft V3 tailored for design, product & editorial backdrops",
        isEndToEnd = false
    ),
    ICLIGHT_V2(
        endpoint = "fal-ai/iclight-v2",
        displayName = "IC-Light V2",
        badge = "Relighting",
        description = "End-to-end scene swap & relighting matching light direction and shadows on the subject",
        isEndToEnd = true
    ),
    IDEOGRAM_V3_REPLACE_BG(
        endpoint = "fal-ai/ideogram/v3/replace-background",
        displayName = "Ideogram V3",
        badge = "Precision",
        description = "Replaces background cleanly while preserving subject text, logo & fine edge details",
        isEndToEnd = true
    ),
    BRIA_REPLACE_BG(
        endpoint = "bria/replace-background",
        displayName = "Bria Replace",
        badge = "Product · Safe",
        description = "Product & e-commerce scene swap with realistic shadows and perspective",
        isEndToEnd = true
    )
}

enum class AiExpandModel(
    val endpoint: String,
    val displayName: String,
    val badge: String,
    val description: String,
    val usesCanvasMask: Boolean,
    val supportsPrompt: Boolean
) {
    FLUX_FILL(
        endpoint = "fal-ai/flux-pro/v1/fill",
        displayName = "FLUX.1 Fill",
        badge = "Default · Mask",
        description = "Directional canvas mask outpainting powered by FLUX.1 Pro Fill",
        usesCanvasMask = true,
        supportsPrompt = true
    ),
    FLUX_2_PRO_OUTPAINT(
        endpoint = "fal-ai/flux-2-pro/outpaint",
        displayName = "FLUX.2 Pro Outpaint",
        badge = "Outpaint",
        description = "FLUX.2 Pro native border expansion with seamless texture & lighting",
        usesCanvasMask = false,
        supportsPrompt = false
    ),
    IMAGE_APPS_OUTPAINT(
        endpoint = "fal-ai/image-apps-v2/outpaint",
        displayName = "Image Outpaint",
        badge = "Directional",
        description = "Directional edge outpainting and frame zoom-out extension",
        usesCanvasMask = false,
        supportsPrompt = false
    ),
    BRIA_EXPAND(
        endpoint = "fal-ai/bria/expand",
        displayName = "Bria Expand",
        badge = "Commercial",
        description = "Exact canvas-coordinate outpainting safe for commercial workflows",
        usesCanvasMask = false,
        supportsPrompt = true
    ),
    IDEOGRAM_V3_REFRAME(
        endpoint = "fal-ai/ideogram/v3/reframe",
        displayName = "Ideogram V3 Reframe",
        badge = "Reframe",
        description = "Extends & reframes canvas ratio while keeping subject details & text crisp",
        usesCanvasMask = false,
        supportsPrompt = true
    ),
    FLUX_GENERAL_INPAINT(
        endpoint = "fal-ai/flux-general/inpainting",
        displayName = "FLUX General",
        badge = "Mask · Inpaint",
        description = "Flexible prompt-guided canvas mask outpainting via FLUX General",
        usesCanvasMask = true,
        supportsPrompt = true
    ),
    QWEN_IMAGE_EDIT_INPAINT(
        endpoint = "fal-ai/qwen-image-edit/inpaint",
        displayName = "Qwen Edit",
        badge = "Mask · Edit",
        description = "Instruction-following canvas mask extension via Qwen Image Edit",
        usesCanvasMask = true,
        supportsPrompt = true
    )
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
    val bgRemoveModel: AiBgRemoveModel = AiBgRemoveModel.BIREFNET_V2,
    val bgRemoveGuidedPrompt: String = "",
    val refineEdge: Boolean = true,
    val alphaMatting: Boolean = true,

    // 2. Smart Upscale
    val upscaleModel: AiUpscaleModel = AiUpscaleModel.CLARITY,
    val upscaleFactor: Int = 2, // 2 or 4
    val upscaleClarity: Float = 0.35f,
    val upscalePrompt: String = "",

    // 3. Object Removal / Inpainting
    val inpaintModel: AiInpaintModel = AiInpaintModel.FLUX_FILL,
    val inpaintPrompt: String = "",

    // 4. Background Replacement
    val bgReplaceMode: AiBgReplaceMode = AiBgReplaceMode.AI_PROMPT,
    val bgReplaceModel: AiBgReplaceModel = AiBgReplaceModel.FLUX_CUTOUT,
    val bgReplacePrompt: String = "Modern minimalist sunlit studio interior with soft bokeh",
    val bgReplaceColorArgb: Int = AndroidColor.WHITE,

    // 5. Generative Expand / Uncrop
    val expandModel: AiExpandModel = AiExpandModel.FLUX_FILL,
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
            AiGraphicsTool.UPSCALE -> when {
                params.upscaleModel == AiUpscaleModel.TOPAZ_TRANSPARENT -> 9.0
                params.upscaleModel.supportsScaleSelector && params.upscaleFactor >= 4 -> 9.0
                else -> 5.0
            }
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

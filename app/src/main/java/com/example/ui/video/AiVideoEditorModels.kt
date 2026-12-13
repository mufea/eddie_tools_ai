package com.example.ui.video

enum class AiVideoEditMode(
    val id: String,
    val title: String,
    val shortLabel: String,
    val description: String,
    val baseCredits: Double,
    val requiresPrompt: Boolean = true,
    val supportsReferenceImage: Boolean = false,
    val requiresReferenceImage: Boolean = false,
    val supportsStabilityAssist: Boolean = true
) {
    PROMPT_EDIT(
        id = "prompt_edit",
        title = "Prompt Video Edit",
        shortLabel = "Prompt Edit",
        description = "Transform scenes, weather, lighting, outfits, or add/remove elements with natural language.",
        baseCredits = 14.0,
        requiresPrompt = true,
        supportsReferenceImage = true,
        supportsStabilityAssist = true
    ),
    STYLE_TRANSFER(
        id = "style_transfer",
        title = "Style Transfer & Restyle",
        shortLabel = "Restyle",
        description = "Apply anime, cyberpunk, oil paint, claymation, or film noir aesthetics while preserving motion.",
        baseCredits = 12.0,
        requiresPrompt = true,
        supportsReferenceImage = true,
        supportsStabilityAssist = true
    ),
    OBJECT_SWAP(
        id = "object_swap",
        title = "Object / Character Swap",
        shortLabel = "Object Swap",
        description = "Replace a subject, character, or prop in the video using your reference image.",
        baseCredits = 16.0,
        requiresPrompt = true,
        supportsReferenceImage = true,
        requiresReferenceImage = true,
        supportsStabilityAssist = true
    ),
    UPSCALE_ENHANCE(
        id = "upscale_enhance",
        title = "AI Upscale & Enhance",
        shortLabel = "Upscale 2x/4x",
        description = "Boost resolution up to 4K, sharpen fine textures, reduce compression noise, and restore clarity.",
        baseCredits = 10.0,
        requiresPrompt = false,
        supportsReferenceImage = false,
        supportsStabilityAssist = true
    ),
    BG_REMOVE_REPLACE(
        id = "bg_remove_replace",
        title = "Background Removal / Swap",
        shortLabel = "Background",
        description = "Isolate the main subject with clean temporal matting or swap the background scene.",
        baseCredits = 11.0,
        requiresPrompt = false,
        supportsReferenceImage = true,
        supportsStabilityAssist = false
    ),
    REFRAME_EXPAND(
        id = "reframe_expand",
        title = "AI Reframe & Outpaint",
        shortLabel = "Reframe",
        description = "Convert aspect ratio (16:9 ↔ 9:16 ↔ 1:1) using generative edge extension.",
        baseCredits = 12.0,
        requiresPrompt = false,
        supportsReferenceImage = false,
        supportsStabilityAssist = false
    ),
    EXTEND_CLIP(
        id = "extend_clip",
        title = "AI Extend Clip",
        shortLabel = "Extend",
        description = "Continue your video clip forward smoothly with coherent motion and lighting.",
        baseCredits = 15.0,
        requiresPrompt = true,
        supportsReferenceImage = false,
        supportsStabilityAssist = true
    )
}

enum class StabilityVideoAssistMode(
    val id: String,
    val label: String,
    val description: String,
    val extraCredits: Double
) {
    OFF(
        id = "off",
        label = "Off (Fal Pipeline Only)",
        description = "Send original clip straight to Fal.ai video engine.",
        extraCredits = 0.0
    ),
    STYLE_KEYFRAME(
        id = "style_keyframe",
        label = "Stability Style Keyframe",
        description = "Restyle a keyframe via Stability AI first, then guide video motion with it.",
        extraCredits = 2.0
    ),
    FRAME_UPSCALE_POLISH(
        id = "frame_polish",
        label = "Stability Frame Polish",
        description = "Enhance keyframe detail via Stability AI Ultra/Core as structural guidance.",
        extraCredits = 2.0
    )
}

enum class AiVideoBgReplaceMode(val id: String, val label: String) {
    TRANSPARENT_CLEAN("transparent", "Clean Alpha / Green Screen"),
    SOLID_COLOR("solid", "Studio Solid Color"),
    AI_PROMPT_SCENE("prompt", "AI Scene Prompt Swap")
}

data class FalVideoEditModelSpec(
    val id: String,
    val displayName: String,
    val providerLabel: String,
    val mode: AiVideoEditMode,
    val description: String,
    val isPro: Boolean = false,
    val extraCredits: Double = 0.0,
    val supportsStrength: Boolean = true,
    val supportsAspectRatio: Boolean = false,
    val supportsResolution: Boolean = true,
    val supportsAudioToggle: Boolean = true,
    val supportsReferenceImage: Boolean = false
)

object AiVideoEditorCatalog {

    val stylePresets: List<String> = listOf(
        "Cinematic Kodak 35mm",
        "Anime Studio Ghibli",
        "Cyberpunk Neon Rain",
        "3D Claymation Stop-Motion",
        "Oil Painting Impasto",
        "Black & White Film Noir",
        "Unreal Engine 5 Sci-Fi",
        "Retro VHS 1990s"
    )

    val aspectRatios: List<String> = listOf("auto", "16:9", "9:16", "1:1", "4:3", "21:9")
    val resolutions: List<String> = listOf("480p", "720p", "1080p", "4K")
    val bgColorPresets: List<Pair<String, String>> = listOf(
        "Chroma Green" to "#00FF00",
        "Studio Black" to "#0B0D12",
        "Pure White" to "#FFFFFF",
        "Cobalt Blue" to "#1565C0",
        "Warm Sunset" to "#FF6D00"
    )

    val stabilityModels: List<Pair<String, String>> = listOf(
        "sd3.5-large" to "Stability SD 3.5 Large",
        "ultra" to "Stability Ultra",
        "core" to "Stability Core"
    )

    val models: List<FalVideoEditModelSpec> = listOf(
        // PROMPT EDIT
        FalVideoEditModelSpec(
            id = "fal-ai/kling-video/o3/standard/video-to-video/edit",
            displayName = "Kling O3 Video Edit",
            providerLabel = "Fal · Kling",
            mode = AiVideoEditMode.PROMPT_EDIT,
            description = "High-precision natural language edits (weather, lighting, object/scene tweaks) preserving identity.",
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true
        ),
        FalVideoEditModelSpec(
            id = "kling/v4/video-to-video/edit",
            displayName = "Kling 4.0 Video Edit",
            providerLabel = "Fal · Kling 4.0",
            mode = AiVideoEditMode.PROMPT_EDIT,
            description = "Latest Kling 4.0 natural-language editing with 10-bit motion & stereo audio preservation.",
            isPro = true,
            extraCredits = 5.0,
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true
        ),
        FalVideoEditModelSpec(
            id = "fal-ai/kling-video/o3/pro/video-to-video/edit",
            displayName = "Kling O3 Pro Edit",
            providerLabel = "Fal · Kling PRO",
            mode = AiVideoEditMode.PROMPT_EDIT,
            description = "Flagship multi-element Kling O3 Pro video editing with temporal fidelity.",
            isPro = true,
            extraCredits = 6.0,
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true
        ),
        FalVideoEditModelSpec(
            id = "fal-ai/kling-video/o1/video-to-video/edit",
            displayName = "Kling O1 V2V Edit",
            providerLabel = "Fal · Kling",
            mode = AiVideoEditMode.PROMPT_EDIT,
            description = "Fast instruction-guided video-to-video editing with optional image conditioning.",
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true
        ),
        FalVideoEditModelSpec(
            id = "blackforestlabs/flux-3/edit-video",
            displayName = "FLUX.3 Edit Video",
            providerLabel = "Fal · FLUX.3",
            mode = AiVideoEditMode.PROMPT_EDIT,
            description = "Targeted natural-language video editing by Black Forest Labs preserving motion & timing.",
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true
        ),
        FalVideoEditModelSpec(
            id = "luma/agent/ray/v3.2/video-to-video",
            displayName = "Luma Ray 3.2 Modify Video",
            providerLabel = "Fal · Luma",
            mode = AiVideoEditMode.PROMPT_EDIT,
            description = "Cinematic Luma Ray 3.2 video-to-video transformation preserving camera & subject motion.",
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = true
        ),
        FalVideoEditModelSpec(
            id = "wan/v2.6/reference-to-video",
            displayName = "Wan 2.6 Reference-to-Video",
            providerLabel = "Fal · Alibaba Wan",
            mode = AiVideoEditMode.PROMPT_EDIT,
            description = "Expressive scene & atmosphere transformations with multi-shot motion smoothness.",
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = false
        ),
        FalVideoEditModelSpec(
            id = "bytedance/seedance-2.5/reference-to-video",
            displayName = "Seedance 2.5 Reference V2V",
            providerLabel = "Fal · ByteDance",
            mode = AiVideoEditMode.PROMPT_EDIT,
            description = "Cinematic camera-aware multi-reference video editing with native audio sync.",
            isPro = true,
            extraCredits = 4.0,
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true
        ),

        // STYLE TRANSFER
        FalVideoEditModelSpec(
            id = "decart/lucy-restyle",
            displayName = "Lucy Restyle (Decart)",
            providerLabel = "Fal · Decart",
            mode = AiVideoEditMode.STYLE_TRANSFER,
            description = "Ultra-coherent motion-preserving artistic video restyling.",
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true
        ),
        FalVideoEditModelSpec(
            id = "fal-ai/ltx-2.3-quality/reference-video-to-video",
            displayName = "LTX-2.3 Quality Restyle",
            providerLabel = "Fal · Lightricks",
            mode = AiVideoEditMode.STYLE_TRANSFER,
            description = "High-detail stylized VFX and cinematic restyling with synchronized audio.",
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true
        ),
        FalVideoEditModelSpec(
            id = "wan/v2.6/reference-to-video",
            displayName = "Wan 2.6 Style R2V",
            providerLabel = "Fal · Alibaba Wan",
            mode = AiVideoEditMode.STYLE_TRANSFER,
            description = "Painterly, anime, and stylized restyle transformations across full clips.",
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = false
        ),

        // OBJECT / CHARACTER SWAP
        FalVideoEditModelSpec(
            id = "fal-ai/kling-video/o3/standard/video-to-video/reference",
            displayName = "Kling O3 Reference Swap",
            providerLabel = "Fal · Kling",
            mode = AiVideoEditMode.OBJECT_SWAP,
            description = "Swap characters, outfits, or props cleanly using a reference photo.",
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true
        ),
        FalVideoEditModelSpec(
            id = "kling/v4/reference-to-video",
            displayName = "Kling 4.0 Omni Reference",
            providerLabel = "Fal · Kling 4.0",
            mode = AiVideoEditMode.OBJECT_SWAP,
            description = "Omni Reference character & object swap with identity lock up to 4K.",
            isPro = true,
            extraCredits = 5.0,
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true
        ),
        FalVideoEditModelSpec(
            id = "fal-ai/kling-video/o3/pro/video-to-video/reference",
            displayName = "Kling O3 Pro Reference",
            providerLabel = "Fal · Kling PRO",
            mode = AiVideoEditMode.OBJECT_SWAP,
            description = "Pro-tier reference-guided video subject & style consistency.",
            isPro = true,
            extraCredits = 6.0,
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true
        ),
        FalVideoEditModelSpec(
            id = "fal-ai/kling-video/o1/video-to-video/reference",
            displayName = "Kling O1 Reference Swap",
            providerLabel = "Fal · Kling",
            mode = AiVideoEditMode.OBJECT_SWAP,
            description = "Inject a reference character or object while keeping original video motion.",
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true
        ),
        FalVideoEditModelSpec(
            id = "minimax/h3-max/recast",
            displayName = "MiniMax H3 Max Recast",
            providerLabel = "Fal · MiniMax",
            mode = AiVideoEditMode.OBJECT_SWAP,
            description = "Recast people in your video using reference portraits while preserving camera & audio.",
            supportsStrength = false,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true
        ),
        FalVideoEditModelSpec(
            id = "blackforestlabs/flux-3/edit-video",
            displayName = "FLUX.3 Subject Swap",
            providerLabel = "Fal · FLUX.3",
            mode = AiVideoEditMode.OBJECT_SWAP,
            description = "Reference-conditioned subject replacement powered by FLUX.3.",
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true
        ),

        // UPSCALE & ENHANCE
        FalVideoEditModelSpec(
            id = "fal-ai/topaz/upscale/video",
            displayName = "Topaz Video AI Upscale",
            providerLabel = "Fal · Topaz",
            mode = AiVideoEditMode.UPSCALE_ENHANCE,
            description = "Industry-grade 2x/4x super-resolution, deblur, and temporal detail reconstruction.",
            supportsStrength = false,
            supportsResolution = true,
            supportsAudioToggle = true
        ),
        FalVideoEditModelSpec(
            id = "fal-ai/seedvr/upscale/video",
            displayName = "SeedVR2 Video Super-Res",
            providerLabel = "Fal · SeedVR",
            mode = AiVideoEditMode.UPSCALE_ENHANCE,
            description = "Diffusion video restoration & upscaling for noisy or low-res clips.",
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = true
        ),

        // BACKGROUND REMOVAL / REPLACE
        FalVideoEditModelSpec(
            id = "bria/video/background-removal",
            displayName = "Bria Video BG Removal",
            providerLabel = "Fal · Bria",
            mode = AiVideoEditMode.BG_REMOVE_REPLACE,
            description = "Clean foreground matting for alpha / green screen or studio solid backdrop.",
            supportsStrength = false,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true
        ),
        FalVideoEditModelSpec(
            id = "fal-ai/birefnet/v2/video",
            displayName = "BiRefNet v2 Video Matting",
            providerLabel = "Fal · BiRefNet",
            mode = AiVideoEditMode.BG_REMOVE_REPLACE,
            description = "Crisp hair/edge video segmentation for clean background removal.",
            supportsStrength = false,
            supportsResolution = true,
            supportsAudioToggle = true
        ),
        FalVideoEditModelSpec(
            id = "blackforestlabs/flux-3/edit-video",
            displayName = "FLUX.3 AI Scene Backdrop",
            providerLabel = "Fal · FLUX.3",
            mode = AiVideoEditMode.BG_REMOVE_REPLACE,
            description = "Replace background with an AI-generated scene from your prompt.",
            supportsStrength = true,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true
        ),

        // REFRAME / OUTPAINT
        FalVideoEditModelSpec(
            id = "luma/agent/ray/v3.2/reframe",
            displayName = "Luma Ray 3.2 Reframe",
            providerLabel = "Fal · Luma",
            mode = AiVideoEditMode.REFRAME_EXPAND,
            description = "Seamlessly outpaint canvas edges to 9:16, 16:9, 1:1, or 21:9.",
            supportsStrength = false,
            supportsAspectRatio = true,
            supportsResolution = true,
            supportsAudioToggle = true
        ),
        FalVideoEditModelSpec(
            id = "fal-ai/kling-video/o3/standard/video-to-video/edit",
            displayName = "Kling O3 Aspect Reframe",
            providerLabel = "Fal · Kling",
            mode = AiVideoEditMode.REFRAME_EXPAND,
            description = "Reframe and outpaint scene borders with prompt guidance.",
            supportsStrength = true,
            supportsAspectRatio = true,
            supportsResolution = true,
            supportsAudioToggle = true
        ),

        // EXTEND CLIP
        FalVideoEditModelSpec(
            id = "fal-ai/ltx-2.3/extend-video",
            displayName = "LTX-2.3 Extend Video",
            providerLabel = "Fal · Lightricks",
            mode = AiVideoEditMode.EXTEND_CLIP,
            description = "Continue your clip forward seamlessly with consistent motion & native audio.",
            supportsStrength = false,
            supportsAspectRatio = true,
            supportsResolution = true,
            supportsAudioToggle = true
        ),
        FalVideoEditModelSpec(
            id = "blackforestlabs/flux-3/extend-video",
            displayName = "FLUX.3 Extend Video",
            providerLabel = "Fal · FLUX.3",
            mode = AiVideoEditMode.EXTEND_CLIP,
            description = "High-coherence continuation from the final frame with native audio.",
            isPro = true,
            extraCredits = 4.0,
            supportsStrength = false,
            supportsAspectRatio = true,
            supportsResolution = true,
            supportsAudioToggle = true
        ),
        FalVideoEditModelSpec(
            id = "minimax/h3-max/extend-video",
            displayName = "MiniMax H3 Max Extend",
            providerLabel = "Fal · MiniMax",
            mode = AiVideoEditMode.EXTEND_CLIP,
            description = "Text-guided continuation with configurable duration up to 1080p.",
            isPro = true,
            extraCredits = 5.0,
            supportsStrength = false,
            supportsAspectRatio = true,
            supportsResolution = true,
            supportsAudioToggle = true
        )
    )

    fun modelsForMode(mode: AiVideoEditMode): List<FalVideoEditModelSpec> =
        models.filter { it.mode == mode }

    fun defaultModelForMode(mode: AiVideoEditMode): FalVideoEditModelSpec =
        modelsForMode(mode).first()

    fun findModel(mode: AiVideoEditMode, modelId: String): FalVideoEditModelSpec =
        modelsForMode(mode).firstOrNull { it.id == modelId } ?: defaultModelForMode(mode)

    fun quickPromptsForMode(mode: AiVideoEditMode): List<String> = when (mode) {
        AiVideoEditMode.PROMPT_EDIT -> listOf(
            "Make it snow heavily with glowing streetlamps at dusk",
            "Turn bright daylight into golden hour sunset",
            "Change the background to a sunny tropical beach",
            "Remove the person walking in the background"
        )
        AiVideoEditMode.STYLE_TRANSFER -> listOf(
            "Transform into vibrant hand-drawn Anime Studio style",
            "Restyle as moody Cyberpunk neon rain reflections",
            "Convert into textured oil painting with rich brush strokes",
            "Give it classic 35mm Kodachrome cinema film grain"
        )
        AiVideoEditMode.OBJECT_SWAP -> listOf(
            "Replace the main subject with the person/object in reference image",
            "Swap the jacket into a sleek futuristic metallic coat",
            "Replace the vehicle in the shot with the reference car"
        )
        AiVideoEditMode.UPSCALE_ENHANCE -> listOf(
            "Crisp 4K detail restoration, natural skin texture, zero compression artifacts",
            "Sharpen edges, denoise low-light grain, balanced filmic contrast"
        )
        AiVideoEditMode.BG_REMOVE_REPLACE -> listOf(
            "Modern minimalist architecture studio with soft daylight",
            "Futuristic glowing holographic stage backdrop",
            "Lush misty pine forest in soft morning fog"
        )
        AiVideoEditMode.REFRAME_EXPAND -> listOf(
            "Seamlessly extend sky, architecture, and floor naturally to fit the frame",
            "Continue the surrounding room lighting cleanly across borders"
        )
        AiVideoEditMode.EXTEND_CLIP -> listOf(
            "Continue the camera orbit smoothly forward as action finishes",
            "Maintain steady lighting and natural subject movement"
        )
    }
}

data class AiVideoEditorParametersState(
    val selectedMode: AiVideoEditMode = AiVideoEditMode.PROMPT_EDIT,
    val selectedModelId: String = AiVideoEditorCatalog.defaultModelForMode(AiVideoEditMode.PROMPT_EDIT).id,
    val prompt: String = "",
    val negativePrompt: String = "blurry, flicker, temporal jitter, distorted faces, watermark",
    val stylePreset: String = AiVideoEditorCatalog.stylePresets.first(),
    val strength: Float = 0.65f,
    val aspectRatio: String = "auto",
    val resolution: String = "720p",
    val upscaleFactor: Int = 2,
    val bgReplaceMode: AiVideoBgReplaceMode = AiVideoBgReplaceMode.AI_PROMPT_SCENE,
    val bgColorHex: String = "#00FF00",
    val keepOriginalAudio: Boolean = true,
    val extendSeconds: Int = 5,
    val seed: String = "",
    val stabilityAssistMode: StabilityVideoAssistMode = StabilityVideoAssistMode.OFF,
    val stabilityModel: String = "sd3.5-large",
    val stabilityStrength: Float = 0.55f
)

object AiVideoEditorPricing {
    fun estimateCredits(params: AiVideoEditorParametersState): Double {
        val modelSpec = AiVideoEditorCatalog.findModel(params.selectedMode, params.selectedModelId)
        var cost = params.selectedMode.baseCredits + modelSpec.extraCredits
        if (params.selectedMode == AiVideoEditMode.UPSCALE_ENHANCE && params.upscaleFactor >= 4) {
            cost += 4.0
        }
        if (params.resolution.equals("1080p", ignoreCase = true)) {
            cost += 3.0
        } else if (params.resolution.equals("4K", ignoreCase = true)) {
            cost += 8.0
        }
        if (params.selectedMode == AiVideoEditMode.EXTEND_CLIP && params.extendSeconds >= 10) {
            cost += 5.0
        }
        if (params.selectedMode.supportsStabilityAssist) {
            cost += params.stabilityAssistMode.extraCredits
        }
        return cost
    }
}

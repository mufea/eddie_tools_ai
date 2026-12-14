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
    val supportsReferenceImage: Boolean = false,
    val supportsMultiReferenceImages: Boolean = false,
    val maxReferenceImages: Int = 1,
    val maxExtendSeconds: Int = 10,
    val maxResolutionCap: String? = null,
    val supportedResolutionsOverride: List<String>? = null,
    val supportedAspectRatiosOverride: List<String>? = null,
    val badgeLabel: String? = null
)

object AiVideoEditorCatalog {

    val topazGenerativeVariants: List<String> = listOf(
        "Starlight Precise 2.6",
        "Starlight Mini",
        "Starlight HQ",
        "Starlight Sharp",
        "Starlight Fast 2"
    )

    val byteDanceUpscalePresets: List<String> = listOf(
        "general",
        "aigc",
        "old_film",
        "ugc",
        "short_series"
    )

    val byteDanceUpscaleTiers: List<String> = listOf(
        "fast",
        "standard",
        "pro"
    )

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
            id = "alibaba/happy-wan/edit-video",
            displayName = "HappyWan Video Edit",
            providerLabel = "Fal · Alibaba HappyWan",
            mode = AiVideoEditMode.PROMPT_EDIT,
            description = "Alibaba's Wan successor supporting up to 70 multi-references, long clips (~45s), and synchronized native audio.",
            supportsStrength = false,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true,
            supportsMultiReferenceImages = true,
            maxReferenceImages = 70,
            maxResolutionCap = "1080p",
            badgeLabel = "MULTI-REF · 45s"
        ),
        FalVideoEditModelSpec(
            id = "xai/grok-imagine-video/edit-video",
            displayName = "Grok Imagine Video Edit",
            providerLabel = "Fal · xAI Grok",
            mode = AiVideoEditMode.PROMPT_EDIT,
            description = "Smart natural-language video editing by xAI for intelligent scene edits, color grading, and object tweaks.",
            supportsStrength = false,
            supportsResolution = true,
            supportsAudioToggle = false,
            supportsReferenceImage = false,
            maxResolutionCap = "720p",
            badgeLabel = "SMART NL"
        ),
        FalVideoEditModelSpec(
            id = "decart/lucy-2-5/realtime",
            displayName = "Lucy 2.5 Realtime",
            providerLabel = "Fal · Decart",
            mode = AiVideoEditMode.PROMPT_EDIT,
            description = "Fast interactive real-time video editing for object swap, restyle, background swap, and physics VFX.",
            supportsStrength = false,
            supportsResolution = true,
            supportsAudioToggle = false,
            supportsReferenceImage = true,
            maxResolutionCap = "720p",
            badgeLabel = "FAST / INTERACTIVE"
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
            id = "fal-ai/kling-video/o3/4k/video-to-video/edit",
            displayName = "Kling O3 4K Video Edit",
            providerLabel = "Fal · Kling 4K",
            mode = AiVideoEditMode.PROMPT_EDIT,
            description = "Native 4K cinema-grade video editing with multi-element & image reference binding.",
            isPro = true,
            extraCredits = 10.0,
            supportsStrength = false,
            supportsResolution = false,
            supportsAudioToggle = true,
            supportsReferenceImage = true,
            supportsMultiReferenceImages = true,
            maxReferenceImages = 4,
            badgeLabel = "NATIVE 4K"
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
            id = "fal-ai/recast-pro",
            displayName = "Recast Pro (HappyWan)",
            providerLabel = "Fal · Recast Pro",
            mode = AiVideoEditMode.OBJECT_SWAP,
            description = "Pro character recast swapping 1–2 people using up to 10 reference photos (5–45s clips) preserving motion & audio.",
            isPro = true,
            extraCredits = 6.0,
            supportsStrength = false,
            supportsResolution = false,
            supportsAudioToggle = false,
            supportsReferenceImage = true,
            supportsMultiReferenceImages = true,
            maxReferenceImages = 10,
            badgeLabel = "PRO · UP TO 10 REFS"
        ),
        FalVideoEditModelSpec(
            id = "fal-ai/kling-video/o3/4k/video-to-video/edit",
            displayName = "Kling O3 4K V2V Edit",
            providerLabel = "Fal · Kling 4K",
            mode = AiVideoEditMode.OBJECT_SWAP,
            description = "Native 4K object, outfit, and character swap using @Element1/@Image1 references.",
            isPro = true,
            extraCredits = 10.0,
            supportsStrength = false,
            supportsResolution = false,
            supportsAudioToggle = true,
            supportsReferenceImage = true,
            supportsMultiReferenceImages = true,
            maxReferenceImages = 4,
            badgeLabel = "NATIVE 4K"
        ),
        FalVideoEditModelSpec(
            id = "fal-ai/kling-video/o3/4k/video-to-video/reference",
            displayName = "Kling O3 4K Reference Swap",
            providerLabel = "Fal · Kling 4K",
            mode = AiVideoEditMode.OBJECT_SWAP,
            description = "Native 4K multi-element character & style reference transfer without post-upscaling.",
            isPro = true,
            extraCredits = 10.0,
            supportsStrength = false,
            supportsResolution = false,
            supportsAudioToggle = true,
            supportsReferenceImage = true,
            supportsMultiReferenceImages = true,
            maxReferenceImages = 4,
            badgeLabel = "NATIVE 4K · REF"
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
            id = "fal-ai/bytedance-upscaler/upscale/video",
            displayName = "ByteDance Video Upscaler",
            providerLabel = "Fal · ByteDance",
            mode = AiVideoEditMode.UPSCALE_ENHANCE,
            description = "Fast & cost-efficient ByteDance super-res up to 4K with AIGC, UGC, and old film restoration presets.",
            supportsStrength = false,
            supportsResolution = true,
            supportsAudioToggle = false,
            supportedResolutionsOverride = listOf("1080p", "2k", "4k"),
            badgeLabel = "FAST · BUDGET"
        ),
        FalVideoEditModelSpec(
            id = "topaz/upscale/video/generative",
            displayName = "Topaz Starlight Generative",
            providerLabel = "Fal · Topaz Starlight",
            mode = AiVideoEditMode.UPSCALE_ENHANCE,
            description = "Diffusion-based Starlight restoration (Precise 2.6, Mini, HQ) ideal for AI-generated or damaged archive footage.",
            isPro = true,
            extraCredits = 5.0,
            supportsStrength = false,
            supportsResolution = false,
            supportsAudioToggle = false,
            badgeLabel = "GENERATIVE DIFFUSION"
        ),
        FalVideoEditModelSpec(
            id = "kandinsky/video-sr/v2",
            displayName = "Kandinsky Video SR 2.0",
            providerLabel = "Fal · Kandinsky",
            mode = AiVideoEditMode.UPSCALE_ENHANCE,
            description = "2x/4x latent super-resolution reconstructing natural skin, hair, and fabric textures without harsh sharpening.",
            supportsStrength = false,
            supportsResolution = false,
            supportsAudioToggle = false,
            badgeLabel = "TEXTURE & DETAIL"
        ),
        FalVideoEditModelSpec(
            id = "lightricks/ltx-2.5/upscale",
            displayName = "LTX-2.5 Upscale (4K/8K)",
            providerLabel = "Fal · Lightricks",
            mode = AiVideoEditMode.UPSCALE_ENHANCE,
            description = "Ultra-high-res LTX-2.5 scaling up to 4K and 8K while preserving source aspect ratio and stereo audio.",
            isPro = true,
            extraCredits = 4.0,
            supportsStrength = false,
            supportsResolution = true,
            supportsAudioToggle = false,
            supportedResolutionsOverride = listOf("1080p", "4K", "8K"),
            badgeLabel = "4K / 8K · AUDIO"
        ),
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
            id = "lightricks/ltx-2.5/alpha-gen",
            displayName = "LTX-2.5 Alpha Gen (ProRes)",
            providerLabel = "Fal · Lightricks",
            mode = AiVideoEditMode.BG_REMOVE_REPLACE,
            description = "Production-grade foreground matting exporting both grayscale Alpha Matte (.mp4) and ProRes 4444 Cutout with straight alpha (.mov).",
            isPro = true,
            extraCredits = 4.0,
            supportsStrength = false,
            supportsResolution = false,
            supportsAudioToggle = false,
            supportsReferenceImage = false,
            badgeLabel = "PRORES 4444 + ALPHA"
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
            id = "minimax/h3-max/reframe-video",
            displayName = "MiniMax H3 Max Reframe",
            providerLabel = "Fal · MiniMax",
            mode = AiVideoEditMode.REFRAME_EXPAND,
            description = "Dedicated MiniMax outpaint & reframe preserving exact timing and audio (0.25s–300s clips, auto-captioning).",
            supportsStrength = false,
            supportsAspectRatio = true,
            supportsResolution = true,
            supportsAudioToggle = false,
            supportedResolutionsOverride = listOf("480p", "768p", "1080p"),
            supportedAspectRatiosOverride = listOf("9:16", "16:9", "1:1", "4:3", "3:4", "21:9", "9:21"),
            badgeLabel = "AUDIO + TIMING"
        ),
        FalVideoEditModelSpec(
            id = "lightricks/ltx-2.5/reframe",
            displayName = "LTX-2.5 Reframe",
            providerLabel = "Fal · Lightricks",
            mode = AiVideoEditMode.REFRAME_EXPAND,
            description = "Generative LTX-2.5 canvas expansion supporting social & cinema aspect ratios (1:1, 4:5, 5:4, 9:16, 16:9).",
            supportsStrength = false,
            supportsAspectRatio = true,
            supportsResolution = true,
            supportsAudioToggle = false,
            supportedResolutionsOverride = listOf("720p", "1080p"),
            supportedAspectRatiosOverride = listOf("9:16", "16:9", "1:1", "4:5", "5:4"),
            badgeLabel = "4:5 / 5:4 · SOCIAL"
        ),
        FalVideoEditModelSpec(
            id = "fal-ai/luma-dream-machine/ray-2-flash/reframe",
            displayName = "Luma Ray 2 Flash Reframe",
            providerLabel = "Fal · Luma Flash",
            mode = AiVideoEditMode.REFRAME_EXPAND,
            description = "Fast, lower-cost Luma Ray 2 Flash generative reframe & border extension.",
            supportsStrength = false,
            supportsAspectRatio = true,
            supportsResolution = false,
            supportsAudioToggle = false,
            supportedAspectRatiosOverride = listOf("9:16", "16:9", "1:1", "4:3", "3:4", "21:9", "9:21"),
            badgeLabel = "FAST · BUDGET"
        ),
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
            id = "alibaba/happy-wan/extend-video",
            displayName = "HappyWan Extend Video",
            providerLabel = "Fal · Alibaba HappyWan",
            mode = AiVideoEditMode.EXTEND_CLIP,
            description = "Alibaba's flagship clip continuation up to 45s with multi-reference continuity (up to 70 refs) & native audio.",
            isPro = true,
            extraCredits = 5.0,
            supportsStrength = false,
            supportsAspectRatio = false,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true,
            supportsMultiReferenceImages = true,
            maxReferenceImages = 70,
            maxExtendSeconds = 45,
            maxResolutionCap = "1080p",
            badgeLabel = "RECOMMENDED · 45s"
        ),
        FalVideoEditModelSpec(
            id = "alibaba/happy-wan/prime/extend-video",
            displayName = "HappyWan Prime Extend",
            providerLabel = "Fal · Alibaba HappyWan",
            mode = AiVideoEditMode.EXTEND_CLIP,
            description = "Fast HappyWan-Prime clip continuation up to 45s with multi-reference continuity & native audio.",
            supportsStrength = false,
            supportsAspectRatio = false,
            supportsResolution = true,
            supportsAudioToggle = true,
            supportsReferenceImage = true,
            supportsMultiReferenceImages = true,
            maxReferenceImages = 70,
            maxExtendSeconds = 45,
            maxResolutionCap = "1080p",
            badgeLabel = "FAST · 45s"
        ),
        FalVideoEditModelSpec(
            id = "fal-ai/ltx-2.3-quality/extend-video",
            displayName = "LTX-2.3 Quality Extend",
            providerLabel = "Fal · Lightricks Quality",
            mode = AiVideoEditMode.EXTEND_CLIP,
            description = "Higher-fidelity LTX-2.3 Quality forward clip continuation matching input FPS with native audio generation.",
            isPro = true,
            extraCredits = 4.0,
            supportsStrength = false,
            supportsAspectRatio = false,
            supportsResolution = true,
            supportsAudioToggle = true,
            maxExtendSeconds = 10,
            supportedResolutionsOverride = listOf("720p", "1080p"),
            badgeLabel = "QUALITY · AUDIO"
        ),
        FalVideoEditModelSpec(
            id = "fal-ai/ltx-2.3/extend-video",
            displayName = "LTX-2.3 Fast Extend",
            providerLabel = "Fal · Lightricks",
            mode = AiVideoEditMode.EXTEND_CLIP,
            description = "Fast LTX-2.3 forward continuation matching source frame rate & synchronized native audio.",
            supportsStrength = false,
            supportsAspectRatio = false,
            supportsResolution = true,
            supportsAudioToggle = true,
            maxExtendSeconds = 10,
            supportedResolutionsOverride = listOf("720p", "1080p"),
            badgeLabel = "FAST"
        ),
        FalVideoEditModelSpec(
            id = "blackforestlabs/flux-3/extend-video",
            displayName = "FLUX.3 Extend Video",
            providerLabel = "Fal · FLUX.3",
            mode = AiVideoEditMode.EXTEND_CLIP,
            description = "High-coherence continuation from the final frame (5–20s) with synchronized native audio.",
            isPro = true,
            extraCredits = 4.0,
            supportsStrength = false,
            supportsAspectRatio = true,
            supportsResolution = true,
            supportsAudioToggle = true,
            maxExtendSeconds = 20,
            supportedResolutionsOverride = listOf("720p", "1080p"),
            badgeLabel = "UP TO 20s · AUDIO"
        ),
        FalVideoEditModelSpec(
            id = "blackforestlabs/flux-3/extend-video-draft",
            displayName = "FLUX.3 Extend Video Draft",
            providerLabel = "Fal · FLUX.3 Draft",
            mode = AiVideoEditMode.EXTEND_CLIP,
            description = "Fast, lower-cost FLUX.3 draft preview extension (5–15s) to iterate motion & timing quickly.",
            supportsStrength = false,
            supportsAspectRatio = true,
            supportsResolution = true,
            supportsAudioToggle = true,
            maxExtendSeconds = 15,
            supportedResolutionsOverride = listOf("720p", "1080p"),
            badgeLabel = "DRAFT · BUDGET"
        ),
        FalVideoEditModelSpec(
            id = "minimax/h3-max/extend-video",
            displayName = "MiniMax H3 Max Extend",
            providerLabel = "Fal · MiniMax",
            mode = AiVideoEditMode.EXTEND_CLIP,
            description = "Text-guided continuation (1–15s, up to 2K) with prompt optimizer & optional full merged clip output.",
            isPro = true,
            extraCredits = 5.0,
            supportsStrength = false,
            supportsAspectRatio = false,
            supportsResolution = true,
            supportsAudioToggle = false,
            maxExtendSeconds = 15,
            supportedResolutionsOverride = listOf("480P", "768P", "1080P", "2K"),
            badgeLabel = "15s · 2K · MERGE"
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
    val miniMaxExtendReturnFull: Boolean = true,
    val seed: String = "",
    val additionalReferenceImageUrls: List<String> = emptyList(),
    val topazGenerativeModel: String = AiVideoEditorCatalog.topazGenerativeVariants.first(),
    val byteDancePreset: String = AiVideoEditorCatalog.byteDanceUpscalePresets.first(),
    val byteDanceTier: String = "standard",
    val stabilityAssistMode: StabilityVideoAssistMode = StabilityVideoAssistMode.OFF,
    val stabilityModel: String = "sd3.5-large",
    val stabilityStrength: Float = 0.55f
)

object AiVideoEditorPricing {
    fun estimateCredits(params: AiVideoEditorParametersState): Double {
        val modelSpec = AiVideoEditorCatalog.findModel(params.selectedMode, params.selectedModelId)
        var cost = params.selectedMode.baseCredits + modelSpec.extraCredits
        val usesExplicitRes = modelSpec.supportedResolutionsOverride != null
        if (params.selectedMode == AiVideoEditMode.UPSCALE_ENHANCE && !usesExplicitRes && params.upscaleFactor >= 4) {
            cost += 4.0
        }
        when {
            params.resolution.equals("8K", ignoreCase = true) -> cost += 14.0
            params.resolution.equals("4K", ignoreCase = true) -> cost += 8.0
            params.resolution.equals("2k", ignoreCase = true) -> cost += 5.0
            params.resolution.equals("1080p", ignoreCase = true) -> cost += 3.0
        }
        if (params.selectedMode == AiVideoEditMode.UPSCALE_ENHANCE &&
            modelSpec.id == "fal-ai/bytedance-upscaler/upscale/video" &&
            params.byteDanceTier.equals("pro", ignoreCase = true)
        ) {
            cost += 3.0
        }
        if (params.selectedMode == AiVideoEditMode.EXTEND_CLIP) {
            cost += when {
                params.extendSeconds >= 45 -> 22.0
                params.extendSeconds >= 30 -> 15.0
                params.extendSeconds >= 20 -> 11.0
                params.extendSeconds >= 15 -> 8.0
                params.extendSeconds >= 10 -> 5.0
                else -> 0.0
            }
        }
        if (params.selectedMode.supportsStabilityAssist) {
            cost += params.stabilityAssistMode.extraCredits
        }
        return cost
    }
}

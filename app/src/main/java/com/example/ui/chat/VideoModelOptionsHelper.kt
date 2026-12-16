package com.example.ui.chat

internal fun computeVideoAspectRatios(
    selectedVideoProvider: String,
    selectedVideoModel: String,
    selectedVideoMode: String,
    isFalVeo3: Boolean,
    isFalVeo3FastModel: Boolean,
    isGrokImagineVideo: Boolean,
    isLumaRayVideo: Boolean,
    isSora2ImageToVideo: Boolean,
    isSora2ProImageToVideo: Boolean,
    isAlibabaVideo: Boolean,
    isHunyuan15Video: Boolean,
    isKlingV4T2V: Boolean,
    isKlingV4FlashT2V: Boolean,
    isKlingO3Reference: Boolean,
    isKlingO1Reference: Boolean,
    isMinimaxH3: Boolean,
    isMinimaxH3I2V: Boolean
): List<Pair<Pair<String, Boolean>, String>> {
    val modelLower = selectedVideoModel.lowercase().trim()
    return if (isHunyuan15Video) {
        listOf(
            "16:9" to false to "Landscape (16:9)",
            "9:16" to true to "Vertical (9:16)"
        )
    } else if (isMinimaxH3I2V && modelLower == "minimax/h3/image-to-video/lora") {
        listOf(
            "adaptive" to false to "Adaptive (Follows Input / 16:9)",
            "21:9" to true to "Cinematic Ultrawide",
            "16:9" to false to "Landscape",
            "4:3" to false to "Classic TV",
            "1:1" to false to "Square",
            "3:4" to false to "Portrait",
            "9:16" to true to "Shorts/TikTok"
        )
    } else if (isMinimaxH3I2V) {
        emptyList()
    } else if (isMinimaxH3) {
        listOf(
            "16:9" to false to "Landscape",
            "21:9" to true to "Cinematic Ultrawide",
            "4:3" to false to "Classic TV",
            "1:1" to false to "Square",
            "3:4" to false to "Portrait",
            "9:16" to true to "Shorts/TikTok"
        )
    } else if ((selectedVideoProvider == "FalAI" || selectedVideoProvider == "Minimax") &&
        (selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/image-to-video" ||
            selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/image-to-video" ||
            selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/image-to-video" ||
            selectedVideoModel == "fal-ai/minimax/hailuo-2.3/pro/image-to-video" ||
            selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/text-to-video" ||
            selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/text-to-video" ||
            selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/text-to-video" ||
            selectedVideoModel == "fal-ai/minimax/hailuo-2.3/pro/text-to-video")
    ) {
        emptyList()
    } else if (selectedVideoProvider == "Heygen" || modelLower.contains("heygen")) {
        if (modelLower.contains("avatar4")) {
            listOf(
                "16:9" to false to "Landscape",
                "9:16" to false to "Vertical / Shorts",
                "1:1" to false to "Square",
                "4:5" to false to "Portrait 4:5",
                "5:4" to false to "Landscape 5:4",
                "auto" to false to "Auto (Follows Image)"
            )
        } else {
            emptyList()
        }
    } else if (selectedVideoProvider == "LTX" || modelLower.contains("ltx-2.5") || modelLower.contains("ltx-2.3")) {
        if (modelLower.contains("ltx-2.3-22b")) {
            listOf(
                "landscape_16_9" to false to "Landscape 16:9 (1280×720)",
                "portrait_16_9" to false to "Portrait 9:16 (720×1280)",
                "landscape_4_3" to false to "Classic 4:3 (1024×768)",
                "portrait_4_3" to false to "Portrait 3:4 (768×1024)",
                "square_hd" to false to "Square HD (1024×1024)",
                "square" to false to "Square (512×512)"
            )
        } else {
            listOf(
                "16:9" to false to "Landscape (16:9)",
                "9:16" to false to "Vertical / Shorts (9:16)"
            )
        }
    } else if (isAlibabaVideo && modelLower.contains("wan-3.0")) {
        listOf(
            "adaptive" to false to "Adaptive (Auto)",
            "16:9" to false to "Landscape",
            "4:3" to false to "Classic TV",
            "1:1" to false to "Square",
            "3:4" to false to "Portrait",
            "9:16" to false to "Shorts/TikTok"
        )
    } else if (isAlibabaVideo && modelLower.contains("happy-horse/v1.1")) {
        if (modelLower.contains("happy-horse/v1.1/image-to-video")) {
            emptyList()
        } else {
            listOf(
                "16:9" to false to "Landscape",
                "9:16" to false to "Shorts/TikTok",
                "1:1" to false to "Square",
                "4:3" to false to "Classic TV",
                "3:4" to false to "Portrait",
                "21:9" to false to "Ultra-Wide",
                "9:21" to false to "Tall Cinema",
                "5:4" to false to "Landscape 5:4",
                "4:5" to false to "Portrait 4:5"
            )
        }
    } else if (isAlibabaVideo && modelLower.contains("happy-horse")) {
        if (selectedVideoMode == "Image to Video" && !modelLower.contains("reference-to-video")) {
            emptyList()
        } else {
            listOf(
                "16:9" to false to "Landscape",
                "9:16" to false to "Shorts/TikTok",
                "1:1" to false to "Square",
                "4:3" to false to "Classic TV",
                "3:4" to false to "Portrait"
            )
        }
    } else if (isSora2ImageToVideo || isSora2ProImageToVideo) {
        listOf(
            "auto" to false to "Automatic",
            "9:16" to false to "Vertical (9:16)",
            "16:9" to false to "Landscape (16:9)"
        )
    } else if (isLumaRayVideo) {
        listOf(
            "3:4" to false to "Portrait",
            "4:3" to false to "Classic TV",
            "1:1" to false to "Square",
            "9:16" to true to "Shorts/TikTok",
            "16:9" to false to "Landscape",
            "21:9" to true to "Cinematic"
        )
    } else if (isFalVeo3 || isFalVeo3FastModel) {
        listOf(
            "16:9" to false to "Landscape",
            "9:16" to true to "Vertical"
        )
    } else if (isGrokImagineVideo) {
        listOf(
            "16:9" to false to "Landscape",
            "4:3" to false to "Classic TV",
            "3:2" to false to "Photo Horizontal",
            "1:1" to false to "Square",
            "2:3" to true to "Story Vertical",
            "3:4" to false to "Portrait",
            "9:16" to true to "Shorts/TikTok"
        )
    } else if (isKlingV4T2V || isKlingV4FlashT2V) {
        listOf(
            "16:9" to false to "Landscape (16:9)",
            "9:16" to false to "Vertical (9:16)",
            "1:1" to false to "Square (1:1)",
            "4:3" to false to "Classic TV (4:3)",
            "3:4" to false to "Portrait (3:4)",
            "21:9" to false to "Cinematic (21:9)"
        )
    } else if (isKlingO3Reference || isKlingO1Reference) {
        listOf(
            "16:9" to false to "Landscape",
            "9:16" to false to "Portrait / Shorts",
            "1:1" to false to "Square"
        )
    } else if (selectedVideoProvider == "Kling") {
        listOf(
            "16:9" to false to "Landscape",
            "1:1" to false to "Square",
            "9:16" to true to "Shorts/TikTok"
        )
    } else if (selectedVideoProvider == "Bytedance") {
        if (modelLower.contains("seedance-2.5/flash/image-to-video") || modelLower.contains("seedance-2.5/us/image-to-video")) {
            listOf("auto" to false to "Auto (Image-to-Video)")
        } else {
            listOf(
                "auto" to false to "Auto",
                "21:9" to false to "Cinematic",
                "16:9" to false to "Landscape",
                "4:3" to false to "Classic TV",
                "1:1" to false to "Square",
                "3:4" to false to "Portrait",
                "9:16" to true to "Vertical"
            )
        }
    } else if (selectedVideoProvider == "PixVerse") {
        if (selectedVideoModel == "fal-ai/pixverse/v5.5/text-to-video" || selectedVideoModel == "fal-ai/pixverse/v5.6/text-to-video") {
            listOf(
                "16:9" to false to "Landscape",
                "4:3" to false to "Classic TV",
                "1:1" to false to "Square",
                "3:4" to false to "Portrait",
                "9:16" to true to "Shorts/TikTok"
            )
        } else {
            listOf(
                "16:9" to false to "Landscape",
                "4:3" to false to "Classic TV",
                "1:1" to false to "Square",
                "3:4" to false to "Portrait",
                "9:16" to true to "Shorts/TikTok",
                "2:3" to true to "Story Vertical",
                "3:2" to false to "Photo Horizontal",
                "21:9" to true to "Cinematic"
            )
        }
    } else {
        listOf(
            "16:9" to false to "Landscape",
            "1:1" to false to "Square",
            "9:16" to true to "Shorts/TikTok",
            "21:9" to true to "Cinematic"
        )
    }
}

internal fun computeVideoResolutions(
    selectedVideoProvider: String,
    selectedVideoModel: String,
    selectedVideoMode: String,
    isFalVeo3: Boolean,
    isFalVeo3FastModel: Boolean,
    isFalVeo3OnlyFast: Boolean,
    isFalVeo3Only: Boolean,
    isFalVeo3_1Lite: Boolean,
    isOpenAiSora2: Boolean,
    isOpenAiSora2Pro: Boolean,
    isGrokImagineVideo: Boolean,
    isLumaRayVideo: Boolean,
    isSora2ImageToVideo: Boolean,
    isSora2ProImageToVideo: Boolean,
    isAlibabaVideo: Boolean,
    isHunyuan15Video: Boolean,
    isKlingV4: Boolean,
    isKlingV4T2V: Boolean,
    isKlingV4Flash: Boolean,
    klingHdr: Boolean,
    isSeedance25Flash: Boolean,
    isSeedance25Us: Boolean,
    isSeedance20Fast: Boolean,
    isSeedance20Us: Boolean,
    isMinimaxH3: Boolean,
    isMinimaxH3Lora: Boolean
): List<Pair<Pair<String, Boolean>, String>> {
    return if (isHunyuan15Video) {
        listOf(
            "480p" to false to "Standard (480p)",
            "720p" to true to "High (720p)"
        )
    } else if (isMinimaxH3Lora) {
        listOf(
            "480P" to false to "Native · 25 Credit/sec",
            "768P" to false to "Native · 30 Credit/sec",
            "2K" to false to "Upscaled 768P · 50 Credit/sec",
            "4K" to true to "Upscaled 768P · 60 Credit/sec"
        )
    } else if (isMinimaxH3) {
        listOf(
            "480P" to false to "Native · 20 Credit/sec",
            "768P" to false to "Native · 25 Credit/sec",
            "2K" to false to "Upscaled 768P · 40 Credit/sec",
            "4K" to true to "Upscaled 768P · 50 Credit/sec"
        )
    } else if ((selectedVideoProvider == "FalAI" || selectedVideoProvider == "Minimax") && selectedVideoModel == "fal-ai/minimax/hailuo-2.3/pro/text-to-video") {
        listOf("1080p" to false to "1080p Full HD")
    } else if ((selectedVideoProvider == "FalAI" || selectedVideoProvider == "Minimax") && selectedVideoModel == "fal-ai/minimax/hailuo-2.3/pro/image-to-video") {
        listOf("1080p" to false to "1080p Full HD (140 credits)")
    } else if ((selectedVideoProvider == "FalAI" || selectedVideoProvider == "Minimax") && selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/image-to-video") {
        listOf("1080p" to false to "1080p Full HD")
    } else if ((selectedVideoProvider == "FalAI" || selectedVideoProvider == "Minimax") && (selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/image-to-video" || selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/text-to-video")) {
        listOf("768P" to false to "768p High")
    } else if ((selectedVideoProvider == "FalAI" || selectedVideoProvider == "Minimax") && selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/image-to-video") {
        listOf(
            "512P" to false to "512p Standard",
            "768P" to false to "768p High"
        )
    } else if ((selectedVideoProvider == "FalAI" || selectedVideoProvider == "Minimax") && selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/text-to-video") {
        listOf("768P" to false to "768p High")
    } else if ((selectedVideoProvider == "FalAI" || selectedVideoProvider == "Minimax") && selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/text-to-video") {
        listOf("1080p" to false to "1080p Full HD")
    } else if (selectedVideoProvider == "Heygen" || selectedVideoModel.lowercase().trim().contains("heygen")) {
        val mLower = selectedVideoModel.lowercase().trim()
        when {
            mLower.contains("avatar-6/turbo") -> listOf(
                "1080p" to false to "Full HD · 20 Credit/sec (10s: 150 Cr)",
                "2k" to true to "Ultra 2K · 30 Credit/sec (10s: 240 Cr)"
            )
            mLower.contains("avatar-6") -> listOf(
                "1080p" to false to "Full HD · 35 Credit/sec (10s: 275 Cr)",
                "2k" to true to "Ultra 2K · 45 Credit/sec (10s: 380 Cr)"
            )
            mLower.contains("heygen-video") -> listOf(
                "480p" to false to "Standard SD · 10 Credit/sec",
                "768p" to false to "Balanced HD · 15 Credit/sec",
                "1080p" to true to "Full HD · 25 Credit/sec",
                "2k" to true to "Ultra 2K · 25 Credit/sec"
            )
            else -> listOf(
                "360p" to false to "Low SD · 35 Credit/sec",
                "480p" to false to "Standard SD · 35 Credit/sec",
                "540p" to false to "Balanced SD · 35 Credit/sec",
                "720p" to false to "High HD · 35 Credit/sec",
                "1080p" to true to "Full HD Pro · 35 Credit/sec"
            )
        }
    } else if (selectedVideoProvider == "LTX" || selectedVideoModel.lowercase().trim().contains("ltx-2.5") || selectedVideoModel.lowercase().trim().contains("ltx-2.3")) {
        val mLower = selectedVideoModel.lowercase().trim()
        when {
            mLower.contains("ltx-2.3-22b") -> emptyList()
            mLower.contains("ltx-2.5/text-to-video/pro") -> listOf(
                "720p" to false to "High HD · 40 Credit/sec",
                "1080p" to false to "Full HD · 50 Credit/sec"
            )
            mLower.contains("ltx-2.5/text-to-video/fast") -> listOf(
                "720p" to false to "High HD · 30 Credit/sec (Native Audio Included)",
                "1080p" to false to "Full HD · 40 Credit/sec (Native Audio Included)",
                "1440p" to true to "Quad HD · 55 Credit/sec (Native Audio Included)",
                "4k" to true to "Ultra HD 4K · 85 Credit/sec (Native Audio Included)"
            )
            else -> listOf(
                "720p" to false to "High HD · 1 Credit/MP (~24 Credit/sec @25fps)",
                "1080p" to false to "Full HD · 1 Credit/MP (~52 Credit/sec @25fps)",
                "1440p" to true to "Quad HD · 1 Credit/MP (~93 Credit/sec @25fps)",
                "4k" to true to "Ultra HD 4K · 1 Credit/MP (~208 Credit/sec @25fps)"
            )
        }
    } else if (isAlibabaVideo && selectedVideoModel.lowercase().trim().contains("wan-3.0")) {
        listOf(
            "480p" to false to "Standard SD",
            "720p" to false to "High HD",
            "1080p" to true to "Full HD Pro"
        )
    } else if (isAlibabaVideo && selectedVideoModel.lowercase().trim().contains("happy-horse")) {
        listOf(
            "720p" to false to "High HD",
            "1080p" to true to "Full HD Pro"
        )
    } else if (isLumaRayVideo) {
        listOf(
            "540p" to false to "Standard Balanced",
            "720p" to false to "High HD",
            "1080p" to true to "Full HD Pro"
        )
    } else if (isKlingV4Flash) {
        listOf("720p" to false to "High HD · 30 Credit/sec (720p only)")
    } else if (isKlingV4) {
        val rate720 = if (isKlingV4T2V) 45 else 50
        val rate1080 = if (isKlingV4T2V) 65 else 70
        listOf(
            "720p" to false to "High HD · $rate720 Credit/sec (SDR only)",
            "1080p" to false to if (klingHdr) "Full HD · ${rate1080 + 20} Credit/sec (HDR)" else "Full HD · $rate1080 Credit/sec (+20 HDR)",
            "4k" to true to if (klingHdr) "Ultra HD · 170 Credit/sec (HDR)" else "Ultra HD · 145 Credit/sec (+25 HDR)"
        )
    } else if (selectedVideoProvider == "Kling") {
        emptyList()
    } else if (isGrokImagineVideo) {
        val mLower = selectedVideoModel.lowercase().trim()
        val isGrokRefToVideo = mLower.contains("reference-to-video")
        if (isGrokRefToVideo && mLower.contains("v1.5")) {
            listOf(
                "480p" to false to "Standard Balance · 30 Credit/sec (5s: 120 Cr)",
                "720p" to false to "High HD · 45 Credit/sec (5s: 200 Cr)"
            )
        } else if (isGrokRefToVideo) {
            listOf(
                "480p" to false to "Standard Balance · 20 Credit/sec (6s: 85 Cr)",
                "720p" to false to "High HD · 25 Credit/sec"
            )
        } else if (mLower.contains("v1.5")) {
            listOf(
                "480p" to false to "Standard Balance",
                "720p" to false to "High HD",
                "1080p" to true to "Full HD Pro"
            )
        } else {
            listOf(
                "480p" to false to "Standard Balance",
                "720p" to false to "High HD"
            )
        }
    } else if (isSeedance25Us) {
        val rate4k = if (selectedVideoMode == "Image to Video") 470 else 480
        listOf(
            "480p" to false to "Faster Generation · ~65 Credit/sec",
            "720p" to false to "Balance · ~125 Credit/sec",
            "1080p" to true to "High Quality · ~300 Credit/sec",
            "4k" to true to "Highest Quality · ~$rate4k Credit/sec"
        )
    } else if (isSeedance25Flash) {
        listOf(
            "480p" to false to "Fast Generation · ~40 Credit/sec",
            "720p" to false to "Quality · ~85 Credit/sec"
        )
    } else if (isSeedance20Fast) {
        listOf(
            "480p" to false to "Faster Generation · ~30 Credit/sec",
            "720p" to false to "Balance · 70 Credit/sec"
        )
    } else if (isSeedance20Us) {
        listOf(
            "480p" to false to "Faster Generation · 45 Credit/sec",
            "720p" to false to "Balance · ~85 Credit/sec",
            "1080p" to true to "High Quality · 195 Credit/sec",
            "4k" to true to "Highest Quality · 400 Credit/sec"
        )
    } else if (selectedVideoProvider == "Bytedance") {
        listOf(
            "480p" to false to "Fast Generation",
            "720p" to false to "Standard Balance",
            "1080p" to true to "High Quality",
            "4k" to false to "Highest Quality"
        )
    } else if (isOpenAiSora2) {
        if (isSora2ImageToVideo) {
            listOf(
                "auto" to false to "Automatic",
                "720p" to false to "High HD"
            )
        } else {
            listOf("720p" to false to "High HD")
        }
    } else if (isOpenAiSora2Pro) {
        if (isSora2ProImageToVideo) {
            listOf(
                "auto" to false to "Automatic",
                "720p" to false to "High HD",
                "1080p" to false to "Full HD",
                "true_1080p" to true to "True 1080p Cinematic"
            )
        } else {
            listOf("720p" to false to "High HD")
        }
    } else if (isFalVeo3FastModel) {
        if (isFalVeo3OnlyFast) {
            listOf(
                "720p" to false to "High HD",
                "1080p" to true to "Full HD"
            )
        } else {
            listOf(
                "720p" to false to "High HD",
                "1080p" to true to "Full HD",
                "4K" to false to "Ultra HD"
            )
        }
    } else if (isFalVeo3) {
        if (isFalVeo3_1Lite || isFalVeo3Only) {
            listOf(
                "720p" to false to "High HD",
                "1080p" to true to "Full HD"
            )
        } else {
            listOf(
                "720p" to false to "High HD",
                "1080p" to true to "Full HD",
                "4K" to false to "Ultra HD"
            )
        }
    } else if (selectedVideoProvider == "PixVerse" || selectedVideoModel.lowercase().contains("pixverse")) {
        listOf(
            "360p" to false to "Low SD",
            "540p" to false to "Standard SD",
            "720p" to false to "High HD",
            "1080p" to true to "Full HD Pro"
        )
    } else {
        listOf(
            "480p" to false to "Standard SD",
            "720p" to false to "High HD",
            "1080p" to true to "Full HD Pro",
            "4K" to true to "Ultra HD Pro"
        )
    }
}

internal fun computeVideoDurations(
    selectedVideoProvider: String,
    selectedVideoModel: String,
    selectedVideoMode: String,
    isFalVeo3: Boolean,
    isFalVeo3FastModel: Boolean,
    isFalVeo3_1: Boolean,
    isFalVeo3_1Lite: Boolean,
    isFalVeo3Only: Boolean,
    isFalVeo3_1Fast: Boolean,
    isFalVeo3OnlyFast: Boolean,
    selectedAudioOption: String,
    selectedResolution: String,
    isKlingV3Standard: Boolean,
    isKlingV3Pro: Boolean,
    isKlingV3TurboPro: Boolean,
    isKlingV3TurboStandard: Boolean,
    isKlingO3_4k: Boolean,
    isKlingO3_4kReference: Boolean,
    isKlingO3Standard: Boolean,
    isKlingO3StandardT2V: Boolean,
    isKlingO3StandardReference: Boolean,
    isKlingO3Pro: Boolean,
    isKlingO3ProReference: Boolean,
    isKlingO3Reference: Boolean,
    isKlingV3_4k: Boolean,
    isKlingV4: Boolean,
    isKlingV4T2V: Boolean,
    isKlingV4Flash: Boolean,
    isKlingO1: Boolean,
    isKlingO1Reference: Boolean,
    isKlingO1StandardReference: Boolean,
    isKlingAvatarV2: Boolean,
    klingHdr: Boolean,
    isOpenAiSora2Pro: Boolean,
    isSora2ImageToVideo: Boolean,
    isSora2ProImageToVideo: Boolean,
    selectedOpenAiSize: String,
    klingVoiceControl: Boolean,
    isKlingV26Pro: Boolean,
    isKlingV25TurboStandard: Boolean,
    isKlingV25TurboPro: Boolean,
    pixverseMultiClip: Boolean,
    isGrokImagineVideo: Boolean,
    isLumaRayVideo: Boolean,
    lumaUseKeyframes: Boolean,
    lumaHdr: Boolean,
    lumaExrExport: Boolean,
    isHunyuan15Video: Boolean,
    hunyuanFrames: Int,
    isSeedance25Flash: Boolean,
    isSeedance25Us: Boolean,
    isSeedance20Fast: Boolean,
    isSeedance20Us: Boolean,
    seedanceDraft: Boolean,
    isMinimaxH3: Boolean,
    isMinimaxH3Lora: Boolean,
    xaiReferenceImageCount: Int = 0,
    ltxAspectRatio: String = "16:9",
    ltxFps: Int = 25,
    ltxNumFrames: Int = 121
): List<Pair<Pair<String, Boolean>, String>> {
    val mLowerDur = selectedVideoModel.lowercase().trim()
    return if (selectedVideoModel == "fal-ai/minimax/hailuo-2.3/pro/image-to-video" || selectedVideoModel == "fal-ai/minimax/hailuo-2.3/pro/text-to-video" || isKlingAvatarV2 || (selectedVideoProvider == "Heygen" && (mLowerDur.contains("avatar-6") || mLowerDur.contains("avatar4")))) {
        emptyList()
    } else if (selectedVideoProvider == "LTX" || mLowerDur.contains("ltx-2.5") || mLowerDur.contains("ltx-2.3")) {
        when {
            mLowerDur.contains("ltx-2.3-22b") -> {
                val approxSec = kotlin.math.round(ltxNumFrames.toDouble() / ltxFps.coerceAtLeast(1)).toInt().coerceAtLeast(1)
                val cost = computeLtxVideoCreditCost(
                    model = selectedVideoModel,
                    resolution = selectedResolution,
                    aspectRatio = ltxAspectRatio,
                    seconds = approxSec,
                    fps = ltxFps,
                    numFrames = ltxNumFrames
                )
                listOf("~${approxSec}s ($ltxNumFrames frames)" to false to "${cost.formatTokens()} Credit")
            }
            mLowerDur.contains("ltx-2.5/text-to-video/pro") -> {
                listOf(6, 8, 10).map { sec ->
                    val cost = computeLtxVideoCreditCost(
                        model = selectedVideoModel,
                        resolution = selectedResolution,
                        aspectRatio = ltxAspectRatio,
                        seconds = sec,
                        fps = ltxFps,
                        numFrames = ltxNumFrames
                    )
                    "${sec}s" to false to "${cost.formatTokens()} Credit"
                }
            }
            mLowerDur.contains("ltx-2.5/text-to-video/fast") -> {
                val resLower = selectedResolution.lowercase().trim()
                val maxDur = if (resLower == "1440p" || resLower == "4k" || resLower == "2160p") 10 else 20
                (6..maxDur).map { sec ->
                    val cost = computeLtxVideoCreditCost(
                        model = selectedVideoModel,
                        resolution = selectedResolution,
                        aspectRatio = ltxAspectRatio,
                        seconds = sec,
                        fps = ltxFps,
                        numFrames = ltxNumFrames
                    )
                    "${sec}s" to (sec > 10) to "${cost.formatTokens()} Credit"
                }
            }
            else -> {
                // fal-ai/ltx-2.3-quality/text-to-video and /lora
                (6..20).map { sec ->
                    val cost = computeLtxVideoCreditCost(
                        model = selectedVideoModel,
                        resolution = selectedResolution,
                        aspectRatio = ltxAspectRatio,
                        seconds = sec,
                        fps = ltxFps,
                        numFrames = ltxNumFrames
                    )
                    "${sec}s" to (sec > 10) to "${cost.formatTokens()} Credit"
                }
            }
        }
    } else if (selectedVideoProvider == "Heygen" && mLowerDur.contains("heygen-video")) {
        val rate = when (selectedResolution.lowercase().trim()) {
            "480p" -> 10
            "768p" -> 15
            "1080p", "2k" -> 25
            else -> 15
        }
        (5..15).map { sec -> "${sec}s" to (sec > 5) to "${sec * rate} Credit" }
    } else if (isMinimaxH3) {
        val rate = if (isMinimaxH3Lora) {
            when (selectedResolution.uppercase().trim()) {
                "480P" -> 25
                "768P" -> 30
                "4K" -> 60
                else -> 50
            }
        } else {
            when (selectedResolution.uppercase().trim()) {
                "480P" -> 20
                "768P" -> 25
                "4K" -> 50
                else -> 40
            }
        }
        (1..10).map { sec ->
            "${sec}s" to false to "${sec * rate} Credit"
        }
    } else if (isHunyuan15Video) {
        val approxSeconds = kotlin.math.round(hunyuanFrames / 24.0).toInt().coerceAtLeast(1)
        val cost = approxSeconds * 30
        listOf("${approxSeconds}s" to false to "$cost Credit")
    } else if (isLumaRayVideo) {
        if (selectedVideoMode == "Image to Video") {
            val cost5s = if (lumaHdr) {
                if (lumaExrExport) {
                    when {
                        selectedResolution.lowercase().contains("720p") -> 235
                        selectedResolution.lowercase().contains("1080p") -> 920
                        else -> 45
                    }
                } else {
                    when {
                        selectedResolution.lowercase().contains("720p") -> 160
                        selectedResolution.lowercase().contains("1080p") -> 610
                        else -> 45
                    }
                }
            } else {
                when {
                    selectedResolution.lowercase().contains("540p") -> 45
                    selectedResolution.lowercase().contains("720p") -> 85
                    selectedResolution.lowercase().contains("1080p") -> 310
                    else -> 45
                }
            }
            if (lumaUseKeyframes) {
                listOf(
                    "5s" to false to "$cost5s Credit",
                    "10s" to true to "${cost5s * 2} Credit"
                )
            } else {
                listOf("5s" to false to "$cost5s Credit")
            }
        } else {
            val cost5s = when {
                selectedResolution.lowercase().contains("540p") -> 150
                selectedResolution.lowercase().contains("720p") -> 275
                selectedResolution.lowercase().contains("1080p") -> 525
                else -> 150
            }
            val cost10s = when {
                selectedResolution.lowercase().contains("540p") -> 275
                selectedResolution.lowercase().contains("720p") -> 525
                selectedResolution.lowercase().contains("1080p") -> 1100
                else -> 275
            }
            listOf(
                "5s" to false to "$cost5s Credit",
                "10s" to true to "$cost10s Credit"
            )
        }
    } else if ((selectedVideoProvider == "FalAI" || selectedVideoProvider == "Minimax") && selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/image-to-video") {
        listOf("6s" to false to "130 Credit", "10s" to false to "300 Credit")
    } else if ((selectedVideoProvider == "FalAI" || selectedVideoProvider == "Minimax") && (selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/image-to-video" || selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/text-to-video")) {
        listOf("6s" to false to "80 Credit", "10s" to false to "150 Credit")
    } else if ((selectedVideoProvider == "FalAI" || selectedVideoProvider == "Minimax") && selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/image-to-video") {
        val cost6s = if (selectedResolution == "512P") 90 else 75
        val cost10s = if (selectedResolution == "512P") 150 else 200
        listOf("6s" to false to "$cost6s Credit", "10s" to false to "$cost10s Credit")
    } else if ((selectedVideoProvider == "FalAI" || selectedVideoProvider == "Minimax") && selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/text-to-video") {
        listOf("6s" to false to "80 Credit", "10s" to false to "200 Credit")
    } else if ((selectedVideoProvider == "FalAI" || selectedVideoProvider == "Minimax") && selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/text-to-video") {
        listOf("6s" to false to "130 Credit", "10s" to false to "300 Credit")
    } else if (selectedVideoProvider == "Alibaba") {
        val mLower = selectedVideoModel.lowercase().trim()
        if (mLower.contains("wan-3.0-prime/image-to-video")) {
            val rate = when (selectedResolution.lowercase().trim()) {
                "480p" -> 25
                "720p" -> 45
                "1080p" -> 80
                else -> 80
            }
            listOf("Smart (Auto)" to false to "Auto length (~${5 * rate} Credit est.)") +
                (3..15).map { sec -> "${sec}s" to false to "${sec * rate} Credit" }
        } else if (mLower.contains("wan-3.0-prime")) {
            val rate = when (selectedResolution.lowercase().trim()) {
                "480p" -> 25
                "720p" -> 65
                "1080p" -> 115
                else -> 115
            }
            listOf("Smart (Auto)" to false to "Auto length (~${5 * rate} Credit est.)") +
                (3..15).map { sec -> "${sec}s" to false to "${sec * rate} Credit" }
        } else if (mLower.contains("wan-3.0/image-to-video")) {
            val rate = when (selectedResolution.lowercase().trim()) {
                "480p" -> 20
                "720p" -> 35
                "1080p" -> 60
                else -> 60
            }
            listOf("Smart (Auto)" to false to "Auto length (~${5 * rate} Credit est.)") +
                (3..15).map { sec -> "${sec}s" to false to "${sec * rate} Credit" }
        } else if (mLower.contains("wan-3.0")) {
            val rate = when (selectedResolution.lowercase().trim()) {
                "480p" -> 20
                "720p" -> 50
                "1080p" -> 100
                else -> 100
            }
            listOf("Smart (Auto)" to false to "Auto length (~${5 * rate} Credit est.)") +
                (3..15).map { sec -> "${sec}s" to false to "${sec * rate} Credit" }
        } else if (mLower.contains("happy-horse/v1.1/image-to-video") || mLower.contains("happy-horse/v1.1/reference-to-video")) {
            val rate = if (selectedResolution.lowercase().trim() == "720p") 45 else 55
            (3..15).map { sec -> "${sec}s" to false to "${sec * rate} Credit" }
        } else if (mLower.contains("happy-horse/v1.1")) {
            val rate = if (selectedResolution.lowercase().trim() == "720p") 50 else 75
            (3..15).map { sec -> "${sec}s" to false to "${sec * rate} Credit" }
        } else if (mLower.contains("happy-horse")) {
            val rate = if (selectedResolution.lowercase().trim() == "720p") 45 else 80
            (3..15).map { sec -> "${sec}s" to false to "${sec * rate} Credit" }
        } else {
            listOf("5s" to false to "125 Credit", "10s" to true to "250 Credit")
        }
    } else if (isGrokImagineVideo) {
        val mLower = selectedVideoModel.lowercase().trim()
        val isGrokV15Ref = mLower.contains("v1.5/reference-to-video")
        val isGrokRef = mLower.contains("reference-to-video")
        val range = if (isGrokRef) (1..10) else (4..12)
        val refExtra = if (isGrokV15Ref) xaiReferenceImageCount.coerceIn(0, 7) * 5 else 0
        range.map { sec ->
            val cost = if (isGrokV15Ref) {
                val baseCost = if (selectedResolution.lowercase().contains("480p")) {
                    if (sec == 5) 120 else sec * 30
                } else {
                    if (sec == 5) 200 else sec * 45
                }
                baseCost + refExtra
            } else {
                if (selectedResolution.lowercase().contains("480p")) {
                    if (sec == 6) 85 else sec * 20
                } else {
                    sec * 25
                }
            }
            "${sec}s" to (sec > 6) to "$cost Credit"
        }
    } else if (selectedVideoProvider == "Kling") {
        if (isKlingO1 || isKlingO1Reference) {
            val o1Rate = if (isKlingO1StandardReference) 30 else 35
            (3..10).map { sec -> "$sec" to (sec > 5) to "${sec * o1Rate} Credit" }
        } else if (isKlingV4Flash) {
            (3..20).map { sec -> "$sec" to (sec > 5) to "${sec * 30} Credit" }
        } else if (isKlingV4) {
            val resLower = selectedResolution.lowercase().trim()
            val effectiveHdr = klingHdr && (resLower == "1080p" || resLower == "4k")
            val rate = when (resLower) {
                "720p" -> if (isKlingV4T2V) 45 else 50
                "1080p" -> (if (isKlingV4T2V) 65 else 70) + (if (effectiveHdr) 20 else 0)
                "4k" -> 145 + (if (effectiveHdr) 25 else 0)
                else -> (if (isKlingV4T2V) 65 else 70) + (if (effectiveHdr) 20 else 0)
            }
            (3..30).map { sec -> "$sec" to (sec > 5) to "${sec * rate} Credit" }
        } else if (isKlingV3Standard || isKlingV3Pro || isKlingV3TurboPro || isKlingV3TurboStandard || isKlingO3_4k || isKlingO3Standard || isKlingO3Pro || isKlingO3Reference || isKlingV3_4k) {
            val rate = if (isKlingV3_4k) {
                if (selectedVideoMode == "Image to Video") 120 else 125
            } else if (isKlingO3_4k || isKlingO3_4kReference) {
                115
            } else if (isKlingO3StandardReference) {
                if (selectedAudioOption == "On") 40 else 30
            } else if (isKlingO3Standard) {
                if (isKlingO3StandardT2V) {
                    if (selectedAudioOption == "On") 35 else 30
                } else {
                    if (selectedAudioOption == "On") 40 else 30
                }
            } else if (isKlingO3Pro || isKlingO3ProReference) {
                if (selectedAudioOption == "On") 45 else 35
            } else if (isKlingV3TurboPro) {
                45
            } else if (isKlingV3TurboStandard) {
                35
            } else if (isKlingV3Pro) {
                if (selectedAudioOption == "On") {
                    if (klingVoiceControl) 55 else 50
                } else 35
            } else {
                if (selectedAudioOption == "On") {
                    if (klingVoiceControl) 45 else 40
                } else 30
            }
            (3..15).map { sec -> "$sec" to (sec > 5) to "${sec * rate} Credit" }
        } else if (isKlingV26Pro) {
            val rate = if (selectedAudioOption == "On") {
                if (klingVoiceControl) 50 else 45
            } else 25
            listOf("5" to false to "${5 * rate} Credit", "10" to true to "${10 * rate} Credit")
        } else if (isKlingV25TurboStandard) {
            listOf("5" to false to "60 Credit", "10" to true to "135 Credit")
        } else if (isKlingV25TurboPro) {
            listOf("5" to false to "100 Credit", "10" to true to "250 Credit")
        } else {
            if (selectedAudioOption == "On") {
                listOf("5s" to false to "200 Credit", "10s" to true to "400 Credit")
            } else {
                listOf("5s" to false to "100 Credit", "10s" to true to "200 Credit")
            }
        }
    } else if (isSeedance25Us) {
        val effRes = if (seedanceDraft) "480p" else selectedResolution.lowercase()
        val rate4k = if (selectedVideoMode == "Image to Video") 470 else 480
        val rate = when {
            effRes.contains("4k") -> rate4k
            effRes.contains("1080p") -> 300
            effRes.contains("480p") -> 65
            else -> 125
        }
        listOf("Auto" to false to "${5 * rate} Credit") +
            (4..30).map { sec -> "${sec}s" to (sec > 10) to "${sec * rate} Credit" }
    } else if (isSeedance25Flash) {
        val rate = if (selectedResolution.lowercase().contains("480p")) 40 else 85
        listOf("Auto" to false to "${5 * rate} Credit") +
            (4..30).map { sec -> "${sec}s" to (sec > 10) to "${sec * rate} Credit" }
    } else if (isSeedance20Fast) {
        val rate = if (selectedResolution.lowercase().contains("480p")) 30 else 70
        listOf("Auto" to false to "${5 * rate} Credit") +
            (4..15).map { sec -> "${sec}s" to (sec > 10) to "${sec * rate} Credit" }
    } else if (isSeedance20Us) {
        val resLower = selectedResolution.lowercase()
        val rate = when {
            resLower.contains("4k") -> 400
            resLower.contains("1080p") -> 195
            resLower.contains("480p") -> 45
            else -> 85
        }
        listOf("Auto" to false to "${5 * rate} Credit") +
            (4..15).map { sec -> "${sec}s" to (sec > 10) to "${sec * rate} Credit" }
    } else if (selectedVideoProvider == "Bytedance") {
        val rate = when {
            selectedResolution.lowercase().contains("4k") -> 390
            selectedResolution.lowercase().contains("1080p") -> 180
            selectedResolution.lowercase().contains("480p") -> 35
            else -> 85
        }
        listOf("Auto" to false to "${5 * rate} Credit") +
            (4..15).map { sec -> "${sec}s" to (sec > 10) to "${sec * rate} Credit" }
    } else if (isFalVeo3FastModel) {
        val isAudioOn = selectedAudioOption == "On"
        val rate = if (isFalVeo3_1Fast) {
            if (selectedResolution.lowercase().contains("4k")) {
                if (isAudioOn) 95 else 85
            } else {
                if (isAudioOn) 45 else 35
            }
        } else {
            if (isAudioOn) 50 else 35
        }
        listOf("4s" to false to "${4 * rate} Credit", "6s" to false to "${6 * rate} Credit", "8s" to false to "${8 * rate} Credit")
    } else if (isFalVeo3) {
        val isAudioOn = selectedAudioOption == "On"
        val rate = if (isFalVeo3_1Lite) {
            if (selectedResolution.lowercase().contains("720p")) {
                if (isAudioOn) 20 else 15
            } else {
                if (isAudioOn) 30 else 20
            }
        } else if (isFalVeo3_1) {
            if (selectedResolution.lowercase().contains("4k")) {
                if (isAudioOn) 180 else 120
            } else {
                if (isAudioOn) 120 else 60
            }
        } else {
            if (isAudioOn) 120 else 60
        }
        listOf("4s" to false to "${4 * rate} Credit", "6s" to false to "${6 * rate} Credit", "8s" to false to "${8 * rate} Credit")
    } else if (isSora2ImageToVideo || isSora2ProImageToVideo) {
        val pricePerSecond = if (isSora2ImageToVideo) 30 else when (selectedOpenAiSize) {
            "720x1280", "1280x720" -> 85
            "1024x1792", "1792x1024" -> 135
            "1080x1920", "1920x1080" -> 185
            else -> 85
        }
        listOf(4, 8, 12, 16, 20).map { sec -> "$sec seconds" to false to "${sec * pricePerSecond} Credit" }
    } else if (selectedVideoProvider == "OpenAI" && (selectedVideoModel.lowercase().trim() == "sora 2" || selectedVideoModel.lowercase().trim() == "sora 2 pro")) {
        val pricePerSecond = if (selectedVideoModel.lowercase().trim() == "sora 2") 30 else when (selectedOpenAiSize) {
            "720x1280", "1280x720" -> 85
            "1024x1792", "1792x1024" -> 135
            "1080x1920", "1920x1080" -> 185
            else -> 85
        }
        listOf(4, 8, 12, 16, 20).map { sec -> "$sec seconds" to false to "${sec * pricePerSecond} Credit" }
    } else if (selectedVideoProvider == "PixVerse") {
        val isAudioOn = selectedAudioOption == "On"
        if (selectedVideoModel == "fal-ai/pixverse/v5.5/text-to-video") {
            val base5s = when (selectedResolution) {
                "360p", "540p" -> 45
                "720p" -> 55
                "1080p" -> 110
                else -> 55
            }
            val audioCost = if (isAudioOn) 20 else 0
            val multiClipCost = if (pixverseMultiClip) (if (isAudioOn) 45 else 30) else 0
            val cost5s = base5s + audioCost + multiClipCost
            val availableSecs = if (selectedResolution == "1080p") listOf(5, 8) else listOf(5, 8, 10)
            availableSecs.map { sec ->
                val finalCost = when (sec) {
                    5 -> cost5s
                    8 -> cost5s * 2
                    10 -> (cost5s * 2.2).toInt()
                    else -> cost5s
                }
                "${sec}s" to (sec > 5) to "$finalCost Credit"
            }
        } else if (selectedVideoModel == "fal-ai/pixverse/v5.6/image-to-video" || selectedVideoModel == "fal-ai/pixverse/v5.6/text-to-video") {
            val base5s = when (selectedResolution) {
                "360p", "540p" -> 95
                "720p" -> 120
                "1080p" -> 195
                else -> 120
            }
            val audioCost = if (isAudioOn) {
                when (selectedResolution) {
                    "360p", "540p", "720p" -> 120
                    "1080p" -> 195
                    else -> 120
                }
            } else 0
            val cost5s = base5s + audioCost
            val availableSecs = if (selectedResolution == "1080p") listOf(5, 8) else listOf(5, 8, 10)
            availableSecs.map { sec ->
                val finalCost = when (sec) {
                    5 -> cost5s
                    8 -> cost5s * 2
                    10 -> (cost5s * 2.2).toInt()
                    else -> cost5s
                }
                "${sec}s" to (sec > 5) to "$finalCost Credit"
            }
        } else {
            val rate = when (selectedResolution) {
                "360p" -> if (isAudioOn) 15 else 10
                "540p" -> if (isAudioOn) 20 else 15
                "720p" -> if (isAudioOn) 25 else 20
                "1080p" -> if (isAudioOn) 35 else 30
                else -> if (isAudioOn) 25 else 20
            }
            (1..15).map { sec -> "${sec}s" to (sec > 5) to "${sec * rate} Credit" }
        }
    } else {
        listOf(
            "4 seconds" to false to "Short Loop",
            "8 seconds" to false to "Medium Loop",
            "12 seconds" to true to "Extended HD"
        )
    }
}

internal fun computeLtxVideoCreditCost(
    model: String,
    resolution: String,
    aspectRatio: String,
    seconds: Int,
    fps: Int,
    numFrames: Int
): Double {
    val mLower = model.lowercase().trim()
    val resLower = resolution.lowercase().trim()
    return when {
        mLower.contains("ltx-2.5/text-to-video/pro") -> {
            val rate = if (resLower == "1080p") 50.0 else 40.0
            seconds.coerceAtLeast(1) * rate
        }
        mLower.contains("ltx-2.5/text-to-video/fast") -> {
            val rate = when (resLower) {
                "720p" -> 30.0
                "1080p" -> 40.0
                "1440p" -> 55.0
                "4k", "2160p" -> 85.0
                else -> 30.0
            }
            seconds.coerceAtLeast(1) * rate
        }
        mLower.contains("ltx-2.3-22b") -> {
            val (w, h) = when (aspectRatio.lowercase().trim()) {
                "portrait_16_9", "9:16" -> 720 to 1280
                "landscape_4_3", "4:3" -> 1024 to 768
                "portrait_4_3", "3:4" -> 768 to 1024
                "square_hd", "1:1" -> 1024 to 1024
                "square" -> 512 to 512
                else -> 1280 to 720
            }
            val mp = kotlin.math.ceil((w.toDouble() * h.toDouble() * numFrames.coerceAtLeast(1).toDouble()) / 1_000_000.0)
            val creditsPerMp = when {
                mLower.contains("distilled") && mLower.endsWith("/lora") -> 0.8
                mLower.contains("distilled") -> 0.75
                else -> 0.85 // fal-ai/ltx-2.3-22b/text-to-video/lora
            }
            (kotlin.math.round(mp * creditsPerMp * 100.0) / 100.0).coerceAtLeast(0.01)
        }
        else -> {
            // fal-ai/ltx-2.3-quality/text-to-video and /lora: 1 credit per megapixel (width * height * frames / 1,000,000 rounded up)
            val (w, h) = when (resLower) {
                "1080p" -> 1920 to 1080
                "1440p" -> 2560 to 1440
                "4k", "2160p" -> 3840 to 2160
                else -> 1280 to 720
            }
            val frames = seconds.coerceAtLeast(1) * fps.coerceAtLeast(1)
            val mp = kotlin.math.ceil((w.toDouble() * h.toDouble() * frames.toDouble()) / 1_000_000.0)
            mp.coerceAtLeast(1.0)
        }
    }
}


package com.example.ui.graphics

import android.graphics.Color as AndroidColor

enum class GraphicsToolCategory {
    CROP,
    TRANSFORM,
    RESIZE,
    ADJUST,
    FILTER,
    WATERMARK,
    FRAME,
    EXPORT
}

enum class GraphicsCropRatio(val label: String, val ratio: Float?) {
    FREE("Free", null),
    RATIO_1_1("1:1", 1f),
    RATIO_4_5("4:5", 4f / 5f),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_9_16("9:16", 9f / 16f),
    RATIO_3_2("3:2", 3f / 2f)
}

enum class GraphicsFilterType(val label: String) {
    NONE("Original"),
    GRAYSCALE("Grayscale"),
    BLUR("Blur"),
    SHARPEN("Sharpen"),
    SEPIA("Sepia"),
    INVERT("Invert"),
    VINTAGE("Vintage")
}

enum class GraphicsExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
    val supportsQuality: Boolean
) {
    PNG("PNG", "png", "image/png", false),
    JPEG("JPEG", "jpg", "image/jpeg", true),
    WEBP("WebP", "webp", "image/webp", true)
}

enum class GraphicsResizeMode {
    DIMENSIONS,
    PERCENTAGE,
    MAX_DIMENSION
}

enum class GraphicsWatermarkPreset(val label: String, val normX: Float, val normY: Float) {
    TOP_LEFT("Top-L", 0.16f, 0.14f),
    TOP_CENTER("Top-C", 0.50f, 0.14f),
    TOP_RIGHT("Top-R", 0.84f, 0.14f),
    CENTER("Center", 0.50f, 0.50f),
    BOTTOM_LEFT("Bot-L", 0.16f, 0.86f),
    BOTTOM_CENTER("Bot-C", 0.50f, 0.86f),
    BOTTOM_RIGHT("Bot-R", 0.84f, 0.86f),
    CUSTOM("Custom", 0.50f, 0.50f)
}

data class GraphicsEditState(
    // Crop (normalized 0f..1f on the rotated/flipped frame)
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 1f,
    val cropBottom: Float = 1f,
    val cropRatio: GraphicsCropRatio = GraphicsCropRatio.FREE,

    // Transform (Rotate & Flip)
    val rotationDegrees: Int = 0, // 0, 90, 180, 270
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,

    // Resize (applied after transform & crop)
    val resizeMode: GraphicsResizeMode = GraphicsResizeMode.DIMENSIONS,
    val resizeWidth: Int = 1024,
    val resizeHeight: Int = 1024,
    val resizePercent: Int = 100,
    val resizeMaxDimension: Int = 2048,
    val lockAspectRatio: Boolean = true,
    val hasCustomResize: Boolean = false,

    // Adjustments
    val brightness: Float = 0f,    // -100f .. +100f
    val contrast: Float = 1f,      // 0.5f .. 2.0f
    val saturation: Float = 1f,    // 0.0f .. 2.0f
    val sharpness: Float = 0f,     // 0.0f .. 1.0f

    // Filters
    val filter: GraphicsFilterType = GraphicsFilterType.NONE,
    val filterIntensity: Float = 1f, // 0.0f .. 1.0f

    // Watermark / Text Overlay
    val watermarkText: String = "",
    val watermarkNormX: Float = 0.82f,
    val watermarkNormY: Float = 0.88f,
    val watermarkPreset: GraphicsWatermarkPreset = GraphicsWatermarkPreset.BOTTOM_RIGHT,
    val watermarkOpacity: Float = 0.85f,
    val watermarkSizeSp: Float = 28f,
    val watermarkColorArgb: Int = AndroidColor.WHITE,

    // Border / Frame
    val borderWidthPx: Int = 0,
    val borderColorArgb: Int = AndroidColor.WHITE,

    // Solid Background (for images with alpha; null = preserve transparency)
    val backgroundColorArgb: Int? = null,

    // Export Format & Compression
    val exportFormat: GraphicsExportFormat = GraphicsExportFormat.PNG,
    val exportQuality: Int = 90
) {
    companion object {
        fun initialForDimensions(width: Int, height: Int): GraphicsEditState {
            val safeW = width.coerceIn(1, GraphicsBitmapProcessor.MAX_WORKING_DIMENSION)
            val safeH = height.coerceIn(1, GraphicsBitmapProcessor.MAX_WORKING_DIMENSION)
            return GraphicsEditState(
                resizeWidth = safeW,
                resizeHeight = safeH,
                resizeMaxDimension = maxOf(safeW, safeH)
            )
        }
    }
}

object GraphicsColorPalette {
    val swatchColors: List<Pair<String, Int>> = listOf(
        "White" to AndroidColor.WHITE,
        "Black" to AndroidColor.BLACK,
        "Slate" to AndroidColor.rgb(30, 41, 59),
        "Cream" to AndroidColor.rgb(250, 244, 232),
        "Crimson" to AndroidColor.rgb(220, 38, 38),
        "Gold" to AndroidColor.rgb(245, 158, 11),
        "Emerald" to AndroidColor.rgb(16, 185, 129),
        "Sky" to AndroidColor.rgb(14, 165, 233),
        "Violet" to AndroidColor.rgb(124, 58, 237)
    )
}

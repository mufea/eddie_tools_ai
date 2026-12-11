package com.example.ui.graphics

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URL
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object GraphicsBitmapProcessor {

    const val MAX_WORKING_DIMENSION = 4096
    const val MAX_PREVIEW_DIMENSION = 1080
    const val MIN_EXPORT_DIMENSION = 16

    /**
     * Decodes a local Uri (from Photo Picker or Camera FileProvider) safely bounded at 4096px
     * and applies EXIF orientation correction.
     */
    suspend fun decodeBitmapFromUri(
        context: Context,
        uri: Uri,
        maxDimension: Int = MAX_WORKING_DIMENSION
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val exifRotation = readExifRotation(context, uri)
            val oriented = if (exifRotation != 0) {
                rotateBitmapRaw(decoded, exifRotation).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }
            clampToMaxDimension(oriented, maxDimension)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Decodes a Bitmap from an existing image source (data URI, local path, file/content URI, or HTTPS URL).
     */
    suspend fun decodeBitmapFromSource(
        context: Context,
        source: String,
        maxDimension: Int = MAX_WORKING_DIMENSION
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            when {
                source.startsWith("content://", ignoreCase = true) ||
                    source.startsWith("file://", ignoreCase = true) -> {
                    decodeBitmapFromUri(context, Uri.parse(source), maxDimension)
                }
                source.startsWith("data:", ignoreCase = true) -> {
                    val b64 = source.substringAfter(",", "")
                    if (b64.isBlank()) return@withContext null
                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                    decodeBitmapFromBytes(bytes, maxDimension)
                }
                source.startsWith("/") -> {
                    val file = File(source)
                    if (!file.exists()) return@withContext null
                    decodeBitmapFromBytes(file.readBytes(), maxDimension)
                }
                source.startsWith("http://", ignoreCase = true) ||
                    source.startsWith("https://", ignoreCase = true) -> {
                    val bytes = URL(source).openStream().use { it.readBytes() }
                    decodeBitmapFromBytes(bytes, maxDimension)
                }
                else -> {
                    val file = File(context.filesDir, source)
                    if (!file.exists()) return@withContext null
                    decodeBitmapFromBytes(file.readBytes(), maxDimension)
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBitmapFromBytes(bytes: ByteArray, maxDimension: Int = MAX_WORKING_DIMENSION): Bitmap? {
        if (bytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        return clampToMaxDimension(decoded, maxDimension)
    }

    fun clampToMaxDimension(bitmap: Bitmap, maxDim: Int = MAX_WORKING_DIMENSION): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = max(w, h)
        if (longest <= maxDim) {
            return if (bitmap.config == Bitmap.Config.ARGB_8888) bitmap
            else bitmap.copy(Bitmap.Config.ARGB_8888, false)
        }
        val scale = maxDim.toFloat() / longest.toFloat()
        val newW = max(1, (w * scale).roundToInt())
        val newH = max(1, (h * scale).roundToInt())
        val scaled = Bitmap.createScaledBitmap(bitmap, newW, newH, true)
        if (scaled !== bitmap) {
            // Do not recycle if caller still owns original, caller handles lifecycle
        }
        return scaled
    }

    fun createPreviewBaseBitmap(source: Bitmap): Bitmap =
        clampToMaxDimension(source, MAX_PREVIEW_DIMENSION)

    /**
     * Computes the transformed + cropped base dimensions (before Resize settings).
     */
    fun computeCroppedDimensions(
        sourceWidth: Int,
        sourceHeight: Int,
        state: GraphicsEditState
    ): Pair<Int, Int> {
        val rot = ((state.rotationDegrees % 360) + 360) % 360
        val orientedW = if (rot == 90 || rot == 270) sourceHeight else sourceWidth
        val orientedH = if (rot == 90 || rot == 270) sourceWidth else sourceHeight
        val cropW = max(1, ((state.cropRight - state.cropLeft).coerceIn(0.05f, 1f) * orientedW).roundToInt())
        val cropH = max(1, ((state.cropBottom - state.cropTop).coerceIn(0.05f, 1f) * orientedH).roundToInt())
        return cropW to cropH
    }

    /**
     * Computes exact final export pixel dimensions based on Resize settings (capped at 4096px).
     */
    fun computeFinalDimensions(
        sourceWidth: Int,
        sourceHeight: Int,
        state: GraphicsEditState
    ): Pair<Int, Int> {
        val (croppedW, croppedH) = computeCroppedDimensions(sourceWidth, sourceHeight, state)
        if (!state.hasCustomResize) {
            return croppedW.coerceIn(MIN_EXPORT_DIMENSION, MAX_WORKING_DIMENSION) to
                croppedH.coerceIn(MIN_EXPORT_DIMENSION, MAX_WORKING_DIMENSION)
        }
        val (rawW, rawH) = when (state.resizeMode) {
            GraphicsResizeMode.DIMENSIONS -> {
                state.resizeWidth to state.resizeHeight
            }
            GraphicsResizeMode.PERCENTAGE -> {
                val factor = state.resizePercent.coerceIn(10, 300) / 100f
                (croppedW * factor).roundToInt() to (croppedH * factor).roundToInt()
            }
            GraphicsResizeMode.MAX_DIMENSION -> {
                val maxTarget = state.resizeMaxDimension.coerceIn(MIN_EXPORT_DIMENSION, MAX_WORKING_DIMENSION)
                val currentMax = max(croppedW, croppedH).coerceAtLeast(1)
                val factor = maxTarget.toFloat() / currentMax.toFloat()
                (croppedW * factor).roundToInt() to (croppedH * factor).roundToInt()
            }
        }
        var outW = max(MIN_EXPORT_DIMENSION, rawW)
        var outH = max(MIN_EXPORT_DIMENSION, rawH)
        val longest = max(outW, outH)
        if (longest > MAX_WORKING_DIMENSION) {
            val scale = MAX_WORKING_DIMENSION.toFloat() / longest.toFloat()
            outW = max(MIN_EXPORT_DIMENSION, (outW * scale).roundToInt())
            outH = max(MIN_EXPORT_DIMENSION, (outH * scale).roundToInt())
        }
        return outW to outH
    }

    /**
     * Full local graphics pipeline executed off the main thread.
     * Supports Preview mode (downscaled fast render) and Export mode (full resolution up to 4096px).
     */
    fun renderEditedBitmap(
        source: Bitmap,
        state: GraphicsEditState,
        isPreview: Boolean,
        sourceFullWidth: Int = source.width,
        sourceFullHeight: Int = source.height
    ): Bitmap {
        // 1. Rotate & Flip
        val transformed = applyTransform(
            bitmap = source,
            rotationDegrees = state.rotationDegrees,
            flipH = state.flipHorizontal,
            flipV = state.flipVertical
        )

        // 2. Crop
        val cropped = applyCrop(transformed, state)
        if (cropped !== transformed && transformed !== source) {
            transformed.recycle()
        }

        // 3. Target dimensions (preview vs full export)
        val (fullTargetW, fullTargetH) = computeFinalDimensions(sourceFullWidth, sourceFullHeight, state)
        val (targetW, targetH) = if (isPreview) {
            val longest = max(fullTargetW, fullTargetH).coerceAtLeast(1)
            if (longest > MAX_PREVIEW_DIMENSION) {
                val ratio = MAX_PREVIEW_DIMENSION.toFloat() / longest.toFloat()
                max(1, (fullTargetW * ratio).roundToInt()) to max(1, (fullTargetH * ratio).roundToInt())
            } else {
                fullTargetW to fullTargetH
            }
        } else {
            fullTargetW to fullTargetH
        }

        val resized = if (cropped.width != targetW || cropped.height != targetH) {
            Bitmap.createScaledBitmap(cropped, targetW, targetH, true).also {
                if (it !== cropped && cropped !== source) cropped.recycle()
            }
        } else {
            cropped
        }

        // 4. Spatial filters first or after color matrix?
        // ColorMatrix runs cleanly in hardware-friendly Paint on Canvas; blur/sharpen work on ARGB pixels.
        val colorPrepared = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(colorPrepared)

        // Solid background fill (replaces transparent alpha background)
        if (state.backgroundColorArgb != null) {
            canvas.drawColor(state.backgroundColorArgb)
        }

        val colorPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val combinedMatrix = buildCombinedColorMatrix(state)
        if (combinedMatrix != null) {
            colorPaint.colorFilter = ColorMatrixColorFilter(combinedMatrix)
        }
        canvas.drawBitmap(resized, 0f, 0f, colorPaint)
        if (resized !== source) {
            resized.recycle()
        }

        // 5. Spatial Filters: Blur, Sharpen (via filter or sharpness slider), Vintage Vignette
        var working = colorPrepared
        val scaleFactor = targetW.toFloat() / fullTargetW.coerceAtLeast(1).toFloat()

        if (state.filter == GraphicsFilterType.BLUR && state.filterIntensity > 0.01f) {
            val maxRadius = if (isPreview) 10 else 18
            val radius = max(1, (maxRadius * state.filterIntensity).roundToInt())
            val blurred = fastSeparableBoxBlur(working, radius)
            if (blurred !== working) {
                working.recycle()
                working = blurred
            }
        }

        val sharpenAmount = when {
            state.filter == GraphicsFilterType.SHARPEN -> max(state.sharpness, state.filterIntensity * 0.85f)
            else -> state.sharpness
        }.coerceIn(0f, 1f)

        if (sharpenAmount > 0.02f) {
            val sharpened = applySharpenKernel(working, sharpenAmount)
            if (sharpened !== working) {
                working.recycle()
                working = sharpened
            }
        }

        val finalCanvas = Canvas(working)

        if (state.filter == GraphicsFilterType.VINTAGE && state.filterIntensity > 0.05f) {
            drawVintageVignette(finalCanvas, working.width, working.height, state.filterIntensity)
        }

        // 6. Border / Frame overlay
        if (state.borderWidthPx > 0) {
            val borderPx = max(1f, state.borderWidthPx * scaleFactor)
                .coerceAtMost(min(working.width, working.height) / 3f)
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = borderPx
                color = state.borderColorArgb
            }
            val half = borderPx / 2f
            finalCanvas.drawRect(
                half,
                half,
                working.width - half,
                working.height - half,
                borderPaint
            )
        }

        // 7. Text / Watermark Overlay
        if (state.watermarkText.isNotBlank()) {
            drawWatermarkOverlay(finalCanvas, working.width, working.height, state, scaleFactor)
        }

        return working
    }

    fun compressBitmap(
        bitmap: Bitmap,
        format: GraphicsExportFormat,
        quality: Int
    ): ByteArray {
        val out = ByteArrayOutputStream()
        val safeQuality = quality.coerceIn(10, 100)
        // JPEG does not support alpha transparency; composite over white if image has alpha
        val encodeTarget = if (format == GraphicsExportFormat.JPEG && bitmap.hasAlpha()) {
            Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888).also { bg ->
                val c = Canvas(bg)
                c.drawColor(Color.WHITE)
                c.drawBitmap(bitmap, 0f, 0f, null)
            }
        } else {
            bitmap
        }
        val compressFormat = resolveAndroidCompressFormat(format)
        encodeTarget.compress(compressFormat, if (format.supportsQuality) safeQuality else 100, out)
        if (encodeTarget !== bitmap) {
            encodeTarget.recycle()
        }
        return out.toByteArray()
    }

    suspend fun saveExportToGallery(
        context: Context,
        bytes: ByteArray,
        format: GraphicsExportFormat,
        prefix: String = "EddieGraphics"
    ): String? = withContext(Dispatchers.IO) {
        try {
            val filename = "${prefix}_${System.currentTimeMillis()}.${format.extension}"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(MediaStore.MediaColumns.MIME_TYPE, format.mimeType)
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/ProfEddieGraphics"
                    )
                }
                val uri = context.contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values
                ) ?: return@withContext null
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(bytes)
                }
                "Pictures/ProfEddieGraphics/$filename"
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "ProfEddieGraphics"
                )
                if (!dir.exists()) dir.mkdirs()
                val outFile = File(dir, filename)
                outFile.writeBytes(bytes)
                outFile.absolutePath
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveExportToCacheFile(
        context: Context,
        bytes: ByteArray,
        format: GraphicsExportFormat,
        prefix: String = "eddie_graphics"
    ): File? = withContext(Dispatchers.IO) {
        try {
            val exportDir = File(context.cacheDir, "exports")
            if (!exportDir.exists()) exportDir.mkdirs()
            val file = File(exportDir, "${prefix}_${System.currentTimeMillis()}.${format.extension}")
            file.writeBytes(bytes)
            file
        } catch (_: Exception) {
            null
        }
    }

    fun getFileProviderUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun formatByteSize(bytesCount: Int): String {
        return when {
            bytesCount < 1024 -> "$bytesCount B"
            bytesCount < 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f KB", bytesCount / 1024.0)
            else -> String.format(java.util.Locale.US, "%.2f MB", bytesCount / (1024.0 * 1024.0))
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveAndroidCompressFormat(format: GraphicsExportFormat): Bitmap.CompressFormat {
        return when (format) {
            GraphicsExportFormat.PNG -> Bitmap.CompressFormat.PNG
            GraphicsExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
            GraphicsExportFormat.WEBP -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    Bitmap.CompressFormat.WEBP
                }
            }
        }
    }

    private fun applyTransform(
        bitmap: Bitmap,
        rotationDegrees: Int,
        flipH: Boolean,
        flipV: Boolean
    ): Bitmap {
        val rot = ((rotationDegrees % 360) + 360) % 360
        if (rot == 0 && !flipH && !flipV) return bitmap
        val matrix = Matrix().apply {
            if (rot != 0) postRotate(rot.toFloat())
            if (flipH || flipV) postScale(if (flipH) -1f else 1f, if (flipV) -1f else 1f)
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun applyCrop(bitmap: Bitmap, state: GraphicsEditState): Bitmap {
        val l = state.cropLeft.coerceIn(0f, 0.95f)
        val t = state.cropTop.coerceIn(0f, 0.95f)
        val r = state.cropRight.coerceIn(l + 0.05f, 1f)
        val b = state.cropBottom.coerceIn(t + 0.05f, 1f)
        if (l <= 0.001f && t <= 0.001f && r >= 0.999f && b >= 0.999f) return bitmap

        val x = (l * bitmap.width).roundToInt().coerceIn(0, bitmap.width - 1)
        val y = (t * bitmap.height).roundToInt().coerceIn(0, bitmap.height - 1)
        val w = ((r - l) * bitmap.width).roundToInt().coerceIn(1, bitmap.width - x)
        val h = ((b - t) * bitmap.height).roundToInt().coerceIn(1, bitmap.height - y)
        return Bitmap.createBitmap(bitmap, x, y, w, h)
    }

    private fun buildCombinedColorMatrix(state: GraphicsEditState): ColorMatrix? {
        val hasBrightness = abs(state.brightness) > 0.5f
        val hasContrast = abs(state.contrast - 1f) > 0.01f
        val hasSaturation = abs(state.saturation - 1f) > 0.01f
        val hasColorFilter = state.filter in setOf(
            GraphicsFilterType.GRAYSCALE,
            GraphicsFilterType.SEPIA,
            GraphicsFilterType.INVERT,
            GraphicsFilterType.VINTAGE
        ) && state.filterIntensity > 0.01f

        if (!hasBrightness && !hasContrast && !hasSaturation && !hasColorFilter) return null

        val result = ColorMatrix()

        if (hasSaturation) {
            val satMatrix = ColorMatrix().apply { setSaturation(state.saturation.coerceIn(0f, 2f)) }
            result.postConcat(satMatrix)
        }

        if (hasContrast || hasBrightness) {
            val c = state.contrast.coerceIn(0.4f, 2.2f)
            val b = state.brightness.coerceIn(-120f, 120f)
            val translate = (-0.5f * c + 0.5f) * 255f + b
            val bcMatrix = ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, translate,
                    0f, c, 0f, 0f, translate,
                    0f, 0f, c, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(bcMatrix)
        }

        if (hasColorFilter) {
            val intensity = state.filterIntensity.coerceIn(0f, 1f)
            val filterMatrix = when (state.filter) {
                GraphicsFilterType.GRAYSCALE -> ColorMatrix().apply { setSaturation(1f - intensity) }
                GraphicsFilterType.SEPIA -> lerpColorMatrix(
                    floatArrayOf(
                        0.393f, 0.769f, 0.189f, 0f, 0f,
                        0.349f, 0.686f, 0.168f, 0f, 0f,
                        0.272f, 0.534f, 0.131f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    ),
                    intensity
                )
                GraphicsFilterType.INVERT -> lerpColorMatrix(
                    floatArrayOf(
                        -1f, 0f, 0f, 0f, 255f,
                        0f, -1f, 0f, 0f, 255f,
                        0f, 0f, -1f, 0f, 255f,
                        0f, 0f, 0f, 1f, 0f
                    ),
                    intensity
                )
                GraphicsFilterType.VINTAGE -> lerpColorMatrix(
                    floatArrayOf(
                        0.92f, 0.14f, 0.04f, 0f, 12f,
                        0.06f, 0.88f, 0.06f, 0f, 6f,
                        0.02f, 0.08f, 0.70f, 0f, 4f,
                        0f, 0f, 0f, 1f, 0f
                    ),
                    intensity
                )
                else -> ColorMatrix()
            }
            result.postConcat(filterMatrix)
        }

        return result
    }

    private fun lerpColorMatrix(target: FloatArray, t: Float): ColorMatrix {
        val identity = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
        val out = FloatArray(20)
        for (i in 0 until 20) {
            out[i] = identity[i] + (target[i] - identity[i]) * t
        }
        return ColorMatrix(out)
    }

    private fun drawVintageVignette(canvas: Canvas, width: Int, height: Int, intensity: Float) {
        val cx = width / 2f
        val cy = height / 2f
        val radius = max(width, height) * 0.75f
        val alphaEdge = (140 * intensity.coerceIn(0f, 1f)).roundToInt().coerceIn(0, 180)
        val gradient = RadialGradient(
            cx,
            cy,
            radius.coerceAtLeast(1f),
            intArrayOf(Color.TRANSPARENT, Color.argb(alphaEdge, 24, 14, 6)),
            floatArrayOf(0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = gradient
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }

    private fun drawWatermarkOverlay(
        canvas: Canvas,
        width: Int,
        height: Int,
        state: GraphicsEditState,
        scaleFactor: Float
    ) {
        val text = state.watermarkText.trim()
        if (text.isEmpty()) return

        val baseSizePx = (state.watermarkSizeSp * 2.2f) * (max(width, height) / 1080f).coerceAtLeast(0.45f)
        val alphaVal = (state.watermarkOpacity.coerceIn(0.05f, 1f) * 255f).roundToInt()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = state.watermarkColorArgb
            alpha = alphaVal
            textSize = baseSizePx.coerceIn(14f, max(width, height) * 0.25f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            setShadowLayer(
                max(2f, baseSizePx * 0.12f),
                0f,
                max(1f, baseSizePx * 0.06f),
                Color.argb((alphaVal * 0.75f).roundToInt(), 0, 0, 0)
            )
        }

        val bounds = Rect()
        paint.getTextBounds(text, 0, text.length, bounds)
        val halfTextW = bounds.width() / 2f + 12f * scaleFactor
        val halfTextH = bounds.height() / 2f + 12f * scaleFactor

        val cx = (state.watermarkNormX.coerceIn(0.05f, 0.95f) * width)
            .coerceIn(halfTextW.coerceAtMost(width / 2f), max(halfTextW.coerceAtMost(width / 2f), width - halfTextW))
        val cy = (state.watermarkNormY.coerceIn(0.05f, 0.95f) * height)
            .coerceIn(halfTextH.coerceAtMost(height / 2f), max(halfTextH.coerceAtMost(height / 2f), height - halfTextH))

        val baselineOffset = (paint.descent() + paint.ascent()) / 2f
        canvas.drawText(text, cx, cy - baselineOffset, paint)
    }

    /**
     * Fast 2-pass separable box blur (2 iterations approximates smooth Gaussian blur in O(W*H)).
     */
    private fun fastSeparableBoxBlur(src: Bitmap, radius: Int): Bitmap {
        if (radius < 1) return src
        val w = src.width
        val h = src.height
        val pix = IntArray(w * h)
        src.getPixels(pix, 0, w, 0, 0, w, h)
        val temp = IntArray(w * h)

        repeat(2) {
            // Horizontal pass
            boxBlurHorizontal(pix, temp, w, h, radius)
            // Vertical pass
            boxBlurVertical(temp, pix, w, h, radius)
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pix, 0, w, 0, 0, w, h)
        }
    }

    private fun boxBlurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
        val div = r * 2 + 1
        for (y in 0 until h) {
            val rowOffset = y * w
            var aSum = 0
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (k in -r..r) {
                val c = src[rowOffset + k.coerceIn(0, w - 1)]
                aSum += (c ushr 24) and 0xFF
                rSum += (c ushr 16) and 0xFF
                gSum += (c ushr 8) and 0xFF
                bSum += c and 0xFF
            }
            for (x in 0 until w) {
                dst[rowOffset + x] = ((aSum / div) shl 24) or
                    ((rSum / div) shl 16) or
                    ((gSum / div) shl 8) or
                    (bSum / div)
                val outIdx = rowOffset + (x - r).coerceIn(0, w - 1)
                val inIdx = rowOffset + (x + r + 1).coerceIn(0, w - 1)
                val cOut = src[outIdx]
                val cIn = src[inIdx]
                aSum += ((cIn ushr 24) and 0xFF) - ((cOut ushr 24) and 0xFF)
                rSum += ((cIn ushr 16) and 0xFF) - ((cOut ushr 16) and 0xFF)
                gSum += ((cIn ushr 8) and 0xFF) - ((cOut ushr 8) and 0xFF)
                bSum += (cIn and 0xFF) - (cOut and 0xFF)
            }
        }
    }

    private fun boxBlurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
        val div = r * 2 + 1
        for (x in 0 until w) {
            var aSum = 0
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (k in -r..r) {
                val c = src[k.coerceIn(0, h - 1) * w + x]
                aSum += (c ushr 24) and 0xFF
                rSum += (c ushr 16) and 0xFF
                gSum += (c ushr 8) and 0xFF
                bSum += c and 0xFF
            }
            for (y in 0 until h) {
                dst[y * w + x] = ((aSum / div) shl 24) or
                    ((rSum / div) shl 16) or
                    ((gSum / div) shl 8) or
                    (bSum / div)
                val outIdx = (y - r).coerceIn(0, h - 1) * w + x
                val inIdx = (y + r + 1).coerceIn(0, h - 1) * w + x
                val cOut = src[outIdx]
                val cIn = src[inIdx]
                aSum += ((cIn ushr 24) and 0xFF) - ((cOut ushr 24) and 0xFF)
                rSum += ((cIn ushr 16) and 0xFF) - ((cOut ushr 16) and 0xFF)
                gSum += ((cIn ushr 8) and 0xFF) - ((cOut ushr 8) and 0xFF)
                bSum += (cIn and 0xFF) - (cOut and 0xFF)
            }
        }
    }

    /**
     * Unsharp-mask 3x3 integer convolution kernel for crisp edge sharpening without allocations.
     */
    private fun applySharpenKernel(src: Bitmap, amount: Float): Bitmap {
        val w = src.width
        val h = src.height
        if (w < 3 || h < 3) return src
        val srcPix = IntArray(w * h)
        val dstPix = IntArray(w * h)
        src.getPixels(srcPix, 0, w, 0, 0, w, h)
        System.arraycopy(srcPix, 0, dstPix, 0, srcPix.size)

        val strength = (amount.coerceIn(0f, 1f) * 1.4f)
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = srcPix[idx]
                val up = srcPix[idx - w]
                val dn = srcPix[idx + w]
                val lf = srcPix[idx - 1]
                val rt = srcPix[idx + 1]

                val a = (c ushr 24) and 0xFF
                val cr = (c ushr 16) and 0xFF
                val cg = (c ushr 8) and 0xFF
                val cb = c and 0xFF

                val avgR = (((up ushr 16) and 0xFF) + ((dn ushr 16) and 0xFF) + ((lf ushr 16) and 0xFF) + ((rt ushr 16) and 0xFF)) ushr 2
                val avgG = (((up ushr 8) and 0xFF) + ((dn ushr 8) and 0xFF) + ((lf ushr 8) and 0xFF) + ((rt ushr 8) and 0xFF)) ushr 2
                val avgB = ((up and 0xFF) + (dn and 0xFF) + (lf and 0xFF) + (rt and 0xFF)) ushr 2

                val nr = (cr + ((cr - avgR) * strength)).roundToInt().coerceIn(0, 255)
                val ng = (cg + ((cg - avgG) * strength)).roundToInt().coerceIn(0, 255)
                val nb = (cb + ((cb - avgB) * strength)).roundToInt().coerceIn(0, 255)

                dstPix[idx] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(dstPix, 0, w, 0, 0, w, h)
        }
    }

    private fun readExifRotation(context: Context, uri: Uri): Int {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (_: Exception) {
            0
        }
    }

    private fun rotateBitmapRaw(bitmap: Bitmap, degrees: Int): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        var halfW = width / 2
        var halfH = height / 2
        while ((halfW / inSampleSize) >= maxDim && (halfH / inSampleSize) >= maxDim) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }
}

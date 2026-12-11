package com.example.ui.graphics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun GraphicsToolPanelContent(
    activeTool: GraphicsToolCategory,
    editState: GraphicsEditState,
    croppedWidth: Int,
    croppedHeight: Int,
    finalWidth: Int,
    finalHeight: Int,
    estimatedExportSizeText: String,
    isExporting: Boolean,
    strings: AppStrings,
    onPreviewStateChange: (GraphicsEditState) -> Unit,
    onCommitStateChange: (GraphicsEditState) -> Unit,
    onSaveToGallery: () -> Unit,
    onShareImage: () -> Unit,
    onSendToImageStudio: () -> Unit,
    onSendToVision: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTool) {
                GraphicsToolCategory.CROP -> CropToolPanel(
                    editState = editState,
                    croppedWidth = croppedWidth,
                    croppedHeight = croppedHeight,
                    onCommit = onCommitStateChange
                )
                GraphicsToolCategory.TRANSFORM -> TransformToolPanel(
                    editState = editState,
                    onCommit = onCommitStateChange
                )
                GraphicsToolCategory.RESIZE -> ResizeToolPanel(
                    editState = editState,
                    croppedWidth = croppedWidth,
                    croppedHeight = croppedHeight,
                    finalWidth = finalWidth,
                    finalHeight = finalHeight,
                    onCommit = onCommitStateChange
                )
                GraphicsToolCategory.ADJUST -> AdjustmentsToolPanel(
                    editState = editState,
                    onLiveChange = onPreviewStateChange,
                    onCommit = onCommitStateChange
                )
                GraphicsToolCategory.FILTER -> FiltersToolPanel(
                    editState = editState,
                    onLiveChange = onPreviewStateChange,
                    onCommit = onCommitStateChange
                )
                GraphicsToolCategory.WATERMARK -> WatermarkToolPanel(
                    editState = editState,
                    onLiveChange = onPreviewStateChange,
                    onCommit = onCommitStateChange
                )
                GraphicsToolCategory.FRAME -> FrameAndBgToolPanel(
                    editState = editState,
                    onLiveChange = onPreviewStateChange,
                    onCommit = onCommitStateChange
                )
                GraphicsToolCategory.EXPORT -> ExportToolPanel(
                    editState = editState,
                    finalWidth = finalWidth,
                    finalHeight = finalHeight,
                    estimatedExportSizeText = estimatedExportSizeText,
                    isExporting = isExporting,
                    strings = strings,
                    onCommit = onCommitStateChange,
                    onSaveToGallery = onSaveToGallery,
                    onShareImage = onShareImage,
                    onSendToImageStudio = onSendToImageStudio,
                    onSendToVision = onSendToVision
                )
            }
        }
    }
}

@Composable
private fun CropToolPanel(
    editState: GraphicsEditState,
    croppedWidth: Int,
    croppedHeight: Int,
    onCommit: (GraphicsEditState) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Crop & Aspect Ratio",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Drag handles on the canvas • Output: ${croppedWidth}×${croppedHeight} px",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(
            onClick = {
                onCommit(
                    editState.copy(
                        cropLeft = 0f,
                        cropTop = 0f,
                        cropRight = 1f,
                        cropBottom = 1f,
                        cropRatio = GraphicsCropRatio.FREE
                    )
                )
            },
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("graphics_crop_reset_button")
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Reset")
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GraphicsCropRatio.entries.forEach { preset ->
            val selected = editState.cropRatio == preset
            FilterChip(
                selected = selected,
                onClick = {
                    if (preset.ratio == null) {
                        onCommit(editState.copy(cropRatio = preset))
                    } else {
                        val (l, t, r, b) = fitCenteredRatioRect(
                            imageWidth = max(1, croppedWidth).toFloat() / max(0.05f, editState.cropRight - editState.cropLeft),
                            imageHeight = max(1, croppedHeight).toFloat() / max(0.05f, editState.cropBottom - editState.cropTop),
                            targetRatio = preset.ratio
                        )
                        onCommit(
                            editState.copy(
                                cropRatio = preset,
                                cropLeft = l,
                                cropTop = t,
                                cropRight = r,
                                cropBottom = b
                            )
                        )
                    }
                },
                label = { Text(preset.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("graphics_crop_ratio_${preset.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun TransformToolPanel(
    editState: GraphicsEditState,
    onCommit: (GraphicsEditState) -> Unit
) {
    Text(
        text = "Rotate & Flip",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface
    )
    Text(
        text = "Current angle: ${editState.rotationDegrees}° • Flip H: ${if (editState.flipHorizontal) "On" else "Off"} • Flip V: ${if (editState.flipVertical) "On" else "Off"}",
        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = {
                val next = ((editState.rotationDegrees - 90) % 360 + 360) % 360
                onCommit(editState.copy(rotationDegrees = next))
            },
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("graphics_rotate_left_button")
        ) {
            Text("↺ 90°", fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        OutlinedButton(
            onClick = {
                val next = (editState.rotationDegrees + 90) % 360
                onCommit(editState.copy(rotationDegrees = next))
            },
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("graphics_rotate_right_button")
        ) {
            Text("↻ 90°", fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        OutlinedButton(
            onClick = {
                val next = (editState.rotationDegrees + 180) % 360
                onCommit(editState.copy(rotationDegrees = next))
            },
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("graphics_rotate_180_button")
        ) {
            Text("180°", fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val hColor = if (editState.flipHorizontal) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        val vColor = if (editState.flipVertical) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        FilledTonalButton(
            onClick = { onCommit(editState.copy(flipHorizontal = !editState.flipHorizontal)) },
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = hColor),
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("graphics_flip_horizontal_button")
        ) {
            Text("⇄ Flip Horizontal", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FilledTonalButton(
            onClick = { onCommit(editState.copy(flipVertical = !editState.flipVertical)) },
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = vColor),
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("graphics_flip_vertical_button")
        ) {
            Text("⇅ Flip Vertical", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ResizeToolPanel(
    editState: GraphicsEditState,
    croppedWidth: Int,
    croppedHeight: Int,
    finalWidth: Int,
    finalHeight: Int,
    onCommit: (GraphicsEditState) -> Unit
) {
    var widthInput by remember(editState.resizeWidth, editState.hasCustomResize, croppedWidth) {
        mutableStateOf(
            if (editState.hasCustomResize) editState.resizeWidth.toString() else croppedWidth.toString()
        )
    }
    var heightInput by remember(editState.resizeHeight, editState.hasCustomResize, croppedHeight) {
        mutableStateOf(
            if (editState.hasCustomResize) editState.resizeHeight.toString() else croppedHeight.toString()
        )
    }
    val safeRatio = max(1, croppedWidth).toFloat() / max(1, croppedHeight).toFloat()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Resize Image (Max 4096px)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Output: ${finalWidth}×${finalHeight} px",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
                color = MaterialTheme.colorScheme.primary
            )
        }
        if (editState.hasCustomResize) {
            TextButton(
                onClick = {
                    onCommit(
                        editState.copy(
                            hasCustomResize = false,
                            resizeWidth = croppedWidth,
                            resizeHeight = croppedHeight,
                            resizePercent = 100
                        )
                    )
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("graphics_resize_reset_button")
            ) {
                Text("Original")
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            GraphicsResizeMode.DIMENSIONS to "Pixels (W×H)",
            GraphicsResizeMode.PERCENTAGE to "Percent (%)",
            GraphicsResizeMode.MAX_DIMENSION to "Max Edge"
        ).forEach { (mode, label) ->
            val selected = editState.resizeMode == mode
            FilterChip(
                selected = selected,
                onClick = {
                    onCommit(editState.copy(resizeMode = mode, hasCustomResize = true))
                },
                label = { Text(label) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("graphics_resize_mode_${mode.name.lowercase()}")
            )
        }
    }

    when (editState.resizeMode) {
        GraphicsResizeMode.DIMENSIONS -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = widthInput,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(4)
                        widthInput = digits
                        val w = digits.toIntOrNull()?.coerceIn(16, 4096)
                        if (w != null && editState.lockAspectRatio) {
                            val h = (w / safeRatio).roundToInt().coerceIn(16, 4096)
                            heightInput = h.toString()
                        }
                    },
                    label = { Text("Width (px)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("graphics_resize_width_input")
                )
                OutlinedTextField(
                    value = heightInput,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(4)
                        heightInput = digits
                        val h = digits.toIntOrNull()?.coerceIn(16, 4096)
                        if (h != null && editState.lockAspectRatio) {
                            val w = (h * safeRatio).roundToInt().coerceIn(16, 4096)
                            widthInput = w.toString()
                        }
                    },
                    label = { Text("Height (px)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("graphics_resize_height_input")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = editState.lockAspectRatio,
                        onCheckedChange = { locked ->
                            onCommit(editState.copy(lockAspectRatio = locked))
                        },
                        modifier = Modifier.testTag("graphics_resize_lock_ratio_switch")
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Lock aspect ratio", style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        val w = (widthInput.toIntOrNull() ?: croppedWidth).coerceIn(16, 4096)
                        val h = if (editState.lockAspectRatio) {
                            (w / safeRatio).roundToInt().coerceIn(16, 4096)
                        } else {
                            (heightInput.toIntOrNull() ?: croppedHeight).coerceIn(16, 4096)
                        }
                        onCommit(
                            editState.copy(
                                resizeMode = GraphicsResizeMode.DIMENSIONS,
                                resizeWidth = w,
                                resizeHeight = h,
                                hasCustomResize = true
                            )
                        )
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("graphics_resize_apply_button")
                ) {
                    Text("Apply")
                }
            }
        }
        GraphicsResizeMode.PERCENTAGE -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(25, 50, 75, 100, 125, 150, 200).forEach { pct ->
                    val selected = editState.resizePercent == pct && editState.hasCustomResize
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onCommit(
                                editState.copy(
                                    resizeMode = GraphicsResizeMode.PERCENTAGE,
                                    resizePercent = pct,
                                    hasCustomResize = true
                                )
                            )
                        },
                        label = { Text("$pct%") },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
        }
        GraphicsResizeMode.MAX_DIMENSION -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(512, 1024, 1536, 2048, 3072, 4096).forEach { maxPx ->
                    val selected = editState.resizeMaxDimension == maxPx && editState.hasCustomResize
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onCommit(
                                editState.copy(
                                    resizeMode = GraphicsResizeMode.MAX_DIMENSION,
                                    resizeMaxDimension = maxPx,
                                    hasCustomResize = true
                                )
                            )
                        },
                        label = { Text("${maxPx}px") },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AdjustmentsToolPanel(
    editState: GraphicsEditState,
    onLiveChange: (GraphicsEditState) -> Unit,
    onCommit: (GraphicsEditState) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Color & Clarity Adjustments",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        TextButton(
            onClick = {
                onCommit(editState.copy(brightness = 0f, contrast = 1f, saturation = 1f, sharpness = 0f))
            },
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("graphics_adjust_reset_button")
        ) {
            Text("Reset")
        }
    }

    GraphicsSliderRow(
        label = "Brightness",
        valueText = "${if (editState.brightness >= 0f) "+" else ""}${editState.brightness.roundToInt()}",
        value = editState.brightness,
        valueRange = -100f..100f,
        testTag = "graphics_slider_brightness",
        onValueChange = { onLiveChange(editState.copy(brightness = it)) },
        onValueChangeFinished = { onCommit(editState) }
    )
    GraphicsSliderRow(
        label = "Contrast",
        valueText = String.format(java.util.Locale.US, "%.2fx", editState.contrast),
        value = editState.contrast,
        valueRange = 0.5f..2.0f,
        testTag = "graphics_slider_contrast",
        onValueChange = { onLiveChange(editState.copy(contrast = it)) },
        onValueChangeFinished = { onCommit(editState) }
    )
    GraphicsSliderRow(
        label = "Saturation",
        valueText = String.format(java.util.Locale.US, "%.2fx", editState.saturation),
        value = editState.saturation,
        valueRange = 0f..2.0f,
        testTag = "graphics_slider_saturation",
        onValueChange = { onLiveChange(editState.copy(saturation = it)) },
        onValueChangeFinished = { onCommit(editState) }
    )
    GraphicsSliderRow(
        label = "Sharpness",
        valueText = "${(editState.sharpness * 100).roundToInt()}%",
        value = editState.sharpness,
        valueRange = 0f..1.0f,
        testTag = "graphics_slider_sharpness",
        onValueChange = { onLiveChange(editState.copy(sharpness = it)) },
        onValueChangeFinished = { onCommit(editState) }
    )
}

@Composable
private fun FiltersToolPanel(
    editState: GraphicsEditState,
    onLiveChange: (GraphicsEditState) -> Unit,
    onCommit: (GraphicsEditState) -> Unit
) {
    Text(
        text = "Creative Filters",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GraphicsFilterType.entries.forEach { filter ->
            val selected = editState.filter == filter
            FilterChip(
                selected = selected,
                onClick = { onCommit(editState.copy(filter = filter)) },
                label = { Text(filter.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("graphics_filter_${filter.name.lowercase()}")
            )
        }
    }

    if (editState.filter != GraphicsFilterType.NONE) {
        GraphicsSliderRow(
            label = "Filter Strength",
            valueText = "${(editState.filterIntensity * 100).roundToInt()}%",
            value = editState.filterIntensity,
            valueRange = 0f..1f,
            testTag = "graphics_slider_filter_intensity",
            onValueChange = { onLiveChange(editState.copy(filterIntensity = it)) },
            onValueChangeFinished = { onCommit(editState) }
        )
    }
}

@Composable
private fun WatermarkToolPanel(
    editState: GraphicsEditState,
    onLiveChange: (GraphicsEditState) -> Unit,
    onCommit: (GraphicsEditState) -> Unit
) {
    Text(
        text = "Text / Watermark Overlay",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface
    )
    Text(
        text = "Type your mark below and drag directly on the preview canvas to fine-tune position.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    OutlinedTextField(
        value = editState.watermarkText,
        onValueChange = { onLiveChange(editState.copy(watermarkText = it.take(64))) },
        label = { Text("Watermark text (e.g. © Prof Eddie)") },
        singleLine = true,
        trailingIcon = {
            if (editState.watermarkText.isNotEmpty()) {
                TextButton(onClick = { onCommit(editState.copy(watermarkText = "")) }) {
                    Text("Clear")
                }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("graphics_watermark_input")
    )

    Text(
        text = "Quick Position",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GraphicsWatermarkPreset.entries.filter { it != GraphicsWatermarkPreset.CUSTOM }.forEach { preset ->
            val selected = editState.watermarkPreset == preset
            FilterChip(
                selected = selected,
                onClick = {
                    onCommit(
                        editState.copy(
                            watermarkPreset = preset,
                            watermarkNormX = preset.normX,
                            watermarkNormY = preset.normY
                        )
                    )
                },
                label = { Text(preset.label) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("graphics_watermark_preset_${preset.name.lowercase()}")
            )
        }
    }

    GraphicsSliderRow(
        label = "Opacity",
        valueText = "${(editState.watermarkOpacity * 100).roundToInt()}%",
        value = editState.watermarkOpacity,
        valueRange = 0.1f..1.0f,
        testTag = "graphics_slider_watermark_opacity",
        onValueChange = { onLiveChange(editState.copy(watermarkOpacity = it)) },
        onValueChangeFinished = { onCommit(editState) }
    )
    GraphicsSliderRow(
        label = "Text Size",
        valueText = "${editState.watermarkSizeSp.roundToInt()} sp",
        value = editState.watermarkSizeSp,
        valueRange = 14f..72f,
        testTag = "graphics_slider_watermark_size",
        onValueChange = { onLiveChange(editState.copy(watermarkSizeSp = it)) },
        onValueChangeFinished = { onCommit(editState) }
    )

    ColorSwatchStrip(
        label = "Text Color",
        selectedArgb = editState.watermarkColorArgb,
        includeTransparent = false,
        onSelectColor = { color ->
            if (color != null) onCommit(editState.copy(watermarkColorArgb = color))
        }
    )
}

@Composable
private fun FrameAndBgToolPanel(
    editState: GraphicsEditState,
    onLiveChange: (GraphicsEditState) -> Unit,
    onCommit: (GraphicsEditState) -> Unit
) {
    Text(
        text = "Border Frame & Solid Background",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface
    )

    GraphicsSliderRow(
        label = "Border Thickness",
        valueText = "${editState.borderWidthPx} px",
        value = editState.borderWidthPx.toFloat(),
        valueRange = 0f..80f,
        testTag = "graphics_slider_border_width",
        onValueChange = { onLiveChange(editState.copy(borderWidthPx = it.roundToInt())) },
        onValueChangeFinished = { onCommit(editState) }
    )

    ColorSwatchStrip(
        label = "Border Color",
        selectedArgb = editState.borderColorArgb,
        includeTransparent = false,
        onSelectColor = { color ->
            if (color != null) onCommit(editState.copy(borderColorArgb = color))
        }
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

    ColorSwatchStrip(
        label = "Background Fill (for Transparent Alpha)",
        selectedArgb = editState.backgroundColorArgb,
        includeTransparent = true,
        onSelectColor = { color ->
            onCommit(editState.copy(backgroundColorArgb = color))
        }
    )
}

@Composable
private fun ExportToolPanel(
    editState: GraphicsEditState,
    finalWidth: Int,
    finalHeight: Int,
    estimatedExportSizeText: String,
    isExporting: Boolean,
    strings: AppStrings,
    onCommit: (GraphicsEditState) -> Unit,
    onSaveToGallery: () -> Unit,
    onShareImage: () -> Unit,
    onSendToImageStudio: () -> Unit,
    onSendToVision: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Convert, Compress & Export",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${finalWidth}×${finalHeight} px • ${editState.exportFormat.label} • Est. $estimatedExportSizeText",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GraphicsExportFormat.entries.forEach { fmt ->
            val selected = editState.exportFormat == fmt
            FilterChip(
                selected = selected,
                onClick = { onCommit(editState.copy(exportFormat = fmt)) },
                label = { Text(fmt.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("graphics_export_format_${fmt.name.lowercase()}")
            )
        }
    }

    if (editState.exportFormat.supportsQuality) {
        GraphicsSliderRow(
            label = "Compression Quality",
            valueText = "${editState.exportQuality}%",
            value = editState.exportQuality.toFloat(),
            valueRange = 10f..100f,
            testTag = "graphics_slider_export_quality",
            onValueChange = { onCommit(editState.copy(exportQuality = it.roundToInt())) },
            onValueChangeFinished = { onCommit(editState) }
        )
    } else {
        Text(
            text = "PNG uses lossless compression (100% quality & preserves transparency).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onSaveToGallery,
            enabled = !isExporting,
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("graphics_export_save_gallery_button")
        ) {
            Text(
                text = if (isExporting) "Saving..." else strings.graphicsSaveGallery,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Bold
            )
        }
        FilledTonalButton(
            onClick = onShareImage,
            enabled = !isExporting,
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("graphics_export_share_button")
        ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = strings.graphicsShareImage,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = onSendToImageStudio,
            enabled = !isExporting,
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("graphics_export_to_image_studio_button")
        ) {
            Text(
                text = strings.graphicsSendToImageStudio,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        OutlinedButton(
            onClick = onSendToVision,
            enabled = !isExporting,
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("graphics_export_to_vision_button")
        ) {
            Text(
                text = strings.graphicsSendToVision,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GraphicsSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    testTag: String,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun ColorSwatchStrip(
    label: String,
    selectedArgb: Int?,
    includeTransparent: Boolean,
    onSelectColor: (Int?) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (includeTransparent) {
                val isSelected = selectedArgb == null
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelectColor(null) }
                        .testTag("graphics_bg_transparent"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF2B2B2B) else Color(0xFFECEFF4))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("∅", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            GraphicsColorPalette.swatchColors.forEach { (name, argb) ->
                val isSelected = selectedArgb == argb
                val composeColor = Color(argb)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelectColor(argb) }
                        .testTag("graphics_color_${name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(composeColor)
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = name,
                                tint = if (composeColor.luminance() > 0.55f) Color.Black else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class QuadFloat(val l: Float, val t: Float, val r: Float, val b: Float)

private fun fitCenteredRatioRect(
    imageWidth: Float,
    imageHeight: Float,
    targetRatio: Float
): QuadFloat {
    val imgRatio = imageWidth.coerceAtLeast(1f) / imageHeight.coerceAtLeast(1f)
    return if (imgRatio > targetRatio) {
        val normW = (targetRatio / imgRatio).coerceIn(0.1f, 1f)
        val margin = (1f - normW) / 2f
        QuadFloat(margin, 0f, 1f - margin, 1f)
    } else {
        val normH = (imgRatio / targetRatio).coerceIn(0.1f, 1f)
        val margin = (1f - normH) / 2f
        QuadFloat(0f, margin, 1f, 1f - margin)
    }
}

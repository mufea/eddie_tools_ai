package com.example.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.db.GeneratedImageEntity

data class LumaKeyframeInput(
    val imageUrl: String = "",
    val frameIndexText: String = "0"
)

@Composable
fun LumaRayEngineParametersCard(
    isImageToVideo: Boolean = false,
    useKeyframes: Boolean = false,
    onUseKeyframesChange: (Boolean) -> Unit = {},
    endImageUrl: String = "",
    onEndImageUrlChange: (String) -> Unit = {},
    onUploadEndImage: () -> Unit = {},
    keyframes: List<LumaKeyframeInput> = emptyList(),
    onAddKeyframe: () -> Unit = {},
    onUpdateKeyframeUrl: (Int, String) -> Unit = { _, _ -> },
    onUpdateKeyframeIndex: (Int, String) -> Unit = { _, _ -> },
    onUploadKeyframeImage: (Int) -> Unit = {},
    onRemoveKeyframe: (Int) -> Unit = {},
    availableImages: List<GeneratedImageEntity> = emptyList(),
    loop: Boolean,
    onLoopChange: (Boolean) -> Unit,
    hdr: Boolean,
    onHdrChange: (Boolean) -> Unit,
    exrExport: Boolean,
    onExrExportChange: (Boolean) -> Unit,
    enableSafetyChecker: Boolean = true,
    onEnableSafetyCheckerChange: (Boolean) -> Unit = {},
    selectedResolution: String,
    onResolutionChange: (String) -> Unit,
    selectedDuration: String,
    onDurationChange: (String) -> Unit
) {
    val is10s = selectedDuration.contains("10")
    val maxFrameIndex = if (is10s) 240 else 120
    val hasEndFrame = isImageToVideo && !useKeyframes && endImageUrl.isNotBlank()
    val isLoopAllowed = !hdr && (!isImageToVideo || (!useKeyframes && !hasEndFrame))

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Build,
                contentDescription = "Luma Ray Parameters",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Luma Ray 3.2 Advanced Parameters",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (isImageToVideo) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Anchoring Mode",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Provide either First/End Frame (image_url + optional end_image_url) or Multi-Keyframe guide frames (keyframes). The two anchoring modes are mutually exclusive.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val modes = listOf(
                        false to "Start / End Frame",
                        true to "Multi-Keyframe (10s)"
                    )
                    modes.forEach { (isKfMode, label) ->
                        val isSelected = useKeyframes == isKfMode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .testTag(if (isKfMode) "luma_mode_keyframes" else "luma_mode_single")
                                .clickable {
                                    onUseKeyframesChange(isKfMode)
                                    if (isKfMode) {
                                        onLoopChange(false)
                                        onEndImageUrlChange("")
                                    } else {
                                        onDurationChange("5s")
                                    }
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isKfMode) "1–64 frames · unlocks 10s & HDR" else "image_url + end_image_url · 5s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (!useKeyframes) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Last Frame Image (end_image_url · Optional)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Optional URL of an image used as the last frame. When set, the model interpolates between image_url and end_image_url (disables seamless loop).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = endImageUrl,
                            onValueChange = { url ->
                                onEndImageUrlChange(url)
                                if (url.isNotBlank() && loop) {
                                    onLoopChange(false)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("luma_end_image_url_input"),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            placeholder = { Text("https://example.com/end.png", style = MaterialTheme.typography.bodyMedium) },
                            trailingIcon = {
                                if (endImageUrl.isNotBlank()) {
                                    IconButton(onClick = { onEndImageUrlChange("") }) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear end image"
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedButton(
                            onClick = onUploadEndImage,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("luma_upload_end_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Upload End Frame Image",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Upload")
                        }
                    }

                    if (availableImages.isNotEmpty()) {
                        Text(
                            text = "Or pick from your images:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableImages.take(12).forEach { img ->
                                val selected = endImageUrl == img.imageUrl
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            if (selected) {
                                                onEndImageUrlChange("")
                                            } else {
                                                onEndImageUrlChange(img.imageUrl)
                                                if (loop) onLoopChange(false)
                                            }
                                        }
                                ) {
                                    AsyncImage(
                                        model = img.imageUrl,
                                        contentDescription = img.prompt,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop,
                                        error = painterResource(id = android.R.drawable.ic_menu_gallery)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Multi-Keyframes (${keyframes.size}/64)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Frame range: 0–$maxFrameIndex (${if (is10s) "10s" else "5s"} @ 24fps)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "Pin 1–64 guide frames at unique non-negative frame positions. Unlocks 10s duration and HDR; mutually exclusive with image_url, end_image_url, and loop.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val parsedIndexes = keyframes.map { it.frameIndexText.trim().toIntOrNull() }
                    keyframes.forEachIndexed { idx, kf ->
                        val parsedIdx = parsedIndexes[idx]
                        val isDuplicate = parsedIdx != null && parsedIndexes.count { it == parsedIdx } > 1
                        val isOutOfRange = parsedIdx == null || parsedIdx < 0 || parsedIdx > maxFrameIndex

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (kf.imageUrl.isBlank() || isDuplicate || isOutOfRange) {
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Keyframe #${idx + 1}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (keyframes.size > 1) {
                                        IconButton(
                                            onClick = { onRemoveKeyframe(idx) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Remove keyframe ${idx + 1}",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (kf.imageUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = kf.imageUrl,
                                            contentDescription = "Keyframe ${idx + 1}",
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Crop,
                                            error = painterResource(id = android.R.drawable.ic_menu_gallery)
                                        )
                                    }
                                    OutlinedTextField(
                                        value = kf.imageUrl,
                                        onValueChange = { onUpdateKeyframeUrl(idx, it) },
                                        modifier = Modifier.weight(1f),
                                        label = { Text("Image URL") },
                                        placeholder = { Text("https://...") },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodySmall,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    OutlinedButton(
                                        onClick = { onUploadKeyframeImage(idx) },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Text("Upload", style = MaterialTheme.typography.labelMedium)
                                    }
                                }

                                OutlinedTextField(
                                    value = kf.frameIndexText,
                                    onValueChange = { raw ->
                                        if (raw.all { it.isDigit() } && raw.length <= 4) {
                                            onUpdateKeyframeIndex(idx, raw)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Frame Index (0–$maxFrameIndex)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    isError = isDuplicate || isOutOfRange,
                                    supportingText = {
                                        when {
                                            parsedIdx == null -> Text("Enter an integer frame index (0–$maxFrameIndex)")
                                            parsedIdx < 0 || parsedIdx > maxFrameIndex -> Text("Must be between 0 and $maxFrameIndex for current duration")
                                            isDuplicate -> Text("Frame index must be unique across all keyframes")
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                )

                                if (availableImages.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        availableImages.take(10).forEach { img ->
                                            val isPicked = kf.imageUrl == img.imageUrl
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .border(
                                                        width = if (isPicked) 2.dp else 1.dp,
                                                        color = if (isPicked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                                        shape = RoundedCornerShape(6.dp)
                                                    )
                                                    .clickable { onUpdateKeyframeUrl(idx, img.imageUrl) }
                                            ) {
                                                AsyncImage(
                                                    model = img.imageUrl,
                                                    contentDescription = img.prompt,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop,
                                                    error = painterResource(id = android.R.drawable.ic_menu_gallery)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onAddKeyframe,
                        enabled = keyframes.size < 64,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("luma_add_keyframe_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Keyframe",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Keyframe (${keyframes.size}/64)")
                    }
                }
            }
        }

        // Loop switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "Seamless Loop",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isImageToVideo) {
                        "Generate a seamless loop. Only valid for standard-dynamic-range generations without an end frame or keyframes."
                    } else {
                        "Generate a seamless loop. Only valid for 5s, standard-dynamic-range (HDR off) generations without an end frame."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = loop && isLoopAllowed,
                enabled = !isImageToVideo || (!useKeyframes && !hasEndFrame),
                onCheckedChange = { isChecked ->
                    onLoopChange(isChecked)
                    if (isChecked) {
                        onDurationChange("5s")
                        onHdrChange(false)
                        onExrExportChange(false)
                    }
                }
            )
        }

        // HDR switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "HDR (High Dynamic Range)",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isImageToVideo && useKeyframes) {
                        "Generate an HDR-encoded MP4. Requires HDR access on the account and 720p or 1080p resolution; not supported with loop."
                    } else {
                        "Generate an HDR-encoded MP4. Requires HDR access on the account and a resolution of 720p or 1080p; not supported with loop."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = hdr,
                onCheckedChange = { isChecked ->
                    onHdrChange(isChecked)
                    if (isChecked) {
                        onLoopChange(false)
                        if (!isImageToVideo || !useKeyframes) {
                            onDurationChange("5s")
                        }
                        if (selectedResolution == "540p") {
                            onResolutionChange("720p")
                        }
                    } else {
                        onExrExportChange(false)
                    }
                }
            )
        }

        // EXR Export switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "Export EXR File",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Also export an EXR file alongside the MP4. Requires hdr=true and HDR access.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = exrExport,
                onCheckedChange = { isChecked ->
                    onExrExportChange(isChecked)
                    if (isChecked) {
                        onHdrChange(true)
                        onLoopChange(false)
                        if (!isImageToVideo || !useKeyframes) {
                            onDurationChange("5s")
                        }
                        if (selectedResolution == "540p") {
                            onResolutionChange("720p")
                        }
                    }
                }
            )
        }

        // Enable Safety Checker switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "Enable Safety Checker",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Authorized callers may set false to request relaxed screening. Default value: true.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = enableSafetyChecker,
                onCheckedChange = onEnableSafetyCheckerChange,
                modifier = Modifier.testTag("luma_safety_checker_switch")
            )
        }
    }
}

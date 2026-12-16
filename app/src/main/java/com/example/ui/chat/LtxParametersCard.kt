package com.example.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ThemedDropdownDefaults
import java.util.Locale

data class LtxLoraInput(
    val path: String = "",
    val scale: Float = 1.0f,
    val transformer: String = "both"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LtxParametersCard(
    selectedVideoModel: String,
    fps: Int,
    onFpsChange: (Int) -> Unit,
    cameraMotion: String,
    onCameraMotionChange: (String) -> Unit,
    numFrames: Int,
    onNumFramesChange: (Int) -> Unit,
    seedText: String,
    onSeedTextChange: (String) -> Unit,
    enableSafetyChecker: Boolean,
    onEnableSafetyCheckerChange: (Boolean) -> Unit,
    loras: List<LtxLoraInput>,
    onAddLora: () -> Unit,
    onUpdateLoraPath: (Int, String) -> Unit,
    onUpdateLoraScale: (Int, Float) -> Unit,
    onUpdateLoraTransformer: (Int, String) -> Unit,
    onRemoveLora: (Int) -> Unit
) {
    val mLower = selectedVideoModel.lowercase().trim()
    val isLtx25 = mLower.contains("ltx-2.5")
    val isLtx25Fast = mLower.contains("ltx-2.5/text-to-video/fast")
    val isLtx23_22b = mLower.contains("ltx-2.3-22b")
    val isLtx23Quality = mLower.contains("ltx-2.3-quality")
    val isLoraModel = mLower.endsWith("/lora")

    val headerTitle = when {
        isLtx25Fast -> "LTX 2.5 Fast Parameters"
        isLtx25 -> "LTX 2.5 Pro Parameters"
        isLtx23Quality && isLoraModel -> "LTX 2.3 LoRA Parameters"
        isLtx23Quality -> "LTX 2.3 Parameters"
        mLower.contains("distilled") && isLoraModel -> "LTX 2.3 22B Distilled LoRA Parameters"
        mLower.contains("distilled") -> "LTX 2.3 22B Distilled Parameters"
        else -> "LTX 2.3 22B LoRA Parameters"
    }

    val fpsOptions = when {
        isLtx25Fast || isLtx23Quality -> listOf(24, 25, 48, 50)
        isLtx25 -> listOf(24, 25, 50)
        else -> listOf(24, 25, 48)
    }

    val cameraMotions = listOf(
        "none" to "None (Prompt-Driven)",
        "dolly_in" to "Dolly In",
        "dolly_out" to "Dolly Out",
        "dolly_left" to "Dolly Left",
        "dolly_right" to "Dolly Right",
        "jib_up" to "Jib Up",
        "jib_down" to "Jib Down",
        "static" to "Static (Locked Tripod)",
        "focus_shift" to "Focus Shift"
    )
    var cameraDropdownExpanded by remember { mutableStateOf(false) }
    val selectedCameraLabel = cameraMotions.firstOrNull { it.first == cameraMotion }?.second
        ?: "None (Prompt-Driven)"

    var fpsDropdownExpanded by remember { mutableStateOf(false) }
    val framePresets = listOf(49, 97, 121, 161, 241)
    var framesDropdownExpanded by remember { mutableStateOf(false) }

    val transformerChoices = listOf("both", "high", "low")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Build,
                    contentDescription = headerTitle,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // 1. Frame Rate (FPS)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Frame Rate (FPS)",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                ExposedDropdownMenuBox(
                    expanded = fpsDropdownExpanded,
                    onExpandedChange = { fpsDropdownExpanded = !fpsDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = "$fps FPS",
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = fpsDropdownExpanded)
                        },
                        colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                        shape = ThemedDropdownDefaults.AnchorShape,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .testTag("ltx_fps_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = fpsDropdownExpanded,
                        onDismissRequest = { fpsDropdownExpanded = false },
                        shape = ThemedDropdownDefaults.MenuShape,
                        containerColor = ThemedDropdownDefaults.containerColor(),
                        tonalElevation = 0.dp,
                        shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                        border = ThemedDropdownDefaults.border()
                    ) {
                        fpsOptions.forEach { optionFps ->
                            val isSelected = fps == optionFps
                            DropdownMenuItem(
                                modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                    .testTag("ltx_fps_option_$optionFps"),
                                colors = ThemedDropdownDefaults.itemColors(isSelected),
                                text = {
                                    Text(
                                        text = "$optionFps FPS",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    )
                                },
                                onClick = {
                                    onFpsChange(optionFps)
                                    fpsDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // 2. LTX 2.5 Camera Motion Preset
            if (isLtx25) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Camera Motion (Optional)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Applies deterministic cinematic camera movement alongside your prompt.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ExposedDropdownMenuBox(
                        expanded = cameraDropdownExpanded,
                        onExpandedChange = { cameraDropdownExpanded = !cameraDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedCameraLabel,
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = cameraDropdownExpanded)
                            },
                            colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                            shape = ThemedDropdownDefaults.AnchorShape,
                            textStyle = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                .testTag("ltx_camera_motion_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = cameraDropdownExpanded,
                            onDismissRequest = { cameraDropdownExpanded = false },
                            shape = ThemedDropdownDefaults.MenuShape,
                            containerColor = ThemedDropdownDefaults.containerColor(),
                            tonalElevation = 0.dp,
                            shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                            border = ThemedDropdownDefaults.border()
                        ) {
                            cameraMotions.forEach { (motionKey, motionLabel) ->
                                val isSelected = cameraMotion == motionKey
                                DropdownMenuItem(
                                    modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                        .testTag("ltx_camera_motion_$motionKey"),
                                    colors = ThemedDropdownDefaults.itemColors(isSelected),
                                    text = {
                                        Text(
                                            text = motionLabel,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        )
                                    },
                                    onClick = {
                                        onCameraMotionChange(motionKey)
                                        cameraDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 3. LTX 2.3 22B Num Frames
            if (isLtx23_22b) {
                val approxDurationSec = String.format(Locale.US, "%.1f", numFrames.toDouble() / fps.coerceAtLeast(1))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Frame Count (num_frames)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Controls total frames rendered (~${approxDurationSec}s at $fps FPS).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ExposedDropdownMenuBox(
                        expanded = framesDropdownExpanded,
                        onExpandedChange = { framesDropdownExpanded = !framesDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = "$numFrames frames (~${approxDurationSec}s)",
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = framesDropdownExpanded)
                            },
                            colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                            shape = ThemedDropdownDefaults.AnchorShape,
                            textStyle = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                .testTag("ltx_num_frames_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = framesDropdownExpanded,
                            onDismissRequest = { framesDropdownExpanded = false },
                            shape = ThemedDropdownDefaults.MenuShape,
                            containerColor = ThemedDropdownDefaults.containerColor(),
                            tonalElevation = 0.dp,
                            shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                            border = ThemedDropdownDefaults.border()
                        ) {
                            framePresets.forEach { presetFrames ->
                                val presetSec = String.format(Locale.US, "%.1f", presetFrames.toDouble() / fps.coerceAtLeast(1))
                                val isSelected = numFrames == presetFrames
                                DropdownMenuItem(
                                    modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                        .testTag("ltx_num_frames_option_$presetFrames"),
                                    colors = ThemedDropdownDefaults.itemColors(isSelected),
                                    text = {
                                        Text(
                                            text = "$presetFrames frames (~${presetSec}s)",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        )
                                    },
                                    onClick = {
                                        onNumFramesChange(presetFrames)
                                        framesDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 4. Seed & Safety Checker (for LTX 2.3 models)
            if (isLtx23Quality || isLtx23_22b) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Seed (Optional)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedTextField(
                        value = seedText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.all { it.isDigit() }) {
                                onSeedTextChange(input)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ltx_seed_input"),
                        placeholder = { Text("Random (leave blank)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        trailingIcon = {
                            if (seedText.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSeedTextChange("") },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("ltx_clear_seed_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear Seed"
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        textStyle = MaterialTheme.typography.bodyMedium
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = "Safety Checker",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Moderate generated inputs and outputs (default: enabled).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = enableSafetyChecker,
                        onCheckedChange = onEnableSafetyCheckerChange,
                        modifier = Modifier.testTag("ltx_safety_checker_switch")
                    )
                }
            }

            // 5. LoRA Adapters (for /lora variants)
            if (isLoraModel) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Text(
                                text = "LoRA Adapters (Optional, max 3)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Attach custom .safetensors LoRA URLs with scale and transformer target.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onAddLora,
                            enabled = loras.size < 3,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("ltx_add_lora_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add LTX LoRA Adapter",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Add LoRA",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    if (loras.isEmpty()) {
                        Text(
                            text = "No LoRA adapters configured. Tap \"Add LoRA\" to supply adapter weights.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        loras.forEachIndexed { index, lora ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "LoRA #${index + 1}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(
                                        onClick = { onRemoveLora(index) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("ltx_remove_lora_$index")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove LoRA #${index + 1}"
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = lora.path,
                                    onValueChange = { onUpdateLoraPath(index, it) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("ltx_lora_path_$index"),
                                    label = { Text("Weights URL (.safetensors)") },
                                    placeholder = { Text("https://example.com/lora.safetensors") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    textStyle = MaterialTheme.typography.bodyMedium
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Scale",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.2f", lora.scale),
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = lora.scale.coerceIn(0f, 2f),
                                        onValueChange = { onUpdateLoraScale(index, it) },
                                        valueRange = 0f..2f,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ltx_lora_scale_$index")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Target:",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    transformerChoices.forEach { target ->
                                        val selected = lora.transformer == target
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onUpdateLoraTransformer(index, target) },
                                            label = { Text(target.replaceFirstChar { it.uppercase() }) },
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("ltx_lora_transformer_${index}_$target")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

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

data class MinimaxLoraInput(
    val path: String = "",
    val scale: Float = 1.0f
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiniMaxH3ParametersCard(
    isImageToVideo: Boolean = false,
    endImageUrl: String = "",
    onEndImageUrlChange: (String) -> Unit = {},
    onUploadEndImage: () -> Unit = {},
    isLoraModel: Boolean = false,
    loras: List<MinimaxLoraInput> = emptyList(),
    onAddLora: () -> Unit = {},
    onUpdateLoraPath: (Int, String) -> Unit = { _, _ -> },
    onUpdateLoraScale: (Int, Float) -> Unit = { _, _ -> },
    onRemoveLora: (Int) -> Unit = {},
    promptExpansionMode: String,
    onPromptExpansionModeChange: (String) -> Unit,
    seedText: String,
    onSeedTextChange: (String) -> Unit,
    enableSafetyChecker: Boolean,
    onEnableSafetyCheckerChange: (Boolean) -> Unit,
    syncMode: Boolean,
    onSyncModeChange: (Boolean) -> Unit,
    targetAudioUrl: String,
    onTargetAudioUrlChange: (String) -> Unit,
    onUploadTargetAudio: () -> Unit
) {
    val expansionModes = listOf(
        "balanced" to "Balanced (Default) — picks effort per request",
        "fast" to "Fast — ~1s prompt rewriting",
        "quality" to "Quality — up to ~30s for a richer prompt",
        "disabled" to "Disabled — skips prompt expansion"
    )
    var expansionDropdownExpanded by remember { mutableStateOf(false) }
    val selectedExpansionLabel = expansionModes.firstOrNull { it.first == promptExpansionMode }?.second
        ?: "Balanced (Default) — picks effort per request"

    val headerTitle = when {
        isImageToVideo && isLoraModel -> "MiniMax H3 LoRA Image-to-Video Parameters"
        isLoraModel -> "MiniMax H3 LoRA Parameters"
        isImageToVideo -> "MiniMax H3 Image-to-Video Parameters"
        else -> "MiniMax H3 Parameters"
    }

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

            // 1. Prompt Expansion Mode
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Prompt Expansion Mode",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Controls how much effort is spent rewriting your prompt before generation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ExposedDropdownMenuBox(
                    expanded = expansionDropdownExpanded,
                    onExpandedChange = { expansionDropdownExpanded = !expansionDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedExpansionLabel,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expansionDropdownExpanded)
                        },
                        colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                        shape = ThemedDropdownDefaults.AnchorShape,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .testTag("minimax_h3_prompt_expansion_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = expansionDropdownExpanded,
                        onDismissRequest = { expansionDropdownExpanded = false },
                        shape = ThemedDropdownDefaults.MenuShape,
                        containerColor = ThemedDropdownDefaults.containerColor(),
                        tonalElevation = 0.dp,
                        shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                        border = ThemedDropdownDefaults.border()
                    ) {
                        expansionModes.forEach { (modeKey, modeLabel) ->
                            val isSelected = promptExpansionMode == modeKey
                            DropdownMenuItem(
                                modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                    .testTag("minimax_h3_prompt_expansion_$modeKey"),
                                colors = ThemedDropdownDefaults.itemColors(isSelected),
                                text = {
                                    Text(
                                        text = modeLabel,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    )
                                },
                                onClick = {
                                    onPromptExpansionModeChange(modeKey)
                                    expansionDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // 2. Target Audio URL (Optional, >= 2s, max 15 MB)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            text = "Target Audio URL (Optional)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Audio clip (>= 2s, max 15 MB) to pin to the soundtrack. Accepts HTTP(S) URL or local audio (base64 data URI).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onUploadTargetAudio,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("minimax_h3_upload_audio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Upload Target Audio",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Audio",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                OutlinedTextField(
                    value = targetAudioUrl,
                    onValueChange = onTargetAudioUrlChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("minimax_h3_target_audio_input"),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    placeholder = {
                        Text(
                            text = "https://example.com/audio.mp3 or data:audio/...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    trailingIcon = {
                        if (targetAudioUrl.isNotBlank()) {
                            IconButton(
                                onClick = { onTargetAudioUrlChange("") },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("minimax_h3_clear_audio_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear Target Audio"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
                )
            }

            if (isImageToVideo) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                text = "End Image URL (Optional)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Optional last frame image. Can be provided alone for end-only keyframe generation (canvas follows this image).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onUploadEndImage,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("minimax_h3_upload_end_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Upload End Frame Image",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "End Frame",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = endImageUrl,
                        onValueChange = onEndImageUrlChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("minimax_h3_end_image_input"),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        placeholder = {
                            Text(
                                text = "https://example.com/end-frame.jpg",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        trailingIcon = {
                            if (endImageUrl.isNotBlank()) {
                                IconButton(
                                    onClick = { onEndImageUrlChange("") },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("minimax_h3_clear_end_image_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear End Image"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                    )
                }
            }

            // 3. Seed (Optional Integer)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Seed (Optional)",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Random seed for reproducibility. A random seed is selected when omitted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        .testTag("minimax_h3_seed_input"),
                    placeholder = { Text("Random (leave blank)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    trailingIcon = {
                        if (seedText.isNotEmpty()) {
                            IconButton(
                                onClick = { onSeedTextChange("") },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("minimax_h3_clear_seed_button")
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

            // 4. Enable Safety Checker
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
                        text = "If enabled, the safety checker moderates input and output (default: enabled).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enableSafetyChecker,
                    onCheckedChange = onEnableSafetyCheckerChange,
                    modifier = Modifier.testTag("minimax_h3_safety_checker_switch")
                )
            }

            // 5. Sync Mode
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
                        text = "Sync Mode (Base64 Output)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Return the generated video as base64 data instead of a CDN URL.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = syncMode,
                    onCheckedChange = onSyncModeChange,
                    modifier = Modifier.testTag("minimax_h3_sync_mode_switch")
                )
            }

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
                                text = "LoRA Adapters (Optional)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "List of LoRA adapters (.safetensors URL or path) to apply to the transformer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onAddLora,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("minimax_h3_add_lora_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add LoRA Adapter",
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
                            text = "No LoRA adapters added. Tap \"Add LoRA\" to specify adapter weights and scale.",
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
                                            .testTag("minimax_h3_remove_lora_$index")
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
                                        .testTag("minimax_h3_lora_path_$index"),
                                    label = { Text("Weights URL or Path") },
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
                                            text = String.format(java.util.Locale.US, "%.2f", lora.scale),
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
                                            .testTag("minimax_h3_lora_scale_$index")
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

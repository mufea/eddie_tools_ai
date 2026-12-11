package com.example.ui.video

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ThemedDropdownDefaults
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiVideoEditorParametersCard(
    params: AiVideoEditorParametersState,
    isSubscribed: Boolean,
    hasSourceVideo: Boolean,
    isLoading: Boolean,
    onParamsChange: (AiVideoEditorParametersState) -> Unit,
    onPreviewStabilityFrame: () -> Unit,
    modifier: Modifier = Modifier
) {
    val modelsForMode = remember(params.selectedMode) {
        AiVideoEditorCatalog.modelsForMode(params.selectedMode)
    }
    val selectedModelSpec = remember(params.selectedMode, params.selectedModelId) {
        AiVideoEditorCatalog.findModel(params.selectedMode, params.selectedModelId)
    }
    val estimatedCredits = remember(params) {
        AiVideoEditorPricing.estimateCredits(params)
    }

    var modelMenuExpanded by remember { mutableStateOf(false) }
    var stabilityModelExpanded by remember { mutableStateOf(false) }
    var showAdvancedSection by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + Live Credit Estimate
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "AI Video Parameters",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "~${estimatedCredits.roundToInt()} Cr",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // 1. Fal.ai Model Selector Dropdown
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Fal.ai Video Engine (${params.selectedMode.shortLabel})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        onClick = { if (!isLoading) modelMenuExpanded = true },
                        shape = ThemedDropdownDefaults.AnchorShape,
                        color = ThemedDropdownDefaults.containerColor(),
                        border = ThemedDropdownDefaults.border(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("ai_video_editor_model_dropdown")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = selectedModelSpec.displayName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (selectedModelSpec.isPro) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFFFFB100).copy(alpha = 0.2f),
                                            border = BorderStroke(0.75.dp, Color(0xFFFFB100))
                                        ) {
                                            Text(
                                                text = "PRO",
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                ),
                                                color = Color(0xFFD48200)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${selectedModelSpec.providerLabel} · ${selectedModelSpec.id}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Select Model",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = modelMenuExpanded,
                        onDismissRequest = { modelMenuExpanded = false },
                        shape = ThemedDropdownDefaults.MenuShape,
                        containerColor = ThemedDropdownDefaults.containerColor(),
                        border = ThemedDropdownDefaults.border()
                    ) {
                        modelsForMode.forEach { spec ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = spec.displayName,
                                                fontWeight = if (spec.id == selectedModelSpec.id) FontWeight.Bold else FontWeight.Medium
                                            )
                                            if (spec.isPro && !isSubscribed) {
                                                Text(
                                                    text = "PRO",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFD48200)
                                                )
                                            }
                                        }
                                        Text(
                                            text = spec.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                },
                                onClick = {
                                    modelMenuExpanded = false
                                    onParamsChange(params.copy(selectedModelId = spec.id))
                                }
                            )
                        }
                    }
                }

                Text(
                    text = selectedModelSpec.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 2. Style Preset Chips (Style Transfer mode)
            if (params.selectedMode == AiVideoEditMode.STYLE_TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Artistic Style Preset",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiVideoEditorCatalog.stylePresets.forEach { preset ->
                            val selected = params.stylePreset == preset
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (!isLoading) onParamsChange(params.copy(stylePreset = preset))
                                },
                                label = { Text(preset, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }

            // 3. Edit Strength / Motion Preservation Slider
            if (selectedModelSpec.supportsStrength) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (params.selectedMode == AiVideoEditMode.UPSCALE_ENHANCE) {
                                "Restoration Denoise Strength"
                            } else {
                                "AI Transformation Strength"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${(params.strength * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = params.strength,
                        onValueChange = { if (!isLoading) onParamsChange(params.copy(strength = it)) },
                        valueRange = 0.15f..0.95f,
                        modifier = Modifier.testTag("ai_video_editor_strength_slider")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Preserve Original", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Stronger AI Edit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // 4. Upscale Factor Toggle (Upscale & Enhance)
            if (params.selectedMode == AiVideoEditMode.UPSCALE_ENHANCE) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Upscale Multiplier",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(2, 4).forEach { factor ->
                            val selected = params.upscaleFactor == factor
                            Surface(
                                onClick = {
                                    if (!isLoading) {
                                        onParamsChange(
                                            params.copy(
                                                upscaleFactor = factor,
                                                resolution = if (factor == 4) "4K" else "1080p"
                                            )
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_video_upscale_${factor}x")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = if (factor == 4) "4x Super-Res (+4 Cr)" else "2x HD Detail",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Background Removal / Replacement Options
            if (params.selectedMode == AiVideoEditMode.BG_REMOVE_REPLACE) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Background Output Mode",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiVideoBgReplaceMode.entries.forEach { bgMode ->
                            FilterChip(
                                selected = params.bgReplaceMode == bgMode,
                                onClick = {
                                    if (!isLoading) onParamsChange(params.copy(bgReplaceMode = bgMode))
                                },
                                label = { Text(bgMode.label, fontSize = 12.sp) }
                            )
                        }
                    }

                    if (params.bgReplaceMode == AiVideoBgReplaceMode.SOLID_COLOR) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AiVideoEditorCatalog.bgColorPresets.forEach { (name, hex) ->
                                val selected = params.bgColorHex.equals(hex, ignoreCase = true)
                                val parsedColor = runCatching { Color(android.graphics.Color.parseColor(hex)) }
                                    .getOrDefault(Color.Green)
                                Surface(
                                    onClick = { if (!isLoading) onParamsChange(params.copy(bgColorHex = hex)) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        if (selected) 1.5.dp else 1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(parsedColor)
                                        )
                                        Text(name, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Aspect Ratio & Output Resolution
            if (selectedModelSpec.supportsAspectRatio || params.selectedMode == AiVideoEditMode.REFRAME_EXPAND || params.selectedMode == AiVideoEditMode.EXTEND_CLIP) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (params.selectedMode == AiVideoEditMode.REFRAME_EXPAND) "Target Reframe Aspect Ratio" else "Aspect Ratio",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiVideoEditorCatalog.aspectRatios.forEach { ratio ->
                            FilterChip(
                                selected = params.aspectRatio == ratio,
                                onClick = { if (!isLoading) onParamsChange(params.copy(aspectRatio = ratio)) },
                                label = { Text(ratio.uppercase(), fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }

            if (selectedModelSpec.supportsResolution) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Output Resolution",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiVideoEditorCatalog.resolutions.forEach { res ->
                            val selected = params.resolution.equals(res, ignoreCase = true)
                            Surface(
                                onClick = { if (!isLoading) onParamsChange(params.copy(resolution = res)) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) {
                                    Text(
                                        text = res,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. Extend Duration (Extend Clip mode)
            if (params.selectedMode == AiVideoEditMode.EXTEND_CLIP) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Extend Clip Duration",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 10).forEach { secs ->
                            val selected = params.extendSeconds == secs
                            FilterChip(
                                selected = selected,
                                onClick = { if (!isLoading) onParamsChange(params.copy(extendSeconds = secs)) },
                                label = { Text("+${secs}s${if (secs >= 10) " (+5 Cr)" else ""}") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 8. Complementary Stability AI Frame Guidance Card
            if (params.selectedMode.supportsStabilityAssist) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Stability AI Keyframe Assist",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Optionally enhance or restyle a video keyframe via Stability AI first, then guide Fal.ai video generation.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StabilityVideoAssistMode.entries.forEach { assistMode ->
                                FilterChip(
                                    selected = params.stabilityAssistMode == assistMode,
                                    onClick = {
                                        if (!isLoading) onParamsChange(params.copy(stabilityAssistMode = assistMode))
                                    },
                                    label = {
                                        Text(
                                            text = if (assistMode.extraCredits > 0.0) {
                                                "${assistMode.label} (+${assistMode.extraCredits.roundToInt()} Cr)"
                                            } else {
                                                assistMode.label
                                            },
                                            fontSize = 11.sp
                                        )
                                    }
                                )
                            }
                        }

                        AnimatedVisibility(visible = params.stabilityAssistMode != StabilityVideoAssistMode.OFF) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { if (!isLoading) stabilityModelExpanded = true },
                                        shape = ThemedDropdownDefaults.AnchorShape,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        val modelName = AiVideoEditorCatalog.stabilityModels
                                            .firstOrNull { it.first == params.stabilityModel }?.second ?: params.stabilityModel
                                        Text("Stability Engine: $modelName", modifier = Modifier.weight(1f))
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                    DropdownMenu(
                                        expanded = stabilityModelExpanded,
                                        onDismissRequest = { stabilityModelExpanded = false },
                                        shape = ThemedDropdownDefaults.MenuShape,
                                        containerColor = ThemedDropdownDefaults.containerColor(),
                                        border = ThemedDropdownDefaults.border()
                                    ) {
                                        AiVideoEditorCatalog.stabilityModels.forEach { (id, label) ->
                                            DropdownMenuItem(
                                                text = { Text(label) },
                                                onClick = {
                                                    stabilityModelExpanded = false
                                                    onParamsChange(params.copy(stabilityModel = id))
                                                }
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Stability Frame Influence",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${(params.stabilityStrength * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Slider(
                                    value = params.stabilityStrength,
                                    onValueChange = { if (!isLoading) onParamsChange(params.copy(stabilityStrength = it)) },
                                    valueRange = 0.25f..0.85f
                                )

                                OutlinedButton(
                                    onClick = onPreviewStabilityFrame,
                                    enabled = hasSourceVideo && !isLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 44.dp)
                                        .testTag("ai_video_preview_stability_frame_btn")
                                ) {
                                    Text("Preview Stability Keyframe (2 Cr)")
                                }
                            }
                        }
                    }
                }
            }

            // 9. Keep Audio + Advanced Controls Toggle
            if (selectedModelSpec.supportsAudioToggle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Preserve Original Audio",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Keep source soundtrack/speech synced to the edited clip",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = params.keepOriginalAudio,
                        onCheckedChange = { if (!isLoading) onParamsChange(params.copy(keepOriginalAudio = it)) },
                        modifier = Modifier.testTag("ai_video_keep_audio_switch")
                    )
                }
            }

            Text(
                text = if (showAdvancedSection) "Hide Advanced (Negative Prompt & Seed)" else "Show Advanced (Negative Prompt & Seed)",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showAdvancedSection = !showAdvancedSection }
                    .padding(vertical = 4.dp)
            )

            AnimatedVisibility(visible = showAdvancedSection) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = params.negativePrompt,
                        onValueChange = { if (!isLoading) onParamsChange(params.copy(negativePrompt = it)) },
                        label = { Text("Negative Prompt") },
                        singleLine = false,
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = params.seed,
                        onValueChange = { value ->
                            if (!isLoading) {
                                onParamsChange(params.copy(seed = value.filter { it.isDigit() }.take(10)))
                            }
                        },
                        label = { Text("Seed (Optional integer)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

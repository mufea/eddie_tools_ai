package com.example.ui.graphics

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

private val bgSolidSwatches = listOf(
    "White" to AndroidColor.WHITE,
    "Charcoal" to AndroidColor.rgb(24, 24, 27),
    "Slate" to AndroidColor.rgb(226, 232, 240),
    "Sky" to AndroidColor.rgb(14, 165, 233),
    "Emerald" to AndroidColor.rgb(16, 185, 129),
    "Amber" to AndroidColor.rgb(245, 158, 11),
    "Rose" to AndroidColor.rgb(244, 63, 94)
)

private val bgScenePresets = listOf(
    "Modern sunlit minimalist studio",
    "Luxury marble product podium",
    "Soft golden hour outdoor garden",
    "Futuristic neon cyberpunk street",
    "Cozy Scandinavian wooden interior"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiGraphicsToolParametersCard(
    tool: AiGraphicsTool,
    params: AiGraphicsParametersState,
    onParamsChange: (AiGraphicsParametersState) -> Unit,
    brushRadiusNorm: Float,
    onBrushRadiusChange: (Float) -> Unit,
    isEraserMode: Boolean,
    onEraserModeChange: (Boolean) -> Unit,
    brushStrokeCount: Int,
    onUndoBrushStroke: () -> Unit,
    onClearBrushMask: () -> Unit,
    hasCachedSubjectCutout: Boolean,
    isSubscribed: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val estimatedCost = AiGraphicsTokenPricing.estimateCost(tool, params)
    val costBadgeText = if (estimatedCost <= 0.0) {
        "Free"
    } else if (estimatedCost % 1.0 == 0.0) {
        "${estimatedCost.toInt()} Cr"
    } else {
        "$estimatedCost Cr"
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Title + Badges Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tool.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tool.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = costBadgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (tool.isProFeature && !isSubscribed) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFFFB100)
                        ) {
                            Text(
                                text = "PRO",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                ),
                                color = Color(0xFF111111),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

            // Tool-Specific Parameter Controls
            when (tool) {
                AiGraphicsTool.BG_REMOVE -> {
                    Text(
                        text = "Background Removal Model",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiBgRemoveModel.entries.forEach { model ->
                            FilterChip(
                                selected = params.bgRemoveModel == model,
                                onClick = { onParamsChange(params.copy(bgRemoveModel = model)) },
                                label = {
                                    Text(
                                        text = model.displayName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (params.bgRemoveModel == model) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_bg_remove_model_${model.name.lowercase()}")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = params.bgRemoveModel.displayName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = params.bgRemoveModel.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = params.bgRemoveModel.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (params.bgRemoveModel == AiBgRemoveModel.BIREFNET_V2) {
                        AiSwitchRow(
                            title = "Refine Foreground Edges",
                            subtitle = "Crisp anti-aliased silhouette boundary",
                            checked = params.refineEdge,
                            testTag = "ai_gfx_refine_edge_switch",
                            onCheckedChange = { onParamsChange(params.copy(refineEdge = it)) }
                        )
                        AiSwitchRow(
                            title = "Alpha Matting (Hair & Fur)",
                            subtitle = "Soft semi-transparent edge preservation for transparent PNG",
                            checked = params.alphaMatting,
                            testTag = "ai_gfx_alpha_matting_switch",
                            onCheckedChange = { onParamsChange(params.copy(alphaMatting = it)) }
                        )
                    }

                    if (params.bgRemoveModel == AiBgRemoveModel.BRIA_GUIDED || params.bgRemoveModel == AiBgRemoveModel.RMBG3) {
                        val isRequired = params.bgRemoveModel == AiBgRemoveModel.BRIA_GUIDED
                        OutlinedTextField(
                            value = params.bgRemoveGuidedPrompt,
                            onValueChange = { onParamsChange(params.copy(bgRemoveGuidedPrompt = it)) },
                            label = {
                                Text(
                                    if (isRequired) "Subject Guidance Prompt (Required)"
                                    else "Subject Guidance Prompt (Optional)"
                                )
                            },
                            placeholder = { Text("e.g. only the person, keep the chair") },
                            singleLine = false,
                            maxLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_gfx_bg_remove_guided_prompt_input")
                        )
                    }
                }

                AiGraphicsTool.UPSCALE -> {
                    Text(
                        text = "Upscale Model",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiUpscaleModel.entries.forEach { model ->
                            FilterChip(
                                selected = params.upscaleModel == model,
                                onClick = { onParamsChange(params.copy(upscaleModel = model)) },
                                label = {
                                    Text(
                                        text = model.displayName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (params.upscaleModel == model) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_upscale_model_${model.name.lowercase()}")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = params.upscaleModel.displayName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = params.upscaleModel.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = params.upscaleModel.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (params.upscaleModel.supportsScaleSelector) {
                        Text(
                            text = "Upscale Multiplier",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(2 to "2x HD (5 Cr)", 4 to "4x Ultra (9 Cr)").forEach { (factor, label) ->
                                FilterChip(
                                    selected = params.upscaleFactor == factor,
                                    onClick = { onParamsChange(params.copy(upscaleFactor = factor)) },
                                    label = { Text(label, fontWeight = FontWeight.SemiBold) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("ai_gfx_upscale_${factor}x_chip")
                                )
                            }
                        }
                    }

                    if (params.upscaleModel.supportsCreativity) {
                        AiLabeledSlider(
                            label = "Detail Clarity Boost",
                            valueText = "${(params.upscaleClarity * 100).roundToInt()}%",
                            value = params.upscaleClarity,
                            valueRange = 0.10f..0.65f,
                            testTag = "ai_gfx_upscale_clarity_slider",
                            onValueChange = { onParamsChange(params.copy(upscaleClarity = it)) }
                        )
                    }

                    if (params.upscaleModel.supportsPrompt) {
                        OutlinedTextField(
                            value = params.upscalePrompt,
                            onValueChange = { onParamsChange(params.copy(upscalePrompt = it)) },
                            label = { Text("Detail Guidance Prompt (Optional)") },
                            placeholder = { Text("e.g. crisp natural textures, sharp focus") },
                            singleLine = false,
                            maxLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_gfx_upscale_prompt_input")
                        )
                    }
                }

                AiGraphicsTool.INPAINT -> {
                    Text(
                        text = "Object Removal / Inpaint Model",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiInpaintModel.entries.forEach { model ->
                            FilterChip(
                                selected = params.inpaintModel == model,
                                onClick = { onParamsChange(params.copy(inpaintModel = model)) },
                                label = {
                                    Text(
                                        text = model.displayName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (params.inpaintModel == model) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_inpaint_model_${model.name.lowercase()}")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = params.inpaintModel.displayName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = params.inpaintModel.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = params.inpaintModel.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    BrushMaskToolbar(
                        brushSizeLabel = strings.aiGraphicsBrushSize,
                        eraserLabel = strings.aiGraphicsBrushEraser,
                        clearLabel = strings.aiGraphicsClearMask,
                        brushRadiusNorm = brushRadiusNorm,
                        onBrushRadiusChange = onBrushRadiusChange,
                        isEraserMode = isEraserMode,
                        onEraserModeChange = onEraserModeChange,
                        strokeCount = brushStrokeCount,
                        onUndoStroke = onUndoBrushStroke,
                        onClearMask = onClearBrushMask
                    )
                    if (params.inpaintModel.supportsPrompt) {
                        OutlinedTextField(
                            value = params.inpaintPrompt,
                            onValueChange = { onParamsChange(params.copy(inpaintPrompt = it)) },
                            label = { Text("Fill Guidance (Optional)") },
                            placeholder = { Text("Leave blank to remove cleanly, or describe replacement") },
                            singleLine = false,
                            maxLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_gfx_inpaint_prompt_input")
                        )
                    }
                }

                AiGraphicsTool.BG_REPLACE -> {
                    Text(
                        text = "Replacement Mode",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiBgReplaceMode.entries.forEach { mode ->
                            FilterChip(
                                selected = params.bgReplaceMode == mode,
                                onClick = { onParamsChange(params.copy(bgReplaceMode = mode)) },
                                label = {
                                    Text(
                                        text = mode.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 12.sp
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_bg_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    when (params.bgReplaceMode) {
                        AiBgReplaceMode.AI_PROMPT -> {
                            Text(
                                text = "Scene Swap Model",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AiBgReplaceModel.entries.forEach { model ->
                                    FilterChip(
                                        selected = params.bgReplaceModel == model,
                                        onClick = { onParamsChange(params.copy(bgReplaceModel = model)) },
                                        label = {
                                            Text(
                                                text = model.displayName,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = if (params.bgReplaceModel == model) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("ai_gfx_bg_replace_model_${model.name.lowercase()}")
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = params.bgReplaceModel.displayName,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = params.bgReplaceModel.badge,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 10.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = params.bgReplaceModel.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = params.bgReplacePrompt,
                                onValueChange = { onParamsChange(params.copy(bgReplacePrompt = it)) },
                                label = { Text("Background Scene Prompt") },
                                placeholder = { Text("Describe the new environment lighting & backdrop") },
                                singleLine = false,
                                maxLines = 3,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_gfx_bg_prompt_input")
                            )
                            Text(
                                text = "Quick Scene Ideas",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                bgScenePresets.take(3).forEachIndexed { idx, preset ->
                                    AssistChip(
                                        onClick = { onParamsChange(params.copy(bgReplacePrompt = preset)) },
                                        label = { Text(preset.substringBefore(" ") + " " + preset.split(" ").getOrElse(1) { "" }, maxLines = 1, fontSize = 11.sp) },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("ai_gfx_bg_preset_$idx")
                                    )
                                }
                            }
                        }

                        AiBgReplaceMode.SOLID_COLOR -> {
                            Text(
                                text = "Solid Backdrop Color",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                bgSolidSwatches.forEach { (name, argb) ->
                                    val selected = params.bgReplaceColorArgb == argb
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(Color(argb))
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            )
                                            .clickable(role = Role.Button) {
                                                onParamsChange(params.copy(bgReplaceColorArgb = argb))
                                            }
                                            .testTag("ai_gfx_bg_swatch_${name.lowercase()}")
                                    )
                                }
                            }
                        }

                        AiBgReplaceMode.BLUR_ORIGINAL -> {
                            Text(
                                text = "Extracts the foreground subject and places it over a soft studio-blurred version of the original backdrop.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                AiGraphicsTool.EXPAND -> {
                    Text(
                        text = "Outpaint / Expand Model",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiExpandModel.entries.forEach { model ->
                            FilterChip(
                                selected = params.expandModel == model,
                                onClick = { onParamsChange(params.copy(expandModel = model)) },
                                label = {
                                    Text(
                                        text = model.displayName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (params.expandModel == model) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_expand_model_${model.name.lowercase()}")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = params.expandModel.displayName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = params.expandModel.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = params.expandModel.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Expand Directions (Uncrop)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple("Top", params.expandTop) { v: Boolean -> params.copy(expandTop = v) },
                            Triple("Bottom", params.expandBottom) { v: Boolean -> params.copy(expandBottom = v) },
                            Triple("Left", params.expandLeft) { v: Boolean -> params.copy(expandLeft = v) },
                            Triple("Right", params.expandRight) { v: Boolean -> params.copy(expandRight = v) }
                        ).forEach { (label, checked, updater) ->
                            FilterChip(
                                selected = checked,
                                onClick = { onParamsChange(updater(!checked)) },
                                label = { Text(label, maxLines = 1, fontSize = 12.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_expand_${label.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = "Expansion Margin",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0.25f to "+25%", 0.35f to "+35%", 0.50f to "+50%").forEach { (ratio, label) ->
                            FilterChip(
                                selected = kotlin.math.abs(params.expandRatio - ratio) < 0.02f,
                                onClick = { onParamsChange(params.copy(expandRatio = ratio)) },
                                label = { Text(label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_expand_ratio_${(ratio * 100).roundToInt()}")
                            )
                        }
                    }

                    if (params.expandModel.supportsPrompt) {
                        OutlinedTextField(
                            value = params.expandPrompt,
                            onValueChange = { onParamsChange(params.copy(expandPrompt = it)) },
                            label = { Text("Outpainting Context Prompt (Optional)") },
                            placeholder = { Text("Natural continuation, matching environment...") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_gfx_expand_prompt_input")
                        )
                    }
                }

                AiGraphicsTool.RESTORE -> {
                    AiSwitchRow(
                        title = "Fix Scratches, Dust & Creases",
                        subtitle = "Reconstructs damaged film and torn regions",
                        checked = params.restoreFixScratches,
                        testTag = "ai_gfx_restore_scratches_switch",
                        onCheckedChange = { onParamsChange(params.copy(restoreFixScratches = it)) }
                    )
                    AiSwitchRow(
                        title = "Restore Authentic Color Balance",
                        subtitle = "Corrects faded sepia casts & dull tones",
                        checked = params.restoreColorize,
                        testTag = "ai_gfx_restore_color_switch",
                        onCheckedChange = { onParamsChange(params.copy(restoreColorize = it)) }
                    )
                    AiLabeledSlider(
                        label = "Restoration Intensity",
                        valueText = "${(params.restoreStrength * 100).roundToInt()}%",
                        value = params.restoreStrength,
                        valueRange = 0.25f..0.95f,
                        testTag = "ai_gfx_restore_strength_slider",
                        onValueChange = { onParamsChange(params.copy(restoreStrength = it)) }
                    )
                }

                AiGraphicsTool.SUBJECT_SELECT -> {
                    Text(
                        text = "Subject Selection Model",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiSubjectSelectModel.entries.forEach { model ->
                            FilterChip(
                                selected = params.subjectSelectModel == model,
                                onClick = { onParamsChange(params.copy(subjectSelectModel = model)) },
                                label = {
                                    Text(
                                        text = model.displayName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (params.subjectSelectModel == model) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_subject_model_${model.name.lowercase()}")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = params.subjectSelectModel.displayName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = params.subjectSelectModel.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = params.subjectSelectModel.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (params.subjectSelectModel.promptMode != AiSubjectPromptMode.NONE) {
                        val isRequired = params.subjectSelectModel.promptMode == AiSubjectPromptMode.REQUIRED
                        OutlinedTextField(
                            value = params.subjectSelectPrompt,
                            onValueChange = { onParamsChange(params.copy(subjectSelectPrompt = it)) },
                            label = {
                                Text(
                                    if (isRequired) "Target Subject Prompt (Required)"
                                    else "Target Subject Prompt (Optional)"
                                )
                            },
                            placeholder = { Text("e.g. blue jacket, person on the left, red car") },
                            singleLine = false,
                            maxLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_gfx_subject_prompt_input")
                        )
                    }

                    if (params.subjectSelectModel.supportsNegativePrompt) {
                        OutlinedTextField(
                            value = params.subjectSelectNegativePrompt,
                            onValueChange = { onParamsChange(params.copy(subjectSelectNegativePrompt = it)) },
                            label = { Text("Exclude / Negative Prompt (Optional)") },
                            placeholder = { Text("e.g. background shadow, handbag") },
                            singleLine = false,
                            maxLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_gfx_subject_negative_prompt_input")
                        )
                    }

                    Text(
                        text = if (hasCachedSubjectCutout) {
                            "Subject mask cached! You can re-run to refresh or switch directly to Background Blur Mask, Background Replace, or Selective Adjust."
                        } else {
                            "Isolates your selected subject or primary foreground and caches the mask for Selective Adjust, Background Blur, and Scene Swap."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AiGraphicsTool.PRIVACY_DETECT -> {
                    Text(
                        text = "Privacy Detection Model",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiPrivacyModel.entries.forEach { model ->
                            FilterChip(
                                selected = params.privacyModel == model,
                                onClick = { onParamsChange(params.copy(privacyModel = model)) },
                                label = {
                                    Text(
                                        text = model.displayName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (params.privacyModel == model) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_privacy_model_${model.name.lowercase()}")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = params.privacyModel.displayName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = params.privacyModel.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = params.privacyModel.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    AiSwitchRow(
                        title = "Detect Human Faces",
                        subtitle = "Locate and anonymize visible faces",
                        checked = params.privacyBlurFaces,
                        testTag = "ai_gfx_privacy_faces_switch",
                        onCheckedChange = { onParamsChange(params.copy(privacyBlurFaces = it)) }
                    )
                    AiSwitchRow(
                        title = "Detect License Plates",
                        subtitle = "Locate and obscure vehicle plates",
                        checked = params.privacyBlurPlates,
                        testTag = "ai_gfx_privacy_plates_switch",
                        onCheckedChange = { onParamsChange(params.copy(privacyBlurPlates = it)) }
                    )
                    Text(
                        text = "Anonymization Style",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiPrivacyBlurStyle.entries.forEach { style ->
                            FilterChip(
                                selected = params.privacyBlurStyle == style,
                                onClick = { onParamsChange(params.copy(privacyBlurStyle = style)) },
                                label = { Text(style.label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_privacy_style_${style.name.lowercase()}")
                            )
                        }
                    }
                    AiLabeledSlider(
                        label = "Blur / Mosaic Strength",
                        valueText = "${(params.privacyBlurStrength * 100).roundToInt()}%",
                        value = params.privacyBlurStrength,
                        valueRange = 0.25f..1.0f,
                        testTag = "ai_gfx_privacy_strength_slider",
                        onValueChange = { onParamsChange(params.copy(privacyBlurStrength = it)) }
                    )
                }

                AiGraphicsTool.SMART_CROP -> {
                    Text(
                        text = "Smart Crop / Reframe Model",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiSmartCropModel.entries.forEach { model ->
                            FilterChip(
                                selected = params.smartCropModel == model,
                                onClick = { onParamsChange(params.copy(smartCropModel = model)) },
                                label = {
                                    Text(
                                        text = model.displayName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (params.smartCropModel == model) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_smart_crop_model_${model.name.lowercase()}")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = params.smartCropModel.displayName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = params.smartCropModel.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = params.smartCropModel.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Target Aspect Ratio",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiSmartCropRatio.entries.forEach { ratio ->
                            FilterChip(
                                selected = params.smartCropRatio == ratio,
                                onClick = { onParamsChange(params.copy(smartCropRatio = ratio)) },
                                label = { Text(ratio.label, fontWeight = FontWeight.SemiBold) },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_smart_crop_${ratio.label.replace(":", "_")}")
                            )
                        }
                    }

                    if (params.smartCropModel.supportsPrompt) {
                        OutlinedTextField(
                            value = params.smartCropPrompt,
                            onValueChange = { onParamsChange(params.copy(smartCropPrompt = it)) },
                            label = {
                                Text(
                                    if (params.smartCropModel.isGenerativeReframe) {
                                        "Reframe Context Prompt (Optional)"
                                    } else {
                                        "Target Subject Focus Prompt (Optional)"
                                    }
                                )
                            },
                            placeholder = {
                                Text(
                                    if (params.smartCropModel.isGenerativeReframe) {
                                        "e.g. keep full subject & expand natural studio lighting"
                                    } else {
                                        "e.g. the red car, person on the right, product bottle"
                                    }
                                )
                            },
                            singleLine = false,
                            maxLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_gfx_smart_crop_prompt_input")
                        )
                    }
                }

                AiGraphicsTool.SELECTIVE_ADJUST -> {
                    AiSwitchRow(
                        title = "Use AI Smart Subject Mask",
                        subtitle = if (params.selectiveUseSubjectMask) "Auto-isolates subject (3.5 Cr or uses cached mask)" else "Paint custom area with finger brush on canvas (Free)",
                        checked = params.selectiveUseSubjectMask,
                        testTag = "ai_gfx_selective_subject_mask_switch",
                        onCheckedChange = { onParamsChange(params.copy(selectiveUseSubjectMask = it)) }
                    )
                    AiSwitchRow(
                        title = "Invert Mask Selection",
                        subtitle = "Apply adjustments outside the selected mask instead",
                        checked = params.selectiveInvertMask,
                        testTag = "ai_gfx_selective_invert_switch",
                        onCheckedChange = { onParamsChange(params.copy(selectiveInvertMask = it)) }
                    )
                    if (!params.selectiveUseSubjectMask) {
                        BrushMaskToolbar(
                            brushSizeLabel = strings.aiGraphicsBrushSize,
                            eraserLabel = strings.aiGraphicsBrushEraser,
                            clearLabel = strings.aiGraphicsClearMask,
                            brushRadiusNorm = brushRadiusNorm,
                            onBrushRadiusChange = onBrushRadiusChange,
                            isEraserMode = isEraserMode,
                            onEraserModeChange = onEraserModeChange,
                            strokeCount = brushStrokeCount,
                            onUndoStroke = onUndoBrushStroke,
                            onClearMask = onClearBrushMask
                        )
                    }
                    AiLabeledSlider(
                        label = "Brightness",
                        valueText = "${params.selectiveBrightness.roundToInt()}",
                        value = params.selectiveBrightness,
                        valueRange = -80f..80f,
                        testTag = "ai_gfx_selective_brightness_slider",
                        onValueChange = { onParamsChange(params.copy(selectiveBrightness = it)) }
                    )
                    AiLabeledSlider(
                        label = "Contrast",
                        valueText = "${(params.selectiveContrast * 100).roundToInt()}%",
                        value = params.selectiveContrast,
                        valueRange = 0.5f..1.8f,
                        testTag = "ai_gfx_selective_contrast_slider",
                        onValueChange = { onParamsChange(params.copy(selectiveContrast = it)) }
                    )
                    AiLabeledSlider(
                        label = "Saturation",
                        valueText = "${(params.selectiveSaturation * 100).roundToInt()}%",
                        value = params.selectiveSaturation,
                        valueRange = 0.0f..2.0f,
                        testTag = "ai_gfx_selective_saturation_slider",
                        onValueChange = { onParamsChange(params.copy(selectiveSaturation = it)) }
                    )
                    AiLabeledSlider(
                        label = "Warmth / Temperature",
                        valueText = "${params.selectiveWarmth.roundToInt()}",
                        value = params.selectiveWarmth,
                        valueRange = -45f..45f,
                        testTag = "ai_gfx_selective_warmth_slider",
                        onValueChange = { onParamsChange(params.copy(selectiveWarmth = it)) }
                    )
                }

                AiGraphicsTool.BG_BLUR_MASK -> {
                    AiLabeledSlider(
                        label = "Studio Bokeh Blur Strength",
                        valueText = "${params.bgBlurStrength}px",
                        value = params.bgBlurStrength.toFloat(),
                        valueRange = 4f..24f,
                        testTag = "ai_gfx_bg_blur_strength_slider",
                        onValueChange = { onParamsChange(params.copy(bgBlurStrength = it.roundToInt())) }
                    )
                    if (hasCachedSubjectCutout) {
                        Text(
                            text = "Using cached AI subject mask for sharp foreground edges.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                AiGraphicsTool.ENHANCE -> {
                    Text(
                        text = "Enhancement Model",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiEnhanceModel.entries.forEach { model ->
                            FilterChip(
                                selected = params.enhanceModel == model,
                                onClick = { onParamsChange(params.copy(enhanceModel = model)) },
                                label = {
                                    Text(
                                        text = model.displayName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (params.enhanceModel == model) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_enhance_model_${model.name.lowercase()}")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = params.enhanceModel.displayName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = params.enhanceModel.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = params.enhanceModel.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (params.enhanceModel.supportsRelightStyle) {
                        Text(
                            text = "Lighting Style",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AiEnhanceRelightStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = params.enhanceRelightStyle == style,
                                    onClick = { onParamsChange(params.copy(enhanceRelightStyle = style)) },
                                    label = { Text(style.label, maxLines = 1) },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("ai_gfx_enhance_relight_${style.apiValue}")
                                )
                            }
                        }
                    }

                    if (params.enhanceModel.supportsIntensity) {
                        Text(
                            text = "Enhancement Intensity",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AiEnhanceIntensity.entries.forEach { level ->
                                FilterChip(
                                    selected = params.enhanceIntensity == level,
                                    onClick = { onParamsChange(params.copy(enhanceIntensity = level)) },
                                    label = { Text("${level.label} (${level.creditCost.toInt()} Cr)", maxLines = 1) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("ai_gfx_enhance_${level.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (params.enhanceModel.supportsPrompt) {
                        OutlinedTextField(
                            value = params.enhancePrompt,
                            onValueChange = { onParamsChange(params.copy(enhancePrompt = it)) },
                            label = {
                                Text(
                                    when (params.enhanceModel) {
                                        AiEnhanceModel.FLUX_KONTEXT_PRO -> "Color & Exposure Instruction (Optional)"
                                        AiEnhanceModel.ICLIGHT_V2 -> "Studio Relighting Prompt (Optional)"
                                        else -> "Enhancement Guidance Prompt (Optional)"
                                    }
                                )
                            },
                            placeholder = {
                                Text(
                                    when (params.enhanceModel) {
                                        AiEnhanceModel.FLUX_KONTEXT_PRO -> "e.g. lift dark shadows, warm golden tone, natural contrast"
                                        AiEnhanceModel.ICLIGHT_V2 -> "e.g. soft studio key light from the left, warm skin tones"
                                        else -> "e.g. crisp skin & fabric details, balanced dynamic range"
                                    }
                                )
                            },
                            singleLine = false,
                            maxLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_gfx_enhance_prompt_input")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrushMaskToolbar(
    brushSizeLabel: String,
    eraserLabel: String,
    clearLabel: String,
    brushRadiusNorm: Float,
    onBrushRadiusChange: (Float) -> Unit,
    isEraserMode: Boolean,
    onEraserModeChange: (Boolean) -> Unit,
    strokeCount: Int,
    onUndoStroke: () -> Unit,
    onClearMask: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AiLabeledSlider(
            label = brushSizeLabel,
            valueText = "${(brushRadiusNorm * 100).roundToInt()}%",
            value = brushRadiusNorm,
            valueRange = 0.015f..0.12f,
            testTag = "ai_gfx_brush_size_slider",
            onValueChange = onBrushRadiusChange
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = isEraserMode,
                onClick = { onEraserModeChange(!isEraserMode) },
                label = { Text(eraserLabel) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("ai_gfx_brush_eraser_chip")
            )
            OutlinedButton(
                onClick = onUndoStroke,
                enabled = strokeCount > 0,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("ai_gfx_brush_undo_button")
            ) {
                Text("Undo ($strokeCount)")
            }
            OutlinedButton(
                onClick = onClearMask,
                enabled = strokeCount > 0,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("ai_gfx_brush_clear_button")
            ) {
                Text(clearLabel)
            }
        }
    }
}

@Composable
private fun AiSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onCheckedChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun AiLabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

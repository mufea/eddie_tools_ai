package com.example.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun ChatGptEmptyState(
    showAgenticTooltip: Boolean,
    onDismissTooltip: () -> Unit,
    isQuickCardsExpanded: Boolean,
    onExpandQuickCards: () -> Unit,
    onCollapseQuickCards: () -> Unit,
    onCreateImageClick: () -> Unit,
    onWriteOrEditClick: () -> Unit,
    onCodeAndSolveClick: () -> Unit,
    onSelectPreset: (String) -> Unit,
    onOpenTemplatesClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val primaryGlow = MaterialTheme.colorScheme.primary
    val canvasInteractionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (isQuickCardsExpanded) {
                    Modifier.clickable(
                        interactionSource = canvasInteractionSource,
                        indication = null
                    ) {
                        onCollapseQuickCards()
                    }
                } else {
                    Modifier
                }
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.22f, size.height * 0.78f),
                        radius = size.minDimension * 0.72f
                    ),
                    radius = size.minDimension * 0.72f,
                    center = Offset(size.width * 0.22f, size.height * 0.78f)
                )
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Bottom
        ) {
            // Optional compact Agentic Tips card when toggled
            AnimatedVisibility(
                visible = showAgenticTooltip,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.agenticQuickActions,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = onDismissTooltip,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = strings.close,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SuggestionChip(
                                onClick = { onSelectPreset("Please write an email to the manager explaining my team updates") },
                                label = { Text(strings.draftEmail, fontSize = 12.sp) },
                                modifier = Modifier.weight(1f)
                            )
                            SuggestionChip(
                                onClick = { onSelectPreset("Send a whatsapp message with birthday greetings to grandpa") },
                                label = { Text(strings.whatsApp, fontSize = 12.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Collapsed single stacked pill when user hasn't entered the main chat box yet
            AnimatedVisibility(
                visible = !isQuickCardsExpanded,
                enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)) +
                        expandVertically(expandFrom = Alignment.Bottom),
                exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium)) +
                        shrinkVertically(shrinkTowards = Alignment.Bottom)
            ) {
                CollapsedQuickCardsStackPill(
                    label = strings.quickActionsChipLabel,
                    onClick = onExpandQuickCards,
                    modifier = Modifier.testTag("quick_actions_collapsed_pill")
                )
            }

            // Expanded 4 quick action capsule pills stacked vertically above top-left of main chat box
            AnimatedVisibility(
                visible = isQuickCardsExpanded,
                enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)) +
                        expandVertically(
                            expandFrom = Alignment.Bottom,
                            animationSpec = spring(
                                dampingRatio = 0.85f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ),
                exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium)) +
                        shrinkVertically(
                            shrinkTowards = Alignment.Bottom,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium)
                        )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StackedQuickPill(
                            label = strings.createImage,
                            highlighted = true,
                            onClick = onCreateImageClick,
                            modifier = Modifier.testTag("quick_action_create_image"),
                            icon = { tint ->
                                ChatGptImageGalleryIcon(
                                    tint = tint,
                                    size = 18.dp
                                )
                            }
                        )

                        Surface(
                            onClick = onCollapseQuickCards,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(
                                0.75.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
                            ),
                            modifier = Modifier
                                .size(36.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("quick_actions_collapse_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = strings.close,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    StackedQuickPill(
                        label = strings.writeOrEdit,
                        highlighted = false,
                        onClick = onWriteOrEditClick,
                        modifier = Modifier.testTag("quick_action_write_edit"),
                        icon = { tint ->
                            ChatGptPencilEditIcon(
                                tint = tint,
                                size = 18.dp
                            )
                        }
                    )

                    StackedQuickPill(
                        label = strings.codeAndSolve,
                        highlighted = false,
                        onClick = onCodeAndSolveClick,
                        modifier = Modifier.testTag("quick_action_code_solve"),
                        icon = { tint ->
                            Text(
                                text = "</>",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = tint
                                )
                            )
                        }
                    )

                    StackedQuickPill(
                        label = strings.promptTemplates,
                        highlighted = false,
                        onClick = onOpenTemplatesClick,
                        modifier = Modifier.testTag("quick_action_prompt_templates"),
                        icon = { tint ->
                            Text(
                                text = "✦",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = tint
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CollapsedQuickCardsStackPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "collapsed_stack_press_scale"
    )

    Box(
        modifier = Modifier
            .padding(top = 6.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.BottomStart
    ) {
        // Subtle peeking back card layer to convey collapsed stack
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.52f),
            border = BorderStroke(
                0.75.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.24f else 0.16f)
            ),
            modifier = Modifier
                .offset(x = 8.dp, y = (-5).dp)
                .widthIn(min = 126.dp)
                .height(38.dp)
        ) {}

        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.20f else 0.12f),
            border = BorderStroke(
                0.75.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.36f else 0.24f)
            ),
            modifier = modifier
                .wrapContentWidth()
                .defaultMinSize(minHeight = 42.dp)
                .minimumInteractiveComponentSize()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "✦",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun StackedQuickPill(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (Color) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "quick_pill_press_scale"
    )

    val containerColor = when {
        highlighted -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.13f)
        isDark -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f)
    }

    val contentColor = when {
        highlighted -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    val iconColor = when {
        highlighted -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val borderStroke = if (highlighted) {
        BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.36f else 0.22f))
    } else {
        BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.30f else 0.16f))
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = borderStroke,
        modifier = modifier
            .wrapContentWidth()
            .defaultMinSize(minHeight = 42.dp)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            icon(iconColor)
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 14.sp
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

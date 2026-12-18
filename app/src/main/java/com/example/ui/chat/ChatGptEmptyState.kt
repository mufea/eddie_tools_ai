package com.example.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ChatGptEmptyState(
    showAgenticTooltip: Boolean,
    onDismissTooltip: () -> Unit,
    isQuickCardsExpanded: Boolean,
    onToggleQuickCards: () -> Unit,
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

            // Expanded 4 quick action capsule pills stacked vertically above the Gear anchor button
            AnimatedVisibility(
                visible = isQuickCardsExpanded,
                enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)) +
                        expandVertically(
                            expandFrom = Alignment.Bottom,
                            animationSpec = spring(
                                dampingRatio = 0.82f,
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StackedQuickPill(
                        label = strings.createImage,
                        highlighted = false,
                        onClick = onCreateImageClick,
                        modifier = Modifier.testTag("quick_action_create_image"),
                        icon = { tint ->
                            ChatGptImageGalleryIcon(
                                tint = tint,
                                size = 18.dp
                            )
                        }
                    )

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
                        maxLines = 2,
                        maxWidth = 262.dp,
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

            // Unique interactive Gear button placed at the exact top-left quick cards anchor above the main chat box
            UniqueQuickGearButton(
                isExpanded = isQuickCardsExpanded,
                contentDesc = strings.quickActionsChipLabel,
                onClick = onToggleQuickCards,
                modifier = Modifier.testTag("quick_actions_gear_button")
            )
        }
    }
}

@Composable
private fun UniqueQuickGearButton(
    isExpanded: Boolean,
    contentDesc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "quick_gear_press_scale"
    )
    val gearRotation by animateFloatAsState(
        targetValue = if (isExpanded) 90f else 0f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "quick_gear_rotation"
    )
    val containerColor by animateColorAsState(
        targetValue = when {
            isExpanded -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.24f else 0.15f)
            isDark -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
        },
        label = "quick_gear_container_color"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isExpanded -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.72f else 0.52f)
            else -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.34f else 0.22f)
        },
        label = "quick_gear_border_color"
    )
    val gearColor by animateColorAsState(
        targetValue = if (isExpanded) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
        },
        label = "quick_gear_tint"
    )
    val sparkColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .semantics {
                contentDescription = contentDesc
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(16.dp),
            color = containerColor,
            tonalElevation = if (isExpanded) 4.dp else 1.dp,
            shadowElevation = if (isExpanded) 6.dp else 2.dp,
            border = BorderStroke(
                width = if (isExpanded) 1.15.dp else 0.85.dp,
                color = borderColor
            ),
            modifier = Modifier.size(46.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    sparkColor.copy(alpha = if (isExpanded) 0.28f else 0.10f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = size.minDimension * 0.65f
                            ),
                            radius = size.minDimension * 0.65f,
                            center = center
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                UniqueQuickGearIcon(
                    gearColor = gearColor,
                    coreSparkColor = sparkColor,
                    rotationDegrees = gearRotation,
                    isExpanded = isExpanded,
                    size = 24.dp
                )
            }
        }
    }
}

@Composable
private fun UniqueQuickGearIcon(
    gearColor: Color,
    coreSparkColor: Color,
    rotationDegrees: Float,
    isExpanded: Boolean,
    size: Dp = 24.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val rOuter = this.size.minDimension * 0.44f
        val rRoot = this.size.minDimension * 0.33f
        val strokeW = this.size.minDimension * 0.085f

        rotate(degrees = rotationDegrees, pivot = Offset(cx, cy)) {
            // 8 sculpted gear teeth perimeter path
            val toothCount = 8
            val path = Path()
            val step = (2.0 * PI) / toothCount
            for (i in 0 until toothCount) {
                val baseAngle = i * step
                val a0 = baseAngle - step * 0.26
                val a1 = baseAngle - step * 0.15
                val a2 = baseAngle + step * 0.15
                val a3 = baseAngle + step * 0.26

                val p0x = cx + (rRoot * cos(a0)).toFloat()
                val p0y = cy + (rRoot * sin(a0)).toFloat()
                val p1x = cx + (rOuter * cos(a1)).toFloat()
                val p1y = cy + (rOuter * sin(a1)).toFloat()
                val p2x = cx + (rOuter * cos(a2)).toFloat()
                val p2y = cy + (rOuter * sin(a2)).toFloat()
                val p3x = cx + (rRoot * cos(a3)).toFloat()
                val p3y = cy + (rRoot * sin(a3)).toFloat()

                if (i == 0) path.moveTo(p0x, p0y) else path.lineTo(p0x, p0y)
                path.lineTo(p1x, p1y)
                path.lineTo(p2x, p2y)
                path.lineTo(p3x, p3y)
            }
            path.close()

            drawPath(
                path = path,
                color = gearColor,
                style = Stroke(
                    width = strokeW,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Asymmetric technical split orbital arcs inside the gear
            val arcRadius = this.size.minDimension * 0.22f
            val arcTopLeft = Offset(cx - arcRadius, cy - arcRadius)
            val arcSize = androidx.compose.ui.geometry.Size(arcRadius * 2f, arcRadius * 2f)
            drawArc(
                color = if (isExpanded) coreSparkColor else gearColor.copy(alpha = 0.65f),
                startAngle = -35f,
                sweepAngle = 125f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeW * 0.78f, cap = StrokeCap.Round)
            )
            drawArc(
                color = if (isExpanded) coreSparkColor else gearColor.copy(alpha = 0.65f),
                startAngle = 145f,
                sweepAngle = 125f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeW * 0.78f, cap = StrokeCap.Round)
            )
        }

        // Crisp 4-point AI spark core inside the gear hub
        val sparkR = this.size.minDimension * 0.135f
        val sparkInner = sparkR * 0.34f
        val sparkPath = Path().apply {
            moveTo(cx, cy - sparkR)
            lineTo(cx + sparkInner, cy - sparkInner)
            lineTo(cx + sparkR, cy)
            lineTo(cx + sparkInner, cy + sparkInner)
            lineTo(cx, cy + sparkR)
            lineTo(cx - sparkInner, cy + sparkInner)
            lineTo(cx - sparkR, cy)
            lineTo(cx - sparkInner, cy - sparkInner)
            close()
        }
        drawPath(path = sparkPath, color = coreSparkColor)
    }
}

@Composable
private fun StackedQuickPill(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    maxWidth: Dp = Dp.Unspecified,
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

    val widthModifier = if (maxWidth != Dp.Unspecified) {
        Modifier.widthIn(max = maxWidth)
    } else {
        Modifier.wrapContentWidth()
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = if (maxLines > 1) RoundedCornerShape(20.dp) else RoundedCornerShape(50),
        color = containerColor,
        border = borderStroke,
        modifier = modifier
            .then(widthModifier)
            .defaultMinSize(minHeight = 42.dp)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = 15.dp,
                vertical = if (maxLines > 1) 10.dp else 9.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            icon(iconColor)
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 14.sp,
                    lineHeight = 19.sp
                ),
                color = contentColor,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

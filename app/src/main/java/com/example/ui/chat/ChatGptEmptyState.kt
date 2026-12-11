package com.example.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun ChatGptEmptyState(
    showAgenticTooltip: Boolean,
    onDismissTooltip: () -> Unit,
    onCreateImageClick: () -> Unit,
    onWriteOrEditClick: () -> Unit,
    onCodeAndSolveClick: () -> Unit,
    onSelectPreset: (String) -> Unit,
    onOpenTemplatesClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val primaryGlow = MaterialTheme.colorScheme.primary
    val tertiaryGlow = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                // Subtle ambient glow anchored behind the top-left stacked cards & composer
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.24f, size.height * 0.84f),
                        radius = size.minDimension * 0.72f
                    ),
                    radius = size.minDimension * 0.72f,
                    center = Offset(size.width * 0.24f, size.height * 0.84f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tertiaryGlow.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.78f, size.height * 0.30f),
                        radius = size.minDimension * 0.65f
                    ),
                    radius = size.minDimension * 0.65f,
                    center = Offset(size.width * 0.78f, size.height * 0.30f)
                )
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 2.dp),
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
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.68f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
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

            // 4 Quick Cards stacked neatly above the top-left of the main chat composer
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                contentAlignment = Alignment.BottomStart
            ) {
                val deckMaxWidth = (maxWidth * 0.78f).coerceIn(220.dp, 292.dp)
                Column(
                    modifier = Modifier.width(deckMaxWidth),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy((-10).dp)
                ) {
                    StackedQuickCard(
                        label = strings.createImage,
                        accentColor = Color(0xFF0F766E),
                        stackIndex = 0,
                        isFrontCard = false,
                        widthFraction = 0.84f,
                        horizontalOffset = 14.dp,
                        tiltDegrees = -1.1f,
                        onClick = onCreateImageClick,
                        modifier = Modifier
                            .zIndex(1f)
                            .testTag("quick_action_create_image"),
                        icon = { tint ->
                            ChatGptImageGalleryIcon(
                                tint = tint,
                                size = 16.dp
                            )
                        }
                    )

                    StackedQuickCard(
                        label = strings.writeOrEdit,
                        accentColor = Color(0xFF4F46E5),
                        stackIndex = 1,
                        isFrontCard = false,
                        widthFraction = 0.90f,
                        horizontalOffset = 9.dp,
                        tiltDegrees = 0.7f,
                        onClick = onWriteOrEditClick,
                        modifier = Modifier
                            .zIndex(2f)
                            .testTag("quick_action_write_edit"),
                        icon = { tint ->
                            ChatGptPencilEditIcon(
                                tint = tint,
                                size = 16.dp
                            )
                        }
                    )

                    StackedQuickCard(
                        label = strings.codeAndSolve,
                        accentColor = Color(0xFFD97706),
                        stackIndex = 2,
                        isFrontCard = false,
                        widthFraction = 0.95f,
                        horizontalOffset = 4.dp,
                        tiltDegrees = -0.45f,
                        onClick = onCodeAndSolveClick,
                        modifier = Modifier
                            .zIndex(3f)
                            .testTag("quick_action_code_solve"),
                        icon = { tint ->
                            Text(
                                text = "</>",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = tint
                                )
                            )
                        }
                    )

                    StackedQuickCard(
                        label = strings.promptTemplates,
                        accentColor = MaterialTheme.colorScheme.primary,
                        stackIndex = 3,
                        isFrontCard = true,
                        widthFraction = 1.0f,
                        horizontalOffset = 0.dp,
                        tiltDegrees = 0f,
                        onClick = onOpenTemplatesClick,
                        modifier = Modifier
                            .zIndex(4f)
                            .testTag("quick_action_prompt_templates"),
                        icon = { tint ->
                            Text(
                                text = "✦",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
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
private fun StackedQuickCard(
    label: String,
    accentColor: Color,
    stackIndex: Int,
    isFrontCard: Boolean,
    widthFraction: Float,
    horizontalOffset: Dp,
    tiltDegrees: Float,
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
        label = "quick_card_press_scale"
    )

    val depthFraction = stackIndex / 3f
    val cardColor = if (isDark) {
        lerp(
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.surfaceVariant,
            0.35f + depthFraction * 0.55f
        )
    } else {
        lerp(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
            MaterialTheme.colorScheme.surface,
            0.30f + depthFraction * 0.70f
        )
    }

    val borderColor = lerp(
        MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.55f else 0.48f),
        accentColor.copy(alpha = if (isDark) 0.52f else 0.42f),
        if (isFrontCard) 0.42f else 0.24f
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        color = cardColor,
        tonalElevation = (1 + stackIndex).dp,
        shadowElevation = if (isDark) (2 + stackIndex).dp else (2 + stackIndex * 1.5f).dp,
        border = BorderStroke(width = if (isFrontCard) 1.dp else 0.85.dp, color = borderColor),
        modifier = modifier
            .fillMaxWidth(widthFraction)
            .offset(x = horizontalOffset)
            .graphicsLayer {
                rotationZ = tiltDegrees
                scaleX = scale
                scaleY = scale
            }
            .height(54.dp)
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 10.dp,
                    end = 10.dp,
                    top = if (isFrontCard) 8.dp else 6.dp,
                    bottom = if (isFrontCard) 8.dp else 14.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accentColor.copy(alpha = if (isDark) 0.18f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                icon(accentColor)
            }

            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isFrontCard) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 12.5.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

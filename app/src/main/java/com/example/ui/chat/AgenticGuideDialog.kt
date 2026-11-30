package com.example.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun AgenticGuideDialog(
    onTryPrompt: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0F766E).copy(alpha = 0.14f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFF0F766E),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Agentic Guide",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Autonomous capabilities & smart shortcuts in Prof Eddie",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_agentic_guide_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AgenticFeatureCard(
                        icon = Icons.Default.Search,
                        title = "Auto Web Search (Autonomous Browsing)",
                        description = "Automatically searches for real-time web information when your prompt asks about breaking news, weather, stocks, markets, or keywords such as search, news, weather, or stock.",
                        triggerHint = "Keywords: search, news, weather, stock, market",
                        samplePrompt = "Search latest AI technology news today",
                        accentColor = Color(0xFF0F766E),
                        testTag = "try_agentic_search_button",
                        onTryPrompt = {
                            onTryPrompt(it)
                            onDismiss()
                        }
                    )

                    AgenticFeatureCard(
                        icon = Icons.Default.Info,
                        title = "Smart Long-Term Memory",
                        description = "Automatically extracts and remembers your key preferences and context in the background for future conversations. Manage saved memories via the Memory button in the sidebar.",
                        triggerHint = "Automatically active in the background",
                        samplePrompt = "Remember that I prefer concise explanations with Kotlin code examples",
                        accentColor = Color(0xFF4F46E5),
                        testTag = "try_agentic_memory_button",
                        onTryPrompt = {
                            onTryPrompt(it)
                            onDismiss()
                        }
                    )

                    AgenticFeatureCard(
                        icon = Icons.Default.Email,
                        title = "Action-to-API Automation (Email & WhatsApp)",
                        description = "Detects intent to draft an email or WhatsApp message, then surfaces quick-action buttons (Open Email Draft / Send to WhatsApp) right below the AI response.",
                        triggerHint = "Keywords: email, mail, letter, whatsapp, wa",
                        samplePrompt = "Draft a project progress update email for my manager",
                        accentColor = Color(0xFFD97706),
                        testTag = "try_agentic_action_button",
                        onTryPrompt = {
                            onTryPrompt(it)
                            onDismiss()
                        }
                    )

                    AgenticFeatureCard(
                        icon = Icons.Default.Create,
                        title = "Inline Commands & Multimodal (+)",
                        description = "Use /draw <description> (or /image) to create images directly inside chat, or tap + to attach photos from Camera, Gallery, and documents from Files.",
                        triggerHint = "Commands: /draw, /image, or + button",
                        samplePrompt = "/draw Minimalist futuristic desk workspace with warm morning sunlight",
                        accentColor = Color(0xFF0284C7),
                        testTag = "try_agentic_draw_button",
                        onTryPrompt = {
                            onTryPrompt(it)
                            onDismiss()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
private fun AgenticFeatureCard(
    icon: ImageVector,
    title: String,
    description: String,
    triggerHint: String,
    samplePrompt: String,
    accentColor: Color,
    testTag: String,
    onTryPrompt: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentColor.copy(alpha = 0.12f)
            ) {
                Text(
                    text = triggerHint,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            OutlinedButton(
                onClick = { onTryPrompt(samplePrompt) },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(testTag)
            ) {
                Text(
                    text = "Try Prompt: \"${if (samplePrompt.length > 42) samplePrompt.take(39) + "..." else samplePrompt}\"",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }
        }
    }
}

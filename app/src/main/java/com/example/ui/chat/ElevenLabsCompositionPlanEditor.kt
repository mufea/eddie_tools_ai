package com.example.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CompositionPlanValidation
import com.example.data.ContextAdherence
import com.example.data.ElevenLabsMusicSpec
import com.example.data.MusicCompositionChunk
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.UUID

@Composable
fun ElevenLabsCompositionPlanEditor(
    chunks: List<MusicCompositionChunk>,
    validation: CompositionPlanValidation,
    isSubscribed: Boolean,
    onChunksChange: (List<MusicCompositionChunk>) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    var expandedChunkIds by remember {
        mutableStateOf(setOfNotNull(chunks.firstOrNull()?.id))
    }
    var showWritingGuide by remember { mutableStateOf(false) }
    var showJsonPreview by remember { mutableStateOf(false) }
    var copiedJson by remember { mutableStateOf(false) }

    val totalMs = validation.totalDurationMs
    val remainingSongMs = (ElevenLabsMusicSpec.MAX_TOTAL_DURATION_MS - totalMs).coerceAtLeast(0)
    val canAddChunk = chunks.size < ElevenLabsMusicSpec.MAX_CHUNKS &&
        remainingSongMs >= ElevenLabsMusicSpec.MIN_CHUNK_DURATION_MS

    val totalDurationValid = totalMs in ElevenLabsMusicSpec.MIN_TOTAL_DURATION_MS..ElevenLabsMusicSpec.MAX_TOTAL_DURATION_MS
    val badgeColor = if (isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFFFB100)
    val badgeTextColor = if (isSubscribed) MaterialTheme.colorScheme.onPrimary else Color(0xFF111111)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("elevenlabs_composition_plan_editor"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Composition Plan Header & Telemetry Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Composition Plan (Chunks)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Ordered sections (max 30 chunks · 3s–10m total)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { showWritingGuide = !showWritingGuide },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp).testTag("toggle_lyrics_guide_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Toggle writing lyrics guide",
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (showWritingGuide) "Hide Guide" else "Guide",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        OutlinedButton(
                            onClick = { showJsonPreview = !showJsonPreview },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp).testTag("toggle_json_preview_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = "Toggle JSON preview",
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (showJsonPreview) "Hide JSON" else "JSON",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                // Telemetry Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryPill(
                        label = "Chunks: ${chunks.size}/${ElevenLabsMusicSpec.MAX_CHUNKS}",
                        isError = chunks.isEmpty() || chunks.size > ElevenLabsMusicSpec.MAX_CHUNKS
                    )
                    TelemetryPill(
                        label = "Total: ${ElevenLabsMusicSpec.formatDurationReadable(totalMs)} / 10m",
                        isError = !totalDurationValid
                    )
                    TelemetryPill(
                        label = "Range: 3s–120s / chunk",
                        isError = false
                    )
                }

                // Expandable Writing Lyrics & Styles Reference Guide
                AnimatedVisibility(visible = showWritingGuide) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Writing Lyrics & Chunk Styles Reference",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "• Chunk #1 sets the overall tone & genre — aim for 6–7+ positive_styles (append 'great production quality').\n" +
                                    "• Section names in square brackets: [Verse 1], [Chorus], [Bridge]\n" +
                                    "• Lyrics separated by line breaks; phonetic sounds in parentheses: (hmmm hmmm), (ooh)\n" +
                                    "• Short inline cues in curly braces: {guitar solo}, {scratching}, {instrumental break}\n" +
                                    "• Broad traits (vocal style, genre, instruments) go in positive_styles, not parentheses.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Correct:\n" +
                                        "text: \"[Verse]\\nI've been waiting\\n{instrumental break}\\nfor you\"\n" +
                                        "positive_styles: [\"soft female vocals\", ...]",
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }
                }

                // Expandable Live JSON Payload Preview
                AnimatedVisibility(visible = showJsonPreview) {
                    val prettyJson = remember(chunks) {
                        ElevenLabsMusicSpec.toCompositionPlanJson(chunks).toString(2)
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "composition_plan JSON",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                TextButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(prettyJson))
                                        copiedJson = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text(
                                        text = if (copiedJson) "Copied!" else "Copy JSON",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            Text(
                                text = prettyJson,
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Quick Song Starter Templates
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Quick Song Structure Templates:",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ElevenLabsMusicSpec.PRESET_TEMPLATES.forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .widthIn(min = 160.dp, max = 220.dp)
                                    .clickable {
                                        val clonedChunks = preset.chunks.map {
                                            it.copy(id = UUID.randomUUID().toString())
                                        }
                                        expandedChunkIds = setOfNotNull(clonedChunks.firstOrNull()?.id)
                                        onChunksChange(clonedChunks)
                                    }
                                    .testTag("music_preset_${preset.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = preset.title,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (preset.isPro) {
                                            Surface(
                                                color = badgeColor,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "PRO",
                                                    color = badgeTextColor,
                                                    fontSize = 7.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Ordered Chunks List
        chunks.forEachIndexed { index, chunk ->
            val isExpanded = chunk.id in expandedChunkIds
            ElevenLabsChunkCard(
                index = index,
                totalCount = chunks.size,
                chunk = chunk,
                isExpanded = isExpanded,
                notice = validation.chunkNotices[chunk.id],
                onToggleExpand = {
                    expandedChunkIds = if (isExpanded) {
                        expandedChunkIds - chunk.id
                    } else {
                        expandedChunkIds + chunk.id
                    }
                },
                onChunkChange = { updated ->
                    val next = chunks.toMutableList()
                    next[index] = updated
                    onChunksChange(next)
                },
                onMoveUp = {
                    if (index > 0) {
                        val next = chunks.toMutableList()
                        val item = next.removeAt(index)
                        next.add(index - 1, item)
                        onChunksChange(next)
                    }
                },
                onMoveDown = {
                    if (index < chunks.size - 1) {
                        val next = chunks.toMutableList()
                        val item = next.removeAt(index)
                        next.add(index + 1, item)
                        onChunksChange(next)
                    }
                },
                onDuplicate = {
                    if (chunks.size < ElevenLabsMusicSpec.MAX_CHUNKS) {
                        val safeDuration = chunk.durationMs.coerceAtMost(
                            remainingSongMs.coerceAtLeast(ElevenLabsMusicSpec.MIN_CHUNK_DURATION_MS)
                        )
                        val copyChunk = chunk.copy(
                            id = UUID.randomUUID().toString(),
                            durationMs = safeDuration
                        )
                        val next = chunks.toMutableList()
                        next.add(index + 1, copyChunk)
                        expandedChunkIds = expandedChunkIds + copyChunk.id
                        onChunksChange(next)
                    }
                },
                onRemove = {
                    if (chunks.size > 1) {
                        val next = chunks.toMutableList()
                        next.removeAt(index)
                        expandedChunkIds = expandedChunkIds - chunk.id
                        onChunksChange(next)
                    }
                }
            )
        }

        // Add Chunk Action
        OutlinedButton(
            onClick = {
                val suggestedTag = ElevenLabsMusicSpec.nextSuggestedSectionTag(chunks)
                val defaultDur = 15_000.coerceAtMost(remainingSongMs)
                    .coerceIn(ElevenLabsMusicSpec.MIN_CHUNK_DURATION_MS, ElevenLabsMusicSpec.MAX_CHUNK_DURATION_MS)
                val newChunk = MusicCompositionChunk(
                    text = "$suggestedTag\n",
                    durationMs = defaultDur,
                    positiveStyles = emptyList(),
                    negativeStyles = emptyList(),
                    contextAdherence = ContextAdherence.HIGH
                )
                expandedChunkIds = expandedChunkIds + newChunk.id
                onChunksChange(chunks + newChunk)
            },
            enabled = canAddChunk,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("add_music_chunk_button")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add chunk",
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = when {
                    chunks.size >= ElevenLabsMusicSpec.MAX_CHUNKS ->
                        "Maximum 30 Chunks Reached"
                    remainingSongMs < ElevenLabsMusicSpec.MIN_CHUNK_DURATION_MS ->
                        "10-Minute Song Cap Reached (600,000 ms)"
                    else ->
                        "Add Section Chunk (${chunks.size}/${ElevenLabsMusicSpec.MAX_CHUNKS})"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
        }

        // Plan-level Validation Errors (e.g. >10 minutes or empty chunk)
        if (validation.errors.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Composition plan validation error",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = validation.errors.joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryPill(
    label: String,
    isError: Boolean
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isError) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 0.9.dp,
            color = if (isError) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
            }
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        )
    }
}

package com.example.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SttCatalog
import com.example.data.SttSpeakerBlock
import com.example.data.db.TranscriptionEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

internal enum class SttCaptureMode {
    LIVE_MIC,
    AUDIO_FILE
}

internal enum class SttTranscriptViewMode(val label: String) {
    TEXT("Text"),
    SPEAKERS("Speakers"),
    SRT("SRT")
}

@Composable
internal fun SttMicGlyphIcon(
    tint: Color,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.095f
        val capW = w * 0.34f
        val capH = h * 0.46f
        val capLeft = (w - capW) / 2f
        val capTop = h * 0.12f
        drawRoundRect(
            color = tint,
            topLeft = Offset(capLeft, capTop),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(capW / 2f, capW / 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val arcPath = Path().apply {
            moveTo(w * 0.22f, h * 0.44f)
            cubicTo(w * 0.22f, h * 0.76f, w * 0.78f, h * 0.76f, w * 0.78f, h * 0.44f)
        }
        drawPath(
            path = arcPath,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.5f, h * 0.69f),
            end = Offset(w * 0.5f, h * 0.87f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.33f, h * 0.87f),
            end = Offset(w * 0.67f, h * 0.87f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
internal fun SttKeyIcon(
    tint: Color,
    size: Dp = 18.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.10f
        drawCircle(
            color = tint,
            radius = w * 0.21f,
            center = Offset(w * 0.31f, h * 0.52f),
            style = Stroke(width = stroke)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.52f, h * 0.52f),
            end = Offset(w * 0.89f, h * 0.52f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.72f, h * 0.52f),
            end = Offset(w * 0.72f, h * 0.70f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.86f, h * 0.52f),
            end = Offset(w * 0.86f, h * 0.66f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
internal fun SttWaveformBars(
    isActive: Boolean,
    level: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "stt_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "stt_phase"
    )
    val smoothLevel by animateFloatAsState(
        targetValue = if (isActive) level.coerceIn(0.18f, 1f) else 0.08f,
        animationSpec = tween(120),
        label = "stt_level"
    )
    val inactiveColor = color.copy(alpha = 0.28f)

    Canvas(modifier = modifier) {
        val barCount = 24
        val gap = 4.dp.toPx()
        val totalGap = gap * (barCount - 1)
        val barWidth = ((size.width - totalGap) / barCount).coerceAtLeast(2.dp.toPx())
        val centerY = size.height / 2f
        val maxHalf = size.height * 0.44f

        for (i in 0 until barCount) {
            val norm = i.toFloat() / (barCount - 1)
            val envelope = 1f - abs(norm - 0.5f) * 1.45f
            val wave = if (isActive) {
                (0.35f + 0.65f * abs(sin(phase + i * 0.52f))) * smoothLevel
            } else {
                0.16f + 0.14f * abs(sin(i * 0.85f))
            }
            val barHalf = (maxHalf * envelope.coerceAtLeast(0.2f) * wave).coerceAtLeast(3.dp.toPx())
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = if (isActive) color else inactiveColor,
                topLeft = Offset(x, centerY - barHalf),
                size = Size(barWidth, barHalf * 2f),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
internal fun SttModeSegmentedBar(
    selectedMode: SttCaptureMode,
    onSelectMode: (SttCaptureMode) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SttModeTab(
                label = "Live Mic (Free)",
                selected = selectedMode == SttCaptureMode.LIVE_MIC,
                testTag = "stt_mode_live_mic",
                modifier = Modifier.weight(1f),
                onClick = { onSelectMode(SttCaptureMode.LIVE_MIC) }
            )
            SttModeTab(
                label = "Upload / Record AI",
                selected = selectedMode == SttCaptureMode.AUDIO_FILE,
                testTag = "stt_mode_audio_file",
                modifier = Modifier.weight(1f),
                onClick = { onSelectMode(SttCaptureMode.AUDIO_FILE) }
            )
        }
    }
}

@Composable
private fun SttModeTab(
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        tonalElevation = if (selected) 2.dp else 0.dp,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) else null
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SttTranscriptWorkspaceCard(
    title: String,
    onTitleChange: (String) -> Unit,
    transcriptText: String,
    onTranscriptChange: (String) -> Unit,
    speakerBlocks: List<SttSpeakerBlock>,
    srtContent: String,
    durationSeconds: Double,
    viewMode: SttTranscriptViewMode,
    onViewModeChange: (SttTranscriptViewMode) -> Unit,
    onCopyText: (String) -> Unit,
    onShareText: (String, String) -> Unit,
    onSaveLiveTranscript: (() -> Unit)?,
    onSendToChat: (String) -> Unit,
    onSummarizeInChat: (String) -> Unit,
    onExtractActionsInChat: (String) -> Unit,
    onSendToVoiceover: (String) -> Unit,
    onClear: () -> Unit
) {
    val wordCount = remember(transcriptText) {
        transcriptText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val hasSpeakers = speakerBlocks.isNotEmpty()
    val effectiveSrt = remember(srtContent, speakerBlocks, transcriptText, durationSeconds) {
        srtContent.ifBlank { SttCatalog.buildSrt(speakerBlocks, transcriptText, durationSeconds) }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Transcript",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (wordCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "$wordCount words",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    if (transcriptText.isNotBlank()) {
                        IconButton(
                            onClick = onClear,
                            modifier = Modifier.testTag("stt_clear_transcript_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear transcript",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stt_title_input"),
                placeholder = { Text("Untitled transcript...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SttTranscriptViewMode.entries.forEach { mode ->
                    val enabled = when (mode) {
                        SttTranscriptViewMode.SPEAKERS -> hasSpeakers
                        SttTranscriptViewMode.SRT -> transcriptText.isNotBlank()
                        SttTranscriptViewMode.TEXT -> true
                    }
                    val selected = viewMode == mode
                    Surface(
                        onClick = { if (enabled) onViewModeChange(mode) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("stt_view_mode_${mode.name.lowercase()}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) 0.5f else 0.25f)
                    ) {
                        Text(
                            text = mode.label,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (!enabled) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            else if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (viewMode) {
                SttTranscriptViewMode.TEXT -> {
                    OutlinedTextField(
                        value = transcriptText,
                        onValueChange = onTranscriptChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 300.dp)
                            .testTag("stt_transcript_input"),
                        placeholder = { Text("Your transcribed text will appear here. You can also edit it before sending to Chat or Voiceover Studio.") },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                SttTranscriptViewMode.SPEAKERS -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            speakerBlocks.forEach { block ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = block.speakerLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${SttCatalog.formatTimestamp(block.startSeconds)} – ${SttCatalog.formatTimestamp(block.endSeconds)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = block.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
                SttTranscriptViewMode.SRT -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    ) {
                        Text(
                            text = effectiveSrt.ifBlank { "No subtitle content yet." },
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            AnimatedVisibility(visible = transcriptText.isNotBlank()) {
                Column(modifier = Modifier.padding(top = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val activeExport = when (viewMode) {
                            SttTranscriptViewMode.SRT -> effectiveSrt
                            SttTranscriptViewMode.SPEAKERS -> speakerBlocks.joinToString("\n\n") {
                                "[${SttCatalog.formatTimestamp(it.startSeconds)}] ${it.speakerLabel}: ${it.text}"
                            }
                            SttTranscriptViewMode.TEXT -> transcriptText
                        }
                        OutlinedButton(
                            onClick = { onCopyText(activeExport) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("stt_copy_button"),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Text(if (viewMode == SttTranscriptViewMode.SRT) "Copy SRT" else "Copy", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val label = if (viewMode == SttTranscriptViewMode.SRT) "${title.ifBlank { "transcript" }}.srt" else title.ifBlank { "Transcript" }
                                onShareText(activeExport, label)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("stt_share_button"),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share", maxLines = 1)
                        }
                        if (onSaveLiveTranscript != null) {
                            Button(
                                onClick = onSaveLiveTranscript,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("stt_save_history_button"),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save", maxLines = 1)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Send to other tools",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SttActionChip(
                            label = "Send to Chat",
                            testTag = "stt_send_to_chat_button",
                            onClick = { onSendToChat(transcriptText) }
                        )
                        SttActionChip(
                            label = "Summarize",
                            testTag = "stt_summarize_button",
                            onClick = { onSummarizeInChat(transcriptText) }
                        )
                        SttActionChip(
                            label = "Action Items",
                            testTag = "stt_action_items_button",
                            onClick = { onExtractActionsInChat(transcriptText) }
                        )
                        SttActionChip(
                            label = "Send to Voiceover",
                            testTag = "stt_send_to_voiceover_button",
                            onClick = { onSendToVoiceover(transcriptText) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SttActionChip(
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Send,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun SttHistoryCard(
    item: TranscriptionEntity,
    onLoad: () -> Unit,
    onDelete: () -> Unit
) {
    val dateLabel = remember(item.timestamp) {
        SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(item.timestamp))
    }
    val sourceBadge = when (item.sourceType) {
        "recorded" -> "Recorded"
        "uploaded" -> "Uploaded"
        else -> "Live Mic"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onLoad)
            .testTag("stt_history_item_${item.id.take(8)}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = sourceBadge,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        text = "${item.wordCount} words • $dateLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onLoad,
                modifier = Modifier.testTag("stt_history_open_${item.id.take(8)}")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Open transcript",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("stt_history_delete_${item.id.take(8)}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete transcript",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun SttElevenLabsKeyDialog(
    currentKey: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var keyDraft by remember(currentKey) { mutableStateOf(currentKey) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ElevenLabs API Key") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Set your ElevenLabs API key to transcribe uploaded or recorded audio files directly using Scribe v1 with speaker diarization & SRT timestamps. Leave blank to use the backend proxy route.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = keyDraft,
                    onValueChange = { keyDraft = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stt_api_key_input"),
                    label = { Text("xi-api-key") },
                    placeholder = { Text("sk_...") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(keyDraft.trim())
                    onDismiss()
                },
                modifier = Modifier.testTag("stt_api_key_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

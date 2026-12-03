package com.example.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChunkValidationNotice
import com.example.data.ContextAdherence
import com.example.data.ElevenLabsMusicSpec
import com.example.data.MusicCompositionChunk
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ElevenLabsChunkCard(
    index: Int,
    totalCount: Int,
    chunk: MusicCompositionChunk,
    isExpanded: Boolean,
    notice: ChunkValidationNotice?,
    onToggleExpand: () -> Unit,
    onChunkChange: (MusicCompositionChunk) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onRemove: () -> Unit
) {
    val isFirstChunk = index == 0
    val sectionLabel = remember(chunk.text) {
        ElevenLabsMusicSpec.extractSectionTag(chunk.text) ?: "Untitled Section"
    }
    var positiveStyleDraft by remember(chunk.id) { mutableStateOf("") }
    var negativeStyleDraft by remember(chunk.id) { mutableStateOf("") }
    var durationMsText by remember(chunk.id, chunk.durationMs) {
        mutableStateOf(chunk.durationMs.toString())
    }
    var showNegativeEditor by remember(chunk.id) {
        mutableStateOf(chunk.negativeStyles.isNotEmpty())
    }

    val cardBorderColor = when {
        notice?.emptyText == true || notice?.invalidDuration == true ->
            MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
        isFirstChunk ->
            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        isExpanded ->
            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        else ->
            MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("music_chunk_card_${index + 1}"),
        shape = RoundedCornerShape(14.dp),
        color = if (isFirstChunk) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
        },
        border = BorderStroke(
            width = if (isFirstChunk || isExpanded) 1.25.dp else 1.dp,
            color = cardBorderColor
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Chunk Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("music_chunk_header_${index + 1}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            if (isFirstChunk) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.secondaryContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isFirstChunk) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = sectionLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isFirstChunk) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(5.dp),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "Tone Setter",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${ElevenLabsMusicSpec.formatDurationReadable(chunk.durationMs)} (${chunk.durationMs}ms) • +${chunk.positiveStyles.size} styles" +
                            (if (chunk.negativeStyles.isNotEmpty()) " • -${chunk.negativeStyles.size} avoid" else "") +
                            " • ${chunk.contextAdherence.displayLabel} adherence",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Collapse chunk ${index + 1}" else "Expand chunk ${index + 1}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                    // Reorder & Actions Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = onMoveUp,
                                enabled = index > 0,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp).testTag("chunk_move_up_${index + 1}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowUp,
                                    contentDescription = "Move chunk up",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("Up", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = onMoveDown,
                                enabled = index < totalCount - 1,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp).testTag("chunk_move_down_${index + 1}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Move chunk down",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("Down", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (totalCount < ElevenLabsMusicSpec.MAX_CHUNKS) {
                                OutlinedButton(
                                    onClick = onDuplicate,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp).testTag("chunk_duplicate_${index + 1}")
                                ) {
                                    Text("Duplicate", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (totalCount > 1) {
                                IconButton(
                                    onClick = onRemove,
                                    modifier = Modifier.size(34.dp).testTag("chunk_remove_${index + 1}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Remove chunk ${index + 1}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 1. text (Section, Lyrics & Inline Directions)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Text • Section, Lyrics & Inline Cues",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${chunk.text.lines().size} lines",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Quick insert chips for [Section], {inline cue}, and (phonetic)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ElevenLabsMusicSpec.SECTION_TAG_SUGGESTIONS.forEach { tag ->
                                SuggestionChipPill(
                                    label = tag,
                                    highlight = true,
                                    onClick = {
                                        val updatedText = insertSectionTag(chunk.text, tag)
                                        onChunkChange(chunk.copy(text = updatedText))
                                    }
                                )
                            }
                            ElevenLabsMusicSpec.INLINE_CUE_SUGGESTIONS.forEach { cue ->
                                SuggestionChipPill(
                                    label = cue,
                                    highlight = false,
                                    onClick = {
                                        val updatedText = appendTokenLine(chunk.text, cue)
                                        onChunkChange(chunk.copy(text = updatedText))
                                    }
                                )
                            }
                            ElevenLabsMusicSpec.PHONETIC_CUE_SUGGESTIONS.forEach { sound ->
                                SuggestionChipPill(
                                    label = sound,
                                    highlight = false,
                                    onClick = {
                                        val updatedText = appendTokenLine(chunk.text, sound)
                                        onChunkChange(chunk.copy(text = updatedText))
                                    }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = chunk.text,
                            onValueChange = { onChunkChange(chunk.copy(text = it)) },
                            placeholder = {
                                Text(
                                    "[Verse 1]\nI've been waiting\n{instrumental break}\nfor you (ooh)",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            minLines = 3,
                            maxLines = 8,
                            isError = notice?.emptyText == true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chunk_text_input_${index + 1}"),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                            )
                        )

                        Text(
                            text = "Format: [Section] in brackets, lyrics separated by line breaks, (phonetics) in parentheses, {inline cues} in curly braces.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (notice?.hasParenthesisDirectionWarning == true) {
                            InlineGuidanceBanner(
                                isError = false,
                                message = "Use {curly braces} for inline cues (e.g. {instrumental break}) and move vocal or genre descriptions to Positive Styles instead of parentheses."
                            )
                        } else if (notice?.missingSectionTag == true) {
                            InlineGuidanceBanner(
                                isError = false,
                                message = "Tip: Start with a section tag in square brackets, such as [Verse 1] or [Chorus]."
                            )
                        } else if (notice?.emptyText == true) {
                            InlineGuidanceBanner(
                                isError = true,
                                message = "Chunk text is required. Add a [Section] header and lyrics or {instrumental} cues."
                            )
                        }
                    }

                    // 2. duration_ms (3,000 - 120,000 ms)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Duration (ms) • Chunk Length",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${ElevenLabsMusicSpec.formatDurationReadable(chunk.durationMs)} (${chunk.durationMs} ms)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (notice?.invalidDuration == true) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }

                        Slider(
                            value = chunk.durationMs.coerceIn(
                                ElevenLabsMusicSpec.MIN_CHUNK_DURATION_MS,
                                ElevenLabsMusicSpec.MAX_CHUNK_DURATION_MS
                            ).toFloat(),
                            onValueChange = { raw ->
                                val snapped = ((raw / 1000f).roundToInt() * 1000)
                                    .coerceIn(ElevenLabsMusicSpec.MIN_CHUNK_DURATION_MS, ElevenLabsMusicSpec.MAX_CHUNK_DURATION_MS)
                                durationMsText = snapped.toString()
                                onChunkChange(chunk.copy(durationMs = snapped))
                            },
                            valueRange = ElevenLabsMusicSpec.MIN_CHUNK_DURATION_MS.toFloat()..ElevenLabsMusicSpec.MAX_CHUNK_DURATION_MS.toFloat(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chunk_duration_slider_${index + 1}")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = durationMsText,
                                onValueChange = { typed ->
                                    val digitsOnly = typed.filter { it.isDigit() }.take(6)
                                    durationMsText = digitsOnly
                                    val parsed = digitsOnly.toIntOrNull()
                                    if (parsed != null) {
                                        onChunkChange(chunk.copy(durationMs = parsed))
                                    }
                                },
                                label = { Text("ms (3,000–120,000)") },
                                singleLine = true,
                                isError = notice?.invalidDuration == true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .width(150.dp)
                                    .testTag("chunk_duration_ms_input_${index + 1}")
                            )

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(5_000, 15_000, 30_000, 60_000, 120_000).forEach { presetMs ->
                                    val isSelected = chunk.durationMs == presetMs
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier
                                            .clickable {
                                                durationMsText = presetMs.toString()
                                                onChunkChange(chunk.copy(durationMs = presetMs))
                                            }
                                            .testTag("chunk_duration_preset_${index + 1}_${presetMs}")
                                    ) {
                                        Text(
                                            text = "${presetMs / 1000}s",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (notice?.invalidDuration == true) {
                            InlineGuidanceBanner(
                                isError = true,
                                message = "Each chunk must be between 3,000 ms (3s) and 120,000 ms (120s)."
                            )
                        }
                    }

                    // 3. positive_styles (array, max 50)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Positive Styles • Include (${chunk.positiveStyles.size}/${ElevenLabsMusicSpec.MAX_STYLES_PER_LIST})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (isFirstChunk) {
                                Text(
                                    text = if (chunk.positiveStyles.size >= ElevenLabsMusicSpec.RECOMMENDED_EARLY_STYLES_COUNT) {
                                        "Strong foundation ✓"
                                    } else {
                                        "Aim for 6–7+ styles"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (chunk.positiveStyles.size >= ElevenLabsMusicSpec.RECOMMENDED_EARLY_STYLES_COUNT) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.tertiary
                                    }
                                )
                            }
                        }

                        if (isFirstChunk && chunk.positiveStyles.size < ElevenLabsMusicSpec.RECOMMENDED_EARLY_STYLES_COUNT) {
                            InlineGuidanceBanner(
                                isError = false,
                                message = "Chunk #1 sets the overall tone & genre for the whole song. Aim for 6–7+ styles (e.g. genre, vocal style, BPM, instruments, 'great production quality')."
                            )
                        }

                        StyleTagInputRow(
                            value = positiveStyleDraft,
                            placeholder = "Add style (e.g. soft female vocals, 110 BPM)",
                            enabled = chunk.positiveStyles.size < ElevenLabsMusicSpec.MAX_STYLES_PER_LIST,
                            testTagPrefix = "chunk_positive_style_${index + 1}",
                            onValueChange = { positiveStyleDraft = it },
                            onCommit = {
                                val next = mergeStyleTokens(chunk.positiveStyles, positiveStyleDraft, ElevenLabsMusicSpec.MAX_STYLES_PER_LIST)
                                positiveStyleDraft = ""
                                onChunkChange(chunk.copy(positiveStyles = next))
                            }
                        )

                        if (chunk.positiveStyles.isNotEmpty()) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                chunk.positiveStyles.forEach { style ->
                                    RemovableStyleChip(
                                        label = style,
                                        isNegative = false,
                                        onRemove = {
                                            onChunkChange(chunk.copy(positiveStyles = chunk.positiveStyles - style))
                                        }
                                    )
                                }
                            }
                        }

                        // Quick suggestions for positive styles
                        val remainingSuggestions = remember(chunk.positiveStyles) {
                            val existing = chunk.positiveStyles.map { it.lowercase() }.toSet()
                            ElevenLabsMusicSpec.POSITIVE_STYLE_SUGGESTIONS.filter { it.lowercase() !in existing }
                        }
                        if (remainingSuggestions.isNotEmpty() && chunk.positiveStyles.size < ElevenLabsMusicSpec.MAX_STYLES_PER_LIST) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                remainingSuggestions.forEach { suggestion ->
                                    SuggestionChipPill(
                                        label = "+ $suggestion",
                                        highlight = suggestion == "great production quality",
                                        onClick = {
                                            val next = mergeStyleTokens(chunk.positiveStyles, suggestion, ElevenLabsMusicSpec.MAX_STYLES_PER_LIST)
                                            onChunkChange(chunk.copy(positiveStyles = next))
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 4. negative_styles (array, max 50, defaults to empty)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showNegativeEditor = !showNegativeEditor },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Negative Styles • Avoid (${chunk.negativeStyles.size}/${ElevenLabsMusicSpec.MAX_STYLES_PER_LIST})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (showNegativeEditor) "Hide" else if (chunk.negativeStyles.isEmpty()) "Defaults to empty (+ Add)" else "Show",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        AnimatedVisibility(visible = showNegativeEditor) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                StyleTagInputRow(
                                    value = negativeStyleDraft,
                                    placeholder = "Avoid style (e.g. autotune, heavy distortion)",
                                    enabled = chunk.negativeStyles.size < ElevenLabsMusicSpec.MAX_STYLES_PER_LIST,
                                    testTagPrefix = "chunk_negative_style_${index + 1}",
                                    onValueChange = { negativeStyleDraft = it },
                                    onCommit = {
                                        val next = mergeStyleTokens(chunk.negativeStyles, negativeStyleDraft, ElevenLabsMusicSpec.MAX_STYLES_PER_LIST)
                                        negativeStyleDraft = ""
                                        onChunkChange(chunk.copy(negativeStyles = next))
                                    }
                                )

                                if (chunk.negativeStyles.isNotEmpty()) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        chunk.negativeStyles.forEach { style ->
                                            RemovableStyleChip(
                                                label = style,
                                                isNegative = true,
                                                onRemove = {
                                                    onChunkChange(chunk.copy(negativeStyles = chunk.negativeStyles - style))
                                                }
                                            )
                                        }
                                    }
                                }

                                val remainingNegative = remember(chunk.negativeStyles) {
                                    val existing = chunk.negativeStyles.map { it.lowercase() }.toSet()
                                    ElevenLabsMusicSpec.NEGATIVE_STYLE_SUGGESTIONS.filter { it.lowercase() !in existing }
                                }
                                if (remainingNegative.isNotEmpty() && chunk.negativeStyles.size < ElevenLabsMusicSpec.MAX_STYLES_PER_LIST) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        remainingNegative.forEach { suggestion ->
                                            SuggestionChipPill(
                                                label = "+ $suggestion",
                                                highlight = false,
                                                onClick = {
                                                    val next = mergeStyleTokens(chunk.negativeStyles, suggestion, ElevenLabsMusicSpec.MAX_STYLES_PER_LIST)
                                                    onChunkChange(chunk.copy(negativeStyles = next))
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. context_adherence (low, medium, high [default])
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Context Adherence",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ContextAdherence.entries.forEach { level ->
                                val selected = chunk.contextAdherence == level
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            onChunkChange(chunk.copy(contextAdherence = level))
                                        }
                                        .testTag("chunk_context_adherence_${index + 1}_${level.apiValue}"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = if (level == ContextAdherence.HIGH) "High (Default)" else level.displayLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = chunk.contextAdherence.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleTagInputRow(
    value: String,
    placeholder: String,
    enabled: Boolean,
    testTagPrefix: String,
    onValueChange: (String) -> Unit,
    onCommit: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            singleLine = true,
            enabled = enabled,
            shape = RoundedCornerShape(10.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (value.isNotBlank()) onCommit() }),
            modifier = Modifier
                .weight(1f)
                .testTag("${testTagPrefix}_input")
        )
        FilledTonalIconButton(
            onClick = { if (value.isNotBlank()) onCommit() },
            enabled = enabled && value.isNotBlank(),
            modifier = Modifier
                .size(48.dp)
                .testTag("${testTagPrefix}_add_btn")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add style tag"
            )
        }
    }
}

@Composable
private fun RemovableStyleChip(
    label: String,
    isNegative: Boolean,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isNegative) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        },
        border = BorderStroke(
            width = 0.8.dp,
            color = if (isNegative) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .clickable { onRemove() }
                .padding(start = 9.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = if (isNegative) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
            )
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove $label",
                tint = if (isNegative) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun SuggestionChipPill(
    label: String,
    highlight: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (highlight) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (highlight) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            }
        ),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun InlineGuidanceBanner(
    isError: Boolean,
    message: String
) {
    Surface(
        color = if (isError) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        },
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            width = 0.8.dp,
            color = if (isError) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = if (isError) Icons.Default.Warning else Icons.Default.Info,
                contentDescription = null,
                tint = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(15.dp).padding(top = 1.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.labelSmall,
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }
}

private fun mergeStyleTokens(
    current: List<String>,
    rawInput: String,
    maxSize: Int
): List<String> {
    val incoming = rawInput.split(",")
        .map { it.trim() }
        .filter { it.isNotBlank() }
    if (incoming.isEmpty()) return current
    val existingLower = current.map { it.lowercase() }.toMutableSet()
    val updated = current.toMutableList()
    for (token in incoming) {
        if (updated.size >= maxSize) break
        if (existingLower.add(token.lowercase())) {
            updated.add(token)
        }
    }
    return updated
}

private fun insertSectionTag(currentText: String, tag: String): String {
    val trimmed = currentText.trimStart()
    return if (trimmed.startsWith("[")) {
        val closingIdx = trimmed.indexOf(']')
        if (closingIdx > 0) {
            val remainder = trimmed.substring(closingIdx + 1).trimStart('\n')
            if (remainder.isBlank()) "$tag\n" else "$tag\n$remainder"
        } else {
            "$tag\n$currentText"
        }
    } else if (trimmed.isBlank()) {
        "$tag\n"
    } else {
        "$tag\n$trimmed"
    }
}

private fun appendTokenLine(currentText: String, cue: String): String {
    if (currentText.isBlank()) return cue
    val normalized = currentText.trimEnd()
    return "$normalized\n$cue"
}

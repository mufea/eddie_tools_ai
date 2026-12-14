package com.example.ui.chat

import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ThemedDropdownDefaults
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin

private enum class VoiceDictationPhase {
    LISTENING,
    CAPTURED,
    ERROR
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceDictationSheet(
    initialLanguage: AppLanguage,
    isVoiceAiTab: Boolean,
    onInsertText: (String) -> Unit,
    onSendText: (String) -> Unit,
    onFallbackToSystemStt: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var phase by remember { mutableStateOf(VoiceDictationPhase.LISTENING) }
    var selectedLanguage by remember(initialLanguage) { mutableStateOf(initialLanguage) }
    var languageMenuExpanded by remember { mutableStateOf(false) }

    var committedText by remember { mutableStateOf("") }
    var livePartialText by remember { mutableStateOf("") }
    var rawRmsLevel by remember { mutableFloatStateOf(0.08f) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var listenSessionId by remember { mutableIntStateOf(0) }

    val displayTranscript = remember(committedText, livePartialText) {
        when {
            committedText.isBlank() -> livePartialText.trim()
            livePartialText.isBlank() -> committedText.trim()
            else -> "${committedText.trim()} ${livePartialText.trim()}"
        }
    }

    // Hold SpeechRecognizer safely for the lifetime of this sheet
    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        } else {
            null
        }
    }

    val startListeningForSession: () -> Unit = {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            onFallbackToSystemStt()
        } else {
            errorMessage = null
            livePartialText = ""
            phase = VoiceDictationPhase.LISTENING
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, selectedLanguage.speechTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1300L)
            }
            runCatching {
                recognizer.cancel()
                recognizer.startListening(intent)
            }.onFailure {
                phase = VoiceDictationPhase.ERROR
                errorMessage = "Voice engine unavailable on this device."
            }
        }
    }

    DisposableEffect(speechRecognizer) {
        val recognizer = speechRecognizer
        if (recognizer != null) {
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    phase = VoiceDictationPhase.LISTENING
                    errorMessage = null
                }

                override fun onBeginningOfSpeech() {
                    phase = VoiceDictationPhase.LISTENING
                }

                override fun onRmsChanged(rmsdB: Float) {
                    // Android SpeechRecognizer typically reports rmsdB in ~[-2f, 12f]
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
                    rawRmsLevel = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    rawRmsLevel = 0.08f
                }

                override fun onError(error: Int) {
                    rawRmsLevel = 0.06f
                    val existing = displayTranscript
                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                            if (existing.isNotBlank()) {
                                committedText = existing
                                livePartialText = ""
                                phase = VoiceDictationPhase.CAPTURED
                            } else {
                                phase = VoiceDictationPhase.ERROR
                                errorMessage = "Didn't catch any speech. Tap the mic to try again."
                            }
                        }
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            phase = VoiceDictationPhase.ERROR
                            errorMessage = "Microphone permission is required for live dictation."
                        }
                        SpeechRecognizer.ERROR_AUDIO -> {
                            phase = VoiceDictationPhase.ERROR
                            errorMessage = "Audio input interrupted. Tap the mic to retry."
                        }
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                            phase = VoiceDictationPhase.ERROR
                            errorMessage = "Network speech service unavailable. Check connection or retry."
                        }
                        else -> {
                            if (existing.isNotBlank()) {
                                committedText = existing
                                livePartialText = ""
                                phase = VoiceDictationPhase.CAPTURED
                            } else {
                                phase = VoiceDictationPhase.ERROR
                                errorMessage = "Speech recognition paused. Tap the mic to continue."
                            }
                        }
                    }
                }

                override fun onResults(results: Bundle?) {
                    rawRmsLevel = 0.06f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull()?.trim().orEmpty()
                    if (best.isNotBlank()) {
                        committedText = if (committedText.isBlank()) best else "${committedText.trim()} $best"
                    } else if (livePartialText.isNotBlank()) {
                        committedText = if (committedText.isBlank()) livePartialText.trim() else "${committedText.trim()} ${livePartialText.trim()}"
                    }
                    livePartialText = ""
                    if (committedText.isNotBlank()) {
                        phase = VoiceDictationPhase.CAPTURED
                    } else {
                        phase = VoiceDictationPhase.ERROR
                        errorMessage = "Didn't catch any speech. Tap the mic to try again."
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        livePartialText = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
        }

        onDispose {
            runCatching {
                recognizer?.cancel()
                recognizer?.destroy()
            }
        }
    }

    LaunchedEffect(listenSessionId, selectedLanguage) {
        if (speechRecognizer == null) {
            onFallbackToSystemStt()
        } else {
            startListeningForSession()
        }
    }

    val smoothRms by animateFloatAsState(
        targetValue = if (phase == VoiceDictationPhase.LISTENING) rawRmsLevel else 0.05f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "smooth_rms"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "voice_orb_pulse")
    val ambientWave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_wave"
    )

    var showCursor by remember { mutableStateOf(true) }
    LaunchedEffect(phase) {
        if (phase == VoiceDictationPhase.LISTENING) {
            while (true) {
                showCursor = !showCursor
                delay(480L)
            }
        } else {
            showCursor = false
        }
    }

    val accentColor by animateColorAsState(
        targetValue = when (phase) {
            VoiceDictationPhase.LISTENING -> MaterialTheme.colorScheme.primary
            VoiceDictationPhase.CAPTURED -> Color(0xFF10B981)
            VoiceDictationPhase.ERROR -> MaterialTheme.colorScheme.error
        },
        label = "voice_phase_accent"
    )

    ModalBottomSheet(
        onDismissRequest = {
            runCatching { speechRecognizer?.cancel() }
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Sleek Top Status & Language Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accentColor.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        Text(
                            text = when (phase) {
                                VoiceDictationPhase.LISTENING -> "Listening…"
                                VoiceDictationPhase.CAPTURED -> "Voice Captured"
                                VoiceDictationPhase.ERROR -> "Paused"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = accentColor
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box {
                        Surface(
                            onClick = { languageMenuExpanded = true },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("voice_dictation_lang_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${selectedLanguage.shortBadge} · ${selectedLanguage.nativeName}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Change Speech Language",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = languageMenuExpanded,
                            onDismissRequest = { languageMenuExpanded = false },
                            shape = ThemedDropdownDefaults.MenuShape,
                            containerColor = ThemedDropdownDefaults.containerColor(),
                            border = ThemedDropdownDefaults.border()
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = lang.shortBadge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(lang.nativeName)
                                        }
                                    },
                                    onClick = {
                                        languageMenuExpanded = false
                                        selectedLanguage = lang
                                        listenSessionId++
                                    }
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            runCatching { speechRecognizer?.cancel() }
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("voice_dictation_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.close,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 2. Reactive Atmospheric Voice Orb + Live Equalizer Bars
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseRadius = 42.dp.toPx()
                    val energy = if (phase == VoiceDictationPhase.LISTENING) {
                        (smoothRms * 1.15f).coerceIn(0.08f, 1f)
                    } else {
                        0.06f
                    }
                    val breath = (sin(ambientWave) * 0.5f + 0.5f)

                    // Soft radial aura behind the orb
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.24f + energy * 0.16f),
                                accentColor.copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = baseRadius * (2.2f + energy * 0.7f)
                        ),
                        center = center,
                        radius = baseRadius * (2.2f + energy * 0.7f)
                    )

                    // Outer reactive pulse rings
                    val ring1Radius = baseRadius * (1.28f + energy * 0.35f + breath * 0.06f)
                    val ring2Radius = baseRadius * (1.58f + energy * 0.55f + breath * 0.08f)
                    drawCircle(
                        color = accentColor.copy(alpha = 0.28f + energy * 0.25f),
                        radius = ring1Radius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = 0.14f + energy * 0.18f),
                        radius = ring2Radius,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    // Symmetrical live equalizer bars left & right of center orb
                    val barCountSide = 7
                    val barWidth = 3.5.dp.toPx()
                    val barGap = 7.dp.toPx()
                    val orbGap = baseRadius + 16.dp.toPx()
                    val maxBarHeight = 44.dp.toPx()
                    val minBarHeight = 8.dp.toPx()

                    for (i in 0 until barCountSide) {
                        val wavePhase = ambientWave + i * 0.65f
                        val harmonic = abs(sin(wavePhase))
                        val falloff = 1f - (i.toFloat() / barCountSide.toFloat()) * 0.45f
                        val hFrac = if (phase == VoiceDictationPhase.LISTENING) {
                            (0.15f + energy * (0.45f + 0.55f * harmonic)) * falloff
                        } else {
                            0.12f * falloff
                        }
                        val barH = (minBarHeight + maxBarHeight * hFrac).coerceIn(minBarHeight, maxBarHeight)
                        val offsetFromCenter = orbGap + i * (barWidth + barGap)
                        val barColor = accentColor.copy(alpha = (0.38f + hFrac * 0.55f).coerceIn(0.25f, 0.95f))

                        // Right side bar
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(center.x + offsetFromCenter, center.y - barH / 2f),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                        // Left side bar
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(center.x - offsetFromCenter - barWidth, center.y - barH / 2f),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                    }
                }

                // Center Interactive Orb Button (Tap to Stop Listening or Start Fresh)
                Surface(
                    onClick = {
                        if (phase == VoiceDictationPhase.LISTENING) {
                            runCatching { speechRecognizer?.stopListening() }
                            if (displayTranscript.isNotBlank()) {
                                committedText = displayTranscript
                                livePartialText = ""
                                phase = VoiceDictationPhase.CAPTURED
                            } else {
                                phase = VoiceDictationPhase.ERROR
                                errorMessage = "Paused. Tap the mic to speak."
                            }
                        } else {
                            listenSessionId++
                        }
                    },
                    shape = CircleShape,
                    color = accentColor,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .size(78.dp)
                        .testTag("voice_dictation_orb_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when (phase) {
                            VoiceDictationPhase.LISTENING -> {
                                // Crisp Stop square inside glowing orb while actively recording
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.White)
                                )
                            }
                            VoiceDictationPhase.CAPTURED -> {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Speak More or Retry",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            VoiceDictationPhase.ERROR -> {
                                ChatGptMicIcon(
                                    tint = Color.White,
                                    size = 30.dp
                                )
                            }
                        }
                    }
                }
            }

            // Tap hint under orb
            Text(
                text = when (phase) {
                    VoiceDictationPhase.LISTENING -> "Tap stop when finished · Auto-pauses after speech"
                    VoiceDictationPhase.CAPTURED -> "Tap the green button to add more speech"
                    VoiceDictationPhase.ERROR -> "Tap the microphone to try again"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            // 3. Live Streaming Transcript Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (displayTranscript.isNotBlank()) {
                        accentColor.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LIVE TRANSCRIPT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (displayTranscript.isNotBlank()) {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        committedText = ""
                                        livePartialText = ""
                                        if (phase == VoiceDictationPhase.CAPTURED) {
                                            listenSessionId++
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 74.dp, max = 180.dp)
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = if (displayTranscript.isBlank()) Alignment.CenterStart else Alignment.TopStart
                    ) {
                        when {
                            displayTranscript.isNotBlank() -> {
                                val rendered = if (phase == VoiceDictationPhase.LISTENING && showCursor) {
                                    "$displayTranscript ▍"
                                } else {
                                    displayTranscript
                                }
                                Text(
                                    text = rendered,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 16.5.sp,
                                        lineHeight = 24.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            !errorMessage.isNullOrBlank() && phase == VoiceDictationPhase.ERROR -> {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            else -> {
                                Text(
                                    text = strings.speakNowPrompt,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Bottom Action Controls (48dp touch targets)
            val hasTranscript = displayTranscript.isNotBlank()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        runCatching { speechRecognizer?.cancel() }
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(if (hasTranscript && !isVoiceAiTab) 0.9f else 1f)
                        .heightIn(min = 48.dp)
                        .testTag("voice_dictation_cancel_btn")
                ) {
                    Text(strings.cancel, maxLines = 1)
                }

                AnimatedVisibility(visible = hasTranscript && !isVoiceAiTab) {
                    FilledTonalButton(
                        onClick = {
                            runCatching { speechRecognizer?.cancel() }
                            onInsertText(displayTranscript)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("voice_dictation_insert_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Insert", maxLines = 1)
                    }
                }

                Button(
                    onClick = {
                        val finalText = displayTranscript
                        if (finalText.isNotBlank()) {
                            runCatching { speechRecognizer?.cancel() }
                            onSendText(finalText)
                        } else if (phase != VoiceDictationPhase.LISTENING) {
                            listenSessionId++
                        }
                    },
                    enabled = hasTranscript || phase != VoiceDictationPhase.LISTENING,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .heightIn(min = 48.dp)
                        .testTag("voice_dictation_send_btn")
                ) {
                    if (hasTranscript) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(strings.composerSendBtn, maxLines = 1, fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (phase == VoiceDictationPhase.LISTENING) "Listening" else "Retry",
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

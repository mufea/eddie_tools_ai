package com.example.ui.chat

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.ElevenLabsSttClient
import com.example.data.SttCatalog
import com.example.data.SttLanguageOption
import com.example.data.SttSpeakerBlock
import com.example.data.db.TranscriptionEntity
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
fun EddieSttStudioView(
    uiState: ChatUiState,
    paddingValues: PaddingValues,
    onTranscribeAudioFile: (
        audioFile: File,
        displayTitle: String,
        sourceType: String,
        languageCode: String?,
        diarize: Boolean,
        tagAudioEvents: Boolean,
        onSuccess: (TranscriptionEntity) -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onSaveLiveTranscription: (title: String, text: String, languageCode: String, durationSeconds: Double) -> Unit,
    onDeleteTranscription: (String) -> Unit,
    onSaveElevenLabsApiKey: (String) -> Unit,
    onSendToChat: (String, Boolean) -> Unit, // Pair(text, autoSend)
    onSendToVoiceover: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val currentAppLang = remember(uiState.appLanguageCode) { AppLanguage.fromCode(uiState.appLanguageCode) }

    var captureMode by remember { mutableStateOf(SttCaptureMode.LIVE_MIC) }
    var selectedLanguage by remember(currentAppLang) {
        mutableStateOf(
            SttCatalog.languages.firstOrNull { it.code == currentAppLang.code } ?: SttCatalog.languages.first()
        )
    }
    var showLanguageMenu by remember { mutableStateOf(false) }
    var diarizeSpeakers by remember { mutableStateOf(true) }
    var tagAudioEvents by remember { mutableStateOf(false) }
    var showApiKeyDialog by remember { mutableStateOf(false) }

    // Transcript workspace state
    var transcriptTitle by remember { mutableStateOf("") }
    var transcriptText by remember { mutableStateOf("") }
    var speakerBlocks by remember { mutableStateOf<List<SttSpeakerBlock>>(emptyList()) }
    var srtContent by remember { mutableStateOf("") }
    var transcriptDuration by remember { mutableDoubleStateOf(0.0) }
    var transcriptViewMode by remember { mutableStateOf(SttTranscriptViewMode.TEXT) }
    var transcriptSourceIsLive by remember { mutableStateOf(true) }

    // Live Mic SpeechRecognizer state
    var isLiveListening by remember { mutableStateOf(false) }
    var livePartialText by remember { mutableStateOf("") }
    var liveRmsLevel by remember { mutableFloatStateOf(0.1f) }
    var liveStartTimeMs by remember { mutableLongStateOf(0L) }
    var liveError by remember { mutableStateOf<String?>(null) }

    // MediaRecorder state (for File/Cloud AI mode)
    var isRecordingAudio by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableLongStateOf(0L) }
    var recordedAmpLevel by remember { mutableFloatStateOf(0.1f) }
    var activeRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var selectedAudioFile by remember { mutableStateOf<File?>(null) }
    var selectedAudioName by remember { mutableStateOf("") }
    var selectedAudioSourceType by remember { mutableStateOf("uploaded") }

    // ExoPlayer preview for recorded / picked audio
    val exoPlayer = remember { ExoPlayer.Builder(context).build() }
    var isPreviewPlaying by remember { mutableStateOf(false) }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) isPreviewPlaying = false
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                isPreviewPlaying = isPlaying
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // SpeechRecognizer instance for Live Mic mode
    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        } else null
    }

    DisposableEffect(speechRecognizer) {
        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                liveError = null
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                liveRmsLevel = ((rmsdB + 2f) / 12f).coerceIn(0.12f, 1f)
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                isLiveListening = false
                livePartialText = ""
                liveError = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Tap the mic to try again."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during recognition."
                    else -> "Speech recognition stopped (code $error)."
                }
            }
            override fun onResults(results: Bundle?) {
                val match = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
                if (match.isNotEmpty()) {
                    transcriptText = if (transcriptText.isBlank()) match else "${transcriptText.trimEnd()} $match"
                    transcriptSourceIsLive = true
                    speakerBlocks = emptyList()
                    srtContent = ""
                    if (liveStartTimeMs > 0L) {
                        transcriptDuration = (System.currentTimeMillis() - liveStartTimeMs) / 1000.0
                    }
                }
                livePartialText = ""
                isLiveListening = false
            }
            override fun onPartialResults(partialResults: Bundle?) {
                livePartialText = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
        speechRecognizer?.setRecognitionListener(listener)
        onDispose {
            runCatching { speechRecognizer?.destroy() }
        }
    }

    // Stop active MediaRecorder safely on dispose
    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                activeRecorder?.stop()
                activeRecorder?.release()
            }
            activeRecorder = null
        }
    }

    // Poll timer & amplitude while recording audio file
    LaunchedEffect(isRecordingAudio) {
        if (isRecordingAudio) {
            val start = System.currentTimeMillis()
            while (isRecordingAudio) {
                recordingSeconds = (System.currentTimeMillis() - start) / 1000L
                val maxAmp = runCatching { activeRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                recordedAmpLevel = (maxAmp / 18000f).coerceIn(0.15f, 1f)
                delay(200L)
            }
        }
    }

    val startLiveRecognition = {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            liveError = "On-device speech recognition is unavailable on this device."
        } else {
            liveError = null
            livePartialText = ""
            liveStartTimeMs = System.currentTimeMillis()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, selectedLanguage.speechTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
            }
            runCatching {
                recognizer.startListening(intent)
                isLiveListening = true
            }.onFailure {
                liveError = "Unable to start microphone listener."
                isLiveListening = false
            }
        }
    }

    val startMediaRecording = {
        runCatching {
            val outDir = File(context.cacheDir, "stt_recordings").apply { mkdirs() }
            val outFile = File(outDir, "rec_${System.currentTimeMillis()}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96000)
                setAudioSamplingRate(44100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            activeRecorder = recorder
            selectedAudioFile = outFile
            selectedAudioName = "Recording_${System.currentTimeMillis() % 10000}.m4a"
            selectedAudioSourceType = "recorded"
            recordingSeconds = 0L
            isRecordingAudio = true
        }.onFailure { e ->
            Toast.makeText(context, "Unable to start audio recording: ${e.message}", Toast.LENGTH_LONG).show()
            isRecordingAudio = false
        }
    }

    val stopMediaRecording = {
        runCatching {
            activeRecorder?.stop()
            activeRecorder?.release()
        }
        activeRecorder = null
        isRecordingAudio = false
        recordedAmpLevel = 0.1f
    }

    var pendingAudioAction by remember { mutableStateOf<String?>(null) } // "live" or "record"
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            when (pendingAudioAction) {
                "live" -> startLiveRecognition()
                "record" -> startMediaRecording()
            }
        } else {
            Toast.makeText(context, "Microphone permission denied.", Toast.LENGTH_SHORT).show()
        }
        pendingAudioAction = null
    }

    val requestMicThen = { action: String ->
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (action == "live") startLiveRecognition() else startMediaRecording()
        } else {
            pendingAudioAction = action
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Zero-permission Android document picker for audio files
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val displayName = withContext(Dispatchers.IO) { ElevenLabsSttClient.resolveDisplayName(context, uri) }
                    val copied = withContext(Dispatchers.IO) { ElevenLabsSttClient.copyUriToTempFile(context, uri, displayName) }
                    displayName to copied
                }.onSuccess { (name, file) ->
                    selectedAudioFile = file
                    selectedAudioName = name
                    selectedAudioSourceType = "uploaded"
                    exoPlayer.stop()
                    isPreviewPlaying = false
                }.onFailure { e ->
                    Toast.makeText(context, e.message ?: "Failed to load audio file.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val copyToClipboard = { text: String ->
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Transcript", text))
        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    val shareText = { text: String, subject: String ->
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share Transcript"))
    }

    val hasApiKey = uiState.elevenLabsApiKey.isNotBlank()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.sttStudio,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Live mic dictation, audio upload & ElevenLabs Scribe transcription.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showApiKeyDialog = true },
                    modifier = Modifier.testTag("stt_api_key_button")
                ) {
                    SttKeyIcon(
                        tint = if (hasApiKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        size = 20.dp
                    )
                }
            }

            SttModeSegmentedBar(
                selectedMode = captureMode,
                onSelectMode = { mode ->
                    if (isLiveListening) {
                        runCatching { speechRecognizer?.stopListening() }
                        isLiveListening = false
                    }
                    if (isRecordingAudio) stopMediaRecording()
                    captureMode = mode
                }
            )

            // Capture Panel
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Language selector
                    Box {
                        OutlinedButton(
                            onClick = { showLanguageMenu = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("stt_language_selector"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "${selectedLanguage.flagEmoji}  ${selectedLanguage.label}",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Select language")
                        }
                        DropdownMenu(
                            expanded = showLanguageMenu,
                            onDismissRequest = { showLanguageMenu = false }
                        ) {
                            SttCatalog.languages.forEach { lang ->
                                val showOption = captureMode == SttCaptureMode.AUDIO_FILE || lang.code != null
                                if (showOption) {
                                    DropdownMenuItem(
                                        text = { Text("${lang.flagEmoji}  ${lang.label}") },
                                        onClick = {
                                            selectedLanguage = lang
                                            showLanguageMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (captureMode == SttCaptureMode.LIVE_MIC) {
                        // On-device Live Mic panel
                        SttWaveformBars(
                            isActive = isLiveListening,
                            level = liveRmsLevel,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        )
                        if (livePartialText.isNotBlank()) {
                            Text(
                                text = livePartialText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (!liveError.isNullOrBlank()) {
                            Text(
                                text = liveError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Button(
                                onClick = {
                                    if (isLiveListening) {
                                        runCatching { speechRecognizer?.stopListening() }
                                        isLiveListening = false
                                    } else {
                                        requestMicThen("live")
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("stt_live_mic_toggle_button"),
                                shape = CircleShape,
                                colors = if (isLiveListening) {
                                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                } else {
                                    ButtonDefaults.buttonColors()
                                }
                            ) {
                                SttMicGlyphIcon(
                                    tint = if (isLiveListening) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary,
                                    size = 20.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isLiveListening) "Stop Listening" else "Start Live Dictation",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = "Runs instantly via Android SpeechRecognizer. No API key required.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        // Cloud AI Upload / Record panel
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    audioPickerLauncher.launch(arrayOf("audio/*"))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("stt_upload_audio_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Upload Audio", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (isRecordingAudio) stopMediaRecording() else requestMicThen("record")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("stt_record_audio_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = if (isRecordingAudio) {
                                    ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                } else {
                                    ButtonDefaults.outlinedButtonColors()
                                }
                            ) {
                                SttMicGlyphIcon(
                                    tint = if (isRecordingAudio) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    size = 18.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isRecordingAudio) "Stop (${SttCatalog.formatTimestamp(recordingSeconds.toDouble())})" else "Record",
                                    maxLines = 1
                                )
                            }
                        }

                        AnimatedVisibility(visible = isRecordingAudio) {
                            SttWaveformBars(
                                isActive = true,
                                level = recordedAmpLevel,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                            )
                        }

                        if (selectedAudioFile != null && !isRecordingAudio) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            val f = selectedAudioFile ?: return@IconButton
                                            if (isPreviewPlaying) {
                                                exoPlayer.pause()
                                            } else {
                                                exoPlayer.setMediaItem(MediaItem.fromUri(Uri.fromFile(f)))
                                                exoPlayer.prepare()
                                                exoPlayer.play()
                                            }
                                        },
                                        modifier = Modifier.testTag("stt_preview_audio_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = if (isPreviewPlaying) "Pause preview" else "Play preview",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedAudioName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${(selectedAudioFile?.length() ?: 0L) / 1024} KB • ${selectedAudioSourceType.replaceFirstChar { it.uppercase() }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Speaker Diarization", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("Detect & label multiple speakers", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = diarizeSpeakers,
                                onCheckedChange = { diarizeSpeakers = it },
                                modifier = Modifier.testTag("stt_diarize_switch")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tag Audio Events", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("Label [laughter], [music], [applause]", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = tagAudioEvents,
                                onCheckedChange = { tagAudioEvents = it },
                                modifier = Modifier.testTag("stt_audio_events_switch")
                            )
                        }

                        Button(
                            onClick = {
                                val file = selectedAudioFile
                                if (file == null || !file.exists()) {
                                    Toast.makeText(context, "Upload or record an audio file first.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                onTranscribeAudioFile(
                                    file,
                                    selectedAudioName.substringBeforeLast('.'),
                                    selectedAudioSourceType,
                                    selectedLanguage.code,
                                    diarizeSpeakers,
                                    tagAudioEvents,
                                    { saved ->
                                        transcriptTitle = saved.title
                                        transcriptText = saved.text
                                        speakerBlocks = SttCatalog.parseSpeakerBlocksJson(saved.segmentsJson)
                                        srtContent = saved.srtContent
                                        transcriptDuration = saved.durationSeconds
                                        transcriptSourceIsLive = false
                                        transcriptViewMode = if (speakerBlocks.isNotEmpty()) SttTranscriptViewMode.SPEAKERS else SttTranscriptViewMode.TEXT
                                        Toast.makeText(context, "Transcription complete!", Toast.LENGTH_SHORT).show()
                                    },
                                    { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                    }
                                )
                            },
                            enabled = !uiState.sttIsLoading && !isRecordingAudio && selectedAudioFile != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("stt_transcribe_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (uiState.sttIsLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Transcribing...")
                            } else {
                                Text("Transcribe with Scribe v1", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (!hasApiKey) {
                            Text(
                                text = "Uses backend proxy by default. Tap the key icon above to connect your ElevenLabs API Key directly (Scribe v1, max 25 MB).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (uiState.sttLog.isNotBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ) {
                                Text(
                                    text = uiState.sttLog.trim(),
                                    modifier = Modifier.padding(10.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Transcript Workspace
            SttTranscriptWorkspaceCard(
                title = transcriptTitle,
                onTitleChange = { transcriptTitle = it },
                transcriptText = transcriptText,
                onTranscriptChange = { transcriptText = it },
                speakerBlocks = speakerBlocks,
                srtContent = srtContent,
                durationSeconds = transcriptDuration,
                viewMode = transcriptViewMode,
                onViewModeChange = { transcriptViewMode = it },
                onCopyText = copyToClipboard,
                onShareText = shareText,
                onSaveLiveTranscript = if (transcriptSourceIsLive && transcriptText.isNotBlank()) {
                    {
                        onSaveLiveTranscription(
                            transcriptTitle,
                            transcriptText,
                            selectedLanguage.code ?: currentAppLang.code,
                            transcriptDuration
                        )
                        Toast.makeText(context, "Saved to transcription history.", Toast.LENGTH_SHORT).show()
                    }
                } else null,
                onSendToChat = { text -> onSendToChat(text, false) },
                onSummarizeInChat = { text ->
                    onSendToChat("Summarize the following transcript concisely with key bullet points:\n\n$text", true)
                },
                onExtractActionsInChat = { text ->
                    onSendToChat("Extract all action items, decisions, and follow-up questions from this transcript:\n\n$text", true)
                },
                onSendToVoiceover = { text -> onSendToVoiceover(text) },
                onClear = {
                    transcriptTitle = ""
                    transcriptText = ""
                    speakerBlocks = emptyList()
                    srtContent = ""
                    transcriptDuration = 0.0
                    transcriptViewMode = SttTranscriptViewMode.TEXT
                }
            )

            // Saved History
            if (uiState.transcriptions.isNotEmpty()) {
                Text(
                    text = "Recent Transcriptions (${uiState.transcriptions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    uiState.transcriptions.forEach { item ->
                        SttHistoryCard(
                            item = item,
                            onLoad = {
                                transcriptTitle = item.title
                                transcriptText = item.text
                                speakerBlocks = SttCatalog.parseSpeakerBlocksJson(item.segmentsJson)
                                srtContent = item.srtContent
                                transcriptDuration = item.durationSeconds
                                transcriptSourceIsLive = false
                                transcriptViewMode = if (speakerBlocks.isNotEmpty()) SttTranscriptViewMode.SPEAKERS else SttTranscriptViewMode.TEXT
                            },
                            onDelete = {
                                onDeleteTranscription(item.id)
                                Toast.makeText(context, "Transcript deleted.", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showApiKeyDialog) {
        SttElevenLabsKeyDialog(
            currentKey = uiState.elevenLabsApiKey,
            onDismiss = { showApiKeyDialog = false },
            onSave = { key ->
                onSaveElevenLabsApiKey(key)
                Toast.makeText(
                    context,
                    if (key.isBlank()) "Switched to backend proxy." else "ElevenLabs API key saved.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }
}

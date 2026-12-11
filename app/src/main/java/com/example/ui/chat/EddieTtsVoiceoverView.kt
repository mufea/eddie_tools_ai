package com.example.ui.chat

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.ElevenLabsTtsCatalog
import com.example.data.ElevenLabsVoicePreset
import com.example.data.VoiceoverLanguageOption
import com.example.data.VoiceoverSpeechSegmentInput
import com.example.data.db.GeneratedVoiceoverEntity
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.formatTextWithProfEddieBranding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private data class VoiceoverTemplatePreset(
    val label: String,
    val title: String,
    val segments: List<Pair<String, String>> // Pair(voiceId, text)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EddieTtsVoiceoverView(
    uiState: ChatUiState,
    paddingValues: PaddingValues,
    onLoadVoices: (Boolean) -> Unit,
    onLoadVoicesByRegion: (String?, String?, String?) -> Unit = { _, _, _ -> },
    onPreviewSpeechBlock: (
        blockId: String,
        text: String,
        voiceId: String,
        voiceDisplayLabel: String,
        languageCode: String,
        flagEmoji: String,
        modelId: String,
        speed: Float
    ) -> Unit,
    onClearPreviewAudio: () -> Unit,
    onGenerateVoiceover: (
        title: String,
        languageLabel: String,
        languageCode: String,
        paceLabel: String,
        speed: Float,
        modelId: String,
        stability: Float,
        similarityBoost: Float,
        styleExaggeration: Float,
        useSpeakerBoost: Boolean,
        outputFormat: String,
        segments: List<VoiceoverSpeechSegmentInput>
    ) -> Unit,
    onDeleteVoiceover: (String) -> Unit,
    onClearLog: () -> Unit,
    onOpenTopUp: () -> Unit,
    onEstimateCredits: (Int, String) -> Int,
    onSaveElevenLabsApiKey: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val availableVoices = uiState.elevenLabsVoices.ifEmpty { ElevenLabsTtsCatalog.defaultVoices }
    val languages = ElevenLabsTtsCatalog.languages
    val paceOptions = ElevenLabsTtsCatalog.paceOptions
    val models = ElevenLabsTtsCatalog.models

    var projectTitle by remember { mutableStateOf("") }
    var selectedLanguage by remember { mutableStateOf(languages.first()) }
    var selectedVoice by remember { mutableStateOf(availableVoices.first()) }
    var selectedPace by remember { mutableStateOf(paceOptions.first()) } // Default "Slow" or adjustable
    var selectedModel by remember { mutableStateOf(models.first()) }

    var showAdvancedControls by remember { mutableStateOf(false) }
    var stability by remember { mutableFloatStateOf(0.50f) }
    var similarityBoost by remember { mutableFloatStateOf(0.75f) }
    var styleExaggeration by remember { mutableFloatStateOf(0.15f) }
    var useSpeakerBoost by remember { mutableStateOf(true) }
    var outputFormat by remember { mutableStateOf("mp3_44100_128") }

    var showLanguageMenu by remember { mutableStateOf(false) }
    var showVoiceMenu by remember { mutableStateOf(false) }
    var showPaceMenu by remember { mutableStateOf(false) }
    var showModelMenu by remember { mutableStateOf(false) }
    var showPaceTooltip by remember { mutableStateOf(false) }
    var showVoiceLibrarySheet by remember { mutableStateOf(false) }
    var libraryTargetBlockId by remember { mutableStateOf<String?>(null) }
    var showDebugWindow by remember { mutableStateOf(false) }
    var showApiKeyDialog by remember { mutableStateOf(false) }

    val speechBlocks = remember {
        mutableStateListOf(
            VoiceoverSpeechSegmentInput(
                id = UUID.randomUUID().toString(),
                voiceId = availableVoices.first().voiceId,
                voiceDisplayLabel = availableVoices.first().displayLabel,
                languageCode = languages.first().languageCode,
                flagEmoji = languages.first().flagEmoji,
                text = "",
                publicOwnerId = availableVoices.first().publicOwnerId
            )
        )
    }

    val dropdownVoices = remember(availableVoices, selectedLanguage.id) {
        val targetLang = selectedLanguage.languageCode.lowercase()
        val targetCountry = when (selectedLanguage.id) {
            "en-GB" -> "United Kingdom"
            "en-US" -> "United States"
            else -> ""
        }
        availableVoices.sortedWith(
            compareByDescending<ElevenLabsVoicePreset> { v ->
                when {
                    targetCountry.isNotBlank() && v.country.equals(targetCountry, ignoreCase = true) -> 3
                    targetLang != "en" && v.languageCode.equals(targetLang, ignoreCase = true) -> 3
                    v.country != "United States" -> 1
                    else -> 0
                }
            }
        )
    }

    LaunchedEffect(Unit) {
        onLoadVoices(false)
    }

    // Audio playback via ExoPlayer (shared cleanly between previews & generated tracks)
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build()
    }
    var activePlayingId by remember { mutableStateOf<String?>(null) }
    var isAudioPlaying by remember { mutableStateOf(false) }
    var isAudioBuffering by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var totalDurMs by remember { mutableLongStateOf(0L) }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isAudioBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    totalDurMs = exoPlayer.duration.coerceAtLeast(0L)
                } else if (playbackState == Player.STATE_ENDED) {
                    isAudioPlaying = false
                    currentPosMs = 0L
                    exoPlayer.seekTo(0L)
                    exoPlayer.pause()
                    if (activePlayingId?.startsWith("preview_") == true) {
                        activePlayingId = null
                        onClearPreviewAudio()
                    }
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isAudioPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                isAudioPlaying = false
                isAudioBuffering = false
                playbackError = "Playback failed: ${error.localizedMessage ?: "Audio file could not be loaded"}"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(isAudioPlaying, activePlayingId) {
        while (isAudioPlaying && activePlayingId != null) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            totalDurMs = exoPlayer.duration.coerceAtLeast(0L)
            delay(200)
        }
    }

    fun playAudioUri(itemId: String, uriString: String) {
        playbackError = null
        if (activePlayingId == itemId) {
            if (exoPlayer.isPlaying) {
                exoPlayer.pause()
            } else {
                if (exoPlayer.playbackState == Player.STATE_ENDED) {
                    exoPlayer.seekTo(0)
                }
                exoPlayer.play()
            }
            return
        }
        val cleanPath = uriString.trim()
        val parsedUri = when {
            cleanPath.startsWith("http://", ignoreCase = true) ||
                cleanPath.startsWith("https://", ignoreCase = true) ||
                cleanPath.startsWith("file://", ignoreCase = true) -> Uri.parse(cleanPath)
            cleanPath.startsWith("/") -> Uri.fromFile(File(cleanPath))
            else -> Uri.fromFile(File(context.filesDir, cleanPath))
        }
        if (parsedUri.scheme == "file") {
            val f = File(parsedUri.path.orEmpty())
            if (!f.exists() || f.length() == 0L) {
                playbackError = "Local audio file not found."
                return
            }
        }
        activePlayingId = itemId
        currentPosMs = 0L
        totalDurMs = 0L
        exoPlayer.setMediaItem(MediaItem.fromUri(parsedUri))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    LaunchedEffect(uiState.ttsPreviewAudioUrl) {
        val previewUrl = uiState.ttsPreviewAudioUrl
        if (!previewUrl.isNullOrBlank()) {
            playAudioUri("preview_${System.currentTimeMillis()}", previewUrl)
        }
    }

    val totalChars = speechBlocks.sumOf { it.text.trim().length }
    val estimatedCredits = onEstimateCredits(totalChars, selectedModel.modelId)

    val templates = remember(availableVoices) {
        val secondVoice = availableVoices.getOrNull(1)?.voiceId ?: availableVoices.first().voiceId
        val thirdVoice = availableVoices.getOrNull(2)?.voiceId ?: availableVoices.first().voiceId
        listOf(
            VoiceoverTemplatePreset(
                label = "Podcast Intro",
                title = "Tech Podcast Intro",
                segments = listOf(
                    availableVoices.first().voiceId to "Welcome back to Future Minds! Today we unpack how generative voice AI is reshaping storytelling across the globe.",
                    secondVoice to "That's right—and with studio-grade multi-speaker synthesis, creators can produce an entire episode in minutes."
                )
            ),
            VoiceoverTemplatePreset(
                label = "Product Ad",
                title = "App Launch Promo",
                segments = listOf(
                    thirdVoice to "Meet Prof Eddie Voiceover Studio. Natural inflection, instant multilingual dubbing, and crystal-clear audio—right from your phone."
                )
            ),
            VoiceoverTemplatePreset(
                label = "Storytelling",
                title = "Midnight Train Scene",
                segments = listOf(
                    (availableVoices.firstOrNull { it.name.equals("George", ignoreCase = true) }?.voiceId
                        ?: availableVoices.first().voiceId) to "Rain tapped softly against the lantern-lit carriage window as the midnight express pulled away from the mist-covered platform."
                )
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- 1. Editorial Header matching reference + ElevenLabs badge + Credits ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthInMax(820.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.ttsStudio,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val hasDirectKey = uiState.elevenLabsApiKey.isNotBlank() && uiState.elevenLabsApiKey != "proxy_active"
                    Surface(
                        onClick = { showApiKeyDialog = true },
                        color = if (hasDirectKey) {
                            Color(0xFF1B8A4B).copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                        },
                        shape = RoundedCornerShape(99.dp),
                        border = BorderStroke(
                            1.dp,
                            if (hasDirectKey) {
                                Color(0xFF1B8A4B).copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            }
                        ),
                        modifier = Modifier.testTag("tts_elevenlabs_key_chip")
                    ) {
                        Text(
                            text = if (hasDirectKey) "ElevenLabs • Direct" else "ElevenLabs • Key",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = if (hasDirectKey) {
                                if (isDark) Color(0xFF8CF0A4) else Color(0xFF146C38)
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        onClick = onOpenTopUp,
                        color = Color(0xFFFFB100).copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color(0xFFFFB100).copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(
                            text = "${uiState.getFormattedTokens()} Cr",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = if (isDark) Color(0xFFFFCA45) else Color(0xFFB56E00)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = strings.ttsSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // --- 2. Clean Elevated Studio Card (no pastel banner) ---
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthInMax(820.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = if (isDark) 2.dp else 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Clean inline editable project title bar
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit voice project title",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (projectTitle.isEmpty()) {
                                Text(
                                    text = strings.ttsUntitledPlaceholder,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 19.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = projectTitle,
                                onValueChange = { projectTitle = it.take(60) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 19.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tts_project_title_input")
                            )
                        }
                    }
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                    )
                }

                // --- Row 1: Language | Voice | Library ---
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val isCompact = maxWidth < 480.dp

                        val languagePicker: @Composable (Modifier) -> Unit = { mod ->
                            Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = strings.ttsLanguageLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Box {
                                    Surface(
                                        onClick = { showLanguageMenu = true },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 46.dp)
                                            .testTag("tts_language_selector")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${selectedLanguage.flagEmoji} ${selectedLanguage.label}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Select language",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = showLanguageMenu,
                                        onDismissRequest = { showLanguageMenu = false },
                                        modifier = Modifier.heightIn(max = 320.dp)
                                    ) {
                                        languages.forEach { lang ->
                                            val isSelected = lang.id == selectedLanguage.id
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(lang.flagEmoji, fontSize = 16.sp)
                                                        Text(
                                                            text = lang.label,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (isSelected) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    selectedLanguage = lang
                                                    for (i in speechBlocks.indices) {
                                                        speechBlocks[i] = speechBlocks[i].copy(
                                                            languageCode = lang.languageCode,
                                                            flagEmoji = lang.flagEmoji
                                                        )
                                                    }
                                                    showLanguageMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val voicePicker: @Composable (Modifier) -> Unit = { mod ->
                            Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = strings.ttsVoiceLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Box {
                                    Surface(
                                        onClick = { showVoiceMenu = true },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 46.dp)
                                            .testTag("tts_voice_selector")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${selectedVoice.countryFlag} ${selectedVoice.displayLabel}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Select voice",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = showVoiceMenu,
                                        onDismissRequest = { showVoiceMenu = false },
                                        modifier = Modifier.heightIn(max = 380.dp)
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "Browse All Global Voices (${availableVoices.size})...",
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            },
                                            onClick = {
                                                showVoiceMenu = false
                                                libraryTargetBlockId = null
                                                showVoiceLibrarySheet = true
                                                onLoadVoices(false)
                                            }
                                        )
                                        HorizontalDivider()
                                        dropdownVoices.take(36).forEach { voice ->
                                            val isSelected = voice.voiceId == selectedVoice.voiceId
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Text(voice.countryFlag, fontSize = 14.sp)
                                                            Text(
                                                                text = voice.displayLabel,
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            if (isSelected) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Check,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = "${voice.country} • ${voice.gender} • ${voice.accent} • ${voice.useCase}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    selectedVoice = voice
                                                    if (speechBlocks.isNotEmpty()) {
                                                        speechBlocks[0] = speechBlocks[0].copy(
                                                            voiceId = voice.voiceId,
                                                            voiceDisplayLabel = voice.displayLabel,
                                                            publicOwnerId = voice.publicOwnerId
                                                        )
                                                    }
                                                    showVoiceMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val libraryButton: @Composable () -> Unit = {
                            Surface(
                                onClick = {
                                    libraryTargetBlockId = null
                                    showVoiceLibrarySheet = true
                                    onLoadVoices(true)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 46.dp)
                                    .testTag("tts_voice_library_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    TtsLibraryCatalogIcon(
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 17.dp
                                    )
                                    Text(
                                        text = strings.ttsLibraryBtn,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        if (isCompact) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    languagePicker(Modifier.weight(1f))
                                    libraryButton()
                                }
                                voicePicker(Modifier.fillMaxWidth())
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                languagePicker(Modifier.weight(0.32f))
                                voicePicker(Modifier.weight(0.68f))
                                libraryButton()
                            }
                        }
                    }

                    // --- Row 2: Pace Selector + (i) Tooltip ---
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = strings.ttsPaceLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                onClick = { showPaceTooltip = !showPaceTooltip },
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier.size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "Pace info",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = showPaceTooltip,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Controls ElevenLabs speaking tempo (0.80x Slow to 1.20x Fast) without distorting vocal pitch.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Box {
                            Surface(
                                onClick = { showPaceMenu = true },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 46.dp)
                                    .testTag("tts_pace_selector")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = selectedPace.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "%.2fx", selectedPace.speed),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Select pace",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            DropdownMenu(
                                expanded = showPaceMenu,
                                onDismissRequest = { showPaceMenu = false }
                            ) {
                                paceOptions.forEach { pace ->
                                    val isSelected = pace.id == selectedPace.id
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = "${pace.label} (${String.format(Locale.US, "%.2fx", pace.speed)})",
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = pace.description,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        onClick = {
                                            selectedPace = pace
                                            showPaceMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // --- Row 2b: Model Selector (ElevenLabs v4, v4 Turbo, v3, v2, Flash, Turbo) ---
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Model",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Box {
                            Surface(
                                onClick = { showModelMenu = true },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("tts_model_selector")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = selectedModel.displayName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = selectedModel.badge,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Select ElevenLabs model",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showModelMenu,
                                onDismissRequest = { showModelMenu = false }
                            ) {
                                models.forEach { model ->
                                    val isSelected = model.modelId == selectedModel.modelId
                                    DropdownMenuItem(
                                        text = {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = model.displayName,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                                        shape = RoundedCornerShape(4.dp)
                                                    ) {
                                                        Text(
                                                            text = model.badge,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            color = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = model.description,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        onClick = {
                                            selectedModel = model
                                            showModelMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // --- Collapsible Advanced ElevenLabs Studio Controls ---
                    Surface(
                        onClick = { showAdvancedControls = !showAdvancedControls },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tts_advanced_controls_toggle")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = strings.ttsAdvancedControls,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = selectedModel.displayName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (showAdvancedControls) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = strings.ttsAdvancedControls,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showAdvancedControls,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Model Selection
                                Text(
                                    text = "ElevenLabs Synthesis Model",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    models.forEach { model ->
                                        val isModelSelected = model.modelId == selectedModel.modelId
                                        Surface(
                                            onClick = { selectedModel = model },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isModelSelected) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            },
                                            border = BorderStroke(
                                                width = if (isModelSelected) 1.5.dp else 1.dp,
                                                color = if (isModelSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("tts_model_option_${model.modelId}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = model.displayName,
                                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Surface(
                                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                                            shape = RoundedCornerShape(4.dp)
                                                        ) {
                                                            Text(
                                                                text = model.badge,
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontSize = 9.sp,
                                                                    fontWeight = FontWeight.Bold
                                                                ),
                                                                color = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = model.description,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                if (isModelSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Voice Settings Sliders
                                TtsSliderRow(
                                    label = "Stability",
                                    value = stability,
                                    hint = "Lower = expressive, Higher = consistent",
                                    onValueChange = { stability = it }
                                )
                                TtsSliderRow(
                                    label = "Similarity Boost",
                                    value = similarityBoost,
                                    hint = "Clarity & closeness to original voice",
                                    onValueChange = { similarityBoost = it }
                                )
                                TtsSliderRow(
                                    label = "Style Exaggeration",
                                    value = styleExaggeration,
                                    hint = "Amplifies vocal emotion & inflection",
                                    onValueChange = { styleExaggeration = it }
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Speaker Boost",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Sharpens vocal presence in noisy scenes",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = useSpeakerBoost,
                                        onCheckedChange = { useSpeakerBoost = it }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Quality:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    listOf(
                                        "mp3_44100_128" to "MP3 128k",
                                        "mp3_44100_192" to "MP3 192k HD"
                                    ).forEach { (fmt, label) ->
                                        FilterChip(
                                            selected = outputFormat == fmt,
                                            onClick = { outputFormat = fmt },
                                            label = { Text(label, fontSize = 11.sp) }
                                        )
                                    }
                                }

                                // Quick Multi-Speaker Script Templates
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Quick Multi-Speaker Templates",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        templates.forEach { tpl ->
                                            Surface(
                                                onClick = {
                                                    projectTitle = tpl.title
                                                    speechBlocks.clear()
                                                    tpl.segments.forEach { (vId, text) ->
                                                        val v = availableVoices.firstOrNull { it.voiceId == vId } ?: selectedVoice
                                                        speechBlocks.add(
                                                            VoiceoverSpeechSegmentInput(
                                                                id = UUID.randomUUID().toString(),
                                                                voiceId = v.voiceId,
                                                                voiceDisplayLabel = v.displayLabel,
                                                                languageCode = selectedLanguage.languageCode,
                                                                flagEmoji = selectedLanguage.flagEmoji,
                                                                text = text
                                                            )
                                                        )
                                                    }
                                                },
                                                shape = RoundedCornerShape(99.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                            ) {
                                                Text(
                                                    text = tpl.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // --- Row 3: Speeches + Mint Green "+ Add New" Pill ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.ttsSpeechesLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Surface(
                            onClick = {
                                // Cycle next complementary voice if user adds more speakers for dialogue
                                val nextVoice = if (speechBlocks.size >= 1) {
                                    availableVoices.getOrNull(speechBlocks.size % availableVoices.size) ?: selectedVoice
                                } else {
                                    selectedVoice
                                }
                                speechBlocks.add(
                                    VoiceoverSpeechSegmentInput(
                                        id = UUID.randomUUID().toString(),
                                        voiceId = nextVoice.voiceId,
                                        voiceDisplayLabel = nextVoice.displayLabel,
                                        languageCode = selectedLanguage.languageCode,
                                        flagEmoji = selectedLanguage.flagEmoji,
                                        text = "",
                                        publicOwnerId = nextVoice.publicOwnerId
                                    )
                                )
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isDark) Color(0xFF287D49) else Color(0xFF8CF0A4),
                            modifier = Modifier.testTag("tts_add_speech_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFFE7FFF0) else Color(0xFF10331A),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = strings.ttsAddNewBtn,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp
                                    ),
                                    color = if (isDark) Color(0xFFE7FFF0) else Color(0xFF10331A)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        if (totalChars > 0) {
                            Text(
                                text = "$totalChars chars",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // --- Speech Segments List ---
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        speechBlocks.forEachIndexed { index, block ->
                            val isPreviewingThis = uiState.ttsPreviewBlockId == block.id
                            SpeechBlockCard(
                                index = index,
                                block = block,
                                totalBlocks = speechBlocks.size,
                                availableVoices = dropdownVoices,
                                isPreviewLoading = isPreviewingThis,
                                placeholderText = strings.ttsWriteSomethingHint,
                                isDark = isDark,
                                onSelectVoice = { v ->
                                    speechBlocks[index] = block.copy(
                                        voiceId = v.voiceId,
                                        voiceDisplayLabel = v.displayLabel,
                                        publicOwnerId = v.publicOwnerId
                                    )
                                },
                                onOpenLibraryForBlock = {
                                    libraryTargetBlockId = block.id
                                    showVoiceLibrarySheet = true
                                    onLoadVoices(false)
                                },
                                onPreviewClick = {
                                    onPreviewSpeechBlock(
                                        block.id,
                                        block.text,
                                        block.voiceId,
                                        block.voiceDisplayLabel,
                                        block.languageCode,
                                        block.flagEmoji,
                                        selectedModel.modelId,
                                        selectedPace.speed
                                    )
                                },
                                onRemoveClick = {
                                    if (speechBlocks.size > 1) {
                                        speechBlocks.removeAt(index)
                                    } else {
                                        speechBlocks[0] = block.copy(text = "")
                                    }
                                },
                                onTextChange = { updated ->
                                    speechBlocks[index] = block.copy(text = updated.take(4500))
                                }
                            )
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    // --- Full-Width Dark Capsule "+ Generate" Button matching screenshot ---
                    val hasAnyText = speechBlocks.any { it.text.trim().isNotBlank() }
                    val generateContainerColor = if (isDark) {
                        Color(0xFFF2F4F9)
                    } else {
                        Color(0xFF0E1117)
                    }
                    val generateContentColor = if (isDark) {
                        Color(0xFF0E1117)
                    } else {
                        Color.White
                    }

                    Button(
                        onClick = {
                            onGenerateVoiceover(
                                projectTitle,
                                selectedLanguage.label,
                                selectedLanguage.languageCode,
                                selectedPace.label,
                                selectedPace.speed,
                                selectedModel.modelId,
                                stability,
                                similarityBoost,
                                styleExaggeration,
                                useSpeakerBoost,
                                outputFormat,
                                speechBlocks.toList()
                            )
                        },
                        enabled = hasAnyText && !uiState.ttsGenIsLoading,
                        shape = RoundedCornerShape(99.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = generateContainerColor,
                            contentColor = generateContentColor,
                            disabledContainerColor = generateContainerColor.copy(alpha = 0.45f),
                            disabledContentColor = generateContentColor.copy(alpha = 0.72f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("tts_generate_button")
                    ) {
                        if (uiState.ttsGenIsLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = generateContentColor
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.ttsGeneratingLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.ttsGenerateBtn,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                            )
                            if (estimatedCredits > 0) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = generateContentColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(99.dp)
                                ) {
                                    Text(
                                        text = "$estimatedCredits Cr",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

        // --- Inline Error Banner if failed ---
        if (uiState.ttsGenLog.contains("Failed", ignoreCase = true) || uiState.ttsGenLog.contains("Error", ignoreCase = true)) {
            val errorSummary = remember(uiState.ttsGenLog) {
                val idx = listOf("ElevenLabs Voiceover Failed:", "Preview error:", "Error")
                    .map { uiState.ttsGenLog.indexOf(it) }
                    .filter { it >= 0 }
                    .minOrNull() ?: 0
                uiState.ttsGenLog.substring(idx).trim()
            }
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthInMax(820.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Voiceover error",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = errorSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        if (errorSummary.contains("404") ||
                            errorSummary.contains("401") ||
                            errorSummary.contains("403") ||
                            errorSummary.contains("API Key", ignoreCase = true)
                        ) {
                            OutlinedButton(
                                onClick = { showApiKeyDialog = true },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("tts_error_set_key_button")
                            ) {
                                Text(
                                    text = "Set ElevenLabs API Key",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onClearLog,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss error",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // --- Collapsible ElevenLabs Pipeline Console ---
        if (uiState.ttsGenLog.isNotBlank() || uiState.ttsGenIsLoading) {
            Column(modifier = Modifier.widthInMax(820.dp)) {
                StudioDebugToggleBar(
                    title = "ElevenLabs Synthesis Log",
                    isOpen = showDebugWindow,
                    onToggle = { showDebugWindow = !showDebugWindow },
                    hasLogs = uiState.ttsGenLog.isNotBlank(),
                    isLoading = uiState.ttsGenIsLoading
                )
                AnimatedVisibility(visible = showDebugWindow) {
                    StudioDebugConsole(
                        title = "ElevenLabs TTS Pipeline",
                        logText = uiState.ttsGenLog,
                        isLoading = uiState.ttsGenIsLoading,
                        onClearLog = onClearLog,
                        onClose = { showDebugWindow = false },
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        // --- Generated Voiceovers Library ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthInMax(820.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.ttsGeneratedCollectionTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (uiState.generatedVoiceovers.isNotEmpty()) {
                    Text(
                        text = "${uiState.generatedVoiceovers.size} audio",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!playbackError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = playbackError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { playbackError = null }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (uiState.generatedVoiceovers.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 28.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TtsSpeakerWaveIcon(
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                            size = 36.dp
                        )
                        Text(
                            text = "No generated voiceovers yet",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Choose a voice, type one or more speeches above, and tap + Generate.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                uiState.generatedVoiceovers.forEach { item ->
                    val isPlayingThis = activePlayingId == item.id
                    val progressFraction = if (isPlayingThis && totalDurMs > 0L) {
                        (currentPosMs.toFloat() / totalDurMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    GeneratedVoiceoverCard(
                        item = item,
                        isSelected = isPlayingThis,
                        isPlaying = isPlayingThis && isAudioPlaying,
                        isBuffering = isPlayingThis && isAudioBuffering,
                        progressFraction = progressFraction,
                        currentPosMs = if (isPlayingThis) currentPosMs else 0L,
                        totalDurMs = if (isPlayingThis) totalDurMs else 0L,
                        onTogglePlay = { playAudioUri(item.id, item.audioUrl) },
                        onLoadToEditor = {
                            projectTitle = item.title
                            val parsedSegments = parseSegmentsJson(item.segmentsJson)
                            if (parsedSegments.isNotEmpty()) {
                                speechBlocks.clear()
                                speechBlocks.addAll(parsedSegments)
                            }
                            scope.launch { scrollState.animateScrollTo(0) }
                            Toast.makeText(context, "Loaded \"${item.title}\" into editor", Toast.LENGTH_SHORT).show()
                        },
                        onDownload = {
                            scope.launch {
                                val savedPath = saveVoiceoverToDownloads(context, item.audioUrl, item.title)
                                if (savedPath != null) {
                                    Toast.makeText(context, "Saved MP3 to $savedPath", Toast.LENGTH_LONG).show()
                                } else {
                                    Toast.makeText(context, "Failed to save MP3 audio", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onShare = {
                            scope.launch {
                                val err = shareVoiceoverMp3(
                                    context = context,
                                    item = item,
                                    brandingFooter = strings.shareBrandingFooter
                                )
                                if (err != null) {
                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onDelete = {
                            if (isPlayingThis) {
                                exoPlayer.stop()
                                activePlayingId = null
                            }
                            onDeleteVoiceover(item.id)
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    // --- ElevenLabs Voice Library Modal Bottom Sheet ---
    if (showVoiceLibrarySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var searchQuery by remember { mutableStateOf("") }
        var selectedFilter by remember { mutableStateOf("All") }
        val countryFilters = ElevenLabsTtsCatalog.countryFilters
        var selectedCountry by remember { mutableStateOf(countryFilters.first()) }

        val filterChips = listOf("All", "Male", "Female", "Conversational", "Narration", "Audiobook", "Commercial", "Social Media")
        val filteredVoices = remember(availableVoices, searchQuery, selectedFilter, selectedCountry) {
            val q = searchQuery.trim()
            availableVoices.filter { v ->
                val matchesCountry = when (selectedCountry.id) {
                    "all" -> true
                    "gb" -> v.country.equals("United Kingdom", ignoreCase = true) || v.accent.contains("british", ignoreCase = true)
                    "au" -> v.country.equals("Australia", ignoreCase = true) || v.accent.contains("australian", ignoreCase = true)
                    "ie" -> v.country.equals("Ireland", ignoreCase = true) || v.accent.contains("irish", ignoreCase = true)
                    "us" -> v.country.equals("United States", ignoreCase = true) || v.accent.contains("american", ignoreCase = true)
                    "es" -> v.languageCode.equals("es", ignoreCase = true) || v.country.contains("Spain", ignoreCase = true) || v.country.contains("Latin", ignoreCase = true)
                    "br" -> v.languageCode.equals("pt", ignoreCase = true) || v.country.contains("Brazil", ignoreCase = true) || v.country.contains("Portugal", ignoreCase = true)
                    "in" -> v.country.equals("India", ignoreCase = true) || v.languageCode.equals("hi", ignoreCase = true) || v.accent.contains("indian", ignoreCase = true)
                    else -> {
                        val langMatch = !selectedCountry.languageCode.isNullOrBlank() &&
                            v.languageCode.equals(selectedCountry.languageCode, ignoreCase = true)
                        val countryMatch = v.country.contains(selectedCountry.label, ignoreCase = true)
                        langMatch || countryMatch
                    }
                }
                val matchesFilter = when (selectedFilter) {
                    "All" -> true
                    "Male", "Female" -> v.gender.equals(selectedFilter, ignoreCase = true)
                    else -> v.useCase.contains(selectedFilter, ignoreCase = true) ||
                        v.tagline.contains(selectedFilter, ignoreCase = true)
                }
                val matchesQuery = q.isBlank() ||
                    v.name.contains(q, ignoreCase = true) ||
                    v.tagline.contains(q, ignoreCase = true) ||
                    v.accent.contains(q, ignoreCase = true) ||
                    v.country.contains(q, ignoreCase = true) ||
                    v.useCase.contains(q, ignoreCase = true)
                matchesCountry && matchesFilter && matchesQuery
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showVoiceLibrarySheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 420.dp, max = 680.dp)
                    .padding(horizontal = 16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "ElevenLabs Global Voice Library",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${filteredVoices.size} of ${availableVoices.size} international & studio voices",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        if (selectedCountry.id == "all") {
                            onLoadVoices(true)
                        } else {
                            onLoadVoicesByRegion(
                                selectedCountry.languageCode,
                                selectedCountry.accentFilter,
                                searchQuery.trim().ifBlank { null }
                            )
                        }
                    }) {
                        if (uiState.isLoadingElevenLabsVoices) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh voices",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search name, country, accent, or style...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Country / Region filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    countryFilters.forEach { country ->
                        FilterChip(
                            selected = selectedCountry.id == country.id,
                            onClick = {
                                selectedCountry = country
                                if (country.id != "all") {
                                    onLoadVoicesByRegion(
                                        country.languageCode,
                                        country.accentFilter,
                                        searchQuery.trim().ifBlank { null }
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = "${country.flagEmoji} ${country.label}",
                                    fontSize = 12.sp
                                )
                            }
                        )
                    }
                }

                // Gender & Style filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    filterChips.forEach { chip ->
                        FilterChip(
                            selected = selectedFilter == chip,
                            onClick = { selectedFilter = chip },
                            label = { Text(chip, fontSize = 12.sp) }
                        )
                    }
                }

                if (filteredVoices.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (uiState.isLoadingElevenLabsVoices) {
                                    "Fetching ${selectedCountry.flagEmoji} ${selectedCountry.label} voices from ElevenLabs..."
                                } else {
                                    "No voices match ${selectedCountry.flagEmoji} ${selectedCountry.label} with current filters."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (!uiState.isLoadingElevenLabsVoices && selectedCountry.id != "all") {
                                OutlinedButton(
                                    onClick = {
                                        onLoadVoicesByRegion(
                                            selectedCountry.languageCode,
                                            selectedCountry.accentFilter,
                                            searchQuery.trim().ifBlank { null }
                                        )
                                    }
                                ) {
                                    Text("Load ${selectedCountry.label} Talents")
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 18.dp)
                    ) {
                        items(filteredVoices, key = { it.voiceId }) { voice ->
                            val activeTargetId = if (libraryTargetBlockId != null) {
                                speechBlocks.firstOrNull { it.id == libraryTargetBlockId }?.voiceId
                            } else {
                                selectedVoice.voiceId
                            }
                            val isChosen = voice.voiceId == activeTargetId
                            val isPreviewLoading = uiState.ttsPreviewBlockId == "lib_${voice.voiceId}"

                            Surface(
                                onClick = {
                                    if (libraryTargetBlockId != null) {
                                        val idx = speechBlocks.indexOfFirst { it.id == libraryTargetBlockId }
                                        if (idx >= 0) {
                                            speechBlocks[idx] = speechBlocks[idx].copy(
                                                voiceId = voice.voiceId,
                                                voiceDisplayLabel = voice.displayLabel,
                                                publicOwnerId = voice.publicOwnerId
                                            )
                                        }
                                    } else {
                                        selectedVoice = voice
                                        if (speechBlocks.isNotEmpty()) {
                                            speechBlocks[0] = speechBlocks[0].copy(
                                                voiceId = voice.voiceId,
                                                voiceDisplayLabel = voice.displayLabel,
                                                publicOwnerId = voice.publicOwnerId
                                            )
                                        }
                                    }
                                    showVoiceLibrarySheet = false
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isChosen) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                },
                                border = BorderStroke(
                                    width = if (isChosen) 1.5.dp else 1.dp,
                                    color = if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        onClick = {
                                            if (!voice.previewUrl.isNullOrBlank()) {
                                                playAudioUri("preview_lib_${voice.voiceId}", voice.previewUrl)
                                            } else {
                                                onPreviewSpeechBlock(
                                                    "lib_${voice.voiceId}",
                                                    selectedLanguage.sampleGreeting,
                                                    voice.voiceId,
                                                    voice.displayLabel,
                                                    selectedLanguage.languageCode,
                                                    selectedLanguage.flagEmoji,
                                                    selectedModel.modelId,
                                                    selectedPace.speed
                                                )
                                            }
                                        },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (isPreviewLoading) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            } else {
                                                TtsSpeakerWaveIcon(
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    size = 18.dp
                                                )
                                            }
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = voice.countryFlag,
                                                fontSize = 15.sp
                                            )
                                            Text(
                                                text = voice.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = voice.useCase,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (voice.tagline.isNotBlank()) {
                                            Text(
                                                text = voice.tagline,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "${voice.country} • ${voice.gender} • ${voice.accent} • ${voice.age}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                        )
                                    }

                                    if (isChosen) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected voice",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showApiKeyDialog) {
        var keyDraft by remember(showApiKeyDialog) {
            mutableStateOf(
                if (uiState.elevenLabsApiKey == "proxy_active") "" else uiState.elevenLabsApiKey
            )
        }
        AlertDialog(
            onDismissRequest = { showApiKeyDialog = false },
            title = {
                Text(
                    text = "ElevenLabs API Key",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your ElevenLabs API key (from elevenlabs.io) to synthesize voiceovers directly on-device, or leave blank to use the backend proxy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = keyDraft,
                        onValueChange = { keyDraft = it.trim() },
                        label = { Text("xi-api-key (sk_...)") },
                        placeholder = { Text("sk_...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tts_api_key_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveElevenLabsApiKey(keyDraft)
                        showApiKeyDialog = false
                        val toastMsg = if (keyDraft.isBlank()) {
                            "Cleared custom key. Using backend proxy."
                        } else {
                            "ElevenLabs API key saved! Ready to synthesize."
                        }
                        Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("tts_save_api_key_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (uiState.elevenLabsApiKey.isNotBlank() && uiState.elevenLabsApiKey != "proxy_active") {
                        TextButton(
                            onClick = {
                                onSaveElevenLabsApiKey("")
                                showApiKeyDialog = false
                                Toast.makeText(context, "Cleared ElevenLabs API key.", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text("Clear", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    TextButton(onClick = { showApiKeyDialog = false }) {
                        Text(strings.cancel)
                    }
                }
            }
        )
    }
}

@Composable
private fun SpeechBlockCard(
    index: Int,
    block: VoiceoverSpeechSegmentInput,
    totalBlocks: Int,
    availableVoices: List<ElevenLabsVoicePreset>,
    isPreviewLoading: Boolean,
    placeholderText: String,
    isDark: Boolean,
    onSelectVoice: (ElevenLabsVoicePreset) -> Unit,
    onOpenLibraryForBlock: () -> Unit,
    onPreviewClick: () -> Unit,
    onRemoveClick: () -> Unit,
    onTextChange: (String) -> Unit
) {
    var showBlockVoiceMenu by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Row: [Flag] [Voice Name ▾] ... (Speaker Preview) (Red Delete ✕)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                Surface(
                    onClick = { showBlockVoiceMenu = true },
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Transparent,
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = block.flagEmoji,
                            fontSize = 19.sp
                        )
                        Text(
                            text = block.voiceDisplayLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Change speaker voice",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = showBlockVoiceMenu,
                    onDismissRequest = { showBlockVoiceMenu = false },
                    modifier = Modifier.heightIn(max = 320.dp)
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Browse All Voices in Library...",
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = {
                            showBlockVoiceMenu = false
                            onOpenLibraryForBlock()
                        }
                    )
                    HorizontalDivider()
                    availableVoices.take(30).forEach { voice ->
                        val selected = voice.voiceId == block.voiceId
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${voice.countryFlag} ${voice.displayLabel} (${voice.country})",
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            onClick = {
                                onSelectVoice(voice)
                                showBlockVoiceMenu = false
                            }
                        )
                    }
                }
            }

            // Circular Speaker Preview button
            Surface(
                onClick = onPreviewClick,
                shape = CircleShape,
                color = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFF6F7FA),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier
                    .size(40.dp)
                    .testTag("tts_preview_speech_${index}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isPreviewLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        TtsSpeakerWaveIcon(
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 18.dp
                        )
                    }
                }
            }

            // Circular Red Delete button matching screenshot (#E53935 with white X)
            Surface(
                onClick = onRemoveClick,
                shape = CircleShape,
                color = Color(0xFFE53935),
                modifier = Modifier
                    .size(40.dp)
                    .testTag("tts_remove_speech_${index}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (totalBlocks > 1) "Remove speech block" else "Clear speech text",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Clean Rounded Multiline Script Text Box
        OutlinedTextField(
            value = block.text,
            onValueChange = onTextChange,
            placeholder = {
                Text(
                    text = placeholderText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                )
            },
            shape = RoundedCornerShape(14.dp),
            minLines = 4,
            maxLines = 8,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tts_speech_input_${index}")
        )
    }
}

@Composable
private fun TtsSliderRow(
    label: String,
    value: Float,
    hint: String,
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
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = String.format(Locale.US, "%.2f", value),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            text = hint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f
        )
    }
}

@Composable
private fun GeneratedVoiceoverCard(
    item: GeneratedVoiceoverEntity,
    isSelected: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    progressFraction: Float,
    currentPosMs: Long,
    totalDurMs: Long,
    onTogglePlay: () -> Unit,
    onLoadToEditor: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val dateLabel = remember(item.timestamp) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(item.timestamp))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tts_generated_card_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = onTogglePlay,
                    shape = CircleShape,
                    color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("tts_play_button_${item.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when {
                            isBuffering -> CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = if (isPlaying) Color.White else MaterialTheme.colorScheme.primary
                            )
                            isPlaying -> TtsPauseBarsIcon(
                                tint = Color.White,
                                size = 18.dp
                            )
                            else -> Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Play voiceover",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "ElevenLabs • ${item.voiceName.substringBefore(" - ")} • ${item.language} • ${item.pace}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.segmentCount} speech(es) • ${item.totalCharacters} chars • $dateLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (item.scriptPreview.isNotBlank()) {
                Text(
                    text = item.scriptPreview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isSelected) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDurationMmSs(currentPosMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (totalDurMs > 0L) formatDurationMmSs(totalDurMs) else "--:--",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onLoadToEditor) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reuse", fontSize = 12.sp)
                }
                DownloadIconButton(
                    onClick = onDownload,
                    size = 36.dp,
                    contentDescription = "Save MP3 to Downloads"
                )
                IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share MP3",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete voiceover",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TtsSpeakerWaveIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = this.size.minDimension * 0.095f

        val conePath = Path().apply {
            moveTo(w * 0.16f, h * 0.40f)
            lineTo(w * 0.32f, h * 0.40f)
            lineTo(w * 0.52f, h * 0.22f)
            lineTo(w * 0.52f, h * 0.78f)
            lineTo(w * 0.32f, h * 0.60f)
            lineTo(w * 0.16f, h * 0.60f)
            close()
        }
        drawPath(
            path = conePath,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        drawArc(
            color = tint,
            startAngle = -45f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(w * 0.46f, h * 0.34f),
            size = Size(w * 0.24f, h * 0.32f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = tint,
            startAngle = -52f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = Offset(w * 0.52f, h * 0.22f),
            size = Size(w * 0.34f, h * 0.56f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun TtsLibraryCatalogIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 17.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = this.size.minDimension * 0.095f

        // Stacked voice catalog cards icon matching screenshot
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.24f, h * 0.16f),
            size = Size(w * 0.58f, h * 0.58f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            style = Stroke(width = stroke)
        )
        val backCorner = Path().apply {
            moveTo(w * 0.16f, h * 0.32f)
            lineTo(w * 0.16f, h * 0.78f)
            quadraticTo(w * 0.16f, h * 0.84f, w * 0.22f, h * 0.84f)
            lineTo(w * 0.68f, h * 0.84f)
        }
        drawPath(
            path = backCorner,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.38f, h * 0.36f),
            end = Offset(w * 0.68f, h * 0.36f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.38f, h * 0.52f),
            end = Offset(w * 0.62f, h * 0.52f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun TtsPauseBarsIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val barWidth = w * 0.20f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.22f, h * 0.20f),
            size = Size(barWidth, h * 0.60f),
            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.58f, h * 0.20f),
            size = Size(barWidth, h * 0.60f),
            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
        )
    }
}

private fun Modifier.widthInMax(maxDp: Dp): Modifier = this.then(
    Modifier.widthIn(max = maxDp)
)

private fun parseSegmentsJson(json: String): List<VoiceoverSpeechSegmentInput> {
    if (json.isBlank()) return emptyList()
    return try {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    VoiceoverSpeechSegmentInput(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        voiceId = obj.optString("voiceId", ElevenLabsTtsCatalog.defaultVoices.first().voiceId),
                        voiceDisplayLabel = obj.optString("voiceDisplayLabel", ElevenLabsTtsCatalog.defaultVoices.first().displayLabel),
                        languageCode = obj.optString("languageCode", "en"),
                        flagEmoji = obj.optString("flagEmoji", "🇺🇸"),
                        text = obj.optString("text", ""),
                        publicOwnerId = obj.optString("publicOwnerId").takeIf { it.isNotBlank() }
                    )
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun formatDurationMmSs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

private suspend fun readVoiceoverBytes(context: Context, audioUrl: String): ByteArray? = withContext(Dispatchers.IO) {
    val trimmed = audioUrl.trim()
    try {
        when {
            trimmed.startsWith("file://", ignoreCase = true) -> {
                val f = File(Uri.parse(trimmed).path.orEmpty())
                if (f.exists() && f.length() > 0L) f.readBytes() else null
            }
            trimmed.startsWith("/") -> {
                val f = File(trimmed)
                if (f.exists() && f.length() > 0L) f.readBytes() else null
            }
            else -> {
                val f = File(context.filesDir, trimmed)
                if (f.exists() && f.length() > 0L) f.readBytes() else null
            }
        }
    } catch (_: Exception) {
        null
    }
}

private suspend fun saveVoiceoverToDownloads(
    context: Context,
    audioUrl: String,
    title: String
): String? = withContext(Dispatchers.IO) {
    val bytes = readVoiceoverBytes(context, audioUrl) ?: return@withContext null
    val cleanTitle = title.trim().ifBlank { "Voiceover" }
        .replace(Regex("[^a-zA-Z0-9_-]"), "_")
        .take(36)
    val filename = "ProfEddie_TTS_${cleanTitle}_${System.currentTimeMillis()}.mp3"
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(MediaStore.MediaColumns.MIME_TYPE, "audio/mpeg")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext null
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
            }
            "Downloads/$filename"
        } else {
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, filename)
            outFile.outputStream().use { it.write(bytes) }
            outFile.absolutePath
        }
    } catch (_: Exception) {
        null
    }
}

private suspend fun shareVoiceoverMp3(
    context: Context,
    item: GeneratedVoiceoverEntity,
    brandingFooter: String
): String? = withContext(Dispatchers.IO) {
    val bytes = readVoiceoverBytes(context, item.audioUrl)
        ?: return@withContext "Audio file not found for sharing"
    try {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val cleanTitle = item.title.trim().ifBlank { "Voiceover" }
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .take(36)
        val outFile = File(exportsDir, "ProfEddie_TTS_${cleanTitle}.mp3")
        outFile.outputStream().use { it.write(bytes) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val shareCaption = formatTextWithProfEddieBranding(
            rawText = "${item.title} (${item.voiceName.substringBefore(" - ")})",
            brandingFooter = brandingFooter
        )
        withContext(Dispatchers.Main) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/mpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, item.title)
                putExtra(Intent.EXTRA_TEXT, shareCaption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, item.title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
        null
    } catch (e: Exception) {
        "Unable to share voiceover: ${e.localizedMessage ?: "error"}"
    }
}

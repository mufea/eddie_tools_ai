package com.example.ui.video

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.VideoMetadataSnapshot
import com.example.data.db.GeneratedVideoEntity
import com.example.ui.chat.ChatUiState
import com.example.ui.chat.StudioDebugConsole
import com.example.ui.chat.StudioDebugToggleBar
import com.example.ui.chat.downloadAndroidVideo
import com.example.ui.i18n.LocalAppStrings
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun EddieAiVideoEditorStudioView(
    uiState: ChatUiState,
    paddingValues: PaddingValues,
    onInspectVideo: suspend (String) -> VideoMetadataSnapshot,
    onRunAiEdit: (
        sourceVideoUrl: String,
        params: AiVideoEditorParametersState,
        referenceImageUrl: String?
    ) -> Unit,
    onCancelEdit: () -> Unit,
    onPreviewStabilityFrame: (
        sourceVideoUrl: String,
        params: AiVideoEditorParametersState
    ) -> Unit,
    onClearPendingSource: () -> Unit,
    onClearLog: () -> Unit,
    onSaveToHistory: (
        prompt: String,
        model: String,
        aspectRatio: String,
        resolution: String,
        duration: String,
        videoUrl: String
    ) -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenTopUp: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scrollState = rememberScrollState()

    var sourceVideoUrl by remember { mutableStateOf<String?>(null) }
    var sourceVideoLabel by remember { mutableStateOf("") }
    var videoMetadata by remember { mutableStateOf<VideoMetadataSnapshot?>(null) }
    var referenceImageUrl by remember { mutableStateOf<String?>(null) }

    var params by remember { mutableStateOf(AiVideoEditorParametersState()) }
    var showHistoryPickerSheet by remember { mutableStateOf(false) }
    var showImageHistorySheet by remember { mutableStateOf(false) }
    var showDebugConsole by remember { mutableStateOf(false) }

    // Playback state (Original vs AI Edited comparison)
    var showEditedPreview by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var totalDurationMs by remember { mutableLongStateOf(0L) }

    val editedResultUrl = uiState.aiVideoEditorResultUrl
    val activeVideoUrl = remember(sourceVideoUrl, editedResultUrl, showEditedPreview) {
        if (showEditedPreview && !editedResultUrl.isNullOrBlank()) editedResultUrl else sourceVideoUrl
    }

    // Auto-switch player to Edited Result when a new edit completes
    LaunchedEffect(editedResultUrl) {
        if (!editedResultUrl.isNullOrBlank()) {
            showEditedPreview = true
        }
    }

    // Auto-open log panel while loading
    LaunchedEffect(uiState.aiVideoEditorIsLoading) {
        if (uiState.aiVideoEditorIsLoading) {
            showDebugConsole = true
        }
    }

    // Handle handoff from Video Collection or EddieVideoEditorDialog
    LaunchedEffect(uiState.aiVideoEditorPendingSourceUrl) {
        val pending = uiState.aiVideoEditorPendingSourceUrl?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        sourceVideoUrl = pending
        sourceVideoLabel = uiState.aiVideoEditorPendingSourceLabel ?: "App Video"
        showEditedPreview = false
        onClearPendingSource()
    }

    // Inspect video metadata & keyframe whenever source changes
    LaunchedEffect(sourceVideoUrl) {
        val url = sourceVideoUrl?.takeIf { it.isNotBlank() }
        if (url != null) {
            videoMetadata = onInspectVideo(url)
        } else {
            videoMetadata = null
        }
    }

    // Media3 ExoPlayer instance for live playback
    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    LaunchedEffect(activeVideoUrl) {
        val url = activeVideoUrl
        if (url.isNullOrBlank()) {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            isPlaying = false
            currentPosMs = 0L
            totalDurationMs = 0L
        } else {
            val uri = when {
                url.startsWith("http://") || url.startsWith("https://") || url.startsWith("content://") || url.startsWith("file://") ->
                    Uri.parse(url)
                else -> Uri.fromFile(File(url))
            }
            exoPlayer.setMediaItem(MediaItem.fromUri(uri))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            isPlaying = true
        }
    }

    LaunchedEffect(isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(activeVideoUrl, isPlaying) {
        while (activeVideoUrl != null) {
            isPlaying = exoPlayer.isPlaying
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration
            if (dur > 0L) totalDurationMs = dur
            delay(250)
        }
    }

    // Zero-permission Photo Picker for Video & Reference Image
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            sourceVideoUrl = uri.toString()
            sourceVideoLabel = "Device Gallery Clip"
            showEditedPreview = false
        }
    }

    val refImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            referenceImageUrl = uri.toString()
        }
    }

    val selectedModelSpec = remember(params.selectedMode, params.selectedModelId) {
        AiVideoEditorCatalog.findModel(params.selectedMode, params.selectedModelId)
    }

    val multiRefPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 70)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val maxExtra = (selectedModelSpec.maxReferenceImages - 1).coerceAtLeast(0)
            val newStrings = uris.map { it.toString() }
            if (referenceImageUrl == null) {
                referenceImageUrl = newStrings.first()
                val rest = newStrings.drop(1)
                if (rest.isNotEmpty() && maxExtra > 0) {
                    val combined = (params.additionalReferenceImageUrls + rest).distinct().take(maxExtra)
                    params = params.copy(additionalReferenceImageUrls = combined)
                }
            } else if (maxExtra > 0) {
                val combined = (params.additionalReferenceImageUrls + newStrings)
                    .filter { it != referenceImageUrl }
                    .distinct()
                    .take(maxExtra)
                params = params.copy(additionalReferenceImageUrls = combined)
            }
        }
    }
    val estimatedCredits = remember(params) { AiVideoEditorPricing.estimateCredits(params) }
    val showRefImageCard = (params.selectedMode.supportsReferenceImage || selectedModelSpec.supportsReferenceImage) &&
        selectedModelSpec.id != "lightricks/ltx-2.5/alpha-gen" &&
        selectedModelSpec.id != "fal-ai/birefnet/v2/video"
    val quickPrompts = remember(params.selectedMode) { AiVideoEditorCatalog.quickPromptsForMode(params.selectedMode) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Studio Header
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.videoEditorStudio,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onOpenTopUp,
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFFFB100).copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color(0xFFFFB100).copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = if (uiState.isSubscribed) {
                                "PRO · ${uiState.getFormattedTokens()} Cr"
                            } else {
                                "${uiState.getFormattedTokens()} Cr · Top Up"
                            },
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFD48200)
                        )
                    }
                    if (!uiState.isSubscribed) {
                        Surface(
                            onClick = onOpenSubscription,
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Unlock PRO",
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Text(
                    text = strings.videoEditorStudioSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 2. Source Video Input Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    enabled = !uiState.aiVideoEditorIsLoading,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_video_pick_gallery_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery Video", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = { showHistoryPickerSheet = true },
                    enabled = !uiState.aiVideoEditorIsLoading && uiState.generatedVideos.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_video_pick_history_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("App Videos (${uiState.generatedVideos.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // 3. ExoPlayer Before / After Video Stage
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Black),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Top comparison switcher when both Original & Edited exist
                    if (!sourceVideoUrl.isNullOrBlank() && !editedResultUrl.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Build,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Before / After",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = !showEditedPreview,
                                    onClick = { showEditedPreview = false },
                                    label = { Text("Original", fontSize = 11.sp) }
                                )
                                FilterChip(
                                    selected = showEditedPreview,
                                    onClick = { showEditedPreview = true },
                                    label = { Text("AI Edited", fontSize = 11.sp) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        if (activeVideoUrl != null) {
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        player = exoPlayer
                                        useController = false
                                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                        setBackgroundColor(android.graphics.Color.BLACK)
                                    }
                                },
                                update = { pv -> pv.player = exoPlayer },
                                modifier = Modifier.fillMaxSize()
                            )

                            // Playback & Mute Overlay Controls
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    if (isPlaying) {
                                        Text(
                                            text = "❚❚",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Play",
                                            tint = Color.White
                                        )
                                    }
                                }

                                Slider(
                                    value = if (totalDurationMs > 0L) (currentPosMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                                    onValueChange = { frac ->
                                        if (totalDurationMs > 0L) {
                                            exoPlayer.seekTo((frac * totalDurationMs).toLong())
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )

                                Text(
                                    text = "${formatMsShort(currentPosMs)} / ${formatMsShort(totalDurationMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )

                                TextButton(
                                    onClick = { isMuted = !isMuted },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier.heightIn(min = 38.dp)
                                ) {
                                    Text(
                                        text = if (isMuted) "Muted" else "Sound",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(42.dp)
                                )
                                Text(
                                    text = "Select a video from Gallery or App History to begin",
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        if (uiState.aiVideoEditorIsLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.6f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(color = Color.White)
                                    Text(
                                        text = "Fal.ai & Stability AI processing video...",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }

                    // Metadata Strip
                    if (sourceVideoUrl != null) {
                        val meta = videoMetadata
                        val dimStr = if (meta != null && meta.width > 0 && meta.height > 0) "${meta.width}×${meta.height}" else "Video Loaded"
                        val durStr = if (meta != null && meta.durationMs > 0) " · ${formatMsShort(meta.durationMs)}" else ""
                        val sizeStr = if (meta != null && meta.sizeBytes > 0) " · ${String.format("%.1f", meta.sizeBytes / (1024.0 * 1024.0))} MB" else ""
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$sourceVideoLabel ($dimStr$durStr$sizeStr)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (showEditedPreview && editedResultUrl != null) "Viewing: AI Edited" else "Viewing: Original",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Stability AI Enhanced Frame Preview (if generated)
            val stabilityFramePath = uiState.aiVideoEditorStabilityFramePath
            if (!stabilityFramePath.isNullOrBlank()) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AsyncImage(
                            model = File(stabilityFramePath),
                            contentDescription = "Stability AI Guided Keyframe",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Stability AI Reference Frame Ready",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Used as structural / style anchor for your Fal.ai video edit.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 4. AI Edit Mode Selector Strip
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "AI Video Editing Mode",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AiVideoEditMode.entries.forEach { mode ->
                        val selected = params.selectedMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (!uiState.aiVideoEditorIsLoading) {
                                    val defaultSpec = AiVideoEditorCatalog.defaultModelForMode(mode)
                                    val overrideRes = defaultSpec.supportedResolutionsOverride
                                    val clampedRes = if (!overrideRes.isNullOrEmpty()) {
                                        overrideRes.firstOrNull { it.equals(params.resolution, ignoreCase = true) } ?: overrideRes.first()
                                    } else {
                                        when (defaultSpec.maxResolutionCap) {
                                            "720p" -> if (params.resolution.equals("1080p", true) || params.resolution.equals("4K", true) || params.resolution.equals("8K", true) || params.resolution.equals("2k", true) || params.resolution.equals("768p", true) || params.resolution.equals("540p", true)) "720p" else params.resolution
                                            "1080p" -> if (params.resolution.equals("4K", true) || params.resolution.equals("8K", true) || params.resolution.equals("2k", true) || params.resolution.equals("768p", true) || params.resolution.equals("540p", true)) "1080p" else params.resolution
                                            else -> if (params.resolution.equals("8K", true) || params.resolution.equals("2k", true) || params.resolution.equals("768p", true) || params.resolution.equals("540p", true)) "1080p" else params.resolution
                                        }
                                    }
                                    val overrideRatios = defaultSpec.supportedAspectRatiosOverride
                                    val clampedRatio = if (!overrideRatios.isNullOrEmpty()) {
                                        overrideRatios.firstOrNull { it.equals(params.aspectRatio, ignoreCase = true) } ?: overrideRatios.first()
                                    } else if (AiVideoEditorCatalog.aspectRatios.any { it.equals(params.aspectRatio, ignoreCase = true) }) {
                                        params.aspectRatio
                                    } else {
                                        "auto"
                                    }
                                    params = params.copy(
                                        selectedMode = mode,
                                        selectedModelId = defaultSpec.id,
                                        extendSeconds = params.extendSeconds.coerceAtMost(defaultSpec.maxExtendSeconds),
                                        resolution = clampedRes,
                                        aspectRatio = clampedRatio,
                                        additionalReferenceImageUrls = if (defaultSpec.supportsMultiReferenceImages) {
                                            params.additionalReferenceImageUrls
                                        } else {
                                            emptyList()
                                        }
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = mode.shortLabel,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier.testTag("ai_video_mode_${mode.id}")
                        )
                    }
                }
                Text(
                    text = params.selectedMode.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 5. Prompt & Quick Suggestion Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = params.prompt,
                    onValueChange = { if (!uiState.aiVideoEditorIsLoading) params = params.copy(prompt = it) },
                    label = {
                        Text(
                            when (params.selectedMode) {
                                AiVideoEditMode.PROMPT_EDIT -> "Describe your video edit..."
                                AiVideoEditMode.STYLE_TRANSFER -> "Style / aesthetic direction (optional)"
                                AiVideoEditMode.OBJECT_SWAP -> "Describe what to swap with reference image..."
                                AiVideoEditMode.BG_REMOVE_REPLACE -> if (selectedModelSpec.id == "lightricks/ltx-2.5/alpha-gen") {
                                    "Prompt not needed (automatic Alpha Gen matting)"
                                } else {
                                    "Background prompt (for AI Scene mode)"
                                }
                                AiVideoEditMode.REFRAME_EXPAND -> if (selectedModelSpec.id == "lightricks/ltx-2.5/reframe") {
                                    "Prompt not needed (automatic LTX canvas reframe)"
                                } else {
                                    "Outpaint border guidance prompt (optional)"
                                }
                                AiVideoEditMode.EXTEND_CLIP -> "How should the clip continue?"
                                else -> "Guidance prompt (optional)"
                            }
                        )
                    },
                    placeholder = { Text(quickPrompts.firstOrNull() ?: "Describe the AI edit...") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_video_editor_prompt_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickPrompts.forEach { sample ->
                        SuggestionChip(
                            onClick = {
                                if (!uiState.aiVideoEditorIsLoading) params = params.copy(prompt = sample)
                            },
                            label = {
                                Text(
                                    text = sample,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 11.sp
                                )
                            }
                        )
                    }
                }
            }

            // 6. Optional / Required Reference Image Card
            if (showRefImageCard) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)),
                    border = BorderStroke(
                        1.dp,
                        if (params.selectedMode.requiresReferenceImage && referenceImageUrl == null) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        }
                    ),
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
                                text = when {
                                    params.selectedMode.requiresReferenceImage -> "Reference Image (Required for Swap)"
                                    selectedModelSpec.supportsMultiReferenceImages -> {
                                        val totalRefs = (if (referenceImageUrl != null) 1 else 0) + params.additionalReferenceImageUrls.size
                                        "Multi-Reference Images ($totalRefs/${selectedModelSpec.maxReferenceImages})"
                                    }
                                    else -> "Reference Image (Optional Style / Subject)"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            if (referenceImageUrl != null || params.additionalReferenceImageUrls.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        referenceImageUrl = null
                                        params = params.copy(additionalReferenceImageUrls = emptyList())
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove Reference Images")
                                }
                            }
                        }

                        if (referenceImageUrl != null) {
                            AsyncImage(
                                model = referenceImageUrl,
                                contentDescription = "Selected Reference Image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }

                        if (selectedModelSpec.supportsMultiReferenceImages && params.additionalReferenceImageUrls.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(params.additionalReferenceImageUrls, key = { it }) { extraUrl ->
                                    Box(modifier = Modifier.size(64.dp)) {
                                        AsyncImage(
                                            model = extraUrl,
                                            contentDescription = "Extra reference image",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Surface(
                                            onClick = {
                                                params = params.copy(
                                                    additionalReferenceImageUrls = params.additionalReferenceImageUrls.filterNot { it == extraUrl }
                                                )
                                            },
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.65f),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(2.dp)
                                                .size(18.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    if (selectedModelSpec.supportsMultiReferenceImages) {
                                        multiRefPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    } else {
                                        refImagePickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                },
                                enabled = !uiState.aiVideoEditorIsLoading,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (selectedModelSpec.supportsMultiReferenceImages) {
                                        "Pick Refs (1–${selectedModelSpec.maxReferenceImages})"
                                    } else {
                                        "Pick Image"
                                    },
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = { showImageHistorySheet = true },
                                enabled = !uiState.aiVideoEditorIsLoading && uiState.generatedImages.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                            ) {
                                Text("AI Images (${uiState.generatedImages.size})", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 7. Dynamic Parameters Card
            AiVideoEditorParametersCard(
                params = params,
                isSubscribed = uiState.isSubscribed,
                hasSourceVideo = !sourceVideoUrl.isNullOrBlank(),
                isLoading = uiState.aiVideoEditorIsLoading,
                onParamsChange = { params = it },
                onPreviewStabilityFrame = {
                    val src = sourceVideoUrl
                    if (src.isNullOrBlank()) {
                        Toast.makeText(context, "Select a video first.", Toast.LENGTH_SHORT).show()
                    } else {
                        onPreviewStabilityFrame(src, params)
                    }
                }
            )

            // 8. Run / Cancel Action Row
            val isPromptOptionalForModel = params.selectedMode == AiVideoEditMode.STYLE_TRANSFER ||
                selectedModelSpec.id == "fal-ai/recast-pro"
            val canSubmit = !sourceVideoUrl.isNullOrBlank() &&
                (!params.selectedMode.requiresPrompt || params.prompt.isNotBlank() || isPromptOptionalForModel) &&
                (!params.selectedMode.requiresReferenceImage || !referenceImageUrl.isNullOrBlank())

            if (uiState.aiVideoEditorIsLoading) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedButton(
                        onClick = onCancelEdit,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("ai_video_editor_cancel_btn")
                    ) {
                        Text("Cancel AI Video Job", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Button(
                    onClick = {
                        val src = sourceVideoUrl ?: return@Button
                        onRunAiEdit(src, params, referenceImageUrl)
                    },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("ai_video_editor_run_btn")
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Apply AI Video Edit (~${estimatedCredits.roundToInt()} Cr)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            // 9. Edited Video Result Export & Chain Actions
            if (!editedResultUrl.isNullOrBlank()) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "AI Edited Video Ready",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    Toast.makeText(context, "Saving to Movies...", Toast.LENGTH_SHORT).show()
                                    downloadAndroidVideo(context, editedResultUrl, "ai_edit_${System.currentTimeMillis()}") { path ->
                                        Toast.makeText(
                                            context,
                                            if (path != null) "Saved video: $path" else "Failed to export video.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_video_editor_download_btn")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Download")
                            }

                            OutlinedButton(
                                onClick = {
                                    try {
                                        val shareIntent = Intent(Intent.ACTION_SEND)
                                        val localFile = File(editedResultUrl.removePrefix("file://"))
                                        if (localFile.exists()) {
                                            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                                            val exportCopy = File(exportDir, localFile.name)
                                            localFile.copyTo(exportCopy, overwrite = true)
                                            val uri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                exportCopy
                                            )
                                            shareIntent.type = "video/mp4"
                                            shareIntent.putExtra(Intent.EXTRA_STREAM, uri)
                                            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        } else {
                                            shareIntent.type = "text/plain"
                                            shareIntent.putExtra(Intent.EXTRA_TEXT, editedResultUrl)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share AI Edited Video"))
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Unable to share video clip.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_video_editor_share_btn")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share")
                            }
                        }

                        val secondaryProResUrl = uiState.aiVideoEditorSecondaryResultUrl
                        if (!secondaryProResUrl.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = uiState.aiVideoEditorSecondaryResultLabel ?: "ProRes 4444 Cutout (.mov)",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "Straight-alpha ProRes 4444 QuickTime file ready for desktop NLE compositing.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                try {
                                                    val filename = "EddieAlphaCutout_${System.currentTimeMillis()}.mov"
                                                    val dm = context.getSystemService(android.content.Context.DOWNLOAD_SERVICE) as android.app.DownloadManager
                                                    val req = android.app.DownloadManager.Request(Uri.parse(secondaryProResUrl)).apply {
                                                        setTitle("Eddie ProRes 4444 Alpha Cutout")
                                                        setDescription("Downloading $filename")
                                                        setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                                        setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, filename)
                                                        setMimeType("video/quicktime")
                                                        setAllowedOverMetered(true)
                                                        setAllowedOverRoaming(true)
                                                    }
                                                    dm.enqueue(req)
                                                    Toast.makeText(context, "Downloading ProRes 4444 (.mov) to Downloads...", Toast.LENGTH_LONG).show()
                                                } catch (e: Exception) {
                                                    Toast.makeText(context, "Unable to enqueue .mov download.", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 44.dp)
                                                .testTag("ai_video_editor_download_prores_btn")
                                        ) {
                                            Text("Download .mov", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                try {
                                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_TEXT, secondaryProResUrl)
                                                    }
                                                    context.startActivity(Intent.createChooser(shareIntent, "Share ProRes 4444 Cutout Link"))
                                                } catch (e: Exception) {
                                                    Toast.makeText(context, "Unable to share ProRes link.", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 44.dp)
                                                .testTag("ai_video_editor_share_prores_btn")
                                        ) {
                                            Text("Share .mov Link", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    sourceVideoUrl = editedResultUrl
                                    sourceVideoLabel = "Edited Clip (Chained)"
                                    showEditedPreview = false
                                    Toast.makeText(context, "Loaded edited video as next input!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_video_editor_chain_btn")
                            ) {
                                Text("Edit Further", maxLines = 1)
                            }

                            Button(
                                onClick = {
                                    val summaryPrompt = params.prompt.trim().ifBlank { params.selectedMode.title }
                                    onSaveToHistory(
                                        "${params.selectedMode.shortLabel}: $summaryPrompt",
                                        selectedModelSpec.id,
                                        params.aspectRatio,
                                        params.resolution,
                                        videoMetadata?.durationMs?.takeIf { it > 0 }?.let { "${(it / 1000L).coerceAtLeast(1L)}s" } ?: "5s",
                                        editedResultUrl
                                    )
                                    Toast.makeText(context, "Saved to App Video Collection!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_video_editor_save_history_btn")
                            ) {
                                Text("Save Copy", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 10. Real-Time Queue Progress Console
            StudioDebugToggleBar(
                title = "Progress Window (Fal.ai + Stability Video Pipeline)",
                isOpen = showDebugConsole,
                onToggle = { showDebugConsole = !showDebugConsole },
                hasLogs = uiState.aiVideoEditorLog.isNotBlank(),
                isLoading = uiState.aiVideoEditorIsLoading
            )

            AnimatedVisibility(
                visible = showDebugConsole,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                StudioDebugConsole(
                    title = "AI Video Editor Queue Console",
                    logText = uiState.aiVideoEditorLog,
                    isLoading = uiState.aiVideoEditorIsLoading,
                    onClearLog = onClearLog,
                    onClose = { showDebugConsole = false }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Bottom Sheet: Pick from Previously Generated Videos
    if (showHistoryPickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistoryPickerSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Select Video from History",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.generatedVideos, key = { it.id }) { item ->
                        VideoHistoryRowItem(
                            video = item,
                            onSelect = {
                                sourceVideoUrl = item.videoUrl
                                sourceVideoLabel = item.prompt.take(36).ifBlank { "App Video" }
                                showEditedPreview = false
                                showHistoryPickerSheet = false
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Bottom Sheet: Pick Reference Image from AI Image Studio History
    if (showImageHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showImageHistorySheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Select Reference Image from Studio",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(uiState.generatedImages, key = { it.id }) { img ->
                        Column(
                            modifier = Modifier
                                .width(110.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    referenceImageUrl = img.imageUrl
                                    showImageHistorySheet = false
                                },
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AsyncImage(
                                model = img.imageUrl,
                                contentDescription = img.prompt,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(110.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Text(
                                text = img.prompt,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun VideoHistoryRowItem(
    video: GeneratedVideoEntity,
    onSelect: () -> Unit
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.prompt,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${video.model} · ${video.aspectRatio} · ${video.resolution} · ${video.duration}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatMsShort(ms: Long): String {
    val totalSecs = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSecs / 60L
    val secs = totalSecs % 60L
    return String.format("%d:%02d", mins, secs)
}

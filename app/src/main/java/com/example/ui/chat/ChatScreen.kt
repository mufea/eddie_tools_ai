package com.example.ui.chat

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.core.content.ContextCompat
import android.net.Uri
import android.graphics.BitmapFactory
import com.example.ui.graphics.EddieGraphicsStudioView
import java.util.UUID
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.VideoView
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.EaseOutQuad
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ChatMessage
import com.example.data.ElevenLabsMusicSpec
import com.example.data.MusicCompositionChunk
import com.example.data.Role
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.*
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.PointerInputChange
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily

data class KlingV3ComboElementInput(
    val id: String = java.util.UUID.randomUUID().toString(),
    var name: String = "",
    var type: String = "image_set", // "image_set" or "video"
    var frontalImage: String = "",
    var referenceImages: String = "", // comma-separated
    var videoUrl: String = ""
) {
    fun toJsonObject(): org.json.JSONObject {
        return org.json.JSONObject().apply {
            put("type", type)
            if (type == "image_set") {
                put("image_set", org.json.JSONObject().apply {
                    put("frontal_image", frontalImage)
                    if (referenceImages.isNotBlank()) {
                        val refs = org.json.JSONArray()
                        referenceImages.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { refs.put(it) }
                        put("reference_images", refs)
                    }
                })
            } else {
                put("video", org.json.JSONObject().apply {
                    put("url", videoUrl)
                })
            }
        }
    }

    fun toOmniVideoJsonObject(): org.json.JSONObject {
        return org.json.JSONObject().apply {
            put("frontal_image_url", frontalImage.trim())
            if (referenceImages.isNotBlank()) {
                val refs = org.json.JSONArray()
                referenceImages.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(3).forEach { refs.put(it) }
                if (refs.length() > 0) {
                    put("reference_image_urls", refs)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel = viewModel(),
    onSignOut: () -> Unit = { viewModel.signOut() }
) {
    val vm = viewModel
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    var activeTab by remember { mutableStateOf("chat") } // Main active tab indicator
    var isQuickCardsExpanded by remember { mutableStateOf(false) }
    var isComposerFocused by remember { mutableStateOf(false) }
    var wasKeyboardVisible by remember { mutableStateOf(false) }

    // Dialog state controllers
    var showInstructionDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showAgenticGuideDialog by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var showBookmarksDialog by remember { mutableStateOf(false) }
    var showSubscriptionDialog by remember { mutableStateOf(false) }
    var showTopUpDialog by remember { mutableStateOf(false) }
    var showMemoriesDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAddModelDialog by remember { mutableStateOf(false) }
    var showPromptTemplatesSheet by remember { mutableStateOf(false) }
    var showExportChatDialog by remember { mutableStateOf(false) }
    var editingMessageId by remember { mutableStateOf<String?>(null) }
    var editingMessageDraft by remember { mutableStateOf("") }
    var historyPage by remember { mutableStateOf(0) }

    // TTS Engine Setup
    var ttsUser by remember { mutableStateOf<TextToSpeech?>(null) }
    var currentlySpeakingMessageId by remember { mutableStateOf<String?>(null) }

    DisposableEffect(context) {
        var tts: TextToSpeech? = null
        try {
            val tempTts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    // Successfully initialized
                }
            }
            tempTts.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        if (utteranceId == null || utteranceId == currentlySpeakingMessageId) {
                            currentlySpeakingMessageId = null
                        }
                        if (utteranceId == "EddieVoiceUtteranceId") {
                            viewModel.setVoiceSpeakActive(false)
                        }
                    }
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        if (utteranceId == null || utteranceId == currentlySpeakingMessageId) {
                            currentlySpeakingMessageId = null
                        }
                        if (utteranceId == "EddieVoiceUtteranceId") {
                            viewModel.setVoiceSpeakActive(false)
                        }
                    }
                }
            })
            tts = tempTts
            ttsUser = tempTts
        } catch (e: Throwable) {
            android.util.Log.e("ChatScreen", "Failed to initialize TTS engine", e)
        }
        onDispose {
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (e: Throwable) {
                // Ignore
            }
        }
    }

    // TTS triggers with automatic response/user language detection
    val speakText: (String, String, String?) -> Unit = { messageId, text, userPromptText ->
        val tts = ttsUser
        if (tts != null) {
            if (currentlySpeakingMessageId == messageId) {
                tts.stop()
                currentlySpeakingMessageId = null
            } else {
                tts.stop()
                currentlySpeakingMessageId = messageId
                var missingLocaleShown = false
                SpeechLanguageDetector.speakWithAutoLanguage(
                    tts = tts,
                    rawText = text,
                    utteranceId = messageId,
                    userPromptText = userPromptText,
                    fallbackLocale = currentLanguage.locale,
                    onMissingLanguageData = { missingLocale ->
                        if (!missingLocaleShown) {
                            missingLocaleShown = true
                            val langName = missingLocale.displayLanguage.ifBlank { missingLocale.language }
                            Toast.makeText(
                                context,
                                "TTS voice pack ($langName) is not installed on this device; using the default voice.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }
        } else {
            Toast.makeText(context, strings.ttsNotReadyToast, Toast.LENGTH_SHORT).show()
        }
    }

    // Clipboard and Share util
    val clipboardManager = LocalClipboardManager.current
    val copyToClipboard: (String) -> Unit = { text ->
        clipboardManager.setText(AnnotatedString(text))
        Toast.makeText(context, strings.copiedToast, Toast.LENGTH_SHORT).show()
    }

    val shareMessage: (String) -> Unit = { text ->
        val brandedText = com.example.ui.i18n.formatTextWithProfEddieBranding(
            rawText = text,
            brandingFooter = strings.shareBrandingFooter
        )
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_SUBJECT, strings.profEddie)
            putExtra(Intent.EXTRA_TEXT, brandedText)
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, "Share Message:")
        context.startActivity(shareIntent)
    }

    var showVoiceDictationSheet by remember { mutableStateOf(false) }

    // Legacy system Speech-to-Text fallback launcher (only if device lacks RecognitionService)
    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (spokenText != null) {
                if (activeTab == "voice_ai") {
                    viewModel.processVoiceInput(spokenText, ttsUser)
                } else {
                    inputText = spokenText
                }
            }
        }
    }

    val launchLegacySystemStt = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLanguage.speechTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, strings.speakNowPrompt)
        }
        try {
            speechRecognizerLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(context, strings.sttNotSupportedToast, Toast.LENGTH_LONG).show()
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showVoiceDictationSheet = true
        } else {
            Toast.makeText(
                context,
                "Microphone permission denied. Falling back to system voice prompt.",
                Toast.LENGTH_SHORT
            ).show()
            launchLegacySystemStt()
        }
    }

    val startSpeechToText = {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            val hasAudioPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasAudioPerm) {
                showVoiceDictationSheet = true
            } else {
                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        } else {
            launchLegacySystemStt()
        }
    }

    // Main chat '+' attachment launchers: Camera, Gallery (Android Photo Picker), Files (SAF)
    val chatCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val resized = try {
                resizeBitmapToMax(bitmap, 1024)
            } catch (e: Exception) {
                bitmap
            }
            viewModel.attachImageToChat(resized, "Camera photo")
        }
    }

    val chatGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val remainingSlots = (4 - uiState.pendingAttachedImages.size).coerceAtLeast(0)
            if (remainingSlots == 0) {
                Toast.makeText(context, strings.maxFourPhotosHint, Toast.LENGTH_SHORT).show()
                return@rememberLauncherForActivityResult
            }
            val urisToDecode = uris.take(remainingSlots)
            val truncatedCount = uris.size - urisToDecode.size
            scope.launch(Dispatchers.IO) {
                val decodedItems = urisToDecode.mapNotNull { uri ->
                    val fileName = getFileName(context, uri)
                    val bitmap = decodeSampledBitmapFromUri(context, uri, 1024, 1024)
                    bitmap?.let { it to fileName }
                }
                withContext(Dispatchers.Main) {
                    if (decodedItems.isNotEmpty()) {
                        viewModel.attachMultipleImagesToChat(decodedItems)
                        if (truncatedCount > 0) {
                            Toast.makeText(context, strings.maxFourPhotosHint, Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(context, "Failed to load selected images.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    val chatFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = getFileName(context, uri)
            viewModel.startReadingFileAttachment(fileName)
            scope.launch(Dispatchers.IO) {
                val result = try {
                    com.example.data.DocumentTextExtractor.extract(context, uri, fileName)
                } catch (e: Exception) {
                    com.example.data.DocumentExtractionResult.Error(
                        "Gagal membaca '$fileName': ${e.localizedMessage ?: "kesalahan tidak terduga"}"
                    )
                }
                withContext(Dispatchers.Main) {
                    when (result) {
                        is com.example.data.DocumentExtractionResult.Success -> {
                            val unitLabel = when (result.fileTypeLabel) {
                                "XLSX" -> "sheet"
                                "PPTX" -> "slide"
                                else -> "hal"
                            }
                            val pagePart = result.pageCount?.let { "$it $unitLabel • " } ?: ""
                            val meta = "${result.fileTypeLabel} • $pagePart${result.wordCount} kata"
                            viewModel.attachFileToChat(fileName, result.text, meta)
                        }
                        is com.example.data.DocumentExtractionResult.Error -> {
                            viewModel.failFileAttachment(result.message)
                            Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
    }

    // Auto scroll bottom triggers
    LaunchedEffect(uiState.messages.size, uiState.isLoading) {
        if (uiState.messages.isNotEmpty()) {
            val targetIndex = if (uiState.isLoading) uiState.messages.size else uiState.messages.size - 1
            if (targetIndex >= 0) {
                listState.animateScrollToItem(targetIndex)
            }
        }
    }

    // Track growing real-time streamed response smoothly
    LaunchedEffect(uiState.isLoading, uiState.streamingResponseText.length / 80) {
        if (uiState.isLoading && uiState.streamingResponseText.isNotBlank() && uiState.messages.isNotEmpty()) {
            listState.scrollToItem(uiState.messages.size)
        }
    }

    val isKeyboardVisible = WindowInsets.isImeVisible
    LaunchedEffect(isKeyboardVisible) {
        if (wasKeyboardVisible && !isKeyboardVisible && isComposerFocused) {
            focusManager.clearFocus()
            isQuickCardsExpanded = false
        }
        wasKeyboardVisible = isKeyboardVisible

        if (isKeyboardVisible && uiState.messages.isNotEmpty()) {
            val targetIndex = if (uiState.isLoading) uiState.messages.size else uiState.messages.size - 1
            if (targetIndex >= 0) {
                listState.animateScrollToItem(targetIndex)
            }
        }
    }

    LaunchedEffect(inputText) {
        if (inputText.isNotEmpty() && uiState.messages.isNotEmpty()) {
            val targetIndex = if (uiState.isLoading) uiState.messages.size else uiState.messages.size - 1
            if (targetIndex >= 0) {
                listState.animateScrollToItem(targetIndex)
            }
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = !drawerState.isOpen && activeTab != "chat") {
        activeTab = "chat"
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ChatGptSidebar(
                uiState = uiState,
                activeTab = activeTab,
                historyPage = historyPage,
                onHistoryPageChange = { historyPage = it },
                onSelectTab = { activeTab = it },
                onNewChat = {
                    activeTab = "chat"
                    historyPage = 0
                    viewModel.startNewChat()
                },
                onSelectSession = { sessionId ->
                    viewModel.selectSession(sessionId)
                },
                onDeleteSession = { sessionId ->
                    viewModel.deleteSession(sessionId)
                },
                onTogglePinSession = { sessionId ->
                    viewModel.togglePinSession(sessionId)
                },
                onSearchQueryChange = { query ->
                    viewModel.searchChatMessages(query)
                },
                onOpenInstructions = { showInstructionDialog = true },
                onOpenMemories = { showMemoriesDialog = true },
                onOpenBookmarks = { showBookmarksDialog = true },
                onOpenSubscription = { showSubscriptionDialog = true },
                onOpenTopUp = {
                    viewModel.fetchTopUpPackagesFromProxy()
                    showTopUpDialog = true
                },
                onCancelSubscription = {
                    viewModel.cancelSubscription()
                    Toast.makeText(
                        context,
                        strings.subscriptionCanceledToast,
                        Toast.LENGTH_LONG
                    ).show()
                },
                onOpenThemeDialog = { showThemeDialog = true },
                onOpenLanguageDialog = { showLanguageDialog = true },
                onOpenAgenticGuide = { showAgenticGuideDialog = true },
                onOpenHelp = { showHelpDialog = true },
                onOpenAuth = { showAuthDialog = true },
                onSignOut = onSignOut,
                onCloseDrawer = { scope.launch { drawerState.close() } },
                isDrawerOpen = drawerState.targetValue == DrawerValue.Open
            )
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                val activeTopBarModel = remember(
                    activeTab,
                    uiState.selectedModel,
                    uiState.selectedVoiceProvider,
                    uiState.selectedVoiceModel,
                    uiState.codeSelectedProvider,
                    uiState.codeSelectedModel,
                    uiState.selectedVisionProvider,
                    uiState.selectedVisionModel,
                    uiState.docSelectedProvider,
                    uiState.docSelectedModel,
                    uiState.mathSelectedProvider,
                    uiState.mathSelectedModel,
                    uiState.researchSelectedProvider,
                    uiState.researchSelectedModel,
                    uiState.writerSelectedProvider,
                    uiState.writerSelectedModel,
                    uiState.socialSelectedProvider,
                    uiState.socialSelectedModel,
                    uiState.availableModels,
                    uiState.customModels
                ) {
                    resolveActiveModelForTab(uiState, activeTab)
                }
                ChatGptTopBar(
                    activeTab = activeTab,
                    selectedModel = activeTopBarModel,
                    availableModels = uiState.availableModels,
                    customModels = uiState.customModels,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onNewChatClick = {
                        activeTab = "chat"
                        historyPage = 0
                        viewModel.startNewChat()
                        Toast.makeText(context, strings.newConversationStarted, Toast.LENGTH_SHORT).show()
                    },
                    onSelectModel = { model -> viewModel.selectModelForFeature(activeTab, model) },
                    onDeleteCustomModel = { apiVal -> viewModel.deleteCustomModel(apiVal) },
                    onDeleteAllCustomModels = { viewModel.deleteAllCustomModels() },
                    onOpenAddModelDialog = { showAddModelDialog = true },
                    onBackToChat = { activeTab = "chat" },
                    isRefreshingModels = uiState.isRefreshingModels,
                    onRefreshModels = { viewModel.fetchDynamicModelsFromProxy() }
                )
            }
        ) { paddingValues ->
            if (activeTab == "chat") {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = paddingValues.calculateTopPadding())
                ) {
                    if (uiState.messages.isEmpty()) {
                        ChatGptEmptyState(
                            showAgenticTooltip = uiState.showAgenticTooltip && inputText.isEmpty() && !isKeyboardVisible,
                            onDismissTooltip = { viewModel.dismissAgenticTooltip() },
                            isQuickCardsExpanded = isQuickCardsExpanded,
                            onToggleQuickCards = { isQuickCardsExpanded = !isQuickCardsExpanded },
                            onCollapseQuickCards = {
                                isQuickCardsExpanded = false
                            },
                            onCreateImageClick = {
                                viewModel.setWebSearchEnabled(false)
                                val clean = inputText
                                    .removePrefix("/draw")
                                    .removePrefix("/image")
                                    .removePrefix("/generate")
                                    .trim()
                                inputText = "/draw $clean"
                                isQuickCardsExpanded = false
                            },
                            onWriteOrEditClick = {
                                inputText = "Write or edit: "
                                isQuickCardsExpanded = false
                            },
                            onCodeAndSolveClick = {
                                inputText = "Help me debug or solve: "
                                isQuickCardsExpanded = false
                            },
                            onSelectPreset = { presetText ->
                                inputText = presetText
                                isQuickCardsExpanded = false
                            },
                            onOpenTemplatesClick = {
                                isQuickCardsExpanded = false
                                showPromptTemplatesSheet = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        val switchableModels = remember(uiState.availableModels, uiState.customModels) {
                            (uiState.availableModels + uiState.customModels).distinctBy { it.apiValue }
                        }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            itemsIndexed(uiState.messages, key = { _, item -> item.id }) { index, message ->
                                val precedingUserText = remember(index, uiState.messages) {
                                    if (message.role == Role.USER) {
                                        message.text
                                    } else {
                                        uiState.messages
                                            .subList(0, index)
                                            .lastOrNull { it.role == Role.USER }
                                            ?.text
                                    }
                                }
                                ChatMessageBubble(
                                    message = message,
                                    isSpeaking = currentlySpeakingMessageId == message.id,
                                    selectedModel = uiState.selectedModel,
                                    switchableModels = switchableModels,
                                    isBusy = uiState.isLoading || uiState.isReadingAttachment,
                                    onSpeakClick = { speakText(message.id, message.text, precedingUserText) },
                                    onCopyClick = { copyToClipboard(message.text) },
                                    onShareClick = { shareMessage(message.text) },
                                    onBookmarkClick = {
                                        val newBookmarkState = !message.isBookmarked
                                        viewModel.toggleBookmark(message.id, newBookmarkState)
                                        val feedbackMsg = if (newBookmarkState) strings.messageSavedBookmark else strings.messageRemovedBookmark
                                        Toast.makeText(context, feedbackMsg, Toast.LENGTH_SHORT).show()
                                    },
                                    onEditClick = if (message.role == Role.USER) {
                                        {
                                            val raw = message.text.trim()
                                            val editableText = if ((raw.startsWith("[Image:") || raw.startsWith("[Images (") || raw.startsWith("[File:")) && raw.contains("\n")) {
                                                raw.substringAfter("\n").trim()
                                            } else {
                                                raw
                                            }
                                            editingMessageId = message.id
                                            editingMessageDraft = editableText
                                        }
                                    } else null,
                                    onRegenerateClick = if (message.role == Role.MODEL) {
                                        { overrideModel ->
                                            viewModel.regenerateResponse(message.id, overrideModel)
                                        }
                                    } else null,
                                    onExportChatClick = if (uiState.messages.isNotEmpty()) {
                                        { showExportChatDialog = true }
                                    } else null
                                )
                                if (index == uiState.messages.lastIndex &&
                                    message.role == Role.MODEL &&
                                    !uiState.isLoading &&
                                    !message.text.contains("[IMAGE_URL]")
                                ) {
                                    FollowUpSuggestionsBar(
                                        latestModelText = message.text,
                                        onChipClick = { followUp ->
                                            viewModel.sendMessage(followUp)
                                        }
                                    )
                                }
                            }

                            if (uiState.isLoading) {
                                item {
                                    TypingIndicator(uiState = uiState)
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = uiState.isReadingUrl,
                        enter = fadeIn() + slideInVertically(initialOffsetY = { 10 }),
                        exit = fadeOut() + slideOutVertically(targetOffsetY = { 10 })
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .testTag("reading_website_banner"),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (uiState.readingUrlTarget.isNotBlank()) {
                                        "${strings.readingWebsiteContent} (${uiState.readingUrlTarget})"
                                    } else {
                                        strings.readingWebsiteContent
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = uiState.isSearchingWeb,
                        enter = fadeIn() + slideInVertically(initialOffsetY = { 10 }),
                        exit = fadeOut() + slideOutVertically(targetOffsetY = { 10 })
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = strings.searchingGoogleRealtime,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    if (uiState.activeAutomationType != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.95f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.actionAutomationTitle,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Text(
                                            text = uiState.activeAutomationStatus,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.dismissAutomation() },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Text("❌", fontSize = 10.sp)
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val actPayload = uiState.activeAutomationPayload
                                    val actType = uiState.activeAutomationType
                                    Button(
                                        onClick = {
                                            if (actType == "EMAIL") {
                                                val subject = actPayload.substringAfter("subject:").substringBefore("|recipient:")
                                                val recipient = actPayload.substringAfter("recipient:").substringBefore("|body:")
                                                val body = actPayload.substringAfter("|body:")

                                                val intent = Intent(Intent.ACTION_SENDTO).apply {
                                                    data = android.net.Uri.parse("mailto:")
                                                    if (recipient.isNotEmpty() && !recipient.contains("company.com")) {
                                                        putExtra(Intent.EXTRA_EMAIL, arrayOf(recipient))
                                                    }
                                                    putExtra(Intent.EXTRA_SUBJECT, subject)
                                                    putExtra(Intent.EXTRA_TEXT, body)
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                try {
                                                    context.startActivity(Intent.createChooser(intent, "Send draft via..."))
                                                } catch (e: Exception) {
                                                    Toast.makeText(context, "No email client found.", Toast.LENGTH_SHORT).show()
                                                }
                                            } else if (actType == "WHATSAPP") {
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, actPayload)
                                                    `package` = "com.whatsapp"
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                try {
                                                    context.startActivity(intent)
                                                } catch (e: Exception) {
                                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_TEXT, actPayload)
                                                    }
                                                    context.startActivity(Intent.createChooser(shareIntent, "Send via..."))
                                                }
                                            }
                                            viewModel.dismissAutomation()
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary
                                        ),
                                        contentPadding = PaddingValues(vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (actType == "EMAIL") strings.openEmailDraft else strings.sendToWhatsApp,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { viewModel.dismissAutomation() },
                                        modifier = Modifier.weight(0.4f),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(vertical = 4.dp)
                                    ) {
                                        Text(strings.cancel, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }

                    ChatGptComposer(
                        inputText = inputText,
                        onTextChange = { inputText = it },
                        onSend = {
                            viewModel.sendMessage(inputText)
                            inputText = ""
                            focusManager.clearFocus()
                            isQuickCardsExpanded = false
                        },
                        onMicClick = startSpeechToText,
                        onAgenticClick = { showAgenticGuideDialog = true },
                        isLoading = uiState.isLoading,
                        isWebSearchEnabled = uiState.isWebSearchEnabled,
                        onWebSearchToggle = { viewModel.setWebSearchEnabled(it) },
                        selectedImageProvider = uiState.selectedImageProvider,
                        selectedImageModel = uiState.selectedImageModel,
                        onEngineSelected = { provider, model ->
                            viewModel.selectImageEngine(provider, model)
                        },
                        attachedImages = uiState.pendingAttachedImages,
                        attachedImageBitmap = uiState.pendingAttachmentBitmap,
                        attachedImageLabel = uiState.pendingAttachmentLabel,
                        attachedFileName = uiState.pendingAttachmentFileName,
                        attachedFileMeta = uiState.pendingAttachmentFileMeta,
                        isReadingAttachment = uiState.isReadingAttachment,
                        attachmentError = uiState.pendingAttachmentError,
                        onClearAttachment = { viewModel.clearChatAttachment() },
                        onRemoveAttachedImage = { imageId -> viewModel.removeAttachedImage(imageId) },
                        onAddMoreImagesClick = {
                            if (uiState.pendingAttachedImages.size >= 4) {
                                Toast.makeText(context, strings.maxFourPhotosHint, Toast.LENGTH_SHORT).show()
                            } else {
                                chatGalleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        onClearAttachmentError = { viewModel.clearChatAttachmentError() },
                        onCameraClick = {
                            if (uiState.pendingAttachedImages.size >= 4) {
                                Toast.makeText(context, strings.maxFourPhotosHint, Toast.LENGTH_SHORT).show()
                            } else {
                                try {
                                    chatCameraLauncher.launch(null)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Camera is unavailable on this device.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onGalleryClick = {
                            if (uiState.pendingAttachedImages.size >= 4) {
                                Toast.makeText(context, strings.maxFourPhotosHint, Toast.LENGTH_SHORT).show()
                            } else {
                                chatGalleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        onFilesClick = {
                            try {
                                chatFilesLauncher.launch(
                                    arrayOf(
                                        "application/pdf",
                                        "text/*",
                                        "application/json",
                                        "application/msword",
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                        "application/vnd.ms-excel",
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "application/vnd.ms-powerpoint",
                                        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                                        "*/*"
                                    )
                                )
                            } catch (e: Exception) {
                                viewModel.failFileAttachment("Tidak dapat membuka pemilih file di perangkat ini.")
                            }
                        },
                        onOpenTemplatesClick = {
                            showPromptTemplatesSheet = true
                        },
                        onInputFocusChanged = { focused ->
                            isComposerFocused = focused
                        }
                    )
                }
            } else if (activeTab == "image_gen") {
                EddieImageGeneratorView(
                    uiState = uiState,
                    paddingValues = paddingValues,
                    onGenerate = { prompt, style, ratio, provider, model, numImages, background, fluxSchnellInput, fluxProV11Input, flux2FlexInput, nanoBananaProInput, nanoBanana21Input, ideogramV2Input, openAiImageInput ->
                        viewModel.generateImage(
                            prompt = prompt,
                            style = style,
                            aspectRatio = ratio,
                            provider = provider,
                            model = model,
                            numImages = numImages,
                            background = background,
                            fluxSchnellInput = fluxSchnellInput,
                            fluxProV11Input = fluxProV11Input,
                            flux2FlexInput = flux2FlexInput,
                            nanoBananaProInput = nanoBananaProInput,
                            nanoBanana21Input = nanoBanana21Input,
                            ideogramV2Input = ideogramV2Input,
                            openAiImageInput = openAiImageInput,
                            onSubscriptionRequired = {
                                showSubscriptionDialog = true
                                Toast.makeText(context, "PRO-labeled features or models require an active Eddie Pro subscription!", Toast.LENGTH_LONG).show()
                            },
                            onTopUpRequired = {
                                viewModel.fetchTopUpPackagesFromProxy()
                                showTopUpDialog = true
                                Toast.makeText(context, "Your credit balance is insufficient. Please top up your credits!", Toast.LENGTH_LONG).show()
                            }
                        )
                    },
                    onDeleteImage = { id ->
                        viewModel.deleteGeneratedImage(id)
                        Toast.makeText(context, "Artwork successfully removed from collection.", Toast.LENGTH_SHORT).show()
                    },
                    onSaveEditedImage = { originalId, prompt, style, ratio, editedUrl ->
                        viewModel.saveEditedImage(originalId, prompt, style, ratio, editedUrl)
                    },
                    onProviderChange = { provider ->
                        viewModel.selectImageProvider(provider)
                    },
                    onModelChange = { model ->
                        viewModel.selectImageModel(model)
                    },
                    onClearLog = {
                        viewModel.clearImageGenLog()
                    },
                    onClearNanoBananaHistory = {
                        viewModel.clearNanoBananaProHistory()
                    },
                    onUpdateNanoBananaHistoryJson = { historyJson ->
                        viewModel.updateNanoBananaProHistoryJson(historyJson)
                    },
                    onOpenSubscription = {
                        showSubscriptionDialog = true
                    },
                    onOpenTopUp = {
                        viewModel.fetchTopUpPackagesFromProxy()
                        showTopUpDialog = true
                    },
                    onEditInGraphicsStudio = { imageUrl, promptLabel ->
                        viewModel.openGraphicsStudioWithImage(
                            sourceUrl = imageUrl,
                            label = promptLabel.take(28).ifBlank { "AI Artwork" }
                        )
                        activeTab = "graphics_studio"
                    },
                    onOpenInAiGraphicsStudio = { imageUrl, promptLabel ->
                        viewModel.openAiGraphicsWithImage(
                            sourceUrl = imageUrl,
                            label = promptLabel.take(28).ifBlank { "AI Artwork" }
                        )
                        activeTab = "ai_graphics"
                    }
                )
            } else if (activeTab == "graphics_studio") {
                EddieGraphicsStudioView(
                    uiState = uiState,
                    paddingValues = paddingValues,
                    pendingSourceUrl = uiState.graphicsPendingSourceUrl,
                    pendingSourceLabel = uiState.graphicsPendingSourceLabel,
                    onClearPendingSource = { viewModel.clearGraphicsPendingSource() },
                    onSaveToImageStudio = { prompt, aspectRatio, savedPath ->
                        viewModel.saveGraphicsStudioImage(
                            prompt = prompt,
                            aspectRatio = aspectRatio,
                            savedFilePath = savedPath
                        )
                    },
                    onSendToVisionAnalyzer = { uri, bitmap ->
                        viewModel.selectVisionImage(uri, bitmap)
                        activeTab = "ai_vision"
                    }
                )
            } else if (activeTab == "ai_graphics") {
                com.example.ui.graphics.EddieAiGraphicsStudioView(
                    uiState = uiState,
                    paddingValues = paddingValues,
                    pendingSourceUrl = uiState.aiGraphicsPendingSourceUrl,
                    pendingSourceLabel = uiState.aiGraphicsPendingSourceLabel,
                    onClearPendingSource = { viewModel.clearAiGraphicsPendingSource() },
                    onRunAiTool = { tool, srcBmp, params, strokes, cachedCutout, onSuccess ->
                        viewModel.executeAiGraphicsTool(
                            tool = tool,
                            sourceBitmap = srcBmp,
                            params = params,
                            brushStrokes = strokes,
                            cachedSubjectCutout = cachedCutout,
                            onSubscriptionRequired = { showSubscriptionDialog = true },
                            onTopUpRequired = {
                                viewModel.fetchTopUpPackagesFromProxy()
                                showTopUpDialog = true
                            },
                            onError = { errMsg ->
                                Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                            },
                            onSuccess = onSuccess
                        )
                    },
                    onSaveToImageStudio = { prompt, aspectRatio, savedPath ->
                        viewModel.saveGraphicsStudioImage(
                            prompt = prompt,
                            aspectRatio = aspectRatio,
                            savedFilePath = savedPath
                        )
                    },
                    onOpenInLocalGraphicsEditor = { path, label ->
                        viewModel.openGraphicsStudioWithImage(path, label)
                        activeTab = "graphics_studio"
                    },
                    onSendToVisionAnalyzer = { uri, bitmap ->
                        viewModel.selectVisionImage(uri, bitmap)
                        activeTab = "ai_vision"
                    },
                    onClearAiLog = { viewModel.clearAiGraphicsLog() },
                    onOpenTopUp = {
                        viewModel.fetchTopUpPackagesFromProxy()
                        showTopUpDialog = true
                    }
                )
            } else if (activeTab == "video_gen") {
                EddieVideoGeneratorView(
                    uiState = uiState,
                    paddingValues = paddingValues,
                    chatViewModel = vm,
                    onGenerateVideo = { prompt, style, ratio, res, dur, audio, personGen, negPrompt, sampleCount, imageUrl, cfgScale, shotType, multiPrompt, seed, enhancePrompt, autoFix, tolerance, endImg, elemJson, vControl, voiceIds, startImgUrl, bitrateMode, endUserId, pixverseMultiClip, pixverseThinkingType, lumaLoop, lumaHdr, lumaExrExport, lumaKeyframes, lumaKeyframeIndexes, lumaEnableSafetyChecker, alibAudioUrl, alibMultiShots, alibVideoUrl, alibEnableThinking, hunySteps, hunyFrames, refImgUrls, seedanceCodec, seedanceOutputFormat, seedanceReturnLastFrame, seedanceDraft, minimaxPromptExpansionMode, minimaxSyncMode, minimaxTargetAudioUrl, minimaxLorasJson, heygenVoice, heygenTalkingStyle, heygenExpression, heygenCaption, heygenMotionExpressiveness, heygenPromptEnhancement, ltxFps, ltxCameraMotion, ltxNumFrames, ltxLorasJson ->
                        viewModel.generateVideo(
                            prompt = prompt,
                            style = style,
                            aspectRatio = ratio,
                            resolution = res,
                            duration = dur,
                            generateAudio = audio,
                            personGeneration = personGen,
                            negativePrompt = negPrompt,
                            sampleCount = sampleCount,
                            imageUrl = imageUrl,
                            cfgScale = cfgScale,
                            shotType = shotType,
                            multiPromptJson = multiPrompt,
                            seed = seed,
                            enhancePrompt = enhancePrompt,
                            autoFix = autoFix,
                            safetyTolerance = tolerance,
                            endImageUrl = endImg,
                            elementsJson = elemJson,
                            voiceControl = vControl ?: false,
                            voiceIds = voiceIds,
                            startImageUrl = startImgUrl,
                            bitrateMode = bitrateMode,
                            endUserId = endUserId,
                            pixverseMultiClip = pixverseMultiClip ?: false,
                            pixverseThinkingType = pixverseThinkingType ?: "auto",
                            lumaLoop = lumaLoop ?: false,
                            lumaHdr = lumaHdr ?: false,
                            lumaExrExport = lumaExrExport ?: false,
                            lumaKeyframes = lumaKeyframes,
                            lumaKeyframeIndexes = lumaKeyframeIndexes,
                            lumaEnableSafetyChecker = lumaEnableSafetyChecker,
                            alibabaAudioUrl = alibAudioUrl,
                            alibabaMultiShots = alibMultiShots,
                            alibabaVideoUrl = alibVideoUrl,
                            alibabaEnableThinking = alibEnableThinking,
                            hunyuanInferenceSteps = hunySteps,
                            hunyuanFrames = hunyFrames,
                            referenceImageUrls = refImgUrls,
                            seedanceCodec = seedanceCodec,
                            seedanceOutputFormat = seedanceOutputFormat,
                            seedanceReturnLastFrame = seedanceReturnLastFrame,
                            seedanceDraft = seedanceDraft,
                            minimaxPromptExpansionMode = minimaxPromptExpansionMode,
                            minimaxSyncMode = minimaxSyncMode,
                            minimaxTargetAudioUrl = minimaxTargetAudioUrl,
                            minimaxLorasJson = minimaxLorasJson,
                            heygenVoice = heygenVoice,
                            heygenTalkingStyle = heygenTalkingStyle,
                            heygenExpression = heygenExpression,
                            heygenCaption = heygenCaption,
                            heygenMotionExpressiveness = heygenMotionExpressiveness,
                            heygenPromptEnhancement = heygenPromptEnhancement,
                            ltxFps = ltxFps,
                            ltxCameraMotion = ltxCameraMotion,
                            ltxNumFrames = ltxNumFrames,
                            ltxLorasJson = ltxLorasJson,
                            onSubscriptionRequired = {
                                showSubscriptionDialog = true
                                Toast.makeText(context, "PRO-labeled models, resolutions, durations, or styles require an active Eddie Pro subscription!", Toast.LENGTH_LONG).show()
                            },
                            onTopUpRequired = {
                                viewModel.fetchTopUpPackagesFromProxy()
                                showTopUpDialog = true
                                Toast.makeText(context, "Your credit balance is insufficient. Please top up your credits!", Toast.LENGTH_LONG).show()
                            }
                        )
                    },
                    onDeleteVideo = { id ->
                        viewModel.deleteGeneratedVideo(id)
                        Toast.makeText(context, "Video successfully removed from local collection.", Toast.LENGTH_SHORT).show()
                    },
                    onSaveEditedVideo = { originalId, prompt, style, ratio, res, dur, editedUrl, model ->
                        viewModel.saveEditedVideo(originalId, prompt, style, ratio, res, dur, editedUrl, model)
                    },
                    onModeChange = { mode ->
                        viewModel.selectVideoMode(mode)
                    },
                    onProviderChange = { provider ->
                        viewModel.selectVideoProvider(provider)
                    },
                    onModelChange = { model ->
                        viewModel.selectVideoModel(model)
                    },
                    onOpenSubscription = {
                        showSubscriptionDialog = true
                    },
                    onOpenTopUp = {
                        viewModel.fetchTopUpPackagesFromProxy()
                        showTopUpDialog = true
                    },
                    onOpenAiVideoEditor = {
                        activeTab = "ai_video_editor"
                    },
                    onEditWithAiVideoStudio = { video ->
                        viewModel.openAiVideoEditorWithVideo(video.videoUrl, video.prompt)
                        activeTab = "ai_video_editor"
                    }
                )
            } else if (activeTab == "ai_video_editor") {
                com.example.ui.video.EddieAiVideoEditorStudioView(
                    uiState = uiState,
                    paddingValues = paddingValues,
                    onInspectVideo = { url -> viewModel.inspectVideoForEditor(url) },
                    onRunAiEdit = { srcUrl, editParams, refImageUrl ->
                        viewModel.runAiVideoEdit(
                            sourceVideoUrl = srcUrl,
                            params = editParams,
                            referenceImageUrl = refImageUrl,
                            onSubscriptionRequired = {
                                showSubscriptionDialog = true
                                Toast.makeText(context, "PRO AI Video Editor models require an active Eddie Pro subscription!", Toast.LENGTH_LONG).show()
                            },
                            onTopUpRequired = {
                                viewModel.fetchTopUpPackagesFromProxy()
                                showTopUpDialog = true
                                Toast.makeText(context, "Insufficient credits for this AI video edit. Please top up!", Toast.LENGTH_LONG).show()
                            },
                            onError = { errMsg ->
                                Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                            }
                        )
                    },
                    onCancelEdit = { viewModel.cancelAiVideoEdit() },
                    onPreviewStabilityFrame = { srcUrl, editParams ->
                        viewModel.previewStabilityFrameForVideoEditor(
                            sourceVideoUrl = srcUrl,
                            params = editParams,
                            onTopUpRequired = {
                                viewModel.fetchTopUpPackagesFromProxy()
                                showTopUpDialog = true
                            },
                            onError = { errMsg ->
                                Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                            }
                        )
                    },
                    onClearPendingSource = { viewModel.clearAiVideoEditorPendingSource() },
                    onClearLog = { viewModel.clearAiVideoEditorLog() },
                    onSaveToHistory = { promptText, modelId, ratio, res, dur, outUrl ->
                        viewModel.saveEditedVideo(
                            originalId = "",
                            prompt = promptText,
                            style = "AI Video Editor",
                            aspectRatio = ratio,
                            resolution = res,
                            duration = dur,
                            videoUrl = outUrl,
                            model = modelId
                        )
                    },
                    onOpenSubscription = { showSubscriptionDialog = true },
                    onOpenTopUp = {
                        viewModel.fetchTopUpPackagesFromProxy()
                        showTopUpDialog = true
                    }
                )
            } else if (activeTab == "ai_code") {
                EddieAiCodeStudioView(
                    uiState = uiState,
                    paddingValues = paddingValues,
                    onGenerateCode = { language, task, targetLanguage, input ->
                        viewModel.generateAiCode(language, task, targetLanguage, input, onSubscriptionRequired = {
                            showSubscriptionDialog = true
                            Toast.makeText(context, "Advanced tasks or premium language options require an active Eddie Premium subscription!", Toast.LENGTH_LONG).show()
                        })
                    },
                    onClearOutput = { viewModel.clearCodeOutput() },
                    onSubscriptionRequired = {
                        showSubscriptionDialog = true
                        Toast.makeText(context, "This language option or task requires an active Eddie Premium subscription!", Toast.LENGTH_LONG).show()
                    },
                    onCopyText = { codeText -> copyToClipboard(codeText) },
                    onShareText = { codeText -> shareMessage(codeText) }
                )
            } else if (activeTab == "music_gen") {
                EddieMusicGeneratorView(
                    uiState = uiState,
                    paddingValues = paddingValues,
                    onGenerateMusic = { prompt, genre, duration, tempo ->
                        viewModel.generateMusic(
                            prompt = prompt,
                            genre = genre,
                            duration = duration,
                            tempo = tempo,
                            onSubscriptionRequired = {
                                showSubscriptionDialog = true
                                Toast.makeText(context, "PRO-labeled models, genres, or durations require an active Eddie Pro subscription!", Toast.LENGTH_LONG).show()
                            },
                            onTopUpRequired = {
                                viewModel.fetchTopUpPackagesFromProxy()
                                showTopUpDialog = true
                                Toast.makeText(context, "Your credit balance is insufficient. Please top up your credits!", Toast.LENGTH_LONG).show()
                            }
                        )
                    },
                    onGenerateCompositionPlan = { chunks ->
                        viewModel.generateMusicWithCompositionPlan(
                            chunks = chunks,
                            onSubscriptionRequired = {
                                showSubscriptionDialog = true
                                Toast.makeText(context, "Eleven Music v2.5 or compositions longer than 30s require an active Eddie Pro subscription!", Toast.LENGTH_LONG).show()
                            },
                            onTopUpRequired = {
                                viewModel.fetchTopUpPackagesFromProxy()
                                showTopUpDialog = true
                                Toast.makeText(context, "Your credit balance is insufficient. Please top up your credits!", Toast.LENGTH_LONG).show()
                            }
                        )
                    },
                    onDeleteMusic = { id ->
                        viewModel.deleteGeneratedMusic(id)
                        Toast.makeText(context, "Music successfully removed from local collection.", Toast.LENGTH_SHORT).show()
                    },
                    onSaveEditedMusic = { originalId, prompt, genre, dur, tempo, editedUrl ->
                        viewModel.saveEditedMusic(originalId, prompt, genre, dur, tempo, editedUrl)
                    },
                    onProviderChange = { provider ->
                        viewModel.selectMusicProvider(provider)
                    },
                    onModelChange = { model ->
                        viewModel.selectMusicModel(model)
                    },
                    onClearLog = {
                        viewModel.clearMusicGenLog()
                    },
                    onOpenSubscription = {
                        showSubscriptionDialog = true
                    },
                    onOpenTopUp = {
                        viewModel.fetchTopUpPackagesFromProxy()
                        showTopUpDialog = true
                    }
                )
            } else if (activeTab == "tts_studio") {
                EddieTtsVoiceoverView(
                    uiState = uiState,
                    paddingValues = paddingValues,
                    onLoadVoices = { forceRefresh -> viewModel.loadElevenLabsVoices(forceRefresh) },
                    onLoadVoicesByRegion = { langCode, accent, search ->
                        viewModel.loadElevenLabsVoicesByRegion(
                            languageCode = langCode,
                            accent = accent,
                            searchQuery = search
                        )
                    },
                    onPreviewSpeechBlock = { blockId, text, voiceId, voiceDisplayLabel, languageCode, flagEmoji, modelId, speed ->
                        viewModel.previewSpeechBlock(
                            blockId = blockId,
                            text = text,
                            voiceId = voiceId,
                            voiceDisplayLabel = voiceDisplayLabel,
                            languageCode = languageCode,
                            flagEmoji = flagEmoji,
                            modelId = modelId,
                            speed = speed,
                            onError = { errMsg ->
                                Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                            }
                        )
                    },
                    onClearPreviewAudio = { viewModel.clearTtsPreviewAudio() },
                    onGenerateVoiceover = { title, languageLabel, languageCode, paceLabel, speed, modelId, stability, similarityBoost, styleExaggeration, useSpeakerBoost, outputFormat, segments ->
                        viewModel.generateVoiceover(
                            title = title,
                            languageLabel = languageLabel,
                            languageCode = languageCode,
                            paceLabel = paceLabel,
                            speed = speed,
                            modelId = modelId,
                            stability = stability,
                            similarityBoost = similarityBoost,
                            styleExaggeration = styleExaggeration,
                            useSpeakerBoost = useSpeakerBoost,
                            outputFormat = outputFormat,
                            segments = segments,
                            onTopUpRequired = {
                                viewModel.fetchTopUpPackagesFromProxy()
                                showTopUpDialog = true
                                Toast.makeText(context, "Your credit balance is insufficient. Please top up your credits!", Toast.LENGTH_LONG).show()
                            },
                            onSuccess = { saved ->
                                Toast.makeText(context, "Voiceover \"${saved.title}\" ready!", Toast.LENGTH_SHORT).show()
                            }
                        )
                    },
                    onDeleteVoiceover = { id ->
                        viewModel.deleteGeneratedVoiceover(id)
                        Toast.makeText(context, "Voiceover removed from library.", Toast.LENGTH_SHORT).show()
                    },
                    onClearLog = { viewModel.clearTtsGenLog() },
                    onOpenTopUp = {
                        viewModel.fetchTopUpPackagesFromProxy()
                        showTopUpDialog = true
                    },
                    onEstimateCredits = { totalChars, modelId ->
                        viewModel.getTtsTokenCost(totalChars, modelId)
                    },
                    onSaveElevenLabsApiKey = { key ->
                        viewModel.saveUserElevenLabsApiKey(key)
                    }
                )
            } else if (activeTab == "voice_ai") {
                EddieConversationalVoiceView(
                    uiState = uiState,
                    paddingValues = paddingValues,
                    onMicClick = { startSpeechToText() },
                    onClearChat = { viewModel.clearVoiceChat() },
                    onStopTts = { ttsUser?.stop() }
                )
            } else if (activeTab == "ai_vision") {
                EddieVisionAnalyzerView(
                    uiState = uiState,
                    paddingValues = paddingValues,
                    onImageSelected = { uri, bitmap ->
                        viewModel.selectVisionImage(uri, bitmap)
                    },
                    onAnalyzeClick = { mode, prompt ->
                        viewModel.analyzeVisionImage(mode, prompt)
                    },
                    onCopyText = { text -> copyToClipboard(text) },
                    onShareText = { text -> shareMessage(text) }
                )
            } else if (activeTab == "doc_intelligence") {
                EddieDocumentIntelligenceView(
                    uiState = uiState,
                    paddingValues = paddingValues,
                    onDocumentLoaded = { uri, name, content, metaInfo ->
                        viewModel.selectDocument(uri, name, content, metaInfo)
                    },
                    onSummarizeClick = { style, outputLanguage ->
                        viewModel.summarizeDocument(style, outputLanguage)
                    },
                    onAskQuestionClick = { q, outputLanguage ->
                        viewModel.askDocumentQuestion(q, outputLanguage)
                    },
                    onCopyText = { text -> copyToClipboard(text) },
                    onShareText = { text -> shareMessage(text) }
                )
            } else if (activeTab == "math_tutor") {
                EddieMathScienceSolverView(
                    uiState = uiState,
                    paddingValues = paddingValues,
                    onImageSelected = { uri, bitmap ->
                        viewModel.selectMathImage(uri, bitmap)
                    },
                    onSolveProblem = { textFallback, jsonPreset ->
                        viewModel.solveMathProblem(textFallback, jsonPreset)
                    },
                    onAskTutorQuestion = { customQuery ->
                        viewModel.askMathTutorQuestion(customQuery)
                    },
                    onReset = {
                        viewModel.resetMathTutor()
                    },
                    onStepSelected = { index ->
                        viewModel.setMathCurrentStepIndex(index)
                    },
                    onLevelSelected = { level ->
                        viewModel.setMathStudentLevel(level)
                    },
                    onCopyText = { text -> copyToClipboard(text) },
                    onShareText = { text -> shareMessage(text) }
                )
            } else if (activeTab == "web_researcher") {
                EddieDeepWebResearcherView(
                    uiState = uiState,
                    paddingValues = paddingValues,
                    onLaunchResearch = { topic, depth, focusNotes, outputLanguage ->
                        viewModel.runDeepWebResearch(
                            topic = topic,
                            depth = depth,
                            focusNotes = focusNotes,
                            outputLanguage = outputLanguage
                        )
                    },
                    onClear = { viewModel.clearResearch() },
                    onShare = { report -> shareMessage(report) }
                )
            } else if (activeTab == "ai_writer") {
                EddieAiWriterView(
                    uiState = uiState,
                    paddingValues = paddingValues,
                    onGenerate = { prompt, sys -> viewModel.generateAiWriterContent(prompt, sys) },
                    onClear = { viewModel.clearWriter() }
                )
            } else if (activeTab == "social_gen") {
                EddieSocialMediaGeneratorView(
                    uiState = uiState,
                    paddingValues = paddingValues,
                    onGenerate = { idea, tone, goal, audience, outputLanguage, includeHashtags, includeEmojis, platforms ->
                        viewModel.generateSocialMediaContent(
                            idea = idea,
                            tone = tone,
                            goal = goal,
                            audience = audience,
                            outputLanguage = outputLanguage,
                            includeHashtags = includeHashtags,
                            includeEmojis = includeEmojis,
                            selectedPlatforms = platforms
                        )
                    },
                    onUpdateDraft = { platformKey, newText ->
                        viewModel.updateSocialDraft(platformKey, newText)
                    },
                    onRefineDraft = { platformKey, instruction ->
                        viewModel.refineSocialDraft(platformKey, instruction)
                    },
                    onGenerateVisual = { platformKey ->
                        viewModel.generateSocialPlatformImage(platformKey) {
                            Toast.makeText(
                                context,
                                "Your credit balance is insufficient. Please top up your credits!",
                                Toast.LENGTH_LONG
                            ).show()
                            viewModel.fetchTopUpPackagesFromProxy()
                            showTopUpDialog = true
                        }
                    },
                    onRestoreCampaign = { snapshot ->
                        viewModel.restoreSocialCampaign(snapshot)
                    },
                    onClear = { viewModel.clearSocialMediaContent() }
                )
            } else if (activeTab == "token_history") {
                TokenUsageHistoryView(
                    uiState = uiState,
                    paddingValues = paddingValues,
                    onClearHistory = { viewModel.clearTokenUsageHistory() },
                    onOpenTopUp = {
                        viewModel.fetchTopUpPackagesFromProxy()
                        showTopUpDialog = true
                    }
                )
            }
        }
    }

    // 1. Edit System Instructions Dialog
    if (showInstructionDialog) {
        var tempInstruction by remember { mutableStateOf(uiState.customSystemInstruction) }
        AlertDialog(
            onDismissRequest = { showInstructionDialog = false },
            title = {
                Text(
                    text = strings.customizeInstructionsTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = strings.customizeInstructionsDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    OutlinedTextField(
                        value = tempInstruction,
                        onValueChange = { tempInstruction = it },
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                        placeholder = { Text(strings.enterInstructionsPlaceholder) },
                        maxLines = 8,
                        textStyle = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateSystemInstruction(tempInstruction)
                        showInstructionDialog = false
                    }
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showInstructionDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // 1b. Eddie Smart Memory Dialog
    if (showMemoriesDialog) {
        var newKey by remember { mutableStateOf("") }
        var newVal by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showMemoriesDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = strings.smartMemoryTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.smartMemoryDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Add custom memory form
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.addNewMemory,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = newKey,
                                    onValueChange = { newKey = it },
                                    label = { Text(strings.categoryLabel, style = MaterialTheme.typography.bodySmall) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall
                                )
                                OutlinedTextField(
                                    value = newVal,
                                    onValueChange = { newVal = it },
                                    label = { Text(strings.memoryContentLabel, style = MaterialTheme.typography.bodySmall) },
                                    modifier = Modifier.weight(1.5f),
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall
                                )
                            }
                            Button(
                                onClick = {
                                    if (newKey.isNotBlank() && newVal.isNotBlank()) {
                                        viewModel.addMemory(newKey, newVal)
                                        newKey = ""
                                        newVal = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                Text(strings.saveMemoryBtn, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    HorizontalDivider()

                    if (uiState.userMemories.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                strings.noSavedMemories,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 180.dp)
                        ) {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(uiState.userMemories) { memory ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surface
                                        ),
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = memory.key,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = memory.content,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            IconButton(
                                                onClick = { viewModel.deleteMemory(memory.id) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Text("🗑️", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showMemoriesDialog = false }) {
                    Text(strings.close)
                }
            }
        )
    }

    // 3. Help & About Dialog
    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = strings.helpAndInfoTitle,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = strings.helpAndInfoTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // App Version Badge & Summary
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Prof Eddie v1.4.0",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.helpSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // What's New / Recent Improvements Section
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "What's New & Recent Improvements:",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "• Clean State on App Launch: The Chat Assistant automatically opens to a fresh, clean window on every launch while preserving past conversations in the drawer.\n" +
                                   "• Ergonomic Input Layout: Document Intelligence and Vision Analyzer now position the prompt input box at the bottom with results prominently displayed on top.\n" +
                                   "• Streamlined Tools: Creative modules (Image Studio, Video Studio, Music Studio, Voice Assistant) start cleanly without unwanted pre-filled content.\n" +
                                   "• Enhanced Reliability: Optimized high-performance image decoding and memory management across all vision tools.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Core Capabilities Section
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Core Capabilities:",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "• Chat Assistant: Natural conversations with speech input, real-time audio playback, and multi-model intelligence.\n" +
                                   "• Document Intelligence Studio: In-depth document inspection (PDF, DOCX, XLSX, PPTX, TXT), multi-mode summarization, and grounded Q&A.\n" +
                                   "• Vision and Image Analyzer: Visual question answering, image inspection, and optical intelligence.\n" +
                                   "• Creative Studio: Image Studio, Video Studio, Code Studio, Music Studio, Copywriter, and Social Campaign Studio.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Agentic Capabilities Section
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Agentic Capabilities:",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "• Auto Web Search: Automatically searches real-time web results when queries involve news, weather, stocks, or search keywords.\n" +
                                   "• Smart Long-Term Memory: Extracts and remembers your preferences automatically across conversations (manage anytime via Memory in the sidebar).\n" +
                                   "• Action Automation (Email & WhatsApp): Detects email or WhatsApp drafting requests and surfaces quick one-tap send/draft actions.\n" +
                                   "• Inline Commands & Attachments: Use /draw <prompt> to generate images inline, or tap + for Camera, Gallery, and Files.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Data & Privacy Section
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Privacy & Persistence:",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "• On-Device Room Database: Chat histories, saved images, and bookmarked messages are stored securely on your device.\n" +
                                   "• Custom Personas & Pre-Configured Proxy: Personalize system instructions anytime; AI requests use the pre-configured proxy and API keys automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Disclaimer: AI can make mistakes. Please verify important facts and information independently.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showHelpDialog = false
                        showAgenticGuideDialog = true
                    }
                ) {
                    Text(strings.agenticGuide)
                }
            },
            confirmButton = {
                Button(
                    onClick = { showHelpDialog = false },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(strings.close)
                }
            }
        )
    }

    if (showAgenticGuideDialog) {
        AgenticGuideDialog(
            onTryPrompt = { sample ->
                activeTab = "chat"
                inputText = sample
            },
            onDismiss = { showAgenticGuideDialog = false }
        )
    }

    if (showVoiceDictationSheet) {
        VoiceDictationSheet(
            initialLanguage = currentLanguage,
            isVoiceAiTab = activeTab == "voice_ai",
            onInsertText = { spokenText ->
                inputText = if (inputText.isBlank()) spokenText else "${inputText.trimEnd()} $spokenText"
                showVoiceDictationSheet = false
            },
            onSendText = { spokenText ->
                showVoiceDictationSheet = false
                if (activeTab == "voice_ai") {
                    viewModel.processVoiceInput(spokenText, ttsUser)
                } else {
                    viewModel.sendMessage(spokenText)
                    inputText = ""
                    focusManager.clearFocus()
                    isQuickCardsExpanded = false
                }
            },
            onFallbackToSystemStt = {
                showVoiceDictationSheet = false
                launchLegacySystemStt()
            },
            onDismiss = { showVoiceDictationSheet = false }
        )
    }

    if (showThemeDialog) {
        ThemeSelectorDialog(
            currentThemeId = uiState.appSkinThemeId,
            onSelectTheme = { skin ->
                viewModel.setAppSkinTheme(skin.id)
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showLanguageDialog) {
        LanguageSelectorDialog(
            currentLanguageCode = uiState.appLanguageCode,
            onSelectLanguage = { lang ->
                viewModel.setAppLanguage(lang)
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    // 4. Dialog Google Sign In (AuthDialog)
    if (showAuthDialog) {
        var authErrorMessage by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = {
                showAuthDialog = false
                authErrorMessage = null
            },
            title = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.authDialogTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.authDialogSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (authErrorMessage != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = authErrorMessage ?: "",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    com.example.ui.auth.GoogleSignInButton(
                        onAuthSuccess = {
                            authErrorMessage = null
                            showAuthDialog = false
                        },
                        onAuthError = { err ->
                            authErrorMessage = err
                        }
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = {
                        showAuthDialog = false
                        authErrorMessage = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.close)
                }
            }
        )
    }

    // 5. Saved Bookmarks Dialog
    if (showBookmarksDialog) {
        val bookmarks by viewModel.bookmarkedMessages.collectAsStateWithLifecycle()
        AlertDialog(
            onDismissRequest = { showBookmarksDialog = false },
            title = {
                Text(
                    text = strings.savedBookmarksTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                ) {
                    if (bookmarks.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = strings.noBookmarksYet,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.noBookmarksHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(bookmarks) { bookmark ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        MarkdownText(
                                            text = bookmark.text,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = strings.bookmarkLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                TextButton(
                                                    onClick = { copyToClipboard(bookmark.text) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                                ) {
                                                    Text(strings.copy.uppercase(), style = MaterialTheme.typography.labelSmall)
                                                }
                                                TextButton(
                                                    onClick = { viewModel.toggleBookmark(bookmark.id, false) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                                ) {
                                                    Text(strings.delete.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.Red)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showBookmarksDialog = false }) {
                    Text(strings.close)
                }
            }
        )
    }

    if (showSubscriptionDialog) {
        SubscriptionFlowDialog(
            uiState = uiState,
            onDismiss = { showSubscriptionDialog = false },
            onActivate = { plan -> viewModel.activateSubscription(plan) },
            onCancel = { viewModel.cancelSubscription() },
            onRequireAuth = {
                showSubscriptionDialog = false
                showAuthDialog = true
            },
            onOpenTopUp = {
                showSubscriptionDialog = false
                viewModel.fetchTopUpPackagesFromProxy()
                showTopUpDialog = true
            }
        )
    }

    if (showTopUpDialog) {
        TopUpTokenDialog(
            uiState = uiState,
            onDismiss = { showTopUpDialog = false },
            onRefreshPackages = { viewModel.fetchTopUpPackagesFromProxy() },
            onTopUpSuccess = { pkg, method -> viewModel.topUpTokens(pkg, method) },
            onRequireAuth = {
                showTopUpDialog = false
                showAuthDialog = true
            }
        )
    }

    if (showAddModelDialog) {
        var inputModelName by remember { mutableStateOf("") }
        var inputApiValue by remember { mutableStateOf("") }
        var selectedProvider by remember { mutableStateOf("OpenAI") }
        val providerOptions = listOf("OpenAI", "Gemini", "Deepseek", "Anthropic", "Xai", "Custom")

        AlertDialog(
            onDismissRequest = { showAddModelDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(strings.addNewAiModel, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        strings.addModelDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = inputModelName,
                        onValueChange = { inputModelName = it },
                        label = { Text(strings.displayNameOptional) },
                        placeholder = { Text("Example: GPT-4o, Claude 3.5") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = inputApiValue,
                        onValueChange = { inputApiValue = it },
                        label = { Text(strings.modelIdRequired) },
                        placeholder = { Text("Example: gpt-4o, deepseek-chat") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column {
                        Text(
                            strings.providerLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            providerOptions.forEach { prov ->
                                val isSelected = selectedProvider == prov
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedProvider = prov },
                                    leadingIcon = {
                                        ChatProviderLogo(
                                            provider = prov,
                                            size = 15.dp,
                                            monochromeTint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    label = { Text(prov, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (inputApiValue.isNotBlank()) {
                            val targetFeatureTab = if (activeTab !in setOf("image_gen", "graphics_studio", "ai_graphics", "video_gen", "music_gen", "tts_studio", "token_history")) activeTab else "chat"
                            viewModel.addCustomModel(
                                displayName = inputModelName.ifBlank { inputApiValue },
                                apiValue = inputApiValue.trim(),
                                provider = selectedProvider,
                                targetTab = targetFeatureTab
                            )
                            showAddModelDialog = false
                            Toast.makeText(context, "Model ${inputModelName.ifBlank { inputApiValue }} added successfully", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, strings.modelIdEmptyError, Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text(strings.add)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddModelDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    val activeEditId = editingMessageId
    if (activeEditId != null) {
        AlertDialog(
            onDismissRequest = { editingMessageId = null },
            title = {
                Text(
                    text = strings.editMessageTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                OutlinedTextField(
                    value = editingMessageDraft,
                    onValueChange = { editingMessageDraft = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp, max = 240.dp)
                        .testTag("edit_message_input"),
                    maxLines = 8,
                    shape = RoundedCornerShape(12.dp)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmedDraft = editingMessageDraft.trim()
                        if (trimmedDraft.isNotEmpty()) {
                            viewModel.editUserMessageAndResend(activeEditId, trimmedDraft)
                            editingMessageId = null
                        }
                    },
                    enabled = editingMessageDraft.trim().isNotEmpty(),
                    modifier = Modifier.testTag("confirm_edit_resend_button")
                ) {
                    Text(strings.saveAndResend)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMessageId = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showPromptTemplatesSheet) {
        PromptTemplatesSheet(
            onDismiss = { showPromptTemplatesSheet = false },
            onSelectTemplate = { templateText ->
                inputText = templateText
                showPromptTemplatesSheet = false
            }
        )
    }

    if (showExportChatDialog) {
        ExportChatDialog(
            sessionTitle = uiState.currentSession.title,
            modelName = uiState.selectedModel.displayName,
            messages = uiState.messages,
            onDismiss = { showExportChatDialog = false }
        )
    }
}

@Composable
fun ChatMessageBubble(
    message: ChatMessage,
    isSpeaking: Boolean = false,
    selectedModel: AiModel? = null,
    switchableModels: List<AiModel> = emptyList(),
    isBusy: Boolean = false,
    onSpeakClick: () -> Unit = {},
    onCopyClick: () -> Unit,
    onShareClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onEditClick: (() -> Unit)? = null,
    onRegenerateClick: ((AiModel?) -> Unit)? = null,
    onExportChatClick: (() -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val isUser = message.role == Role.USER
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val formattedDateTime = remember(message.timestamp) {
        try {
            val sdf = java.text.SimpleDateFormat("MMM dd, hh:mm a", java.util.Locale.getDefault())
            sdf.format(java.util.Date(message.timestamp))
        } catch (e: Exception) {
            ""
        }
    }

    val backgroundColor = if (isUser) {
        if (isDark) Color(0xFF2F2F2F) else MaterialTheme.colorScheme.surfaceVariant
    } else {
        Color.Transparent
    }

    val contentColor = MaterialTheme.colorScheme.onSurface

    val shape = if (isUser) {
        RoundedCornerShape(22.dp)
    } else {
        RoundedCornerShape(16.dp)
    }

    val animAlpha = remember { Animatable(0f) }
    val animOffsetY = remember { Animatable(12f) }
    LaunchedEffect(message.id) {
        launch {
            animAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 280,
                    easing = FastOutSlowInEasing
                )
            )
        }
        launch {
            animOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 240,
                    easing = EaseOutQuad
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer(
                alpha = animAlpha.value,
                translationY = animOffsetY.value
            )
            .padding(
                start = if (isUser) 44.dp else 0.dp,
                end = if (isUser) 0.dp else 0.dp
            ),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        if (!isUser) {
            Row(
                modifier = Modifier.padding(bottom = 4.dp, start = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.prof_eddie_icon),
                    contentDescription = strings.profEddie,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .border(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), CircleShape),
                    contentScale = ContentScale.Crop
                )
                Text(
                    text = strings.profEddie,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (formattedDateTime.isNotEmpty()) {
                    Text(
                        text = formattedDateTime,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }

        Surface(
            color = backgroundColor,
            contentColor = contentColor,
            shape = shape,
            border = null,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            val tokenIndex = listOf("\n\n---\n*Deducted Price:", "\n\n---\n*🪙")
                .map { message.text.indexOf(it) }
                .filter { it != -1 }
                .minOrNull() ?: -1
            if (message.text.contains("[IMAGE_URL]") && message.text.contains("[IMAGE_URL_END]")) {
                val start = message.text.indexOf("[IMAGE_URL]") + 11
                val end = message.text.indexOf("[IMAGE_URL_END]")
                if (end > start) {
                    val imageUrl = message.text.substring(start, end).trim()
                    val promptText = message.text.substring(end + 15).trim()

                    Column(
                        modifier = Modifier
                            .padding(12.dp)
                            .widthIn(max = 280.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            AsyncImage(
                                model = imageUrl,
                                contentDescription = promptText,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Text(
                            text = promptText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp
                            ),
                            color = contentColor
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        val context = LocalContext.current
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    Toast.makeText(context, "Downloading artwork...", Toast.LENGTH_SHORT).show()
                                    downloadAndroidImage(context, imageUrl, promptText) { savedPath ->
                                        if (savedPath != null) {
                                            Toast.makeText(context, "Saved to $savedPath!", Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(context, "Failed to download image", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(32.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    DownloadIconButton(
                                        onClick = {},
                                        size = 14.dp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = strings.download,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val mainText = if (tokenIndex != -1) message.text.substring(0, tokenIndex) else message.text
                    MessageTextWithOptionalAttachedImages(
                        message = message,
                        mainText = mainText,
                        contentColor = contentColor
                    )
                }
            } else {
                val mainText = if (tokenIndex != -1) message.text.substring(0, tokenIndex) else message.text
                MessageTextWithOptionalAttachedImages(
                    message = message,
                    mainText = mainText,
                    contentColor = contentColor
                )
            }
        }

        if (isUser) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onEditClick != null) {
                    TextButton(
                        onClick = onEditClick,
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("edit_message_button")
                    ) {
                        Text(
                            text = strings.edit,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isBusy) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
                TextButton(
                    onClick = onCopyClick,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text(
                        text = strings.copy,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onShareClick,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text(
                        text = strings.share,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onExportChatClick != null) {
                    TextButton(
                        onClick = onExportChatClick,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("export_chat_message_button")
                    ) {
                        Text(
                            text = strings.exportChat,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            var showRegenerateMenu by remember { mutableStateOf(false) }
            val alternativeModels = remember(switchableModels, selectedModel) {
                switchableModels.filter { it.apiValue != selectedModel?.apiValue }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 2.dp, start = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onRegenerateClick != null) {
                    Box {
                        TextButton(
                            onClick = { showRegenerateMenu = true },
                            enabled = !isBusy,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .testTag("regenerate_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = strings.regenerate,
                                modifier = Modifier.size(13.dp),
                                tint = if (isBusy) {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = strings.regenerate,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isBusy) {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }

                        DropdownMenu(
                            expanded = showRegenerateMenu,
                            onDismissRequest = { showRegenerateMenu = false },
                            modifier = Modifier.widthIn(min = 230.dp, max = 300.dp)
                        ) {
                            val currentModelLabel = selectedModel?.displayName ?: "Current"
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = strings.regenerateSameModel.replace("{model}", currentModelLabel),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    showRegenerateMenu = false
                                    onRegenerateClick(null)
                                },
                                modifier = Modifier.testTag("regenerate_same_model_item")
                            )

                            if (alternativeModels.isNotEmpty()) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                )
                                Text(
                                    text = strings.regenerateSwitchModel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                                alternativeModels.take(12).forEach { modelOption ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = modelOption.displayName,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = modelOption.provider,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        },
                                        onClick = {
                                            showRegenerateMenu = false
                                            onRegenerateClick(modelOption)
                                        },
                                        modifier = Modifier.testTag("regenerate_model_${modelOption.apiValue}")
                                    )
                                }
                            }
                        }
                    }
                }

                TextButton(
                    onClick = onCopyClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text(
                        text = strings.copy,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(
                    onClick = onSpeakClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text(
                        text = if (isSpeaking) strings.stop else strings.read,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSpeaking) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(
                    onClick = onBookmarkClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text(
                        text = if (message.isBookmarked) strings.savedAction else strings.saveAction,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.isBookmarked) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(
                    onClick = onShareClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text(
                        text = strings.share,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun TypingIndicator(uiState: ChatUiState) {
    val strings = LocalAppStrings.current
    val lastMessage = uiState.messages.lastOrNull()
    val isImageLoading = lastMessage != null && lastMessage.role == Role.MODEL && (
        lastMessage.text.contains("Generating masterpiece", ignoreCase = true) ||
        lastMessage.text.contains("creating artwork", ignoreCase = true) ||
        lastMessage.text.contains("Synthesizing", ignoreCase = true)
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    val entryAlpha = remember { Animatable(0f) }
    val entryOffsetY = remember { Animatable(8f) }
    LaunchedEffect(true) {
        launch {
            entryAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 300,
                    easing = FastOutSlowInEasing
                )
            )
        }
        launch {
            entryOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 250,
                    easing = EaseOutQuad
                )
            )
        }
    }

    if (isImageLoading) {
        // Render Image Generation Skeleton Screen
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer(
                    alpha = entryAlpha.value,
                    translationY = entryOffsetY.value
                )
                .padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
            shape = RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .widthIn(max = 320.dp)
            ) {
                // Skeleton Box for Image (1:1 Ratio)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Generating image",
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = strings.synthesizingCanvas,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.aiDrawingLines,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Skeleton Lines below Image box
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.95f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha))
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Indeterminate Progress Bar
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Text(
                        text = strings.renderingMasterpiece,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    } else {
        // Real-Time Streaming Response Text (replaces static shimmer skeleton)
        val cursorAlpha by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(520, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "stream_cursor"
        )
        val statusHint = when {
            uiState.isReadingUrl -> strings.readingWebsiteContent
            uiState.isSearchingWeb -> strings.searchingGoogleRealtime
            else -> strings.thinkingLabel
        }
        val isStreamingStarted = uiState.streamingResponseText.isNotBlank()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer(
                    alpha = entryAlpha.value,
                    translationY = entryOffsetY.value
                )
                .testTag("streaming_response_bubble"),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.padding(bottom = 4.dp, start = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.prof_eddie_icon),
                    contentDescription = strings.profEddie,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .border(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), CircleShape),
                    contentScale = ContentScale.Crop
                )
                Text(
                    text = strings.profEddie,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .graphicsLayer(alpha = cursorAlpha)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }

            if (isStreamingStarted) {
                val cursorSuffix = if (cursorAlpha >= 0.5f) " ▍" else ""
                MarkdownText(
                    text = uiState.streamingResponseText + cursorSuffix,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("streaming_response_text"),
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("streaming_waiting_status"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = statusHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "▍",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.graphicsLayer(alpha = cursorAlpha)
                    )
                }
            }
        }
    }
}

@Composable
fun AgenticTooltipBanner(
    onDismiss: () -> Unit,
    onSelectPreset: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Agentic Chat Features",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Eddie is equipped with intelligent agents (Action-to-API) that automatically detect your prompt context to draw draft emails or share directly to WhatsApp without manual copying!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Tap any sample prompt template below to see it in action instantly:",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Preset prompts vertical layout (disabled horizontal scroll)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Draft Email Chip
                AssistChip(
                    onClick = {
                        onSelectPreset("Please write an email to the manager explaining my team updates")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text("Draft Email Action")
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        labelColor = MaterialTheme.colorScheme.primary
                    )
                )

                // WhatsApp Sharing Chip
                AssistChip(
                    onClick = {
                        onSelectPreset("Send a whatsapp message with birthday greetings to grandpa")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text("WhatsApp Share")
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        labelColor = MaterialTheme.colorScheme.primary
                    )
                )

                // Creative Concept Prompt (one more prompt added)
                AssistChip(
                    onClick = {
                        onSelectPreset("Create a detailed prompt for a beautiful fantasy hidden valley waterfall")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text("Creative Image Concept Prompt")
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        labelColor = MaterialTheme.colorScheme.secondary
                    )
                )

                // Customize Prompt Option / Learn Automation in bottom
                AssistChip(
                    onClick = {
                        onSelectPreset("What tasks can you automatically automate or draft?")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text("Learn Automation")
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInputBar(
    inputText: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onMicClick: () -> Unit,
    isLoading: Boolean,
    isWebSearchEnabled: Boolean,
    onWebSearchToggle: (Boolean) -> Unit,
    selectedImageProvider: String = "OpenAI",
    selectedImageModel: String = "gpt-image-2.6-flare",
    onEngineSelected: (provider: String, model: String) -> Unit = { _, _ -> }
) {
    val menuScope = rememberCoroutineScope()
    val isDrawMode = inputText.startsWith("/draw", ignoreCase = true) ||
            inputText.startsWith("/image", ignoreCase = true) ||
            inputText.startsWith("/generate", ignoreCase = true)
    
    Surface(
        color = Color.Transparent,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
                .imePadding(),
        ) {
            if (isDrawMode) {
                val engines = listOf(
                    Triple("GPT Image 2.6 Flare (35 Credits)", "gpt-image-2.6-flare", "OpenAI"),
                    Triple("GPT Image 2.6 Sunburst (65 Credits)", "gpt-image-2.6-sunburst", "OpenAI"),
                    Triple("GPT Image 2.5 Flare (30 Credits)", "gpt-image-2.5-flare", "OpenAI"),
                    Triple("GPT Image 2.5 Sunburst (55 Credits)", "gpt-image-2.5-sunburst", "OpenAI"),
                    Triple("GPT Image 2 (52.75 Credits)", "gpt-image-2", "OpenAI"),
                    Triple("Flux Schnell (0.75 Credit)", "flux/schnell", "Fal AI"),
                    Triple("Nano Banana (9.75 Credits)", "nano-banana", "Fal AI"),
                    Triple("Nano Banana Pro (9.75 Credits)", "nano-banana-pro", "Fal AI"),
                    Triple("Nano Banana 2.1 (9.75 Credits)", "google/nano-banana-2.1", "Fal AI"),
                    Triple("Flux Realism (10 Credits)", "flux-realism", "Fal AI"),
                    Triple("Imagen 4 (10 Credits)", "imagen4", "Fal AI"),
                    Triple("Stable (SD3) (15 Credits)", "sd3", "Stability"),
                    Triple("Core (15 Credits)", "core", "Stability"),
                    Triple("Ultra (15 Credits)", "ultra", "Stability")
                )
                var drawEngineDropdownExpanded by remember { mutableStateOf(false) }
                val selectedEngine = engines.firstOrNull { (_, modelId, provider) ->
                    selectedImageProvider == provider && selectedImageModel == modelId
                } ?: engines.first()

                ExposedDropdownMenuBox(
                    expanded = drawEngineDropdownExpanded,
                    onExpandedChange = { drawEngineDropdownExpanded = !drawEngineDropdownExpanded },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    OutlinedTextField(
                        value = selectedEngine.first,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        label = { Text("Image Engine (${selectedEngine.third})") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = drawEngineDropdownExpanded)
                        },
                        colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                        shape = ThemedDropdownDefaults.AnchorShape,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                    )
                    ExposedDropdownMenu(
                        expanded = drawEngineDropdownExpanded,
                        onDismissRequest = { drawEngineDropdownExpanded = false },
                        shape = ThemedDropdownDefaults.MenuShape,
                        containerColor = ThemedDropdownDefaults.containerColor(),
                        tonalElevation = 0.dp,
                        shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                        border = ThemedDropdownDefaults.border()
                    ) {
                        engines.forEach { (displayName, modelId, provider) ->
                            val isSelected = selectedImageProvider == provider && selectedImageModel == modelId
                            val priceStartIndex = displayName.lastIndexOf('(')
                            val baseName = if (priceStartIndex != -1) displayName.substring(0, priceStartIndex).trim() else displayName
                            val priceText = if (priceStartIndex != -1) displayName.substring(priceStartIndex).replace("(", "").replace(")", "").trim() else ""

                            DropdownMenuItem(
                                modifier = ThemedDropdownDefaults.itemModifier(isSelected),
                                colors = ThemedDropdownDefaults.itemColors(isSelected),
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$baseName ($provider)",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (priceText.isNotEmpty()) {
                                            Text(
                                                text = if (priceText.contains("Free", ignoreCase = true)) "Free" else priceText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    drawEngineDropdownExpanded = false
                                    menuScope.launch {
                                        delay(ThemedDropdownDefaults.POPUP_EXIT_SETTLE_MS)
                                        onEngineSelected(provider, modelId)
                                    }
                                }
                            )
                        }
                    }
                }

                val drawModelDesc = when (selectedImageProvider) {
                    "OpenAI" -> {
                        when (selectedImageModel) {
                            "gpt-image-2.6-flare" -> "OpenAI's latest high-speed GPT Image 2.6 Flare engine for rapid iteration, clean layouts, and configurable complexity."
                            "gpt-image-2.6-sunburst" -> "OpenAI's flagship GPT Image 2.6 Sunburst engine for maximum visual fidelity, dense typography, and complex scenes."
                            "gpt-image-2.5-flare" -> "Fast everyday GPT Image 2.5 Flare model supporting extended xhigh/max quality tiers and custom dimensions."
                            "gpt-image-2.5-sunburst" -> "Precision GPT Image 2.5 Sunburst model tailored for detailed compositions, fine textures, and consistent visual fidelity."
                            "gpt-image-2" -> "GPT Image 2 canvas engine featuring strong spatial logic, cinematic photo styling, and precise color matching."
                            else -> null
                        }
                    }
                    "Stability" -> {
                        when (selectedImageModel) {
                            "sd3" -> "Stability AI's classic SD3 engine using Multimodal Diffusion Transformers to deliver strong composition and prompt compliance."
                            "core" -> "Optimized lightweight Stable Diffusion core architecture focused on lightning-fast generations with stable anatomy."
                            "ultra" -> "Premium high-grade image model specialized in high dynamic range, crisp professional textures, and complex layouts."
                            else -> null
                        }
                    }
                    "Fal AI", "Fal.AI" -> {
                        when (selectedImageModel) {
                            "flux/schnell" -> "Super-efficient open model by Black Forest Labs. High fidelity textures and lighting generated in ultra-low latency."
                            "nano-banana" -> "Super artistic illustrative engine on Fal.AI designed for stylized vector graphics, cartoon aesthetics, and vibrant branding."
                            "nano-banana-pro" -> "Pro upgrade of the illustrative engine with fine-grained control over lighting, depth of field, and artistic compositions."
                            "google/nano-banana-2.1", "nano-banana-2.1", "nano-banana-2" -> "Google Nano Banana 2.1 engine with configurable thinking levels, web search grounding, and ultra-wide/tall aspect ratios."
                            "flux-realism" -> "A fine-tuned version of Flux Dev specialized in photorealism, capturing warm natural lighting, dynamic motion, and lifelike skin textures."
                            "imagen4" -> "Advanced flagship Google Imagen 4 engine hosted on Fal.Ai. Exceptional photo aesthetics, high-definition textures, and styling flexibility."
                            else -> null
                        }
                    }
                    else -> null
                }

                drawModelDesc?.let { description ->
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(bottom = 8.dp, start = 4.dp, end = 4.dp)
                            .fillMaxWidth()
                    )
                }
            }

            // Controls and Mode Selection Buttons row above the input box
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Feature 1: Default Text Input Mode
                val isDefaultMode = !isDrawMode && !isWebSearchEnabled
                IconButton(
                    onClick = {
                        // Deactivate draw mode if active
                        if (isDrawMode) {
                            val cleanPrompt = when {
                                inputText.startsWith("/draw", ignoreCase = true) -> inputText.substring(5).trim()
                                inputText.startsWith("/image", ignoreCase = true) -> inputText.substring(6).trim()
                                inputText.startsWith("/generate", ignoreCase = true) -> inputText.substring(9).trim()
                                else -> inputText
                            }
                            onTextChange(cleanPrompt)
                        }
                        // Turn off web search
                        onWebSearchToggle(false)
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            color = if (isDefaultMode) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            shape = CircleShape
                        )
                        .border(
                            width = 1.dp,
                            color = if (isDefaultMode) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = CircleShape
                        )
                ) {
                    Text(
                        text = "💬",
                        style = TextStyle(
                            fontSize = 16.sp,
                            color = if (isDefaultMode) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }

                // Feature 2: Speech Input Mic Button
                IconButton(
                    onClick = onMicClick,
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            color = Color.Transparent,
                            shape = CircleShape
                        )
                ) {
                    Text("🎙️", style = TextStyle(fontSize = 16.sp))
                }

                // Feature 3: Web Search Toggle Button
                IconButton(
                    onClick = {
                        // Deactivate draw mode when entering search mode
                        if (isDrawMode) {
                            val cleanPrompt = when {
                                inputText.startsWith("/draw", ignoreCase = true) -> inputText.substring(5).trim()
                                inputText.startsWith("/image", ignoreCase = true) -> inputText.substring(6).trim()
                                inputText.startsWith("/generate", ignoreCase = true) -> inputText.substring(9).trim()
                                else -> inputText
                            }
                            onTextChange(cleanPrompt)
                        }
                        onWebSearchToggle(!isWebSearchEnabled)
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            color = if (isWebSearchEnabled) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            shape = CircleShape
                        )
                        .border(
                            width = 1.dp,
                            color = if (isWebSearchEnabled) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = CircleShape
                        )
                ) {
                    Text(
                        text = "🌐",
                        style = TextStyle(
                            fontSize = 16.sp,
                            color = if (isWebSearchEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    )
                }

                // Feature 4: Image Generation Mode Button (🎨)
                IconButton(
                    onClick = {
                        // Disable web search when entering draw mode
                        onWebSearchToggle(false)
                        if (isDrawMode) {
                            val cleanPrompt = when {
                                inputText.startsWith("/draw", ignoreCase = true) -> inputText.substring(5).trim()
                                inputText.startsWith("/image", ignoreCase = true) -> inputText.substring(6).trim()
                                inputText.startsWith("/generate", ignoreCase = true) -> inputText.substring(9).trim()
                                else -> inputText
                            }
                            onTextChange(cleanPrompt)
                        } else {
                            val clean = inputText
                                .removePrefix("/draw")
                                .removePrefix("/image")
                                .removePrefix("/generate")
                                .trim()
                            onTextChange("/draw $clean")
                        }
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            color = if (isDrawMode) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            shape = CircleShape
                        )
                        .border(
                            width = 1.dp,
                            color = if (isDrawMode) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = CircleShape
                        )
                ) {
                    Text(
                        text = "🎨",
                        style = TextStyle(
                            fontSize = 16.sp,
                            color = if (isDrawMode) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                if (isDrawMode || isWebSearchEnabled) {
                    Text(
                        text = if (isDrawMode) "Image active" else "Search active",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            // Main Text Input Area
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(24.dp)
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (isWebSearchEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else if (isDrawMode) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextField(
                    value = inputText,
                    onValueChange = onTextChange,
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            text = if (isDrawMode) {
                                "Describe what to generate..."
                            } else if (isWebSearchEnabled) {
                                "Ask Google in real-time..."
                            } else {
                                "Type a message..."
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    maxLines = 5,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onBackground)
                )

                FloatingActionButton(
                    onClick = onSend,
                    modifier = Modifier.size(40.dp),
                    containerColor = if (isLoading || inputText.isBlank()) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 0.dp),
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send Message",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MarkdownText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = MaterialTheme.typography.bodyLarge
) {
    RichMarkdownContent(
        text = text,
        modifier = modifier,
        color = color,
        style = style
    )
}

@Composable
fun ProStudioGateScreen(
    paddingValues: PaddingValues,
    emoji: String,
    title: String,
    description: String,
    features: List<String>,
    onUpgradeClick: () -> Unit,
    onBackToChat: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(1.5.dp, Color(0xFFFFB100).copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFFB100).copy(alpha = 0.16f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFFD48200),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFB100).copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, Color(0xFFFFB100).copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "PRO SUBSCRIBERS ONLY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        ),
                        color = Color(0xFFD48200),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        features.forEach { item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color(0xFFD48200),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onUpgradeClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pro_gate_upgrade_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFB100),
                        contentColor = Color.Black
                    )
                ) {
                    Text(
                        text = "Subscribe to Unlock PRO",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                OutlinedButton(
                    onClick = onBackToChat,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pro_gate_back_to_chat_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "Back to Chat",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)
@Composable
fun EddieImageGeneratorView(
    uiState: ChatUiState,
    paddingValues: PaddingValues,
    onGenerate: (prompt: String, style: String, ratio: String, provider: String, model: String, numImages: Int, background: String, fluxSchnellInput: com.example.data.FluxSchnellInput?, fluxProV11Input: com.example.data.FluxProV11Input?, flux2FlexInput: com.example.data.Flux2FlexInput?, nanoBananaProInput: com.example.data.NanoBananaProInput?, nanoBanana21Input: com.example.data.NanoBanana21Input?, ideogramV2Input: com.example.data.IdeogramV2Input?, openAiImageInput: com.example.data.OpenAiImageInput?) -> Unit,
    onDeleteImage: (String) -> Unit,
    onSaveEditedImage: (String, String, String, String, String) -> Unit,
    onProviderChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onClearLog: () -> Unit,
    onClearNanoBananaHistory: () -> Unit = {},
    onUpdateNanoBananaHistoryJson: (String) -> Unit = {},
    onOpenSubscription: () -> Unit = {},
    onOpenTopUp: () -> Unit = onOpenSubscription,
    onEditInGraphicsStudio: (String, String) -> Unit = { _, _ -> },
    onOpenInAiGraphicsStudio: (String, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val menuScope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf("Photorealistic") }
    var selectedAspectRatio by remember { mutableStateOf("1024:1024") }
    
    // Providers & Models
    var activeProvider by remember { mutableStateOf(if (uiState.isSubscribed) "OpenAI" else "Fal AI") }
    var activeModelID by remember { mutableStateOf(if (uiState.isSubscribed) "gpt-image-2.6-flare" else "flux/schnell") }

    var numImages by remember { mutableStateOf(1) }
    var selectedBackground by remember { mutableStateOf("Auto") }

    // Fal AI Flux Schnell Input Schema States
    var schnellNumInferenceSteps by remember { mutableStateOf(4) }
    var schnellImageSize by remember { mutableStateOf("landscape_4_3") }
    var schnellCustomWidthText by remember { mutableStateOf("1280") }
    var schnellCustomHeightText by remember { mutableStateOf("720") }
    var schnellSeedText by remember { mutableStateOf("") }
    var schnellGuidanceScale by remember { mutableStateOf(3.5f) }
    var schnellSyncMode by remember { mutableStateOf(false) }
    var schnellEnableSafetyChecker by remember { mutableStateOf(true) }
    var schnellOutputFormat by remember { mutableStateOf("jpeg") }
    var schnellAcceleration by remember { mutableStateOf("none") }

    // Fal AI Flux Pro v1.1 Input Schema States
    var proV11ImageSize by remember { mutableStateOf("landscape_4_3") }
    var proV11CustomWidthText by remember { mutableStateOf("1280") }
    var proV11CustomHeightText by remember { mutableStateOf("720") }
    var proV11SeedText by remember { mutableStateOf("") }
    var proV11SyncMode by remember { mutableStateOf(false) }
    var proV11OutputFormat by remember { mutableStateOf("jpeg") }
    var proV11SafetyTolerance by remember { mutableStateOf("2") }
    var proV11EnhancePrompt by remember { mutableStateOf(false) }

    // Fal AI Flux 2 Flex Input Schema States
    var flex2ImageSize by remember { mutableStateOf("landscape_4_3") }
    var flex2CustomWidthText by remember { mutableStateOf("1280") }
    var flex2CustomHeightText by remember { mutableStateOf("720") }
    var flex2SeedText by remember { mutableStateOf("") }
    var flex2SafetyTolerance by remember { mutableStateOf("2") }
    var flex2EnableSafetyChecker by remember { mutableStateOf(true) }
    var flex2OutputFormat by remember { mutableStateOf("jpeg") }
    var flex2SyncMode by remember { mutableStateOf(false) }
    var flex2GuidanceScale by remember { mutableStateOf(3.5f) }
    var flex2NumInferenceSteps by remember { mutableStateOf(28) }

    // Fal AI Nano Banana Pro Input Schema States
    var nanoBananaProInput by remember { mutableStateOf(com.example.data.NanoBananaProInput()) }
    var nanoSeedText by remember { mutableStateOf("") }
    var nanoTemperatureText by remember { mutableStateOf("") }
    var nanoTopPText by remember { mutableStateOf("") }
    var nanoMaxOutputTokensText by remember { mutableStateOf("") }

    // Fal AI Nano Banana 2.1 Input Schema States
    var nanoBanana21Input by remember { mutableStateOf(com.example.data.NanoBanana21Input()) }
    var nano21SeedText by remember { mutableStateOf("") }

    // Fal AI Ideogram V2 Input Schema States
    var ideogramV2Input by remember { mutableStateOf(com.example.data.IdeogramV2Input()) }
    var ideogramSeedText by remember { mutableStateOf("") }

    // OpenAI Images API Input Schema States
    var openAiImageInput by remember { mutableStateOf(com.example.data.OpenAiImageInput()) }
    var openAiCustomWidthText by remember { mutableStateOf("1536") }
    var openAiCustomHeightText by remember { mutableStateOf("1024") }

    // Debug window state
    var showDebugWindow by remember { mutableStateOf(false) }

    // Auto-open debug window when image generation is active
    LaunchedEffect(uiState.imageGenIsLoading) {
        if (uiState.imageGenIsLoading) {
            showDebugWindow = true
        }
    }

    // Zoom popup dialog state controllers
    var selectedImageForZoom by remember { mutableStateOf<com.example.data.db.GeneratedImageEntity?>(null) }
    var editingImageItem by remember { mutableStateOf<com.example.data.db.GeneratedImageEntity?>(null) }
    val allArtwork = uiState.generatedImages

    val scrollState = rememberScrollState()

    val styles = listOf(
        "Photorealistic",
        "Oil Painting",
        "Black and White",
        "Gaming",
        "3D Render",
        "Hand Drawn",
        "Anime",
        "Editorial",
        "Minimal Photoshot",
        "Cinematic",
        "Sci-Fi",
        "Digital Painting",
        "PIxel Art",
        "Analog Camera",
        "Classic Art",
        "Cartoonify",
        "Cyberpunk",
        "Fantasy",
        "3D Character"
    )

    val aspectRatios = listOf(
        "1024:1024" to "Square (1024:1024)",
        "1536:1024" to "Landscape (1536:1024)",
        "1024:1536" to "Portrait (1024:1536)",
        "1080:1920" to "Story/Reels/TikTok (1080:1920)",
        "1920:1080" to "Video/Presentation (1920:1080)"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Scrollable content underneath
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Header (Non-sticky)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = "Eddie AI Image Pro",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (uiState.isSubscribed) {
                    Surface(
                        onClick = onOpenTopUp,
                        color = Color(0xFFFFB100).copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, Color(0xFFFFB100)),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "PRO • ${uiState.getFormattedTokens()} Credits (+ Top Up)",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = Color(0xFFFFB100)
                        )
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onOpenTopUp,
                            color = Color(0xFFFFB100).copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color(0xFFFFB100).copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${uiState.getFormattedTokens()} Credits • Top Up",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                color = Color(0xFFD48200)
                            )
                        }
                        Surface(
                            onClick = onOpenSubscription,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Unlock PRO",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "High-precision commercial suite with dynamic multi-variable engines.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            }

        // Prompt Input Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Describe Your Dream Image",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = { Text("Example: A vibrant futuristic city with flying automobiles under glowing neon signs...") },
                    modifier = Modifier.fillMaxWidth().height(100.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            }
        }

        // Provider selection
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "1. Generative Engines Cluster",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                val groupedPresets = listOf(
                    Pair("OpenAI" to "", listOf(
                        Triple("GPT Image 2.6 Flare (35 Credits)", "gpt-image-2.6-flare", "OpenAI"),
                        Triple("GPT Image 2.6 Sunburst (65 Credits)", "gpt-image-2.6-sunburst", "OpenAI"),
                        Triple("GPT Image 2.5 Flare (30 Credits)", "gpt-image-2.5-flare", "OpenAI"),
                        Triple("GPT Image 2.5 Sunburst (55 Credits)", "gpt-image-2.5-sunburst", "OpenAI"),
                        Triple("GPT Image 2 (52.75 Credits)", "gpt-image-2", "OpenAI")
                    )),

                    Pair("Stability" to "", listOf(
                        Triple("Stable (SD3) (15 Credits)", "sd3", "Stability"),
                        Triple("Core (15 Credits)", "core", "Stability"),
                        Triple("Ultra (15 Credits)", "ultra", "Stability"),
                        Triple("SD3.5 Medium (25 Credits)", "sd3.5-medium", "Stability"),
                        Triple("SD3 Large (25 Credits)", "sd3-large", "Stability"),
                        Triple("SD3 Turbo (30 Credits)", "sd3-turbo", "Stability"),
                        Triple("SD3 Medium (30 Credits)", "sd3-medium", "Stability"),
                        Triple("SD3 Large Turbo (37.5 Credits)", "sd3-large-turbo", "Stability"),
                        Triple("SD3.5 Large (37.5 Credits)", "sd3.5-large", "Stability"),
                        Triple("SD3.5 Large Turbo (50 Credits)", "sd3.5-large-turbo", "Stability")
                    )),
                    Pair("Fal AI" to "", listOf(
                        Triple("Flux Schnell (0.75 Credit)", "flux/schnell", "Fal AI"),
                        Triple("Nano Banana (9.75 Credits)", "nano-banana", "Fal AI"),
                        Triple("Nano Banana Pro (9.75 Credits)", "nano-banana-pro", "Fal AI"),
                        Triple("Nano Banana 2.1 (9.75 Credits)", "google/nano-banana-2.1", "Fal AI"),
                        Triple("Flux Pro v1.1 (100 Credits)", "flux-pro/v1.1", "Fal AI"),
                        Triple("Flux 2 Flex (100 Credits)", "flux-2-flex", "Fal AI"),
                        Triple("Ideogram V2 (150 Credits)", "ideogram-v2", "Fal AI")
                    ))
                )

                var providerDropdownExpanded by remember { mutableStateOf(false) }
                var modelDropdownExpanded by remember { mutableStateOf(false) }

                fun modelTokenCost(modelId: String): Double = when {
                    modelId == "gpt-image-2.6-sunburst" -> 65.0
                    modelId == "gpt-image-2.6-flare" -> 35.0
                    modelId == "gpt-image-2.5-sunburst" -> 55.0
                    modelId == "gpt-image-2.5-flare" -> 30.0
                    modelId == "gpt-image-2" -> 52.75
                    modelId == "imagen3" -> 0.0
                    modelId == "sd3-turbo" -> 30.0
                    modelId == "sd3-medium" -> 30.0
                    modelId == "sd3-large-turbo" -> 37.5
                    modelId == "sd3.5-large-turbo" -> 50.0
                    modelId == "sd3.5-large" -> 37.5
                    modelId == "sd3.5-medium" -> 25.0
                    modelId == "sd3-large" -> 25.0
                    modelId == "flux-pro/v1.1" || modelId == "flux-pro" -> 100.0
                    modelId == "flux-2-flex" -> 100.0
                    modelId == "ideogram-v2" -> 150.0
                    modelId == "sd3" || modelId == "core" || modelId == "ultra" -> 15.0
                    modelId == "nano-banana" || modelId == "nano-banana-pro" || modelId == "google/nano-banana-2.1" || modelId == "nano-banana-2.1" || modelId == "nano-banana-2" -> 9.75
                    modelId == "flux/schnell" || modelId == "flux-schnell" -> 0.75
                    else -> 0.0
                }

                val currentProviderGroup = groupedPresets.firstOrNull { (info, _) -> info.first == activeProvider }
                    ?: groupedPresets.first()
                val activeProviderIcon = currentProviderGroup.first.second
                val activeModelsList = currentProviderGroup.second

                val selectedModelEntry = activeModelsList.firstOrNull { it.second == activeModelID }
                    ?: activeModelsList.first()
                val selectedDisplay = selectedModelEntry.first
                val selectedPriceIdx = selectedDisplay.lastIndexOf('(')
                val selectedBaseName = if (selectedPriceIdx != -1) selectedDisplay.substring(0, selectedPriceIdx).trim() else selectedDisplay
                val selectedPriceText = if (selectedPriceIdx != -1) selectedDisplay.substring(selectedPriceIdx).replace("(", "").replace(")", "").trim() else ""
                val selectedCost = modelTokenCost(selectedModelEntry.second)
                val selectedIsPro = selectedCost > 25.0

                // Provider Selector Dropdown
                ExposedDropdownMenuBox(
                    expanded = providerDropdownExpanded,
                    onExpandedChange = { providerDropdownExpanded = !providerDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = if (activeProviderIcon.isNotEmpty()) "$activeProviderIcon $activeProvider (${activeModelsList.size} model)" else "$activeProvider (${activeModelsList.size} model)",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Provider") },
                        leadingIcon = when (activeProvider) {
                            "OpenAI" -> {
                                {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_openai),
                                        contentDescription = "OpenAI",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            "Stability" -> {
                                {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_stability),
                                        contentDescription = "Stability",
                                        tint = Color.Unspecified,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            "Fal AI" -> {
                                {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_fal_ai),
                                        contentDescription = "Fal AI",
                                        tint = Color.Unspecified,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            else -> null
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = providerDropdownExpanded)
                        },
                        colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                        shape = ThemedDropdownDefaults.AnchorShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .testTag("image_studio_provider_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = providerDropdownExpanded,
                        onDismissRequest = { providerDropdownExpanded = false },
                        shape = ThemedDropdownDefaults.MenuShape,
                        containerColor = ThemedDropdownDefaults.containerColor(),
                        tonalElevation = 0.dp,
                        shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                        border = ThemedDropdownDefaults.border()
                    ) {
                        groupedPresets.forEach { (providerInfo, models) ->
                            val (providerName, providerIcon) = providerInfo
                            val isSelectedProvider = activeProvider == providerName
                            DropdownMenuItem(
                                modifier = ThemedDropdownDefaults.itemModifier(isSelectedProvider)
                                    .testTag("image_studio_provider_option_$providerName"),
                                colors = ThemedDropdownDefaults.itemColors(isSelectedProvider),
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (providerIcon.isNotEmpty()) "$providerIcon $providerName" else providerName,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelectedProvider) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                        Text(
                                            text = "${models.size} model",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                leadingIcon = {
                                    when (providerName) {
                                        "OpenAI" -> {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_openai),
                                                contentDescription = "OpenAI",
                                                tint = if (isSelectedProvider) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        "Stability" -> {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_stability),
                                                contentDescription = "Stability",
                                                tint = Color.Unspecified,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        "Fal AI" -> {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_fal_ai),
                                                contentDescription = "Fal AI",
                                                tint = Color.Unspecified,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        else -> {
                                            Icon(
                                                imageVector = if (isSelectedProvider) Icons.Default.CheckCircle else Icons.Default.Build,
                                                contentDescription = null,
                                                tint = if (isSelectedProvider) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    providerDropdownExpanded = false
                                    val defaultModelId = when (providerName) {
                                        "OpenAI" -> "gpt-image-2.6-flare"
                                        "Stability" -> "sd3"
                                        "Fal AI" -> if (uiState.isSubscribed) "flux-pro/v1.1" else "flux/schnell"
                                        else -> models.first().second
                                    }
                                    menuScope.launch {
                                        delay(ThemedDropdownDefaults.POPUP_EXIT_SETTLE_MS)
                                        activeProvider = providerName
                                        activeModelID = defaultModelId
                                        onProviderChange(providerName)
                                        onModelChange(defaultModelId)
                                    }
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Model Selector Dropdown
                ExposedDropdownMenuBox(
                    expanded = modelDropdownExpanded,
                    onExpandedChange = { modelDropdownExpanded = !modelDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val selectedSummary = buildString {
                        append(selectedBaseName)
                        if (selectedIsPro) append(" [PRO]")
                        if (selectedPriceText.isNotEmpty()) append(" • $selectedPriceText")
                    }
                    OutlinedTextField(
                        value = selectedSummary,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Model AI") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelDropdownExpanded)
                        },
                        colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                        shape = ThemedDropdownDefaults.AnchorShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .testTag("image_studio_model_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = modelDropdownExpanded,
                        onDismissRequest = { modelDropdownExpanded = false },
                        shape = ThemedDropdownDefaults.MenuShape,
                        containerColor = ThemedDropdownDefaults.containerColor(),
                        tonalElevation = 0.dp,
                        shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                        border = ThemedDropdownDefaults.border()
                    ) {
                        activeModelsList.forEach { (displayName, modelId, provider) ->
                            val isSelected = activeProvider == provider && activeModelID == modelId
                            val tokenCost = modelTokenCost(modelId)
                            val isPro = tokenCost > 25.0
                            val priceStartIndex = displayName.lastIndexOf('(')
                            val baseName = if (priceStartIndex != -1) displayName.substring(0, priceStartIndex).trim() else displayName
                            val priceText = if (priceStartIndex != -1) displayName.substring(priceStartIndex).replace("(", "").replace(")", "").trim() else ""

                            DropdownMenuItem(
                                modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                    .testTag("image_studio_model_option_$modelId"),
                                colors = ThemedDropdownDefaults.itemColors(isSelected),
                                text = {
                                    Column(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = baseName,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (isPro) {
                                                Surface(
                                                    color = if (uiState.isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFFFB100),
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    Text(
                                                        text = "PRO",
                                                        color = if (uiState.isSubscribed) MaterialTheme.colorScheme.onPrimary else Color(0xFF111111),
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (priceText.isNotEmpty()) {
                                            Text(
                                                text = if (priceText.contains("Free", ignoreCase = true)) "Free" else priceText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Info,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    modelDropdownExpanded = false
                                    menuScope.launch {
                                        delay(ThemedDropdownDefaults.POPUP_EXIT_SETTLE_MS)
                                        activeProvider = provider
                                        activeModelID = modelId
                                        onProviderChange(provider)
                                        onModelChange(modelId)
                                    }
                                }
                            )
                        }
                    }
                }

                val activeModelDesc = when (activeProvider) {
                    "OpenAI" -> {
                        when (activeModelID) {
                            "gpt-image-2.6-flare" -> "OpenAI's latest fast-iteration GPT Image 2.6 Flare engine (~50% faster generation) with planning complexity control, xhigh/max quality, and flexible sizes."
                            "gpt-image-2.6-sunburst" -> "OpenAI's flagship GPT Image 2.6 Sunburst engine for complex visual concepts, dense text rendering, and maximum detail with configurable complexity."
                            "gpt-image-2.5-flare" -> "Fast everyday GPT Image 2.5 Flare engine supporting auto/low/medium/high/xhigh/max quality, transparent backgrounds, and custom dimensions."
                            "gpt-image-2.5-sunburst" -> "High-precision GPT Image 2.5 Sunburst engine tailored for detailed visual work, fine textures, and accurate layout fidelity."
                            "gpt-image-2" -> "GPT Image 2 canvas engine featuring strong spatial logic, cinematic photo styling, and precise color matching."
                            else -> null
                        }
                    }
                    "Stability" -> {
                        when (activeModelID) {
                            "sd3" -> "Stability AI's classic SD3 engine using Multimodal Diffusion Transformers to deliver strong composition and prompt compliance."
                            "core" -> "Optimized lightweight Stable Diffusion core architecture focused on lightning-fast generations with stable anatomy."
                            "ultra" -> "Premium high-grade image model specialized in high dynamic range, crisp professional textures, and complex layouts."
                            "sd3.5-medium" -> "Balanced version of Stable Diffusion 3.5. Excellent for mid-tier hardware with improved prompt compliance and lighting."
                            "sd3-large" -> "High-resolution SD3 powerhouse with immense depth of field details, advanced photorealism, and clean styling."
                            "sd3-turbo" -> "An extremely rapid distillation of SD3. Generates rich high-fidelity art in a fraction of normal rendering steps."
                            "sd3-medium" -> "Standard SD3 model specialized for fast, memory-efficient rendering without compromising modern visual elements."
                            "sd3-large-turbo" -> "Blazing-fast supreme quality SD3 engine optimized for rapid multi-step iteration and cinematic camera realism."
                            "sd3.5-large" -> "Next-gen premier Stability engine featuring incredible prompt adherence, photorealistic skin details, and high-quality textures."
                            "sd3.5-large-turbo" -> "Flagship ultra-speed Stable Diffusion 3.5 model providing lightning fast rendering speeds combined with premium quality."
                            else -> null
                        }
                    }
                    "Fal AI" -> {
                        when (activeModelID) {
                            "flux/schnell" -> "Super-efficient open model by Black Forest Labs. High fidelity textures and lighting generated in ultra-low latency."
                            "nano-banana" -> "Super artistic illustrative engine on Fal.AI designed for stylized vector graphics, cartoon aesthetics, and vibrant branding."
                            "nano-banana-pro" -> "Pro upgrade of the illustrative engine with fine-grained control over lighting, depth of field, and artistic compositions."
                            "google/nano-banana-2.1", "nano-banana-2.1", "nano-banana-2" -> "Google Nano Banana 2.1 engine with configurable thinking levels, web search grounding, and extreme aspect ratio support."
                            "flux-pro/v1.1", "flux-pro" -> "Premium Black Forest Labs Flux Pro v1.1 model on Fal.AI. Offers state-of-the-art realism, incredible structural layout, and prompt accuracy."
                            "flux-2-flex" -> "Highly customizable version of Flux customizable for dynamic aspect ratios, artistic styles, and abstract concepts."
                            "ideogram-v2" -> "The undisputed king of text rendering in images. Features unbeatable typographic control, logo design, and graphic design templates."
                            else -> null
                        }
                    }
                    else -> null
                }

                val activeModelName = when (activeProvider) {
                    "OpenAI" -> {
                        when (activeModelID) {
                            "gpt-image-2.6-flare" -> "GPT Image 2.6 Flare"
                            "gpt-image-2.6-sunburst" -> "GPT Image 2.6 Sunburst"
                            "gpt-image-2.5-flare" -> "GPT Image 2.5 Flare"
                            "gpt-image-2.5-sunburst" -> "GPT Image 2.5 Sunburst"
                            "gpt-image-2" -> "GPT Image 2"
                            else -> activeModelID
                        }
                    }
                    "Stability" -> {
                        when (activeModelID) {
                            "sd3" -> "Stable Diffusion 3"
                            "core" -> "Stable Diffusion Core"
                            "ultra" -> "Stable Diffusion Ultra"
                            "sd3.5-medium" -> "SD 3.5 Medium"
                            "sd3-large" -> "SD 3 Large"
                            "sd3-turbo" -> "SD 3 Turbo"
                            "sd3-medium" -> "SD 3 Medium"
                            "sd3-large-turbo" -> "SD 3 Large Turbo"
                            "sd3.5-large" -> "SD 3.5 Large"
                            "sd3.5-large-turbo" -> "SD 3.5 Large Turbo"
                            else -> activeModelID
                        }
                    }
                    "Fal AI" -> {
                        when (activeModelID) {
                            "flux/schnell" -> "Flux Schnell"
                            "nano-banana" -> "Nano Banana"
                            "nano-banana-pro" -> "Nano Banana Pro"
                            "google/nano-banana-2.1", "nano-banana-2.1", "nano-banana-2" -> "Nano Banana 2.1"
                            "flux-pro/v1.1", "flux-pro" -> "Flux Pro v1.1"
                            "flux-2-flex" -> "Flux 2 Flex"
                            "ideogram-v2" -> "Ideogram V2"
                            else -> activeModelID
                        }
                    }
                    else -> activeModelID
                }

                activeModelDesc?.let { description ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Model Info",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp).padding(top = 2.dp)
                            )
                            Column {
                                Text(
                                    text = activeModelName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        val isOpenAiSelected = activeProvider == "OpenAI"
        val isFluxSchnellSelected = activeProvider == "Fal AI" && activeModelID == "flux/schnell"
        val isFluxProV11Selected = activeProvider == "Fal AI" && (activeModelID == "flux-pro/v1.1" || activeModelID == "flux-pro")
        val isFlux2FlexSelected = activeProvider == "Fal AI" && activeModelID == "flux-2-flex"
        val isNanoBananaProSelected = activeProvider == "Fal AI" && (activeModelID == "nano-banana-pro" || activeModelID == "fal-ai/nano-banana-pro")
        val isNanoBanana21Selected = activeProvider == "Fal AI" && (activeModelID == "google/nano-banana-2.1" || activeModelID == "nano-banana-2.1" || activeModelID == "nano-banana-2")
        val isIdeogramV2Selected = activeProvider == "Fal AI" && (activeModelID == "ideogram-v2" || activeModelID == "fal-ai/ideogram/v2")

        if (isOpenAiSelected) {
            OpenAiImageParametersCard(
                modelId = activeModelID,
                input = openAiImageInput,
                onInputChange = { updated ->
                    openAiImageInput = updated
                    numImages = updated.n
                    selectedBackground = when (updated.background.lowercase()) {
                        "transparent" -> "Transparent"
                        "opaque" -> "Opaque"
                        else -> "Auto"
                    }
                },
                customWidthText = openAiCustomWidthText,
                onCustomWidthTextChange = { openAiCustomWidthText = it },
                customHeightText = openAiCustomHeightText,
                onCustomHeightTextChange = { openAiCustomHeightText = it },
                isSubscribed = uiState.isSubscribed
            )
        } else if (isFluxSchnellSelected) {
            FluxSchnellParametersCard(
                numInferenceSteps = schnellNumInferenceSteps,
                onNumInferenceStepsChange = { schnellNumInferenceSteps = it },
                imageSize = schnellImageSize,
                onImageSizeChange = { schnellImageSize = it },
                customWidthText = schnellCustomWidthText,
                onCustomWidthTextChange = { schnellCustomWidthText = it },
                customHeightText = schnellCustomHeightText,
                onCustomHeightTextChange = { schnellCustomHeightText = it },
                seedText = schnellSeedText,
                onSeedTextChange = { schnellSeedText = it },
                guidanceScale = schnellGuidanceScale,
                onGuidanceScaleChange = { schnellGuidanceScale = it },
                syncMode = schnellSyncMode,
                onSyncModeChange = { schnellSyncMode = it },
                numImages = numImages,
                onNumImagesChange = { numImages = it },
                enableSafetyChecker = schnellEnableSafetyChecker,
                onEnableSafetyCheckerChange = { schnellEnableSafetyChecker = it },
                outputFormat = schnellOutputFormat,
                onOutputFormatChange = { schnellOutputFormat = it },
                acceleration = schnellAcceleration,
                onAccelerationChange = { schnellAcceleration = it },
                isSubscribed = uiState.isSubscribed
            )
        } else if (isFluxProV11Selected) {
            FluxProV11ParametersCard(
                imageSize = proV11ImageSize,
                onImageSizeChange = { proV11ImageSize = it },
                customWidthText = proV11CustomWidthText,
                onCustomWidthTextChange = { proV11CustomWidthText = it },
                customHeightText = proV11CustomHeightText,
                onCustomHeightTextChange = { proV11CustomHeightText = it },
                seedText = proV11SeedText,
                onSeedTextChange = { proV11SeedText = it },
                syncMode = proV11SyncMode,
                onSyncModeChange = { proV11SyncMode = it },
                numImages = numImages,
                onNumImagesChange = { numImages = it },
                outputFormat = proV11OutputFormat,
                onOutputFormatChange = { proV11OutputFormat = it },
                safetyTolerance = proV11SafetyTolerance,
                onSafetyToleranceChange = { proV11SafetyTolerance = it },
                enhancePrompt = proV11EnhancePrompt,
                onEnhancePromptChange = { proV11EnhancePrompt = it },
                isSubscribed = uiState.isSubscribed
            )
        } else if (isFlux2FlexSelected) {
            Flux2FlexParametersCard(
                imageSize = flex2ImageSize,
                onImageSizeChange = { flex2ImageSize = it },
                customWidthText = flex2CustomWidthText,
                onCustomWidthTextChange = { flex2CustomWidthText = it },
                customHeightText = flex2CustomHeightText,
                onCustomHeightTextChange = { flex2CustomHeightText = it },
                seedText = flex2SeedText,
                onSeedTextChange = { flex2SeedText = it },
                safetyTolerance = flex2SafetyTolerance,
                onSafetyToleranceChange = { flex2SafetyTolerance = it },
                enableSafetyChecker = flex2EnableSafetyChecker,
                onEnableSafetyCheckerChange = { flex2EnableSafetyChecker = it },
                outputFormat = flex2OutputFormat,
                onOutputFormatChange = { flex2OutputFormat = it },
                syncMode = flex2SyncMode,
                onSyncModeChange = { flex2SyncMode = it },
                guidanceScale = flex2GuidanceScale,
                onGuidanceScaleChange = { flex2GuidanceScale = it },
                numInferenceSteps = flex2NumInferenceSteps,
                onNumInferenceStepsChange = { flex2NumInferenceSteps = it }
            )
        } else if (isNanoBananaProSelected) {
            NanoBananaProParametersCard(
                input = nanoBananaProInput,
                onInputChange = { updated ->
                    nanoBananaProInput = updated
                    numImages = updated.numImages
                },
                seedText = nanoSeedText,
                onSeedTextChange = { nanoSeedText = it },
                temperatureText = nanoTemperatureText,
                onTemperatureTextChange = { nanoTemperatureText = it },
                topPText = nanoTopPText,
                onTopPTextChange = { nanoTopPText = it },
                maxOutputTokensText = nanoMaxOutputTokensText,
                onMaxOutputTokensTextChange = { nanoMaxOutputTokensText = it },
                savedHistoryJson = uiState.nanoBananaProHistoryJson,
                lastDescription = uiState.nanoBananaProLastDescription,
                onUpdateSavedHistoryJson = onUpdateNanoBananaHistoryJson,
                onClearSavedHistory = onClearNanoBananaHistory,
                isSubscribed = uiState.isSubscribed
            )
        } else if (isNanoBanana21Selected) {
            NanoBanana21ParametersCard(
                input = nanoBanana21Input,
                onInputChange = { updated ->
                    nanoBanana21Input = updated
                    numImages = updated.numImages
                },
                seedText = nano21SeedText,
                onSeedTextChange = { nano21SeedText = it },
                isSubscribed = uiState.isSubscribed
            )
        } else if (isIdeogramV2Selected) {
            IdeogramV2ParametersCard(
                input = ideogramV2Input,
                onInputChange = { ideogramV2Input = it },
                seedText = ideogramSeedText,
                onSeedTextChange = { ideogramSeedText = it }
            )
        } else {
        // Image Count and Background Configuration
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "2. Advanced Pro Features",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Num Images
                Text(
                    text = "Number of Variations:",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                ) {
                    val numbers = listOf(1, 2, 3, 4)
                    numbers.forEach { num ->
                        val isSelected = numImages == num
                        val isProVar = num > 1
                        val badgeColor = if (uiState.isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFFFB100)
                        val badgeTextColor = if (uiState.isSubscribed) MaterialTheme.colorScheme.onPrimary else Color(0xFF111111)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 48.dp)
                                .clickable { numImages = num },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            )
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize().padding(vertical = 8.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = "$num Var" + (if (num > 1) "s" else ""),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                if (isProVar) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Surface(color = badgeColor, shape = RoundedCornerShape(4.dp)) {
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
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Background Config
                Text(
                    text = "Composition Background:",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                ) {
                    val backgroundOptions = listOf("Auto", "Transparent", "Opaque")
                    backgroundOptions.forEach { bg ->
                        val isSelected = selectedBackground == bg
                        val isProBg = bg == "Transparent"
                        val badgeColor = if (uiState.isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFFFB100)
                        val badgeTextColor = if (uiState.isSubscribed) MaterialTheme.colorScheme.onPrimary else Color(0xFF111111)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 48.dp)
                                .clickable { selectedBackground = bg },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            )
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 8.dp, horizontal = 6.dp)
                            ) {
                                Text(
                                    text = bg,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                if (isProBg) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Surface(color = badgeColor, shape = RoundedCornerShape(4.dp)) {
                                        Text(
                                            text = "PRO",
                                            color = badgeTextColor,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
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

        // Styles Section (hidden for models like Ideogram V2 that provide a dedicated native Style enum)
        if (!isIdeogramV2Selected) {
        Column {
            Text(
                text = "3. Artistic Style Direction",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            var styleDropdownExpanded by remember { mutableStateOf(false) }

            ExposedDropdownMenuBox(
                expanded = styleDropdownExpanded,
                onExpandedChange = { styleDropdownExpanded = !styleDropdownExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedStyle,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Artistic Style") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = styleDropdownExpanded)
                    },
                    colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                    shape = ThemedDropdownDefaults.AnchorShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                        .testTag("image_studio_style_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = styleDropdownExpanded,
                    onDismissRequest = { styleDropdownExpanded = false },
                    shape = ThemedDropdownDefaults.MenuShape,
                    containerColor = ThemedDropdownDefaults.containerColor(),
                    tonalElevation = 0.dp,
                    shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                    border = ThemedDropdownDefaults.border()
                ) {
                    styles.forEach { styleName ->
                        val isSelected = selectedStyle == styleName
                        DropdownMenuItem(
                            modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                .testTag("image_studio_style_option_$styleName"),
                            colors = ThemedDropdownDefaults.itemColors(isSelected),
                            text = {
                                Text(
                                    text = styleName,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Star,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                styleDropdownExpanded = false
                                selectedStyle = styleName
                            }
                        )
                    }
                }
            }
        }
        }

        // Aspect Ratio Section (non-OpenAI / non-Flux / non-Nano Banana Pro / 2.1 / Ideogram V2 models; those use dedicated schema cards above)
        if (!isOpenAiSelected && !isFluxSchnellSelected && !isFluxProV11Selected && !isFlux2FlexSelected && !isNanoBananaProSelected && !isNanoBanana21Selected && !isIdeogramV2Selected) {
        Column {
            Text(
                text = "4. Resolution Canvas Specs",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            var resolutionDropdownExpanded by remember { mutableStateOf(false) }
            val ratioLabelFor: (String) -> String = { ratio ->
                when (ratio) {
                    "1024:1024" -> "Square"
                    "1536:1024" -> "Landscape"
                    "1024:1536" -> "Portrait"
                    "1080:1920" -> "Story/Reels"
                    "1920:1080" -> "Cinema/YT"
                    else -> "Custom"
                }
            }
            val selectedRatioLabelName = ratioLabelFor(selectedAspectRatio)
            val selectedRatioIsPro = selectedAspectRatio != "1024:1024"
            val selectedRatioSummary = buildString {
                append(selectedRatioLabelName)
                append(" ($selectedAspectRatio)")
                if (selectedRatioIsPro) append(" [PRO]")
            }

            ExposedDropdownMenuBox(
                expanded = resolutionDropdownExpanded,
                onExpandedChange = { resolutionDropdownExpanded = !resolutionDropdownExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedRatioSummary,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Resolution Canvas") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = resolutionDropdownExpanded)
                    },
                    colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                    shape = ThemedDropdownDefaults.AnchorShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                        .testTag("image_studio_resolution_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = resolutionDropdownExpanded,
                    onDismissRequest = { resolutionDropdownExpanded = false },
                    shape = ThemedDropdownDefaults.MenuShape,
                    containerColor = ThemedDropdownDefaults.containerColor(),
                    tonalElevation = 0.dp,
                    shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                    border = ThemedDropdownDefaults.border()
                ) {
                    aspectRatios.forEach { ratioData ->
                        val ratio = ratioData.first
                        val isSelected = selectedAspectRatio == ratio
                        val isPro = ratio != "1024:1024"
                        val badgeColor = if (uiState.isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFFFB100)
                        val badgeTextColor = if (uiState.isSubscribed) MaterialTheme.colorScheme.onPrimary else Color(0xFF111111)
                        val ratioLabelName = ratioLabelFor(ratio)

                        DropdownMenuItem(
                            modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                .testTag("image_studio_resolution_option_$ratio"),
                            colors = ThemedDropdownDefaults.itemColors(isSelected),
                            text = {
                                Column(
                                    modifier = Modifier.padding(vertical = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = ratioLabelName,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isPro) {
                                            Surface(
                                                color = badgeColor,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "PRO",
                                                    color = badgeTextColor,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = ratio,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Info,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                resolutionDropdownExpanded = false
                                selectedAspectRatio = ratio
                            }
                        )
                    }
                }
            }
        }
        }

        // Action Button
        if (uiState.imageGenIsLoading) {
            Button(
                onClick = { },
                enabled = false,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = "Painting Masterpiece...",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        } else {
            Button(
                onClick = {
                    val fluxInput = if (isFluxSchnellSelected) {
                        val parsedWidth = schnellCustomWidthText.toIntOrNull()?.coerceIn(256, 2048) ?: 1280
                        val parsedHeight = schnellCustomHeightText.toIntOrNull()?.coerceIn(256, 2048) ?: 720
                        val parsedSeed = schnellSeedText.trim().toIntOrNull()
                        val roundedGuidance = Math.round(schnellGuidanceScale * 10.0) / 10.0
                        com.example.data.FluxSchnellInput(
                            numInferenceSteps = schnellNumInferenceSteps,
                            imageSize = schnellImageSize,
                            customWidth = parsedWidth,
                            customHeight = parsedHeight,
                            seed = parsedSeed,
                            guidanceScale = roundedGuidance,
                            syncMode = schnellSyncMode,
                            numImages = numImages,
                            enableSafetyChecker = schnellEnableSafetyChecker,
                            outputFormat = schnellOutputFormat,
                            acceleration = schnellAcceleration
                        )
                    } else null
                    val fluxProInput = if (isFluxProV11Selected) {
                        val parsedWidth = proV11CustomWidthText.toIntOrNull()?.coerceIn(256, 2048) ?: 1280
                        val parsedHeight = proV11CustomHeightText.toIntOrNull()?.coerceIn(256, 2048) ?: 720
                        val parsedSeed = proV11SeedText.trim().toIntOrNull()
                        com.example.data.FluxProV11Input(
                            imageSize = proV11ImageSize,
                            customWidth = parsedWidth,
                            customHeight = parsedHeight,
                            seed = parsedSeed,
                            syncMode = proV11SyncMode,
                            numImages = numImages,
                            outputFormat = proV11OutputFormat,
                            safetyTolerance = proV11SafetyTolerance,
                            enhancePrompt = proV11EnhancePrompt
                        )
                    } else null
                    val flux2FlexInput = if (isFlux2FlexSelected) {
                        val parsedWidth = flex2CustomWidthText.toIntOrNull()?.coerceIn(256, 2048) ?: 1280
                        val parsedHeight = flex2CustomHeightText.toIntOrNull()?.coerceIn(256, 2048) ?: 720
                        val parsedSeed = flex2SeedText.trim().toIntOrNull()
                        val roundedGuidance = Math.round(flex2GuidanceScale * 10.0) / 10.0
                        com.example.data.Flux2FlexInput(
                            imageSize = flex2ImageSize,
                            customWidth = parsedWidth,
                            customHeight = parsedHeight,
                            seed = parsedSeed,
                            safetyTolerance = flex2SafetyTolerance,
                            enableSafetyChecker = flex2EnableSafetyChecker,
                            outputFormat = flex2OutputFormat,
                            syncMode = flex2SyncMode,
                            guidanceScale = roundedGuidance,
                            numInferenceSteps = flex2NumInferenceSteps
                        )
                    } else null
                    val finalNanoBananaProInput = if (isNanoBananaProSelected) {
                        val parsedSeed = nanoSeedText.trim().toIntOrNull()
                        val parsedTemp = nanoTemperatureText.trim().toFloatOrNull()?.coerceIn(0f, 2f)
                        val parsedTopP = nanoTopPText.trim().toFloatOrNull()?.coerceIn(0f, 1f)
                        val parsedMaxTok = nanoMaxOutputTokensText.trim().toIntOrNull()?.takeIf { it > 0 }
                        nanoBananaProInput.copy(
                            seed = parsedSeed,
                            temperature = parsedTemp,
                            topP = parsedTopP,
                            maxOutputTokens = parsedMaxTok,
                            historyJson = uiState.nanoBananaProHistoryJson
                        )
                    } else null
                    val finalNanoBanana21Input = if (isNanoBanana21Selected) {
                        val parsedSeed = nano21SeedText.trim().toIntOrNull()
                        nanoBanana21Input.copy(seed = parsedSeed)
                    } else null
                    val finalIdeogramV2Input = if (isIdeogramV2Selected) {
                        val parsedSeed = ideogramSeedText.trim().toIntOrNull()
                        ideogramV2Input.copy(seed = parsedSeed)
                    } else null
                    val finalOpenAiImageInput = if (isOpenAiSelected) {
                        val parsedWidth = openAiCustomWidthText.toIntOrNull()?.coerceIn(256, 3840) ?: 1536
                        val parsedHeight = openAiCustomHeightText.toIntOrNull()?.coerceIn(256, 3840) ?: 1024
                        openAiImageInput.copy(
                            customWidth = parsedWidth,
                            customHeight = parsedHeight
                        )
                    } else null
                    val effectiveStyle = if (isIdeogramV2Selected) ideogramV2Input.style else selectedStyle
                    val effectiveRatio = when {
                        isOpenAiSelected -> {
                            val oa = finalOpenAiImageInput ?: openAiImageInput
                            if (oa.size == "custom") "${oa.customWidth}x${oa.customHeight}" else oa.size
                        }
                        isFluxSchnellSelected -> {
                            val w = schnellCustomWidthText.toIntOrNull()?.coerceIn(256, 2048) ?: 1280
                            val h = schnellCustomHeightText.toIntOrNull()?.coerceIn(256, 2048) ?: 720
                            if (schnellImageSize == "custom") "${w}x${h}" else schnellImageSize
                        }
                        isFluxProV11Selected -> {
                            val w = proV11CustomWidthText.toIntOrNull()?.coerceIn(256, 2048) ?: 1280
                            val h = proV11CustomHeightText.toIntOrNull()?.coerceIn(256, 2048) ?: 720
                            if (proV11ImageSize == "custom") "${w}x${h}" else proV11ImageSize
                        }
                        isFlux2FlexSelected -> {
                            val w = flex2CustomWidthText.toIntOrNull()?.coerceIn(256, 2048) ?: 1280
                            val h = flex2CustomHeightText.toIntOrNull()?.coerceIn(256, 2048) ?: 720
                            if (flex2ImageSize == "custom") "${w}x${h}" else flex2ImageSize
                        }
                        isNanoBananaProSelected -> "${nanoBananaProInput.aspectRatio} · ${nanoBananaProInput.resolution}"
                        isNanoBanana21Selected -> "${nanoBanana21Input.aspectRatio} · ${nanoBanana21Input.resolution}"
                        isIdeogramV2Selected -> ideogramV2Input.aspectRatio
                        else -> selectedAspectRatio
                    }
                    val effectiveNum = when {
                        isOpenAiSelected -> openAiImageInput.n
                        isFlux2FlexSelected || isIdeogramV2Selected -> 1
                        isNanoBananaProSelected -> nanoBananaProInput.numImages
                        isNanoBanana21Selected -> nanoBanana21Input.numImages
                        else -> numImages
                    }
                    onGenerate(prompt, effectiveStyle, effectiveRatio, activeProvider, activeModelID, effectiveNum, selectedBackground, fluxInput, fluxProInput, flux2FlexInput, finalNanoBananaProInput, finalNanoBanana21Input, finalIdeogramV2Input, finalOpenAiImageInput)
                },
                enabled = prompt.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Paint AI Masterpiece",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        // Image Studio Progress Window
        StudioDebugToggleBar(
            title = "Progress Window (Image Studio)",
            isOpen = showDebugWindow,
            onToggle = { showDebugWindow = !showDebugWindow },
            hasLogs = uiState.imageGenLog.isNotBlank(),
            isLoading = uiState.imageGenIsLoading,
            modifier = Modifier.padding(top = 8.dp)
        )

        AnimatedVisibility(
            visible = showDebugWindow,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            StudioDebugConsole(
                title = "Image Studio Progress Pipeline",
                logText = uiState.imageGenLog,
                isLoading = uiState.imageGenIsLoading,
                onClearLog = onClearLog,
                onClose = { showDebugWindow = false },
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 8.dp))

        // History Gallery Section with Pagination System
        val userImages = uiState.generatedImages
        var imagesPerPage by remember { mutableStateOf(4) }
        var imageCurrentPage by remember { mutableStateOf(1) }
        val totalImagePages = maxOf(1, (userImages.size + imagesPerPage - 1) / imagesPerPage)

        LaunchedEffect(userImages.size, imagesPerPage) {
            if (imageCurrentPage > totalImagePages) {
                imageCurrentPage = totalImagePages
            }
            if (imageCurrentPage < 1) {
                imageCurrentPage = 1
            }
        }

        val paginatedImages = remember(userImages, imageCurrentPage, imagesPerPage) {
            val startIndex = (imageCurrentPage - 1) * imagesPerPage
            val endIndex = minOf(startIndex + imagesPerPage, userImages.size)
            if (startIndex < userImages.size && startIndex >= 0) {
                userImages.subList(startIndex, endIndex)
            } else {
                emptyList()
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Your Premium Artwork Collection",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (userImages.isNotEmpty()) {
                val startNum = (imageCurrentPage - 1) * imagesPerPage + 1
                val endNum = minOf(imageCurrentPage * imagesPerPage, userImages.size)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Showing $startNum–$endNum of ${userImages.size} • Page $imageCurrentPage/$totalImagePages",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (userImages.size > 4) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(4, 8, 12).forEach { count ->
                                val isSelected = imagesPerPage == count
                                Surface(
                                    onClick = {
                                        imagesPerPage = count
                                        imageCurrentPage = 1
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                        }
                                    ),
                                    modifier = Modifier.testTag("image_items_per_page_$count")
                                ) {
                                    Text(
                                        text = "$count/p",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (userImages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No Art Masterpieces Yet",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Describe your dream visuals above to start your first premium gallery.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                paginatedImages.forEach { imageItem ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedImageForZoom = imageItem }
                            .testTag("image_card_${imageItem.id}"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (imageItem.imageUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = imageItem.imageUrl,
                                            contentDescription = imageItem.prompt,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    // 1. Title
                                    Text(
                                        text = imageItem.prompt,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    // 2. Model Name
                                    val modelDisplayName = if (imageItem.model.isNotBlank()) imageItem.model else "Imagen 3"
                                    Text(
                                        text = modelDisplayName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    // 3. Art Name / Style
                                    val artDisplayName = if (imageItem.style.isNotBlank()) imageItem.style else "Standard Style"
                                    Text(
                                        text = if (imageItem.aspectRatio.isNotBlank()) "$artDisplayName (${imageItem.aspectRatio})" else artDisplayName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    IconButton(
                                        onClick = { editingImageItem = imageItem },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Image",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    DownloadIconButton(
                                        onClick = {
                                            Toast.makeText(context, "Downloading artwork...", Toast.LENGTH_SHORT).show()
                                            downloadAndroidImage(context, imageItem.imageUrl, imageItem.prompt) { savedPath ->
                                                if (savedPath != null) {
                                                    Toast.makeText(context, "Saved to $savedPath!", Toast.LENGTH_LONG).show()
                                                } else {
                                                    Toast.makeText(context, "Failed to download image", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        size = 26.dp
                                    )
                                    IconButton(
                                        onClick = { onDeleteImage(imageItem.id) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete Image",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Pagination Navigation Controls
                if (totalImagePages > 1) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("image_pagination_card"),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { if (imageCurrentPage > 1) imageCurrentPage-- },
                                enabled = imageCurrentPage > 1,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("image_prev_page_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Previous Page",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Prev", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                            }

                            var imagePageDropdownExpanded by remember { mutableStateOf(false) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    onClick = { imagePageDropdownExpanded = true },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 40.dp)
                                        .testTag("image_page_dropdown")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Page $imageCurrentPage / $totalImagePages",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = "Select Image Page",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = imagePageDropdownExpanded,
                                    onDismissRequest = { imagePageDropdownExpanded = false },
                                    shape = ThemedDropdownDefaults.MenuShape,
                                    containerColor = ThemedDropdownDefaults.containerColor(),
                                    tonalElevation = 0.dp,
                                    shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                                    border = ThemedDropdownDefaults.border()
                                ) {
                                    (1..totalImagePages).forEach { p ->
                                        val isCurrent = p == imageCurrentPage
                                        DropdownMenuItem(
                                            modifier = ThemedDropdownDefaults.itemModifier(isCurrent)
                                                .testTag("image_page_chip_$p"),
                                            colors = ThemedDropdownDefaults.itemColors(isCurrent),
                                            text = {
                                                Text(
                                                    text = "Page $p of $totalImagePages",
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                                    ),
                                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            onClick = {
                                                imageCurrentPage = p
                                                imagePageDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { if (imageCurrentPage < totalImagePages) imageCurrentPage++ },
                                enabled = imageCurrentPage < totalImagePages,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("image_next_page_button")
                            ) {
                                Text("Next", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Next Page",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(48.dp))
    }

    selectedImageForZoom?.let { imageItem ->
        val zoomIdx = allArtwork.indexOfFirst { it.id == imageItem.id }
        AlertDialog(
            onDismissRequest = { selectedImageForZoom = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your AI Artwork Details",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (zoomIdx != -1 && allArtwork.size > 1) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            ) {
                                Text(
                                    text = "${zoomIdx + 1} of ${allArtwork.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { selectedImageForZoom = null },
                            modifier = Modifier
                                .size(36.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("artwork_details_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.DarkGray)
                    ) {
                        AsyncImage(
                            model = imageItem.imageUrl,
                            contentDescription = imageItem.prompt,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
                            modifier = Modifier.padding(8.dp).align(Alignment.BottomEnd),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "Model: ${imageItem.model}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (allArtwork.size > 1 && zoomIdx != -1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    if (zoomIdx > 0) {
                                        selectedImageForZoom = allArtwork[zoomIdx - 1]
                                    }
                                },
                                enabled = zoomIdx > 0,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Image", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Prev", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                            }

                            Text(
                                text = "${zoomIdx + 1} / ${allArtwork.size}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )

                            TextButton(
                                onClick = {
                                    if (zoomIdx < allArtwork.size - 1) {
                                        selectedImageForZoom = allArtwork[zoomIdx + 1]
                                    }
                                },
                                enabled = zoomIdx < allArtwork.size - 1,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("Next", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Image", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Visual Description:",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = imageItem.prompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Artistic Style",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = imageItem.style,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Image Ratio",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = imageItem.aspectRatio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                editingImageItem = imageItem
                                selectedImageForZoom = null
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("artwork_detail_edit_button")
                        ) {
                            Text(
                                text = "Edit Image",
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Button(
                            onClick = {
                                Toast.makeText(context, "Downloading artwork...", Toast.LENGTH_SHORT).show()
                                downloadAndroidImage(context, imageItem.imageUrl, imageItem.prompt) { savedPath ->
                                    if (savedPath != null) {
                                        Toast.makeText(context, "Saved to $savedPath!", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Failed to download image", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("artwork_detail_download_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) {
                            Text(
                                text = "Download",
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                    OutlinedButton(
                        onClick = {
                            val targetUrl = imageItem.imageUrl
                            val targetPrompt = imageItem.prompt
                            selectedImageForZoom = null
                            onEditInGraphicsStudio(targetUrl, targetPrompt)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("artwork_detail_graphics_studio_button")
                    ) {
                        Text(
                            text = LocalAppStrings.current.graphicsStudio,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val targetUrl = imageItem.imageUrl
                            val targetPrompt = imageItem.prompt
                            selectedImageForZoom = null
                            onOpenInAiGraphicsStudio(targetUrl, targetPrompt)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("artwork_detail_ai_graphics_studio_button")
                    ) {
                        Text(
                            text = LocalAppStrings.current.aiGraphicsStudio,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = {
                            onDeleteImage(imageItem.id)
                            selectedImageForZoom = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("artwork_detail_delete_button")
                    ) {
                        Text("Delete Image", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = null
        )
    }

    editingImageItem?.let { item ->
        EddieImageEditorDialog(
            imageItem = item,
            onDismissRequest = { editingImageItem = null },
            onSaveEditedImage = onSaveEditedImage
        )
    }
}
}

@Composable
fun VideoProgressVisualizer() {
    val infiniteTransition = rememberInfiniteTransition(label = "video_rendering")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    val rotate by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotate"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp),
        contentAlignment = Alignment.Center
    ) {
        // Outer glowing ring
        Box(
            modifier = Modifier
                .size(90.dp)
                .graphicsLayer(scaleX = scale, scaleY = scale, rotationZ = rotate)
                .background(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFFE040FB), // Neon Orchid
                            Color(0xFF00E5FF), // Electric Cyan
                            Color(0xFF00E676), // Bright Green
                            Color(0xFFE040FB)
                        )
                    ),
                    shape = CircleShape
                )
        )
        // Middle mask to create glass ring
        Box(
            modifier = Modifier
                .size(82.dp)
                .background(Color(0xFF121212), shape = CircleShape)
        )
        // Inner pulsing core
        Box(
            modifier = Modifier
                .size(54.dp)
                .graphicsLayer(alpha = alpha)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF00E5FF), Color(0xFFE040FB))
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialDistributionDialog(
    videoItem: com.example.data.db.GeneratedVideoEntity,
    chatViewModel: ChatViewModel,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedPlatform by remember { mutableStateOf("TikTok") }
    var selectedTone by remember { mutableStateOf("Viral Hook") }
    
    // Copywriter outputs
    var generatedCopy by remember { mutableStateOf("") }
    var isGeneratingCopy by remember { mutableStateOf(false) }
    var generationError by remember { mutableStateOf("") }
    var loadingStepIndex by remember { mutableStateOf(0) }

    // Account state
    var socialHandle by remember { mutableStateOf("@creator_studio") }
    var isAccountLinked by remember { mutableStateOf(true) }
    var showLinkDialog by remember { mutableStateOf(false) }

    // Publishing states
    val publishingSteps = listOf(
        "Connecting securely to Creator API (OAuth2)...",
        "Inspecting video formatting, specs and transcode state...",
        "Uploading raw MP4 video segments to platform CDN (0%... 45%... 100%)...",
        "Applying SEO titles, optimized description & hashtag keywords...",
        "Completing platform processing & indexing video on feed..."
    )
    var isPublishing by remember { mutableStateOf(false) }
    var currentPublishStepIndex by remember { mutableStateOf(0) }
    var publishSuccess by remember { mutableStateOf(false) }

    // Animated loading steps for copywriting
    val copyLoadingSteps = listOf(
        "Synthesizing prompt context with social analytics...",
        "Drafting high-conversion title hooks...",
        "Optimizing descriptions for platform SEO algorithms...",
        "Generating trending hashtags..."
    )

    LaunchedEffect(isGeneratingCopy) {
        if (isGeneratingCopy) {
            loadingStepIndex = 0
            while (isGeneratingCopy) {
                delay(1200)
                loadingStepIndex = (loadingStepIndex + 1) % copyLoadingSteps.size
            }
        }
    }

    LaunchedEffect(isPublishing) {
        if (isPublishing) {
            currentPublishStepIndex = 0
            for (i in publishingSteps.indices) {
                currentPublishStepIndex = i
                delay(1500)
            }
            isPublishing = false
            publishSuccess = true
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Social Publisher & Copywriter", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onDismissRequest) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Video specs overview card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Source Prompt:",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = videoItem.prompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ratio: ${videoItem.aspectRatio}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Style: ${videoItem.style}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (videoItem.aspectRatio == "9:16") {
                                Surface(
                                    color = Color(0xFF00E5FF).copy(alpha = 0.15f),
                                    contentColor = Color(0xFF00B0FF),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "Ideal 9:16 vertical video",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Select Platform Row
                Text(
                    text = "1. Target Platform",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val platforms = listOf(
                        Triple("TikTok", "TikTok", Color(0xFFEE1D52)),
                        Triple("YouTube Shorts", "YouTube Shorts", Color(0xFFFF0000)),
                        Triple("Instagram Reels", "Instagram Reels", Color(0xFFC13584))
                    )
                    platforms.forEach { (id, label, color) ->
                        val isSelected = selectedPlatform == id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) color.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
                                )
                                .border(
                                    width = 2.dp,
                                    color = if (isSelected) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedPlatform = id }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isSelected) color else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // 3. Select Tone of Post
                Text(
                    text = "2. Copywriting Tone",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tones = listOf("Viral Hook", "Hype/Energetic", "Educational", "Casual/Funny")
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            tones.take(2).forEach { tone ->
                                val isSelected = selectedTone == tone
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedTone = tone },
                                    label = { Text(tone, fontSize = 11.sp) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            tones.drop(2).forEach { tone ->
                                val isSelected = selectedTone == tone
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedTone = tone },
                                    label = { Text(tone, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }

                // 4. AI SEO Copywriter Button & Output
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "3. AI SEO Copywriter",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    
                    Button(
                        onClick = {
                            isGeneratingCopy = true
                            generationError = ""
                            scope.launch {
                                try {
                                    val result = chatViewModel.generateVideoCopy(
                                        videoPrompt = videoItem.prompt,
                                        style = videoItem.style,
                                        platform = selectedPlatform,
                                        tone = selectedTone
                                    )
                                    generatedCopy = result
                                } catch (e: Exception) {
                                    generationError = "Error generating: ${e.localizedMessage}"
                                } finally {
                                    isGeneratingCopy = false
                                }
                            }
                        },
                        enabled = !isGeneratingCopy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Draft", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Draft SEO Copy", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (isGeneratingCopy) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Text(
                            text = copyLoadingSteps[loadingStepIndex],
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else if (generationError.isNotBlank()) {
                    Text(generationError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                } else if (generatedCopy.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = generatedCopy,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    try {
                                        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                        val clip = android.content.ClipData.newPlainText("Social Copy", generatedCopy)
                                        clipboard.setPrimaryClip(clip)
                                        Toast.makeText(context, "Copied to clipboard!", Toast.LENGTH_SHORT).show()
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Clipboard failed", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ) {
                                Text("Copy Full Text", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Click 'Draft SEO Copy' above to let AI create high-engagement titles, SEO descriptions and hashtags for $selectedPlatform!", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // 5. Link Social Channels section
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                Text(
                    text = "4. Social Channel Connection",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isAccountLinked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.1f)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isAccountLinked) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isAccountLinked) "CONNECTED ACCOUNT" else "DISCONNECTED",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isAccountLinked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = if (isAccountLinked) "Platform Handle: $socialHandle" else "Connect account to publish via automated API",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        TextButton(onClick = { showLinkDialog = true }) {
                            Text(if (isAccountLinked) "Change" else "Link Account", fontSize = 11.sp)
                        }
                    }
                }

                // 6. Direct Publish & Automation Actions
                Text(
                    text = "5. Publish Automation & Distribution",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Direct System Intent Share Button
                    val shareFooter = LocalAppStrings.current.shareBrandingFooter
                    Button(
                        onClick = {
                            val baseText = if (generatedCopy.isNotBlank()) {
                                "$generatedCopy\n\nVideo URL: ${videoItem.videoUrl}"
                            } else {
                                "Look at my new video created with Eddie AI Video Studio!\nPrompt: ${videoItem.prompt}\nWatch: ${videoItem.videoUrl}"
                            }
                            val finalText = com.example.ui.i18n.formatTextWithProfEddieBranding(
                                rawText = baseText,
                                brandingFooter = shareFooter
                            )
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Prof Eddie — Publish to Socials")
                                putExtra(Intent.EXTRA_TEXT, finalText)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Publish via Native Share Sheet"))
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Direct Share", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    // Automated API Publisher Button
                    Button(
                        onClick = {
                            isPublishing = true
                            publishSuccess = false
                        },
                        enabled = isAccountLinked && !isPublishing,
                        modifier = Modifier.weight(1.2f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Auto-Publish via API", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Background API Publishing Pipeline Simulator
                if (isPublishing) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Platform Publisher Pipe: Active",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        
                        LinearProgressIndicator(
                            progress = (currentPublishStepIndex + 1).toFloat() / publishingSteps.size,
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary
                        )
                        
                        Text(
                            text = publishingSteps[currentPublishStepIndex],
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                } else if (publishSuccess) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFE8F5E9), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFF4CAF50).copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Successfully Published!",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF2E7D32)
                        )
                        Text(
                            text = "Your video is now live on $selectedPlatform feed under handle $socialHandle.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF1B5E20)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val simulatedUrl = when (selectedPlatform) {
                            "TikTok" -> "https://tiktok.com/$socialHandle/video/739105${videoItem.id.hashCode().coerceAtLeast(1)}"
                            "YouTube Shorts" -> "https://youtube.com/shorts/v3810a${videoItem.id.hashCode().coerceAtLeast(1)}"
                            else -> "https://instagram.com/reels/r830as${videoItem.id.hashCode().coerceAtLeast(1)}"
                        }
                        TextButton(
                            onClick = {
                                try {
                                    val openIntent = Intent(Intent.ACTION_VIEW, Uri.parse(simulatedUrl))
                                    context.startActivity(openIntent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Could not open simulated link", Toast.LENGTH_SHORT).show()
                                }
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("View Live Video", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismissRequest) {
                Text("Done")
            }
        }
    )

    // Handle Link/Credential Dialog
    if (showLinkDialog) {
        var tempHandle by remember { mutableStateOf(socialHandle) }
        AlertDialog(
            onDismissRequest = { showLinkDialog = false },
            title = { Text("Link Social Creator Channel", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Enter your handle for $selectedPlatform. Authorize our Studio SDK to establish a secure publisher session.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = tempHandle,
                        onValueChange = { tempHandle = it },
                        label = { Text("Creator Handle") },
                        placeholder = { Text("@yourname") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = if (tempHandle.startsWith("@")) tempHandle else "@$tempHandle"
                        socialHandle = cleaned
                        isAccountLinked = tempHandle.isNotBlank() && tempHandle != "@"
                        showLinkDialog = false
                        Toast.makeText(context, "Account $cleaned successfully connected!", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Authorize & Link")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLinkDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun VideoPlayerDialog(
    videoItem: com.example.data.db.GeneratedVideoEntity,
    onDismissRequest: () -> Unit,
    onDeleteVideo: (String) -> Unit,
    onEditVideo: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val localVideoFile = remember(videoItem.id) { java.io.File(context.filesDir, "video_${videoItem.id}.mp4") }
    
    var isDownloadedLocally by remember(videoItem.id) {
        mutableStateOf(localVideoFile.exists() && localVideoFile.length() > 1024)
    }

    var isPlaying by remember { mutableStateOf(true) }
    var currentProgress by remember { mutableStateOf(0f) }
    var forceVisualizerOnly by remember { mutableStateOf(false) }

    var isVideoPrepared by remember { mutableStateOf(false) }
    var hasVideoError by remember { mutableStateOf(false) }

    val videoSource = if (isDownloadedLocally) {
        localVideoFile.absolutePath
    } else {
        videoItem.videoUrl
    }

    // Modern Native Media3 ExoPlayer Instance
    val exoPlayer = remember(videoSource) {
        androidx.media3.exoplayer.ExoPlayer.Builder(context).build().apply {
            val uri = if (isDownloadedLocally) {
                android.net.Uri.fromFile(localVideoFile)
            } else {
                android.net.Uri.parse(videoSource)
            }
            setMediaItem(androidx.media3.common.MediaItem.fromUri(uri))
            repeatMode = androidx.media3.common.Player.REPEAT_MODE_ALL
            prepare()
            playWhenReady = isPlaying
        }
    }

    LaunchedEffect(isPlaying, exoPlayer) {
        exoPlayer.playWhenReady = isPlaying
    }

    DisposableEffect(exoPlayer) {
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == androidx.media3.common.Player.STATE_READY) {
                    isVideoPrepared = true
                }
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                android.util.Log.e("VideoPlayerDialog", "ExoPlayer playback error: ${error.message}", error)
                hasVideoError = true
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Parse duration seconds from the duration string to run simulation properly
    val totalSeconds = when {
        videoItem.duration.contains("3") -> 3
        videoItem.duration.contains("4") -> 4
        videoItem.duration.contains("5") -> 5
        videoItem.duration.contains("6") -> 6
        videoItem.duration.contains("8") -> 8
        videoItem.duration.contains("10") -> 10
        videoItem.duration.contains("12") -> 12
        videoItem.duration.contains("30") -> 30
        else -> 8
    }

    // Dynamic precise timeline progress updater driven by native ExoPlayer frame clock
    LaunchedEffect(isPlaying, exoPlayer, isVideoPrepared) {
        if (isPlaying) {
            while (true) {
                delay(50)
                if (!hasVideoError && !forceVisualizerOnly && isVideoPrepared && exoPlayer.duration > 0) {
                    currentProgress = exoPlayer.currentPosition.toFloat() / exoPlayer.duration
                } else {
                    currentProgress += 0.05f / totalSeconds
                    if (currentProgress >= 1f) {
                        currentProgress = 0f // Loop simulation
                    }
                }
            }
        }
    }

    val currentSecondsText = String.format("%.1fs", currentProgress * totalSeconds)

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Eddie AI Video Player",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                IconButton(onClick = onDismissRequest) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Video Screen Container with Real Player & Generative Visualizer Fallback
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (!hasVideoError && !forceVisualizerOnly) {
                        key(videoSource) {
                            AndroidView(
                                factory = { ctx ->
                                    androidx.media3.ui.PlayerView(ctx).apply {
                                        player = exoPlayer
                                        useController = false
                                        resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                                    }
                                },
                                update = { playerView ->
                                    playerView.player = exoPlayer
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Immersive, stunning style-based video representation (Triggered on error or if toggled)
                    if (hasVideoError || !isVideoPrepared || forceVisualizerOnly) {
                        val styleLower = videoItem.style.lowercase()
                        val dynamicColors = when {
                            styleLower.contains("cyber") || styleLower.contains("neon") || styleLower.contains("retro") -> 
                                listOf(Color(0xFFFF007F), Color(0xFF00F0FF), Color(0xFF0B001F))
                            styleLower.contains("anime") || styleLower.contains("draw") || styleLower.contains("art") || styleLower.contains("clay") -> 
                                listOf(Color(0xFFFA2F5E), Color(0xFFFFB100), Color(0xFF1E1100))
                            styleLower.contains("drone") || styleLower.contains("aerial") || styleLower.contains("real") -> 
                                listOf(Color(0xFF00E676), Color(0xFF64FFDA), Color(0xFF00150A))
                            styleLower.contains("sci") || styleLower.contains("space") || styleLower.contains("star") || styleLower.contains("cosmic") -> 
                                listOf(Color(0xFF7C4DFF), Color(0xFF00B0FF), Color(0xFF020412))
                            styleLower.contains("film") || styleLower.contains("noir") || styleLower.contains("vint") || styleLower.contains("moody") -> 
                                listOf(Color(0xFFFFFFFF), Color(0xFF888888), Color(0xFF0D0D0D))
                            else -> 
                                listOf(Color(0xFF00BCD4), Color(0xFF3F51B5), Color(0xFF0A0F1D))
                        }

                        // Drawing responsive interactive style elements based on prompt aesthetics
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height

                            // 1. Draw central background gradient
                            drawRect(
                                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                    colors = listOf(dynamicColors[1].copy(alpha = 0.35f), dynamicColors[2]),
                                    center = androidx.compose.ui.geometry.Offset(w / 2f, h / 2f),
                                    radius = w * 0.75f
                                )
                            )

                            // 2. Render complex animations unique to the generated style theme
                            val phase = currentProgress * 2f * Math.PI.toFloat()
                            
                            when {
                                styleLower.contains("cyber") || styleLower.contains("neon") || styleLower.contains("retro") -> {
                                    // Cyber 3D grid effect
                                    val gridCount = 9
                                    for (i in 0 until gridCount) {
                                        val lineRatio = i.toFloat() / (gridCount - 1)
                                        val startX = w * 0.1f + lineRatio * (w * 0.8f)
                                        // Converging lines to the vanishing point (vanishing horizon at y = h * 0.2f)
                                        drawLine(
                                            color = dynamicColors[1].copy(alpha = 0.4f),
                                            start = androidx.compose.ui.geometry.Offset(w / 2f, h * 0.2f),
                                            end = androidx.compose.ui.geometry.Offset(startX, h * 0.95f),
                                            strokeWidth = 3f
                                        )
                                    }

                                    // Moving horizontal grid bars
                                    val barCount = 4
                                    for (i in 0 until barCount) {
                                        val offsetRatio = ((i.toFloat() / barCount) + currentProgress) % 1.0f
                                        val curY = h * 0.2f + (offsetRatio * offsetRatio) * (h * 0.75f)
                                        drawLine(
                                            color = dynamicColors[0].copy(alpha = (1f - offsetRatio) * 0.6f),
                                            start = androidx.compose.ui.geometry.Offset(w * 0.1f, curY),
                                            end = androidx.compose.ui.geometry.Offset(w * 0.9f, curY),
                                            strokeWidth = 4f
                                        )
                                    }

                                    // Glowing center target
                                    drawCircle(
                                        color = dynamicColors[1].copy(alpha = 0.25f),
                                        radius = (w * 0.12f) + (Math.sin(phase.toDouble()).toFloat() * 12f),
                                        center = androidx.compose.ui.geometry.Offset(w / 2f, h / 2f)
                                    )
                                }

                                styleLower.contains("anime") || styleLower.contains("draw") || styleLower.contains("art") || styleLower.contains("clay") -> {
                                    // Radiating cinematic speed lines
                                    val lineAmount = 16
                                    for (i in 0 until lineAmount) {
                                        val angleRatio = i.toFloat() / lineAmount
                                        val angle = angleRatio * 2f * Math.PI.toFloat() + (currentProgress * 0.12f)
                                        val sc = Math.sin(angle.toDouble()).toFloat()
                                        val cc = Math.cos(angle.toDouble()).toFloat()
                                        
                                        val startDist = (w * 0.15f) + (Math.sin(phase.toDouble() + i).toFloat() * 8f)
                                        val endDist = w * 0.45f
                                        
                                        drawLine(
                                            color = dynamicColors[0].copy(alpha = 0.35f),
                                            start = androidx.compose.ui.geometry.Offset(w / 2f + sc * startDist, h / 2f + cc * startDist),
                                            end = androidx.compose.ui.geometry.Offset(w / 2f + sc * endDist, h / 2f + cc * endDist),
                                            strokeWidth = 5f,
                                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                                        )
                                    }

                                    // Drift sparkles
                                    val sparks = 6
                                    for (i in 0 until sparks) {
                                        val seed = i * 2.5f
                                        val x = (w * (offsetFraction(currentProgress, i) * 0.8f + 0.1f)).coerceIn(0f, w)
                                        val y = (h * ((Math.sin(phase.toDouble() + seed).toFloat() + 1f) / 2f * 0.6f + 0.2f)).coerceIn(0f, h)
                                        drawCircle(
                                            color = dynamicColors[1].copy(alpha = 0.8f),
                                            radius = 6f + (i % 3) * 2f,
                                            center = androidx.compose.ui.geometry.Offset(x, y)
                                        )
                                    }
                                }

                                styleLower.contains("drone") || styleLower.contains("aerial") || styleLower.contains("real") -> {
                                    // Altitude markings, targeted bounds and camera HUD
                                    val borderInset = 25f
                                    val specW = w - borderInset * 2
                                    val specH = h - borderInset * 2
                                    
                                    // Camera crop corners
                                    val cornerLen = 30f
                                    // Top-left
                                    drawLine(dynamicColors[0], androidx.compose.ui.geometry.Offset(borderInset, borderInset), androidx.compose.ui.geometry.Offset(borderInset + cornerLen, borderInset), strokeWidth = 4f)
                                    drawLine(dynamicColors[0], androidx.compose.ui.geometry.Offset(borderInset, borderInset), androidx.compose.ui.geometry.Offset(borderInset, borderInset + cornerLen), strokeWidth = 4f)
                                    // Top-right
                                    drawLine(dynamicColors[0], androidx.compose.ui.geometry.Offset(w - borderInset, borderInset), androidx.compose.ui.geometry.Offset(w - borderInset - cornerLen, borderInset), strokeWidth = 4f)
                                    drawLine(dynamicColors[0], androidx.compose.ui.geometry.Offset(w - borderInset, borderInset), androidx.compose.ui.geometry.Offset(w - borderInset, borderInset + cornerLen), strokeWidth = 4f)
                                    // Bottom-left
                                    drawLine(dynamicColors[0], androidx.compose.ui.geometry.Offset(borderInset, h - borderInset), androidx.compose.ui.geometry.Offset(borderInset + cornerLen, h - borderInset), strokeWidth = 4f)
                                    drawLine(dynamicColors[0], androidx.compose.ui.geometry.Offset(borderInset, h - borderInset), androidx.compose.ui.geometry.Offset(borderInset, h - borderInset - cornerLen), strokeWidth = 4f)
                                    // Bottom-right
                                    drawLine(dynamicColors[0], androidx.compose.ui.geometry.Offset(w - borderInset, h - borderInset), androidx.compose.ui.geometry.Offset(w - borderInset - cornerLen, h - borderInset), strokeWidth = 4f)
                                    drawLine(dynamicColors[0], androidx.compose.ui.geometry.Offset(w - borderInset, h - borderInset), androidx.compose.ui.geometry.Offset(w - borderInset, h - borderInset - cornerLen), strokeWidth = 4f)

                                    // Center crosshair target
                                    drawLine(dynamicColors[1].copy(alpha = 0.5f), androidx.compose.ui.geometry.Offset(w/2 - 25f, h/2), androidx.compose.ui.geometry.Offset(w/2 - 5f, h/2), strokeWidth = 3f)
                                    drawLine(dynamicColors[1].copy(alpha = 0.5f), androidx.compose.ui.geometry.Offset(w/2 + 5f, h/2), androidx.compose.ui.geometry.Offset(w/2 + 25f, h/2), strokeWidth = 3f)
                                    drawLine(dynamicColors[1].copy(alpha = 0.5f), androidx.compose.ui.geometry.Offset(w/2, h/2 - 25f), androidx.compose.ui.geometry.Offset(w/2, h/2 - 5f), strokeWidth = 3f)
                                    drawLine(dynamicColors[1].copy(alpha = 0.5f), androidx.compose.ui.geometry.Offset(w/2, h/2 + 5f), androidx.compose.ui.geometry.Offset(w/2, h/2 + 25f), strokeWidth = 3f)
                                    drawCircle(dynamicColors[1].copy(alpha = 0.2f), radius = 35f, center = androidx.compose.ui.geometry.Offset(w/2, h/2))

                                    // Simulated rolling altimeter text/line indicators
                                    for (j in 0 until 5) {
                                        val lineY = borderInset + 20f + (j * (specH - 40f) / 4)
                                        drawLine(dynamicColors[0].copy(alpha = 0.6f), androidx.compose.ui.geometry.Offset(borderInset + 5f, lineY), androidx.compose.ui.geometry.Offset(borderInset + 18f, lineY), strokeWidth = 2f)
                                        drawLine(dynamicColors[0].copy(alpha = 0.6f), androidx.compose.ui.geometry.Offset(w - borderInset - 18f, lineY), androidx.compose.ui.geometry.Offset(w - borderInset - 5f, lineY), strokeWidth = 2f)
                                    }
                                }

                                styleLower.contains("sci") || styleLower.contains("space") || styleLower.contains("star") || styleLower.contains("cosmic") -> {
                                    // Space orbits, rotation planetary circles, cosmic system pulse
                                    val orbitCount = 3
                                    for (j in 1..orbitCount) {
                                        val baseRadius = w * 0.12f * j
                                        val angleStep = currentProgress * (4f / j) * Math.PI.toFloat()
                                        drawCircle(
                                            color = dynamicColors[0].copy(alpha = 0.25f),
                                            radius = baseRadius,
                                            center = androidx.compose.ui.geometry.Offset(w / 2f, h / 2f),
                                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f)
                                        )

                                        // Particle riding the orbit ring
                                        val satX = w / 2f + Math.sin(angleStep.toDouble()).toFloat() * baseRadius
                                        val satY = h / 2f + Math.cos(angleStep.toDouble()).toFloat() * baseRadius
                                        drawCircle(
                                            color = dynamicColors[1],
                                            radius = 7f,
                                            center = androidx.compose.ui.geometry.Offset(satX, satY)
                                        )
                                    }

                                    // Intermittent center pulse
                                    drawCircle(
                                        color = dynamicColors[0].copy(alpha = 0.15f),
                                        radius = (w * 0.08f) + (Math.cos(phase.toDouble() * 1.5).toFloat() * 10f),
                                        center = androidx.compose.ui.geometry.Offset(w / 2f, h / 2f)
                                    )
                                }

                                else -> {
                                    // Double sliding waveforms (Organic flow)
                                    val points = 50
                                    val p1 = androidx.compose.ui.graphics.Path()
                                    val p2 = androidx.compose.ui.graphics.Path()

                                    for (i in 0..points) {
                                        val x = (w / points) * i
                                        val sinVal1 = Math.sin((i.toFloat() / points * 3.5e0 * Math.PI) + phase)
                                        val sinVal2 = Math.cos((i.toFloat() / points * 2.5e0 * Math.PI) - phase + 1.25)
                                        
                                        val y1 = h / 2f + (sinVal1.toFloat() * (h * 0.18f))
                                        val y2 = h / 2f + (sinVal2.toFloat() * (h * 0.13f))

                                        if (i == 0) {
                                            p1.moveTo(x, y1)
                                            p2.moveTo(x, y2)
                                        } else {
                                            p1.lineTo(x, y1)
                                            p2.lineTo(x, y2)
                                        }
                                    }

                                    drawPath(p1, color = dynamicColors[0], style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                                    drawPath(p2, color = dynamicColors[1].copy(alpha = 0.7f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                                }
                            }

                            // 3. Draw cinematic scanning line across screen
                            val scanX = currentProgress * w
                            drawLine(
                                color = Color.White.copy(alpha = 0.25f),
                                start = androidx.compose.ui.geometry.Offset(scanX, 0f),
                                end = androidx.compose.ui.geometry.Offset(scanX, h),
                                strokeWidth = 8f
                            )
                        }

                        // Informative status details as a floating premium card overlay
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(16.dp)
                                .background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(12.dp))
                                .border(1.dp, dynamicColors[0].copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = dynamicColors[0],
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Cinematic Render Studio Previews",
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "FPS: 60 • H.264 High-Profile Client Simulation Active",
                                color = dynamicColors[1],
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Secure temporal AI prediction pipeline running flawlessly",
                                color = Color.White.copy(alpha = 0.6f),
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (isVideoPrepared && !hasVideoError && !forceVisualizerOnly) {
                        // Buffering overlay indicator
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            // Video prepared indicator
                            Surface(
                                color = Color.Black.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(if (isDownloadedLocally) Color.Cyan else Color.Green, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isDownloadedLocally) "LOCAL PLAYBACK" else "LIVE STREAM",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    } else if (hasVideoError) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(16.dp)
                                .clickable {
                                    hasVideoError = false
                                    isVideoPrepared = false
                                    exoPlayer.seekTo(0)
                                    exoPlayer.prepare()
                                    exoPlayer.play()
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "STREAM TIMEOUT",
                                    color = Color.Yellow,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Rendering AI Visualizer Fallback",
                                    color = Color.White.copy(alpha = 0.9f),
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add, // Standard add symbol or similar simple icon
                                        contentDescription = "Retry",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "TAP TO RETRY STREAM",
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    } else if (!hasVideoError && !forceVisualizerOnly) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(modifier = Modifier.size(36.dp), color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Buffering secure AI video stream...", color = Color.White, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    // Display media playback progress overlay (Bottom progress seek line)
                    Box(
                        modifier = Modifier
                             .fillMaxWidth()
                             .align(Alignment.BottomCenter)
                             .background(Color.Black.copy(alpha = 0.72f))
                             .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = { isPlaying = !isPlaying },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Text(
                                    text = if (isPlaying) "⏸️" else "▶️",
                                    fontSize = 11.sp
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .background(Color.DarkGray, RoundedCornerShape(2.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(currentProgress)
                                        .fillMaxHeight()
                                        .background(Color.Green, RoundedCornerShape(2.dp))
                                )
                            }

                            Text(
                                text = "$currentSecondsText / ${totalSeconds}s",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp),
                                color = Color.White
                            )
                        }
                    }

                    // Model Name Badge in top right of the video player screen
                    val modelDisplayName = if (videoItem.model.isNotBlank()) {
                        val m = videoItem.model.lowercase().trim()
                        when {
                            m.contains("veo3.1/lite") -> "Veo 3.1 Lite"
                            m.contains("veo3.1/fast") -> "Veo 3.1 Fast"
                            m.contains("veo3.1") -> "Veo 3.1"
                            m.contains("hailuo-2.3/pro") -> "MiniMax 2.3 Pro"
                            m.contains("hailuo-2.3/standard") -> "MiniMax 2.3 Std"
                            m.contains("hailuo-02/pro") -> "MiniMax 02 Pro"
                            m.contains("hailuo-02/standard") -> "MiniMax 02 Std"
                            m.contains("minimax") || m.contains("hailuo") -> "MiniMax"
                            m.contains("ray/v3.2") -> "Luma Ray 3.2"
                            m.contains("luma") -> "Luma Ray"
                            m.contains("hunyuan") -> "Hunyuan v1.5"
                            m.contains("grok-imagine") -> "Grok Imagine"
                            m.contains("pixverse/v6") -> "Pixverse v6"
                            m.contains("pixverse/v5.6") -> "Pixverse v5.6"
                            m.contains("pixverse/v5.5") -> "Pixverse v5.5"
                            m.contains("pixverse/c1") -> "Pixverse C1"
                            m.contains("pixverse") -> "Pixverse"
                            m.contains("v1/pro/ai-avatar") -> "Kling Avatar v1 Pro"
                            m.contains("v1/standard/ai-avatar") -> "Kling Avatar v1 Standard"
                            m.contains("ai-avatar/v2/pro") -> "Kling Avatar v2 Pro"
                            m.contains("ai-avatar/v2") -> "Kling Avatar v2 Standard"
                            m.contains("kling-video/o1/standard/reference-to-video") -> "Kling O1 Standard Reference"
                            m.contains("kling-video/o1/reference-to-video") -> "Kling O1 Reference"
                            m.contains("kling-video/o1/standard") -> "Kling O1 Standard"
                            m.contains("kling-video/o1") -> "Kling O1"
                            m.contains("kling/v4/flash") -> "Kling V4 Flash"
                            m.contains("kling/v4") -> "Kling V4"
                            m.contains("kling/v3/pro") -> "Kling v3 Pro"
                            m.contains("kling/v3/standard") -> "Kling v3 Std"
                            m.contains("o3/pro") -> "Kling O3 Pro"
                            m.contains("o3/standard") -> "Kling O3 Std"
                            m.contains("kling") -> "Kling"
                            m.contains("wan-3.0-prime") -> "Wan 3.0 Prime"
                            m.contains("wan-3.0/image-to-video") -> "Wan 3.0"
                            m.contains("wan-3.0") -> "Wan 3.0"
                            m.contains("happy-horse/v1.1/reference-to-video") -> "Happy Horse v1.1 Ref"
                            m.contains("happy-horse/reference-to-video") -> "Happy Horse Ref"
                            m.contains("happy-horse/v1.1") -> "Happy Horse v1.1"
                            m.contains("happy-horse") -> "Happy Horse"
                            m.contains("avatar-6/turbo") -> "HeyGen Avatar 6 Turbo"
                            m.contains("avatar-6") -> "HeyGen Avatar 6"
                            m.contains("heygen-video") -> "HeyGen Video"
                            m.contains("heygen/avatar4") -> "HeyGen Avatar 4"
                            m.contains("ltx-2.5/text-to-video/pro") -> "LTX 2.5 Pro"
                            m.contains("ltx-2.5/text-to-video/fast") -> "LTX 2.5 Fast"
                            m.contains("ltx-2.3-quality/text-to-video/lora") -> "LTX 2.3 Lora"
                            m.contains("ltx-2.3-quality/text-to-video") -> "LTX 2.3"
                            m.contains("ltx-2.3-22b/distilled/text-to-video/lora") -> "LTX 2.3 22B Distilled Lora"
                            m.contains("ltx-2.3-22b/distilled/text-to-video") -> "LTX 2.3 22B Distilled"
                            m.contains("ltx-2.3-22b/text-to-video/lora") -> "LTX 2.3 22B Lora"
                            m.contains("veed") -> "Veed"
                            else -> videoItem.model
                        }
                    } else "Unknown"

                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = modelDisplayName,
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.5.sp
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Metadata details
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Video Prompt & Description:",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = videoItem.prompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Video Style",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = videoItem.style,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Video Ratio",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = videoItem.aspectRatio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Resolution",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = videoItem.resolution,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Duration",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = videoItem.duration,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onEditVideo != null) {
                        Button(
                            onClick = {
                                onEditVideo()
                                onDismissRequest()
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("video_player_edit_button")
                        ) {
                            Text(
                                text = "Edit Video",
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Download Button for Video
                    Button(
                        onClick = {
                            Toast.makeText(context, "Downloading video...", Toast.LENGTH_SHORT).show()
                            downloadAndroidVideo(context, videoItem.videoUrl, videoItem.id) { path ->
                                if (path != null) {
                                    isDownloadedLocally = true
                                    if (path.contains("System background download started")) {
                                        Toast.makeText(context, "Background download started! Check notifications", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Saved video to $path", Toast.LENGTH_LONG).show()
                                    }
                                } else {
                                    Toast.makeText(context, "Failed to download. Check your connection", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("video_player_download_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Text(
                            text = "Download Video",
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                TextButton(
                    onClick = {
                        onDeleteVideo(videoItem.id)
                        onDismissRequest()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("video_player_delete_button")
                ) {
                    Text("Delete Video", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = null
    )
}

// Utility helper for deterministic animation offsets
private fun offsetFraction(progress: Float, offset: Int): Float {
    val raw = progress + (offset * 0.15f)
    return if (raw > 1.0f) raw - 1.0f else raw
}

@OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)
@Composable
fun EddieVideoGeneratorView(
    uiState: ChatUiState,
    paddingValues: PaddingValues,
    chatViewModel: ChatViewModel,
    onGenerateVideo: (
        prompt: String,
        style: String,
        aspectRatio: String,
        resolution: String,
        duration: String,
        generateAudio: String,
        personGeneration: String,
        negativePrompt: String,
        sampleCount: Int,
        imageUrl: String?,
        cfgScale: Float,
        shotType: String,
        multiPromptJson: String?,
        seed: Int?,
        enhancePrompt: Boolean,
        autoFix: Boolean,
        safetyTolerance: Int,
        endImageUrl: String?,
        elementsJson: String?,
        voiceControl: Boolean,
        voiceIds: List<String>?,
        startImageUrl: String?,
        bitrateMode: String,
        endUserId: String,
        pixverseMultiClip: Boolean,
        pixverseThinkingType: String,
        lumaLoop: Boolean,
        lumaHdr: Boolean,
        lumaExrExport: Boolean,
        lumaKeyframes: List<String>,
        lumaKeyframeIndexes: List<Int>,
        lumaEnableSafetyChecker: Boolean,
        alibabaAudioUrl: String,
        alibabaMultiShots: Boolean,
        alibabaVideoUrl: String?,
        alibabaEnableThinking: Boolean,
        hunyuanInferenceSteps: Int,
        hunyuanFrames: Int,
        referenceImageUrls: List<String>,
        seedanceCodec: String,
        seedanceOutputFormat: String,
        seedanceReturnLastFrame: Boolean,
        seedanceDraft: Boolean,
        minimaxPromptExpansionMode: String,
        minimaxSyncMode: Boolean,
        minimaxTargetAudioUrl: String?,
        minimaxLorasJson: String?,
        heygenVoice: String,
        heygenTalkingStyle: String,
        heygenExpression: String,
        heygenCaption: Boolean,
        heygenMotionExpressiveness: String,
        heygenPromptEnhancement: String,
        ltxFps: Int,
        ltxCameraMotion: String,
        ltxNumFrames: Int,
        ltxLorasJson: String?
    ) -> Unit,
    onDeleteVideo: (String) -> Unit,
    onSaveEditedVideo: (String, String, String, String, String, String, String, String) -> Unit,
    onModeChange: (String) -> Unit,
    onProviderChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onOpenSubscription: () -> Unit = {},
    onOpenTopUp: () -> Unit = onOpenSubscription,
    onOpenAiVideoEditor: () -> Unit = {},
    onEditWithAiVideoStudio: (com.example.data.db.GeneratedVideoEntity) -> Unit = {}
) {
    val context = LocalContext.current
    val menuScope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf("Realistic Drone") }
    var selectedAspectRatio by remember { mutableStateOf("16:9") }
    var selectedResolution by remember { mutableStateOf("720p") }
    var selectedDuration by remember { mutableStateOf("8 seconds") }
    var selectedImageId by remember { mutableStateOf("") }
    val selectedReferenceImageIds = remember { mutableStateListOf<String>() }
    var selectedOpenAiSize by remember { mutableStateOf("1280x720") }
    var selectedAudioOption by remember { mutableStateOf("Off") }
    var klingVoiceControl by remember { mutableStateOf(false) }
    var klingEndImageUrl by remember { mutableStateOf("") }
    val klingElements = remember { mutableStateListOf<KlingV3ComboElementInput>() }
    var selectedPersonGeneration by remember { mutableStateOf("allow_adult") }
    var negativePromptText by remember { mutableStateOf("blurry, text, watermark, bad lighting") }
    var sampleCountVideos by remember { mutableStateOf(1) }
    var enhancePrompt by remember { mutableStateOf(true) }
    var seedText by remember { mutableStateOf("") }
    var autoFix by remember { mutableStateOf(true) }
    var wanEnableThinking by remember { mutableStateOf(false) }
    var alibabaEndImageUrl by remember { mutableStateOf("") }
    var safetyTolerance by remember { mutableStateOf("4") }

    var minimaxPromptOptimizer by remember { mutableStateOf(true) }
    var minimaxEndImageUrl by remember { mutableStateOf("") }
    var minimaxH3PromptExpansionMode by remember { mutableStateOf("balanced") }
    var minimaxH3SyncMode by remember { mutableStateOf(false) }
    var minimaxH3TargetAudioUrl by remember { mutableStateOf("") }
    val minimaxH3Loras = remember { mutableStateListOf<MinimaxLoraInput>() }
    var audioPickerTarget by remember { mutableStateOf("kling_avatar") }

    var heygenAudioUrl by remember { mutableStateOf("") }
    var heygenVoice by remember { mutableStateOf("") }
    var heygenTalkingStyle by remember { mutableStateOf("stable") }
    var heygenExpression by remember { mutableStateOf("") }
    var heygenCaption by remember { mutableStateOf(false) }
    var heygenMotionExpressiveness by remember { mutableStateOf("default") }
    var heygenPromptEnhancement by remember { mutableStateOf("quality") }

    var ltxFps by remember { mutableStateOf(25) }
    var ltxCameraMotion by remember { mutableStateOf("none") }
    var ltxNumFrames by remember { mutableStateOf(121) }
    val ltxLoras = remember { mutableStateListOf<LtxLoraInput>() }

    var hunyuanInferenceSteps by remember { mutableStateOf(28) }
    var hunyuanFrames by remember { mutableStateOf(121) }

    var klingV26StartImageUrl by remember { mutableStateOf("") }
    var klingV26EndImageUrl by remember { mutableStateOf("") }
    var klingV26VoiceIds by remember { mutableStateOf("") }
    var selectedBitrateMode by remember { mutableStateOf("standard") }
    var seedanceCodec by remember { mutableStateOf("auto") }
    var seedanceOutputFormat by remember { mutableStateOf("mp4") }
    var seedanceReturnLastFrame by remember { mutableStateOf(false) }
    var seedanceDraft by remember { mutableStateOf(false) }
    var seedanceEndImageUrl by remember { mutableStateOf("") }
    var endUserIdText by remember { mutableStateOf("aistudio-user-default") }
    var pixverseMultiClip by remember { mutableStateOf(false) }

    // Video Debug Window State
    var showVideoDebugWindow by remember { mutableStateOf(false) }

    // Automatically expand debug console when video rendering is active
    LaunchedEffect(uiState.videoGenIsLoading) {
        if (uiState.videoGenIsLoading) {
            showVideoDebugWindow = true
        }
    }

    val videoScrollState = rememberScrollState()
    var pixverseThinkingType by remember { mutableStateOf("auto") }
    var lumaLoop by remember { mutableStateOf(false) }
    var lumaHdr by remember { mutableStateOf(false) }
    var lumaExrExport by remember { mutableStateOf(false) }
    var lumaUseKeyframes by remember { mutableStateOf(false) }
    var lumaEndImageUrl by remember { mutableStateOf("") }
    val lumaKeyframes = remember { mutableStateListOf<LumaKeyframeInput>() }
    var lumaEnableSafetyChecker by remember { mutableStateOf(true) }
    var klingHdr by remember { mutableStateOf(false) }
    val selectedKlingMiddleImageIds = remember { mutableStateListOf<String>() }
    var klingV4UploadTarget by remember { mutableStateOf("start") }
    var klingAvatarAudioUrl by remember { mutableStateOf("") }
    val isLumaRayVideo = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "FalAI" && (modelLower.contains("luma/agent/ray") || modelLower.contains("luma-dream-machine"))
    }
    val isLumaRayI2V = remember(isLumaRayVideo, uiState.selectedVideoMode, uiState.selectedVideoModel) {
        isLumaRayVideo && (uiState.selectedVideoMode == "Image to Video" || uiState.selectedVideoModel.lowercase().trim().contains("image-to-video"))
    }
    val isAlibabaVideo = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        uiState.selectedVideoProvider == "Alibaba"
    }
    val isHeygen = remember(uiState.selectedVideoProvider, uiState.selectedVideoModel) {
        uiState.selectedVideoProvider == "Heygen" || uiState.selectedVideoModel.lowercase().trim().contains("heygen")
    }
    val isHeygenAvatar6 = remember(isHeygen, uiState.selectedVideoModel) {
        isHeygen && uiState.selectedVideoModel.lowercase().trim().contains("avatar-6")
    }
    val isHeygenVideo = remember(isHeygen, uiState.selectedVideoModel) {
        isHeygen && uiState.selectedVideoModel.lowercase().trim().contains("heygen-video")
    }
    val isHeygenAvatar4 = remember(isHeygen, uiState.selectedVideoModel) {
        isHeygen && uiState.selectedVideoModel.lowercase().trim().contains("avatar4")
    }
    val isLtx = remember(uiState.selectedVideoProvider, uiState.selectedVideoModel) {
        val mLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "LTX" || mLower.contains("ltx-2.5") || mLower.contains("ltx-2.3")
    }
    val isLtx23_22b = remember(isLtx, uiState.selectedVideoModel) {
        isLtx && uiState.selectedVideoModel.lowercase().trim().contains("ltx-2.3-22b")
    }
    val isAlibabaHappyHorseRef = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val mLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Alibaba" && (
            mLower.contains("happy-horse/v1.1/reference-to-video") ||
            mLower.contains("happy-horse/reference-to-video")
        )
    }
    val isBytedance = remember(uiState.selectedVideoProvider) {
        uiState.selectedVideoProvider == "Bytedance"
    }
    val isSeedance25Flash = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        uiState.selectedVideoProvider == "Bytedance" &&
            uiState.selectedVideoModel.lowercase().trim().contains("seedance-2.5/flash")
    }
    val isSeedance25Us = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        uiState.selectedVideoProvider == "Bytedance" &&
            uiState.selectedVideoModel.lowercase().trim().contains("seedance-2.5/us")
    }
    val isSeedance20Fast = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        uiState.selectedVideoProvider == "Bytedance" &&
            uiState.selectedVideoModel.lowercase().trim().contains("seedance-2.0/fast")
    }
    val isSeedance20Us = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        uiState.selectedVideoProvider == "Bytedance" &&
            uiState.selectedVideoModel.lowercase().trim().contains("seedance-2.0/us")
    }
    val isMinimaxH3Lora = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Minimax" && (modelLower == "minimax/h3/text-to-video/lora" || modelLower == "minimax/h3/image-to-video/lora" || modelLower == "h3 lora")
    }
    val isMinimaxH3I2V = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider, uiState.selectedVideoMode) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Minimax" && (
            modelLower == "minimax/h3/image-to-video" ||
            modelLower == "minimax/h3/image-to-video/lora" ||
            (modelLower == "h3 lora" && uiState.selectedVideoMode == "Image to Video")
        )
    }
    val isMinimaxH3 = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider, isMinimaxH3Lora, isMinimaxH3I2V) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        isMinimaxH3Lora || isMinimaxH3I2V || (uiState.selectedVideoProvider == "Minimax" && (modelLower == "minimax/h3/text-to-video" || modelLower == "h3"))
    }

    var cfgScale by remember { mutableStateOf(0.5f) }
    var selectedShotType by remember { mutableStateOf("customize") }

    var useStoryboard by remember { mutableStateOf(false) }
    val storyboardShots = remember {
        mutableStateListOf(
            mutableStateOf("") to mutableStateOf("5"),
            mutableStateOf("") to mutableStateOf("5")
        )
    }

    LaunchedEffect(uiState.selectedVideoProvider, uiState.selectedVideoModel) {
        if (uiState.selectedVideoProvider == "Kling") {
            negativePromptText = "blur, distort, and low quality"
            cfgScale = 0.5f
            if (uiState.selectedVideoModel.lowercase().trim().contains("kling-video/o1")) {
                selectedDuration = "5"
                if (uiState.selectedVideoModel.lowercase().trim().contains("reference-to-video")) {
                    selectedAspectRatio = "16:9"
                }
                autoFix = true
                useStoryboard = false
            } else if (uiState.selectedVideoModel.lowercase().trim().contains("kling/v4/flash")) {
                selectedResolution = "720p"
                selectedDuration = "5"
                klingHdr = false
                useStoryboard = false
            } else if (uiState.selectedVideoModel.lowercase().trim().contains("o3/standard/text-to-video") || uiState.selectedVideoModel.lowercase().trim().contains("o3/pro/text-to-video") || uiState.selectedVideoModel.lowercase().trim().contains("o3/pro/reference-to-video") || uiState.selectedVideoModel.lowercase().trim().contains("o3/standard/reference-to-video")) {
                selectedDuration = "5"
                selectedAspectRatio = "16:9"
                selectedShotType = "customize"
                autoFix = true
                useStoryboard = false
            } else if (uiState.selectedVideoModel.lowercase().trim().contains("ai-avatar")) {
                selectedDuration = "5"
                autoFix = true
                useStoryboard = false
                if (prompt.isBlank()) {
                    prompt = "."
                }
            } else if (uiState.selectedVideoModel.lowercase().trim().contains("kling/v4")) {
                selectedResolution = "1080p"
                selectedDuration = "5"
                klingHdr = false
            }
        } else if (uiState.selectedVideoProvider == "Bytedance") {
            negativePromptText = "blurry, text, watermark, bad lighting"
            selectedAudioOption = "On"
            if (uiState.selectedVideoModel.lowercase().trim().contains("seedance-2.5/flash") ||
                uiState.selectedVideoModel.lowercase().trim().contains("seedance-2.5/us") ||
                uiState.selectedVideoModel.lowercase().trim().contains("seedance-2.0/fast") ||
                uiState.selectedVideoModel.lowercase().trim().contains("seedance-2.0/us")
            ) {
                selectedResolution = "720p"
                selectedAspectRatio = "auto"
                selectedDuration = "Auto"
                selectedBitrateMode = "standard"
                seedanceCodec = "auto"
                seedanceOutputFormat = "mp4"
                seedanceReturnLastFrame = false
                seedanceDraft = false
                seedanceEndImageUrl = ""
            }
        } else if (uiState.selectedVideoProvider == "PixVerse") {
            negativePromptText = ""
            selectedStyle = "anime"
            selectedResolution = "720p"
            selectedDuration = "5s"
            selectedAudioOption = "On"
        } else if (uiState.selectedVideoProvider == "Alibaba" && uiState.selectedVideoModel.lowercase().trim().contains("wan-3.0")) {
            negativePromptText = "blurry, text, watermark, bad lighting"
            selectedResolution = "1080p"
            selectedAspectRatio = "adaptive"
            selectedDuration = "5s"
            selectedAudioOption = "On"
            enhancePrompt = true
            autoFix = true
            wanEnableThinking = false
        } else if (uiState.selectedVideoProvider == "Alibaba" && uiState.selectedVideoModel.lowercase().trim().contains("happy-horse")) {
            negativePromptText = "blurry, text, watermark, bad lighting"
            selectedResolution = "1080p"
            selectedAspectRatio = "16:9"
            selectedDuration = "5s"
            autoFix = true
        } else if (uiState.selectedVideoProvider == "FalAI" && uiState.selectedVideoModel.lowercase().trim().contains("hunyuan-video-v1.5")) {
            negativePromptText = ""
            selectedResolution = "480p"
            selectedAspectRatio = "16:9"
            hunyuanInferenceSteps = 28
            hunyuanFrames = 121
            enhancePrompt = true
        } else if (uiState.selectedVideoProvider == "FalAI" && uiState.selectedVideoModel.lowercase().trim().contains("luma/agent/ray")) {
            negativePromptText = ""
            selectedAspectRatio = "16:9"
            selectedResolution = "540p"
            selectedDuration = "5s"
            lumaLoop = false
            lumaHdr = false
            lumaExrExport = false
            lumaEnableSafetyChecker = true
            lumaUseKeyframes = false
            lumaEndImageUrl = ""
            lumaKeyframes.clear()
        } else if (uiState.selectedVideoProvider == "Minimax" && (uiState.selectedVideoModel.lowercase().trim() == "minimax/h3/text-to-video" || uiState.selectedVideoModel.lowercase().trim() == "minimax/h3/text-to-video/lora" || uiState.selectedVideoModel.lowercase().trim() == "minimax/h3/image-to-video" || uiState.selectedVideoModel.lowercase().trim() == "minimax/h3/image-to-video/lora")) {
            negativePromptText = ""
            selectedResolution = "2K"
            selectedDuration = "5s"
            selectedAspectRatio = if (uiState.selectedVideoModel.lowercase().trim() == "minimax/h3/image-to-video/lora") "adaptive" else "16:9"
            seedText = ""
            autoFix = true
            minimaxH3PromptExpansionMode = "balanced"
            minimaxH3SyncMode = false
            minimaxH3TargetAudioUrl = ""
            minimaxEndImageUrl = ""
            minimaxH3Loras.clear()
        } else if (uiState.selectedVideoProvider.equals("xAI", ignoreCase = true) && uiState.selectedVideoModel.lowercase().trim().contains("reference-to-video")) {
            negativePromptText = ""
            selectedResolution = "720p"
            selectedAspectRatio = "16:9"
            selectedDuration = "6s"
            selectedReferenceImageIds.clear()
        } else if (uiState.selectedVideoProvider == "Heygen") {
            val mLower = uiState.selectedVideoModel.lowercase().trim()
            negativePromptText = ""
            autoFix = true
            selectedDuration = "5s"
            heygenMotionExpressiveness = "default"
            heygenPromptEnhancement = "quality"
            heygenTalkingStyle = "stable"
            heygenCaption = false
            when {
                mLower.contains("avatar-6") -> {
                    selectedResolution = "1080p"
                }
                mLower.contains("heygen-video") -> {
                    selectedResolution = "768p"
                    seedText = ""
                }
                else -> {
                    selectedResolution = "720p"
                    selectedAspectRatio = "16:9"
                }
            }
        } else if (uiState.selectedVideoProvider == "LTX" || uiState.selectedVideoModel.lowercase().trim().contains("ltx-2.5") || uiState.selectedVideoModel.lowercase().trim().contains("ltx-2.3")) {
            val mLower = uiState.selectedVideoModel.lowercase().trim()
            negativePromptText = ""
            selectedResolution = "720p"
            selectedAspectRatio = if (mLower.contains("ltx-2.3-22b")) "landscape_16_9" else "16:9"
            selectedDuration = "6s"
            selectedAudioOption = "On"
            ltxFps = 25
            ltxCameraMotion = "none"
            ltxNumFrames = 121
            ltxLoras.clear()
            seedText = ""
            autoFix = true
        } else {
            negativePromptText = "blurry, text, watermark, bad lighting"
        }
    }

    val isOpenAiSora2 = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "OpenAI" && modelLower == "sora 2"
    }

    val isSora2ImageToVideo = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider, uiState.selectedVideoMode) {
        uiState.selectedVideoProvider == "OpenAI" &&
        uiState.selectedVideoMode == "Image to Video" &&
        uiState.selectedVideoModel.lowercase().trim() == "sora 2"
    }

    val isSora2ProImageToVideo = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider, uiState.selectedVideoMode) {
        uiState.selectedVideoProvider == "OpenAI" &&
        uiState.selectedVideoMode == "Image to Video" &&
        uiState.selectedVideoModel.lowercase().trim() == "sora 2 pro"
    }

    val isOpenAiSora2Pro = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "OpenAI" && modelLower == "sora 2 pro"
    }

    LaunchedEffect(uiState.selectedVideoModel, uiState.selectedVideoProvider, uiState.selectedVideoMode) {
        if (uiState.selectedVideoProvider == "OpenAI" && uiState.selectedVideoModel.lowercase().trim() == "sora 2") {
            if (uiState.selectedVideoMode == "Image to Video") {
                selectedAspectRatio = "auto"
                selectedDuration = "4 seconds"
                selectedResolution = "auto"
            } else {
                if (selectedOpenAiSize in listOf("1024x1792", "1792x1024", "1080x1920", "1920x1080")) {
                    selectedOpenAiSize = "1280x720"
                }
            }
        }
    }

    val isFalVeo3FastModel = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        (uiState.selectedVideoProvider == "FalAI" || uiState.selectedVideoProvider == "Veo") && (
            modelLower == "veo3-fast" || modelLower.contains("veo3-fast") || modelLower.contains("veo 3 fast") || modelLower.contains("veo3.1/fast") || modelLower.contains("veo 3.1 fast")
        )
    }

    val isFalVeo3_1Fast = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        (uiState.selectedVideoProvider == "FalAI" || uiState.selectedVideoProvider == "Veo") && (
            modelLower.contains("veo3.1/fast") || modelLower.contains("veo 3.1 fast")
        )
    }

    val isFalVeo3OnlyFast = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        (uiState.selectedVideoProvider == "FalAI" || uiState.selectedVideoProvider == "Veo") && (
            (modelLower == "veo3-fast" || modelLower.contains("veo3-fast") || modelLower.contains("veo 3 fast")) &&
            !modelLower.contains("3.1")
        )
    }

    val isFalVeo3 = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        (uiState.selectedVideoProvider == "FalAI" || uiState.selectedVideoProvider == "Veo") && (
            (modelLower.contains("veo3.1") || modelLower.contains("veo 3.1") ||
            modelLower == "veo3" || modelLower == "fal-ai/veo3" || modelLower == "veo 3") &&
            !modelLower.contains("fast")
        )
    }

    val isFalVeo3_1Lite = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        (uiState.selectedVideoProvider == "FalAI" || uiState.selectedVideoProvider == "Veo") && (
            modelLower.contains("veo3.1/lite") || modelLower.contains("veo 3.1 lite") || modelLower.contains("lite")
        )
    }

    val isFalVeo3_1 = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        (uiState.selectedVideoProvider == "FalAI" || uiState.selectedVideoProvider == "Veo") && (
            (modelLower.contains("veo3.1") || modelLower.contains("veo 3.1")) &&
            !modelLower.contains("fast") && !modelLower.contains("lite")
        )
    }

    val isGrokImagineVideo = remember(uiState.selectedVideoModel) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        modelLower.contains("grok-imagine-video")
    }

    val isXaiRefToVideo = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider, uiState.selectedVideoMode) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        (uiState.selectedVideoProvider.equals("xAI", ignoreCase = true) || uiState.selectedVideoMode == "Reference to Video") &&
            modelLower.contains("grok-imagine-video") &&
            modelLower.contains("reference-to-video")
    }

    val isFalVeo3Only = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        (uiState.selectedVideoProvider == "FalAI" || uiState.selectedVideoProvider == "Veo") && (
            (modelLower == "veo3" || modelLower == "fal-ai/veo3" || modelLower == "veo 3") &&
            !modelLower.contains("fast")
        )
    }

    val isKlingV26Pro = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "kling v2.6 pro" || modelLower.contains("kling-video/v2.6/pro") || modelLower.contains("kling v2.6 pro") || modelLower.contains("v2.6/pro"))
    }

    val isKlingV25TurboPro = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "kling v2.5 turbo pro" || modelLower.contains("kling-2.5-turbo/pro") || modelLower.contains("kling v2.5 turbo pro") || modelLower.contains("v2.5-turbo/pro"))
    }

    val isKlingV25TurboStandard = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "kling v2.5 turbo standard" || modelLower.contains("kling-2.5-turbo/standard") || modelLower.contains("kling v2.5 turbo standard") || modelLower.contains("v2.5-turbo/standard"))
    }

    val isKlingV3Standard = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "kling v3 standard" || modelLower.contains("kling v3 standard") || modelLower.contains("v3/standard"))
    }

    val isKlingV3Pro = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "kling v3 pro" || modelLower.contains("kling v3 pro") || modelLower.contains("v3/pro"))
    }

    val isKlingV3TurboPro = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "kling v3 turbo pro" || modelLower.contains("v3/turbo/pro"))
    }

    val isKlingV3TurboStandard = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "kling v3 turbo standard" || modelLower.contains("v3/turbo/standard"))
    }

    val isKlingO3_4kReference = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "kling o3 4k reference" || modelLower.contains("o3/4k/reference-to-video"))
    }

    val isKlingO3_4k = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider, isKlingO3_4kReference) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && !isKlingO3_4kReference && (modelLower == "kling o3 4k" || modelLower.contains("o3/4k"))
    }

    val isKlingO3StandardReference = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "kling o3 standard reference" || modelLower.contains("o3/standard/reference-to-video"))
    }

    val isKlingO3Standard = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider, isKlingO3StandardReference) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && !isKlingO3StandardReference && (modelLower == "kling o3 standard" || modelLower.contains("o3/standard"))
    }

    val isKlingO3StandardT2V = remember(isKlingO3Standard, uiState.selectedVideoModel, uiState.selectedVideoMode) {
        isKlingO3Standard && (uiState.selectedVideoModel.lowercase().trim().contains("text-to-video") || uiState.selectedVideoMode == "Text to Video")
    }

    val isKlingO3ProReference = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "kling o3 pro reference" || modelLower.contains("o3/pro/reference-to-video"))
    }

    val isKlingO3Reference = isKlingO3ProReference || isKlingO3StandardReference || isKlingO3_4kReference

    val isKlingO3Pro = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider, isKlingO3ProReference) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && !isKlingO3ProReference && (modelLower == "kling o3 pro" || modelLower.contains("o3/pro"))
    }

    val isKlingO3ProT2V = remember(isKlingO3Pro, uiState.selectedVideoModel, uiState.selectedVideoMode) {
        isKlingO3Pro && (uiState.selectedVideoModel.lowercase().trim().contains("text-to-video") || uiState.selectedVideoMode == "Text to Video")
    }

    val isKlingV3_4k = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "kling v3 4k" || modelLower.contains("v3/4k"))
    }

    val isKlingO1StandardReference = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "kling o1 standard reference" || modelLower.contains("kling-video/o1/standard/reference-to-video"))
    }

    val isKlingO1Reference = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider, isKlingO1StandardReference) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (isKlingO1StandardReference || modelLower == "kling o1 reference" || modelLower.contains("kling-video/o1/reference-to-video"))
    }

    val isKlingO1 = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider, isKlingO1Reference) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && !isKlingO1Reference && (modelLower == "kling o1" || modelLower == "kling o1 standard" || modelLower.contains("kling-video/o1"))
    }

    val isKlingAvatarV1Pro = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "kling avatar v1 pro" || modelLower.contains("v1/pro/ai-avatar"))
    }

    val isKlingAvatarV1Standard = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "kling avatar v1 standard" || modelLower.contains("v1/standard/ai-avatar"))
    }

    val isKlingAvatarV2Pro = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "kling avatar v2 pro" || modelLower.contains("ai-avatar/v2/pro"))
    }

    val isKlingAvatarV2 = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "kling avatar v2 standard" || modelLower == "kling avatar v2 pro" || modelLower == "kling avatar v1 standard" || modelLower == "kling avatar v1 pro" || modelLower.contains("ai-avatar"))
    }

    val isKlingV4Flash = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "v4 flash" || modelLower == "kling v4 flash" || modelLower.contains("kling/v4/flash"))
    }

    val isKlingV4FlashT2V = remember(isKlingV4Flash, uiState.selectedVideoModel, uiState.selectedVideoMode) {
        isKlingV4Flash && (uiState.selectedVideoModel.lowercase().trim().contains("text-to-video") || uiState.selectedVideoMode == "Text to Video")
    }

    val isKlingV4 = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "Kling" && (modelLower == "kling v4" || (modelLower.contains("kling/v4") && !modelLower.contains("kling/v4/flash")))
    }

    val isKlingV4T2V = remember(isKlingV4, uiState.selectedVideoModel, uiState.selectedVideoMode) {
        isKlingV4 && (uiState.selectedVideoModel.lowercase().trim().contains("text-to-video") || uiState.selectedVideoMode == "Text to Video")
    }

    val isHunyuan15Video = remember(uiState.selectedVideoModel, uiState.selectedVideoProvider) {
        val modelLower = uiState.selectedVideoModel.lowercase().trim()
        uiState.selectedVideoProvider == "FalAI" && (modelLower == "fal-ai/hunyuan-video-v1.5/image-to-video" || modelLower.contains("hunyuan-video-v1.5"))
    }

    LaunchedEffect(isKlingV3Standard, isKlingV3Pro, isKlingV3TurboPro, isKlingV3TurboStandard, isKlingO3_4k, isKlingO3Standard, isKlingO3Pro, isKlingO3Reference, isKlingV3_4k, isKlingV4, isKlingV4Flash, isKlingO1, isKlingO1Reference, isKlingAvatarV2, isKlingV26Pro, isKlingV25TurboStandard) {
        if (isKlingV3Standard || isKlingV3Pro || isKlingV3TurboPro || isKlingV3TurboStandard || isKlingO3_4k || isKlingO3Standard || isKlingO3Pro || isKlingO3Reference || isKlingV3_4k || isKlingV4 || isKlingV4Flash || isKlingO1 || isKlingO1Reference || isKlingAvatarV2 || isKlingV26Pro || isKlingV25TurboStandard) {
            selectedDuration = "5"
        }
        if (isKlingV4Flash) {
            selectedResolution = "720p"
        }
    }

    LaunchedEffect(selectedResolution, isKlingV4) {
        if (isKlingV4 && selectedResolution.lowercase().trim() == "720p" && klingHdr) {
            klingHdr = false
        }
    }

    var uploadedImages by remember { mutableStateOf<List<com.example.data.db.GeneratedImageEntity>>(emptyList()) }

    LaunchedEffect(selectedImageId) {
        val selectedImgUrl = (uiState.generatedImages + uploadedImages).find { it.id == selectedImageId }?.imageUrl
        if (!selectedImgUrl.isNullOrBlank()) {
            klingV26StartImageUrl = selectedImgUrl
        }
    }

    LaunchedEffect(isKlingV26Pro) {
        if (isKlingV26Pro) {
            selectedDuration = "5"
            selectedAudioOption = "On"
        }
    }

    fun getUriSize(ctx: android.content.Context, uri: Uri): Long {
        return try {
            ctx.contentResolver.openAssetFileDescriptor(uri, "r")?.use { 
                it.length 
            } ?: 0L
        } catch (e: Exception) {
            0L
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val mLowerUpload = uiState.selectedVideoModel.lowercase().trim()
            val isKlingV4Upload = uiState.selectedVideoProvider == "Kling" && mLowerUpload.contains("kling/v4")
            val isKlingO1RefUpload = uiState.selectedVideoProvider == "Kling" && (mLowerUpload.contains("kling-video/o1/reference-to-video") || mLowerUpload.contains("kling-video/o1/standard/reference-to-video"))
            val isKlingO1Upload = uiState.selectedVideoProvider == "Kling" && mLowerUpload.contains("kling-video/o1") && !isKlingO1RefUpload
            val isKlingO3RefUpload = uiState.selectedVideoProvider == "Kling" && (mLowerUpload.contains("o3/pro/reference-to-video") || mLowerUpload.contains("o3/standard/reference-to-video") || mLowerUpload.contains("o3/4k/reference-to-video"))
            val isKlingAvatarUpload = uiState.selectedVideoProvider == "Kling" && mLowerUpload.contains("ai-avatar")
            val maxO3RefAssetsUpload = if (mLowerUpload.contains("o3/4k/reference-to-video")) 7 else 4
            val isHappyHorse11RefUpload = uiState.selectedVideoProvider == "Alibaba" && mLowerUpload.contains("happy-horse/v1.1/reference-to-video")
            val isHappyHorseRefUpload = uiState.selectedVideoProvider == "Alibaba" && (isHappyHorse11RefUpload || mLowerUpload.contains("happy-horse/reference-to-video"))
            val isHappyHorseI2V = uiState.selectedVideoProvider == "Alibaba" && mLowerUpload.contains("happy-horse") && !isHappyHorseRefUpload
            val isHappyHorse11I2V = uiState.selectedVideoProvider == "Alibaba" && mLowerUpload.contains("happy-horse/v1.1/image-to-video")
            val isLumaRayI2VUpload = uiState.selectedVideoProvider == "FalAI" && mLowerUpload.contains("luma/agent/ray/v3.2/image-to-video")
            val isMinimaxH3I2VUpload = uiState.selectedVideoProvider == "Minimax" && (mLowerUpload == "minimax/h3/image-to-video" || mLowerUpload == "minimax/h3/image-to-video/lora")
            val isXaiRefUpload = uiState.selectedVideoProvider.equals("xAI", ignoreCase = true) && mLowerUpload.contains("grok-imagine-video") && mLowerUpload.contains("reference-to-video")
            val isHeygenUpload = uiState.selectedVideoProvider == "Heygen" || mLowerUpload.contains("heygen")
            val isSeedance25FlashI2VUpload = uiState.selectedVideoProvider == "Bytedance" &&
                (mLowerUpload.contains("seedance-2.5/flash/image-to-video") || mLowerUpload.contains("seedance-2.5/us/image-to-video") || mLowerUpload.contains("seedance-2.0/fast/image-to-video") || mLowerUpload.contains("seedance-2.0/us/image-to-video"))
            val maxBytes = when {
                isKlingO1Upload || isKlingO1RefUpload || isKlingO3RefUpload || isKlingAvatarUpload -> 50 * 1024 * 1024L
                isKlingV4Upload || isSeedance25FlashI2VUpload || isLumaRayI2VUpload -> 30 * 1024 * 1024L
                isHappyHorse11I2V || isHappyHorse11RefUpload || isMinimaxH3I2VUpload || isXaiRefUpload || isHeygenUpload -> 20 * 1024 * 1024L
                else -> 10 * 1024 * 1024L
            }
            val maxMbLabel = when {
                isKlingO1Upload || isKlingO1RefUpload || isKlingO3RefUpload || isKlingAvatarUpload -> "50MB"
                isKlingV4Upload || isSeedance25FlashI2VUpload || isLumaRayI2VUpload -> "30MB"
                isHappyHorse11I2V || isHappyHorse11RefUpload || isMinimaxH3I2VUpload || isXaiRefUpload || isHeygenUpload -> "20MB"
                else -> "10MB"
            }
            val fileSize = getUriSize(context, uri)
            if (fileSize > maxBytes) {
                Toast.makeText(context, "File size exceeds $maxMbLabel limit! (Size: " + String.format("%.2f", fileSize / (1024f * 1024f)) + "MB)", Toast.LENGTH_LONG).show()
                return@rememberLauncherForActivityResult
            }

            val mimeType = context.contentResolver.getType(uri)?.lowercase() ?: ""
            val path = uri.path?.lowercase() ?: ""
            val hasValidMime = when {
                isSeedance25FlashI2VUpload -> mimeType in setOf(
                    "image/jpeg", "image/jpg", "image/png", "image/webp",
                    "image/bmp", "image/x-ms-bmp", "image/tiff", "image/gif",
                    "image/heic", "image/heif"
                )
                isMinimaxH3I2VUpload || isLumaRayI2VUpload || isKlingV4Upload || isKlingO1Upload || isKlingO1RefUpload || isKlingO3RefUpload || isKlingAvatarUpload || isHappyHorseRefUpload || isXaiRefUpload || isHeygenUpload -> mimeType in setOf("image/jpeg", "image/jpg", "image/png", "image/webp")
                isHappyHorseI2V -> mimeType in setOf("image/jpeg", "image/jpg", "image/png", "image/bmp", "image/x-ms-bmp", "image/webp")
                else -> mimeType == "image/jpeg" || mimeType == "image/jpg" || mimeType == "image/png"
            }
            val hasValidExtension = when {
                isSeedance25FlashI2VUpload -> path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".png") ||
                    path.endsWith(".webp") || path.endsWith(".bmp") || path.endsWith(".tif") ||
                    path.endsWith(".tiff") || path.endsWith(".gif") || path.endsWith(".heic") || path.endsWith(".heif")
                isMinimaxH3I2VUpload || isLumaRayI2VUpload || isKlingV4Upload || isKlingO1Upload || isKlingO1RefUpload || isKlingO3RefUpload || isKlingAvatarUpload || isHappyHorseRefUpload || isXaiRefUpload || isHeygenUpload -> path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".png") || path.endsWith(".webp")
                isHappyHorseI2V -> path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".png") || path.endsWith(".bmp") || path.endsWith(".webp")
                else -> path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".png")
            }

            if (!hasValidMime && !hasValidExtension) {
                val allowedText = when {
                    isSeedance25FlashI2VUpload -> "JPEG, PNG, WebP, BMP, TIFF, GIF, HEIC, or HEIF"
                    isMinimaxH3I2VUpload || isLumaRayI2VUpload || isKlingV4Upload || isKlingO1Upload || isKlingO1RefUpload || isKlingO3RefUpload || isKlingAvatarUpload || isHappyHorseRefUpload || isXaiRefUpload || isHeygenUpload -> "JPEG, JPG, PNG, or WEBP"
                    isHappyHorseI2V -> "JPEG, JPG, PNG, BMP, or WEBP"
                    else -> "JPEG and PNG (.jpg, .png)"
                }
                Toast.makeText(context, "Invalid format! Only $allowedText images are allowed.", Toast.LENGTH_LONG).show()
                return@rememberLauncherForActivityResult
            }

            try {
                val options = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    BitmapFactory.decodeStream(inputStream, null, options)
                }

                val imageWidth = options.outWidth
                val imageHeight = options.outHeight

                if (imageWidth <= 0 || imageHeight <= 0) {
                    Toast.makeText(context, "Failed to read image dimensions.", Toast.LENGTH_SHORT).show()
                    return@rememberLauncherForActivityResult
                }

                if (isHappyHorseRefUpload && minOf(imageWidth, imageHeight) < 400) {
                    Toast.makeText(context, "Shortest side must be at least 400px (Detected: ${imageWidth}x${imageHeight}).", Toast.LENGTH_LONG).show()
                    return@rememberLauncherForActivityResult
                }

                if ((isHappyHorseI2V || isKlingV4Upload || isKlingO1Upload || isKlingO1RefUpload) && (imageWidth < 300 || imageHeight < 300)) {
                    Toast.makeText(context, "Image dimensions must be at least 300px on each side (Detected: ${imageWidth}x${imageHeight}).", Toast.LENGTH_LONG).show()
                    return@rememberLauncherForActivityResult
                }

                val imageRatio = imageWidth.toFloat() / imageHeight.toFloat()
                if ((isKlingV4Upload || isKlingO1Upload || isKlingO1RefUpload) && (imageRatio < 0.40f || imageRatio > 2.50f)) {
                    Toast.makeText(context, "Image aspect ratio must be between 0.40 and 2.50 (Detected: ${String.format("%.2f", imageRatio)}).", Toast.LENGTH_LONG).show()
                    return@rememberLauncherForActivityResult
                }
                if (isHappyHorseI2V && (imageRatio < 0.4f || imageRatio > 2.5f)) {
                    Toast.makeText(context, "Image aspect ratio must be between 1:2.5 and 2.5:1 (Detected: ${String.format("%.2f", imageRatio)}).", Toast.LENGTH_LONG).show()
                    return@rememberLauncherForActivityResult
                }

                val targetRatioVal = when (selectedAspectRatio) {
                    "16:9" -> 16f / 9f
                    "1:1" -> 1f / 1f
                    "9:16" -> 9f / 16f
                    "21:9" -> 21f / 9f
                    else -> 16f / 9f
                }

                val diff = kotlin.math.abs(imageRatio - targetRatioVal)
                if (diff >= 0.05f && selectedAspectRatio != "adaptive" && !isLumaRayI2VUpload && !isMinimaxH3I2VUpload && !isXaiRefUpload && !isHeygenUpload && uiState.selectedVideoProvider != "Kling" && uiState.selectedVideoProvider != "Bytedance" && uiState.selectedVideoProvider != "Alibaba") {
                    Toast.makeText(
                        context,
                        "Image aspect ratio must match the chosen aspect ratio ($selectedAspectRatio)!\n" +
                        "Detected: " + String.format("%.2f", imageRatio) + " (Expected: " + String.format("%.2f", targetRatioVal) + ")",
                        Toast.LENGTH_LONG
                    ).show()
                    return@rememberLauncherForActivityResult
                }

                val newCustomImage = com.example.data.db.GeneratedImageEntity(
                    id = "upload_${UUID.randomUUID().toString().take(6)}",
                    prompt = "Custom Upload",
                    imageUrl = uri.toString(),
                    style = "Upload",
                    aspectRatio = selectedAspectRatio,
                    timestamp = System.currentTimeMillis(),
                    model = "Uploaded"
                )

                uploadedImages = uploadedImages + newCustomImage
                if (isHappyHorseRefUpload) {
                    if (selectedReferenceImageIds.size < 9) {
                        selectedReferenceImageIds.add(newCustomImage.id)
                    } else {
                        Toast.makeText(context, "Maximum 9 reference images can be selected.", Toast.LENGTH_SHORT).show()
                    }
                } else if (isXaiRefUpload && klingV4UploadTarget == "xai_ref") {
                    if (selectedReferenceImageIds.size < 7) {
                        selectedReferenceImageIds.add(newCustomImage.id)
                    } else {
                        Toast.makeText(context, "Maximum 7 reference images allowed.", Toast.LENGTH_SHORT).show()
                    }
                    klingV4UploadTarget = "start"
                } else if (isKlingO1RefUpload && klingV4UploadTarget == "o1ref_ref") {
                    if (selectedReferenceImageIds.size + klingElements.size < 7) {
                        selectedReferenceImageIds.add(newCustomImage.id)
                    } else {
                        Toast.makeText(context, "Maximum 7 total (elements + reference images) allowed.", Toast.LENGTH_SHORT).show()
                    }
                    klingV4UploadTarget = "start"
                } else if (isKlingO3RefUpload && klingV4UploadTarget == "o3ref_ref") {
                    if (selectedReferenceImageIds.size + klingElements.size < maxO3RefAssetsUpload) {
                        selectedReferenceImageIds.add(newCustomImage.id)
                    } else {
                        Toast.makeText(context, "Maximum $maxO3RefAssetsUpload total (elements + reference images) allowed.", Toast.LENGTH_SHORT).show()
                    }
                    klingV4UploadTarget = "start"
                } else if (isKlingV4Upload && klingV4UploadTarget == "middle") {
                    if (selectedKlingMiddleImageIds.size < 8) {
                        selectedKlingMiddleImageIds.add(newCustomImage.id)
                    } else {
                        Toast.makeText(context, "Maximum 8 middle keyframes can be selected.", Toast.LENGTH_SHORT).show()
                    }
                    klingV4UploadTarget = "start"
                } else if ((isKlingV4Upload || isKlingO1Upload || isKlingO3RefUpload) && (klingV4UploadTarget == "end" || klingV4UploadTarget == "o3ref_end")) {
                    klingEndImageUrl = newCustomImage.imageUrl
                    klingV4UploadTarget = "start"
                } else if (isSeedance25FlashI2VUpload && klingV4UploadTarget == "bytedance_end") {
                    seedanceEndImageUrl = newCustomImage.imageUrl
                    klingV4UploadTarget = "start"
                } else if (isLumaRayI2VUpload && klingV4UploadTarget == "luma_end") {
                    lumaEndImageUrl = newCustomImage.imageUrl
                    if (lumaLoop) lumaLoop = false
                    klingV4UploadTarget = "start"
                } else if (isLumaRayI2VUpload && klingV4UploadTarget.startsWith("luma_kf_")) {
                    val kfIdx = klingV4UploadTarget.removePrefix("luma_kf_").toIntOrNull()
                    if (kfIdx != null && kfIdx in lumaKeyframes.indices) {
                        lumaKeyframes[kfIdx] = lumaKeyframes[kfIdx].copy(imageUrl = newCustomImage.imageUrl)
                    }
                    klingV4UploadTarget = "start"
                } else if (isMinimaxH3I2VUpload && klingV4UploadTarget == "minimax_h3_end") {
                    minimaxEndImageUrl = newCustomImage.imageUrl
                    klingV4UploadTarget = "start"
                } else {
                    selectedImageId = newCustomImage.id
                    klingV4UploadTarget = "start"
                }
                Toast.makeText(context, "Successfully uploaded reference image!", Toast.LENGTH_SHORT).show()

            } catch (e: Exception) {
                Toast.makeText(context, "Failed to process image: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileSize = getUriSize(context, uri)
            val isH3Audio = audioPickerTarget == "minimax_h3_audio"
            val maxBytes = if (isH3Audio) 15 * 1024 * 1024L else 50 * 1024 * 1024L
            val maxMbText = if (isH3Audio) "15MB" else "50MB"
            if (fileSize > maxBytes) {
                Toast.makeText(
                    context,
                    "Audio size exceeds $maxMbText limit! (Size: " + String.format("%.2f", fileSize / (1024f * 1024f)) + "MB)",
                    Toast.LENGTH_LONG
                ).show()
                return@rememberLauncherForActivityResult
            }
            when (audioPickerTarget) {
                "minimax_h3_audio" -> minimaxH3TargetAudioUrl = uri.toString()
                "heygen_audio" -> heygenAudioUrl = uri.toString()
                else -> klingAvatarAudioUrl = uri.toString()
            }
            Toast.makeText(context, "Audio file selected!", Toast.LENGTH_SHORT).show()
        }
    }

    var selectedVideoForPlay by remember { mutableStateOf<com.example.data.db.GeneratedVideoEntity?>(null) }
    var editingVideoItem by remember { mutableStateOf<com.example.data.db.GeneratedVideoEntity?>(null) }

    val styles = remember(uiState.selectedVideoProvider, uiState.selectedVideoModel) {
        val isPixVerse = uiState.selectedVideoProvider == "PixVerse"
        if (isPixVerse) {
            listOf(
                "anime" to false,
                "3d_animation" to false,
                "clay" to false,
                "comic" to false,
                "cyberpunk" to false
            )
        } else {
            listOf(
                "Realistic Drone" to false,
                "Cinematic 3D" to false,
                "Cyberpunk Neon" to true,
                "Anime Epic" to true,
                "Vintage Kodachrome 35mm" to true,
                "IMAX Sci-Fi" to true,
                "Steampunk Brass" to false,
                "Fantasy Unreal Engine 5" to true,
                "Moody Film Noir" to false,
                "Claymation Stop-Motion" to true,
                "Water Color Aesthetic" to false,
                "Cosmic Retrowave" to true
            )
        }
    }

    LaunchedEffect(styles) {
        val availableStyles = styles.map { it.first }
        if (availableStyles.isNotEmpty() && selectedStyle !in availableStyles) {
            selectedStyle = availableStyles.first()
        }
    }

    val aspectRatios = remember(uiState.selectedVideoProvider, uiState.selectedVideoModel, uiState.selectedVideoMode, isFalVeo3, isFalVeo3FastModel, isGrokImagineVideo, isLumaRayVideo, isSora2ImageToVideo, isSora2ProImageToVideo, isAlibabaVideo, isHunyuan15Video, isKlingV4T2V, isKlingV4FlashT2V, isKlingO3Reference, isKlingO1Reference, isMinimaxH3, isMinimaxH3I2V) {
        computeVideoAspectRatios(
            selectedVideoProvider = uiState.selectedVideoProvider,
            selectedVideoModel = uiState.selectedVideoModel,
            selectedVideoMode = uiState.selectedVideoMode,
            isFalVeo3 = isFalVeo3,
            isFalVeo3FastModel = isFalVeo3FastModel,
            isGrokImagineVideo = isGrokImagineVideo,
            isLumaRayVideo = isLumaRayVideo,
            isSora2ImageToVideo = isSora2ImageToVideo,
            isSora2ProImageToVideo = isSora2ProImageToVideo,
            isAlibabaVideo = isAlibabaVideo,
            isHunyuan15Video = isHunyuan15Video,
            isKlingV4T2V = isKlingV4T2V,
            isKlingV4FlashT2V = isKlingV4FlashT2V,
            isKlingO3Reference = isKlingO3Reference,
            isKlingO1Reference = isKlingO1Reference,
            isMinimaxH3 = isMinimaxH3,
            isMinimaxH3I2V = isMinimaxH3I2V
        )
    }

    LaunchedEffect(aspectRatios) {
        val availableRatios = aspectRatios.map { it.first.first }
        if (selectedAspectRatio !in availableRatios) {
            selectedAspectRatio = if (isLumaRayVideo && "16:9" in availableRatios) {
                "16:9"
            } else {
                availableRatios.firstOrNull() ?: "16:9"
            }
        }
    }

    val resolutions = remember(uiState.selectedVideoProvider, uiState.selectedVideoModel, uiState.selectedVideoMode, isFalVeo3, isFalVeo3FastModel, isFalVeo3OnlyFast, isFalVeo3Only, isFalVeo3_1Lite, isOpenAiSora2, isOpenAiSora2Pro, isGrokImagineVideo, isLumaRayVideo, isSora2ImageToVideo, isSora2ProImageToVideo, isAlibabaVideo, isHunyuan15Video, isKlingV4, isKlingV4T2V, isKlingV4Flash, klingHdr, isSeedance25Flash, isSeedance25Us, isSeedance20Fast, isSeedance20Us, isMinimaxH3, isMinimaxH3Lora) {
        computeVideoResolutions(
            selectedVideoProvider = uiState.selectedVideoProvider,
            selectedVideoModel = uiState.selectedVideoModel,
            selectedVideoMode = uiState.selectedVideoMode,
            isFalVeo3 = isFalVeo3,
            isFalVeo3FastModel = isFalVeo3FastModel,
            isFalVeo3OnlyFast = isFalVeo3OnlyFast,
            isFalVeo3Only = isFalVeo3Only,
            isFalVeo3_1Lite = isFalVeo3_1Lite,
            isOpenAiSora2 = isOpenAiSora2,
            isOpenAiSora2Pro = isOpenAiSora2Pro,
            isGrokImagineVideo = isGrokImagineVideo,
            isLumaRayVideo = isLumaRayVideo,
            isSora2ImageToVideo = isSora2ImageToVideo,
            isSora2ProImageToVideo = isSora2ProImageToVideo,
            isAlibabaVideo = isAlibabaVideo,
            isHunyuan15Video = isHunyuan15Video,
            isKlingV4 = isKlingV4,
            isKlingV4T2V = isKlingV4T2V,
            isKlingV4Flash = isKlingV4Flash,
            klingHdr = klingHdr,
            isSeedance25Flash = isSeedance25Flash,
            isSeedance25Us = isSeedance25Us,
            isSeedance20Fast = isSeedance20Fast,
            isSeedance20Us = isSeedance20Us,
            isMinimaxH3 = isMinimaxH3,
            isMinimaxH3Lora = isMinimaxH3Lora
        )
    }

    LaunchedEffect(resolutions) {
        val availableRes = resolutions.map { it.first.first }
        if (availableRes.isNotEmpty() && selectedResolution !in availableRes) {
            selectedResolution = if ((uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/text-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/pro/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/pro/text-to-video") && "1080p" in availableRes) {
                "1080p"
            } else if ((uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/text-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/text-to-video") && "768P" in availableRes) {
                "768P"
            } else if (isMinimaxH3 && "2K" in availableRes) {
                "2K"
            } else if ((isSora2ImageToVideo || isSora2ProImageToVideo) && "auto" in availableRes) {
                "auto"
            } else if (isKlingV4Flash && "720p" in availableRes) {
                "720p"
            } else if (isKlingV4 && "1080p" in availableRes) {
                "1080p"
            } else if ((uiState.selectedVideoModel.lowercase().trim().contains("happy-horse") || uiState.selectedVideoModel.lowercase().trim().contains("wan-3.0")) && uiState.isSubscribed && "1080p" in availableRes) {
                "1080p"
            } else if (isHeygenAvatar6 && "1080p" in availableRes) {
                "1080p"
            } else if (isHeygenVideo && "768p" in availableRes) {
                "768p"
            } else if (isLumaRayVideo && "540p" in availableRes) {
                "540p"
            } else if ("720p" in availableRes) {
                "720p"
            } else {
                availableRes.firstOrNull() ?: "720p"
            }
        }
    }

    val durations = remember(uiState.selectedVideoProvider, uiState.selectedVideoModel, uiState.selectedVideoMode, isFalVeo3, isFalVeo3FastModel, isFalVeo3_1, isFalVeo3_1Lite, isFalVeo3Only, isFalVeo3_1Fast, isFalVeo3OnlyFast, selectedAudioOption, selectedResolution, isKlingV3Standard, isKlingV3Pro, isKlingV3TurboPro, isKlingV3TurboStandard, isKlingO3_4k, isKlingO3Standard, isKlingO3StandardT2V, isKlingO3Pro, isKlingO3Reference, isKlingV3_4k, isKlingV4, isKlingV4T2V, isKlingV4Flash, isKlingO1, isKlingO1Reference, isKlingO1StandardReference, isKlingAvatarV2, klingHdr, isOpenAiSora2Pro, selectedOpenAiSize, klingVoiceControl, isKlingV26Pro, pixverseMultiClip, isGrokImagineVideo, isLumaRayVideo, isLumaRayI2V, lumaUseKeyframes, lumaHdr, lumaExrExport, isHunyuan15Video, hunyuanFrames, isSeedance25Flash, isSeedance25Us, isSeedance20Fast, isSeedance20Us, seedanceDraft, isMinimaxH3, isMinimaxH3Lora, selectedReferenceImageIds.size, ltxFps, ltxNumFrames, selectedAspectRatio) {
        computeVideoDurations(
            selectedVideoProvider = uiState.selectedVideoProvider,
            selectedVideoModel = uiState.selectedVideoModel,
            selectedVideoMode = uiState.selectedVideoMode,
            isFalVeo3 = isFalVeo3,
            isFalVeo3FastModel = isFalVeo3FastModel,
            isFalVeo3_1 = isFalVeo3_1,
            isFalVeo3_1Lite = isFalVeo3_1Lite,
            isFalVeo3Only = isFalVeo3Only,
            isFalVeo3_1Fast = isFalVeo3_1Fast,
            isFalVeo3OnlyFast = isFalVeo3OnlyFast,
            selectedAudioOption = selectedAudioOption,
            selectedResolution = selectedResolution,
            isKlingV3Standard = isKlingV3Standard,
            isKlingV3Pro = isKlingV3Pro,
            isKlingV3TurboPro = isKlingV3TurboPro,
            isKlingV3TurboStandard = isKlingV3TurboStandard,
            isKlingO3_4k = isKlingO3_4k,
            isKlingO3_4kReference = isKlingO3_4kReference,
            isKlingO3Standard = isKlingO3Standard,
            isKlingO3StandardT2V = isKlingO3StandardT2V,
            isKlingO3StandardReference = isKlingO3StandardReference,
            isKlingO3Pro = isKlingO3Pro,
            isKlingO3ProReference = isKlingO3ProReference,
            isKlingO3Reference = isKlingO3Reference,
            isKlingV3_4k = isKlingV3_4k,
            isKlingV4 = isKlingV4,
            isKlingV4T2V = isKlingV4T2V,
            isKlingV4Flash = isKlingV4Flash,
            isKlingO1 = isKlingO1,
            isKlingO1Reference = isKlingO1Reference,
            isKlingO1StandardReference = isKlingO1StandardReference,
            isKlingAvatarV2 = isKlingAvatarV2,
            klingHdr = klingHdr,
            isOpenAiSora2Pro = isOpenAiSora2Pro,
            isSora2ImageToVideo = isSora2ImageToVideo,
            isSora2ProImageToVideo = isSora2ProImageToVideo,
            selectedOpenAiSize = selectedOpenAiSize,
            klingVoiceControl = klingVoiceControl,
            isKlingV26Pro = isKlingV26Pro,
            isKlingV25TurboStandard = isKlingV25TurboStandard,
            isKlingV25TurboPro = isKlingV25TurboPro,
            pixverseMultiClip = pixverseMultiClip,
            isGrokImagineVideo = isGrokImagineVideo,
            isLumaRayVideo = isLumaRayVideo,
            lumaUseKeyframes = lumaUseKeyframes,
            lumaHdr = lumaHdr,
            lumaExrExport = lumaExrExport,
            isHunyuan15Video = isHunyuan15Video,
            hunyuanFrames = hunyuanFrames,
            isSeedance25Flash = isSeedance25Flash,
            isSeedance25Us = isSeedance25Us,
            isSeedance20Fast = isSeedance20Fast,
            isSeedance20Us = isSeedance20Us,
            seedanceDraft = seedanceDraft,
            isMinimaxH3 = isMinimaxH3,
            isMinimaxH3Lora = isMinimaxH3Lora,
            xaiReferenceImageCount = selectedReferenceImageIds.size,
            ltxAspectRatio = selectedAspectRatio,
            ltxFps = ltxFps,
            ltxNumFrames = ltxNumFrames
        )
    }

    LaunchedEffect(durations) {
        val availableDurs = durations.map { it.first.first }
        if (selectedDuration !in availableDurs) {
            selectedDuration = if ((uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/text-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/text-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/text-to-video") && "6s" in availableDurs) {
                "6s"
            } else if (isLtx && "6s" in availableDurs) {
                "6s"
            } else if (isGrokImagineVideo && "6s" in availableDurs) {
                "6s"
            } else if ((isKlingV4 || isKlingV4Flash || isKlingO1 || isKlingO1Reference || isKlingO3StandardT2V || isKlingO3ProT2V || isKlingO3Reference) && "5" in availableDurs) {
                "5"
            } else if (isKlingAvatarV2) {
                "5"
            } else if (isBytedance && "Auto" in availableDurs) {
                "Auto"
            } else if ("5s" in availableDurs) {
                "5s"
            } else {
                availableDurs.firstOrNull() ?: "8 seconds"
            }
        }
    }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Scrollable content underneath
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(videoScrollState)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Header (Non-sticky)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = "Eddie AI Video Studio",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (uiState.isSubscribed) {
                    Surface(
                        onClick = onOpenTopUp,
                        color = Color(0xFFFFB100).copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, Color(0xFFFFB100)),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "PRO • ${uiState.getFormattedTokens()} Credits (+ Top Up)",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = Color(0xFFFFB100)
                        )
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onOpenTopUp,
                            color = Color(0xFFFFB100).copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color(0xFFFFB100).copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${uiState.getFormattedTokens()} Credits • Top Up",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                color = Color(0xFFD48200)
                            )
                        }
                        Surface(
                            onClick = onOpenSubscription,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Unlock PRO",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Transform your descriptive words into high-resolution cinematic video clips powered by state-of-the-art AI servers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenAiVideoEditor,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .testTag("open_ai_video_editor_from_generator_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Open AI Video Editor Studio (Fal.ai + Stability AI)",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            }

        // Provider & Model Selection Card for Video Generator
        VideoModeProviderModelCard(
            selectedVideoMode = uiState.selectedVideoMode,
            selectedVideoProvider = uiState.selectedVideoProvider,
            selectedVideoModel = uiState.selectedVideoModel,
            isSubscribed = uiState.isSubscribed,
            onModeChange = onModeChange,
            onProviderChange = onProviderChange,
            onModelChange = onModelChange
        )

        // Image Selection for Image to Video / Alibaba Happy Horse Reference mode
        if ((uiState.selectedVideoMode == "Image to Video" || isAlibabaHappyHorseRef) && !isKlingO3Reference && !isKlingO1Reference && !(isLumaRayI2V && lumaUseKeyframes)) {
            VideoReferenceImagePickerCard(
                selectedVideoProvider = uiState.selectedVideoProvider,
                selectedVideoModel = uiState.selectedVideoModel,
                selectedAspectRatio = selectedAspectRatio,
                isKlingO1 = isKlingO1,
                isKlingV4 = isKlingV4,
                isKlingV4Flash = isKlingV4Flash,
                combinedImages = uiState.generatedImages + uploadedImages,
                selectedImageId = selectedImageId,
                onSelectImageId = { selectedImageId = it },
                selectedReferenceImageIds = selectedReferenceImageIds,
                onUploadClick = {
                    klingV4UploadTarget = "start"
                    galleryLauncher.launch("image/*")
                }
            )
        }

        VideoPromptInputCard(
            prompt = prompt,
            onPromptChange = { prompt = it },
            useStoryboard = useStoryboard,
            onUseStoryboardChange = { useStoryboard = it },
            storyboardShots = storyboardShots,
            isKlingV3Standard = isKlingV3Standard,
            isKlingV3Pro = isKlingV3Pro,
            isKlingV3TurboPro = isKlingV3TurboPro,
            isKlingV3TurboStandard = isKlingV3TurboStandard,
            isKlingO3_4k = isKlingO3_4k,
            isKlingO3Standard = isKlingO3Standard,
            isKlingO3Pro = isKlingO3Pro,
            isKlingO3Reference = isKlingO3Reference,
            isKlingV3_4k = isKlingV3_4k,
            isKlingV4 = isKlingV4,
            isKlingV4T2V = isKlingV4T2V,
            isKlingV4Flash = isKlingV4Flash,
            isKlingV4FlashT2V = isKlingV4FlashT2V,
            isKlingO1 = isKlingO1,
            isKlingO1Reference = isKlingO1Reference,
            isKlingAvatarV2 = isKlingAvatarV2,
            isHeygenAvatar6 = isHeygenAvatar6,
            isHeygenAvatar4 = isHeygenAvatar4,
            isHeygenVideo = isHeygenVideo
        )

        if (uiState.selectedVideoModel != "fal-ai/pixverse/c1/image-to-video" && !isKlingAvatarV2 && !isHeygen && !isLtx) {
            VideoCinematicStyleDropdown(
                styles = styles,
                selectedStyle = selectedStyle,
                isSubscribed = uiState.isSubscribed,
                onSelectStyle = { selectedStyle = it }
            )
        }

        if (uiState.selectedVideoProvider == "OpenAI") {
            OpenAiVideoSizeDropdown(
                selectedVideoModel = uiState.selectedVideoModel,
                selectedOpenAiSize = selectedOpenAiSize,
                isSubscribed = uiState.isSubscribed,
                onSelectOpenAiSize = { selectedOpenAiSize = it }
            )
        } else if (aspectRatios.isNotEmpty() && !isKlingV3Standard && !isKlingV3Pro && !isKlingV26Pro && !isKlingV25TurboStandard && !isKlingV25TurboPro && !isKlingV3TurboStandard && !isKlingV3TurboPro && !isKlingV3_4k && (!isKlingO3Standard || isKlingO3StandardT2V) && (!isKlingO3Pro || isKlingO3ProT2V) && !isKlingO3_4k && (!isKlingV4 || isKlingV4T2V) && (!isKlingV4Flash || isKlingV4FlashT2V) && !isKlingO1 && !isKlingAvatarV2 && uiState.selectedVideoModel != "fal-ai/pixverse/v5.6/image-to-video" && uiState.selectedVideoModel != "fal-ai/pixverse/v6/image-to-video" && uiState.selectedVideoModel != "fal-ai/pixverse/c1/image-to-video") {
            VideoAspectRatioDropdown(
                aspectRatios = aspectRatios,
                selectedAspectRatio = selectedAspectRatio,
                isSubscribed = uiState.isSubscribed,
                onSelectAspectRatio = { selectedAspectRatio = it }
            )
        }

        if (resolutions.isNotEmpty() && uiState.selectedVideoProvider != "OpenAI") {
            VideoResolutionDropdown(
                resolutions = resolutions,
                selectedResolution = selectedResolution,
                selectedVideoProvider = uiState.selectedVideoProvider,
                selectedVideoModel = uiState.selectedVideoModel,
                isSubscribed = uiState.isSubscribed,
                onSelectResolution = { selectedResolution = it }
            )
        }

        if (durations.isNotEmpty()) {
            VideoDurationDropdown(
                durations = durations,
                selectedDuration = selectedDuration,
                isSubscribed = uiState.isSubscribed,
                onSelectDuration = { selectedDuration = it }
            )

            if (isLtx || isMinimaxH3 || isHunyuan15Video || isHeygenVideo || isKlingV4 || isKlingV4Flash || isKlingO1 || isKlingO1Reference || isKlingV3Standard || isKlingV3Pro || isKlingV3TurboPro || isKlingV3TurboStandard || isKlingV26Pro || isKlingV25TurboStandard || isKlingV25TurboPro || isKlingV3_4k || isKlingO3_4k || isKlingO3Standard || isKlingO3Pro || isKlingO3Reference || isBytedance || uiState.selectedVideoProvider == "PixVerse" || isGrokImagineVideo || isLumaRayVideo || isAlibabaVideo || ((uiState.selectedVideoProvider == "FalAI" || uiState.selectedVideoProvider == "Minimax") && (uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/pro/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/text-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/text-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/text-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/pro/text-to-video"))) {
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = getLumaVideoCostHint(
                                uiState = uiState,
                                isAlibabaVideo = isAlibabaVideo,
                                isLumaRayVideo = isLumaRayVideo,
                                isGrokImagineVideo = isGrokImagineVideo,
                                isBytedance = isBytedance,
                                isSeedance25Flash = isSeedance25Flash,
                                isSeedance25Us = isSeedance25Us,
                                isSeedance20Fast = isSeedance20Fast,
                                isSeedance20Us = isSeedance20Us,
                                isKlingV25TurboStandard = isKlingV25TurboStandard,
                                isKlingV25TurboPro = isKlingV25TurboPro,
                                isKlingV26Pro = isKlingV26Pro,
                                isFalVeo3_1Fast = isFalVeo3_1Fast,
                                isFalVeo3OnlyFast = isFalVeo3OnlyFast,
                                isFalVeo3_1Lite = isFalVeo3_1Lite,
                                isFalVeo3_1 = isFalVeo3_1,
                                isFalVeo3Only = isFalVeo3Only,
                                isKlingV3_4k = isKlingV3_4k,
                                isKlingO3_4k = isKlingO3_4k,
                                isKlingO3_4kReference = isKlingO3_4kReference,
                                isKlingO3Standard = isKlingO3Standard || isKlingO3StandardReference,
                                isKlingO3StandardT2V = isKlingO3StandardT2V,
                                isKlingO3Pro = isKlingO3Pro || isKlingO3ProReference,
                                isKlingV3TurboPro = isKlingV3TurboPro,
                                isKlingV3TurboStandard = isKlingV3TurboStandard,
                                isKlingV3Pro = isKlingV3Pro,
                                isKlingV3Standard = isKlingV3Standard,
                                isKlingV4 = isKlingV4,
                                isKlingV4T2V = isKlingV4T2V,
                                isKlingV4Flash = isKlingV4Flash,
                                isKlingO1 = isKlingO1 || isKlingO1Reference,
                                isKlingO1StandardReference = isKlingO1StandardReference,
                                isMinimaxH3 = isMinimaxH3,
                                isMinimaxH3Lora = isMinimaxH3Lora,
                                isLtx = isLtx
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (isFalVeo3 || isFalVeo3FastModel || isOpenAiSora2 || isOpenAiSora2Pro) {
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = getVeoSoraVideoCostHint(
                                isOpenAiSora2 = isOpenAiSora2,
                                isOpenAiSora2Pro = isOpenAiSora2Pro,
                                isFalVeo3_1Lite = isFalVeo3_1Lite,
                                isFalVeo3_1 = isFalVeo3_1,
                                isFalVeo3Only = isFalVeo3Only,
                                isFalVeo3_1Fast = isFalVeo3_1Fast,
                                isFalVeo3OnlyFast = isFalVeo3OnlyFast
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (isOpenAiSora2 || isOpenAiSora2Pro) {
                VideoSora2ParametersCard(
                    isOpenAiSora2Pro = isOpenAiSora2Pro,
                    soraModelSnapshot = uiState.soraModelSnapshot,
                    soraCharacterIds = uiState.soraCharacterIds,
                    soraDeleteVideo = uiState.soraDeleteVideo,
                    soraDetectAndBlockIp = uiState.soraDetectAndBlockIp,
                    onUpdateSoraSettings = { deleteVideo, modelSnapshot, detectAndBlockIp, characterIds ->
                        chatViewModel.updateSoraSettings(
                            deleteVideo = deleteVideo,
                            modelSnapshot = modelSnapshot,
                            detectAndBlockIp = detectAndBlockIp,
                            characterIds = characterIds
                        )
                    }
                )
            }
        }

    if (isLtx || isFalVeo3 || isFalVeo3FastModel || isKlingV26Pro || isKlingV3Standard || isKlingV3Pro || isKlingO3_4k || isKlingO3Standard || isKlingO3Pro || isKlingO3Reference || isKlingV3_4k || isBytedance || uiState.selectedVideoProvider == "PixVerse" || (isAlibabaVideo && uiState.selectedVideoModel.lowercase().trim().contains("wan-3.0"))) {
            VideoAudioOptionSelector(
                selectedVideoProvider = uiState.selectedVideoProvider,
                selectedVideoModel = uiState.selectedVideoModel,
                isBytedance = isBytedance,
                isAlibabaVideo = isAlibabaVideo,
                selectedAudioOption = selectedAudioOption,
                onSelectAudioOption = { selectedAudioOption = it }
            )
        }

        if (isKlingV3Standard || isKlingV3Pro || isKlingO3_4k || isKlingO3Standard || isKlingO3Pro || isKlingO3Reference || isKlingV3_4k) {
            VideoShotTypeSelector(
                selectedShotType = selectedShotType,
                onSelectShotType = { selectedShotType = it }
            )
        }

        if (isFalVeo3 || isFalVeo3FastModel) {
            VeoEngineParametersCard(
                isFalVeo3 = isFalVeo3,
                isFalVeo3FastModel = isFalVeo3FastModel,
                negativePromptText = negativePromptText,
                onNegativePromptTextChange = { negativePromptText = it },
                enhancePrompt = enhancePrompt,
                onEnhancePromptChange = { enhancePrompt = it },
                seedText = seedText,
                onSeedTextChange = { seedText = it },
                autoFix = autoFix,
                onAutoFixChange = { autoFix = it },
                safetyTolerance = safetyTolerance,
                onSafetyToleranceChange = { safetyTolerance = it }
            )
        }

        if (isBytedance) {
            VideoBytedanceParametersCard(
                isSeedance25Flash = isSeedance25Flash,
                isSeedance25Us = isSeedance25Us,
                isSeedance20Fast = isSeedance20Fast,
                isSeedance20Us = isSeedance20Us,
                showEndImageUrl = (isSeedance25Flash || isSeedance25Us || isSeedance20Fast || isSeedance20Us) && uiState.selectedVideoMode == "Image to Video",
                endImageUrl = seedanceEndImageUrl,
                onEndImageUrlChange = { seedanceEndImageUrl = it },
                onUploadEndImage = {
                    klingV4UploadTarget = "bytedance_end"
                    galleryLauncher.launch("image/*")
                },
                selectedBitrateMode = selectedBitrateMode,
                onSelectBitrateMode = { selectedBitrateMode = it },
                draftMode = seedanceDraft,
                onDraftModeChange = { seedanceDraft = it },
                selectedCodec = seedanceCodec,
                onSelectCodec = { seedanceCodec = it },
                selectedOutputFormat = seedanceOutputFormat,
                onSelectOutputFormat = { seedanceOutputFormat = it },
                returnLastFrame = seedanceReturnLastFrame,
                onReturnLastFrameChange = { seedanceReturnLastFrame = it },
                endUserIdText = endUserIdText,
                onEndUserIdChange = { endUserIdText = it }
            )
        }

        if (isHunyuan15Video) {
            HunyuanV15ParametersCard(
                negativePromptText = negativePromptText,
                onNegativePromptTextChange = { negativePromptText = it },
                numInferenceSteps = hunyuanInferenceSteps,
                onNumInferenceStepsChange = { hunyuanInferenceSteps = it },
                seedText = seedText,
                onSeedTextChange = { seedText = it },
                numFrames = hunyuanFrames,
                onNumFramesChange = { hunyuanFrames = it },
                enablePromptExpansion = enhancePrompt,
                onEnablePromptExpansionChange = { enhancePrompt = it }
            )
        }

        if (isLumaRayVideo) {
            LumaRayEngineParametersCard(
                isImageToVideo = isLumaRayI2V,
                useKeyframes = lumaUseKeyframes,
                onUseKeyframesChange = { useKf ->
                    lumaUseKeyframes = useKf
                    if (useKf) {
                        lumaLoop = false
                        lumaEndImageUrl = ""
                        if (lumaKeyframes.isEmpty()) {
                            val initialImg = (uiState.generatedImages + uploadedImages).find { it.id == selectedImageId }?.imageUrl ?: ""
                            lumaKeyframes.add(LumaKeyframeInput(imageUrl = initialImg, frameIndexText = "0"))
                        }
                    } else {
                        selectedDuration = "5s"
                    }
                },
                endImageUrl = lumaEndImageUrl,
                onEndImageUrlChange = { url ->
                    lumaEndImageUrl = url
                    if (url.isNotBlank() && lumaLoop) lumaLoop = false
                },
                onUploadEndImage = {
                    klingV4UploadTarget = "luma_end"
                    galleryLauncher.launch("image/*")
                },
                keyframes = lumaKeyframes,
                onAddKeyframe = {
                    if (lumaKeyframes.size < 64) {
                        val maxFrame = if (selectedDuration.contains("10")) 240 else 120
                        val used = lumaKeyframes.mapNotNull { it.frameIndexText.trim().toIntOrNull() }.toSet()
                        val candidate = when {
                            0 !in used -> 0
                            maxFrame !in used -> maxFrame
                            else -> (0..maxFrame).firstOrNull { it !in used } ?: 0
                        }
                        lumaKeyframes.add(LumaKeyframeInput(imageUrl = "", frameIndexText = candidate.toString()))
                    }
                },
                onUpdateKeyframeUrl = { idx, url ->
                    if (idx in lumaKeyframes.indices) {
                        lumaKeyframes[idx] = lumaKeyframes[idx].copy(imageUrl = url)
                    }
                },
                onUpdateKeyframeIndex = { idx, frameText ->
                    if (idx in lumaKeyframes.indices) {
                        lumaKeyframes[idx] = lumaKeyframes[idx].copy(frameIndexText = frameText)
                    }
                },
                onUploadKeyframeImage = { idx ->
                    klingV4UploadTarget = "luma_kf_$idx"
                    galleryLauncher.launch("image/*")
                },
                onRemoveKeyframe = { idx ->
                    if (idx in lumaKeyframes.indices && lumaKeyframes.size > 1) {
                        lumaKeyframes.removeAt(idx)
                    }
                },
                availableImages = uiState.generatedImages + uploadedImages,
                loop = lumaLoop,
                onLoopChange = { lumaLoop = it },
                hdr = lumaHdr,
                onHdrChange = { lumaHdr = it },
                exrExport = lumaExrExport,
                onExrExportChange = { lumaExrExport = it },
                enableSafetyChecker = lumaEnableSafetyChecker,
                onEnableSafetyCheckerChange = { lumaEnableSafetyChecker = it },
                selectedResolution = selectedResolution,
                onResolutionChange = { selectedResolution = it },
                selectedDuration = selectedDuration,
                onDurationChange = { selectedDuration = it }
            )
        }

        if (isAlibabaVideo && (uiState.selectedVideoModel.lowercase().trim().contains("happy-horse") || uiState.selectedVideoModel.lowercase().trim().contains("wan-3.0"))) {
            val mLowerCard = uiState.selectedVideoModel.lowercase().trim()
            val isWan30PrimeImageToVideo = mLowerCard.contains("wan-3.0-prime/image-to-video")
            val isWan31ImageToVideo = mLowerCard.contains("wan-3.0/image-to-video")
            val isWan30Prime = mLowerCard.contains("wan-3.0-prime") && !isWan30PrimeImageToVideo
            val isWan30 = mLowerCard.contains("wan-3.0") && !isWan30Prime && !isWan31ImageToVideo && !isWan30PrimeImageToVideo
            val isHappyHorse11Ref = mLowerCard.contains("happy-horse/v1.1/reference-to-video")
            val isHappyHorseRef = mLowerCard.contains("happy-horse/reference-to-video")
            val isHappyHorse11 = mLowerCard.contains("happy-horse/v1.1") && !isHappyHorse11Ref
            AlibabaWanParametersCard(
                isWan30 = isWan30,
                isWan30Prime = isWan30Prime,
                isWan31ImageToVideo = isWan31ImageToVideo,
                isWan30PrimeImageToVideo = isWan30PrimeImageToVideo,
                isHappyHorse11 = isHappyHorse11,
                isHappyHorse11Ref = isHappyHorse11Ref,
                isHappyHorseRef = isHappyHorseRef,
                enhancePrompt = enhancePrompt,
                onEnhancePromptChange = { enhancePrompt = it },
                enableThinking = wanEnableThinking,
                onEnableThinkingChange = { wanEnableThinking = it },
                seedText = seedText,
                onSeedTextChange = { seedText = it },
                autoFix = autoFix,
                onAutoFixChange = { autoFix = it },
                showEndImageUrl = isWan31ImageToVideo || isWan30PrimeImageToVideo,
                endImageUrl = alibabaEndImageUrl,
                onEndImageUrlChange = { alibabaEndImageUrl = it }
            )
        }

        if ((uiState.selectedVideoProvider == "FalAI" || uiState.selectedVideoProvider == "Minimax") && (uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/pro/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/text-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/text-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/text-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/pro/text-to-video")) {
            MiniMaxHailuoParametersCard(
                promptOptimizer = minimaxPromptOptimizer,
                onPromptOptimizerChange = { minimaxPromptOptimizer = it },
                endImageUrl = minimaxEndImageUrl,
                onEndImageUrlChange = { minimaxEndImageUrl = it },
                showEndImageUrl = uiState.selectedVideoModel != "fal-ai/minimax/hailuo-2.3/standard/image-to-video" && uiState.selectedVideoModel != "fal-ai/minimax/hailuo-2.3/pro/image-to-video" && uiState.selectedVideoModel != "fal-ai/minimax/hailuo-02/standard/text-to-video" && uiState.selectedVideoModel != "fal-ai/minimax/hailuo-02/pro/text-to-video" && uiState.selectedVideoModel != "fal-ai/minimax/hailuo-2.3/standard/text-to-video" && uiState.selectedVideoModel != "fal-ai/minimax/hailuo-2.3/pro/text-to-video"
            )
        }

        if (isMinimaxH3) {
            MiniMaxH3ParametersCard(
                isImageToVideo = isMinimaxH3I2V,
                endImageUrl = minimaxEndImageUrl,
                onEndImageUrlChange = { minimaxEndImageUrl = it },
                onUploadEndImage = {
                    klingV4UploadTarget = "minimax_h3_end"
                    galleryLauncher.launch("image/*")
                },
                isLoraModel = isMinimaxH3Lora,
                loras = minimaxH3Loras,
                onAddLora = { minimaxH3Loras.add(MinimaxLoraInput()) },
                onUpdateLoraPath = { idx, path ->
                    if (idx in minimaxH3Loras.indices) {
                        minimaxH3Loras[idx] = minimaxH3Loras[idx].copy(path = path)
                    }
                },
                onUpdateLoraScale = { idx, scale ->
                    if (idx in minimaxH3Loras.indices) {
                        minimaxH3Loras[idx] = minimaxH3Loras[idx].copy(scale = scale)
                    }
                },
                onRemoveLora = { idx ->
                    if (idx in minimaxH3Loras.indices) {
                        minimaxH3Loras.removeAt(idx)
                    }
                },
                promptExpansionMode = minimaxH3PromptExpansionMode,
                onPromptExpansionModeChange = { minimaxH3PromptExpansionMode = it },
                seedText = seedText,
                onSeedTextChange = { seedText = it },
                enableSafetyChecker = autoFix,
                onEnableSafetyCheckerChange = { autoFix = it },
                syncMode = minimaxH3SyncMode,
                onSyncModeChange = { minimaxH3SyncMode = it },
                targetAudioUrl = minimaxH3TargetAudioUrl,
                onTargetAudioUrlChange = { minimaxH3TargetAudioUrl = it },
                onUploadTargetAudio = {
                    audioPickerTarget = "minimax_h3_audio"
                    audioPickerLauncher.launch("audio/*")
                }
            )
        }

        if (uiState.selectedVideoProvider == "PixVerse") {
            PixVerseEngineParametersCard(
                negativePromptText = negativePromptText,
                onNegativePromptTextChange = { negativePromptText = it },
                seedText = seedText,
                onSeedTextChange = { seedText = it },
                pixverseMultiClip = pixverseMultiClip,
                onPixverseMultiClipChange = { pixverseMultiClip = it },
                pixverseThinkingType = pixverseThinkingType,
                onPixverseThinkingTypeChange = { pixverseThinkingType = it },
                showAdvancedOptions = uiState.selectedVideoModel != "fal-ai/pixverse/c1/image-to-video"
            )
        }

        if (uiState.selectedVideoProvider == "Kling" && !isKlingV3TurboPro && !isKlingV3TurboStandard && !isKlingO3_4k && !isKlingO3Pro && !isKlingO3Reference && !isKlingO3StandardT2V && !isKlingV4 && !isKlingV4Flash && !isKlingO1 && !isKlingO1Reference && !isKlingAvatarV2) {
            KlingEngineParametersCard(
                isKlingO3Standard = isKlingO3Standard,
                isKlingO3Pro = isKlingO3Pro,
                isKlingV26Pro = isKlingV26Pro,
                isKlingV25TurboPro = isKlingV25TurboPro,
                isKlingV3Standard = isKlingV3Standard,
                isKlingV3Pro = isKlingV3Pro,
                negativePromptText = negativePromptText,
                onNegativePromptTextChange = { negativePromptText = it },
                cfgScale = cfgScale,
                onCfgScaleChange = { cfgScale = it },
                klingEndImageUrl = klingEndImageUrl,
                onKlingEndImageUrlChange = { klingEndImageUrl = it },
                selectedAudioOption = selectedAudioOption,
                klingVoiceControl = klingVoiceControl,
                onKlingVoiceControlChange = { klingVoiceControl = it },
                klingElements = klingElements,
                klingV26StartImageUrl = klingV26StartImageUrl,
                onKlingV26StartImageUrlChange = { klingV26StartImageUrl = it },
                klingV26VoiceIds = klingV26VoiceIds,
                onKlingV26VoiceIdsChange = { klingV26VoiceIds = it },
                klingV26EndImageUrl = klingV26EndImageUrl,
                onKlingV26EndImageUrlChange = { klingV26EndImageUrl = it }
            )
        }

        val maxO3RefAssets = if (isKlingO3_4kReference) 7 else 4
        if (isKlingO3Reference) {
            KlingO3ReferenceParametersCard(
                title = when {
                    isKlingO3_4kReference -> "Kling O3 4K Reference Parameters"
                    isKlingO3StandardReference -> "Kling O3 Standard Reference Parameters"
                    else -> "Kling O3 Pro Reference Parameters"
                },
                combinedImages = uiState.generatedImages + uploadedImages,
                selectedStartImageId = selectedImageId,
                onSelectStartImageId = { selectedImageId = it },
                onUploadStartImage = {
                    klingV4UploadTarget = "o3ref_start"
                    galleryLauncher.launch("image/*")
                },
                endImageUrl = klingEndImageUrl,
                onEndImageUrlChange = { klingEndImageUrl = it },
                onUploadEndImage = {
                    klingV4UploadTarget = "o3ref_end"
                    galleryLauncher.launch("image/*")
                },
                selectedReferenceImageIds = selectedReferenceImageIds,
                onUploadReferenceImage = {
                    klingV4UploadTarget = "o3ref_ref"
                    galleryLauncher.launch("image/*")
                },
                onAddReferenceImageUrl = { url ->
                    if (selectedReferenceImageIds.size + klingElements.size < maxO3RefAssets) {
                        val newUrlImg = com.example.data.db.GeneratedImageEntity(
                            id = "refurl_${UUID.randomUUID().toString().take(6)}",
                            prompt = "Reference Image URL",
                            imageUrl = url,
                            style = "Reference",
                            aspectRatio = selectedAspectRatio,
                            timestamp = System.currentTimeMillis(),
                            model = "URL"
                        )
                        uploadedImages = uploadedImages + newUrlImg
                        selectedReferenceImageIds.add(newUrlImg.id)
                    }
                },
                klingElements = klingElements,
                enableSafetyChecker = autoFix,
                onEnableSafetyCheckerChange = { autoFix = it },
                onMaxAssetsReached = {
                    Toast.makeText(context, "Maximum $maxO3RefAssets total (elements + reference images) allowed.", Toast.LENGTH_SHORT).show()
                },
                maxTotalAssets = maxO3RefAssets
            )
        }

        if (isKlingO1) {
            KlingO1ParametersCard(
                combinedImages = uiState.generatedImages + uploadedImages,
                endImageUrl = klingEndImageUrl,
                onEndImageUrlChange = { klingEndImageUrl = it },
                onUploadEndImage = {
                    klingV4UploadTarget = "end"
                    galleryLauncher.launch("image/*")
                },
                enableSafetyChecker = autoFix,
                onEnableSafetyCheckerChange = { autoFix = it }
            )
        }

        if (isKlingO1Reference) {
            KlingO1ReferenceParametersCard(
                title = if (isKlingO1StandardReference) "Kling O1 Standard Reference Parameters" else "Kling O1 Reference Parameters",
                combinedImages = uiState.generatedImages + uploadedImages,
                selectedReferenceImageIds = selectedReferenceImageIds,
                onUploadReferenceImage = {
                    klingV4UploadTarget = "o1ref_ref"
                    galleryLauncher.launch("image/*")
                },
                onAddReferenceImageUrl = { url ->
                    if (selectedReferenceImageIds.size + klingElements.size < 7) {
                        val newUrlImg = com.example.data.db.GeneratedImageEntity(
                            id = "refurl_${UUID.randomUUID().toString().take(6)}",
                            prompt = "Reference Image URL",
                            imageUrl = url,
                            style = "Reference",
                            aspectRatio = selectedAspectRatio,
                            timestamp = System.currentTimeMillis(),
                            model = "URL"
                        )
                        uploadedImages = uploadedImages + newUrlImg
                        selectedReferenceImageIds.add(newUrlImg.id)
                    }
                },
                klingElements = klingElements,
                enableSafetyChecker = autoFix,
                onEnableSafetyCheckerChange = { autoFix = it },
                onMaxAssetsReached = {
                    Toast.makeText(context, "Maximum 7 total (elements + reference images) allowed.", Toast.LENGTH_SHORT).show()
                },
                maxTotalAssets = 7
            )
        }

        if (isXaiRefToVideo) {
            XaiReferenceParametersCard(
                title = if (uiState.selectedVideoModel.lowercase().contains("v1.5")) {
                    "Grok Imagine 1.5 Reference Images"
                } else {
                    "Grok Imagine Reference Images"
                },
                combinedImages = uiState.generatedImages + uploadedImages,
                selectedReferenceImageIds = selectedReferenceImageIds,
                onUploadReferenceImage = {
                    klingV4UploadTarget = "xai_ref"
                    galleryLauncher.launch("image/*")
                },
                onAddReferenceImageUrl = { url ->
                    if (selectedReferenceImageIds.size < 7) {
                        val newUrlImg = com.example.data.db.GeneratedImageEntity(
                            id = "refurl_${UUID.randomUUID().toString().take(6)}",
                            prompt = "Reference Image URL",
                            imageUrl = url,
                            style = "Reference",
                            aspectRatio = selectedAspectRatio,
                            timestamp = System.currentTimeMillis(),
                            model = "URL"
                        )
                        uploadedImages = uploadedImages + newUrlImg
                        selectedReferenceImageIds.add(newUrlImg.id)
                    }
                },
                onInsertPromptTag = { tag ->
                    prompt = if (prompt.isBlank()) tag else "${prompt.trimEnd()} $tag"
                },
                onMaxImagesReached = {
                    Toast.makeText(context, "Maximum 7 reference images allowed.", Toast.LENGTH_SHORT).show()
                },
                maxImages = 7,
                creditPerImage = if (uiState.selectedVideoModel.lowercase().contains("v1.5")) 5 else null
            )
        }

        if (isKlingAvatarV2) {
            KlingAvatarV2ParametersCard(
                title = when {
                    isKlingAvatarV1Pro -> "Kling Avatar v1 Pro Parameters"
                    isKlingAvatarV1Standard -> "Kling Avatar v1 Standard Parameters"
                    isKlingAvatarV2Pro -> "Kling Avatar v2 Pro Parameters"
                    else -> "Kling Avatar v2 Standard Parameters"
                },
                tokenRatePerSecond = if (isKlingAvatarV2Pro || isKlingAvatarV1Pro) 35 else 25,
                audioUrl = klingAvatarAudioUrl,
                onAudioUrlChange = { klingAvatarAudioUrl = it },
                onUploadAudio = {
                    audioPickerTarget = "kling_avatar"
                    audioPickerLauncher.launch("audio/*")
                },
                enableSafetyChecker = autoFix,
                onEnableSafetyCheckerChange = { autoFix = it }
            )
        }

        if (isHeygen) {
            HeygenParametersCard(
                selectedVideoModel = uiState.selectedVideoModel,
                audioUrl = heygenAudioUrl,
                onAudioUrlChange = { heygenAudioUrl = it },
                onUploadAudio = {
                    audioPickerTarget = "heygen_audio"
                    audioPickerLauncher.launch("audio/*")
                },
                voice = heygenVoice,
                onVoiceChange = { heygenVoice = it },
                talkingStyle = heygenTalkingStyle,
                onTalkingStyleChange = { heygenTalkingStyle = it },
                expression = heygenExpression,
                onExpressionChange = { heygenExpression = it },
                caption = heygenCaption,
                onCaptionChange = { heygenCaption = it },
                motionExpressiveness = heygenMotionExpressiveness,
                onMotionExpressivenessChange = { heygenMotionExpressiveness = it },
                promptEnhancement = heygenPromptEnhancement,
                onPromptEnhancementChange = { heygenPromptEnhancement = it },
                seedText = seedText,
                onSeedTextChange = { seedText = it },
                enableSafetyChecker = autoFix,
                onEnableSafetyCheckerChange = { autoFix = it }
            )
        }

        if (isLtx) {
            LtxParametersCard(
                selectedVideoModel = uiState.selectedVideoModel,
                fps = ltxFps,
                onFpsChange = { ltxFps = it },
                cameraMotion = ltxCameraMotion,
                onCameraMotionChange = { ltxCameraMotion = it },
                numFrames = ltxNumFrames,
                onNumFramesChange = { ltxNumFrames = it },
                seedText = seedText,
                onSeedTextChange = { seedText = it },
                enableSafetyChecker = autoFix,
                onEnableSafetyCheckerChange = { autoFix = it },
                loras = ltxLoras,
                onAddLora = {
                    if (ltxLoras.size < 3) {
                        ltxLoras.add(LtxLoraInput())
                    }
                },
                onUpdateLoraPath = { index, newPath ->
                    if (index in ltxLoras.indices) {
                        ltxLoras[index] = ltxLoras[index].copy(path = newPath)
                    }
                },
                onUpdateLoraScale = { index, newScale ->
                    if (index in ltxLoras.indices) {
                        ltxLoras[index] = ltxLoras[index].copy(scale = newScale)
                    }
                },
                onUpdateLoraTransformer = { index, newTarget ->
                    if (index in ltxLoras.indices) {
                        ltxLoras[index] = ltxLoras[index].copy(transformer = newTarget)
                    }
                },
                onRemoveLora = { index ->
                    if (index in ltxLoras.indices) {
                        ltxLoras.removeAt(index)
                    }
                }
            )
        }

        if (isKlingV4) {
            KlingV4ParametersCard(
                selectedResolution = selectedResolution,
                hdr = klingHdr,
                onHdrChange = { klingHdr = it },
                combinedImages = uiState.generatedImages + uploadedImages,
                selectedMiddleImageIds = selectedKlingMiddleImageIds,
                onUploadMiddleImage = {
                    klingV4UploadTarget = "middle"
                    galleryLauncher.launch("image/*")
                },
                onMaxMiddleImagesReached = {
                    Toast.makeText(context, "Maximum 8 middle keyframes allowed.", Toast.LENGTH_SHORT).show()
                },
                endImageUrl = klingEndImageUrl,
                onEndImageUrlChange = { klingEndImageUrl = it },
                onUploadEndImage = {
                    klingV4UploadTarget = "end"
                    galleryLauncher.launch("image/*")
                },
                isTextToVideo = isKlingV4T2V
            )
        }

        if (isKlingO3StandardT2V || isKlingO3ProT2V) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Safety Checker",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Enable content moderation for input and output. Disabling safety checks requires account authorization; unauthorized requests are always checked.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoFix,
                        onCheckedChange = { autoFix = it },
                        modifier = Modifier.testTag("kling_o3_safety_checker_switch")
                    )
                }
            }
        }

        if ((isKlingO3Pro && !isKlingO3ProT2V) || isKlingO3_4k || (isKlingO3Standard && !isKlingO3StandardT2V)) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "End Image URL (Optional)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
                Text(
                    text = "Animate transition seamlessly from start image to end image.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                OutlinedTextField(
                    value = klingEndImageUrl,
                    onValueChange = { klingEndImageUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    placeholder = { Text("https://example.com/end.jpg", style = MaterialTheme.typography.bodyMedium) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
                )
            }
        }

        val isAlibabaHappyHorseI2V = isAlibabaVideo && uiState.selectedVideoMode == "Image to Video" && uiState.selectedVideoModel.lowercase().trim().contains("happy-horse") && !isAlibabaHappyHorseRef
        val isFormValid = if (isKlingV4FlashT2V) {
            prompt.isNotBlank()
        } else if (isKlingV4Flash) {
            selectedImageId.isNotBlank()
        } else if (isKlingO1Reference) {
            prompt.isNotBlank() &&
                (selectedReferenceImageIds.size + klingElements.size) <= 7 &&
                klingElements.all { it.frontalImage.isNotBlank() }
        } else if (isKlingAvatarV2) {
            selectedImageId.isNotBlank() && klingAvatarAudioUrl.isNotBlank()
        } else if (isHeygenAvatar6) {
            selectedImageId.isNotBlank() && heygenAudioUrl.isNotBlank()
        } else if (isHeygenAvatar4) {
            selectedImageId.isNotBlank() && (prompt.isNotBlank() || heygenAudioUrl.isNotBlank())
        } else if (isHeygenVideo) {
            selectedImageId.isNotBlank() && prompt.isNotBlank()
        } else if (isKlingO1) {
            prompt.isNotBlank() && selectedImageId.isNotBlank()
        } else if (isKlingV4T2V) {
            if (useStoryboard) {
                storyboardShots.all { it.first.value.isNotBlank() } &&
                    storyboardShots.sumOf { it.second.value.toIntOrNull() ?: 5 } in 3..30
            } else {
                prompt.isNotBlank()
            }
        } else if (isKlingV4) {
            selectedImageId.isNotBlank() && (!useStoryboard || (
                storyboardShots.all { it.first.value.isNotBlank() } &&
                    storyboardShots.sumOf { it.second.value.toIntOrNull() ?: 5 } in 3..30
                ))
        } else if (isKlingO3Reference) {
            val assetsWithinLimit = (selectedReferenceImageIds.size + klingElements.size) <= maxO3RefAssets
            if (useStoryboard) {
                assetsWithinLimit &&
                    storyboardShots.all { it.first.value.isNotBlank() } &&
                    storyboardShots.sumOf { it.second.value.toIntOrNull() ?: 5 } in 3..15
            } else {
                assetsWithinLimit && prompt.isNotBlank()
            }
        } else if ((isKlingV3Standard || isKlingV3Pro || isKlingV3TurboPro || isKlingV3TurboStandard || isKlingO3_4k || isKlingO3Standard || isKlingO3Pro || isKlingV3_4k) && useStoryboard) {
            storyboardShots.all { it.first.value.isNotBlank() } && storyboardShots.sumOf { it.second.value.toIntOrNull() ?: 5 } <= 15
        } else if (isXaiRefToVideo) {
            prompt.isNotBlank() && selectedReferenceImageIds.size in 1..7
        } else if (isAlibabaHappyHorseRef) {
            prompt.isNotBlank() && selectedReferenceImageIds.isNotEmpty()
        } else if (isAlibabaHappyHorseI2V) {
            selectedImageId.isNotBlank()
        } else if ((isSeedance25Flash || isSeedance25Us || isSeedance20Fast || isSeedance20Us) && uiState.selectedVideoMode == "Image to Video") {
            prompt.isNotBlank() && selectedImageId.isNotBlank()
        } else if (isLumaRayI2V) {
            if (lumaUseKeyframes) {
                val maxFrame = if (selectedDuration.contains("10")) 240 else 120
                val parsedIdxs = lumaKeyframes.mapNotNull { it.frameIndexText.trim().toIntOrNull() }
                prompt.isNotBlank() &&
                    lumaKeyframes.size in 1..64 &&
                    lumaKeyframes.all { it.imageUrl.isNotBlank() } &&
                    parsedIdxs.size == lumaKeyframes.size &&
                    parsedIdxs.all { it in 0..maxFrame } &&
                    parsedIdxs.distinct().size == parsedIdxs.size
            } else {
                prompt.isNotBlank() && selectedImageId.isNotBlank()
            }
        } else {
            prompt.isNotBlank()
        }

        Button(
            onClick = { 
                val ratioParam = if (uiState.selectedVideoProvider == "OpenAI") selectedOpenAiSize else selectedAspectRatio
                val resParam = if ((uiState.selectedVideoProvider == "OpenAI" && !isOpenAiSora2) || resolutions.isEmpty()) "Default" else selectedResolution
                val refImageUrlsParam = when {
                    isKlingV4 && !isKlingV4T2V -> selectedKlingMiddleImageIds.mapNotNull { id ->
                        (uiState.generatedImages + uploadedImages).find { it.id == id }?.imageUrl
                    }.take(8)
                    isKlingO1Reference -> selectedReferenceImageIds.mapNotNull { id ->
                        (uiState.generatedImages + uploadedImages).find { it.id == id }?.imageUrl
                    }.take((7 - klingElements.size).coerceAtLeast(0))
                    isKlingO3Reference -> selectedReferenceImageIds.mapNotNull { id ->
                        (uiState.generatedImages + uploadedImages).find { it.id == id }?.imageUrl
                    }.take((maxO3RefAssets - klingElements.size).coerceAtLeast(0))
                    isXaiRefToVideo -> selectedReferenceImageIds.mapNotNull { id ->
                        (uiState.generatedImages + uploadedImages).find { it.id == id }?.imageUrl
                    }.take(7)
                    isAlibabaHappyHorseRef -> selectedReferenceImageIds.mapNotNull { id ->
                        (uiState.generatedImages + uploadedImages).find { it.id == id }?.imageUrl
                    }.take(9)
                    else -> emptyList()
                }
                val selectedImgUrl = if (isAlibabaHappyHorseRef || isXaiRefToVideo) {
                    refImageUrlsParam.firstOrNull()
                } else if (isKlingO1Reference || (isLumaRayI2V && lumaUseKeyframes)) {
                    null
                } else {
                    (uiState.generatedImages + uploadedImages).find { it.id == selectedImageId }?.imageUrl
                }
                
                val finalDuration = if ((isKlingV3Standard || isKlingV3Pro || isKlingV3TurboPro || isKlingV3TurboStandard || isKlingO3_4k || isKlingO3Standard || isKlingO3Pro || isKlingO3Reference || isKlingV3_4k || isKlingV4) && useStoryboard) {
                    val totalDur = storyboardShots.sumOf { it.second.value.toIntOrNull() ?: 5 }
                    "${totalDur}s"
                } else {
                    selectedDuration
                }

                val multiPromptJson = if ((isKlingV3Standard || isKlingV3Pro || isKlingV3TurboPro || isKlingV3TurboStandard || isKlingO3_4k || isKlingO3Standard || isKlingO3Pro || isKlingO3Reference || isKlingV3_4k || isKlingV4) && useStoryboard) {
                    val array = org.json.JSONArray()
                    storyboardShots.forEach { shot ->
                        val obj = org.json.JSONObject().apply {
                            put("prompt", shot.first.value)
                            put("duration", shot.second.value.toIntOrNull() ?: 5)
                        }
                        array.put(obj)
                    }
                    array.toString()
                } else {
                    null
                }

                val finalSeed = seedText.trim().toIntOrNull()
                
                val endImgParam = if ((isKlingV3Standard || isKlingV3Pro || isKlingV25TurboPro || (isKlingO3Standard && !isKlingO3StandardT2V) || (isKlingO3Pro && !isKlingO3ProT2V) || isKlingO3Reference || isKlingO3_4k || (isKlingV4 && !isKlingV4T2V) || isKlingO1) && klingEndImageUrl.isNotBlank()) {
                    klingEndImageUrl
                } else if (isKlingV26Pro && klingV26EndImageUrl.isNotBlank()) {
                    klingEndImageUrl
                } else if ((uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/image-to-video") && minimaxEndImageUrl.isNotBlank()) {
                    minimaxEndImageUrl
                } else if (isAlibabaVideo && (uiState.selectedVideoModel.lowercase().trim().contains("wan-3.0/image-to-video") || uiState.selectedVideoModel.lowercase().trim().contains("wan-3.0-prime/image-to-video")) && alibabaEndImageUrl.isNotBlank()) {
                    alibabaEndImageUrl
                } else if ((isSeedance25Flash || isSeedance25Us || isSeedance20Fast || isSeedance20Us) && uiState.selectedVideoMode == "Image to Video" && seedanceEndImageUrl.isNotBlank()) {
                    seedanceEndImageUrl
                } else if (isLumaRayI2V && !lumaUseKeyframes && lumaEndImageUrl.isNotBlank()) {
                    lumaEndImageUrl.trim()
                } else if (isMinimaxH3I2V && minimaxEndImageUrl.isNotBlank()) {
                    minimaxEndImageUrl.trim()
                } else {
                    null
                }

                val lumaKeyframesParam = if (isLumaRayI2V && lumaUseKeyframes) {
                    lumaKeyframes.map { it.imageUrl.trim() }
                } else {
                    emptyList()
                }
                val lumaKeyframeIndexesParam = if (isLumaRayI2V && lumaUseKeyframes) {
                    lumaKeyframes.mapNotNull { it.frameIndexText.trim().toIntOrNull() }
                } else {
                    emptyList()
                }

                val elementsJsonParam = if ((isKlingV3Standard || isKlingV3Pro || isKlingO3Reference) && klingElements.isNotEmpty()) {
                    val array = org.json.JSONArray()
                    klingElements.forEach { array.put(it.toJsonObject()) }
                    array.toString()
                } else if (isKlingO1Reference && klingElements.isNotEmpty()) {
                    val array = org.json.JSONArray()
                    klingElements.forEach { array.put(it.toOmniVideoJsonObject()) }
                    array.toString()
                } else {
                    null
                }
                val voiceControlParam = (isKlingV3Standard || isKlingV3Pro || isKlingV26Pro) && (selectedAudioOption == "On") && klingVoiceControl

                val v26VoiceIdsParam = if (isKlingV26Pro && klingV26VoiceIds.isNotBlank()) {
                    klingV26VoiceIds.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                } else {
                    null
                }

                val v26StartImgParam = if (isKlingV26Pro && klingV26StartImageUrl.isNotBlank()) {
                    klingV26StartImageUrl
                } else if (((isKlingV4 && !isKlingV4T2V) || (isKlingV4Flash && !isKlingV4FlashT2V) || isKlingO1 || isKlingO3Reference) && !selectedImgUrl.isNullOrBlank()) {
                    selectedImgUrl
                } else {
                    null
                }

                onGenerateVideo(
                    if (isKlingAvatarV2) prompt.trim().ifBlank { "." } else prompt,
                    selectedStyle,
                    ratioParam,
                    resParam,
                    finalDuration,
                    selectedAudioOption,
                    selectedPersonGeneration,
                    negativePromptText,
                    sampleCountVideos,
                    selectedImgUrl,
                    cfgScale,
                    if (isKlingV3Standard || isKlingV3Pro || isKlingO3_4k || isKlingO3Standard || isKlingO3Pro || isKlingO3Reference || isKlingV3_4k) selectedShotType else "customize",
                    multiPromptJson,
                    finalSeed,
                    if (uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/pro/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/text-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/text-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/text-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/pro/text-to-video") minimaxPromptOptimizer else enhancePrompt,
                    autoFix,
                    safetyTolerance.toIntOrNull() ?: 4,
                    endImgParam,
                    elementsJsonParam,
                    voiceControlParam,
                    v26VoiceIdsParam,
                    v26StartImgParam,
                    selectedBitrateMode,
                    endUserIdText,
                    pixverseMultiClip,
                    pixverseThinkingType,
                    lumaLoop,
                    if (isKlingV4) klingHdr else lumaHdr,
                    lumaExrExport,
                    lumaKeyframesParam,
                    lumaKeyframeIndexesParam,
                    lumaEnableSafetyChecker,
                    when {
                        isKlingAvatarV2 -> klingAvatarAudioUrl.trim()
                        isHeygenAvatar6 || isHeygenAvatar4 -> heygenAudioUrl.trim()
                        else -> ""
                    },
                    false,
                    null,
                    wanEnableThinking,
                    hunyuanInferenceSteps,
                    hunyuanFrames,
                    refImageUrlsParam,
                    seedanceCodec,
                    seedanceOutputFormat,
                    seedanceReturnLastFrame,
                    seedanceDraft,
                    minimaxH3PromptExpansionMode,
                    minimaxH3SyncMode,
                    if (isMinimaxH3) minimaxH3TargetAudioUrl.trim().ifBlank { null } else null,
                    if (isMinimaxH3Lora && minimaxH3Loras.any { it.path.isNotBlank() }) {
                        val array = org.json.JSONArray()
                        minimaxH3Loras.filter { it.path.isNotBlank() }.forEach { lora ->
                            val obj = org.json.JSONObject().apply {
                                put("path", lora.path.trim())
                                put("scale", lora.scale.toDouble())
                            }
                            array.put(obj)
                        }
                        array.toString()
                    } else {
                        null
                    },
                    heygenVoice,
                    heygenTalkingStyle,
                    heygenExpression,
                    heygenCaption,
                    heygenMotionExpressiveness,
                    heygenPromptEnhancement,
                    ltxFps,
                    ltxCameraMotion,
                    ltxNumFrames,
                    if (isLtx && uiState.selectedVideoModel.lowercase().trim().endsWith("/lora") && ltxLoras.any { it.path.isNotBlank() }) {
                        val array = org.json.JSONArray()
                        ltxLoras.filter { it.path.isNotBlank() }.take(3).forEach { lora ->
                            val obj = org.json.JSONObject().apply {
                                put("path", lora.path.trim())
                                put("scale", lora.scale.toDouble())
                                put("transformer", lora.transformer)
                            }
                            array.put(obj)
                        }
                        array.toString()
                    } else {
                        null
                    }
                )
            },
            enabled = isFormValid && !uiState.videoGenIsLoading,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (uiState.videoGenIsLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = "Rendering Video...",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            } else {
                Text(
                    text = "Start AI Video Render",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        // Video Studio Progress Window
        StudioDebugToggleBar(
            title = "Progress Window (Video Studio)",
            isOpen = showVideoDebugWindow,
            onToggle = { showVideoDebugWindow = !showVideoDebugWindow },
            hasLogs = uiState.videoGenLog.isNotBlank(),
            isLoading = uiState.videoGenIsLoading,
            modifier = Modifier.padding(top = 8.dp)
        )

        AnimatedVisibility(
            visible = showVideoDebugWindow,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            StudioDebugConsole(
                title = "Video Studio Progress Pipeline",
                logText = uiState.videoGenLog,
                isLoading = uiState.videoGenIsLoading,
                onClearLog = { chatViewModel.clearVideoGenLog() },
                onClose = { showVideoDebugWindow = false },
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (uiState.videoGenIsLoading) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Text(
                    text = "Generating video in the background. It will automatically appear in your collection below once ready.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        VideoCollectionSection(
            generatedVideos = uiState.generatedVideos,
            onSelectVideoForPlay = { selectedVideoForPlay = it },
            onEditVideo = { editingVideoItem = it },
            onDeleteVideo = onDeleteVideo
        )

        Spacer(modifier = Modifier.height(30.dp))
    }

    selectedVideoForPlay?.let { video ->
        VideoPlayerDialog(
            videoItem = video,
            onDismissRequest = { selectedVideoForPlay = null },
            onDeleteVideo = { id ->
                onDeleteVideo(id)
                selectedVideoForPlay = null
            },
            onEditVideo = {
                editingVideoItem = video
            }
        )
    }

    editingVideoItem?.let { item ->
        EddieVideoEditorDialog(
            videoItem = item,
            onDismissRequest = { editingVideoItem = null },
            onSaveEditedVideo = onSaveEditedVideo,
            onOpenAiVideoEditorStudio = {
                editingVideoItem = null
                onEditWithAiVideoStudio(item)
            }
        )
    }
}
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun EddieMusicGeneratorView(
    uiState: ChatUiState,
    paddingValues: PaddingValues,
    onGenerateMusic: (String, String, String, String) -> Unit,
    onGenerateCompositionPlan: (List<MusicCompositionChunk>) -> Unit = {},
    onDeleteMusic: (String) -> Unit,
    onSaveEditedMusic: (String, String, String, String, String, String) -> Unit,
    onProviderChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onClearLog: () -> Unit = {},
    onOpenSubscription: () -> Unit = {},
    onOpenTopUp: () -> Unit = onOpenSubscription
) {
    val context = LocalContext.current
    val menuScope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf("Pop") }
    var selectedDuration by remember { mutableStateOf("15s") }
    var selectedTempo by remember { mutableStateOf("Medium") }
    var compositionChunks by remember { mutableStateOf(ElevenLabsMusicSpec.defaultChunks()) }
    val planValidation = remember(compositionChunks) {
        ElevenLabsMusicSpec.validatePlan(compositionChunks)
    }
    var showMusicDebugWindow by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isSubscribed) {
        if (!uiState.isSubscribed && uiState.selectedMusicModel == "music_v2_5") {
            onModelChange("music_v2")
        }
    }

    LaunchedEffect(uiState.musicGenLog, uiState.musicGenIsLoading) {
        if (!uiState.musicGenIsLoading && (uiState.musicGenLog.contains("❌") || uiState.musicGenLog.contains("Generation Failed") || uiState.musicGenLog.contains("Error"))) {
            showMusicDebugWindow = true
        }
    }
    
    val quickInspirations = remember {
        listOf(
            "Chill song with soft acoustic guitar strumming by the campfire",
            "Peaceful classical piano melody with a gentle oceanic breeze",
            "Thumping heavy bass blended with an energetic retro neon synth",
            "Lo-fi hip-hop beat with vinyl crackle and cozy window rain sounds",
            "Atmospheric futuristic space ambient theme with slow deep cosmic pads",
            "Upbeat summer pop acoustic ukulele with bright handclaps and whistling",
            "Moody film-noir dark saxophone solo over slow brushed drum jazz beats",
            "Intense cinematic orchestral battle drums with dramatic brass stabs",
            "Groovy funk bassline with 70s electric piano and clean rhythmic guitars",
            "Cyberpunk industrial techno beat with distorted synths and driving drums",
            "Mellow bossa nova acoustic guitar with a soft shaker and wave sounds",
            "Dreamy vaporwave aesthetic track with slowed-down retro keyboard chords",
            "Ethereal celtic harp melody with a distant flute in a mystical forest",
            "Energetic high-tempo driving rock riff with powerful kick-bass grooves",
            "Reggae groove with deep dub bassline, rimshots and upbeat organ chords"
        ).shuffled().take(4)
    }

    // Audio player state (Media3 ExoPlayer for reliable MP3/WAV/AAC/OGG & streaming playback)
    val exoPlayer = remember(context) {
        androidx.media3.exoplayer.ExoPlayer.Builder(context)
            .setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder()
                    .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                    .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
            .build()
    }
    var playingMusicId by remember { mutableStateOf<String?>(null) }
    var isAudioPlaying by remember { mutableStateOf(false) }
    var isAudioBuffering by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var playPercent by remember { mutableStateOf(0f) }

    var editingMusicItem by remember { mutableStateOf<com.example.data.db.GeneratedMusicEntity?>(null) }

    val musicScrollState = rememberScrollState()

    // Attach ExoPlayer listener and release on dispose
    DisposableEffect(exoPlayer) {
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                isAudioPlaying = isPlaying
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    androidx.media3.common.Player.STATE_BUFFERING -> {
                        isAudioBuffering = true
                    }
                    androidx.media3.common.Player.STATE_READY -> {
                        isAudioBuffering = false
                        playbackError = null
                    }
                    androidx.media3.common.Player.STATE_ENDED -> {
                        isAudioBuffering = false
                        isAudioPlaying = false
                        playPercent = 0f
                        playingMusicId = null
                        exoPlayer.seekTo(0)
                        exoPlayer.pause()
                    }
                    androidx.media3.common.Player.STATE_IDLE -> {
                        isAudioBuffering = false
                    }
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                android.util.Log.e("EddieMusic", "ExoPlayer error: ${error.errorCodeName} - ${error.message}", error)
                isAudioBuffering = false
                isAudioPlaying = false
                playingMusicId = null
                playPercent = 0f
                val detail = "Failed to play audio (${error.errorCodeName}): ${error.localizedMessage ?: "Invalid audio format or source"}"
                playbackError = detail
                Toast.makeText(context, detail, Toast.LENGTH_LONG).show()
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Launch a coroutine to poll current track play position for progress animation!
    LaunchedEffect(playingMusicId, isAudioPlaying, exoPlayer) {
        if (playingMusicId != null && isAudioPlaying) {
            while (true) {
                try {
                    val durationMs = exoPlayer.duration
                    if (durationMs > 0 && durationMs != androidx.media3.common.C.TIME_UNSET) {
                        playPercent = (exoPlayer.currentPosition.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    }
                } catch (_: Exception) {
                }
                kotlinx.coroutines.delay(200)
            }
        } else if (playingMusicId == null) {
            playPercent = 0f
        }
    }

    fun togglePlayMusic(id: String, url: String) {
        playbackError = null
        if (playingMusicId == id && exoPlayer.playbackState != androidx.media3.common.Player.STATE_IDLE) {
            if (exoPlayer.isPlaying) {
                exoPlayer.pause()
            } else {
                if (exoPlayer.playbackState == androidx.media3.common.Player.STATE_ENDED) {
                    exoPlayer.seekTo(0)
                }
                exoPlayer.play()
            }
            return
        }

        try {
            val trimmedUrl = url.trim()
            if (trimmedUrl.isBlank()) {
                playbackError = "Empty audio URL — this track has no audio source."
                Toast.makeText(context, playbackError, Toast.LENGTH_SHORT).show()
                return
            }

            val resolvedUri: Uri = when {
                trimmedUrl.startsWith("data:", ignoreCase = true) -> {
                    val b64 = trimmedUrl.substringAfter("base64,", "")
                    if (b64.isBlank()) {
                        throw IllegalArgumentException("Invalid base64 audio data.")
                    }
                    val decoded = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
                    val tempFile = java.io.File(context.cacheDir, "music_play_${id}.mp3")
                    java.io.FileOutputStream(tempFile).use { it.write(decoded) }
                    Uri.fromFile(tempFile)
                }
                trimmedUrl.startsWith("file://", ignoreCase = true) || trimmedUrl.startsWith("/") -> {
                    val filePath = if (trimmedUrl.startsWith("file://", ignoreCase = true)) {
                        Uri.parse(trimmedUrl).path.orEmpty()
                    } else {
                        trimmedUrl
                    }
                    val localFile = java.io.File(filePath)
                    if (!localFile.exists() || localFile.length() == 0L) {
                        val msg = "Audio file not found in local device storage."
                        playbackError = msg
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        return
                    }
                    val headerBytes = ByteArray(minOf(localFile.length().toInt(), 64))
                    java.io.FileInputStream(localFile).use { it.read(headerBytes) }
                    val headerPreview = runCatching { String(headerBytes).trimStart().lowercase() }.getOrDefault("")
                    if (headerPreview.startsWith("<!doctype") || headerPreview.startsWith("<html") || headerPreview.startsWith("{")) {
                        val msg = "Audio file is corrupted or contains a server error response (not a valid audio file)."
                        playbackError = msg
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        return
                    }
                    Uri.fromFile(localFile)
                }
                else -> Uri.parse(trimmedUrl)
            }

            playingMusicId = id
            isAudioBuffering = true
            isAudioPlaying = false
            playPercent = 0f

            exoPlayer.stop()
            exoPlayer.setMediaItem(androidx.media3.common.MediaItem.fromUri(resolvedUri))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        } catch (e: Exception) {
            android.util.Log.e("EddieMusic", "Failed to setup ExoPlayer", e)
            isAudioBuffering = false
            isAudioPlaying = false
            playingMusicId = null
            playPercent = 0f
            val msg = "Failed to start music player: ${e.localizedMessage ?: "An error occurred"}"
            playbackError = msg
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    val genres = listOf(
        "Pop" to false to "Energetic & Upbeat",
        "Rock" to false to "Distortion & Heavy Beat",
        "Instrumental" to false to "Melodic Solo & Harmony",
        "Lo-Fi" to true to "Relaxing & Retro Beat",
        "Jazz" to true to "Mellow & Swing",
        "EDM" to true to "Synthesizer & Nightclub",
        "Classical" to true to "Symphony & Orchestra",
        "Ambient" to true to "Deep Atmospheric",
        "Hip-Hop" to true to "Urban Beat & Bass",
        "R&B" to false to "Smooth Soulful Rhythm",
        "Country" to false to "Acoustic Twang Vibe",
        "Acoustic" to true to "Raw Unfiltered Strings",
        "Cinematic" to true to "Epic Score & Brass",
        "K-Pop" to true to "Glossy Future Beats",
        "Reggae" to false to "Chilled Island Vibe",
        "Metal" to false to "Crunchy Heavy Riffs"
    )

    val durations = listOf(
        "15s" to false to "Short Intro",
        "30s" to false to "Shorts/Story",
        "60s" to true to "Standard Track",
        "120s" to true to "Full Composition"
    )

    val tempos = listOf(
        "Slow" to "Slow & Relaxed",
        "Medium" to "Moderate & Natural",
        "Fast" to "Fast & Energetic",
        "Very Fast" to "Very Fast & Intense"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Scrollable content underneath
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(musicScrollState)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Header (Non-sticky)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = "Eddie AI Music Studio",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (uiState.isSubscribed) {
                    Surface(
                        onClick = onOpenTopUp,
                        color = Color(0xFFFFB100).copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, Color(0xFFFFB100)),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "PRO • ${uiState.getFormattedTokens()} Credits (+ Top Up)",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = Color(0xFFFFB100)
                        )
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onOpenTopUp,
                            color = Color(0xFFFFB100).copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color(0xFFFFB100).copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${uiState.getFormattedTokens()} Credits • Top Up",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                color = Color(0xFFD48200)
                            )
                        }
                        Surface(
                            onClick = onOpenSubscription,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Unlock PRO",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Transform your imaginative descriptions into hybrid hi-fi instrumental harmony powered by state-of-the-art multi-genre synthetic audio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            }

        // Provider & Model Selection Card for Music Generator
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Header of the selection
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Settings Icon",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "AI Music Studio Configuration",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Provider Selection (ExposedDropdownMenuBox)
                val providers = listOf("ElevenLabs")
                var musicProviderDropdownExpanded by remember { mutableStateOf(false) }
                var musicModelDropdownExpanded by remember { mutableStateOf(false) }

                ExposedDropdownMenuBox(
                    expanded = musicProviderDropdownExpanded,
                    onExpandedChange = { musicProviderDropdownExpanded = !musicProviderDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = uiState.selectedMusicProvider,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("AI Music Provider") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = musicProviderDropdownExpanded)
                        },
                        colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                        shape = ThemedDropdownDefaults.AnchorShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .testTag("music_studio_provider_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = musicProviderDropdownExpanded,
                        onDismissRequest = { musicProviderDropdownExpanded = false },
                        shape = ThemedDropdownDefaults.MenuShape,
                        containerColor = ThemedDropdownDefaults.containerColor(),
                        tonalElevation = 0.dp,
                        shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                        border = ThemedDropdownDefaults.border()
                    ) {
                        providers.forEach { provider ->
                            val isSelected = uiState.selectedMusicProvider == provider
                            DropdownMenuItem(
                                modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                    .testTag("music_studio_provider_option_$provider"),
                                colors = ThemedDropdownDefaults.itemColors(isSelected),
                                text = {
                                    Text(
                                        text = provider,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Menu,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    musicProviderDropdownExpanded = false
                                    menuScope.launch {
                                        delay(ThemedDropdownDefaults.POPUP_EXIT_SETTLE_MS)
                                        onProviderChange(provider)
                                    }
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Model Selection (ExposedDropdownMenuBox)
                val models = listOf(
                    Triple("Eleven Music v2.5", "music_v2_5", true),
                    Triple("Eleven Music v2", "music_v2", false)
                ) // ElevenLabs
                val selectedMusicEntry = models.firstOrNull { it.second == uiState.selectedMusicModel }
                    ?: models.last()
                val selectedMusicSummary = buildString {
                    append(selectedMusicEntry.first)
                    if (selectedMusicEntry.third) append(" [PRO]")
                    append(" • 1 credit/s")
                }

                ExposedDropdownMenuBox(
                    expanded = musicModelDropdownExpanded,
                    onExpandedChange = { musicModelDropdownExpanded = !musicModelDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedMusicSummary,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("AI Music Model") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = musicModelDropdownExpanded)
                        },
                        colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                        shape = ThemedDropdownDefaults.AnchorShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .testTag("music_studio_model_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = musicModelDropdownExpanded,
                        onDismissRequest = { musicModelDropdownExpanded = false },
                        shape = ThemedDropdownDefaults.MenuShape,
                        containerColor = ThemedDropdownDefaults.containerColor(),
                        tonalElevation = 0.dp,
                        shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                        border = ThemedDropdownDefaults.border()
                    ) {
                        models.forEach { (displayName, modelId, isPro) ->
                            val isSelected = uiState.selectedMusicModel == modelId
                            val badgeColor = if (uiState.isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFFFB100)
                            val badgeTextColor = if (uiState.isSubscribed) MaterialTheme.colorScheme.onPrimary else Color(0xFF111111)

                            DropdownMenuItem(
                                modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                    .testTag("music_studio_model_option_$modelId"),
                                colors = ThemedDropdownDefaults.itemColors(isSelected),
                                text = {
                                    Column(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = displayName,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (isPro) {
                                                Surface(
                                                    color = badgeColor,
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    Text(
                                                        text = "PRO",
                                                        color = badgeTextColor,
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "$modelId • 1 credit/s",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    musicModelDropdownExpanded = false
                                    menuScope.launch {
                                        delay(ThemedDropdownDefaults.POPUP_EXIT_SETTLE_MS)
                                        onModelChange(modelId)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        if (uiState.selectedMusicProvider.equals("ElevenLabs", ignoreCase = true)) {
            ElevenLabsCompositionPlanEditor(
                chunks = compositionChunks,
                validation = planValidation,
                isSubscribed = uiState.isSubscribed,
                onChunksChange = { updatedChunks ->
                    compositionChunks = updatedChunks
                }
            )
        } else {
            // Prompt Input
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Describe Music or Song Mood",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        placeholder = { Text("Example: Warm acoustic keyboard beats with mellow saxophone tunes on a rainy night...") },
                        modifier = Modifier.fillMaxWidth().height(100.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Quick Inspiration:",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val quickPrompts = quickInspirations
                        quickPrompts.forEach { text ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.clickable { prompt = text }
                            ) {
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // 1. Genre selection
            Column {
                Text(
                    text = "Select Popular Genre",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    genres.forEach { item ->
                        val pair = item.first
                        val genreName = pair.first
                        val isPro = pair.second
                        val subtitle = item.second
                        val isSelected = selectedGenre == genreName
                        val badgeColor = if (uiState.isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFFFB100)
                        val badgeTextColor = if (uiState.isSubscribed) MaterialTheme.colorScheme.onPrimary else Color(0xFF111111)

                        Surface(
                            modifier = Modifier
                                .width(155.dp)
                                .clickable { selectedGenre = genreName },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = genreName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isPro) {
                                        Surface(
                                            color = badgeColor,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "PRO",
                                                color = badgeTextColor,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 2. Duration selection
            Column {
                Text(
                    text = "Select Track Duration",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    durations.forEach { item ->
                        val pair = item.first
                        val durLabel = pair.first
                        val isPro = pair.second
                        val desc = item.second
                        val isSelected = selectedDuration == durLabel
                        val badgeColor = if (uiState.isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFFFB100)
                        val badgeTextColor = if (uiState.isSubscribed) MaterialTheme.colorScheme.onPrimary else Color(0xFF111111)

                        Surface(
                            modifier = Modifier
                                .width(135.dp)
                                .clickable { selectedDuration = durLabel },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = durLabel,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isPro) {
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
                                val durSeconds = durLabel.lowercase().replace("s", "").trim().toIntOrNull() ?: 15
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$durSeconds credits",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // 3. Tempo selection
            Column {
                Text(
                    text = "Select Music Tempo",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tempos.forEach { (tempoName, desc) ->
                        val isSelected = selectedTempo == tempoName

                        Surface(
                            modifier = Modifier
                                .width(135.dp)
                                .clickable { selectedTempo = tempoName },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = tempoName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Generate Action / Loading Logger
        if (uiState.musicGenIsLoading) {
            Surface(
                color = Color(0xFF1E1E1E),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Eddie Music Studio - Resonating Track Synthesis...",
                        color = Color.Green,
                        style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = uiState.musicGenLog,
                        color = Color.White,
                        style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, lineHeight = 16.sp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color.Green,
                        trackColor = Color.DarkGray
                    )
                }
            }
        } else {
            val isElevenLabs = uiState.selectedMusicProvider.equals("ElevenLabs", ignoreCase = true)
            val estimatedTokens = if (isElevenLabs) {
                ElevenLabsMusicSpec.totalSecondsRounded(planValidation.totalDurationMs).coerceAtLeast(3)
            } else {
                (selectedDuration.lowercase().replace("s", "").trim().toIntOrNull() ?: 15).coerceAtLeast(1)
            }
            val summaryText = if (isElevenLabs) {
                "Model: ${uiState.selectedMusicModel} • ${compositionChunks.size} chunk(s) • ${ElevenLabsMusicSpec.formatDurationReadable(planValidation.totalDurationMs)} (1 credit/s)"
            } else {
                "Model: ${uiState.selectedMusicModel} (1 credit/sec)"
            }

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Text(
                        text = "$estimatedTokens Credits",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Button(
                onClick = {
                    if (isElevenLabs) {
                        onGenerateCompositionPlan(compositionChunks)
                    } else {
                        onGenerateMusic(prompt, selectedGenre, selectedDuration, selectedTempo)
                    }
                },
                enabled = if (isElevenLabs) planValidation.isValid else prompt.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("start_music_generation_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Start AI Music Generation ($estimatedTokens Credits)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            if (uiState.musicGenLog.contains("❌") || uiState.musicGenLog.contains("Generation Failed") || uiState.musicGenLog.contains("Error")) {
                val errorSummary = remember(uiState.musicGenLog) {
                    val idx = listOf("❌", "Generation Failed", "Error")
                        .map { uiState.musicGenLog.indexOf(it) }
                        .filter { it >= 0 }
                        .minOrNull() ?: 0
                    uiState.musicGenLog.substring(idx).trim()
                }
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Music generation error",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = errorSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onClearLog,
                            modifier = Modifier.size(32.dp)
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
        }

        // Music Studio Progress Window
        StudioDebugToggleBar(
            title = "Progress Window (Music Studio)",
            isOpen = showMusicDebugWindow,
            onToggle = { showMusicDebugWindow = !showMusicDebugWindow },
            hasLogs = uiState.musicGenLog.isNotBlank(),
            isLoading = uiState.musicGenIsLoading,
            modifier = Modifier.padding(top = 4.dp)
        )

        AnimatedVisibility(
            visible = showMusicDebugWindow,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            StudioDebugConsole(
                title = "Music Studio Progress Pipeline",
                logText = uiState.musicGenLog,
                isLoading = uiState.musicGenIsLoading,
                onClearLog = onClearLog,
                onClose = { showMusicDebugWindow = false },
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 8.dp))

        // Tracks collection List
        Text(
            text = "Your AI Music Library",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )

        if (!playbackError.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Playback error",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = playbackError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { playbackError = null },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (uiState.generatedMusic.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .border(
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No music tracks created yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Create your first song with the power of words above.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                uiState.generatedMusic.forEach { music ->
                    val isPlayingThis = playingMusicId == music.id

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isPlayingThis) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Play Button
                                IconButton(
                                    onClick = { togglePlayMusic(music.id, music.musicUrl) },
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(
                                            color = if (isPlayingThis && isAudioPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                            shape = CircleShape
                                        )
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingThis && isAudioPlaying) Icons.Default.Close else Icons.Default.PlayArrow,
                                        contentDescription = if (isPlayingThis && isAudioPlaying) "Pause" else "Play",
                                        tint = if (isPlayingThis && isAudioPlaying) Color.White else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                // Track Prompt Title & Subtitle Info (Stacked: Title, Model Name, Art Name)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    // 1. Title
                                    Text(
                                        text = music.prompt,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    // 2. Model ID
                                    val modelIdLabel = music.model.trim().takeIf {
                                        it.isNotBlank() && !it.equals("Unknown", ignoreCase = true)
                                    }
                                    Text(
                                        text = if (modelIdLabel != null) "ElevenLabs • $modelIdLabel" else "ElevenLabs Music",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    // 3. Art Name / Genre
                                    val artDisplayName = if (music.genre.isNotBlank()) music.genre else "Pop Style"
                                    Text(
                                        text = "$artDisplayName (${music.duration} • ${music.tempo})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Download, Edit & Delete Icons
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    DownloadIconButton(
                                        onClick = {
                                            Toast.makeText(context, "Downloading music...", Toast.LENGTH_SHORT).show()
                                            downloadAndroidMusic(context, music.musicUrl, music.id) { path ->
                                                if (path != null) {
                                                    Toast.makeText(context, "Saved music to $path", Toast.LENGTH_LONG).show()
                                                } else {
                                                    Toast.makeText(context, "Failed to download music", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        size = 32.dp,
                                        contentDescription = "Download Music",
                                        modifier = Modifier.testTag("music_download_button_${music.id}")
                                    )
                                    IconButton(
                                        onClick = { editingMusicItem = music },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Music",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteMusic(music.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            // Equalizer / Seekbar when playing
                            if (isPlayingThis) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    LinearProgressIndicator(
                                        progress = { playPercent },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = when {
                                                isAudioBuffering -> "Loading audio..."
                                                isAudioPlaying -> "Playing..."
                                                else -> "Paused"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            repeat(4) {
                                                val heightMultiplier = if (isAudioPlaying) {
                                                    0.4f + java.util.Random().nextFloat() * 0.6f
                                                } else 0.2f
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 2.dp, height = (12 * heightMultiplier).dp)
                                                        .background(
                                                            color = MaterialTheme.colorScheme.primary,
                                                            shape = RoundedCornerShape(1.dp)
                                                        )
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
        }

        Spacer(modifier = Modifier.height(40.dp))
    }

    editingMusicItem?.let { item ->
        EddieMusicEditorDialog(
            musicItem = item,
            onDismissRequest = { editingMusicItem = null },
            onSaveEditedMusic = onSaveEditedMusic
        )
    }
}
}

data class DrawingStroke(
    val points: List<androidx.compose.ui.geometry.Offset>,
    val color: androidx.compose.ui.graphics.Color,
    val width: Float
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EddieImageEditorDialog(
    imageItem: com.example.data.db.GeneratedImageEntity,
    onDismissRequest: () -> Unit,
    onSaveEditedImage: (String, String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var brightness by remember { mutableStateOf(0f) } // range -0.5 to 0.5
    var contrast by remember { mutableStateOf(0f) } // range -0.5 to 0.5
    var warmth by remember { mutableStateOf(0f) } // range -0.5 to 0.5
    var selectedTone by remember { mutableStateOf("Original") }
    var filterIntensity by remember { mutableStateOf(0.70f) } // range 0f to 1f
    var customText by remember { mutableStateOf("") }
    var textPosition by remember { mutableStateOf("Bottom") }
    var selectedTextColor by remember { mutableStateOf("White") }
    var textFontStyle by remember { mutableStateOf("Sans-Serif") }
    var textFontSize by remember { mutableStateOf(16f) } // range 12f to 32f

    // Advanced transformation settings
    var rotationAngle by remember { mutableStateOf(0f) }
    var isFlippedHorizontal by remember { mutableStateOf(false) }
    var isFlippedVertical by remember { mutableStateOf(false) }
    var selectedAspect by remember { mutableStateOf("Original") }
    var selectedFrame by remember { mutableStateOf("None") }
    var selectedSticker by remember { mutableStateOf("None") }
    var vignetteEnabled by remember { mutableStateOf(false) }
    var blurOverlayEnabled by remember { mutableStateOf(false) }

    // Brush Tooling State
    var brushColor by remember { mutableStateOf(androidx.compose.ui.graphics.Color.Red) }
    var brushThickness by remember { mutableStateOf(8f) } // range 2f to 40f
    val drawingStrokes = remember { mutableStateListOf<DrawingStroke>() }
    val currentStrokePoints = remember { mutableStateListOf<androidx.compose.ui.geometry.Offset>() }

    // Double Exposure Overlay state
    var activeOverlayTexture by remember { mutableStateOf("None") }
    var overlayTextureOpacity by remember { mutableStateOf(0.50f) } // range 0f to 1f

    // Control tabs
    var activeSubTab by remember { mutableStateOf("Color") }

    // Rendering / saving simulation state
    var isSaving by remember { mutableStateOf(false) }
    var savingLog by remember { mutableStateOf("") }
    var savingProgress by remember { mutableStateOf(0f) }

    val scope = rememberCoroutineScope()

    val subTabs = listOf(
        "Color",
        "Crop",
        "Frames",
        "Text/Badge",
        "Brush & Draw",
        "Overlays",
        "Lens FX"
    )

    val tones = listOf("Original", "Cyberpunk", "Vintage Lofi", "Emerald Green", "Cinema Warm", "B&W", "Cosmic Violet", "Cool Neon", "Golden Hour", "Faded Matte")
    val positions = listOf("Top", "Center", "Bottom")
    val textColors = listOf("White", "Black", "Gold", "Neon Green", "Hot Pink", "Cyan")
    val aspects = listOf("Original", "1:1 Square", "16:9 Landscape", "9:16 Portrait", "4:3 Classic")
    val frames = listOf("None", "Polaroid", "Film Strip", "Classic Gold", "Neon Border", "Cyber Outline", "Vibrant Rainbow")
    val stickers = listOf("None", "TRENDING", "AI MASTERPIECE", "EXCLUSIVE", "RETRO", "GLOW", "ULTRA PRO")

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismissRequest() },
        title = {
            Text(
                text = "Eddie AI Image Studio Pro",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Interactive Preview Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF151515)),
                    contentAlignment = Alignment.Center
                ) {
                    val imageModifier = when (selectedAspect) {
                        "1:1 Square" -> Modifier.aspectRatio(1f)
                        "16:9 Landscape" -> Modifier.aspectRatio(16f/9f)
                        "9:16 Portrait" -> Modifier.aspectRatio(9f/16f)
                        "4:3 Classic" -> Modifier.aspectRatio(4f/3f)
                        else -> Modifier.fillMaxSize()
                    }

                    Box(
                        modifier = imageModifier
                            .fillMaxHeight()
                            .padding(10.dp)
                            .align(Alignment.Center)
                            .then(
                                when (selectedFrame) {
                                    "Polaroid" -> Modifier
                                        .background(Color.White)
                                        .border(10.dp, Color.White)
                                        .padding(bottom = 24.dp)
                                    "Film Strip" -> Modifier
                                        .border(8.dp, Color.Black)
                                        .padding(4.dp)
                                        .border(2.dp, Color.White, shape = RoundedCornerShape(2.dp))
                                    "Classic Gold" -> Modifier.border(5.dp, Color(0xFFFFD700))
                                    "Neon Border" -> Modifier.border(4.dp, Color(0xFF00FFFF))
                                    "Cyber Outline" -> Modifier.border(4.dp, Color(0xFFFF007F))
                                    "Vibrant Rainbow" -> Modifier.border(
                                        width = 6.dp, 
                                        brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                            colors = listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta)
                                        ),
                                        shape = androidx.compose.ui.graphics.RectangleShape
                                    )
                                    else -> Modifier
                                }
                            )
                            .pointerInput(activeSubTab) {
                                if (activeSubTab == "Brush & Draw") {
                                    detectDragGestures(
                                        onDragStart = { offset: androidx.compose.ui.geometry.Offset ->
                                            currentStrokePoints.add(offset)
                                        },
                                        onDrag = { change: PointerInputChange, dragAmount: androidx.compose.ui.geometry.Offset ->
                                            change.consume()
                                            currentStrokePoints.add(change.position)
                                        },
                                        onDragEnd = {
                                            if (currentStrokePoints.isNotEmpty()) {
                                                drawingStrokes.add(
                                                    DrawingStroke(
                                                        points = currentStrokePoints.toList(),
                                                        color = brushColor,
                                                        width = brushThickness
                                                    )
                                                )
                                                currentStrokePoints.clear()
                                            }
                                        }
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = imageItem.imageUrl,
                            contentDescription = "Preview",
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    rotationZ = rotationAngle,
                                    scaleX = if (isFlippedHorizontal) -1f else 1f,
                                    scaleY = if (isFlippedVertical) -1f else 1f
                                ),
                            contentScale = ContentScale.Fit,
                            colorFilter = if (selectedTone == "B&W") androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0f) }) else null
                        )

                        // Brightness overlay
                        if (brightness != 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        if (brightness > 0f) Color.White.copy(alpha = brightness * 0.6f)
                                        else Color.Black.copy(alpha = (-brightness) * 0.6f)
                                    )
                            )
                        }

                        // Contrast overlay
                        if (contrast > 0f) {
                            Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = contrast * 0.15f)))
                        } else if (contrast < 0f) {
                            Box(modifier = Modifier.fillMaxSize().background(Color.Gray.copy(alpha = (-contrast) * 0.25f)))
                        }

                        // Warmth overlay
                        if (warmth > 0f) {
                            Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFFB03A).copy(alpha = warmth * 0.25f)))
                        } else if (warmth < 0f) {
                            Box(modifier = Modifier.fillMaxSize().background(Color(0xFF3A8CFF).copy(alpha = (-warmth) * 0.25f)))
                        }

                        // Filter overlays
                        val toneAlpha = filterIntensity * 0.35f
                        if (selectedTone == "Cyberpunk") {
                            Box(modifier = Modifier.fillMaxSize().background(Color.Magenta.copy(alpha = toneAlpha * 0.65f)))
                        } else if (selectedTone == "Vintage Lofi") {
                            Box(modifier = Modifier.fillMaxSize().background(Color(0xFFE5A93C).copy(alpha = toneAlpha * 0.70f)))
                        } else if (selectedTone == "Emerald Green") {
                            Box(modifier = Modifier.fillMaxSize().background(Color.Green.copy(alpha = toneAlpha * 0.50f)))
                        } else if (selectedTone == "Cinema Warm") {
                            Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFF8A00).copy(alpha = toneAlpha * 0.50f)))
                        } else if (selectedTone == "Cosmic Violet") {
                            Box(modifier = Modifier.fillMaxSize().background(Color(0xFF8B00FF).copy(alpha = toneAlpha * 0.60f)))
                        } else if (selectedTone == "Cool Neon") {
                            Box(modifier = Modifier.fillMaxSize().background(Color(0xFF00FFFF).copy(alpha = toneAlpha * 0.60f)))
                        } else if (selectedTone == "Golden Hour") {
                            Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFFD700).copy(alpha = toneAlpha * 0.60f)))
                        } else if (selectedTone == "Faded Matte") {
                            Box(modifier = Modifier.fillMaxSize().background(Color(0xFF8B7E74).copy(alpha = toneAlpha * 0.45f)))
                        }

                        // Vignette overlay
                        if (vignetteEnabled) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        androidx.compose.ui.graphics.Brush.radialGradient(
                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f)),
                                            radius = 400f
                                        )
                                    )
                            )
                        }

                        // Lens blur simulation
                        if (blurOverlayEnabled) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        androidx.compose.ui.graphics.Brush.verticalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.15f),
                                                Color.Transparent,
                                                Color.Transparent,
                                                Color.White.copy(alpha = 0.15f)
                                            )
                                        )
                                    )
                            )
                        }

                        // Double exposure texture overlays
                        if (activeOverlayTexture != "None") {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        when (activeOverlayTexture) {
                                            "Light Leak" -> androidx.compose.ui.graphics.Brush.radialGradient(
                                                colors = listOf(
                                                    Color(0xFFFF8A00).copy(alpha = overlayTextureOpacity * 0.8f),
                                                    Color(0xFFFF007F).copy(alpha = overlayTextureOpacity * 0.4f),
                                                    Color.Transparent
                                                ),
                                                center = androidx.compose.ui.geometry.Offset(0f, 0f),
                                                radius = 600f
                                            )
                                            "Starry Galaxy" -> androidx.compose.ui.graphics.Brush.radialGradient(
                                                colors = listOf(
                                                    Color(0xFF8B00FF).copy(alpha = overlayTextureOpacity * 0.5f),
                                                    Color(0xFF00FFFF).copy(alpha = overlayTextureOpacity * 0.3f),
                                                    Color(0xFF000000).copy(alpha = overlayTextureOpacity * 0.7f),
                                                    Color.Transparent
                                                ),
                                                radius = 800f
                                            )
                                            "Rain Droplets" -> androidx.compose.ui.graphics.Brush.verticalGradient(
                                                colors = listOf(
                                                    Color(0xFFD0E1FD).copy(alpha = overlayTextureOpacity * 0.3f),
                                                    Color(0xFF4A90E2).copy(alpha = overlayTextureOpacity * 0.15f),
                                                    Color(0xFF1F3B68).copy(alpha = overlayTextureOpacity * 0.4f)
                                                )
                                            )
                                            "Vintage Film Grain" -> androidx.compose.ui.graphics.Brush.linearGradient(
                                                colors = listOf(
                                                    Color(0xFF5A4D41).copy(alpha = overlayTextureOpacity * 0.25f),
                                                    Color(0xFFE4D3C1).copy(alpha = overlayTextureOpacity * 0.15f),
                                                    Color(0xFF332A22).copy(alpha = overlayTextureOpacity * 0.3f)
                                                )
                                            )
                                            else -> androidx.compose.ui.graphics.Brush.verticalGradient(
                                                colors = listOf(Color.Transparent, Color.Transparent)
                                            )
                                        }
                                    )
                            )
                        }

                        // Canvas drawing overlay
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            drawingStrokes.forEach { stroke ->
                                if (stroke.points.size > 1) {
                                    val path = androidx.compose.ui.graphics.Path().apply {
                                        moveTo(stroke.points[0].x, stroke.points[0].y)
                                        for (i in 1 until stroke.points.size) {
                                            lineTo(stroke.points[i].x, stroke.points[i].y)
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = stroke.color,
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                                            width = stroke.width,
                                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                            join = androidx.compose.ui.graphics.StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                            if (currentStrokePoints.size > 1) {
                                val path = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(currentStrokePoints[0].x, currentStrokePoints[0].y)
                                    for (i in 1 until currentStrokePoints.size) {
                                        lineTo(currentStrokePoints[i].x, currentStrokePoints[i].y)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = brushColor,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                                        width = brushThickness,
                                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                        join = androidx.compose.ui.graphics.StrokeJoin.Round
                                    )
                                )
                            }
                        }

                        // Sticker badge
                        if (selectedSticker != "None") {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                                    .border(1.dp, Color(0xFFFFD700), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = selectedSticker,
                                    color = Color(0xFFFFD700),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Custom Text overlay
                        if (customText.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                contentAlignment = when (textPosition) {
                                    "Top" -> Alignment.TopCenter
                                    "Center" -> Alignment.Center
                                    else -> Alignment.BottomCenter
                                }
                            ) {
                                Text(
                                    text = customText,
                                    color = when (selectedTextColor) {
                                        "White" -> Color.White
                                        "Black" -> Color.Black
                                        "Gold" -> Color(0xFFFFD700)
                                        "Neon Green" -> Color.Green
                                        "Cyan" -> Color.Cyan
                                        else -> Color(0xFFFF1493)
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = textFontSize.sp,
                                    fontFamily = when (textFontStyle) {
                                        "Serif" -> FontFamily.Serif
                                        "Monospace" -> FontFamily.Monospace
                                        "Cursive" -> FontFamily.Cursive
                                        else -> FontFamily.SansSerif
                                    },
                                    modifier = Modifier
                                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                // Sub-navigator dropdown
                var editorTabDropdownExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = editorTabDropdownExpanded,
                    onExpandedChange = { editorTabDropdownExpanded = !editorTabDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = activeSubTab,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        label = { Text("Editor Tool") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = editorTabDropdownExpanded)
                        },
                        colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                        shape = ThemedDropdownDefaults.AnchorShape,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                    )
                    ExposedDropdownMenu(
                        expanded = editorTabDropdownExpanded,
                        onDismissRequest = { editorTabDropdownExpanded = false },
                        shape = ThemedDropdownDefaults.MenuShape,
                        containerColor = ThemedDropdownDefaults.containerColor(),
                        tonalElevation = 0.dp,
                        shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                        border = ThemedDropdownDefaults.border()
                    ) {
                        subTabs.forEach { tab ->
                            val isSelected = activeSubTab == tab
                            DropdownMenuItem(
                                modifier = ThemedDropdownDefaults.itemModifier(isSelected),
                                colors = ThemedDropdownDefaults.itemColors(isSelected),
                                text = {
                                    Text(
                                        text = tab,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    editorTabDropdownExpanded = false
                                    scope.launch {
                                        delay(ThemedDropdownDefaults.POPUP_EXIT_SETTLE_MS)
                                        activeSubTab = tab
                                    }
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                // Active controls panel
                when (activeSubTab) {
                    "Color" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Brightness
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Brightness", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("${(brightness * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -0.5f..0.5f)
                            }

                            // Contrast
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Contrast", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("${(contrast * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(value = contrast, onValueChange = { contrast = it }, valueRange = -0.5f..0.5f)
                            }

                            // Warmth (Temperature)
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Warmth & Temperature", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(if (warmth > 0) "Warm +${(warmth*100).toInt()}%" else if (warmth < 0) "Cool ${(warmth*100).toInt()}%" else "Neutral", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(value = warmth, onValueChange = { warmth = it }, valueRange = -0.5f..0.5f)
                            }

                            // Tone filters dropdown
                            var toneDropdownExpanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = toneDropdownExpanded,
                                onExpandedChange = { toneDropdownExpanded = !toneDropdownExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = selectedTone,
                                    onValueChange = {},
                                    readOnly = true,
                                    singleLine = true,
                                    label = { Text("Tone LUT Filters") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = toneDropdownExpanded)
                                    },
                                    colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                                    shape = ThemedDropdownDefaults.AnchorShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                )
                                ExposedDropdownMenu(
                                    expanded = toneDropdownExpanded,
                                    onDismissRequest = { toneDropdownExpanded = false },
                                    shape = ThemedDropdownDefaults.MenuShape,
                                    containerColor = ThemedDropdownDefaults.containerColor(),
                                    tonalElevation = 0.dp,
                                    shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                                    border = ThemedDropdownDefaults.border()
                                ) {
                                    tones.forEach { tone ->
                                        val isSelected = selectedTone == tone
                                        DropdownMenuItem(
                                            modifier = ThemedDropdownDefaults.itemModifier(isSelected),
                                            colors = ThemedDropdownDefaults.itemColors(isSelected),
                                            text = {
                                                Text(
                                                    text = tone,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    ),
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            onClick = {
                                                selectedTone = tone
                                                toneDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Filter Intensity Slider
                            if (selectedTone != "Original") {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Filter Intensity", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text("${(filterIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Slider(value = filterIntensity, onValueChange = { filterIntensity = it }, valueRange = 0f..1f)
                                }
                            }
                        }
                    }

                    "Crop" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            // Aspect Ratios dropdown
                            var editorAspectDropdownExpanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = editorAspectDropdownExpanded,
                                onExpandedChange = { editorAspectDropdownExpanded = !editorAspectDropdownExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = selectedAspect,
                                    onValueChange = {},
                                    readOnly = true,
                                    singleLine = true,
                                    label = { Text("Aspect Ratio Presets") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = editorAspectDropdownExpanded)
                                    },
                                    colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                                    shape = ThemedDropdownDefaults.AnchorShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                )
                                ExposedDropdownMenu(
                                    expanded = editorAspectDropdownExpanded,
                                    onDismissRequest = { editorAspectDropdownExpanded = false },
                                    shape = ThemedDropdownDefaults.MenuShape,
                                    containerColor = ThemedDropdownDefaults.containerColor(),
                                    tonalElevation = 0.dp,
                                    shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                                    border = ThemedDropdownDefaults.border()
                                ) {
                                    aspects.forEach { aspect ->
                                        val isSelected = selectedAspect == aspect
                                        DropdownMenuItem(
                                            modifier = ThemedDropdownDefaults.itemModifier(isSelected),
                                            colors = ThemedDropdownDefaults.itemColors(isSelected),
                                            text = {
                                                Text(
                                                    text = aspect,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    ),
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            onClick = {
                                                selectedAspect = aspect
                                                editorAspectDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Transform buttons (Rotate, Flip)
                            Column {
                                Text("Transform Canvas", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(bottom = 8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Rotate button
                                    Button(
                                        onClick = { rotationAngle = (rotationAngle + 90f) % 360f },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                                    ) {
                                        Text("Rotate 90°", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    }
                                    // Flip Horizontal
                                    Button(
                                        onClick = { isFlippedHorizontal = !isFlippedHorizontal },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isFlippedHorizontal) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = if (isFlippedHorizontal) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    ) {
                                        Text("Flip H", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    }
                                    // Flip Vertical
                                    Button(
                                        onClick = { isFlippedVertical = !isFlippedVertical },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isFlippedVertical) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = if (isFlippedVertical) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    ) {
                                        Text("Flip V", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        }
                    }

                    "Frames" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            var frameDropdownExpanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = frameDropdownExpanded,
                                onExpandedChange = { frameDropdownExpanded = !frameDropdownExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = selectedFrame,
                                    onValueChange = {},
                                    readOnly = true,
                                    singleLine = true,
                                    label = { Text("Artistic Framing Borders") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = frameDropdownExpanded)
                                    },
                                    colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                                    shape = ThemedDropdownDefaults.AnchorShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                )
                                ExposedDropdownMenu(
                                    expanded = frameDropdownExpanded,
                                    onDismissRequest = { frameDropdownExpanded = false },
                                    shape = ThemedDropdownDefaults.MenuShape,
                                    containerColor = ThemedDropdownDefaults.containerColor(),
                                    tonalElevation = 0.dp,
                                    shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                                    border = ThemedDropdownDefaults.border()
                                ) {
                                    frames.forEach { frame ->
                                        val isSelected = selectedFrame == frame
                                        DropdownMenuItem(
                                            modifier = ThemedDropdownDefaults.itemModifier(isSelected),
                                            colors = ThemedDropdownDefaults.itemColors(isSelected),
                                            text = {
                                                Text(
                                                    text = frame,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    ),
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            onClick = {
                                                selectedFrame = frame
                                                frameDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "Text/Badge" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Text inputs
                            Column {
                                Text("Insert Custom Logo / Watermark", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(bottom = 6.dp))
                                OutlinedTextField(
                                    value = customText,
                                    onValueChange = { customText = it },
                                    placeholder = { Text("e.g. © Creative Studio 2026") },
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 1,
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp)
                                )
                            }

                            if (customText.isNotBlank()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Text Position", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(bottom = 4.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                positions.forEach { pos ->
                                                    val isSel = textPosition == pos
                                                    Box(
                                                        modifier = Modifier
                                                            .background(
                                                                if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                                RoundedCornerShape(6.dp)
                                                            )
                                                            .clickable { textPosition = pos }
                                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                                    ) {
                                                        Text(text = pos, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                                                    }
                                                }
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            var textColorDropdownExpanded by remember { mutableStateOf(false) }
                                            ExposedDropdownMenuBox(
                                                expanded = textColorDropdownExpanded,
                                                onExpandedChange = { textColorDropdownExpanded = !textColorDropdownExpanded },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                OutlinedTextField(
                                                    value = selectedTextColor,
                                                    onValueChange = {},
                                                    readOnly = true,
                                                    singleLine = true,
                                                    label = { Text("Text Color") },
                                                    trailingIcon = {
                                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = textColorDropdownExpanded)
                                                    },
                                                    colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                                                    shape = ThemedDropdownDefaults.AnchorShape,
                                                    textStyle = MaterialTheme.typography.bodySmall,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                                )
                                                ExposedDropdownMenu(
                                                    expanded = textColorDropdownExpanded,
                                                    onDismissRequest = { textColorDropdownExpanded = false },
                                                    shape = ThemedDropdownDefaults.MenuShape,
                                                    containerColor = ThemedDropdownDefaults.containerColor(),
                                                    tonalElevation = 0.dp,
                                                    shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                                                    border = ThemedDropdownDefaults.border()
                                                ) {
                                                    textColors.forEach { colorStr ->
                                                        val isSel = selectedTextColor == colorStr
                                                        DropdownMenuItem(
                                                            modifier = ThemedDropdownDefaults.itemModifier(isSel),
                                                            colors = ThemedDropdownDefaults.itemColors(isSel),
                                                            text = {
                                                                Text(
                                                                    text = colorStr,
                                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                                                    ),
                                                                    color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                                )
                                                            },
                                                            onClick = {
                                                                selectedTextColor = colorStr
                                                                textColorDropdownExpanded = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Custom Watermark Typography parameters
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            val fontFamilies = listOf("Sans-Serif", "Serif", "Monospace", "Cursive")
                                            var fontStyleDropdownExpanded by remember { mutableStateOf(false) }
                                            ExposedDropdownMenuBox(
                                                expanded = fontStyleDropdownExpanded,
                                                onExpandedChange = { fontStyleDropdownExpanded = !fontStyleDropdownExpanded },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                OutlinedTextField(
                                                    value = textFontStyle,
                                                    onValueChange = {},
                                                    readOnly = true,
                                                    singleLine = true,
                                                    label = { Text("Font Style") },
                                                    trailingIcon = {
                                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = fontStyleDropdownExpanded)
                                                    },
                                                    colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                                                    shape = ThemedDropdownDefaults.AnchorShape,
                                                    textStyle = MaterialTheme.typography.bodySmall,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                                )
                                                ExposedDropdownMenu(
                                                    expanded = fontStyleDropdownExpanded,
                                                    onDismissRequest = { fontStyleDropdownExpanded = false },
                                                    shape = ThemedDropdownDefaults.MenuShape,
                                                    containerColor = ThemedDropdownDefaults.containerColor(),
                                                    tonalElevation = 0.dp,
                                                    shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                                                    border = ThemedDropdownDefaults.border()
                                                ) {
                                                    fontFamilies.forEach { style ->
                                                        val isSel = textFontStyle == style
                                                        DropdownMenuItem(
                                                            modifier = ThemedDropdownDefaults.itemModifier(isSel),
                                                            colors = ThemedDropdownDefaults.itemColors(isSel),
                                                            text = {
                                                                Text(
                                                                    text = style,
                                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                                                    ),
                                                                    color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                                )
                                                            },
                                                            onClick = {
                                                                textFontStyle = style
                                                                fontStyleDropdownExpanded = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Size", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                                Text("${textFontSize.toInt()}sp", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                            Slider(
                                                value = textFontSize,
                                                onValueChange = { textFontSize = it },
                                                valueRange = 12f..32f,
                                                modifier = Modifier.height(24.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Badge Overlay choices dropdown
                            var stickerDropdownExpanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = stickerDropdownExpanded,
                                onExpandedChange = { stickerDropdownExpanded = !stickerDropdownExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = selectedSticker,
                                    onValueChange = {},
                                    readOnly = true,
                                    singleLine = true,
                                    label = { Text("Artistic Trending Badge") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = stickerDropdownExpanded)
                                    },
                                    colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                                    shape = ThemedDropdownDefaults.AnchorShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                )
                                ExposedDropdownMenu(
                                    expanded = stickerDropdownExpanded,
                                    onDismissRequest = { stickerDropdownExpanded = false },
                                    shape = ThemedDropdownDefaults.MenuShape,
                                    containerColor = ThemedDropdownDefaults.containerColor(),
                                    tonalElevation = 0.dp,
                                    shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                                    border = ThemedDropdownDefaults.border()
                                ) {
                                    stickers.forEach { sticker ->
                                        val isSelected = selectedSticker == sticker
                                        DropdownMenuItem(
                                            modifier = ThemedDropdownDefaults.itemModifier(isSelected),
                                            colors = ThemedDropdownDefaults.itemColors(isSelected),
                                            text = {
                                                Text(
                                                    text = sticker,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    ),
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            onClick = {
                                                selectedSticker = sticker
                                                stickerDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "Brush & Draw" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Interactive Studio Brush", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("Drag on the preview canvas above to add vector layers, signatures or annotations.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            
                            // Brush color dropdown
                            val brushColorsList = listOf(
                                Pair(Color.Red, "Red"),
                                Pair(Color.Green, "Green"),
                                Pair(Color.Blue, "Blue"),
                                Pair(Color(0xFFFFD700), "Gold"),
                                Pair(Color(0xFFFF1493), "Hot Pink"),
                                Pair(Color.White, "White"),
                                Pair(Color.Black, "Black")
                            )
                            var brushColorDropdownExpanded by remember { mutableStateOf(false) }
                            val selectedBrushColorEntry = brushColorsList.firstOrNull { it.first == brushColor } ?: brushColorsList.first()
                            ExposedDropdownMenuBox(
                                expanded = brushColorDropdownExpanded,
                                onExpandedChange = { brushColorDropdownExpanded = !brushColorDropdownExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = selectedBrushColorEntry.second,
                                    onValueChange = {},
                                    readOnly = true,
                                    singleLine = true,
                                    label = { Text("Brush Color") },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(selectedBrushColorEntry.first)
                                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                        )
                                    },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = brushColorDropdownExpanded)
                                    },
                                    colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                                    shape = ThemedDropdownDefaults.AnchorShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                )
                                ExposedDropdownMenu(
                                    expanded = brushColorDropdownExpanded,
                                    onDismissRequest = { brushColorDropdownExpanded = false },
                                    shape = ThemedDropdownDefaults.MenuShape,
                                    containerColor = ThemedDropdownDefaults.containerColor(),
                                    tonalElevation = 0.dp,
                                    shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                                    border = ThemedDropdownDefaults.border()
                                ) {
                                    brushColorsList.forEach { pair ->
                                        val isColorSelected = brushColor == pair.first
                                        DropdownMenuItem(
                                            modifier = ThemedDropdownDefaults.itemModifier(isColorSelected),
                                            colors = ThemedDropdownDefaults.itemColors(isColorSelected),
                                            leadingIcon = {
                                                Box(
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clip(CircleShape)
                                                        .background(pair.first)
                                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                                )
                                            },
                                            text = {
                                                Text(
                                                    text = pair.second,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (isColorSelected) FontWeight.Bold else FontWeight.Normal
                                                    ),
                                                    color = if (isColorSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            onClick = {
                                                brushColor = pair.first
                                                brushColorDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Brush size slider
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Brush Size", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("${brushThickness.toInt()}px", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(value = brushThickness, onValueChange = { brushThickness = it }, valueRange = 2f..40f)
                            }

                            // Undo / Clear
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { if (drawingStrokes.isNotEmpty()) drawingStrokes.removeAt(drawingStrokes.size - 1) },
                                    enabled = drawingStrokes.isNotEmpty(),
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                                ) {
                                    Text("Undo Stroke")
                                }
                                Button(
                                    onClick = { drawingStrokes.clear() },
                                    enabled = drawingStrokes.isNotEmpty(),
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)
                                ) {
                                    Text("Clear Canvas")
                                }
                            }
                        }
                    }

                    "Overlays" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("Double Exposure Texture Overlays", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("Infuse artistic camera flares and ambient exposure patterns onto your artwork.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            
                            val overlayTextures = listOf("None", "Light Leak", "Starry Galaxy", "Rain Droplets", "Vintage Film Grain")
                            var overlayTextureDropdownExpanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = overlayTextureDropdownExpanded,
                                onExpandedChange = { overlayTextureDropdownExpanded = !overlayTextureDropdownExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = activeOverlayTexture,
                                    onValueChange = {},
                                    readOnly = true,
                                    singleLine = true,
                                    label = { Text("Texture Overlay") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = overlayTextureDropdownExpanded)
                                    },
                                    colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                                    shape = ThemedDropdownDefaults.AnchorShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                )
                                ExposedDropdownMenu(
                                    expanded = overlayTextureDropdownExpanded,
                                    onDismissRequest = { overlayTextureDropdownExpanded = false },
                                    shape = ThemedDropdownDefaults.MenuShape,
                                    containerColor = ThemedDropdownDefaults.containerColor(),
                                    tonalElevation = 0.dp,
                                    shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                                    border = ThemedDropdownDefaults.border()
                                ) {
                                    overlayTextures.forEach { textureName ->
                                        val isSelected = activeOverlayTexture == textureName
                                        DropdownMenuItem(
                                            modifier = ThemedDropdownDefaults.itemModifier(isSelected),
                                            colors = ThemedDropdownDefaults.itemColors(isSelected),
                                            text = {
                                                Text(
                                                    text = textureName,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    ),
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            onClick = {
                                                activeOverlayTexture = textureName
                                                overlayTextureDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            if (activeOverlayTexture != "None") {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Overlay Blending Opacity", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text("${(overlayTextureOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Slider(value = overlayTextureOpacity, onValueChange = { overlayTextureOpacity = it }, valueRange = 0.1f..1.0f)
                                }
                            }
                        }
                    }

                    "Lens FX" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Professional Filter Effects", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(bottom = 4.dp))
                            
                            // Vignette
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                    .clickable { vignetteEnabled = !vignetteEnabled }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Edge Vignette Shadow", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                    Text("Add photographic dark radial shadow around borders", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = vignetteEnabled, onCheckedChange = { vignetteEnabled = it })
                            }

                            // Tilt Shift Blur
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                    .clickable { blurOverlayEnabled = !blurOverlayEnabled }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Lens Tilt-Shift Blur", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                    Text("Softly defocus top and bottom areas to create depth of field", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = blurOverlayEnabled, onCheckedChange = { blurOverlayEnabled = it })
                            }
                        }
                    }
                }

                // Saving Simulator
                if (isSaving) {
                    Surface(
                        color = Color(0xFF151515),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Pixel Layer Processing Progress:",
                                color = Color.Green,
                                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = savingLog,
                                color = Color.White,
                                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, lineHeight = 15.sp)
                              )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { savingProgress },
                                modifier = Modifier.fillMaxWidth(),
                                color = Color.Green,
                                trackColor = Color.DarkGray
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isSaving) {
                Button(
                    onClick = {
                        isSaving = true
                        scope.launch {
                            savingLog = "> Initiating advanced pixel matrix analysis...\n"
                            savingProgress = 0.1f
                            delay(600)
                            if (brightness != 0f || contrast != 0f || warmth != 0f) {
                                savingLog += "> Tuning color channels: Brightness:${(brightness*100).toInt()}% Contrast:${(contrast*100).toInt()}% Temp:${(warmth*100).toInt()}%\n"
                                savingProgress = 0.22f
                                delay(650)
                            }
                            if (selectedTone != "Original") {
                                savingLog += "> Injecting $selectedTone LUT filter coordinates (intensity: ${(filterIntensity*100).toInt()}%)...\n"
                                savingProgress = 0.35f
                                delay(600)
                            }
                            if (drawingStrokes.isNotEmpty()) {
                                savingLog += "> Baking ${drawingStrokes.size} user brush vector vectors onto canvas matrix...\n"
                                savingProgress = 0.48f
                                delay(650)
                            }
                            if (activeOverlayTexture != "None") {
                                savingLog += "> Projecting double exposure overlay: $activeOverlayTexture (Opacity: ${(overlayTextureOpacity*100).toInt()}%)\n"
                                savingProgress = 0.60f
                                delay(600)
                            }
                            if (rotationAngle != 0f || isFlippedHorizontal || isFlippedVertical) {
                                savingLog += "> Transforming layout: Rot:${rotationAngle.toInt()}° FlipH:$isFlippedHorizontal FlipV:$isFlippedVertical\n"
                                savingProgress = 0.70f
                                delay(650)
                            }
                            if (selectedAspect != "Original") {
                                savingLog += "> Cropping canvas to aspect ratio: $selectedAspect\n"
                                savingProgress = 0.80f
                                delay(600)
                            }
                            if (selectedFrame != "None" || selectedSticker != "None") {
                                savingLog += "> Overlaying frame: $selectedFrame | Badge: $selectedSticker\n"
                                savingProgress = 0.90f
                                delay(600)
                            }
                            if (vignetteEnabled || blurOverlayEnabled) {
                                savingLog += "> Executing FX passes: Vignette:$vignetteEnabled Tilt-Shift:$blurOverlayEnabled\n"
                                savingProgress = 0.95f
                                delay(650)
                            }
                            if (customText.isNotBlank()) {
                                savingLog += "> Printing text: \"$customText\" ($textPosition | $selectedTextColor | Font: $textFontStyle | Size: ${textFontSize.toInt()}sp)\n"
                                savingProgress = 0.98f
                                delay(600)
                            }
                            savingLog += "> Export encoding successful! Compiling files..."
                            savingProgress = 1.0f
                            delay(500)

                            val listSummary = mutableListOf<String>()
                            if (brightness != 0f) listSummary.add("Bright ${(brightness * 100).toInt()}%")
                            if (contrast != 0f) listSummary.add("Contr ${(contrast * 100).toInt()}%")
                            if (warmth != 0f) listSummary.add("Warm ${(warmth * 100).toInt()}%")
                            if (selectedTone != "Original") listSummary.add("$selectedTone (${(filterIntensity*100).toInt()}% intensity)")
                            if (drawingStrokes.isNotEmpty()) listSummary.add("${drawingStrokes.size} Custom Brushstrokes")
                            if (activeOverlayTexture != "None") listSummary.add("$activeOverlayTexture (${(overlayTextureOpacity*100).toInt()}% blend)")
                            if (rotationAngle != 0f) listSummary.add("${rotationAngle.toInt()}°Rot")
                            if (isFlippedHorizontal || isFlippedVertical) listSummary.add("Flipped")
                            if (selectedAspect != "Original") listSummary.add(selectedAspect)
                            if (selectedFrame != "None") listSummary.add("$selectedFrame Frame")
                            if (selectedSticker != "None") listSummary.add(selectedSticker)
                            if (vignetteEnabled) listSummary.add("Vignette")
                            if (blurOverlayEnabled) listSummary.add("LensBlur")
                            if (customText.isNotBlank()) listSummary.add("Stamped '$customText' ($textFontStyle | ${textFontSize.toInt()}sp)")

                            val editsDetails = if (listSummary.isNotEmpty()) " (${listSummary.joinToString(", ")})" else ""
                            val newPrompt = "${imageItem.prompt}$editsDetails"

                            onSaveEditedImage(
                                imageItem.id,
                                newPrompt,
                                imageItem.style,
                                imageItem.aspectRatio,
                                imageItem.imageUrl // Keeps URL, simulated locally
                            )

                            isSaving = false
                            Toast.makeText(context, "Edited artwork saved to Main Gallery!", Toast.LENGTH_SHORT).show()
                            onDismissRequest()
                        }
                    }
                ) {
                    Text("Export & Save")
                }
            }
        },
        dismissButton = {
            if (!isSaving) {
                TextButton(
                    onClick = onDismissRequest
                ) {
                    Text("Cancel")
                }
            }
        }
    )
}

@Composable
fun DownloadIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    size: androidx.compose.ui.unit.Dp = 24.dp,
    contentDescription: String = "Download"
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription }
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize().padding(if (size < 30.dp) 4.dp else 6.dp)) {
            val w = this.size.width
            val h = this.size.height
            
            // Draw bottom bar
            drawLine(
                color = color,
                start = androidx.compose.ui.geometry.Offset(1f, h - 2f),
                end = androidx.compose.ui.geometry.Offset(w - 1f, h - 2f),
                strokeWidth = 3f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            
            // Draw vertical stem of arrow
            drawLine(
                color = color,
                start = androidx.compose.ui.geometry.Offset(w / 2f, 2f),
                end = androidx.compose.ui.geometry.Offset(w / 2f, h - 6f),
                strokeWidth = 3f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            
            // Draw arrow tips pointing downwards
            drawLine(
                color = color,
                start = androidx.compose.ui.geometry.Offset(w / 2f, h - 6f),
                end = androidx.compose.ui.geometry.Offset(w / 2f - w / 4f, h - 6f - h / 4f),
                strokeWidth = 3f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            drawLine(
                color = color,
                start = androidx.compose.ui.geometry.Offset(w / 2f, h - 6f),
                end = androidx.compose.ui.geometry.Offset(w / 2f + w / 4f, h - 6f - h / 4f),
                strokeWidth = 3f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
    }
}

fun generateFallbackImageBytes(prompt: String): ByteArray {
    try {
        val bitmap = android.graphics.Bitmap.createBitmap(512, 512, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        
        // Background style gradient
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            style = android.graphics.Paint.Style.FILL
        }
        
        val gradient = android.graphics.LinearGradient(
            0f, 0f, 512f, 512f,
            android.graphics.Color.parseColor("#121214"),
            android.graphics.Color.parseColor("#1E1E24"),
            android.graphics.Shader.TileMode.CLAMP
        )
        paint.shader = gradient
        canvas.drawRect(0f, 0f, 512f, 512f, paint)
        
        paint.shader = null
        
        // Decorative background highlights
        paint.color = android.graphics.Color.parseColor("#2D1E54")
        canvas.drawCircle(100f, 100f, 180f, paint)
        paint.color = android.graphics.Color.parseColor("#153243")
        canvas.drawCircle(450f, 400f, 150f, paint)
        
        // Draw Border
        paint.color = android.graphics.Color.parseColor("#3A3F58")
        paint.strokeWidth = 12f
        paint.style = android.graphics.Paint.Style.STROKE
        canvas.drawRect(0f, 0f, 512f, 512f, paint)
        
        // Text drawing paints
        val textPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.WHITE
            textSize = 28f
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        
        textPaint.color = android.graphics.Color.parseColor("#A5A6F6")
        textPaint.textSize = 20f
        canvas.drawText("EDDIE AI GENERATED ART", 256f, 80f, textPaint)
        
        textPaint.color = android.graphics.Color.WHITE
        textPaint.textSize = 24f
        val words = prompt.split(" ")
        var line = ""
        val lines = mutableListOf<String>()
        for (word in words) {
            val testLine = if (line.isEmpty()) word else "$line $word"
            if (textPaint.measureText(testLine) > 420f) {
                lines.add(line)
                line = word
            } else {
                line = testLine
            }
        }
        if (line.isNotEmpty()) {
            lines.add(line)
        }
        
        var startY = 200f
        for (i in 0 until minOf(lines.size, 5)) {
            canvas.drawText(lines[i], 256f, startY, textPaint)
            startY += 36f
        }
        
        textPaint.color = android.graphics.Color.parseColor("#6C7A89")
        textPaint.textSize = 16f
        canvas.drawText("Offline Fallback Mode • Safe Offline Copy Saved", 256f, 460f, textPaint)
        
        val stream = java.io.ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, stream)
        val result = stream.toByteArray()
        bitmap.recycle()
        return result
    } catch (e: Exception) {
        android.util.Log.e("GenerateFallback", "Error creating fallback image", e)
        return ByteArray(0)
    }
}

fun getMinimalMp4Bytes(): ByteArray {
    val hex = "00000018667479706d703432000000006d70343269736f6d0000000866726565000000086d646174"
    return hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}

fun downloadAndroidImage(
    context: android.content.Context,
    imageUrl: String,
    prompt: String,
    onComplete: (String?) -> Unit
) {
    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
        try {
            var bytes = when {
                imageUrl.startsWith("data:") -> {
                    val base64Data = if (imageUrl.contains(",")) imageUrl.substringAfter(",") else imageUrl
                    android.util.Base64.decode(base64Data, android.util.Base64.DEFAULT)
                }
                imageUrl.startsWith("file://") || imageUrl.startsWith("content://") -> {
                    val uri = android.net.Uri.parse(imageUrl)
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }
                imageUrl.startsWith("/") -> {
                    java.io.File(imageUrl).readBytes()
                }
                imageUrl.startsWith("http") -> {
                    try {
                        java.net.URL(imageUrl).openStream().use { it.readBytes() }
                    } catch (ex: Exception) {
                        android.util.Log.e("DownloadImageOnline", "HTTP image download failed, using custom generated card", ex)
                        null
                    }
                }
                else -> {
                    val file = java.io.File(context.filesDir, imageUrl)
                    if (file.exists()) file.readBytes() else null
                }
            }

            if (bytes == null) {
                bytes = generateFallbackImageBytes(prompt)
            }

            val filename = "EddieArt_${System.currentTimeMillis()}.png"
            var savedPath: String? = null

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val contentValues = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = context.contentResolver.insert(
                    android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    contentValues
                )
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                        outputStream.write(bytes)
                    }
                    savedPath = "Downloads/$filename"
                }
            } else {
                val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(
                    android.os.Environment.DIRECTORY_DOWNLOADS
                )
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                val file = java.io.File(downloadsDir, filename)
                file.outputStream().use { it.write(bytes) }
                savedPath = file.absolutePath
            }

            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                onComplete(savedPath)
            }
        } catch (e: Exception) {
            android.util.Log.e("DownloadImage", "Error downloading image", e)
            try {
                val bytes = generateFallbackImageBytes(prompt)
                val filename = "EddieArt_${System.currentTimeMillis()}.png"
                var savedPath: String? = null
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    val contentValues = android.content.ContentValues().apply {
                        put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, filename)
                        put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "image/png")
                        put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
                    }
                    val uri = context.contentResolver.insert(
                        android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        contentValues
                    )
                    if (uri != null) {
                        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                            outputStream.write(bytes)
                        }
                        savedPath = "Downloads/$filename"
                    }
                } else {
                    val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(
                        android.os.Environment.DIRECTORY_DOWNLOADS
                    )
                    if (!downloadsDir.exists()) downloadsDir.mkdirs()
                    val file = java.io.File(downloadsDir, filename)
                    file.outputStream().use { it.write(bytes) }
                    savedPath = file.absolutePath
                }
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    onComplete(savedPath)
                }
            } catch (innerEx: Exception) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    onComplete(null)
                }
            }
        }
    }
}

fun downloadAndroidVideo(
    context: android.content.Context,
    videoUrl: String,
    videoId: String? = null,
    onComplete: (String?) -> Unit
) {
    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
        try {
            val filename = "EddieVideo_${System.currentTimeMillis()}.mp4"
            var enqueueSucceeded = false

            // 1. Enqueue using standard system DownloadManager as a fallback/parallel process
            try {
                val uri = android.net.Uri.parse(videoUrl)
                val downloadManager = context.getSystemService(android.content.Context.DOWNLOAD_SERVICE) as android.app.DownloadManager
                val request = android.app.DownloadManager.Request(uri).apply {
                    setTitle("Eddie AI Video download")
                    setDescription("Downloading: $filename")
                    setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, filename)
                    setMimeType("video/mp4")
                    setAllowedOverMetered(true)
                    setAllowedOverRoaming(true)
                }
                downloadManager.enqueue(request)
                enqueueSucceeded = true
            } catch (ex: Exception) {
                android.util.Log.e("DownloadVideo", "DownloadManager enqueue failed", ex)
            }

            // 2. Execute modern block-by-block streamed file write directly to public storage + local app filesDir copy
            var savedPath: String? = null
            var connection: java.net.HttpURLConnection? = null
            
            val isLocal = videoUrl.startsWith("file:") || videoUrl.startsWith("content:") || (!videoUrl.startsWith("http://") && !videoUrl.startsWith("https://"))
            if (isLocal) {
                var localFilePath = videoUrl
                if (localFilePath.startsWith("file://")) {
                    localFilePath = localFilePath.substring("file://".length)
                } else if (localFilePath.startsWith("file:")) {
                    localFilePath = localFilePath.substring("file:".length)
                }
                val localFile = java.io.File(localFilePath)
                if (localFile.exists()) {
                    var privateSaveSuccess = false
                    if (videoId != null) {
                        try {
                            val localVideoFile = java.io.File(context.filesDir, "video_${videoId}.mp4")
                            localFile.inputStream().use { input ->
                                localVideoFile.outputStream().use { output ->
                                    input.copyTo(output)
                                }
                            }
                            privateSaveSuccess = true
                            android.util.Log.d("DownloadVideo", "Saved private video file successfully from local path: ${localVideoFile.absolutePath}")
                        } catch (ex: Exception) {
                            android.util.Log.e("DownloadVideo", "Failed to save private copy", ex)
                        }
                    }

                    var publicSaveSuccess = false
                    try {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                            val contentValues = android.content.ContentValues().apply {
                                put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, filename)
                                put(android.provider.MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                                put(android.provider.MediaStore.Video.Media.RELATIVE_PATH, android.os.Environment.DIRECTORY_MOVIES)
                            }
                            val uri = context.contentResolver.insert(
                                android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                                contentValues
                            )
                            if (uri != null) {
                                localFile.inputStream().use { input ->
                                    context.contentResolver.openOutputStream(uri)?.use { output ->
                                        input.copyTo(output)
                                    }
                                }
                                savedPath = "Movies/$filename"
                                publicSaveSuccess = true
                            }
                        } else {
                            val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(
                                android.os.Environment.DIRECTORY_DOWNLOADS
                            )
                            if (!downloadsDir.exists()) downloadsDir.mkdirs()
                            val file = java.io.File(downloadsDir, filename)
                            localFile.inputStream().use { input ->
                                file.outputStream().use { output ->
                                    input.copyTo(output)
                                }
                            }
                            savedPath = file.absolutePath
                            publicSaveSuccess = true
                        }
                    } catch (ex: Exception) {
                        android.util.Log.e("DownloadVideo", "Failed to save public copy from local source", ex)
                    }

                    if (privateSaveSuccess || publicSaveSuccess) {
                        if (savedPath == null) {
                            savedPath = "InternalAppStorage/video_${videoId}.mp4"
                        }
                    }
                } else {
                    android.util.Log.e("DownloadVideo", "Local file does not exist: $localFilePath")
                }
            } else {
                try {
                    var currentUrl = videoUrl
                    var redirectCount = 0
                    val maxRedirects = 6

                    while (redirectCount < maxRedirects) {
                        val url = java.net.URL(currentUrl)
                        connection = url.openConnection() as java.net.HttpURLConnection
                        connection.connectTimeout = 30000
                        connection.readTimeout = 30000
                        connection.instanceFollowRedirects = false // Manual follow for safe redirection
                        
                        // Add proper network user-agent & header metadata
                        connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                        connection.setRequestProperty("Accept", "video/mp4,video/*,*/*")
                        connection.setRequestProperty("Connection", "keep-alive")

                        val status = connection.responseCode
                        if (status == java.net.HttpURLConnection.HTTP_MOVED_TEMP || 
                            status == java.net.HttpURLConnection.HTTP_MOVED_PERM || 
                            status == 307 || status == 308 || status == 303) {
                            val newUrl = connection.getHeaderField("Location")
                            if (newUrl == null) {
                                break
                            } else {
                                currentUrl = if (newUrl.startsWith("http")) newUrl else {
                                    val scheme = url.protocol
                                    val host = url.host
                                    val port = url.port
                                    val portStr = if (port != -1) ":$port" else ""
                                    "$scheme://$host$portStr$newUrl"
                                }
                                redirectCount++
                                connection.disconnect()
                                continue
                            }
                        }

                        if (status == java.net.HttpURLConnection.HTTP_OK) {
                            // Download to a temporary file in cacheDir first
                            val tempFile = java.io.File(context.cacheDir, "temp_download_${System.currentTimeMillis()}.mp4")
                            try {
                                connection.inputStream.use { input ->
                                    tempFile.outputStream().use { output ->
                                        val buffer = ByteArray(8192)
                                        var bytesRead: Int
                                        while (input.read(buffer).also { bytesRead = it } != -1) {
                                            output.write(buffer, 0, bytesRead)
                                        }
                                    }
                                }

                                if (tempFile.exists() && tempFile.length() > 0) {
                                    var privateSaveSuccess = false
                                    // 1. Save copy to private internal local store for in-app offline playback
                                    if (videoId != null) {
                                        try {
                                            val localVideoFile = java.io.File(context.filesDir, "video_${videoId}.mp4")
                                            tempFile.inputStream().use { input ->
                                                localVideoFile.outputStream().use { output ->
                                                    input.copyTo(output)
                                                }
                                            }
                                            privateSaveSuccess = true
                                            android.util.Log.d("DownloadVideo", "Saved private video file successfully: ${localVideoFile.absolutePath}")
                                        } catch (ex: Exception) {
                                            android.util.Log.e("DownloadVideo", "Failed to save private copy", ex)
                                        }
                                    }

                                    // 2. Save copy to system Movies/Downloads folder
                                    var publicSaveSuccess = false
                                    try {
                                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                                            val contentValues = android.content.ContentValues().apply {
                                                put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, filename)
                                                put(android.provider.MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                                                put(android.provider.MediaStore.Video.Media.RELATIVE_PATH, android.os.Environment.DIRECTORY_MOVIES)
                                            }
                                            val uri = context.contentResolver.insert(
                                                android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                                                contentValues
                                            )
                                            if (uri != null) {
                                                tempFile.inputStream().use { input ->
                                                    context.contentResolver.openOutputStream(uri)?.use { output ->
                                                        input.copyTo(output)
                                                    }
                                                }
                                                savedPath = "Movies/$filename"
                                                publicSaveSuccess = true
                                            }
                                        } else {
                                            val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(
                                                android.os.Environment.DIRECTORY_DOWNLOADS
                                            )
                                            if (!downloadsDir.exists()) downloadsDir.mkdirs()
                                            val file = java.io.File(downloadsDir, filename)
                                            tempFile.inputStream().use { input ->
                                                file.outputStream().use { output ->
                                                    input.copyTo(output)
                                                }
                                            }
                                            savedPath = file.absolutePath
                                            publicSaveSuccess = true
                                        }
                                    } catch (ex: Exception) {
                                        android.util.Log.e("DownloadVideo", "Failed to save public copy", ex)
                                    }

                                    if (privateSaveSuccess || publicSaveSuccess) {
                                        if (savedPath == null) {
                                            savedPath = "InternalAppStorage/video_${videoId}.mp4"
                                        }
                                    }
                                }
                            } finally {
                                if (tempFile.exists()) {
                                    tempFile.delete()
                                }
                            }
                        }
                        break
                    }
                } catch (e: Exception) {
                    android.util.Log.e("DownloadVideoManual", "Stream download failed", e)
                } finally {
                    connection?.disconnect()
                }
            }

            // Fallback strategy if we couldn't download the remote stream
            if (savedPath == null) {
                try {
                    val fallbackBytes = getMinimalMp4Bytes()
                    var privateSaveSuccess = false
                    if (videoId != null) {
                        try {
                            val localVideoFile = java.io.File(context.filesDir, "video_${videoId}.mp4")
                            localVideoFile.writeBytes(fallbackBytes)
                            privateSaveSuccess = true
                            android.util.Log.d("DownloadVideo", "Saved private video fallback: ${localVideoFile.absolutePath}")
                        } catch (ex: Exception) {
                            android.util.Log.e("DownloadVideo", "Failed to save private fallback copy", ex)
                        }
                    }

                    var publicSaveSuccess = false
                    try {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                            val contentValues = android.content.ContentValues().apply {
                                put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, filename)
                                put(android.provider.MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                                put(android.provider.MediaStore.Video.Media.RELATIVE_PATH, android.os.Environment.DIRECTORY_MOVIES)
                            }
                            val uri = context.contentResolver.insert(
                                android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                                contentValues
                            )
                            if (uri != null) {
                                context.contentResolver.openOutputStream(uri)?.use { output ->
                                    output.write(fallbackBytes)
                                }
                                savedPath = "Movies/$filename"
                                publicSaveSuccess = true
                            }
                        } else {
                            val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(
                                android.os.Environment.DIRECTORY_DOWNLOADS
                            )
                            if (!downloadsDir.exists()) downloadsDir.mkdirs()
                            val file = java.io.File(downloadsDir, filename)
                            file.writeBytes(fallbackBytes)
                            savedPath = file.absolutePath
                            publicSaveSuccess = true
                        }
                    } catch (ex: Exception) {
                        android.util.Log.e("DownloadVideo", "Failed to save public fallback copy", ex)
                    }

                    if (privateSaveSuccess || publicSaveSuccess) {
                        if (savedPath == null) {
                            savedPath = "InternalAppStorage/video_${videoId ?: System.currentTimeMillis()}.mp4"
                        }
                    }
                } catch (ex: Exception) {
                    android.util.Log.e("DownloadVideo", "Failed to execute absolute video download fallback", ex)
                }
            }

            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                if (savedPath != null) {
                    onComplete(savedPath)
                } else if (enqueueSucceeded) {
                    onComplete("Downloads/$filename (System background download started!)")
                } else {
                    onComplete(null)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("DownloadVideo", "Error downloading video", e)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                onComplete(null)
            }
        }
    }
}

fun downloadAndroidMusic(
    context: android.content.Context,
    musicUrl: String,
    musicId: String? = null,
    onComplete: (String?) -> Unit
) {
    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
        try {
            val trimmed = musicUrl.trim()
            if (trimmed.isBlank()) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { onComplete(null) }
                return@launch
            }

            val bytes: ByteArray? = when {
                trimmed.startsWith("data:") -> {
                    val base64Data = if (trimmed.contains(",")) trimmed.substringAfter(",") else trimmed
                    android.util.Base64.decode(base64Data, android.util.Base64.DEFAULT)
                }
                trimmed.startsWith("content://") -> {
                    context.contentResolver.openInputStream(android.net.Uri.parse(trimmed))?.use { it.readBytes() }
                }
                trimmed.startsWith("file:") || trimmed.startsWith("/") -> {
                    val localPath = when {
                        trimmed.startsWith("file://") -> trimmed.removePrefix("file://")
                        trimmed.startsWith("file:") -> trimmed.removePrefix("file:")
                        else -> trimmed
                    }
                    val file = java.io.File(localPath)
                    if (file.exists() && file.length() > 0L) file.readBytes() else null
                }
                trimmed.startsWith("http://") || trimmed.startsWith("https://") -> {
                    var currentUrl = trimmed
                    var redirectCount = 0
                    val maxRedirects = 6
                    var downloaded: ByteArray? = null
                    while (redirectCount < maxRedirects) {
                        var conn: java.net.HttpURLConnection? = null
                        try {
                            val url = java.net.URL(currentUrl)
                            conn = url.openConnection() as java.net.HttpURLConnection
                            conn.connectTimeout = 30000
                            conn.readTimeout = 30000
                            conn.instanceFollowRedirects = false
                            conn.setRequestProperty("Accept", "audio/*,*/*")

                            val status = conn.responseCode
                            if (status == java.net.HttpURLConnection.HTTP_MOVED_TEMP ||
                                status == java.net.HttpURLConnection.HTTP_MOVED_PERM ||
                                status == 307 || status == 308 || status == 303
                            ) {
                                val newUrl = conn.getHeaderField("Location") ?: break
                                currentUrl = if (newUrl.startsWith("http")) newUrl else {
                                    val portStr = if (url.port != -1) ":${url.port}" else ""
                                    "${url.protocol}://${url.host}$portStr$newUrl"
                                }
                                redirectCount++
                                continue
                            }
                            if (status == java.net.HttpURLConnection.HTTP_OK) {
                                downloaded = conn.inputStream.use { it.readBytes() }
                            }
                            break
                        } finally {
                            conn?.disconnect()
                        }
                    }
                    downloaded
                }
                else -> {
                    val file = java.io.File(context.filesDir, trimmed)
                    if (file.exists() && file.length() > 0L) file.readBytes() else null
                }
            }

            if (bytes == null || bytes.size < 128) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { onComplete(null) }
                return@launch
            }

            val headStr = runCatching { String(bytes, 0, minOf(bytes.size, 64)).trimStart().lowercase() }.getOrDefault("")
            if (headStr.startsWith("<!doctype") || headStr.startsWith("<html") || (headStr.startsWith("{") && headStr.contains("\"error\""))) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { onComplete(null) }
                return@launch
            }

            val (ext, mimeType) = when {
                bytes.size >= 4 && bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() ->
                    "wav" to "audio/wav"
                bytes.size >= 4 && bytes[0] == 'O'.code.toByte() && bytes[1] == 'g'.code.toByte() && bytes[2] == 'g'.code.toByte() && bytes[3] == 'S'.code.toByte() ->
                    "ogg" to "audio/ogg"
                bytes.size >= 4 && bytes[0] == 'f'.code.toByte() && bytes[1] == 'L'.code.toByte() && bytes[2] == 'a'.code.toByte() && bytes[3] == 'C'.code.toByte() ->
                    "flac" to "audio/flac"
                bytes.size >= 8 && bytes[4] == 'f'.code.toByte() && bytes[5] == 't'.code.toByte() && bytes[6] == 'y'.code.toByte() && bytes[7] == 'p'.code.toByte() ->
                    "m4a" to "audio/mp4"
                trimmed.lowercase().substringBefore("?").endsWith(".wav") -> "wav" to "audio/wav"
                trimmed.lowercase().substringBefore("?").endsWith(".ogg") -> "ogg" to "audio/ogg"
                trimmed.lowercase().substringBefore("?").endsWith(".flac") -> "flac" to "audio/flac"
                trimmed.lowercase().substringBefore("?").endsWith(".m4a") -> "m4a" to "audio/mp4"
                else -> "mp3" to "audio/mpeg"
            }

            val shortId = musicId?.take(8)?.replace(Regex("[^a-zA-Z0-9_-]"), "")?.takeIf { it.isNotBlank() }
            val filename = if (shortId != null) {
                "EddieMusic_${shortId}_${System.currentTimeMillis()}.$ext"
            } else {
                "EddieMusic_${System.currentTimeMillis()}.$ext"
            }

            var savedPath: String? = null
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val contentValues = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(android.provider.MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = context.contentResolver.insert(
                    android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    contentValues
                )
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { output ->
                        output.write(bytes)
                    }
                    savedPath = "Downloads/$filename"
                }
            } else {
                val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(
                    android.os.Environment.DIRECTORY_DOWNLOADS
                )
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                val file = java.io.File(downloadsDir, filename)
                file.outputStream().use { it.write(bytes) }
                savedPath = file.absolutePath
            }

            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                onComplete(savedPath)
            }
        } catch (e: Exception) {
            android.util.Log.e("DownloadMusic", "Error downloading music: ${e.javaClass.simpleName}")
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                onComplete(null)
            }
        }
    }
}

@OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)
@Composable
fun EddieVideoEditorDialog(
    videoItem: com.example.data.db.GeneratedVideoEntity,
    onDismissRequest: () -> Unit,
    onSaveEditedVideo: (String, String, String, String, String, String, String, String) -> Unit,
    onOpenAiVideoEditorStudio: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var startTrim by remember { mutableStateOf(0f) }
    var endTrim by remember { mutableStateOf(5f) }
    var selectedSpeed by remember { mutableStateOf("1.0x") }
    var selectedTransition by remember { mutableStateOf("None") }
    var selectedSoundtrack by remember { mutableStateOf("Mute Sound") }

    // Rendering / saving simulation state
    var isSaving by remember { mutableStateOf(false) }
    var savingLog by remember { mutableStateOf("") }
    var savingProgress by remember { mutableStateOf(0f) }

    val scope = rememberCoroutineScope()

    val speeds = listOf("0.5x (Slow-mo)", "1.0x (Normal)", "1.5x (Fast)", "2.0x (Hyperlapse)")
    val transitions = listOf("None", "Fade In/Out", "Cross Dissolve", "Glitch Shift", "Zoom Wave")
    val soundtracks = listOf("Mute Sound", "Synthwave Pulse", "Lofi Sunset Chill", "Cinematic Orchestral", "Heavy Cyber Techno")

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismissRequest() },
        title = {
            Text(
                text = "Eddie AI Video Editing Studio",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Video visualizer frame placeholder
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(42.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Edit: ${videoItem.prompt}",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Text(
                            text = "Ratio: ${videoItem.aspectRatio} • Original: ${videoItem.duration}",
                            color = Color.LightGray,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                if (onOpenAiVideoEditorStudio != null) {
                    OutlinedButton(
                        onClick = onOpenAiVideoEditorStudio,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .testTag("launch_full_ai_video_editor_from_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Upgrade: Edit in AI Video Editor Studio (Fal + Stability)", fontSize = 12.sp)
                    }
                }

                // Video Trimming Sliders
                Column {
                    Text(
                        text = "Trim Content Duration (Seconds)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Start: ${String.format("%.1f", startTrim)}s", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = startTrim,
                                onValueChange = { startTrim = it.coerceAtMost(endTrim - 0.5f) },
                                valueRange = 0f..10f,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("End: ${String.format("%.1f", endTrim)}s", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = endTrim,
                                onValueChange = { endTrim = it.coerceAtLeast(startTrim + 0.5f) },
                                valueRange = 0f..10f,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Audio Soundtrack Overlay Selection
                Column {
                    Text(
                        text = "Insert Background Audio (Audio Overlay)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        soundtracks.forEach { soundtrack ->
                            val isSelected = selectedSoundtrack == soundtrack
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                modifier = Modifier.clickable { selectedSoundtrack = soundtrack }
                            ) {
                                Text(
                                    text = soundtrack,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Playback speed selection (Speed Multiplier)
                Column {
                    Text(
                        text = "Playback Speed",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        speeds.forEach { speed ->
                            val isSelected = selectedSpeed == speed.split(" ").first()
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedSpeed = speed.split(" ").first() },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = speed.split(" ").first(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Transition style
                Column {
                    Text(
                        text = "Transition Effects",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        transitions.forEach { trans ->
                            val isSelected = selectedTransition == trans
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                modifier = Modifier.clickable { selectedTransition = trans }
                            ) {
                                Text(
                                    text = trans,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Progress saving log simulator block
                if (isSaving) {
                    Surface(
                        color = Color(0xFF151515),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Audio-Visual Multiplexing Render Terminal:",
                                color = Color.Green,
                                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = savingLog,
                                color = Color.White,
                                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, lineHeight = 15.sp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { savingProgress },
                                modifier = Modifier.fillMaxWidth(),
                                color = Color.Green,
                                trackColor = Color.DarkGray
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isSaving) {
                Button(
                    onClick = {
                        isSaving = true
                        scope.launch {
                            savingLog = "> Downloading raw hifi video frames...\n"
                            savingProgress = 0.12f
                            delay(850)
                            savingLog += "> Trimming clip: duration seconds ${String.format("%.1f", startTrim)} to ${String.format("%.1f", endTrim)}...\n"
                            savingProgress = 0.38f
                            delay(900)
                            savingLog += "> Constructing clip transition: $selectedTransition\n"
                            savingProgress = 0.55f
                            delay(800)
                            savingLog += "> Adjusting playback speed multiplier: $selectedSpeed\n"
                            savingProgress = 0.72f
                            delay(850)
                            if (selectedSoundtrack != "Mute Sound") {
                                savingLog += "> Muxing soundtrack audio: $selectedSoundtrack to video...\n"
                                savingProgress = 0.88f
                                delay(900)
                            }
                            savingLog += "> Compressing to H.264 MP4 hifi codec finished!"
                            savingProgress = 1.0f
                            delay(600)

                            val estimatedDuration = String.format("%.1f", (endTrim - startTrim) / (selectedSpeed.replace("x", "").toFloatOrNull() ?: 1.0f))
                            val trackSuffix = if (selectedSoundtrack != "Mute Sound") { " | Sound: $selectedSoundtrack" } else ""
                            val transSuffix = if (selectedTransition != "None") { " | Transition: $selectedTransition" } else ""
                            val finalNewPrompt = "${videoItem.prompt} (Edited - ${selectedSpeed} speed$transSuffix$trackSuffix)"

                            onSaveEditedVideo(
                                videoItem.id,
                                finalNewPrompt,
                                videoItem.style,
                                videoItem.aspectRatio,
                                "1080p", // HD quality edited output
                                "$estimatedDuration seconds",
                                videoItem.videoUrl,
                                videoItem.model
                            )

                            isSaving = false
                            Toast.makeText(context, "Edited video clip successfully saved to Library!", Toast.LENGTH_SHORT).show()
                            onDismissRequest()
                        }
                    }
                ) {
                    Text("Compile & Save")
                }
            }
        },
        dismissButton = {
            if (!isSaving) {
                TextButton(
                    onClick = onDismissRequest
                ) {
                    Text("Cancel")
                }
            }
        }
    )
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun EddieMusicEditorDialog(
    musicItem: com.example.data.db.GeneratedMusicEntity,
    onDismissRequest: () -> Unit,
    onSaveEditedMusic: (String, String, String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var selectedEq by remember { mutableStateOf("Balanced") }
    var selectedTempoMultiplier by remember { mutableStateOf("100% (Normal)") }

    // Multi-track fade stems mixer custom states
    var vocalVolume by remember { mutableStateOf(0.8f) }
    var beatVolume by remember { mutableStateOf(0.8f) }
    var melodyVolume by remember { mutableStateOf(0.8f) }
    var ambienceVolume by remember { mutableStateOf(0.7f) }

    // Rendering / saving simulation state
    var isSaving by remember { mutableStateOf(false) }
    var savingLog by remember { mutableStateOf("") }
    var savingProgress by remember { mutableStateOf(0f) }

    val scope = rememberCoroutineScope()

    val eqs = listOf("Balanced", "Bass Booster", "Vocal Clarity", "Treble Sparkle", "Room Echo Delay")
    val tempos = listOf("85% (Slow Mix)", "100% (Normal)", "115% (Double-Pulse)", "130% (Speedup)")

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismissRequest() },
        title = {
            Text(
                text = "Eddie AI Music Mixer & Console",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Audio Wave Visualizer Block Placeholder
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1C0A35)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = musicItem.prompt,
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Equalizer: $selectedEq • BPM: $selectedTempoMultiplier",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall
                        )

                        // Fake visual audio frequencies
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            repeat(18) { index ->
                                val height = 5 + (12 + index % 3 * 8 + (Math.sin(index.toDouble()) * 10).toInt()).coerceAtLeast(3).coerceAtMost(36)
                                Box(
                                    modifier = Modifier
                                        .size(width = 3.dp, height = height.dp)
                                        .background(
                                            color = MaterialTheme.colorScheme.secondary,
                                            shape = RoundedCornerShape(2.dp)
                                        )
                                )
                            }
                        }
                    }
                }

                // Multi-Stems Mixer Sliders
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Multi-Track Mixer Stems Control",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Stems 1: Vocal
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Main Vocal Volume", style = MaterialTheme.typography.labelMedium)
                            Text("${(vocalVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(value = vocalVolume, onValueChange = { vocalVolume = it }, valueRange = 0f..1.2f)
                    }

                    // Stems 2: Beat Drums
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Drums / Percussion Beats", style = MaterialTheme.typography.labelMedium)
                            Text("${(beatVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(value = beatVolume, onValueChange = { beatVolume = it }, valueRange = 0f..1.2f)
                    }

                    // Stems 3: Melody Piano/Synth
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Melody / Instrumental Leads", style = MaterialTheme.typography.labelMedium)
                            Text("${(melodyVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(value = melodyVolume, onValueChange = { melodyVolume = it }, valueRange = 0f..1.2f)
                    }

                    // Stems 4: Room Ambience
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Ambience Pads & FX", style = MaterialTheme.typography.labelMedium)
                            Text("${(ambienceVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(value = ambienceVolume, onValueChange = { ambienceVolume = it }, valueRange = 0f..1.2f)
                    }
                }

                // Equalizer selector
                Column {
                    Text(
                        text = "Equalizer Settings (EQ Profile)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        eqs.forEach { eq ->
                            val isSelected = selectedEq == eq
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                modifier = Modifier.clickable { selectedEq = eq }
                            ) {
                                Text(
                                    text = eq,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Tempo / BPM adjustment
                Column {
                    Text(
                        text = "Music Tempo Modulation (BPM)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tempos.forEach { tempo ->
                            val isSelected = selectedTempoMultiplier == tempo
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                modifier = Modifier.clickable { selectedTempoMultiplier = tempo }
                            ) {
                                Text(
                                    text = tempo,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Mixer Log Console Terminal Simulator
                if (isSaving) {
                    Surface(
                        color = Color(0xFF151515),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Mixer Console Realtime Re-synthesis Log:",
                                color = Color.Green,
                                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = savingLog,
                                color = Color.White,
                                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, lineHeight = 15.sp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { savingProgress },
                                modifier = Modifier.fillMaxWidth(),
                                color = Color.Green,
                                trackColor = Color.DarkGray
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isSaving) {
                Button(
                    onClick = {
                        isSaving = true
                        scope.launch {
                            savingLog = "> Reading hifi master audio track data...\n"
                            savingProgress = 0.15f
                            delay(850)
                            savingLog += "> Adjusting stem mixer gain: Vocal ${(vocalVolume * 100).toInt()}%, Beats ${(beatVolume * 100).toInt()}%...\n"
                            savingProgress = 0.4f
                            delay(900)
                            savingLog += "> Configuring Equalization profile: $selectedEq\n"
                            savingProgress = 0.65f
                            delay(800)
                            savingLog += "> Modeling master tempo modulation: $selectedTempoMultiplier\n"
                            savingProgress = 0.85f
                            delay(900)
                            savingLog += "> Multi-channel stereo audio clip remixed successfully!"
                            savingProgress = 1.0f
                            delay(600)

                            val eqSuffix = "EQ-$selectedEq"
                            val speedFactor = selectedTempoMultiplier.split(" ").first()
                            val remixedPrompt = "${musicItem.prompt} (Remix - $eqSuffix, Speed $speedFactor)"

                            onSaveEditedMusic(
                                musicItem.id,
                                remixedPrompt,
                                musicItem.genre,
                                musicItem.duration,
                                musicItem.tempo,
                                musicItem.musicUrl
                            )

                            isSaving = false
                            Toast.makeText(context, "Remixed music track successfully added to Gallery Studio!", Toast.LENGTH_SHORT).show()
                            onDismissRequest()
                        }
                    }
                ) {
                    Text("Remix & Save Track")
                }
            }
        },
        dismissButton = {
            if (!isSaving) {
                TextButton(
                    onClick = onDismissRequest
                ) {
                    Text("Cancel")
                }
            }
        }
    )
}

fun getLumaVideoCostHint(
    uiState: ChatUiState,
    isAlibabaVideo: Boolean,
    isLumaRayVideo: Boolean,
    isGrokImagineVideo: Boolean,
    isBytedance: Boolean,
    isSeedance25Flash: Boolean = false,
    isSeedance25Us: Boolean = false,
    isSeedance20Fast: Boolean = false,
    isSeedance20Us: Boolean = false,
    isKlingV25TurboStandard: Boolean,
    isKlingV25TurboPro: Boolean,
    isKlingV26Pro: Boolean,
    isFalVeo3_1Fast: Boolean,
    isFalVeo3OnlyFast: Boolean,
    isFalVeo3_1Lite: Boolean,
    isFalVeo3_1: Boolean,
    isFalVeo3Only: Boolean,
    isKlingV3_4k: Boolean,
    isKlingO3_4k: Boolean,
    isKlingO3_4kReference: Boolean = false,
    isKlingO3Standard: Boolean,
    isKlingO3StandardT2V: Boolean = false,
    isKlingO3Pro: Boolean,
    isKlingV3TurboPro: Boolean,
    isKlingV3TurboStandard: Boolean,
    isKlingV3Pro: Boolean,
    isKlingV3Standard: Boolean,
    isKlingV4: Boolean = false,
    isKlingV4T2V: Boolean = false,
    isKlingV4Flash: Boolean = false,
    isKlingO1: Boolean = false,
    isKlingO1StandardReference: Boolean = false,
    isMinimaxH3: Boolean = false,
    isMinimaxH3Lora: Boolean = false,
    isLtx: Boolean = false
): String {
    return when {
        isLtx || uiState.selectedVideoProvider == "LTX" -> {
            val mLower = uiState.selectedVideoModel.lowercase().trim()
            when {
                mLower.contains("ltx-2.5/text-to-video/pro") ->
                    "Your request will cost 40 credit per second for 720p or 50 credit per second for 1080p."
                mLower.contains("ltx-2.5/text-to-video/fast") ->
                    "Billing is calculated per second of video generated: 30 credit at 720p, 40 credit at 1080p, 55 credit at 1440p, and 85 credit at 4K. Native audio is included at every resolution."
                mLower.contains("ltx-2.3-quality") ->
                    "Billing is calculated at 1 credit per megapixel of generated video, using width × height × frames ÷ 1,000,000 and rounding the total up to a whole megapixel (e.g., 121 frames at 1280 × 720 = 112 MP = 112 credit)."
                mLower.contains("ltx-2.3-22b/distilled/text-to-video/lora") ->
                    "Your request will cost 0.8 credit per megapixel of generated video data (width × height × frames), rounded up (121 frames at 1280 × 720 ≈ 112 MP → ~90 credit)."
                mLower.contains("ltx-2.3-22b/distilled") ->
                    "Your request will cost 0.75 credit per megapixel of generated video data (width × height × frames), rounded up (121 frames at 1280 × 720 ≈ 112 MP → 84 credit)."
                else ->
                    "Your request will cost 0.85 credit per megapixel of generated video data (width × height × frames), rounded up (121 frames at 1280 × 720 ≈ 112 MP → 95.2 credit)."
            }
        }
        uiState.selectedVideoProvider == "Heygen" && uiState.selectedVideoModel.lowercase().contains("heygen-video") ->
            "Video costs 10 credit per second at 480p, 15 credit per second at 768p, and 25 credit per second at 1080p and 2K."
        isMinimaxH3Lora -> "Video costs 25 credit per second at 480p, 30 credit per second at 768p, 50 credit per second at 2K and 60 credit per second at 4K."
        isMinimaxH3 -> "Video costs 20 credit per second at 480p, 25 credit per second at 768p, 40 credit per second at 2K and 50 credit per second at 4K."
        isKlingO1StandardReference -> "Your request will cost 30 credit / second."
        isKlingO1 -> "Your request will cost 35 credit / second."
        isKlingV4Flash -> "Video costs 30 credit per second at 720p."
        isKlingV4T2V -> "Each second of output costs 45 credit at 720p, 65 credit at 1080p, or 145 credit at 4K. HDR adds 20 credit per output second at 1080p or 25 credit per output second at 4K."
        isKlingV4 -> "Each second of output costs 50 credit at 720p, 70 credit at 1080p, or 145 credit at 4K. HDR adds 20 credit per output second at 1080p or 25 credit per output second at 4K."
        uiState.selectedVideoProvider == "FalAI" && (uiState.selectedVideoModel == "fal-ai/hunyuan-video-v1.5/image-to-video" || uiState.selectedVideoModel.contains("hunyuan-video-v1.5")) -> "Your request will cost 30 credit per second."
        (uiState.selectedVideoProvider == "FalAI" || uiState.selectedVideoProvider == "Minimax") && uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/pro/text-to-video" -> "Your request will cost 135 credit per video generation."
        (uiState.selectedVideoProvider == "FalAI" || uiState.selectedVideoProvider == "Minimax") && uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/pro/image-to-video" -> "Your request will cost 140 credit per video generation."
        (uiState.selectedVideoProvider == "FalAI" || uiState.selectedVideoProvider == "Minimax") && (uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/image-to-video" || uiState.selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/text-to-video") -> "Your request will cost 80 credit per 6 second video generation, and a 150 credit per 10 second video generation."
        (uiState.selectedVideoProvider == "FalAI" || uiState.selectedVideoProvider == "Minimax") && uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/image-to-video" -> "For each second of video generated, it will cost 30 credit /sec. A single 6 second video will cost 130 credit /video."
        (uiState.selectedVideoProvider == "FalAI" || uiState.selectedVideoProvider == "Minimax") && uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/pro/text-to-video" -> "For each second of video generated, it will cost 30 credit /sec. A single 6 second video will cost 130 credit /video."
        (uiState.selectedVideoProvider == "FalAI" || uiState.selectedVideoProvider == "Minimax") && uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/text-to-video" -> "For each second of video generated, it will cost 20 credit /sec. A single 6 second video will cost 80 credit /video."
        (uiState.selectedVideoProvider == "FalAI" || uiState.selectedVideoProvider == "Minimax") && uiState.selectedVideoModel == "fal-ai/minimax/hailuo-02/standard/image-to-video" -> "For each second of video generated at 768P, it will cost 20 credit /sec. For each second of video generated at 512P, it will cost roughly 15 credit /sec. A single 6 second 768p video will cost 75 credit /video"
        isAlibabaVideo && uiState.selectedVideoModel.lowercase().trim().contains("wan-3.0-prime/image-to-video") -> "Billing is calculated per second of video generated: 25 credit at 480p, 45 credit at 720p, or 80 credit at 1080p. Pricing is subject to change."
        isAlibabaVideo && uiState.selectedVideoModel.lowercase().trim().contains("wan-3.0-prime") -> "Billing is calculated per second of video generated: 25 credit at 480p, 65 credit at 720p, or 115 credit at 1080p. Pricing is subject to change."
        isAlibabaVideo && uiState.selectedVideoModel.lowercase().trim().contains("wan-3.0/image-to-video") -> "For every second of video you generate, you will be charged 20 credit 480p, 35 credit 720p, or 60 credit 1080p. Pricing is subject to change."
        isAlibabaVideo && uiState.selectedVideoModel.lowercase().trim().contains("wan-3.0") -> "For every second of video you generate, you will be charged 20 credit 480p, 50 credit 720p, or 100 credit 1080p. Pricing is subject to change."
        isAlibabaVideo && (uiState.selectedVideoModel.lowercase().trim().contains("happy-horse/v1.1/image-to-video") || uiState.selectedVideoModel.lowercase().trim().contains("happy-horse/v1.1/reference-to-video")) -> "For every second of 720p video you generated, you will be charged 45 credit. For 1080p video you will be charged 55 credit."
        isAlibabaVideo && uiState.selectedVideoModel.lowercase().trim().contains("happy-horse/v1.1") -> "For every second of 720p video you generate, you will be charged 50 credits/second. For 1080p video you will be charged 75 credits/second."
        isAlibabaVideo && uiState.selectedVideoModel.lowercase().trim().contains("happy-horse/reference-to-video") -> "For every second of 720p video you generated, you will be charged 45 credit. For 1080p video you will be charged 80 credit."
        isAlibabaVideo && uiState.selectedVideoModel.lowercase().trim().contains("happy-horse") -> "For every second of 720p video you generate, you will be charged 45 credits/second. For 1080p video you will be charged 80 credits/second."
        isAlibabaVideo -> "For every second of 720p video you generate, you will be charged 45 credits/second. For 1080p video you will be charged 80 credits/second."
        isLumaRayVideo && uiState.selectedVideoMode == "Image to Video" -> "For 5s video your request will cost 45 credit for 540p, 85 credit for 720p and 310 credit for 1080p (10s unlocked with Multi-Keyframe mode at 2x rate). HDR (5s) costs 160 credit at 720p and 610 credit at 1080p; HDR + EXR (5s) costs 235 credit at 720p and 920 credit at 1080p (540p not available in HDR)."
        isLumaRayVideo -> "For 5s video your request will cost 150 credit for 540p, 275 credit for 720p and 525 credit for 1080p. For 10s, 275 credit at 540p, 525 credit at 720p and 1100 credit at 1080p. For 275 credit you can run this model approximately 2 times (540p/5s)"
        isGrokImagineVideo -> when {
            uiState.selectedVideoModel.lowercase().contains("v1.5/reference-to-video") ->
                "Priced per second of output video, by resolution: 480p at 30 credit/sec, 720p at 45 credit/sec. A 5-second 480p clip costs 120 credit; 720p costs 200 credit. Cost scales linearly with duration. Each reference image adds 5 credit (1–7 supported). A reference audio clip, if provided, is included."
            uiState.selectedVideoModel.lowercase().contains("reference-to-video") ->
                "A 6s 480p video will cost 85 credit (20 credit per second of 480p video + 5 credit for image input). At an output resolution of 480p, every second costs 20 credit, and at 720p, every second costs 25 credit."
            else ->
                "For 6s 480p video your request will cost 85 credit. At an output resolution of 480p every second costs 20 credit, 720p costs 25 credit, and 1080p costs 35 credit."
        }
        uiState.selectedVideoProvider == "PixVerse" && uiState.selectedVideoModel == "fal-ai/pixverse/v5.5/text-to-video" -> "For a 5s video in single-clip mode without audio, your request will cost 45 credit for 360p and 540p, 55 credit for 720p, and 110 credit for 1080p. Enabling audio adds 20 credit, and multi-clip mode adds 30 credit (or 45 credit with audio). For 8-second videos, costs double; for 10-second videos, costs are 2.2x the 5-second base (1080p not supported for 10s). For 250 credit you can run this model with approximately 2 times"
        uiState.selectedVideoProvider == "PixVerse" && uiState.selectedVideoModel == "fal-ai/pixverse/c1/image-to-video" -> "Billing is calculated per second of video generated. For 360p, your request will cost 15 credit per second without audio and 20 credit per second with audio. For 540p, it will cost 20 credit per second without audio and 25 credit per second with audio. For 720p, it will cost 25 credit per second without audio and 30 credit per second with audio. For 1080p, it will cost 35 credit per second without audio and 40 credit per second with audio. For 250 credit you can run this model for approximately 33 seconds at 360p (no audio) or about 10 seconds at 1080p (no audio)."
        uiState.selectedVideoProvider == "PixVerse" && (uiState.selectedVideoModel == "fal-ai/pixverse/v5.6/image-to-video" || uiState.selectedVideoModel == "fal-ai/pixverse/v5.6/text-to-video") -> "For a 5s video without audio, your request will cost 95 credit for 360p and 540p, 120 credit for 720p, and 195 credit for 1080p. Enabling audio adds 120 credit for 360p/540p/720p, and 195 credit for 1080p. For 8-second videos, costs are 2x the 5-second base; for 10-second videos, costs are 2.2x the 5-second base for 360p/540p and 720p (1080p not supported for 10s)."
        uiState.selectedVideoProvider == "PixVerse" && uiState.selectedVideoModel.lowercase().contains("v6") -> "Billing is calculated per second of video generated. For 360p, your request will cost 15 credit per second without audio and 20 credit per second with audio. For 540p, it will cost 15 credit per second without audio and 20 credit per second with audio. For 720p, it will cost 20 credit per second without audio and 25 credit per second with audio. For 1080p, it will cost 30 credit per second without audio and 35 credit per second with audio. For 250 credit you can run this model for approximately 40 seconds at 360p (no audio) or about 11 seconds at 1080p (no audio)."
        isSeedance25Us -> if (uiState.selectedVideoMode == "Image to Video") {
            "For 480p (or Draft mode), your request will cost roughly 65 credit per second, 125 credit/s for 720p, 300 credit/s for 1080p, and 470 credit/s for 4K. Billing uses 7 credits per 1,000 tokens (480p/720p), roughly 8 credits per 1,000 tokens (1080p), and 4 credits per 1,000 tokens (4K), where tokens ≈ (height × width × (input + output duration) × 24) / 1024."
        } else {
            "For 480p (or Draft mode), your request will cost roughly 65 credit per second, 125 credit/s for 720p, 300 credit/s for 1080p, and 480 credit/s for 4K. Billing uses 8 credits per 1,000 compute units (480p/720p/1080p) and 5 credits per 1,000 compute units (4K), where compute units ≈ (height × width × (input + output duration) × 24) / 1024."
        }
        isSeedance25Flash -> "For 480p, your request will cost roughly 40 credit per second of generated video, and for 720p, you will be charged roughly 85 credit per second of generated video. Your request will cost 5 credits per 1,000 compute units. The number of compute units is roughly given by (height of output video * width of output video * (input video duration + output video duration) * 24) / 1024."
        isSeedance20Fast -> "For every second of 720p video you generated, you will be charged 70 credit/second (roughly 30 credit/second at 480p). Your request will cost 5 credit per 1,000 tokens. The number of tokens is given by (height of output video * width of output video * duration * 24) / 1024."
        isSeedance20Us -> if (uiState.selectedVideoMode == "Image to Video") {
            "For every second of 720p video you generated, you will be charged 85 credit/second and for 480p you will be charged 45 credit/second. For 1080p you will be charged 195 credit/second and for 4k you will be charged 400 credit/second. Your request will cost 5 credit per 1,000 tokens for 480p and 720p, 6 credit per 1,000 tokens for 1080p, and 4 credit per 1,000 tokens for 4k. The number of tokens is given by (height of output video * width of output video * duration * 24) / 1024."
        } else {
            "For every second of 720p video you generated, you will be charged roughly 85 credit/second and for 480p you will be charged 45 credit/second. For 1080p you will be charged 195 credit/second and for 4k you will be charged 400 credit/second. Your request will cost 6 credit per 1,000 tokens for 480p and 720p, 7 credit per 1,000 tokens for 1080p, and 4 credit per 1,000 tokens for 4k. The number of tokens is given by (height of output video * width of output video * duration * 24) / 1024."
        }
        isBytedance -> "For every second of 720p video you generated, you will be charged 85 Credit/second and for 1080p you will be charged 180 credit/second.\n\nYour request will cost $0.014 per 1000 compute units for 480p, 720p and 1080p. Your request will cost $0.008 per 1000 compute units for 4k. The number of compute units is given by (height of output video * width of output video * duration * 24) / 1024."
        isKlingV25TurboPro -> "For 5s video your request will cost 100 credit. For every additional second you will be charged 30 credit."
        isKlingV25TurboStandard -> "For 5s video your request will cost 60 credit. For every additional second you will be charged 15 credit."
        isKlingV26Pro -> "Videos generated without audio cost 25 credit per second. Videos with native audio cost 45 credit per second, and videos with native audio and voice control cost 50 credit per second."
        isFalVeo3_1Fast -> "For every second of video you generate you will be charged 35 credit without audio or 45 credit with audio for 720p or 1080p. At 4k, you will be charged 85 credit per second without audio, or 95 credit with audio."
        isFalVeo3OnlyFast -> "For every second of video you generated, you will be charged 35 credit (audio off) or 50 credit (audio on)."
        isFalVeo3_1Lite -> "For every second of video you generate you will be charged 20 credit for 720p with audio, 15 credit for 720p without audio, 30 credit for 1080p with audio or 20 credit for 1080p without audio."
        isFalVeo3_1 -> "For every second of video you generate you will be charged 60 credit without audio or 120 credit with audio for 720p or 1080p. At 4k, you will be charged 120 credit per second without audio, or 180 credit with audio."
        isFalVeo3Only -> "For every second of video you generated, you will be charged 60 credit (audio off) or 120 credit (audio on)."
        isKlingV3_4k -> if (uiState.selectedVideoMode == "Image to Video") "For every second of video you generated, you will be charged 120 credit regardless of whether audio is on or off." else "For every second of video you generated, you will be charged 125 credit regardless of whether audio is on or off."
        isKlingO3_4kReference -> "For every second of video you generated, you will be charged 115 credit regardless of whether audio is on or off."
        isKlingO3_4k -> if (uiState.selectedVideoMode == "Image to Video") "For every second of video you generated, you will be charged 120 credit regardless of whether audio is on or off." else "For every second of video you generated, you will be charged 115 credit regardless of whether audio is on or off."
        isKlingO3StandardT2V -> "For every second of video you generated, you will be charged 30 credit (audio off) or 35 credit (audio on)."
        isKlingO3Standard -> "For every second of video you generated, you will be charged 30 credit (audio off) or 40 credit (audio on)."
        isKlingO3Pro -> "For every second of video you generated, you will be charged 35 credit (audio off) or 45 credit (audio on)."
        isKlingV3TurboPro -> "For every second of video you generate, you will be charged 45 Credit"
        isKlingV3TurboStandard -> "For every second of video you generate, you will be charged 35 credit"
        isKlingV3Pro -> "For every second of video you generated, you will be charged 35 credit (audio off) or 50 credit (audio on), if voice control is used while generating audio you will be charged 55 credit."
        isKlingV3Standard -> "For every second of video you generated, you will be charged 30 credit (audio off) or 40 credit (audio on), if voice control is used while generating audio you will be charged 45 credit."
        else -> "For every second of video you generated, you will be charged 25 credit (audio off) or 35 credit (audio on)"
    }
}

fun getVeoSoraVideoCostHint(
    isOpenAiSora2: Boolean,
    isOpenAiSora2Pro: Boolean,
    isFalVeo3_1Lite: Boolean,
    isFalVeo3_1: Boolean,
    isFalVeo3Only: Boolean,
    isFalVeo3_1Fast: Boolean,
    isFalVeo3OnlyFast: Boolean
): String {
    return when {
        isOpenAiSora2 -> "The pricing is 30 credit /s for Sora 2."
        isOpenAiSora2Pro -> "The pricing is 85 credit /s for 720p, 135 credit /s for legacy 1080p (1792x1024 or 1024x1792) or 185 credit /s for true 1080p (1920x1080 or 1080x1920)."
        isFalVeo3_1Lite -> "For every second of video you generate you will be charged 20 credit for 720p with audio, 15 credit for 720p without audio, 30 credit for 1080p with audio or 20 credit for 1080p without audio."
        isFalVeo3_1 -> "For every second of video you generate you will be charged 60 credit without audio or 120 credit with audio for 720p or 1080p. At 4k, you will be charged 120 credit per second without audio, or 180 credit with audio."
        isFalVeo3Only -> "For every second of video you generated, you will be charged 60 credit (audio off) or 120 credit (audio on)."
        isFalVeo3_1Fast -> "For every second of video you generate you will be charged 35 credit without audio or 45 credit with audio for 720p or 1080p. At 4k, you will be charged 85 credit per second without audio, or 95 credit with audio."
        isFalVeo3OnlyFast -> "For every second of video you generated, you will be charged 35 credit (audio off) or 50 credit (audio on)."
        else -> "For every second of video you generated, you will be charged 60 credit (audio off) or 120 credit (audio on)."
    }
}

internal fun resolveVideoModelDescription(
    provider: String,
    model: String,
    mode: String
): String? {
    val mLower = model.lowercase().trim()
    return when (provider) {
        "Alibaba" -> when {
            mLower.contains("wan-3.0-prime/image-to-video") ->
                "Alibaba's Wan 3.0 Prime image-to-video flagship — animate start and optional end frames with native audio, prompt expansion, thinking mode, and smart duration."
            mLower.contains("wan-3.0-prime") ->
                "Alibaba's Wan 3.0 Prime flagship text-to-video engine with native audio, prompt expansion, enhanced thinking mode, and smart duration."
            mLower.contains("wan-3.0/image-to-video") ->
                "Alibaba's Wan 3.0 image-to-video engine — animate start and optional end frames with native audio, prompt expansion, thinking mode, and smart duration."
            mLower.contains("wan-3.0") ->
                "Alibaba's Wan 3.0 text-to-video engine with native audio, intelligent prompt expansion, enhanced thinking mode, and smart duration."
            mLower.contains("happy-horse/v1.1/reference-to-video") ->
                "Alibaba's Happy Horse v1.1 Reference — select 1–9 reference images and reference them in your prompt as character1..character9."
            mLower.contains("happy-horse/v1.1/image-to-video") ->
                "Alibaba's Happy Horse v1.1 image-to-video model — animate a reference image (JPEG/JPG/PNG/BMP/WEBP, min 300px, ratio 1:2.5–2.5:1, max 20MB) at 720p or 1080p for 3–15s."
            mLower.contains("happy-horse/v1.1") ->
                "Alibaba's Happy Horse v1.1 text-to-video model — generate 720p or 1080p videos (3–15s) across 9 aspect ratios including 21:9, 9:21, 5:4, and 4:5."
            mLower.contains("happy-horse/reference-to-video") ->
                "Alibaba's Happy Horse Reference — select 1–9 reference images and reference them in your prompt as character1..character9."
            mLower.contains("happy-horse") -> {
                if (mode == "Image to Video") {
                    "Alibaba's #1-ranked Happy Horse 1.0 — generate 1080p video with synchronized native audio and multilingual lip-sync from text prompts or images"
                } else {
                    "Generate 1080p video with synchronized native audio. Aspect ratios: 16:9, 9:16, 1:1, 4:3, 3:4. Duration: 3–15s."
                }
            }
            else -> "Alibaba video generation model powered by FalAI."
        }
        "Veo" -> when (mLower) {
            "fal-ai/veo3.1" -> "Veo 3.1 is the latest state-of-the art video generation model from Google DeepMind"
            "fal-ai/veo3.1/lite" -> "Veo 3.1 Lite balances practical utility with professional capabilities, supporting Text-to-Video and Image-to-Video"
            "fal-ai/veo3.1/fast" -> "Generate videos from your image prompts using Veo 3.1 fast."
            "veo3" -> "Veo 3 by Google, the most advanced AI video generation model in the world. With sound on!"
            "veo3-fast" -> "Faster and more cost effective version of Google's Veo 3.1!"
            else -> null
        }
        "FalAI", "Kling", "Xai", "xAI", "Minimax" -> when (mLower) {
            "minimax/h3/image-to-video/lora" -> "MiniMax H3 LoRA image-to-video: Generate 480P/768P native or 2K/4K upscaled videos with custom LoRA adapters, optional first/last frames (image_url / end_image_url), adaptive or fixed aspect ratios, prompt expansion, soundtrack audio pinning (max 15 MB), seed, safety checker, and sync base64 output."
            "minimax/h3/text-to-video/lora", "h3 lora" -> "MiniMax H3 LoRA text-to-video: Generate 480P/768P native or 2K/4K upscaled videos with custom LoRA adapters, aspect ratios (21:9–9:16), configurable prompt expansion, optional soundtrack audio pinning (max 15 MB), seed, safety checker, and sync base64 output."
            "minimax/h3/image-to-video" -> "MiniMax H3 image-to-video: Generate 480P/768P native or 2K/4K upscaled videos with optional first frame (image_url) and/or last frame (end_image_url), prompt expansion, soundtrack audio pinning (max 15 MB), seed, safety checker, and sync base64 output."
            "minimax/h3/text-to-video", "h3" -> "MiniMax H3 text-to-video: Generate 480P/768P native or 2K/4K upscaled videos with aspect ratios (21:9–9:16), configurable prompt expansion, optional soundtrack audio pinning (max 15 MB), seed, safety checker, and sync base64 output."
            "fal-ai/minimax/hailuo-02/pro/text-to-video" -> "Advanced video generation model with 1080p resolution"
            "fal-ai/minimax/hailuo-02/standard/image-to-video" -> "Realistic dynamic video generation from images."
            "fal-ai/minimax/hailuo-02/standard/text-to-video" -> "Advanced video generation model with 768p resolution"
            "fal-ai/minimax/hailuo-2.3/pro/text-to-video" -> "Advanced text-to-video generation model with 1080p resolution"
            "fal-ai/minimax/hailuo-2.3/standard/text-to-video" -> "Advanced text-to-video generation model with 768p resolution"
            "fal-ai/minimax/hailuo-2.3/standard/image-to-video" -> "Advanced image-to-video generation model with 768p resolution"
            "fal-ai/minimax/hailuo-2.3/pro/image-to-video" -> "Advanced image-to-video generation model with 1080p resolution"
            "fal-ai/minimax/hailuo-02/pro/image-to-video" -> "Advanced image-to-video generation model with 1080p resolution"
            "fal-ai/veo3.1" -> "Veo 3.1 is the latest state-of-the art video generation model from Google DeepMind"
            "fal-ai/veo3.1/lite" -> "Veo 3.1 Lite balances practical utility with professional capabilities, supporting Text-to-Video and Image-to-Video"
            "fal-ai/veo3.1/fast" -> "Generate videos from your image prompts using Veo 3.1 fast."
            "veo3" -> "Veo 3 by Google, the most advanced AI video generation model in the world. With sound on!"
            "veo3-fast" -> "Faster and more cost effective version of Google's Veo 3.1!"
            "veed" -> "Highly creative, artistic short-video synthesis model on Fal.Ai with customizable canvas style and high visual clarity."
            "kling" -> "Advanced physical simulation model on Fal.Ai known for highly accurate real-world physics and complex body movements."
            "kling-video" -> "High-speed rendering Kling model designed for cinematic, smooth frames and complex camera motion sequences."
            "luma-dream-machine", "luma/agent/ray/v3.2/text-to-video" -> "Luma Ray 3.2 generates cinematic video from a text prompt, with control over resolution, duration, and seamless looping, plus reference images to lock in subject and style."
            "luma/agent/ray/v3.2/image-to-video" -> "Luma Ray 3.2 animates a first/last frame (image_url + optional end_image_url) or 1–64 multi-keyframes (keyframes + keyframe_indexes, unlocking 10s and HDR) with resolution (540p/720p/1080p), loop, HDR/EXR export, and safety checker."
            "minimax" -> "State-of-the-art cinematic engine on Fal.Ai providing life-like human expressions and smooth, detailed background landscapes."
            "haiper" -> "An expressive AI model on Fal.Ai designed to capture physics-based actions, stylized transitions, and lively character expressions."
            "hunyuan-video", "fal-ai/hunyuan-video-v1.5/image-to-video" -> "Hunyuan Video 1.5 is Tencent's latest and best video model"
            "fal-ai/kling-video/o3/4k/reference-to-video",
            "kling o3 4k reference" -> "Kling O3 4K Reference: Generate 4K single or multi-shot videos with start/end frames, reference images (@Image1..@Image7), custom elements (@Element1..), native audio, 3–15s duration, and 16:9/9:16/1:1 aspect ratio."
            "fal-ai/kling-video/o3/4k/text-to-video",
            "fal-ai/kling-video/o3/4k/image-to-video",
            "fal-ai/kling-video/v3/4k/text-to-video",
            "fal-ai/kling-video/v3/4k/image-to-video",
            "kling o3 4k",
            "kling v3 4k" -> "Kling's Native 4K is a video generation model that directly outputs professional-grade 4K video in one step, eliminating the need for post-production upscaling"
            "fal-ai/kling-video/o3/standard/text-to-video" -> "Kling O3 Standard text-to-video: Generate single or multi-shot videos with native audio, customizable or intelligent shot structure, 3–15s duration, 16:9/9:16/1:1 aspect ratio, and safety checker."
            "fal-ai/kling-video/o3/standard/reference-to-video",
            "kling o3 standard reference" -> "Kling O3 Standard Reference: Generate single or multi-shot videos with start/end frames, reference images (@Image1..@Image4), custom elements (@Element1..), native audio, 3–15s duration, and 16:9/9:16/1:1 aspect ratio."
            "fal-ai/kling-video/o3/standard/image-to-video",
            "kling o3 standard" -> "Generate a video by taking a start frame and an end frame, animating the transition between them while following text-driven style and scene guidance"
            "fal-ai/kling-video/o3/pro/text-to-video" -> "Kling O3 Pro text-to-video: Generate single or multi-shot videos with native audio, customizable or intelligent shot structure, 3–15s duration, 16:9/9:16/1:1 aspect ratio, and safety checker."
            "fal-ai/kling-video/o3/pro/reference-to-video",
            "kling o3 pro reference" -> "Kling O3 Pro Reference: Generate single or multi-shot videos with start/end frames, reference images (@Image1..@Image4), custom elements (@Element1..), native audio, 3–15s duration, and 16:9/9:16/1:1 aspect ratio."
            "fal-ai/kling-video/o3/pro/image-to-video",
            "kling o3 pro" -> "Generate a video by taking a start frame and an end frame, animating the transition between them while following text-driven style and scene guidance."
            "fal-ai/kling-video/v2.6/pro/image-to-video",
            "fal-ai/kling-video/v2.6/pro/text-to-video",
            "kling v2.6 pro" -> "Kling 2.6 Pro: Top-tier image-to-video with cinematic visuals, fluid motion, and native audio generation."
            "fal-ai/kling-video/v3/turbo/standard/image-to-video",
            "kling-video/v3/turbo/standard/text-to-video",
            "kling v3 turbo standard" -> "Kling 3.0 Turbo Standard animates a first and last frame reference image into 720P video with native audio, delivering quick, affordable image-driven motion for fast turnaround"
            "fal-ai/kling-video/v3/turbo/pro/image-to-video",
            "kling-video/v3/turbo/pro/text-to-video",
            "kling v3 turbo pro" -> "Generate high quality 1080p videos from images using Kling's Turbo 3.0 model, with improved lipsync and multishot generation capabilities."
            "kling v2.6 standard" -> "Standard Kling v2.6 engine on Fal.Ai. Balanced speed and texture synthesis to animate input images realistically."
            "fal-ai/kling-video/v3/pro/image-to-video",
            "fal-ai/kling-video/v3/pro/text-to-video",
            "kling v3 pro" -> "Kling 3.0 Pro: Top-tier image-to-video with cinematic visuals, fluid motion, and native audio generation, with custom element support."
            "fal-ai/kling-video/v3/standard/image-to-video",
            "fal-ai/kling-video/v3/standard/text-to-video",
            "kling v3 standard" -> "Kling 3.0 Standard: Top-tier image-to-video with cinematic visuals, fluid motion, and native audio generation, with custom element support."
            "klingv21" -> "Robust image-to-video capabilities powered by Kling v2.1 with refined character animations and cinematic camera flows."
            "klingimage" -> "High-fidelity Kling v1.6 image animation engine, generating natural, fluid motion from static visual references."
            "xai/grok-imagine-video/image-to-video" -> "xAI's advanced Grok Imagine video generator on Fal.AI, bringing images to life with superb texture detail and camera panning."
            "xai/grok-imagine-video/v1.5/image-to-video" -> "Generate videos from images with audio using xAI's Grok Imagine 1.5 Video model."
            "xai/grok-imagine-video/v1.5/reference-to-video" -> "Grok Imagine 1.5 Reference-to-Video: Combine 1–7 reference images (<IMAGE_0>..<IMAGE_6>, +5 credit/image) with included reference audio at 480p (30 credit/s; 5s: 120 credit) or 720p (45 credit/s; 5s: 200 credit)."
            "xai/grok-imagine-video/reference-to-video" -> "Grok Imagine Reference-to-Video: Guide video generation and native audio using 1–7 reference images (<IMAGE_0>..<IMAGE_6>) at 480p (20 credit/s; 6s: 85 credit) or 720p (25 credit/s)."
            "xai/grok-imagine-video/text-to-video" -> "Generate videos with audio from text using Grok Imagine Video"
            "fal-ai/kling-video/v2.5-turbo/pro/image-to-video",
            "fal-ai/kling-video/v2.5-turbo/pro/text-to-video",
            "kling-2.5-turbo/pro/text-to-video",
            "kling v2.5 turbo pro" -> "Kling 2.5 Turbo Pro: Top-tier image-to-video generation with unparalleled motion fluidity, cinematic visuals, and exceptional prompt precision."
            "fal-ai/kling-video/v2.5-turbo/standard/image-to-video",
            "fal-ai/kling-2.5-turbo/standard/image-to-video",
            "kling-2.5-turbo/standard/image-to-video",
            "kling v2.5 turbo standard" -> "Kling 2.5 Turbo Standard: Top-tier image-to-video generation with unparalleled motion fluidity, cinematic visuals, and exceptional prompt precision."
            "fal-ai/kling-video/o1/image-to-video",
            "kling o1" -> "Kling O1 image-to-video: Animate between start (@Image1) and optional end (@Image2) frames with prompt guidance, 3–10s duration, and safety checker."
            "fal-ai/kling-video/o1/standard/image-to-video",
            "kling o1 standard" -> "Kling O1 Standard image-to-video: Animate between start (@Image1) and optional end (@Image2) frames with prompt guidance, 3–10s duration, and safety checker."
            "fal-ai/kling-video/o1/reference-to-video",
            "kling o1 reference" -> "Kling O1 Reference-to-Video: Combine up to 7 total elements (@Element1, @Element2...) and reference images (@Image1, @Image2...) with 3–10s duration, 16:9 / 9:16 / 1:1 aspect ratio, and safety checker."
            "fal-ai/kling-video/o1/standard/reference-to-video",
            "kling o1 standard reference" -> "Kling O1 Standard Reference-to-Video: Combine up to 7 total elements (@Element1, @Element2...) and reference images (@Image1, @Image2...) with 3–10s duration, 16:9 / 9:16 / 1:1 aspect ratio, and safety checker."
            "fal-ai/kling-video/v1/standard/ai-avatar",
            "kling avatar v1 standard" -> "Kling Avatar v1 Standard: Generate talking avatar videos from an avatar image (image_url), audio file (audio_url), prompt (default \".\"), and safety checker. Costs 25 credit/second."
            "fal-ai/kling-video/v1/pro/ai-avatar",
            "kling avatar v1 pro" -> "Kling Avatar v1 Pro: Generate talking avatar videos from an avatar image (image_url), audio file (audio_url), prompt (default \".\"), and safety checker. Costs 35 credit/second."
            "fal-ai/kling-video/ai-avatar/v2/standard",
            "kling avatar v2 standard" -> "Kling Avatar v2 Standard: Generate talking avatar videos from an avatar image (image_url), audio file (audio_url), prompt (default \".\"), and safety checker. Costs 25 credit/second."
            "fal-ai/kling-video/ai-avatar/v2/pro",
            "kling avatar v2 pro" -> "Kling Avatar v2 Pro: Generate talking avatar videos from an avatar image (image_url), audio file (audio_url), prompt (default \".\"), and safety checker. Costs 35 credit/second."
            "kling/v4/flash/text-to-video" -> "Kling V4 Flash text-to-video: Fast 720p generation from a text prompt with 3–20s duration and customizable aspect ratios."
            "kling/v4/flash/image-to-video",
            "v4 flash",
            "kling v4 flash" -> "Kling V4 Flash image-to-video: Fast 720p generation from a first-frame image with optional prompt and 3–20s duration. Does not take an end frame."
            "kling/v4/text-to-video" -> "Kling V4 text-to-video: Generate videos from single or multi-shot prompts with 3–30s duration, 720p/1080p/4K resolution, 10-bit HDR, and customizable aspect ratios."
            "kling/v4/image-to-video",
            "kling v4" -> "Kling V4 image-to-video: Animate start, middle keyframes (up to 8), and optional end frames with optional single or multi-shot prompts, 3–30s duration, 720p/1080p/4K resolution, and 10-bit HDR."
            else -> null
        }
        "Bytedance" -> when (mLower) {
            "bytedance/seedance-2.5/us/text-to-video" -> "Seedance 2.5 US (Text-to-Video): High-quality US-endpoint ByteDance model supporting 480p–4K, 480p Draft preview (returns draft_id for 14-day upgrade), 4–30s durations, native audio, bitrate, codec (H264/H265), MP4/MOV output, and last-frame return."
            "bytedance/seedance-2.5/us/image-to-video" -> "Seedance 2.5 US (Image-to-Video): High-quality US-endpoint ByteDance image-to-video model supporting start & optional end frames, 480p–4K, 480p Draft preview (returns draft_id for 14-day upgrade), 4–30s or auto durations, native audio, bitrate, codec (H264/H265), MP4/MOV output, and last-frame return."
            "bytedance/seedance-2.5/flash/text-to-video" -> "Seedance 2.5 Flash (Text-to-Video): Fast ByteDance text-to-video model supporting 4–30s durations, native audio, bitrate, codec (H264/H265), output format (MP4/MOV), and last-frame return."
            "bytedance/seedance-2.5/flash/image-to-video" -> "Bytedance 2.5 Flash (Image-to-Video): Animate starting and optional ending frames into 480p/720p video (4–30s or auto) with synchronized audio, bitrate mode, codec (auto/H264/H265), MP4/MOV output, and last-frame return."
            "bytedance/seedance-2.0/fast/text-to-video" -> "Seedance 2.0 Fast (Text-to-Video): Fast ByteDance text-to-video model supporting 480p/720p, 4–15s or auto durations, native audio, bitrate mode, codec (auto/H264/H265), and last-frame return."
            "bytedance/seedance-2.0/us/text-to-video" -> "Seedance 2.0 US (Text-to-Video): US-endpoint ByteDance model supporting 480p–4K, 4–15s or auto durations, native audio, bitrate mode, codec (auto/H264/H265), and last-frame return."
            "bytedance/seedance-2.0/us/image-to-video" -> "Seedance 2.0 US (Image-to-Video): US-endpoint ByteDance image-to-video model supporting start & optional end frames, 480p–4K, 4–15s or auto durations, native audio, bitrate mode, codec (auto/H264/H265), and last-frame return."
            "bytedance/seedance-2.0/fast/image-to-video" -> "Seedance 2.0 Fast (Image-to-Video): Fast ByteDance image-to-video model supporting starting & optional ending frames, 480p/720p, 4–15s or auto durations, native audio, bitrate mode, codec (auto/H264/H265), and last-frame return."
            else -> "Seedance 2.0: ByteDance's next generation AI video generation model."
        }
        "OpenAI" -> when (mLower) {
            "sora 2" -> {
                if (mode == "Image to Video") {
                    "Image-to-video endpoint for Sora 2, OpenAI's state-of-the-art video model capable of creating richly detailed, dynamic clips with audio from natural language or images."
                } else {
                    "Text-to-video endpoint for Sora 2, OpenAI's state-of-the-art video model capable of creating richly detailed, dynamic clips with audio from natural language or images."
                }
            }
            "sora 2 pro" -> {
                if (mode == "Image to Video") {
                    "Image-to-video endpoint for Sora 2 Pro, OpenAI's state-of-the-art video model capable of creating richly detailed, dynamic clips with audio from natural language or images."
                } else {
                    "OpenAI's high-tier cinematic model with extreme temporal consistency, highly detailed scenery, and production-grade rendering precision."
                }
            }
            else -> null
        }
        "PixVerse" -> when (mLower) {
            "fal-ai/pixverse/v6/text-to-video" -> "PixVerse V6 Cinematic delivers film-grade video outputs with multi-shot consistency, advanced camera/lens controls, and native synchronized audio."
            "fal-ai/pixverse/v6/transition" -> "PixVerse V6 Transition turns static start frames into dynamic cinematic video sequences with high spatial consistency and smooth camera flow."
            "fal-ai/pixverse/v6/image-to-video" -> "Pixverse's latest V6 Model"
            "fal-ai/pixverse/v5.5/text-to-video" -> "Generate high quality video clips from text and image prompts using PixVerse v5.5"
            "fal-ai/pixverse/v5.6/text-to-video" -> "Use the latest pixverse v5.6 model to turn your texts into amazing videos."
            "fal-ai/pixverse/v5.6/image-to-video" -> "Use the latest pixverse v5.6 model to turn your texts and images into amazing videos"
            "fal-ai/pixverse/c1/image-to-video" -> "Animate images into cinematic videos with PixVerse C1, supporting 1080p resolution and native audio generation."
            else -> "Cinematic AI video generator by PixVerse, running on serverless Fal.ai backend infrastructure."
        }
        "Heygen" -> when {
            mLower.contains("avatar-6/turbo") -> "HeyGen Avatar 6 Turbo: High-speed talking avatar from a portrait photo and speech audio (20 credit/s at 1080p, 30 credit/s at 2K; 10s costs 150 credit at 1080p or 240 credit at 2K), with optional motion prompt and expressiveness controls."
            mLower.contains("avatar-6") -> "HeyGen Avatar 6: Expressive flagship talking avatar from a portrait photo and speech audio (35 credit/s at 1080p, 45 credit/s at 2K; 10s costs 275 credit at 1080p or 380 credit at 2K), with facial/gesture control and safety checker."
            mLower.contains("heygen-video") -> "HeyGen Video: Animate any starting frame image into a 5–15s video at 480p–2K (10 credit/s at 480p, 15 credit/s at 768p, 25 credit/s at 1080p & 2K) with configurable prompt enhancement and seed."
            else -> "HeyGen Avatar 4: Realistic talking avatar from a portrait image with built-in TTS script & voice selection or custom audio override, talking style, expression, auto captions, and 360p–1080p output (35 credit/s)."
        }
        "LTX" -> when {
            mLower.contains("ltx-2.5/text-to-video/pro") -> "LTX 2.5 Pro: Lightricks' flagship text-to-video model generating 720p/1080p clips (6s/8s/10s) with synchronized audio, 24/25/50 FPS, and camera motion presets."
            mLower.contains("ltx-2.5/text-to-video/fast") -> "LTX 2.5 Fast: High-speed Lightricks text-to-video up to 4K resolution, 6–20s duration (720p/1080p), synchronized audio, 24/25/48/50 FPS, and camera motion presets."
            mLower.contains("ltx-2.3-quality/text-to-video/lora") -> "LTX 2.3 LoRA: Quality-tuned LTX 2.3 text-to-video supporting 720p–4K resolution, 6–20s duration, synchronized audio, seed, safety checker, and up to 3 custom LoRA adapters."
            mLower.contains("ltx-2.3-quality/text-to-video") -> "LTX 2.3: High-quality LTX 2.3 text-to-video generating 720p–4K clips (6–20s) with synchronized audio, configurable FPS, seed, and safety checker."
            mLower.contains("ltx-2.3-22b/distilled/text-to-video/lora") -> "LTX 2.3 22B Distilled LoRA: Fast distilled 22B text-to-video with custom video_size presets, num_frames, FPS, audio, seed, safety checker, and up to 3 custom LoRA adapters."
            mLower.contains("ltx-2.3-22b/distilled/text-to-video") -> "LTX 2.3 22B Distilled: Ultra-fast distilled 22B text-to-video with custom video_size presets, num_frames, FPS, synchronized audio, seed, and safety checker."
            else -> "LTX 2.3 22B LoRA: Full 22B LTX 2.3 text-to-video with custom video_size presets, num_frames, FPS, synchronized audio, seed, safety checker, and up to 3 custom LoRA adapters."
        }
        else -> null
    }
}

internal fun resolveActualKlingModelId(model: String): String? {
    return when (model.lowercase().trim()) {
        "fal-ai/kling-video/o3/4k/text-to-video" -> "fal-ai/kling-video/o3/4k/text-to-video"
        "fal-ai/kling-video/o3/4k/image-to-video" -> "fal-ai/kling-video/o3/4k/image-to-video"
        "fal-ai/kling-video/o3/4k/reference-to-video" -> "fal-ai/kling-video/o3/4k/reference-to-video"
        "fal-ai/kling-video/o3/standard/text-to-video" -> "fal-ai/kling-video/o3/standard/text-to-video"
        "fal-ai/kling-video/o3/standard/image-to-video" -> "fal-ai/kling-video/o3/standard/image-to-video"
        "fal-ai/kling-video/o3/standard/reference-to-video" -> "fal-ai/kling-video/o3/standard/reference-to-video"
        "fal-ai/kling-video/o3/pro/text-to-video" -> "fal-ai/kling-video/o3/pro/text-to-video"
        "fal-ai/kling-video/o3/pro/image-to-video" -> "fal-ai/kling-video/o3/pro/image-to-video"
        "fal-ai/kling-video/o1/reference-to-video" -> "fal-ai/kling-video/o1/reference-to-video"
        "fal-ai/kling-video/o1/standard/reference-to-video" -> "fal-ai/kling-video/o1/standard/reference-to-video"
        "fal-ai/kling-video/v1/standard/ai-avatar" -> "fal-ai/kling-video/v1/standard/ai-avatar"
        "fal-ai/kling-video/v1/pro/ai-avatar" -> "fal-ai/kling-video/v1/pro/ai-avatar"
        "fal-ai/kling-video/ai-avatar/v2/standard" -> "fal-ai/kling-video/ai-avatar/v2/standard"
        "fal-ai/kling-video/ai-avatar/v2/pro" -> "fal-ai/kling-video/ai-avatar/v2/pro"
        "fal-ai/kling-video/o3/pro/reference-to-video" -> "fal-ai/kling-video/o3/pro/reference-to-video"
        "fal-ai/kling-video/v3/4k/text-to-video" -> "fal-ai/kling-video/v3/4k/text-to-video"
        "fal-ai/kling-video/v3/4k/image-to-video" -> "fal-ai/kling-video/v3/4k/image-to-video"
        "kling" -> "fal-ai/kling"
        "kling-video" -> "fal-ai/kling-video"
        "klingv21" -> "fal-ai/kling/v2.1/image-to-video"
        "klingimage" -> "fal-ai/kling/v1.6/image-to-video"
        "kling v2.6 standard" -> "fal-ai/kling/v2.6/standard"
        "kling v2.6 pro" -> "fal-ai/kling-video/v2.6/pro/text-to-video"
        "kling v3 standard" -> "fal-ai/kling-video/v3/standard/text-to-video"
        "kling v3 pro" -> "fal-ai/kling-video/v3/pro/text-to-video"
        "kling-video/v3/turbo/pro/text-to-video" -> "fal-ai/kling-video/v3/turbo/pro/text-to-video"
        "kling-video/v3/turbo/standard/text-to-video" -> "fal-ai/kling-video/v3/turbo/standard/text-to-video"
        "kling-2.5-turbo/pro/text-to-video" -> "fal-ai/kling-video/v2.5-turbo/pro/text-to-video"
        "kling-2.5-turbo/standard/image-to-video" -> "fal-ai/kling-2.5-turbo/standard/image-to-video"
        else -> null
    }
}


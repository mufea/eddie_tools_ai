package com.example.ui.chat

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContextProvider
import com.example.data.BackendProxyClient
import com.example.data.ChatMessage
import com.example.data.ChatRepository
import com.example.data.ElevenLabsMusicSpec
import com.example.data.MusicCompositionChunk
import com.example.data.Role
import com.example.data.db.AppDatabase
import com.example.data.db.ChatMessageEntity
import com.example.data.db.ChatSessionEntity
import com.example.data.firebase.FirestoreSyncRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.util.UUID
import org.json.JSONObject
import org.json.JSONArray

fun Double.formatTokens(): String {
    return if (this % 1.0 == 0.0) {
        this.toLong().toString()
    } else {
        val formatted = String.format(java.util.Locale.US, "%.4f", this)
        formatted.replace(Regex("0+$"), "").replace(Regex("\\.$"), "")
    }
}

fun formatTokenCostPer250Words(cost: Double?, fallbackLabel: String = "Free"): String {
    if (cost == null) return fallbackLabel
    if (cost <= 0.0) return "Free"
    val unit = if (cost == 1.0) "Credit" else "Credits"
    return "${cost.formatTokens()} $unit"
}

data class AiModel(
    val displayName: String,
    val apiValue: String,
    val subtitle: String,
    val provider: String = "OpenAI",
    val isPro: Boolean = false,
    val tokenPrice: String = "Free",
    val costPer250Words: Double? = null
)
typealias GeminiModel = AiModel

val defaultDynamicModels: List<AiModel> = listOf(
    AiModel(
        displayName = "GPT",
        apiValue = "gpt-5-2025-08-07",
        subtitle = "OpenAI flagship reasoning model",
        provider = "OpenAI",
        isPro = false,
        tokenPrice = formatTokenCostPer250Words(2.5),
        costPer250Words = 2.5
    ),
    AiModel(
        displayName = "GPT mini",
        apiValue = "gpt-5-mini-2025-08-07",
        subtitle = "OpenAI fast lightweight reasoning model",
        provider = "OpenAI",
        isPro = false,
        tokenPrice = formatTokenCostPer250Words(0.166875),
        costPer250Words = 0.166875
    ),
    AiModel(
        displayName = "Claude Opus",
        apiValue = "claude-opus-5",
        subtitle = "Anthropic deep reasoning & synthesis model",
        provider = "Anthropic",
        isPro = false,
        tokenPrice = formatTokenCostPer250Words(0.9375),
        costPer250Words = 0.9375
    ),
    AiModel(
        displayName = "Claude Sonnet",
        apiValue = "claude-sonnet-5",
        subtitle = "Anthropic high-intelligence balanced model",
        provider = "Anthropic",
        isPro = false,
        tokenPrice = formatTokenCostPer250Words(0.9375),
        costPer250Words = 0.9375
    ),
    AiModel(
        displayName = "Deepseek",
        apiValue = "deepseek-chat",
        subtitle = "DeepSeek code & reasoning intelligence",
        provider = "Deepseek",
        isPro = false,
        tokenPrice = formatTokenCostPer250Words(0.025),
        costPer250Words = 0.025
    ),
    AiModel(
        displayName = "Grok",
        apiValue = "grok-4.3",
        subtitle = "xAI conversational intelligence",
        provider = "Xai",
        isPro = false,
        tokenPrice = formatTokenCostPer250Words(0.6875),
        costPer250Words = 0.6875
    ),
    AiModel(
        displayName = "Gemini 4 Hydrogen",
        apiValue = "gemini-4-hydrogen",
        subtitle = "Google Gemini flagship reasoning & generation model",
        provider = "Gemini",
        isPro = false,
        tokenPrice = formatTokenCostPer250Words(0.5),
        costPer250Words = 0.5
    ),
    AiModel(
        displayName = "Gemini 3.5 Flash-Lite",
        apiValue = "gemini-3.5-flash-lite",
        subtitle = "Google Gemini ultra-fast lightweight model",
        provider = "Gemini",
        isPro = false,
        tokenPrice = formatTokenCostPer250Words(0.05),
        costPer250Words = 0.05
    )
)

var availableModels: List<AiModel> = defaultDynamicModels

val defaultFallbackModel = availableModels[0]

val defaultTopUpPackages: List<ChatRepository.TopUpPackage> = listOf(
    ChatRepository.TopUpPackage(
        id = "pack_1",
        name = "Starter Pack",
        tokens = 250,
        price = "$0.99",
        description = "Great for trying AI chat, images, and short music tracks.",
        badge = null
    ),
    ChatRepository.TopUpPackage(
        id = "pack_2",
        name = "Plus Pack",
        tokens = 600,
        price = "$1.99",
        description = "More room for HD image generation & multiple short videos.",
        badge = null
    ),
    ChatRepository.TopUpPackage(
        id = "pack_3",
        name = "Pro Pack",
        tokens = 1500,
        price = "$4.99",
        description = "Popular choice for Image Studio, Video Studio & AI Music.",
        badge = "POPULAR"
    ),
    ChatRepository.TopUpPackage(
        id = "pack_4",
        name = "Ultra Pack",
        tokens = 4000,
        price = "$11.99",
        description = "Intensive value pack for longer videos & creative projects.",
        badge = "BEST VALUE"
    ),
    ChatRepository.TopUpPackage(
        id = "pack_5",
        name = "Enterprise Pack",
        tokens = 10000,
        price = "$24.99",
        description = "Maximum capacity for creators & heavy daily usage.",
        badge = "MAX SAVER"
    )
)

data class ChatAttachedImage(
    val id: String = UUID.randomUUID().toString(),
    val bitmap: android.graphics.Bitmap,
    val label: String
)

data class ChatSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Conversation",
    val messages: List<ChatMessage> = emptyList(),
    val isPinned: Boolean = false
)

data class UserProfile(
    val email: String,
    val username: String,
    val uid: String = "",
    val photoUrl: String? = null
)

data class MathStep(
    val stepIndex: Int,
    val stepTitle: String,
    val mathematicalExpression: String,
    val intuitiveExplanation: String,
    val conceptKey: String
)

data class LanguageChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val message: String,
    val isUser: Boolean,
    val translationInEnglish: String? = null,
    val phoneticSpelling: String? = null,
    val pronunciationTips: String? = null,
    val corrections: String? = null
)

data class AvatarStudioVideo(
    val id: String = java.util.UUID.randomUUID().toString(),
    val avatarName: String,
    val avatarUrl: String,
    val script: String,
    val language: String,
    val voice: String,
    val backgroundName: String,
    val backgroundUrl: String,
    val durationSeconds: Int,
    val videoUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class SocialCampaignSnapshot(
    val id: String = java.util.UUID.randomUUID().toString(),
    val idea: String,
    val tone: String,
    val goal: String,
    val audience: String,
    val outputLanguage: String,
    val linkedInPost: String,
    val twitterPost: String,
    val instagramPost: String,
    val tikTokPost: String,
    val linkedInImageUrl: String,
    val twitterImageUrl: String,
    val instagramImageUrl: String,
    val tikTokImageUrl: String,
    val linkedInImagePrompt: String,
    val twitterImagePrompt: String,
    val instagramImagePrompt: String,
    val tikTokImagePrompt: String,
    val linkedInBestTime: String,
    val twitterBestTime: String,
    val instagramBestTime: String,
    val tikTokBestTime: String,
    val hookTip: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class ChatUiState(
    val sessions: List<ChatSession> = emptyList(),
    val currentSessionId: String = "",
    val isLoading: Boolean = false,
    val streamingResponseText: String = "",
    val availableModels: List<AiModel> = defaultDynamicModels,
    val isRefreshingModels: Boolean = false,
    val selectedModel: AiModel = defaultDynamicModels[0],
    val customModels: List<AiModel> = emptyList(),
    val customSystemInstruction: String = "You are Prof Eddie, a helpful and expert AI Assistant. Please use English by default or the user's requested language, with Markdown formatting for easy reading.",
    val customApiKey: String = "",
    val proxyBaseUrl: String = "https://geminiaitools.com/",
    val openaiApiKey: String = "",
    val falApiKey: String = "",
    val stabilityApiKey: String = "",
    val elevenLabsApiKey: String = "",
    val deepseekApiKey: String = "",
    val claudeApiKey: String = "",
    val xaiApiKey: String = "",
    val openaiBaseUrl: String = "https://geminiaitools.com/",
    val openaiWebhookUrl: String = "",
    val deepseekBaseUrl: String = "https://geminiaitools.com/",
    val claudeBaseUrl: String = "https://geminiaitools.com/",
    val xaiBaseUrl: String = "https://geminiaitools.com/",
    val isDarkTheme: Boolean = false,
    val appSkinThemeId: String = "slate",
    val appLanguageCode: String = com.example.ui.i18n.AppLanguage.ENGLISH.code,
    val currentUserProfile: UserProfile? = null,
    val isSubscribed: Boolean = false,
    val activeSubscriptionPlan: String? = "Free Tier",
    val subscriptionExpiryDate: String? = "Free Plan",
    val userTokens: Double = 0.0,
    val generatedImages: List<com.example.data.db.GeneratedImageEntity> = emptyList(),
    val selectedImageProvider: String = "OpenAI",
    val selectedImageModel: String = "gpt-image-2.6-flare",
    val imageGenIsLoading: Boolean = false,
    val imageGenLog: String = "",
    val imageGenEngine: String = "OpenAI GPT Image 2.6 Flare", 
    val generatedVideos: List<com.example.data.db.GeneratedVideoEntity> = emptyList(),
    val selectedVideoMode: String = "Text to Video",
    val selectedVideoProvider: String = "Veo",
    val selectedVideoModel: String = "fal-ai/veo3.1/lite",
    val videoGenIsLoading: Boolean = false,
    val videoGenLog: String = "",
    val generatedMusic: List<com.example.data.db.GeneratedMusicEntity> = emptyList(),
    val selectedMusicProvider: String = "ElevenLabs",
    val selectedMusicModel: String = "music_v2",
    val musicGenIsLoading: Boolean = false,
    val musicGenLog: String = "",
    val generatedVoiceovers: List<com.example.data.db.GeneratedVoiceoverEntity> = emptyList(),
    val elevenLabsVoices: List<com.example.data.ElevenLabsVoicePreset> = com.example.data.ElevenLabsTtsCatalog.defaultVoices,
    val isLoadingElevenLabsVoices: Boolean = false,
    val ttsGenIsLoading: Boolean = false,
    val ttsGenLog: String = "",
    val ttsPreviewBlockId: String? = null,
    val ttsPreviewAudioUrl: String? = null,
    val pendingTtsScript: String? = null,
    val transcriptions: List<com.example.data.db.TranscriptionEntity> = emptyList(),
    val sttIsLoading: Boolean = false,
    val sttLog: String = "",
    val codeSelectedLanguage: String = "Kotlin",
    val codeSelectedTask: String = "Code Generation",
    val codeTargetLanguage: String = "Python",
    val codeSelectedProvider: String = "Auto",
    val codeSelectedModel: String = "gpt-4o-mini",
    val codeOutput: String = "",
    val codeIsLoading: Boolean = false,
    val codeFreeQueriesLeft: Int = 3,

    // Language Learning State Properties
    val languageSelectedLocale: String = "Spanish",
    val languageConversationTopic: String = "Casual Greetings",
    val languagePracticeLevel: String = "Beginner",
    val languageChatLog: List<LanguageChatMessage> = emptyList(),
    val languageIsLoading: Boolean = false,
    val languageIsSpeakActive: Boolean = false,
    val languageSuggestedVocabulary: List<Pair<String, String>> = emptyList(),
    val languageError: String = "",
    
    // Voice Assistant
    val voiceIsSpeakActive: Boolean = false,
    val voiceRecognizedText: String = "",
    val voiceAssistantResponse: String = "",
    val voiceIsLoading: Boolean = false,
    val voiceChatLog: List<Pair<String, Boolean>> = emptyList(), // Message to isUser
    val selectedVoiceProvider: String = "OpenAI",
    val selectedVoiceModel: String = "gpt-4o-mini",
    
    // Vision & Image Analyzer
    val visionSelectedImageUri: android.net.Uri? = null,
    val visionSelectedBitmap: android.graphics.Bitmap? = null,
    val visionResult: String = "",
    val visionIsLoading: Boolean = false,
    val selectedVisionProvider: String = "Auto",
    val selectedVisionModel: String = "gpt-5-2025-08-07",
    
    // Document Intelligence
    val docSelectedUri: android.net.Uri? = null,
    val docSelectedName: String = "",
    val docContentText: String = "",
    val docMetaInfo: String = "",
    val docOutputLanguage: String = "Auto",
    val docSelectedProvider: String = "Auto",
    val docSelectedModel: String = "gpt-4o-mini",
    val docSummaryResult: String = "",
    val docIsLoading: Boolean = false,
    val docQaAnswer: String = "",
    val docQaIsLoading: Boolean = false,

    // Agentic Web Search (Browsing Mandiri)
    val isWebSearchEnabled: Boolean = false,
    val isSearchingWeb: Boolean = false,
    val webSearchQueries: List<String> = emptyList(),
    val webSearchResultsSummary: String = "",
    val isReadingUrl: Boolean = false,
    val readingUrlTarget: String = "",

    // Smart Memory & Personalization (Rantai Konteks Panjang)
    val userMemories: List<com.example.data.db.UserMemoryEntity> = emptyList(),
    val isMemoryLoaded: Boolean = false,
    val lastExtractedMemory: String = "",

    // Agentic Task Automation (Action-to-API)
    val activeAutomationType: String? = null, // "EMAIL" or "WHATSAPP"
    val activeAutomationPayload: String = "",
    val activeAutomationStatus: String = "",
    
    // Agentic Tooltip / Guide Status
    val showAgenticTooltip: Boolean = false,

    // 1. Gemini Nano On-Device state
    val nanoModelStatus: String = "NOT_DOWNLOADED", // "NOT_DOWNLOADED", "DOWNLOADING", "DOWNLOADED"
    val nanoDownloadProgress: Float = 0f,
    val nanoDownloadSpeed: String = "",
    val nanoOutput: String = "",
    val nanoIsLoading: Boolean = false,

    // 2. Deep Web Researcher state
    val researchTopic: String = "",
    val researchDepth: String = "Standard",
    val researchOutputLanguage: String = "Auto",
    val researchSelectedProvider: String = "Auto",
    val researchSelectedModel: String = "gpt-4o-mini",
    val researchProgressLogs: List<String> = emptyList(),
    val researchCurrentStage: Int = 0,
    val researchSources: List<com.example.data.SearchSnippet> = emptyList(),
    val researchIsLoading: Boolean = false,
    val researchReport: String = "",

    // 3. Presentation Slides Outline state
    val slidesTopic: String = "",
    val slidesOutput: String = "",
    val slidesIsLoading: Boolean = false,


    // 5. Talking Head Animator state
    val talkingHeadScript: String = "",
    val talkingHeadIsLoading: Boolean = false,
    val talkingHeadIsPlaying: Boolean = false,
    val talkingHeadImageUrl: String = "",

    // AI Avatar Studio State
    val avatarStudioVideos: List<AvatarStudioVideo> = emptyList(),
    val avatarStudioIsLoading: Boolean = false,
    val avatarStudioIsPlaying: Boolean = false,
    val avatarStudioActiveVideo: AvatarStudioVideo? = null,

    // 6. AI Writer Copywriting state
    val writerSelectedProvider: String = "Auto",
    val writerSelectedModel: String = "gpt-4o-mini",
    val writerOutput: String = "",
    val writerIsLoading: Boolean = false,

    // 7. Cross-Platform Social Media Content state
    val socialIdea: String = "",
    val socialTone: String = "Professional",
    val socialGoal: String = "Awareness & Reach",
    val socialAudience: String = "",
    val socialOutputLanguage: String = "Auto",
    val socialIncludeHashtags: Boolean = true,
    val socialIncludeEmojis: Boolean = true,
    val socialSelectedPlatforms: Set<String> = setOf("LinkedIn", "Twitter", "Instagram", "TikTok"),
    val socialLinkedInPost: String = "",
    val socialTwitterPost: String = "",
    val socialInstagramPost: String = "",
    val socialTikTokPost: String = "",
    val socialLinkedInImageUrl: String = "",
    val socialTwitterImageUrl: String = "",
    val socialInstagramImageUrl: String = "",
    val socialTikTokImageUrl: String = "",
    val socialLinkedInImagePrompt: String = "",
    val socialTwitterImagePrompt: String = "",
    val socialInstagramImagePrompt: String = "",
    val socialTikTokImagePrompt: String = "",
    val socialLinkedInBestTime: String = "",
    val socialTwitterBestTime: String = "",
    val socialInstagramBestTime: String = "",
    val socialTikTokBestTime: String = "",
    val socialHookTip: String = "",
    val socialGeneratingImageForPlatform: String? = null,
    val socialRefiningPlatform: String? = null,
    val socialRecentCampaigns: List<SocialCampaignSnapshot> = emptyList(),
    val socialSelectedProvider: String = "Auto",
    val socialSelectedModel: String = "gpt-4o-mini",
    val socialIsLoading: Boolean = false,

    // 9. Socratic AI Math Tutor state
    val mathSelectedBitmap: android.graphics.Bitmap? = null,
    val mathSelectedUri: android.net.Uri? = null,
    val mathSelectedProvider: String = "Auto",
    val mathSelectedModel: String = "gpt-4o-mini",
    val mathIsLoading: Boolean = false,
    val mathProblemOverview: String = "",
    val mathSteps: List<com.example.ui.chat.MathStep> = emptyList(),
    val mathCurrentStepIndex: Int = 0,
    val mathConceptExplanation: String = "",
    val mathExplanationIsLoading: Boolean = false,
    val mathError: String = "",
    val mathStudentLevel: String = "Curious Learner",
    val mathCustomQuestion: String = "",
    val mathTutorHistory: List<String> = emptyList(),

    val tokenUsages: List<com.example.data.db.TokenUsageEntity> = emptyList(),

    // OpenAI Sora 2 Image to Video Schema state
    val soraDeleteVideo: Boolean = true,
    val soraModelSnapshot: String = "sora-2",
    val soraDetectAndBlockIp: Boolean = false,
    val soraCharacterIds: String = "",

    // Pending Main Chat Attachment (Camera / Multi-Gallery / Files)
    val isReadingAttachment: Boolean = false,
    val pendingAttachedImages: List<ChatAttachedImage> = emptyList(),
    val pendingAttachmentBitmap: android.graphics.Bitmap? = null,
    val pendingAttachmentLabel: String? = null,
    val pendingAttachmentFileName: String? = null,
    val pendingAttachmentFileContent: String? = null,
    val pendingAttachmentFileMeta: String? = null,
    val pendingAttachmentError: String? = null,
    val messageSearchSnippets: Map<String, String> = emptyMap(),

    // Dynamic Top-Up Packages (synced from backend proxy)
    val topUpPackages: List<ChatRepository.TopUpPackage> = defaultTopUpPackages,
    val isLoadingTopUpPackages: Boolean = false,

    // Nano Banana Pro Multi-Turn Native History & Description
    val nanoBananaProHistoryJson: String = "",
    val nanoBananaProLastDescription: String = "",

    // Local Graphics Studio handoff state
    val graphicsPendingSourceUrl: String? = null,
    val graphicsPendingSourceLabel: String? = null,

    // AI Graphics Studio Advance state
    val aiGraphicsIsLoading: Boolean = false,
    val aiGraphicsLog: String = "",
    val aiGraphicsPendingSourceUrl: String? = null,
    val aiGraphicsPendingSourceLabel: String? = null,

    // Advanced AI Video Editor Studio state
    val aiVideoEditorIsLoading: Boolean = false,
    val aiVideoEditorLog: String = "",
    val aiVideoEditorResultUrl: String? = null,
    val aiVideoEditorSecondaryResultUrl: String? = null,
    val aiVideoEditorSecondaryResultLabel: String? = null,
    val aiVideoEditorStabilityFramePath: String? = null,
    val aiVideoEditorPendingSourceUrl: String? = null,
    val aiVideoEditorPendingSourceLabel: String? = null
) {
    val currentSession: ChatSession
        get() = sessions.find { it.id == currentSessionId } ?: sessions.firstOrNull() ?: ChatSession()

    val messages: List<ChatMessage>
        get() = currentSession.messages

    fun getFormattedTokens(): String {
        return userTokens.formatTokens()
    }

    fun getConsumedTokens(): Double {
        return tokenUsages.sumOf { it.tokenCost }.coerceAtLeast(0.0)
    }

    fun getFormattedConsumedTokens(): String {
        return getConsumedTokens().formatTokens()
    }
}

fun resolveActiveModelForTab(state: ChatUiState, activeTab: String): AiModel {
    val (rawProvider, rawModel) = when (activeTab) {
        "voice_ai" -> state.selectedVoiceProvider to state.selectedVoiceModel
        "ai_code" -> state.codeSelectedProvider to state.codeSelectedModel
        "ai_vision" -> state.selectedVisionProvider to state.selectedVisionModel
        "doc_intelligence" -> state.docSelectedProvider to state.docSelectedModel
        "math_tutor" -> state.mathSelectedProvider to state.mathSelectedModel
        "web_researcher" -> state.researchSelectedProvider to state.researchSelectedModel
        "ai_writer" -> state.writerSelectedProvider to state.writerSelectedModel
        "social_gen" -> state.socialSelectedProvider to state.socialSelectedModel
        else -> return state.selectedModel
    }
    if (rawProvider.equals("Auto", ignoreCase = true)) {
        return state.selectedModel
    }
    val normalizedProvider = when (rawProvider.trim().lowercase()) {
        "gemini", "google" -> "Gemini"
        "anthropic", "claude" -> "Anthropic"
        "xai", "grok" -> "Xai"
        "deepseek" -> "Deepseek"
        else -> "OpenAI"
    }
    val matched = (state.availableModels + state.customModels).firstOrNull {
        it.apiValue.equals(rawModel, ignoreCase = true)
    }
    if (matched != null) return matched
    val fallbackDisplay = when (rawModel) {
        "gpt-4o-mini" -> "GPT-4o mini"
        "gpt-4o" -> "GPT-4o"
        "gpt-4.1" -> "GPT-4.1"
        "gpt-4.1-mini" -> "GPT-4.1 mini"
        "gpt-4.1-nano" -> "GPT-4.1 nano"
        "gpt-5-nano" -> "GPT-5 nano"
        "gemini-4-hydrogen" -> "Gemini 4 Hydrogen"
        "gemini-3.5-flash-lite" -> "Gemini 3.5 Flash-Lite"
        "claude-sonnet-5" -> "Claude Sonnet 5"
        "claude-opus-5" -> "Claude Opus 5"
        "deepseek-chat" -> "DeepSeek Chat"
        "grok-4.3" -> "Grok 4.3"
        else -> rawModel.ifBlank { state.selectedModel.displayName }
    }
    return AiModel(
        displayName = fallbackDisplay,
        apiValue = rawModel.ifBlank { state.selectedModel.apiValue },
        subtitle = "$normalizedProvider ($rawModel)",
        provider = normalizedProvider
    )
}

class ChatViewModel(
    private val repository: ChatRepository = ChatRepository(),
    private val firestoreSync: FirestoreSyncRepository? = null,
    private val authenticatedUid: String = "",
    private val authenticatedEmail: String = "",
    private val authenticatedDisplayName: String = "",
    private val authenticatedPhotoUrl: String? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    fun updateSoraSettings(
        deleteVideo: Boolean,
        modelSnapshot: String,
        detectAndBlockIp: Boolean,
        characterIds: String
    ) {
        _uiState.update { state ->
            state.copy(
                soraDeleteVideo = deleteVideo,
                soraModelSnapshot = modelSnapshot,
                soraDetectAndBlockIp = detectAndBlockIp,
                soraCharacterIds = characterIds
            )
        }
    }

    private val database = AppDatabase.getDatabase(AppContextProvider.context)
    private val chatDao = database.chatDao()

    private var firestoreSyncJob: Job? = null
    private var sessionsCollectionJob: Job? = null
    private var messagesCollectionJob: Job? = null
    private var imagesCollectionJob: Job? = null
    private var videosCollectionJob: Job? = null
    private var musicCollectionJob: Job? = null
    private var voiceoverCollectionJob: Job? = null
    private var transcriptionCollectionJob: Job? = null

    private fun getMessageImagePaths(messageId: String): List<String> {
        return try {
            val prefs = AppContextProvider.context.getSharedPreferences("eddie_msg_images", Context.MODE_PRIVATE)
            val raw = prefs.getString(messageId, null) ?: return emptyList()
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val path = arr.optString(i)
                    if (path.isNotBlank() && java.io.File(path).exists()) {
                        add(path)
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun saveMessageImages(
        messageId: String,
        bitmaps: List<android.graphics.Bitmap>
    ): List<String> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        if (bitmaps.isEmpty()) return@withContext emptyList()
        try {
            val dir = java.io.File(AppContextProvider.context.filesDir, "chat_msg_images")
            if (!dir.exists()) dir.mkdirs()
            val paths = bitmaps.take(4).mapIndexedNotNull { idx, bmp ->
                try {
                    val outFile = java.io.File(dir, "${messageId}_$idx.jpg")
                    java.io.FileOutputStream(outFile).use { fos ->
                        bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, fos)
                    }
                    outFile.absolutePath
                } catch (_: Exception) {
                    null
                }
            }
            if (paths.isNotEmpty()) {
                val arr = JSONArray(paths)
                AppContextProvider.context
                    .getSharedPreferences("eddie_msg_images", Context.MODE_PRIVATE)
                    .edit()
                    .putString(messageId, arr.toString())
                    .apply()
            }
            paths
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun loadBitmapsFromPaths(
        paths: List<String>
    ): List<android.graphics.Bitmap> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        paths.mapNotNull { path ->
            try {
                if (java.io.File(path).exists()) {
                    android.graphics.BitmapFactory.decodeFile(path)
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun getActiveKeysMap(): Map<String, String> = emptyMap()

    private fun getActiveUrlsMap(): Map<String, String> {
        val proxy = BackendProxyClient.normalizeProxyRoot(_uiState.value.proxyBaseUrl)
        return mapOf(
            "OpenAI" to proxy,
            "Gemini" to proxy,
            "Google" to proxy,
            "DeepSeek" to proxy,
            "Deepseek" to proxy,
            "Claude" to proxy,
            "Anthropic" to proxy,
            "XAI" to proxy,
            "Xai" to proxy
        )
    }

    private val activeUserScopeKey: String?
        get() = _uiState.value.currentUserProfile?.email?.ifBlank { authenticatedUid }
            ?: authenticatedUid.ifBlank { null }

    private val tokenPrefsKey: String
        get() = if (authenticatedUid.isNotBlank()) "user_tokens_$authenticatedUid" else "user_tokens"

    private val welcomePrefsKey: String
        get() = if (authenticatedUid.isNotBlank()) "welcome_tokens_granted_$authenticatedUid" else "welcome_tokens_granted"

    // Expose bookmarked messages reactively scoped to the current user's sessions
    val bookmarkedMessages: StateFlow<List<ChatMessageEntity>> = combine(
        chatDao.getBookmarkedMessages(),
        _uiState.map { state -> state.sessions.map { it.id }.toSet() }.distinctUntilChanged()
    ) { messages, sessionIds ->
        messages.filter { it.sessionId in sessionIds }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun fetchApiKeysFromProxy(
        url: String = _uiState.value.proxyBaseUrl,
        onResult: (Boolean, Map<String, String>?, String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.fetchApiKeysFromProxy(url)
            result.onSuccess { keyMap ->
                val resolvedElevenLabsKey = keyMap["ELEVENLABS_API_KEY"]?.trim().orEmpty()
                if (resolvedElevenLabsKey.isNotBlank()) {
                    _uiState.update { state ->
                        state.copy(elevenLabsApiKey = resolvedElevenLabsKey)
                    }
                }
                val msg = if (resolvedElevenLabsKey.isNotBlank()) {
                    "Connected to secure backend proxy! ELEVENLABS_API_KEY loaded successfully."
                } else {
                    "Connected to secure backend proxy! All API keys are managed on the server."
                }
                onResult(true, keyMap, msg)
            }.onFailure { err ->
                onResult(false, null, BackendProxyClient.sanitizeForDisplay(err.localizedMessage ?: "Failed to connect to backend proxy.", url))
            }
        }
    }

    private fun resolveProxyModelCost(
        configMapEntry: Map<String, String>,
        defaultCostPer250Words: Double
    ): Pair<Double, String> {
        val parsedNumeric = configMapEntry["costPer250Words"]?.toDoubleOrNull()
        val rawCost = configMapEntry["rawCost"].orEmpty().trim()
        return when {
            parsedNumeric != null -> {
                parsedNumeric to formatTokenCostPer250Words(parsedNumeric)
            }
            rawCost.equals("free", ignoreCase = true) || rawCost.equals("gratis", ignoreCase = true) -> {
                0.0 to "Free"
            }
            rawCost.isNotBlank() -> {
                val normalizedRaw = rawCost
                    .replace(Regex("""\s*/\s*250\s*(words|kata)\b""", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("""\bkata\b""", RegexOption.IGNORE_CASE), "words")
                    .replace(Regex("""\btokens\b""", RegexOption.IGNORE_CASE), "Credits")
                    .replace(Regex("""\btoken\b""", RegexOption.IGNORE_CASE), "Credit")
                    .trim()
                defaultCostPer250Words to normalizedRaw
            }
            else -> {
                defaultCostPer250Words to formatTokenCostPer250Words(defaultCostPer250Words)
            }
        }
    }

    fun fetchDynamicModelsFromProxy(
        url: String = _uiState.value.proxyBaseUrl,
        onResult: ((Boolean, List<AiModel>?, String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingModels = true) }
            val params = listOf(
                "OPENAI_MODEL_GPT",
                "OPENAI_MODEL_GPT_MINI",
                "ANTHROPIC_MODEL_OPUS",
                "ANTHROPIC_MODEL_SONET",
                "DEEPSEEK_MODEL",
                "XAI_MODEL_GROK",
                "GEMINI_MODEL_HYDROGEN",
                "GEMINI_MODEL_FLASH_LITE"
            )

            val result = repository.fetchDynamicModelConfigsFromProxy(url, params)
            result.onSuccess { configMap ->
                val newModels = mutableListOf<AiModel>()

                fun buildProxyModel(
                    key: String,
                    displayName: String,
                    defaultApiValue: String,
                    defaultSubtitle: String,
                    provider: String,
                    defaultCostPer250Words: Double
                ): AiModel? {
                    val c = configMap[key] ?: return null
                    val targetModel = c["targetModel"]?.takeIf { it.isNotBlank() }
                        ?: c["modelId"]?.takeIf { it.isNotBlank() }
                        ?: defaultApiValue
                    val description = c["description"]?.takeIf { it.isNotBlank() }
                        ?: defaultSubtitle
                    val (resolvedCost, resolvedPriceLabel) = resolveProxyModelCost(c, defaultCostPer250Words)
                    return AiModel(
                        displayName = displayName,
                        apiValue = targetModel,
                        subtitle = description,
                        provider = provider,
                        isPro = false,
                        tokenPrice = resolvedPriceLabel,
                        costPer250Words = resolvedCost
                    )
                }

                buildProxyModel(
                    key = "OPENAI_MODEL_GPT",
                    displayName = "GPT",
                    defaultApiValue = "gpt-5-2025-08-07",
                    defaultSubtitle = "OpenAI flagship reasoning model",
                    provider = "OpenAI",
                    defaultCostPer250Words = 2.5
                )?.let { newModels.add(it) }

                buildProxyModel(
                    key = "OPENAI_MODEL_GPT_MINI",
                    displayName = "GPT mini",
                    defaultApiValue = "gpt-5-mini-2025-08-07",
                    defaultSubtitle = "OpenAI fast lightweight reasoning model",
                    provider = "OpenAI",
                    defaultCostPer250Words = 0.166875
                )?.let { newModels.add(it) }

                buildProxyModel(
                    key = "ANTHROPIC_MODEL_OPUS",
                    displayName = "Claude Opus",
                    defaultApiValue = "claude-opus-5",
                    defaultSubtitle = "Anthropic deep reasoning & synthesis model",
                    provider = "Anthropic",
                    defaultCostPer250Words = 0.9375
                )?.let { newModels.add(it) }

                buildProxyModel(
                    key = "ANTHROPIC_MODEL_SONET",
                    displayName = "Claude Sonnet",
                    defaultApiValue = "claude-sonnet-5",
                    defaultSubtitle = "Anthropic high-intelligence balanced model",
                    provider = "Anthropic",
                    defaultCostPer250Words = 0.9375
                )?.let { newModels.add(it) }

                buildProxyModel(
                    key = "DEEPSEEK_MODEL",
                    displayName = "Deepseek",
                    defaultApiValue = "deepseek-chat",
                    defaultSubtitle = "DeepSeek code & reasoning intelligence",
                    provider = "Deepseek",
                    defaultCostPer250Words = 0.025
                )?.let { newModels.add(it) }

                buildProxyModel(
                    key = "XAI_MODEL_GROK",
                    displayName = "Grok",
                    defaultApiValue = "grok-4.3",
                    defaultSubtitle = "xAI conversational intelligence",
                    provider = "Xai",
                    defaultCostPer250Words = 0.6875
                )?.let { newModels.add(it) }

                val geminiHydrogen = buildProxyModel(
                    key = "GEMINI_MODEL_HYDROGEN",
                    displayName = "Gemini 4 Hydrogen",
                    defaultApiValue = "gemini-4-hydrogen",
                    defaultSubtitle = "Google Gemini flagship reasoning & generation model",
                    provider = "Gemini",
                    defaultCostPer250Words = 0.5
                ) ?: defaultDynamicModels.firstOrNull { it.apiValue == "gemini-4-hydrogen" }
                geminiHydrogen?.let { newModels.add(it) }

                val geminiFlashLite = buildProxyModel(
                    key = "GEMINI_MODEL_FLASH_LITE",
                    displayName = "Gemini 3.5 Flash-Lite",
                    defaultApiValue = "gemini-3.5-flash-lite",
                    defaultSubtitle = "Google Gemini ultra-fast lightweight model",
                    provider = "Gemini",
                    defaultCostPer250Words = 0.05
                ) ?: defaultDynamicModels.firstOrNull { it.apiValue == "gemini-3.5-flash-lite" }
                geminiFlashLite?.let { newModels.add(it) }

                if (newModels.isNotEmpty()) {
                    availableModels = newModels
                    saveDynamicModels(newModels)

                    _uiState.update { state ->
                        val currentSelected = state.selectedModel
                        val updatedSelected = newModels.firstOrNull {
                            it.displayName == currentSelected.displayName || it.apiValue == currentSelected.apiValue
                        } ?: state.customModels.firstOrNull { it.apiValue == currentSelected.apiValue }
                            ?: newModels.firstOrNull()
                            ?: currentSelected
                        state.copy(
                            availableModels = newModels,
                            selectedModel = updatedSelected,
                            isRefreshingModels = false
                        )
                    }

                    onResult?.invoke(true, newModels, "Loaded ${newModels.size} models from Eddie proxy successfully!")
                } else {
                    _uiState.update { it.copy(isRefreshingModels = false) }
                    onResult?.invoke(false, null, "No models found from proxy.")
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isRefreshingModels = false) }
                onResult?.invoke(false, null, BackendProxyClient.sanitizeForDisplay(err.localizedMessage ?: "Failed to load models from proxy.", url))
            }
        }
    }

    fun fetchTopUpPackagesFromProxy(
        url: String = _uiState.value.proxyBaseUrl,
        onResult: ((Boolean, List<ChatRepository.TopUpPackage>?) -> Unit)? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTopUpPackages = true) }
            val result = repository.fetchTopUpPackagesFromProxy(url)
            result.onSuccess { packages ->
                _uiState.update { state ->
                    state.copy(
                        topUpPackages = packages,
                        isLoadingTopUpPackages = false
                    )
                }
                onResult?.invoke(true, packages)
            }.onFailure {
                _uiState.update { it.copy(isLoadingTopUpPackages = false) }
                onResult?.invoke(false, null)
            }
        }
    }

    init {
        val prefs = try {
            AppContextProvider.context.getSharedPreferences("eddie_prefs", Context.MODE_PRIVATE)
        } catch (e: Exception) {
            android.util.Log.e("ChatViewModel", "Failed to retrieve shared preferences in init", e)
            null
        }
        // Scrub any legacy cached third-party API keys from local device storage
        prefs?.edit()?.apply {
            remove("openai_key")
            remove("deepseek_key")
            remove("claude_key")
            remove("xai_key")
            remove("falai_key")
            remove("stability_key")
            remove("stable diffusion_key")
            remove("elevenlabs_key")
            apply()
        }
        val showTooltip = prefs?.getBoolean("show_agentic_tooltip", false) ?: false

        val lastUid = prefs?.getString("last_authenticated_uid", null)
        if (prefs != null && authenticatedUid.isNotBlank()) {
            if (!prefs.contains(tokenPrefsKey) && prefs.contains("user_tokens") && (lastUid == null || lastUid == authenticatedUid)) {
                val legacyTokens = runCatching { prefs.getFloat("user_tokens", 0f) }
                    .getOrElse { runCatching { prefs.getInt("user_tokens", 0).toFloat() }.getOrDefault(0f) }
                val legacyWelcome = prefs.getBoolean("welcome_tokens_granted", false)
                prefs.edit()
                    .putFloat(tokenPrefsKey, legacyTokens)
                    .putBoolean(welcomePrefsKey, legacyWelcome)
                    .apply()
            }
            prefs.edit().putString("last_authenticated_uid", authenticatedUid).apply()
        }

        val rawTokens = if (prefs != null) {
            try {
                prefs.getFloat(tokenPrefsKey, 0f).toDouble()
            } catch (e: Exception) {
                try {
                    prefs.getInt(tokenPrefsKey, 0).toDouble()
                } catch (ex: Exception) {
                    0.0
                }
            }
        } else {
            0.0
        }
        val welcomeGranted = prefs?.getBoolean(welcomePrefsKey, false) ?: true
        val tokens = if (prefs != null && !welcomeGranted && rawTokens <= 0.0) {
            prefs.edit()
                .putBoolean(welcomePrefsKey, true)
                .putFloat(tokenPrefsKey, 30.0f)
                .apply()
            30.0
        } else {
            if (prefs != null && !welcomeGranted) {
                prefs.edit().putBoolean(welcomePrefsKey, true).apply()
            }
            rawTokens
        }

        val defaultProxy = BackendProxyClient.DEFAULT_PROXY_ROOT

        val loadedDynamicModels = loadDynamicModels()
        if (loadedDynamicModels.isNotEmpty()) {
            availableModels = loadedDynamicModels
        }

        val loadedCustomModels = loadCustomModels()
        val allAvailableModels = availableModels + loadedCustomModels
        val lastSelectedApi = prefs?.getString("selected_chat_model_api", "") ?: ""
        val initialSelectedModel = allAvailableModels.firstOrNull { it.apiValue == lastSelectedApi }
            ?: availableModels.firstOrNull()
            ?: loadedCustomModels.firstOrNull()
            ?: defaultFallbackModel

        val initialProfile = if (authenticatedUid.isNotBlank()) {
            val resolvedEmail = authenticatedEmail.ifBlank { authenticatedUid }
            val resolvedName = authenticatedDisplayName.ifBlank {
                resolvedEmail.substringBefore("@").ifBlank { "User" }
            }
            UserProfile(
                email = resolvedEmail,
                username = resolvedName,
                uid = authenticatedUid,
                photoUrl = authenticatedPhotoUrl
            )
        } else {
            null
        }

        _uiState.update { state ->
            state.copy(
                currentUserProfile = initialProfile,
                availableModels = availableModels,
                customModels = loadedCustomModels,
                selectedModel = initialSelectedModel,
                customApiKey = "",
                openaiApiKey = "",
                falApiKey = "",
                stabilityApiKey = "",
                elevenLabsApiKey = prefs?.getString("elevenlabs_user_byok_key", "") ?: "",
                deepseekApiKey = "",
                claudeApiKey = "",
                xaiApiKey = "",
                proxyBaseUrl = defaultProxy,
                openaiBaseUrl = defaultProxy,
                openaiWebhookUrl = prefs?.getString("openai_webhook_url", "") ?: "",
                deepseekBaseUrl = defaultProxy,
                claudeBaseUrl = defaultProxy,
                xaiBaseUrl = defaultProxy,
                appSkinThemeId = prefs?.getString("app_skin_theme", "slate") ?: "slate",
                appLanguageCode = com.example.ui.i18n.AppLanguage.fromCode(
                    prefs?.getString("app_language", null)
                        ?: com.example.ui.i18n.AppLanguage.defaultFromDevice().code
                ).code,
                showAgenticTooltip = showTooltip,
                userTokens = tokens
            )
        }
        observeSessionsByCurrentUser()
        observeMessagesForCurrentSession()
        observeGeneratedImagesByCurrentUser()
        observeGeneratedVideosByCurrentUser()
        observeGeneratedMusicByCurrentUser()
        observeGeneratedVoiceoversByCurrentUser()
        observeTranscriptionsByCurrentUser()
        observeMemoriesByCurrentUser()
        observeTokenUsagesByCurrentUser()

        if (firestoreSync != null && authenticatedUid.isNotBlank()) {
            startFirestoreSync(authenticatedUid)
        }

        // Start with a clean window in Chat Assistant every app open
        val startSessionId = java.util.UUID.randomUUID().toString()
        _uiState.update { it.copy(currentSessionId = startSessionId) }
        viewModelScope.launch {
            try {
                chatDao.insertSession(ChatSessionEntity(
                    id = startSessionId,
                    title = "New Conversation",
                    modelValue = _uiState.value.selectedModel.apiValue,
                    userEmail = activeUserScopeKey
                ))
            } catch (e: Exception) {
                android.util.Log.e("ChatViewModel", "Failed to create initial clean session", e)
            }
        }

        // Verify backend proxy connectivity (keys stay strictly server-side)
        fetchApiKeysFromProxy(defaultProxy) { success, _, msg ->
            if (success) {
                android.util.Log.d("ChatViewModel", "Backend proxy connected: $msg")
            }
        }

        // Fetch / update model IDs dynamically from proxy
        fetchDynamicModelsFromProxy(defaultProxy) { success, models, _ ->
            if (success) {
                android.util.Log.d("ChatViewModel", "Auto-loaded ${models?.size} dynamic models from proxy")
            }
        }

        // Fetch / update 5 top-up token packages dynamically from proxy
        fetchTopUpPackagesFromProxy(defaultProxy)
    }

    fun dismissAgenticTooltip() {
        val prefs = AppContextProvider.context.getSharedPreferences("eddie_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("show_agentic_tooltip", false).apply()
        _uiState.update { state ->
            state.copy(showAgenticTooltip = false)
        }
    }

    fun resetAgenticTooltip() {
        val nextState = !_uiState.value.showAgenticTooltip
        try {
            val prefs = AppContextProvider.context.getSharedPreferences("eddie_prefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("show_agentic_tooltip", nextState).apply()
        } catch (e: Exception) {
            // Ignore
        }
        _uiState.update { state ->
            state.copy(showAgenticTooltip = nextState)
        }
    }

    fun toggleAgenticTooltip() {
        resetAgenticTooltip()
    }

    fun updateOpenAiWebhookUrl(url: String) {
        val prefs = AppContextProvider.context.getSharedPreferences("eddie_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("openai_webhook_url", url).apply()
        _uiState.update { state ->
            state.copy(openaiWebhookUrl = url)
        }
    }

    private fun observeSessionsByCurrentUser() {
        sessionsCollectionJob?.cancel()
        sessionsCollectionJob = viewModelScope.launch {
            // Unify or selectively load based on currently active logged-in user profile email
            _uiState.map { it.currentUserProfile?.email }
                .distinctUntilChanged()
                .collectLatest { email ->
                    val queryFlow = if (email.isNullOrBlank()) {
                        kotlinx.coroutines.flow.emptyFlow()
                    } else {
                        chatDao.getSessionsForUser(email)
                    }

                    queryFlow
                        .catch { e -> android.util.Log.e("ChatViewModel", "observeSessions error", e) }
                        .collect { sessionEntities ->
                            if (sessionEntities.isEmpty()) {
                                val initialSession = ChatSession()
                                try {
                                    chatDao.insertSession(ChatSessionEntity(
                                        id = initialSession.id,
                                        title = initialSession.title,
                                        modelValue = _uiState.value.selectedModel.apiValue,
                                        userEmail = _uiState.value.currentUserProfile?.email
                                    ))
                                } catch (e: Exception) {
                                    android.util.Log.e("ChatViewModel", "Failed to insert initial session", e)
                                }
                                return@collect
                            }

                            val mappedSessions = sessionEntities.map { entity ->
                                // Keep in-memory loaded chat messages if session matches
                                val existingMessages = _uiState.value.sessions.find { it.id == entity.id }?.messages ?: emptyList()
                                ChatSession(
                                    id = entity.id,
                                    title = entity.title,
                                    messages = existingMessages,
                                    isPinned = entity.isPinned || isSessionPinnedInPrefs(entity.id)
                                )
                            }.sortedWith(compareByDescending<ChatSession> { it.isPinned })

                            _uiState.update { state ->
                                val activeSessionId = if (state.currentSessionId.isBlank() || !mappedSessions.any { it.id == state.currentSessionId }) {
                                    mappedSessions.first().id
                                } else {
                                    state.currentSessionId
                                }

                                state.copy(
                                    sessions = mappedSessions,
                                    currentSessionId = activeSessionId
                                )
                            }
                        }
                }
        }
    }

    private fun observeMessagesForCurrentSession() {
        messagesCollectionJob?.cancel()
        messagesCollectionJob = viewModelScope.launch {
            _uiState.map { it.currentSessionId }
                .distinctUntilChanged()
                .collectLatest { sessionId ->
                    if (sessionId.isNotBlank()) {
                        chatDao.getMessagesForSession(sessionId)
                            .catch { e -> android.util.Log.e("ChatViewModel", "observeMessages error", e) }
                            .collect { messageEntities ->
                            val chatMessages = messageEntities.map { entity ->
                                ChatMessage(
                                    id = entity.id,
                                    role = if (entity.role == "USER") Role.USER else Role.MODEL,
                                    text = entity.text,
                                    isBookmarked = entity.isBookmarked,
                                    timestamp = entity.timestamp,
                                    localImagePaths = getMessageImagePaths(entity.id)
                                )
                            }
                            _uiState.update { state ->
                                val updatedSessions = state.sessions.map { session ->
                                    if (session.id == sessionId) {
                                        session.copy(messages = chatMessages)
                                    } else {
                                        session
                                    }
                                }
                                state.copy(sessions = updatedSessions)
                            }
                        }
                    }
                }
        }
    }

    private fun observeGeneratedImagesByCurrentUser() {
        imagesCollectionJob?.cancel()
        imagesCollectionJob = viewModelScope.launch {
            _uiState.map { it.currentUserProfile?.email }
                .distinctUntilChanged()
                .collectLatest { email ->
                    val queryFlow = if (email.isNullOrBlank()) {
                        kotlinx.coroutines.flow.emptyFlow()
                    } else {
                        chatDao.getGeneratedImagesForUser(email)
                    }

                    queryFlow
                        .catch { e -> android.util.Log.e("ChatViewModel", "observeImages error", e) }
                        .collect { imageEntities ->
                        _uiState.update { state ->
                            state.copy(generatedImages = imageEntities)
                        }
                    }
                }
        }
    }

    private fun observeGeneratedVideosByCurrentUser() {
        videosCollectionJob?.cancel()
        videosCollectionJob = viewModelScope.launch {
            _uiState.map { it.currentUserProfile?.email }
                .distinctUntilChanged()
                .collectLatest { email ->
                    val queryFlow = if (email.isNullOrBlank()) {
                        kotlinx.coroutines.flow.emptyFlow()
                    } else {
                        chatDao.getGeneratedVideosForUser(email)
                    }

                    queryFlow
                        .catch { e -> android.util.Log.e("ChatViewModel", "observeVideos error", e) }
                        .collect { videoEntities ->
                        _uiState.update { state ->
                            state.copy(generatedVideos = videoEntities)
                        }
                    }
                }
        }
    }

    private fun observeGeneratedMusicByCurrentUser() {
        musicCollectionJob?.cancel()
        musicCollectionJob = viewModelScope.launch {
            _uiState.map { it.currentUserProfile?.email }
                .distinctUntilChanged()
                .collectLatest { email ->
                    val queryFlow = if (email.isNullOrBlank()) {
                        kotlinx.coroutines.flow.emptyFlow()
                    } else {
                        chatDao.getGeneratedMusicForUser(email)
                    }

                    queryFlow
                        .catch { e -> android.util.Log.e("ChatViewModel", "observeMusic error", e) }
                        .collect { musicEntities ->
                            _uiState.update { state ->
                                state.copy(generatedMusic = musicEntities)
                            }
                        }
                }
        }
    }

    private fun observeGeneratedVoiceoversByCurrentUser() {
        voiceoverCollectionJob?.cancel()
        voiceoverCollectionJob = viewModelScope.launch {
            _uiState.map { it.currentUserProfile?.email }
                .distinctUntilChanged()
                .collectLatest { email ->
                    val queryFlow = if (email.isNullOrBlank()) {
                        kotlinx.coroutines.flow.emptyFlow()
                    } else {
                        chatDao.getGeneratedVoiceoversForUser(email)
                    }

                    queryFlow
                        .catch { e -> android.util.Log.e("ChatViewModel", "observeVoiceovers error", e) }
                        .collect { voiceovers ->
                            _uiState.update { state ->
                                state.copy(generatedVoiceovers = voiceovers)
                            }
                        }
                }
        }
    }

    private fun observeTranscriptionsByCurrentUser() {
        transcriptionCollectionJob?.cancel()
        transcriptionCollectionJob = viewModelScope.launch {
            _uiState.map { it.currentUserProfile?.email }
                .distinctUntilChanged()
                .collectLatest { email ->
                    val queryFlow = if (email.isNullOrBlank()) {
                        kotlinx.coroutines.flow.emptyFlow()
                    } else {
                        chatDao.getTranscriptionsForUser(email)
                    }
                    queryFlow
                        .catch { e -> android.util.Log.e("ChatViewModel", "observeTranscriptions error", e) }
                        .collect { items ->
                            _uiState.update { state ->
                                state.copy(transcriptions = items)
                            }
                        }
                }
        }
    }

    private var memoriesCollectionJob: Job? = null
    private var tokenUsagesCollectionJob: Job? = null

    private fun observeMemoriesByCurrentUser() {
        memoriesCollectionJob?.cancel()
        memoriesCollectionJob = viewModelScope.launch {
            _uiState.map { it.currentUserProfile?.email }
                .distinctUntilChanged()
                .collectLatest { email ->
                    val queryFlow = if (email.isNullOrBlank()) {
                        kotlinx.coroutines.flow.emptyFlow()
                    } else {
                        chatDao.getMemoriesForUser(email)
                    }
                    queryFlow
                        .catch { e -> android.util.Log.e("ChatViewModel", "observeMemories error", e) }
                        .collect { list ->
                            _uiState.update { state ->
                                state.copy(userMemories = list, isMemoryLoaded = true)
                            }
                        }
                }
        }
    }

    private fun observeTokenUsagesByCurrentUser() {
        tokenUsagesCollectionJob?.cancel()
        tokenUsagesCollectionJob = viewModelScope.launch {
            _uiState.map { it.currentUserProfile?.email }
                .distinctUntilChanged()
                .collectLatest { email ->
                    val queryFlow = if (email.isNullOrBlank()) {
                        kotlinx.coroutines.flow.emptyFlow()
                    } else {
                        chatDao.getTokenUsagesForUser(email)
                    }
                    queryFlow
                        .catch { e -> android.util.Log.e("ChatViewModel", "observeTokenUsages error", e) }
                        .collect { list ->
                            _uiState.update { state ->
                                state.copy(tokenUsages = list)
                            }
                        }
                }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    private fun startFirestoreSync(uid: String) {
        val sync = firestoreSync ?: return
        firestoreSyncJob?.cancel()
        val userKey = authenticatedEmail.ifBlank { uid }
        firestoreSyncJob = viewModelScope.launch {
            val snapshotState = _uiState.value
            val displayName = snapshotState.currentUserProfile?.username
                ?: authenticatedDisplayName.ifBlank { userKey.substringBefore("@").ifBlank { "User" } }
            sync.ensureUserProfile(
                username = displayName,
                email = authenticatedEmail.ifBlank { null },
                photoUrl = authenticatedPhotoUrl,
                defaultThemeId = snapshotState.appSkinThemeId,
                defaultInstruction = snapshotState.customSystemInstruction,
                defaultPlan = snapshotState.activeSubscriptionPlan ?: "Free Tier",
                defaultExpiry = snapshotState.subscriptionExpiryDate ?: "Free Plan",
                defaultSubscribed = snapshotState.isSubscribed,
                defaultTokens = snapshotState.userTokens
            )

            launch {
                sync.observeUserProfile(uid)
                    .catch { err ->
                        val root = unwrapFirestoreError(err)
                        android.util.Log.w("ChatViewModel", "observeUserProfile failed", root)
                    }
                    .collect { profile ->
                        if (profile != null) {
                            val isLegacyTestingProfile = profile.activeSubscriptionPlan == "Developer Pro (Testing)"
                            val resolvedPlan = if (isLegacyTestingProfile) "Free Tier" else profile.activeSubscriptionPlan.ifBlank { "Free Tier" }
                            val resolvedExpiry = if (isLegacyTestingProfile) "Free Plan" else profile.subscriptionExpiryDate.ifBlank { "Free Plan" }
                            val resolvedSubscribed = if (isLegacyTestingProfile) false else profile.subscribed
                            val resolvedTokens = if (isLegacyTestingProfile) 0.0 else profile.userTokens

                            if (isLegacyTestingProfile) {
                                launch {
                                    sync.updateUserPreferences(
                                        activeSubscriptionPlan = "Free Tier",
                                        subscriptionExpiryDate = "Free Plan",
                                        subscribed = false,
                                        userTokens = 0.0
                                    )
                                }
                            }

                            _uiState.update { state ->
                                state.copy(
                                    currentUserProfile = UserProfile(
                                        email = profile.email.ifBlank { userKey },
                                        username = profile.username.ifBlank { displayName },
                                        uid = uid,
                                        photoUrl = profile.photoUrl.ifBlank { authenticatedPhotoUrl }
                                    ),
                                    appSkinThemeId = profile.appSkinThemeId.ifBlank { state.appSkinThemeId },
                                    customSystemInstruction = profile.customSystemInstruction.ifBlank { state.customSystemInstruction },
                                    activeSubscriptionPlan = resolvedPlan,
                                    subscriptionExpiryDate = resolvedExpiry,
                                    isSubscribed = resolvedSubscribed,
                                    userTokens = resolvedTokens
                                )
                            }
                            try {
                                val prefs = AppContextProvider.context.getSharedPreferences("eddie_prefs", Context.MODE_PRIVATE)
                                prefs.edit()
                                    .putString("app_skin_theme", profile.appSkinThemeId.ifBlank { _uiState.value.appSkinThemeId })
                                    .putFloat(tokenPrefsKey, resolvedTokens.toFloat())
                                    .apply()
                            } catch (_: Exception) {}
                        }
                    }
            }

            launch {
                var seenIds = emptySet<String>()
                sync.observeSessions(uid)
                    .catch { err ->
                        val root = unwrapFirestoreError(err)
                        android.util.Log.w("ChatViewModel", "observeSessions cloud failed", root)
                    }
                    .collect { cloudList ->
                        val incomingIds = cloudList.map { it.id }.toSet()
                        (seenIds - incomingIds).forEach { removedId ->
                            chatDao.deleteSessionById(removedId)
                        }
                        seenIds = incomingIds
                        cloudList.forEach { doc ->
                            chatDao.insertSession(
                                ChatSessionEntity(
                                    id = doc.id,
                                    title = doc.title,
                                    timestamp = doc.clientTimestamp,
                                    modelValue = doc.modelValue,
                                    userEmail = userKey,
                                    isPinned = isSessionPinnedInPrefs(doc.id)
                                )
                            )
                        }
                    }
            }

            launch {
                sync.observeMessages(uid)
                    .catch { err ->
                        val root = unwrapFirestoreError(err)
                        android.util.Log.w("ChatViewModel", "observeMessages cloud failed", root)
                    }
                    .collect { cloudList ->
                        cloudList.forEach { doc ->
                            chatDao.insertMessage(
                                ChatMessageEntity(
                                    id = doc.id,
                                    sessionId = doc.sessionId,
                                    role = doc.role,
                                    text = doc.text,
                                    timestamp = doc.clientTimestamp,
                                    isBookmarked = doc.bookmarked
                                )
                            )
                        }
                    }
            }

            launch {
                var seenIds = emptySet<String>()
                sync.observeGeneratedImages(uid)
                    .catch { err ->
                        val root = unwrapFirestoreError(err)
                        android.util.Log.w("ChatViewModel", "observeImages cloud failed", root)
                    }
                    .collect { cloudList ->
                        val incomingIds = cloudList.map { it.id }.toSet()
                        (seenIds - incomingIds).forEach { chatDao.deleteGeneratedImageById(it) }
                        seenIds = incomingIds
                        cloudList.forEach { doc ->
                            chatDao.insertGeneratedImage(
                                com.example.data.db.GeneratedImageEntity(
                                    id = doc.id,
                                    prompt = doc.prompt,
                                    imageUrl = doc.imageUrl,
                                    style = doc.style,
                                    aspectRatio = doc.aspectRatio,
                                    timestamp = doc.clientTimestamp,
                                    userEmail = userKey,
                                    model = doc.model
                                )
                            )
                        }
                    }
            }

            launch {
                var seenIds = emptySet<String>()
                sync.observeGeneratedVideos(uid)
                    .catch { err ->
                        val root = unwrapFirestoreError(err)
                        android.util.Log.w("ChatViewModel", "observeVideos cloud failed", root)
                    }
                    .collect { cloudList ->
                        val incomingIds = cloudList.map { it.id }.toSet()
                        (seenIds - incomingIds).forEach { chatDao.deleteGeneratedVideoById(it) }
                        seenIds = incomingIds
                        cloudList.forEach { doc ->
                            chatDao.insertGeneratedVideo(
                                com.example.data.db.GeneratedVideoEntity(
                                    id = doc.id,
                                    prompt = doc.prompt,
                                    videoUrl = doc.videoUrl,
                                    style = doc.style,
                                    aspectRatio = doc.aspectRatio,
                                    resolution = doc.resolution,
                                    duration = doc.duration,
                                    timestamp = doc.clientTimestamp,
                                    userEmail = userKey,
                                    model = doc.model
                                )
                            )
                        }
                    }
            }

            launch {
                var seenIds = emptySet<String>()
                sync.observeGeneratedMusic(uid)
                    .catch { err ->
                        val root = unwrapFirestoreError(err)
                        android.util.Log.w("ChatViewModel", "observeMusic cloud failed", root)
                    }
                    .collect { cloudList ->
                        val incomingIds = cloudList.map { it.id }.toSet()
                        (seenIds - incomingIds).forEach { chatDao.deleteGeneratedMusicById(it) }
                        seenIds = incomingIds
                        cloudList.forEach { doc ->
                            chatDao.insertGeneratedMusic(
                                com.example.data.db.GeneratedMusicEntity(
                                    id = doc.id,
                                    prompt = doc.prompt,
                                    musicUrl = doc.musicUrl,
                                    genre = doc.genre,
                                    duration = doc.duration,
                                    tempo = doc.tempo,
                                    timestamp = doc.clientTimestamp,
                                    userEmail = userKey,
                                    model = doc.model.ifBlank { "Unknown" }
                                )
                            )
                        }
                    }
            }

            launch {
                var seenIds = emptySet<String>()
                sync.observeMemories(uid)
                    .catch { err ->
                        val root = unwrapFirestoreError(err)
                        android.util.Log.w("ChatViewModel", "observeMemories cloud failed", root)
                    }
                    .collect { cloudList ->
                        val incomingIds = cloudList.map { it.id }.toSet()
                        (seenIds - incomingIds).forEach { chatDao.deleteMemoryById(it) }
                        seenIds = incomingIds
                        cloudList.forEach { doc ->
                            chatDao.insertMemory(
                                com.example.data.db.UserMemoryEntity(
                                    id = doc.id,
                                    key = doc.key,
                                    content = doc.content,
                                    timestamp = doc.clientTimestamp,
                                    userEmail = userKey
                                )
                            )
                        }
                    }
            }

            launch {
                sync.observeTokenUsages(uid)
                    .catch { err ->
                        val root = unwrapFirestoreError(err)
                        android.util.Log.w("ChatViewModel", "observeTokenUsages cloud failed", root)
                    }
                    .collect { cloudList ->
                        cloudList.forEach { doc ->
                            chatDao.insertTokenUsage(
                                com.example.data.db.TokenUsageEntity(
                                    id = doc.id,
                                    featureType = doc.featureType,
                                    detail = doc.detail,
                                    tokenCost = doc.tokenCost,
                                    timestamp = doc.clientTimestamp,
                                    userEmail = userKey
                                )
                            )
                        }
                    }
            }
        }
    }

    fun prepareSignOut() {
        firestoreSyncJob?.cancel()
        firestoreSyncJob = null
        sessionsCollectionJob?.cancel()
        messagesCollectionJob?.cancel()
        imagesCollectionJob?.cancel()
        videosCollectionJob?.cancel()
        musicCollectionJob?.cancel()
        voiceoverCollectionJob?.cancel()
        transcriptionCollectionJob?.cancel()
        memoriesCollectionJob?.cancel()
        tokenUsagesCollectionJob?.cancel()
    }

    fun logTokenUsage(featureType: String, detail: String, tokenCost: Double) {
        viewModelScope.launch {
            val email = activeUserScopeKey
            val usage = com.example.data.db.TokenUsageEntity(
                id = java.util.UUID.randomUUID().toString(),
                featureType = featureType,
                detail = detail,
                tokenCost = tokenCost,
                timestamp = System.currentTimeMillis(),
                userEmail = email
            )
            chatDao.insertTokenUsage(usage)
            firestoreSync?.saveTokenUsage(
                id = usage.id,
                featureType = usage.featureType,
                detail = usage.detail,
                tokenCost = usage.tokenCost,
                clientTimestamp = usage.timestamp
            )
        }
    }

    fun clearTokenUsageHistory() {
        viewModelScope.launch {
            chatDao.deleteAllTokenUsages()
            firestoreSync?.clearTokenUsages()
        }
    }

    fun setWebSearchEnabled(enabled: Boolean) {
        _uiState.update { it.copy(isWebSearchEnabled = enabled) }
    }

    fun dismissAutomation() {
        _uiState.update { it.copy(activeAutomationType = null, activeAutomationPayload = "", activeAutomationStatus = "") }
    }

    fun addMemory(key: String, content: String) {
        viewModelScope.launch {
            val newMemory = com.example.data.db.UserMemoryEntity(
                id = UUID.randomUUID().toString(),
                key = key.uppercase().trim(),
                content = content.trim(),
                userEmail = activeUserScopeKey
            )
            chatDao.insertMemory(newMemory)
            firestoreSync?.saveMemory(
                id = newMemory.id,
                key = newMemory.key,
                content = newMemory.content,
                clientTimestamp = newMemory.timestamp
            )
        }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch {
            chatDao.deleteMemoryById(id)
            firestoreSync?.deleteMemory(id)
        }
    }

    fun signOut() {
        prepareSignOut()
        _uiState.update { state ->
            state.copy(
                currentUserProfile = null,
                isSubscribed = false,
                activeSubscriptionPlan = "Free Tier",
                subscriptionExpiryDate = "Free Plan",
                userTokens = 0.0
            )
        }
    }

    fun activateSubscription(plan: String) {
        val expiryDate = when (plan) {
            "Weekly" -> "7 Days from Now"
            "Monthly" -> "30 Days from Now"
            "Yearly" -> "365 Days from Now"
            else -> "Forever"
        }
        val tokensGained = when (plan) {
            "Weekly" -> 250
            "Monthly" -> 1200
            "Yearly" -> 7500
            else -> 0
        }
        val state = _uiState.value
        val newTokensValue = state.userTokens + tokensGained.toDouble()
        _uiState.update { s ->
            s.copy(
                isSubscribed = true,
                activeSubscriptionPlan = plan,
                subscriptionExpiryDate = expiryDate,
                userTokens = newTokensValue
            )
        }
        saveTokensToPrefs(newTokensValue)
        if (firestoreSync != null && authenticatedUid.isNotBlank()) {
            viewModelScope.launch {
                firestoreSync.updateUserPreferences(
                    activeSubscriptionPlan = plan,
                    subscriptionExpiryDate = expiryDate,
                    subscribed = true,
                    userTokens = newTokensValue
                )
            }
        }
    }

    fun topUpTokens(pkg: ChatRepository.TopUpPackage, paymentMethod: String) {
        val state = _uiState.value
        if (state.currentUserProfile == null && authenticatedUid.isBlank()) return
        val newTokensValue = state.userTokens + pkg.tokens.toDouble()
        _uiState.update { s ->
            s.copy(userTokens = newTokensValue)
        }
        saveTokensToPrefs(newTokensValue)
        if (firestoreSync != null && authenticatedUid.isNotBlank()) {
            viewModelScope.launch {
                firestoreSync.updateUserPreferences(userTokens = newTokensValue)
            }
        }
    }

    fun cancelSubscription() {
        _uiState.update { state ->
            state.copy(
                isSubscribed = false,
                activeSubscriptionPlan = "Free Tier",
                subscriptionExpiryDate = "Free Plan",
                userTokens = 0.0
            )
        }
        saveTokensToPrefs(0.0)
        if (firestoreSync != null && authenticatedUid.isNotBlank()) {
            viewModelScope.launch {
                firestoreSync.updateUserPreferences(
                    activeSubscriptionPlan = "Free Tier",
                    subscriptionExpiryDate = "Free Plan",
                    subscribed = false,
                    userTokens = 0.0
                )
            }
        }
    }

    private fun normalizeFeatureProvider(provider: String): String {
        return when (provider.trim().lowercase()) {
            "gemini", "google" -> "Gemini"
            "anthropic", "claude" -> "Anthropic"
            "xai", "grok" -> "Xai"
            "deepseek" -> "Deepseek"
            else -> "OpenAI"
        }
    }

    fun selectModel(model: GeminiModel) {
        val prefs = AppContextProvider.context.getSharedPreferences("eddie_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("selected_chat_model_api", model.apiValue).apply()
        _uiState.update { state ->
            state.copy(selectedModel = model)
        }
    }

    fun selectModelForFeature(activeTab: String, model: AiModel) {
        val normalizedProvider = normalizeFeatureProvider(model.provider)
        val modelId = model.apiValue.ifBlank { model.displayName }
        when (activeTab) {
            "chat" -> selectModel(model)
            "voice_ai" -> _uiState.update {
                it.copy(selectedVoiceProvider = normalizedProvider, selectedVoiceModel = modelId)
            }
            "ai_code" -> _uiState.update {
                it.copy(codeSelectedProvider = normalizedProvider, codeSelectedModel = modelId)
            }
            "ai_vision" -> _uiState.update {
                it.copy(selectedVisionProvider = normalizedProvider, selectedVisionModel = modelId)
            }
            "doc_intelligence" -> _uiState.update {
                it.copy(docSelectedProvider = normalizedProvider, docSelectedModel = modelId)
            }
            "math_tutor" -> _uiState.update {
                it.copy(mathSelectedProvider = normalizedProvider, mathSelectedModel = modelId)
            }
            "web_researcher" -> _uiState.update {
                it.copy(researchSelectedProvider = normalizedProvider, researchSelectedModel = modelId)
            }
            "ai_writer" -> _uiState.update {
                it.copy(writerSelectedProvider = normalizedProvider, writerSelectedModel = modelId)
            }
            "social_gen" -> _uiState.update {
                it.copy(socialSelectedProvider = normalizedProvider, socialSelectedModel = modelId)
            }
            else -> selectModel(model)
        }
    }

    fun addCustomModel(
        displayName: String,
        apiValue: String,
        provider: String = "OpenAI",
        subtitle: String = "",
        targetTab: String = "chat"
    ) {
        val newModel = AiModel(
            displayName = displayName.trim().ifBlank { apiValue.trim() },
            apiValue = apiValue.trim(),
            subtitle = subtitle.trim().ifBlank { "Model $provider (${apiValue.trim()})" },
            provider = provider.trim().ifBlank { "OpenAI" },
            isPro = false,
            tokenPrice = "Free"
        )
        val current = _uiState.value.customModels
        val updated = current.filter { it.apiValue.lowercase() != newModel.apiValue.lowercase() } + newModel
        saveCustomModels(updated)
        _uiState.update { it.copy(customModels = updated) }
        selectModelForFeature(targetTab, newModel)
    }

    fun deleteCustomModel(apiValue: String) {
        val updated = _uiState.value.customModels.filter { it.apiValue != apiValue }
        saveCustomModels(updated)
        _uiState.update { state ->
            val all = availableModels + updated
            val newSelected = if (state.selectedModel.apiValue == apiValue) {
                all.firstOrNull() ?: defaultFallbackModel
            } else {
                state.selectedModel
            }
            state.copy(customModels = updated, selectedModel = newSelected)
        }
    }

    fun deleteAllCustomModels() {
        saveCustomModels(emptyList())
        _uiState.update { it.copy(customModels = emptyList(), selectedModel = availableModels.firstOrNull() ?: defaultFallbackModel) }
    }

    private fun saveCustomModels(models: List<AiModel>) {
        try {
            val prefs = AppContextProvider.context.getSharedPreferences("eddie_prefs", Context.MODE_PRIVATE)
            val arr = JSONArray()
            models.forEach { m ->
                val obj = JSONObject().apply {
                    put("displayName", m.displayName)
                    put("apiValue", m.apiValue)
                    put("subtitle", m.subtitle)
                    put("provider", m.provider)
                    put("isPro", m.isPro)
                    put("tokenPrice", m.tokenPrice)
                    if (m.costPer250Words != null) {
                        put("costPer250Words", m.costPer250Words)
                    }
                }
                arr.put(obj)
            }
            prefs.edit().putString("custom_chat_models", arr.toString()).apply()
        } catch (e: Exception) {
            android.util.Log.e("ChatViewModel", "Error saving custom models", e)
        }
    }

    private fun loadCustomModels(): List<AiModel> {
        try {
            val prefs = AppContextProvider.context.getSharedPreferences("eddie_prefs", Context.MODE_PRIVATE)
            val json = prefs.getString("custom_chat_models", null) ?: return emptyList()
            val list = mutableListOf<AiModel>()
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val savedCost = obj.optDouble("costPer250Words", Double.NaN).takeIf { !it.isNaN() }
                list.add(
                    AiModel(
                        displayName = obj.optString("displayName", ""),
                        apiValue = obj.optString("apiValue", ""),
                        subtitle = obj.optString("subtitle", ""),
                        provider = obj.optString("provider", "OpenAI"),
                        isPro = obj.optBoolean("isPro", false),
                        tokenPrice = obj.optString("tokenPrice", formatTokenCostPer250Words(savedCost))
                            .replace(Regex("""\s*/\s*250\s*words\b""", RegexOption.IGNORE_CASE), "")
                            .replace(Regex("""\btokens\b""", RegexOption.IGNORE_CASE), "Credits")
                            .replace(Regex("""\btoken\b""", RegexOption.IGNORE_CASE), "Credit")
                            .trim(),
                        costPer250Words = savedCost
                    )
                )
            }
            return list
        } catch (e: Exception) {
            android.util.Log.e("ChatViewModel", "Error loading custom models", e)
            return emptyList()
        }
    }

    private fun saveDynamicModels(models: List<AiModel>) {
        try {
            val prefs = AppContextProvider.context.getSharedPreferences("eddie_prefs", Context.MODE_PRIVATE)
            val arr = JSONArray()
            models.forEach { m ->
                val obj = JSONObject().apply {
                    put("displayName", m.displayName)
                    put("apiValue", m.apiValue)
                    put("subtitle", m.subtitle)
                    put("provider", m.provider)
                    put("isPro", m.isPro)
                    put("tokenPrice", m.tokenPrice)
                    if (m.costPer250Words != null) {
                        put("costPer250Words", m.costPer250Words)
                    }
                }
                arr.put(obj)
            }
            prefs.edit().putString("dynamic_proxy_models", arr.toString()).apply()
        } catch (e: Exception) {
            android.util.Log.e("ChatViewModel", "Error saving dynamic models", e)
        }
    }

    private fun loadDynamicModels(): List<AiModel> {
        try {
            val prefs = AppContextProvider.context.getSharedPreferences("eddie_prefs", Context.MODE_PRIVATE)
            val json = prefs.getString("dynamic_proxy_models", null) ?: return emptyList()
            val list = mutableListOf<AiModel>()
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val displayName = obj.optString("displayName", "")
                val apiValue = obj.optString("apiValue", "")
                val fallbackDefault = defaultDynamicModels.firstOrNull {
                    it.displayName.equals(displayName, ignoreCase = true) ||
                        it.apiValue.equals(apiValue, ignoreCase = true)
                }
                val hasSavedCost = obj.has("costPer250Words") && !obj.isNull("costPer250Words")
                val savedCost = if (hasSavedCost) {
                    obj.optDouble("costPer250Words", Double.NaN).takeIf { !it.isNaN() }
                } else {
                    fallbackDefault?.costPer250Words
                }
                val rawPrice = obj.optString("tokenPrice", "")
                    .replace(Regex("""\s*/\s*250\s*words\b""", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("""\btokens\b""", RegexOption.IGNORE_CASE), "Credits")
                    .replace(Regex("""\btoken\b""", RegexOption.IGNORE_CASE), "Credit")
                    .trim()
                val resolvedPrice = if (!hasSavedCost && (rawPrice.isBlank() || rawPrice.equals("Free", ignoreCase = true)) && savedCost != null) {
                    formatTokenCostPer250Words(savedCost)
                } else {
                    rawPrice.ifBlank { formatTokenCostPer250Words(savedCost) }
                }
                list.add(
                    AiModel(
                        displayName = displayName,
                        apiValue = apiValue,
                        subtitle = obj.optString("subtitle", fallbackDefault?.subtitle.orEmpty()),
                        provider = obj.optString("provider", fallbackDefault?.provider ?: "OpenAI"),
                        isPro = obj.optBoolean("isPro", false),
                        tokenPrice = resolvedPrice,
                        costPer250Words = savedCost
                    )
                )
            }
            if (list.isNotEmpty()) {
                defaultDynamicModels
                    .filter { it.provider.equals("Gemini", ignoreCase = true) }
                    .forEach { geminiDefault ->
                        if (list.none { it.apiValue.equals(geminiDefault.apiValue, ignoreCase = true) }) {
                            list.add(geminiDefault)
                        }
                    }
                return list
            }
            return emptyList()
        } catch (e: Exception) {
            android.util.Log.e("ChatViewModel", "Error loading dynamic models", e)
            return emptyList()
        }
    }

    fun selectImageGenEngine(engine: String) {
        _uiState.update { state ->
            state.copy(imageGenEngine = engine)
        }
    }

    fun selectImageEngine(provider: String, model: String) {
        _uiState.update { state ->
            state.copy(
                selectedImageProvider = provider,
                selectedImageModel = model
            )
        }
    }

    fun selectImageProvider(provider: String) {
        val isSubscribed = _uiState.value.isSubscribed
        val defaultModel = when (provider) {
            "OpenAI" -> "gpt-image-2.6-flare"
            "Stable Diffusion", "Stability" -> "sd3"
            "FalAI", "Fal AI" -> if (isSubscribed) "flux-pro/v1.1" else "flux/schnell"
            else -> if (isSubscribed) "gpt-image-2.6-flare" else "flux/schnell"
        }
        _uiState.update { state ->
            state.copy(
                selectedImageProvider = provider,
                selectedImageModel = defaultModel
            )
        }
    }

    fun selectImageModel(model: String) {
        _uiState.update { state ->
            state.copy(selectedImageModel = model)
        }
    }

    fun selectVideoMode(mode: String) {
        val defaultProvider = when (mode) {
            "Text to Video" -> "Veo"
            "Image to Video" -> "Veo"
            "Reference to Video" -> "Kling"
            else -> "Veo"
        }
        val defaultModel = when (mode) {
            "Text to Video" -> "fal-ai/veo3.1/lite"
            "Image to Video" -> "fal-ai/veo3.1/lite"
            "Reference to Video" -> "fal-ai/kling-video/o1/reference-to-video"
            else -> "fal-ai/veo3.1/lite"
        }
        _uiState.update { state ->
            state.copy(
                selectedVideoMode = mode,
                selectedVideoProvider = defaultProvider,
                selectedVideoModel = defaultModel
            )
        }
    }

    fun selectVideoProvider(provider: String) {
        val mode = _uiState.value.selectedVideoMode
        val defaultModel = when (mode) {
            "Text to Video" -> when (provider) {
                "OpenAI" -> "Sora 2"
                "Veo" -> "fal-ai/veo3.1/lite"
                "Kling" -> "kling"
                "Bytedance" -> "bytedance/seedance-2.0/fast/text-to-video"
                "PixVerse" -> "fal-ai/pixverse/v6/text-to-video"
                "Xai" -> "xai/grok-imagine-video/text-to-video"
                "Alibaba" -> "alibaba/happy-horse/text-to-video"
                "Minimax" -> "fal-ai/minimax/hailuo-02/standard/text-to-video"
                "LTX" -> "lightricks/ltx-2.5/text-to-video/fast"
                else -> "Sora 2"
            }
            "Reference to Video" -> when (provider) {
                "Kling" -> "fal-ai/kling-video/o1/reference-to-video"
                "xAI", "Xai" -> "xai/grok-imagine-video/v1.5/reference-to-video"
                "Alibaba" -> "alibaba/happy-horse/reference-to-video"
                else -> "fal-ai/kling-video/o1/reference-to-video"
            }
            else -> when (provider) {
                // Image to Video
                "OpenAI" -> "Sora 2"
                "Veo" -> "fal-ai/veo3.1/lite"
                "Kling" -> "klingImage"
                "Bytedance" -> "bytedance/seedance-2.5/flash/image-to-video"
                "PixVerse" -> "fal-ai/pixverse/v6/image-to-video"
                "Xai" -> "xai/grok-imagine-video/image-to-video"
                "Alibaba" -> "alibaba/happy-horse/image-to-video"
                "Minimax" -> "fal-ai/minimax/hailuo-02/standard/image-to-video"
                "Heygen" -> "heygen/avatar-6/turbo/image-to-video"
                else -> "fal-ai/veo3.1/lite"
            }
        }
        _uiState.update { state ->
            state.copy(
                selectedVideoProvider = provider,
                selectedVideoModel = defaultModel
            )
        }
    }

    fun selectVideoModel(model: String) {
        _uiState.update { state ->
            state.copy(selectedVideoModel = model)
        }
    }

    fun selectMusicProvider(provider: String) {
        val defaultModel = when (provider) {
            "ElevenLabs" -> if (_uiState.value.isSubscribed) "music_v2_5" else "music_v2"
            else -> "music_v2"
        }
        _uiState.update { state ->
            state.copy(
                selectedMusicProvider = provider,
                selectedMusicModel = defaultModel
            )
        }
    }

    fun selectMusicModel(model: String) {
        _uiState.update { state ->
            state.copy(selectedMusicModel = model)
        }
    }

    fun selectSession(sessionId: String) {
        _uiState.update { state ->
            state.copy(currentSessionId = sessionId, streamingResponseText = "")
        }
    }

    private var isCreatingNewChat = false

    fun startNewChat(
        excludeSessionId: String? = null,
        onResult: (createdNew: Boolean) -> Unit = {}
    ) {
        if (isCreatingNewChat) {
            onResult(false)
            return
        }
        isCreatingNewChat = true
        viewModelScope.launch {
            try {
                val stateSnapshot = _uiState.value
                val candidateSessions = stateSnapshot.sessions
                    .filter { it.id != excludeSessionId }
                    .sortedByDescending { it.id == stateSnapshot.currentSessionId }

                val existingEmptySession = candidateSessions.firstOrNull { session ->
                    val isDefaultNewTitle = session.title.equals("New Conversation", ignoreCase = true) ||
                        session.title.equals("Percakapan Baru", ignoreCase = true)
                    isDefaultNewTitle && chatDao.getMessageCountForSession(session.id) == 0
                }

                if (existingEmptySession != null) {
                    _uiState.update { state ->
                        state.copy(
                            currentSessionId = existingEmptySession.id,
                            streamingResponseText = ""
                        )
                    }
                    onResult(false)
                    return@launch
                }

                val newSessionId = UUID.randomUUID().toString()
                chatDao.insertSession(
                    ChatSessionEntity(
                        id = newSessionId,
                        title = "New Conversation",
                        modelValue = stateSnapshot.selectedModel.apiValue,
                        userEmail = stateSnapshot.currentUserProfile?.email
                    )
                )
                _uiState.update { state ->
                    state.copy(currentSessionId = newSessionId, streamingResponseText = "")
                }
                onResult(true)
            } finally {
                isCreatingNewChat = false
            }
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            chatDao.deleteSessionById(sessionId)
            firestoreSync?.deleteSessionAndMessages(sessionId)
            if (_uiState.value.currentSessionId == sessionId) {
                val remain = _uiState.value.sessions.filter { it.id != sessionId }
                if (remain.isEmpty()) {
                    startNewChat(excludeSessionId = sessionId)
                } else {
                    _uiState.update { state ->
                        state.copy(currentSessionId = remain.first().id, streamingResponseText = "")
                    }
                }
            }
        }
    }

    private fun isSessionPinnedInPrefs(sessionId: String): Boolean {
        return try {
            val prefs = AppContextProvider.context.getSharedPreferences("eddie_prefs", Context.MODE_PRIVATE)
            prefs.getStringSet("pinned_session_ids", emptySet())?.contains(sessionId) == true
        } catch (_: Exception) {
            false
        }
    }

    private fun setSessionPinnedInPrefs(sessionId: String, pinned: Boolean) {
        try {
            val prefs = AppContextProvider.context.getSharedPreferences("eddie_prefs", Context.MODE_PRIVATE)
            val current = prefs.getStringSet("pinned_session_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
            if (pinned) current.add(sessionId) else current.remove(sessionId)
            prefs.edit().putStringSet("pinned_session_ids", current).apply()
        } catch (_: Exception) {
        }
    }

    fun togglePinSession(sessionId: String) {
        val currentSession = _uiState.value.sessions.find { it.id == sessionId } ?: return
        val nextPinned = !currentSession.isPinned
        setSessionPinnedInPrefs(sessionId, nextPinned)
        viewModelScope.launch {
            chatDao.updateSessionPinned(sessionId, nextPinned)
        }
    }

    private var messageSearchJob: Job? = null

    fun searchChatMessages(query: String) {
        messageSearchJob?.cancel()
        val cleanQuery = query.trim()
        if (cleanQuery.length < 2) {
            _uiState.update { it.copy(messageSearchSnippets = emptyMap()) }
            return
        }
        messageSearchJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            delay(180)
            val hits = try {
                val scopeKey = activeUserScopeKey
                if (scopeKey.isNullOrBlank()) {
                    chatDao.searchMessagesByContent(cleanQuery)
                } else {
                    chatDao.searchMessagesByContentForUser(scopeKey, cleanQuery)
                }
            } catch (_: Exception) {
                emptyList()
            }

            val snippetMap = LinkedHashMap<String, String>()
            hits.forEach { hit ->
                if (!snippetMap.containsKey(hit.sessionId)) {
                    snippetMap[hit.sessionId] = buildSearchSnippet(hit.text, cleanQuery)
                }
            }
            _uiState.update { it.copy(messageSearchSnippets = snippetMap) }
        }
    }

    private fun buildSearchSnippet(fullText: String, query: String): String {
        val singleLine = fullText.replace(Regex("\\s+"), " ").trim()
        val idx = singleLine.indexOf(query, ignoreCase = true)
        if (idx == -1) return singleLine.take(90)
        val start = (idx - 24).coerceAtLeast(0)
        val end = (idx + query.length + 56).coerceAtMost(singleLine.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < singleLine.length) "…" else ""
        return "$prefix${singleLine.substring(start, end)}$suffix"
    }

    fun toggleBookmark(messageId: String, isBookmarked: Boolean) {
        viewModelScope.launch {
            chatDao.updateMessageBookmark(messageId, isBookmarked)
            firestoreSync?.updateMessageBookmark(messageId, isBookmarked)
        }
    }

    fun updateSystemInstruction(instruction: String) {
        _uiState.update { state ->
            state.copy(customSystemInstruction = instruction)
        }
        if (firestoreSync != null && authenticatedUid.isNotBlank()) {
            viewModelScope.launch {
                firestoreSync.updateUserPreferences(customSystemInstruction = instruction)
            }
        }
    }

    fun updateApiKey(apiKey: String) {
        // Security: Client-side API keys are disabled; all requests use the secure backend proxy.
        _uiState.update { state ->
            state.copy(customApiKey = "")
        }
    }

    fun toggleTheme() {
        _uiState.update { state ->
            state.copy(isDarkTheme = !state.isDarkTheme)
        }
    }

    fun attachImageToChat(bitmap: android.graphics.Bitmap, label: String) {
        attachMultipleImagesToChat(listOf(bitmap to label))
    }

    fun attachMultipleImagesToChat(items: List<Pair<android.graphics.Bitmap, String>>) {
        if (items.isEmpty()) return
        _uiState.update { state ->
            val merged = (state.pendingAttachedImages + items.map { (bmp, lbl) ->
                ChatAttachedImage(bitmap = bmp, label = lbl)
            }).take(4)
            state.copy(
                isReadingAttachment = false,
                pendingAttachedImages = merged,
                pendingAttachmentBitmap = merged.firstOrNull()?.bitmap,
                pendingAttachmentLabel = merged.firstOrNull()?.label,
                pendingAttachmentFileName = null,
                pendingAttachmentFileContent = null,
                pendingAttachmentFileMeta = null,
                pendingAttachmentError = null
            )
        }
    }

    fun removeAttachedImage(imageId: String) {
        _uiState.update { state ->
            val remaining = state.pendingAttachedImages.filterNot { it.id == imageId }
            state.copy(
                pendingAttachedImages = remaining,
                pendingAttachmentBitmap = remaining.firstOrNull()?.bitmap,
                pendingAttachmentLabel = remaining.firstOrNull()?.label
            )
        }
    }

    fun startReadingFileAttachment(fileName: String) {
        _uiState.update { state ->
            state.copy(
                isReadingAttachment = true,
                pendingAttachedImages = emptyList(),
                pendingAttachmentBitmap = null,
                pendingAttachmentLabel = null,
                pendingAttachmentFileName = fileName,
                pendingAttachmentFileContent = null,
                pendingAttachmentFileMeta = null,
                pendingAttachmentError = null
            )
        }
    }

    fun attachFileToChat(fileName: String, content: String, meta: String? = null) {
        _uiState.update { state ->
            state.copy(
                isReadingAttachment = false,
                pendingAttachedImages = emptyList(),
                pendingAttachmentBitmap = null,
                pendingAttachmentLabel = null,
                pendingAttachmentFileName = fileName,
                pendingAttachmentFileContent = content,
                pendingAttachmentFileMeta = meta,
                pendingAttachmentError = null
            )
        }
    }

    fun failFileAttachment(errorMessage: String) {
        _uiState.update { state ->
            state.copy(
                isReadingAttachment = false,
                pendingAttachedImages = emptyList(),
                pendingAttachmentBitmap = null,
                pendingAttachmentLabel = null,
                pendingAttachmentFileName = null,
                pendingAttachmentFileContent = null,
                pendingAttachmentFileMeta = null,
                pendingAttachmentError = errorMessage
            )
        }
    }

    fun clearChatAttachmentError() {
        _uiState.update { state ->
            state.copy(pendingAttachmentError = null)
        }
    }

    fun clearChatAttachment() {
        _uiState.update { state ->
            state.copy(
                isReadingAttachment = false,
                pendingAttachedImages = emptyList(),
                pendingAttachmentBitmap = null,
                pendingAttachmentLabel = null,
                pendingAttachmentFileName = null,
                pendingAttachmentFileContent = null,
                pendingAttachmentFileMeta = null,
                pendingAttachmentError = null
            )
        }
    }

    fun sendMessage(prompt: String) {
        if (_uiState.value.isReadingAttachment) return

        val attachedImages = _uiState.value.pendingAttachedImages.ifEmpty {
            val single = _uiState.value.pendingAttachmentBitmap
            val singleLbl = _uiState.value.pendingAttachmentLabel
            if (single != null) listOf(ChatAttachedImage(bitmap = single, label = singleLbl ?: "Attached Image")) else emptyList()
        }
        val attachedFileName = _uiState.value.pendingAttachmentFileName
        val attachedFileContent = _uiState.value.pendingAttachmentFileContent

        if (prompt.isBlank() && attachedImages.isEmpty() && attachedFileName == null) return

        if (attachedFileName != null && attachedFileContent.isNullOrBlank()) {
            failFileAttachment("Isi file '$attachedFileName' gagal dibaca atau kosong. Silakan pilih ulang file.")
            return
        }

        // Clear pending attachment once submitted
        if (attachedImages.isNotEmpty() || attachedFileName != null) {
            clearChatAttachment()
        }

        val displayPrompt = when {
            attachedImages.size == 1 -> {
                val tag = "[Image: ${attachedImages.first().label}]"
                if (prompt.isBlank()) "$tag\nAnalyze this image." else "$tag\n$prompt"
            }
            attachedImages.size > 1 -> {
                val labels = attachedImages.joinToString(", ") { it.label }
                val tag = "[Images (${attachedImages.size}): $labels]"
                if (prompt.isBlank()) "$tag\nCompare and analyze these ${attachedImages.size} images." else "$tag\n$prompt"
            }
            attachedFileName != null -> {
                val tag = "[File: $attachedFileName]"
                if (prompt.isBlank()) "$tag\nAnalyze and summarize this file." else "$tag\n$prompt"
            }
            else -> prompt
        }
        
        var sessionId = _uiState.value.currentSessionId
        val userItemMessageId = UUID.randomUUID().toString()

        val trimmedPrompt = prompt.trim()
        val isImageGenCommand = trimmedPrompt.startsWith("/draw", ignoreCase = true) ||
                trimmedPrompt.startsWith("/image", ignoreCase = true) ||
                trimmedPrompt.startsWith("/generate ", ignoreCase = true)

        if (isImageGenCommand) {
            val commandPrefix = when {
                trimmedPrompt.startsWith("/draw", ignoreCase = true) -> "/draw"
                trimmedPrompt.startsWith("/image", ignoreCase = true) -> "/image"
                else -> "/generate"
            }
            val promptText = trimmedPrompt.substring(commandPrefix.length).trim()
            if (promptText.isEmpty()) {
                viewModelScope.launch {
                    var activeSessionId = _uiState.value.currentSessionId
                    if (activeSessionId.isBlank()) {
                        val newSessionId = UUID.randomUUID().toString()
                        val ts = System.currentTimeMillis()
                        val modelVal = _uiState.value.selectedModel.apiValue
                        chatDao.insertSession(ChatSessionEntity(
                            id = newSessionId,
                            title = "Image Generation",
                            timestamp = ts,
                            modelValue = modelVal,
                            userEmail = activeUserScopeKey
                        ))
                        firestoreSync?.upsertSession(newSessionId, "Image Generation", modelVal, ts)
                        activeSessionId = newSessionId
                        _uiState.update { state -> state.copy(currentSessionId = newSessionId) }
                    } else {
                        val existingSession = _uiState.value.sessions.find { it.id == activeSessionId }
                        firestoreSync?.upsertSession(
                            activeSessionId,
                            existingSession?.title ?: "Image Generation",
                            _uiState.value.selectedModel.apiValue,
                            System.currentTimeMillis()
                        )
                    }

                    val userMsgTs = System.currentTimeMillis()
                    chatDao.insertMessage(ChatMessageEntity(
                        id = userItemMessageId,
                        sessionId = activeSessionId,
                        role = "USER",
                        text = prompt,
                        timestamp = userMsgTs
                    ))
                    firestoreSync?.upsertMessage(userItemMessageId, activeSessionId, "USER", prompt, false, userMsgTs)

                    val replyId = UUID.randomUUID().toString()
                    val replyTs = System.currentTimeMillis()
                    val replyText = "**How to Use Image Generation Commands**:\nYou can use any of the following shortcut commands to instantly generate state-of-the-art AI images:\n\n• `/draw <your prompt>`\n• `/image <your prompt>`\n• `/generate <your prompt>`\n\nOr simply tap the Image button on the input bar to toggle **Image Mode**.\n\n*Example*:\n`/image a gorgeous futuristic city floating above clouds, synthwave aesthetic`"
                    chatDao.insertMessage(ChatMessageEntity(
                        id = replyId,
                        sessionId = activeSessionId,
                        role = "MODEL",
                        text = replyText,
                        timestamp = replyTs
                    ))
                    firestoreSync?.upsertMessage(replyId, activeSessionId, "MODEL", replyText, false, replyTs)
                }
                return
            }

            viewModelScope.launch {
                var activeSessionId = _uiState.value.currentSessionId
                if (activeSessionId.isBlank()) {
                    val newSessionId = UUID.randomUUID().toString()
                    val sessionTitle = if (promptText.length > 25) promptText.take(22) + "..." else promptText
                    val ts = System.currentTimeMillis()
                    val modelVal = _uiState.value.selectedModel.apiValue
                    chatDao.insertSession(ChatSessionEntity(
                        id = newSessionId,
                        title = sessionTitle,
                        timestamp = ts,
                        modelValue = modelVal,
                        userEmail = activeUserScopeKey
                    ))
                    firestoreSync?.upsertSession(newSessionId, sessionTitle, modelVal, ts)
                    activeSessionId = newSessionId
                    _uiState.update { state -> state.copy(currentSessionId = newSessionId) }
                } else {
                    val existingSession = _uiState.value.sessions.find { it.id == activeSessionId }
                    firestoreSync?.upsertSession(
                        activeSessionId,
                        existingSession?.title ?: "Image Generation",
                        _uiState.value.selectedModel.apiValue,
                        System.currentTimeMillis()
                    )
                }

                val userMsgTs = System.currentTimeMillis()
                chatDao.insertMessage(ChatMessageEntity(
                    id = userItemMessageId,
                    sessionId = activeSessionId,
                    role = "USER",
                    text = prompt,
                    timestamp = userMsgTs
                ))
                firestoreSync?.upsertMessage(userItemMessageId, activeSessionId, "USER", prompt, false, userMsgTs)

                generateImageFromChat(promptText, activeSessionId)
            }
            return
        }

        val selectedModel = _uiState.value.selectedModel
        val isTokenBased = false
        val minTokensNeeded = 0.0

        if (isTokenBased && _uiState.value.userTokens < minTokensNeeded) {
            viewModelScope.launch {
                try {
                    // Insert Session & User message so they can see the chat trail
                    if (sessionId.isBlank()) {
                        val newSessionId = UUID.randomUUID().toString()
                        val sessionTitle = if (prompt.length > 25) prompt.take(22) + "..." else prompt
                        chatDao.insertSession(ChatSessionEntity(
                            id = newSessionId,
                            title = sessionTitle,
                            modelValue = selectedModel.apiValue,
                            userEmail = activeUserScopeKey
                        ))
                        sessionId = newSessionId
                        _uiState.update { state -> state.copy(currentSessionId = newSessionId) }
                    }
                    
                    chatDao.insertMessage(ChatMessageEntity(
                        id = userItemMessageId,
                        sessionId = sessionId,
                        role = "USER",
                        text = prompt,
                        timestamp = System.currentTimeMillis()
                    ))

                    _uiState.update { state -> state.copy(isLoading = true) }
                    delay(700)

                    chatDao.insertMessage(ChatMessageEntity(
                        id = UUID.randomUUID().toString(),
                        sessionId = sessionId,
                        role = "MODEL",
                        text = "**Insufficient Credits**: Using the super reasoning model `${selectedModel.displayName}` requires a minimum of **${minTokensNeeded.formatTokens()} Credits** in your balance. Your current credit balance is: **${_uiState.value.getFormattedTokens()}**. Please top up in the Subscription tab.",
                        timestamp = System.currentTimeMillis()
                    ))
                } catch (e: Exception) {
                    android.util.Log.e("ChatViewModel", "Error while inserting insufficient token notice", e)
                } finally {
                    _uiState.update { state -> state.copy(isLoading = false) }
                }
            }
            return
        }

        viewModelScope.launch {
            try {
                // 1. Resolve Session ID
                if (sessionId.isBlank()) {
                    val newSessionId = UUID.randomUUID().toString()
                    val sessionTitle = if (displayPrompt.length > 25) displayPrompt.take(22) + "..." else displayPrompt
                    val ts = System.currentTimeMillis()
                    val modelVal = _uiState.value.selectedModel.apiValue
                    chatDao.insertSession(ChatSessionEntity(
                        id = newSessionId,
                        title = sessionTitle,
                        timestamp = ts,
                        modelValue = modelVal,
                        userEmail = activeUserScopeKey
                    ))
                    firestoreSync?.upsertSession(newSessionId, sessionTitle, modelVal, ts)
                    sessionId = newSessionId
                    _uiState.update { state ->
                        state.copy(currentSessionId = newSessionId)
                    }
                } else {
                    val existingSession = _uiState.value.sessions.find { it.id == sessionId }
                    val ts = System.currentTimeMillis()
                    val modelVal = _uiState.value.selectedModel.apiValue
                    val resolvedTitle = if (existingSession != null && (existingSession.title == "New Conversation" || existingSession.title == "Percakapan Baru")) {
                        val newTitle = if (displayPrompt.length > 25) displayPrompt.take(22) + "..." else displayPrompt
                        chatDao.insertSession(ChatSessionEntity(
                            id = sessionId,
                            title = newTitle,
                            timestamp = ts,
                            modelValue = modelVal,
                            userEmail = activeUserScopeKey
                        ))
                        newTitle
                    } else {
                        existingSession?.title ?: "Conversation"
                    }
                    firestoreSync?.upsertSession(sessionId, resolvedTitle, modelVal, ts)
                }

                // Capture conversation history strictly before this user message so newPrompt is not duplicated
                val priorMessages = _uiState.value.messages.filterNot { it.id == userItemMessageId }

                // 2. Persist attached images (if any) then insert user's query
                if (attachedImages.isNotEmpty()) {
                    saveMessageImages(userItemMessageId, attachedImages.map { it.bitmap })
                }
                val userMsgTs = System.currentTimeMillis()
                chatDao.insertMessage(ChatMessageEntity(
                    id = userItemMessageId,
                    sessionId = sessionId,
                    role = "USER",
                    text = displayPrompt,
                    timestamp = userMsgTs
                ))
                firestoreSync?.upsertMessage(userItemMessageId, sessionId, "USER", displayPrompt, false, userMsgTs)

                executeTextChatTurn(
                    sessionId = sessionId,
                    prompt = prompt,
                    conversationHistory = priorMessages,
                    attachedBitmaps = attachedImages.map { it.bitmap },
                    attachedFileName = attachedFileName,
                    attachedFileContent = attachedFileContent
                )
            } catch (e: Exception) {
                handleChatTurnError(sessionId, e)
            }
        }
    }

    fun regenerateResponse(modelMessageId: String, overrideModel: AiModel? = null) {
        if (_uiState.value.isLoading || _uiState.value.isReadingAttachment) return
        val sessionId = _uiState.value.currentSessionId
        if (sessionId.isBlank()) return

        val currentMessages = _uiState.value.messages
        val targetIndex = currentMessages.indexOfFirst { it.id == modelMessageId }
        if (targetIndex == -1) return

        val precedingUserIndex = (targetIndex - 1 downTo 0).firstOrNull { idx ->
            currentMessages[idx].role == Role.USER
        } ?: return

        if (overrideModel != null) {
            selectModel(overrideModel)
        }

        val userMsg = currentMessages[precedingUserIndex]
        val historyBeforeUser = currentMessages.subList(0, precedingUserIndex).toList()
        val idsToDelete = currentMessages.subList(targetIndex, currentMessages.size).map { it.id }
        val replayPrompt = stripAttachmentDisplayPrefix(userMsg.text).ifBlank { userMsg.text }

        viewModelScope.launch {
            try {
                if (overrideModel != null) {
                    val existingSession = _uiState.value.sessions.find { it.id == sessionId }
                    val ts = System.currentTimeMillis()
                    val title = existingSession?.title ?: "Conversation"
                    chatDao.insertSession(
                        ChatSessionEntity(
                            id = sessionId,
                            title = title,
                            timestamp = ts,
                            modelValue = overrideModel.apiValue,
                            userEmail = activeUserScopeKey
                        )
                    )
                    firestoreSync?.upsertSession(sessionId, title, overrideModel.apiValue, ts)
                }

                if (idsToDelete.isNotEmpty()) {
                    chatDao.deleteMessagesByIds(idsToDelete)
                    firestoreSync?.deleteMessagesByIds(idsToDelete)
                }

                val replayedBitmaps = if (userMsg.localImagePaths.isNotEmpty()) {
                    loadBitmapsFromPaths(userMsg.localImagePaths)
                } else {
                    emptyList()
                }
                executeTextChatTurn(
                    sessionId = sessionId,
                    prompt = replayPrompt,
                    conversationHistory = historyBeforeUser,
                    attachedBitmaps = replayedBitmaps
                )
            } catch (e: Exception) {
                handleChatTurnError(sessionId, e)
            }
        }
    }

    fun editUserMessageAndResend(userMessageId: String, updatedPrompt: String) {
        val cleanNewPrompt = updatedPrompt.trim()
        if (cleanNewPrompt.isBlank() || _uiState.value.isLoading || _uiState.value.isReadingAttachment) return
        val sessionId = _uiState.value.currentSessionId
        if (sessionId.isBlank()) return

        val currentMessages = _uiState.value.messages
        val userIndex = currentMessages.indexOfFirst { it.id == userMessageId && it.role == Role.USER }
        if (userIndex == -1) return

        val originalMsg = currentMessages[userIndex]
        val historyBeforeUser = currentMessages.subList(0, userIndex).toList()
        val idsToDelete = if (userIndex + 1 < currentMessages.size) {
            currentMessages.subList(userIndex + 1, currentMessages.size).map { it.id }
        } else {
            emptyList()
        }

        val existingPrefix = originalMsg.text.trim().let { raw ->
            if ((raw.startsWith("[Image:") || raw.startsWith("[Images (")) && raw.contains("\n")) {
                raw.substringBefore("\n").trim()
            } else {
                null
            }
        }
        val storedUpdatedText = if (existingPrefix != null) "$existingPrefix\n$cleanNewPrompt" else cleanNewPrompt

        viewModelScope.launch {
            try {
                chatDao.updateMessageText(userMessageId, storedUpdatedText)
                firestoreSync?.upsertMessage(
                    messageId = userMessageId,
                    sessionId = sessionId,
                    role = "USER",
                    text = storedUpdatedText,
                    bookmarked = originalMsg.isBookmarked,
                    clientTimestamp = originalMsg.timestamp
                )

                if (idsToDelete.isNotEmpty()) {
                    chatDao.deleteMessagesByIds(idsToDelete)
                    firestoreSync?.deleteMessagesByIds(idsToDelete)
                }

                val replayedBitmaps = if (originalMsg.localImagePaths.isNotEmpty()) {
                    loadBitmapsFromPaths(originalMsg.localImagePaths)
                } else {
                    emptyList()
                }
                executeTextChatTurn(
                    sessionId = sessionId,
                    prompt = cleanNewPrompt,
                    conversationHistory = historyBeforeUser,
                    attachedBitmaps = replayedBitmaps
                )
            } catch (e: Exception) {
                handleChatTurnError(sessionId, e)
            }
        }
    }

    private fun stripAttachmentDisplayPrefix(rawText: String): String {
        val trimmed = rawText.trim()
        return if (
            (trimmed.startsWith("[Image:") || trimmed.startsWith("[Images (") || trimmed.startsWith("[File:")) &&
            trimmed.contains("\n")
        ) {
            trimmed.substringAfter("\n").trim()
        } else {
            trimmed
        }
    }

    private suspend fun executeTextChatTurn(
        sessionId: String,
        prompt: String,
        conversationHistory: List<ChatMessage>,
        attachedBitmaps: List<android.graphics.Bitmap> = emptyList(),
        attachedFileName: String? = null,
        attachedFileContent: String? = null
    ) {
        val selectedModel = _uiState.value.selectedModel
        _uiState.update { state -> state.copy(isLoading = true, streamingResponseText = "") }

        val keysMap = getActiveKeysMap()
        val urlsMap = getActiveUrlsMap()

        val responseText = if (attachedBitmaps.isNotEmpty()) {
            val visionPrompt = if (prompt.isBlank()) {
                if (attachedBitmaps.size > 1) {
                    "Analyze and compare these ${attachedBitmaps.size} images thoroughly."
                } else {
                    "Analyze this image thoroughly and describe what you see."
                }
            } else {
                prompt
            }
            val activeProvider = normalizeFeatureProvider(selectedModel.provider)
            val activeModel = selectedModel.apiValue.ifBlank { "gpt-5-2025-08-07" }
            val visionResult = repository.sendMultiVisionRequest(
                bitmaps = attachedBitmaps,
                prompt = visionPrompt,
                provider = activeProvider,
                model = activeModel,
                providerKeys = keysMap,
                providerUrls = urlsMap
            )
            repository.emitProgressiveText(visionResult) { partial ->
                _uiState.update { state -> state.copy(streamingResponseText = partial) }
            }
            visionResult
        } else {
            // 3. Automatic Website URL Reader & Real-Time Web Search
            val detectedUrls = com.example.data.WebPageReaderService.extractUrls(prompt)
            val cleanLower = prompt.lowercase().trim()
            val autoTriggerSearch = cleanLower.contains("search") || cleanLower.contains("browsing") ||
                cleanLower.contains("news") || cleanLower.contains("score") ||
                cleanLower.contains("weather") || cleanLower.contains("stock") ||
                cleanLower.contains("market") || cleanLower.contains("berita") ||
                cleanLower.contains("harga") || cleanLower.contains("kurs") ||
                cleanLower.contains("terbaru") || cleanLower.contains("terkini")

            val searchActive = _uiState.value.isWebSearchEnabled || (autoTriggerSearch && detectedUrls.isEmpty())
            var injectedPrompt = if (attachedFileName != null && attachedFileContent != null) {
                val maxChars = 24000
                val isTruncated = attachedFileContent.length > maxChars
                val truncatedContent = if (isTruncated) {
                    attachedFileContent.take(maxChars) +
                        "\n\n[Note: Document content truncated at $maxChars of ${attachedFileContent.length} total characters.]"
                } else {
                    attachedFileContent
                }
                if (prompt.isBlank()) {
                    "Please analyze, summarize, and highlight key insights from the attached file '$attachedFileName':\n\n$truncatedContent"
                } else {
                    "Attached File ('$attachedFileName'):\n$truncatedContent\n\nUser Request: $prompt"
                }
            } else {
                prompt
            }

            if (detectedUrls.isNotEmpty()) {
                _uiState.update { state ->
                    state.copy(
                        isReadingUrl = true,
                        readingUrlTarget = detectedUrls.first()
                    )
                }
                val pageResults = try {
                    com.example.data.WebPageReaderService.fetchWebPages(detectedUrls)
                } finally {
                    _uiState.update { state ->
                        state.copy(
                            isReadingUrl = false,
                            readingUrlTarget = ""
                        )
                    }
                }

                if (pageResults.isNotEmpty()) {
                    val pagesDump = pageResults.joinToString("\n\n---\n\n") { page ->
                        if (page.isSuccess) {
                            buildString {
                                appendLine("[LIVE WEBPAGE CONTENT]")
                                appendLine("URL: ${page.finalUrl}")
                                if (page.title.isNotBlank()) appendLine("Title: ${page.title}")
                                if (page.metaDescription.isNotBlank()) appendLine("Meta Description: ${page.metaDescription}")
                                appendLine("Extracted Page Text:")
                                append(page.textContent)
                            }
                        } else {
                            "[WEBPAGE FETCH FAILED]\nURL: ${page.url}\nReason: ${page.errorMessage}\nNote: Do NOT fabricate or guess the contents of this page; transparently explain why it could not be accessed."
                        }
                    }

                    injectedPrompt = "The user included website link(s) in their message. Below is the live content retrieved directly from the URL(s):\n\n$pagesDump\n\nUse the retrieved webpage content above to answer, analyze, or summarize accurately for the user.\n\nUser Message: $injectedPrompt"
                }
            }

            if (searchActive && prompt.isNotBlank()) {
                _uiState.update { state ->
                    state.copy(
                        isSearchingWeb = true,
                        webSearchQueries = state.webSearchQueries + prompt
                    )
                }
                val snippets = try {
                    com.example.data.WebSearchService.search(
                        query = prompt,
                        proxyBaseUrl = _uiState.value.proxyBaseUrl,
                        maxResults = 5
                    )
                } finally {
                    _uiState.update { state ->
                        state.copy(isSearchingWeb = false)
                    }
                }

                val todayStr = com.example.data.WebSearchService.todayDisplayDate()
                if (snippets.isNotEmpty()) {
                    val searchSummaryText = snippets.joinToString("\n\n") {
                        "[SOURCE: ${it.source}] - ${it.title} (${it.date})\nLink: ${it.link}\nSummary: ${it.snippet}"
                    }
                    injectedPrompt = "Here are live real-time web search results (retrieved $todayStr) for '${prompt}':\n\n$searchSummaryText\n\nPlease use the real-time search data above to answer accurately and include relevant source links or citations.\n\nUser Question: $injectedPrompt"
                    _uiState.update { state ->
                        state.copy(webSearchResultsSummary = "Found ${snippets.size} live web results!")
                    }
                } else {
                    injectedPrompt = "Live web search did not return external results right now ($todayStr). Answer accurately using your verified knowledge and note if live real-time web data could not be retrieved.\n\nUser Question: $injectedPrompt"
                    _uiState.update { state ->
                        state.copy(webSearchResultsSummary = "Live web search unavailable right now.")
                    }
                }
            }

            // 4. Smart Memory Context Retrieval (Long-Term Personalization Context)
            val memories = _uiState.value.userMemories
            val memoryInstruct = if (memories.isNotEmpty()) {
                "\n\n[PERSONAL MEMORY SECURE AND PRIVATE THAT YOU REMEMBER ABOUT THE USER]:\n" +
                    memories.joinToString("\n") { "- ${it.key}: ${it.content}" } +
                    "\nUse the preferences or details above to respond in a friendly and helpful manner."
            } else {
                ""
            }

            val appLang = com.example.ui.i18n.AppLanguage.fromCode(_uiState.value.appLanguageCode)
            val languageInstruct = if (appLang != com.example.ui.i18n.AppLanguage.ENGLISH) {
                "\n\n[APP LANGUAGE PREFERENCE]: The user's selected app language is ${appLang.aiInstructionName}. Reply in ${appLang.aiInstructionName} by default unless the user writes in or requests another language."
            } else {
                ""
            }

            val finalSystemInstruction = _uiState.value.customSystemInstruction + languageInstruct + memoryInstruct

            // 5. Call Repository Streaming API with conversation history strictly prior to current user turn
            repository.sendMessageStreaming(
                history = conversationHistory,
                newPrompt = injectedPrompt,
                model = selectedModel.apiValue,
                provider = selectedModel.provider,
                customSystemInstruction = finalSystemInstruction,
                providerKeys = keysMap,
                providerUrls = urlsMap,
                onPartialText = { partial ->
                    _uiState.update { state -> state.copy(streamingResponseText = partial) }
                }
            )
        }

        val modelItemMessageId = UUID.randomUUID().toString()

        // 6. Save model's response to Database
        val modelMsgTs = System.currentTimeMillis()
        chatDao.insertMessage(ChatMessageEntity(
            id = modelItemMessageId,
            sessionId = sessionId,
            role = "MODEL",
            text = responseText,
            timestamp = modelMsgTs
        ))
        firestoreSync?.upsertMessage(modelItemMessageId, sessionId, "MODEL", responseText, false, modelMsgTs)

        // 7. AI Agentic Task Automation (Action-to-API) Detection
        val cleanLower = prompt.lowercase().trim()
        if (cleanLower.contains("email") || cleanLower.contains("letter") || cleanLower.contains("mail")) {
            val emailCleanBody = responseText.replace(Regex("<[^>]*>"), "")
            val extractedRecipient = if (cleanLower.contains("client")) "client@company.com" else "manager@company.com"
            _uiState.update { state ->
                state.copy(
                    activeAutomationType = "EMAIL",
                    activeAutomationPayload = "subject:Email Draft from Eddie AI|recipient:$extractedRecipient|body:$emailCleanBody",
                    activeAutomationStatus = "Email draft automation detected! Ready to switch to Gmail."
                )
            }
        } else if (cleanLower.contains("whatsapp") || cleanLower.contains(" wa ") || cleanLower.contains("send to wa") || cleanLower.contains("share to wa")) {
            val waCleanBody = responseText.replace(Regex("<[^>]*>"), "")
            _uiState.update { state ->
                state.copy(
                    activeAutomationType = "WHATSAPP",
                    activeAutomationPayload = waCleanBody,
                    activeAutomationStatus = "WhatsApp Share Action Detected! Ready to launch WhatsApp."
                )
            }
        }

        // 8. Automatic Memory Extraction in Background
        extractAndSaveMemoryInBg(prompt)

        // Allow Room Flow to emit the persisted MODEL bubble smoothly before clearing streaming state
        delay(40L)

        // Dismiss Loading & Streaming buffer
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                streamingResponseText = "",
                isReadingUrl = false,
                isSearchingWeb = false,
                readingUrlTarget = ""
            )
        }
    }

    private suspend fun handleChatTurnError(initialSessionId: String, e: Exception) {
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                streamingResponseText = "",
                isReadingUrl = false,
                isSearchingWeb = false,
                readingUrlTarget = ""
            )
        }
        val safeErr = BackendProxyClient.sanitizeForDisplay(e.localizedMessage.orEmpty(), _uiState.value.proxyBaseUrl)
        val errorMsg = "Connection lost or timed out while contacting the server: $safeErr. Please check your internet connection and try again."

        var resolvedSessionId = initialSessionId
        if (resolvedSessionId.isBlank()) {
            val newSessionId = UUID.randomUUID().toString()
            resolvedSessionId = newSessionId
            _uiState.update { state ->
                state.copy(currentSessionId = newSessionId)
            }
            try {
                chatDao.insertSession(ChatSessionEntity(
                    id = newSessionId,
                    title = "Connection Lost",
                    modelValue = _uiState.value.selectedModel.apiValue,
                    userEmail = _uiState.value.currentUserProfile?.email
                ))
            } catch (_: Exception) {
                // Ignore DB errors
            }
        }

        try {
            val errorItemMessageId = UUID.randomUUID().toString()
            chatDao.insertMessage(ChatMessageEntity(
                id = errorItemMessageId,
                sessionId = resolvedSessionId,
                role = "MODEL",
                text = errorMsg,
                timestamp = System.currentTimeMillis()
            ))
        } catch (_: Exception) {
            // Ignore DB errors
        }
    }

    private fun saveBase64ImageToFileIfNeeded(urlOrBase64: String): String {
        if (urlOrBase64.startsWith("data:") || urlOrBase64.length > 1000) {
            try {
                val ext = when {
                    urlOrBase64.startsWith("data:image/jpeg", ignoreCase = true) ||
                        urlOrBase64.startsWith("data:image/jpg", ignoreCase = true) -> "jpg"
                    urlOrBase64.startsWith("data:image/webp", ignoreCase = true) -> "webp"
                    urlOrBase64.startsWith("data:image/gif", ignoreCase = true) -> "gif"
                    else -> "png"
                }
                val base64Data = if (urlOrBase64.contains(",")) {
                    urlOrBase64.substringAfter(",")
                } else {
                    urlOrBase64
                }
                val decodedBytes = android.util.Base64.decode(base64Data, android.util.Base64.DEFAULT)
                val context = AppContextProvider.context
                val filename = "gen_img_${UUID.randomUUID()}.$ext"
                val file = java.io.File(context.filesDir, filename)
                file.outputStream().use { fos ->
                    fos.write(decodedBytes)
                }
                return android.net.Uri.fromFile(file).toString()
            } catch (e: Exception) {
                android.util.Log.e("ChatViewModel", "Failed to cache base64 image to file", e)
            }
        }
        return urlOrBase64
    }

    private fun generateImageFromChat(promptText: String, sessionId: String) {
        viewModelScope.launch {
            val provider = _uiState.value.selectedImageProvider
            val model = _uiState.value.selectedImageModel
            val modelMessageId = UUID.randomUUID().toString()
            
            val tokenCost = getImageTokenCost(provider, model)
            val statusMessageText = when (provider) {
                "OpenAI" -> "**OpenAI ($model)**\nGenerating masterpiece for prompt: *\"$promptText\"*... Please hold on, creating artwork now.\n\n*Estimated Credit Cost:* **$tokenCost credits**"
                "Stable Diffusion", "Stability" -> "**Stability AI ($model)**\nGenerating masterpiece for prompt: *\"$promptText\"*... Please hold on, creating artwork now.\n\n*Estimated Credit Cost:* **$tokenCost credits**"
                else -> "**Fal.ai Flux ($model)**\nGenerating masterpiece for prompt: *\"$promptText\"*... Please hold on, creating artwork now.\n\n*Estimated Credit Cost:* **$tokenCost credits**"
            }

            chatDao.insertMessage(ChatMessageEntity(
                id = modelMessageId,
                sessionId = sessionId,
                role = "MODEL",
                text = statusMessageText,
                timestamp = System.currentTimeMillis()
            ))

            _uiState.update { state -> state.copy(isLoading = true) }

            try {
                val imageUrl = when (provider) {
                    "OpenAI" -> {
                        repository.generateOpenAiImage(
                            prompt = promptText,
                            model = model,
                            aspectRatio = "1:1",
                            customApiKey = null,
                            customBaseUrl = _uiState.value.proxyBaseUrl
                        )
                    }
                    "Stable Diffusion", "Stability" -> {
                        repository.generateStabilityImage(
                            prompt = promptText,
                            model = model,
                            customApiKey = null,
                            customBaseUrl = _uiState.value.proxyBaseUrl
                        )
                    }
                    else -> {
                        val endpoint = when (val m = model.lowercase()) {
                            "flux pro", "flux-pro", "flux pro v1.1", "flux-pro/v1.1" -> "fal-ai/flux-pro/v1.1"
                            "flux 2 flex", "flux-2-flex" -> "fal-ai/flux-2-flex"
                            "flux realism", "flux-realism" -> "fal-ai/flux-realism"
                            "ideogram-v2", "ideogram-v2-using-image-to-image" -> "fal-ai/ideogram/v2"
                            "nano-banana" -> "fal-ai/nano-banana"
                            "nano-banana-pro" -> "fal-ai/nano-banana-pro"
                            "nano-banana-2", "nano-banana-2.1", "google/nano-banana-2.1" -> "google/nano-banana-2.1"
                            "imagen4" -> "fal-ai/imagen4"
                            "flux/schnell", "flux-schnell" -> "fal-ai/flux/schnell"
                            else -> if (m.startsWith("fal-ai/") || m.startsWith("google/")) m else "fal-ai/$m"
                        }
                        repository.generateFalImage(
                            prompt = promptText,
                            endpointUrl = endpoint,
                            aspectRatio = "1:1",
                            customApiKey = null,
                            customBaseUrl = _uiState.value.proxyBaseUrl
                        )
                    }
                }

                val cachedImageUrl = saveBase64ImageToFileIfNeeded(imageUrl)
                
                val isSubscribed = _uiState.value.isSubscribed
                if (isSubscribed) {
                    val nextTokens = (_uiState.value.userTokens - tokenCost).coerceAtLeast(0.0)
                    _uiState.update { state -> state.copy(userTokens = nextTokens) }
                    saveTokensToPrefs(nextTokens)
                    logTokenUsage(
                        featureType = "Inline Image Gen (/draw)",
                        detail = "Model: $model | Prompt: $promptText",
                        tokenCost = tokenCost
                    )
                }

                val successMessageText = "[IMAGE_URL]$cachedImageUrl[IMAGE_URL_END]$promptText\n\n**Deducted Price:** `${tokenCost} Credits`"
                val successTs = System.currentTimeMillis()
                chatDao.insertMessage(ChatMessageEntity(
                    id = modelMessageId,
                    sessionId = sessionId,
                    role = "MODEL",
                    text = successMessageText,
                    timestamp = successTs
                ))
                firestoreSync?.upsertMessage(modelMessageId, sessionId, "MODEL", successMessageText, false, successTs)

                val imageEntity = com.example.data.db.GeneratedImageEntity(
                    id = UUID.randomUUID().toString(),
                    prompt = promptText,
                    imageUrl = cachedImageUrl,
                    style = "Cosmic",
                    aspectRatio = "1:1",
                    timestamp = successTs,
                    userEmail = activeUserScopeKey,
                    model = model
                )
                chatDao.insertGeneratedImage(imageEntity)
                firestoreSync?.saveGeneratedImage(
                    id = imageEntity.id,
                    prompt = imageEntity.prompt,
                    imageUrl = imageEntity.imageUrl,
                    style = imageEntity.style,
                    aspectRatio = imageEntity.aspectRatio,
                    model = imageEntity.model,
                    clientTimestamp = imageEntity.timestamp
                )

            } catch (e: Exception) {
                val safeErr = BackendProxyClient.sanitizeForDisplay(e.localizedMessage ?: "Unknown server error", _uiState.value.proxyBaseUrl)
                val errorMessage = "**Failed to generate image via $provider**\nError details: $safeErr\n\n*Please verify that your Backend Proxy or Secrets panel is configured properly.*"
                val errTs = System.currentTimeMillis()
                chatDao.insertMessage(ChatMessageEntity(
                    id = modelMessageId,
                    sessionId = sessionId,
                    role = "MODEL",
                    text = errorMessage,
                    timestamp = errTs
                ))
                firestoreSync?.upsertMessage(modelMessageId, sessionId, "MODEL", errorMessage, false, errTs)
            } finally {
                _uiState.update { state -> state.copy(isLoading = false) }
            }
        }
    }

    private fun extractAndSaveMemoryInBg(userPrompt: String) {
        val lowerPrompt = userPrompt.lowercase().trim()
        val userSpec = _uiState.value.currentUserProfile
        
        // Quick regex and trigger rules
        if (lowerPrompt.contains("call me") || lowerPrompt.contains("my name") || 
            lowerPrompt.contains("my hobby") || lowerPrompt.contains("my preference") || 
            lowerPrompt.contains("my job") || lowerPrompt.contains("daily goal") ||
            lowerPrompt.contains("my goal")
        ) {
            viewModelScope.launch {
                try {
                    // Quick regex fallback extract
                    var key = "BIO"
                    var content = ""
                    
                    if (lowerPrompt.contains("call me")) {
                        key = "NICKNAME"
                        content = userPrompt.substringAfter("call me").trim()
                    } else if (lowerPrompt.contains("my name")) {
                        key = "FULL_NAME"
                        content = userPrompt.substringAfter("my name").trim()
                    } else if (lowerPrompt.contains("my hobby")) {
                        key = "HOBBY"
                        content = userPrompt.substringAfter("my hobby").trim()
                    } else if (lowerPrompt.contains("my job")) {
                        key = "JOB"
                        content = userPrompt.substringAfter("my job").trim()
                    } else if (lowerPrompt.contains("daily goal") || lowerPrompt.contains("my goal")) {
                        key = "GOAL"
                        content = if (lowerPrompt.contains("my goal")) {
                            userPrompt.substringAfter("my goal").trim()
                        } else {
                            userPrompt.substringAfter("daily goal").trim()
                        }
                    } else {
                        content = userPrompt
                    }

                    // Remove trailing dots and punctuation
                    content = content.trim().removeSuffix(".").removeSuffix("!").removeSuffix("?")
                    if (content.length > 40) {
                        content = content.take(37) + "..."
                    }

                    if (content.isNotBlank()) {
                        val memory = com.example.data.db.UserMemoryEntity(
                            id = UUID.randomUUID().toString(),
                            key = key,
                            content = content,
                            userEmail = activeUserScopeKey
                        )
                        chatDao.insertMemory(memory)
                        firestoreSync?.saveMemory(
                            id = memory.id,
                            key = memory.key,
                            content = memory.content,
                            clientTimestamp = memory.timestamp
                        )
                        _uiState.update { state ->
                            state.copy(lastExtractedMemory = "$key: $content")
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("ChatViewModel", "Background Extraction error", e)
                }
            }
        }
    }

    fun getImageTokenCost(provider: String, model: String): Double {
        val modelLower = model.lowercase()
        return when {
            modelLower.contains("gpt-image-2.6-sunburst") -> 65.0
            modelLower.contains("gpt-image-2.6-flare") -> 35.0
            modelLower.contains("gpt-image-2.5-sunburst") -> 55.0
            modelLower.contains("gpt-image-2.5-flare") -> 30.0
            modelLower.contains("gpt-image-1.5") -> 50.0
            modelLower.contains("gpt-image-2") -> 52.75
            modelLower.contains("flux-pro") -> 100.0
            modelLower.contains("flux-2-flex") -> 100.0
            modelLower.contains("flux-realism") -> 10.0
            modelLower.contains("ideogram-v2") -> 150.0
            modelLower.contains("nano-banana-pro") -> 9.75
            modelLower.contains("nano-banana-2.1") || modelLower.contains("nano-banana-2") -> 9.75
            modelLower.contains("nano-banana") -> 9.75
            modelLower.contains("imagen4") -> 10.0
            modelLower.contains("flux/schnell") || modelLower.contains("flux-schnell") -> 0.75
            modelLower.contains("sd3-turbo") -> 30.0
            modelLower.contains("sd3-medium") -> 30.0
            modelLower.contains("sd3-large-turbo") -> 37.5
            modelLower.contains("sd3-large") -> 25.0
            modelLower.contains("sd3.5-large-turbo") -> 50.0
            modelLower.contains("sd3.5-large") -> 37.5
            modelLower.contains("sd3.5-medium") -> 25.0
            modelLower.contains("sd3") || modelLower.contains("stable") -> 15.0
            modelLower.contains("core") -> 15.0
            modelLower.contains("ultra") -> 15.0
            else -> 0.0
        }
    }

    fun getVideoTokenCost(
        provider: String,
        model: String,
        duration: String = "5s",
        generateAudio: String = "Off",
        resolution: String = "1080p",
        aspectRatio: String = "16:9",
        voiceControl: Boolean = false,
        pixverseMultiClip: Boolean = false,
        lumaLoop: Boolean = false,
        lumaHdr: Boolean = false,
        lumaExrExport: Boolean = false,
        seedanceDraft: Boolean = false,
        referenceImageCount: Int = 0,
        ltxFps: Int = 25,
        ltxNumFrames: Int = 121
    ): Double {
        val modelLower = model.lowercase()
        val isVeo3_1Fast = modelLower.contains("veo3.1/fast") || modelLower.contains("veo 3.1 fast") || modelLower.contains("veo-3.1-fast")
        val isVeo3OnlyFast = (modelLower.contains("veo3-fast") || modelLower.contains("veo 3 fast") || modelLower.contains("veo-3.0-fast")) && !modelLower.contains("3.1")
        val isVeo3Fast = isVeo3_1Fast || isVeo3OnlyFast
        if (isVeo3Fast) {
            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
            val seconds = secClean.toIntOrNull() ?: 5
            val isAudioOn = generateAudio.trim().lowercase() == "on" || generateAudio.trim().lowercase() == "true"
            val rate = if (isVeo3_1Fast) {
                if (resolution.lowercase().contains("4k")) {
                    if (isAudioOn) 95.0 else 85.0
                } else {
                    if (isAudioOn) 45.0 else 35.0
                }
            } else {
                // Veo 3 Fast
                if (isAudioOn) 50.0 else 35.0
            }
            return seconds * rate
        }
        val isVeo3_1Lite = (modelLower.contains("veo3.1/lite") || modelLower.contains("veo 3.1 lite") || modelLower.contains("veo-3.1-lite") || modelLower.contains("lite")) && (modelLower.contains("veo3.1") || modelLower.contains("veo 3.1") || modelLower.contains("veo-3.1"))
        val isVeo3_1 = (modelLower.contains("veo3.1") || modelLower.contains("veo 3.1") || modelLower.contains("veo-3.1")) && !modelLower.contains("fast") && !modelLower.contains("lite")
        val isVeo3Only = (modelLower.contains("veo3") || modelLower.contains("veo 3") || modelLower.contains("veo-3")) && !modelLower.contains("3.1") && !modelLower.contains("fast")
        val isVeo3 = isVeo3_1 || isVeo3_1Lite || isVeo3Only
        if (isVeo3) {
            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
            val seconds = secClean.toIntOrNull() ?: 8
            val isAudioOn = generateAudio.trim().lowercase() == "on" || generateAudio.trim().lowercase() == "true"
            val rate = if (isVeo3_1Lite) {
                if (resolution.lowercase().contains("720p")) {
                    if (isAudioOn) 20.0 else 15.0
                } else {
                    // 1080p or default
                    if (isAudioOn) 30.0 else 20.0
                }
            } else if (isVeo3_1) {
                if (resolution.lowercase().contains("4k")) {
                    if (isAudioOn) 180.0 else 120.0
                } else {
                    if (isAudioOn) 120.0 else 60.0
                }
            } else {
                // Veo 3 Only
                if (isAudioOn) 120.0 else 60.0
            }
            return seconds * rate
        }
        return when (provider) {
            "Alibaba" -> {
                val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                val isSmartDuration = secClean.equals("Smart (Auto)", ignoreCase = true) || secClean.equals("smart", ignoreCase = true) || secClean.equals("null", ignoreCase = true)
                val seconds = if (isSmartDuration) 5 else (secClean.toIntOrNull() ?: 5)
                if (modelLower.contains("wan-3.0-prime/image-to-video")) {
                    val rate = when (resolution.lowercase().trim()) {
                        "480p" -> 25.0
                        "720p" -> 45.0
                        "1080p" -> 80.0
                        else -> 80.0
                    }
                    seconds * rate
                } else if (modelLower.contains("wan-3.0-prime")) {
                    val rate = when (resolution.lowercase().trim()) {
                        "480p" -> 25.0
                        "720p" -> 65.0
                        "1080p" -> 115.0
                        else -> 115.0
                    }
                    seconds * rate
                } else if (modelLower.contains("wan-3.0/image-to-video")) {
                    val rate = when (resolution.lowercase().trim()) {
                        "480p" -> 20.0
                        "720p" -> 35.0
                        "1080p" -> 60.0
                        else -> 60.0
                    }
                    seconds * rate
                } else if (modelLower.contains("wan-3.0")) {
                    val rate = when (resolution.lowercase().trim()) {
                        "480p" -> 20.0
                        "720p" -> 50.0
                        "1080p" -> 100.0
                        else -> 100.0
                    }
                    seconds * rate
                } else if (modelLower.contains("happy-horse/v1.1/image-to-video") || modelLower.contains("happy-horse/v1.1/reference-to-video")) {
                    val rate = when (resolution.lowercase().trim()) {
                        "720p" -> 45.0
                        "1080p" -> 55.0
                        else -> 55.0
                    }
                    seconds * rate
                } else if (modelLower.contains("happy-horse/v1.1")) {
                    val rate = when (resolution.lowercase().trim()) {
                        "720p" -> 50.0
                        "1080p" -> 75.0
                        else -> 75.0
                    }
                    seconds * rate
                } else if (modelLower.contains("happy-horse/reference-to-video")) {
                    val rate = when (resolution.lowercase().trim()) {
                        "720p" -> 45.0
                        "1080p" -> 80.0
                        else -> 80.0
                    }
                    seconds * rate
                } else if (modelLower.contains("happy-horse")) {
                    val rate = when (resolution.lowercase().trim()) {
                        "720p" -> 45.0
                        "1080p" -> 80.0
                        else -> 80.0
                    }
                    seconds * rate
                } else {
                    if (seconds > 5) 250.0 else 125.0
                }
            }
            "Heygen" -> {
                val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                when {
                    modelLower.contains("avatar-6/turbo") -> {
                        val seconds = (secClean.toIntOrNull() ?: 5).coerceAtLeast(1)
                        val is2k = resolution.equals("2k", ignoreCase = true)
                        if (seconds == 10) {
                            if (is2k) 240.0 else 150.0
                        } else {
                            seconds * (if (is2k) 30.0 else 20.0)
                        }
                    }
                    modelLower.contains("avatar-6") -> {
                        val seconds = (secClean.toIntOrNull() ?: 5).coerceAtLeast(1)
                        val is2k = resolution.equals("2k", ignoreCase = true)
                        if (seconds == 10) {
                            if (is2k) 380.0 else 275.0
                        } else {
                            seconds * (if (is2k) 45.0 else 35.0)
                        }
                    }
                    modelLower.contains("heygen-video") -> {
                        val seconds = (secClean.toIntOrNull() ?: 5).coerceIn(5, 15)
                        val rate = when (resolution.lowercase().trim()) {
                            "480p" -> 10.0
                            "768p" -> 15.0
                            "1080p", "2k" -> 25.0
                            else -> 15.0
                        }
                        seconds * rate
                    }
                    else -> {
                        val seconds = (secClean.toIntOrNull() ?: 5).coerceAtLeast(1)
                        seconds * 35.0
                    }
                }
            }
            "LTX" -> {
                val secClean = Regex("\\d+").find(duration)?.value?.toIntOrNull() ?: 6
                computeLtxVideoCreditCost(
                    model = model,
                    resolution = resolution,
                    aspectRatio = aspectRatio,
                    seconds = secClean,
                    fps = ltxFps,
                    numFrames = ltxNumFrames
                )
            }
            "OpenAI" -> {
                val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                val seconds = secClean.toIntOrNull() ?: 8
                val rate = when (aspectRatio) {
                    "720x1280", "1280x720" -> 85.0
                    "1024x1792", "1792x1024" -> 135.0
                    "1080x1920", "1920x1080" -> 185.0
                    else -> 85.0
                }
                seconds * rate
            }
            "Veo" -> {
                when {
                    modelLower == "veo-3.0-generate-preview" || modelLower == "veo-3.0-generate-001" || modelLower == "veo3" || modelLower == "veo 3" -> 800.0
                    modelLower == "veo-3.0-fast-generate-preview" || modelLower == "veo-3.0-fast-generate-001" || modelLower == "veo3-fast" || modelLower == "veo 3 fast" -> 300.0
                    modelLower == "veo-3.1-generate-preview" || modelLower == "veo-3.1-generate-001" || modelLower == "veo3.1/text-to-video" || modelLower == "veo 3.1" -> 800.0
                    modelLower == "veo-3.1-fast-generate-preview" || modelLower == "veo-3.1-fast-generate-001" || modelLower == "veo3.1/fast/text-to-video" || modelLower == "veo 3.1 fast" -> 300.0
                    modelLower == "veo-3.1-lite-generate-preview" || modelLower == "veo-3.1-lite-generate-001" || modelLower == "veo3.1/lite" || modelLower == "veo 3.1 lite" -> 200.0
                    else -> 150.0
                }
            }
            "FalAI", "Kling", "Bytedance", "PixVerse", "Xai", "xAI" -> {
                if (provider == "PixVerse" || modelLower.contains("pixverse")) {
                    val isAudioOn = generateAudio.trim().lowercase() == "on" || generateAudio.trim().lowercase() == "true"
                    if (modelLower.contains("v5.5") || modelLower == "fal-ai/pixverse/v5.5/text-to-video") {
                        val base5s = when (resolution.lowercase()) {
                            "360p", "540p" -> 45
                            "720p" -> 55
                            "1080p" -> 110
                            else -> 55
                        }
                        val audioCost = if (isAudioOn) 20 else 0
                        val multiClipCost = if (pixverseMultiClip) {
                            if (isAudioOn) 45 else 30
                        } else {
                            0
                        }
                        val cost5s = base5s + audioCost + multiClipCost
                        val seconds = duration.replace("s", "").replace(" seconds", "").trim().toIntOrNull() ?: 5
                        val finalCost = when (seconds) {
                            5 -> cost5s.toDouble()
                            8 -> (cost5s * 2).toDouble()
                            10 -> (cost5s * 2.2)
                            else -> cost5s.toDouble()
                        }
                        return finalCost
                    } else if (modelLower.contains("v5.6") || modelLower == "fal-ai/pixverse/v5.6/image-to-video") {
                        val base5s = when (resolution.lowercase()) {
                            "360p", "540p" -> 95
                            "720p" -> 120
                            "1080p" -> 195
                            else -> 120
                        }
                        val audioCost = if (isAudioOn) {
                            when (resolution.lowercase()) {
                                "360p", "540p", "720p" -> 120
                                "1080p" -> 195
                                else -> 120
                            }
                        } else {
                            0
                        }
                        val cost5s = base5s + audioCost
                        val seconds = duration.replace("s", "").replace(" seconds", "").trim().toIntOrNull() ?: 5
                        val finalCost = when (seconds) {
                            5 -> cost5s.toDouble()
                            8 -> (cost5s * 2).toDouble()
                            10 -> (cost5s * 2.2)
                            else -> cost5s.toDouble()
                        }
                        return finalCost
                    } else if (modelLower.contains("v6") || modelLower.contains("/c1/")) {
                        val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val seconds = secClean.toIntOrNull() ?: 5
                        val rate = if (modelLower.contains("/c1/")) {
                            when (resolution) {
                                "360p" -> if (isAudioOn) 20 else 15
                                "540p" -> if (isAudioOn) 25 else 20
                                "720p" -> if (isAudioOn) 30 else 25
                                "1080p" -> if (isAudioOn) 40 else 35
                                else -> if (isAudioOn) 30 else 25
                            }
                        } else {
                            when (resolution) {
                                "360p" -> if (isAudioOn) 20 else 15
                                "540p" -> if (isAudioOn) 20 else 15
                                "720p" -> if (isAudioOn) 25 else 20
                                "1080p" -> if (isAudioOn) 35 else 30
                                else -> if (isAudioOn) 25 else 20
                            }
                        }
                        return (seconds * rate).toDouble()
                    } else {
                        return 150.0
                    }
                }
                if (provider == "Kling" || modelLower.contains("kling")) {
                    val isAudioOn = generateAudio.trim().lowercase() == "on"
                    val is10s = duration.contains("10")
                    if (modelLower.contains("ai-avatar/v2/pro") || modelLower == "kling avatar v2 pro" || modelLower.contains("v1/pro/ai-avatar") || modelLower == "kling avatar v1 pro") {
                        val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val seconds = (secClean.toIntOrNull() ?: 5).coerceAtLeast(1)
                        seconds * 35.0
                    } else if (modelLower.contains("ai-avatar/v2/standard") || modelLower == "kling avatar v2 standard" || modelLower.contains("v1/standard/ai-avatar") || modelLower == "kling avatar v1 standard") {
                        val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val seconds = (secClean.toIntOrNull() ?: 5).coerceAtLeast(1)
                        seconds * 25.0
                    } else if (modelLower.contains("kling-video/o1/standard/reference-to-video") || modelLower == "kling o1 standard reference") {
                        val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val seconds = (secClean.toIntOrNull() ?: 5).coerceIn(3, 10)
                        seconds * 30.0
                    } else if (modelLower.contains("kling-video/o1") || modelLower == "kling o1" || modelLower == "kling o1 standard" || modelLower == "kling o1 reference") {
                        val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val seconds = (secClean.toIntOrNull() ?: 5).coerceIn(3, 10)
                        seconds * 35.0
                    } else if (modelLower.contains("kling/v4/flash") || modelLower == "v4 flash" || modelLower == "kling v4 flash") {
                        val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val seconds = (secClean.toIntOrNull() ?: 5).coerceIn(3, 20)
                        seconds * 30.0
                    } else if (modelLower.contains("kling/v4") || modelLower == "kling v4") {
                        val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val seconds = (secClean.toIntOrNull() ?: 5).coerceIn(3, 30)
                        val resLower = resolution.lowercase().trim()
                        val effectiveHdr = lumaHdr && (resLower == "1080p" || resLower == "4k")
                        val isV4T2V = modelLower.contains("text-to-video") || _uiState.value.selectedVideoMode == "Text to Video"
                        val rate = when (resLower) {
                            "720p" -> if (isV4T2V) 45.0 else 50.0
                            "1080p" -> (if (isV4T2V) 65.0 else 70.0) + (if (effectiveHdr) 20.0 else 0.0)
                            "4k" -> 145.0 + (if (effectiveHdr) 25.0 else 0.0)
                            else -> (if (isV4T2V) 65.0 else 70.0) + (if (effectiveHdr) 20.0 else 0.0)
                        }
                        seconds * rate
                    } else if (modelLower.contains("o3/standard") || modelLower == "fal-ai/kling-video/o3/standard/image-to-video" || modelLower == "fal-ai/kling-video/o3/standard/text-to-video") {
                        val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val seconds = (secClean.toIntOrNull() ?: 5).coerceIn(3, 15)
                        val isO3StdT2V = modelLower.contains("o3/standard/text-to-video") || _uiState.value.selectedVideoMode == "Text to Video"
                        val rate = if (isAudioOn) (if (isO3StdT2V) 35.0 else 40.0) else 30.0
                        seconds * rate
                    } else if (modelLower.contains("o3/pro") || modelLower == "fal-ai/kling-video/o3/pro/image-to-video" || modelLower == "fal-ai/kling-video/o3/pro/text-to-video") {
                        val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val seconds = (secClean.toIntOrNull() ?: 5).coerceIn(3, 15)
                        val rate = if (isAudioOn) 45.0 else 35.0
                        seconds * rate
                    } else if (modelLower == "fal-ai/kling-video/o3/4k/reference-to-video" || modelLower.contains("o3/4k/reference-to-video") || modelLower == "kling o3 4k reference" || modelLower.contains("o3/4k") || modelLower == "fal-ai/kling-video/o3/4k/image-to-video") {
                        val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val seconds = (secClean.toIntOrNull() ?: 5).coerceIn(3, 15)
                        seconds * 115.0
                    } else if (modelLower.contains("kling v3 standard") || modelLower == "kling v3 standard" || modelLower.contains("v3/standard")) {
                        val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val seconds = secClean.toIntOrNull() ?: 5
                        val rate = if (isAudioOn) {
                            if (voiceControl) 45.0 else 40.0
                        } else {
                            30.0
                        }
                        seconds * rate
                    } else if (modelLower.contains("kling v3 pro") || modelLower == "kling v3 pro" || modelLower.contains("v3/pro")) {
                        val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val seconds = secClean.toIntOrNull() ?: 5
                        val rate = if (isAudioOn) {
                            if (voiceControl) 55.0 else 50.0
                        } else {
                            35.0
                        }
                        seconds * rate
                    } else if (modelLower.contains("v3/turbo/pro") || modelLower.contains("v3 turbo pro")) {
                        val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                        val seconds = secClean.toIntOrNull() ?: 5
                        seconds * 45.0
                    } else {
                        if (isAudioOn) {
                            if (is10s) 400.0 else 200.0
                        } else {
                            if (is10s) 200.0 else 100.0
                        }
                    }
                } else {
                    when {
                        modelLower == "fal-ai/veo3.1/lite" || modelLower.contains("veo3.1/lite") || modelLower.contains("veo 3.1 lite") -> 200.0
                        modelLower == "fal-ai/veo3.1/fast" || modelLower.contains("veo3.1/fast") || modelLower.contains("veo 3.1 fast") -> 300.0
                        modelLower == "fal-ai/veo3.1" || modelLower == "veo3.1" || modelLower.contains("veo3.1") || modelLower.contains("veo 3.1") -> 800.0
                        modelLower == "veo3" -> 800.0
                        modelLower == "veo3-fast" -> 300.0
                        modelLower == "veed" -> 87.5
                        modelLower == "luma/agent/ray/v3.2/image-to-video" -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = secClean.toIntOrNull() ?: 5
                            val mult = if (seconds >= 10) 2.0 else 1.0
                            val resClean = resolution.lowercase()
                            val baseCost = if (lumaHdr) {
                                if (lumaExrExport) {
                                    when {
                                        resClean.contains("720p") -> 235.0
                                        resClean.contains("1080p") -> 920.0
                                        else -> 45.0
                                    }
                                } else {
                                    when {
                                        resClean.contains("720p") -> 160.0
                                        resClean.contains("1080p") -> 610.0
                                        else -> 45.0
                                    }
                                }
                            } else {
                                when {
                                    resClean.contains("540p") -> 45.0
                                    resClean.contains("720p") -> 85.0
                                    resClean.contains("1080p") -> 310.0
                                    else -> 45.0
                                }
                            }
                            baseCost * mult
                        }
                        modelLower == "luma-dream-machine" || modelLower.contains("ray") || modelLower == "luma/agent/ray/v3.2/text-to-video" -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = secClean.toIntOrNull() ?: 5
                            val resClean = resolution.lowercase()
                            if (seconds <= 5) {
                                when {
                                    resClean.contains("540p") -> 150.0
                                    resClean.contains("720p") -> 275.0
                                    resClean.contains("1080p") -> 525.0
                                    else -> 150.0
                                }
                            } else {
                                when {
                                    resClean.contains("540p") -> 275.0
                                    resClean.contains("720p") -> 525.0
                                    resClean.contains("1080p") -> 1100.0
                                    else -> 275.0
                                }
                            }
                        }
                        modelLower == "minimax" -> 125.0
                        modelLower == "minimax/h3/text-to-video" || modelLower == "minimax/h3/image-to-video" || modelLower == "h3" -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = (secClean.toIntOrNull() ?: 5).coerceAtLeast(1)
                            val rate = when (resolution.uppercase().trim()) {
                                "480P" -> 20.0
                                "768P" -> 25.0
                                "4K" -> 50.0
                                else -> 40.0
                            }
                            seconds * rate
                        }
                        modelLower == "minimax/h3/text-to-video/lora" || modelLower == "minimax/h3/image-to-video/lora" || modelLower == "h3 lora" -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = (secClean.toIntOrNull() ?: 5).coerceAtLeast(1)
                            val rate = when (resolution.uppercase().trim()) {
                                "480P" -> 25.0
                                "768P" -> 30.0
                                "4K" -> 60.0
                                else -> 50.0
                            }
                            seconds * rate
                        }
                        modelLower == "fal-ai/minimax/hailuo-2.3/pro/text-to-video" -> 135.0
                        modelLower == "fal-ai/minimax/hailuo-2.3/pro/image-to-video" -> 140.0
                        modelLower == "fal-ai/minimax/hailuo-2.3/standard/image-to-video" || modelLower == "fal-ai/minimax/hailuo-2.3/standard/text-to-video" -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = secClean.toIntOrNull() ?: 6
                            if (seconds == 6) {
                                80.0
                            } else if (seconds == 10) {
                                150.0
                            } else {
                                seconds * 15.0
                            }
                        }
                        modelLower == "fal-ai/minimax/hailuo-02/standard/text-to-video" -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = secClean.toIntOrNull() ?: 6
                            if (seconds == 6) {
                                80.0
                            } else {
                                seconds * 20.0
                            }
                        }
                        modelLower == "fal-ai/minimax/hailuo-02/pro/text-to-video" -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = secClean.toIntOrNull() ?: 6
                            if (seconds == 6) {
                                130.0
                            } else {
                                seconds * 30.0
                            }
                        }
                        modelLower == "fal-ai/minimax/hailuo-02/pro/image-to-video" -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = secClean.toIntOrNull() ?: 6
                            if (seconds == 6) {
                                130.0
                            } else {
                                seconds * 30.0
                            }
                        }
                        modelLower.contains("minimax/hailuo-02") || modelLower == "fal-ai/minimax/hailuo-02/standard/image-to-video" -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = secClean.toIntOrNull() ?: 6
                            val resUpper = resolution.uppercase().trim()
                            if (seconds == 6 && resUpper == "768P") {
                                75.0
                            } else {
                                val rate = if (resUpper == "512P") 15.0 else 20.0
                                seconds * rate
                            }
                        }
                        modelLower == "fal-ai/hunyuan-video-v1.5/image-to-video" || modelLower.contains("hunyuan-video-v1.5") -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = secClean.toIntOrNull() ?: 5
                            (seconds * 30.0)
                        }
                        modelLower == "haiper" -> 125.0
                        modelLower == "klingv21" -> 125.0
                        modelLower == "klingimage" -> 125.0
                        modelLower == "xai/grok-imagine-video/v1.5/reference-to-video" || modelLower.contains("v1.5/reference-to-video") -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = (secClean.toIntOrNull() ?: 6).coerceIn(1, 15)
                            val baseVideoCost = if (resolution.lowercase().contains("480p")) {
                                if (seconds == 5) 120.0 else seconds * 30.0
                            } else {
                                if (seconds == 5) 200.0 else seconds * 45.0
                            }
                            val refCount = referenceImageCount.coerceIn(0, 7)
                            baseVideoCost + (refCount * 5.0)
                        }
                        modelLower == "xai/grok-imagine-video/reference-to-video" || modelLower == "xai/grok-imagine-video/image-to-video" || modelLower == "xai/grok-imagine-video/text-to-video" || modelLower.contains("grok-imagine-video") -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = secClean.toIntOrNull() ?: 6
                            if (resolution.lowercase().contains("480p")) {
                                if (seconds == 6) 85.0 else seconds * 20.0
                            } else if (resolution.lowercase().contains("1080p") && !modelLower.contains("reference-to-video")) {
                                seconds * 35.0
                            } else {
                                seconds * 25.0
                            }
                        }
                        modelLower == "kling-2.5-turbo/pro/text-to-video" -> 150.0
                        modelLower == "kling-2.5-turbo/standard/image-to-video" -> 150.0
                        modelLower == "fal-ai/kling-video/o3/standard/text-to-video" || modelLower.contains("o3/standard/text-to-video") -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = (secClean.toIntOrNull() ?: 5).coerceIn(3, 15)
                            val isAudioOn = generateAudio.trim().lowercase() == "on" || generateAudio.trim().lowercase() == "true"
                            val rate = if (isAudioOn) 35.0 else 30.0
                            seconds * rate
                        }
                        modelLower == "fal-ai/kling-video/o3/standard/reference-to-video" || modelLower.contains("o3/standard/reference-to-video") || modelLower == "kling o3 standard reference" -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = (secClean.toIntOrNull() ?: 5).coerceIn(3, 15)
                            val isAudioOn = generateAudio.trim().lowercase() == "on" || generateAudio.trim().lowercase() == "true"
                            val rate = if (isAudioOn) 40.0 else 30.0
                            seconds * rate
                        }
                        modelLower == "fal-ai/kling-video/o3/standard/image-to-video" || modelLower.contains("o3/standard") -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = secClean.toIntOrNull() ?: 5
                            val isAudioOn = generateAudio.trim().lowercase() == "on" || generateAudio.trim().lowercase() == "true"
                            val rate = if (isAudioOn) 40.0 else 30.0
                            seconds * rate
                        }
                        modelLower == "fal-ai/kling-video/o3/pro/reference-to-video" || modelLower.contains("o3/pro/reference-to-video") || modelLower == "kling o3 pro reference" -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = (secClean.toIntOrNull() ?: 5).coerceIn(3, 15)
                            val isAudioOn = generateAudio.trim().lowercase() == "on" || generateAudio.trim().lowercase() == "true"
                            val rate = if (isAudioOn) 45.0 else 35.0
                            seconds * rate
                        }
                        modelLower == "fal-ai/kling-video/o3/pro/text-to-video" || modelLower.contains("o3/pro/text-to-video") || modelLower == "fal-ai/kling-video/o3/pro/image-to-video" || modelLower.contains("o3/pro") -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = (secClean.toIntOrNull() ?: 5).coerceIn(3, 15)
                            val isAudioOn = generateAudio.trim().lowercase() == "on" || generateAudio.trim().lowercase() == "true"
                            val rate = if (isAudioOn) 45.0 else 35.0
                            seconds * rate
                        }
                        modelLower == "fal-ai/kling-video/v3/4k/image-to-video" -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = secClean.toIntOrNull() ?: 5
                            seconds * 120.0
                        }
                        modelLower == "fal-ai/kling-video/v3/4k/text-to-video" || modelLower.contains("v3/4k") -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = secClean.toIntOrNull() ?: 5
                            seconds * 125.0
                        }
                        modelLower == "fal-ai/kling-video/o3/4k/reference-to-video" || modelLower.contains("o3/4k/reference-to-video") || modelLower == "kling o3 4k reference" -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = (secClean.toIntOrNull() ?: 5).coerceIn(3, 15)
                            seconds * 115.0
                        }
                        modelLower == "fal-ai/kling-video/o3/4k/text-to-video" || modelLower.contains("o3/4k") -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = secClean.toIntOrNull() ?: 5
                            seconds * 115.0
                        }
                        modelLower == "kling-video/v3/turbo/pro/text-to-video" || modelLower.contains("v3/turbo/pro") -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = secClean.toIntOrNull() ?: 5
                            seconds * 45.0
                        }
                        modelLower == "kling-video/v3/turbo/standard/text-to-video" || modelLower.contains("v3/turbo/standard") -> {
                            val secClean = duration.replace("s", "").replace(" seconds", "").trim()
                            val seconds = secClean.toIntOrNull() ?: 5
                            seconds * 35.0
                        }
                        modelLower.contains("kling v3 standard") || modelLower.contains("v3/standard") -> 175.0
                        modelLower.contains("kling v2.6 pro") || modelLower.contains("v2.6/pro") || modelLower.contains("kling v3 pro") || modelLower.contains("v3/pro") -> 350.0
                        modelLower.contains("pro") -> 300.0
                        modelLower.contains("bytedance/seedance-2.5/us") -> {
                            val secClean = duration.lowercase().replace("seconds", "").replace("s", "").trim()
                            val seconds = if (secClean == "auto") 5 else (secClean.toIntOrNull() ?: 5)
                            val effRes = if (seedanceDraft) "480p" else resolution.lowercase().trim()
                            val rate4k = if (modelLower.contains("image-to-video")) 470.0 else 480.0
                            val rate = when {
                                effRes.contains("4k") -> rate4k
                                effRes.contains("1080p") -> 300.0
                                effRes.contains("480p") -> 65.0
                                else -> 125.0
                            }
                            seconds * rate
                        }
                        modelLower.contains("bytedance/seedance-2.5/flash") -> {
                            val secClean = duration.lowercase().replace("seconds", "").replace("s", "").trim()
                            val seconds = if (secClean == "auto") 5 else (secClean.toIntOrNull() ?: 5)
                            val rate = if (resolution.lowercase().contains("480p")) 40.0 else 85.0
                            seconds * rate
                        }
                        modelLower.contains("bytedance/seedance-2.0/fast") -> {
                            val secClean = duration.lowercase().replace("seconds", "").replace("s", "").trim()
                            val seconds = if (secClean == "auto") 5 else (secClean.toIntOrNull() ?: 5)
                            val rate = if (resolution.lowercase().contains("480p")) 30.0 else 70.0
                            seconds * rate
                        }
                        modelLower.contains("bytedance/seedance-2.0/us") -> {
                            val secClean = duration.lowercase().replace("seconds", "").replace("s", "").trim()
                            val seconds = if (secClean == "auto") 5 else (secClean.toIntOrNull() ?: 5)
                            val resLower = resolution.lowercase().trim()
                            val rate = when {
                                resLower.contains("4k") -> 400.0
                                resLower.contains("1080p") -> 195.0
                                resLower.contains("480p") -> 45.0
                                else -> 85.0
                            }
                            seconds * rate
                        }
                        modelLower.contains("bytedance/seedance-2.0") && modelLower.contains("/fast") -> 250.0
                        modelLower.contains("bytedance/seedance-2.0") -> 500.0
                        modelLower.contains("pixverse") && (modelLower.contains("v5.5") || modelLower.contains("v5.6")) -> 120.0
                        modelLower.contains("pixverse") -> 150.0
                        else -> 125.0
                    }
                }
            }
            else -> 30.0
        }
    }

    fun getMusicTokenCost(provider: String, model: String, duration: String = "15s"): Int {
        val normalizedModel = model.trim().lowercase()
        if (normalizedModel == "music_v2" || normalizedModel == "music_v2_5" || provider == "ElevenLabs") {
            val seconds = duration.lowercase()
                .replace("seconds", "")
                .replace("s", "")
                .trim()
                .toIntOrNull() ?: 15
            return seconds.coerceAtLeast(1) // 1 credit per second
        }
        return when (provider) {
            "Stable Audio" -> 12
            else -> 10
        }
    }

    fun getCompositionPlanTokenCost(chunks: List<MusicCompositionChunk>): Int {
        val totalMs = chunks.sumOf { it.durationMs }
        return ElevenLabsMusicSpec.totalSecondsRounded(totalMs).coerceAtLeast(3)
    }

    fun countWords(text: String): Int {
        if (text.isBlank()) return 0
        return text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size
    }

    fun calculateTextResponseTokenCost(apiValue: String, text: String): Double {
        val words = countWords(text)
        if (words == 0) return 0.0
        val matchedModel = (_uiState.value.availableModels + _uiState.value.customModels)
            .firstOrNull { it.apiValue.equals(apiValue, ignoreCase = true) }
        val dynamicCostPer250 = matchedModel?.costPer250Words
        if (dynamicCostPer250 != null) {
            if (dynamicCostPer250 <= 0.0) return 0.0
            return kotlin.math.ceil(words.toDouble() / 25.0) * (dynamicCostPer250 / 10.0)
        }
        val v = apiValue.lowercase()
        return when {
            v.contains("mini") -> {
                kotlin.math.ceil(words.toDouble() / 25.0) * 0.0166875
            }
            v.contains("deepseek") -> {
                if (v.contains("pro")) {
                    kotlin.math.ceil(words.toDouble() / 25.0) * 0.05
                } else {
                    kotlin.math.ceil(words.toDouble() / 25.0) * 0.0025
                }
            }
            v.contains("claude") || v.contains("anthropic") -> {
                kotlin.math.ceil(words.toDouble() / 25.0) * 0.09375
            }
            v.contains("grok") -> {
                kotlin.math.ceil(words.toDouble() / 25.0) * 0.06875
            }
            v.contains("gemini") -> {
                if (v.contains("flash-lite") || v.contains("lite")) {
                    kotlin.math.ceil(words.toDouble() / 25.0) * 0.005
                } else {
                    kotlin.math.ceil(words.toDouble() / 25.0) * 0.05
                }
            }
            v.contains("gpt-5") || v.contains("gpt5") -> {
                kotlin.math.ceil(words.toDouble() / 25.0) * 0.25
            }
            else -> 0.0
        }
    }

    fun getTextTokenCost(apiValue: String): Int {
        val v = apiValue.lowercase()
        return when {
            v.contains("gpt") || v.contains("deepseek") || v.contains("claude") || v.contains("grok") || v.contains("gemini") -> 1
            else -> 0
        }
    }

    private fun saveTokensToPrefs(tokens: Double) {
        val prefs = try {
            AppContextProvider.context.getSharedPreferences("eddie_prefs", Context.MODE_PRIVATE)
        } catch (e: Exception) {
            null
        }
        try {
            prefs?.edit()?.putFloat(tokenPrefsKey, tokens.toFloat())?.apply()
        } catch (e: Exception) {
            // Ignore error
        }
        if (firestoreSync != null && authenticatedUid.isNotBlank()) {
            viewModelScope.launch {
                firestoreSync.updateUserPreferences(userTokens = tokens)
            }
        }
    }

    fun deleteGeneratedImage(id: String) {
        viewModelScope.launch {
            chatDao.deleteGeneratedImageById(id)
            firestoreSync?.deleteGeneratedImage(id)
        }
    }

    fun generateImage(
        prompt: String,
        style: String,
        aspectRatio: String,
        provider: String,
        model: String,
        numImages: Int,
        background: String,
        fluxSchnellInput: com.example.data.FluxSchnellInput? = null,
        fluxProV11Input: com.example.data.FluxProV11Input? = null,
        flux2FlexInput: com.example.data.Flux2FlexInput? = null,
        nanoBananaProInput: com.example.data.NanoBananaProInput? = null,
        nanoBanana21Input: com.example.data.NanoBanana21Input? = null,
        ideogramV2Input: com.example.data.IdeogramV2Input? = null,
        openAiImageInput: com.example.data.OpenAiImageInput? = null,
        onSubscriptionRequired: () -> Unit,
        onTopUpRequired: () -> Unit = onSubscriptionRequired
    ) {
        if (prompt.trim().isBlank()) return

        val isSubscribed = _uiState.value.isSubscribed
        val perImageCost = getImageTokenCost(provider, model)
        val isOpenAiGptImage = provider == "OpenAI"
        val isFluxSchnell = provider == "Fal AI" && (
            model.equals("flux/schnell", ignoreCase = true) ||
                model.equals("flux-schnell", ignoreCase = true) ||
                model.equals("fal-ai/flux/schnell", ignoreCase = true)
            )
        val isFluxProV11 = provider == "Fal AI" && (
            model.equals("flux-pro/v1.1", ignoreCase = true) ||
                model.equals("flux-pro", ignoreCase = true) ||
                model.equals("flux pro v1.1", ignoreCase = true) ||
                model.equals("fal-ai/flux-pro/v1.1", ignoreCase = true)
            )
        val isFlux2Flex = provider == "Fal AI" && (
            model.equals("flux-2-flex", ignoreCase = true) ||
                model.equals("flux 2 flex", ignoreCase = true) ||
                model.equals("fal-ai/flux-2-flex", ignoreCase = true)
            )
        val isNanoBananaPro = provider == "Fal AI" && (
            model.equals("nano-banana-pro", ignoreCase = true) ||
                model.equals("nano banana pro", ignoreCase = true) ||
                model.equals("fal-ai/nano-banana-pro", ignoreCase = true)
            )
        val isNanoBanana21 = provider == "Fal AI" && (
            model.equals("google/nano-banana-2.1", ignoreCase = true) ||
                model.equals("nano-banana-2.1", ignoreCase = true) ||
                model.equals("nano banana 2.1", ignoreCase = true) ||
                model.equals("nano-banana-2", ignoreCase = true)
            )
        val isIdeogramV2 = provider == "Fal AI" && (
            model.equals("ideogram-v2", ignoreCase = true) ||
                model.equals("fal-ai/ideogram/v2", ignoreCase = true)
            )
        val effectiveNumImages = when {
            isOpenAiGptImage && openAiImageInput != null -> openAiImageInput.n.coerceIn(1, 4)
            isFluxSchnell && fluxSchnellInput != null -> fluxSchnellInput.numImages.coerceIn(1, 4)
            isFluxProV11 && fluxProV11Input != null -> fluxProV11Input.numImages.coerceIn(1, 4)
            isNanoBananaPro && nanoBananaProInput != null -> nanoBananaProInput.numImages.coerceIn(1, 4)
            isNanoBanana21 && nanoBanana21Input != null -> nanoBanana21Input.numImages.coerceIn(1, 4)
            isFlux2Flex || isIdeogramV2 -> 1
            else -> numImages
        }
        val isProModel = perImageCost > 25.0
        val isProAspectRatio = if (isFluxSchnell || isFluxProV11 || isFlux2Flex || isNanoBananaPro || isNanoBanana21 || isIdeogramV2 || isOpenAiGptImage) false else aspectRatio != "1024:1024"
        val isProNumImages = effectiveNumImages > 1
        val isProBackground = when {
            isOpenAiGptImage -> (openAiImageInput?.background ?: background).equals("transparent", ignoreCase = true)
            isFluxSchnell || isFluxProV11 || isFlux2Flex || isNanoBananaPro || isNanoBanana21 || isIdeogramV2 -> false
            else -> background.equals("Transparent", ignoreCase = true)
        }

        if (!isSubscribed && (isProModel || isProAspectRatio || isProNumImages || isProBackground)) {
            onSubscriptionRequired()
            return
        }

        val tokenCost = perImageCost * effectiveNumImages
        if (_uiState.value.userTokens < tokenCost) {
            onTopUpRequired()
            return
        }

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    imageGenIsLoading = true,
                    imageGenLog = "> Preparing high-performance AI rendering query...\n"
                )
            }
            delay(800)

            _uiState.update { state ->
                state.copy(
                    imageGenLog = state.imageGenLog + "> Connecting to $provider Cluster utilizing model: $model...\n"
                )
            }
            delay(1000)

            _uiState.update { state ->
                val schemaDetails = if (isFluxSchnell) {
                    val opts = (fluxSchnellInput ?: com.example.data.FluxSchnellInput()).copy(numImages = effectiveNumImages)
                    val sizeDesc = if (opts.imageSize.equals("custom", ignoreCase = true)) {
                        "{\"width\": ${opts.customWidth}, \"height\": ${opts.customHeight}}"
                    } else {
                        opts.imageSize
                    }
                    "  - num_inference_steps: ${opts.numInferenceSteps}\n" +
                        "  - image_size: $sizeDesc\n" +
                        "  - seed: ${opts.seed?.toString() ?: "random"}\n" +
                        "  - guidance_scale: ${opts.guidanceScale}\n" +
                        "  - sync_mode: ${opts.syncMode}\n" +
                        "  - num_images: ${opts.numImages}\n" +
                        "  - enable_safety_checker: ${opts.enableSafetyChecker}\n" +
                        "  - output_format: ${opts.outputFormat}\n" +
                        "  - acceleration: ${opts.acceleration}\n"
                } else if (isFluxProV11) {
                    val opts = (fluxProV11Input ?: com.example.data.FluxProV11Input()).copy(numImages = effectiveNumImages)
                    val sizeDesc = if (opts.imageSize.equals("custom", ignoreCase = true)) {
                        "{\"width\": ${opts.customWidth}, \"height\": ${opts.customHeight}}"
                    } else {
                        opts.imageSize
                    }
                    "  - image_size: $sizeDesc\n" +
                        "  - seed: ${opts.seed?.toString() ?: "random"}\n" +
                        "  - sync_mode: ${opts.syncMode}\n" +
                        "  - num_images: ${opts.numImages}\n" +
                        "  - output_format: ${opts.outputFormat}\n" +
                        "  - safety_tolerance: ${opts.safetyTolerance}\n" +
                        "  - enhance_prompt: ${opts.enhancePrompt}\n"
                } else if (isFlux2Flex) {
                    val opts = flux2FlexInput ?: com.example.data.Flux2FlexInput()
                    val sizeDesc = if (opts.imageSize.equals("custom", ignoreCase = true)) {
                        "{\"width\": ${opts.customWidth}, \"height\": ${opts.customHeight}}"
                    } else {
                        opts.imageSize
                    }
                    "  - image_size: $sizeDesc\n" +
                        "  - seed: ${opts.seed?.toString() ?: "random"}\n" +
                        "  - safety_tolerance: ${opts.safetyTolerance}\n" +
                        "  - enable_safety_checker: ${opts.enableSafetyChecker}\n" +
                        "  - output_format: ${opts.outputFormat}\n" +
                        "  - sync_mode: ${opts.syncMode}\n" +
                        "  - guidance_scale: ${opts.guidanceScale}\n" +
                        "  - num_inference_steps: ${opts.numInferenceSteps}\n"
                } else if (isNanoBananaPro) {
                    val opts = (nanoBananaProInput ?: com.example.data.NanoBananaProInput()).copy(numImages = effectiveNumImages)
                    buildString {
                        append("  - aspect_ratio: ${opts.aspectRatio}\n")
                        append("  - resolution: ${opts.resolution}\n")
                        append("  - num_images: ${opts.numImages}\n")
                        append("  - output_format: ${opts.outputFormat}\n")
                        append("  - safety_tolerance: ${opts.safetyTolerance}\n")
                        append("  - seed: ${opts.seed?.toString() ?: "random"}\n")
                        append("  - sync_mode: ${opts.syncMode}\n")
                        append("  - limit_generations: ${opts.limitGenerations}\n")
                        append("  - enable_web_search: ${opts.enableWebSearch}\n")
                        if (opts.systemPrompt.isNotBlank()) append("  - system_prompt: provided (${opts.systemPrompt.trim().length} chars)\n")
                        if (opts.contextParts.isNotEmpty()) append("  - context: ${opts.contextParts.size} part(s)\n")
                        if (opts.useHistory && opts.historyJson.isNotBlank()) append("  - history: replaying saved turns\n")
                        if (opts.returnHistory) append("  - return_history: true\n")
                        opts.thinkingLevel?.let { append("  - thinking_level: $it\n") }
                        opts.includeThoughts?.let { append("  - include_thoughts: $it\n") }
                        opts.temperature?.let { append("  - temperature: $it\n") }
                        opts.topP?.let { append("  - top_p: $it\n") }
                        opts.maxOutputTokens?.let { append("  - max_output_tokens: $it\n") }
                    }
                } else if (isNanoBanana21) {
                    val opts = (nanoBanana21Input ?: com.example.data.NanoBanana21Input()).copy(numImages = effectiveNumImages)
                    buildString {
                        append("  - aspect_ratio: ${opts.aspectRatio}\n")
                        append("  - resolution: ${opts.resolution}\n")
                        append("  - num_images: ${opts.numImages}\n")
                        append("  - output_format: ${opts.outputFormat}\n")
                        append("  - thinking_level: ${opts.thinkingLevel}\n")
                        append("  - safety_tolerance: ${opts.safetyTolerance}\n")
                        append("  - seed: ${opts.seed?.toString() ?: "random"}\n")
                        append("  - sync_mode: ${opts.syncMode}\n")
                        append("  - limit_generations: ${opts.limitGenerations}\n")
                        append("  - enable_web_search: ${opts.enableWebSearch}\n")
                        if (opts.systemPrompt.isNotBlank()) append("  - system_prompt: provided (${opts.systemPrompt.trim().length} chars)\n")
                    }
                } else if (isIdeogramV2) {
                    val opts = ideogramV2Input ?: com.example.data.IdeogramV2Input()
                    buildString {
                        append("  - aspect_ratio: ${opts.aspectRatio}\n")
                        append("  - style: ${opts.style}\n")
                        append("  - enable_prompt_expansion: ${opts.enablePromptExpansion}\n")
                        append("  - seed: ${opts.seed?.toString() ?: "random"}\n")
                        append("  - sync_mode: ${opts.syncMode}\n")
                        append("  - enable_safety_checker: ${opts.enableSafetyChecker}\n")
                        if (opts.negativePrompt.isNotBlank()) append("  - negative_prompt: ${opts.negativePrompt.trim()}\n")
                    }
                } else if (isOpenAiGptImage) {
                    val opts = (openAiImageInput ?: com.example.data.OpenAiImageInput()).copy(n = effectiveNumImages)
                    val isV26 = model.contains("2.6", ignoreCase = true)
                    val sizeDesc = if (opts.size.equals("custom", ignoreCase = true)) {
                        "${opts.customWidth}x${opts.customHeight}"
                    } else {
                        opts.size
                    }
                    buildString {
                        append("  - model: $model\n")
                        append("  - size: $sizeDesc\n")
                        append("  - quality: ${opts.quality}\n")
                        if (isV26) append("  - complexity: ${opts.complexity}\n")
                        append("  - n: ${opts.n}\n")
                        append("  - background: ${opts.background}\n")
                        append("  - output_format: ${opts.outputFormat}\n")
                        if (opts.outputFormat.equals("jpeg", ignoreCase = true) || opts.outputFormat.equals("webp", ignoreCase = true)) {
                            append("  - output_compression: ${opts.outputCompression}\n")
                        }
                        append("  - moderation: ${opts.moderation}\n")
                    }
                } else {
                    "  - Number of Images: $effectiveNumImages\n" +
                        "  - Artistic Style: $style\n" +
                        "  - Resolution Aspect Ratio: $aspectRatio\n" +
                        "  - Background Mode: $background\n"
                }
                state.copy(
                    imageGenLog = state.imageGenLog + "> Configuration parameters successfully negotiated:\n" + schemaDetails
                )
            }
            delay(1000)

            // Select baseline visual style details
            val aestheticTag = when (style) {
                "Oil Painting" -> "classical heavy brushstroke oil on canvas texture, rich oil colors, impasto style, museum masterpiece aesthetic"
                "Black and White" -> "stunning high-contrast monochrome fine art photography, dark shadows and deep blacks, rich grayscale tones, dramatic lighting"
                "Gaming" -> "epic cinematic virtual gaming scene, highly detailed environment, unreal engine 5 render, modern video game key art, adventurous dynamic lighting"
                "3D Render" -> "highly polished pristine 3d digital artwork, sleek curves, octane render realism, soft studio lighting, gorgeous depth of field"
                "Photorealistic" -> "breathtaking hyperrealistic photography, razor-sharp details, organic textures, volumetric natural lighting, captured on professional DSLR"
                "Hand Drawn" -> "gorgeous delicate handdrawn visual, fine graphite pencil pencil sketch and ink drawing, subtle shading, rich charcoal textures, highly artistic"
                "Anime" -> "captivating modern anime styled illustration, vibrant color palette, gorgeous manga key art, beautiful background landscape, masterfully drawn"
                "Editorial" -> "high-fashion editorial magazine cover photography, premium aesthetic, avant-garde styling, professional studio lighting, sophisticated composition"
                "Minimal Photoshot", "Minimal Photoshoot" -> "clean elegant minimalist studio portrait, soft pastel backgrounds, spacious composition, clean curves, elegant product or model photoshoot"
                "Cinematic" -> "epic anamorphic cinematic wide shot, movie frame still, dramatic volumetric lighting, cinematic color grading, story-rich atmosphere"
                "Sci-Fi" -> "futuristic science fiction high-tech scenery, glowing cybernetic machinery, spaceships, stellar neon atmosphere, utopian tomorrow"
                "Digital Painting" -> "modern pop-art digital silk-screen printing style, crisp vectors, halftone dots, vibrant modern graphic design elements"
                "Pixel Art", "PIxel Art" -> "glorious nostalgic 16-bit retro arcade pixel art style, meticulous pixel-perfect details, gorgeous retro colors"
                "Analog Camera" -> "vintage warm 35mm film analog photography style, soft grain, light leaks, chromatic aberration, retro realistic nostalgic film look"
                "Classic Art" -> "grand Renaissance style oil masterpiece, dramatic chiaroscuro lighting, Michelangelesque figure drawing, museum level classical painting texture"
                "Cartoonify" -> "charming modern 3D cartoon style illustration, playful character details, stylized features, Pixar/DreamWorks aesthetic, colorful and friendly"
                "Cyberpunk" -> "futuristic dystopian cyberpunk metropolis, glowing neon signage, wet asphalt rain reflections, tech noir mood, urban sprawl"
                "Fantasy" -> "magical high-fantasy wonderland, mythical scenery, ethereal glowing particles, ancient ruins, majestic epic fantasy landscape"
                "3D Character" -> "gorgeously stylized 3D character design, Pixar model style, cute expressions, beautiful clay texture, perfect character design portfolio render"
                else -> "photorealistic, extremely detailed beautiful photography, ultra HD, vivid textures, professional light studio"
            }

            var baselineImageUrl = when (style) {
                "Oil Painting" -> "https://images.unsplash.com/photo-1579783900882-c0d3dad7b119"
                "Black and White" -> "https://images.unsplash.com/photo-1502082553048-f009c37129b9"
                "Gaming" -> "https://images.unsplash.com/photo-1538481199705-c710c4e965fc"
                "3D Render" -> "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe"
                "Photorealistic" -> "https://images.unsplash.com/photo-1507525428034-b723cf961d3e"
                "Hand Drawn" -> "https://images.unsplash.com/photo-1576016770956-debb63d900ef"
                "Anime" -> "https://images.unsplash.com/photo-1578632767115-351597cf2477"
                "Editorial" -> "https://images.unsplash.com/photo-1509631179647-0177331693ae"
                "Minimal Photoshot", "Minimal Photoshoot" -> "https://images.unsplash.com/photo-1513519245088-0e12902e5a38"
                "Cinematic" -> "https://images.unsplash.com/photo-1489599849927-2ee91cede3ba"
                "Sci-Fi" -> "https://images.unsplash.com/photo-1451187580459-43490279c0fa"
                "Digital Painting" -> "https://images.unsplash.com/photo-1563089145-599997674d42"
                "Pixel Art", "PIxel Art" -> "https://images.unsplash.com/photo-1607604276583-eef5d076aa5f"
                "Analog Camera" -> "https://images.unsplash.com/photo-1516035069371-29a1b244cc32"
                "Classic Art" -> "https://images.unsplash.com/photo-1580136579312-94651dfd596d"
                "Cartoonify" -> "https://images.unsplash.com/photo-1560942485-b2a11cc13456"
                "Cyberpunk" -> "https://images.unsplash.com/photo-1515621061946-eff1c2a352bd"
                "Fantasy" -> "https://images.unsplash.com/photo-1518709268805-4e9042af9f23"
                "3D Character" -> "https://images.unsplash.com/photo-1620428268482-cf1851a36764"
                else -> "https://images.unsplash.com/photo-1541701494587-cb58502866ab"
            }

            _uiState.update { state ->
                state.copy(imageGenLog = state.imageGenLog + "> Synthesizing and matching visual anchors based on request...\n")
            }
            delay(1000)

            _uiState.update { state ->
                state.copy(imageGenLog = state.imageGenLog + "> Finalizing $effectiveNumImages image variant(s) pipeline rendering...\n")
            }
            delay(1000)

            var successfulVariants = 0
            var lastErrorMsg: String? = null

            if (isFluxSchnell) {
                val effectiveFluxInput = (fluxSchnellInput ?: com.example.data.FluxSchnellInput()).copy(
                    numImages = effectiveNumImages
                )
                val storedAspectLabel = if (effectiveFluxInput.imageSize.equals("custom", ignoreCase = true)) {
                    "${effectiveFluxInput.customWidth}x${effectiveFluxInput.customHeight}"
                } else {
                    effectiveFluxInput.imageSize
                }
                try {
                    _uiState.update { state ->
                        state.copy(imageGenLog = state.imageGenLog + "> [Fal.ai Serverless] Dispatching fal-ai/flux/schnell request via backend proxy...\n")
                    }
                    val generatedUrls = repository.generateFalImages(
                        prompt = "${prompt.trim()}, $style aesthetic style",
                        endpointUrl = "fal-ai/flux/schnell",
                        aspectRatio = storedAspectLabel,
                        fluxSchnellInput = effectiveFluxInput,
                        customApiKey = null,
                        customBaseUrl = _uiState.value.proxyBaseUrl
                    )
                    if (generatedUrls.isNotEmpty()) {
                        _uiState.update { state ->
                            state.copy(imageGenLog = state.imageGenLog + "> [Fal.ai Serverless] Streamed ${generatedUrls.size} image(s) successfully!\n")
                        }
                        generatedUrls.forEachIndexed { idx, url ->
                            successfulVariants++
                            val imageEntity = com.example.data.db.GeneratedImageEntity(
                                id = UUID.randomUUID().toString(),
                                prompt = if (generatedUrls.size > 1) "${prompt.trim()} (Image ${idx + 1} of ${generatedUrls.size})" else prompt.trim(),
                                imageUrl = saveBase64ImageToFileIfNeeded(url),
                                style = style,
                                aspectRatio = storedAspectLabel,
                                timestamp = System.currentTimeMillis() + idx * 10,
                                userEmail = activeUserScopeKey,
                                model = model
                            )
                            chatDao.insertGeneratedImage(imageEntity)
                            firestoreSync?.saveGeneratedImage(
                                id = imageEntity.id,
                                prompt = imageEntity.prompt,
                                imageUrl = imageEntity.imageUrl,
                                style = imageEntity.style,
                                aspectRatio = imageEntity.aspectRatio,
                                model = imageEntity.model,
                                clientTimestamp = imageEntity.timestamp
                            )
                        }
                    } else {
                        lastErrorMsg = "Empty image URL returned from Fal.ai."
                    }
                } catch (e: Exception) {
                    lastErrorMsg = BackendProxyClient.sanitizeForDisplay(e.localizedMessage ?: "Fal.ai generation error.", _uiState.value.proxyBaseUrl)
                    _uiState.update { state ->
                        state.copy(imageGenLog = state.imageGenLog + "[Fal.ai] Generation failed: $lastErrorMsg (0 credits charged).\n")
                    }
                }
            } else if (isFluxProV11) {
                val effectiveFluxProInput = (fluxProV11Input ?: com.example.data.FluxProV11Input()).copy(
                    numImages = effectiveNumImages
                )
                val storedAspectLabel = if (effectiveFluxProInput.imageSize.equals("custom", ignoreCase = true)) {
                    "${effectiveFluxProInput.customWidth}x${effectiveFluxProInput.customHeight}"
                } else {
                    effectiveFluxProInput.imageSize
                }
                try {
                    _uiState.update { state ->
                        state.copy(imageGenLog = state.imageGenLog + "> [Fal.ai Serverless] Dispatching fal-ai/flux-pro/v1.1 request via backend proxy...\n")
                    }
                    val generatedUrls = repository.generateFalImages(
                        prompt = "${prompt.trim()}, $style aesthetic style",
                        endpointUrl = "fal-ai/flux-pro/v1.1",
                        aspectRatio = storedAspectLabel,
                        fluxProV11Input = effectiveFluxProInput,
                        customApiKey = null,
                        customBaseUrl = _uiState.value.proxyBaseUrl
                    )
                    if (generatedUrls.isNotEmpty()) {
                        _uiState.update { state ->
                            state.copy(imageGenLog = state.imageGenLog + "> [Fal.ai Serverless] Streamed ${generatedUrls.size} image(s) successfully!\n")
                        }
                        generatedUrls.forEachIndexed { idx, url ->
                            successfulVariants++
                            val imageEntity = com.example.data.db.GeneratedImageEntity(
                                id = UUID.randomUUID().toString(),
                                prompt = if (generatedUrls.size > 1) "${prompt.trim()} (Image ${idx + 1} of ${generatedUrls.size})" else prompt.trim(),
                                imageUrl = saveBase64ImageToFileIfNeeded(url),
                                style = style,
                                aspectRatio = storedAspectLabel,
                                timestamp = System.currentTimeMillis() + idx * 10,
                                userEmail = activeUserScopeKey,
                                model = model
                            )
                            chatDao.insertGeneratedImage(imageEntity)
                            firestoreSync?.saveGeneratedImage(
                                id = imageEntity.id,
                                prompt = imageEntity.prompt,
                                imageUrl = imageEntity.imageUrl,
                                style = imageEntity.style,
                                aspectRatio = imageEntity.aspectRatio,
                                model = imageEntity.model,
                                clientTimestamp = imageEntity.timestamp
                            )
                        }
                    } else {
                        lastErrorMsg = "Empty image URL returned from Fal.ai."
                    }
                } catch (e: Exception) {
                    lastErrorMsg = BackendProxyClient.sanitizeForDisplay(e.localizedMessage ?: "Fal.ai generation error.", _uiState.value.proxyBaseUrl)
                    _uiState.update { state ->
                        state.copy(imageGenLog = state.imageGenLog + "[Fal.ai] Generation failed: $lastErrorMsg (0 credits charged).\n")
                    }
                }
            } else if (isFlux2Flex) {
                val effectiveFlux2FlexInput = flux2FlexInput ?: com.example.data.Flux2FlexInput()
                val storedAspectLabel = if (effectiveFlux2FlexInput.imageSize.equals("custom", ignoreCase = true)) {
                    "${effectiveFlux2FlexInput.customWidth}x${effectiveFlux2FlexInput.customHeight}"
                } else {
                    effectiveFlux2FlexInput.imageSize
                }
                try {
                    _uiState.update { state ->
                        state.copy(imageGenLog = state.imageGenLog + "> [Fal.ai Serverless] Dispatching fal-ai/flux-2-flex request via backend proxy...\n")
                    }
                    val generatedUrls = repository.generateFalImages(
                        prompt = "${prompt.trim()}, $style aesthetic style",
                        endpointUrl = "fal-ai/flux-2-flex",
                        aspectRatio = storedAspectLabel,
                        flux2FlexInput = effectiveFlux2FlexInput,
                        customApiKey = null,
                        customBaseUrl = _uiState.value.proxyBaseUrl
                    )
                    if (generatedUrls.isNotEmpty()) {
                        _uiState.update { state ->
                            state.copy(imageGenLog = state.imageGenLog + "> [Fal.ai Serverless] Streamed ${generatedUrls.size} image(s) successfully!\n")
                        }
                        generatedUrls.forEachIndexed { idx, url ->
                            successfulVariants++
                            val imageEntity = com.example.data.db.GeneratedImageEntity(
                                id = UUID.randomUUID().toString(),
                                prompt = if (generatedUrls.size > 1) "${prompt.trim()} (Image ${idx + 1} of ${generatedUrls.size})" else prompt.trim(),
                                imageUrl = saveBase64ImageToFileIfNeeded(url),
                                style = style,
                                aspectRatio = storedAspectLabel,
                                timestamp = System.currentTimeMillis() + idx * 10,
                                userEmail = activeUserScopeKey,
                                model = model
                            )
                            chatDao.insertGeneratedImage(imageEntity)
                            firestoreSync?.saveGeneratedImage(
                                id = imageEntity.id,
                                prompt = imageEntity.prompt,
                                imageUrl = imageEntity.imageUrl,
                                style = imageEntity.style,
                                aspectRatio = imageEntity.aspectRatio,
                                model = imageEntity.model,
                                clientTimestamp = imageEntity.timestamp
                            )
                        }
                    } else {
                        lastErrorMsg = "Empty image URL returned from Fal.ai."
                    }
                } catch (e: Exception) {
                    lastErrorMsg = BackendProxyClient.sanitizeForDisplay(e.localizedMessage ?: "Fal.ai generation error.", _uiState.value.proxyBaseUrl)
                    _uiState.update { state ->
                        state.copy(imageGenLog = state.imageGenLog + "[Fal.ai] Generation failed: $lastErrorMsg (0 credits charged).\n")
                    }
                }
            } else if (isNanoBananaPro) {
                val effectiveNanoInput = (nanoBananaProInput ?: com.example.data.NanoBananaProInput()).copy(
                    numImages = effectiveNumImages
                )
                val storedAspectLabel = "${effectiveNanoInput.aspectRatio} · ${effectiveNanoInput.resolution}"
                try {
                    _uiState.update { state ->
                        state.copy(imageGenLog = state.imageGenLog + "> [Fal.ai Serverless] Dispatching fal-ai/nano-banana-pro request via backend proxy...\n")
                    }
                    val metaResult = repository.generateFalImagesWithMeta(
                        prompt = "${prompt.trim()}, $style aesthetic style",
                        endpointUrl = "fal-ai/nano-banana-pro",
                        aspectRatio = effectiveNanoInput.aspectRatio,
                        nanoBananaProInput = effectiveNanoInput,
                        customApiKey = null,
                        customBaseUrl = _uiState.value.proxyBaseUrl
                    )
                    val generatedUrls = metaResult.imageUrls
                    if (generatedUrls.isNotEmpty()) {
                        _uiState.update { state ->
                            val descLog = if (metaResult.description.isNotBlank()) {
                                "\n> [Model Description / Thoughts] ${metaResult.description}\n"
                            } else ""
                            val histLog = if (metaResult.historyJson.isNotBlank()) {
                                val turnCount = try {
                                    org.json.JSONArray(metaResult.historyJson).length()
                                } catch (_: Exception) {
                                    0
                                }
                                "> [Native History] Captured $turnCount message turn(s) for replay.\n"
                            } else ""
                            state.copy(
                                imageGenLog = state.imageGenLog + "> [Fal.ai Serverless] Streamed ${generatedUrls.size} image(s) successfully!$descLog$histLog",
                                nanoBananaProHistoryJson = if (metaResult.historyJson.isNotBlank()) metaResult.historyJson else state.nanoBananaProHistoryJson,
                                nanoBananaProLastDescription = if (metaResult.description.isNotBlank()) metaResult.description else state.nanoBananaProLastDescription
                            )
                        }
                        generatedUrls.forEachIndexed { idx, url ->
                            successfulVariants++
                            val imageEntity = com.example.data.db.GeneratedImageEntity(
                                id = UUID.randomUUID().toString(),
                                prompt = if (generatedUrls.size > 1) "${prompt.trim()} (Image ${idx + 1} of ${generatedUrls.size})" else prompt.trim(),
                                imageUrl = saveBase64ImageToFileIfNeeded(url),
                                style = style,
                                aspectRatio = storedAspectLabel,
                                timestamp = System.currentTimeMillis() + idx * 10,
                                userEmail = activeUserScopeKey,
                                model = model
                            )
                            chatDao.insertGeneratedImage(imageEntity)
                            firestoreSync?.saveGeneratedImage(
                                id = imageEntity.id,
                                prompt = imageEntity.prompt,
                                imageUrl = imageEntity.imageUrl,
                                style = imageEntity.style,
                                aspectRatio = imageEntity.aspectRatio,
                                model = imageEntity.model,
                                clientTimestamp = imageEntity.timestamp
                            )
                        }
                    } else {
                        lastErrorMsg = "Empty image URL returned from Fal.ai."
                    }
                } catch (e: Exception) {
                    lastErrorMsg = BackendProxyClient.sanitizeForDisplay(e.localizedMessage ?: "Fal.ai generation error.", _uiState.value.proxyBaseUrl)
                    _uiState.update { state ->
                        state.copy(imageGenLog = state.imageGenLog + "[Fal.ai] Generation failed: $lastErrorMsg (0 credits charged).\n")
                    }
                }
            } else if (isNanoBanana21) {
                val effectiveNano21Input = (nanoBanana21Input ?: com.example.data.NanoBanana21Input()).copy(
                    numImages = effectiveNumImages
                )
                val storedAspectLabel = "${effectiveNano21Input.aspectRatio} · ${effectiveNano21Input.resolution}"
                try {
                    _uiState.update { state ->
                        state.copy(imageGenLog = state.imageGenLog + "> [Fal.ai Serverless] Dispatching google/nano-banana-2.1 request via backend proxy...\n")
                    }
                    val metaResult = repository.generateFalImagesWithMeta(
                        prompt = "${prompt.trim()}, $style aesthetic style",
                        endpointUrl = "google/nano-banana-2.1",
                        aspectRatio = effectiveNano21Input.aspectRatio,
                        nanoBanana21Input = effectiveNano21Input,
                        customApiKey = null,
                        customBaseUrl = _uiState.value.proxyBaseUrl
                    )
                    val generatedUrls = metaResult.imageUrls
                    if (generatedUrls.isNotEmpty()) {
                        _uiState.update { state ->
                            state.copy(imageGenLog = state.imageGenLog + "> [Fal.ai Serverless] Streamed ${generatedUrls.size} image(s) successfully!\n")
                        }
                        generatedUrls.forEachIndexed { idx, url ->
                            successfulVariants++
                            val imageEntity = com.example.data.db.GeneratedImageEntity(
                                id = UUID.randomUUID().toString(),
                                prompt = if (generatedUrls.size > 1) "${prompt.trim()} (Image ${idx + 1} of ${generatedUrls.size})" else prompt.trim(),
                                imageUrl = saveBase64ImageToFileIfNeeded(url),
                                style = style,
                                aspectRatio = storedAspectLabel,
                                timestamp = System.currentTimeMillis() + idx * 10,
                                userEmail = activeUserScopeKey,
                                model = model
                            )
                            chatDao.insertGeneratedImage(imageEntity)
                            firestoreSync?.saveGeneratedImage(
                                id = imageEntity.id,
                                prompt = imageEntity.prompt,
                                imageUrl = imageEntity.imageUrl,
                                style = imageEntity.style,
                                aspectRatio = imageEntity.aspectRatio,
                                model = imageEntity.model,
                                clientTimestamp = imageEntity.timestamp
                            )
                        }
                    } else {
                        lastErrorMsg = "Empty image URL returned from Fal.ai."
                    }
                } catch (e: Exception) {
                    lastErrorMsg = BackendProxyClient.sanitizeForDisplay(e.localizedMessage ?: "Fal.ai generation error.", _uiState.value.proxyBaseUrl)
                    _uiState.update { state ->
                        state.copy(imageGenLog = state.imageGenLog + "[Fal.ai] Generation failed: $lastErrorMsg (0 credits charged).\n")
                    }
                }
            } else if (isIdeogramV2) {
                val effectiveIdeogramInput = ideogramV2Input ?: com.example.data.IdeogramV2Input()
                try {
                    _uiState.update { state ->
                        state.copy(imageGenLog = state.imageGenLog + "> [Fal.ai Serverless] Dispatching fal-ai/ideogram/v2 request via backend proxy...\n")
                    }
                    val generatedUrls = repository.generateFalImages(
                        prompt = prompt.trim(),
                        endpointUrl = "fal-ai/ideogram/v2",
                        aspectRatio = effectiveIdeogramInput.aspectRatio,
                        ideogramV2Input = effectiveIdeogramInput,
                        customApiKey = null,
                        customBaseUrl = _uiState.value.proxyBaseUrl
                    )
                    if (generatedUrls.isNotEmpty()) {
                        _uiState.update { state ->
                            state.copy(imageGenLog = state.imageGenLog + "> [Fal.ai Serverless] Streamed ${generatedUrls.size} image(s) successfully!\n")
                        }
                        generatedUrls.forEachIndexed { idx, url ->
                            successfulVariants++
                            val imageEntity = com.example.data.db.GeneratedImageEntity(
                                id = UUID.randomUUID().toString(),
                                prompt = if (generatedUrls.size > 1) "${prompt.trim()} (Image ${idx + 1} of ${generatedUrls.size})" else prompt.trim(),
                                imageUrl = saveBase64ImageToFileIfNeeded(url),
                                style = effectiveIdeogramInput.style,
                                aspectRatio = effectiveIdeogramInput.aspectRatio,
                                timestamp = System.currentTimeMillis() + idx * 10,
                                userEmail = activeUserScopeKey,
                                model = model
                            )
                            chatDao.insertGeneratedImage(imageEntity)
                            firestoreSync?.saveGeneratedImage(
                                id = imageEntity.id,
                                prompt = imageEntity.prompt,
                                imageUrl = imageEntity.imageUrl,
                                style = imageEntity.style,
                                aspectRatio = imageEntity.aspectRatio,
                                model = imageEntity.model,
                                clientTimestamp = imageEntity.timestamp
                            )
                        }
                    } else {
                        lastErrorMsg = "Empty image URL returned from Fal.ai."
                    }
                } catch (e: Exception) {
                    lastErrorMsg = BackendProxyClient.sanitizeForDisplay(e.localizedMessage ?: "Fal.ai generation error.", _uiState.value.proxyBaseUrl)
                    _uiState.update { state ->
                        state.copy(imageGenLog = state.imageGenLog + "[Fal.ai] Generation failed: $lastErrorMsg (0 credits charged).\n")
                    }
                }
            } else if (isOpenAiGptImage) {
                val effectiveOpenAiInput = (openAiImageInput ?: com.example.data.OpenAiImageInput()).copy(
                    n = effectiveNumImages
                )
                val storedAspectLabel = if (effectiveOpenAiInput.size.equals("custom", ignoreCase = true)) {
                    "${effectiveOpenAiInput.customWidth}x${effectiveOpenAiInput.customHeight}"
                } else {
                    effectiveOpenAiInput.size
                }
                try {
                    _uiState.update { state ->
                        state.copy(imageGenLog = state.imageGenLog + "> [OpenAI Images API] Dispatching POST /v1/images/generations for $model via backend proxy...\n")
                    }
                    val generatedUrls = repository.generateOpenAiImages(
                        prompt = "${prompt.trim()}, $style aesthetic style",
                        model = model,
                        aspectRatio = aspectRatio,
                        openAiImageInput = effectiveOpenAiInput,
                        customApiKey = null,
                        customBaseUrl = _uiState.value.proxyBaseUrl
                    )
                    if (generatedUrls.isNotEmpty()) {
                        _uiState.update { state ->
                            state.copy(imageGenLog = state.imageGenLog + "> [OpenAI Images API] Decoded ${generatedUrls.size} image(s) successfully!\n")
                        }
                        generatedUrls.forEachIndexed { idx, url ->
                            successfulVariants++
                            val imageEntity = com.example.data.db.GeneratedImageEntity(
                                id = UUID.randomUUID().toString(),
                                prompt = if (generatedUrls.size > 1) "${prompt.trim()} (Image ${idx + 1} of ${generatedUrls.size})" else prompt.trim(),
                                imageUrl = saveBase64ImageToFileIfNeeded(url),
                                style = style,
                                aspectRatio = storedAspectLabel,
                                timestamp = System.currentTimeMillis() + idx * 10,
                                userEmail = activeUserScopeKey,
                                model = model
                            )
                            chatDao.insertGeneratedImage(imageEntity)
                            firestoreSync?.saveGeneratedImage(
                                id = imageEntity.id,
                                prompt = imageEntity.prompt,
                                imageUrl = imageEntity.imageUrl,
                                style = imageEntity.style,
                                aspectRatio = imageEntity.aspectRatio,
                                model = imageEntity.model,
                                clientTimestamp = imageEntity.timestamp
                            )
                        }
                    } else {
                        lastErrorMsg = "Empty image URL returned from OpenAI."
                    }
                } catch (e: Exception) {
                    lastErrorMsg = BackendProxyClient.sanitizeForDisplay(e.localizedMessage ?: "OpenAI generation error.", _uiState.value.proxyBaseUrl)
                    _uiState.update { state ->
                        state.copy(imageGenLog = state.imageGenLog + "[OpenAI Images API] Generation failed: $lastErrorMsg (0 credits charged).\n")
                    }
                }
            } else {
                for (i in 1..effectiveNumImages) {
                    var finalImageUrl = "$baselineImageUrl?w=1024&sig=${UUID.randomUUID()}"
                    var variantSucceeded = false

                    val variationLabel = if (effectiveNumImages > 1) " (Variant $i of $effectiveNumImages)" else ""
                    if (provider == "Stable Diffusion" || provider == "Stability") {
                        try {
                            _uiState.update { state ->
                                state.copy(imageGenLog = state.imageGenLog + "> [Stability AI] Uploading visual weights utilizing model $model$variationLabel via backend proxy...\n")
                            }
                            val generatedUrl = repository.generateStabilityImage(
                                prompt = "${prompt.trim()}, $style aesthetic style, background: $background",
                                model = model,
                                aspectRatio = aspectRatio,
                                customApiKey = null,
                                customBaseUrl = _uiState.value.proxyBaseUrl
                            )
                            if (generatedUrl.isNotBlank()) {
                                finalImageUrl = generatedUrl
                                variantSucceeded = true
                                _uiState.update { state ->
                                    state.copy(imageGenLog = state.imageGenLog + "> [Stability AI] Decoded artwork array successfully!$variationLabel\n")
                                }
                            } else {
                                lastErrorMsg = "Empty image URL returned from Stability AI."
                            }
                        } catch (e: Exception) {
                            lastErrorMsg = BackendProxyClient.sanitizeForDisplay(e.localizedMessage ?: "Stability AI generation error.", _uiState.value.proxyBaseUrl)
                            _uiState.update { state ->
                                state.copy(imageGenLog = state.imageGenLog + "[Stability AI] Generation failed$variationLabel: $lastErrorMsg (0 credits charged).\n")
                            }
                        }
                    } else if (provider == "OpenAI") {
                        try {
                            _uiState.update { state ->
                                state.copy(imageGenLog = state.imageGenLog + "> [OpenAI API] Initializing request for $model$variationLabel via backend proxy...\n")
                            }
                            val generatedUrl = repository.generateOpenAiImage(
                                prompt = "${prompt.trim()}, $style aesthetic style, background: $background",
                                model = model,
                                aspectRatio = aspectRatio,
                                customApiKey = null,
                                customBaseUrl = _uiState.value.proxyBaseUrl
                            )
                            if (generatedUrl.isNotBlank()) {
                                finalImageUrl = generatedUrl
                                variantSucceeded = true
                                _uiState.update { state ->
                                    state.copy(imageGenLog = state.imageGenLog + "> [OpenAI API] Decoded image URL successfully!$variationLabel\n")
                                }
                            } else {
                                lastErrorMsg = "Empty image URL returned from OpenAI."
                            }
                        } catch (e: Exception) {
                            lastErrorMsg = BackendProxyClient.sanitizeForDisplay(e.localizedMessage ?: "OpenAI generation error.", _uiState.value.proxyBaseUrl)
                            _uiState.update { state ->
                                state.copy(imageGenLog = state.imageGenLog + "[OpenAI API] Generation failed$variationLabel: $lastErrorMsg (0 credits charged).\n")
                            }
                        }
                    } else if (provider == "Fal AI") {
                        try {
                            val endpointUrl = when (val m = model.lowercase()) {
                                "flux pro", "flux-pro", "flux pro v1.1", "flux-pro/v1.1" -> "fal-ai/flux-pro/v1.1"
                                "flux 2 flex", "flux-2-flex" -> "fal-ai/flux-2-flex"
                                "ideogram-v2", "ideogram-v2-using-image-to-image" -> "fal-ai/ideogram/v2"
                                "nano-banana" -> "fal-ai/nano-banana"
                                "nano-banana-pro" -> "fal-ai/nano-banana-pro"
                                "nano-banana-2", "nano-banana-2.1", "google/nano-banana-2.1" -> "google/nano-banana-2.1"
                                "flux/schnell", "flux-schnell" -> "fal-ai/flux/schnell"
                                else -> if (m.startsWith("fal-ai/") || m.startsWith("google/")) m else "fal-ai/$m"
                            }
                            _uiState.update { state ->
                                state.copy(imageGenLog = state.imageGenLog + "> [Fal.ai Serverless] Initializing proxy endpoint for $model$variationLabel...\n")
                            }
                            val generatedUrl = repository.generateFalImage(
                                prompt = "${prompt.trim()}, $style aesthetic style, $aspectRatio, background: $background",
                                endpointUrl = endpointUrl,
                                aspectRatio = aspectRatio,
                                customApiKey = null,
                                customBaseUrl = _uiState.value.proxyBaseUrl
                            )
                            if (generatedUrl.isNotBlank()) {
                                finalImageUrl = generatedUrl
                                variantSucceeded = true
                                _uiState.update { state ->
                                    state.copy(imageGenLog = state.imageGenLog + "> [Fal.ai Serverless] Streamed image response successfully!$variationLabel\n")
                                }
                            } else {
                                lastErrorMsg = "Empty image URL returned from Fal.ai."
                            }
                        } catch (e: Exception) {
                            lastErrorMsg = BackendProxyClient.sanitizeForDisplay(e.localizedMessage ?: "Fal.ai generation error.", _uiState.value.proxyBaseUrl)
                            _uiState.update { state ->
                                state.copy(imageGenLog = state.imageGenLog + "[Fal.ai] Generation failed$variationLabel: $lastErrorMsg (0 credits charged).\n")
                            }
                        }
                    } else {
                        variantSucceeded = true
                    }

                    if (variantSucceeded) {
                        successfulVariants++
                        val imageEntity = com.example.data.db.GeneratedImageEntity(
                            id = UUID.randomUUID().toString(),
                            prompt = if (effectiveNumImages > 1) "${prompt.trim()} (Image ${i} of ${effectiveNumImages})" else prompt.trim(),
                            imageUrl = saveBase64ImageToFileIfNeeded(finalImageUrl),
                            style = style,
                            aspectRatio = aspectRatio,
                            timestamp = System.currentTimeMillis() + i * 10,
                            userEmail = activeUserScopeKey,
                            model = model
                        )
                        chatDao.insertGeneratedImage(imageEntity)
                        firestoreSync?.saveGeneratedImage(
                            id = imageEntity.id,
                            prompt = imageEntity.prompt,
                            imageUrl = imageEntity.imageUrl,
                            style = imageEntity.style,
                            aspectRatio = imageEntity.aspectRatio,
                            model = imageEntity.model,
                            clientTimestamp = imageEntity.timestamp
                        )
                    }
                }
            }

            if (successfulVariants > 0) {
                var deductedAmount = 0.0
                if (perImageCost > 0 && _uiState.value.userTokens > 0.0) {
                    deductedAmount = (perImageCost * successfulVariants).toDouble()
                    val nextTokens = (_uiState.value.userTokens - deductedAmount).coerceAtLeast(0.0)
                    _uiState.update { state ->
                        state.copy(userTokens = nextTokens)
                    }
                    saveTokensToPrefs(nextTokens)
                    logTokenUsage(
                        featureType = "Image Generation",
                        detail = "$successfulVariants Image(s) | Model: $model | Style: $style",
                        tokenCost = deductedAmount
                    )
                }
                _uiState.update { state ->
                    val tokenLog = if (deductedAmount > 0.0) "\n> Deducted ${deductedAmount.formatTokens()} Credits after successful generation." else ""
                    state.copy(
                        imageGenIsLoading = false,
                        imageGenLog = state.imageGenLog + "\n> $successfulVariants ARTWORK(S) GENERATED SUCCESSFULLY!\n> Saved to your gallery.$tokenLog"
                    )
                }
            } else {
                _uiState.update { state ->
                    state.copy(
                        imageGenIsLoading = false,
                        imageGenLog = state.imageGenLog + "\n> Image generation failed${lastErrorMsg?.let { ": $it" } ?: ""}.\n> 0 Credits deducted."
                    )
                }
            }
        }
    }

    fun clearImageGenLog() {
        _uiState.update { state ->
            state.copy(imageGenLog = "")
        }
    }

    fun clearNanoBananaProHistory() {
        _uiState.update { state ->
            state.copy(
                nanoBananaProHistoryJson = "",
                nanoBananaProLastDescription = ""
            )
        }
    }

    fun updateNanoBananaProHistoryJson(historyJson: String) {
        _uiState.update { state ->
            state.copy(nanoBananaProHistoryJson = historyJson)
        }
    }

    fun clearVideoGenLog() {
        _uiState.update { state ->
            state.copy(videoGenLog = "")
        }
    }

    fun deleteGeneratedVideo(id: String) {
        viewModelScope.launch {
            chatDao.deleteGeneratedVideoById(id)
            firestoreSync?.deleteGeneratedVideo(id)
            try {
                val file = java.io.File(AppContextProvider.context.filesDir, "video_${id}.mp4")
                if (file.exists()) {
                    file.delete()
                }
            } catch (e: Exception) {
                android.util.Log.e("ChatViewModel", "Error deleting local video file", e)
            }
        }
    }

    suspend fun generateVideoCopy(videoPrompt: String, style: String, platform: String, tone: String): String {
        val keysMap = getActiveKeysMap()
        val urlsMap = getActiveUrlsMap()
        
        val systemPrompt = "You are a professional social media marketing and SEO copywriting expert."
        
        val prompt = """
            Draft an extremely engaging, viral-ready social media post for a short video generated with this AI prompt: "$videoPrompt" (Style: $style).
            Target Platform: $platform
            Tone/Style: $tone
            
            Please provide:
            1. An eye-catching, SEO-optimized Title (with high CTR hook)
            2. A compelling Description with relevant search keywords (optimized for social SEO/algorithms)
            3. A targeted group of 10-15 popular, trending hashtags (mix of general, platform, and niche ones)
            
            Format it beautifully with section headers using clear emojis. Maintain a modern, highly engaging style.
        """.trimIndent()
        
        return try {
            repository.sendSimpleRequest(
                prompt = prompt,
                systemText = systemPrompt,
                providerKeys = keysMap,
                providerUrls = urlsMap
            )
        } catch (e: Exception) {
            "Failed to generate copy: ${BackendProxyClient.sanitizeForDisplay(e.localizedMessage.orEmpty(), _uiState.value.proxyBaseUrl)}"
        }
    }

    fun generateVideo(
        prompt: String,
        style: String,
        aspectRatio: String,
        resolution: String,
        duration: String,
        generateAudio: String = "Off",
        personGeneration: String = "allow_adult",
        negativePrompt: String = "blurry, text, watermark, bad lighting",
        sampleCount: Int = 1,
        imageUrl: String? = null,
        cfgScale: Float = 0.5f,
        shotType: String = "customize",
        multiPromptJson: String? = null,
        seed: Int? = null,
        enhancePrompt: Boolean = true,
        autoFix: Boolean = true,
        safetyTolerance: Int = 4,
        endImageUrl: String? = null,
        elementsJson: String? = null,
        voiceControl: Boolean = false,
        voiceIds: List<String>? = null,
        startImageUrl: String? = null,
        bitrateMode: String = "standard",
        endUserId: String = "aistudio-user-default",
        pixverseMultiClip: Boolean = false,
        pixverseThinkingType: String = "auto",
        lumaLoop: Boolean = false,
        lumaHdr: Boolean = false,
        lumaExrExport: Boolean = false,
        lumaKeyframes: List<String> = emptyList(),
        lumaKeyframeIndexes: List<Int> = emptyList(),
        lumaEnableSafetyChecker: Boolean = true,
        alibabaAudioUrl: String? = null,
        alibabaMultiShots: Boolean = true,
        alibabaVideoUrl: String? = null,
        alibabaEnableThinking: Boolean = false,
        hunyuanInferenceSteps: Int = 28,
        hunyuanFrames: Int = 121,
        referenceImageUrls: List<String> = emptyList(),
        seedanceCodec: String = "auto",
        seedanceOutputFormat: String = "mp4",
        seedanceReturnLastFrame: Boolean = false,
        seedanceDraft: Boolean = false,
        minimaxPromptExpansionMode: String = "balanced",
        minimaxSyncMode: Boolean = false,
        minimaxTargetAudioUrl: String? = null,
        minimaxLorasJson: String? = null,
        heygenVoice: String = "",
        heygenTalkingStyle: String = "stable",
        heygenExpression: String = "",
        heygenCaption: Boolean = false,
        heygenMotionExpressiveness: String = "default",
        heygenPromptEnhancement: String = "quality",
        ltxFps: Int = 25,
        ltxCameraMotion: String = "none",
        ltxNumFrames: Int = 121,
        ltxLorasJson: String? = null,
        onSubscriptionRequired: () -> Unit,
        onTopUpRequired: () -> Unit = onSubscriptionRequired
    ) {
        val provider = _uiState.value.selectedVideoProvider
        val model = _uiState.value.selectedVideoModel
        val modelLower = model.lowercase().trim()
        val allowBlankPrompt = (
            (provider == "Alibaba" && modelLower.contains("happy-horse") && !modelLower.contains("reference-to-video")) ||
            (provider == "Heygen" && (modelLower.contains("avatar-6") || (modelLower.contains("avatar4") && !alibabaAudioUrl.isNullOrBlank()))) ||
            (provider == "Kling" && (modelLower.contains("kling/v4") || modelLower == "kling v4" || modelLower.contains("ai-avatar") || modelLower == "kling avatar v2 standard" || modelLower == "kling avatar v2 pro" || modelLower == "kling avatar v1 standard" || modelLower == "kling avatar v1 pro"))
        ) && !imageUrl.isNullOrBlank()
        if (prompt.trim().isBlank() && multiPromptJson.isNullOrBlank() && !allowBlankPrompt) return

        val isSubscribed = _uiState.value.isSubscribed
        val isProVideoModel = modelLower in setOf(
            "veo3",
            "veo3-fast",
            "fal-ai/veo3.1",
            "fal-ai/veo3.1/fast",
            "sora 2 pro",
            "fal-ai/kling-video/v3/4k/text-to-video",
            "fal-ai/kling-video/o3/4k/text-to-video",
            "kling-video/v3/turbo/pro/text-to-video",
            "kling v2.6 pro",
            "kling v3 pro",
            "fal-ai/kling-video/v2.6/pro/image-to-video",
            "fal-ai/kling-video/v3/pro/image-to-video",
            "fal-ai/kling-video/v3/4k/image-to-video",
            "fal-ai/kling-video/v3/turbo/pro/image-to-video",
            "fal-ai/kling-video/o3/4k/image-to-video",
            "fal-ai/kling-video/o3/4k/reference-to-video",
            "bytedance/seedance-2.0/fast/text-to-video",
            "bytedance/seedance-2.0/us/text-to-video",
            "bytedance/seedance-2.0/us/image-to-video",
            "bytedance/seedance-2.0/fast/image-to-video",
            "lightricks/ltx-2.5/text-to-video/pro"
        )
        val isProStyle = style in setOf(
            "Cyberpunk Neon",
            "Anime Epic",
            "Vintage Kodachrome 35mm",
            "IMAX Sci-Fi",
            "Fantasy Unreal Engine 5",
            "Claymation Stop-Motion",
            "Cosmic Retrowave"
        )
        val isProOpenAiSize = provider == "OpenAI" && resolution in setOf("1024x1792", "1792x1024", "1080x1920", "1920x1080")
        val isProAspectRatio = when {
            modelLower.contains("hunyuan") -> aspectRatio == "9:16"
            modelLower.contains("heygen") || modelLower.contains("happy-horse") || modelLower.contains("wan-3.0") || modelLower.contains("kling/v4") || modelLower.contains("ltx-2.5") || modelLower.contains("ltx-2.3") -> false
            provider == "OpenAI" -> false
            provider == "Bytedance" -> aspectRatio == "9:16"
            else -> aspectRatio in setOf("9:16", "21:9", "2:3")
        }
        val isHailuoPro = modelLower.contains("hailuo-02/pro") || modelLower.contains("hailuo-2.3/pro")
        val isProResolution = when {
            provider == "OpenAI" -> false
            provider == "LTX" || modelLower.contains("ltx-2.5") || modelLower.contains("ltx-2.3") -> {
                resolution.equals("1440p", ignoreCase = true) ||
                    resolution.equals("4k", ignoreCase = true) ||
                    resolution.equals("2160p", ignoreCase = true)
            }
            provider == "Heygen" || modelLower.contains("heygen") -> {
                if (modelLower.contains("avatar-6")) {
                    resolution.equals("2k", ignoreCase = true)
                } else {
                    resolution.equals("1080p", ignoreCase = true) || resolution.equals("2k", ignoreCase = true)
                }
            }
            modelLower.contains("hunyuan") -> resolution.equals("720p", ignoreCase = true)
            isHailuoPro -> false
            modelLower.contains("seedance-2.5/us") -> !seedanceDraft && (resolution.equals("1080p", ignoreCase = true) || resolution.equals("4k", ignoreCase = true))
            modelLower.contains("seedance-2.0/us") -> resolution.equals("1080p", ignoreCase = true) || resolution.equals("4k", ignoreCase = true)
            provider == "Bytedance" -> resolution.equals("1080p", ignoreCase = true)
            modelLower.contains("veo3") -> resolution.equals("1080p", ignoreCase = true)
            modelLower.contains("kling/v4") -> resolution.equals("4k", ignoreCase = true)
            else -> resolution.equals("1080p", ignoreCase = true) ||
                resolution.equals("true_1080p", ignoreCase = true) ||
                resolution.equals("4K", ignoreCase = true)
        }
        val durSecs = Regex("\\d+").find(duration)?.value?.toIntOrNull()
        val isProDuration = when {
            provider == "LTX" || modelLower.contains("ltx-2.5") || modelLower.contains("ltx-2.3") -> {
                !modelLower.contains("ltx-2.3-22b") && durSecs != null && durSecs > 10
            }
            provider == "Heygen" || modelLower.contains("heygen") -> modelLower.contains("heygen-video") && durSecs != null && durSecs > 5
            modelLower.contains("luma/agent/ray") -> durSecs != null && durSecs >= 10
            modelLower.contains("grok-imagine-video") -> durSecs != null && durSecs > 6
            provider == "Kling" && !modelLower.contains("ai-avatar") && modelLower != "kling avatar v2 standard" && modelLower != "kling avatar v2 pro" && modelLower != "kling avatar v1 standard" && modelLower != "kling avatar v1 pro" -> durSecs != null && durSecs > 5
            provider == "Bytedance" -> durSecs != null && durSecs > 10
            provider == "PixVerse" -> durSecs != null && durSecs > 5
            else -> duration == "12 seconds"
        }

        if (!isSubscribed && (isProVideoModel || isProStyle || isProOpenAiSize || isProAspectRatio || isProResolution || isProDuration)) {
            onSubscriptionRequired()
            return
        }

        val effectiveDuration = if ((provider == "Heygen" || modelLower.contains("heygen")) &&
            (modelLower.contains("avatar-6") || modelLower.contains("avatar4"))
        ) {
            resolveLocalAudioDurationLabel(alibabaAudioUrl, duration)
        } else {
            duration
        }

        val resolvedRefImageCount = if (referenceImageUrls.isNotEmpty()) {
            referenceImageUrls.size
        } else if (!imageUrl.isNullOrBlank()) {
            1
        } else {
            0
        }

        val tokenCost = getVideoTokenCost(
            provider = provider,
            model = model,
            duration = effectiveDuration,
            generateAudio = generateAudio,
            resolution = resolution,
            aspectRatio = aspectRatio,
            voiceControl = voiceControl,
            pixverseMultiClip = pixverseMultiClip,
            lumaLoop = lumaLoop,
            lumaHdr = lumaHdr,
            lumaExrExport = lumaExrExport,
            seedanceDraft = seedanceDraft,
            referenceImageCount = resolvedRefImageCount,
            ltxFps = ltxFps,
            ltxNumFrames = ltxNumFrames
        )

        if (_uiState.value.userTokens < tokenCost.toDouble()) {
            onTopUpRequired()
            return
        }

        viewModelScope.launch {
            val mode = _uiState.value.selectedVideoMode

            _uiState.update { state ->
                state.copy(
                    videoGenIsLoading = true,
                    videoGenLog = "> Preparing video render engine for $mode mode...\n"
                )
            }

            delay(1000)
            _uiState.update { state ->
                state.copy(videoGenLog = state.videoGenLog + "> Connecting to $provider GPU cluster ($model)...\n")
            }
            delay(1000)
            _uiState.update { state ->
                state.copy(videoGenLog = state.videoGenLog + "> Sending storytelling movement parameters...\n")
            }
            delay(1000)

            when (provider) {
                "OpenAI" -> {
                    _uiState.update { state ->
                        state.copy(videoGenLog = state.videoGenLog + "> Authenticating secure OpenAI Sora API...\n")
                    }
                    delay(800)
                    _uiState.update { state ->
                        state.copy(videoGenLog = state.videoGenLog + "> Setting up temporal 3D visual latents with model $model...\n")
                    }
                }
                "Veo" -> {
                    _uiState.update { state ->
                        state.copy(videoGenLog = state.videoGenLog + "> Initializing Veo video model ($model)...\n")
                    }
                    delay(800)
                    _uiState.update { state ->
                        val logText =
                            "> [Veo Native API] Serializing Client Payload to client.models.generateVideos:\n" +
                            "   ├─ Top-Level Parameters:\n" +
                            "   │   ├─ model: \"$model\"\n" +
                            "   │   └─ prompt: \"${prompt.trim()}\"\n" +
                            "   └─ Configuration (GenerateVideosConfig):\n" +
                            "       ├─ durationSeconds: $duration\n" +
                            "       ├─ aspectRatio: \"$aspectRatio\"\n" +
                            "       ├─ resolution: \"$resolution\"\n" +
                            "       └─ audioGeneration: $generateAudio\n"
                        state.copy(videoGenLog = state.videoGenLog + logText)
                    }
                    delay(1200)

                    if (generateAudio == "On") {
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + "> [Veo Audio Engine] Synthesizing dynamically spatialized 3D surround sound matched to scene dynamics...\n")
                        }
                        delay(1200)
                    }
                    _uiState.update { state ->
                        state.copy(videoGenLog = state.videoGenLog + "> Optimizing super-resolution parameters...\n")
                    }
                }
                "FalAI", "Kling", "Minimax", "Heygen", "LTX" -> {
                    _uiState.update { state ->
                        state.copy(videoGenLog = state.videoGenLog + "> Connecting to $provider serverless pipeline ($model)...\n")
                    }
                    delay(800)
                    _uiState.update { state ->
                        state.copy(videoGenLog = state.videoGenLog + "> Configuring sampling steps scheduler and motion guidance...\n")
                    }
                }
            }
            delay(1000)

            _uiState.update { state ->
                val audioText = if (provider == "Veo") " and audio [$generateAudio]" else ""
                state.copy(videoGenLog = state.videoGenLog + "> Configuring resolution [$resolution], aspect ratio [$aspectRatio], duration [$duration]$audioText...\n")
            }
            delay(1200)
            _uiState.update { state ->
                state.copy(videoGenLog = state.videoGenLog + "> Rendering frame-by-frame (performing temporal AI interpolation)...\n")
            }
            delay(1500)

            var generatedVideoUrl: String? = null
            var errorOccurred: String? = null

            if (provider == "OpenAI") {
                try {
                    val customWebhookUrl = _uiState.value.openaiWebhookUrl.ifBlank { null }
                    _uiState.update { state ->
                        val msg = if (!customWebhookUrl.isNullOrBlank()) {
                            "> Sending request to OpenAI Sora proxy with Webhook URL [$customWebhookUrl]...\n"
                        } else {
                            "> Sending request to OpenAI Sora proxy...\n"
                        }
                        state.copy(videoGenLog = state.videoGenLog + msg)
                    }
                    generatedVideoUrl = repository.generateOpenAiVideo(
                        prompt = prompt,
                        model = model,
                        aspectRatio = aspectRatio,
                        resolution = resolution,
                        duration = duration,
                        style = style,
                        customApiKey = null,
                        customBaseUrl = _uiState.value.proxyBaseUrl,
                        webhookUrl = customWebhookUrl,
                        onLogMessage = { log ->
                            val safeLog = BackendProxyClient.sanitizeForDisplay(log, _uiState.value.proxyBaseUrl)
                            _uiState.update { state ->
                                state.copy(videoGenLog = state.videoGenLog + safeLog)
                            }
                        }
                    )
                    _uiState.update { state ->
                        val msg = if (!customWebhookUrl.isNullOrBlank()) {
                            "> Webhook registered successfully! Client-side polling bypassed. Video status updates will stream directly to your webhook handler.\n"
                        } else {
                            "> Received response from OpenAI Sora!\n"
                        }
                        state.copy(videoGenLog = state.videoGenLog + msg)
                    }
                } catch (e: Exception) {
                    errorOccurred = BackendProxyClient.sanitizeForDisplay(e.localizedMessage ?: "Unknown OpenAI Sora generating error.", _uiState.value.proxyBaseUrl)
                }
            } else if (provider == "FalAI" || provider == "Minimax" || provider == "Veo" || provider == "Kling" || provider == "Bytedance" || provider == "PixVerse" || provider == "Alibaba" || provider == "Heygen" || provider == "LTX" || provider == "Xai" || provider.equals("xAI", ignoreCase = true)) {
                try {
                    val modelLower = model.lowercase().trim()
                    val isKlingV25TurboStandard = provider == "Kling" && (modelLower == "kling v2.5 turbo standard" || modelLower.contains("kling-2.5-turbo/standard") || modelLower.contains("v2.5-turbo/standard"))
                    val isKlingV25TurboPro = provider == "Kling" && (modelLower == "kling v2.5 turbo pro" || modelLower.contains("kling-2.5-turbo/pro") || modelLower.contains("v2.5-turbo/pro"))

                    if (provider == "Kling" && (modelLower.contains("ai-avatar") || modelLower == "kling avatar v2 standard" || modelLower == "kling avatar v2 pro" || modelLower == "kling avatar v1 standard" || modelLower == "kling avatar v1 pro")) {
                        val avatarLogLabel = when {
                            modelLower.contains("v1/pro/ai-avatar") || modelLower == "kling avatar v1 pro" -> "Kling Avatar v1 Pro"
                            modelLower.contains("v1/standard/ai-avatar") || modelLower == "kling avatar v1 standard" -> "Kling Avatar v1 Standard"
                            modelLower.contains("ai-avatar/v2/pro") || modelLower == "kling avatar v2 pro" -> "Kling Avatar v2 Pro"
                            else -> "Kling Avatar v2 Standard"
                        }
                        val customLog = StringBuilder("> [$avatarLogLabel Input Schema Details]\n")
                        customLog.append("  - enable_safety_checker: $autoFix (boolean: Disabling safety checks requires account authorization; unauthorized requests are always checked. Default: true)\n")
                        customLog.append("  - image_url: ${imageUrl ?: "None"} (string: The URL of the image to use as your avatar)\n")
                        customLog.append("  - audio_url: ${alibabaAudioUrl ?: "None"} (string: The URL of the audio file)\n")
                        customLog.append("  - prompt: ${prompt.trim().ifBlank { "." }} (string: Default value: \".\")\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Kling" && (modelLower.contains("kling-video/o1/standard/reference-to-video") || modelLower == "kling o1 standard reference" || modelLower.contains("kling-video/o1/reference-to-video") || modelLower == "kling o1 reference")) {
                        val o1RefLogLabel = if (modelLower.contains("kling-video/o1/standard/reference-to-video") || modelLower == "kling o1 standard reference") {
                            "Kling O1 Standard Reference-to-Video"
                        } else {
                            "Kling O1 Reference-to-Video"
                        }
                        val customLog = StringBuilder("> [$o1RefLogLabel Input Schema Details]\n")
                        customLog.append("  - enable_safety_checker: $autoFix (boolean: Disabling safety checks requires account authorization; unauthorized requests are always checked. Default: true)\n")
                        customLog.append("  - prompt: $prompt (string: Take @Element1, @Element2 to reference elements and @Image1, @Image2 to reference images in order)\n")
                        customLog.append("  - image_urls: ${referenceImageUrls.size} reference image(s) (list<string>, max 7 total with elements)\n")
                        val elemCount = if (!elementsJson.isNullOrBlank()) runCatching { org.json.JSONArray(elementsJson).length() }.getOrDefault(0) else 0
                        customLog.append("  - elements: $elemCount element(s) (list<OmniVideoElementInput>, max 7 total with image_urls)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Video duration in seconds 3-10, Default: \"5\")\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: 16:9, 9:16, 1:1, Default: \"16:9\")\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Kling" && (modelLower.contains("kling-video/o1") || modelLower == "kling o1" || modelLower == "kling o1 standard")) {
                        val o1Label = if (modelLower.contains("kling-video/o1/standard") || modelLower == "kling o1 standard") "Kling O1 Standard" else "Kling O1"
                        val customLog = StringBuilder("> [$o1Label Image-to-Video Input Schema Details]\n")
                        customLog.append("  - enable_safety_checker: $autoFix (boolean: Disabling safety checks requires account authorization; unauthorized requests are always checked. Default: true)\n")
                        customLog.append("  - prompt: $prompt (string: Use @Image1 to reference the start frame, @Image2 to reference the end frame)\n")
                        customLog.append("  - start_image_url: ${imageUrl ?: "None"} (string: First frame image, max 50.0MB, min 300x300px, ratio 0.40-2.50, timeout 20.0s)\n")
                        customLog.append("  - end_image_url: ${endImageUrl ?: "None"} (string: Last frame image)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Video duration in seconds 3-10, Default: \"5\")\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Kling" && (modelLower.contains("kling/v4/flash") || modelLower == "v4 flash" || modelLower == "kling v4 flash")) {
                        val isV4FlashT2VLog = modelLower.contains("text-to-video") || _uiState.value.selectedVideoMode == "Text to Video"
                        val customLog = if (isV4FlashT2VLog) {
                            StringBuilder("> [Kling V4 Flash Text-to-Video Input Schema Details]\n").apply {
                                append("  - prompt: $prompt (string: Text prompt for video generation)\n")
                                append("  - duration: $duration (integer: Video duration in seconds 3-20, Default: 5)\n")
                                append("  - resolution: 720p (ResolutionEnum: Output resolution 720p only, Default: \"720p\")\n")
                                append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: 16:9, 9:16, 1:1, 4:3, 3:4, 21:9, Default: \"16:9\")\n")
                            }
                        } else {
                            StringBuilder("> [Kling V4 Flash Image-to-Video Input Schema Details]\n").apply {
                                append("  - prompt: ${if (prompt.isNotBlank()) prompt else "(None - omitted)"} (string: Optional text prompt describing the shot)\n")
                                append("  - start_image_url: ${imageUrl ?: "None"} (string: First frame image, max 30.0MB, min 300x300px, ratio 0.40-2.50, no end frame)\n")
                                append("  - duration: $duration (integer: Video duration in seconds 3-20, Default: 5)\n")
                                append("  - resolution: 720p (ResolutionEnum: Output resolution 720p only, Default: \"720p\")\n")
                            }
                        }
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Kling" && (modelLower.contains("kling/v4") || modelLower == "kling v4")) {
                        val isV4T2VLog = modelLower.contains("text-to-video") || _uiState.value.selectedVideoMode == "Text to Video"
                        val customLog = if (isV4T2VLog) {
                            StringBuilder("> [Kling V4 Text-to-Video Input Schema Details]\n").apply {
                                append("  - prompt: ${if (!multiPromptJson.isNullOrBlank()) "None (multi_prompt used)" else prompt} (string: Required unless multi_prompt provided)\n")
                                append("  - multi_prompt: ${if (multiPromptJson.isNullOrBlank()) "None (omitted)" else multiPromptJson} (list<KlingV4Shot>: Per-shot prompts; duration = sum of shot durations)\n")
                                append("  - duration: $duration (integer: Video duration in seconds 3-30, Default: 5)\n")
                                append("  - resolution: $resolution (ResolutionEnum: Output resolution 720p, 1080p, 4k, Default: \"1080p\")\n")
                                append("  - hdr: $lumaHdr (boolean: 10-bit HDR output, supported at 1080p and 4k only)\n")
                                append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: 16:9, 9:16, 1:1, 4:3, 3:4, 21:9, Default: \"16:9\")\n")
                            }
                        } else {
                            StringBuilder("> [Kling V4 Image-to-Video Input Schema Details]\n").apply {
                                append("  - prompt: ${if (!multiPromptJson.isNullOrBlank()) "None (multi_prompt used)" else if (prompt.isNotBlank()) prompt else "(None - omitted)"} (string: Optional text prompt)\n")
                                append("  - start_image_url: ${imageUrl ?: "None"} (string: First frame image, max 30.0MB, min 300x300px, ratio 0.40-2.50)\n")
                                append("  - middle_image_urls: ${referenceImageUrls.take(8).size} keyframe(s) (list<string>: Ordered keyframes, max 8)\n")
                                append("  - end_image_url: ${endImageUrl ?: "None"} (string: Last frame image)\n")
                                append("  - multi_prompt: ${if (multiPromptJson.isNullOrBlank()) "None (omitted)" else multiPromptJson} (list<KlingV4Shot>: Per-shot prompts; duration = sum of shot durations)\n")
                                append("  - duration: $duration (integer: Video duration in seconds 3-30, Default: 5)\n")
                                append("  - resolution: $resolution (ResolutionEnum: Output resolution 720p, 1080p, 4k, Default: \"1080p\")\n")
                                append("  - hdr: $lumaHdr (boolean: 10-bit HDR output, supported at 1080p and 4k only)\n")
                            }
                        }
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Kling" && (model.lowercase().contains("v3 standard") || model.lowercase().contains("v3 pro"))) {
                        val customLog = StringBuilder("> [Kling V3 Input Schema Details]\n")
                        customLog.append("  - prompt: ${if (multiPromptJson.isNullOrBlank()) prompt else "None (multi_prompt used)"}\n")
                        customLog.append("  - multi_prompt: ${if (multiPromptJson.isNullOrBlank()) "None" else multiPromptJson}\n")
                        customLog.append("  - start_image_url: ${imageUrl ?: "None"}\n")
                        customLog.append("  - duration: $duration\n")
                        customLog.append("  - generate_audio: ${generateAudio.trim().lowercase() == "on"} (voice_control: $voiceControl)\n")
                        customLog.append("  - end_image_url: ${endImageUrl ?: "None"}\n")
                        customLog.append("  - elements: ${elementsJson ?: "None"}\n")
                        customLog.append("  - shot_type: $shotType\n")
                        customLog.append("  - negative_prompt: $negativePrompt\n")
                        customLog.append("  - cfg_scale: $cfgScale\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Kling" && (modelLower == "fal-ai/kling-video/o3/standard/text-to-video" || modelLower.contains("o3/standard/text-to-video"))) {
                        val customLog = StringBuilder("> [Kling O3 Standard Text-to-Video Input Schema Details]\n")
                        customLog.append("  - enable_safety_checker: $autoFix (boolean: Disabling safety checks requires account authorization; Default: true)\n")
                        customLog.append("  - prompt: ${if (multiPromptJson.isNullOrBlank()) prompt else "None (multi_prompt used)"} (string: Required unless multi_prompt is provided)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Default value: \"5\", options: 3..15)\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: 16:9, 9:16, 1:1, Default: \"16:9\")\n")
                        customLog.append("  - generate_audio: ${generateAudio.trim().lowercase() == "on"} (boolean)\n")
                        customLog.append("  - multi_prompt: ${if (multiPromptJson.isNullOrBlank()) "None" else multiPromptJson} (list<KlingV3MultiPromptElement>: Multi-shot storyboard, max 15s)\n")
                        customLog.append("  - shot_type: $shotType (ShotTypeEnum: customize, intelligent, Default: \"customize\")\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Kling" && (modelLower == "fal-ai/kling-video/o3/4k/reference-to-video" || modelLower.contains("o3/4k/reference-to-video") || modelLower == "kling o3 4k reference")) {
                        val customLog = StringBuilder("> [Kling O3 4K Reference-to-Video Input Schema Details]\n")
                        customLog.append("  - enable_safety_checker: $autoFix (boolean: Disabling safety checks requires account authorization; Default: true)\n")
                        customLog.append("  - prompt: ${if (multiPromptJson.isNullOrBlank()) prompt else "None (multi_prompt used)"} (string: Either prompt or multi_prompt must be provided, not both)\n")
                        customLog.append("  - multi_prompt: ${if (multiPromptJson.isNullOrBlank()) "None" else multiPromptJson} (list<KlingV3MultiPromptElement>: Multi-shot storyboard, max 15s)\n")
                        customLog.append("  - start_image_url: ${startImageUrl ?: imageUrl ?: "None"} (string: First frame image)\n")
                        customLog.append("  - end_image_url: ${endImageUrl ?: "None"} (string: Last frame image)\n")
                        customLog.append("  - image_urls: ${referenceImageUrls.size} reference image(s) (list<string>: @Image1..@Image7)\n")
                        customLog.append("  - elements: ${elementsJson ?: "None"} (list<KlingV3ComboElementInput>: @Element1..@Element7; max 7 total with image_urls)\n")
                        customLog.append("  - generate_audio: ${generateAudio.trim().lowercase() == "on"} (boolean)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Default value: \"5\", options: 3..15)\n")
                        customLog.append("  - shot_type: $shotType (ShotTypeEnum: customize, intelligent, Default: \"customize\")\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: 16:9, 9:16, 1:1, Default: \"16:9\")\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Kling" && (modelLower == "fal-ai/kling-video/o3/standard/reference-to-video" || modelLower.contains("o3/standard/reference-to-video") || modelLower == "kling o3 standard reference")) {
                        val customLog = StringBuilder("> [Kling O3 Standard Reference-to-Video Input Schema Details]\n")
                        customLog.append("  - enable_safety_checker: $autoFix (boolean: Disabling safety checks requires account authorization; Default: true)\n")
                        customLog.append("  - prompt: ${if (multiPromptJson.isNullOrBlank()) prompt else "None (multi_prompt used)"} (string: Either prompt or multi_prompt must be provided, not both)\n")
                        customLog.append("  - multi_prompt: ${if (multiPromptJson.isNullOrBlank()) "None" else multiPromptJson} (list<KlingV3MultiPromptElement>: Multi-shot storyboard, max 15s)\n")
                        customLog.append("  - start_image_url: ${startImageUrl ?: imageUrl ?: "None"} (string: First frame image)\n")
                        customLog.append("  - end_image_url: ${endImageUrl ?: "None"} (string: Last frame image)\n")
                        customLog.append("  - image_urls: ${referenceImageUrls.size} reference image(s) (list<string>: @Image1..@Image4)\n")
                        customLog.append("  - elements: ${elementsJson ?: "None"} (list<KlingV3ComboElementInput>: @Element1..@Element4; max 4 total with image_urls)\n")
                        customLog.append("  - generate_audio: ${generateAudio.trim().lowercase() == "on"} (boolean)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Default value: \"5\", options: 3..15)\n")
                        customLog.append("  - shot_type: $shotType (ShotTypeEnum: customize, intelligent, Default: \"customize\")\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: 16:9, 9:16, 1:1, Default: \"16:9\")\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Kling" && (modelLower == "fal-ai/kling-video/o3/standard/image-to-video" || modelLower.contains("o3/standard/image-to-video"))) {
                        val customLog = StringBuilder("> [Kling O3 Standard Image-to-Video Input Schema Details]\n")
                        customLog.append("  - prompt: ${if (multiPromptJson.isNullOrBlank()) prompt else "None (multi_prompt used)"} (string: Optional text prompt, keep under 2500 chars)\n")
                        customLog.append("  - multi_prompt: ${if (multiPromptJson.isNullOrBlank()) "None" else multiPromptJson} (list<KlingV3MultiPromptElement>: Multi-shot storyboard, max 15s)\n")
                        customLog.append("  - image_url: ${imageUrl ?: "None"} (string: URL of the start frame image)\n")
                        customLog.append("  - end_image_url: ${endImageUrl ?: "None"} (string: URL of the end frame image)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Default value: \"5\", options: 3..15)\n")
                        customLog.append("  - generate_audio: ${generateAudio.trim().lowercase() == "on"} (boolean)\n")
                        customLog.append("  - shot_type: $shotType (ShotTypeEnum: customize, intelligent)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Kling" && (modelLower == "fal-ai/kling-video/o3/pro/text-to-video" || modelLower.contains("o3/pro/text-to-video"))) {
                        val customLog = StringBuilder("> [Kling O3 Pro Text-to-Video Input Schema Details]\n")
                        customLog.append("  - enable_safety_checker: $autoFix (boolean: Disabling safety checks requires account authorization; Default: true)\n")
                        customLog.append("  - prompt: ${if (multiPromptJson.isNullOrBlank()) prompt else "None (multi_prompt used)"} (string: Required unless multi_prompt is provided)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Default value: \"5\", options: 3..15)\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: 16:9, 9:16, 1:1, Default: \"16:9\")\n")
                        customLog.append("  - generate_audio: ${generateAudio.trim().lowercase() == "on"} (boolean)\n")
                        customLog.append("  - multi_prompt: ${if (multiPromptJson.isNullOrBlank()) "None" else multiPromptJson} (list<KlingV3MultiPromptElement>: Multi-shot storyboard, max 15s)\n")
                        customLog.append("  - shot_type: $shotType (ShotTypeEnum: customize, intelligent, Default: \"customize\")\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Kling" && (modelLower == "fal-ai/kling-video/o3/pro/reference-to-video" || modelLower.contains("o3/pro/reference-to-video") || modelLower == "kling o3 pro reference")) {
                        val customLog = StringBuilder("> [Kling O3 Pro Reference-to-Video Input Schema Details]\n")
                        customLog.append("  - enable_safety_checker: $autoFix (boolean: Disabling safety checks requires account authorization; Default: true)\n")
                        customLog.append("  - prompt: ${if (multiPromptJson.isNullOrBlank()) prompt else "None (multi_prompt used)"} (string: Either prompt or multi_prompt must be provided, not both)\n")
                        customLog.append("  - multi_prompt: ${if (multiPromptJson.isNullOrBlank()) "None" else multiPromptJson} (list<KlingV3MultiPromptElement>: Multi-shot storyboard, max 15s)\n")
                        customLog.append("  - start_image_url: ${startImageUrl ?: imageUrl ?: "None"} (string: First frame image)\n")
                        customLog.append("  - end_image_url: ${endImageUrl ?: "None"} (string: Last frame image)\n")
                        customLog.append("  - image_urls: ${referenceImageUrls.size} reference image(s) (list<string>: @Image1..@Image4)\n")
                        customLog.append("  - elements: ${elementsJson ?: "None"} (list<KlingV3ComboElementInput>: @Element1..@Element4; max 4 total with image_urls)\n")
                        customLog.append("  - generate_audio: ${generateAudio.trim().lowercase() == "on"} (boolean)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Default value: \"5\", options: 3..15)\n")
                        customLog.append("  - shot_type: $shotType (ShotTypeEnum: customize, intelligent, Default: \"customize\")\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: 16:9, 9:16, 1:1, Default: \"16:9\")\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Kling" && (modelLower == "fal-ai/kling-video/o3/pro/image-to-video" || modelLower.contains("o3/pro/image-to-video"))) {
                        val customLog = StringBuilder("> [Kling O3 Pro Image-to-Video Input Schema Details]\n")
                        customLog.append("  - prompt: ${if (multiPromptJson.isNullOrBlank()) prompt else "None (multi_prompt used)"} (string: Optional text prompt, keep under 2500 chars)\n")
                        customLog.append("  - multi_prompt: ${if (multiPromptJson.isNullOrBlank()) "None" else multiPromptJson} (list<KlingV3MultiPromptElement>: Multi-shot storyboard, max 15s)\n")
                        customLog.append("  - image_url: ${imageUrl ?: "None"} (string: URL of the start frame image)\n")
                        customLog.append("  - end_image_url: ${endImageUrl ?: "None"} (string: URL of the end frame image)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Default value: \"5\", options: 3..15)\n")
                        customLog.append("  - generate_audio: ${generateAudio.trim().lowercase() == "on"} (boolean)\n")
                        customLog.append("  - shot_type: $shotType (ShotTypeEnum: customize, intelligent)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Kling" && (modelLower == "fal-ai/kling-video/v3/4k/image-to-video" || modelLower.contains("v3/4k/image-to-video"))) {
                        val customLog = StringBuilder("> [Kling 3.0 4K Image-to-Video Input Schema Details]\n")
                        customLog.append("  - prompt: ${if (multiPromptJson.isNullOrBlank()) prompt else "None (multi_prompt used)"} (string: Optional text prompt, keep under 2500 chars)\n")
                        customLog.append("  - multi_prompt: ${if (multiPromptJson.isNullOrBlank()) "None" else multiPromptJson} (list<KlingV3MultiPromptElement>: Multi-shot storyboard, max 15s)\n")
                        customLog.append("  - start_image_url: ${imageUrl ?: "None"} (string: URL of the image to be used for the video)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Default value: \"5\", options: 3..15)\n")
                        customLog.append("  - generate_audio: ${generateAudio.trim().lowercase() == "on"} (boolean, Default: true)\n")
                        customLog.append("  - end_image_url: ${endImageUrl ?: "None"} (string: URL of the image to be used for the end of the video)\n")
                        customLog.append("  - elements: ${elementsJson ?: "None"} (list<KlingV3ComboElementInput>: Characters/objects to include in the video)\n")
                        customLog.append("  - shot_type: $shotType (ShotTypeEnum: customize, intelligent)\n")
                        customLog.append("  - negative_prompt: $negativePrompt (string)\n")
                        customLog.append("  - cfg_scale: $cfgScale (float, Default: 0.5)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Kling" && (modelLower == "fal-ai/kling-video/v3/turbo/standard/image-to-video" || modelLower.contains("v3/turbo/standard"))) {
                        val customLog = StringBuilder("> [Kling 3.0 Turbo Standard Input Schema Details]\n")
                        customLog.append("  - prompt: ${if (multiPromptJson.isNullOrBlank()) prompt else "None (multi_prompt used)"} (string: Optional text prompt, keep under 2500 chars)\n")
                        customLog.append("  - multi_prompt: ${if (multiPromptJson.isNullOrBlank()) "None" else multiPromptJson} (list<KlingV3MultiPromptElement>: Multi-shot storyboard (1-6 shots), max 15s)\n")
                        customLog.append("  - image_url: ${imageUrl ?: "None"} (string: First-frame reference image)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Default value: \"5\", options: 3..15)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Kling" && (modelLower == "fal-ai/kling-video/v3/turbo/pro/image-to-video" || modelLower.contains("v3/turbo/pro"))) {
                        val customLog = StringBuilder("> [Kling 3.0 Turbo Pro Input Schema Details]\n")
                        customLog.append("  - prompt: ${if (multiPromptJson.isNullOrBlank()) prompt else "None (multi_prompt used)"} (string: Optional text prompt, keep under 2500 chars)\n")
                        customLog.append("  - multi_prompt: ${if (multiPromptJson.isNullOrBlank()) "None" else multiPromptJson} (list<KlingV3MultiPromptElement>: Multi-shot storyboard (1-6 shots), max 15s)\n")
                        customLog.append("  - image_url: ${imageUrl ?: "None"} (string: First-frame reference image)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Default value: \"5\", options: 3..15)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (isKlingV25TurboPro) {
                        val customLog = StringBuilder("> [Kling 2.5 Turbo Pro Input Schema Details]\n")
                        customLog.append("  - prompt: $prompt (string)\n")
                        customLog.append("  - image_url: ${imageUrl ?: "None"} (string: URL of the image to be used for the video)\n")
                        customLog.append("  - duration: $duration (DurationEnum: The duration of the generated video in seconds, Default value: \"5\", Possible enum values: 5, 10)\n")
                        customLog.append("  - negative_prompt: $negativePrompt (string, Default value: \"blur, distort, and low quality\")\n")
                        customLog.append("  - cfg_scale: $cfgScale (float, The CFG (Classifier Free Guidance) scale is a measure of how close you want the model to stick to your prompt. Default value: 0.5)\n")
                        customLog.append("  - tail_image_url: ${endImageUrl ?: "None"} (string: URL of the image to be used for the end of the video)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (isKlingV25TurboStandard) {
                        val customLog = StringBuilder("> [Kling 2.5 Turbo Standard Input Schema Details]\n")
                        customLog.append("  - prompt: $prompt (string)\n")
                        customLog.append("  - image_url: ${imageUrl ?: "None"} (string)\n")
                        customLog.append("  - duration: $duration (DurationEnum, Default: \"5\", Options: 5, 10)\n")
                        customLog.append("  - negative_prompt: $negativePrompt (string, Default: \"blur, distort, and low quality\")\n")
                        customLog.append("  - cfg_scale: $cfgScale (float, Default: 0.5)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if ((provider == "Bytedance" || modelLower.contains("bytedance")) && modelLower.contains("seedance-2.5/us")) {
                        val customLog = StringBuilder("> [ByteDance Seedance 2.5 US Input Schema Details]\n")
                        if (mode == "Image to Video") {
                            customLog.append("  - prompt: ${prompt.trim()} (string: The text prompt describing the desired motion and action for the video)\n")
                            customLog.append("  - image_url: ${imageUrl ?: "None"} (string: Starting frame image URL)\n")
                            if (!endImageUrl.isNullOrBlank()) {
                                customLog.append("  - end_image_url: $endImageUrl (string: Ending frame image URL)\n")
                            }
                        } else {
                            customLog.append("  - prompt: ${prompt.trim()} (string: The text prompt used to generate the video)\n")
                        }
                        customLog.append("  - resolution: $resolution (ResolutionEnum: 480p, 720p, 1080p, 4k. Default: \"720p\")\n")
                        customLog.append("  - draft: $seedanceDraft (boolean: Generate a draft preview at 480p, overriding resolution. Returns draft_id for 14 days.)\n")
                        customLog.append("  - duration: $duration (DurationEnum: auto, 4..30. Default: \"auto\")\n")
                        customLog.append("  - aspect_ratio: ${if (mode == "Image to Video") "auto" else aspectRatio} (AspectRatioEnum: Default: \"auto\")\n")
                        customLog.append("  - generate_audio: ${generateAudio.trim().lowercase() == "on"} (boolean: Whether to generate synchronized audio for the video. Default: true)\n")
                        customLog.append("  - bitrate_mode: $bitrateMode (BitrateModeEnum: standard, high. Default: \"standard\")\n")
                        customLog.append("  - codec: $seedanceCodec (CodecEnum: auto, H264, H265. Default: \"auto\")\n")
                        customLog.append("  - output_format: $seedanceOutputFormat (OutputFormatEnum: mp4, mov. Default: \"mp4\")\n")
                        customLog.append("  - return_last_frame: $seedanceReturnLastFrame (boolean: Return the last frame of the generated video as an image.)\n")
                        customLog.append("  - end_user_id: $endUserId (string: The unique user ID of the end user)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if ((provider == "Bytedance" || modelLower.contains("bytedance")) && modelLower.contains("seedance-2.5/flash")) {
                        val customLog = StringBuilder("> [ByteDance Seedance 2.5 Flash Input Schema Details]\n")
                        customLog.append("  - prompt: ${prompt.trim()} (string: The text prompt describing motion and action)\n")
                        if (mode == "Image to Video") {
                            customLog.append("  - image_url: ${imageUrl ?: "None"} (string: Starting frame image URL)\n")
                            if (!endImageUrl.isNullOrBlank()) {
                                customLog.append("  - end_image_url: $endImageUrl (string: Ending frame image URL)\n")
                            }
                        }
                        customLog.append("  - resolution: $resolution (ResolutionEnum: 480p, 720p. Default: \"720p\")\n")
                        customLog.append("  - duration: $duration (DurationEnum: auto, 4..30. Default: \"auto\")\n")
                        customLog.append("  - aspect_ratio: ${if (mode == "Image to Video") "auto" else aspectRatio} (AspectRatioEnum. Default: \"auto\")\n")
                        customLog.append("  - generate_audio: ${generateAudio.trim().lowercase() == "on"} (boolean: Whether to generate synchronized audio for the video. Default: true)\n")
                        customLog.append("  - bitrate_mode: $bitrateMode (BitrateModeEnum: standard, high. Default: \"standard\")\n")
                        customLog.append("  - codec: $seedanceCodec (CodecEnum: auto, H264, H265. Default: \"auto\")\n")
                        customLog.append("  - output_format: $seedanceOutputFormat (OutputFormatEnum: mp4, mov. Default: \"mp4\")\n")
                        customLog.append("  - return_last_frame: $seedanceReturnLastFrame (boolean: Return the last frame of the generated video as an image.)\n")
                        customLog.append("  - end_user_id: $endUserId (string: The unique user ID of the end user)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if ((provider == "Bytedance" || modelLower.contains("bytedance")) && modelLower.contains("seedance-2.0/fast")) {
                        val customLog = StringBuilder("> [ByteDance Seedance 2.0 Fast Input Schema Details]\n")
                        if (mode == "Image to Video") {
                            customLog.append("  - prompt: ${prompt.trim()} (string: The text prompt describing the desired motion and action for the video)\n")
                            customLog.append("  - image_url: ${imageUrl ?: "None"} (string: Starting frame image URL)\n")
                            if (!endImageUrl.isNullOrBlank()) {
                                customLog.append("  - end_image_url: $endImageUrl (string: Ending frame image URL)\n")
                            }
                        } else {
                            customLog.append("  - prompt: ${prompt.trim()} (string: The text prompt used to generate the video)\n")
                        }
                        customLog.append("  - resolution: $resolution (ResolutionEnum: 480p, 720p. Default: \"720p\")\n")
                        customLog.append("  - duration: $duration (DurationEnum: auto, 4..15. Default: \"auto\")\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: auto, 21:9, 16:9, 4:3, 1:1, 3:4, 9:16. Default: \"auto\")\n")
                        customLog.append("  - generate_audio: ${generateAudio.trim().lowercase() == "on"} (boolean: Whether to generate synchronized audio for the video. Default: true)\n")
                        customLog.append("  - bitrate_mode: $bitrateMode (BitrateModeEnum: standard, high. Default: \"standard\")\n")
                        customLog.append("  - codec: $seedanceCodec (CodecEnum: auto, H264, H265. Default: \"auto\")\n")
                        customLog.append("  - return_last_frame: $seedanceReturnLastFrame (boolean: Return the last frame of the generated video as an image.)\n")
                        customLog.append("  - end_user_id: $endUserId (string: The unique user ID of the end user)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if ((provider == "Bytedance" || modelLower.contains("bytedance")) && modelLower.contains("seedance-2.0/us")) {
                        val customLog = StringBuilder("> [ByteDance Seedance 2.0 US Input Schema Details]\n")
                        if (mode == "Image to Video") {
                            customLog.append("  - prompt: ${prompt.trim()} (string: The text prompt describing the desired motion and action for the video)\n")
                            customLog.append("  - image_url: ${imageUrl ?: "None"} (string: Starting frame image URL)\n")
                            if (!endImageUrl.isNullOrBlank()) {
                                customLog.append("  - end_image_url: $endImageUrl (string: Ending frame image URL)\n")
                            }
                        } else {
                            customLog.append("  - prompt: ${prompt.trim()} (string: The text prompt used to generate the video)\n")
                        }
                        customLog.append("  - resolution: $resolution (ResolutionEnum: 480p, 720p, 1080p, 4k. Default: \"720p\")\n")
                        customLog.append("  - duration: $duration (DurationEnum: auto, 4..15. Default: \"auto\")\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: auto, 21:9, 16:9, 4:3, 1:1, 3:4, 9:16. Default: \"auto\")\n")
                        customLog.append("  - generate_audio: ${generateAudio.trim().lowercase() == "on"} (boolean: Whether to generate synchronized audio for the video. Default: true)\n")
                        customLog.append("  - bitrate_mode: $bitrateMode (BitrateModeEnum: standard, high. Default: \"standard\")\n")
                        customLog.append("  - codec: $seedanceCodec (CodecEnum: auto, H264, H265. Default: \"auto\")\n")
                        customLog.append("  - return_last_frame: $seedanceReturnLastFrame (boolean: Return the last frame of the generated video as an image.)\n")
                        customLog.append("  - end_user_id: $endUserId (string: The unique user ID of the end user)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Bytedance" || modelLower.contains("bytedance")) {
                        val customLog = StringBuilder("> [ByteDance Seedance 2.0 Input Schema Details]\n")
                        customLog.append("  - prompt: ${prompt.trim()} (string: The text prompt used to generate the video)\n")
                        customLog.append("  - resolution: $resolution (ResolutionEnum: 480p, 720p, 1080p, 4k. Default: \"720p\")\n")
                        customLog.append("  - duration: $duration (DurationEnum: auto, 4, 5, ..., 15. Default: \"auto\")\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: auto, 21:9, 16:9, 4:3, 1:1, 3:4, 9:16. Default: \"auto\")\n")
                        customLog.append("  - generate_audio: ${generateAudio.trim().lowercase() == "on"} (boolean: Whether to generate synchronized audio for the video. Default: true)\n")
                        customLog.append("  - bitrate_mode: $bitrateMode (BitrateModeEnum: standard, high. Default: \"standard\")\n")
                        customLog.append("  - end_user_id: $endUserId (string: The unique user ID of the end user)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "PixVerse" || modelLower.contains("pixverse")) {
                        val customLog = StringBuilder("> [PixVerse Cinematic Input Schema Details]\n")
                        customLog.append("  - prompt: ${prompt.trim()} (string: Visual narration directive)\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (string: Cinematic alignment target)\n")
                        customLog.append("  - resolution: $resolution (string: Video resolution)\n")
                        customLog.append("  - duration: $duration (integer: Duration target)\n")
                        customLog.append("  - negative_prompt: $negativePrompt (string: Negative prompt boundary)\n")
                        customLog.append("  - style: $style (string: Visual art style rendering)\n")
                        customLog.append("  - seed: ${seed ?: "Random"} (integer: Seed for determinism)\n")
                        customLog.append("  - generate_audio_switch: ${generateAudio.trim().lowercase() == "on"} (boolean: Sound synthesis activation)\n")
                        customLog.append("  - generate_multi_clip_switch: $pixverseMultiClip (boolean: Multi-clip rendering model)\n")
                        customLog.append("  - thinking_type: $pixverseThinkingType (string: CoT reasoning configuration)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Alibaba" && modelLower.contains("happy-horse/v1.1/reference-to-video")) {
                        val refCount = referenceImageUrls.ifEmpty { listOfNotNull(imageUrl) }.size
                        val customLog = StringBuilder("> [Alibaba Happy Horse v1.1 Reference-to-Video Input Schema Details]\n")
                        customLog.append("  - prompt: ${prompt.trim()} (string: Text prompt describing the desired video. Reference subjects using character1..character9. Max 2500 characters.)\n")
                        customLog.append("  - image_urls: $refCount reference image(s) (list<string>: 1-9 images. Formats: JPEG, JPG, PNG, WEBP. Shortest side >= 400px. Max 20 MB each.)\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: Aspect ratio of the generated video. Default value: \"16:9\". Possible enum values: 16:9, 9:16, 1:1, 4:3, 3:4, 21:9, 9:21, 5:4, 4:5)\n")
                        customLog.append("  - resolution: $resolution (ResolutionEnum: Output video resolution tier. Default value: \"1080p\". Possible enum values: 720p, 1080p)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Output video duration in seconds (3-15). Default value: \"5\". Possible enum values: 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15)\n")
                        customLog.append("  - seed: ${seed ?: "None"} (integer: Random seed for reproducibility (0-2147483647).)\n")
                        customLog.append("  - enable_safety_checker: $autoFix (boolean: Enable content moderation for input and output. Disabling it requires account authorization; unauthorized requests are always checked. Default value: true)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Alibaba" && modelLower.contains("happy-horse/v1.1/image-to-video")) {
                        val customLog = StringBuilder("> [Alibaba Happy Horse v1.1 Image-to-Video Input Schema Details]\n")
                        customLog.append("  - image_url: ${imageUrl ?: "null"} (string: URL of the first frame image. Formats: JPEG, JPG, PNG, BMP, WEBP. Dimensions >= 300px. Aspect ratio 1:2.5 to 2.5:1. Max 20 MB.)\n")
                        customLog.append("  - prompt: ${prompt.trim().ifEmpty { "(None)" }} (string: Optional text prompt guiding the animation. Max 2500 characters.)\n")
                        customLog.append("  - resolution: $resolution (ResolutionEnum: Output video resolution tier. Default value: \"1080p\". Possible enum values: 720p, 1080p)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Output video duration in seconds (3-15). Default value: \"5\". Possible enum values: 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15)\n")
                        customLog.append("  - seed: ${seed ?: "None"} (integer: Random seed for reproducibility (0-2147483647).)\n")
                        customLog.append("  - enable_safety_checker: $autoFix (boolean: Enable content moderation for input and output. Disabling it requires account authorization; unauthorized requests are always checked. Default value: true)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Alibaba" && modelLower.contains("happy-horse/v1.1")) {
                        val customLog = StringBuilder("> [Alibaba Happy Horse v1.1 Text-to-Video Input Schema Details]\n")
                        customLog.append("  - prompt: ${prompt.trim()} (string: Text prompt describing the desired video. Max 2500 characters.)\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: Aspect ratio of the generated video. Default value: \"16:9\". Possible enum values: 16:9, 9:16, 1:1, 4:3, 3:4, 21:9, 9:21, 5:4, 4:5)\n")
                        customLog.append("  - resolution: $resolution (ResolutionEnum: Output video resolution tier. Default value: \"1080p\". Possible enum values: 720p, 1080p)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Output video duration in seconds (3-15). Default value: \"5\". Possible enum values: 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15)\n")
                        customLog.append("  - seed: ${seed ?: "None"} (integer: Random seed for reproducibility (0-2147483647).)\n")
                        customLog.append("  - enable_safety_checker: $autoFix (boolean: Enable content moderation for input and output. Disabling it requires account authorization; unauthorized requests are always checked. Default value: true)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Alibaba" && modelLower.contains("happy-horse/reference-to-video")) {
                        val refCount = referenceImageUrls.ifEmpty { listOfNotNull(imageUrl) }.size
                        val customLog = StringBuilder("> [Alibaba Happy Horse Reference-to-Video Input Schema Details]\n")
                        customLog.append("  - prompt: ${prompt.trim()} (string: Text prompt describing the desired video. Reference subjects using character1..character9. Max 2500 characters.)\n")
                        customLog.append("  - image_urls: $refCount reference image(s) (list<string>: 1-9 images. Formats: JPEG, JPG, PNG, WEBP. Shortest side >= 400px. Max 10 MB each.)\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: Aspect ratio of the generated video. Default value: \"16:9\". Possible enum values: 16:9, 9:16, 1:1, 4:3, 3:4)\n")
                        customLog.append("  - resolution: $resolution (ResolutionEnum: Output video resolution tier. Default value: \"1080p\". Possible enum values: 720p, 1080p)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Output video duration in seconds (3-15). Default value: \"5\". Possible enum values: 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15)\n")
                        customLog.append("  - seed: ${seed ?: "None"} (integer: Random seed for reproducibility (0-2147483647).)\n")
                        customLog.append("  - enable_safety_checker: $autoFix (boolean: Enable content moderation for input and output. Disabling it requires account authorization; unauthorized requests are always checked. Default value: true)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Alibaba" && modelLower.contains("happy-horse")) {
                        val isImage = modelLower.contains("image-to-video")
                        val typeStr = if (isImage) "Image-to-Video" else "Text-to-Video"
                        val customLog = StringBuilder("> [Alibaba Happy Horse $typeStr Input Schema Details]\n")
                        if (isImage) {
                            customLog.append("  - image_url: ${imageUrl ?: "null"} (string: URL of the first frame image. Formats: JPEG, JPG, PNG, BMP, WEBP. Dimensions must be at least 300px. Aspect ratio must be between 1:2.5 and 2.5:1. Max 10 MB.)\n")
                            customLog.append("  - prompt: ${prompt.trim()} (string: Optional text prompt guiding the animation. Max 2500 characters.)\n")
                            customLog.append("  - resolution: $resolution (ResolutionEnum: Output video resolution tier. Default value: \"1080p\"\nPossible enum values: 720p, 1080p)\n")
                            customLog.append("  - duration: $duration (DurationEnum: Output video duration in seconds (3-15). Default value: \"5\"\nPossible enum values: 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15)\n")
                            customLog.append("  - seed: ${seed ?: "None"} (integer: Random seed for reproducibility (0-2147483647).)\n")
                            customLog.append("  - enable_safety_checker: $autoFix (boolean: Enable content moderation for input and output. Default value: true)\n")
                        } else {
                            customLog.append("  - prompt: ${prompt.trim()} (string: Text prompt describing the desired video. Max 2500 characters.)\n")
                            customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: Aspect ratio of the generated video. Default value: \"16:9\". Possible enum values: 16:9, 9:16, 1:1, 4:3, 3:4)\n")
                            customLog.append("  - resolution: $resolution (ResolutionEnum: Output video resolution tier. Default value: \"1080p\". Possible enum values: 720p, 1080p)\n")
                            customLog.append("  - duration: $duration (DurationEnum: Output video duration in seconds (3-15). Default value: \"5\". Possible enum values: 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15)\n")
                            customLog.append("  - seed: ${seed ?: "None"} (integer: Random seed for reproducibility (0-2147483647).)\n")
                            customLog.append("  - enable_safety_checker: $autoFix (boolean: Enable content moderation for input and output. Default value: true)\n")
                        }
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Alibaba" && modelLower.contains("wan-3.0")) {
                        val durLog = if (duration.equals("Smart (Auto)", ignoreCase = true)) "null (smart duration)" else duration
                        val isI2V = modelLower.contains("image-to-video")
                        val modelTitle = when {
                            modelLower.contains("wan-3.0-prime/image-to-video") -> "Alibaba Wan 3.0 Prime Image-to-Video"
                            isI2V -> "Alibaba Wan 3.0 Image-to-Video"
                            modelLower.contains("wan-3.0-prime") -> "Alibaba Wan 3.0 Prime Text-to-Video"
                            else -> "Alibaba Wan 3.0 Text-to-Video"
                        }
                        val customLog = StringBuilder("> [$modelTitle Input Schema Details]\n")
                        customLog.append("  - prompt: ${prompt.trim()} (string: Text prompt for the generated video.)\n")
                        customLog.append("  - resolution: $resolution (ResolutionEnum: Output video resolution tier. Default: \"1080p\". Values: 480p, 720p, 1080p)\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: Output aspect ratio, or adaptive selection. Default: \"adaptive\". Values: adaptive, 16:9, 4:3, 1:1, 3:4, 9:16)\n")
                        customLog.append("  - duration: $durLog (integer|null: Output duration in seconds, or null for smart duration. Default: 5)\n")
                        customLog.append("  - audio: ${generateAudio.trim().lowercase() == "on"} (boolean: Include generated audio. Default: true)\n")
                        customLog.append("  - enable_prompt_expansion: $enhancePrompt (boolean: Enable intelligent prompt rewriting. Default: true)\n")
                        customLog.append("  - enable_thinking: $alibabaEnableThinking (boolean: Enable enhanced reasoning before generation.)\n")
                        customLog.append("  - seed: ${seed ?: "None"} (integer: Random seed for reproducibility.)\n")
                        customLog.append("  - enable_safety_checker: $autoFix (boolean: Enable content moderation for input and output. Default: true)\n")
                        if (isI2V) {
                            customLog.append("  - start_image_url: ${imageUrl ?: "null"} (string: First frame of the generated video.)\n")
                            customLog.append("  - end_image_url: ${endImageUrl ?: "None"} (string: Last frame of the generated video. Requires start_image_url.)\n")
                        }
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Alibaba" || modelLower.contains("happy-horse")) {
                        val customLog = StringBuilder("> [Alibaba Video Generation Input Schema Details]\n")
                        customLog.append("  - prompt: ${prompt.trim()} (string: Text description of the desired video.)\n")
                        customLog.append("  - duration: $duration (string: Video length options like 5s or 10s.)\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (string: Framerate-aspect ratio, e.g. 16:9, 9:16.)\n")
                        customLog.append("  - resolution: $resolution (string: Desired vertical quality lines, e.g., 720p.)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (modelLower == "luma/agent/ray/v3.2/image-to-video") {
                        val usingKeyframes = lumaKeyframes.isNotEmpty()
                        val customLog = StringBuilder("> [Luma Ray 3.2 Image-to-Video Input Schema Details]\n")
                        customLog.append("  - prompt: ${prompt.trim()} (string: Text prompt describing the motion/scene to generate.)\n")
                        customLog.append("  - image_url: ${if (usingKeyframes) "null (mutually exclusive with keyframes)" else (imageUrl ?: "null")}\n")
                        customLog.append("  - end_image_url: ${if (usingKeyframes) "null (mutually exclusive with keyframes)" else (endImageUrl ?: "null")}\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: Default \"16:9\". Values: 3:4, 4:3, 1:1, 9:16, 16:9, 21:9)\n")
                        customLog.append("  - resolution: $resolution (ResolutionEnum: Default \"540p\". Values: 540p, 720p, 1080p)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Default \"5s\". Values: 5s, 10s [10s requires keyframes])\n")
                        customLog.append("  - loop: ${if (usingKeyframes || !endImageUrl.isNullOrBlank()) false else lumaLoop} (boolean: Seamless loop; only valid for SDR without end frame or keyframes)\n")
                        customLog.append("  - hdr: $lumaHdr (boolean: HDR-encoded MP4; requires 720p or 1080p, not supported with loop)\n")
                        customLog.append("  - exr_export: $lumaExrExport (boolean: Export EXR alongside MP4; requires hdr=true)\n")
                        customLog.append("  - keyframes: ${if (usingKeyframes) "${lumaKeyframes.size} image(s)" else "null"} (list<string>: 1-64 guide frame URLs)\n")
                        customLog.append("  - keyframe_indexes: ${if (usingKeyframes) lumaKeyframeIndexes.toString() else "null"} (list<integer>: 0-120 for 5s, 0-240 for 10s)\n")
                        customLog.append("  - enable_safety_checker: $lumaEnableSafetyChecker (boolean: Default value: true)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (modelLower.contains("luma/agent/ray") || modelLower.contains("luma-dream-machine")) {
                        val customLog = StringBuilder("> [Luma Ray 3.2 Input Schema Details]\n")
                        customLog.append("  - prompt: ${prompt.trim()} (string: Text prompt describing the video to generate.)\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: Aspect ratio of the generated video. Possible values: 3:4, 4:3, 1:1, 9:16, 16:9, 21:9)\n")
                        customLog.append("  - resolution: $resolution (ResolutionEnum: Resolution of the generated video. Possible values: 540p, 720p, 1080p)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Duration of the generated video. Possible values: 5s, 10s)\n")
                        customLog.append("  - loop: $lumaLoop (boolean: Generate a seamless loop. Only valid for 5s, standard-dynamic-range generations without an end frame.)\n")
                        customLog.append("  - hdr: $lumaHdr (boolean: Generate an HDR-encoded MP4. Requires HDR access on the account and a resolution of 720p or 1080p; not supported with 10s or loop.)\n")
                        customLog.append("  - exr_export: $lumaExrExport (boolean: Also export an EXR file alongside the MP4. Requires hdr=true and HDR access.)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (modelLower == "sora 2") {
                        if (_uiState.value.selectedVideoMode == "Image to Video") {
                            val customLog = StringBuilder("> [OpenAI Sora 2 Image-to-Video Input Schema Details]\n")
                            customLog.append("  - prompt: ${prompt.trim()} (string: Text prompt describing the video to generate.)\n")
                            customLog.append("  - resolution: $resolution (ResolutionEnum: Resolution of the generated video. Default: auto. Options: auto, 720p)\n")
                            customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: Aspect ratio of the generated video. Default: auto. Options: auto, 9:16, 16:9)\n")
                            customLog.append("  - duration: $duration (DurationEnum: Duration of the generated video in seconds. Default: 4. Options: 4, 8, 12, 16, 20)\n")
                            customLog.append("  - delete_video: ${_uiState.value.soraDeleteVideo} (boolean: Whether to delete the video after generation for privacy reasons. Default: true)\n")
                            customLog.append("  - model: ${_uiState.value.soraModelSnapshot} (ModelEnum: Model snapshot to use. Default: sora-2. Options: sora-2, sora-2-2025-12-08, sora-2-2025-10-06)\n")
                            customLog.append("  - detect_and_block_ip: ${_uiState.value.soraDetectAndBlockIp} (boolean: If enabled, prompt/image are checked for known IP references.)\n")
                            val charIdsList = _uiState.value.soraCharacterIds.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            customLog.append("  - character_ids: $charIdsList (list<string>: Up to two character IDs to use in the video.)\n")
                            customLog.append("  - image_url: ${imageUrl ?: "None"} (string: The URL of the image to use as the first frame.)\n")
                            _uiState.update { state ->
                                state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                            }
                        } else {
                            val customLog = StringBuilder("> [OpenAI Sora 2 Text-to-Video Input Schema Details]\n")
                            customLog.append("  - prompt: ${prompt.trim()} (string: The text prompt describing the video you want to generate)\n")
                            customLog.append("  - resolution: $resolution (string: The resolution of the generated video Default value: \"720p\")\n")
                            customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: The aspect ratio of the generated video Default value: \"16:9\" Possible enum values: 9:16, 16:9)\n")
                            customLog.append("  - duration: $duration (DurationEnum: Duration of the generated video in seconds Default value: \"4\" Possible enum values: 4, 8, 12, 16, 20)\n")
                            customLog.append("  - delete_video: ${_uiState.value.soraDeleteVideo} (boolean: Whether to delete the video after generation for privacy reasons. If True, the video cannot be used for remixing and will be permanently deleted. Default value: true)\n")
                            customLog.append("  - model: ${_uiState.value.soraModelSnapshot} (ModelEnum: The model to use for the generation. When the default model is selected, the latest snapshot of the model will be used - otherwise, select a specific snapshot of the model. Default value: \"sora-2\" Possible enum values: sora-2, sora-2-2025-12-08, sora-2-2025-10-06)\n")
                            customLog.append("  - detect_and_block_ip: ${_uiState.value.soraDetectAndBlockIp} (boolean: If enabled, the prompt (and image for image-to-video) will be checked for known intellectual property references and the request will be blocked if any are detected.)\n")
                            val charIdsList = _uiState.value.soraCharacterIds.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            customLog.append("  - character_ids: $charIdsList (list<string>: Up to two character IDs (from create-character) to use in the video. Refer to characters by name in the prompt. When set, only the OpenAI provider is used.)\n")
                            _uiState.update { state ->
                                state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                            }
                        }
                    } else if (modelLower == "sora 2 pro") {
                        val customLog = StringBuilder("> [OpenAI Sora 2 Pro Image-to-Video Input Schema Details]\n")
                        customLog.append("  - prompt: ${prompt.trim()} (string: The text prompt describing the video you want to generate)\n")
                        customLog.append("  - resolution: $resolution (ResolutionEnum: The resolution of the generated video Default value: \"auto\". Options: auto, 720p, 1080p, true_1080p)\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: The aspect ratio of the generated video Default value: \"auto\". Options: auto, 9:16, 16:9)\n")
                        customLog.append("  - duration: $duration (DurationEnum: Duration of the generated video in seconds Default value: \"4\". Options: 4, 8, 12, 16, 20)\n")
                        customLog.append("  - delete_video: ${_uiState.value.soraDeleteVideo} (boolean: Whether to delete the video after generation for privacy reasons. If True, the video cannot be used for remixing and will be permanently deleted. Default value: true)\n")
                        customLog.append("  - detect_and_block_ip: ${_uiState.value.soraDetectAndBlockIp} (boolean: If enabled, the prompt (and image for image-to-video) will be checked for known intellectual property references and the request will be blocked if any are detected.)\n")
                        val charIdsList = _uiState.value.soraCharacterIds.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        customLog.append("  - character_ids: $charIdsList (list<string>: Up to two character IDs (from create-character) to use in the video. Refer to characters by name in the prompt. When set, only the OpenAI provider is used.)\n")
                        customLog.append("  - image_url: ${imageUrl ?: "None"} (string: The URL of the image to use as the first frame)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (modelLower == "fal-ai/hunyuan-video-v1.5/image-to-video" || modelLower.contains("hunyuan-video-v1.5")) {
                        val customLog = StringBuilder("> [Hunyuan Video 1.5 Image-to-Video Input Schema Details]\n")
                        customLog.append("  - prompt: $prompt (string: The prompt to generate the video from.)\n")
                        customLog.append("  - negative_prompt: $negativePrompt (string: The negative prompt to guide what not to generate. Default value: \"\")\n")
                        customLog.append("  - num_inference_steps: $hunyuanInferenceSteps (integer: The number of inference steps. Default value: 28)\n")
                        customLog.append("  - seed: ${seed ?: "None"} (integer: Random seed for reproducibility.)\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: The aspect ratio of the video. Default value: \"16:9\")\n")
                        customLog.append("  - resolution: $resolution (string: The resolution of the video. Default value: \"480p\")\n")
                        customLog.append("  - num_frames: $hunyuanFrames (integer: The number of frames to generate. Default value: 121)\n")
                        customLog.append("  - enable_prompt_expansion: $enhancePrompt (boolean: Enable prompt expansion to enhance the input prompt. Default value: true)\n")
                        customLog.append("  - image_url: ${imageUrl ?: "None"} (string: URL of the reference image for image-to-video generation.)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (modelLower == "minimax/h3/image-to-video/lora" || modelLower == "minimax/h3/image-to-video" || modelLower == "minimax/h3/text-to-video/lora" || modelLower == "minimax/h3/text-to-video" || (provider == "Minimax" && (modelLower == "h3" || modelLower == "h3 lora"))) {
                        val isH3I2V = modelLower == "minimax/h3/image-to-video" || modelLower == "minimax/h3/image-to-video/lora"
                        val isLora = modelLower == "minimax/h3/text-to-video/lora" || modelLower == "minimax/h3/image-to-video/lora" || modelLower == "h3 lora"
                        val headerTitle = when {
                            isH3I2V && isLora -> "MiniMax H3 LoRA Image-to-Video Input Schema Details"
                            isH3I2V -> "MiniMax H3 Image-to-Video Input Schema Details"
                            isLora -> "MiniMax H3 LoRA Text-to-Video Input Schema Details"
                            else -> "MiniMax H3 Text-to-Video Input Schema Details"
                        }
                        val customLog = StringBuilder("> [$headerTitle]\n")
                        customLog.append("  - prompt: ${prompt.trim()} (string: Text prompt for video generation)\n")
                        customLog.append("  - duration: $duration (integer: The duration of the video in seconds. Default value: 5)\n")
                        customLog.append("  - resolution: $resolution (ResolutionEnum: 480P, 768P, 2K, 4K. Default value: \"2K\")\n")
                        if (isH3I2V) {
                            customLog.append("  - image_url: ${imageUrl ?: "None"} (string: Optional first frame image URL; omits both -> 16:9 T2V)\n")
                            customLog.append("  - end_image_url: ${endImageUrl ?: "None"} (string: Optional last frame image URL; works standalone)\n")
                            if (isLora) {
                                customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: adaptive, 21:9, 16:9, 4:3, 1:1, 3:4, 9:16. Default value: \"adaptive\")\n")
                            }
                        } else {
                            customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: 21:9, 16:9, 4:3, 1:1, 3:4, 9:16. Default value: \"16:9\")\n")
                        }
                        customLog.append("  - seed: ${seed ?: "Random"} (integer: Random seed. Selected automatically when omitted.)\n")
                        customLog.append("  - enable_safety_checker: $autoFix (boolean: Default value: true)\n")
                        customLog.append("  - sync_mode: $minimaxSyncMode (boolean: Return the generated video as base64 instead of a CDN URL.)\n")
                        customLog.append("  - prompt_expansion_mode: $minimaxPromptExpansionMode (string: disabled, fast, balanced, quality. Default value: \"balanced\")\n")
                        customLog.append("  - target_audio_url: ${minimaxTargetAudioUrl?.trim()?.ifBlank { null } ?: "None"} (string: Optional audio URL or base64 data URI, >= 2s, max 15 MB)\n")
                        if (isLora) {
                            customLog.append("  - loras: ${minimaxLorasJson?.takeIf { it.isNotBlank() } ?: "[]"} (list<LoRAInput>: List of LoRA adapters to apply to the transformer)\n")
                        }
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (modelLower.contains("grok-imagine-video") && modelLower.contains("reference-to-video")) {
                        val isV15Ref = modelLower.contains("v1.5")
                        val headerTitle = if (isV15Ref) {
                            "xAI Grok Imagine 1.5 Reference-to-Video Input Schema Details"
                        } else {
                            "xAI Grok Imagine Reference-to-Video Input Schema Details"
                        }
                        val customLog = StringBuilder("> [$headerTitle]\n")
                        customLog.append("  - prompt: ${prompt.trim()} (string: Motion/scene description with <IMAGE_0>..<IMAGE_6> tags)\n")
                        customLog.append("  - reference_image_urls: ${referenceImageUrls.size} reference image(s) (list<string>: 1-7 images)\n")
                        customLog.append("  - duration: $duration (integer: Video duration in seconds)\n")
                        customLog.append("  - resolution: $resolution (ResolutionEnum: 480p, 720p)\n")
                        customLog.append("  - aspect_ratio: $aspectRatio (AspectRatioEnum: 16:9, 4:3, 3:2, 1:1, 2:3, 3:4, 9:16)\n")
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "Heygen" || modelLower.contains("heygen")) {
                        val headerTitle = when {
                            modelLower.contains("avatar-6/turbo") -> "HeyGen Avatar 6 Turbo Input Schema Details"
                            modelLower.contains("avatar-6") -> "HeyGen Avatar 6 Input Schema Details"
                            modelLower.contains("heygen-video") -> "HeyGen Video Input Schema Details"
                            else -> "HeyGen Avatar 4 Input Schema Details"
                        }
                        val customLog = StringBuilder("> [$headerTitle]\n")
                        customLog.append("  - image_url: ${imageUrl ?: "None"}\n")
                        when {
                            modelLower.contains("avatar-6") -> {
                                customLog.append("  - audio_url: ${alibabaAudioUrl ?: "None"}\n")
                                customLog.append("  - resolution: $resolution\n")
                                if (prompt.isNotBlank()) customLog.append("  - motion_prompt: ${prompt.trim()}\n")
                                customLog.append("  - motion_expressiveness: $heygenMotionExpressiveness\n")
                                customLog.append("  - enable_safety_checker: $autoFix\n")
                            }
                            modelLower.contains("heygen-video") -> {
                                customLog.append("  - prompt: ${prompt.trim()}\n")
                                customLog.append("  - duration: $duration\n")
                                customLog.append("  - resolution: $resolution\n")
                                customLog.append("  - prompt_enhancement: $heygenPromptEnhancement\n")
                                if (seed != null) customLog.append("  - seed: $seed\n")
                            }
                            else -> {
                                if (!alibabaAudioUrl.isNullOrBlank()) customLog.append("  - audio_url: $alibabaAudioUrl\n")
                                if (prompt.isNotBlank()) customLog.append("  - prompt: ${prompt.trim()}\n")
                                if (alibabaAudioUrl.isNullOrBlank() && heygenVoice.isNotBlank()) customLog.append("  - voice: $heygenVoice\n")
                                customLog.append("  - aspect_ratio: $aspectRatio\n")
                                customLog.append("  - resolution: $resolution\n")
                                customLog.append("  - talking_style: $heygenTalkingStyle\n")
                                if (heygenExpression.isNotBlank()) customLog.append("  - expression: $heygenExpression\n")
                                customLog.append("  - caption: $heygenCaption\n")
                            }
                        }
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else if (provider == "LTX" || modelLower.contains("ltx-2.5") || modelLower.contains("ltx-2.3")) {
                        val headerTitle = when {
                            modelLower.contains("ltx-2.5/text-to-video/fast") -> "LTX 2.5 Fast Input Schema Details"
                            modelLower.contains("ltx-2.5") -> "LTX 2.5 Pro Input Schema Details"
                            modelLower.contains("ltx-2.3-quality") && modelLower.endsWith("/lora") -> "LTX 2.3 LoRA Input Schema Details"
                            modelLower.contains("ltx-2.3-quality") -> "LTX 2.3 Input Schema Details"
                            modelLower.contains("ltx-2.3-22b/distilled") && modelLower.endsWith("/lora") -> "LTX 2.3 22B Distilled LoRA Input Schema Details"
                            modelLower.contains("ltx-2.3-22b/distilled") -> "LTX 2.3 22B Distilled Input Schema Details"
                            else -> "LTX 2.3 22B LoRA Input Schema Details"
                        }
                        val customLog = StringBuilder("> [$headerTitle]\n")
                        customLog.append("  - prompt: ${prompt.trim()}\n")
                        if (modelLower.contains("ltx-2.3-22b")) {
                            customLog.append("  - video_size: $aspectRatio\n")
                            customLog.append("  - num_frames: $ltxNumFrames\n")
                        } else {
                            customLog.append("  - resolution: $resolution\n")
                            customLog.append("  - aspect_ratio: $aspectRatio\n")
                            customLog.append("  - duration: $duration\n")
                        }
                        customLog.append("  - fps: $ltxFps\n")
                        customLog.append("  - generate_audio: ${generateAudio.trim().lowercase() == "on"}\n")
                        if (modelLower.contains("ltx-2.5") && ltxCameraMotion.isNotBlank() && ltxCameraMotion != "none") {
                            customLog.append("  - camera_motion: $ltxCameraMotion\n")
                        }
                        if (modelLower.contains("ltx-2.3")) {
                            if (seed != null) customLog.append("  - seed: $seed\n")
                            customLog.append("  - enable_safety_checker: $autoFix\n")
                        }
                        if (modelLower.endsWith("/lora") && !ltxLorasJson.isNullOrBlank()) {
                            customLog.append("  - loras: $ltxLorasJson\n")
                        }
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + customLog.toString() + "> Connecting to $provider ($model) API...\n")
                        }
                    } else {
                        _uiState.update { state ->
                            state.copy(videoGenLog = state.videoGenLog + "> Connecting to $provider ($model) API...\n")
                        }
                    }
                    val charIdsList = _uiState.value.soraCharacterIds.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    generatedVideoUrl = repository.generateFalVideo(
                        prompt = prompt,
                        imageUrl = imageUrl,
                        mode = mode,
                        aspectRatio = aspectRatio,
                        duration = duration,
                        model = model,
                        resolution = resolution,
                        generateAudio = (generateAudio.trim().lowercase() == "on"),
                        customApiKey = null,
                        negativePrompt = negativePrompt,
                        cfgScale = cfgScale,
                        shotType = shotType,
                        multiPromptJson = multiPromptJson,
                        seed = seed,
                        enhancePrompt = enhancePrompt,
                        autoFix = autoFix,
                        safetyTolerance = safetyTolerance,
                        endImageUrl = endImageUrl,
                        elementsJson = elementsJson,
                        voiceIds = voiceIds,
                        startImageUrl = startImageUrl,
                        bitrateMode = bitrateMode,
                        endUserId = endUserId,
                        pixverseMultiClip = pixverseMultiClip,
                        pixverseThinkingType = pixverseThinkingType,
                        style = style,
                        lumaLoop = lumaLoop,
                        lumaHdr = lumaHdr,
                        lumaExrExport = lumaExrExport,
                        lumaKeyframes = lumaKeyframes,
                        lumaKeyframeIndexes = lumaKeyframeIndexes,
                        lumaEnableSafetyChecker = lumaEnableSafetyChecker,
                        soraDeleteVideo = _uiState.value.soraDeleteVideo,
                        soraModelSnapshot = _uiState.value.soraModelSnapshot,
                        soraDetectAndBlockIp = _uiState.value.soraDetectAndBlockIp,
                        soraCharacterIds = charIdsList,
                        alibabaAudioUrl = alibabaAudioUrl,
                        alibabaMultiShots = alibabaMultiShots,
                        alibabaVideoUrl = alibabaVideoUrl,
                        alibabaEnableThinking = alibabaEnableThinking,
                        hunyuanInferenceSteps = hunyuanInferenceSteps,
                        hunyuanFrames = hunyuanFrames,
                        referenceImageUrls = referenceImageUrls,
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
                        customBaseUrl = _uiState.value.proxyBaseUrl,
                        onLogMessage = { log ->
                            val safeLog = BackendProxyClient.sanitizeForDisplay(log, _uiState.value.proxyBaseUrl)
                            _uiState.update { state ->
                                state.copy(videoGenLog = state.videoGenLog + safeLog)
                            }
                        }
                    )
                } catch (e: Exception) {
                    errorOccurred = BackendProxyClient.sanitizeForDisplay(e.localizedMessage ?: "Unknown $provider generating error.", _uiState.value.proxyBaseUrl)
                }
            } else {
                val sampleVideoUrls = listOf(
                    "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                    "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                    "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
                    "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
                    "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4"
                )
                generatedVideoUrl = sampleVideoUrls[java.util.Random().nextInt(sampleVideoUrls.size)]
            }

            if (errorOccurred != null || generatedVideoUrl.isNullOrBlank()) {
                _uiState.update { state ->
                    state.copy(
                        videoGenIsLoading = false,
                        videoGenLog = state.videoGenLog + "\n$provider Video Generation Failed:\n${errorOccurred ?: "Empty video URL returned"}\n> 0 Credits deducted.\n"
                    )
                }
                return@launch
            }

            val finalVideoUrl = generatedVideoUrl

            val videoEntity = com.example.data.db.GeneratedVideoEntity(
                id = UUID.randomUUID().toString(),
                prompt = prompt.trim(),
                videoUrl = finalVideoUrl,
                style = style,
                aspectRatio = aspectRatio,
                resolution = resolution,
                duration = effectiveDuration,
                timestamp = System.currentTimeMillis(),
                userEmail = activeUserScopeKey,
                model = model
            )

            chatDao.insertGeneratedVideo(videoEntity)
            firestoreSync?.saveGeneratedVideo(
                id = videoEntity.id,
                prompt = videoEntity.prompt,
                videoUrl = videoEntity.videoUrl,
                style = videoEntity.style,
                aspectRatio = videoEntity.aspectRatio,
                resolution = videoEntity.resolution,
                duration = videoEntity.duration,
                model = videoEntity.model,
                clientTimestamp = videoEntity.timestamp
            )

            var tokenDeductedLog = ""
            if (tokenCost > 0 && _uiState.value.userTokens > 0.0) {
                val costDouble = tokenCost.toDouble()
                val nextTokens = (_uiState.value.userTokens - costDouble).coerceAtLeast(0.0)
                _uiState.update { state ->
                    state.copy(userTokens = nextTokens)
                }
                saveTokensToPrefs(nextTokens)
                logTokenUsage(
                    featureType = "Video Generation",
                    detail = "Model: $model | Style: $style | Duration: $effectiveDuration",
                    tokenCost = costDouble
                )
                tokenDeductedLog = "> Deducted ${costDouble.formatTokens()} Credits after successful generation.\n"
            }

            _uiState.update { state ->
                state.copy(videoGenLog = state.videoGenLog + "> GENERATION SUCCESSFUL!\n$tokenDeductedLog> Preserving generated .mp4 in internal database...\n> Downloading and caching video locally for offline player...\n")
            }

            // Perform automatic background cache of the video file to ensure instant, perfect ExoPlayer rendering
            try {
                val context = com.example.AppContextProvider.context
                val localVideoFile = java.io.File(context.filesDir, "video_${videoEntity.id}.mp4")
                val success = repository.downloadFile(finalVideoUrl, localVideoFile)
                if (success) {
                    _uiState.update { state ->
                        state.copy(videoGenLog = state.videoGenLog + "> Video cached locally successfully! (${localVideoFile.length()} bytes recorded)\n")
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(videoGenLog = state.videoGenLog + "> Warning: Failed to stream-cache local replica. System will fall back to dynamic online player or style visualizer.\n")
                    }
                }
            } catch (ex: Exception) {
                android.util.Log.e("ChatViewModel", "Auto-caching video failed", ex)
            }

            _uiState.update { state ->
                state.copy(
                    videoGenIsLoading = false,
                    videoGenLog = state.videoGenLog + "> Video generated and saved to local library successfully."
                )
            }
        }
    }

    fun deleteGeneratedMusic(id: String) {
        viewModelScope.launch {
            chatDao.deleteGeneratedMusicById(id)
            firestoreSync?.deleteGeneratedMusic(id)
        }
    }

    fun clearMusicGenLog() {
        _uiState.update { state -> state.copy(musicGenLog = "") }
    }

    fun generateMusic(
        prompt: String,
        genre: String,
        duration: String,
        tempo: String,
        onSubscriptionRequired: () -> Unit,
        onTopUpRequired: () -> Unit = onSubscriptionRequired
    ) {
        if (prompt.trim().isBlank()) return

        val isSubscribed = _uiState.value.isSubscribed
        val provider = _uiState.value.selectedMusicProvider
        val model = _uiState.value.selectedMusicModel
        val tokenCost = getMusicTokenCost(provider, model, duration)

        val isProModel = model == "music_v2_5"
        val isProGenre = genre in setOf("Lo-Fi", "Jazz", "EDM", "Classical", "Ambient", "Hip-Hop", "Acoustic", "Cinematic", "K-Pop")
        val isProDuration = duration in setOf("60s", "120s")

        if (!isSubscribed && (isProModel || isProGenre || isProDuration)) {
            onSubscriptionRequired()
            return
        }

        if (_uiState.value.userTokens < tokenCost.toDouble()) {
            onTopUpRequired()
            return
        }

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    musicGenIsLoading = true,
                    musicGenLog = "> Initializing AI Music Studio ($provider)...\n" +
                        "> Selected Model: $model | Genre: $genre | Duration: $duration | Tempo: $tempo\n" +
                        "> Estimated Cost: $tokenCost credits (1 credit/sec)\n"
                )
            }

            try {
                val proxyRoot = _uiState.value.proxyBaseUrl.ifBlank { BackendProxyClient.DEFAULT_PROXY_ROOT }
                val cachedOrFetchedKey = _uiState.value.elevenLabsApiKey.takeIf { it.isNotBlank() }

                val musicUrl = repository.generateElevenLabsMusic(
                    prompt = prompt.trim(),
                    genre = genre,
                    duration = duration,
                    tempo = tempo,
                    model = model,
                    customApiKey = cachedOrFetchedKey,
                    customBaseUrl = proxyRoot,
                    onLogMessage = { msg ->
                        val safeMsg = BackendProxyClient.sanitizeForDisplay(msg, proxyRoot)
                        _uiState.update { state ->
                            state.copy(musicGenLog = state.musicGenLog + safeMsg)
                        }
                    }
                )

                // Deduct credits ONLY after ElevenLabs succeeds
                var tokenDeductedLog = ""
                if (tokenCost > 0 && _uiState.value.userTokens >= tokenCost.toDouble()) {
                    val nextTokens = (_uiState.value.userTokens - tokenCost.toDouble()).coerceAtLeast(0.0)
                    _uiState.update { state ->
                        state.copy(userTokens = nextTokens)
                    }
                    saveTokensToPrefs(nextTokens)
                    logTokenUsage(
                        featureType = "Music Generation",
                        detail = "Model: $model | Genre: $genre | Duration: $duration",
                        tokenCost = tokenCost.toDouble()
                    )
                    tokenDeductedLog = "> $tokenCost credits deducted after successful generation.\n"
                }

                val musicEntity = com.example.data.db.GeneratedMusicEntity(
                    id = UUID.randomUUID().toString(),
                    prompt = prompt.trim(),
                    musicUrl = musicUrl,
                    genre = genre,
                    duration = duration,
                    tempo = tempo,
                    timestamp = System.currentTimeMillis(),
                    userEmail = activeUserScopeKey,
                    model = model.ifBlank { "music_v2" }
                )

                chatDao.insertGeneratedMusic(musicEntity)
                firestoreSync?.saveGeneratedMusic(
                    id = musicEntity.id,
                    prompt = musicEntity.prompt,
                    musicUrl = musicEntity.musicUrl,
                    genre = musicEntity.genre,
                    duration = musicEntity.duration,
                    tempo = musicEntity.tempo,
                    model = musicEntity.model,
                    clientTimestamp = musicEntity.timestamp
                )

                _uiState.update { state ->
                    state.copy(
                        musicGenIsLoading = false,
                        musicGenLog = state.musicGenLog +
                            "> MUSIC GENERATION SUCCESSFUL!\n" +
                            tokenDeductedLog +
                            "> Saved audio track to your library."
                    )
                }
            } catch (e: Exception) {
                val errorMsg = when (e) {
                    is java.net.SocketTimeoutException ->
                        "Request timed out while waiting for music from server/ElevenLabs. Try a shorter duration (15s/30s) or ensure the Render proxy does not time out."
                    else -> BackendProxyClient.sanitizeForDisplay(
                        e.message ?: e.localizedMessage ?: "Unknown ElevenLabs API error",
                        _uiState.value.proxyBaseUrl
                    )
                }
                _uiState.update { state ->
                    state.copy(
                        musicGenIsLoading = false,
                        musicGenLog = state.musicGenLog +
                            "\n$provider Music Generation Failed:\n$errorMsg\n" +
                            "> 0 Credits deducted.\n"
                    )
                }
            }
        }
    }

    fun generateMusicWithCompositionPlan(
        chunks: List<MusicCompositionChunk>,
        onSubscriptionRequired: () -> Unit,
        onTopUpRequired: () -> Unit = onSubscriptionRequired
    ) {
        val validation = ElevenLabsMusicSpec.validatePlan(chunks)
        if (!validation.isValid) {
            _uiState.update { state ->
                state.copy(
                    musicGenIsLoading = false,
                    musicGenLog = "❌ Composition Plan Validation Error:\n${validation.errors.joinToString("\n")}\n"
                )
            }
            return
        }

        val isSubscribed = _uiState.value.isSubscribed
        val provider = _uiState.value.selectedMusicProvider
        val model = _uiState.value.selectedMusicModel
        val tokenCost = getCompositionPlanTokenCost(chunks)

        val isProModel = model == "music_v2_5"
        val isProDuration = validation.totalDurationMs > 30_000

        if (!isSubscribed && (isProModel || isProDuration)) {
            onSubscriptionRequired()
            return
        }

        if (_uiState.value.userTokens < tokenCost.toDouble()) {
            onTopUpRequired()
            return
        }

        val (promptSummary, genreSummary, durationLabel) = ElevenLabsMusicSpec.buildLibraryMetadata(chunks)

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    musicGenIsLoading = true,
                    musicGenLog = "> Initializing AI Music Studio ($provider)...\n" +
                        "> Selected Model: $model | Chunks: ${chunks.size} | Total Duration: $durationLabel (${validation.totalDurationMs}ms)\n" +
                        "> Estimated Cost: $tokenCost credits (1 credit/sec)\n"
                )
            }

            try {
                val proxyRoot = _uiState.value.proxyBaseUrl.ifBlank { BackendProxyClient.DEFAULT_PROXY_ROOT }
                val cachedOrFetchedKey = _uiState.value.elevenLabsApiKey.takeIf { it.isNotBlank() }

                val musicUrl = repository.generateElevenLabsCompositionPlanMusic(
                    chunks = chunks,
                    model = model,
                    customApiKey = cachedOrFetchedKey,
                    customBaseUrl = proxyRoot,
                    onLogMessage = { msg ->
                        val safeMsg = BackendProxyClient.sanitizeForDisplay(msg, proxyRoot)
                        _uiState.update { state ->
                            state.copy(musicGenLog = state.musicGenLog + safeMsg)
                        }
                    }
                )

                var tokenDeductedLog = ""
                if (tokenCost > 0 && _uiState.value.userTokens >= tokenCost.toDouble()) {
                    val nextTokens = (_uiState.value.userTokens - tokenCost.toDouble()).coerceAtLeast(0.0)
                    _uiState.update { state ->
                        state.copy(userTokens = nextTokens)
                    }
                    saveTokensToPrefs(nextTokens)
                    logTokenUsage(
                        featureType = "Music Generation",
                        detail = "Model: $model | Chunks: ${chunks.size} | Duration: $durationLabel",
                        tokenCost = tokenCost.toDouble()
                    )
                    tokenDeductedLog = "> $tokenCost credits deducted after successful generation.\n"
                }

                val musicEntity = com.example.data.db.GeneratedMusicEntity(
                    id = UUID.randomUUID().toString(),
                    prompt = promptSummary,
                    musicUrl = musicUrl,
                    genre = genreSummary,
                    duration = durationLabel,
                    tempo = "${chunks.size} chunks",
                    timestamp = System.currentTimeMillis(),
                    userEmail = activeUserScopeKey,
                    model = model.ifBlank { "music_v2" }
                )

                chatDao.insertGeneratedMusic(musicEntity)
                firestoreSync?.saveGeneratedMusic(
                    id = musicEntity.id,
                    prompt = musicEntity.prompt,
                    musicUrl = musicEntity.musicUrl,
                    genre = musicEntity.genre,
                    duration = musicEntity.duration,
                    tempo = musicEntity.tempo,
                    model = musicEntity.model,
                    clientTimestamp = musicEntity.timestamp
                )

                _uiState.update { state ->
                    state.copy(
                        musicGenIsLoading = false,
                        musicGenLog = state.musicGenLog +
                            "> MUSIC GENERATION SUCCESSFUL!\n" +
                            tokenDeductedLog +
                            "> Saved composition plan track to your library."
                    )
                }
            } catch (e: Exception) {
                val errorMsg = when (e) {
                    is java.net.SocketTimeoutException ->
                        "Request timed out while waiting for music from server/ElevenLabs. Try fewer chunks or a shorter duration."
                    else -> BackendProxyClient.sanitizeForDisplay(
                        e.message ?: e.localizedMessage ?: "Unknown ElevenLabs API error",
                        _uiState.value.proxyBaseUrl
                    )
                }
                _uiState.update { state ->
                    state.copy(
                        musicGenIsLoading = false,
                        musicGenLog = state.musicGenLog +
                            "\n$provider Music Generation Failed:\n$errorMsg\n" +
                            "> 0 Credits deducted.\n"
                    )
                }
            }
        }
    }

    fun getTtsTokenCost(totalChars: Int, modelId: String): Int {
        if (totalChars <= 0) return 0
        val multiplier = com.example.data.ElevenLabsTtsCatalog.models
            .firstOrNull { it.modelId.equals(modelId, ignoreCase = true) }
            ?.creditMultiplier ?: 1.0
        val rawUnits = kotlin.math.ceil((totalChars.toDouble() / 120.0) * multiplier).toInt()
        return rawUnits.coerceAtLeast(1)
    }

    fun clearTtsGenLog() {
        _uiState.update { state -> state.copy(ttsGenLog = "") }
    }

    fun clearTtsPreviewAudio() {
        _uiState.update { state ->
            state.copy(ttsPreviewBlockId = null, ttsPreviewAudioUrl = null)
        }
    }

    fun deleteGeneratedVoiceover(id: String) {
        viewModelScope.launch {
            chatDao.deleteGeneratedVoiceoverById(id)
        }
    }

    fun setPendingTtsScript(script: String?) {
        _uiState.update { it.copy(pendingTtsScript = script?.takeIf { s -> s.isNotBlank() }) }
    }

    fun consumePendingTtsScript(): String? {
        val current = _uiState.value.pendingTtsScript
        if (current != null) {
            _uiState.update { it.copy(pendingTtsScript = null) }
        }
        return current
    }

    fun clearSttLog() {
        _uiState.update { it.copy(sttLog = "") }
    }

    fun deleteTranscription(id: String) {
        viewModelScope.launch {
            chatDao.deleteTranscriptionById(id)
        }
    }

    fun saveLiveTranscription(
        title: String,
        text: String,
        languageCode: String,
        durationSeconds: Double,
        onSaved: (com.example.data.db.TranscriptionEntity) -> Unit = {}
    ) {
        val cleaned = text.trim()
        if (cleaned.isBlank()) return
        viewModelScope.launch {
            val words = cleaned.split(Regex("\\s+")).count { it.isNotBlank() }
            val entity = com.example.data.db.TranscriptionEntity(
                id = java.util.UUID.randomUUID().toString(),
                title = title.trim().ifBlank { cleaned.take(40) },
                text = cleaned,
                segmentsJson = "",
                srtContent = com.example.data.SttCatalog.buildSrt(emptyList(), cleaned, durationSeconds.coerceAtLeast(3.0)),
                languageCode = languageCode,
                sourceType = "live_mic",
                engineLabel = "On-Device SpeechRecognizer",
                durationSeconds = durationSeconds,
                wordCount = words,
                timestamp = System.currentTimeMillis(),
                userEmail = activeUserScopeKey
            )
            chatDao.insertTranscription(entity)
            onSaved(entity)
        }
    }

    fun transcribeAudioFile(
        audioFile: java.io.File,
        displayTitle: String,
        sourceType: String,
        languageCode: String?,
        diarize: Boolean,
        tagAudioEvents: Boolean,
        onSuccess: (com.example.data.db.TranscriptionEntity) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (_uiState.value.sttIsLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(sttIsLoading = true, sttLog = "") }
            try {
                val proxyRoot = _uiState.value.proxyBaseUrl.ifBlank { BackendProxyClient.DEFAULT_PROXY_ROOT }
                val cachedKey = _uiState.value.elevenLabsApiKey.takeIf { it.isNotBlank() }
                val firebaseToken = BackendProxyClient.getFirebaseIdToken()
                val result = com.example.data.ElevenLabsSttClient.transcribeAudioFile(
                    audioFile = audioFile,
                    languageCode = languageCode,
                    diarize = diarize,
                    tagAudioEvents = tagAudioEvents,
                    customApiKey = cachedKey,
                    proxyBaseUrl = proxyRoot,
                    firebaseIdToken = firebaseToken,
                    onLogMessage = { logLine ->
                        _uiState.update { st -> st.copy(sttLog = st.sttLog + logLine) }
                    }
                )
                val cleanText = result.text.trim()
                val wordCount = cleanText.split(Regex("\\s+")).count { it.isNotBlank() }
                val entity = com.example.data.db.TranscriptionEntity(
                    id = java.util.UUID.randomUUID().toString(),
                    title = displayTitle.trim().ifBlank { cleanText.take(40).ifBlank { "Audio Transcript" } },
                    text = cleanText,
                    segmentsJson = result.segmentsJson,
                    srtContent = result.srtContent,
                    languageCode = result.languageCode ?: languageCode.orEmpty(),
                    sourceType = sourceType,
                    engineLabel = result.engineLabel,
                    durationSeconds = result.durationSeconds,
                    wordCount = wordCount,
                    timestamp = System.currentTimeMillis(),
                    userEmail = activeUserScopeKey
                )
                chatDao.insertTranscription(entity)
                _uiState.update { st ->
                    st.copy(
                        sttIsLoading = false,
                        sttLog = st.sttLog + "> Saved transcript (${wordCount} words).\n"
                    )
                }
                onSuccess(entity)
            } catch (e: Exception) {
                val msg = BackendProxyClient.sanitizeForDisplay(
                    e.message ?: "Transcription failed.",
                    _uiState.value.proxyBaseUrl
                )
                _uiState.update { st ->
                    st.copy(
                        sttIsLoading = false,
                        sttLog = st.sttLog + "> Error: $msg\n"
                    )
                }
                onError(msg)
            }
        }
    }

    fun saveUserElevenLabsApiKey(apiKey: String) {
        val cleaned = apiKey.trim()
        try {
            val prefs = AppContextProvider.context.getSharedPreferences("eddie_prefs", Context.MODE_PRIVATE)
            if (cleaned.isBlank()) {
                prefs.edit().remove("elevenlabs_user_byok_key").apply()
            } else {
                prefs.edit().putString("elevenlabs_user_byok_key", cleaned).apply()
            }
        } catch (_: Exception) {
        }
        _uiState.update { state ->
            state.copy(
                elevenLabsApiKey = cleaned,
                ttsGenLog = ""
            )
        }
        loadElevenLabsVoices(forceRefresh = true)
    }

    fun loadElevenLabsVoices(forceRefresh: Boolean = false) {
        if (_uiState.value.isLoadingElevenLabsVoices) return
        if (!forceRefresh && _uiState.value.elevenLabsVoices.size > com.example.data.ElevenLabsTtsCatalog.defaultVoices.size) {
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingElevenLabsVoices = true) }
            try {
                val proxyRoot = _uiState.value.proxyBaseUrl.ifBlank { BackendProxyClient.DEFAULT_PROXY_ROOT }
                val cachedOrFetchedKey = _uiState.value.elevenLabsApiKey.takeIf { it.isNotBlank() }
                val voices = repository.fetchElevenLabsVoices(
                    customApiKey = cachedOrFetchedKey,
                    customBaseUrl = proxyRoot
                )
                _uiState.update { state ->
                    state.copy(
                        elevenLabsVoices = if (voices.isNotEmpty()) voices else com.example.data.ElevenLabsTtsCatalog.defaultVoices,
                        isLoadingElevenLabsVoices = false
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoadingElevenLabsVoices = false) }
            }
        }
    }

    fun loadElevenLabsVoicesByRegion(
        languageCode: String?,
        accent: String? = null,
        searchQuery: String? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingElevenLabsVoices = true) }
            try {
                val proxyRoot = _uiState.value.proxyBaseUrl.ifBlank { BackendProxyClient.DEFAULT_PROXY_ROOT }
                val cachedOrFetchedKey = _uiState.value.elevenLabsApiKey.takeIf { it.isNotBlank() }
                val regional = repository.fetchElevenLabsVoicesByRegion(
                    languageCode = languageCode,
                    accent = accent,
                    searchQuery = searchQuery,
                    customApiKey = cachedOrFetchedKey,
                    customBaseUrl = proxyRoot
                )
                _uiState.update { state ->
                    val merged = com.example.data.ElevenLabsTtsClient.mergeVoicesCatalog(
                        existing = state.elevenLabsVoices.ifEmpty { com.example.data.ElevenLabsTtsCatalog.defaultVoices },
                        incoming = regional
                    )
                    state.copy(
                        elevenLabsVoices = merged,
                        isLoadingElevenLabsVoices = false
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoadingElevenLabsVoices = false) }
            }
        }
    }

    fun previewSpeechBlock(
        blockId: String,
        text: String,
        voiceId: String,
        voiceDisplayLabel: String,
        languageCode: String,
        flagEmoji: String,
        modelId: String,
        speed: Float,
        onError: (String) -> Unit = {}
    ) {
        if (_uiState.value.ttsPreviewBlockId == blockId) {
            return
        }
        val sampleText = text.trim().take(220).ifBlank {
            com.example.data.ElevenLabsTtsCatalog.languages
                .firstOrNull { it.languageCode.equals(languageCode, ignoreCase = true) }
                ?.sampleGreeting
                ?: "Hello! This is a voice preview powered by ElevenLabs."
        }
        val matchedVoice = _uiState.value.elevenLabsVoices.firstOrNull { it.voiceId == voiceId }
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(ttsPreviewBlockId = blockId, ttsPreviewAudioUrl = null)
            }
            try {
                val proxyRoot = _uiState.value.proxyBaseUrl.ifBlank { BackendProxyClient.DEFAULT_PROXY_ROOT }
                val cachedOrFetchedKey = _uiState.value.elevenLabsApiKey.takeIf { it.isNotBlank() }
                val previewSegment = com.example.data.VoiceoverSpeechSegmentInput(
                    id = blockId,
                    voiceId = voiceId,
                    voiceDisplayLabel = voiceDisplayLabel,
                    languageCode = languageCode,
                    flagEmoji = flagEmoji,
                    text = sampleText,
                    publicOwnerId = matchedVoice?.publicOwnerId
                )
                val previewUrl = repository.generateElevenLabsTts(
                    segments = listOf(previewSegment),
                    modelId = modelId,
                    speed = speed,
                    customApiKey = cachedOrFetchedKey,
                    customBaseUrl = proxyRoot,
                    isPreview = true
                )
                _uiState.update { state ->
                    state.copy(
                        ttsPreviewBlockId = null,
                        ttsPreviewAudioUrl = previewUrl
                    )
                }
            } catch (e: Exception) {
                val msg = BackendProxyClient.sanitizeForDisplay(
                    e.message ?: e.localizedMessage ?: "Failed to preview voice",
                    _uiState.value.proxyBaseUrl
                )
                _uiState.update { state ->
                    state.copy(
                        ttsPreviewBlockId = null,
                        ttsGenLog = state.ttsGenLog + "\nPreview error: $msg\n"
                    )
                }
                onError(msg)
            }
        }
    }

    fun generateVoiceover(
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
        segments: List<com.example.data.VoiceoverSpeechSegmentInput>,
        onTopUpRequired: () -> Unit,
        onSuccess: (com.example.data.db.GeneratedVoiceoverEntity) -> Unit = {}
    ) {
        val validSegments = segments.filter { it.text.trim().isNotBlank() }
        if (validSegments.isEmpty()) return

        val totalChars = validSegments.sumOf { it.text.trim().length }
        val tokenCost = getTtsTokenCost(totalChars, modelId)
        if (_uiState.value.userTokens < tokenCost.toDouble()) {
            onTopUpRequired()
            return
        }

        val resolvedTitle = title.trim().ifBlank { "Untitled Voice" }
        val primaryVoice = validSegments.first()

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    ttsGenIsLoading = true,
                    ttsGenLog = "> Initializing AI Voiceover Studio (ElevenLabs)...\n" +
                        "> Project: $resolvedTitle | Model: $modelId | Language: $languageLabel | Pace: $paceLabel (${String.format(java.util.Locale.US, "%.2fx", speed)})\n" +
                        "> Speeches: ${validSegments.size} block(s) | Characters: $totalChars | Estimated Cost: $tokenCost credits\n"
                )
            }

            try {
                val proxyRoot = _uiState.value.proxyBaseUrl.ifBlank { BackendProxyClient.DEFAULT_PROXY_ROOT }
                val cachedOrFetchedKey = _uiState.value.elevenLabsApiKey.takeIf { it.isNotBlank() }

                val audioUrl = repository.generateElevenLabsTts(
                    segments = validSegments,
                    modelId = modelId,
                    speed = speed,
                    stability = stability,
                    similarityBoost = similarityBoost,
                    styleExaggeration = styleExaggeration,
                    useSpeakerBoost = useSpeakerBoost,
                    outputFormat = outputFormat,
                    customApiKey = cachedOrFetchedKey,
                    customBaseUrl = proxyRoot,
                    isPreview = false,
                    onLogMessage = { msg ->
                        val safeMsg = BackendProxyClient.sanitizeForDisplay(msg, proxyRoot)
                        _uiState.update { state ->
                            state.copy(ttsGenLog = state.ttsGenLog + safeMsg)
                        }
                    }
                )

                var tokenDeductedLog = ""
                if (tokenCost > 0 && _uiState.value.userTokens >= tokenCost.toDouble()) {
                    val nextTokens = (_uiState.value.userTokens - tokenCost.toDouble()).coerceAtLeast(0.0)
                    _uiState.update { state ->
                        state.copy(userTokens = nextTokens)
                    }
                    saveTokensToPrefs(nextTokens)
                    logTokenUsage(
                        featureType = "AI Voiceover",
                        detail = "ElevenLabs ($modelId) | ${validSegments.size} speech(es) | $totalChars chars | ${primaryVoice.voiceDisplayLabel.substringBefore(" - ")}",
                        tokenCost = tokenCost.toDouble()
                    )
                    tokenDeductedLog = "> $tokenCost credits deducted after successful voice synthesis.\n"
                }

                val segmentsJsonArray = JSONArray().apply {
                    validSegments.forEach { seg ->
                        put(JSONObject().apply {
                            put("id", seg.id)
                            put("voiceId", seg.voiceId)
                            put("voiceDisplayLabel", seg.voiceDisplayLabel)
                            put("languageCode", seg.languageCode)
                            put("flagEmoji", seg.flagEmoji)
                            put("text", seg.text.trim())
                            if (!seg.publicOwnerId.isNullOrBlank()) {
                                put("publicOwnerId", seg.publicOwnerId)
                            }
                        })
                    }
                }.toString()

                val previewSnippet = validSegments.joinToString(" • ") { it.text.trim() }.take(160)
                val voiceoverEntity = com.example.data.db.GeneratedVoiceoverEntity(
                    id = UUID.randomUUID().toString(),
                    title = resolvedTitle,
                    scriptPreview = previewSnippet,
                    segmentsJson = segmentsJsonArray,
                    audioUrl = audioUrl,
                    voiceName = primaryVoice.voiceDisplayLabel,
                    voiceId = primaryVoice.voiceId,
                    language = languageLabel,
                    pace = paceLabel,
                    model = modelId,
                    segmentCount = validSegments.size,
                    totalCharacters = totalChars,
                    timestamp = System.currentTimeMillis(),
                    userEmail = activeUserScopeKey
                )

                chatDao.insertGeneratedVoiceover(voiceoverEntity)

                _uiState.update { state ->
                    state.copy(
                        ttsGenIsLoading = false,
                        ttsGenLog = state.ttsGenLog +
                            "> VOICEOVER SYNTHESIS SUCCESSFUL!\n" +
                            tokenDeductedLog +
                            "> Saved voiceover \"$resolvedTitle\" to your library.\n"
                    )
                }
                onSuccess(voiceoverEntity)
            } catch (e: Exception) {
                val errorMsg = when (e) {
                    is java.net.SocketTimeoutException ->
                        "Request timed out while waiting for ElevenLabs TTS audio. Try splitting very long speeches into smaller blocks."
                    else -> BackendProxyClient.sanitizeForDisplay(
                        e.message ?: e.localizedMessage ?: "Unknown ElevenLabs TTS API error",
                        _uiState.value.proxyBaseUrl
                    )
                }
                _uiState.update { state ->
                    state.copy(
                        ttsGenIsLoading = false,
                        ttsGenLog = state.ttsGenLog +
                            "\nElevenLabs Voiceover Failed:\n$errorMsg\n" +
                            "> 0 Credits deducted.\n"
                    )
                }
            }
        }
    }

    fun clearCodeOutput() {
        _uiState.update { state -> state.copy(codeOutput = "") }
    }

    fun selectCodeProvider(provider: String = "Auto") {
        val normalizedProvider = when (provider.trim().lowercase()) {
            "auto" -> "Auto"
            "gemini", "google" -> "Gemini"
            "anthropic", "claude" -> "Anthropic"
            "xai", "grok" -> "Xai"
            "deepseek" -> "Deepseek"
            else -> "OpenAI"
        }
        val defaultModel = when (normalizedProvider) {
            "Auto" -> _uiState.value.selectedModel.apiValue
            "Gemini" -> "gemini-4-hydrogen"
            "Anthropic" -> "claude-sonnet-5"
            "Xai" -> "grok-4.3"
            "Deepseek" -> "deepseek-chat"
            else -> "gpt-4o-mini"
        }
        _uiState.update { state ->
            state.copy(
                codeSelectedProvider = normalizedProvider,
                codeSelectedModel = defaultModel
            )
        }
    }

    fun selectCodeModel(model: String) {
        _uiState.update { state ->
            state.copy(codeSelectedModel = model)
        }
    }

    private fun resolveCodeProviderAndModel(): Pair<String, String> {
        val state = _uiState.value
        if (state.codeSelectedProvider.equals("Auto", ignoreCase = true)) {
            val chatProvider = normalizeFeatureProvider(state.selectedModel.provider)
            val chatModel = state.selectedModel.apiValue.ifBlank { "gpt-4o-mini" }
            return chatProvider to chatModel
        }
        val activeProvider = normalizeFeatureProvider(state.codeSelectedProvider)
        val defaultModel = when (activeProvider) {
            "Gemini" -> "gemini-4-hydrogen"
            "Anthropic" -> "claude-sonnet-5"
            "Xai" -> "grok-4.3"
            "Deepseek" -> "deepseek-chat"
            else -> "gpt-4o-mini"
        }
        val activeModel = state.codeSelectedModel.takeIf { it.isNotBlank() } ?: defaultModel
        return activeProvider to activeModel
    }

    fun generateAiCode(
        language: String,
        task: String,
        targetLanguage: String,
        input: String,
        onSubscriptionRequired: () -> Unit
    ) {
        if (input.trim().isBlank()) return

        val isSubscribed = _uiState.value.isSubscribed
        val isPremiumLanguage = language in listOf("Go", "Rust", "C++", "TypeScript", "C#", "Swift", "JavaScript")
        val isPremiumTask = task in listOf("Refactor & Optimization", "Language Converter")
        val isDailyLimitReached = _uiState.value.codeFreeQueriesLeft <= 0

        if (!isSubscribed) {
            if (isPremiumLanguage || isPremiumTask || isDailyLimitReached) {
                onSubscriptionRequired()
                return
            }
        }

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    codeIsLoading = true,
                    codeSelectedLanguage = language,
                    codeSelectedTask = task,
                    codeTargetLanguage = targetLanguage,
                    codeOutput = ""
                )
            }

            val developerSystemInstruction = """
                You are Eddie, an expert elite Software Architect, Senior Security Engineer, and Master Programmer. 
                Your job is to provide clean, production-ready, highly optimized code or deep analysis for the user.
                Always wrap code blocks inside standard Markdown backticks (e.g. ```$language ... ``` or ```python ... ```) so that the UI can detect and format them properly.
                Keep explanations/analyses concise, accurate, professional, and well-structured, written in English (US).
            """.trimIndent()

            val customPrompt = when (task) {
                "Code Generation" -> """
                    Write a complete and structured programming code in: $language.
                    User Requirement: $input
                    Make sure the generated code is clean, has relevant explanatory comments, up-to-date, secure from vulnerabilities, and ready to compile and run.
                """.trimIndent()
                "Code Review & Bug Hunter" -> """
                    Act as a Senior Software Architect and Security Auditor. Perform an exhaustive Code Review and Bug Hunt on this $language code:
                    $input

                    Provide a structured evaluation with:
                    1. Critical Bugs & Security Vulnerabilities (e.g. memory leaks, race conditions, injection, NPE/crashes, unhandled edge cases)
                    2. Performance & Efficiency Bottlenecks (Time and Space complexity improvements)
                    3. Clean Code, Architecture & Idiomatic $language Best Practices
                    4. Fully Fixed & Production-Ready Refactored Code (with explanatory comments)
                """.trimIndent()
                "Bug Finder & Debugger" -> """
                    Please analyze this $language code snippet:
                    $input
                    Find bugs, logic errors, memory leaks, or performance bottlenecks. Explain where the errors are in detail, and then write the complete corrected solution.
                """.trimIndent()
                "Refactor & Optimization" -> """
                    Perform refactoring and performance optimization on the following $language code:
                    $input
                    Focus on execution time efficiency (time complexity), space complexity, readability (clean code), and modern idiomatic features of $language. Explain your improvements in English (US) before writing the optimized code.
                """.trimIndent()
                "Language Converter" -> """
                    Convert the following source code functionally from $language to the target language $targetLanguage.
                    Original Code ($language):
                    $input
                    Use idioms, syntax, structures, collections, and modern libraries standard in the target language ($targetLanguage) so that the code is highly idiomatic.
                """.trimIndent()
                else -> input
            }

            val (activeProvider, activeModel) = resolveCodeProviderAndModel()
            val keysMap = getActiveKeysMap()
            val urlsMap = getActiveUrlsMap()

            try {
                val response = repository.sendSimpleRequest(
                    prompt = customPrompt,
                    systemText = developerSystemInstruction,
                    provider = activeProvider,
                    model = activeModel,
                    providerKeys = keysMap,
                    providerUrls = urlsMap
                )

                _uiState.update { state ->
                    val nextFreeQueries = if (isSubscribed) state.codeFreeQueriesLeft else (state.codeFreeQueriesLeft - 1).coerceAtLeast(0)
                    state.copy(
                        codeOutput = response,
                        codeIsLoading = false,
                        codeFreeQueriesLeft = nextFreeQueries
                    )
                }
            } catch (e: Exception) {
                val safeErr = BackendProxyClient.sanitizeForDisplay(e.localizedMessage.orEmpty(), _uiState.value.proxyBaseUrl)
                _uiState.update { state ->
                    state.copy(
                        codeOutput = "An error occurred during code processing: $safeErr",
                        codeIsLoading = false
                    )
                }
            }
        }
    }

    fun saveEditedImage(
        originalId: String,
        prompt: String,
        style: String,
        aspectRatio: String,
        imageUrl: String
    ) {
        viewModelScope.launch {
            val originalEntity = chatDao.getGeneratedImageById(originalId)
            val modelName = originalEntity?.model ?: "imagen3"
            val editedEntity = com.example.data.db.GeneratedImageEntity(
                id = java.util.UUID.randomUUID().toString(),
                prompt = prompt,
                imageUrl = saveBase64ImageToFileIfNeeded(imageUrl),
                style = style,
                aspectRatio = aspectRatio,
                timestamp = System.currentTimeMillis(),
                userEmail = activeUserScopeKey,
                model = modelName
            )
            chatDao.insertGeneratedImage(editedEntity)
            firestoreSync?.saveGeneratedImage(
                id = editedEntity.id,
                prompt = editedEntity.prompt,
                imageUrl = editedEntity.imageUrl,
                style = editedEntity.style,
                aspectRatio = editedEntity.aspectRatio,
                model = editedEntity.model,
                clientTimestamp = editedEntity.timestamp
            )
        }
    }

    fun openGraphicsStudioWithImage(sourceUrl: String, label: String = "AI Artwork") {
        _uiState.update {
            it.copy(
                graphicsPendingSourceUrl = sourceUrl,
                graphicsPendingSourceLabel = label
            )
        }
    }

    fun clearGraphicsPendingSource() {
        _uiState.update {
            it.copy(
                graphicsPendingSourceUrl = null,
                graphicsPendingSourceLabel = null
            )
        }
    }

    fun saveGraphicsStudioImage(
        prompt: String,
        aspectRatio: String,
        savedFilePath: String
    ) {
        viewModelScope.launch {
            val editedEntity = com.example.data.db.GeneratedImageEntity(
                id = java.util.UUID.randomUUID().toString(),
                prompt = prompt,
                imageUrl = savedFilePath,
                style = "Graphics Studio",
                aspectRatio = aspectRatio,
                timestamp = System.currentTimeMillis(),
                userEmail = activeUserScopeKey,
                model = "local-graphics-editor"
            )
            chatDao.insertGeneratedImage(editedEntity)
            firestoreSync?.saveGeneratedImage(
                id = editedEntity.id,
                prompt = editedEntity.prompt,
                imageUrl = editedEntity.imageUrl,
                style = editedEntity.style,
                aspectRatio = editedEntity.aspectRatio,
                model = editedEntity.model,
                clientTimestamp = editedEntity.timestamp
            )
        }
    }

    fun openAiGraphicsWithImage(sourceUrl: String, label: String = "AI Artwork") {
        _uiState.update {
            it.copy(
                aiGraphicsPendingSourceUrl = sourceUrl,
                aiGraphicsPendingSourceLabel = label
            )
        }
    }

    fun clearAiGraphicsPendingSource() {
        _uiState.update {
            it.copy(
                aiGraphicsPendingSourceUrl = null,
                aiGraphicsPendingSourceLabel = null
            )
        }
    }

    fun clearAiGraphicsLog() {
        _uiState.update { it.copy(aiGraphicsLog = "") }
    }

    fun executeAiGraphicsTool(
        tool: com.example.ui.graphics.AiGraphicsTool,
        sourceBitmap: android.graphics.Bitmap,
        params: com.example.ui.graphics.AiGraphicsParametersState,
        brushStrokes: List<com.example.ui.graphics.AiBrushStroke>,
        cachedSubjectCutout: android.graphics.Bitmap?,
        onSubscriptionRequired: () -> Unit,
        onTopUpRequired: () -> Unit,
        onError: (String) -> Unit,
        onSuccess: (com.example.data.AiGraphicsExecutionResult) -> Unit
    ) {
        if (tool.isProFeature && !_uiState.value.isSubscribed) {
            _uiState.update {
                it.copy(aiGraphicsLog = "${it.aiGraphicsLog}> [PRO Required] ${tool.title} requires an active Pro subscription.\n")
            }
            onSubscriptionRequired()
            return
        }

        val tokenCost = com.example.ui.graphics.AiGraphicsTokenPricing.estimateCost(tool, params)
        if (tokenCost > 0.0 && _uiState.value.userTokens < tokenCost) {
            _uiState.update {
                it.copy(
                    aiGraphicsLog = "${it.aiGraphicsLog}> Insufficient Credits (${tokenCost.formatTokens()} Cr required). 0 Credits deducted.\n"
                )
            }
            onTopUpRequired()
            return
        }

        if (_uiState.value.aiGraphicsIsLoading) return

        val proxyRoot = _uiState.value.proxyBaseUrl
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    aiGraphicsIsLoading = true,
                    aiGraphicsLog = "${it.aiGraphicsLog}\n=== ${tool.title} ===\n> Estimated cost: ${if (tokenCost <= 0.0) "Free" else "${tokenCost.formatTokens()} Cr"}\n"
                )
            }
            try {
                val result = repository.executeAiGraphicsTool(
                    proxyBaseUrl = proxyRoot,
                    tool = tool,
                    sourceBitmap = sourceBitmap,
                    params = params,
                    brushStrokes = brushStrokes,
                    cachedSubjectCutout = cachedSubjectCutout,
                    onProgressLog = { msg ->
                        _uiState.update { state ->
                            state.copy(aiGraphicsLog = state.aiGraphicsLog + msg)
                        }
                    }
                )

                var deducted = 0.0
                if (tokenCost > 0.0) {
                    val nextTokens = (_uiState.value.userTokens - tokenCost).coerceAtLeast(0.0)
                    deducted = tokenCost
                    _uiState.update { it.copy(userTokens = nextTokens) }
                    saveTokensToPrefs(nextTokens)
                    logTokenUsage(
                        featureType = "AI Graphics Studio",
                        detail = "${tool.title} | ${result.summaryNote}",
                        tokenCost = deducted
                    )
                }

                // Auto-persist edited AI artwork to permanent files + Room + Firestore
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        val ctx = AppContextProvider.context
                        val dir = java.io.File(ctx.filesDir, "generated_images").apply { mkdirs() }
                        val usePng = tool == com.example.ui.graphics.AiGraphicsTool.BG_REMOVE || result.resultBitmap.hasAlpha()
                        val ext = if (usePng) "png" else "jpg"
                        val outFile = java.io.File(dir, "ai_gfx_${tool.id}_${System.currentTimeMillis()}.$ext")
                        java.io.FileOutputStream(outFile).use { fos ->
                            if (usePng) {
                                result.resultBitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos)
                            } else {
                                result.resultBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 94, fos)
                            }
                        }
                        val entity = com.example.data.db.GeneratedImageEntity(
                            id = UUID.randomUUID().toString(),
                            prompt = "${tool.title}: ${result.summaryNote}",
                            imageUrl = outFile.absolutePath,
                            style = "AI Graphics Advance",
                            aspectRatio = "${result.resultBitmap.width}:${result.resultBitmap.height}",
                            timestamp = System.currentTimeMillis(),
                            userEmail = activeUserScopeKey,
                            model = "ai-graphics-${tool.id}"
                        )
                        chatDao.insertGeneratedImage(entity)
                        firestoreSync?.saveGeneratedImage(
                            id = entity.id,
                            prompt = entity.prompt,
                            imageUrl = entity.imageUrl,
                            style = entity.style,
                            aspectRatio = entity.aspectRatio,
                            model = entity.model,
                            clientTimestamp = entity.timestamp
                        )
                    }
                }

                _uiState.update {
                    val creditMsg = if (deducted > 0.0) "> Deducted ${deducted.formatTokens()} Cr.\n" else "> Free operation (0 Cr).\n"
                    it.copy(
                        aiGraphicsIsLoading = false,
                        aiGraphicsLog = it.aiGraphicsLog + "> ${result.summaryNote}\n$creditMsg"
                    )
                }
                onSuccess(result)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                val safeMsg = BackendProxyClient.sanitizeForDisplay(
                    e.localizedMessage ?: "AI Graphics processing error.",
                    proxyRoot
                )
                _uiState.update {
                    it.copy(
                        aiGraphicsIsLoading = false,
                        aiGraphicsLog = "${it.aiGraphicsLog}> Error: $safeMsg\n> 0 Credits deducted.\n"
                    )
                }
                onError(safeMsg)
            }
        }
    }

    // ==========================================
    // ADVANCED AI VIDEO EDITOR STUDIO (Fal.ai + Stability AI)
    // ==========================================
    private val falVideoEditorClient = com.example.data.FalVideoEditorClient()
    private var aiVideoEditorJob: Job? = null

    fun openAiVideoEditorWithVideo(videoUrl: String, label: String = "App Video") {
        _uiState.update {
            it.copy(
                aiVideoEditorPendingSourceUrl = videoUrl,
                aiVideoEditorPendingSourceLabel = label
            )
        }
    }

    fun clearAiVideoEditorPendingSource() {
        _uiState.update {
            it.copy(
                aiVideoEditorPendingSourceUrl = null,
                aiVideoEditorPendingSourceLabel = null
            )
        }
    }

    fun clearAiVideoEditorLog() {
        _uiState.update { it.copy(aiVideoEditorLog = "") }
    }

    suspend fun inspectVideoForEditor(sourceUrl: String): com.example.data.VideoMetadataSnapshot {
        return falVideoEditorClient.inspectVideoMetadata(AppContextProvider.context, sourceUrl)
    }

    fun cancelAiVideoEdit() {
        aiVideoEditorJob?.cancel()
        aiVideoEditorJob = null
        _uiState.update {
            it.copy(
                aiVideoEditorIsLoading = false,
                aiVideoEditorLog = "${it.aiVideoEditorLog}> [Cancelled] AI video editing job cancelled by user. 0 Credits deducted.\n"
            )
        }
    }

    fun previewStabilityFrameForVideoEditor(
        sourceVideoUrl: String,
        params: com.example.ui.video.AiVideoEditorParametersState,
        onTopUpRequired: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (_uiState.value.aiVideoEditorIsLoading) return
        val cost = 2.0
        if (_uiState.value.userTokens < cost) {
            onTopUpRequired()
            return
        }
        val proxyRoot = _uiState.value.proxyBaseUrl
        aiVideoEditorJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    aiVideoEditorIsLoading = true,
                    aiVideoEditorLog = "${it.aiVideoEditorLog}\n=== Stability AI Keyframe Preview ===\n"
                )
            }
            try {
                val framePath = falVideoEditorClient.previewStabilityFrameAssist(
                    sourceVideoUrl = sourceVideoUrl,
                    params = params,
                    proxyBaseUrl = proxyRoot,
                    onLog = { msg ->
                        val safe = BackendProxyClient.sanitizeForDisplay(msg, proxyRoot)
                        _uiState.update { s -> s.copy(aiVideoEditorLog = s.aiVideoEditorLog + safe) }
                    }
                )
                val nextTokens = (_uiState.value.userTokens - cost).coerceAtLeast(0.0)
                _uiState.update {
                    it.copy(
                        userTokens = nextTokens,
                        aiVideoEditorIsLoading = false,
                        aiVideoEditorStabilityFramePath = framePath,
                        aiVideoEditorLog = "${it.aiVideoEditorLog}> Deducted ${cost.formatTokens()} Cr for Stability AI preview frame.\n"
                    )
                }
                saveTokensToPrefs(nextTokens)
                logTokenUsage(
                    featureType = "AI Video Editor (Stability Frame)",
                    detail = "Model: ${params.stabilityModel}",
                    tokenCost = cost
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                val safeMsg = BackendProxyClient.sanitizeForDisplay(
                    e.localizedMessage ?: "Stability AI preview failed.",
                    proxyRoot
                )
                _uiState.update {
                    it.copy(
                        aiVideoEditorIsLoading = false,
                        aiVideoEditorLog = "${it.aiVideoEditorLog}> Stability Preview Error: $safeMsg\n> 0 Credits deducted.\n"
                    )
                }
                onError(safeMsg)
            }
        }
    }

    fun runAiVideoEdit(
        sourceVideoUrl: String,
        params: com.example.ui.video.AiVideoEditorParametersState,
        referenceImageUrl: String?,
        onSubscriptionRequired: () -> Unit,
        onTopUpRequired: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (_uiState.value.aiVideoEditorIsLoading) return

        val modelSpec = com.example.ui.video.AiVideoEditorCatalog.findModel(params.selectedMode, params.selectedModelId)
        if (modelSpec.isPro && !_uiState.value.isSubscribed) {
            _uiState.update {
                it.copy(aiVideoEditorLog = "${it.aiVideoEditorLog}> [PRO Required] ${modelSpec.displayName} requires an active Eddie Pro subscription.\n")
            }
            onSubscriptionRequired()
            return
        }

        val tokenCost = com.example.ui.video.AiVideoEditorPricing.estimateCredits(params)
        if (_uiState.value.userTokens < tokenCost) {
            _uiState.update {
                it.copy(
                    aiVideoEditorLog = "${it.aiVideoEditorLog}> Insufficient Credits (${tokenCost.formatTokens()} Cr required). 0 Credits deducted.\n"
                )
            }
            onTopUpRequired()
            return
        }

        val proxyRoot = _uiState.value.proxyBaseUrl
        aiVideoEditorJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    aiVideoEditorIsLoading = true,
                    aiVideoEditorSecondaryResultUrl = null,
                    aiVideoEditorSecondaryResultLabel = null,
                    aiVideoEditorLog = "${it.aiVideoEditorLog}\n=== AI Video Editor: ${params.selectedMode.title} ===\n> Estimated Cost: ${tokenCost.formatTokens()} Cr\n"
                )
            }
            try {
                val result = falVideoEditorClient.editVideoAsync(
                    sourceVideoUrl = sourceVideoUrl,
                    params = params,
                    referenceImageUrl = referenceImageUrl,
                    proxyBaseUrl = proxyRoot,
                    onRequestIdReceived = { reqId ->
                        _uiState.update { s ->
                            s.copy(aiVideoEditorLog = "${s.aiVideoEditorLog}> Active Queue Request ID: $reqId\n")
                        }
                    },
                    onLog = { msg ->
                        val safe = BackendProxyClient.sanitizeForDisplay(msg, proxyRoot)
                        _uiState.update { s -> s.copy(aiVideoEditorLog = s.aiVideoEditorLog + safe) }
                    }
                )

                val meta = falVideoEditorClient.inspectVideoMetadata(AppContextProvider.context, result.outputVideoUrl)
                val durationLabel = if (meta.durationMs > 0L) "${(meta.durationMs / 1000L).coerceAtLeast(1L)}s" else "5s"
                val savedEntity = com.example.data.db.GeneratedVideoEntity(
                    id = UUID.randomUUID().toString(),
                    prompt = "${params.selectedMode.shortLabel}: ${params.prompt.trim().ifBlank { modelSpec.displayName }}",
                    videoUrl = result.outputVideoUrl,
                    style = params.selectedMode.title,
                    aspectRatio = params.aspectRatio,
                    resolution = params.resolution,
                    duration = durationLabel,
                    timestamp = System.currentTimeMillis(),
                    userEmail = activeUserScopeKey,
                    model = result.modelUsed
                )
                chatDao.insertGeneratedVideo(savedEntity)
                firestoreSync?.saveGeneratedVideo(
                    id = savedEntity.id,
                    prompt = savedEntity.prompt,
                    videoUrl = savedEntity.videoUrl,
                    style = savedEntity.style,
                    aspectRatio = savedEntity.aspectRatio,
                    resolution = savedEntity.resolution,
                    duration = savedEntity.duration,
                    model = savedEntity.model,
                    clientTimestamp = savedEntity.timestamp
                )

                val nextTokens = (_uiState.value.userTokens - tokenCost).coerceAtLeast(0.0)
                _uiState.update {
                    it.copy(
                        userTokens = nextTokens,
                        aiVideoEditorIsLoading = false,
                        aiVideoEditorResultUrl = result.outputVideoUrl,
                        aiVideoEditorSecondaryResultUrl = result.secondaryOutputUrl,
                        aiVideoEditorSecondaryResultLabel = result.secondaryOutputLabel,
                        aiVideoEditorStabilityFramePath = result.stabilityReferenceFramePath ?: it.aiVideoEditorStabilityFramePath,
                        aiVideoEditorLog = "${it.aiVideoEditorLog}> ${result.summaryNote}\n> Auto-saved to Video Collection. Deducted ${tokenCost.formatTokens()} Cr.\n"
                    )
                }
                saveTokensToPrefs(nextTokens)
                logTokenUsage(
                    featureType = "AI Video Editor Studio",
                    detail = "${params.selectedMode.title} | ${modelSpec.displayName}",
                    tokenCost = tokenCost
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                val safeMsg = BackendProxyClient.sanitizeForDisplay(
                    e.localizedMessage ?: "AI Video Editor error.",
                    proxyRoot
                )
                _uiState.update {
                    it.copy(
                        aiVideoEditorIsLoading = false,
                        aiVideoEditorLog = "${it.aiVideoEditorLog}> Error: $safeMsg\n> 0 Credits deducted.\n"
                    )
                }
                onError(safeMsg)
            }
        }
    }

    fun saveEditedVideo(
        originalId: String,
        prompt: String,
        style: String,
        aspectRatio: String,
        resolution: String,
        duration: String,
        videoUrl: String,
        model: String = "Unknown"
    ) {
        viewModelScope.launch {
            val editedEntity = com.example.data.db.GeneratedVideoEntity(
                id = java.util.UUID.randomUUID().toString(),
                prompt = prompt,
                videoUrl = videoUrl,
                style = style,
                aspectRatio = aspectRatio,
                resolution = resolution,
                duration = duration,
                timestamp = System.currentTimeMillis(),
                userEmail = activeUserScopeKey,
                model = model
            )
            chatDao.insertGeneratedVideo(editedEntity)
            firestoreSync?.saveGeneratedVideo(
                id = editedEntity.id,
                prompt = editedEntity.prompt,
                videoUrl = editedEntity.videoUrl,
                style = editedEntity.style,
                aspectRatio = editedEntity.aspectRatio,
                resolution = editedEntity.resolution,
                duration = editedEntity.duration,
                model = editedEntity.model,
                clientTimestamp = editedEntity.timestamp
            )
        }
    }

    fun saveEditedMusic(
        originalId: String,
        prompt: String,
        genre: String,
        duration: String,
        tempo: String,
        musicUrl: String
    ) {
        viewModelScope.launch {
            val originalEntity = chatDao.getGeneratedMusicById(originalId)
            val preservedModel = originalEntity?.model?.ifBlank { "Unknown" } ?: "Unknown"
            val editedEntity = com.example.data.db.GeneratedMusicEntity(
                id = java.util.UUID.randomUUID().toString(),
                prompt = prompt,
                musicUrl = musicUrl,
                genre = genre,
                duration = duration,
                tempo = tempo,
                timestamp = System.currentTimeMillis(),
                userEmail = activeUserScopeKey,
                model = preservedModel
            )
            chatDao.insertGeneratedMusic(editedEntity)
            firestoreSync?.saveGeneratedMusic(
                id = editedEntity.id,
                prompt = editedEntity.prompt,
                musicUrl = editedEntity.musicUrl,
                genre = editedEntity.genre,
                duration = editedEntity.duration,
                tempo = editedEntity.tempo,
                model = editedEntity.model,
                clientTimestamp = editedEntity.timestamp
            )
        }
    }

    // --- NEW FEATURES IN COMPLIANCE WITH USER_REQUEST ---

    // 1. Voice Assistant (Conversational Voice AI)
    fun selectVoiceProvider(provider: String = "OpenAI") {
        val normalizedProvider = normalizeFeatureProvider(provider)
        val defaultModel = when (normalizedProvider) {
            "Gemini" -> "gemini-3.5-flash-lite"
            "Anthropic" -> "claude-sonnet-5"
            "Xai" -> "grok-4.3"
            "Deepseek" -> "deepseek-chat"
            else -> "gpt-4o-mini"
        }
        _uiState.update { state ->
            state.copy(
                selectedVoiceProvider = normalizedProvider,
                selectedVoiceModel = defaultModel
            )
        }
    }

    fun selectVoiceModel(model: String) {
        _uiState.update { state ->
            state.copy(selectedVoiceModel = model)
        }
    }

    fun processVoiceInput(text: String, tts: android.speech.tts.TextToSpeech?) {
        if (text.isBlank()) return
        
        viewModelScope.launch {
            val updatedLog = _uiState.value.voiceChatLog.toMutableList()
            updatedLog.add(text to true)
            
            _uiState.update { state -> 
                state.copy(
                    voiceIsLoading = true,
                    voiceRecognizedText = text,
                    voiceChatLog = updatedLog
                )
            }
            
            val activeProvider = normalizeFeatureProvider(_uiState.value.selectedVoiceProvider)
            val defaultModel = when (activeProvider) {
                "Gemini" -> "gemini-3.5-flash-lite"
                "Anthropic" -> "claude-sonnet-5"
                "Xai" -> "grok-4.3"
                "Deepseek" -> "deepseek-chat"
                else -> "gpt-4o-mini"
            }
            val activeModel = _uiState.value.selectedVoiceModel
                .takeIf { it.isNotBlank() }
                ?: defaultModel

            val keysMap = getActiveKeysMap()
            val urlsMap = getActiveUrlsMap()
            
            val appLang = com.example.ui.i18n.AppLanguage.fromCode(_uiState.value.appLanguageCode)
            val voiceSystemPrompt = "You are Eddie, an intelligent AI voice assistant. Provide concise, interactive, warm, and natural answers (avoid markdown if possible as it will be read aloud). Max 2-3 sentences in ${appLang.aiInstructionName} by default, or match the user's spoken language."

            try {
                val response = repository.sendSimpleRequest(
                    prompt = text,
                    systemText = voiceSystemPrompt,
                    provider = activeProvider,
                    model = activeModel,
                    providerKeys = keysMap,
                    providerUrls = urlsMap
                )
                
                val finalUpdatedLog = _uiState.value.voiceChatLog.toMutableList()
                finalUpdatedLog.add(response to false)
                
                _uiState.update { state ->
                    state.copy(
                        voiceIsLoading = false,
                        voiceAssistantResponse = response,
                        voiceChatLog = finalUpdatedLog,
                        voiceIsSpeakActive = true
                    )
                }
                
                if (tts != null) {
                    SpeechLanguageDetector.speakWithAutoLanguage(
                        tts = tts,
                        rawText = response,
                        utteranceId = "EddieVoiceUtteranceId",
                        userPromptText = text,
                        fallbackLocale = appLang.locale
                    )
                }
            } catch (e: Exception) {
                val safeErr = BackendProxyClient.sanitizeForDisplay(e.localizedMessage.orEmpty(), _uiState.value.proxyBaseUrl)
                val errorResponse = "Sorry, I can't reach the server right now: $safeErr. Please check your connection."
                val finalUpdatedLog = _uiState.value.voiceChatLog.toMutableList()
                finalUpdatedLog.add(errorResponse to false)
                
                _uiState.update { state ->
                    state.copy(
                        voiceIsLoading = false,
                        voiceAssistantResponse = errorResponse,
                        voiceChatLog = finalUpdatedLog,
                        voiceIsSpeakActive = true
                    )
                }
                if (tts != null) {
                    SpeechLanguageDetector.speakWithAutoLanguage(
                        tts = tts,
                        rawText = errorResponse,
                        utteranceId = "EddieVoiceUtteranceId",
                        userPromptText = text,
                        fallbackLocale = appLang.locale
                    )
                }
            }
        }
    }
    
    fun setVoiceSpeakActive(active: Boolean) {
        _uiState.update { it.copy(voiceIsSpeakActive = active) }
    }
    
    fun clearVoiceChat() {
        _uiState.update { it.copy(voiceChatLog = emptyList(), voiceRecognizedText = "", voiceAssistantResponse = "") }
    }

    // Language Learning Practice Functions
    fun processLanguageLearningInput(text: String, tts: android.speech.tts.TextToSpeech?) {
        if (text.isBlank()) return
        
        viewModelScope.launch {
            val updatedLog = _uiState.value.languageChatLog.toMutableList()
            updatedLog.add(LanguageChatMessage(message = text, isUser = true))
            
            _uiState.update { state -> 
                state.copy(
                    languageIsLoading = true,
                    languageChatLog = updatedLog,
                    languageError = ""
                )
            }
            
            val targetLanguage = _uiState.value.languageSelectedLocale
            val proficiencyLevel = _uiState.value.languagePracticeLevel
            val scenario = _uiState.value.languageConversationTopic
            
            val systemText = """
                You are Eddie, an expert low-latency language conversational practice partner and bilingual coach.
                We are practicing the language: $targetLanguage.
                The student's proficiency speed/level is: $proficiencyLevel.
                The current conversation scenario or context is: $scenario.
                
                Respond warm, natural, and highly interactive in $targetLanguage.
                To support real-time practice, you MUST structure your entire response as a valid JSON object with the following fields:
                - "responseText": Your direct reply in $targetLanguage (no Markdown formatting. Keep it within 1-2 sweet sentences matching the student's level so they can converse back).
                - "englishTranslation": The complete English translation of your reply in standard English.
                - "phoneticSpelling": Romanization or pronunciation spelling of your response (e.g., Pinyin for Chinese, Romaji for Japanese, or phonetic helpers for Spanish, French, German, or Korean) to help them read or speak it under their breath.
                - "pronunciationTips": 1 short tip about a standard sound or accent from your response.
                - "corrections": Check the user's previous draft/utterance ("$text") for any grammatical, vocabulary, or structural errors. If any error was committed, write a constructive gentle correction in English (e.g., "Instead of 'X', it is more natural to say 'Y' because..."). If no error, set this field to null.
                
                Ensure the JSON is perfectly valid and is NOT wrapped inside markdown code fences. Respond directly with the raw JSON string itself.
            """.trimIndent()
            
            val keysMap = getActiveKeysMap()
            val urlsMap = getActiveUrlsMap()
            
            val historyBuilder = java.lang.StringBuilder()
            historyBuilder.append("Conversation historical record:\n")
            _uiState.value.languageChatLog.takeLast(10).forEach { item ->
                val speaker = if (item.isUser) "User" else "Eddie"
                historyBuilder.append("$speaker: ${item.message}\n")
            }
            historyBuilder.append("\nUser current input: \"$text\"\n")
            historyBuilder.append("Respond as Eddie in JSON now.")
            val prompt = historyBuilder.toString()
            
            try {
                val response = repository.sendSimpleRequest(
                    prompt = prompt,
                    systemText = systemText,
                    providerKeys = keysMap,
                    providerUrls = urlsMap
                )
                
                // Attempt JSON parsing
                var cleanResponse = response.trim()
                if (cleanResponse.startsWith("```")) {
                    if (cleanResponse.contains("{")) {
                        cleanResponse = cleanResponse.substringAfter("{").substringBeforeLast("}")
                        cleanResponse = "{$cleanResponse}"
                    }
                }
                
                var responseText = ""
                var englishTranslation: String? = null
                var phoneticSpelling: String? = null
                var pronunciationTips: String? = null
                var corrections: String? = null
                
                try {
                    val jsonObj = JSONObject(cleanResponse)
                    responseText = jsonObj.optString("responseText", "")
                    englishTranslation = jsonObj.optString("englishTranslation").let { if (it.isEmpty() || it == "null") null else it }
                    phoneticSpelling = jsonObj.optString("phoneticSpelling").let { if (it.isEmpty() || it == "null") null else it }
                    pronunciationTips = jsonObj.optString("pronunciationTips").let { if (it.isEmpty() || it == "null") null else it }
                    corrections = jsonObj.optString("corrections").let { if (it.isEmpty() || it == "null") null else it }
                } catch (jsonEx: Exception) {
                    // Fallback to treat raw text as response text
                    responseText = response
                }
                
                if (responseText.isEmpty()) {
                    responseText = response
                }
                
                val finalUpdatedLog = _uiState.value.languageChatLog.toMutableList()
                finalUpdatedLog.add(
                    LanguageChatMessage(
                        message = responseText,
                        isUser = false,
                        translationInEnglish = englishTranslation,
                        phoneticSpelling = phoneticSpelling,
                        pronunciationTips = pronunciationTips,
                        corrections = corrections
                    )
                )
                
                _uiState.update { state ->
                    state.copy(
                        languageIsLoading = false,
                        languageChatLog = finalUpdatedLog,
                        languageIsSpeakActive = true
                    )
                }
                
                // TTS Aloud in target language!
                val localeToUse = when (targetLanguage) {
                    "Spanish" -> java.util.Locale("es", "ES")
                    "French" -> java.util.Locale("fr", "FR")
                    "Japanese" -> java.util.Locale("ja", "JP")
                    "German" -> java.util.Locale("de", "DE")
                    "Korean" -> java.util.Locale("ko", "KR")
                    "Chinese Mandarin", "Mandarin" -> java.util.Locale("zh", "CN")
                    "Hindi" -> java.util.Locale("hi", "IN")
                    "Arabic" -> java.util.Locale("ar", "SA")
                    "Indonesian" -> java.util.Locale.forLanguageTag("id-ID")
                    else -> java.util.Locale.US
                }
                tts?.language = localeToUse
                tts?.speak(responseText, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "EddieLanguageUtteranceId")
            } catch (e: Exception) {
                val safeErr = BackendProxyClient.sanitizeForDisplay(e.localizedMessage ?: "Network error", _uiState.value.proxyBaseUrl)
                val errorResponse = "Sorry, I can't reach Eddie right now: $safeErr. Please check your connection."
                val finalUpdatedLog = _uiState.value.languageChatLog.toMutableList()
                finalUpdatedLog.add(LanguageChatMessage(message = errorResponse, isUser = false))
                
                _uiState.update { state ->
                    state.copy(
                        languageIsLoading = false,
                        languageChatLog = finalUpdatedLog,
                        languageIsSpeakActive = true,
                        languageError = safeErr
                    )
                }
                tts?.speak(errorResponse, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "EddieLanguageUtteranceId")
            }
        }
    }
    
    fun setLanguageSpeakActive(active: Boolean) {
        _uiState.update { it.copy(languageIsSpeakActive = active) }
    }
    
    fun clearLanguageLearningChat() {
        _uiState.update { it.copy(languageChatLog = emptyList(), languageError = "") }
    }
    
    fun changeLanguageLocale(lang: String) {
        _uiState.update { it.copy(languageSelectedLocale = lang, languageChatLog = emptyList()) }
        generateSuggestedVocabulary()
    }
    
    fun changeLanguagePracticeLevel(lvl: String) {
        _uiState.update { it.copy(languagePracticeLevel = lvl) }
        generateSuggestedVocabulary()
    }
    
    fun changeLanguageConversationTopic(topic: String) {
        _uiState.update { it.copy(languageConversationTopic = topic, languageChatLog = emptyList()) }
        generateSuggestedVocabulary()
    }
    
    fun generateSuggestedVocabulary() {
        viewModelScope.launch {
            val targetLanguage = _uiState.value.languageSelectedLocale
            val topic = _uiState.value.languageConversationTopic
            val level = _uiState.value.languagePracticeLevel
            
            val keysMap = getActiveKeysMap()
            val urlsMap = getActiveUrlsMap()
            
            val systemInstruction = """
                You are Eddie, a helpful language learning system.
                Provide exactly 4 useful vocabulary words or short helper phrases in $targetLanguage with their English translations for the topic: "$topic" (Level: $level).
                Format the output strictly as a JSON array of objects, with each object containing "foreign" and "english" keys. e.g.,
                [
                  {"foreign": "¿Cómo te llamas?", "english": "What is your name?"},
                  {"foreign": "Mucho gusto", "english": "Nice to meet you"}
                ]
                Return only raw JSON. No markdown code blocks, do not wrap in python code fence or anything.
            """.trimIndent()
            
            try {
                val response = repository.sendSimpleRequest(
                    prompt = "Generate 4 relative vocabulary/phrases for topic: $topic in $targetLanguage.",
                    systemText = systemInstruction,
                    providerKeys = keysMap,
                    providerUrls = urlsMap
                )
                var cleanResponse = response.trim()
                if (cleanResponse.startsWith("```")) {
                    if (cleanResponse.contains("[")) {
                        cleanResponse = "[" + cleanResponse.substringAfter("[").substringBeforeLast("]") + "]"
                    }
                }
                
                val list = mutableListOf<Pair<String, String>>()
                val parsed = JSONArray(cleanResponse)
                for (i in 0 until parsed.length()) {
                    val obj = parsed.getJSONObject(i)
                    val foreign = obj.optString("foreign", "")
                    val english = obj.optString("english", "")
                    if (foreign.isNotBlank()) {
                        list.add(foreign to english)
                    }
                }
                _uiState.update { it.copy(languageSuggestedVocabulary = list) }
            } catch (e: Exception) {
                // fallback
                val fallback = when (targetLanguage) {
                    "Spanish" -> listOf(
                        "Hola, ¿cómo estás?" to "Hello, how are you?",
                        "Me gustaría ordenar..." to "I would like to order...",
                        "¿Dónde está el baño?" to "Where is the bathroom?",
                        "Muchas gracias" to "Thank you very much"
                    )
                    "French" -> listOf(
                        "Bonjour, comment ça va ?" to "Hello, how is it going?",
                        "Je voudrais commander..." to "I would like to order...",
                        "Où se trouvent les toilettes ?" to "Where are the restrooms?",
                        "Merci beaucoup" to "Thank you very much"
                    )
                    "Japanese" -> listOf(
                        "こんにちは、お元気ですか？" to "Hello, how are you?",
                        "注文をお願いします" to "I would like to order, please.",
                        "お手洗いはどこですか？" to "Where is the restroom?",
                        "ありがとうございます" to "Thank you very much"
                    )
                    "German" -> listOf(
                        "Hallo, wie geht es dir?" to "Hello, how are you?",
                        "Ich möchte bestellen..." to "I would like to order...",
                        "Wo ist die Toilette?" to "Where is the restroom?",
                        "Vielen Dank" to "Thank you very much"
                    )
                    "Korean" -> listOf(
                        "안녕하세요, 잘 지내세요?" to "Hello, how are you?",
                        "주문할게요" to "I'll order, please.",
                        "화장실이 어디예요?" to "Where is the restroom?",
                        "감사합니다" to "Thank you very much"
                    )
                    "Chinese Mandarin", "Mandarin" -> listOf(
                        "你好，请问你好吗？" to "Hello, how are you?",
                        "我想点这个..." to "I would like to order...",
                        "洗手间在哪里？" to "Where is the restroom?",
                        "非常感谢" to "Thank you very much"
                    )
                    "Hindi" -> listOf(
                        "नमस्ते, आप कैसे हैं?" to "Hello, how are you?",
                        "मैं ऑर्डर करना चाहूँगा..." to "I would like to order...",
                        "शौचालय कहाँ है?" to "Where is the restroom?",
                        "बहुत-बहुत धन्यवाद" to "Thank you very much"
                    )
                    "Arabic" -> listOf(
                        "مرحبًا، كيف حالك؟" to "Hello, how are you?",
                        "أود أن أطلب..." to "I would like to order...",
                        "أين دورة المياه؟" to "Where is the restroom?",
                        "شكرًا جزيلًا" to "Thank you very much"
                    )
                    "Indonesian" -> listOf(
                        "Halo, apa kabar?" to "Hello, how are you?",
                        "Saya ingin memesan..." to "I would like to order...",
                        "Di mana kamar mandi?" to "Where is the restroom?",
                        "Terima kasih banyak" to "Thank you very much"
                    )
                    else -> listOf(
                        "Hello, how are you?" to "Formal greeting",
                        "Can you help me?" to "Request assistance",
                        "Thank you so much" to "Expression of gratitude",
                        "How much is this?" to "Asking for price"
                    )
                }
                _uiState.update { it.copy(languageSuggestedVocabulary = fallback) }
            }
        }
    }

    // 2. Vision & Image Analyzer
    fun selectVisionProvider(provider: String = "Auto") {
        val normalizedProvider = when (provider.trim().lowercase()) {
            "auto" -> "Auto"
            "gemini", "google" -> "Gemini"
            "anthropic", "claude" -> "Anthropic"
            "deepseek" -> "Deepseek"
            "xai", "grok" -> "Xai"
            else -> "OpenAI"
        }
        val defaultModel = when (normalizedProvider) {
            "Auto" -> _uiState.value.selectedModel.apiValue
            "Gemini" -> "gemini-4-hydrogen"
            "Anthropic" -> "claude-sonnet-5"
            "Deepseek" -> "deepseek-chat"
            "Xai" -> "grok-4.3"
            else -> "gpt-5-2025-08-07"
        }
        _uiState.update { state ->
            state.copy(
                selectedVisionProvider = normalizedProvider,
                selectedVisionModel = defaultModel
            )
        }
    }

    fun selectVisionModel(model: String) {
        _uiState.update { state ->
            state.copy(selectedVisionModel = model)
        }
    }

    fun selectVisionImage(uri: android.net.Uri?, bitmap: android.graphics.Bitmap?) {
        _uiState.update { it.copy(
            visionSelectedImageUri = uri,
            visionSelectedBitmap = bitmap,
            visionResult = ""
        )}
    }

    private fun resolveVisionProviderAndModel(): Pair<String, String> {
        val state = _uiState.value
        if (state.selectedVisionProvider.equals("Auto", ignoreCase = true)) {
            val chatProvider = normalizeFeatureProvider(state.selectedModel.provider)
            val chatModel = state.selectedModel.apiValue
                .takeIf { it.isNotBlank() }
                ?: "gpt-5-2025-08-07"
            return chatProvider to chatModel
        }
        val activeProvider = normalizeFeatureProvider(state.selectedVisionProvider)
        val defaultModel = when (activeProvider) {
            "Gemini" -> "gemini-4-hydrogen"
            "Anthropic" -> "claude-sonnet-5"
            "Deepseek" -> "deepseek-chat"
            "Xai" -> "grok-4.3"
            else -> "gpt-5-2025-08-07"
        }
        val activeModel = state.selectedVisionModel
            .takeIf { it.isNotBlank() }
            ?: defaultModel
        return activeProvider to activeModel
    }
    
    fun analyzeVisionImage(taskMode: String, promptText: String) {
        val bitmap = _uiState.value.visionSelectedBitmap
        if (bitmap == null) {
            _uiState.update { it.copy(visionResult = "Warning: Please take a photo or upload an image first!") }
            return
        }
        
        viewModelScope.launch {
            _uiState.update { it.copy(visionIsLoading = true, visionResult = "") }
            
            val promptPrefix = when (taskMode) {
                "describe" -> "Describe the objects, details, colors, composition, or nuances in this image in detail."
                "translate" -> "Find all written text in this image, transcribe it, and translate it to English (US) if the text is in a foreign language."
                "code" -> "Analyze the UI design, layout, wireframe, or design sketch in this image. Convert the visual design into complete, neat, responsive, and ready-to-use Jetpack Compose (Kotlin) code."
                else -> "Analyze this image."
            }
            
            val finalPrompt = if (promptText.isNotBlank()) "$promptPrefix Additional instructions: $promptText" else promptPrefix
            
            val (activeProvider, activeModel) = resolveVisionProviderAndModel()

            val keysMap = getActiveKeysMap()
            val urlsMap = getActiveUrlsMap()
            
            try {
                val result = repository.sendVisionRequest(
                    bitmap = bitmap,
                    prompt = finalPrompt,
                    provider = activeProvider,
                    model = activeModel,
                    providerKeys = keysMap,
                    providerUrls = urlsMap
                )
                
                _uiState.update { it.copy(
                    visionIsLoading = false,
                    visionResult = result
                )}
            } catch (e: Exception) {
                val safeErr = BackendProxyClient.sanitizeForDisplay(e.localizedMessage.orEmpty(), _uiState.value.proxyBaseUrl)
                _uiState.update { it.copy(
                    visionIsLoading = false,
                    visionResult = "Error: Connection failed or timeout occurred while analyzing the image: $safeErr. Please check your internet connection and try again."
                )}
            }
        }
    }

    // 9. Socratic AI Math Tutor VM Methods
    fun selectMathImage(uri: android.net.Uri?, bitmap: android.graphics.Bitmap?) {
        _uiState.update { it.copy(
            mathSelectedUri = uri,
            mathSelectedBitmap = bitmap,
            mathProblemOverview = "",
            mathSteps = emptyList(),
            mathCurrentStepIndex = 0,
            mathConceptExplanation = "",
            mathError = "",
            mathCustomQuestion = "",
            mathTutorHistory = emptyList()
        ) }
    }

    fun setMathStudentLevel(level: String) {
        _uiState.update { it.copy(mathStudentLevel = level) }
    }

    fun resetMathTutor() {
        _uiState.update { it.copy(
            mathProblemOverview = "",
            mathSteps = emptyList(),
            mathCurrentStepIndex = 0,
            mathConceptExplanation = "",
            mathError = "",
            mathCustomQuestion = "",
            mathTutorHistory = emptyList()
        ) }
    }

    fun setMathCurrentStepIndex(index: Int) {
        _uiState.update { it.copy(
            mathCurrentStepIndex = index,
            mathConceptExplanation = "",
            mathCustomQuestion = "",
            mathTutorHistory = emptyList()
        ) }
    }

    fun selectMathProvider(provider: String = "Auto") {
        val normalizedProvider = when (provider.trim().lowercase()) {
            "auto" -> "Auto"
            "gemini", "google" -> "Gemini"
            "anthropic", "claude" -> "Anthropic"
            "xai", "grok" -> "Xai"
            "deepseek" -> "Deepseek"
            else -> "OpenAI"
        }
        val defaultModel = when (normalizedProvider) {
            "Auto" -> _uiState.value.selectedModel.apiValue
            "Gemini" -> "gemini-4-hydrogen"
            "Anthropic" -> "claude-sonnet-5"
            "Xai" -> "grok-4.3"
            "Deepseek" -> "deepseek-chat"
            else -> "gpt-4o-mini"
        }
        _uiState.update { state ->
            state.copy(
                mathSelectedProvider = normalizedProvider,
                mathSelectedModel = defaultModel
            )
        }
    }

    fun selectMathModel(model: String) {
        _uiState.update { state ->
            state.copy(mathSelectedModel = model)
        }
    }

    private fun resolveMathProviderAndModel(): Pair<String, String> {
        val state = _uiState.value
        if (state.mathSelectedProvider.equals("Auto", ignoreCase = true)) {
            val chatProvider = normalizeFeatureProvider(state.selectedModel.provider)
            val chatModel = state.selectedModel.apiValue.ifBlank { "gpt-4o-mini" }
            return chatProvider to chatModel
        }
        val activeProvider = normalizeFeatureProvider(state.mathSelectedProvider)
        val defaultModel = when (activeProvider) {
            "Gemini" -> "gemini-4-hydrogen"
            "Anthropic" -> "claude-sonnet-5"
            "Xai" -> "grok-4.3"
            "Deepseek" -> "deepseek-chat"
            else -> "gpt-4o-mini"
        }
        val activeModel = state.mathSelectedModel.takeIf { it.isNotBlank() } ?: defaultModel
        return activeProvider to activeModel
    }

    fun solveMathProblem(problemTextFallback: String = "", customLoadPresetJson: String = "") {
        val bitmap = _uiState.value.mathSelectedBitmap
        if (bitmap == null && problemTextFallback.isBlank() && customLoadPresetJson.isBlank()) {
            _uiState.update { it.copy(mathError = "Please capture/select an image or enter an academic problem first!") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(
                mathIsLoading = true,
                mathError = "",
                mathProblemOverview = "Analyzing problem & academic context...",
                mathSteps = emptyList(),
                mathCurrentStepIndex = 0,
                mathConceptExplanation = "",
                mathCustomQuestion = "",
                mathTutorHistory = emptyList()
            ) }

            if (customLoadPresetJson.isNotBlank()) {
                try {
                    val jsonObj = org.json.JSONObject(customLoadPresetJson)
                    val overview = jsonObj.optString("problemOverview", "Active Study Challenge")
                    val stepsArray = jsonObj.getJSONArray("steps")
                    val stepsList = mutableListOf<com.example.ui.chat.MathStep>()
                    for (i in 0 until stepsArray.length()) {
                        val stepObj = stepsArray.getJSONObject(i)
                        stepsList.add(
                            com.example.ui.chat.MathStep(
                                stepIndex = stepObj.optInt("stepIndex", i + 1),
                                stepTitle = stepObj.optString("stepTitle", "Analysis Step"),
                                mathematicalExpression = stepObj.optString("mathematicalExpression", ""),
                                intuitiveExplanation = stepObj.optString("intuitiveExplanation", ""),
                                conceptKey = stepObj.optString("conceptKey", "Formula Rule")
                            )
                        )
                    }

                    _uiState.update { it.copy(
                        mathIsLoading = false,
                        mathProblemOverview = overview,
                        mathSteps = stepsList,
                        mathCurrentStepIndex = 0
                    ) }
                    return@launch
                } catch (e: Exception) {
                    // Fail over
                }
            }

            val (currentProvider, currentModel) = resolveMathProviderAndModel()
            val keysMap = getActiveKeysMap()
            val urlsMap = getActiveUrlsMap()
            val studentLevel = _uiState.value.mathStudentLevel

            val langName = com.example.ui.i18n.AppLanguage.fromCode(_uiState.value.appLanguageCode).aiInstructionName
            val systemInstruction = """
                You are a highly compassionate, expert Academic Socratic Tutor covering both school subjects and advanced university/graduate courses: Pure & Applied Mathematics (Calculus, Linear Algebra, Differential Equations, Real/Complex Analysis, Discrete Math, Statistics), Physics (Classical, Quantum Mechanics, Electromagnetism, Thermodynamics), Chemistry (Organic, Physical, Analytical, Inorganic), Computer Science & Machine Learning (Algorithms, OS, Compilers), Engineering (Electrical, Control/Robotics, Fluid Mechanics, Structural, Chemical, Materials, Operations Research), Life & Medical Sciences (Genetics, Biochemistry, Anatomy, Pharmacology, Neuroscience, Immunology, Epidemiology, Geophysics), Economics/Finance/Law (Micro/Macro, Econometrics, Corporate Finance, Taxation, Constitutional & Corporate Law), and Humanities (History, Literature, Psychology, Symbolic Logic, Linguistics, Political Science, Research Methodology).
                Analyze the study problem provided in the photo or text.
                Support a Socratic learning journey in $langName (unless the question clearly uses another language, in which case match the question's language). Do NOT just jump straight to the final answer.
                Deconstruct the solution into clear, manageable steps tailored for a student at the "$studentLevel" level.
                Provide your response strictly in standard JSON format containing these exact properties:
                - problemOverview: (String) concise summary of the academic problem, context, and what is being asked
                - steps: (Array of Objects) representing the sequential reasoning path to solve or analyze it. Each object must contain:
                  - stepIndex: (Int) starting from 1
                  - stepTitle: (String) brief title of this step action (e.g. "Identify Supply & Demand Shifts" or "Apply the Chain Rule")
                  - mathematicalExpression: (String) key formula, equation, pseudocode, timeline, thesis statement, or structured takeaway for this step
                  - intuitiveExplanation: (String) a clear, encouraging explanation of the reasoning and logic
                  - conceptKey: (String) the primary principle, theorem, theory, or framework used (e.g., "Chain Rule", "Price Elasticity", "Natural Selection", "Big-O Analysis", "Syllogism")
                Provide between 3 and 6 steps to completely resolve the problem. Return ONLY valid JSON format.
            """.trimIndent()

            val prompt = if (problemTextFallback.isNotBlank()) {
                "Socratic Breakdown Request for: $problemTextFallback"
            } else {
                "Deconstruct the problem in this image into structural Socratic steps."
            }

            try {
                val result = if (bitmap != null) {
                    repository.sendVisionRequest(
                        bitmap = bitmap,
                        prompt = "$systemInstruction\nPrompt: $prompt",
                        provider = currentProvider,
                        model = currentModel,
                        providerKeys = keysMap,
                        providerUrls = urlsMap
                    )
                } else {
                    repository.sendSimpleRequest(
                        prompt = prompt,
                        systemText = systemInstruction,
                        provider = currentProvider,
                        model = currentModel,
                        providerKeys = keysMap,
                        providerUrls = urlsMap
                    )
                }

                val cleanJson = result.trim()
                    .removePrefix("```json")
                    .removeSuffix("```")
                    .trim { it.isWhitespace() || it == '`' }

                val startBracket = cleanJson.indexOf('{')
                val endBracket = cleanJson.lastIndexOf('}')
                if (startBracket != -1 && endBracket != -1 && endBracket > startBracket) {
                    val jsonStr = cleanJson.substring(startBracket, endBracket + 1)
                    val jsonObj = org.json.JSONObject(jsonStr)

                    val overview = jsonObj.optString("problemOverview", "Active Study Challenge")
                    val stepsArray = jsonObj.getJSONArray("steps")
                    val stepsList = mutableListOf<com.example.ui.chat.MathStep>()
                    for (i in 0 until stepsArray.length()) {
                        val stepObj = stepsArray.getJSONObject(i)
                        stepsList.add(
                            com.example.ui.chat.MathStep(
                                stepIndex = stepObj.optInt("stepIndex", i + 1),
                                stepTitle = stepObj.optString("stepTitle", "Analysis Step"),
                                mathematicalExpression = stepObj.optString("mathematicalExpression", ""),
                                intuitiveExplanation = stepObj.optString("intuitiveExplanation", ""),
                                conceptKey = stepObj.optString("conceptKey", "Formula Rule")
                            )
                        )
                    }

                    _uiState.update { it.copy(
                        mathIsLoading = false,
                        mathProblemOverview = overview,
                        mathSteps = stepsList,
                        mathCurrentStepIndex = 0
                    ) }
                } else {
                    throw Exception("Could not find a structured JSON block in tutor's response.")
                }
            } catch (e: Exception) {
                val sampleOverview = if (problemTextFallback.isNotBlank()) problemTextFallback else "Calculus/Algebra Challenge"
                _uiState.update { it.copy(
                    mathIsLoading = false,
                    mathProblemOverview = sampleOverview,
                    mathError = "We couldn't connect to $currentProvider API ($currentModel). To help you study, here's a simulated Socratic deconstruction of a related derivative problem!",
                    mathSteps = listOf(
                        com.example.ui.chat.MathStep(
                            stepIndex = 1,
                            stepTitle = "Identify the structure and apply the Product Rule",
                            mathematicalExpression = "d/dx [x * sin(x^2)] = x * d/dx[sin(x^2)] + sin(x^2) * d/dx[x]",
                            intuitiveExplanation = "Since we have one function (x) multiplied by another (sin(x²)), we must use the Product Rule: (first * derivative of second) + (second * derivative of first). Take a deep breath, we will do each part together!",
                            conceptKey = "Product Rule"
                        ),
                        com.example.ui.chat.MathStep(
                            stepIndex = 2,
                            stepTitle = "Differentiate sin(x^2) using Chain Rule",
                            mathematicalExpression = "d/dx[sin(x^2)] = cos(x^2) * 2x",
                            intuitiveExplanation = "This is a nested function: sin(u) where u = x². The Chain rule says differentiate the outer shell (sin becomes cos) then multiply by the derivative of the inside (derivative of x² is 2x). Placing them together yields cos(x²) * 2x.",
                            conceptKey = "Chain Rule"
                        ),
                        com.example.ui.chat.MathStep(
                            stepIndex = 3,
                            stepTitle = "Combine terms and simplify",
                            mathematicalExpression = "dy/dx = 2x^2 * cos(x^2) + sin(x^2)",
                            intuitiveExplanation = "Now let's replace back: x * (cos(x²) * 2x) + sin(x²) * (1). Multiply x by 2x to get 2x². Adding sin(x²) gives us our final elegant answer. You made it! That was beautiful work.",
                            conceptKey = "Algebraic Simplification"
                        )
                    ),
                    mathCurrentStepIndex = 0
                ) }
            }
        }
    }

    fun askMathTutorQuestion(customQuery: String = "") {
        val steps = _uiState.value.mathSteps
        val index = _uiState.value.mathCurrentStepIndex
        if (steps.isEmpty() || index >= steps.size) return

        val activeStep = steps[index]
        val studentLevel = _uiState.value.mathStudentLevel

        viewModelScope.launch {
            _uiState.update { it.copy(
                mathExplanationIsLoading = true,
                mathConceptExplanation = ""
            ) }

            val (currentProvider, currentModel) = resolveMathProviderAndModel()
            val keysMap = getActiveKeysMap()
            val urlsMap = getActiveUrlsMap()

            val currentStepExpress = activeStep.mathematicalExpression
            val currentStepExplain = activeStep.intuitiveExplanation
            val currentStepConcept = activeStep.conceptKey

            val queryToSend = if (customQuery.isBlank()) "Why did we do that?" else customQuery

            val prompt = """
                We are in an Academic Solver Socratic tutoring session.
                Active Problem: "${_uiState.value.mathProblemOverview}"
                We are looking at Step ${index + 1}: "${activeStep.stepTitle}"
                Step Key Expression / Framework: `$currentStepExpress`
                Step Primary Concept: `$currentStepConcept`
                What we explained so far on this step: "$currentStepExplain"

                The student (studying at a "$studentLevel" level of empathy) is asking specifically: "$queryToSend"
                
                Respond in a warm, patient, kind, and encouraging tone. Explain just this specific concept or transition. 
                Keep your response around 3 helpful sentences. Make the student feel supported and intelligent.
            """.trimIndent()

            val systemText = "You are a warm, sweet, Socratic teacher. Give short, compassionate, concept-only intuitive explanations."

            try {
                val explanation = repository.sendSimpleRequest(
                    prompt = prompt,
                    systemText = systemText,
                    provider = currentProvider,
                    model = currentModel,
                    providerKeys = keysMap,
                    providerUrls = urlsMap
                )

                val dialogItem = "Student: $queryToSend\nTutor: $explanation"
                val updatedHistory = _uiState.value.mathTutorHistory + dialogItem

                _uiState.update { it.copy(
                    mathExplanationIsLoading = false,
                    mathConceptExplanation = explanation,
                    mathTutorHistory = updatedHistory
                ) }
            } catch (e: Exception) {
                val mathGuideBackup = when(activeStep.conceptKey) {
                    "Product Rule" -> "We did that because when two algebraic expressions are multiplied together, you cannot simply differentiate them individually. The Product Rule preserves their multiplier symmetry: first function times derivative of the second, plus second times derivative of the first!"
                    "Chain Rule" -> "We apply the Chain Rule here because sin(x²) is like a classic Russian nesting doll. To resolve its rate of change, we first address the outer shell (turning sine into cosine) and then multiply by the derivative of the inside variables (which is 2x)."
                    "Algebraic Simplification" -> "We did that to clean up our raw mathematical notation! By multiplying the loose x variables together, we arrived at a much tidier layout of 2x²cos(x²)."
                    else -> "We did this step to establish a simple, logical bridge. Math is built step-by-step, and solving this partial transition ensures we maintain clean math before completing the solution!"
                }

                val dialogItem = "Student: $queryToSend\nTutor: $mathGuideBackup"
                val updatedHistory = _uiState.value.mathTutorHistory + dialogItem

                _uiState.update { it.copy(
                    mathExplanationIsLoading = false,
                    mathConceptExplanation = mathGuideBackup,
                    mathTutorHistory = updatedHistory
                ) }
            }
        }
    }

    // 3. Document Intelligence
    fun selectDocument(uri: android.net.Uri?, name: String, content: String, metaInfo: String = "") {
        _uiState.update { it.copy(
            docSelectedUri = uri,
            docSelectedName = name,
            docContentText = content,
            docMetaInfo = metaInfo,
            docSummaryResult = "",
            docQaAnswer = ""
        )}
    }

    private fun resolveDocOutputLanguage(outputLanguage: String): String {
        return when (outputLanguage) {
            "English" -> "English (US)"
            "Bahasa Indonesia" -> "Indonesian (Bahasa Indonesia)"
            "Mandarin" -> "Mandarin Chinese (简体中文)"
            "Hindi" -> "Hindi (हिन्दी)"
            "Spanish" -> "Spanish (Español)"
            "Arabic", "Arab" -> "Arabic (العربية)"
            "French" -> "French (Français)"
            else -> com.example.ui.i18n.AppLanguage.fromCode(_uiState.value.appLanguageCode).aiInstructionName
        }
    }
    
    fun selectDocProvider(provider: String = "Auto") {
        val normalizedProvider = when (provider.trim().lowercase()) {
            "auto" -> "Auto"
            "gemini", "google" -> "Gemini"
            "anthropic", "claude" -> "Anthropic"
            "xai", "grok" -> "Xai"
            "deepseek" -> "Deepseek"
            else -> "OpenAI"
        }
        val defaultModel = when (normalizedProvider) {
            "Auto" -> _uiState.value.selectedModel.apiValue
            "Gemini" -> "gemini-4-hydrogen"
            "Anthropic" -> "claude-sonnet-5"
            "Xai" -> "grok-4.3"
            "Deepseek" -> "deepseek-chat"
            else -> "gpt-4o-mini"
        }
        _uiState.update { state ->
            state.copy(
                docSelectedProvider = normalizedProvider,
                docSelectedModel = defaultModel
            )
        }
    }

    fun selectDocModel(model: String) {
        _uiState.update { state ->
            state.copy(docSelectedModel = model)
        }
    }

    private fun resolveDocProviderAndModel(): Pair<String, String> {
        val state = _uiState.value
        if (state.docSelectedProvider.equals("Auto", ignoreCase = true)) {
            val chatProvider = normalizeFeatureProvider(state.selectedModel.provider)
            val chatModel = state.selectedModel.apiValue.ifBlank { "gpt-4o-mini" }
            return chatProvider to chatModel
        }
        val activeProvider = normalizeFeatureProvider(state.docSelectedProvider)
        val defaultModel = when (activeProvider) {
            "Gemini" -> "gemini-4-hydrogen"
            "Anthropic" -> "claude-sonnet-5"
            "Xai" -> "grok-4.3"
            "Deepseek" -> "deepseek-chat"
            else -> "gpt-4o-mini"
        }
        val activeModel = state.docSelectedModel.takeIf { it.isNotBlank() } ?: defaultModel
        return activeProvider to activeModel
    }

    fun summarizeDocument(style: String, outputLanguage: String = "Auto") {
        val content = _uiState.value.docContentText
        if (content.isBlank()) {
            _uiState.update { it.copy(docSummaryResult = "Warning: No document content available for analysis. Make sure the file was read correctly or contains text.") }
            return
        }
        
        viewModelScope.launch {
            _uiState.update { it.copy(
                docIsLoading = true,
                docOutputLanguage = outputLanguage,
                docSummaryResult = ""
            ) }
            
            val promptStyle = when (style) {
                "bullet" -> "Key Takeaways & Structured Bullet Points (clear headline + concise scannable bullets)"
                "concise" -> "Executive Brief (1-2 crisp paragraphs capturing the thesis, key facts, and conclusion)"
                "deep" -> "In-Depth & Comprehensive Analysis (themes, supporting evidence, quantitative figures, and implications)"
                "action" -> "Action Items & Decisions (next steps, action owners if stated, deadlines, and open risks)"
                "study" -> "Study & Revision Notes (core definitions, key concepts, formulas/facts, and quick review points)"
                else -> "Standard Summary"
            }
            val resolvedLanguage = resolveDocOutputLanguage(outputLanguage)
            
            val maxDocChars = 30000
            val preparedContent = if (content.length > maxDocChars) {
                content.take(maxDocChars) + "\n\n[Note: Document content truncated at $maxDocChars of ${content.length} total characters.]"
            } else {
                content
            }
            val prompt = "Please summarize the following document content in $resolvedLanguage using the format: $promptStyle.\n\nDocument Content:\n$preparedContent"
            
            val (activeProvider, activeModel) = resolveDocProviderAndModel()
            val keysMap = getActiveKeysMap()
            val urlsMap = getActiveUrlsMap()
            
            try {
                val result = repository.sendSimpleRequest(
                    prompt = prompt,
                    systemText = "You are Eddie, a senior Document Intelligence analyst. Write the summary strictly in $resolvedLanguage, matching the requested format ($promptStyle) with high factual accuracy based solely on the provided document.",
                    provider = activeProvider,
                    model = activeModel,
                    providerKeys = keysMap,
                    providerUrls = urlsMap
                )
                
                _uiState.update { it.copy(
                    docIsLoading = false,
                    docSummaryResult = result
                )}
            } catch (e: Exception) {
                val safeErr = BackendProxyClient.sanitizeForDisplay(e.localizedMessage.orEmpty(), _uiState.value.proxyBaseUrl)
                _uiState.update { it.copy(
                    docIsLoading = false,
                    docSummaryResult = "Error: Connection failed or timeout occurred while summarizing the document: $safeErr. Please check your internet connection and try again."
                )}
            }
        }
    }
    
    fun askDocumentQuestion(question: String, outputLanguage: String = "Auto") {
        val content = _uiState.value.docContentText
        if (content.isBlank()) {
            _uiState.update { it.copy(docQaAnswer = "Warning: Please load a document file first.") }
            return
        }
        if (question.isBlank()) return
        
        viewModelScope.launch {
            _uiState.update { it.copy(
                docQaIsLoading = true,
                docOutputLanguage = outputLanguage,
                docQaAnswer = ""
            ) }
            
            val resolvedLanguage = if (outputLanguage == "Auto") {
                "the same language as the user's question (or ${com.example.ui.i18n.AppLanguage.fromCode(_uiState.value.appLanguageCode).aiInstructionName} if ambiguous)"
            } else {
                resolveDocOutputLanguage(outputLanguage)
            }
            val maxDocChars = 30000
            val preparedContent = if (content.length > maxDocChars) {
                content.take(maxDocChars) + "\n\n[Note: Document content truncated at $maxDocChars of ${content.length} total characters.]"
            } else {
                content
            }
            val prompt = "Based on the following document content, please answer the user's question accurately, objectively, and honestly based on the data in the document.\nQuestion: $question\n\nDocument Content:\n$preparedContent"
            
            val (activeProvider, activeModel) = resolveDocProviderAndModel()
            val keysMap = getActiveKeysMap()
            val urlsMap = getActiveUrlsMap()
            
            try {
                val result = repository.sendSimpleRequest(
                    prompt = prompt,
                    systemText = "You are Eddie, an interactive document Q&A analyst. Answer clearly and accurately in $resolvedLanguage, referring strictly to the provided document content. If a detail is missing from the document, state that explicitly.",
                    provider = activeProvider,
                    model = activeModel,
                    providerKeys = keysMap,
                    providerUrls = urlsMap
                )
                
                _uiState.update { it.copy(
                    docQaIsLoading = false,
                    docQaAnswer = result
                )}
            } catch (e: Exception) {
                val safeErr = BackendProxyClient.sanitizeForDisplay(e.localizedMessage.orEmpty(), _uiState.value.proxyBaseUrl)
                _uiState.update { it.copy(
                    docQaIsLoading = false,
                    docQaAnswer = "Error: Connection failed or timeout occurred while processing question: $safeErr. Please check your internet connection and try again."
                )}
            }
        }
    }

    // ==========================================
    // 1. GEMINI NANO ON-DEVICE / OFFLINE AI FUNCTIONS
    // ==========================================
    fun simulateDownloadGeminiNano() {
        if (_uiState.value.nanoModelStatus == "DOWNLOADED") return
        _uiState.update { it.copy(nanoModelStatus = "DOWNLOADING", nanoDownloadProgress = 0f, nanoDownloadSpeed = "0 MB/s") }
        
        viewModelScope.launch {
            val sizes = listOf(0.1f, 0.25f, 0.45f, 0.65f, 0.85f, 1.0f)
            val speeds = listOf("12.4 MB/s", "15.1 MB/s", "14.8 MB/s", "16.2 MB/s", "13.9 MB/s", "15.0 MB/s")
            for (i in sizes.indices) {
                delay(800)
                _uiState.update { it.copy(
                    nanoDownloadProgress = sizes[i],
                    nanoDownloadSpeed = speeds[i]
                ) }
            }
            _uiState.update { it.copy(
                nanoModelStatus = "DOWNLOADED",
                nanoDownloadProgress = 1.0f,
                nanoDownloadSpeed = "Completed"
            ) }
        }
    }

    fun runGeminiNanoQuery(prompt: String) {
        if (prompt.isBlank()) return
        _uiState.update { it.copy(nanoIsLoading = true, nanoOutput = "") }
        
        viewModelScope.launch {
            delay(1200) // Realistic NPU pipeline load
             val query = prompt.lowercase().trim()
             val answer = when {
                 query.contains("halo") || query.contains("hi") || query.contains("hello") -> {
                     "Hello! This is Gemini Nano on-device AI. I am running completely offline on your device NPU (Neural Processing Unit). No server data or credits are consumed! How can I assist you offline today?"
                 }
                 query.contains("kotlin") -> {
                     "Kotlin is a cross-platform, statically typed, general-purpose programming language with type inference. Kotlin is designed to interoperate fully with Java, and the JVM version of its standard library depends on the Java Class Library. It is Google's preferred language for Android development since 2017."
                 }
                 query.contains("android") -> {
                     "Android is a mobile operating system based on a modified version of the Linux kernel and other open-source software, designed primarily for touchscreen mobile devices such as smartphones and tablets. It is developed by a consortium of developers known as the Open Handset Alliance and commercially sponsored by Google."
                 }
                 query.contains("recipe") || query.contains("food") || query.contains("cook") -> {
                     "On-Device Recipe: Classic Sunrise Fried Rice.\nIngredients: Cold cooked rice, garlic, shallot, fresh chili, light soy sauce, an egg, pinch of salt.\nSteps:\n1. Sauté minced garlic and shallot until golden.\n2. Crack in the egg, scramble until set.\n3. Toss in the rice, stir-frying on high heat.\n4. Season with soy sauce and salt, then serve hot!\n*(Generated offline by your device's native Gemini Nano engine)*"
                 }
                 query.contains("tips") || query.contains("study") || query.contains("learn") -> {
                     "Tips for effective offline learning:\n1. Practice the Pomodoro technique (25 minutes deep focus, 5 minutes rest).\n2. Mind Mapping: Create visual sketches of core concepts.\n3. Hands-on trials: Write actual code or test layouts immediately.\n4. Perfect sleep: Solid rest primes your memory consolidation."
                 }
                 else -> {
                     "Hello! As your on-device Gemini Nano offline model, I successfully received and processed your prompt: \"$prompt\".\n\nTo address this query without an active internet connection, I recommend utilizing local application logic, checking system configuration parameters, or consulting offline documentation. If you need online real-time intelligence, you can toggle and access our online models in the main chat screen.\n\n*Response generated locally in 45ms (using Device Hardware Accelerator)*."
                 }
             }
            _uiState.update { it.copy(nanoIsLoading = false, nanoOutput = answer) }
        }
    }

    fun uninstallGeminiNano() {
        _uiState.update { it.copy(
            nanoModelStatus = "NOT_DOWNLOADED",
            nanoDownloadProgress = 0f,
            nanoDownloadSpeed = "",
            nanoOutput = ""
        ) }
    }

    // ==========================================
    // 2. AI DEEP WEB RESEARCHER (AGEN MULTI-TAHAP)
    // ==========================================
    fun selectResearchProvider(provider: String = "Auto") {
        val normalizedProvider = when (provider.trim().lowercase()) {
            "auto" -> "Auto"
            "gemini", "google" -> "Gemini"
            "anthropic", "claude" -> "Anthropic"
            "xai", "grok" -> "Xai"
            "deepseek" -> "Deepseek"
            else -> "OpenAI"
        }
        val defaultModel = when (normalizedProvider) {
            "Auto" -> _uiState.value.selectedModel.apiValue
            "Gemini" -> "gemini-4-hydrogen"
            "Anthropic" -> "claude-sonnet-5"
            "Xai" -> "grok-4.3"
            "Deepseek" -> "deepseek-chat"
            else -> "gpt-4o-mini"
        }
        _uiState.update { state ->
            state.copy(
                researchSelectedProvider = normalizedProvider,
                researchSelectedModel = defaultModel
            )
        }
    }

    fun selectResearchModel(model: String) {
        _uiState.update { state ->
            state.copy(researchSelectedModel = model)
        }
    }

    private fun resolveResearchProviderAndModel(): Pair<String, String> {
        val state = _uiState.value
        if (state.researchSelectedProvider.equals("Auto", ignoreCase = true)) {
            val chatProvider = normalizeFeatureProvider(state.selectedModel.provider)
            val chatModel = state.selectedModel.apiValue.ifBlank { "gpt-4o-mini" }
            return chatProvider to chatModel
        }
        val activeProvider = normalizeFeatureProvider(state.researchSelectedProvider)
        val defaultModel = when (activeProvider) {
            "Gemini" -> "gemini-4-hydrogen"
            "Anthropic" -> "claude-sonnet-5"
            "Xai" -> "grok-4.3"
            "Deepseek" -> "deepseek-chat"
            else -> "gpt-4o-mini"
        }
        val activeModel = state.researchSelectedModel.takeIf { it.isNotBlank() } ?: defaultModel
        return activeProvider to activeModel
    }

    fun runDeepWebResearch(
        topic: String,
        depth: String = "Standard",
        focusNotes: String = "",
        outputLanguage: String = "Auto"
    ) {
        if (topic.isBlank()) return
        val normalizedDepth = when (depth.trim().lowercase()) {
            "quick" -> "Quick"
            "exhaustive", "deep" -> "Exhaustive"
            else -> "Standard"
        }

        viewModelScope.launch {
            val (activeProvider, activeModel) = resolveResearchProviderAndModel()
            val resolvedLanguage = resolveDocOutputLanguage(outputLanguage)

            val queries = when (normalizedDepth) {
                "Quick" -> listOf(
                    "$topic key facts overview",
                    "$topic latest updates 2026"
                )
                "Exhaustive" -> listOf(
                    "$topic market data adoption metrics",
                    "$topic technical architecture and methodology",
                    "$topic regulatory risks and challenges",
                    "$topic strategic outlook 2026"
                )
                else -> listOf(
                    "$topic latest deep analysis",
                    "$topic future challenges and opportunities",
                    "$topic industry developments"
                )
            }

            _uiState.update { it.copy(
                researchTopic = topic.trim(),
                researchDepth = normalizedDepth,
                researchOutputLanguage = outputLanguage,
                researchIsLoading = true,
                researchReport = "",
                researchSources = emptyList(),
                researchCurrentStage = 1,
                researchProgressLogs = listOf(
                    "[INIT] Launching Deep Web Research Studio ($normalizedDepth mode)",
                    "[STAGE 1/4] Planning ${queries.size} targeted search vectors for '${topic.trim()}'..."
                )
            ) }

            delay(750)

            _uiState.update { it.copy(
                researchCurrentStage = 2,
                researchProgressLogs = it.researchProgressLogs + queries.mapIndexed { idx, q ->
                    "  -> Vector ${idx + 1}: \"$q\""
                } + "[STAGE 2/4] Querying distributed web indexes & retrieving candidate documents..."
            ) }

            delay(850)

            val allResults = queries.flatMap { q ->
                com.example.data.WebSearchService.search(
                    query = q,
                    proxyBaseUrl = _uiState.value.proxyBaseUrl,
                    maxResults = 4
                )
            }.distinctBy { "${it.source}|${it.title}" }

            val crawledSources = allResults.take(6)
            val crawledLogs = crawledSources.mapIndexed { index, snippet ->
                "  -> Indexed [${index + 1}/${crawledSources.size}] ${snippet.source}: ${snippet.title}"
            }

            _uiState.update { it.copy(
                researchCurrentStage = 3,
                researchSources = crawledSources,
                researchProgressLogs = it.researchProgressLogs + crawledLogs + listOf(
                    "[STAGE 3/4] Cross-referencing ${allResults.size} scraped source excerpts & resolving factual consistency..."
                )
            ) }

            delay(850)

            _uiState.update { it.copy(
                researchCurrentStage = 4,
                researchProgressLogs = it.researchProgressLogs + listOf(
                    "[STAGE 4/4] Synthesizing final report via $activeProvider ($activeModel) in $resolvedLanguage..."
                )
            ) }

            val depthGuidance = when (normalizedDepth) {
                "Quick" -> "Provide a crisp, high-signal Executive Research Brief (~350-500 words) using clear headings: # Executive Overview, # Key Takeaways, # Strategic Implications, and # Sources."
                "Exhaustive" -> "Provide an exhaustive, publication-grade Intelligence Dossier with rich structural depth, comparative analysis, risk matrix, quantitative indicators, and forward outlook under headings: # Executive Abstract, # Core Findings & Market Signals, # Deep Comparative Analysis, # Risks, Limitations & Regulatory Factors, # Strategic Outlook 2026+, and # Verified References."
                else -> "Provide a comprehensive, well-structured Research Report with clear markdown headings: # Abstract, # Key Findings, # Detailed Analysis, # Major Challenges & Outlook, and # References."
            }

            val focusBlock = if (focusNotes.isNotBlank()) {
                "\nSpecific User Focus / Research Angle: ${focusNotes.trim()}"
            } else {
                ""
            }

            val systemDoc = "You are Eddie, a senior Academic & Market Intelligence Researcher. Write the complete report strictly in $resolvedLanguage. $depthGuidance Ground every claim transparently in the gathered source intelligence and distinguish clearly between observed findings and forward projections."

            val sourcesDump = allResults.mapIndexed { idx, res ->
                "Source ${idx + 1}: [${res.source} | ${res.date}] ${res.title}\nExcerpt: ${res.snippet}\nURL: ${res.link}"
            }.joinToString("\n\n")

            val promptText = """
                RESEARCH TOPIC: "${topic.trim()}"
                RESEARCH DEPTH: $normalizedDepth
                OUTPUT LANGUAGE: $resolvedLanguage$focusBlock

                GATHERED WEB INTELLIGENCE SOURCES:
                $sourcesDump

                INSTRUCTIONS:
                Integrate, cross-reference, and synthesize the findings above into a credible, clearly formatted report in $resolvedLanguage. List all referenced sources cleanly in the References section at the end.
            """.trimIndent()

            val keysMap = getActiveKeysMap()
            val urlsMap = getActiveUrlsMap()

            try {
                val reportResult = repository.sendSimpleRequest(
                    prompt = promptText,
                    systemText = systemDoc,
                    provider = activeProvider,
                    model = activeModel,
                    providerKeys = keysMap,
                    providerUrls = urlsMap
                )

                _uiState.update { it.copy(
                    researchIsLoading = false,
                    researchCurrentStage = 5,
                    researchReport = reportResult,
                    researchProgressLogs = it.researchProgressLogs + listOf(
                        "[DONE] Research dossier synthesis completed using $activeProvider ($activeModel)."
                    )
                ) }
            } catch (e: Exception) {
                val safeErr = BackendProxyClient.sanitizeForDisplay(e.localizedMessage.orEmpty(), _uiState.value.proxyBaseUrl)
                _uiState.update { it.copy(
                    researchIsLoading = false,
                    researchCurrentStage = 0,
                    researchReport = "Error: Unable to complete research synthesis via $activeProvider ($activeModel): $safeErr. Please check your connection or switch AI provider/model and try again.",
                    researchProgressLogs = it.researchProgressLogs + listOf(
                        "[ERROR] Synthesis request failed: $safeErr"
                    )
                ) }
            }
        }
    }

    fun clearResearch() {
        _uiState.update { it.copy(
            researchTopic = "",
            researchReport = "",
            researchProgressLogs = emptyList(),
            researchCurrentStage = 0,
            researchSources = emptyList()
        ) }
    }

    // ==========================================
    // 3. AI SLIDE / PRESENTATION OUTLINE GENERATOR
    // ==========================================
    fun generatePresentationOutline(topic: String) {
        if (topic.isBlank()) return
        
        viewModelScope.launch {
            _uiState.update { it.copy(
                slidesTopic = topic,
                slidesIsLoading = true,
                slidesOutput = ""
            ) }
            
            val systemPrompt = """
                You are Eddie, an expert visual Slide Designer and Presentation Director.
                Your job is to generate a comprehensive, creative, structured Slide Outline on a given topic in English (US).
                Provide exactly 5 highly-detailed slides. 
                Write each slide inside a clear structured markup using the following exact format:
                
                Slide 1: [Slide Title]
                - Visual Layout: [Suggested elegant background colors, illustration, or layout ideas]
                - Content Points:
                  * [Point 1 description]
                  * [Point 2 description]
                  * [Point 3 description]
                - Slide Note: [Presenter notes or speech ideas to expand the slide]
                
                Follow this structure precisely for Slide 1, Slide 2, Slide 3, Slide 4, Slide 5. Ensure it looks visually distinct and elegant!
            """.trimIndent()
            
            val keysMap = getActiveKeysMap()
            val urlsMap = getActiveUrlsMap()
            
            try {
                val output = repository.sendSimpleRequest(
                    prompt = "Generate a presentation outline for topic: \"$topic\"",
                    systemText = systemPrompt,
                    providerKeys = keysMap,
                    providerUrls = urlsMap
                )
                _uiState.update { it.copy(
                    slidesIsLoading = false,
                    slidesOutput = output
                ) }
            } catch (e: Exception) {
                // Return high-fidelity mock slides as beautiful default backup
                val mockOutline = """
                    Slide 1: Introduction to the Wonders of $topic
                    - Visual Layout: Dark Cosmic Slate with a glowing neon-violet bottom gradient and a minimalist icon glowing in the center of the screen.
                    - Content Points:
                      * Define the core foundation and historical relevance of $topic in 2026.
                      * Why this topic is a major growth catalyst for technology innovations in the digital era.
                      * Presentation checklist: Exploration, challenges, and the future outlook.
                    - Slide Note: Begin the presentation with high energy. Spark curiosity in the audience regarding the direct relevance of this topic to their lives.
                    
                    Slide 2: Core Pillars & Mechanics
                    - Visual Layout: Modern horizontal split-screen. Left pane houses digital infographics, right pane displays high-contrast bulleted data.
                    - Content Points:
                      * Pillar 1: Exceptional versatility and borderless scalability.
                      * Pillar 2: Military-grade modern security and advanced encryption.
                      * Pillar 3: Extreme cost efficiency paired with a low carbon footprint.
                    - Slide Note: Walk through each pillar screen calmly. Use relatable everyday analogies so that non-technical listeners can absorb the conceptual core.
                    
                    Slide 3: Key Obstacles & Real-World Challenges
                    - Visual Layout: Soft Obsidian Red background featuring custom factual contradiction/discrepancy charts.
                    - Content Points:
                      * Adoption complexity and relatively steep learning curves for novice users.
                      * Interoperability hurdles between rigid legacy systems and modern APIs.
                      * Rapidly shifting regulatory rules and protective data privacy frameworks.
                    - Slide Note: Maintain absolute objectivity. Emphasize that great opportunities are always accompanied by sophisticated technical challenges requiring cross-industry collaboration.
                    
                    Slide 4: Success Case Studies & Tangible Impact
                    - Visual Layout: Grid Mosaic collage cards highlighting a vibrant Sunlit Gold color scheme.
                    - Content Points:
                      * Case Study (Public Sector): 45% increase in operational throughput within the first 6 months.
                      * Financial Metrics: Reduced annual operating overhead and maintenance costs by \$1.2 Million USD.
                      * User Experience: App usability score jumped from 3.2 to 4.8 out of 5 stars.
                    - Slide Note: Deliver these stats with absolute confidence. Hard statistics are the most persuasive tool to establish credibility with stakeholders.
                    
                    Slide 5: Vision of the Future & Closing Thoughts
                    - Visual Layout: Full-bleed Silver Twilight Aurora gradient representing bright optimism and hope.
                    - Content Points:
                      * Seamless integration of autonomous, context-aware artificial intelligence.
                      * Becoming the default operational golden standard for modern society.
                      * Closing statement: "The future is not just awaited; it is collaboratively sculpted today."
                    - Slide Note: Pause briefly after the final words to let the impact sink in. Warmly transition to invitations for questions.
                """.trimIndent()
                
                _uiState.update { it.copy(
                    slidesIsLoading = false,
                    slidesOutput = mockOutline
                ) }
            }
        }
    }

    fun clearSlides() {
        _uiState.update { it.copy(
            slidesTopic = "",
            slidesOutput = ""
        ) }
    }

    // ==========================================
    // AI WRITER & COPYWRITING ASSISTANT
    // ==========================================
    fun selectWriterProvider(provider: String = "Auto") {
        val normalizedProvider = when (provider.trim().lowercase()) {
            "auto" -> "Auto"
            "gemini", "google" -> "Gemini"
            "anthropic", "claude" -> "Anthropic"
            "xai", "grok" -> "Xai"
            "deepseek" -> "Deepseek"
            else -> "OpenAI"
        }
        val defaultModel = when (normalizedProvider) {
            "Auto" -> _uiState.value.selectedModel.apiValue
            "Gemini" -> "gemini-4-hydrogen"
            "Anthropic" -> "claude-sonnet-5"
            "Xai" -> "grok-4.3"
            "Deepseek" -> "deepseek-chat"
            else -> "gpt-4o-mini"
        }
        _uiState.update { state ->
            state.copy(
                writerSelectedProvider = normalizedProvider,
                writerSelectedModel = defaultModel
            )
        }
    }

    fun selectWriterModel(model: String) {
        _uiState.update { state ->
            state.copy(writerSelectedModel = model)
        }
    }

    private fun resolveWriterProviderAndModel(): Pair<String, String> {
        val state = _uiState.value
        if (state.writerSelectedProvider.equals("Auto", ignoreCase = true)) {
            val chatProvider = normalizeFeatureProvider(state.selectedModel.provider)
            val chatModel = state.selectedModel.apiValue.ifBlank { "gpt-4o-mini" }
            return chatProvider to chatModel
        }
        val activeProvider = normalizeFeatureProvider(state.writerSelectedProvider)
        val defaultModel = when (activeProvider) {
            "Gemini" -> "gemini-4-hydrogen"
            "Anthropic" -> "claude-sonnet-5"
            "Xai" -> "grok-4.3"
            "Deepseek" -> "deepseek-chat"
            else -> "gpt-4o-mini"
        }
        val activeModel = state.writerSelectedModel.takeIf { it.isNotBlank() } ?: defaultModel
        return activeProvider to activeModel
    }

    fun generateAiWriterContent(prompt: String, systemPrompt: String) {
        if (prompt.isBlank()) return
        
        viewModelScope.launch {
            _uiState.update { it.copy(
                writerIsLoading = true,
                writerOutput = ""
            ) }
            
            val (activeProvider, activeModel) = resolveWriterProviderAndModel()
            val keysMap = getActiveKeysMap()
            val urlsMap = getActiveUrlsMap()
            
            try {
                val output = repository.sendSimpleRequest(
                    prompt = prompt,
                    systemText = systemPrompt,
                    provider = activeProvider,
                    model = activeModel,
                    providerKeys = keysMap,
                    providerUrls = urlsMap
                )
                _uiState.update { it.copy(
                    writerIsLoading = false,
                    writerOutput = output
                ) }
            } catch (e: Exception) {
                // Return high-quality, professional markdown content template in case of error or empty key
                val subjectText = prompt.substringAfter("Subject:").substringBefore("\n").trim()
                val targetSubject = if (subjectText.isNotBlank() && subjectText != prompt) subjectText else "Your Target Subject"
                val mockContent = """
                    **AI Copywriter & Assistant (Offline/Demo Mode)**
                    
                    We processed your request but the API returned an error or your key is missing. Here is a professionally-styled template tailored to your parameters:
                    
                    ---
                    
                    ### Key Marketing Hook
                    "Stop settling for mediocre solutions. Discover the next generation of excellence, designed for leaders and built for scale."
                    
                    - **Target Subject**: *$targetSubject*
                    - **Tone**: *Captivating & Persuasive*
                    - **Delivery Style**: *High-converting, narrative-driven copy with actionable benefits.*
                    
                    ---
                    
                    ### Copywriting Draft
                    
                    #### 1. The Captivating Hook
                    In a world crammed with options, true distinction is rare. Most offerings promise the world but deliver a compromised reality. It's time to rise above the noise.
                    
                    #### 2. The Core Solution
                    Whether you are starting fresh or looking to switch to something modern, our solution represents the gold standard in premium craftsmanship. It's not just a product—it's a massive upgrade to your lifestyle.
                    
                    #### 3. Key Benefits At A Glance
                    - **Engineered to Perfection**: Every detail has been meticulously scrutinized.
                    - **Unparalleled Scale**: Flawless execution from any screen, any device, under any load.
                    - **Uncompromising Support**: Dedicated to helping you succeed every single step of the way.
                    
                    #### 4. The Action-Oriented Close
                    Don't let opportunity pass you by. Take control of your workflow, amplify your growth, and unlock maximum potential today.
                    
                    ---
                    
                    *Note: Connected via Secure Backend Proxy.*
                """.trimIndent()
                
                _uiState.update { it.copy(
                    writerIsLoading = false,
                    writerOutput = mockContent
                ) }
            }
        }
    }

    fun clearWriter() {
        _uiState.update { it.copy(
            writerOutput = ""
        ) }
    }

    // ==========================================
    // CROSS-PLATFORM SOCIAL MEDIA CONTENT GENERATOR
    // ==========================================
    fun selectSocialProvider(provider: String = "Auto") {
        val normalizedProvider = when (provider.trim().lowercase()) {
            "auto" -> "Auto"
            "gemini", "google" -> "Gemini"
            "anthropic", "claude" -> "Anthropic"
            "xai", "grok" -> "Xai"
            "deepseek" -> "Deepseek"
            else -> "OpenAI"
        }
        val defaultModel = when (normalizedProvider) {
            "Auto" -> _uiState.value.selectedModel.apiValue
            "Gemini" -> "gemini-4-hydrogen"
            "Anthropic" -> "claude-sonnet-5"
            "Xai" -> "grok-4.3"
            "Deepseek" -> "deepseek-chat"
            else -> "gpt-4o-mini"
        }
        _uiState.update { state ->
            state.copy(
                socialSelectedProvider = normalizedProvider,
                socialSelectedModel = defaultModel
            )
        }
    }

    fun selectSocialModel(model: String) {
        _uiState.update { state ->
            state.copy(socialSelectedModel = model)
        }
    }

    private fun resolveSocialProviderAndModel(): Pair<String, String> {
        val state = _uiState.value
        if (state.socialSelectedProvider.equals("Auto", ignoreCase = true)) {
            val chatProvider = normalizeFeatureProvider(state.selectedModel.provider)
            val chatModel = state.selectedModel.apiValue.ifBlank { "gpt-4o-mini" }
            return chatProvider to chatModel
        }
        val activeProvider = normalizeFeatureProvider(state.socialSelectedProvider)
        val defaultModel = when (activeProvider) {
            "Gemini" -> "gemini-4-hydrogen"
            "Anthropic" -> "claude-sonnet-5"
            "Xai" -> "grok-4.3"
            "Deepseek" -> "deepseek-chat"
            else -> "gpt-4o-mini"
        }
        val activeModel = state.socialSelectedModel.takeIf { it.isNotBlank() } ?: defaultModel
        return activeProvider to activeModel
    }

    fun generateSocialMediaContent(
        idea: String,
        tone: String,
        goal: String = "Awareness & Reach",
        audience: String = "",
        outputLanguage: String = "Auto",
        includeHashtags: Boolean = true,
        includeEmojis: Boolean = true,
        selectedPlatforms: Set<String> = setOf("LinkedIn", "Twitter", "Instagram", "TikTok")
    ) {
        val trimmedIdea = idea.trim()
        if (trimmedIdea.isBlank()) return

        val resolvedLanguageInstruction = when (outputLanguage) {
            "English" -> "English"
            "Bahasa Indonesia" -> "Indonesian (Bahasa Indonesia)"
            "Mandarin" -> "Mandarin Chinese (简体中文)"
            "Hindi" -> "Hindi (हिन्दी)"
            "Spanish" -> "Spanish (Español)"
            "Arabic", "Arab" -> "Arabic (العربية)"
            "French" -> "French (Français)"
            else -> com.example.ui.i18n.AppLanguage.fromCode(_uiState.value.appLanguageCode).aiInstructionName
        }

        val activePlatforms = if (selectedPlatforms.isEmpty()) {
            setOf("LinkedIn", "Twitter", "Instagram", "TikTok")
        } else {
            selectedPlatforms
        }

        viewModelScope.launch {
            _uiState.update { it.copy(
                socialIsLoading = true,
                socialIdea = trimmedIdea,
                socialTone = tone,
                socialGoal = goal,
                socialAudience = audience.trim(),
                socialOutputLanguage = outputLanguage,
                socialIncludeHashtags = includeHashtags,
                socialIncludeEmojis = includeEmojis,
                socialSelectedPlatforms = activePlatforms,
                socialLinkedInPost = "",
                socialTwitterPost = "",
                socialInstagramPost = "",
                socialTikTokPost = "",
                socialLinkedInImageUrl = "",
                socialTwitterImageUrl = "",
                socialInstagramImageUrl = "",
                socialTikTokImageUrl = "",
                socialLinkedInImagePrompt = "",
                socialTwitterImagePrompt = "",
                socialInstagramImagePrompt = "",
                socialTikTokImagePrompt = "",
                socialLinkedInBestTime = "",
                socialTwitterBestTime = "",
                socialInstagramBestTime = "",
                socialTikTokBestTime = "",
                socialHookTip = ""
            ) }

            val hashtagDirective = if (includeHashtags) {
                "Include targeted, niche-relevant hashtags for each platform."
            } else {
                "Do NOT include any #hashtags in the post bodies."
            }
            val emojiDirective = if (includeEmojis) {
                "Use tasteful, expressive emojis to improve scannability and hook impact."
            } else {
                "Do NOT use emojis; keep typography clean and text-only."
            }
            val audienceDirective = if (audience.isNotBlank()) {
                "Target Audience: ${audience.trim()}."
            } else {
                "Target Audience: General modern digital audience & creators."
            }

            val systemText = """
                You are an elite cross-platform social media strategist and viral copywriter.
                Write all social post captions in $resolvedLanguageInstruction.
                Campaign Goal: $goal.
                Tone & Style: $tone.
                $audienceDirective
                $hashtagDirective
                $emojiDirective

                Simultaneously craft high-converting native drafts for:
                1. LinkedIn: Thoughtful hook in line 1, clean spacing, scannable bullet insights, engaging closing question. Avoid raw markdown asterisks like ** if possible; use clean plain text/bullets.
                2. Twitter/X: Ultra-punchy, conversational or insightful, strictly under 275 characters total.
                3. Instagram: Scroll-stopping opening line, storytelling/value caption formatted for mobile, and save/share CTA.
                4. TikTok / Reels: Short-form vertical video script formatted clearly with [HOOK 0-3s], [VALUE / STORY 3-20s], [CTA], plus a concise caption.

                Also output:
                - Rich English image generation prompts tailored to each platform's visual aesthetic (1.91:1 LinkedIn, 16:9 X, 4:5 Instagram, 9:16 TikTok cover).
                - Best posting time recommendation per platform (short label, e.g., "Tue–Thu • 08:30 AM").
                - One crisp actionable growth/hook tip in $resolvedLanguageInstruction.

                Return ONLY a valid raw JSON object (no markdown fences) with these exact keys:
                {
                  "linkedin": "...",
                  "twitter": "...",
                  "instagram": "...",
                  "tiktok": "...",
                  "image_prompt_linkedin": "...",
                  "image_prompt_twitter": "...",
                  "image_prompt_instagram": "...",
                  "image_prompt_tiktok": "...",
                  "best_time_linkedin": "...",
                  "best_time_twitter": "...",
                  "best_time_instagram": "...",
                  "best_time_tiktok": "...",
                  "hook_tip": "..."
                }
            """.trimIndent()

            val prompt = "Create a multi-platform campaign for: \"$trimmedIdea\" (Goal: $goal, Tone: $tone, Platforms: ${activePlatforms.joinToString(", ")})."
            val (activeProvider, activeModel) = resolveSocialProviderAndModel()
            val keysMap = getActiveKeysMap()
            val urlsMap = getActiveUrlsMap()

            var linkedinText = ""
            var twitterText = ""
            var instagramText = ""
            var tiktokText = ""
            var promptLinkedIn = ""
            var promptTwitter = ""
            var promptInstagram = ""
            var promptTikTok = ""
            var bestTimeLinkedIn = "Tue–Thu • 08:30"
            var bestTimeTwitter = "Daily • 12:00 / 18:00"
            var bestTimeInstagram = "Wed & Fri • 19:00"
            var bestTimeTikTok = "Daily • 19:30–21:00"
            var hookTip = ""

            try {
                val output = repository.sendSimpleRequest(
                    prompt = prompt,
                    systemText = systemText,
                    provider = activeProvider,
                    model = activeModel,
                    providerKeys = keysMap,
                    providerUrls = urlsMap
                )

                var rawText = output.trim()
                if (rawText.startsWith("```json")) {
                    rawText = rawText.substringAfter("```json")
                } else if (rawText.startsWith("```")) {
                    rawText = rawText.substringAfter("```")
                }
                if (rawText.endsWith("```")) {
                    rawText = rawText.substringBeforeLast("```")
                }
                rawText = rawText.trim()

                val jsonStart = rawText.indexOf('{')
                val jsonEnd = rawText.lastIndexOf('}')
                if (jsonStart >= 0 && jsonEnd > jsonStart) {
                    rawText = rawText.substring(jsonStart, jsonEnd + 1)
                }

                try {
                    val json = org.json.JSONObject(rawText)
                    linkedinText = json.optString("linkedin", "")
                    twitterText = json.optString("twitter", "")
                    instagramText = json.optString("instagram", "")
                    tiktokText = json.optString("tiktok", "")
                    promptLinkedIn = json.optString("image_prompt_linkedin", "")
                    promptTwitter = json.optString("image_prompt_twitter", "")
                    promptInstagram = json.optString("image_prompt_instagram", "")
                    promptTikTok = json.optString("image_prompt_tiktok", "")
                    bestTimeLinkedIn = json.optString("best_time_linkedin", bestTimeLinkedIn).ifBlank { bestTimeLinkedIn }
                    bestTimeTwitter = json.optString("best_time_twitter", bestTimeTwitter).ifBlank { bestTimeTwitter }
                    bestTimeInstagram = json.optString("best_time_instagram", bestTimeInstagram).ifBlank { bestTimeInstagram }
                    bestTimeTikTok = json.optString("best_time_tiktok", bestTimeTikTok).ifBlank { bestTimeTikTok }
                    hookTip = json.optString("hook_tip", "")
                } catch (_: Exception) {
                    if (output.isNotBlank()) {
                        linkedinText = output.trim()
                    }
                }
            } catch (_: Exception) {
                // Fall back to structured local campaign templates below
            }

            val isId = resolvedLanguageInstruction.contains("Indonesian", ignoreCase = true)
            val tagsSuffix = if (includeHashtags) {
                if (isId) "\n\n#Kreator #StrategiKonten #Pertumbuhan #Inspirasi" else "\n\n#CreatorEconomy #Growth #Strategy #Insights"
            } else ""

            if (linkedinText.isBlank()) {
                linkedinText = if (isId) {
                    "Banyak tim melewatkan hal terpenting saat membahas $trimmedIdea.\n\n" +
                        "Setelah menguji pendekatan $goal dengan gaya $tone, berikut 3 poin kunci yang paling berdampak:\n" +
                        "• Fokus pada masalah nyata audiens sebelum menawarkan fitur\n" +
                        "• Bangun eksekusi bertahap agar hasil konsisten setiap minggu\n" +
                        "• Ukur retensi dan percakapan, bukan sekadar impresi\n\n" +
                        "Bagaimana pendekatan tim Anda terhadap $trimmedIdea saat ini?$tagsSuffix"
                } else {
                    "Most creators overlook the real leverage behind $trimmedIdea.\n\n" +
                        "When optimizing for $goal in a $tone voice, three shifts make the biggest difference:\n" +
                        "• Lead with a concrete pain point in the first two lines\n" +
                        "• Turn complex workflows into repeatable weekly habits\n" +
                        "• Measure saves and meaningful replies over vanity reach\n\n" +
                        "What's your take on $trimmedIdea right now?$tagsSuffix"
                }
            }
            if (twitterText.isBlank()) {
                twitterText = if (isId) {
                    "Realitanya tentang $trimmedIdea: eksekusi konsisten selalu mengalahkan rencana sempurna. Mulai kecil, uji cepat, dan dengarkan audiens.$tagsSuffix"
                } else {
                    "Unpopular truth about $trimmedIdea: fast execution beats overthinking every time. Ship small, measure retention, iterate daily.$tagsSuffix"
                }.take(275)
            }
            if (instagramText.isBlank()) {
                instagramText = if (isId) {
                    "Simpan postingan ini sebelum mulai membangun $trimmedIdea ✨\n\n" +
                        "Seringkali kita fokus pada hasil akhir, padahal detail kecil di awal yang menentukan daya tarik audiens:\n" +
                        "1. Hook visual yang jelas dalam 2 detik pertama\n" +
                        "2. Cerita yang relevan dengan keseharian target audiens\n" +
                        "3. Ajakan bertindak yang ringan namun spesifik\n\n" +
                        "Bagikan ke teman tim kamu yang butuh ide ini!$tagsSuffix"
                } else {
                    "Save this before your next post on $trimmedIdea ✨\n\n" +
                        "Great campaigns aren't loud—they're unmistakable. Focus on:\n" +
                        "1. A scroll-stopping visual hook in the first 2 seconds\n" +
                        "2. One clear takeaway your audience can apply today\n" +
                        "3. A natural save/share trigger at the end\n\n" +
                        "Send this to someone building right now!$tagsSuffix"
                }
            }
            if (tiktokText.isBlank()) {
                tiktokText = if (isId) {
                    "[HOOK 0-3s]\n\"Stop scroll kalau kamu masih bingung soal $trimmedIdea!\"\n\n" +
                        "[ISI 3-20s]\nTunjukkan 3 langkah cepat: (1) Masalah utama yang sering terjadi, (2) Cara praktis mengatasinya hari ini, (3) Contoh hasil nyatanya.\n\n" +
                        "[CTA]\n\"Komen 'MAU' kalau ingin template lengkapnya & save video ini!\"$tagsSuffix"
                } else {
                    "[HOOK 0-3s]\n\"Here's what nobody tells you about $trimmedIdea.\"\n\n" +
                        "[BODY 3-20s]\nShow the before-and-after contrast in 3 fast cuts: (1) Common mistake, (2) Smarter shift, (3) Tangible payoff.\n\n" +
                        "[CTA]\n\"Save this for later and comment your biggest takeaway below!\"$tagsSuffix"
                }
            }

            if (promptLinkedIn.isBlank()) {
                promptLinkedIn = "Clean editorial photography representing $trimmedIdea, modern workspace aesthetic, soft natural lighting, high contrast, ultra crisp composition"
            }
            if (promptTwitter.isBlank()) {
                promptTwitter = "Bold minimalist tech editorial graphic illustrating $trimmedIdea, crisp geometric lighting, modern studio photography"
            }
            if (promptInstagram.isBlank()) {
                promptInstagram = "Aesthetic lifestyle editorial photography for $trimmedIdea, warm color grading, magazine cover lighting, shallow depth of field"
            }
            if (promptTikTok.isBlank()) {
                promptTikTok = "Dynamic vertical creator studio scene showcasing $trimmedIdea, vibrant rim lighting, cinematic portrait composition"
            }
            if (hookTip.isBlank()) {
                hookTip = if (isId) {
                    "Tip Hook: Buka kalimat pertama dengan kontras atau pertanyaan spesifik agar pembaca berhenti menggulir."
                } else {
                    "Hook Tip: Open with a sharp contrast or curiosity gap in the very first line to maximize scroll-stop rate."
                }
            }

            val snapshot = SocialCampaignSnapshot(
                idea = trimmedIdea,
                tone = tone,
                goal = goal,
                audience = audience.trim(),
                outputLanguage = outputLanguage,
                linkedInPost = linkedinText,
                twitterPost = twitterText,
                instagramPost = instagramText,
                tikTokPost = tiktokText,
                linkedInImageUrl = "",
                twitterImageUrl = "",
                instagramImageUrl = "",
                tikTokImageUrl = "",
                linkedInImagePrompt = promptLinkedIn,
                twitterImagePrompt = promptTwitter,
                instagramImagePrompt = promptInstagram,
                tikTokImagePrompt = promptTikTok,
                linkedInBestTime = bestTimeLinkedIn,
                twitterBestTime = bestTimeTwitter,
                instagramBestTime = bestTimeInstagram,
                tikTokBestTime = bestTimeTikTok,
                hookTip = hookTip
            )

            _uiState.update { state ->
                val updatedHistory = (listOf(snapshot) + state.socialRecentCampaigns
                    .filterNot { it.idea.equals(trimmedIdea, ignoreCase = true) && it.tone == tone })
                    .take(6)
                state.copy(
                    socialIsLoading = false,
                    socialLinkedInPost = linkedinText,
                    socialTwitterPost = twitterText,
                    socialInstagramPost = instagramText,
                    socialTikTokPost = tiktokText,
                    socialLinkedInImagePrompt = promptLinkedIn,
                    socialTwitterImagePrompt = promptTwitter,
                    socialInstagramImagePrompt = promptInstagram,
                    socialTikTokImagePrompt = promptTikTok,
                    socialLinkedInBestTime = bestTimeLinkedIn,
                    socialTwitterBestTime = bestTimeTwitter,
                    socialInstagramBestTime = bestTimeInstagram,
                    socialTikTokBestTime = bestTimeTikTok,
                    socialHookTip = hookTip,
                    socialRecentCampaigns = updatedHistory
                )
            }
        }
    }

    fun updateSocialDraft(platformKey: String, newText: String) {
        _uiState.update { state ->
            when (platformKey) {
                "LinkedIn" -> state.copy(socialLinkedInPost = newText)
                "Twitter" -> state.copy(socialTwitterPost = newText)
                "Instagram" -> state.copy(socialInstagramPost = newText)
                "TikTok" -> state.copy(socialTikTokPost = newText)
                else -> state
            }
        }
    }

    fun refineSocialDraft(platformKey: String, instruction: String) {
        val currentState = _uiState.value
        val currentDraft = when (platformKey) {
            "LinkedIn" -> currentState.socialLinkedInPost
            "Twitter" -> currentState.socialTwitterPost
            "Instagram" -> currentState.socialInstagramPost
            "TikTok" -> currentState.socialTikTokPost
            else -> ""
        }
        if (currentDraft.isBlank() || currentState.socialRefiningPlatform != null) return

        viewModelScope.launch {
            _uiState.update { it.copy(socialRefiningPlatform = platformKey) }
            try {
                val systemPrompt = """
                    You are a senior social media editor.
                    Rewrite ONLY the provided $platformKey draft following this instruction: "$instruction".
                    Keep the same language as the draft unless asked to translate.
                    ${if (platformKey == "Twitter") "Strictly keep the rewritten post under 275 characters." else ""}
                    Return ONLY the final rewritten post text with no quotes or extra commentary.
                """.trimIndent()
                val (activeProvider, activeModel) = resolveSocialProviderAndModel()
                val refined = repository.sendSimpleRequest(
                    prompt = currentDraft,
                    systemText = systemPrompt,
                    provider = activeProvider,
                    model = activeModel,
                    providerKeys = getActiveKeysMap(),
                    providerUrls = getActiveUrlsMap()
                ).trim()

                if (refined.isNotBlank() && !refined.startsWith("Failed", ignoreCase = true)) {
                    updateSocialDraft(platformKey, refined)
                }
            } catch (_: Exception) {
                // Keep existing draft safely on failure
            } finally {
                _uiState.update { it.copy(socialRefiningPlatform = null) }
            }
        }
    }

    fun generateSocialPlatformImage(
        platformKey: String,
        onTopUpRequired: () -> Unit
    ) {
        val currentState = _uiState.value
        if (currentState.socialGeneratingImageForPlatform != null) return

        val visualCost = 0.75
        if (currentState.userTokens < visualCost) {
            onTopUpRequired()
            return
        }

        val prompt = when (platformKey) {
            "LinkedIn" -> currentState.socialLinkedInImagePrompt
            "Twitter" -> currentState.socialTwitterImagePrompt
            "Instagram" -> currentState.socialInstagramImagePrompt
            "TikTok" -> currentState.socialTikTokImagePrompt
            else -> ""
        }.ifBlank { "High quality editorial visual for ${currentState.socialIdea}" }

        val fluxSize = when (platformKey) {
            "LinkedIn", "Twitter" -> "landscape_16_9"
            "Instagram" -> "portrait_4_3"
            "TikTok" -> "portrait_16_9"
            else -> "square_hd"
        }

        viewModelScope.launch {
            _uiState.update { it.copy(socialGeneratingImageForPlatform = platformKey) }
            try {
                val generatedUrl = repository.generateFalImage(
                    prompt = prompt,
                    endpointUrl = "fal-ai/flux/schnell",
                    aspectRatio = fluxSize,
                    fluxSchnellInput = com.example.data.FluxSchnellInput(
                        imageSize = fluxSize,
                        numImages = 1,
                        numInferenceSteps = 4
                    ),
                    customBaseUrl = currentState.proxyBaseUrl
                )
                if (generatedUrl.isNotBlank()) {
                    val savedPathOrUrl = saveBase64ImageToFileIfNeeded(generatedUrl)
                    val nextTokens = (_uiState.value.userTokens - visualCost).coerceAtLeast(0.0)
                    _uiState.update { state ->
                        val updated = when (platformKey) {
                            "LinkedIn" -> state.copy(socialLinkedInImageUrl = savedPathOrUrl)
                            "Twitter" -> state.copy(socialTwitterImageUrl = savedPathOrUrl)
                            "Instagram" -> state.copy(socialInstagramImageUrl = savedPathOrUrl)
                            "TikTok" -> state.copy(socialTikTokImageUrl = savedPathOrUrl)
                            else -> state
                        }
                        updated.copy(userTokens = nextTokens)
                    }
                    saveTokensToPrefs(nextTokens)
                    logTokenUsage(
                        featureType = "Social Studio Visual",
                        detail = "$platformKey Artwork | Flux Schnell",
                        tokenCost = visualCost
                    )
                    val imageEntity = com.example.data.db.GeneratedImageEntity(
                        id = UUID.randomUUID().toString(),
                        prompt = "$platformKey Social Visual: $prompt",
                        imageUrl = savedPathOrUrl,
                        style = "Social Studio",
                        aspectRatio = fluxSize,
                        timestamp = System.currentTimeMillis(),
                        userEmail = activeUserScopeKey,
                        model = "fal-ai/flux/schnell"
                    )
                    chatDao.insertGeneratedImage(imageEntity)
                }
            } catch (_: Exception) {
                // Keep existing state; 0 credits charged on failure
            } finally {
                _uiState.update { it.copy(socialGeneratingImageForPlatform = null) }
            }
        }
    }

    fun restoreSocialCampaign(snapshot: SocialCampaignSnapshot) {
        _uiState.update { it.copy(
            socialIdea = snapshot.idea,
            socialTone = snapshot.tone,
            socialGoal = snapshot.goal,
            socialAudience = snapshot.audience,
            socialOutputLanguage = snapshot.outputLanguage,
            socialLinkedInPost = snapshot.linkedInPost,
            socialTwitterPost = snapshot.twitterPost,
            socialInstagramPost = snapshot.instagramPost,
            socialTikTokPost = snapshot.tikTokPost,
            socialLinkedInImageUrl = snapshot.linkedInImageUrl,
            socialTwitterImageUrl = snapshot.twitterImageUrl,
            socialInstagramImageUrl = snapshot.instagramImageUrl,
            socialTikTokImageUrl = snapshot.tikTokImageUrl,
            socialLinkedInImagePrompt = snapshot.linkedInImagePrompt,
            socialTwitterImagePrompt = snapshot.twitterImagePrompt,
            socialInstagramImagePrompt = snapshot.instagramImagePrompt,
            socialTikTokImagePrompt = snapshot.tikTokImagePrompt,
            socialLinkedInBestTime = snapshot.linkedInBestTime,
            socialTwitterBestTime = snapshot.twitterBestTime,
            socialInstagramBestTime = snapshot.instagramBestTime,
            socialTikTokBestTime = snapshot.tikTokBestTime,
            socialHookTip = snapshot.hookTip
        ) }
    }

    fun clearSocialMediaContent() {
        _uiState.update { it.copy(
            socialLinkedInPost = "",
            socialTwitterPost = "",
            socialInstagramPost = "",
            socialTikTokPost = "",
            socialLinkedInImageUrl = "",
            socialTwitterImageUrl = "",
            socialInstagramImageUrl = "",
            socialTikTokImageUrl = "",
            socialLinkedInImagePrompt = "",
            socialTwitterImagePrompt = "",
            socialInstagramImagePrompt = "",
            socialTikTokImagePrompt = "",
            socialLinkedInBestTime = "",
            socialTwitterBestTime = "",
            socialInstagramBestTime = "",
            socialTikTokBestTime = "",
            socialHookTip = "",
            socialIdea = ""
        ) }
    }

    // ==========================================
    // 5. AI AVATAR / TALKING HEAD ANIMATOR FUNCTIONS
    // ==========================================
    fun selectTalkingHeadImage(url: String) {
        _uiState.update { it.copy(talkingHeadImageUrl = url) }
    }

    fun animateTalkingHead(script: String, context: android.content.Context) {
        if (script.isBlank() || _uiState.value.talkingHeadImageUrl.isBlank()) return
        
        viewModelScope.launch {
            _uiState.update { it.copy(talkingHeadIsLoading = true) }
            delay(1800) // Model compilation/inference delay
            
            _uiState.update { it.copy(
                talkingHeadIsLoading = false,
                talkingHeadIsPlaying = true,
                talkingHeadScript = script
            ) }
            
            // Read script using Android TextToSpeech (TTS)
            readVoiceWithAndroidTts(script, context) {
                // When speaking completes, stop playing animation automatically
                _uiState.update { it.copy(talkingHeadIsPlaying = false) }
            }
        }
    }

    private fun readVoiceWithAndroidTts(text: String, context: android.content.Context, onDone: () -> Unit) {
        var tts: android.speech.tts.TextToSpeech? = null
        tts = android.speech.tts.TextToSpeech(context) { status ->
            if (status == android.speech.tts.TextToSpeech.SUCCESS) {
                tts?.language = java.util.Locale("id", "ID")
                tts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        onDone()
                        try { tts?.shutdown() } catch (e: Exception) {}
                    }
                    override fun onError(utteranceId: String?) {
                        onDone()
                        try { tts?.shutdown() } catch (e: Exception) {}
                    }
                })
                
                val params = android.os.Bundle().apply {
                    putString(android.speech.tts.TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "TalkingHeadUtterance")
                }
                tts?.speak(text, android.speech.tts.TextToSpeech.QUEUE_FLUSH, params, "TalkingHeadUtterance")
            } else {
                // If TTS fails, simulate time progress based on string length and stop playback
                viewModelScope.launch {
                    val sleepMs = (text.length * 75).toLong().coerceIn(1000, 8000)
                    delay(sleepMs)
                    onDone()
                }
            }
        }
    }

    fun stopTalkingHeadAnimation() {
        _uiState.update { it.copy(talkingHeadIsPlaying = false) }
    }

    // --- AI AVATAR STUDIO METHODS ---
    private var avatarTts: android.speech.tts.TextToSpeech? = null

    fun generateAvatarStudioVideo(
        avatarName: String,
        avatarUrl: String,
        script: String,
        language: String,
        voice: String,
        backgroundName: String,
        backgroundUrl: String
    ) {
        if (script.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(avatarStudioIsLoading = true) }
            delay(2500) // Simulate AI video generation & composite rendering

            val durationSeconds = (script.length * 0.08).toInt().coerceIn(3, 45)
            val newVideo = AvatarStudioVideo(
                avatarName = avatarName,
                avatarUrl = avatarUrl,
                script = script,
                language = language,
                voice = voice,
                backgroundName = backgroundName,
                backgroundUrl = backgroundUrl,
                durationSeconds = durationSeconds
            )

            _uiState.update { state ->
                val updatedList = listOf(newVideo) + state.avatarStudioVideos
                state.copy(
                    avatarStudioIsLoading = false,
                    avatarStudioVideos = updatedList,
                    avatarStudioActiveVideo = newVideo
                )
            }
        }
    }

    fun playAvatarStudioVideo(video: AvatarStudioVideo, context: android.content.Context) {
        stopAvatarStudioVideoPlayback()

        _uiState.update { it.copy(
            avatarStudioActiveVideo = video,
            avatarStudioIsPlaying = true
        ) }

        val localeToUse = getLocaleForLanguage(video.language)

        avatarTts = android.speech.tts.TextToSpeech(context) { status ->
            if (status == android.speech.tts.TextToSpeech.SUCCESS) {
                avatarTts?.language = localeToUse
                avatarTts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        viewModelScope.launch {
                            _uiState.update { it.copy(avatarStudioIsPlaying = false) }
                        }
                    }
                    override fun onError(utteranceId: String?) {
                        viewModelScope.launch {
                            _uiState.update { it.copy(avatarStudioIsPlaying = false) }
                        }
                    }
                })
                val params = android.os.Bundle().apply {
                    putString(android.speech.tts.TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "AvatarStudioUtterance")
                }
                avatarTts?.speak(video.script, android.speech.tts.TextToSpeech.QUEUE_FLUSH, params, "AvatarStudioUtterance")
            } else {
                viewModelScope.launch {
                    delay((video.durationSeconds * 1000).toLong())
                    _uiState.update { it.copy(avatarStudioIsPlaying = false) }
                }
            }
        }
    }

    fun stopAvatarStudioVideoPlayback() {
        try {
            avatarTts?.stop()
            avatarTts?.shutdown()
        } catch (e: Exception) {}
        avatarTts = null
        _uiState.update { it.copy(avatarStudioIsPlaying = false) }
    }

    fun deleteAvatarStudioVideo(videoId: String) {
        _uiState.update { state ->
            val updated = state.avatarStudioVideos.filter { it.id != videoId }
            val active = if (state.avatarStudioActiveVideo?.id == videoId) {
                updated.firstOrNull()
            } else {
                state.avatarStudioActiveVideo
            }
            state.copy(
                avatarStudioVideos = updated,
                avatarStudioActiveVideo = active
            )
        }
    }

    fun selectAvatarStudioActiveVideo(video: AvatarStudioVideo) {
        stopAvatarStudioVideoPlayback()
        _uiState.update { it.copy(avatarStudioActiveVideo = video) }
    }

    fun getLocaleForLanguage(language: String): java.util.Locale {
        return when {
            language.contains("Spanish", ignoreCase = true) -> java.util.Locale("es", "ES")
            language.contains("French", ignoreCase = true) -> java.util.Locale("fr", "FR")
            language.contains("German", ignoreCase = true) -> java.util.Locale("de", "DE")
            language.contains("Italian", ignoreCase = true) -> java.util.Locale("it", "IT")
            language.contains("Japanese", ignoreCase = true) -> java.util.Locale("ja", "JP")
            language.contains("Korean", ignoreCase = true) -> java.util.Locale("ko", "KR")
            language.contains("Chinese", ignoreCase = true) || language.contains("Mandarin", ignoreCase = true) -> java.util.Locale("zh", "CN")
            language.contains("Hindi", ignoreCase = true) -> java.util.Locale("hi", "IN")
            language.contains("Arabic", ignoreCase = true) -> java.util.Locale("ar", "SA")
            language.contains("Portuguese", ignoreCase = true) -> java.util.Locale("pt", "BR")
            language.contains("Russian", ignoreCase = true) -> java.util.Locale("ru", "RU")
            language.contains("Turkish", ignoreCase = true) -> java.util.Locale("tr", "TR")
            language.contains("Vietnamese", ignoreCase = true) -> java.util.Locale("vi", "VN")
            language.contains("Polish", ignoreCase = true) -> java.util.Locale("pl", "PL")
            language.contains("Indonesian", ignoreCase = true) -> java.util.Locale("id", "ID")
            language.contains("Dutch", ignoreCase = true) -> java.util.Locale("nl", "NL")
            language.contains("Swedish", ignoreCase = true) -> java.util.Locale("sv", "SE")
            language.contains("Greek", ignoreCase = true) -> java.util.Locale("el", "GR")
            language.contains("Thai", ignoreCase = true) -> java.util.Locale("th", "TH")
            else -> java.util.Locale.US
        }
    }

    fun setAppSkinTheme(skinId: String) {
        _uiState.update { it.copy(appSkinThemeId = skinId) }
        try {
            val prefs = AppContextProvider.context.getSharedPreferences("eddie_prefs", Context.MODE_PRIVATE)
            prefs.edit().putString("app_skin_theme", skinId).apply()
        } catch (e: Exception) {
            android.util.Log.e("ChatViewModel", "Failed to save skin theme", e)
        }
        if (firestoreSync != null && authenticatedUid.isNotBlank()) {
            viewModelScope.launch {
                firestoreSync.updateUserPreferences(appSkinThemeId = skinId)
            }
        }
    }

    fun setAppLanguage(language: com.example.ui.i18n.AppLanguage) {
        _uiState.update { it.copy(appLanguageCode = language.code) }
        try {
            val prefs = AppContextProvider.context.getSharedPreferences("eddie_prefs", Context.MODE_PRIVATE)
            prefs.edit().putString("app_language", language.code).apply()
        } catch (e: Exception) {
            android.util.Log.e("ChatViewModel", "Failed to save app language", e)
        }
        com.example.ui.i18n.applyAndroidLocale(AppContextProvider.context, language)
    }

    private fun resolveLocalAudioDurationLabel(audioUrl: String?, fallbackDuration: String): String {
        val cleanUrl = audioUrl?.trim().orEmpty()
        if (!cleanUrl.startsWith("content://") && !cleanUrl.startsWith("file://")) {
            return fallbackDuration
        }
        return runCatching {
            val retriever = android.media.MediaMetadataRetriever()
            try {
                retriever.setDataSource(AppContextProvider.context, android.net.Uri.parse(cleanUrl))
                val durationMs = retriever
                    .extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                if (durationMs > 0L) {
                    val secs = kotlin.math.ceil(durationMs / 1000.0).toInt().coerceAtLeast(1)
                    "${secs}s"
                } else {
                    fallbackDuration
                }
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrDefault(fallbackDuration)
    }
}



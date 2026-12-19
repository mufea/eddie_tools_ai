package com.example.ui.i18n

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

enum class AppLanguage(
    val code: String,
    val speechTag: String,
    val nativeName: String,
    val englishName: String,
    val shortBadge: String,
    val isRtl: Boolean,
    val locale: Locale,
    val aiInstructionName: String
) {
    ENGLISH(
        code = "en",
        speechTag = "en-US",
        nativeName = "English",
        englishName = "English",
        shortBadge = "EN",
        isRtl = false,
        locale = Locale.US,
        aiInstructionName = "English"
    ),
    MANDARIN(
        code = "zh",
        speechTag = "zh-CN",
        nativeName = "中文 (普通话)",
        englishName = "Mandarin",
        shortBadge = "中文",
        isRtl = false,
        locale = Locale.SIMPLIFIED_CHINESE,
        aiInstructionName = "Mandarin Chinese (简体中文)"
    ),
    SPANISH(
        code = "es",
        speechTag = "es-ES",
        nativeName = "Español",
        englishName = "Spanish",
        shortBadge = "ES",
        isRtl = false,
        locale = Locale("es", "ES"),
        aiInstructionName = "Spanish (Español)"
    ),
    FRENCH(
        code = "fr",
        speechTag = "fr-FR",
        nativeName = "Français",
        englishName = "French",
        shortBadge = "FR",
        isRtl = false,
        locale = Locale.FRANCE,
        aiInstructionName = "French (Français)"
    ),
    HINDI(
        code = "hi",
        speechTag = "hi-IN",
        nativeName = "हिन्दी",
        englishName = "Hindi",
        shortBadge = "HI",
        isRtl = false,
        locale = Locale("hi", "IN"),
        aiInstructionName = "Hindi (हिन्दी)"
    ),
    ARABIC(
        code = "ar",
        speechTag = "ar-SA",
        nativeName = "العربية",
        englishName = "Arabic",
        shortBadge = "AR",
        isRtl = true,
        locale = Locale("ar", "SA"),
        aiInstructionName = "Arabic (العربية)"
    ),
    INDONESIAN(
        code = "id",
        speechTag = "id-ID",
        nativeName = "Bahasa Indonesia",
        englishName = "Indonesian",
        shortBadge = "ID",
        isRtl = false,
        locale = Locale.forLanguageTag("id-ID"),
        aiInstructionName = "Indonesian (Bahasa Indonesia)"
    );

    companion object {
        fun fromCode(code: String?): AppLanguage {
            val normalized = code?.trim()?.lowercase(Locale.ROOT).orEmpty()
            if (normalized == "in" || normalized.startsWith("in-") || normalized.startsWith("in_")) {
                return INDONESIAN
            }
            return entries.firstOrNull {
                it.code == normalized ||
                    normalized.startsWith("${it.code}-") ||
                    normalized.startsWith("${it.code}_") ||
                    it.englishName.equals(normalized, ignoreCase = true)
            } ?: ENGLISH
        }

        fun defaultFromDevice(): AppLanguage {
            val sysLang = Locale.getDefault().language.lowercase(Locale.ROOT)
            return when {
                sysLang == "zh" -> MANDARIN
                sysLang == "es" -> SPANISH
                sysLang == "fr" -> FRENCH
                sysLang == "hi" -> HINDI
                sysLang == "ar" -> ARABIC
                sysLang == "id" || sysLang == "in" -> INDONESIAN
                else -> ENGLISH
            }
        }
    }
}

@Immutable
interface AppStrings {
    // Common
    val close: String
    val cancel: String
    val save: String
    val done: String
    val add: String
    val delete: String
    val copy: String
    val share: String
    val read: String
    val stop: String
    val saveAction: String
    val savedAction: String
    val download: String
    val clear: String
    val search: String
    val all: String
    val selected: String
    val copiedToast: String
    val ttsNotReadyToast: String
    val sttNotSupportedToast: String
    val speakNowPrompt: String

    // Language Selector
    val languageMenuLabel: String
    val languageSelectionTitle: String
    val languageSelectionSubtitle: String
    val rtlLabel: String

    // Auth Screen & Dialog
    val authWelcomeTitle: String
    val authWelcomeSubtitle: String
    val authContinueWithGoogle: String
    val authSigningIn: String
    val authBenefitPermanent: String
    val authBenefitSync: String
    val authBenefitPrivate: String
    val authFooterNote: String
    val authDialogTitle: String
    val authDialogSubtitle: String
    val authSignInCancelled: String

    // Top Bar & Tabs
    val profEddie: String
    val imageStudio: String
    val videoStudio: String
    val sidebarTextGenStudio: String
    val sidebarImageGenStudio: String
    val sidebarVideoGenStudio: String
    val musicStudio: String
    val voiceAssistant: String
    val voiceMode: String
    val codeStudio: String
    val exploreAiLabs: String
    val visionAnalyzer: String
    val docPdfSummary: String
    val docPdfShort: String
    val mathScienceSolver: String
    val mathScienceShort: String
    val deepWebResearcher: String
    val webResearcherShort: String
    val copywriterTextGen: String
    val copywriterShort: String
    val socialStudio: String
    val tokenHistory: String
    val tabBackToChatSuffix: String
    val aiModelsCost: String
    val addNewAiModel: String
    val deleteAllModels: String
    val newConversationStarted: String

    // Sidebar
    val tokensUnit: String
    val chats: String
    val searchResults: String
    val noConversationsYet: String
    val noMatchingChats: String
    val pageLabel: String
    val itemsPerPageLabel: String
    val topUp: String
    val skin: String
    val memory: String
    val savedTab: String
    val signInSignUp: String
    val tapToSignIn: String
    val spentLabel: String
    val customInstructions: String
    val topUpToken: String
    val managePremium: String
    val subscribePremium: String
    val cancelSubscription: String
    val agenticGuide: String
    val helpAndInfo: String
    val signOut: String

    // Empty State & Composer
    val agenticQuickActions: String
    val draftEmail: String
    val whatsApp: String
    val createImage: String
    val writeOrEdit: String
    val codeAndSolve: String
    val askAboutImage: String
    val askAboutImages: String
    val attachedPhotosCountFormat: String
    val addMorePhotos: String
    val maxFourPhotosHint: String
    val galleryMulti: String
    val askAboutFile: String
    val describeImage: String
    val searchTheWeb: String
    val askProfEddie: String
    val imageReadyForEddie: String
    val fileAttached: String
    val readingFile: String
    val fileReadFailed: String
    val addAttachment: String
    val camera: String
    val gallery: String
    val files: String
    val imageEngine: String
    val searchingGoogleRealtime: String
    val readingWebsiteContent: String
    val actionAutomationTitle: String
    val openEmailDraft: String
    val sendToWhatsApp: String
    val messageSavedBookmark: String
    val messageRemovedBookmark: String
    val subscriptionCanceledToast: String

    // Dialogs (Instructions, Memory, Help, Bookmarks, Add Model, Theme)
    val customizeInstructionsTitle: String
    val customizeInstructionsDesc: String
    val enterInstructionsPlaceholder: String
    val smartMemoryTitle: String
    val smartMemoryDesc: String
    val addNewMemory: String
    val categoryLabel: String
    val memoryContentLabel: String
    val saveMemoryBtn: String
    val noSavedMemories: String
    val helpAndInfoTitle: String
    val helpSubtitle: String
    val savedBookmarksTitle: String
    val noBookmarksYet: String
    val noBookmarksHint: String
    val bookmarkLabel: String
    val addModelDesc: String
    val displayNameOptional: String
    val modelIdRequired: String
    val providerLabel: String
    val modelIdEmptyError: String
    val themeSelectionTitle: String
    val themeSelectionSubtitle: String
    val darkLabel: String
    val lightLabel: String

    // Voice Assistant
    val voiceAssistantTitle: String
    val voiceAssistantSubtitle: String
    val voiceProviderLabel: String
    val voiceModelLabel: String
    val voiceTranscriptTitle: String
    val stopVoice: String
    val voiceEmptyHint: String
    val voiceAnalyzing: String
    val connectStartSpeaking: String

    // Token Usage History
    val tokenUsageSummary: String
    val totalTokensConsumed: String
    val availableBalance: String
    val textModelsLabel: String
    val multimediaAiLabel: String
    val totalTransactionsLabel: String
    val searchLogsPlaceholder: String
    val noUsageRecordsTitle: String
    val noUsageRecordsEmpty: String
    val noUsageRecordsFiltered: String
    val clearTokenHistoryTitle: String
    val clearTokenHistoryDesc: String
    val clearAll: String
    val filterAll: String
    val filterTextGen: String
    val filterImageGen: String
    val filterVideoGen: String
    val filterMusicGen: String

    // Subscription & Top-Up
    val eddiePremiumTitle: String
    val proAccessSubtitle: String
    val activeSubscriptionStatus: String
    val additionalTokenTopUp: String
    val cancelSubscriptionDowngrade: String
    val selectSubscriptionPlan: String
    val paymentMethodTitle: String
    val signInToProceed: String
    val topUpTokenTitle: String
    val currentTokenBalance: String
    val notSignedInGuest: String
    val selectTopUpPackage: String
    val signInToTopUp: String
    val sandboxCheckoutSubtitleFormat: String
    val refreshPackagesDesc: String
    val paymentCardDebit: String
    val sandboxCheckoutConsoleTitle: String
    val tokenTopUpConsoleHeader: String
    val topUpAuthRequiredMsg: String
    val topUpConsoleReadyFormat: String
    val simulateTopUpFormat: String
    val topUpProcessingLabel: String
    val topUpSuccessToastFormat: String
    val topUpSandboxFooter: String
    val topUpLogInitiatingFormat: String
    val topUpLogConnecting: String
    val topUpLogSubmittingFormat: String
    val topUpLogVerified: String
    val topUpLogSettledFormat: String
    val packStarterName: String
    val packPlusName: String
    val packProName: String
    val packUltraName: String
    val packEnterpriseName: String
    val packStarterDesc: String
    val packPlusDesc: String
    val packProDesc: String
    val packUltraDesc: String
    val packEnterpriseDesc: String
    val badgePopular: String
    val badgeBestValue: String
    val badgeMaxSaver: String

    // Agentic Guide
    val agenticGuideSubtitle: String
    val autoWebSearchTitle: String
    val autoWebSearchDesc: String
    val smartLongTermMemoryTitle: String
    val smartLongTermMemoryDesc: String
    val actionAutomationGuideTitle: String
    val actionAutomationGuideDesc: String
    val inlineCommandsTitle: String
    val inlineCommandsDesc: String
    val tryPromptPrefix: String

    // Studios Headers / Prompts
    val imageStudioSubtitle: String
    val videoStudioSubtitle: String
    val musicStudioSubtitle: String
    val generateImageBtn: String
    val generateVideoBtn: String
    val generateMusicBtn: String
    val renderingMasterpiece: String
    val synthesizingCanvas: String
    val aiDrawingLines: String
    val thinkingLabel: String

    // Message Actions & Rich Markdown
    val edit: String
    val regenerate: String
    val regenerateSameModel: String
    val regenerateSwitchModel: String
    val editMessageTitle: String
    val saveAndResend: String
    val copyCode: String
    val codeCopied: String
    val liveWebSearchFoundFormat: String
    val liveWebSearchUnavailable: String

    // Follow-up Chips & Prompt Templates
    val promptTemplates: String
    val promptTemplatesSubtitle: String
    val followUpSummarize: String
    val followUpExample: String
    val followUpTranslateEn: String
    val followUpExplainCode: String
    val followUpStepByStep: String
    val exportChat: String
    val exportChatTitle: String
    val exportChatSubtitle: String
    val exportSaveDownloads: String
    val exportShareFile: String
    val exportSuccessFormat: String
    val pinChat: String
    val unpinChat: String
    val messageMatchLabel: String
    val shareBrandingFooter: String

    // Text-to-Speech / AI Voiceover Studio
    val ttsStudio: String
    val sttStudio: String
    val ttsSubtitle: String
    val ttsUntitledPlaceholder: String
    val ttsLanguageLabel: String
    val ttsVoiceLabel: String
    val ttsLibraryBtn: String
    val ttsPaceLabel: String
    val ttsSpeechesLabel: String
    val ttsAddNewBtn: String
    val ttsWriteSomethingHint: String
    val ttsGenerateBtn: String
    val ttsGeneratingLabel: String
    val ttsGeneratedCollectionTitle: String
    val ttsAdvancedControls: String

    // Graphics Studio (Local Image Processing)
    val graphicsStudio: String
    val graphicsStudioSubtitle: String
    val graphicsPickGallery: String
    val graphicsTakePhoto: String
    val graphicsFromAiStudio: String
    val graphicsUndo: String
    val graphicsRedo: String
    val graphicsReset: String
    val graphicsToolCrop: String
    val graphicsToolTransform: String
    val graphicsToolResize: String
    val graphicsToolAdjust: String
    val graphicsToolFilter: String
    val graphicsToolWatermark: String
    val graphicsToolFrame: String
    val graphicsToolExport: String
    val graphicsSaveGallery: String
    val graphicsShareImage: String
    val graphicsSendToImageStudio: String
    val graphicsSendToVision: String
    val graphicsEmptyTitle: String
    val graphicsEmptySubtitle: String

    // AI Graphics Studio Advance
    val aiGraphicsStudio: String
    val aiGraphicsStudioSubtitle: String
    val aiGraphicsRunBtn: String
    val aiGraphicsCompareLabel: String
    val aiGraphicsBrushSize: String
    val aiGraphicsBrushEraser: String
    val aiGraphicsClearMask: String

    // Redesigned Chat Composer Pills
    val composerWebBtn: String
    val composerSpeakBtn: String
    val composerAgenticBtn: String
    val composerSendBtn: String
    val quickActionsChipLabel: String

    // Advanced AI Video Editor Studio
    val videoEditorStudio: String
    val videoEditorStudioSubtitle: String
}

fun formatTextWithProfEddieBranding(rawText: String, brandingFooter: String): String {
    val tokenIndex = listOf("\n\n---\n*Deducted Price:", "\n\n---\n*🪙")
        .map { rawText.indexOf(it) }
        .filter { it != -1 }
        .minOrNull() ?: -1
    val cleanText = (if (tokenIndex != -1) rawText.substring(0, tokenIndex) else rawText).trim()
    if (cleanText.isBlank()) return "— $brandingFooter"
    return if (cleanText.endsWith(brandingFooter)) {
        cleanText
    } else {
        "$cleanText\n\n— $brandingFooter"
    }
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { EnglishAppStrings }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

fun stringsForLanguage(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.ENGLISH -> EnglishAppStrings
    AppLanguage.MANDARIN -> MandarinAppStrings
    AppLanguage.SPANISH -> SpanishAppStrings
    AppLanguage.FRENCH -> FrenchAppStrings
    AppLanguage.HINDI -> HindiAppStrings
    AppLanguage.ARABIC -> ArabicAppStrings
    AppLanguage.INDONESIAN -> IndonesianAppStrings
}

@Suppress("DEPRECATION")
fun applyAndroidLocale(context: Context, language: AppLanguage) {
    val locale = language.locale
    Locale.setDefault(locale)
    try {
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        context.resources.updateConfiguration(config, context.resources.displayMetrics)
    } catch (_: Exception) {
        // Ignore on contexts that disallow configuration updates
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        try {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            localeManager?.applicationLocales = LocaleList(locale)
        } catch (_: Exception) {
            // Safe fallback
        }
    }
}

package com.example.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit

data class ElevenLabsVoicePreset(
    val voiceId: String,
    val name: String,
    val tagline: String,
    val gender: String,
    val accent: String,
    val age: String = "Young Adult",
    val useCase: String = "Conversational",
    val category: String = "Premade",
    val previewUrl: String? = null,
    val country: String = "Global",
    val countryFlag: String = "🌍",
    val languageCode: String = "en",
    val publicOwnerId: String? = null,
    val isSharedLibrary: Boolean = false
) {
    val displayLabel: String
        get() = if (tagline.isNotBlank()) "$name - $tagline" else name
}

data class VoiceoverCountryFilterOption(
    val id: String,
    val label: String,
    val flagEmoji: String,
    val languageCode: String? = null,
    val accentFilter: String? = null
)

data class VoiceoverLanguageOption(
    val id: String,
    val label: String,
    val flagEmoji: String,
    val languageCode: String,
    val sampleGreeting: String
)

data class VoiceoverPaceOption(
    val id: String,
    val label: String,
    val speed: Float,
    val description: String
)

data class ElevenLabsTtsModelOption(
    val modelId: String,
    val displayName: String,
    val badge: String,
    val description: String,
    val supportsLanguageCode: Boolean,
    val creditMultiplier: Double
)

data class VoiceoverSpeechSegmentInput(
    val id: String,
    val voiceId: String,
    val voiceDisplayLabel: String,
    val languageCode: String,
    val flagEmoji: String,
    val text: String,
    val publicOwnerId: String? = null
)

object ElevenLabsTtsCatalog {
    val languages: List<VoiceoverLanguageOption> = listOf(
        VoiceoverLanguageOption("en-US", "English (US)", "🇺🇸", "en", "Hello! Welcome to your custom AI voiceover powered by ElevenLabs."),
        VoiceoverLanguageOption("en-GB", "English (UK)", "🇬🇧", "en", "Good day! Here is a refined British studio narration for your script."),
        VoiceoverLanguageOption("id-ID", "Indonesian (ID)", "🇮🇩", "id", "Halo! Ini adalah pratinjau suara AI natural yang jernih dan ekspresif."),
        VoiceoverLanguageOption("zh-CN", "Mandarin (ZH)", "🇨🇳", "zh", "你好！这是由 ElevenLabs 驱动的自然清晰 AI 配音示例。"),
        VoiceoverLanguageOption("es-ES", "Spanish (ES)", "🇪🇸", "es", "¡Hola! Esta es una vista previa de voz natural con ElevenLabs."),
        VoiceoverLanguageOption("fr-FR", "French (FR)", "🇫🇷", "fr", "Bonjour ! Voici un aperçu vocal naturel propulsé par ElevenLabs."),
        VoiceoverLanguageOption("hi-IN", "Hindi (HI)", "🇮🇳", "hi", "नमस्ते! यह ElevenLabs द्वारा संचालित एक स्पष्ट AI आवाज़ का पूर्वावलोकन है।"),
        VoiceoverLanguageOption("ar-SA", "Arabic (AR)", "🇸🇦", "ar", "مرحبًا! هذه معاينة لصوت ذكاء اصطناعي طبيعي وواضح من ElevenLabs."),
        VoiceoverLanguageOption("ja-JP", "Japanese (JP)", "🇯🇵", "ja", "こんにちは！ElevenLabsによる自然なAI音声ナレーションのプレビューです。"),
        VoiceoverLanguageOption("ko-KR", "Korean (KR)", "🇰🇷", "ko", "안녕하세요! ElevenLabs가 제공하는 자연스러운 AI 보이스오버 미리듣기입니다."),
        VoiceoverLanguageOption("de-DE", "German (DE)", "🇩🇪", "de", "Hallo! Dies ist eine natürliche KI-Sprachvorschau von ElevenLabs."),
        VoiceoverLanguageOption("pt-BR", "Portuguese (PT)", "🇧🇷", "pt", "Olá! Esta é uma prévia de narração natural com ElevenLabs.")
    )

    val paceOptions: List<VoiceoverPaceOption> = listOf(
        VoiceoverPaceOption("slow", "Slow", 0.80f, "Measured storytelling & clear educational pacing (0.80x)"),
        VoiceoverPaceOption("relaxed", "Relaxed", 0.90f, "Warm podcast & documentary cadence (0.90x)"),
        VoiceoverPaceOption("normal", "Normal", 1.00f, "Natural conversational studio speed (1.00x)"),
        VoiceoverPaceOption("brisk", "Brisk", 1.10f, "Energetic social reel & promo delivery (1.10x)"),
        VoiceoverPaceOption("fast", "Fast", 1.20f, "Snappy commercial & ad read tempo (1.20x)")
    )

    val models: List<ElevenLabsTtsModelOption> = listOf(
        ElevenLabsTtsModelOption(
            modelId = "eleven_v4",
            displayName = "ElevenLabs v4",
            badge = "FLAGSHIP 90+ LANG",
            description = "Next-gen studio realism across 90+ languages with inline audio tags",
            supportsLanguageCode = true,
            creditMultiplier = 1.2
        ),
        ElevenLabsTtsModelOption(
            modelId = "eleven_v4_turbo",
            displayName = "ElevenLabs v4 Turbo",
            badge = "REAL-TIME ~100ms",
            description = "Ultra-low latency v4 synthesis across 90+ languages with expressive tags",
            supportsLanguageCode = true,
            creditMultiplier = 0.9
        ),
        ElevenLabsTtsModelOption(
            modelId = "eleven_v3",
            displayName = "ElevenLabs v3",
            badge = "EXPRESSIVE TAGS",
            description = "Human-like dramatic pacing across 70+ languages with inline emotion tags",
            supportsLanguageCode = true,
            creditMultiplier = 1.0
        ),
        ElevenLabsTtsModelOption(
            modelId = "eleven_multilingual_v2",
            displayName = "Eleven Multilingual v2",
            badge = "RICH EMOTION",
            description = "Classic 29-language studio fidelity with expressive inflection",
            supportsLanguageCode = false,
            creditMultiplier = 1.0
        ),
        ElevenLabsTtsModelOption(
            modelId = "eleven_flash_v2_5",
            displayName = "Eleven Flash v2.5",
            badge = "ULTRA FAST",
            description = "Ultra-low latency 32-language synthesis with explicit language pinning",
            supportsLanguageCode = true,
            creditMultiplier = 0.6
        ),
        ElevenLabsTtsModelOption(
            modelId = "eleven_turbo_v2_5",
            displayName = "Eleven Turbo v2.5",
            badge = "BALANCED",
            description = "High quality & fast turnaround across 32 languages",
            supportsLanguageCode = true,
            creditMultiplier = 0.8
        )
    )

    val countryFilters: List<VoiceoverCountryFilterOption> = listOf(
        VoiceoverCountryFilterOption("all", "All Countries", "🌍"),
        VoiceoverCountryFilterOption("id", "Indonesia", "🇮🇩", languageCode = "id"),
        VoiceoverCountryFilterOption("gb", "UK", "🇬🇧", languageCode = "en", accentFilter = "british"),
        VoiceoverCountryFilterOption("au", "Australia", "🇦🇺", languageCode = "en", accentFilter = "australian"),
        VoiceoverCountryFilterOption("ie", "Ireland", "🇮🇪", languageCode = "en", accentFilter = "irish"),
        VoiceoverCountryFilterOption("jp", "Japan", "🇯🇵", languageCode = "ja"),
        VoiceoverCountryFilterOption("kr", "Korea", "🇰🇷", languageCode = "ko"),
        VoiceoverCountryFilterOption("cn", "China", "🇨🇳", languageCode = "zh"),
        VoiceoverCountryFilterOption("fr", "France", "🇫🇷", languageCode = "fr"),
        VoiceoverCountryFilterOption("de", "Germany", "🇩🇪", languageCode = "de"),
        VoiceoverCountryFilterOption("es", "Spain & LatAm", "🇪🇸", languageCode = "es"),
        VoiceoverCountryFilterOption("it", "Italy", "🇮🇹", languageCode = "it"),
        VoiceoverCountryFilterOption("se", "Sweden", "🇸🇪", languageCode = "sv"),
        VoiceoverCountryFilterOption("br", "Brazil & PT", "🇧🇷", languageCode = "pt"),
        VoiceoverCountryFilterOption("in", "India", "🇮🇳", languageCode = "hi"),
        VoiceoverCountryFilterOption("ar", "Arabic", "🇸🇦", languageCode = "ar"),
        VoiceoverCountryFilterOption("us", "USA", "🇺🇸", languageCode = "en", accentFilter = "american")
    )

    val defaultVoices: List<ElevenLabsVoicePreset> = listOf(
        ElevenLabsVoicePreset(
            voiceId = "CwhRBWXzGAHq8TQ4Fs17",
            name = "Atut",
            tagline = "Perfect For Conversational Content",
            gender = "Male",
            accent = "Multilingual Neutral",
            age = "Middle Aged",
            useCase = "Conversational",
            category = "Featured",
            country = "Global",
            countryFlag = "🌍",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "JBFqnCBsd6RMkjVDRZzb",
            name = "George",
            tagline = "Warm British Storytelling",
            gender = "Male",
            accent = "British",
            age = "Middle Aged",
            useCase = "Audiobook",
            category = "Premade",
            country = "United Kingdom",
            countryFlag = "🇬🇧",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "Xb7hH8MSUJpSbSDYk0k2",
            name = "Alice",
            tagline = "Confident British Educator",
            gender = "Female",
            accent = "British",
            age = "Middle Aged",
            useCase = "E-Learning",
            category = "Premade",
            country = "United Kingdom",
            countryFlag = "🇬🇧",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "IKne3meq5aSn9XLyUdCD",
            name = "Charlie",
            tagline = "Casual Australian Podcast Co-Host",
            gender = "Male",
            accent = "Australian",
            age = "Middle Aged",
            useCase = "Conversational",
            category = "Premade",
            country = "Australia",
            countryFlag = "🇦🇺",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "D38z5RcWu1voky8WS1ja",
            name = "Fin",
            tagline = "Expressive Irish Storyteller",
            gender = "Male",
            accent = "Irish",
            age = "Senior",
            useCase = "Characters",
            category = "Premade",
            country = "Ireland",
            countryFlag = "🇮🇪",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "zcAOhNBS3c14rBihAFp1",
            name = "Giovanni",
            tagline = "Warm Italian-English Narrator",
            gender = "Male",
            accent = "Italian",
            age = "Young Adult",
            useCase = "Audiobook",
            category = "Premade",
            country = "Italy",
            countryFlag = "🇮🇹",
            languageCode = "it"
        ),
        ElevenLabsVoicePreset(
            voiceId = "XB0fDUnXU5powFXDhCwa",
            name = "Charlotte",
            tagline = "Velvety Swedish-English Cinema Tone",
            gender = "Female",
            accent = "Swedish",
            age = "Young Adult",
            useCase = "Characters",
            category = "Premade",
            country = "Sweden",
            countryFlag = "🇸🇪",
            languageCode = "sv"
        ),
        ElevenLabsVoicePreset(
            voiceId = "zrHiDhphv9ZnVXBqCLjz",
            name = "Mimi",
            tagline = "Bright Swedish-English Story Voice",
            gender = "Female",
            accent = "Swedish",
            age = "Young Adult",
            useCase = "Audiobook",
            category = "Premade",
            country = "Sweden",
            countryFlag = "🇸🇪",
            languageCode = "sv"
        ),
        ElevenLabsVoicePreset(
            voiceId = "onwK4e9ZLuTAKqWW03F9",
            name = "Daniel",
            tagline = "Authoritative British Presenter",
            gender = "Male",
            accent = "British",
            age = "Middle Aged",
            useCase = "News & Explainer",
            category = "Premade",
            country = "United Kingdom",
            countryFlag = "🇬🇧",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "pFZP5JQG7iQjIQuC4Bku",
            name = "Lily",
            tagline = "Warm & Poised British Narrator",
            gender = "Female",
            accent = "British",
            age = "Middle Aged",
            useCase = "Narration",
            category = "Premade",
            country = "United Kingdom",
            countryFlag = "🇬🇧",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "ThT5KcBeYPX3keUQqHPh",
            name = "Dorothy",
            tagline = "Pleasant British Children & Book Voice",
            gender = "Female",
            accent = "British",
            age = "Young Adult",
            useCase = "Audiobook",
            category = "Premade",
            country = "United Kingdom",
            countryFlag = "🇬🇧",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "Zlb1dXrM653N07WRdFW3",
            name = "Joseph",
            tagline = "Crisp British News Anchor",
            gender = "Male",
            accent = "British",
            age = "Middle Aged",
            useCase = "News & Explainer",
            category = "Premade",
            country = "United Kingdom",
            countryFlag = "🇬🇧",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "CYw3kZ02Hs0563khs1Fj",
            name = "Dave",
            tagline = "Conversational British-Essex Voice",
            gender = "Male",
            accent = "British",
            age = "Young Adult",
            useCase = "Conversational",
            category = "Premade",
            country = "United Kingdom",
            countryFlag = "🇬🇧",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "N2lVS1w4EtoT3dr4eOWO",
            name = "Callum",
            tagline = "Intense Transatlantic Dramatic Lead",
            gender = "Male",
            accent = "Transatlantic",
            age = "Middle Aged",
            useCase = "Characters",
            category = "Premade",
            country = "International",
            countryFlag = "🌍",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "21m00Tcm4TlvDq8ikWAM",
            name = "Rachel",
            tagline = "Calm, Clear & Studio Narration",
            gender = "Female",
            accent = "American",
            age = "Young Adult",
            useCase = "Narration",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "EXAVITQu4vr4xnSDxMaL",
            name = "Sarah",
            tagline = "Soft & Friendly News Anchor",
            gender = "Female",
            accent = "American",
            age = "Young Adult",
            useCase = "News & Explainer",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "9BWtsMINqrJLrRacOk9x",
            name = "Aria",
            tagline = "Expressive & Engaging Host",
            gender = "Female",
            accent = "American",
            age = "Middle Aged",
            useCase = "Social Media",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "pNInz6obpgDQGcFmaJgB",
            name = "Adam",
            tagline = "Deep Documentary & Trailer Voice",
            gender = "Male",
            accent = "American",
            age = "Middle Aged",
            useCase = "Narration",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "TX3LPaxmHKxFdv7VOQHJ",
            name = "Liam",
            tagline = "Articulate & Crisp Product Voice",
            gender = "Male",
            accent = "American",
            age = "Young Adult",
            useCase = "Commercial",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "XrExE9yKIg1WjnnlVkGX",
            name = "Matilda",
            tagline = "Warm & Upbeat Storyteller",
            gender = "Female",
            accent = "American",
            age = "Young Adult",
            useCase = "Audiobook",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "cgSgspJ2msm6clMCkdW9",
            name = "Jessica",
            tagline = "Expressive & Playful Youthful Tone",
            gender = "Female",
            accent = "American",
            age = "Young Adult",
            useCase = "Conversational",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "cjVigY5qzO86Huf0OWal",
            name = "Eric",
            tagline = "Friendly Trustworthy Advisor",
            gender = "Male",
            accent = "American",
            age = "Middle Aged",
            useCase = "Conversational",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "iP95p4xoKVk53GoZ742B",
            name = "Chris",
            tagline = "Casual Everyday Explainer",
            gender = "Male",
            accent = "American",
            age = "Middle Aged",
            useCase = "Conversational",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "nPczCjzI2devNBz1zQrb",
            name = "Brian",
            tagline = "Rich & Resonant Broadcast Baritone",
            gender = "Male",
            accent = "American",
            age = "Middle Aged",
            useCase = "Narration",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "FGY2WhTYpPnrIDTdsKH5",
            name = "Laura",
            tagline = "Upbeat & Quirky Social Creator",
            gender = "Female",
            accent = "American",
            age = "Young Adult",
            useCase = "Social Media",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "SAz9YHcvj6GT2YYXdXww",
            name = "River",
            tagline = "Calm, Confident & Balanced Neutral",
            gender = "Neutral",
            accent = "American",
            age = "Middle Aged",
            useCase = "Conversational",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "bIHbv24MWmeRgasZH58o",
            name = "Will",
            tagline = "Friendly & Approachable Host",
            gender = "Male",
            accent = "American",
            age = "Young Adult",
            useCase = "Social Media",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "pqHfZKP75CvOlQylNhV4",
            name = "Bill",
            tagline = "Trustworthy Mature Documentary Voice",
            gender = "Male",
            accent = "American",
            age = "Senior",
            useCase = "Audiobook",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "jsCqWAovK2LkecY7zXl4",
            name = "Freya",
            tagline = "Expressive & Dynamic Narrator",
            gender = "Female",
            accent = "American",
            age = "Young Adult",
            useCase = "Social Media",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "jBpfuIE2acCO8z3wKNLl",
            name = "Gigi",
            tagline = "Lively Youthful Character Voice",
            gender = "Female",
            accent = "American",
            age = "Young Adult",
            useCase = "Characters",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "pMsXgVXv3BLzUgSXRplE",
            name = "Serena",
            tagline = "Gentle Interactive Story Voice",
            gender = "Female",
            accent = "American",
            age = "Middle Aged",
            useCase = "Audiobook",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        ),
        ElevenLabsVoicePreset(
            voiceId = "z9fAnlkpzviPz146aGWa",
            name = "Glinda",
            tagline = "Magical Fantasy Character Voice",
            gender = "Female",
            accent = "American",
            age = "Middle Aged",
            useCase = "Characters",
            category = "Premade",
            country = "United States",
            countryFlag = "🇺🇸",
            languageCode = "en"
        )
    )
}

object ElevenLabsTtsClient {

    suspend fun fetchVoices(
        baseClient: OkHttpClient,
        elevenLabsApiKey: String?,
        proxyBaseUrl: String
    ): List<ElevenLabsVoicePreset> = withContext(Dispatchers.IO) {
        val rootProxy = BackendProxyClient.normalizeProxyRoot(proxyBaseUrl)
        val resolvedKey = elevenLabsApiKey?.trim()?.takeIf { it.isNotBlank() && it != "proxy_active" }
        val firebaseToken = BackendProxyClient.getFirebaseIdToken()

        val candidateUrls = if (!resolvedKey.isNullOrBlank()) {
            listOf("https://api.elevenlabs.io/v1/voices")
        } else {
            listOf(
                "$rootProxy/api/tts/voices",
                "$rootProxy/api/voices",
                "$rootProxy/api/elevenlabs/voices",
                "$rootProxy/v1/voices"
            )
        }

        val fetched = mutableListOf<ElevenLabsVoicePreset>()
        for (url in candidateUrls) {
            try {
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .get()
                if (!resolvedKey.isNullOrBlank()) {
                    reqBuilder.header("xi-api-key", resolvedKey)
                } else {
                    reqBuilder.header("Authorization", "Bearer proxy_active")
                    if (!firebaseToken.isNullOrBlank()) {
                        reqBuilder.header("X-Firebase-Auth", firebaseToken)
                    }
                }
                baseClient.newCall(reqBuilder.build()).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string().orEmpty()
                        val parsed = parseVoicesJson(body)
                        if (parsed.isNotEmpty()) {
                            fetched.addAll(parsed)
                        }
                    }
                }
                if (fetched.isNotEmpty()) break
            } catch (_: Exception) {
                // Fallback to curated catalog if live voices endpoint is unavailable
            }
        }

        // Also pull global international voices from ElevenLabs Shared Voice Library
        // across Indonesia, Japan, Korea, France, Germany, Spain, Brazil, India, Arabic, Italy, China, UK, Australia.
        val sharedGlobalLanguages = listOf("id", "ja", "ko", "fr", "de", "es", "pt", "hi", "ar", "it", "zh")
        for (lang in sharedGlobalLanguages) {
            val regional = fetchSharedVoicesInternal(
                baseClient = baseClient,
                resolvedKey = resolvedKey,
                rootProxy = rootProxy,
                firebaseToken = firebaseToken,
                languageCode = lang,
                accent = null,
                pageSize = 6
            )
            if (regional.isNotEmpty()) {
                fetched.addAll(regional)
            }
        }
        val trendingGlobal = fetchSharedVoicesInternal(
            baseClient = baseClient,
            resolvedKey = resolvedKey,
            rootProxy = rootProxy,
            firebaseToken = firebaseToken,
            languageCode = null,
            accent = null,
            pageSize = 24
        )
        if (trendingGlobal.isNotEmpty()) {
            fetched.addAll(trendingGlobal)
        }

        mergeVoicesCatalog(ElevenLabsTtsCatalog.defaultVoices, fetched)
    }

    suspend fun fetchSharedVoicesForCountry(
        baseClient: OkHttpClient,
        elevenLabsApiKey: String?,
        proxyBaseUrl: String,
        languageCode: String?,
        accent: String? = null,
        searchQuery: String? = null,
        pageSize: Int = 20
    ): List<ElevenLabsVoicePreset> = withContext(Dispatchers.IO) {
        val rootProxy = BackendProxyClient.normalizeProxyRoot(proxyBaseUrl)
        val resolvedKey = elevenLabsApiKey?.trim()?.takeIf { it.isNotBlank() && it != "proxy_active" }
        val firebaseToken = BackendProxyClient.getFirebaseIdToken()
        fetchSharedVoicesInternal(
            baseClient = baseClient,
            resolvedKey = resolvedKey,
            rootProxy = rootProxy,
            firebaseToken = firebaseToken,
            languageCode = languageCode,
            accent = accent,
            searchQuery = searchQuery,
            pageSize = pageSize
        )
    }

    fun mergeVoicesCatalog(
        existing: List<ElevenLabsVoicePreset>,
        incoming: List<ElevenLabsVoicePreset>
    ): List<ElevenLabsVoicePreset> {
        val merged = LinkedHashMap<String, ElevenLabsVoicePreset>()
        existing.forEach { merged[it.voiceId] = it }
        incoming.forEach { v ->
            val prev = merged[v.voiceId]
            if (prev == null) {
                merged[v.voiceId] = v
            } else {
                merged[v.voiceId] = prev.copy(
                    previewUrl = v.previewUrl ?: prev.previewUrl,
                    country = if (prev.country == "Global" && v.country != "Global") v.country else prev.country,
                    countryFlag = if (prev.countryFlag == "🌍" && v.countryFlag != "🌍") v.countryFlag else prev.countryFlag,
                    publicOwnerId = v.publicOwnerId ?: prev.publicOwnerId
                )
            }
        }
        return merged.values.toList()
    }

    private fun fetchSharedVoicesInternal(
        baseClient: OkHttpClient,
        resolvedKey: String?,
        rootProxy: String,
        firebaseToken: String?,
        languageCode: String?,
        accent: String?,
        searchQuery: String? = null,
        pageSize: Int = 10
    ): List<ElevenLabsVoicePreset> {
        val queryParts = buildList {
            add("page_size=${pageSize.coerceIn(1, 50)}")
            add("sort=trending")
            if (!languageCode.isNullOrBlank()) {
                add("language=${java.net.URLEncoder.encode(languageCode.trim(), "UTF-8")}")
            }
            if (!accent.isNullOrBlank()) {
                add("accent=${java.net.URLEncoder.encode(accent.trim(), "UTF-8")}")
            }
            if (!searchQuery.isNullOrBlank()) {
                add("search=${java.net.URLEncoder.encode(searchQuery.trim(), "UTF-8")}")
            }
        }.joinToString("&")

        val urls = if (!resolvedKey.isNullOrBlank()) {
            listOf("https://api.elevenlabs.io/v1/shared-voices?$queryParts")
        } else {
            listOf(
                "$rootProxy/api/tts/shared-voices?$queryParts",
                "$rootProxy/api/shared-voices?$queryParts",
                "https://api.elevenlabs.io/v1/shared-voices?$queryParts"
            )
        }

        for (url in urls) {
            try {
                val isElevenLabsDirect = url.startsWith("https://api.elevenlabs.io")
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .get()
                if (isElevenLabsDirect) {
                    if (!resolvedKey.isNullOrBlank()) {
                        reqBuilder.header("xi-api-key", resolvedKey)
                    }
                } else {
                    reqBuilder.header("Authorization", "Bearer proxy_active")
                    if (!firebaseToken.isNullOrBlank()) {
                        reqBuilder.header("X-Firebase-Auth", firebaseToken)
                    }
                }
                baseClient.newCall(reqBuilder.build()).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string().orEmpty()
                        val parsed = parseVoicesJson(body, defaultShared = true)
                        if (parsed.isNotEmpty()) return parsed
                    }
                }
            } catch (_: Exception) {
                // Ignore individual region timeout/error and continue
            }
        }
        return emptyList()
    }

    private fun resolveCountryAndFlag(
        rawLanguage: String,
        rawAccent: String,
        rawLocale: String
    ): Triple<String, String, String> {
        val lang = rawLanguage.trim().lowercase()
        val acc = rawAccent.trim().lowercase()
        val loc = rawLocale.trim().lowercase()

        if (acc.contains("indones") || lang == "id" || loc.startsWith("id")) {
            return Triple("Indonesia", "🇮🇩", "id")
        }
        if (acc.contains("japan") || lang == "ja" || loc.startsWith("ja")) {
            return Triple("Japan", "🇯🇵", "ja")
        }
        if (acc.contains("korea") || lang == "ko" || loc.startsWith("ko")) {
            return Triple("South Korea", "🇰🇷", "ko")
        }
        if (acc.contains("chin") || acc.contains("mandarin") || acc.contains("taiwan") || lang == "zh" || loc.startsWith("zh")) {
            return Triple("China", "🇨🇳", "zh")
        }
        if (acc.contains("malay") || lang == "ms" || loc.startsWith("ms")) {
            return Triple("Malaysia", "🇲🇾", "ms")
        }
        if (acc.contains("thai") || lang == "th" || loc.startsWith("th")) {
            return Triple("Thailand", "🇹🇭", "th")
        }
        if (acc.contains("vietnam") || lang == "vi" || loc.startsWith("vi")) {
            return Triple("Vietnam", "🇻🇳", "vi")
        }
        if (acc.contains("filipin") || lang == "fil" || lang == "tl") {
            return Triple("Philippines", "🇵🇭", "fil")
        }
        if (acc.contains("indian") || acc.contains("hindi") || lang == "hi" || loc.contains("-in")) {
            return Triple("India", "🇮🇳", if (lang == "hi") "hi" else "en")
        }
        if (acc.contains("arab") || lang == "ar" || loc.startsWith("ar")) {
            return Triple("Arabic", "🇸🇦", "ar")
        }
        if (acc.contains("turk") || lang == "tr" || loc.startsWith("tr")) {
            return Triple("Turkey", "🇹🇷", "tr")
        }
        if (acc.contains("french") || acc.contains("français") || lang == "fr" || loc.startsWith("fr")) {
            return Triple("France", "🇫🇷", "fr")
        }
        if (acc.contains("german") || acc.contains("deutsch") || lang == "de" || loc.startsWith("de")) {
            return Triple("Germany", "🇩🇪", "de")
        }
        if (acc.contains("ital") || lang == "it" || loc.startsWith("it")) {
            return Triple("Italy", "🇮🇹", "it")
        }
        if (acc.contains("swed") || lang == "sv" || loc.startsWith("sv")) {
            return Triple("Sweden", "🇸🇪", "sv")
        }
        if (acc.contains("dutch") || lang == "nl" || loc.startsWith("nl")) {
            return Triple("Netherlands", "🇳🇱", "nl")
        }
        if (acc.contains("polish") || lang == "pl" || loc.startsWith("pl")) {
            return Triple("Poland", "🇵🇱", "pl")
        }
        if (acc.contains("russ") || lang == "ru" || loc.startsWith("ru")) {
            return Triple("Russia", "🇷🇺", "ru")
        }
        if (acc.contains("brazil") || loc == "pt-br") {
            return Triple("Brazil", "🇧🇷", "pt")
        }
        if (acc.contains("portug") || lang == "pt" || loc.startsWith("pt")) {
            return Triple("Portugal", "🇵🇹", "pt")
        }
        if (acc.contains("mexic") || acc.contains("latin") || acc.contains("colomb") || acc.contains("argent") || loc == "es-mx" || loc == "es-419") {
            return Triple("Latin America", "🇲🇽", "es")
        }
        if (acc.contains("span") || lang == "es" || loc.startsWith("es")) {
            return Triple("Spain", "🇪🇸", "es")
        }
        if (acc.contains("british") || acc.contains("english") || acc.contains("cockney") || acc.contains("essex") || loc == "en-gb") {
            return Triple("United Kingdom", "🇬🇧", "en")
        }
        if (acc.contains("austral") || loc == "en-au") {
            return Triple("Australia", "🇦🇺", "en")
        }
        if (acc.contains("irish") || loc == "en-ie") {
            return Triple("Ireland", "🇮🇪", "en")
        }
        if (acc.contains("scott") || loc == "en-scotland") {
            return Triple("Scotland", "🏴󠁧󠁢󠁳󠁣󠁴󠁿", "en")
        }
        if (acc.contains("canad") || loc == "en-ca") {
            return Triple("Canada", "🇨🇦", "en")
        }
        if (acc.contains("african") || acc.contains("niger") || loc == "en-za" || loc == "en-ng") {
            return Triple("South Africa", "🇿🇦", "en")
        }
        if (acc.contains("american") || loc == "en-us") {
            return Triple("United States", "🇺🇸", "en")
        }
        if (acc.contains("transatlantic")) {
            return Triple("International", "🌍", "en")
        }
        return Triple("Global", "🌍", lang.ifBlank { "en" })
    }

    private fun parseVoicesJson(raw: String, defaultShared: Boolean = false): List<ElevenLabsVoicePreset> {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) return emptyList()
        return runCatching {
            val array: JSONArray? = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                val obj = JSONObject(trimmed)
                obj.optJSONArray("voices")
                    ?: obj.optJSONArray("data")
                    ?: obj.optJSONObject("data")?.optJSONArray("voices")
            }
            if (array == null) return@runCatching emptyList()
            val out = mutableListOf<ElevenLabsVoicePreset>()
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("voice_id").ifBlank { item.optString("id") }.trim()
                val name = item.optString("name").trim()
                if (id.isBlank() || name.isBlank()) continue

                val labels = item.optJSONObject("labels")
                val verifiedLangs = item.optJSONArray("verified_languages")
                val firstVerified = verifiedLangs?.optJSONObject(0)

                val rawGender = (labels?.optString("gender").orEmpty()
                    .ifBlank { item.optString("gender") }).trim()
                val gender = rawGender.replaceFirstChar { it.uppercase() }.ifBlank { "Neutral" }

                val rawAccent = (labels?.optString("accent").orEmpty()
                    .ifBlank { item.optString("accent") }
                    .ifBlank { firstVerified?.optString("accent").orEmpty() }).trim()
                val rawLang = (labels?.optString("language").orEmpty()
                    .ifBlank { item.optString("language") }
                    .ifBlank { firstVerified?.optString("language").orEmpty() }).trim()
                val rawLocale = (labels?.optString("locale").orEmpty()
                    .ifBlank { item.optString("locale") }
                    .ifBlank { firstVerified?.optString("locale").orEmpty() }).trim()

                val (country, countryFlag, resolvedLangCode) = resolveCountryAndFlag(rawLang, rawAccent, rawLocale)
                val accent = rawAccent.replace("_", " ").replaceFirstChar { it.uppercase() }
                    .ifBlank { country }

                val rawAge = (labels?.optString("age").orEmpty()
                    .ifBlank { item.optString("age") }).trim()
                val age = rawAge.replace("_", " ").replaceFirstChar { it.uppercase() }.ifBlank { "Adult" }

                val rawUseCase = (labels?.optString("use_case").orEmpty()
                    .ifBlank { labels?.optString("use case").orEmpty() }
                    .ifBlank { item.optString("use_case") }).trim()
                val useCase = rawUseCase.replace("_", " ").replaceFirstChar { it.uppercase() }.ifBlank { "Conversational" }

                val desc = labels?.optString("description").orEmpty()
                    .ifBlank { item.optString("description") }
                    .trim()
                    .take(64)
                val tagline = desc.ifBlank { "$country · $useCase" }
                val rawCat = item.optString("category").replace("_", " ").replaceFirstChar { it.uppercase() }
                val publicOwnerId = item.optString("public_owner_id").trim().takeIf { it.isNotBlank() }
                val isShared = defaultShared || publicOwnerId != null
                val category = rawCat.ifBlank { if (isShared) "Community" else "ElevenLabs" }
                val previewUrl = item.optString("preview_url").takeIf { it.startsWith("http") }

                out.add(
                    ElevenLabsVoicePreset(
                        voiceId = id,
                        name = name,
                        tagline = tagline,
                        gender = gender,
                        accent = accent,
                        age = age,
                        useCase = useCase,
                        category = category,
                        previewUrl = previewUrl,
                        country = country,
                        countryFlag = countryFlag,
                        languageCode = resolvedLangCode,
                        publicOwnerId = publicOwnerId,
                        isSharedLibrary = isShared
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    suspend fun synthesizeSpeechSegments(
        baseClient: OkHttpClient,
        segments: List<VoiceoverSpeechSegmentInput>,
        modelId: String,
        speed: Float,
        stability: Float,
        similarityBoost: Float,
        styleExaggeration: Float,
        useSpeakerBoost: Boolean,
        outputFormat: String = "mp3_44100_128",
        customApiKey: String?,
        proxyBaseUrl: String,
        isPreview: Boolean = false,
        onLogMessage: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val validSegments = segments.filter { it.text.isNotBlank() }
        require(validSegments.isNotEmpty()) { "Please enter text in at least one speech block." }

        val rootProxy = BackendProxyClient.normalizeProxyRoot(proxyBaseUrl)
        val firebaseToken = BackendProxyClient.getFirebaseIdToken()
        val resolvedKey = customApiKey?.trim()?.takeIf { it.isNotBlank() && it != "proxy_active" }
        val useDirectElevenLabs = !resolvedKey.isNullOrBlank()
        val modelMeta = ElevenLabsTtsCatalog.models.firstOrNull { it.modelId == modelId }
            ?: ElevenLabsTtsCatalog.models.first()

        onLogMessage(
            if (useDirectElevenLabs) {
                "> ElevenLabs API key resolved. Using direct ElevenLabs TTS v1 pipeline...\n"
            } else {
                "> Routing ElevenLabs TTS via secure backend proxy (provider: elevenlabs)...\n"
            }
        )
        onLogMessage(
            "> Model: ${modelMeta.displayName} (${modelMeta.modelId}) | Segments: ${validSegments.size} | " +
                "Speed: ${String.format(java.util.Locale.US, "%.2fx", speed)}\n"
        )

        val ttsClient = baseClient.newBuilder()
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()

        val segmentBytesList = mutableListOf<ByteArray>()
        validSegments.forEachIndexed { index, segment ->
            onLogMessage(
                "> Synthesizing block ${index + 1}/${validSegments.size} " +
                    "[${segment.voiceDisplayLabel.substringBefore(" - ")} • ${segment.languageCode.uppercase()}] " +
                    "(${segment.text.length} chars)...\n"
            )
            val audioBytes = synthesizeSingleSegment(
                client = ttsClient,
                segment = segment,
                modelMeta = modelMeta,
                speed = speed.coerceIn(0.70f, 1.20f),
                stability = stability.coerceIn(0f, 1f),
                similarityBoost = similarityBoost.coerceIn(0f, 1f),
                styleExaggeration = styleExaggeration.coerceIn(0f, 1f),
                useSpeakerBoost = useSpeakerBoost,
                outputFormat = outputFormat,
                resolvedKey = resolvedKey,
                rootProxy = rootProxy,
                firebaseToken = firebaseToken,
                onLogMessage = onLogMessage
            )
            segmentBytesList.add(audioBytes)
        }

        val combinedBytes = if (segmentBytesList.size == 1) {
            segmentBytesList.first()
        } else {
            onLogMessage("> Stitching ${segmentBytesList.size} speech segments into unified track...\n")
            mergeAudioSegments(segmentBytesList)
        }

        val subFolder = if (isPreview) "tts_previews" else "generated_voiceovers"
        val outDir = File(com.example.AppContextProvider.context.filesDir, subFolder)
        if (!outDir.exists()) outDir.mkdirs()

        val ext = detectAudioExtension(combinedBytes, outputFormat)
        val prefix = if (isPreview) "preview" else "elevenlabs_tts"
        val outFile = File(outDir, "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID()}.$ext")
        FileOutputStream(outFile).use { it.write(combinedBytes) }

        onLogMessage("> Saved ${combinedBytes.size} bytes (.$ext) locally for instant playback.\n")
        "file://${outFile.absolutePath}"
    }

    private fun synthesizeSingleSegment(
        client: OkHttpClient,
        segment: VoiceoverSpeechSegmentInput,
        modelMeta: ElevenLabsTtsModelOption,
        speed: Float,
        stability: Float,
        similarityBoost: Float,
        styleExaggeration: Float,
        useSpeakerBoost: Boolean,
        outputFormat: String,
        resolvedKey: String?,
        rootProxy: String,
        firebaseToken: String?,
        onLogMessage: (String) -> Unit
    ): ByteArray {
        val useDirect = !resolvedKey.isNullOrBlank()
        val voiceId = segment.voiceId.ifBlank { "CwhRBWXzGAHq8TQ4Fs17" }

        // If the user selected a voice from ElevenLabs Shared Library, add it to their workspace before synthesizing
        if (!segment.publicOwnerId.isNullOrBlank()) {
            ensureSharedVoiceAdded(
                client = client,
                publicOwnerId = segment.publicOwnerId,
                voiceId = voiceId,
                voiceName = segment.voiceDisplayLabel.substringBefore(" - ").ifBlank { "Voice Talent" },
                resolvedKey = resolvedKey,
                rootProxy = rootProxy,
                firebaseToken = firebaseToken,
                onLogMessage = onLogMessage
            )
        }

        fun buildPayload(
            includeLanguageCode: Boolean,
            includeSpeed: Boolean,
            includeProvider: Boolean,
            minimalSettings: Boolean = false
        ): JSONObject {
            val isV3 = modelMeta.modelId.equals("eleven_v3", ignoreCase = true)
            val effectiveStability = if (isV3) {
                when {
                    stability < 0.25f -> 0.0
                    stability < 0.75f -> 0.5
                    else -> 1.0
                }
            } else {
                stability.toDouble()
            }
            val settings = JSONObject().apply {
                put("stability", effectiveStability)
                put("similarity_boost", similarityBoost.toDouble())
                if (!minimalSettings) {
                    put("style", styleExaggeration.toDouble())
                    put("use_speaker_boost", useSpeakerBoost)
                }
                if (includeSpeed) {
                    put("speed", speed.toDouble())
                }
            }
            return JSONObject().apply {
                put("text", segment.text.trim())
                put("model_id", modelMeta.modelId)
                put("voice_settings", settings)
                if (includeLanguageCode && modelMeta.supportsLanguageCode && segment.languageCode.isNotBlank()) {
                    put("language_code", segment.languageCode.lowercase())
                }
                if (includeProvider) {
                    put("provider", "elevenlabs")
                    put("voice_id", voiceId)
                    put("voice", voiceId)
                    put("model", modelMeta.modelId)
                    put("input", segment.text.trim())
                    put("output_format", outputFormat)
                    if (!segment.publicOwnerId.isNullOrBlank()) {
                        put("public_owner_id", segment.publicOwnerId)
                        put("voice_name", segment.voiceDisplayLabel.substringBefore(" - "))
                    }
                }
            }
        }

        val endpoints = if (useDirect) {
            listOf("https://api.elevenlabs.io/v1/text-to-speech/$voiceId?output_format=$outputFormat")
        } else {
            listOf(
                "$rootProxy/api/tts",
                "$rootProxy/api/text-to-speech",
                "$rootProxy/api/text-to-speech/$voiceId",
                "$rootProxy/api/elevenlabs/text-to-speech/$voiceId",
                "$rootProxy/api/elevenlabs/text-to-speech",
                "$rootProxy/api/elevenlabs/tts",
                "$rootProxy/api/audio/speech",
                "$rootProxy/api/audio/tts",
                "$rootProxy/api/voiceover",
                "$rootProxy/api/speech",
                "$rootProxy/api/voice",
                "$rootProxy/v1/text-to-speech/$voiceId",
                "$rootProxy/v1/audio/speech"
            )
        }

        var lastError: Exception? = null
        var sawOnlyNotFound = false

        for (endpoint in endpoints) {
            val variants = listOf(
                buildPayload(includeLanguageCode = true, includeSpeed = true, includeProvider = !useDirect, minimalSettings = false),
                buildPayload(includeLanguageCode = false, includeSpeed = false, includeProvider = !useDirect, minimalSettings = true)
            )
            for ((variantIndex, payload) in variants.withIndex()) {
                val requestBody = payload.toString().toRequestBody("application/json".toMediaTypeOrNull())
                val reqBuilder = Request.Builder()
                    .url(endpoint)
                    .header("Content-Type", "application/json")
                    .header("Accept", "audio/mpeg, audio/*, application/json")
                    .post(requestBody)

                if (useDirect) {
                    reqBuilder.header("xi-api-key", resolvedKey!!)
                } else {
                    reqBuilder.header("Authorization", "Bearer proxy_active")
                    if (!firebaseToken.isNullOrBlank()) {
                        reqBuilder.header("X-Firebase-Auth", firebaseToken)
                    }
                }

                try {
                    client.newCall(reqBuilder.build()).execute().use { response ->
                        val contentType = response.header("Content-Type").orEmpty().lowercase()
                        val rawBytes = response.body?.bytes() ?: ByteArray(0)
                        if (response.isSuccessful) {
                            return extractAudioBytesFromResponse(client, rawBytes, contentType)
                        }
                        val errStr = runCatching { String(rawBytes) }.getOrDefault("")
                        val parsedErr = extractElevenLabsError(errStr, response.message)

                        if (response.code == 404 || response.code == 405) {
                            sawOnlyNotFound = true
                            lastError = IllegalStateException("HTTP ${response.code}: $parsedErr")
                            break // try next endpoint
                        }
                        sawOnlyNotFound = false
                        if (variantIndex == 0 && (response.code == 422 || response.code == 400)) {
                            onLogMessage("> Adjusting optional ElevenLabs voice parameters and retrying...\n")
                            continue
                        }
                        val hint = when (response.code) {
                            401, 403 -> " (Verify your ElevenLabs API key or TTS permissions)"
                            422 -> " (Check text length, voice ID, or model settings)"
                            429 -> " (ElevenLabs rate limit or character quota reached)"
                            else -> ""
                        }
                        throw IllegalStateException(
                            "ElevenLabs TTS HTTP ${response.code}: ${BackendProxyClient.sanitizeForDisplay(parsedErr, rootProxy)}$hint"
                        )
                    }
                } catch (e: Exception) {
                    lastError = e
                    if (e is IllegalStateException && e.message?.contains("ElevenLabs TTS HTTP") == true &&
                        !e.message.orEmpty().contains("HTTP 404")
                    ) {
                        throw e
                    }
                }
            }
        }

        if (!useDirect && sawOnlyNotFound) {
            throw IllegalStateException(
                "ElevenLabs TTS route is not active on the backend proxy yet (HTTP 404). Tap 'Set ElevenLabs API Key' to connect directly with your ElevenLabs key, or enable POST /api/tts on your proxy."
            )
        }

        throw lastError ?: IllegalStateException(
            "Unable to reach ElevenLabs TTS endpoint on secure proxy or ElevenLabs API."
        )
    }

    private fun ensureSharedVoiceAdded(
        client: OkHttpClient,
        publicOwnerId: String,
        voiceId: String,
        voiceName: String,
        resolvedKey: String?,
        rootProxy: String,
        firebaseToken: String?,
        onLogMessage: (String) -> Unit
    ) {
        val addBody = JSONObject().apply {
            put("new_name", voiceName.take(40))
            put("public_owner_id", publicOwnerId)
            put("voice_id", voiceId)
        }.toString().toRequestBody("application/json".toMediaTypeOrNull())

        val targetUrl = if (!resolvedKey.isNullOrBlank()) {
            "https://api.elevenlabs.io/v1/voices/add/${java.net.URLEncoder.encode(publicOwnerId, "UTF-8")}/${java.net.URLEncoder.encode(voiceId, "UTF-8")}"
        } else {
            "$rootProxy/api/tts/add-voice"
        }

        try {
            val reqBuilder = Request.Builder()
                .url(targetUrl)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .post(addBody)
            if (!resolvedKey.isNullOrBlank()) {
                reqBuilder.header("xi-api-key", resolvedKey)
            } else {
                reqBuilder.header("Authorization", "Bearer proxy_active")
                if (!firebaseToken.isNullOrBlank()) {
                    reqBuilder.header("X-Firebase-Auth", firebaseToken)
                }
            }
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.isSuccessful) {
                    onLogMessage("> Added community voice \"$voiceName\" to ElevenLabs workspace.\n")
                }
            }
        } catch (_: Exception) {
            // Safe to ignore if already in workspace or proxy handles it in /api/tts
        }
    }

    private fun extractAudioBytesFromResponse(
        client: OkHttpClient,
        rawBytes: ByteArray,
        contentType: String
    ): ByteArray {
        val trimmedStart = runCatching {
            String(rawBytes, 0, minOf(rawBytes.size, 64)).trimStart()
        }.getOrDefault("")

        if (contentType.contains("application/json") || trimmedStart.startsWith("{")) {
            val jsonStr = runCatching { String(rawBytes) }.getOrDefault("")
            val json = JSONObject(jsonStr)
            val nested = json.optJSONObject("data") ?: json.optJSONObject("result")
            val remoteUrl = json.optString("url")
                .ifBlank { json.optString("audioUrl") }
                .ifBlank { json.optString("audio_url") }
                .ifBlank { nested?.optString("url").orEmpty() }
                .ifBlank { nested?.optString("audioUrl").orEmpty() }
                .ifBlank { nested?.optString("audio_url").orEmpty() }

            if (remoteUrl.startsWith("data:", ignoreCase = true)) {
                val b64 = remoteUrl.substringAfter("base64,", "")
                if (b64.isNotBlank()) return validateAudioPayload(Base64.decode(b64, Base64.DEFAULT))
            }
            if (remoteUrl.startsWith("http://", ignoreCase = true) || remoteUrl.startsWith("https://", ignoreCase = true)) {
                val dlReq = Request.Builder().url(remoteUrl).get().build()
                client.newCall(dlReq).execute().use { dlResp ->
                    if (dlResp.isSuccessful) {
                        val downloaded = dlResp.body?.bytes() ?: ByteArray(0)
                        return validateAudioPayload(downloaded)
                    }
                }
            }
            val audioB64 = json.optString("audio_base64")
                .ifBlank { json.optString("audio") }
                .ifBlank { json.optString("b64_json") }
                .ifBlank { nested?.optString("audio_base64").orEmpty() }
                .ifBlank { nested?.optString("audio").orEmpty() }
            if (audioB64.isNotBlank()) {
                val clean = audioB64.substringAfter("base64,", audioB64)
                return validateAudioPayload(Base64.decode(clean, Base64.DEFAULT))
            }
            throw IllegalStateException("ElevenLabs Proxy Error: ${extractElevenLabsError(jsonStr, "Unexpected JSON response")}")
        }
        return validateAudioPayload(rawBytes)
    }

    private fun validateAudioPayload(bytes: ByteArray): ByteArray {
        if (bytes.size < 128) {
            throw IllegalStateException("Invalid audio payload (${bytes.size} bytes).")
        }
        val head = runCatching { String(bytes, 0, minOf(bytes.size, 64)).trimStart().lowercase() }.getOrDefault("")
        if (head.startsWith("<!doctype") || head.startsWith("<html")) {
            throw IllegalStateException("Server returned HTML instead of audio data.")
        }
        if (head.startsWith("{") && head.contains("\"error\"")) {
            throw IllegalStateException(extractElevenLabsError(String(bytes), "Server returned JSON error"))
        }
        return bytes
    }

    private fun extractElevenLabsError(rawBody: String, fallback: String): String {
        val trimmed = rawBody.trim()
        if (trimmed.startsWith("<!doctype", ignoreCase = true) || trimmed.startsWith("<html", ignoreCase = true)) {
            val preMatch = Regex("<pre>(.*?)</pre>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                .find(trimmed)
                ?.groupValues
                ?.getOrNull(1)
                ?.trim()
            val stripped = (preMatch ?: trimmed.replace(Regex("<[^>]+>"), " "))
                .replace(Regex("\\s+"), " ")
                .trim()
            return stripped.ifBlank { fallback }
        }
        return try {
            val errJson = JSONObject(trimmed)
            val detail = errJson.opt("detail")
            when (detail) {
                is JSONObject -> {
                    val status = detail.optString("status", "")
                    val msg = detail.optString("message", "")
                    listOf(status, msg).filter { it.isNotBlank() }.joinToString(": ").ifBlank { trimmed }
                }
                is JSONArray -> detail.toString()
                is String -> detail
                else -> errJson.optString("message", errJson.optString("error", trimmed))
            }.ifBlank { fallback }
        } catch (_: Exception) {
            trimmed.ifBlank { fallback }
        }
    }

    private fun mergeAudioSegments(segments: List<ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        segments.forEachIndexed { idx, bytes ->
            val clean = if (idx == 0) {
                stripTrailingId3v1(bytes)
            } else {
                stripTrailingId3v1(stripLeadingId3v2(bytes))
            }
            out.write(clean)
        }
        return out.toByteArray()
    }

    private fun stripLeadingId3v2(bytes: ByteArray): ByteArray {
        if (bytes.size < 10) return bytes
        if (bytes[0] == 'I'.code.toByte() && bytes[1] == 'D'.code.toByte() && bytes[2] == '3'.code.toByte()) {
            val tagSize = ((bytes[6].toInt() and 0x7F) shl 21) or
                ((bytes[7].toInt() and 0x7F) shl 14) or
                ((bytes[8].toInt() and 0x7F) shl 7) or
                (bytes[9].toInt() and 0x7F)
            val startOffset = 10 + tagSize
            if (startOffset in 10 until bytes.size) {
                return bytes.copyOfRange(startOffset, bytes.size)
            }
        }
        return bytes
    }

    private fun stripTrailingId3v1(bytes: ByteArray): ByteArray {
        if (bytes.size > 128) {
            val tagStart = bytes.size - 128
            if (bytes[tagStart] == 'T'.code.toByte() &&
                bytes[tagStart + 1] == 'A'.code.toByte() &&
                bytes[tagStart + 2] == 'G'.code.toByte()
            ) {
                return bytes.copyOfRange(0, tagStart)
            }
        }
        return bytes
    }

    private fun detectAudioExtension(bytes: ByteArray, outputFormat: String): String {
        return when {
            bytes.size >= 4 && bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() -> "wav"
            bytes.size >= 4 && bytes[0] == 'O'.code.toByte() && bytes[1] == 'g'.code.toByte() && bytes[2] == 'g'.code.toByte() && bytes[3] == 'S'.code.toByte() -> "ogg"
            outputFormat.startsWith("pcm", ignoreCase = true) -> "wav"
            else -> "mp3"
        }
    }
}

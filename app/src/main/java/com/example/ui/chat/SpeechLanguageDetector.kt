package com.example.ui.chat

import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * On-device speech text sanitizer and language detector for Android TextToSpeech.
 * Detects the language of an AI response (and falls back/combines with the user's
 * preceding prompt when the response is short, ambiguous, or technical/code-heavy)
 * so the "Read" action speaks using the appropriate TTS locale.
 */
object SpeechLanguageDetector {

    private const val MAX_TTS_CHUNK_CHARS = 3500

    private val FENCED_CODE_REGEX = Regex("```[\\s\\S]*?```")
    private val INLINE_CODE_REGEX = Regex("`([^`]*)`")
    private val MARKDOWN_LINK_REGEX = Regex("\\[([^\\]]+)]\\(([^)]+)\\)")
    private val URL_REGEX = Regex("https?://\\S+")
    private val MARKDOWN_HEADER_OR_QUOTE_REGEX = Regex("(?m)^\\s{0,3}(?:#{1,6}|>|[-*+]\\s+|\\d+\\.\\s+)")
    private val WORD_TOKEN_REGEX = Regex("[\\p{L}\\p{M}]+(?:'[\\p{L}\\p{M}]+)?")

    private val INDONESIAN_STOPWORDS = setOf(
        "yang", "dan", "di", "ke", "dari", "ini", "itu", "untuk", "dengan", "tidak",
        "tak", "bisa", "dapat", "ada", "adalah", "akan", "juga", "atau", "saya",
        "aku", "kamu", "anda", "kita", "kami", "mereka", "sudah", "belum", "sedang",
        "telah", "karena", "sehingga", "jika", "kalau", "bila", "namun", "tetapi",
        "tapi", "seperti", "dalam", "pada", "oleh", "secara", "tentang", "bagaimana",
        "apa", "siapa", "mengapa", "kenapa", "kapan", "dimana", "berapa", "apakah",
        "tolong", "silakan", "silahkan", "maaf", "terima", "kasih", "halo", "hai",
        "selamat", "iya", "bukan", "jangan", "lebih", "sangat", "sekali", "semua",
        "setiap", "hanya", "saja", "lagi", "masih", "harus", "perlu", "ingin",
        "mau", "bantu", "buat", "membuat", "contoh", "penjelasan", "berikut",
        "bahasa", "menggunakan", "penggunaan", "fungsi", "fitur", "hasil", "jawaban",
        "pertanyaan", "coba", "baik", "bagus", "benar", "salah", "jelas", "singkat",
        "mudah", "cepat", "ya", "yuk", "nah", "dong", "kok", "sih", "deh", "nih",
        "ketika", "saat", "setelah", "sebelum", "agar", "supaya", "walaupun", "meskipun",
        "antara", "melalui", "tersebut", "lainnya", "pertama", "kedua", "ketiga",
        "caranya", "cara", "artinya", "arti", "maksudnya", "maksud", "kenali",
        "pastikan", "perhatikan", "lakukan", "gunakan", "pilih", "klik", "tekan"
    )

    private val ENGLISH_STOPWORDS = setOf(
        "the", "is", "are", "was", "were", "be", "been", "being", "have", "has",
        "had", "do", "does", "did", "will", "would", "could", "should", "can",
        "may", "might", "must", "shall", "this", "that", "these", "those", "with",
        "from", "for", "and", "or", "but", "not", "you", "your", "yours", "we",
        "our", "they", "their", "them", "she", "her", "his", "him", "its", "what",
        "which", "who", "whom", "whose", "how", "why", "when", "where", "here",
        "there", "about", "into", "through", "during", "before", "after", "above",
        "below", "between", "please", "hello", "thanks", "thank", "yes", "sure",
        "certainly", "don't", "doesn't", "didn't", "can't", "won't", "wouldn't",
        "couldn't", "shouldn't", "it's", "that's", "you're", "we're", "they're",
        "i'm", "i've", "i'll", "here's", "there's", "because", "although", "however",
        "while", "if", "then", "than", "also", "just", "only", "very", "really",
        "some", "any", "all", "each", "every", "other", "another", "more", "most"
    )

    private val SPANISH_STOPWORDS = setOf(
        "el", "la", "los", "las", "de", "del", "que", "y", "en", "un", "una",
        "unos", "unas", "por", "para", "con", "sin", "sobre", "entre", "es",
        "son", "está", "están", "como", "pero", "más", "menos", "hola", "gracias",
        "cómo", "qué", "cuál", "cuándo", "dónde", "porqué", "porque", "también",
        "muy", "todo", "todos", "esta", "este", "esto", "ese", "eso", "aqui", "aquí"
    )

    private val FRENCH_STOPWORDS = setOf(
        "le", "la", "les", "des", "du", "un", "une", "est", "sont", "pour",
        "dans", "avec", "sans", "sur", "sous", "qui", "que", "quoi", "dont",
        "pas", "ne", "vous", "nous", "ils", "elles", "bonjour", "salut", "merci",
        "comment", "pourquoi", "quand", "c'est", "ceci", "cela", "très", "aussi",
        "mais", "donc", "ou", "où", "être", "avoir", "fait", "faire"
    )

    private val GERMAN_STOPWORDS = setOf(
        "der", "die", "das", "den", "dem", "des", "und", "oder", "aber", "ist",
        "sind", "war", "ein", "eine", "einen", "einem", "nicht", "kein", "keine",
        "mit", "für", "auf", "aus", "bei", "nach", "von", "zu", "ich", "du",
        "sie", "wir", "ihr", "wie", "was", "warum", "wann", "wo", "hallo", "danke",
        "bitte", "sehr", "auch", "noch", "schon", "wenn", "weil", "dass"
    )

    private val PORTUGUESE_STOPWORDS = setOf(
        "não", "nao", "você", "voce", "para", "com", "sem", "uma", "uns", "umas",
        "que", "mais", "menos", "como", "muito", "muita", "obrigado", "obrigada",
        "olá", "ola", "está", "estão", "isso", "isto", "aquilo", "são", "por",
        "porque", "também", "tambem", "mas", "então", "entao", "aqui", "agora",
        "tudo", "todos", "sobre", "entre"
    )

    private val ITALIAN_STOPWORDS = setOf(
        "che", "non", "per", "con", "senza", "sono", "siamo", "una", "uno", "gli",
        "della", "delle", "degli", "nella", "nelle", "come", "cosa", "dove",
        "quando", "perché", "ciao", "grazie", "prego", "questo", "questa", "quello",
        "molto", "anche", "può", "più", "ma", "però", "allora", "tutto", "tutti"
    )

    private val DUTCH_STOPWORDS = setOf(
        "het", "een", "van", "en", "dat", "dit", "deze", "voor", "met", "zonder",
        "zijn", "ben", "bent", "niet", "geen", "ook", "maar", "want", "omdat",
        "hoe", "wat", "waar", "wanneer", "waarom", "hallo", "dank", "bedankt",
        "alsjeblieft", "heel", "erg", "nog", "wel", "naar", "uit", "bij"
    )

    private val TURKISH_STOPWORDS = setOf(
        "ve", "bir", "bu", "şu", "için", "ile", "değil", "olarak", "çok", "daha",
        "en", "nasıl", "neden", "ne", "kim", "nerede", "merhaba", "teşekkür",
        "teşekkürler", "evet", "hayır", "ama", "fakat", "ancak", "gibi", "kadar"
    )

    private val VIETNAMESE_STOPWORDS = setOf(
        "và", "của", "là", "có", "không", "trong", "cho", "với", "này", "đó",
        "những", "các", "một", "để", "khi", "được", "như", "về", "xin", "chào",
        "cảm", "ơn", "bạn", "tôi", "chúng", "rất", "nhiều", "tại", "sao"
    )

    private val POLISH_STOPWORDS = setOf(
        "i", "oraz", "w", "na", "z", "do", "od", "dla", "że", "nie", "tak", "jest",
        "są", "jak", "co", "kto", "gdzie", "kiedy", "dlaczego", "cześć", "dziękuję",
        "proszę", "bardzo", "też", "ale", "czy", "ten", "ta", "to", "przez"
    )

    private data class DetectionResult(
        val locale: Locale?,
        val confidence: Double
    )

    /**
     * Strips markdown symbols, fenced code noise, and URLs so TTS reads cleanly.
     */
    fun cleanTextForSpeech(rawText: String): String {
        if (rawText.isBlank()) return ""

        // Remove large fenced code blocks first if prose remains around them
        var textWithoutCode = FENCED_CODE_REGEX.replace(rawText, " ")
        if (textWithoutCode.isBlank()) {
            textWithoutCode = rawText.replace("```", " ")
        }

        val cleaned = textWithoutCode
            .replace(MARKDOWN_LINK_REGEX, "$1")
            .replace(INLINE_CODE_REGEX, "$1")
            .replace(URL_REGEX, " ")
            .replace(MARKDOWN_HEADER_OR_QUOTE_REGEX, "")
            .replace("**", "")
            .replace("__", "")
            .replace("~~", "")
            .replace("*", "")
            .replace("`", "")
            .replace(Regex("\\s+"), " ")
            .trim()

        return cleaned.ifBlank {
            rawText.replace("**", "").replace("`", "").trim()
        }
    }

    /**
     * Detects the most appropriate TTS [Locale] by examining the cleaned response text
     * and, when needed (e.g., short/ambiguous/technical response), consulting [userPromptText].
     */
    fun detectSpeechLocale(
        responseText: String,
        userPromptText: String? = null,
        fallbackLocale: Locale = Locale.getDefault()
    ): Locale {
        val cleanResponse = cleanTextForSpeech(responseText)
        val cleanUserPrompt = userPromptText?.let { cleanTextForSpeech(it) }.orEmpty()

        val responseResult = detectTextLanguage(cleanResponse)
        val promptResult = if (cleanUserPrompt.isNotBlank()) {
            detectTextLanguage(cleanUserPrompt)
        } else {
            DetectionResult(null, 0.0)
        }

        // 1. Strong non-Latin script or clear multi-word signal in the response itself
        if (responseResult.locale != null && responseResult.confidence >= 3.0) {
            return responseResult.locale
        }

        // 2. If response is ambiguous/short/technical, combine response + user prompt signals
        if (cleanUserPrompt.isNotBlank()) {
            val combinedLocale = detectCombinedLatinAndScript(cleanResponse, cleanUserPrompt)
            if (combinedLocale != null) {
                return combinedLocale
            }
            if (promptResult.locale != null && promptResult.confidence >= 1.5) {
                return promptResult.locale
            }
        }

        // 3. Mild signal from response
        if (responseResult.locale != null && responseResult.confidence >= 1.0) {
            return responseResult.locale
        }

        // 4. Fallback to user prompt or device locale
        return promptResult.locale ?: fallbackLocale
    }

    private fun detectCombinedLatinAndScript(responseText: String, userPromptText: String): Locale? {
        val respScores = scoreLatinLanguages(responseText)
        val promptScores = scoreLatinLanguages(userPromptText)

        // Check non-Latin script in either response or prompt
        val respScript = detectNonLatinScript(responseText)
        if (respScript != null) return respScript.locale

        val combined = mutableMapOf<String, Double>()
        for ((lang, score) in respScores) {
            combined[lang] = (combined[lang] ?: 0.0) + score
        }
        // Weight user prompt strongly when response itself isn't decisively in another language
        for ((lang, score) in promptScores) {
            combined[lang] = (combined[lang] ?: 0.0) + (score * 0.9)
        }

        val best = combined.maxByOrNull { it.value }
        if (best != null && best.value >= 1.0) {
            return localeForCode(best.key)
        }

        val promptScript = detectNonLatinScript(userPromptText)
        if (promptScript != null) return promptScript.locale

        return null
    }

    private fun detectTextLanguage(text: String): DetectionResult {
        if (text.isBlank()) return DetectionResult(null, 0.0)

        detectNonLatinScript(text)?.let { return it }

        val scores = scoreLatinLanguages(text)
        val sorted = scores.entries.sortedByDescending { it.value }
        val top = sorted.firstOrNull() ?: return DetectionResult(null, 0.0)
        val secondScore = sorted.getOrNull(1)?.value ?: 0.0

        val margin = top.value - secondScore
        if (top.value <= 0.0 || margin < 0.5) {
            return DetectionResult(null, 0.0)
        }

        val locale = localeForCode(top.key) ?: return DetectionResult(null, 0.0)
        return DetectionResult(locale, top.value)
    }

    private fun detectNonLatinScript(text: String): DetectionResult? {
        var hiraganaKatakana = 0
        var hangul = 0
        var cjk = 0
        var arabic = 0
        var cyrillic = 0
        var thai = 0
        var devanagari = 0
        var greek = 0
        var hebrew = 0

        for (ch in text) {
            when (ch.code) {
                in 0x3040..0x309F, in 0x30A0..0x30FF, in 0x31F0..0x31FF -> hiraganaKatakana++
                in 0xAC00..0xD7AF, in 0x1100..0x11FF, in 0x3130..0x318F -> hangul++
                in 0x4E00..0x9FFF, in 0x3400..0x4DBF -> cjk++
                in 0x0600..0x06FF, in 0x0750..0x077F -> arabic++
                in 0x0400..0x04FF -> cyrillic++
                in 0x0E00..0x0E7F -> thai++
                in 0x0900..0x097F -> devanagari++
                in 0x0370..0x03FF -> greek++
                in 0x0590..0x05FF -> hebrew++
            }
        }

        val counts = listOf(
            "ja" to (hiraganaKatakana * 2 + if (hiraganaKatakana > 0) cjk else 0),
            "ko" to (hangul * 2),
            "zh" to (if (hiraganaKatakana == 0 && hangul == 0) cjk * 2 else 0),
            "ar" to (arabic * 2),
            "ru" to (cyrillic * 2),
            "th" to (thai * 2),
            "hi" to (devanagari * 2),
            "el" to (greek * 2),
            "iw" to (hebrew * 2)
        )
        val best = counts.maxByOrNull { it.second }
        if (best != null && best.second >= 4) {
            return DetectionResult(localeForCode(best.first), best.second.toDouble())
        }
        return null
    }

    private fun scoreLatinLanguages(text: String): Map<String, Double> {
        val scores = mutableMapOf(
            "id" to 0.0,
            "en" to 0.0,
            "es" to 0.0,
            "fr" to 0.0,
            "de" to 0.0,
            "pt" to 0.0,
            "it" to 0.0,
            "nl" to 0.0,
            "tr" to 0.0,
            "vi" to 0.0,
            "pl" to 0.0
        )

        // Distinct diacritic cues
        for (ch in text) {
            when (ch) {
                'ă', 'đ', 'ơ', 'ư', 'ắ', 'ằ', 'ẳ', 'ẵ', 'ặ', 'ấ', 'ầ', 'ẩ', 'ẫ', 'ậ',
                'ế', 'ề', 'ể', 'ễ', 'ệ', 'ố', 'ồ', 'ổ', 'ỗ', 'ộ', 'ớ', 'ờ', 'ở', 'ỡ', 'ợ',
                'ứ', 'ừ', 'ử', 'ữ', 'ự' -> scores["vi"] = scores.getValue("vi") + 2.5
                'ğ', 'ş', 'ı', 'İ' -> scores["tr"] = scores.getValue("tr") + 2.5
                'ą', 'ć', 'ę', 'ł', 'ń', 'ś', 'ź', 'ż' -> scores["pl"] = scores.getValue("pl") + 2.5
                'ñ', '¿', '¡' -> scores["es"] = scores.getValue("es") + 2.5
                'ß' -> scores["de"] = scores.getValue("de") + 3.0
                'ä' -> scores["de"] = scores.getValue("de") + 1.5
                'ö', 'ü' -> {
                    scores["de"] = scores.getValue("de") + 1.0
                    scores["tr"] = scores.getValue("tr") + 1.0
                }
                'ã', 'õ' -> scores["pt"] = scores.getValue("pt") + 2.5
                'œ', 'ù', 'û', 'î' -> scores["fr"] = scores.getValue("fr") + 2.0
                'ç' -> {
                    scores["fr"] = scores.getValue("fr") + 1.0
                    scores["pt"] = scores.getValue("pt") + 1.0
                    scores["tr"] = scores.getValue("tr") + 1.0
                }
            }
        }

        val lower = text.lowercase(Locale.ROOT)
        val tokens = WORD_TOKEN_REGEX.findAll(lower).map { it.value }.toList()

        for (token in tokens) {
            if (token in INDONESIAN_STOPWORDS) scores["id"] = scores.getValue("id") + 1.5
            if (token in ENGLISH_STOPWORDS) scores["en"] = scores.getValue("en") + 1.5
            if (token in SPANISH_STOPWORDS) scores["es"] = scores.getValue("es") + 1.4
            if (token in FRENCH_STOPWORDS) scores["fr"] = scores.getValue("fr") + 1.4
            if (token in GERMAN_STOPWORDS) scores["de"] = scores.getValue("de") + 1.4
            if (token in PORTUGUESE_STOPWORDS) scores["pt"] = scores.getValue("pt") + 1.4
            if (token in ITALIAN_STOPWORDS) scores["it"] = scores.getValue("it") + 1.4
            if (token in DUTCH_STOPWORDS) scores["nl"] = scores.getValue("nl") + 1.4
            if (token in TURKISH_STOPWORDS) scores["tr"] = scores.getValue("tr") + 1.4
            if (token in VIETNAMESE_STOPWORDS) scores["vi"] = scores.getValue("vi") + 1.4
            if (token in POLISH_STOPWORDS) scores["pl"] = scores.getValue("pl") + 1.4

            // Subtle Indonesian morphological signals (high-precision suffixes/prefixes)
            if (token.length >= 6) {
                if (token.endsWith("nya") || token.endsWith("kan") || token.endsWith("lah")) {
                    scores["id"] = scores.getValue("id") + 0.65
                }
                if (token.startsWith("meng") || token.startsWith("meny") || token.startsWith("memb") ||
                    token.startsWith("peng") || token.startsWith("peny") || token.startsWith("diper")
                ) {
                    scores["id"] = scores.getValue("id") + 0.75
                }
            }
        }

        return scores
    }

    private fun localeForCode(code: String): Locale? = when (code) {
        "id", "in", "ms" -> Locale.forLanguageTag("id-ID")
        "en" -> Locale.US
        "ja" -> Locale.JAPAN
        "ko" -> Locale.KOREA
        "zh" -> Locale.SIMPLIFIED_CHINESE
        "ar" -> Locale.forLanguageTag("ar-SA")
        "es" -> Locale.forLanguageTag("es-ES")
        "fr" -> Locale.FRANCE
        "de" -> Locale.GERMANY
        "pt" -> Locale.forLanguageTag("pt-BR")
        "it" -> Locale.ITALY
        "nl" -> Locale.forLanguageTag("nl-NL")
        "tr" -> Locale.forLanguageTag("tr-TR")
        "vi" -> Locale.forLanguageTag("vi-VN")
        "pl" -> Locale.forLanguageTag("pl-PL")
        "ru" -> Locale.forLanguageTag("ru-RU")
        "th" -> Locale.forLanguageTag("th-TH")
        "hi" -> Locale.forLanguageTag("hi-IN")
        "el" -> Locale.forLanguageTag("el-GR")
        "iw", "he" -> Locale.forLanguageTag("he-IL")
        else -> null
    }

    /**
     * Resolves a supported [Locale] on the active [TextToSpeech] engine, checking both
     * modern (`id`) and legacy (`in`) Indonesian language codes and falling back cleanly.
     */
    fun resolveSupportedTtsLocale(tts: TextToSpeech, candidate: Locale): Locale? {
        val candidates = buildList {
            add(candidate)
            if (candidate.language == "id" || candidate.language == "in") {
                add(Locale.forLanguageTag("id-ID"))
                add(Locale("id", "ID"))
                add(Locale("in", "ID"))
                add(Locale("id"))
                add(Locale("in"))
            } else if (candidate.country.isNotEmpty()) {
                add(Locale(candidate.language))
            }
        }.distinct()

        for (loc in candidates) {
            val status = runCatching { tts.isLanguageAvailable(loc) }
                .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (status >= TextToSpeech.LANG_AVAILABLE) {
                return loc
            }
        }
        return null
    }

    /**
     * Speaks [rawText] through [tts] using the auto-detected user/response language,
     * splitting text safely into chunks within Android's TTS buffer limits.
     *
     * @return the resolved [Locale] applied to [tts] (or null if fallback/default was kept).
     */
    fun speakWithAutoLanguage(
        tts: TextToSpeech,
        rawText: String,
        utteranceId: String,
        userPromptText: String? = null,
        fallbackLocale: Locale = Locale.getDefault(),
        onMissingLanguageData: ((Locale) -> Unit)? = null
    ): Locale? {
        val cleanText = cleanTextForSpeech(rawText)
        if (cleanText.isBlank()) return null

        val detectedLocale = detectSpeechLocale(
            responseText = rawText,
            userPromptText = userPromptText,
            fallbackLocale = fallbackLocale
        )
        val supportedLocale = resolveSupportedTtsLocale(tts, detectedLocale)
        if (supportedLocale != null) {
            tts.language = supportedLocale
        } else {
            val defaultSupported = resolveSupportedTtsLocale(tts, fallbackLocale)
                ?: resolveSupportedTtsLocale(tts, Locale.getDefault())
            if (defaultSupported != null) {
                tts.language = defaultSupported
            }
            onMissingLanguageData?.invoke(detectedLocale)
        }

        val maxLen = runCatching { TextToSpeech.getMaxSpeechInputLength() }
            .getOrDefault(MAX_TTS_CHUNK_CHARS)
            .coerceIn(1000, MAX_TTS_CHUNK_CHARS)

        val chunks = splitIntoChunks(cleanText, maxLen)
        chunks.forEachIndexed { index, chunk ->
            val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val chunkUtteranceId = if (index == chunks.lastIndex) {
                utteranceId
            } else {
                "${utteranceId}_part_$index"
            }
            tts.speak(chunk, queueMode, null, chunkUtteranceId)
        }

        return supportedLocale
    }

    private fun splitIntoChunks(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)

        val chunks = mutableListOf<String>()
        var start = 0
        while (start < text.length) {
            val end = (start + maxChars).coerceAtMost(text.length)
            if (end == text.length) {
                chunks.add(text.substring(start).trim())
                break
            }

            // Prefer splitting at sentence end or whitespace
            val slice = text.substring(start, end)
            val sentenceBreak = maxOf(
                slice.lastIndexOf(". "),
                slice.lastIndexOf("! "),
                slice.lastIndexOf("? "),
                slice.lastIndexOf("\n")
            )
            val splitOffset = when {
                sentenceBreak >= maxChars / 2 -> sentenceBreak + 1
                else -> {
                    val spaceBreak = slice.lastIndexOf(' ')
                    if (spaceBreak > 0) spaceBreak else maxChars
                }
            }
            val chunk = text.substring(start, start + splitOffset).trim()
            if (chunk.isNotEmpty()) {
                chunks.add(chunk)
            }
            start += splitOffset
            while (start < text.length && text[start].isWhitespace()) {
                start++
            }
        }
        return chunks.ifEmpty { listOf(text.take(maxChars)) }
    }
}

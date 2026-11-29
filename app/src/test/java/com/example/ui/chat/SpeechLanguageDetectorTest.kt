package com.example.ui.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class SpeechLanguageDetectorTest {

    @Test
    fun detectsIndonesianResponse() {
        val locale = SpeechLanguageDetector.detectSpeechLocale(
            responseText = "Fotosintesis adalah proses tumbuhan hijau mengubah energi cahaya menjadi energi kimia.",
            userPromptText = "Jelaskan apa itu fotosintesis",
            fallbackLocale = Locale.US
        )
        assertTrue(locale.language == "id" || locale.language == "in")
    }

    @Test
    fun detectsIndonesianTechResponseWithEnglishTerms() {
        val locale = SpeechLanguageDetector.detectSpeechLocale(
            responseText = "Untuk memperbaiki NullPointerException di Kotlin Compose, pastikan state initialization menggunakan remember dan nullable check.",
            userPromptText = "Bagaimana cara fix NullPointerException di Kotlin Compose?",
            fallbackLocale = Locale.US
        )
        assertTrue(locale.language == "id" || locale.language == "in")
    }

    @Test
    fun detectsEnglishResponse() {
        val locale = SpeechLanguageDetector.detectSpeechLocale(
            responseText = "Photosynthesis is the process by which green plants convert light energy into chemical energy.",
            userPromptText = "Explain photosynthesis please",
            fallbackLocale = Locale.forLanguageTag("id-ID")
        )
        assertEquals("en", locale.language)
    }

    @Test
    fun fallsBackToUserPromptLanguageWhenResponseIsShortOrAmbiguous() {
        val localeId = SpeechLanguageDetector.detectSpeechLocale(
            responseText = "```kotlin\nval x = 42\n```",
            userPromptText = "Tolong buatkan contoh variabel angka",
            fallbackLocale = Locale.US
        )
        assertTrue(localeId.language == "id" || localeId.language == "in")

        val localeJa = SpeechLanguageDetector.detectSpeechLocale(
            responseText = "OK! 42",
            userPromptText = "これは何ですか？",
            fallbackLocale = Locale.US
        )
        assertEquals("ja", localeJa.language)
    }

    @Test
    fun detectsJapaneseKoreanChineseArabicEuropean() {
        assertEquals("ja", SpeechLanguageDetector.detectSpeechLocale("おはようございます。今日はいい天気ですね。").language)
        assertEquals("ko", SpeechLanguageDetector.detectSpeechLocale("안녕하세요. 오늘 날씨가 정말 좋네요.").language)
        assertEquals("zh", SpeechLanguageDetector.detectSpeechLocale("你好，请问今天天气怎么样？").language)
        assertEquals("ar", SpeechLanguageDetector.detectSpeechLocale("مرحبا كيف حالك اليوم؟").language)
        assertEquals("es", SpeechLanguageDetector.detectSpeechLocale("Hola, ¿cómo estás hoy? Gracias por tu ayuda.").language)
        assertEquals("fr", SpeechLanguageDetector.detectSpeechLocale("Bonjour, comment allez-vous aujourd'hui ? Merci beaucoup.").language)
        assertEquals("de", SpeechLanguageDetector.detectSpeechLocale("Hallo, wie geht es Ihnen heute? Vielen Dank für Ihre Hilfe.").language)
    }

    @Test
    fun cleansMarkdownBeforeSpeaking() {
        val cleaned = SpeechLanguageDetector.cleanTextForSpeech(
            "### Judul\nBerikut **penjelasan** dengan [link resmi](https://example.com) dan `kode`:\n```kotlin\nprintln(1)\n```"
        )
        assertEquals("Judul Berikut penjelasan dengan link resmi dan kode:", cleaned)
    }
}

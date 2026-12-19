package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

data class SttLanguageOption(
    val code: String?, // null = auto-detect
    val label: String,
    val flagEmoji: String,
    val speechTag: String
)

data class SttWordSegment(
    val text: String,
    val startSeconds: Double,
    val endSeconds: Double,
    val speakerId: String? = null,
    val type: String = "word"
)

data class SttSpeakerBlock(
    val speakerLabel: String,
    val startSeconds: Double,
    val endSeconds: Double,
    val text: String
)

data class SttTranscriptionResult(
    val text: String,
    val languageCode: String?,
    val languageProbability: Double?,
    val speakerBlocks: List<SttSpeakerBlock>,
    val srtContent: String,
    val durationSeconds: Double,
    val engineLabel: String,
    val segmentsJson: String
)

object SttCatalog {
    val languages: List<SttLanguageOption> = listOf(
        SttLanguageOption(null, "Auto-detect", "🌐", "en-US"),
        SttLanguageOption("id", "Indonesian (ID)", "🇮🇩", "id-ID"),
        SttLanguageOption("en", "English (US)", "🇺🇸", "en-US"),
        SttLanguageOption("zh", "Mandarin (ZH)", "🇨🇳", "zh-CN"),
        SttLanguageOption("es", "Spanish (ES)", "🇪🇸", "es-ES"),
        SttLanguageOption("fr", "French (FR)", "🇫🇷", "fr-FR"),
        SttLanguageOption("hi", "Hindi (HI)", "🇮🇳", "hi-IN"),
        SttLanguageOption("ar", "Arabic (AR)", "🇸🇦", "ar-SA"),
        SttLanguageOption("ja", "Japanese (JA)", "🇯🇵", "ja-JP"),
        SttLanguageOption("ko", "Korean (KO)", "🇰🇷", "ko-KR"),
        SttLanguageOption("de", "German (DE)", "🇩🇪", "de-DE"),
        SttLanguageOption("pt", "Portuguese (PT)", "🇧🇷", "pt-BR")
    )

    fun formatTimestamp(seconds: Double): String {
        val totalSecs = seconds.coerceAtLeast(0.0).toLong()
        val hrs = totalSecs / 3600
        val mins = (totalSecs % 3600) / 60
        val secs = totalSecs % 60
        return if (hrs > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatSrtTimestamp(seconds: Double): String {
        val safeMs = (seconds.coerceAtLeast(0.0) * 1000.0).toLong()
        val hrs = safeMs / 3_600_000
        val mins = (safeMs % 3_600_000) / 60_000
        val secs = (safeMs % 60_000) / 1000
        val ms = safeMs % 1000
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hrs, mins, secs, ms)
    }

    fun formatSpeakerDisplay(speakerId: String?): String {
        if (speakerId.isNullOrBlank()) return "Speaker 1"
        val digits = speakerId.filter { it.isDigit() }.toIntOrNull()
        return if (digits != null) {
            "Speaker ${digits + 1}"
        } else {
            speakerId.replace("_", " ").replaceFirstChar { it.uppercase() }
        }
    }

    fun buildSpeakerBlocks(words: List<SttWordSegment>): List<SttSpeakerBlock> {
        val meaningful = words.filter { it.text.isNotEmpty() && (it.type == "word" || it.type == "audio_event" || it.type == "spacing") }
        if (meaningful.isEmpty()) return emptyList()

        val blocks = mutableListOf<SttSpeakerBlock>()
        var currentSpeaker = meaningful.firstOrNull { !it.speakerId.isNullOrBlank() }?.speakerId ?: "speaker_0"
        var blockStart = meaningful.first().startSeconds
        var blockEnd = meaningful.first().endSeconds
        val sb = StringBuilder()

        fun flush() {
            val cleaned = sb.toString().trim()
            if (cleaned.isNotEmpty()) {
                blocks.add(
                    SttSpeakerBlock(
                        speakerLabel = formatSpeakerDisplay(currentSpeaker),
                        startSeconds = blockStart,
                        endSeconds = blockEnd,
                        text = cleaned
                    )
                )
            }
            sb.clear()
        }

        for (w in meaningful) {
            val nextSpeaker = w.speakerId ?: currentSpeaker
            val isNewSpeaker = w.type != "spacing" && nextSpeaker != currentSpeaker && sb.isNotBlank()
            val gapTooLong = w.type == "word" && sb.isNotBlank() && (w.startSeconds - blockEnd) > 2.2 && sb.length > 90
            if (isNewSpeaker || gapTooLong) {
                flush()
                currentSpeaker = nextSpeaker
                blockStart = w.startSeconds
            }
            if (w.type == "spacing") {
                if (sb.isNotEmpty() && !sb.endsWith(" ")) {
                    sb.append(w.text.ifBlank { " " })
                }
            } else {
                if (sb.isNotEmpty() && !sb.endsWith(" ") && w.text.firstOrNull()?.isLetterOrDigit() == true) {
                    sb.append(" ")
                }
                sb.append(w.text)
                blockEnd = maxOf(blockEnd, w.endSeconds)
            }
        }
        flush()
        return blocks
    }

    fun buildSrt(blocks: List<SttSpeakerBlock>, fallbackText: String, fallbackDuration: Double): String {
        if (blocks.isEmpty()) {
            val clean = fallbackText.trim()
            if (clean.isEmpty()) return ""
            val end = fallbackDuration.coerceAtLeast(3.0)
            return "1\n${formatSrtTimestamp(0.0)} --> ${formatSrtTimestamp(end)}\n$clean\n"
        }
        val sb = StringBuilder()
        var index = 1
        for (block in blocks) {
            val start = block.startSeconds
            val end = maxOf(block.endSeconds, start + 1.0)
            val prefix = if (blocks.map { it.speakerLabel }.distinct().size > 1) "${block.speakerLabel}: " else ""
            val words = block.text.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.size <= 14) {
                sb.append(index++).append('\n')
                sb.append(formatSrtTimestamp(start)).append(" --> ").append(formatSrtTimestamp(end)).append('\n')
                sb.append(prefix).append(block.text.trim()).append("\n\n")
            } else {
                val chunkSize = 12
                val chunks = words.chunked(chunkSize)
                val step = (end - start) / chunks.size.toDouble()
                chunks.forEachIndexed { i, chunk ->
                    val cStart = start + i * step
                    val cEnd = maxOf(start + (i + 1) * step, cStart + 0.8)
                    sb.append(index++).append('\n')
                    sb.append(formatSrtTimestamp(cStart)).append(" --> ").append(formatSrtTimestamp(cEnd)).append('\n')
                    if (i == 0) sb.append(prefix)
                    sb.append(chunk.joinToString(" ")).append("\n\n")
                }
            }
        }
        return sb.toString().trim()
    }

    fun parseSpeakerBlocksJson(json: String): List<SttSpeakerBlock> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val text = obj.optString("text").trim()
                    if (text.isNotEmpty()) {
                        add(
                            SttSpeakerBlock(
                                speakerLabel = obj.optString("speakerLabel", "Speaker 1"),
                                startSeconds = obj.optDouble("startSeconds", 0.0),
                                endSeconds = obj.optDouble("endSeconds", 0.0),
                                text = text
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun speakerBlocksToJson(blocks: List<SttSpeakerBlock>): String {
        val arr = JSONArray()
        blocks.forEach { block ->
            arr.put(
                JSONObject().apply {
                    put("speakerLabel", block.speakerLabel)
                    put("startSeconds", block.startSeconds)
                    put("endSeconds", block.endSeconds)
                    put("text", block.text)
                }
            )
        }
        return arr.toString()
    }
}

object ElevenLabsSttClient {
    private const val MAX_FILE_BYTES = 25L * 1024L * 1024L // 25 MB safety limit

    private fun buildHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .build()
    }

    fun resolveDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && idx >= 0) cursor.getString(idx) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "audio_file.m4a"
    }

    fun copyUriToTempFile(context: Context, uri: Uri, displayName: String): File {
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            .takeIf { it in setOf("mp3", "wav", "m4a", "aac", "ogg", "oga", "flac", "webm", "mp4", "opus") }
            ?: guessExtensionFromMime(context.contentResolver.getType(uri))
        val targetDir = File(context.cacheDir, "stt_uploads").apply { mkdirs() }
        val tempFile = File(targetDir, "stt_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tempFile).use { output ->
                val buffer = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_FILE_BYTES) {
                        tempFile.delete()
                        throw IllegalStateException("Audio file exceeds the 25 MB limit. Please trim or compress the file.")
                    }
                    output.write(buffer, 0, read)
                }
            }
        } ?: throw IllegalStateException("Unable to read the selected audio file.")
        if (tempFile.length() == 0L) {
            tempFile.delete()
            throw IllegalStateException("Selected audio file is empty.")
        }
        return tempFile
    }

    private fun guessExtensionFromMime(mime: String?): String {
        return when (mime?.lowercase(Locale.ROOT)) {
            "audio/mpeg", "audio/mp3" -> "mp3"
            "audio/wav", "audio/x-wav", "audio/wave" -> "wav"
            "audio/ogg", "application/ogg" -> "ogg"
            "audio/flac" -> "flac"
            "audio/webm", "video/webm" -> "webm"
            "audio/aac" -> "aac"
            "audio/opus" -> "opus"
            else -> "m4a"
        }
    }

    private fun guessMimeType(file: File): String {
        return when (file.extension.lowercase(Locale.ROOT)) {
            "mp3" -> "audio/mpeg"
            "wav" -> "audio/wav"
            "ogg", "oga" -> "audio/ogg"
            "flac" -> "audio/flac"
            "webm" -> "audio/webm"
            "aac" -> "audio/aac"
            "opus" -> "audio/opus"
            "mp4" -> "audio/mp4"
            else -> "audio/m4a"
        }
    }

    suspend fun transcribeAudioFile(
        audioFile: File,
        languageCode: String?,
        diarize: Boolean,
        tagAudioEvents: Boolean,
        customApiKey: String?,
        proxyBaseUrl: String,
        firebaseIdToken: String?,
        onLogMessage: (String) -> Unit
    ): SttTranscriptionResult = withContext(Dispatchers.IO) {
        if (!audioFile.exists() || audioFile.length() == 0L) {
            throw IllegalStateException("Audio file is missing or empty.")
        }
        if (audioFile.length() > MAX_FILE_BYTES) {
            throw IllegalStateException("Audio file exceeds the 25 MB limit.")
        }

        val resolvedKey = customApiKey?.trim()?.takeIf { it.isNotBlank() }
        val useDirect = resolvedKey != null
        val rootProxy = BackendProxyClient.normalizeProxyRoot(proxyBaseUrl)
        val client = buildHttpClient()
        val mimeType = guessMimeType(audioFile)

        onLogMessage(
            if (useDirect) {
                "> Sending ${audioFile.name} (${audioFile.length() / 1024} KB) to ElevenLabs Scribe v1...\n"
            } else {
                "> Routing ${audioFile.name} (${audioFile.length() / 1024} KB) via secure backend proxy...\n"
            }
        )

        val endpoints = if (useDirect) {
            listOf("https://api.elevenlabs.io/v1/speech-to-text")
        } else {
            listOf(
                "$rootProxy/api/stt",
                "$rootProxy/api/speech-to-text",
                "$rootProxy/api/elevenlabs/speech-to-text",
                "$rootProxy/api/audio/transcriptions",
                "$rootProxy/v1/audio/transcriptions"
            )
        }

        var lastError: Exception? = null
        var sawOnlyNotFound = false

        for (endpoint in endpoints) {
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("model_id", "scribe_v1")
                .addFormDataPart("timestamps_granularity", "word")
                .addFormDataPart("diarize", diarize.toString())
                .addFormDataPart("tag_audio_events", tagAudioEvents.toString())
                .apply {
                    if (!languageCode.isNullOrBlank()) {
                        addFormDataPart("language_code", languageCode.lowercase(Locale.ROOT))
                    }
                    if (!useDirect) {
                        addFormDataPart("provider", "elevenlabs")
                    }
                }
                .addFormDataPart(
                    "file",
                    audioFile.name,
                    audioFile.asRequestBody(mimeType.toMediaTypeOrNull())
                )
                .build()

            val reqBuilder = Request.Builder()
                .url(endpoint)
                .header("Accept", "application/json")
                .post(multipart)

            if (useDirect) {
                reqBuilder.header("xi-api-key", resolvedKey!!)
            } else {
                reqBuilder.header("Authorization", "Bearer proxy_active")
                if (!firebaseIdToken.isNullOrBlank()) {
                    reqBuilder.header("X-Firebase-Auth", firebaseIdToken)
                }
            }

            try {
                client.newCall(reqBuilder.build()).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        onLogMessage("> Transcription received successfully.\n")
                        return@withContext parseTranscriptionResponse(rawBody)
                    }
                    val parsedErr = extractApiError(rawBody, response.message)
                    if (response.code == 404 || response.code == 405) {
                        sawOnlyNotFound = true
                        lastError = IllegalStateException("HTTP ${response.code}: $parsedErr")
                    } else {
                        sawOnlyNotFound = false
                        val hint = when (response.code) {
                            401, 403 -> " (Verify your ElevenLabs API key & Speech-to-Text permission)"
                            413 -> " (Audio file too large)"
                            429 -> " (ElevenLabs rate limit or quota reached)"
                            else -> ""
                        }
                        throw IllegalStateException(
                            "ElevenLabs STT HTTP ${response.code}: ${BackendProxyClient.sanitizeForDisplay(parsedErr, rootProxy)}$hint"
                        )
                    }
                }
            } catch (e: Exception) {
                lastError = e
                if (e is IllegalStateException && e.message?.contains("ElevenLabs STT HTTP") == true &&
                    !e.message.orEmpty().contains("HTTP 404")
                ) {
                    throw e
                }
            }
        }

        if (!useDirect && sawOnlyNotFound) {
            throw IllegalStateException(
                "ElevenLabs STT route is not active on the backend proxy yet (HTTP 404). Tap the key icon to set your ElevenLabs API Key for direct Scribe transcription, or use Live Mic (On-Device) right away."
            )
        }

        throw lastError ?: IllegalStateException("Unable to reach Speech-to-Text service.")
    }

    private fun parseTranscriptionResponse(rawBody: String): SttTranscriptionResult {
        val json = JSONObject(rawBody)
        val fullText = json.optString("text").trim()
        val langCode = json.optString("language_code").takeIf { it.isNotBlank() && it != "null" }
        val langProb = if (json.has("language_probability") && !json.isNull("language_probability")) {
            json.optDouble("language_probability")
        } else null

        val wordsArr = json.optJSONArray("words") ?: JSONArray()
        val wordSegments = buildList {
            for (i in 0 until wordsArr.length()) {
                val obj = wordsArr.optJSONObject(i) ?: continue
                add(
                    SttWordSegment(
                        text = obj.optString("text"),
                        startSeconds = obj.optDouble("start", 0.0),
                        endSeconds = obj.optDouble("end", 0.0),
                        speakerId = obj.optString("speaker_id").takeIf { it.isNotBlank() && it != "null" },
                        type = obj.optString("type", "word")
                    )
                )
            }
        }

        val speakerBlocks = SttCatalog.buildSpeakerBlocks(wordSegments)
        val duration = speakerBlocks.lastOrNull()?.endSeconds
            ?: wordSegments.lastOrNull()?.endSeconds
            ?: 0.0
        val srt = SttCatalog.buildSrt(speakerBlocks, fullText, duration)
        val segmentsJson = SttCatalog.speakerBlocksToJson(speakerBlocks)

        return SttTranscriptionResult(
            text = fullText.ifBlank { speakerBlocks.joinToString("\n\n") { it.text } },
            languageCode = langCode,
            languageProbability = langProb,
            speakerBlocks = speakerBlocks,
            srtContent = srt,
            durationSeconds = duration,
            engineLabel = "ElevenLabs Scribe v1",
            segmentsJson = segmentsJson
        )
    }

    private fun extractApiError(rawBody: String, fallback: String): String {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return fallback
        if (trimmed.startsWith("<!DOCTYPE", ignoreCase = true) || trimmed.startsWith("<html", ignoreCase = true)) {
            return "Endpoint returned HTML ($fallback)"
        }
        return runCatching {
            val obj = JSONObject(trimmed)
            val detail = obj.opt("detail")
            when (detail) {
                is JSONObject -> detail.optString("message").ifBlank { detail.optString("status") }
                is String -> detail
                else -> obj.optString("error").ifBlank { obj.optString("message") }
            }.ifBlank { fallback }
        }.getOrDefault(trimmed.take(240))
    }
}

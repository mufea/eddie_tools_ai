package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.ceil

enum class ContextAdherence(
    val apiValue: String,
    val displayLabel: String,
    val description: String
) {
    LOW(
        apiValue = "low",
        displayLabel = "Low",
        description = "Allows bold shifts & contrast from surrounding chunks"
    ),
    MEDIUM(
        apiValue = "medium",
        displayLabel = "Medium",
        description = "Balances musical continuity with moderate variation"
    ),
    HIGH(
        apiValue = "high",
        displayLabel = "High",
        description = "Closely follows surrounding chunks (default)"
    );

    companion object {
        fun fromApiValue(value: String): ContextAdherence {
            return entries.firstOrNull { it.apiValue.equals(value.trim(), ignoreCase = true) } ?: HIGH
        }
    }
}

data class MusicCompositionChunk(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "[Verse 1]\n",
    val durationMs: Int = 15_000,
    val positiveStyles: List<String> = emptyList(),
    val negativeStyles: List<String> = emptyList(),
    val contextAdherence: ContextAdherence = ContextAdherence.HIGH
)

data class MusicCompositionPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val isPro: Boolean,
    val chunks: List<MusicCompositionChunk>
)

data class ChunkValidationNotice(
    val missingSectionTag: Boolean = false,
    val hasParenthesisDirectionWarning: Boolean = false,
    val needsMoreStarterStyles: Boolean = false,
    val emptyText: Boolean = false,
    val invalidDuration: Boolean = false,
    val tooManyPositiveStyles: Boolean = false,
    val tooManyNegativeStyles: Boolean = false
)

data class CompositionPlanValidation(
    val isValid: Boolean,
    val totalDurationMs: Int,
    val errors: List<String>,
    val warnings: List<String>,
    val chunkNotices: Map<String, ChunkValidationNotice>
)

object ElevenLabsMusicSpec {
    const val MAX_CHUNKS = 30
    const val MIN_CHUNK_DURATION_MS = 3_000
    const val MAX_CHUNK_DURATION_MS = 120_000
    const val MIN_TOTAL_DURATION_MS = 3_000
    const val MAX_TOTAL_DURATION_MS = 600_000
    const val MAX_STYLES_PER_LIST = 50
    const val RECOMMENDED_EARLY_STYLES_COUNT = 6

    val SECTION_TAG_SUGGESTIONS = listOf(
        "[Intro]",
        "[Verse 1]",
        "[Pre-Chorus]",
        "[Chorus]",
        "[Verse 2]",
        "[Bridge]",
        "[Instrumental]",
        "[Outro]"
    )

    val INLINE_CUE_SUGGESTIONS = listOf(
        "{guitar solo}",
        "{instrumental break}",
        "{scratching}",
        "{drum fill}",
        "{beat drop}",
        "{piano solo}",
        "{saxophone solo}",
        "{whispered}"
    )

    val PHONETIC_CUE_SUGGESTIONS = listOf(
        "(ooh)",
        "(yeah)",
        "(hmmm hmmm)",
        "(la la la)",
        "(ah-ah)"
    )

    val POSITIVE_STYLE_SUGGESTIONS = listOf(
        "great production quality",
        "pop",
        "indie pop",
        "lo-fi hip hop",
        "cinematic orchestral",
        "soft female vocals",
        "warm male vocals",
        "acoustic guitar",
        "warm analog synths",
        "110 BPM",
        "120 BPM",
        "crisp drums",
        "deep bassline",
        "lush reverb",
        "emotional chord progression",
        "instrumental"
    )

    val NEGATIVE_STYLE_SUGGESTIONS = listOf(
        "autotune",
        "heavy distortion",
        "slow tempo",
        "a cappella",
        "harsh screaming",
        "muddy mix",
        "off-key vocals",
        "lo-fi noise"
    )

    private val DIRECTION_HINT_REGEX = Regex(
        "\\(([^)]*(?:vocal|vocals|singing|voice|guitar|piano|drum|drums|bass|synth|sax|violin|solo|break|instrumental|beat|tempo|bpm|scratching|drop|reverb|female|male|choir|distortion)[^)]*)\\)",
        RegexOption.IGNORE_CASE
    )

    private val SECTION_TAG_REGEX = Regex("\\[([^\\]]+)\\]")

    fun defaultChunks(): List<MusicCompositionChunk> = listOf(
        MusicCompositionChunk(
            text = "[Verse 1]\n",
            durationMs = 15_000,
            positiveStyles = listOf("great production quality"),
            negativeStyles = emptyList(),
            contextAdherence = ContextAdherence.HIGH
        )
    )

    fun nextSuggestedSectionTag(existingChunks: List<MusicCompositionChunk>): String {
        val used = existingChunks.mapNotNull { extractSectionTag(it.text) }.toSet()
        val orderedCandidates = listOf(
            "[Intro]",
            "[Verse 1]",
            "[Pre-Chorus]",
            "[Chorus]",
            "[Verse 2]",
            "[Bridge]",
            "[Chorus]",
            "[Outro]"
        )
        return orderedCandidates.firstOrNull { it !in used }
            ?: "[Section ${existingChunks.size + 1}]"
    }

    fun extractSectionTag(text: String): String? {
        val match = SECTION_TAG_REGEX.find(text) ?: return null
        return "[${match.groupValues[1].trim()}]"
    }

    fun hasParenthesisDirectionWarning(text: String): Boolean {
        return DIRECTION_HINT_REGEX.containsMatchIn(text)
    }

    fun validatePlan(chunks: List<MusicCompositionChunk>): CompositionPlanValidation {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val notices = mutableMapOf<String, ChunkValidationNotice>()

        if (chunks.isEmpty()) {
            errors.add("Add at least 1 chunk to build a composition plan.")
        } else if (chunks.size > MAX_CHUNKS) {
            errors.add("A composition plan supports a maximum of $MAX_CHUNKS chunks (currently ${chunks.size}).")
        }

        val totalMs = chunks.sumOf { it.durationMs.toLong() }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        if (chunks.isNotEmpty()) {
            if (totalMs < MIN_TOTAL_DURATION_MS) {
                errors.add("Total song duration must be at least 3 seconds (3,000 ms).")
            } else if (totalMs > MAX_TOTAL_DURATION_MS) {
                errors.add("Total song duration cannot exceed 10 minutes (600,000 ms).")
            }
        }

        chunks.forEachIndexed { index, chunk ->
            val chunkNum = index + 1
            val emptyText = chunk.text.isBlank()
            val invalidDuration = chunk.durationMs !in MIN_CHUNK_DURATION_MS..MAX_CHUNK_DURATION_MS
            val tooManyPos = chunk.positiveStyles.size > MAX_STYLES_PER_LIST
            val tooManyNeg = chunk.negativeStyles.size > MAX_STYLES_PER_LIST
            val missingSection = !emptyText && extractSectionTag(chunk.text) == null
            val parenWarning = hasParenthesisDirectionWarning(chunk.text)
            val needsStarterStyles = index == 0 && chunk.positiveStyles.size < RECOMMENDED_EARLY_STYLES_COUNT

            if (emptyText) {
                errors.add("Chunk #$chunkNum: Text cannot be empty (include a [Section] tag or lyrics).")
            }
            if (invalidDuration) {
                errors.add("Chunk #$chunkNum: Duration (ms) must be between 3,000 and 120,000 ms.")
            }
            if (tooManyPos) {
                errors.add("Chunk #$chunkNum: Positive Styles cannot exceed $MAX_STYLES_PER_LIST items.")
            }
            if (tooManyNeg) {
                errors.add("Chunk #$chunkNum: Negative Styles cannot exceed $MAX_STYLES_PER_LIST items.")
            }

            if (needsStarterStyles) {
                warnings.add("Chunk #1 sets overall tone & genre — aim for 6-7+ Positive Styles.")
            }
            if (missingSection) {
                warnings.add("Chunk #$chunkNum: consider starting with a [Section] tag like [Verse 1] or [Chorus].")
            }
            if (parenWarning) {
                warnings.add("Chunk #$chunkNum: use {curly braces} for inline cues and Positive Styles for vocal/genre styles instead of parentheses.")
            }

            notices[chunk.id] = ChunkValidationNotice(
                missingSectionTag = missingSection,
                hasParenthesisDirectionWarning = parenWarning,
                needsMoreStarterStyles = needsStarterStyles,
                emptyText = emptyText,
                invalidDuration = invalidDuration,
                tooManyPositiveStyles = tooManyPos,
                tooManyNegativeStyles = tooManyNeg
            )
        }

        return CompositionPlanValidation(
            isValid = errors.isEmpty(),
            totalDurationMs = totalMs,
            errors = errors.distinct(),
            warnings = warnings.distinct(),
            chunkNotices = notices
        )
    }

    fun totalSecondsRounded(totalDurationMs: Int): Int {
        if (totalDurationMs <= 0) return 0
        return ceil(totalDurationMs / 1000.0).toInt().coerceAtLeast(1)
    }

    fun formatDurationReadable(durationMs: Int): String {
        val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return if (minutes > 0) {
            "${minutes}m ${seconds.toString().padStart(2, '0')}s"
        } else {
            "${totalSeconds}s"
        }
    }

    fun toCompositionPlanJson(chunks: List<MusicCompositionChunk>): JSONObject {
        val chunksArray = JSONArray()
        chunks.forEach { chunk ->
            val obj = JSONObject().apply {
                put("text", chunk.text.trim())
                put("duration_ms", chunk.durationMs.coerceIn(MIN_CHUNK_DURATION_MS, MAX_CHUNK_DURATION_MS))
                put("positive_styles", JSONArray(chunk.positiveStyles.take(MAX_STYLES_PER_LIST)))
                put("negative_styles", JSONArray(chunk.negativeStyles.take(MAX_STYLES_PER_LIST)))
                put("context_adherence", chunk.contextAdherence.apiValue)
            }
            chunksArray.put(obj)
        }
        return JSONObject().apply {
            put("chunks", chunksArray)
        }
    }

    fun toStructuredPromptFallback(chunks: List<MusicCompositionChunk>): String {
        return chunks.mapIndexed { idx, chunk ->
            buildString {
                append("Chunk ${idx + 1} (${chunk.durationMs / 1000}s, context adherence: ${chunk.contextAdherence.apiValue}):\n")
                append(chunk.text.trim())
                if (chunk.positiveStyles.isNotEmpty()) {
                    append("\nStyles: ${chunk.positiveStyles.joinToString(", ")}")
                }
                if (chunk.negativeStyles.isNotEmpty()) {
                    append("\nAvoid: ${chunk.negativeStyles.joinToString(", ")}")
                }
            }
        }.joinToString("\n\n").take(4100)
    }

    fun buildLibraryMetadata(chunks: List<MusicCompositionChunk>): Triple<String, String, String> {
        val sectionTags = chunks.mapNotNull { extractSectionTag(it.text) }
        val firstLinePreview = chunks.firstOrNull()?.text
            ?.lineSequence()
            ?.map { it.trim() }
            ?.firstOrNull { it.isNotBlank() && !it.startsWith("[") }
            ?.take(80)
            .orEmpty()

        val promptSummary = buildString {
            if (sectionTags.isNotEmpty()) {
                append(sectionTags.take(4).joinToString(" → "))
                if (sectionTags.size > 4) append(" (+${sectionTags.size - 4})")
            } else {
                append("${chunks.size} Chunk Composition")
            }
            if (firstLinePreview.isNotBlank()) {
                append(" · \"$firstLinePreview\"")
            }
        }.ifBlank { "Composition Plan (${chunks.size} chunks)" }

        val genreSummary = chunks.firstOrNull()?.positiveStyles
            ?.filter { !it.equals("great production quality", ignoreCase = true) }
            ?.take(2)
            ?.joinToString(" • ")
            ?.ifBlank { "Composition Plan" }
            ?: "Composition Plan"

        val totalMs = chunks.sumOf { it.durationMs }
        val durationLabel = formatDurationReadable(totalMs)
        return Triple(promptSummary, genreSummary, durationLabel)
    }

    val PRESET_TEMPLATES: List<MusicCompositionPreset> = listOf(
        MusicCompositionPreset(
            id = "indie_pop_duet",
            title = "Indie Pop (2 Chunks · 30s)",
            subtitle = "Verse + anthemic chorus with inline break",
            isPro = false,
            chunks = listOf(
                MusicCompositionChunk(
                    text = "[Verse 1]\nI've been waiting under neon skies\n{instrumental break}\nWatching city lights fade into gold",
                    durationMs = 15_000,
                    positiveStyles = listOf(
                        "indie pop",
                        "soft female vocals",
                        "warm acoustic guitar",
                        "112 BPM",
                        "dreamy analog synths",
                        "intimate verse",
                        "great production quality"
                    ),
                    negativeStyles = listOf("heavy distortion", "screaming vocals"),
                    contextAdherence = ContextAdherence.HIGH
                ),
                MusicCompositionChunk(
                    text = "[Chorus]\n(ooh) Hold on to the midnight glow\nWe are running where the wild winds blow\n(yeah)",
                    durationMs = 15_000,
                    positiveStyles = listOf(
                        "uplifting chorus",
                        "layered vocal harmonies",
                        "punchy live drums",
                        "driving bassline",
                        "shimmering synth lead"
                    ),
                    negativeStyles = listOf("sparse", "lo-fi noise"),
                    contextAdherence = ContextAdherence.HIGH
                )
            )
        ),
        MusicCompositionPreset(
            id = "lofi_chill",
            title = "Lo-Fi Chill (2 Chunks · 30s)",
            subtitle = "Rainy Rhodes keys, vinyl crackle & sax",
            isPro = false,
            chunks = listOf(
                MusicCompositionChunk(
                    text = "[Intro]\n(hmmm hmmm)\n{vinyl crackle}\n{gentle rain texture}",
                    durationMs = 12_000,
                    positiveStyles = listOf(
                        "lo-fi hip hop",
                        "warm Rhodes electric piano",
                        "jazzy seventh chords",
                        "78 BPM",
                        "cozy nostalgic mood",
                        "soft vinyl texture",
                        "great production quality"
                    ),
                    negativeStyles = listOf("harsh leads", "fast tempo", "heavy distortion"),
                    contextAdherence = ContextAdherence.HIGH
                ),
                MusicCompositionChunk(
                    text = "[Instrumental]\n{mellow saxophone solo}\n{laid-back boom bap groove}",
                    durationMs = 18_000,
                    positiveStyles = listOf(
                        "dusty boom bap drums",
                        "deep warm sub bass",
                        "expressive mellow saxophone",
                        "chill study beat"
                    ),
                    negativeStyles = listOf("loud vocals", "EDM drop"),
                    contextAdherence = ContextAdherence.HIGH
                )
            )
        ),
        MusicCompositionPreset(
            id = "cinematic_trailer",
            title = "Cinematic Epic (3 Chunks · 45s)",
            subtitle = "Strings build-up into full brass climax [PRO]",
            isPro = true,
            chunks = listOf(
                MusicCompositionChunk(
                    text = "[Intro]\n{solo cello ostinato}\n{distant atmospheric pads}",
                    durationMs = 12_000,
                    positiveStyles = listOf(
                        "cinematic orchestral score",
                        "emotional minor key strings",
                        "deep cello",
                        "90 BPM",
                        "spacious hall reverb",
                        "epic film trailer mood",
                        "great production quality"
                    ),
                    negativeStyles = listOf("electronic pop vocals", "autotune"),
                    contextAdherence = ContextAdherence.HIGH
                ),
                MusicCompositionChunk(
                    text = "[Build]\n{rising taiko drums}\n{sweeping string crescendo}",
                    durationMs = 15_000,
                    positiveStyles = listOf(
                        "building tension",
                        "thunderous cinematic percussion",
                        "staccato violins",
                        "french horn swells"
                    ),
                    negativeStyles = listOf("minimalist", "dry mix"),
                    contextAdherence = ContextAdherence.HIGH
                ),
                MusicCompositionChunk(
                    text = "[Climax]\n(ah-ah)\n{full brass fanfare}\n{choir swell}",
                    durationMs = 18_000,
                    positiveStyles = listOf(
                        "triumphant brass section",
                        "epic wordless choir",
                        "massive orchestral climax",
                        "dramatic cymbal crashes"
                    ),
                    negativeStyles = listOf("quiet", "lo-fi"),
                    contextAdherence = ContextAdherence.MEDIUM
                )
            )
        ),
        MusicCompositionPreset(
            id = "hiphop_turntable",
            title = "Boom Bap & Scratch (2 Chunks · 30s)",
            subtitle = "Classic groove with inline {scratching} cues",
            isPro = false,
            chunks = listOf(
                MusicCompositionChunk(
                    text = "[Intro]\n{scratching}\n(yeah) Check the rhythm on the avenue",
                    durationMs = 10_000,
                    positiveStyles = listOf(
                        "90s boom bap hip hop",
                        "crisp turntable scratching",
                        "94 BPM",
                        "soulful chopped piano sample",
                        "punchy snare drum",
                        "confident rhythmic male vocals",
                        "great production quality"
                    ),
                    negativeStyles = listOf("autotune", "country guitar"),
                    contextAdherence = ContextAdherence.HIGH
                ),
                MusicCompositionChunk(
                    text = "[Verse 1]\nLate night lights reflecting off the chrome\n{drum fill}\nEvery beat feels like we made it home\n{scratching}",
                    durationMs = 20_000,
                    positiveStyles = listOf(
                        "deep upright bassline",
                        "tight hip hop flow",
                        "classic vinyl warmth",
                        "head-nodding groove"
                    ),
                    negativeStyles = listOf("pop ballad", "EDM synths"),
                    contextAdherence = ContextAdherence.HIGH
                )
            )
        )
    )
}

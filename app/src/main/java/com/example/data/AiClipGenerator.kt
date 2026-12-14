package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiClipGenerator"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiAnalysisOutput(
    val videoTitle: String,
    val videoSummary: String,
    val clips: List<GeneratedClipDraft>
)

class AiClipGenerator {

    private val clipItemSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Punchy viral Short headline (max 70 chars)"),
            "hook" to Schema.string(description = "Compelling opening 3-second hook line"),
            "summary" to Schema.string(description = "Why this moment is high-impact"),
            "category" to Schema.enumeration(
                values = listOf("HOOK", "INSIGHT", "STORY", "QUOTE", "TIP", "DEBATE"),
                description = "Editorial clip category"
            ),
            "startSec" to Schema.integer(description = "Start timestamp in seconds"),
            "endSec" to Schema.integer(description = "End timestamp in seconds, greater than startSec"),
            "qualityScore" to Schema.integer(description = "Overall viral quality score 70-99"),
            "hookScore" to Schema.integer(description = "Hook strength score 70-99"),
            "clarityScore" to Schema.integer(description = "Clarity score 70-99"),
            "pacingScore" to Schema.integer(description = "Pacing score 70-99"),
            "captionEn" to Schema.string(description = "Synchronized English captions (2-4 crisp short lines)"),
            "captionHi" to Schema.string(description = "Natural Hindi Devanagari translation of captionEn")
        )
    )

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "videoTitle" to Schema.string(description = "Clean descriptive title of the analyzed video"),
            "videoSummary" to Schema.string(description = "2-sentence contextual overview of the conversation or video"),
            "clips" to Schema.array(
                items = clipItemSchema,
                description = "Exactly 15 distinct, non-overlapping high-value vertical Short moments"
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = analysisSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun analyzeVideoForClips(
        sourceType: SourceType,
        videoTitleHint: String,
        sourceUrl: String,
        durationSec: Long,
        creatorNotes: String,
        keyframes: List<Bitmap>,
        onStreamProgress: (charsReceived: Int) -> Unit
    ): AiAnalysisOutput {
        val safeDuration = durationSec.coerceIn(30L, 36000L)
        val promptContent: Content = content {
            keyframes.forEach { bitmap ->
                image(bitmap)
            }
            text(
                buildString {
                    appendLine("You are ClipGenius AI, a senior short-form video editor and viral content strategist.")
                    appendLine("Analyze this video source and produce EXACTLY 15 distinct, high-impact vertical 9:16 Short clips.")
                    appendLine()
                    appendLine("VIDEO CONTEXT:")
                    appendLine("- Source Type: ${sourceType.name}")
                    appendLine("- Title / Label: ${videoTitleHint.ifBlank { "Creator Long-Form Video" }}")
                    if (sourceType == SourceType.YOUTUBE_URL && sourceUrl.isNotBlank()) {
                        appendLine("- Eligible YouTube URL: $sourceUrl")
                    }
                    appendLine("- Total Duration: $safeDuration seconds (${formatTimecode(safeDuration)})")
                    if (keyframes.isNotEmpty()) {
                        appendLine("- Visual Keyframes Provided: ${keyframes.size} evenly sampled frames from the authorized video.")
                    }
                    if (creatorNotes.isNotBlank()) {
                        appendLine("- Creator Context / Transcript Notes: $creatorNotes")
                    }
                    appendLine()
                    appendLine("REQUIREMENTS:")
                    appendLine("1. Return EXACTLY 15 distinct, meaningful moments distributed across 0 to $safeDuration seconds.")
                    appendLine("2. Every clip MUST satisfy 0 <= startSec < endSec <= $safeDuration, ideally 15-55 seconds long (or scaled proportionally for shorter videos).")
                    appendLine("3. Provide a strong opening hook, clear viral quality scores (70-99), and concise editorial reasoning.")
                    appendLine("4. Generate synchronized, natural English captions (captionEn, 2-3 punchy lines) AND natural Hindi Devanagari captions (captionHi) for every clip.")
                    appendLine("5. Keep all strings concise so all 15 clips fit comfortably within JSON output limits.")
                }
            )
        }

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamProgress(buffer.length)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty analysis response. Please retry.")
        }

        return parseAnalysisJson(jsonText, videoTitleHint, safeDuration)
    }

    private fun parseAnalysisJson(
        rawJson: String,
        fallbackTitle: String,
        durationSec: Long
    ): AiAnalysisOutput {
        val root = JSONObject(rawJson)
        val parsedTitle = root.optString("videoTitle", fallbackTitle)
            .ifBlank { fallbackTitle.ifBlank { "AI Video Analysis" } }
            .take(160)
        val parsedSummary = root.optString(
            "videoSummary",
            "AI analyzed the full narrative arc and selected the 15 strongest vertical moments."
        ).take(1000)

        val clipsArray = root.optJSONArray("clips")
            ?: throw IllegalStateException("AI response did not contain clips.")

        val parsedClips = mutableListOf<GeneratedClipDraft>()
        val styles = CaptionStyle.entries
        val count = clipsArray.length().coerceAtMost(15)

        for (i in 0 until count) {
            val obj = clipsArray.optJSONObject(i) ?: continue
            val segmentSize = (durationSec / 15L).coerceAtLeast(2L)
            val fallbackStart = (i * segmentSize).coerceIn(0L, (durationSec - 1L).coerceAtLeast(0L))
            val fallbackEnd = (fallbackStart + segmentSize.coerceAtMost(45L))
                .coerceIn(fallbackStart + 1L, durationSec.coerceAtLeast(fallbackStart + 1L))

            val rawStart = obj.optLong("startSec", fallbackStart)
                .coerceIn(0L, (durationSec - 1L).coerceAtLeast(0L))
            val rawEnd = obj.optLong("endSec", fallbackEnd)
                .coerceIn(rawStart + 1L, durationSec.coerceAtLeast(rawStart + 1L))

            val title = obj.optString("title", "Clip #${i + 1}").ifBlank { "Clip #${i + 1}" }.take(120)
            val hook = obj.optString("hook", title).take(220)
            val summary = obj.optString("summary", "High-retention moment identified by ClipGenius AI.").take(500)
            val category = ClipCategory.fromRaw(obj.optString("category", "INSIGHT"))
            val qualityScore = obj.optInt("qualityScore", 88).coerceIn(0, 100)
            val hookScore = obj.optInt("hookScore", qualityScore).coerceIn(0, 100)
            val clarityScore = obj.optInt("clarityScore", qualityScore).coerceIn(0, 100)
            val pacingScore = obj.optInt("pacingScore", qualityScore).coerceIn(0, 100)
            val captionEn = obj.optString("captionEn", hook).take(1500)
            val captionHi = obj.optString("captionHi", captionEn).take(1500)

            parsedClips.add(
                GeneratedClipDraft(
                    clipIndex = i + 1,
                    title = title,
                    hook = hook,
                    summary = summary,
                    category = category,
                    startSec = rawStart,
                    endSec = rawEnd,
                    qualityScore = qualityScore,
                    hookScore = hookScore,
                    clarityScore = clarityScore,
                    pacingScore = pacingScore,
                    captionEn = captionEn,
                    captionHi = captionHi,
                    captionStyle = styles[i % styles.size]
                )
            )
        }

        if (parsedClips.isEmpty()) {
            throw IllegalStateException("AI could not extract valid clips from this source. Please retry.")
        }

        return AiAnalysisOutput(
            videoTitle = parsedTitle,
            videoSummary = parsedSummary,
            clips = parsedClips
        )
    }
}

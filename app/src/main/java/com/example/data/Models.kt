package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class SourceType {
    LOCAL_VIDEO,
    YOUTUBE_URL;

    companion object {
        fun fromRaw(raw: String): SourceType =
            entries.firstOrNull { it.name == raw } ?: YOUTUBE_URL
    }
}

enum class ProjectStatus {
    PROCESSING,
    COMPLETED,
    FAILED;

    companion object {
        fun fromRaw(raw: String): ProjectStatus =
            entries.firstOrNull { it.name == raw } ?: COMPLETED
    }
}

enum class CaptionLanguage(val label: String, val badge: String) {
    EN("English", "EN"),
    HI("Hindi (हिंदी)", "HI"),
    DUAL("Dual EN + HI", "EN+HI");

    companion object {
        fun fromRaw(raw: String): CaptionLanguage =
            entries.firstOrNull { it.name == raw } ?: DUAL
    }
}

enum class ClipCategory(val displayName: String) {
    HOOK("Viral Hook"),
    INSIGHT("Key Insight"),
    STORY("Story Arc"),
    QUOTE("Quotable"),
    TIP("Actionable Tip"),
    DEBATE("Hot Take");

    companion object {
        fun fromRaw(raw: String): ClipCategory =
            entries.firstOrNull { it.name == raw.uppercase() } ?: INSIGHT
    }
}

enum class CaptionStyle(val displayName: String) {
    PURPLE_POP("Electric Pop"),
    CLEAN_WHITE("Studio Clean"),
    NEON_BLUE("Cyber Blue"),
    GOLD_BOLD("Creator Gold");

    companion object {
        fun fromRaw(raw: String): CaptionStyle =
            entries.firstOrNull { it.name == raw } ?: PURPLE_POP
    }
}

@Keep
@IgnoreExtraProperties
data class VideoProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val sourceType: String = SourceType.YOUTUBE_URL.name,
    val sourceUrl: String = "",
    val thumbnailUrl: String = "",
    val durationSec: Long = 600L,
    val status: String = ProjectStatus.COMPLETED.name,
    val clipCount: Long = 15L,
    val avgQualityScore: Long = 0L,
    val captionLanguage: String = CaptionLanguage.DUAL.name,
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedSourceType: SourceType get() = SourceType.fromRaw(sourceType)
    val parsedCaptionLanguage: CaptionLanguage get() = CaptionLanguage.fromRaw(captionLanguage)
}

@Keep
@IgnoreExtraProperties
data class GeneratedClip(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val clipIndex: Long = 1L,
    val title: String = "",
    val hook: String = "",
    val summary: String = "",
    val category: String = ClipCategory.INSIGHT.name,
    val startSec: Long = 0L,
    val endSec: Long = 45L,
    val qualityScore: Long = 90L,
    val hookScore: Long = 90L,
    val clarityScore: Long = 90L,
    val pacingScore: Long = 90L,
    val captionEn: String = "",
    val captionHi: String = "",
    val captionStyle: String = CaptionStyle.PURPLE_POP.name,
    val exported: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: ClipCategory get() = ClipCategory.fromRaw(category)
    val parsedCaptionStyle: CaptionStyle get() = CaptionStyle.fromRaw(captionStyle)
    val durationSec: Long get() = (endSec - startSec).coerceAtLeast(1L)
}

data class VideoProjectDraft(
    val title: String,
    val sourceType: SourceType,
    val sourceUrl: String,
    val thumbnailUrl: String,
    val durationSec: Long,
    val captionLanguage: CaptionLanguage,
    val summary: String
)

data class GeneratedClipDraft(
    val clipIndex: Int,
    val title: String,
    val hook: String,
    val summary: String,
    val category: ClipCategory,
    val startSec: Long,
    val endSec: Long,
    val qualityScore: Int,
    val hookScore: Int,
    val clarityScore: Int,
    val pacingScore: Int,
    val captionEn: String,
    val captionHi: String,
    val captionStyle: CaptionStyle = CaptionStyle.PURPLE_POP
)

data class YouTubeValidationResult(
    val isValid: Boolean,
    val videoId: String? = null,
    val canonicalUrl: String? = null,
    val thumbnailUrl: String? = null,
    val errorMessage: String? = null
)

object YouTubeUrlValidator {
    private val patterns = listOf(
        Regex("(?:https?://)?(?:www\\.|m\\.)?youtube\\.com/watch\\?(?:.*&)?v=([a-zA-Z0-9_-]{11})(?:[&#].*)?"),
        Regex("(?:https?://)?youtu\\.be/([a-zA-Z0-9_-]{11})(?:[?&#].*)?"),
        Regex("(?:https?://)?(?:www\\.|m\\.)?youtube\\.com/(?:shorts|live|embed)/([a-zA-Z0-9_-]{11})(?:[?&#].*)?")
    )

    fun validate(rawInput: String): YouTubeValidationResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return YouTubeValidationResult(
                isValid = false,
                errorMessage = "Paste a YouTube link to analyze."
            )
        }
        for (regex in patterns) {
            val match = regex.matchEntire(trimmed)
            if (match != null) {
                val videoId = match.groupValues[1]
                return YouTubeValidationResult(
                    isValid = true,
                    videoId = videoId,
                    canonicalUrl = "https://www.youtube.com/watch?v=$videoId",
                    thumbnailUrl = "https://img.youtube.com/vi/$videoId/hqdefault.jpg"
                )
            }
        }
        return YouTubeValidationResult(
            isValid = false,
            errorMessage = "Enter a valid YouTube video URL (youtube.com/watch?v=... or youtu.be/...)."
        )
    }
}

fun formatTimecode(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val seconds = safe % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

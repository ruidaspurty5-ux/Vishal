package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiClipGenerator
import com.example.data.CaptionLanguage
import com.example.data.CaptionStyle
import com.example.data.GeneratedClip
import com.example.data.SourceType
import com.example.data.UiState
import com.example.data.VideoProject
import com.example.data.VideoProjectDraft
import com.example.data.VideoRepository
import com.example.data.YouTubeUrlValidator
import com.example.media.VideoMediaHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ClipGeniusViewModel"

sealed interface AnalysisProgressState {
    data object Idle : AnalysisProgressState
    data class Processing(
        val stageTitle: String,
        val stageDetail: String,
        val progress: Float
    ) : AnalysisProgressState

    data class Completed(val projectId: String) : AnalysisProgressState
    data class Error(val message: String, val canRetry: Boolean = true) : AnalysisProgressState
}

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val message: String) : ExportUiState
    data class Success(val message: String, val savedUri: Uri? = null) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

private sealed interface LastAnalysisRequest {
    data class YouTube(
        val rawUrl: String,
        val notes: String,
        val durationMin: Int,
        val language: CaptionLanguage
    ) : LastAnalysisRequest

    data class LocalVideo(
        val uri: Uri,
        val notes: String,
        val language: CaptionLanguage
    ) : LastAnalysisRequest
}

@OptIn(ExperimentalCoroutinesApi::class)
class ClipGeniusViewModel(
    private val repository: VideoRepository,
    private val aiGenerator: AiClipGenerator,
    private val appContext: Context
) : ViewModel() {

    val projectsState: StateFlow<UiState<List<VideoProject>>> = repository.observeProjects()
        .map<List<VideoProject>, UiState<List<VideoProject>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Unable to sync your video projects."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    val selectedClipsState: StateFlow<UiState<List<GeneratedClip>>> = _selectedProjectId
        .flatMapLatest { projectId ->
            if (projectId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeClips(projectId)
                    .map<List<GeneratedClip>, UiState<List<GeneratedClip>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        emit(UiState.Error(rootError.message ?: "Unable to load clips for this project."))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _analysisState = MutableStateFlow<AnalysisProgressState>(AnalysisProgressState.Idle)
    val analysisState: StateFlow<AnalysisProgressState> = _analysisState.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var lastRequest: LastAnalysisRequest? = null

    fun selectProject(projectId: String?) {
        _selectedProjectId.value = projectId
    }

    fun clearAnalysisState() {
        _analysisState.value = AnalysisProgressState.Idle
    }

    fun clearExportState() {
        _exportState.value = ExportUiState.Idle
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun analyzeYouTubeUrl(
        rawUrl: String,
        creatorNotes: String,
        estimatedDurationMin: Int,
        captionLanguage: CaptionLanguage
    ) {
        val validation = YouTubeUrlValidator.validate(rawUrl)
        if (!validation.isValid || validation.canonicalUrl == null) {
            _analysisState.value = AnalysisProgressState.Error(
                message = validation.errorMessage ?: "Invalid YouTube URL.",
                canRetry = false
            )
            return
        }

        lastRequest = LastAnalysisRequest.YouTube(rawUrl, creatorNotes, estimatedDurationMin, captionLanguage)
        val durationSec = (estimatedDurationMin.coerceIn(1, 180) * 60L)

        viewModelScope.launch {
            try {
                _analysisState.value = AnalysisProgressState.Processing(
                    stageTitle = "Fetching eligible YouTube metadata",
                    stageDetail = "Verifying URL and inspecting official video context...",
                    progress = 0.16f
                )

                val oEmbed = VideoMediaHelper.fetchYouTubeOEmbed(validation.canonicalUrl)
                val titleHint = oEmbed.title ?: "YouTube Video (${validation.videoId})"
                val combinedNotes = buildString {
                    if (!oEmbed.authorName.isNullOrBlank()) {
                        appendLine("Channel / Creator: ${oEmbed.authorName}")
                    }
                    if (creatorNotes.isNotBlank()) {
                        append(creatorNotes.trim())
                    }
                }

                _analysisState.value = AnalysisProgressState.Processing(
                    stageTitle = "AI analyzing story & moments",
                    stageDetail = "Discovering 15 high-retention Shorts with English & Hindi captions...",
                    progress = 0.35f
                )

                val aiOutput = aiGenerator.analyzeVideoForClips(
                    sourceType = SourceType.YOUTUBE_URL,
                    videoTitleHint = titleHint,
                    sourceUrl = validation.canonicalUrl,
                    durationSec = durationSec,
                    creatorNotes = combinedNotes,
                    keyframes = emptyList(),
                    onStreamProgress = { chars ->
                        val frac = (0.35f + (chars.toFloat() / 6500f).coerceIn(0f, 0.48f))
                        val stage = when {
                            frac < 0.55f -> "AI understanding conversation & hooks"
                            frac < 0.72f -> "Ranking 15 best vertical moments"
                            else -> "Generating Hindi & English captions"
                        }
                        _analysisState.value = AnalysisProgressState.Processing(
                            stageTitle = stage,
                            stageDetail = "Streaming structured AI analysis ($chars chars)...",
                            progress = frac
                        )
                    }
                )

                _analysisState.value = AnalysisProgressState.Processing(
                    stageTitle = "Saving 15 clips to Cloud Studio",
                    stageDetail = "Syncing your ranked Shorts and captions to Firestore...",
                    progress = 0.92f
                )

                val saveResult = repository.saveProjectWithClips(
                    draft = VideoProjectDraft(
                        title = aiOutput.videoTitle,
                        sourceType = SourceType.YOUTUBE_URL,
                        sourceUrl = validation.canonicalUrl,
                        thumbnailUrl = validation.thumbnailUrl.orEmpty(),
                        durationSec = durationSec,
                        captionLanguage = captionLanguage,
                        summary = aiOutput.videoSummary
                    ),
                    clips = aiOutput.clips
                )

                saveResult.fold(
                    onSuccess = { projectId ->
                        _selectedProjectId.value = projectId
                        _analysisState.value = AnalysisProgressState.Completed(projectId)
                    },
                    onFailure = { err ->
                        _analysisState.value = AnalysisProgressState.Error(
                            message = err.localizedMessage ?: "Failed to save analysis to Cloud Studio."
                        )
                    }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "YouTube AI analysis timed out", e)
                _analysisState.value = AnalysisProgressState.Error(
                    message = "AI analysis timed out. Tap Retry to run again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "YouTube AI analysis failed", e)
                _analysisState.value = AnalysisProgressState.Error(
                    message = e.localizedMessage ?: "Video analysis failed. Please retry."
                )
            }
        }
    }

    fun analyzeLocalVideo(
        uri: Uri,
        creatorNotes: String,
        captionLanguage: CaptionLanguage
    ) {
        lastRequest = LastAnalysisRequest.LocalVideo(uri, creatorNotes, captionLanguage)

        viewModelScope.launch {
            var extractedFrames = emptyList<android.graphics.Bitmap>()
            try {
                _analysisState.value = AnalysisProgressState.Processing(
                    stageTitle = "Inspecting authorized video file",
                    stageDetail = "Reading duration, resolution, and sampling visual keyframes...",
                    progress = 0.15f
                )

                val inspection = VideoMediaHelper.inspectLocalVideo(appContext, uri)
                extractedFrames = inspection.keyframes

                _analysisState.value = AnalysisProgressState.Processing(
                    stageTitle = "Multimodal AI analyzing video frames",
                    stageDetail = "Analyzing ${inspection.keyframes.size} visual keyframes and structuring 15 Shorts...",
                    progress = 0.35f
                )

                val aiOutput = aiGenerator.analyzeVideoForClips(
                    sourceType = SourceType.LOCAL_VIDEO,
                    videoTitleHint = inspection.displayName,
                    sourceUrl = uri.toString(),
                    durationSec = inspection.durationSec,
                    creatorNotes = creatorNotes,
                    keyframes = inspection.keyframes,
                    onStreamProgress = { chars ->
                        val frac = (0.35f + (chars.toFloat() / 6500f).coerceIn(0f, 0.48f))
                        val stage = when {
                            frac < 0.55f -> "AI scoring visual & narrative hooks"
                            frac < 0.72f -> "Selecting 15 distinct clip ranges"
                            else -> "Synchronizing English & Hindi captions"
                        }
                        _analysisState.value = AnalysisProgressState.Processing(
                            stageTitle = stage,
                            stageDetail = "Streaming multimodal clip intelligence ($chars chars)...",
                            progress = frac
                        )
                    }
                )

                _analysisState.value = AnalysisProgressState.Processing(
                    stageTitle = "Syncing 15 clips to Cloud Studio",
                    stageDetail = "Saving project & clip metadata to Firestore...",
                    progress = 0.92f
                )

                val saveResult = repository.saveProjectWithClips(
                    draft = VideoProjectDraft(
                        title = aiOutput.videoTitle,
                        sourceType = SourceType.LOCAL_VIDEO,
                        sourceUrl = uri.toString(),
                        thumbnailUrl = "",
                        durationSec = inspection.durationSec,
                        captionLanguage = captionLanguage,
                        summary = aiOutput.videoSummary
                    ),
                    clips = aiOutput.clips
                )

                saveResult.fold(
                    onSuccess = { projectId ->
                        _selectedProjectId.value = projectId
                        _analysisState.value = AnalysisProgressState.Completed(projectId)
                    },
                    onFailure = { err ->
                        _analysisState.value = AnalysisProgressState.Error(
                            message = err.localizedMessage ?: "Failed to save video project."
                        )
                    }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Local video AI analysis timed out", e)
                _analysisState.value = AnalysisProgressState.Error(
                    message = "AI analysis timed out. Tap Retry to analyze again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Local video AI analysis failed", e)
                _analysisState.value = AnalysisProgressState.Error(
                    message = e.localizedMessage ?: "Failed to analyze local video."
                )
            } finally {
                extractedFrames.forEach { bitmap ->
                    if (!bitmap.isRecycled) bitmap.recycle()
                }
            }
        }
    }

    fun retryLastAnalysis() {
        when (val req = lastRequest) {
            is LastAnalysisRequest.YouTube ->
                analyzeYouTubeUrl(req.rawUrl, req.notes, req.durationMin, req.language)
            is LastAnalysisRequest.LocalVideo ->
                analyzeLocalVideo(req.uri, req.notes, req.language)
            null -> _analysisState.value = AnalysisProgressState.Idle
        }
    }

    fun updateProjectCaptionLanguage(projectId: String, language: CaptionLanguage) {
        viewModelScope.launch {
            repository.updateProjectCaptionLanguage(projectId, language)
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not update subtitle language."
                }
        }
    }

    fun attachLocalVideoToProject(projectId: String, uri: Uri) {
        viewModelScope.launch {
            val inspection = VideoMediaHelper.inspectLocalVideo(appContext, uri, maxKeyframes = 1)
            inspection.keyframes.forEach { if (!it.isRecycled) it.recycle() }
            repository.attachLocalVideoToProject(projectId, uri.toString(), inspection.durationSec)
                .onSuccess {
                    _statusMessage.value = "Authorized local video attached for preview & MP4 export."
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not attach local video."
                }
        }
    }

    fun updateClip(
        projectId: String,
        clipId: String,
        title: String,
        hook: String,
        startSec: Long,
        endSec: Long,
        captionEn: String,
        captionHi: String,
        captionStyle: CaptionStyle
    ) {
        viewModelScope.launch {
            repository.updateClip(
                projectId = projectId,
                clipId = clipId,
                title = title,
                hook = hook,
                startSec = startSec,
                endSec = endSec,
                captionEn = captionEn,
                captionHi = captionHi,
                captionStyle = captionStyle
            ).onSuccess {
                _statusMessage.value = "Clip edits saved to Cloud Studio."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to save clip edits."
            }
        }
    }

    fun exportClipMp4(project: VideoProject, clip: GeneratedClip) {
        if (!project.sourceUrl.startsWith("content://") && !project.sourceUrl.startsWith("file://")) {
            _exportState.value = ExportUiState.Error(
                "MP4 rendering requires an authorized local video file. Attach your local video or export the SRT subtitle package."
            )
            return
        }
        viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting(
                "Trimming Clip #${clip.clipIndex} (${clip.durationSec}s) to MP4..."
            )
            val result = VideoMediaHelper.exportTrimmedMp4(
                context = appContext,
                sourceUri = Uri.parse(project.sourceUrl),
                startSec = clip.startSec,
                endSec = clip.endSec,
                clipTitle = clip.title
            )
            result.fold(
                onSuccess = { savedUri ->
                    repository.markClipExported(project.id, clip.id)
                    _exportState.value = ExportUiState.Success(
                        message = "Saved MP4 to Movies/ClipGeniusAI!",
                        savedUri = savedUri
                    )
                },
                onFailure = { err ->
                    _exportState.value = ExportUiState.Error(
                        err.localizedMessage ?: "Unable to trim this video file. Try re-selecting the local video."
                    )
                }
            )
        }
    }

    fun markClipShared(projectId: String, clipId: String) {
        viewModelScope.launch {
            repository.markClipExported(projectId, clipId)
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            if (_selectedProjectId.value == projectId) {
                _selectedProjectId.value = null
            }
            repository.deleteProject(projectId)
                .onSuccess {
                    _statusMessage.value = "Project deleted."
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Failed to delete project."
                }
        }
    }
}

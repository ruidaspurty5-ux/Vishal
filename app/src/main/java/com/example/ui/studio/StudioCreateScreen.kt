package com.example.ui.studio

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.CaptionLanguage
import com.example.data.UiState
import com.example.data.VideoProject
import com.example.data.YouTubeUrlValidator
import com.example.data.formatTimecode
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.QualityScorePill
import com.example.ui.components.SecondaryGlassButton
import com.example.ui.components.SectionEyebrowBadge
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.BorderPurpleGlow
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrightBlueLight
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleLight
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextSubtle
import com.example.ui.theme.TextWhite
import com.example.viewmodel.AnalysisProgressState

@Composable
fun StudioCreateScreen(
    initialYoutubeUrl: String,
    autoLaunchUploadPicker: Boolean,
    onConsumeInitialTriggers: () -> Unit,
    analysisState: AnalysisProgressState,
    projectsState: UiState<List<VideoProject>>,
    onAnalyzeYouTube: (url: String, notes: String, durationMin: Int, language: CaptionLanguage) -> Unit,
    onAnalyzeLocalVideo: (uri: Uri, notes: String, language: CaptionLanguage) -> Unit,
    onRetryAnalysis: () -> Unit,
    onClearAnalysisError: () -> Unit,
    onOpenProject: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(if (autoLaunchUploadPicker) 1 else 0) }
    var youtubeUrl by remember { mutableStateOf(initialYoutubeUrl) }
    var urlError by remember { mutableStateOf<String?>(null) }
    var creatorNotes by remember { mutableStateOf("") }
    var durationMinutes by remember { mutableIntStateOf(25) }
    var selectedLanguage by remember { mutableStateOf(CaptionLanguage.DUAL) }
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Non-persistable URI is still readable in the current session.
            }
            selectedVideoUri = uri
            selectedTab = 1
        }
    }

    LaunchedEffect(initialYoutubeUrl, autoLaunchUploadPicker) {
        if (initialYoutubeUrl.isNotBlank()) {
            youtubeUrl = initialYoutubeUrl
            selectedTab = 0
            onConsumeInitialTriggers()
        } else if (autoLaunchUploadPicker) {
            selectedTab = 1
            onConsumeInitialTriggers()
            videoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
            )
        }
    }

    val isProcessing = analysisState is AnalysisProgressState.Processing
    val validationPreview = remember(youtubeUrl) {
        if (youtubeUrl.isBlank()) null else YouTubeUrlValidator.validate(youtubeUrl)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "studio_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionEyebrowBadge(text = "AI CLIPPING STUDIO")
                    Text(
                        text = "Turn One Long Video into 15 Viral Shorts",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextWhite
                    )
                    Text(
                        text = "Paste an eligible YouTube URL or upload an authorized video file from your device for multimodal AI moment discovery.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            }

            // Processing Progress Banner
            if (analysisState is AnalysisProgressState.Processing) {
                item(key = "analysis_progress") {
                    GlassCard(
                        highlighted = true,
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(26.dp),
                                color = ElectricPurpleLight,
                                strokeWidth = 2.5.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = analysisState.stageTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextWhite
                                )
                                Text(
                                    text = analysisState.stageDetail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            Text(
                                text = "${(analysisState.progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricPurpleLight,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { analysisState.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = ElectricPurple,
                            trackColor = BgSecondary
                        )
                    }
                }
            }

            // Error & Retry State
            if (analysisState is AnalysisProgressState.Error) {
                item(key = "analysis_error") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ErrorRose.copy(alpha = 0.14f))
                            .border(1.dp, ErrorRose.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = ErrorRose
                            )
                            Text(
                                text = "Analysis Interrupted",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite
                            )
                        }
                        Text(
                            text = analysisState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (analysisState.canRetry) {
                                GradientPrimaryButton(
                                    text = "Retry Analysis",
                                    onClick = onRetryAnalysis,
                                    testTag = "retry_analysis_button",
                                    icon = Icons.Filled.Refresh,
                                    minHeight = 42.dp
                                )
                            }
                            SecondaryGlassButton(
                                text = "Dismiss",
                                onClick = onClearAnalysisError,
                                testTag = "dismiss_analysis_error_button"
                            )
                        }
                    }
                }
            }

            // Input Source Switcher + Form Card
            item(key = "input_form") {
                GlassCard(
                    highlighted = false,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    // Segmented Tab Switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(BgSecondary)
                            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            0 to "YouTube URL",
                            1 to "Upload Video"
                        ).forEach { (idx, label) ->
                            val active = selectedTab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("studio_tab_${if (idx == 0) "youtube" else "upload"}")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) ElectricPurple.copy(alpha = 0.25f) else Color.Transparent)
                                    .border(
                                        width = if (active) 1.dp else 0.dp,
                                        color = if (active) BorderPurpleGlow else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable(enabled = !isProcessing) { selectedTab = idx }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) TextWhite else TextMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (selectedTab == 0) {
                        // YouTube URL Mode
                        Text(
                            text = "Eligible YouTube Video URL",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = youtubeUrl,
                            onValueChange = {
                                youtubeUrl = it
                                urlError = null
                            },
                            enabled = !isProcessing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_youtube_url_input"),
                            placeholder = {
                                Text(
                                    "https://www.youtube.com/watch?v=...",
                                    color = TextSubtle
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Link,
                                    contentDescription = "YouTube URL",
                                    tint = ElectricPurpleLight
                                )
                            },
                            singleLine = true,
                            isError = urlError != null,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricPurple,
                                unfocusedBorderColor = BorderSubtle,
                                focusedContainerColor = BgSecondary,
                                unfocusedContainerColor = BgSecondary,
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite
                            )
                        )
                        if (urlError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(urlError!!, style = MaterialTheme.typography.bodySmall, color = ErrorRose)
                        }

                        // Live official YouTube thumbnail preview when URL is valid
                        AnimatedVisibility(visible = validationPreview?.isValid == true) {
                            Column {
                                Spacer(modifier = Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.dp, BorderPurpleGlow, RoundedCornerShape(14.dp))
                                ) {
                                    AsyncImage(
                                        model = validationPreview?.thumbnailUrl,
                                        contentDescription = "YouTube video thumbnail preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(10.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black.copy(alpha = 0.72f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = SuccessGreen,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Valid YouTube ID: ${validationPreview?.videoId}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextWhite
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Approximate Video Length",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(10, 25, 45, 60).forEach { mins ->
                                val active = durationMinutes == mins
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) ElectricPurple.copy(alpha = 0.24f) else BgSecondary)
                                        .border(
                                            1.dp,
                                            if (active) ElectricPurple else BorderSubtle,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable(enabled = !isProcessing) { durationMinutes = mins }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${mins}m",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) TextWhite else TextMuted
                                    )
                                }
                            }
                        }
                    } else {
                        // Authorized Local Video Upload Mode (Zero-Permission Android Photo Picker)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_pick_local_video_area")
                                .clip(RoundedCornerShape(16.dp))
                                .background(BgSecondary)
                                .border(
                                    1.25.dp,
                                    if (selectedVideoUri != null) SuccessGreen.copy(alpha = 0.6f) else BorderPurpleGlow,
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable(enabled = !isProcessing) {
                                    videoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                }
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (selectedVideoUri != null) Icons.Filled.VideoFile else Icons.Filled.UploadFile,
                                    contentDescription = "Select authorized video",
                                    tint = if (selectedVideoUri != null) SuccessGreen else ElectricPurpleLight,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = if (selectedVideoUri != null) "Authorized Video Selected" else "Tap to Choose Video from Device",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextWhite
                                )
                                Text(
                                    text = if (selectedVideoUri != null) {
                                        "Ready for keyframe extraction, AI 15-clip ranking, and direct MP4 trimming."
                                    } else {
                                        "Uses zero-permission Android Photo Picker • Supports direct MP4 export."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Optional Creator Context / Transcript Notes
                    Text(
                        text = "Topic, Guests, or Transcript Notes (Optional)",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = creatorNotes,
                        onValueChange = { creatorNotes = it },
                        enabled = !isProcessing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_notes_input"),
                        placeholder = {
                            Text(
                                "e.g., Founder podcast about AI startups, focus on growth hooks & Hindi captions...",
                                color = TextSubtle,
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricPurple,
                            unfocusedBorderColor = BorderSubtle,
                            focusedContainerColor = BgSecondary,
                            unfocusedContainerColor = BgSecondary,
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Default Subtitle Language Preset
                    Text(
                        text = "Subtitle Output Language",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CaptionLanguage.entries.forEach { lang ->
                            val active = selectedLanguage == lang
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) ElectricPurple.copy(alpha = 0.24f) else BgSecondary)
                                    .border(
                                        1.dp,
                                        if (active) ElectricPurple else BorderSubtle,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable(enabled = !isProcessing) { selectedLanguage = lang }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lang.badge,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) TextWhite else TextMuted,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    GradientPrimaryButton(
                        text = if (selectedTab == 0) "Generate 15 Smart Clips" else "Analyze Local Video & Build 15 Clips",
                        onClick = {
                            if (selectedTab == 0) {
                                val check = YouTubeUrlValidator.validate(youtubeUrl)
                                if (!check.isValid) {
                                    urlError = check.errorMessage
                                } else {
                                    onAnalyzeYouTube(
                                        youtubeUrl.trim(),
                                        creatorNotes.trim(),
                                        durationMinutes,
                                        selectedLanguage
                                    )
                                }
                            } else {
                                val uri = selectedVideoUri
                                if (uri == null) {
                                    videoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                } else {
                                    onAnalyzeLocalVideo(uri, creatorNotes.trim(), selectedLanguage)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "studio_generate_clips_button",
                        icon = Icons.Filled.AutoAwesome,
                        enabled = !isProcessing,
                        isLoading = isProcessing
                    )
                }
            }

            // Recent Synced Projects quick strip
            if (projectsState is UiState.Success && projectsState.data.isNotEmpty()) {
                item(key = "recent_projects_header") {
                    Text(
                        text = "RECENT CLOUD PROJECTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSubtle
                    )
                }
                items(
                    count = projectsState.data.take(3).size,
                    key = { idx -> "recent_${projectsState.data[idx].id}" }
                ) { idx ->
                    val project = projectsState.data[idx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(CardSurface)
                            .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                            .clickable { onOpenProject(project.id) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = project.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "${project.clipCount} Clips • ${formatTimecode(project.durationSec)} • ${project.parsedCaptionLanguage.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        QualityScorePill(score = project.avgQualityScore.toInt())
                    }
                }
            }
        }
    }
}

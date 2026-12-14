package com.example.ui.studio

import android.content.Intent
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.CaptionLanguage
import com.example.data.CaptionStyle
import com.example.data.ClipCategory
import com.example.data.GeneratedClip
import com.example.data.UiState
import com.example.data.VideoProject
import com.example.data.formatTimecode
import com.example.media.VideoMediaHelper
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.QualityScorePill
import com.example.ui.components.SecondaryGlassButton
import com.example.ui.theme.BgPrimary
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.BorderPurpleGlow
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandGradientHorizontal
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.BrightBlueLight
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleLight
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextSubtle
import com.example.ui.theme.TextWhite
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.ExportUiState

@Composable
fun ProjectClipsScreen(
    project: VideoProject,
    clipsState: UiState<List<GeneratedClip>>,
    exportState: ExportUiState,
    onBack: () -> Unit,
    onChangeLanguage: (CaptionLanguage) -> Unit,
    onAttachLocalVideo: (Uri) -> Unit,
    onUpdateClip: (
        clipId: String,
        title: String,
        hook: String,
        startSec: Long,
        endSec: Long,
        captionEn: String,
        captionHi: String,
        captionStyle: CaptionStyle
    ) -> Unit,
    onExportClipMp4: (GeneratedClip) -> Unit,
    onMarkClipShared: (String) -> Unit,
    onClearExportState: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeClip by remember { mutableStateOf<GeneratedClip?>(null) }
    var sortByScore by remember { mutableStateOf(true) }
    var selectedCategory by remember { mutableStateOf<ClipCategory?>(null) }

    BackHandler {
        if (activeClip != null) {
            activeClip = null
            onClearExportState()
        } else {
            onBack()
        }
    }

    val attachVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            onAttachLocalVideo(uri)
        }
    }

    // If a clip is open in the 9:16 Preview & Editor view, keep it synced with live Firestore updates
    val liveClips = (clipsState as? UiState.Success)?.data.orEmpty()
    val resolvedActiveClip = activeClip?.let { current ->
        liveClips.firstOrNull { it.id == current.id } ?: current
    }

    if (resolvedActiveClip != null) {
        ClipPreviewEditorScreen(
            project = project,
            clip = resolvedActiveClip,
            captionLanguage = project.parsedCaptionLanguage,
            exportState = exportState,
            onBack = {
                activeClip = null
                onClearExportState()
            },
            onChangeLanguage = onChangeLanguage,
            onAttachLocalVideo = {
                attachVideoLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                )
            },
            onSaveClipEdits = { title, hook, start, end, capEn, capHi, style ->
                onUpdateClip(resolvedActiveClip.id, title, hook, start, end, capEn, capHi, style)
            },
            onExportMp4 = { onExportClipMp4(resolvedActiveClip) },
            onShareSrt = {
                VideoMediaHelper.shareSubtitlePackage(context, resolvedActiveClip, project.parsedCaptionLanguage)
                onMarkClipShared(resolvedActiveClip.id)
            },
            modifier = modifier
        )
        return
    }

    val filteredClips = remember(liveClips, sortByScore, selectedCategory) {
        liveClips
            .filter { selectedCategory == null || it.parsedCategory == selectedCategory }
            .let { list ->
                if (sortByScore) list.sortedByDescending { it.qualityScore }
                else list.sortedBy { it.clipIndex }
            }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar
            item(key = "project_top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("project_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to projects",
                            tint = TextWhite
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = project.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${project.clipCount} Ranked Shorts • ${formatTimecode(project.durationSec)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    QualityScorePill(score = project.avgQualityScore.toInt())
                }
            }

            // Video Overview + 15-Clip Timeline + Language Controls
            item(key = "project_overview_card") {
                GlassCard(highlighted = true, cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                    if (project.summary.isNotBlank()) {
                        Text(
                            text = project.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // 15-Clip Timeline Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "AI MOMENT TIMELINE",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricPurpleLight
                        )
                        Text(
                            text = "00:00 — ${formatTimecode(project.durationSec)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(BgSecondary)
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        liveClips.sortedBy { it.clipIndex }.forEach { clip ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(BrandGradientHorizontal)
                                    .clickable { activeClip = clip }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Subtitle Language Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Subtitles", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CaptionLanguage.entries.forEach { lang ->
                                val active = project.parsedCaptionLanguage == lang
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) ElectricPurple.copy(alpha = 0.28f) else BgSecondary)
                                        .border(
                                            1.dp,
                                            if (active) ElectricPurple else BorderSubtle,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { onChangeLanguage(lang) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = lang.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) TextWhite else TextMuted
                                    )
                                }
                            }
                        }
                    }

                    // Option to attach local master video if currently a YouTube URL
                    val hasLocalFile = project.sourceUrl.startsWith("content://") || project.sourceUrl.startsWith("file://")
                    if (!hasLocalFile) {
                        Spacer(modifier = Modifier.height(12.dp))
                        SecondaryGlassButton(
                            text = "Attach Local Master Video for MP4 Export",
                            onClick = {
                                attachVideoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "attach_local_video_button",
                            icon = Icons.Filled.AttachFile
                        )
                    }
                }
            }

            // Sort + Category Filter Bar
            item(key = "filter_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${filteredClips.size} Clips Ready",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextWhite
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(true to "Top Score", false to "Timeline").forEach { (byScore, label) ->
                                val active = sortByScore == byScore
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) ElectricPurple.copy(alpha = 0.22f) else BgSecondary)
                                        .border(1.dp, if (active) ElectricPurple else BorderSubtle, RoundedCornerShape(8.dp))
                                        .clickable { sortByScore = byScore }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) TextWhite else TextMuted)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChipPill("All", selectedCategory == null) { selectedCategory = null }
                        ClipCategory.entries.forEach { cat ->
                            FilterChipPill(cat.displayName, selectedCategory == cat) {
                                selectedCategory = if (selectedCategory == cat) null else cat
                            }
                        }
                    }
                }
            }

            when (clipsState) {
                is UiState.Loading -> {
                    item(key = "clips_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ElectricPurpleLight)
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "clips_error") {
                        Text(clipsState.message, color = ErrorRose, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                is UiState.Success -> {
                    items(filteredClips, key = { it.id }) { clip ->
                        ClipResultCard(
                            clip = clip,
                            language = project.parsedCaptionLanguage,
                            onOpenPreview = { activeClip = clip }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) ElectricPurple.copy(alpha = 0.25f) else CardSurface)
            .border(1.dp, if (selected) ElectricPurple else BorderSubtle, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) TextWhite else TextMuted
        )
    }
}

@Composable
private fun ClipResultCard(
    clip: GeneratedClip,
    language: CaptionLanguage,
    onOpenPreview: () -> Unit
) {
    val captionPreview = when (language) {
        CaptionLanguage.EN -> clip.captionEn
        CaptionLanguage.HI -> clip.captionHi
        CaptionLanguage.DUAL -> "${clip.captionEn}\n${clip.captionHi}"
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("clip_card_${clip.clipIndex}")
            .clickable(onClick = onOpenPreview),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(ElectricPurple.copy(alpha = 0.22f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "#${clip.clipIndex}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricPurpleLight,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = clip.parsedCategory.displayName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = BrightBlueLight
                )
                if (clip.exported) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Exported",
                        tint = SuccessGreen,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            QualityScorePill(score = clip.qualityScore.toInt())
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = clip.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextWhite
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "${formatTimecode(clip.startSec)} – ${formatTimecode(clip.endSec)} (${clip.durationSec}s)",
            style = MaterialTheme.typography.labelSmall,
            color = TextSubtle
        )

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(BgSecondary)
                .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                .padding(10.dp)
        ) {
            Text(
                text = captionPreview,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Hook ${clip.hookScore} • Clarity ${clip.clarityScore} • Pace ${clip.pacingScore}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Text(
                text = "Preview & Export →",
                style = MaterialTheme.typography.labelMedium,
                color = ElectricPurpleLight,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ClipPreviewEditorScreen(
    project: VideoProject,
    clip: GeneratedClip,
    captionLanguage: CaptionLanguage,
    exportState: ExportUiState,
    onBack: () -> Unit,
    onChangeLanguage: (CaptionLanguage) -> Unit,
    onAttachLocalVideo: () -> Unit,
    onSaveClipEdits: (
        title: String,
        hook: String,
        startSec: Long,
        endSec: Long,
        captionEn: String,
        captionHi: String,
        captionStyle: CaptionStyle
    ) -> Unit,
    onExportMp4: () -> Unit,
    onShareSrt: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isEditing by remember(clip.id) { mutableStateOf(false) }
    var editTitle by remember(clip.id, clip.title) { mutableStateOf(clip.title) }
    var editHook by remember(clip.id, clip.hook) { mutableStateOf(clip.hook) }
    var editStart by remember(clip.id, clip.startSec) { mutableFloatStateOf(clip.startSec.toFloat()) }
    var editEnd by remember(clip.id, clip.endSec) { mutableFloatStateOf(clip.endSec.toFloat()) }
    var editCapEn by remember(clip.id, clip.captionEn) { mutableStateOf(clip.captionEn) }
    var editCapHi by remember(clip.id, clip.captionHi) { mutableStateOf(clip.captionHi) }
    var editStyle by remember(clip.id, clip.captionStyle) { mutableStateOf(clip.parsedCaptionStyle) }
    var isPlayingLocal by remember { mutableStateOf(true) }

    val hasLocalVideo = project.sourceUrl.startsWith("content://") || project.sourceUrl.startsWith("file://")
    val maxSec = project.durationSec.coerceAtLeast(clip.endSec + 1L).toFloat()

    val captionDisplayText = when (captionLanguage) {
        CaptionLanguage.EN -> editCapEn
        CaptionLanguage.HI -> editCapHi
        CaptionLanguage.DUAL -> "$editCapEn\n$editCapHi"
    }

    val captionAccent = when (editStyle) {
        CaptionStyle.PURPLE_POP -> ElectricPurpleLight
        CaptionStyle.CLEAN_WHITE -> TextWhite
        CaptionStyle.NEON_BLUE -> CyanAccent
        CaptionStyle.GOLD_BOLD -> WarningAmber
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "editor_top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("clip_editor_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to clip list",
                                tint = TextWhite
                            )
                        }
                        Column {
                            Text(
                                text = "Short #${clip.clipIndex} Preview",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextWhite
                            )
                            Text(
                                text = "${formatTimecode(editStart.toLong())} – ${formatTimecode(editEnd.toLong())}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricPurpleLight
                            )
                        }
                    }
                    QualityScorePill(score = clip.qualityScore.toInt())
                }
            }

            // 9:16 Vertical Short Preview Frame
            item(key = "vertical_preview") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(240.dp)
                            .aspectRatio(9f / 16f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(BgSecondary)
                            .border(1.5.dp, BorderPurpleGlow, RoundedCornerShape(24.dp))
                    ) {
                        if (hasLocalVideo) {
                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        setVideoURI(Uri.parse(project.sourceUrl))
                                        setOnPreparedListener { mp ->
                                            mp.isLooping = true
                                            seekTo((editStart.toLong() * 1000L).toInt())
                                            if (isPlayingLocal) start()
                                        }
                                    }
                                },
                                update = { view ->
                                    if (isPlayingLocal && !view.isPlaying) {
                                        view.start()
                                    } else if (!isPlayingLocal && view.isPlaying) {
                                        view.pause()
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (project.thumbnailUrl.isNotBlank()) {
                            AsyncImage(
                                model = project.thumbnailUrl,
                                contentDescription = clip.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Cinematic vignette
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.35f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.85f)
                                        )
                                    )
                                )
                        )

                        // Top 9:16 + Play/Pause badge
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.7f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("9:16 VERTICAL", style = MaterialTheme.typography.labelSmall, color = TextWhite)
                            }
                            if (hasLocalVideo) {
                                IconButton(
                                    onClick = { isPlayingLocal = !isPlayingLocal },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f))
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingLocal) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (isPlayingLocal) "Pause video" else "Play video",
                                        tint = TextWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Synchronized Subtitle Overlay
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(14.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.82f))
                                .border(1.dp, captionAccent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = captionDisplayText,
                                style = MaterialTheme.typography.bodySmall,
                                color = captionAccent,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // Export Status Banner
            if (exportState !is ExportUiState.Idle) {
                item(key = "export_status") {
                    val (bg, borderCol, msg) = when (exportState) {
                        is ExportUiState.Exporting -> Triple(
                            ElectricPurple.copy(alpha = 0.16f),
                            ElectricPurple,
                            exportState.message
                        )
                        is ExportUiState.Success -> Triple(
                            SuccessGreen.copy(alpha = 0.16f),
                            SuccessGreen,
                            exportState.message
                        )
                        is ExportUiState.Error -> Triple(
                            ErrorRose.copy(alpha = 0.16f),
                            ErrorRose,
                            exportState.message
                        )
                        ExportUiState.Idle -> Triple(Color.Transparent, Color.Transparent, "")
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(bg)
                            .border(1.dp, borderCol, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (exportState is ExportUiState.Exporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = ElectricPurpleLight,
                                strokeWidth = 2.dp
                            )
                        }
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = TextWhite)
                    }
                }
            }

            // Export Controls Card
            item(key = "export_controls") {
                GlassCard(highlighted = true, cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
                    Text("Export & Subtitle Controls", style = MaterialTheme.typography.titleMedium, color = TextWhite)
                    Spacer(modifier = Modifier.height(10.dp))

                    // Language & Style selectors
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CaptionLanguage.entries.forEach { lang ->
                            val active = captionLanguage == lang
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) ElectricPurple.copy(alpha = 0.25f) else BgSecondary)
                                    .border(1.dp, if (active) ElectricPurple else BorderSubtle, RoundedCornerShape(10.dp))
                                    .clickable { onChangeLanguage(lang) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lang.badge, style = MaterialTheme.typography.labelSmall, color = if (active) TextWhite else TextMuted)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CaptionStyle.entries.forEach { style ->
                            val active = editStyle == style
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) BrightBlue.copy(alpha = 0.24f) else BgSecondary)
                                    .border(1.dp, if (active) BrightBlue else BorderSubtle, RoundedCornerShape(10.dp))
                                    .clickable { editStyle = style }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(style.displayName, style = MaterialTheme.typography.labelSmall, color = if (active) TextWhite else TextMuted)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (hasLocalVideo) {
                        GradientPrimaryButton(
                            text = "Export Trimmed MP4 to Device",
                            onClick = onExportMp4,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "export_mp4_button",
                            icon = Icons.Filled.Download,
                            isLoading = exportState is ExportUiState.Exporting
                        )
                    } else {
                        SecondaryGlassButton(
                            text = "Attach Local Video for MP4 Rendering",
                            onClick = onAttachLocalVideo,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "editor_attach_local_video_button",
                            icon = Icons.Filled.AttachFile
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    SecondaryGlassButton(
                        text = "Export SRT Subtitles & Clip Script",
                        onClick = onShareSrt,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "export_srt_button",
                        icon = Icons.Filled.Share
                    )
                }
            }

            // Edit Metadata, Trim & Bilingual Captions Card
            item(key = "clip_edit_card") {
                GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Clip Script & Trim Editor", style = MaterialTheme.typography.titleMedium, color = TextWhite)
                        SecondaryGlassButton(
                            text = if (isEditing) "Hide" else "Edit",
                            onClick = { isEditing = !isEditing },
                            testTag = "toggle_edit_clip_button",
                            icon = Icons.Filled.Edit
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("AI Hook: ${clip.hook}", style = MaterialTheme.typography.bodyMedium, color = ElectricPurpleLight)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(clip.summary, style = MaterialTheme.typography.bodySmall, color = TextMuted)

                    if (isEditing) {
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = BorderSubtle)
                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = editTitle,
                            onValueChange = { editTitle = it },
                            label = { Text("Clip Title") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricPurple,
                                unfocusedBorderColor = BorderSubtle,
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Start: ${formatTimecode(editStart.toLong())}   •   End: ${formatTimecode(editEnd.toLong())}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Slider(
                            value = editStart,
                            onValueChange = { v ->
                                editStart = v.coerceIn(0f, (editEnd - 2f).coerceAtLeast(0f))
                            },
                            valueRange = 0f..maxSec,
                            colors = SliderDefaults.colors(thumbColor = ElectricPurple, activeTrackColor = ElectricPurple)
                        )
                        Slider(
                            value = editEnd,
                            onValueChange = { v ->
                                editEnd = v.coerceIn((editStart + 2f).coerceAtMost(maxSec), maxSec)
                            },
                            valueRange = 0f..maxSec,
                            colors = SliderDefaults.colors(thumbColor = BrightBlue, activeTrackColor = BrightBlue)
                        )

                        OutlinedTextField(
                            value = editCapEn,
                            onValueChange = { editCapEn = it },
                            label = { Text("English Captions") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricPurple,
                                unfocusedBorderColor = BorderSubtle,
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = editCapHi,
                            onValueChange = { editCapHi = it },
                            label = { Text("Hindi Captions (हिंदी)") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricPurple,
                                unfocusedBorderColor = BorderSubtle,
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite
                            )
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        GradientPrimaryButton(
                            text = "Save Clip Changes",
                            onClick = {
                                onSaveClipEdits(
                                    editTitle,
                                    editHook,
                                    editStart.toLong(),
                                    editEnd.toLong().coerceAtLeast(editStart.toLong() + 1L),
                                    editCapEn,
                                    editCapHi,
                                    editStyle
                                )
                                isEditing = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "save_clip_changes_button"
                        )
                    }
                }
            }
        }
    }
}

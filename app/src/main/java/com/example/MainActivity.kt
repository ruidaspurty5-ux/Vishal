package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiClipGenerator
import com.example.data.UiState
import com.example.data.VideoRepository
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.configureAppCheck
import com.example.firebase.onGoogleSignInClicked
import com.example.firebase.signOut
import com.example.ui.components.AmbientDarkBackground
import com.example.ui.components.ClipGeniusLogo
import com.example.ui.components.GlassCard
import com.example.ui.components.SecondaryGlassButton
import com.example.ui.landing.LandingScreen
import com.example.ui.studio.ProjectClipsScreen
import com.example.ui.studio.ProjectsDashboardScreen
import com.example.ui.studio.StudioCreateScreen
import com.example.ui.theme.BgPrimary
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ClipGeniusTheme
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleLight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.viewmodel.AnalysisProgressState
import com.example.viewmodel.ClipGeniusViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            ClipGeniusTheme {
                ClipGeniusAppRoot()
            }
        }
    }
}

private enum class StudioTab(val label: String, val icon: ImageVector) {
    STUDIO("Studio", Icons.Filled.AutoAwesome),
    PROJECTS("Projects", Icons.Filled.VideoLibrary),
    EXPLORE("Explore", Icons.Filled.Explore)
}

@Composable
private fun ClipGeniusAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isAuthLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    // Carry pending Hero actions seamlessly into Studio after Google Sign-In
    var pendingYoutubeUrl by remember { mutableStateOf("") }
    var pendingUploadPicker by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = { /* Stay on interactive public showcase */ },
                scope = scope
            )
        }
    }

    fun triggerInteractiveSignIn() {
        isAuthLoading = true
        authError = null
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isAuthLoading = false
                currentUser = Firebase.auth.currentUser
            },
            onAuthError = { msg ->
                isAuthLoading = false
                authError = msg
            },
            scope = scope,
            onAuthCancelled = {
                isAuthLoading = false
            }
        )
    }

    if (currentUser == null) {
        // Unauthenticated users enjoy the full premium ClipGenius AI Showcase (ZERO Firestore listeners!)
        LandingScreen(
            isSignedIn = false,
            isAuthLoading = isAuthLoading,
            authErrorMessage = authError,
            onDismissAuthError = { authError = null },
            onSignInClick = ::triggerInteractiveSignIn,
            onAnalyzeUrlRequest = { url ->
                pendingYoutubeUrl = url
                pendingUploadPicker = false
                triggerInteractiveSignIn()
            },
            onUploadVideoRequest = {
                pendingYoutubeUrl = ""
                pendingUploadPicker = true
                triggerInteractiveSignIn()
            },
            onOpenStudioClick = ::triggerInteractiveSignIn
        )
    } else {
        val user = currentUser!!
        val uid = user.uid
        key(uid) {
            AuthenticatedStudioShell(
                user = user,
                initialYoutubeUrl = pendingYoutubeUrl,
                autoLaunchUploadPicker = pendingUploadPicker,
                onConsumeInitialTriggers = {
                    pendingYoutubeUrl = ""
                    pendingUploadPicker = false
                },
                onSignOut = {
                    signOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedStudioShell(
    user: FirebaseUser,
    initialYoutubeUrl: String,
    autoLaunchUploadPicker: Boolean,
    onConsumeInitialTriggers: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext

    val studioViewModel: ClipGeniusViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                ClipGeniusViewModel(
                    repository = VideoRepository(appContext),
                    aiGenerator = AiClipGenerator(),
                    appContext = appContext
                )
            }
        }
    )

    val projectsState by studioViewModel.projectsState.collectAsStateWithLifecycle()
    val selectedProjectId by studioViewModel.selectedProjectId.collectAsStateWithLifecycle()
    val selectedClipsState by studioViewModel.selectedClipsState.collectAsStateWithLifecycle()
    val analysisState by studioViewModel.analysisState.collectAsStateWithLifecycle()
    val exportState by studioViewModel.exportState.collectAsStateWithLifecycle()
    val statusMessage by studioViewModel.statusMessage.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(StudioTab.STUDIO) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            studioViewModel.clearStatusMessage()
        }
    }

    // Automatically open the newly generated 15-clip workspace when AI analysis completes
    LaunchedEffect(analysisState) {
        if (analysisState is AnalysisProgressState.Completed) {
            activeTab = StudioTab.PROJECTS
            studioViewModel.clearAnalysisState()
        }
    }

    val activeProject = remember(projectsState, selectedProjectId) {
        val list = (projectsState as? UiState.Success)?.data.orEmpty()
        selectedProjectId?.let { id -> list.firstOrNull { it.id == id } }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = BgPrimary,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = BgSecondary,
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 0.dp
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    activeTab = tab
                                    if (tab != StudioTab.PROJECTS) {
                                        studioViewModel.selectProject(null)
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("bottom_nav_${tab.name.lowercase()}"),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricPurpleLight,
                                    selectedTextColor = TextWhite,
                                    indicatorColor = ElectricPurple.copy(alpha = 0.22f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            AmbientDarkBackground(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = BgSecondary,
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            StudioTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        activeTab = tab
                                        if (tab != StudioTab.PROJECTS) {
                                            studioViewModel.selectProject(null)
                                        }
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ElectricPurpleLight,
                                        selectedTextColor = TextWhite,
                                        indicatorColor = ElectricPurple.copy(alpha = 0.22f),
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    )
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        // Authenticated Compact Studio Header (except on Explore tab which has its own sticky nav)
                        if (activeTab != StudioTab.EXPLORE) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(BgPrimary.copy(alpha = 0.92f))
                                    .statusBarsPadding()
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                ClipGeniusLogo(compact = true)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(ElectricPurple.copy(alpha = 0.25f))
                                            .border(1.dp, ElectricPurple, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = (user.displayName ?: user.email ?: "C").take(1).uppercase(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = user.displayName?.substringBefore(" ") ?: "Creator",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            HorizontalDivider(color = BorderSubtle.copy(alpha = 0.65f))
                        }

                        // Tab Body
                        when (activeTab) {
                            StudioTab.STUDIO -> {
                                StudioCreateScreen(
                                    initialYoutubeUrl = initialYoutubeUrl,
                                    autoLaunchUploadPicker = autoLaunchUploadPicker,
                                    onConsumeInitialTriggers = onConsumeInitialTriggers,
                                    analysisState = analysisState,
                                    projectsState = projectsState,
                                    onAnalyzeYouTube = { url, notes, mins, lang ->
                                        studioViewModel.analyzeYouTubeUrl(url, notes, mins, lang)
                                    },
                                    onAnalyzeLocalVideo = { uri, notes, lang ->
                                        studioViewModel.analyzeLocalVideo(uri, notes, lang)
                                    },
                                    onRetryAnalysis = { studioViewModel.retryLastAnalysis() },
                                    onClearAnalysisError = { studioViewModel.clearAnalysisState() },
                                    onOpenProject = { projectId ->
                                        studioViewModel.selectProject(projectId)
                                        activeTab = StudioTab.PROJECTS
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            StudioTab.PROJECTS -> {
                                if (activeProject != null) {
                                    ProjectClipsScreen(
                                        project = activeProject,
                                        clipsState = selectedClipsState,
                                        exportState = exportState,
                                        onBack = { studioViewModel.selectProject(null) },
                                        onChangeLanguage = { lang ->
                                            studioViewModel.updateProjectCaptionLanguage(activeProject.id, lang)
                                        },
                                        onAttachLocalVideo = { uri ->
                                            studioViewModel.attachLocalVideoToProject(activeProject.id, uri)
                                        },
                                        onUpdateClip = { clipId, title, hook, start, end, capEn, capHi, style ->
                                            studioViewModel.updateClip(
                                                projectId = activeProject.id,
                                                clipId = clipId,
                                                title = title,
                                                hook = hook,
                                                startSec = start,
                                                endSec = end,
                                                captionEn = capEn,
                                                captionHi = capHi,
                                                captionStyle = style
                                            )
                                        },
                                        onExportClipMp4 = { clip ->
                                            studioViewModel.exportClipMp4(activeProject, clip)
                                        },
                                        onMarkClipShared = { clipId ->
                                            studioViewModel.markClipShared(activeProject.id, clipId)
                                        },
                                        onClearExportState = { studioViewModel.clearExportState() },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    ProjectsDashboardScreen(
                                        projectsState = projectsState,
                                        onOpenProject = { id -> studioViewModel.selectProject(id) },
                                        onDeleteProject = { id -> studioViewModel.deleteProject(id) },
                                        onCreateNewClick = { activeTab = StudioTab.STUDIO },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            StudioTab.EXPLORE -> {
                                Column(modifier = Modifier.weight(1f)) {
                                    // Signed-in account bar pinned above Showcase
                                    LandingScreen(
                                        isSignedIn = true,
                                        isAuthLoading = false,
                                        authErrorMessage = null,
                                        onDismissAuthError = {},
                                        onSignInClick = {},
                                        onAnalyzeUrlRequest = { _ -> activeTab = StudioTab.STUDIO },
                                        onUploadVideoRequest = { activeTab = StudioTab.STUDIO },
                                        onOpenStudioClick = { activeTab = StudioTab.STUDIO },
                                        modifier = Modifier.weight(1f),
                                        bottomContentPadding = 16.dp
                                    )
                                    // Compact Account & Sign-Out footer strip
                                    GlassCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        cornerRadius = 14.dp,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = user.displayName ?: "Signed-In Creator",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextWhite,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = user.email ?: "Google Cloud Sync Active",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            SecondaryGlassButton(
                                                text = "Sign Out",
                                                onClick = onSignOut,
                                                testTag = "account_sign_out_button",
                                                icon = Icons.AutoMirrored.Filled.Logout
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

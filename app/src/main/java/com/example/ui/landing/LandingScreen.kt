package com.example.ui.landing

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropPortrait
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.YouTubeUrlValidator
import com.example.ui.components.AmbientDarkBackground
import com.example.ui.components.ClipGeniusLogo
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.SecondaryGlassButton
import com.example.ui.components.SectionEyebrowBadge
import com.example.ui.theme.BgPrimary
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandGradientHorizontal
import com.example.ui.theme.BrightBlueLight
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleLight
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextSubtle
import com.example.ui.theme.TextWhite
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LandingScreen(
    isSignedIn: Boolean,
    isAuthLoading: Boolean,
    authErrorMessage: String?,
    onDismissAuthError: () -> Unit,
    onSignInClick: () -> Unit,
    onAnalyzeUrlRequest: (String) -> Unit,
    onUploadVideoRequest: () -> Unit,
    onOpenStudioClick: () -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: androidx.compose.ui.unit.Dp = 32.dp
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var menuOpen by remember { mutableStateOf(false) }
    var youtubeInput by remember { mutableStateOf("") }
    var urlError by remember { mutableStateOf<String?>(null) }
    var infoDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun scrollToSection(section: String) {
        menuOpen = false
        val targetIndex = when (section) {
            "features" -> 3
            "how_it_works" -> 4
            "pricing" -> 6
            "faq" -> 7
            else -> 0
        }
        scope.launch {
            listState.animateScrollToItem(targetIndex)
        }
    }

    AmbientDarkBackground(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Premium Navigation Bar
            StickyTopNavBar(
                isSignedIn = isSignedIn,
                isAuthLoading = isAuthLoading,
                onNavigateSection = ::scrollToSection,
                onSignInClick = onSignInClick,
                onOpenStudioClick = onOpenStudioClick,
                onMenuToggle = { menuOpen = !menuOpen },
                menuOpen = menuOpen
            )

            // Mobile Drawer Dropdown
            if (menuOpen) {
                Surface(
                    color = BgSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "features" to "Features",
                            "how_it_works" to "How It Works",
                            "pricing" to "Pricing",
                            "faq" to "FAQ"
                        ).forEach { (key, title) ->
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { scrollToSection(key) }
                                    .padding(vertical = 10.dp)
                            )
                        }
                        HorizontalDivider(color = BorderSubtle)
                        Spacer(modifier = Modifier.height(4.dp))
                        if (isSignedIn) {
                            GradientPrimaryButton(
                                text = "Open Studio",
                                onClick = {
                                    menuOpen = false
                                    onOpenStudioClick()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "menu_open_studio_button"
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SecondaryGlassButton(
                                    text = "Sign In",
                                    onClick = {
                                        menuOpen = false
                                        onSignInClick()
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "menu_sign_in_button",
                                    enabled = !isAuthLoading
                                )
                                GradientPrimaryButton(
                                    text = "Get Started",
                                    onClick = {
                                        menuOpen = false
                                        onSignInClick()
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "menu_get_started_button",
                                    isLoading = isAuthLoading
                                )
                            }
                        }
                    }
                }
            }

            // Main scrollable landing canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 24.dp,
                        bottom = bottomContentPadding + 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(36.dp)
                ) {
                    // Index 0: Hero Section
                    item(key = "hero") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            SectionEyebrowBadge(text = "AI-POWERED VIDEO REPURPOSING")
                            Spacer(modifier = Modifier.height(18.dp))

                            // Display Headline with Electric Purple -> Bright Blue Gradient Highlight
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = TextWhite)) {
                                        append("Your Long Videos.\n")
                                    }
                                    withStyle(
                                        SpanStyle(
                                            brush = BrandGradientHorizontal,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    ) {
                                        append("15 Powerful Shorts.\n")
                                    }
                                    withStyle(SpanStyle(color = TextWhite)) {
                                        append("Zero Manual Editing.")
                                    }
                                },
                                style = MaterialTheme.typography.displayLarge,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "Let AI discover your video's most valuable moments and turn them into engaging short-form content in minutes.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )

                            if (!authErrorMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ErrorRose.copy(alpha = 0.14f))
                                        .border(1.dp, ErrorRose.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = authErrorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextWhite,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = onDismissAuthError) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Dismiss error",
                                            tint = TextWhite,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(22.dp))

                            // Main YouTube URL & Upload Input Card
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                highlighted = true,
                                cornerRadius = 22.dp,
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                OutlinedTextField(
                                    value = youtubeInput,
                                    onValueChange = {
                                        youtubeInput = it
                                        urlError = null
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("hero_youtube_url_input"),
                                    placeholder = {
                                        Text(
                                            text = "Paste your YouTube video link here...",
                                            color = TextSubtle,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Link,
                                            contentDescription = "YouTube link icon",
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
                                        unfocusedTextColor = TextWhite,
                                        cursorColor = ElectricPurpleLight
                                    )
                                )

                                if (urlError != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = urlError!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ErrorRose
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                GradientPrimaryButton(
                                    text = if (isSignedIn) "Analyze Video" else "Sign in with Google & Analyze",
                                    onClick = {
                                        val trimmed = youtubeInput.trim()
                                        if (trimmed.isNotEmpty()) {
                                            val result = YouTubeUrlValidator.validate(trimmed)
                                            if (!result.isValid) {
                                                urlError = result.errorMessage
                                                return@GradientPrimaryButton
                                            }
                                        }
                                        onAnalyzeUrlRequest(trimmed)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "hero_analyze_video_button",
                                    icon = Icons.Filled.AutoAwesome,
                                    isLoading = isAuthLoading
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                SecondaryGlassButton(
                                    text = "Upload Authorized Video",
                                    onClick = onUploadVideoRequest,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "hero_upload_video_button",
                                    icon = Icons.Filled.UploadFile,
                                    enabled = !isAuthLoading
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "Supports authorized video uploads and eligible video sources.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSubtle,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // 4 Trust Indicators
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Icons.Filled.AutoAwesome to "AI-Powered Analysis",
                                    Icons.Filled.PlayCircleOutline to "15 Smart Clips",
                                    Icons.Filled.ClosedCaption to "Auto Captions",
                                    Icons.Filled.CropPortrait to "Vertical 9:16 Export"
                                ).forEach { (icon, text) ->
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(BgSecondary)
                                            .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = BrightBlueLight,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = text,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Index 1: Hero Visual Product Demonstration
                    item(key = "hero_visual") {
                        HeroVisualShowcaseSection()
                    }

                    // Index 2: Social Proof Section
                    item(key = "social_proof") {
                        SocialProofSection()
                    }

                    // Index 3: Features Section
                    item(key = "features") {
                        FeaturesSection()
                    }

                    // Index 4: How It Works Section
                    item(key = "how_it_works") {
                        HowItWorksSection()
                    }

                    // Index 5: Product Preview Section
                    item(key = "product_preview") {
                        ProductPreviewSection(
                            onOpenStudioClick = {
                                if (isSignedIn) onOpenStudioClick() else onSignInClick()
                            }
                        )
                    }

                    // Index 6: Pricing Section
                    item(key = "pricing") {
                        PricingSection(
                            onSelectPlan = { planName ->
                                if (isSignedIn) {
                                    infoDialog = "ClipGenius $planName Plan" to
                                        "Your Google account is active in ClipGenius Studio. Pricing tiers are configurable for team and creator workspaces; contact support@clipgenius.ai for custom enterprise credit packs."
                                } else {
                                    onSignInClick()
                                }
                            }
                        )
                    }

                    // Index 7: FAQ Section
                    item(key = "faq") {
                        FaqSection()
                    }

                    // Index 8: Footer
                    item(key = "footer") {
                        FooterSection(
                            onNavigateSection = ::scrollToSection,
                            onOpenInfoDialog = { title, body -> infoDialog = title to body }
                        )
                    }
                }
            }
        }
    }

    infoDialog?.let { (title, message) ->
        AlertDialog(
            onDismissRequest = { infoDialog = null },
            containerColor = CardSurfaceElevated,
            titleContentColor = TextWhite,
            textContentColor = TextSecondary,
            title = { Text(title, style = MaterialTheme.typography.titleLarge) },
            text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { infoDialog = null }) {
                    Text("Got it", color = ElectricPurpleLight)
                }
            }
        )
    }
}

@Composable
private fun StickyTopNavBar(
    isSignedIn: Boolean,
    isAuthLoading: Boolean,
    onNavigateSection: (String) -> Unit,
    onSignInClick: () -> Unit,
    onOpenStudioClick: () -> Unit,
    onMenuToggle: () -> Unit,
    menuOpen: Boolean
) {
    Surface(
        color = BgPrimary.copy(alpha = 0.94f),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                val isWide = maxWidth >= 600.dp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ClipGeniusLogo(compact = !isWide)

                    if (isWide) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            listOf(
                                "features" to "Features",
                                "how_it_works" to "How It Works",
                                "pricing" to "Pricing",
                                "faq" to "FAQ"
                            ).forEach { (key, label) ->
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextMuted,
                                    modifier = Modifier
                                        .clickable { onNavigateSection(key) }
                                        .padding(vertical = 8.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isSignedIn) {
                                GradientPrimaryButton(
                                    text = "Studio",
                                    onClick = onOpenStudioClick,
                                    testTag = "nav_open_studio_button",
                                    minHeight = 42.dp
                                )
                            } else {
                                TextButton(
                                    onClick = onSignInClick,
                                    modifier = Modifier.testTag("nav_sign_in_button")
                                ) {
                                    Text("Sign In", color = TextWhite)
                                }
                                GradientPrimaryButton(
                                    text = "Get Started",
                                    onClick = onSignInClick,
                                    testTag = "nav_get_started_button",
                                    isLoading = isAuthLoading,
                                    minHeight = 42.dp
                                )
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isSignedIn) {
                                GradientPrimaryButton(
                                    text = "Studio",
                                    onClick = onOpenStudioClick,
                                    testTag = "nav_mobile_studio_button",
                                    minHeight = 40.dp
                                )
                            } else {
                                GradientPrimaryButton(
                                    text = "Sign In",
                                    onClick = onSignInClick,
                                    testTag = "nav_mobile_sign_in_button",
                                    isLoading = isAuthLoading,
                                    minHeight = 40.dp
                                )
                            }
                            IconButton(
                                onClick = onMenuToggle,
                                modifier = Modifier.testTag("nav_hamburger_button")
                            ) {
                                Icon(
                                    imageVector = if (menuOpen) Icons.Filled.Close else Icons.Filled.Menu,
                                    contentDescription = if (menuOpen) "Close navigation menu" else "Open navigation menu",
                                    tint = TextWhite
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = BorderSubtle.copy(alpha = 0.7f))
        }
    }
}

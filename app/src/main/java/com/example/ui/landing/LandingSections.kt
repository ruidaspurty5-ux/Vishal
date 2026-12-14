package com.example.ui.landing

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.CropPortrait
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ClipGeniusLogo
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.QualityScorePill
import com.example.ui.components.SecondaryGlassButton
import com.example.ui.components.SectionEyebrowBadge
import com.example.ui.theme.BgPrimary
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.BorderPurpleGlow
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandGradientDiagonal
import com.example.ui.theme.BrandGradientHorizontal
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.BrightBlueLight
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleLight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextSubtle
import com.example.ui.theme.TextWhite

private data class DemoClipPreview(
    val number: Int,
    val title: String,
    val timeRange: String,
    val score: Int,
    val category: String,
    val captionEn: String,
    val captionHi: String,
    val useAlternatePortrait: Boolean
)

private val demoPreviewClips = listOf(
    DemoClipPreview(1, "Why 90% of Shorts Fail in 2s", "02:14 - 02:58", 98, "HOOK",
        "The first two seconds decide your entire reach.",
        "पहले दो सेकंड तय करते हैं कि आपकी रील वायरल होगी या नहीं।", false),
    DemoClipPreview(2, "Building AI Products Without Hype", "06:40 - 07:26", 96, "INSIGHT",
        "Focus on workflow speed, not buzzwords.",
        "बज़वर्ड्स नहीं, असली वर्कफ़्लो स्पीड पर ध्यान दें।", true),
    DemoClipPreview(3, "From 1 Podcast to 15 Clips Daily", "11:05 - 11:48", 95, "TIP",
        "One great conversation fuels two weeks of Shorts.",
        "एक बेहतरीन पॉडकास्ट दो हफ्तों के शॉर्ट्स बना देता है।", false),
    DemoClipPreview(4, "The Storytelling Arc Secret", "16:22 - 17:10", 94, "STORY",
        "Never clip a sentence without its emotional payoff.",
        "बिना इमोशनल पेऑफ़ के कभी भी क्लिप मत काटें।", true),
    DemoClipPreview(5, "Hindi + English Audience Growth", "21:18 - 22:02", 93, "QUOTE",
        "Bilingual subtitles double retention across India.",
        "द्विभाषी सबटाइटल्स भारत में रिटेंशन को दोगुना कर देते हैं।", true),
    DemoClipPreview(6, "Vertical Framing Psychology", "25:45 - 26:29", 92, "TIP",
        "Keep speaker eye-line locked in the top third.",
        "स्पीकर की आई-लाइन हमेशा ऊपरी हिस्से में रखें।", false),
    DemoClipPreview(7, "Founder Burnout vs Leverage", "30:12 - 30:55", 91, "DEBATE",
        "Smart creators automate repetitive timeline scrubbing.",
        "स्मार्ट क्रिएटर्स बार-बार एडिटिंग को ऑटोमेट करते हैं।", false),
    DemoClipPreview(8, "Retention Spikes at 18 Seconds", "34:08 - 34:50", 90, "INSIGHT",
        "Pattern interrupts keep viewers watching till the end.",
        "पैटर्न इंटरप्ट दर्शकों को अंत तक जोड़े रखता है।", true),
    DemoClipPreview(9, "Studio Lighting on a Budget", "38:51 - 39:33", 89, "TIP",
        "A single rim light separates you from dark backgrounds.",
        "सिर्फ एक रिम लाइट आपको बैकग्राउंड से अलग दिखाती है।", false),
    DemoClipPreview(10, "What Algorithms Actually Reward", "42:15 - 43:01", 89, "INSIGHT",
        "Completion rate beats clickbait every single week.",
        "क्लिकबेट से ज्यादा वॉच-टाइम मायने रखता है।", true),
    DemoClipPreview(11, "Editing Speed = Publishing Consistency", "46:02 - 46:44", 88, "QUOTE",
        "Consistency becomes effortless when editing takes minutes.",
        "जब एडिटिंग मिनटों में हो, तो नियमित रहना आसान है।", false),
    DemoClipPreview(12, "Picking Questions That Spark Debate", "50:30 - 51:18", 88, "DEBATE",
        "Polarizing clarity drives comments and shares.",
        "स्पष्ट और सटीक विचार कमेंट्स और शेयर बढ़ाते हैं।", true),
    DemoClipPreview(13, "Audio Clarity Over 8K Cameras", "54:14 - 54:55", 87, "TIP",
        "Viewers forgive soft video, never muddy audio.",
        "दर्शक औसत वीडियो देख लेंगे, पर खराब ऑडियो नहीं।", false),
    DemoClipPreview(14, "Repurposing Webinars & Keynotes", "58:09 - 58:52", 86, "STORY",
        "Your best product demos already live in recorded talks.",
        "आपके सबसे बेहतरीन डेमो पहले से रिकॉर्डेड टॉक्स में हैं।", true),
    DemoClipPreview(15, "The Future of AI Creator Studios", "62:20 - 63:05", 86, "HOOK",
        "Creators direct the story; AI handles the heavy lifting.",
        "क्रिएटर्स कहानी संभालते हैं, और AI बाकी सारा काम।", false)
)

@Composable
fun HeroVisualShowcaseSection(
    modifier: Modifier = Modifier
) {
    var selectedClipIdx by remember { mutableIntStateOf(0) }
    var showHindiCaption by remember { mutableStateOf(false) }
    val activeClip = demoPreviewClips[selectedClipIdx]

    val infiniteTransition = rememberInfiniteTransition(label = "ai_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse_alpha"
    )

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        highlighted = true,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        // Top status bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .alpha(pulseAlpha)
                        .clip(CircleShape)
                        .background(ElectricPurpleLight)
                )
                Text(
                    text = "AI Analyzing Video",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextWhite,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(BgSecondary)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "INTERFACE PREVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    fontSize = 10.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Long-form original video preview with timeline overlay
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_demo_podcast_1797233485061),
                contentDescription = "Sample long-form studio podcast video interface preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.80f)
                            )
                        )
                    )
            )
            // Top source tag
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = ElectricPurpleLight,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Original Long Video • 01:04:18",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextWhite
                )
            }

            // Highlighted 15-moment timeline bar at bottom
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "15 Highlighted Moments Detected",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricPurpleLight
                    )
                    Text(
                        text = activeClip.timeRange,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextWhite
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    demoPreviewClips.forEachIndexed { idx, _ ->
                        val isSelected = idx == selectedClipIdx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (isSelected) BrandGradientHorizontal
                                    else Brush.horizontalGradient(
                                        listOf(
                                            ElectricPurple.copy(alpha = 0.55f),
                                            BrightBlue.copy(alpha = 0.55f)
                                        )
                                    )
                                )
                                .clickable { selectedClipIdx = idx }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Vertical 9:16 Short preview + clip metadata side-by-side
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // 9:16 Vertical Short frame
            Box(
                modifier = Modifier
                    .width(128.dp)
                    .aspectRatio(9f / 16f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, BorderPurpleGlow, RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(
                        id = if (activeClip.useAlternatePortrait)
                            R.drawable.img_demo_short_2_1797233482031
                        else
                            R.drawable.img_demo_short_1_1797233486644
                    ),
                    contentDescription = "Vertical 9:16 Short preview frame",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.2f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.85f)
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.7f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "9:16",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextWhite,
                        fontSize = 10.sp
                    )
                }
                // Live subtitle overlay preview
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.78f))
                        .border(0.75.dp, ElectricPurple.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (showHindiCaption) activeClip.captionHi else activeClip.captionEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextWhite,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Selected clip details & subtitle toggle
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CLIP #${activeClip.number} / 15",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricPurpleLight,
                        fontWeight = FontWeight.Bold
                    )
                    QualityScorePill(score = activeClip.score)
                }

                Text(
                    text = activeClip.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "Smart 9:16 active speaker crop + synchronized subtitles ready for preview.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )

                // Interactive Subtitle Language Switcher
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(BgSecondary)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(false to "English", true to "हिंदी").forEach { (isHi, label) ->
                        val active = showHindiCaption == isHi
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (active) ElectricPurple.copy(alpha = 0.28f)
                                    else Color.Transparent
                                )
                                .clickable { showHindiCaption = isHi }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) TextWhite else TextMuted,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Scrollable 15 Clip Cards strip
        Text(
            text = "ALL 15 SAMPLE CLIP CARDS (TAP TO PREVIEW)",
            style = MaterialTheme.typography.labelSmall,
            color = TextSubtle
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            demoPreviewClips.forEachIndexed { idx, clip ->
                val selected = idx == selectedClipIdx
                Column(
                    modifier = Modifier
                        .width(142.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) CardSurfaceElevated else BgSecondary)
                        .border(
                            width = if (selected) 1.25.dp else 1.dp,
                            color = if (selected) ElectricPurple else BorderSubtle,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { selectedClipIdx = idx }
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${clip.number}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricPurpleLight,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${clip.score}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = SuccessGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = clip.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = clip.timeRange,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSubtle,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SocialProofSection(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Built for the Next Generation of Video Creators",
            style = MaterialTheme.typography.headlineSmall,
            color = TextWhite,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        val indicators = listOf(
            Icons.Filled.AutoAwesome to "Intelligent Moment Detection",
            Icons.Filled.Psychology to "Context-Aware AI",
            Icons.Filled.ClosedCaption to "Automatic Subtitles",
            Icons.Filled.CropPortrait to "Smart Vertical Cropping"
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            indicators.forEach { (icon, label) ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardSurface)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = ElectricPurpleLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

private data class FeatureSpec(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val accent: Color
)

@Composable
fun FeaturesSection(modifier: Modifier = Modifier) {
    val features = remember {
        listOf(
            FeatureSpec(
                Icons.Filled.ContentCut,
                "AI Smart Clipping",
                "Automatically identifies meaningful moments from long videos without manual timeline scrubbing.",
                ElectricPurple
            ),
            FeatureSpec(
                Icons.Filled.Star,
                "15 Best Moments",
                "Finds 15 distinct and valuable moments instead of random cuts, ranked by hook and clarity.",
                BrightBlue
            ),
            FeatureSpec(
                Icons.Filled.Subtitles,
                "AI Captions",
                "Generate synchronized Hindi and English subtitles styled for instant mobile retention.",
                ElectricPurpleLight
            ),
            FeatureSpec(
                Icons.Filled.CropPortrait,
                "Smart Reframing",
                "Automatically adapts widescreen videos to vertical 9:16 format for Shorts and Reels.",
                BrightBlueLight
            ),
            FeatureSpec(
                Icons.Filled.Psychology,
                "Context Understanding",
                "Understands conversations and storytelling arcs before selecting complete, coherent clips.",
                ElectricPurple
            ),
            FeatureSpec(
                Icons.Filled.Download,
                "One-Click Export",
                "Preview, edit timestamps and captions, and download your clips straight to your device.",
                BrightBlue
            )
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        SectionEyebrowBadge(text = "CAPABILITIES", showPulseDot = false)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Everything You Need to Create Better Shorts",
            style = MaterialTheme.typography.headlineLarge,
            color = TextWhite
        )
        Spacer(modifier = Modifier.height(20.dp))

        features.forEach { feature ->
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(feature.accent.copy(alpha = 0.16f))
                            .border(1.dp, feature.accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = feature.icon,
                            contentDescription = null,
                            tint = feature.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = feature.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = feature.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HowItWorksSection(modifier: Modifier = Modifier) {
    val steps = remember {
        listOf(
            Triple("01", "Paste Your Video", "Enter an eligible YouTube link or upload authorized video media from your device."),
            Triple("02", "AI Analyzes Everything", "AI inspects visual frames, narrative beats, and conversations across the entire video."),
            Triple("03", "Discover 15 Best Moments", "AI selects and scores the 15 strongest standalone moments with bilingual captions."),
            Triple("04", "Download Your Shorts", "Preview in 9:16, customize trims and subtitles, and export ready-to-publish clips.")
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        SectionEyebrowBadge(text = "WORKFLOW", showPulseDot = false)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "From Raw Recording to 15 Shorts in Four Steps",
            style = MaterialTheme.typography.headlineLarge,
            color = TextWhite
        )
        Spacer(modifier = Modifier.height(20.dp))

        steps.forEachIndexed { index, (num, title, desc) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BrandGradientDiagonal),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = num,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (index < steps.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(42.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(ElectricPurple, BrightBlue.copy(alpha = 0.25f))
                                    )
                                )
                        )
                    }
                }
                GlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (index < steps.lastIndex) 12.dp else 0.dp),
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextWhite
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
fun ProductPreviewSection(
    onOpenStudioClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SectionEyebrowBadge(text = "EDITING SUITE", showPulseDot = false)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Built Like Professional Editing Software",
            style = MaterialTheme.typography.headlineLarge,
            color = TextWhite
        )
        Spacer(modifier = Modifier.height(16.dp))

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            highlighted = false,
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Founder Keynote — Q4 Product Vision",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Sample Dashboard Layout • 15 Clips Selected",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                QualityScorePill(score = 95)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quality metrics row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Hook" to "98", "Clarity" to "95", "Pacing" to "93").forEach { (label, value) ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BgSecondary)
                            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$value/100",
                            style = MaterialTheme.typography.titleMedium,
                            color = ElectricPurpleLight,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Subtitle & Export settings bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BgSecondary)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        tint = BrightBlueLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Subtitle Engine: EN + हिंदी",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextWhite
                        )
                        Text(
                            text = "Export: Vertical 9:16 • MP4 + SRT",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Launch Studio",
                    tint = ElectricPurpleLight,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            GradientPrimaryButton(
                text = "Launch ClipGenius Studio",
                onClick = onOpenStudioClick,
                modifier = Modifier.fillMaxWidth(),
                testTag = "preview_launch_studio_button",
                icon = Icons.Filled.AutoAwesome
            )
        }
    }
}

private data class PricingPlan(
    val name: String,
    val badge: String?,
    val monthlyLabel: String,
    val annualLabel: String,
    val tagline: String,
    val highlighted: Boolean,
    val features: List<String>
)

@Composable
fun PricingSection(
    onSelectPlan: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var annualBilling by remember { mutableStateOf(true) }

    val plans = remember {
        listOf(
            PricingPlan(
                name = "FREE",
                badge = null,
                monthlyLabel = "Starter Tier",
                annualLabel = "Starter Tier",
                tagline = "Explore AI video clipping on eligible videos.",
                highlighted = false,
                features = listOf(
                    "Limited video processing credits",
                    "15 clips per eligible video",
                    "Basic subtitles (EN & Hindi)",
                    "Standard exports"
                )
            ),
            PricingPlan(
                name = "PRO",
                badge = "RECOMMENDED",
                monthlyLabel = "Creator Pro",
                annualLabel = "Creator Pro • Annual",
                tagline = "Built for solo creators and weekly podcasters.",
                highlighted = true,
                features = listOf(
                    "Higher processing credits",
                    "HD vertical 9:16 exports",
                    "Advanced Hindi & English subtitles",
                    "Faster AI processing queue",
                    "More timeline & style editing controls"
                )
            ),
            PricingPlan(
                name = "PREMIUM",
                badge = "TEAMS",
                monthlyLabel = "Studio Scale",
                annualLabel = "Studio Scale • Annual",
                tagline = "High-volume agencies and multi-channel networks.",
                highlighted = false,
                features = listOf(
                    "Higher usage limits",
                    "Batch video processing",
                    "Advanced editing suite",
                    "Priority AI processing",
                    "Premium export presets"
                )
            )
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        SectionEyebrowBadge(text = "PRICING", showPulseDot = false)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Simple Plans. Powerful Results.",
            style = MaterialTheme.typography.headlineLarge,
            color = TextWhite
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Configurable workspace tiers designed to scale with your publishing schedule.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Billing mode selector
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(BgSecondary)
                .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(false to "Monthly", true to "Annual").forEach { (isAnnual, label) ->
                val selected = annualBilling == isAnnual
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selected) ElectricPurple.copy(alpha = 0.25f) else Color.Transparent)
                        .clickable { annualBilling = isAnnual }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) TextWhite else TextMuted,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        plans.forEach { plan ->
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                highlighted = plan.highlighted,
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = plan.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextWhite,
                        fontWeight = FontWeight.Bold
                    )
                    if (plan.badge != null) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (plan.highlighted) BrandGradientHorizontal
                                    else Brush.horizontalGradient(listOf(CardSurfaceElevated, CardSurfaceElevated))
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = plan.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (annualBilling) plan.annualLabel else plan.monthlyLabel,
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (plan.highlighted) ElectricPurpleLight else TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = plan.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = BorderSubtle)
                Spacer(modifier = Modifier.height(14.dp))

                plan.features.forEach { feat ->
                    Row(
                        modifier = Modifier.padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = if (plan.highlighted) ElectricPurpleLight else BrightBlueLight,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = feat,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                if (plan.highlighted) {
                    GradientPrimaryButton(
                        text = "Get Started with ${plan.name}",
                        onClick = { onSelectPlan(plan.name) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pricing_plan_${plan.name.lowercase()}"
                    )
                } else {
                    SecondaryGlassButton(
                        text = "Choose ${plan.name}",
                        onClick = { onSelectPlan(plan.name) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pricing_plan_${plan.name.lowercase()}"
                    )
                }
            }
        }
    }
}

@Composable
fun FaqSection(modifier: Modifier = Modifier) {
    val faqs = remember {
        listOf(
            "How does ClipGenius AI work?" to
                "Paste an eligible YouTube link or upload an authorized video file. ClipGenius AI inspects your video frames and narrative flow, identifies the 15 highest-impact moments, writes synchronized Hindi and English subtitles, and prepares vertical 9:16 previews.",
            "Can I generate 15 clips from one video?" to
                "Yes. Every analysis targets 15 distinct, non-overlapping moments ranked by hook strength, clarity, and pacing so you get a full content calendar from one long video.",
            "Does it support Hindi?" to
                "Yes! ClipGenius AI generates synchronized English and Devanagari Hindi (हिंदी) subtitles for every clip, and lets you preview or export English, Hindi, or dual-language captions.",
            "Can I download MP4 files?" to
                "Yes, for authorized local video files uploaded from your device, ClipGenius AI trims and exports real MP4 files directly to your Movies/ClipGeniusAI folder alongside SRT subtitle packages.",
            "Does it work with long videos?" to
                "Yes. ClipGenius AI is designed for podcasts, interviews, lectures, webinars, and creator videos ranging from short talks up to multi-hour recordings.",
            "Is there a free plan?" to
                "Yes, the FREE tier lets you explore 15-clip AI moment discovery, bilingual captions, and standard exports right away after signing in with Google.",
            "Can I edit generated clips?" to
                "Every generated clip can be edited inside the Studio: adjust the title, opening hook, start and end timestamps, English and Hindi caption text, and subtitle visual preset.",
            "What video permissions are required?" to
                "ClipGenius AI uses the zero-permission Android Photo Picker for authorized local video selection and respects platform rights—we never bypass YouTube restrictions or download restricted streams."
        )
    }

    var expandedIndex by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxWidth()) {
        SectionEyebrowBadge(text = "FAQ", showPulseDot = false)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Frequently Asked Questions",
            style = MaterialTheme.typography.headlineLarge,
            color = TextWhite
        )
        Spacer(modifier = Modifier.height(18.dp))

        faqs.forEachIndexed { idx, (question, answer) ->
            val isExpanded = expandedIndex == idx
            val chevronRotation by animateFloatAsState(
                targetValue = if (isExpanded) 180f else 0f,
                label = "faq_chevron_$idx"
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardSurface)
                    .border(
                        width = 1.dp,
                        color = if (isExpanded) BorderPurpleGlow else BorderSubtle,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { expandedIndex = if (isExpanded) -1 else idx }
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = question,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextWhite,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse answer" else "Expand answer",
                        tint = if (isExpanded) ElectricPurpleLight else TextMuted,
                        modifier = Modifier
                            .size(22.dp)
                            .rotate(chevronRotation)
                    )
                }
                AnimatedVisibility(visible = isExpanded) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = BorderSubtle)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = answer,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FooterSection(
    onNavigateSection: (String) -> Unit,
    onOpenInfoDialog: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(BgSecondary)
            .border(1.dp, BorderSubtle, RoundedCornerShape(22.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ClipGeniusLogo()
        Text(
            text = "One Long Video. 15 Powerful Clips.",
            style = MaterialTheme.typography.titleMedium,
            color = ElectricPurpleLight
        )
        Text(
            text = "Turn your long-form videos into 15 engaging short videos using AI. Automatically discover important moments, generate captions, and create ready-to-publish Shorts.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )

        HorizontalDivider(color = BorderSubtle)

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FooterLink("Features") { onNavigateSection("features") }
            FooterLink("How It Works") { onNavigateSection("how_it_works") }
            FooterLink("Pricing") { onNavigateSection("pricing") }
            FooterLink("FAQ") { onNavigateSection("faq") }
            FooterLink("Contact") {
                onOpenInfoDialog(
                    "Contact ClipGenius AI",
                    "Need enterprise credits, team onboarding, or creator support? Reach our studio engineering team at support@clipgenius.ai."
                )
            }
            FooterLink("Privacy Policy") {
                onOpenInfoDialog(
                    "Privacy Policy",
                    "ClipGenius AI isolates all saved projects and clips strictly to your authenticated Google account in Cloud Firestore. Authorized local videos remain on your device and only sampled frames are sent securely via Firebase AI Logic for clip analysis."
                )
            }
            FooterLink("Terms of Service") {
                onOpenInfoDialog(
                    "Terms of Service",
                    "Users must hold rights or authorization to process submitted videos. ClipGenius AI respects YouTube platform terms and does not bypass DRM or download restricted third-party media."
                )
            }
        }

        HorizontalDivider(color = BorderSubtle)

        Text(
            text = "© 2026 ClipGenius AI. All rights reserved.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSubtle
        )
    }
}

@Composable
private fun FooterLink(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    )
}

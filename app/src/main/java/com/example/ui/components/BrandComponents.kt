package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BgPrimary
import com.example.ui.theme.BorderPurpleGlow
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandGradientDiagonal
import com.example.ui.theme.BrandGradientHorizontal
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleLight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.WarningAmber

@Composable
fun AmbientDarkBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .background(BgPrimary)
            .drawBehind {
                // Subtle top-left electric purple atmospheric light
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ElectricPurple.copy(alpha = 0.16f),
                            ElectricPurple.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.18f, size.height * 0.06f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.18f, size.height * 0.06f)
                )
                // Subtle top-right bright blue atmospheric light
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            BrightBlue.copy(alpha = 0.12f),
                            BrightBlue.copy(alpha = 0.03f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.14f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.88f, size.height * 0.14f)
                )
            }
    ) {
        content()
    }
}

@Composable
fun ClipGeniusLogo(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 32.dp else 36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(BrandGradientDiagonal)
                .padding(1.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Color(0xFF101324)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(if (compact) 20.dp else 22.dp)) {
                val w = size.width
                val h = size.height
                // Film frame border
                drawRoundRect(
                    brush = BrandGradientDiagonal,
                    topLeft = Offset(w * 0.08f, h * 0.12f),
                    size = Size(w * 0.84f, h * 0.76f),
                    cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
                    style = Stroke(width = w * 0.1f)
                )
                // Play triangle
                val playPath = Path().apply {
                    moveTo(w * 0.40f, h * 0.30f)
                    lineTo(w * 0.72f, h * 0.50f)
                    lineTo(w * 0.40f, h * 0.70f)
                    close()
                }
                drawPath(path = playPath, brush = BrandGradientHorizontal)
                // Subtle AI spark dot top-right
                drawCircle(
                    color = Color.White,
                    radius = w * 0.07f,
                    center = Offset(w * 0.85f, h * 0.16f)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "ClipGenius",
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                color = TextWhite,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(5.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(ElectricPurple.copy(alpha = 0.22f))
                    .border(0.75.dp, ElectricPurple.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "AI",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricPurpleLight,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun GradientPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "gradient_primary_button",
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    minHeight: Dp = 50.dp
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .testTag(testTag)
            .heightIn(min = minHeight)
            .clip(shape)
            .background(
                brush = if (enabled) BrandGradientHorizontal else Brush.horizontalGradient(
                    listOf(CardSurfaceElevated, CardSurfaceElevated)
                )
            )
            .border(
                width = 1.dp,
                color = if (enabled) Color.White.copy(alpha = 0.18f) else BorderSubtle,
                shape = shape
            )
            .clickable(enabled = enabled && !isLoading, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = TextWhite,
                strokeWidth = 2.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) TextWhite else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (enabled) TextWhite else TextMuted,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun SecondaryGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "secondary_glass_button",
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .testTag(testTag)
            .heightIn(min = 50.dp)
            .clip(shape)
            .background(CardSurfaceElevated.copy(alpha = 0.72f))
            .border(1.dp, BorderSubtle, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ElectricPurpleLight,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) TextWhite else TextMuted
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier,
        shape = shape,
        color = CardSurface,
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            brush = if (highlighted) BrandGradientDiagonal else Brush.linearGradient(
                listOf(BorderSubtle, BorderSubtle.copy(alpha = 0.55f))
            )
        ),
        shadowElevation = if (highlighted) 12.dp else 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (highlighted) {
                        Brush.verticalGradient(
                            listOf(ElectricPurple.copy(alpha = 0.08f), CardSurface)
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.02f), Color.Transparent)
                        )
                    }
                )
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun SectionEyebrowBadge(
    text: String,
    modifier: Modifier = Modifier,
    showPulseDot: Boolean = true
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(ElectricPurple.copy(alpha = 0.14f))
            .border(1.dp, BorderPurpleGlow, CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showPulseDot) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(ElectricPurpleLight)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = ElectricPurpleLight,
            letterSpacing = 1.1.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun QualityScorePill(
    score: Int,
    modifier: Modifier = Modifier
) {
    val accent = when {
        score >= 92 -> SuccessGreen
        score >= 82 -> ElectricPurpleLight
        else -> WarningAmber
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(0.75.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "$score",
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "/100",
            style = MaterialTheme.typography.labelSmall,
            color = accent.copy(alpha = 0.78f),
            fontSize = 10.sp
        )
    }
}

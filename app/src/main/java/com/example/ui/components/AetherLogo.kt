package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.aetherai.ultimate.R

val AetherBrandGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF0055FF),
        Color(0xFF00A8FF),
        Color(0xFF29E5FF)
    )
)

val AetherBrandSoftGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF0055FF).copy(alpha = 0.16f),
        Color(0xFF00A8FF).copy(alpha = 0.16f),
        Color(0xFF29E5FF).copy(alpha = 0.16f)
    )
)

/**
 * Primary Aether AI logo mark using the official brand icon asset.
 */
@Composable
fun AetherLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    shape: Shape = RoundedCornerShape(size * 0.28f),
    showBorder: Boolean = true
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color(0xFF040814))
            .then(
                if (showBorder) {
                    Modifier.border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF29E5FF).copy(alpha = 0.45f),
                                Color(0xFF0055FF).copy(alpha = 0.25f)
                            )
                        ),
                        shape = shape
                    )
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_aether_logo),
            contentDescription = "Aether AI Logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size)
        )
    }
}

/**
 * Circular avatar badge for Aether AI assistant responses and headers.
 */
@Composable
fun AetherAvatarBadge(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    AetherLogoMark(
        modifier = modifier,
        size = size,
        shape = CircleShape,
        showBorder = true
    )
}

/**
 * Styled "Aether AI" wordmark matching the official logo typography ("Aether" in clean bold + "AI" in electric cyan-blue gradient).
 */
@Composable
fun AetherWordmark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 20.sp,
    style: TextStyle = MaterialTheme.typography.titleLarge,
    primaryTextColor: Color = MaterialTheme.colorScheme.onSurface,
    suffix: String? = null
) {
    Text(
        text = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    color = primaryTextColor,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = fontSize
                )
            ) {
                append("Aether ")
            }
            withStyle(
                SpanStyle(
                    brush = AetherBrandGradient,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = fontSize
                )
            ) {
                append("AI")
            }
            if (!suffix.isNullOrBlank()) {
                withStyle(
                    SpanStyle(
                        color = primaryTextColor.copy(alpha = 0.78f),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = fontSize * 0.85f
                    )
                ) {
                    append(" $suffix")
                }
            }
        },
        style = style,
        modifier = modifier
    )
}

/**
 * Combined horizontal Aether AI logo + wordmark for headers, navigation bars, and top app bars.
 */
@Composable
fun AetherBrandHeader(
    modifier: Modifier = Modifier,
    logoSize: Dp = 28.dp,
    fontSize: TextUnit = 19.sp,
    suffix: String? = null
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        AetherLogoMark(size = logoSize)
        Spacer(modifier = Modifier.width(10.dp))
        AetherWordmark(fontSize = fontSize, suffix = suffix)
    }
}

/**
 * Vertical Aether AI brand hero for splash screen, welcome screens, and onboarding.
 */
@Composable
fun AetherBrandHero(
    modifier: Modifier = Modifier,
    logoSize: Dp = 84.dp,
    fontSize: TextUnit = 28.sp,
    subtitle: String? = null
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AetherLogoMark(
            size = logoSize,
            shape = RoundedCornerShape(logoSize * 0.26f),
            showBorder = true
        )
        Spacer(modifier = Modifier.height(14.dp))
        AetherWordmark(fontSize = fontSize)
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

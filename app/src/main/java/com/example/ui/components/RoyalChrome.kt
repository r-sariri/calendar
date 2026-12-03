package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.MahnegarThemes
import com.example.ui.theme.displayFontFamilyFor

/**
 * Semi-translucent themed veil used on secondary screens (Converter, Occasions,
 * Widget Preview, Background Picker) over the persistent root background so
 * navigating away and back never reloads or flashes the wallpaper.
 */
@Composable
fun ThemedScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val theme = LocalMahnegarTheme.current
    val topShade = MahnegarThemes.compositeOver(theme.accent.copy(alpha = 0.42f), theme.backdropColor).copy(alpha = 0.84f)
    val midShade = theme.backdropColor.copy(alpha = 0.80f)
    val bottomShade = MahnegarThemes.compositeOver(theme.textPrimary.copy(alpha = 0.25f), theme.backdropColor).copy(alpha = 0.86f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(topShade, midShade, bottomShade)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(theme.titleGlow.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.12f),
                    radius = size.width * 0.40f
                ),
                center = Offset(size.width * 0.18f, size.height * 0.12f),
                radius = size.width * 0.40f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(theme.accent.copy(alpha = 0.20f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.80f),
                    radius = size.width * 0.42f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.80f),
                radius = size.width * 0.42f
            )
        }
        content()
    }
}

fun com.example.ui.theme.MahnegarThemeTokens.backdropTextColor(): Color =
    if (MahnegarThemes.contrastRatio(Color.White, backdropColor) >= 3.2f) Color.White else textPrimary

/**
 * Top bar styled with active theme tokens, clean frosted back button, and readable title.
 */
@Composable
fun RoyalTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    backContentDescription: String,
    trailing: @Composable (() -> Unit)? = null
) {
    val theme = LocalMahnegarTheme.current
    val titleReadable = theme.backdropTextColor()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(44.dp)
                .shadow(4.dp, CircleShape, ambientColor = theme.shadowColor)
                .clip(CircleShape)
                .background(theme.gearBg)
                .border(1.4.dp, theme.panelBorder, CircleShape)
                .clickable(onClick = onBack)
                .testTag("back_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = backContentDescription,
                tint = theme.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontFamily = displayFontFamilyFor(LocalAppLanguage.current),
                fontWeight = FontWeight.SemiBold,
                fontSize = 21.sp,
                color = titleReadable,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = titleReadable.copy(alpha = 0.90f),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }

        if (trailing != null) {
            trailing()
        } else {
            Spacer(modifier = Modifier.size(44.dp))
        }
    }
}

/**
 * Clean themed surface card with thin accent border and soft shadow.
 */
@Composable
fun ThemedCard(
    modifier: Modifier = Modifier,
    showAccentDivider: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalMahnegarTheme.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = theme.shadowColor,
                spotColor = theme.shadowColor
            )
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(theme.cardBg, theme.surfaceSoft)
                )
            )
            .border(
                width = 1.4.dp,
                color = theme.panelBorder,
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            content()
            if (showAccentDivider) {
                Spacer(modifier = Modifier.height(10.dp))
                ThemedAccentDivider(modifier = Modifier.fillMaxWidth(0.55f))
            }
        }
    }
}

@Composable
fun RoyalPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = true,
    testTag: String? = null
) {
    val theme = LocalMahnegarTheme.current
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(theme.buttonBg, theme.accent))
    } else {
        Brush.horizontalGradient(listOf(theme.cardBg, theme.surfaceSoft))
    }
    val textColor = if (selected) theme.buttonText else theme.textPrimary
    val borderColor = if (selected) theme.accent else theme.panelBorder

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .shadow(if (selected) 4.dp else 1.dp, RoundedCornerShape(22.dp), ambientColor = theme.shadowColor)
            .clip(RoundedCornerShape(22.dp))
            .background(bgBrush)
            .border(1.2.dp, borderColor, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            ),
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun ThemedAccentDivider(
    modifier: Modifier = Modifier,
    color: Color = LocalMahnegarTheme.current.panelBorder
) {
    Canvas(modifier = modifier.height(10.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        drawLine(
            color = color,
            start = Offset(0f, cy),
            end = Offset(cx - 10f, cy),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(cx + 10f, cy),
            end = Offset(size.width, cy),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
        drawDiamond(Offset(cx, cy), 4.5f, color)
    }
}

fun DrawScope.drawDiamond(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.85f, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.85f, center.y)
        close()
    }
    drawPath(path, color = color)
}

fun DrawScope.drawHeartOutline(
    center: Offset,
    sizePx: Float,
    color: Color,
    strokeWidth: Float = 2.2f,
    filled: Boolean = false
) {
    val w = sizePx
    val h = sizePx * 0.92f
    val topY = center.y - h * 0.35f
    val bottomY = center.y + h * 0.55f
    val path = Path().apply {
        moveTo(center.x, bottomY)
        cubicTo(
            center.x - w * 0.95f, center.y + h * 0.08f,
            center.x - w * 0.80f, topY - h * 0.42f,
            center.x, topY + h * 0.16f
        )
        cubicTo(
            center.x + w * 0.80f, topY - h * 0.42f,
            center.x + w * 0.95f, center.y + h * 0.08f,
            center.x, bottomY
        )
        close()
    }
    if (filled) {
        drawPath(path, color = color)
    } else {
        drawPath(path, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

fun DrawScope.drawFourPointSparkle(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.22f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path, color = color)
}

package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.calendar.AppLanguage
import com.example.i18n.AppStrings

val LocalTextScale = staticCompositionLocalOf { 1.0f }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.PERSIAN }
val LocalAppStrings = staticCompositionLocalOf { AppStrings.PERSIAN }

private val MahnegarShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)
)

@Composable
fun BanooRoyalTheme(
    themeTokens: MahnegarThemeTokens = MahnegarThemes.defaultTheme,
    textScale: Float = 1.0f,
    reduceMotion: Boolean = false,
    language: AppLanguage = AppLanguage.PERSIAN,
    content: @Composable () -> Unit
) {
    val animDuration = if (reduceMotion) 0 else 320
    val animAccent by animateColorAsState(themeTokens.accent, tween(animDuration), label = "theme_accent")
    val animTextPrimary by animateColorAsState(themeTokens.textPrimary, tween(animDuration), label = "theme_text")
    val animTextMuted by animateColorAsState(themeTokens.textMuted, tween(animDuration), label = "theme_muted")
    val animPanelBg by animateColorAsState(themeTokens.panelBg, tween(animDuration), label = "theme_panel")
    val animCardBg by animateColorAsState(themeTokens.cardBg, tween(animDuration), label = "theme_card")
    val animDrawerBg by animateColorAsState(themeTokens.drawerBg, tween(animDuration), label = "theme_drawer")
    val animBorder by animateColorAsState(themeTokens.panelBorder, tween(animDuration), label = "theme_border")
    val animBackdrop by animateColorAsState(themeTokens.backdropColor, tween(animDuration), label = "theme_backdrop")
    val animHoliday by animateColorAsState(themeTokens.holiday, tween(animDuration), label = "theme_holiday")

    val animatedTokens = themeTokens.copy(
        accent = animAccent,
        textPrimary = animTextPrimary,
        textMuted = animTextMuted,
        panelBg = animPanelBg,
        cardBg = animCardBg,
        drawerBg = animDrawerBg,
        panelBorder = animBorder,
        backdropColor = animBackdrop,
        holiday = animHoliday,
        weekdayColor = animTextPrimary,
        fridayColor = animHoliday
    )

    val colorScheme = lightColorScheme(
        primary = animatedTokens.accent,
        onPrimary = animatedTokens.buttonText,
        primaryContainer = animatedTokens.surfaceSoft,
        onPrimaryContainer = animatedTokens.textPrimary,
        secondary = animatedTokens.todayRing,
        onSecondary = animatedTokens.buttonText,
        secondaryContainer = animatedTokens.accentSoft,
        onSecondaryContainer = animatedTokens.textPrimary,
        tertiary = animatedTokens.goldHighlight,
        onTertiary = animatedTokens.textPrimary,
        tertiaryContainer = animatedTokens.holidaySoft,
        onTertiaryContainer = animatedTokens.holiday,
        background = animatedTokens.drawerBg,
        onBackground = animatedTokens.textPrimary,
        surface = animatedTokens.cardBg.copy(alpha = 1f),
        onSurface = animatedTokens.textPrimary,
        surfaceVariant = animatedTokens.surfaceSoft,
        onSurfaceVariant = animatedTokens.textMuted,
        outline = animatedTokens.panelBorder,
        error = animatedTokens.holiday,
        onError = Color.White
    )

    CompositionLocalProvider(
        LocalMahnegarTheme provides animatedTokens,
        LocalTextScale provides textScale,
        LocalAppLanguage provides language,
        LocalAppStrings provides AppStrings.forLanguage(language)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildMahnegarTypography(textScale, language),
            shapes = MahnegarShapes,
            content = content
        )
    }
}

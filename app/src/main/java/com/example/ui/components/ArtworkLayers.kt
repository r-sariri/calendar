package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppConstants
import com.example.calendar.AppLanguage
import com.example.ui.theme.LocalMahnegarTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

private data class SparkleSpec(
    val nx: Float,
    val ny: Float,
    val maxRadiusDp: Float,
    val phase: Float
)

private data class BackgroundFrame(
    val themeId: String,
    val bitmap: ImageBitmap?
)

/**
 * Root-level persistent full-bleed background layer mounted once behind the entire app
 * (never unmounts when navigating to sub-screens or opening the settings drawer).
 * Uses BackgroundAssetLoader's in-memory cache so returning to Home has 0ms flash/reload.
 */
@Composable
fun MahnegarPersistentBackground(
    language: AppLanguage,
    reduceMotion: Boolean,
    showHotspotHint: Boolean,
    onHotspotInteracted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val theme = LocalMahnegarTheme.current
    val isLowEnd = remember(context) { BackgroundAssetLoader.isLowEndDevice(context) }
    val isLifecycleResumed = rememberIsLifecycleResumed()

    var hintPulseActive by remember(showHotspotHint) { mutableStateOf(showHotspotHint) }
    LaunchedEffect(showHotspotHint) {
        if (showHotspotHint) {
            delay(6500L)
            hintPulseActive = false
            onHotspotInteracted()
        }
    }

    // Initialize synchronously from in-memory LruCache when available (zero null frame)
    var activeFrame by remember {
        mutableStateOf(
            BackgroundFrame(
                themeId = theme.id,
                bitmap = BackgroundAssetLoader.getCachedFullBackground(theme.id)
            )
        )
    }
    LaunchedEffect(theme.id) {
        val cached = BackgroundAssetLoader.getCachedFullBackground(theme.id)
        if (cached != null) {
            activeFrame = BackgroundFrame(theme.id, cached)
        } else {
            val decoded = BackgroundAssetLoader.loadFullBackground(context, theme.id)
            activeFrame = BackgroundFrame(theme.id, decoded)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.backdropColor)
    ) {
        Crossfade(
            targetState = activeFrame,
            animationSpec = tween(durationMillis = if (reduceMotion) 0 else 320),
            label = "theme_bg_crossfade",
            modifier = Modifier.fillMaxSize()
        ) { frame ->
            if (frame.bitmap != null) {
                Image(
                    bitmap = frame.bitmap,
                    contentDescription = if (language == AppLanguage.PERSIAN) {
                        "پس‌زمینه ${theme.nameFa}"
                    } else {
                        "${theme.nameEn} background"
                    },
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(theme.backdropColor)
                )
            }
        }

        // Subtle top gradient scrim for header readability over top artwork
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.34f),
                            Color.Black.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                )
        )

        if (!reduceMotion && !isLowEnd && isLifecycleResumed) {
            AmbientThemeSparkles(
                glowColor = theme.titleGlow,
                accentColor = theme.goldHighlight,
                showHotspotPulse = hintPulseActive,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Scrollable calendar stage foreground over the persistent root background:
 * Leaves the top ~26% open for the background artwork, followed by the calendar
 * header & grid card and DayInfoPanel with identical aligned widths.
 */
@Composable
fun RoyalCalendarStage(
    language: AppLanguage,
    onFirstTapFullscreen: () -> Unit,
    onHotspotInteracted: () -> Unit,
    onBowSettingsTap: () -> Unit,
    onHeartPillowTap: () -> Unit,
    onGiftBoxTap: () -> Unit,
    showBottomNav: Boolean,
    onTodayNav: () -> Unit,
    onSettingsNav: () -> Unit,
    modifier: Modifier = Modifier,
    bottomInfoPanel: @Composable (contentWidthDp: Float, stageHeightDp: Float) -> Unit,
    calendarOverlay: @Composable (
        contentWidthDp: Float,
        stageHeightDp: Float,
        statusBarTopDp: Float
    ) -> Unit
) {
    val theme = LocalMahnegarTheme.current
    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding().value

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFirstTapFullscreen
            )
    ) {
        val density = LocalDensity.current
        val availWDp = with(density) { constraints.maxWidth.toDp().value }
        val availHDp = with(density) { constraints.maxHeight.toDp().value }

        val horizontalMarginDp = if (availWDp > 600f) 24f else 12f
        val contentWidthDp = (availWDp - horizontalMarginDp * 2f).coerceIn(270f, 540f)

        val pageScrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(pageScrollState)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(
                    top = 4.dp,
                    bottom = if (showBottomNav) 86.dp else 28.dp
                )
                .testTag("main_page_scroll"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            calendarOverlay(contentWidthDp, availHDp, statusBarTopDp)
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier.width(contentWidthDp.dp),
                contentAlignment = Alignment.Center
            ) {
                bottomInfoPanel(contentWidthDp, availHDp)
            }
        }

        // Top-left settings gear button
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 12.dp, top = 10.dp)
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .shadow(6.dp, CircleShape, ambientColor = theme.shadowColor)
                    .clip(CircleShape)
                    .background(theme.gearBg)
                    .border(1.4.dp, theme.panelBorder, CircleShape)
                    .clickable {
                        onFirstTapFullscreen()
                        onHotspotInteracted()
                        onBowSettingsTap()
                    }
                    .testTag("top_settings_gear"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = if (language == AppLanguage.PERSIAN) {
                        "تنظیمات ${AppConstants.APP_NAME_FA}"
                    } else {
                        "${AppConstants.APP_NAME_EN} Settings"
                    },
                    tint = theme.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        if (showBottomNav) {
            SlimThemedBottomNav(
                language = language,
                onToday = onTodayNav,
                onConverter = onHeartPillowTap,
                onOccasions = onGiftBoxTap,
                onSettings = onSettingsNav,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 540.dp)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun AmbientThemeSparkles(
    glowColor: Color,
    accentColor: Color,
    showHotspotPulse: Boolean,
    modifier: Modifier = Modifier
) {
    val sparkles = remember {
        listOf(
            SparkleSpec(0.14f, 0.10f, 5.5f, 0.0f),
            SparkleSpec(0.84f, 0.13f, 6.0f, 1.3f),
            SparkleSpec(0.11f, 0.27f, 4.5f, 2.1f),
            SparkleSpec(0.88f, 0.30f, 5.0f, 0.7f),
            SparkleSpec(0.82f, 0.80f, 5.5f, 1.8f),
            SparkleSpec(0.18f, 0.84f, 5.0f, 2.6f)
        )
    }

    val infinite = rememberInfiniteTransition(label = "theme_ambient")
    val t by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_phase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        sparkles.forEach { sp ->
            val wave = 0.35f + 0.65f * ((sin(t * 2f * PI.toFloat() * 2f + sp.phase) + 1f) * 0.5f)
            val r = sp.maxRadiusDp.dp.toPx() * wave
            val center = Offset(sp.nx * w, sp.ny * h)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = 0.26f * wave), Color.Transparent),
                    center = center,
                    radius = r * 2.0f
                ),
                center = center,
                radius = r * 2.0f
            )
            drawFourPointSparkle(
                center = center,
                radius = r,
                color = Color.White.copy(alpha = 0.72f * wave)
            )
        }

        if (showHotspotPulse) {
            val pulse = 0.30f + 0.55f * ((sin(t * 2f * PI.toFloat() * 3f) + 1f) * 0.5f)
            val gearSpot = Offset(32.dp.toPx(), 32.dp.toPx())
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.36f * pulse),
                        Color.Transparent
                    ),
                    center = gearSpot,
                    radius = 30.dp.toPx()
                ),
                center = gearSpot,
                radius = 30.dp.toPx()
            )
        }
    }
}

@Composable
private fun SlimThemedBottomNav(
    language: AppLanguage,
    onToday: () -> Unit,
    onConverter: () -> Unit,
    onOccasions: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalMahnegarTheme.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(28.dp), ambientColor = theme.shadowColor)
            .clip(RoundedCornerShape(28.dp))
            .background(theme.cardBg)
            .border(1.4.dp, theme.panelBorder, RoundedCornerShape(28.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ThemedNavButton(
            icon = Icons.Outlined.Today,
            label = if (language == AppLanguage.PERSIAN) "امروز" else "Today",
            tag = "nav_today",
            onClick = onToday
        )
        ThemedNavButton(
            icon = Icons.Outlined.SwapHoriz,
            label = if (language == AppLanguage.PERSIAN) "تبدیل" else "Convert",
            tag = "nav_converter",
            onClick = onConverter
        )
        ThemedNavButton(
            icon = Icons.Outlined.EventNote,
            label = if (language == AppLanguage.PERSIAN) "مناسبت" else "Events",
            tag = "nav_occasions",
            onClick = onOccasions
        )
        ThemedNavButton(
            icon = Icons.Outlined.Settings,
            label = if (language == AppLanguage.PERSIAN) "تنظیمات" else "Settings",
            tag = "nav_settings",
            onClick = onSettings
        )
    }
}

@Composable
private fun ThemedNavButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    val theme = LocalMahnegarTheme.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = theme.accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = theme.textPrimary,
                maxLines = 1
            )
        }
    }
}

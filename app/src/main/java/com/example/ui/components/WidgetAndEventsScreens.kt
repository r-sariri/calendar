package com.example.ui.components

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.AppConstants
import com.example.R
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.data.UserSettings
import com.example.data.WidgetCornerSize
import com.example.data.WidgetStyle
import com.example.data.WidgetTextScale
import com.example.i18n.AppStrings
import com.example.ui.DayDetailState
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.displayFontFamilyFor
import com.example.ui.theme.fontFamilyFor
import com.example.widget.MahnegarWidgetProvider
import com.example.widget.MahnegarWidgetSpec
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Widget preview card driven by the exact same MahnegarWidgetSpec snapshot & layout
 * used to render the Android home-screen AppWidget (MahnegarWidgetProvider).
 */
@Composable
fun MahnegarRoyalWidgetCard(
    detail: DayDetailState,
    settings: UserSettings,
    pinnedCountdownLine: String? = null,
    modifier: Modifier = Modifier
) {
    val theme = LocalMahnegarTheme.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val snapshot = remember(detail, settings, pinnedCountdownLine, nowMillis / 1_000L) {
        MahnegarWidgetSpec.buildSnapshotFromDetail(
            detail = detail,
            settings = settings,
            nowMillis = nowMillis,
            includeSeconds = true,
            pinnedCountdownLine = pinnedCountdownLine
        )
    }
    val displayFont = displayFontFamilyFor(snapshot.language)
    val bodyFont = fontFamilyFor(snapshot.language)
    val appearance = snapshot.appearance
    val typo = snapshot.typography
    val cardShape = RoundedCornerShape(appearance.cornerRadiusDp.dp)
    val innerShape = RoundedCornerShape(appearance.innerRadiusDp.dp)
    val bgAlpha = appearance.bgAlpha
    val borderAlpha = (0.18f + 0.82f * bgAlpha).coerceIn(0f, 1f)
    val chipAlpha = bgAlpha
    val chipBorderAlpha = max(0.35f, bgAlpha)
    val highlightFillAlpha = max(bgAlpha, 0.18f)
    val countdownAlpha = max(bgAlpha, 0.14f)

    val textPrimary = Color(appearance.textPrimaryInt)
    val textMuted = Color(appearance.textMutedInt)
    val accentColor = Color(appearance.accentInt)
    val holidayColor = Color(appearance.holidayInt)
    val goldColor = Color(appearance.goldInt)
    val textShadow = if (appearance.needsTextShadow) {
        Shadow(
            color = Color(appearance.textShadowColorInt),
            offset = Offset(0f, 1.5f),
            blurRadius = 4f
        )
    } else {
        null
    }

    CompositionLocalProvider(LocalLayoutDirection provides if (snapshot.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .then(
                    if (bgAlpha > 0.25f) {
                        Modifier.shadow(10.dp, cardShape, ambientColor = theme.shadowColor)
                    } else {
                        Modifier
                    }
                )
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(appearance.bgStartInt).copy(alpha = bgAlpha),
                            Color(appearance.bgEndInt).copy(alpha = bgAlpha)
                        )
                    )
                )
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color(appearance.bgStartInt).copy(alpha = borderAlpha),
                            Color(appearance.borderAccentInt).copy(alpha = borderAlpha),
                            Color(appearance.borderColorInt).copy(alpha = borderAlpha),
                            Color(appearance.bgStartInt).copy(alpha = borderAlpha)
                        )
                    ),
                    shape = cardShape
                )
                .padding(16.dp)
                .testTag("mahnegar_widget_preview_card")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.mahnegar_logo),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = snapshot.appName,
                            style = TextStyle(
                                fontFamily = displayFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = typo.wordmarkSp.sp,
                                color = accentColor,
                                shadow = textShadow
                            )
                        )
                    }
                    Text(
                        text = snapshot.locationLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = typo.citySp.sp,
                            color = textMuted,
                            shadow = textShadow
                        )
                    )
                }

                Text(
                    text = snapshot.primaryDateFull,
                    style = TextStyle(
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = typo.jalaliTitleSp.sp,
                        color = textPrimary,
                        shadow = textShadow
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (snapshot.subDateLeft.isNotBlank() || snapshot.subDateRight.isNotBlank()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (snapshot.subDateLeft.isNotBlank()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = snapshot.subDateLeft,
                                    style = TextStyle(
                                        fontFamily = bodyFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = typo.subDatesSp.sp,
                                        color = textPrimary,
                                        fontFeatureSettings = "tnum",
                                        shadow = textShadow
                                    )
                                )
                            }
                        }
                        if (snapshot.subDateLeft.isNotBlank() && snapshot.subDateRight.isNotBlank()) {
                            Text(
                                text = "•",
                                style = TextStyle(color = goldColor, fontSize = typo.subDatesSp.sp, shadow = textShadow)
                            )
                        }
                        if (snapshot.subDateRight.isNotBlank()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = snapshot.subDateRight,
                                    style = TextStyle(
                                        fontFamily = bodyFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = typo.subDatesSp.sp,
                                        color = textPrimary,
                                        fontFeatureSettings = "tnum",
                                        shadow = textShadow
                                    )
                                )
                            }
                        }
                    }
                }

                if (snapshot.occasionText.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(innerShape)
                            .background(Color(appearance.chipBgColorInt).copy(alpha = chipAlpha))
                            .border(
                                1.dp,
                                Color(appearance.chipBorderColorInt).copy(alpha = chipBorderAlpha),
                                innerShape
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = snapshot.occasionText,
                            style = TextStyle(
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = typo.occasionSp.sp,
                                color = if (snapshot.isHoliday) holidayColor else textPrimary,
                                shadow = textShadow
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!snapshot.pinnedCountdownLine.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(innerShape)
                            .background(Color(appearance.chipBgColorInt).copy(alpha = chipAlpha))
                            .border(
                                1.dp,
                                accentColor.copy(alpha = max(0.40f, bgAlpha)),
                                innerShape
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("widget_pinned_countdown_banner"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = snapshot.pinnedCountdownLine,
                            style = TextStyle(
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = typo.pinnedCountdownSp.sp,
                                color = accentColor,
                                fontFeatureSettings = "tnum",
                                shadow = textShadow
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Live countdown banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(innerShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(appearance.countdownStartInt).copy(alpha = countdownAlpha),
                                    Color(appearance.countdownEndInt).copy(alpha = countdownAlpha)
                                )
                            )
                        )
                        .border(1.2.dp, goldColor.copy(alpha = max(0.45f, bgAlpha)), innerShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = snapshot.countdownText,
                        style = TextStyle(
                            fontFamily = bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = typo.countdownSp.sp,
                            color = textPrimary,
                            fontFeatureSettings = "tnum",
                            shadow = textShadow
                        )
                    )
                }

                // 2 rows x 3 cols prayer grid matching MahnegarWidgetSpec.renderBitmap 1:1
                snapshot.slots.chunked(3).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        row.forEach { slotItem ->
                            val highlighted = slotItem.isHighlighted
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(innerShape)
                                    .background(
                                        if (highlighted) {
                                            Color(appearance.highlightChipBgColorInt).copy(alpha = highlightFillAlpha)
                                        } else {
                                            Color(appearance.chipBgColorInt).copy(alpha = chipAlpha)
                                        }
                                    )
                                    .border(
                                        width = if (highlighted) 1.3.dp else 0.9.dp,
                                        color = if (highlighted) {
                                            Color(appearance.highlightChipBorderColorInt).copy(alpha = chipBorderAlpha)
                                        } else {
                                            Color(appearance.chipBorderColorInt).copy(alpha = chipBorderAlpha)
                                        },
                                        shape = innerShape
                                    )
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = slotItem.shortLabel,
                                    style = TextStyle(
                                        fontFamily = bodyFont,
                                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = typo.slotLabelSp.sp,
                                        color = textMuted,
                                        shadow = textShadow
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = slotItem.formattedTime,
                                    style = TextStyle(
                                        fontFamily = bodyFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = typo.slotTimeSp.sp,
                                        color = if (highlighted) accentColor else textPrimary,
                                        fontFeatureSettings = "tnum",
                                        shadow = textShadow
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetPreviewScreen(
    todayDetail: DayDetailState,
    settings: UserSettings,
    pinnedCountdownLine: String? = null,
    onSetWidgetStyle: (WidgetStyle) -> Unit,
    onSetWidgetCustomColor: (Int) -> Unit,
    onSetWidgetOpacity: (Int) -> Unit,
    onSetWidgetCornerSize: (WidgetCornerSize) -> Unit,
    onSetWidgetTextScale: (WidgetTextScale) -> Unit = {},
    onSetShowCountdownInWidget: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val theme = LocalMahnegarTheme.current
    val lang = settings.language
    val strings = remember(lang) { AppStrings.forLanguage(lang) }
    val displayFont = displayFontFamilyFor(lang)
    var showPinFallbackDialog by remember { mutableStateOf(false) }
    var pinStatusMsg by remember { mutableStateOf<String?>(null) }

    // Draft slider states: preview updates live while DataStore/widget commits ONLY on drag release
    var draftOpacity by remember(settings.widgetOpacityPercent) {
        mutableIntStateOf(settings.widgetOpacityPercent)
    }
    var draftCornerSize by remember(settings.widgetCornerSize) {
        mutableStateOf(settings.widgetCornerSize)
    }
    var draftCustomColorArgb by remember(settings.widgetCustomColorArgb) {
        mutableIntStateOf(settings.widgetCustomColorArgb)
    }
    val previewSettings = remember(settings, draftOpacity, draftCornerSize, draftCustomColorArgb) {
        settings.copy(
            widgetOpacityPercent = draftOpacity,
            widgetCornerSize = draftCornerSize,
            widgetCustomColorArgb = draftCustomColorArgb
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        ThemedScreenBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                RoyalTopBar(
                    title = strings.widgetPreviewTitle,
                    subtitle = "${AppConstants.appNameShort(lang)} · ${strings.widgetSettingsTitle}",
                    onBack = onBack,
                    backContentDescription = strings.backBtn
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MahnegarRoyalWidgetCard(
                        detail = todayDetail,
                        settings = previewSettings,
                        pinnedCountdownLine = pinnedCountdownLine
                    )

                    // Widget Appearance Customizer (synced 1:1 with preview & home-screen bitmap)
                    ThemedCard(showAccentDivider = true) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Palette,
                                    contentDescription = null,
                                    tint = theme.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = strings.widgetSettingsTitle,
                                    fontFamily = displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = theme.textPrimary
                                )
                            }

                            Text(
                                text = strings.widgetStyleLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = theme.textMuted
                            )

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val styleOptions = listOf(
                                    Triple(WidgetStyle.WHITE, strings.widgetStyleWhite, "widget_style_white"),
                                    Triple(WidgetStyle.DARK, strings.widgetStyleDark, "widget_style_dark"),
                                    Triple(WidgetStyle.APP_THEME, strings.widgetStyleAppTheme, "widget_style_app_theme"),
                                    Triple(WidgetStyle.CUSTOM, strings.widgetStyleCustom, "widget_style_custom")
                                )
                                styleOptions.forEach { (style, label, tag) ->
                                    RoyalPillButton(
                                        text = label,
                                        selected = settings.widgetStyle == style,
                                        onClick = { onSetWidgetStyle(style) },
                                        testTag = tag
                                    )
                                }
                            }

                            if (settings.widgetStyle == WidgetStyle.CUSTOM) {
                                WidgetCustomColorPicker(
                                    selectedColorArgb = draftCustomColorArgb,
                                    language = lang,
                                    onDraftColorChange = { draftCustomColorArgb = it },
                                    onCommitColor = { colorInt ->
                                        draftCustomColorArgb = colorInt
                                        onSetWidgetCustomColor(colorInt)
                                    }
                                )
                            }

                            // Opacity Slider (local draft while dragging, commits on release)
                            Column(modifier = Modifier.fillMaxWidth()) {
                                val pctText = CalendarMath.formatInt(draftOpacity, settings.digitStyle) +
                                    if (lang == AppLanguage.PERSIAN) "٪" else if (lang == AppLanguage.ARABIC) "٪" else "%"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.widgetOpacityLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = theme.textPrimary
                                    )
                                    Text(
                                        text = pctText,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.accent
                                    )
                                }
                                Slider(
                                    value = draftOpacity.toFloat(),
                                    onValueChange = { draftOpacity = it.roundToInt().coerceIn(0, 100) },
                                    onValueChangeFinished = { onSetWidgetOpacity(draftOpacity) },
                                    valueRange = 0f..100f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = theme.accent,
                                        activeTrackColor = theme.accent,
                                        inactiveTrackColor = theme.panelBorder
                                    ),
                                    modifier = Modifier.testTag("widget_opacity_slider")
                                )
                            }

                            // Corner Radius Slider (local draft while dragging, commits on release)
                            Column(modifier = Modifier.fillMaxWidth()) {
                                val cornerLabel = when (draftCornerSize) {
                                    WidgetCornerSize.SMALL -> strings.widgetCornerSmall
                                    WidgetCornerSize.MEDIUM -> strings.widgetCornerMedium
                                    WidgetCornerSize.LARGE -> strings.widgetCornerLarge
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.widgetCornerLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = theme.textPrimary
                                    )
                                    Text(
                                        text = cornerLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.accent
                                    )
                                }
                                Slider(
                                    value = draftCornerSize.stepIndex.toFloat(),
                                    onValueChange = {
                                        draftCornerSize = WidgetCornerSize.fromStepIndex(it.roundToInt())
                                    },
                                    onValueChangeFinished = { onSetWidgetCornerSize(draftCornerSize) },
                                    valueRange = 0f..2f,
                                    steps = 1,
                                    colors = SliderDefaults.colors(
                                        thumbColor = theme.accent,
                                        activeTrackColor = theme.accent,
                                        inactiveTrackColor = theme.panelBorder
                                    ),
                                    modifier = Modifier.testTag("widget_corner_slider")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = strings.widgetCornerSmall,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = theme.textMuted
                                    )
                                    Text(
                                        text = strings.widgetCornerMedium,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = theme.textMuted
                                    )
                                    Text(
                                        text = strings.widgetCornerLarge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = theme.textMuted
                                    )
                                }
                            }

                            // Widget & Notification Text Size selector
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = strings.widgetTextSizeLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = theme.textPrimary
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val sizeOptions = listOf(
                                        Triple(WidgetTextScale.NORMAL, strings.widgetTextNormal, "widget_text_normal"),
                                        Triple(WidgetTextScale.LARGE, strings.widgetTextLarge, "widget_text_large"),
                                        Triple(WidgetTextScale.EXTRA_LARGE, strings.widgetTextExtraLarge, "widget_text_xlarge")
                                    )
                                    sizeOptions.forEach { (scale, label, tag) ->
                                        RoyalPillButton(
                                            text = label,
                                            selected = settings.widgetTextScale == scale,
                                            onClick = { onSetWidgetTextScale(scale) },
                                            testTag = tag
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.widgetShowCountdownToggle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.textPrimary,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Switch(
                                    checked = settings.showCountdownInWidget,
                                    onCheckedChange = onSetShowCountdownInWidget,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = theme.cardBg,
                                        checkedTrackColor = theme.accent
                                    ),
                                    modifier = Modifier.testTag("widget_show_countdown_switch")
                                )
                            }
                        }
                    }

                    ThemedCard(showAccentDivider = true) {
                        Icon(
                            imageVector = Icons.Outlined.Widgets,
                            contentDescription = null,
                            tint = theme.accent,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when (lang) {
                                AppLanguage.PERSIAN -> "این ویجت تاریخ امروز، مناسبت‌ها و ۶ زمان شرعی را همیشه روی صفحه اصلی گوشی نمایش می‌دهد."
                                AppLanguage.ARABIC -> "تعرض هذه الأداة تاريخ اليوم والمناسبات وأوقات الصلاة الستة على شاشتك الرئيسية."
                                AppLanguage.ENGLISH -> "This widget keeps today's date, occasions, and all 6 prayer times on your home screen."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        RoyalPillButton(
                            text = strings.widgetAddToHomeBtn,
                            selected = true,
                            onClick = {
                                val requested = requestPinMahnegarWidget(context)
                                if (requested) {
                                    pinStatusMsg = strings.widgetPinRequestedMsg
                                } else {
                                    showPinFallbackDialog = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "pin_widget_button"
                        )
                        if (pinStatusMsg != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = pinStatusMsg.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = SuccessMint,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPinFallbackDialog) {
        Dialog(onDismissRequest = { showPinFallbackDialog = false }) {
            ThemedCard {
                Text(
                    text = strings.widgetAddToHomeBtn,
                    fontFamily = displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = theme.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.widgetPinUnsupportedMsg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                RoyalPillButton(
                    text = strings.close,
                    selected = true,
                    onClick = { showPinFallbackDialog = false },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WidgetCustomColorPicker(
    selectedColorArgb: Int,
    language: AppLanguage,
    onDraftColorChange: (Int) -> Unit,
    onCommitColor: (Int) -> Unit
) {
    val theme = LocalMahnegarTheme.current
    val initialHsv = remember { FloatArray(3) }
    var hue by remember {
        AndroidColor.colorToHSV(selectedColorArgb, initialHsv)
        mutableFloatStateOf(initialHsv[0])
    }
    var sat by remember { mutableFloatStateOf(initialHsv[1].coerceIn(0.15f, 1f)) }
    var value by remember { mutableFloatStateOf(initialHsv[2].coerceIn(0.15f, 1f)) }

    LaunchedEffect(selectedColorArgb) {
        val incoming = FloatArray(3)
        AndroidColor.colorToHSV(selectedColorArgb, incoming)
        val current = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))
        val diff = abs(AndroidColor.red(current) - AndroidColor.red(selectedColorArgb)) +
            abs(AndroidColor.green(current) - AndroidColor.green(selectedColorArgb)) +
            abs(AndroidColor.blue(current) - AndroidColor.blue(selectedColorArgb))
        if (diff > 6) {
            hue = incoming[0]
            sat = incoming[1]
            value = incoming[2]
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(theme.surfaceSoft)
            .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (language) {
                    AppLanguage.PERSIAN -> "انتخاب رنگ دلخواه"
                    AppLanguage.ARABIC -> "اختر لوناً مخصصاً"
                    AppLanguage.ENGLISH -> "Custom Color"
                },
                style = MaterialTheme.typography.labelLarge,
                color = theme.textPrimary
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(selectedColorArgb))
                    .border(1.5.dp, theme.textPrimary.copy(alpha = 0.35f), CircleShape)
            )
        }

        // 8 Preset Swatches (immediate commit on tap)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MahnegarWidgetSpec.WIDGET_COLOR_PRESETS.forEachIndexed { idx, preset ->
                val isSelected = (selectedColorArgb and 0x00FFFFFF) == (preset and 0x00FFFFFF)
                val checkTint = if (Color(preset).luminance() > 0.45f) Color.Black else Color.White
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(preset))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) theme.textPrimary else theme.panelBorder,
                            shape = CircleShape
                        )
                        .clickable { onCommitColor(preset) }
                        .testTag("widget_swatch_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = checkTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Interactive HSV Spectrum Sliders (local draft on drag, commit on release)
        val hueSpectrum = remember {
            listOf(
                Color.Red,
                Color.Yellow,
                Color.Green,
                Color.Cyan,
                Color.Blue,
                Color.Magenta,
                Color.Red
            )
        }
        Text(
            text = when (language) {
                AppLanguage.PERSIAN -> "طیف رنگ"
                AppLanguage.ARABIC -> "تدرّج اللون"
                AppLanguage.ENGLISH -> "Hue"
            },
            style = MaterialTheme.typography.labelSmall,
            color = theme.textMuted
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Brush.horizontalGradient(hueSpectrum))
        )
        Slider(
            value = hue,
            onValueChange = {
                hue = it
                onDraftColorChange(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
            },
            onValueChangeFinished = {
                onCommitColor(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
            },
            valueRange = 0f..360f,
            colors = SliderDefaults.colors(
                thumbColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f))),
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent
            ),
            modifier = Modifier.testTag("widget_custom_hue_slider")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (language) {
                        AppLanguage.PERSIAN -> "غلظت رنگ"
                        AppLanguage.ARABIC -> "تشبّع اللون"
                        AppLanguage.ENGLISH -> "Saturation"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textMuted
                )
                Slider(
                    value = sat,
                    onValueChange = {
                        sat = it
                        onDraftColorChange(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
                    },
                    onValueChangeFinished = {
                        onCommitColor(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = theme.accent,
                        activeTrackColor = Color(selectedColorArgb),
                        inactiveTrackColor = theme.panelBorder
                    ),
                    modifier = Modifier.testTag("widget_custom_sat_slider")
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (language) {
                        AppLanguage.PERSIAN -> "روشنایی"
                        AppLanguage.ARABIC -> "السطوع"
                        AppLanguage.ENGLISH -> "Brightness"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textMuted
                )
                Slider(
                    value = value,
                    onValueChange = {
                        value = it
                        onDraftColorChange(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
                    },
                    onValueChangeFinished = {
                        onCommitColor(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
                    },
                    valueRange = 0.12f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = theme.accent,
                        activeTrackColor = Color(selectedColorArgb),
                        inactiveTrackColor = theme.panelBorder
                    ),
                    modifier = Modifier.testTag("widget_custom_val_slider")
                )
            }
        }
    }
}

fun requestPinMahnegarWidget(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
    val mgr = AppWidgetManager.getInstance(context)
    if (!mgr.isRequestPinAppWidgetSupported) return false
    val provider = ComponentName(context, MahnegarWidgetProvider::class.java)
    val callback = PendingIntent.getBroadcast(
        context,
        4099,
        Intent(context, MahnegarWidgetProvider::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    return runCatching { mgr.requestPinAppWidget(provider, null, callback) }.getOrDefault(false)
}

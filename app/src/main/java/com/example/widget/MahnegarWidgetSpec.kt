package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.example.AppConstants
import com.example.R
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.CalendarSystem
import com.example.calendar.HijriCalendarType
import com.example.data.CountdownsRepository
import com.example.data.EventsRepository
import com.example.data.OccasionsRepository
import com.example.data.UserSettings
import com.example.data.WidgetStyle
import com.example.data.WidgetTextScale
import com.example.i18n.AppStrings
import com.example.prayer.PrayerSlot
import com.example.prayer.PrayerTimeCalculator
import com.example.ui.DayDetailState
import com.example.ui.theme.MahnegarThemeTokens
import com.example.ui.theme.MahnegarThemes
import java.util.Calendar
import kotlin.math.max
import kotlin.math.min

data class MahnegarWidgetSlotItem(
    val slot: PrayerSlot,
    val shortLabel: String,
    val formattedTime: String,
    val isHighlighted: Boolean
)

data class MahnegarWidgetTypography(
    val wordmarkSp: Float,
    val citySp: Float,
    val jalaliTitleSp: Float,
    val subDatesSp: Float,
    val occasionSp: Float,
    val countdownSp: Float,
    val pinnedCountdownSp: Float,
    val slotLabelSp: Float,
    val slotTimeSp: Float,
    val gridRowHeightDp: Float
)

data class MahnegarWidgetAppearance(
    val bgStartInt: Int,
    val bgEndInt: Int,
    val bgAlpha: Float,
    val borderColorInt: Int,
    val borderAccentInt: Int,
    val textPrimaryInt: Int,
    val textMutedInt: Int,
    val accentInt: Int,
    val holidayInt: Int,
    val goldInt: Int,
    val chipBgColorInt: Int,
    val chipBorderColorInt: Int,
    val highlightChipBgColorInt: Int,
    val highlightChipBorderColorInt: Int,
    val countdownStartInt: Int,
    val countdownEndInt: Int,
    val cornerRadiusDp: Float,
    val innerRadiusDp: Float,
    val needsTextShadow: Boolean,
    val textShadowColorInt: Int
)

data class MahnegarWidgetSnapshot(
    val appName: String,
    val locationLabel: String,
    val primaryDateFull: String,
    val subDateLeft: String,
    val subDateRight: String,
    val occasionText: String,
    val isHoliday: Boolean,
    val countdownText: String,
    val pinnedCountdownLine: String? = null,
    val slots: List<MahnegarWidgetSlotItem>,
    val language: AppLanguage,
    val isRtl: Boolean,
    val theme: MahnegarThemeTokens,
    val appearance: MahnegarWidgetAppearance,
    val typography: MahnegarWidgetTypography
)

/**
 * Single source of truth shared between the home-screen Android AppWidget (MahnegarWidgetProvider)
 * and the in-app Widget Preview (MahnegarRoyalWidgetCard).
 */
object MahnegarWidgetSpec {
    val WIDGET_COLOR_PRESETS: List<Int> = listOf(
        0xFFE91E63.toInt(),
        0xFF9C27B0.toInt(),
        0xFF2F6FE0.toInt(),
        0xFF1FA37C.toInt(),
        0xFFF57C00.toInt(),
        0xFFD32F2F.toInt(),
        0xFF00897B.toInt(),
        0xFFC9972C.toInt()
    )

    val orderedSlots = listOf(
        PrayerSlot.FAJR,
        PrayerSlot.SUNRISE,
        PrayerSlot.DHUHR,
        PrayerSlot.SUNSET,
        PrayerSlot.MAGHRIB,
        PrayerSlot.MIDNIGHT
    )

    fun resolveTypography(scale: WidgetTextScale): MahnegarWidgetTypography {
        val ts = scale.factor
        return MahnegarWidgetTypography(
            wordmarkSp = (17f * (0.94f + 0.14f * ts)).coerceIn(16.5f, 22f),
            citySp = (13.5f * (0.92f + 0.14f * ts)).coerceIn(13f, 17f),
            jalaliTitleSp = (18.5f * ts).coerceIn(18f, 26.5f),
            subDatesSp = (13.5f * ts).coerceIn(13f, 19f),
            occasionSp = (13f * ts).coerceIn(12.5f, 18f),
            countdownSp = (14.5f * ts).coerceIn(14f, 20f),
            pinnedCountdownSp = (12.8f * ts).coerceIn(12.5f, 17.5f),
            slotLabelSp = (12.2f * ts).coerceIn(11.8f, 17f),
            slotTimeSp = (14.5f * ts).coerceIn(14f, 20f),
            gridRowHeightDp = when (scale) {
                WidgetTextScale.NORMAL -> 46f
                WidgetTextScale.LARGE -> 54f
                WidgetTextScale.EXTRA_LARGE -> 60f
            }
        )
    }

    fun resolveAppearance(
        settings: UserSettings,
        theme: MahnegarThemeTokens
    ): MahnegarWidgetAppearance {
        val alphaFraction = (settings.widgetOpacityPercent.coerceIn(0, 100)) / 100f
        val cornerDp = settings.widgetCornerSize.radiusDp
        val innerRadiusDp = min(12f, cornerDp * 0.65f).coerceAtLeast(6f)
        val needsShadow = settings.widgetOpacityPercent < 55

        val baseAppearance = when (settings.widgetStyle) {
            WidgetStyle.WHITE -> {
                val bgStart = 0xFFFFFFFF.toInt()
                val bgEnd = 0xFFF3F6FB.toInt()
                val primary = ensureContrastOnPair(0xFF0F172A.toInt(), bgStart, bgEnd, 7.2)
                val muted = ensureContrastOnPair(0xFF334155.toInt(), bgStart, bgEnd, 7.0)
                val accent = ensureContrastOnPair(theme.accent.toArgb(), bgStart, bgEnd, 4.6)
                val holiday = ensureContrastOnPair(0xFFB71C1C.toInt(), bgStart, bgEnd, 5.5)
                val gold = ensureContrastOnPair(0xFF8A5A00.toInt(), bgStart, bgEnd, 4.5)
                MahnegarWidgetAppearance(
                    bgStartInt = bgStart,
                    bgEndInt = bgEnd,
                    bgAlpha = alphaFraction,
                    borderColorInt = 0xFFD8E1EF.toInt(),
                    borderAccentInt = ColorUtils.setAlphaComponent(gold, 0xD0),
                    textPrimaryInt = primary,
                    textMutedInt = muted,
                    accentInt = accent,
                    holidayInt = holiday,
                    goldInt = gold,
                    chipBgColorInt = 0xFFF8FAFE.toInt(),
                    chipBorderColorInt = 0xFFD0DCF0.toInt(),
                    highlightChipBgColorInt = ColorUtils.blendARGB(bgStart, accent, 0.14f),
                    highlightChipBorderColorInt = accent,
                    countdownStartInt = ColorUtils.blendARGB(bgStart, accent, 0.13f),
                    countdownEndInt = ColorUtils.blendARGB(bgEnd, gold, 0.12f),
                    cornerRadiusDp = cornerDp,
                    innerRadiusDp = innerRadiusDp,
                    needsTextShadow = needsShadow,
                    textShadowColorInt = 0x99FFFFFF.toInt()
                )
            }

            WidgetStyle.DARK -> {
                val bgStart = 0xFF0F1522.toInt()
                val bgEnd = 0xFF1A2336.toInt()
                val primary = ensureContrastOnPair(0xFFFFFFFF.toInt(), bgStart, bgEnd, 7.2)
                val muted = ensureContrastOnPair(0xFFE2E8F0.toInt(), bgStart, bgEnd, 7.0)
                val accent = ensureContrastOnPair(
                    ColorUtils.blendARGB(theme.accent.toArgb(), Color.WHITE, 0.50f),
                    bgStart,
                    bgEnd,
                    4.6
                )
                val holiday = ensureContrastOnPair(0xFFFF889C.toInt(), bgStart, bgEnd, 5.0)
                val gold = ensureContrastOnPair(0xFFF6D377.toInt(), bgStart, bgEnd, 5.0)
                MahnegarWidgetAppearance(
                    bgStartInt = bgStart,
                    bgEndInt = bgEnd,
                    bgAlpha = alphaFraction,
                    borderColorInt = 0xFF3E4C66.toInt(),
                    borderAccentInt = ColorUtils.setAlphaComponent(gold, 0xD8),
                    textPrimaryInt = primary,
                    textMutedInt = muted,
                    accentInt = accent,
                    holidayInt = holiday,
                    goldInt = gold,
                    chipBgColorInt = 0xFF1E283D.toInt(),
                    chipBorderColorInt = 0xFF425270.toInt(),
                    highlightChipBgColorInt = ColorUtils.blendARGB(bgEnd, accent, 0.24f),
                    highlightChipBorderColorInt = accent,
                    countdownStartInt = ColorUtils.blendARGB(bgStart, accent, 0.24f),
                    countdownEndInt = ColorUtils.blendARGB(bgEnd, gold, 0.18f),
                    cornerRadiusDp = cornerDp,
                    innerRadiusDp = innerRadiusDp,
                    needsTextShadow = needsShadow,
                    textShadowColorInt = 0xCC000000.toInt()
                )
            }

            WidgetStyle.APP_THEME -> {
                val bgStart = theme.cardBg.copy(alpha = 1f).toArgb()
                val bgEnd = theme.surfaceSoft.copy(alpha = 1f).toArgb()
                val primary = ensureContrastOnPair(theme.textPrimary.toArgb(), bgStart, bgEnd, 7.0)
                val muted = ensureContrastOnPair(theme.textMuted.toArgb(), bgStart, bgEnd, 5.5)
                val accent = ensureContrastOnPair(theme.accent.toArgb(), bgStart, bgEnd, 4.6)
                val holiday = ensureContrastOnPair(theme.holiday.toArgb(), bgStart, bgEnd, 4.6)
                val gold = theme.goldHighlight.copy(alpha = 1f).toArgb()
                val isDarkBg = ColorUtils.calculateLuminance(bgStart) < 0.35
                MahnegarWidgetAppearance(
                    bgStartInt = bgStart,
                    bgEndInt = bgEnd,
                    bgAlpha = alphaFraction,
                    borderColorInt = theme.panelBorder.copy(alpha = 1f).toArgb(),
                    borderAccentInt = ColorUtils.setAlphaComponent(gold, 0xD9),
                    textPrimaryInt = primary,
                    textMutedInt = muted,
                    accentInt = accent,
                    holidayInt = holiday,
                    goldInt = gold,
                    chipBgColorInt = bgStart,
                    chipBorderColorInt = theme.panelBorder.copy(alpha = 1f).toArgb(),
                    highlightChipBgColorInt = theme.todayHighlight.copy(alpha = 1f).toArgb(),
                    highlightChipBorderColorInt = theme.todayRing.copy(alpha = 1f).toArgb(),
                    countdownStartInt = theme.todayHighlight.copy(alpha = 1f).toArgb(),
                    countdownEndInt = theme.accentSoft.copy(alpha = 1f).toArgb(),
                    cornerRadiusDp = cornerDp,
                    innerRadiusDp = innerRadiusDp,
                    needsTextShadow = needsShadow,
                    textShadowColorInt = if (isDarkBg) 0xCC000000.toInt() else 0xAAFFFFFF.toInt()
                )
            }

            WidgetStyle.CUSTOM -> {
                val rawOpaque = settings.widgetCustomColorArgb or (0xFF shl 24)
                val rawLuminance = ColorUtils.calculateLuminance(rawOpaque)
                val isLight = rawLuminance > 0.1791
                val bgStart = rawOpaque
                val bgEnd = ColorUtils.blendARGB(
                    rawOpaque,
                    if (isLight) Color.WHITE else Color.BLACK,
                    0.18f
                )
                val blackMin = min(
                    ColorUtils.calculateContrast(Color.BLACK, bgStart),
                    ColorUtils.calculateContrast(Color.BLACK, bgEnd)
                )
                val whiteMin = min(
                    ColorUtils.calculateContrast(Color.WHITE, bgStart),
                    ColorUtils.calculateContrast(Color.WHITE, bgEnd)
                )
                val useDarkInk = blackMin >= whiteMin
                val primaryCandidate = if (useDarkInk) 0xFF0A0F1A.toInt() else 0xFFFFFFFF.toInt()
                val mutedCandidate = if (useDarkInk) 0xFF1E293B.toInt() else 0xFFF1F5F9.toInt()
                val primary = ensureContrastOnPair(primaryCandidate, bgStart, bgEnd, 7.0)
                val muted = ensureContrastOnPair(mutedCandidate, bgStart, bgEnd, 5.5)
                val accentCandidate = if (useDarkInk) {
                    ColorUtils.blendARGB(rawOpaque, Color.BLACK, 0.56f)
                } else {
                    ColorUtils.blendARGB(rawOpaque, Color.WHITE, 0.78f)
                }
                val accent = ensureContrastOnPair(accentCandidate, bgStart, bgEnd, 4.6)
                val holidayCandidate = if (useDarkInk) 0xFF991B1B.toInt() else 0xFFFF98AA.toInt()
                val holiday = ensureContrastOnPair(holidayCandidate, bgStart, bgEnd, 4.6)
                val gold = if (useDarkInk) 0xFF7C4D00.toInt() else 0xFFF7D77E.toInt()
                val chipBg = ColorUtils.blendARGB(
                    bgStart,
                    if (useDarkInk) Color.WHITE else Color.BLACK,
                    0.22f
                )
                val chipBorder = ColorUtils.blendARGB(
                    bgStart,
                    if (useDarkInk) Color.BLACK else Color.WHITE,
                    0.26f
                )
                val highlightBg = ColorUtils.blendARGB(
                    bgStart,
                    if (useDarkInk) Color.BLACK else Color.WHITE,
                    0.16f
                )
                val cdStart = ColorUtils.blendARGB(bgStart, if (useDarkInk) Color.WHITE else Color.BLACK, 0.25f)
                val cdEnd = ColorUtils.blendARGB(bgEnd, if (useDarkInk) Color.BLACK else Color.WHITE, 0.14f)

                MahnegarWidgetAppearance(
                    bgStartInt = bgStart,
                    bgEndInt = bgEnd,
                    bgAlpha = alphaFraction,
                    borderColorInt = chipBorder,
                    borderAccentInt = ColorUtils.setAlphaComponent(gold, 0xD9),
                    textPrimaryInt = primary,
                    textMutedInt = muted,
                    accentInt = accent,
                    holidayInt = holiday,
                    goldInt = gold,
                    chipBgColorInt = chipBg,
                    chipBorderColorInt = chipBorder,
                    highlightChipBgColorInt = highlightBg,
                    highlightChipBorderColorInt = primary,
                    countdownStartInt = cdStart,
                    countdownEndInt = cdEnd,
                    cornerRadiusDp = cornerDp,
                    innerRadiusDp = innerRadiusDp,
                    needsTextShadow = needsShadow,
                    textShadowColorInt = if (useDarkInk) 0xAAFFFFFF.toInt() else 0xCC000000.toInt()
                )
            }
        }
        return baseAppearance
    }

    private fun ensureContrastOnPair(
        fgCandidate: Int,
        bgStart: Int,
        bgEnd: Int,
        minContrast: Double
    ): Int {
        val opaqueBgStart = bgStart or (0xFF shl 24)
        val opaqueBgEnd = bgEnd or (0xFF shl 24)
        val cStart = ColorUtils.calculateContrast(fgCandidate, opaqueBgStart)
        val cEnd = ColorUtils.calculateContrast(fgCandidate, opaqueBgEnd)
        if (min(cStart, cEnd) >= minContrast) return fgCandidate or (0xFF shl 24)

        val blackMin = min(
            ColorUtils.calculateContrast(Color.BLACK, opaqueBgStart),
            ColorUtils.calculateContrast(Color.BLACK, opaqueBgEnd)
        )
        val whiteMin = min(
            ColorUtils.calculateContrast(Color.WHITE, opaqueBgStart),
            ColorUtils.calculateContrast(Color.WHITE, opaqueBgEnd)
        )
        val target = if (blackMin >= whiteMin) Color.BLACK else Color.WHITE
        var current = fgCandidate or (0xFF shl 24)
        repeat(16) {
            current = ColorUtils.blendARGB(current, target, 0.28f)
            val ratio = min(
                ColorUtils.calculateContrast(current, opaqueBgStart),
                ColorUtils.calculateContrast(current, opaqueBgEnd)
            )
            if (ratio >= minContrast) return current
        }
        return target
    }

    private fun applyAlpha(colorInt: Int, alphaFraction: Float): Int {
        val alphaByte = (alphaFraction.coerceIn(0f, 1f) * 255f + 0.5f).toInt().coerceIn(0, 255)
        return ColorUtils.setAlphaComponent(colorInt, alphaByte)
    }

    fun formatPinnedCountdownLine(
        context: Context,
        settings: UserSettings,
        todayJdn: Int = CalendarMath.todayJdn()
    ): String? {
        if (!settings.showCountdownInWidget) return null
        val nearest = CountdownsRepository(context).nearestResolvedCountdown(todayJdn) ?: return null
        val remainStr = CountdownsRepository.formatCountdownRemaining(
            daysRemaining = nearest.daysRemaining,
            digitStyle = settings.digitStyle,
            language = settings.language
        )
        return "⏳ ${nearest.countdown.title}: $remainStr"
    }

    fun buildSnapshot(
        context: Context,
        settings: UserSettings,
        occasionsRepo: OccasionsRepository,
        eventsRepo: EventsRepository,
        includeSeconds: Boolean = false,
        pinnedCountdownLine: String? = formatPinnedCountdownLine(context, settings)
    ): MahnegarWidgetSnapshot {
        val todayJdn = CalendarMath.todayJdn()
        val jalali = CalendarMath.jdnToJalali(todayJdn)
        val greg = CalendarMath.jdnToGregorian(todayJdn)
        val hijri = CalendarMath.jdnToHijri(todayJdn, AppConstants.HIJRI_OFFSET, HijriCalendarType.UMALQURA)
        val (lat, lon) = settings.activeCoordinates()
        val tzId = settings.activeTimezoneId()
        val times = PrayerTimeCalculator.calculate(greg, lat, lon, settings.prayerMethod, settings.timezoneMode, tzId)
        val nextGreg = CalendarMath.jdnToGregorian(todayJdn + 1)
        val tomorrowTimes = PrayerTimeCalculator.calculate(nextGreg, lat, lon, settings.prayerMethod, settings.timezoneMode, tzId)

        val cal = Calendar.getInstance()
        val nowSec = cal.get(Calendar.HOUR_OF_DAY) * 3600 + cal.get(Calendar.MINUTE) * 60 + cal.get(Calendar.SECOND)
        val next = PrayerTimeCalculator.nextPrayerWithSeconds(
            todayTimes = times,
            tomorrowFajrMinutes = tomorrowTimes.fajrMinutes,
            nowSecondsOfDay = nowSec,
            digitStyle = settings.digitStyle
        )

        val lang = settings.language
        val occs = occasionsRepo.getOccasionsForDate(settings.calendarType, jalali, hijri, greg, todayJdn)
        val personal = EventsRepository.eventsForDate(
            eventsRepo.eventsFlow.value,
            jalali,
            hijri,
            HijriCalendarType.UMALQURA,
            greg
        )
        val dow = CalendarMath.dayOfWeekSaturdayFirst(todayJdn)
        val isHoliday = CalendarSystem.isWeekend(settings.calendarType, dow) || occs.any { it.isHoliday }

        val secondary = CalendarSystem.otherCalendars(settings.calendarType)
        val subLeft = CalendarSystem.formatNumericDate(secondary[0], todayJdn, lang)
        val subRight = CalendarSystem.formatNumericDate(secondary[1], todayJdn, lang)

        return composeSnapshot(
            primaryDateFull = CalendarSystem.formatFullDate(settings.calendarType, todayJdn, lang),
            subDateLeft = subLeft,
            subDateRight = subRight,
            occasionText = buildList {
                occs.firstOrNull()?.let { add(it.localizedTitle(lang)) }
                personal.firstOrNull()?.let {
                    add("${it.event.type.emoji} ${EventsRepository.formatMatchedLabel(it, settings.digitStyle, lang)}")
                }
            }.joinToString(" · "),
            isHoliday = isHoliday,
            times = times,
            nextSlot = next.slot,
            secondsUntil = next.secondsUntil,
            includeSeconds = includeSeconds,
            pinnedCountdownLine = pinnedCountdownLine,
            settings = settings
        )
    }

    fun buildSnapshotFromDetail(
        detail: DayDetailState,
        settings: UserSettings,
        nowMillis: Long,
        includeSeconds: Boolean = true,
        pinnedCountdownLine: String? = null
    ): MahnegarWidgetSnapshot {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val nowSec = cal.get(Calendar.HOUR_OF_DAY) * 3600 + cal.get(Calendar.MINUTE) * 60 + cal.get(Calendar.SECOND)
        val next = PrayerTimeCalculator.nextPrayerWithSeconds(
            todayTimes = detail.prayerTimes,
            tomorrowFajrMinutes = detail.tomorrowFajrMinutes,
            nowSecondsOfDay = nowSec,
            digitStyle = settings.digitStyle
        )
        val cell = detail.cell
        val lang = settings.language
        val occasionText = buildList {
            cell.occasions.firstOrNull()?.let { add(it.localizedTitle(lang)) }
            cell.personalEvents.firstOrNull()?.let {
                add("${it.event.type.emoji} ${EventsRepository.formatMatchedLabel(it, settings.digitStyle, lang)}")
            }
        }.joinToString(" · ")

        val secondary = CalendarSystem.otherCalendars(settings.calendarType)
        val subLeft = CalendarSystem.formatNumericDate(secondary[0], cell.jdn, lang)
        val subRight = CalendarSystem.formatNumericDate(secondary[1], cell.jdn, lang)

        return composeSnapshot(
            primaryDateFull = CalendarSystem.formatFullDate(settings.calendarType, cell.jdn, lang),
            subDateLeft = subLeft,
            subDateRight = subRight,
            occasionText = occasionText,
            isHoliday = cell.isHoliday,
            times = detail.prayerTimes,
            nextSlot = next.slot,
            secondsUntil = next.secondsUntil,
            includeSeconds = includeSeconds,
            pinnedCountdownLine = if (settings.showCountdownInWidget) pinnedCountdownLine else null,
            settings = settings
        )
    }

    private fun composeSnapshot(
        primaryDateFull: String,
        subDateLeft: String,
        subDateRight: String,
        occasionText: String,
        isHoliday: Boolean,
        times: com.example.prayer.DailyPrayerTimes,
        nextSlot: PrayerSlot,
        secondsUntil: Long,
        includeSeconds: Boolean,
        pinnedCountdownLine: String?,
        settings: UserSettings
    ): MahnegarWidgetSnapshot {
        val lang = settings.language
        val isRtl = lang.isRtl
        val targetName = PrayerTimeCalculator.slotLabel(nextSlot, lang)
        val durationStr = if (includeSeconds) {
            PrayerTimeCalculator.formatCountdownHMS(secondsUntil, settings.digitStyle)
        } else {
            val remMins = ((secondsUntil + 59L) / 60L).coerceAtLeast(1L)
            CalendarMath.formatDigits("%02d:%02d".format(remMins / 60L, remMins % 60L), settings.digitStyle)
        }
        val countdownText = AppStrings.forLanguage(lang).untilLabel(durationStr, targetName)

        val slotItems = orderedSlots.map { slot ->
            MahnegarWidgetSlotItem(
                slot = slot,
                shortLabel = PrayerTimeCalculator.slotShortLabel(slot, lang),
                formattedTime = PrayerTimeCalculator.formatTime24h(times.minutesFor(slot), settings.digitStyle),
                isHighlighted = slot == nextSlot
            )
        }

        val theme = MahnegarThemes.byId(settings.selectedThemeId)
        val appearance = resolveAppearance(settings, theme)
        val typography = resolveTypography(settings.widgetTextScale)

        return MahnegarWidgetSnapshot(
            appName = AppConstants.appNameShort(lang),
            locationLabel = settings.activeLocationLabel(),
            primaryDateFull = primaryDateFull,
            subDateLeft = subDateLeft,
            subDateRight = subDateRight,
            occasionText = occasionText,
            isHoliday = isHoliday,
            countdownText = countdownText,
            pinnedCountdownLine = pinnedCountdownLine?.takeIf { settings.showCountdownInWidget && it.isNotBlank() },
            slots = slotItems,
            language = lang,
            isRtl = isRtl,
            theme = theme,
            appearance = appearance,
            typography = typography
        )
    }

    /**
     * Renders the exact MahnegarRoyalWidgetCard visual appearance onto a crisp Bitmap
     * for the real Android home-screen AppWidget so preview and widget match 1:1.
     */
    fun renderBitmap(
        context: Context,
        snapshot: MahnegarWidgetSnapshot,
        widthPx: Int = 960
    ): Bitmap {
        val appearance = snapshot.appearance
        val typo = snapshot.typography
        val s = widthPx / 360f
        val pad = 16f * s
        val gap = 8f * s
        val hasOccasion = snapshot.occasionText.isNotBlank()
        val hasPinnedCountdown = !snapshot.pinnedCountdownLine.isNullOrBlank()

        val displaySemi: Typeface
        val displayMedium: Typeface
        val bodyReg: Typeface
        val bodySemi: Typeface
        val bodyBold: Typeface
        when (snapshot.language) {
            AppLanguage.PERSIAN -> {
                displaySemi = runCatching { ResourcesCompat.getFont(context, R.font.estedad_semibold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
                displayMedium = runCatching { ResourcesCompat.getFont(context, R.font.estedad_medium) }.getOrNull() ?: Typeface.DEFAULT_BOLD
                bodyReg = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn_regular) }.getOrNull() ?: Typeface.DEFAULT
                bodySemi = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn_semibold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
                bodyBold = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn_bold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
            }
            AppLanguage.ARABIC -> {
                val cairoBase = runCatching { ResourcesCompat.getFont(context, R.font.cairo) }.getOrNull() ?: Typeface.DEFAULT
                val cairoBold = Typeface.create(cairoBase, Typeface.BOLD)
                displaySemi = cairoBold
                displayMedium = cairoBase
                bodyReg = cairoBase
                bodySemi = cairoBold
                bodyBold = cairoBold
            }
            AppLanguage.ENGLISH -> {
                val jakartaBase = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) }.getOrNull() ?: Typeface.DEFAULT
                val jakartaBold = Typeface.create(jakartaBase, Typeface.BOLD)
                displaySemi = jakartaBold
                displayMedium = jakartaBase
                bodyReg = jakartaBase
                bodySemi = jakartaBold
                bodyBold = jakartaBold
            }
        }

        val headerH = (typo.wordmarkSp * 1.45f) * s
        val titleH = (typo.jalaliTitleSp * 1.42f) * s
        val subdatesH = (typo.subDatesSp * 1.45f) * s
        val occasionH = if (hasOccasion) (typo.occasionSp * 2.1f) * s else 0f
        val pinnedH = if (hasPinnedCountdown) (typo.pinnedCountdownSp * 2.0f) * s else 0f
        val countdownH = (typo.countdownSp * 2.15f) * s
        val gridRowH = typo.gridRowHeightDp * s
        val gridGap = 6f * s

        var totalH = pad * 2f + headerH + gap + titleH + gap + subdatesH + gap
        if (hasOccasion) totalH += occasionH + gap
        if (hasPinnedCountdown) totalH += pinnedH + gap
        totalH += countdownH + gap + gridRowH * 2f + gridGap
        val heightPx = totalH.toInt().coerceAtLeast(360)

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cardRect = RectF(2f * s, 2f * s, widthPx - 2f * s, heightPx - 2f * s)
        val cardRadius = appearance.cornerRadiusDp * s
        val innerRadius = appearance.innerRadiusDp * s
        val bgAlpha = appearance.bgAlpha
        val borderAlpha = (0.18f + 0.82f * bgAlpha).coerceIn(0f, 1f)

        if (bgAlpha > 0f) {
            val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, cardRect.top, 0f, cardRect.bottom,
                    applyAlpha(appearance.bgStartInt, bgAlpha),
                    applyAlpha(appearance.bgEndInt, bgAlpha),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardBgPaint)
        }

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f * s
            shader = LinearGradient(
                cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                intArrayOf(
                    applyAlpha(appearance.bgStartInt, borderAlpha),
                    applyAlpha(appearance.borderAccentInt, borderAlpha),
                    applyAlpha(appearance.borderColorInt, borderAlpha),
                    applyAlpha(appearance.bgStartInt, borderAlpha)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, borderPaint)

        fun applyOptionalShadow(paint: TextPaint) {
            if (appearance.needsTextShadow) {
                paint.setShadowLayer(4f * s, 0f, 1.4f * s, appearance.textShadowColorInt)
            }
        }

        var y = pad

        // 1) Top header row: Mahnegar logo + Wordmark + City
        val logoSize = (typo.wordmarkSp * 1.25f) * s
        val logoGap = 6f * s
        val logoBmp = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.mahnegar_logo)
        }.getOrNull()

        val wordmarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displaySemi
            textSize = typo.wordmarkSp * s
            color = appearance.accentInt
            textAlign = if (snapshot.isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
            applyOptionalShadow(this)
        }
        val cityPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodySemi
            textSize = typo.citySp * s
            color = appearance.textMutedInt
            textAlign = if (snapshot.isRtl) Paint.Align.LEFT else Paint.Align.RIGHT
            applyOptionalShadow(this)
        }
        val headerBaseline = y + headerH * 0.74f
        val logoTop = y + (headerH - logoSize) / 2f
        if (snapshot.isRtl) {
            var textX = widthPx - pad
            if (logoBmp != null) {
                val logoLeft = widthPx - pad - logoSize
                canvas.drawBitmap(logoBmp, null, RectF(logoLeft, logoTop, widthPx - pad, logoTop + logoSize), Paint(Paint.FILTER_BITMAP_FLAG))
                textX = logoLeft - logoGap
            }
            canvas.drawText(snapshot.appName, textX, headerBaseline, wordmarkPaint)
            canvas.drawText(snapshot.locationLabel, pad, headerBaseline, cityPaint)
        } else {
            var textX = pad
            if (logoBmp != null) {
                canvas.drawBitmap(logoBmp, null, RectF(pad, logoTop, pad + logoSize, logoTop + logoSize), Paint(Paint.FILTER_BITMAP_FLAG))
                textX = pad + logoSize + logoGap
            }
            canvas.drawText(snapshot.appName, textX, headerBaseline, wordmarkPaint)
            canvas.drawText(snapshot.locationLabel, widthPx - pad, headerBaseline, cityPaint)
        }
        logoBmp?.recycle()
        y += headerH + gap

        // 2) Active calendar weekday + full date
        val innerW = widthPx - pad * 2f
        val primaryDatePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayMedium
            isFakeBoldText = true
            textSize = typo.jalaliTitleSp * s
            color = appearance.textPrimaryInt
            textAlign = Paint.Align.CENTER
            applyOptionalShadow(this)
        }
        val measuredTitleW = primaryDatePaint.measureText(snapshot.primaryDateFull)
        if (measuredTitleW > innerW && measuredTitleW > 0f) {
            primaryDatePaint.textSize = primaryDatePaint.textSize * (innerW / measuredTitleW) * 0.96f
        }
        canvas.drawText(snapshot.primaryDateFull, widthPx / 2f, y + titleH * 0.76f, primaryDatePaint)
        y += titleH + gap

        // 3) Other two numeric dates
        val subDatePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodySemi
            textSize = typo.subDatesSp * s
            color = appearance.textPrimaryInt
            textAlign = Paint.Align.CENTER
            applyOptionalShadow(this)
        }
        val subLine = if (snapshot.isRtl) {
            "\u2066${snapshot.subDateLeft}\u2069  •  \u2066${snapshot.subDateRight}\u2069"
        } else {
            "${snapshot.subDateLeft}  •  ${snapshot.subDateRight}"
        }
        val subW = subDatePaint.measureText(subLine)
        if (subW > innerW && subW > 0f) {
            subDatePaint.textSize = subDatePaint.textSize * (innerW / subW) * 0.96f
        }
        canvas.drawText(subLine, widthPx / 2f, y + subdatesH * 0.76f, subDatePaint)
        y += subdatesH + gap

        // 4) Occasion pill if present
        if (hasOccasion) {
            val occRect = RectF(pad, y, widthPx - pad, y + occasionH)
            if (bgAlpha > 0f) {
                val occBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = applyAlpha(appearance.chipBgColorInt, bgAlpha)
                }
                canvas.drawRoundRect(occRect, innerRadius, innerRadius, occBg)
            }
            val occStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1f * s
                color = applyAlpha(appearance.chipBorderColorInt, max(0.35f, bgAlpha))
            }
            canvas.drawRoundRect(occRect, innerRadius, innerRadius, occStroke)

            val occPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = bodySemi
                textSize = typo.occasionSp * s
                color = if (snapshot.isHoliday) appearance.holidayInt else appearance.textPrimaryInt
                textAlign = Paint.Align.CENTER
                applyOptionalShadow(this)
            }
            val clipped = elideText(snapshot.occasionText, occPaint, occRect.width() - 20f * s)
            canvas.drawText(clipped, widthPx / 2f, occRect.centerY() + occPaint.textSize * 0.34f, occPaint)
            y += occasionH + gap
        }

        // Optional 1-line pinned countdown pill
        if (hasPinnedCountdown) {
            val pinRect = RectF(pad, y, widthPx - pad, y + pinnedH)
            if (bgAlpha > 0f) {
                val pinBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = applyAlpha(appearance.chipBgColorInt, bgAlpha)
                }
                canvas.drawRoundRect(pinRect, innerRadius, innerRadius, pinBg)
            }
            val pinStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1f * s
                color = applyAlpha(appearance.accentInt, max(0.40f, bgAlpha))
            }
            canvas.drawRoundRect(pinRect, innerRadius, innerRadius, pinStroke)
            val pinPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = bodySemi
                textSize = typo.pinnedCountdownSp * s
                color = appearance.accentInt
                textAlign = Paint.Align.CENTER
                applyOptionalShadow(this)
            }
            val clippedPin = elideText(snapshot.pinnedCountdownLine.orEmpty(), pinPaint, pinRect.width() - 20f * s)
            canvas.drawText(clippedPin, widthPx / 2f, pinRect.centerY() + pinPaint.textSize * 0.34f, pinPaint)
            y += pinnedH + gap
        }

        // 5) Countdown banner pill
        val cdRect = RectF(pad, y, widthPx - pad, y + countdownH)
        val cdAlpha = max(bgAlpha, 0.14f)
        val cdBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cdRect.left, cdRect.top, cdRect.right, cdRect.top,
                applyAlpha(appearance.countdownStartInt, cdAlpha),
                applyAlpha(appearance.countdownEndInt, cdAlpha),
                Shader.TileMode.CLAMP
            )
        }
        val cdStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * s
            color = applyAlpha(appearance.goldInt, max(0.45f, bgAlpha))
        }
        canvas.drawRoundRect(cdRect, innerRadius, innerRadius, cdBg)
        canvas.drawRoundRect(cdRect, innerRadius, innerRadius, cdStroke)

        val cdPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBold
            textSize = typo.countdownSp * s
            color = appearance.textPrimaryInt
            textAlign = Paint.Align.CENTER
            applyOptionalShadow(this)
        }
        canvas.drawText(
            elideText(snapshot.countdownText, cdPaint, cdRect.width() - 20f * s),
            widthPx / 2f,
            cdRect.centerY() + cdPaint.textSize * 0.34f,
            cdPaint
        )
        y += countdownH + gap

        // 6) 2 rows x 3 cols prayer grid (matching RTL order when Persian/Arabic)
        val cellW = (innerW - gridGap * 2f) / 3f
        val rows = snapshot.slots.chunked(3)
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodySemi
            textSize = typo.slotLabelSp * s
            color = appearance.textMutedInt
            textAlign = Paint.Align.CENTER
            applyOptionalShadow(this)
        }
        val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBold
            textSize = typo.slotTimeSp * s
            textAlign = Paint.Align.CENTER
            applyOptionalShadow(this)
        }

        rows.forEachIndexed { rIdx, rowItems ->
            val rowTop = y + rIdx * (gridRowH + gridGap)
            rowItems.forEachIndexed { cIdx, item ->
                val visualCol = if (snapshot.isRtl) (2 - cIdx) else cIdx
                val left = pad + visualCol * (cellW + gridGap)
                val cellRect = RectF(left, rowTop, left + cellW, rowTop + gridRowH)

                val chipFillAlpha = if (item.isHighlighted) max(bgAlpha, 0.18f) else bgAlpha
                if (chipFillAlpha > 0f) {
                    val cellBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = applyAlpha(
                            if (item.isHighlighted) appearance.highlightChipBgColorInt else appearance.chipBgColorInt,
                            chipFillAlpha
                        )
                    }
                    canvas.drawRoundRect(cellRect, innerRadius, innerRadius, cellBg)
                }
                val cellStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (if (item.isHighlighted) 1.4f else 0.9f) * s
                    color = applyAlpha(
                        if (item.isHighlighted) appearance.highlightChipBorderColorInt else appearance.chipBorderColorInt,
                        max(0.35f, bgAlpha)
                    )
                }
                canvas.drawRoundRect(cellRect, innerRadius, innerRadius, cellStroke)

                labelPaint.typeface = if (item.isHighlighted) bodyBold else bodyReg
                timePaint.color = if (item.isHighlighted) appearance.accentInt else appearance.textPrimaryInt

                canvas.drawText(
                    elideText(item.shortLabel, labelPaint, cellRect.width() - 8f * s),
                    cellRect.centerX(),
                    cellRect.top + gridRowH * 0.40f,
                    labelPaint
                )
                canvas.drawText(
                    item.formattedTime,
                    cellRect.centerX(),
                    cellRect.top + gridRowH * 0.80f,
                    timePaint
                )
            }
        }

        return bitmap
    }

    private fun elideText(text: String, paint: TextPaint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end.coerceAtLeast(1)) + "…"
    }
}

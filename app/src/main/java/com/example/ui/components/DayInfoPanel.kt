package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Brightness3
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.DigitStyle
import com.example.calendar.JalaliDate
import com.example.data.EventsRepository
import com.example.data.PersonalEvent
import com.example.data.UserSettings
import com.example.prayer.PrayerSlot
import com.example.prayer.PrayerTimeCalculator
import com.example.ui.DayDetailState
import com.example.ui.theme.EstedadFontFamily
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.LocalTextScale
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.VazirmatnFontFamily
import com.example.weather.DailyForecast
import com.example.weather.WeatherUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Natural-height themed info panel directly below the calendar grid inside the single unified page scroll.
 * Order: City row -> 7-day weather strip -> selected-day weather summary ->
 * prayer & sun times -> official occasions -> daily note -> personal events.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun DayInfoPanel(
    detail: DayDetailState,
    todayJdn: Int,
    settings: UserSettings,
    weatherState: WeatherUiState,
    forecastMap: Map<Int, DailyForecast>,
    noteDraft: String,
    focusNoteNonce: Int,
    cqw: Float,
    reduceMotion: Boolean,
    onNoteDraftChange: (String) -> Unit,
    onSelectWeatherDay: (Int) -> Unit,
    onRefreshWeather: () -> Unit,
    onOpenCitySelector: () -> Unit,
    onSaveNote: (JalaliDate, String) -> Unit,
    onDeleteNote: (JalaliDate) -> Unit,
    onOpenAddEvent: () -> Unit,
    onOpenEditEvent: (PersonalEvent) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onOpenConverter: () -> Unit,
    onOpenOccasions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalMahnegarTheme.current
    val lang = settings.language
    val scale = LocalTextScale.current
    val isRtl = lang == AppLanguage.PERSIAN

    var nowTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(detail.cell.isToday) {
        if (detail.cell.isToday) {
            while (true) {
                nowTick = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    val liveCountdown = remember(detail.cell.isToday, detail.prayerTimes, detail.tomorrowFajrMinutes, nowTick, settings.digitStyle) {
        if (!detail.cell.isToday) {
            null
        } else {
            val cal = Calendar.getInstance().apply { timeInMillis = nowTick }
            val nowSec = cal.get(Calendar.HOUR_OF_DAY) * 3600 +
                cal.get(Calendar.MINUTE) * 60 +
                cal.get(Calendar.SECOND)
            PrayerTimeCalculator.nextPrayerWithSeconds(
                todayTimes = detail.prayerTimes,
                tomorrowFajrMinutes = detail.tomorrowFajrMinutes,
                nowSecondsOfDay = nowSec,
                digitStyle = settings.digitStyle
            )
        }
    }

    var showDeleteNoteConfirm by remember { mutableStateOf(false) }
    var deleteEventCandidate by remember { mutableStateOf<PersonalEvent?>(null) }

    val cell = detail.cell
    val times = detail.prayerTimes
    val selectedForecast = forecastMap[cell.jdn]

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Box(
            modifier = modifier
                .shadow(10.dp, RoundedCornerShape(20.dp), ambientColor = theme.shadowColor, spotColor = theme.shadowColor)
                .clip(RoundedCornerShape(20.dp))
                .background(theme.panelBg)
                .border(1.4.dp, theme.panelBorder, RoundedCornerShape(20.dp))
                .padding(horizontal = (2.4f * cqw).dp, vertical = (1.8f * cqw).dp)
                .testTag("day_info_panel")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy((1.6f * cqw).dp)
            ) {
                // 1) Shared City Selector («تهران ▾») + quick action chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(theme.cardBg)
                            .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenCitySelector)
                            .testTag("panel_city_selector")
                            .padding(horizontal = (2.2f * cqw).dp, vertical = (1.0f * cqw).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = theme.accent,
                            modifier = Modifier.size((4.0f * cqw).dp.coerceIn(15.dp, 20.dp))
                        )
                        Spacer(modifier = Modifier.width((0.8f * cqw).dp))
                        Text(
                            text = "${settings.activeLocationLabel()} ▾",
                            style = TextStyle(
                                fontFamily = VazirmatnFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = ((3.8f * cqw) * scale).coerceAtLeast(13f).sp,
                                color = theme.textPrimary
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy((1.2f * cqw).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniThemedActionChip(
                            label = if (isRtl) "مبدل" else "Convert",
                            cqw = cqw,
                            scale = scale,
                            tag = "panel_open_converter",
                            onClick = onOpenConverter
                        )
                        MiniThemedActionChip(
                            label = if (isRtl) "مناسبت‌ها" else "Occasions",
                            cqw = cqw,
                            scale = scale,
                            tag = "panel_open_occasions",
                            onClick = onOpenOccasions
                        )
                    }
                }

                if (weatherState is WeatherUiState.Ready && weatherState.snapshot.isFromCacheFallback) {
                    val timeLabel = formatUpdatedTime(weatherState.snapshot.updatedAtMillis, settings.digitStyle)
                    Text(
                        text = if (isRtl) "آخرین به‌روزرسانی هواشناسی: $timeLabel" else "Weather updated: $timeLabel",
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontSize = ((3.4f * cqw) * scale).coerceAtLeast(12f).sp,
                            color = theme.textMuted
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 2) 7-Day Weather Strip
                WeatherForecastStrip(
                    weatherState = weatherState,
                    todayJdn = todayJdn,
                    selectedJdn = cell.jdn,
                    digitStyle = settings.digitStyle,
                    language = lang,
                    cqw = cqw,
                    scale = scale,
                    reduceMotion = reduceMotion,
                    onSelectDay = onSelectWeatherDay,
                    onRetry = onRefreshWeather
                )

                // 3) Selected Day Weather Summary
                if (selectedForecast != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(theme.cardBg)
                            .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = (2.2f * cqw).dp, vertical = (1.1f * cqw).dp)
                            .testTag("selected_day_weather_summary"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RoyalWeatherIcon(
                                kind = selectedForecast.kind,
                                outlineColor = theme.textPrimary,
                                modifier = Modifier.size((7.2f * cqw).dp.coerceIn(26.dp, 36.dp))
                            )
                            Spacer(modifier = Modifier.width((1.4f * cqw).dp))
                            Text(
                                text = selectedForecast.kind.label(lang),
                                style = TextStyle(
                                    fontFamily = VazirmatnFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = ((3.8f * cqw) * scale).coerceAtLeast(13f).sp,
                                    color = theme.textPrimary
                                ),
                                maxLines = 1
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((1.5f * cqw).dp)
                        ) {
                            if (selectedForecast.precipProbability > 20) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.WaterDrop,
                                        contentDescription = null,
                                        tint = theme.accent,
                                        modifier = Modifier.size((3.8f * cqw).dp.coerceIn(14.dp, 18.dp))
                                    )
                                    Text(
                                        text = "${CalendarMath.formatInt(selectedForecast.precipProbability, settings.digitStyle)}${if (isRtl) "٪" else "%"}",
                                        style = TextStyle(
                                            fontFamily = VazirmatnFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                                            fontFeatureSettings = "tnum",
                                            color = theme.accent
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = formatTempPair(selectedForecast.maxTempC, selectedForecast.minTempC, settings.digitStyle),
                                    style = TextStyle(
                                        fontFamily = VazirmatnFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = ((3.8f * cqw) * scale).coerceAtLeast(13f).sp,
                                        fontFeatureSettings = "tnum",
                                        color = theme.textPrimary
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // 4) Prayer & sun times
                Column(verticalArrangement = Arrangement.spacedBy((1.0f * cqw).dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isRtl) "اوقات شرعی" else "Prayer & Sun Times",
                            style = TextStyle(
                                fontFamily = EstedadFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = ((3.9f * cqw) * scale).coerceAtLeast(14f).sp,
                                color = theme.textPrimary
                            )
                        )
                        if (liveCountdown != null) {
                            val hms = PrayerTimeCalculator.formatCountdownHMS(
                                liveCountdown.secondsUntil,
                                settings.digitStyle
                            )
                            val slotName = PrayerTimeCalculator.slotLabel(liveCountdown.slot, lang)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(theme.accentSoft)
                                    .border(1.dp, theme.accent.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = (2.0f * cqw).dp, vertical = (0.55f * cqw).dp)
                                    .testTag("live_prayer_countdown")
                            ) {
                                Text(
                                    text = if (isRtl) "$hms تا $slotName" else "$hms until $slotName",
                                    style = TextStyle(
                                        fontFamily = VazirmatnFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                                        fontFeatureSettings = "tnum",
                                        color = theme.textPrimary
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    val slots = listOf(
                        PrayerSlot.FAJR to Icons.Outlined.Brightness3,
                        PrayerSlot.SUNRISE to Icons.Outlined.WbTwilight,
                        PrayerSlot.DHUHR to Icons.Outlined.WbSunny,
                        PrayerSlot.SUNSET to Icons.Outlined.WbTwilight,
                        PrayerSlot.MAGHRIB to Icons.Outlined.NightsStay,
                        PrayerSlot.MIDNIGHT to Icons.Outlined.AutoAwesome
                    )

                    slots.chunked(2).forEach { rowSlots ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy((1.2f * cqw).dp)
                        ) {
                            rowSlots.forEach { (slot, icon) ->
                                val isUpcoming = liveCountdown?.slot == slot
                                CompactPrayerChip(
                                    icon = icon,
                                    label = PrayerTimeCalculator.slotLabel(slot, lang),
                                    time = PrayerTimeCalculator.formatTime24h(
                                        times.minutesFor(slot),
                                        settings.digitStyle
                                    ),
                                    isHighlighted = isUpcoming,
                                    cqw = cqw,
                                    scale = scale,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Text(
                        text = if (isRtl) {
                            "تاریخ‌های قمری ممکن است یک روز با رؤیت هلال تفاوت داشته باشند."
                        } else {
                            "Hijri dates may differ by one day depending on moon sighting."
                        },
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = ((3.1f * cqw) * scale).coerceAtLeast(11f).sp,
                            color = theme.textMuted
                        ),
                        modifier = Modifier
                            .padding(top = (0.3f * cqw).dp)
                            .testTag("hijri_sighting_disclaimer")
                    )
                }

                // 5) Official Occasions for selected day
                if (cell.occasions.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenOccasions),
                        horizontalArrangement = Arrangement.spacedBy((1.2f * cqw).dp),
                        verticalArrangement = Arrangement.spacedBy((0.9f * cqw).dp)
                    ) {
                        cell.occasions.forEach { occ ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (occ.isHoliday) theme.holidaySoft else theme.cardBg
                                    )
                                    .border(
                                        1.dp,
                                        if (occ.isHoliday) theme.holiday.copy(alpha = 0.5f) else theme.panelBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = (2.0f * cqw).dp, vertical = (0.8f * cqw).dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (occ.isHoliday) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(theme.holiday)
                                            .padding(horizontal = (1.4f * cqw).dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (isRtl) "تعطیل" else "Holiday",
                                            style = TextStyle(
                                                fontFamily = VazirmatnFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = ((3.4f * cqw) * scale).coerceAtLeast(12f).sp,
                                                color = Color.White
                                            )
                                        )
                                    }
                                    Spacer(modifier = Modifier.width((1.2f * cqw).dp))
                                }
                                Text(
                                    text = occ.localizedTitle(lang),
                                    style = TextStyle(
                                        fontFamily = VazirmatnFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = ((3.8f * cqw) * scale).coerceAtLeast(13f).sp,
                                        color = if (occ.isHoliday) theme.holiday else theme.textPrimary
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // 6) Daily personal note
                DailyNoteEditor(
                    date = cell.jalali,
                    persistedNote = detail.noteText,
                    draft = noteDraft,
                    focusRequestNonce = focusNoteNonce,
                    cqw = cqw,
                    scale = scale,
                    language = lang,
                    reduceMotion = reduceMotion,
                    onDraftChange = onNoteDraftChange,
                    onSaveNote = onSaveNote,
                    onRequestDelete = { showDeleteNoteConfirm = true },
                    modifier = Modifier.fillMaxWidth()
                )

                // 7) Personal Events
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(theme.cardBg)
                        .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = (2.2f * cqw).dp, vertical = (1.4f * cqw).dp),
                    verticalArrangement = Arrangement.spacedBy((1.0f * cqw).dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.EventAvailable,
                                contentDescription = null,
                                tint = theme.accent,
                                modifier = Modifier.size((4.2f * cqw).dp.coerceIn(16.dp, 22.dp))
                            )
                            Spacer(modifier = Modifier.width((0.9f * cqw).dp))
                            Text(
                                text = if (isRtl) "رویدادهای شخصی" else "Personal Events",
                                style = TextStyle(
                                    fontFamily = EstedadFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = ((3.9f * cqw) * scale).coerceAtLeast(14f).sp,
                                    color = theme.textPrimary
                                )
                            )
                        }

                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(theme.buttonBg)
                                .clickable(onClick = onOpenAddEvent)
                                .testTag("add_personal_event_button")
                                .padding(horizontal = (2.4f * cqw).dp, vertical = (1.0f * cqw).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = theme.buttonText,
                                modifier = Modifier.size((4.0f * cqw).dp.coerceIn(15.dp, 20.dp))
                            )
                            Spacer(modifier = Modifier.width((0.6f * cqw).dp))
                            Text(
                                text = if (isRtl) "افزودن رویداد" else "Add Event",
                                style = TextStyle(
                                    fontFamily = VazirmatnFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                                    color = theme.buttonText
                                )
                            )
                        }
                    }

                    if (cell.personalEvents.isEmpty()) {
                        Text(
                            text = if (isRtl) {
                                "برای این روز تولد، سالگرد یا یادآوری ثبت نشده است."
                            } else {
                                "No birthdays, anniversaries, or reminders for this day."
                            },
                            style = TextStyle(
                                fontFamily = VazirmatnFontFamily,
                                fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                                color = theme.textMuted
                            )
                        )
                    } else {
                        cell.personalEvents.forEach { matched ->
                            val ev = matched.event
                            val label = EventsRepository.formatMatchedLabel(matched, settings.digitStyle, lang)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(theme.surfaceSoft)
                                    .border(1.dp, theme.panelBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = (2.0f * cqw).dp, vertical = (1.0f * cqw).dp)
                                    .testTag("day_personal_event_${ev.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ev.type.emoji,
                                    fontSize = ((4.6f * cqw) * scale).coerceAtLeast(18f).sp,
                                    modifier = Modifier.padding(end = (1.2f * cqw).dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = label,
                                        style = TextStyle(
                                            fontFamily = VazirmatnFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = ((3.9f * cqw) * scale).coerceAtLeast(13f).sp,
                                            color = theme.textPrimary
                                        )
                                    )
                                    val metaParts = buildList {
                                        if (!ev.time.isNullOrBlank()) {
                                            add("⏰ ${CalendarMath.formatDigits(ev.time, settings.digitStyle)}")
                                        }
                                        if (ev.note.isNotBlank()) {
                                            add(ev.note)
                                        }
                                    }
                                    if (metaParts.isNotEmpty()) {
                                        Text(
                                            text = metaParts.joinToString(" · "),
                                            style = TextStyle(
                                                fontFamily = VazirmatnFontFamily,
                                                fontSize = ((3.5f * cqw) * scale).coerceAtLeast(12f).sp,
                                                color = theme.textMuted
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .clickable { onOpenEditEvent(ev) }
                                        .testTag("panel_edit_event_${ev.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = if (isRtl) "ویرایش رویداد" else "Edit Event",
                                        tint = theme.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .clickable { deleteEventCandidate = ev }
                                        .testTag("panel_delete_event_${ev.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = if (isRtl) "حذف رویداد" else "Delete Event",
                                        tint = theme.holiday,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteNoteConfirm) {
        Dialog(onDismissRequest = { showDeleteNoteConfirm = false }) {
            ThemedCard {
                Text(
                    text = if (isRtl) "حذف یادداشت" else "Delete Note",
                    fontFamily = EstedadFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = theme.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isRtl) "آیا از حذف یادداشت این روز مطمئن هستید؟" else "Delete this day's note?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RoyalPillButton(
                        text = if (isRtl) "انصراف" else "Cancel",
                        selected = false,
                        onClick = { showDeleteNoteConfirm = false },
                        modifier = Modifier.weight(1f)
                    )
                    RoyalPillButton(
                        text = if (isRtl) "حذف" else "Delete",
                        selected = true,
                        onClick = {
                            onDeleteNote(detail.cell.jalali)
                            onNoteDraftChange("")
                            showDeleteNoteConfirm = false
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "confirm_delete_note"
                    )
                }
            }
        }
    }

    deleteEventCandidate?.let { ev ->
        Dialog(onDismissRequest = { deleteEventCandidate = null }) {
            ThemedCard {
                Text(
                    text = if (isRtl) "حذف رویداد" else "Delete Event",
                    fontFamily = EstedadFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = theme.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isRtl) "آیا از حذف «${ev.title}» مطمئن هستید؟" else "Delete \"${ev.title}\"?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RoyalPillButton(
                        text = if (isRtl) "انصراف" else "Cancel",
                        selected = false,
                        onClick = { deleteEventCandidate = null },
                        modifier = Modifier.weight(1f)
                    )
                    RoyalPillButton(
                        text = if (isRtl) "حذف" else "Delete",
                        selected = true,
                        onClick = {
                            onDeleteEvent(ev.id)
                            deleteEventCandidate = null
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "confirm_delete_panel_event"
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherForecastStrip(
    weatherState: WeatherUiState,
    todayJdn: Int,
    selectedJdn: Int,
    digitStyle: DigitStyle,
    language: AppLanguage,
    cqw: Float,
    scale: Float,
    reduceMotion: Boolean,
    onSelectDay: (Int) -> Unit,
    onRetry: () -> Unit
) {
    val theme = LocalMahnegarTheme.current
    when (weatherState) {
        is WeatherUiState.Loading -> {
            val shimmerAlpha = if (reduceMotion) 0.55f else {
                val inf = rememberInfiniteTransition(label = "weather_shimmer")
                val v by inf.animateFloat(
                    initialValue = 0.35f,
                    targetValue = 0.85f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 850, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "shimmer_alpha"
                )
                v
            }
            val cardW = (20.0f * cqw).dp.coerceIn(72.dp, 98.dp)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weather_loading_strip"),
                horizontalArrangement = Arrangement.spacedBy((1.4f * cqw).dp)
            ) {
                items(7) {
                    Box(
                        modifier = Modifier
                            .width(cardW)
                            .height((22.0f * cqw).dp.coerceIn(82.dp, 112.dp))
                            .alpha(shimmerAlpha)
                            .clip(RoundedCornerShape(14.dp))
                            .background(theme.cardBg)
                            .border(0.8.dp, theme.panelBorder, RoundedCornerShape(14.dp))
                    )
                }
            }
        }

        is WeatherUiState.Error -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.cardBg)
                    .border(1.dp, theme.panelBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = (2.2f * cqw).dp, vertical = (1.4f * cqw).dp)
                    .testTag("weather_error_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (language == AppLanguage.PERSIAN) weatherState.messageFa else weatherState.messageEn,
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                        color = theme.textMuted
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width((1.2f * cqw).dp))
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.accentSoft)
                        .border(1.dp, theme.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onRetry)
                        .testTag("weather_retry_button")
                        .padding(horizontal = (2.0f * cqw).dp, vertical = (0.8f * cqw).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size((3.8f * cqw).dp.coerceIn(14.dp, 18.dp))
                    )
                    Spacer(modifier = Modifier.width((0.6f * cqw).dp))
                    Text(
                        text = if (language == AppLanguage.PERSIAN) "تلاش مجدد" else "Retry",
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                            color = theme.accent
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        is WeatherUiState.Ready -> {
            val cardW = (20.5f * cqw).dp.coerceIn(74.dp, 102.dp)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weather_7day_strip"),
                horizontalArrangement = Arrangement.spacedBy((1.3f * cqw).dp)
            ) {
                items(weatherState.snapshot.days, key = { it.jdn }) { day ->
                    val isToday = day.jdn == todayJdn
                    val isSelected = day.jdn == selectedJdn
                    val weekdayName = if (language == AppLanguage.PERSIAN) {
                        CalendarMath.weekdaysFaFull[day.dayOfWeek]
                    } else {
                        CalendarMath.weekdaysEnShort[day.dayOfWeek]
                    }

                    val bgColor = when {
                        isSelected -> theme.selectedHighlight
                        isToday -> theme.todayHighlight
                        else -> theme.cardBg
                    }
                    val borderColor = when {
                        isToday -> theme.todayRing
                        isSelected -> theme.accent
                        else -> theme.panelBorder
                    }
                    val borderWidth = if (isToday || isSelected) 1.6.dp else 1.dp

                    Box(
                        modifier = Modifier
                            .width(cardW)
                            .clip(RoundedCornerShape(16.dp))
                            .background(bgColor)
                            .border(borderWidth, borderColor, RoundedCornerShape(16.dp))
                            .clickable { onSelectDay(day.jdn) }
                            .testTag("weather_day_${day.jalali.day}")
                            .padding(horizontal = (1.0f * cqw).dp, vertical = (1.2f * cqw).dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy((0.5f * cqw).dp)
                        ) {
                            Text(
                                text = weekdayName,
                                style = TextStyle(
                                    fontFamily = VazirmatnFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = ((3.4f * cqw) * scale).coerceAtLeast(12f).sp,
                                    color = if (day.dayOfWeek == 6) theme.fridayColor else theme.textPrimary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = CalendarMath.formatInt(day.jalali.day, digitStyle),
                                style = TextStyle(
                                    fontFamily = VazirmatnFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = ((3.8f * cqw) * scale).coerceAtLeast(13f).sp,
                                    fontFeatureSettings = "tnum",
                                    color = if (isToday) theme.accent else theme.textPrimary
                                ),
                                maxLines = 1,
                                softWrap = false
                            )

                            RoyalWeatherIcon(
                                kind = day.kind,
                                outlineColor = theme.textPrimary,
                                modifier = Modifier.size((8.0f * cqw).dp.coerceIn(28.dp, 38.dp))
                            )

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = formatTempPair(day.maxTempC, day.minTempC, digitStyle),
                                    style = TextStyle(
                                        fontFamily = VazirmatnFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = ((3.7f * cqw) * scale).coerceAtLeast(13f).sp,
                                        fontFeatureSettings = "tnum",
                                        color = theme.textPrimary
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            if (day.precipProbability > 20) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WaterDrop,
                                        contentDescription = null,
                                        tint = theme.accent,
                                        modifier = Modifier.size((3.0f * cqw).dp.coerceIn(11.dp, 14.dp))
                                    )
                                    Text(
                                        text = "${CalendarMath.formatInt(day.precipProbability, digitStyle)}${if (language == AppLanguage.PERSIAN) "٪" else "%"}",
                                        style = TextStyle(
                                            fontFamily = VazirmatnFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = ((3.3f * cqw) * scale).coerceAtLeast(12f).sp,
                                            color = theme.accent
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
}

private fun formatTempPair(maxC: Int, minC: Int, digitStyle: DigitStyle): String {
    val maxStr = if (maxC < 0) "−${CalendarMath.formatInt(-maxC, digitStyle)}" else CalendarMath.formatInt(maxC, digitStyle)
    val minStr = if (minC < 0) "−${CalendarMath.formatInt(-minC, digitStyle)}" else CalendarMath.formatInt(minC, digitStyle)
    return "$maxStr°/$minStr°"
}

private fun formatUpdatedTime(updatedMillis: Long, digitStyle: DigitStyle): String {
    if (updatedMillis <= 0L) return ""
    val fmt = SimpleDateFormat("HH:mm", Locale.US)
    return CalendarMath.formatDigits(fmt.format(Date(updatedMillis)), digitStyle)
}

@Composable
private fun CompactPrayerChip(
    icon: ImageVector,
    label: String,
    time: String,
    isHighlighted: Boolean,
    cqw: Float,
    scale: Float,
    modifier: Modifier = Modifier
) {
    val theme = LocalMahnegarTheme.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isHighlighted) theme.accentSoft else theme.cardBg)
            .border(
                width = if (isHighlighted) 1.5.dp else 1.dp,
                color = if (isHighlighted) theme.accent else theme.panelBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = (2.0f * cqw).dp, vertical = (1.1f * cqw).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isHighlighted) theme.accent else theme.textMuted,
                modifier = Modifier.size((4.0f * cqw).dp.coerceIn(15.dp, 20.dp))
            )
            Spacer(modifier = Modifier.width((0.9f * cqw).dp))
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                    fontSize = ((3.7f * cqw) * scale).coerceAtLeast(13f).sp,
                    color = theme.textPrimary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width((0.8f * cqw).dp))
        Text(
            text = time,
            style = TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = ((4.4f * cqw) * scale).coerceAtLeast(15f).sp,
                fontFeatureSettings = "tnum",
                color = if (isHighlighted) theme.accent else theme.textPrimary
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DailyNoteEditor(
    date: JalaliDate,
    persistedNote: String,
    draft: String,
    focusRequestNonce: Int,
    cqw: Float,
    scale: Float,
    language: AppLanguage,
    reduceMotion: Boolean,
    onDraftChange: (String) -> Unit,
    onSaveNote: (JalaliDate, String) -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalMahnegarTheme.current
    val isRtl = language == AppLanguage.PERSIAN
    var showSavedBadge by remember(date) { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val hasChanges = draft != persistedNote

    LaunchedEffect(focusRequestNonce) {
        if (focusRequestNonce > 0) {
            focusRequester.requestFocus()
            keyboardController?.show()
            delay(120L)
            bringIntoViewRequester.bringIntoView()
        }
    }

    LaunchedEffect(showSavedBadge) {
        if (showSavedBadge) {
            delay(2000L)
            showSavedBadge = false
        }
    }

    Column(
        modifier = modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .clip(RoundedCornerShape(14.dp))
            .background(theme.cardBg)
            .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = (2.2f * cqw).dp, vertical = (1.3f * cqw).dp),
        verticalArrangement = Arrangement.spacedBy((1.0f * cqw).dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.EditNote,
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size((4.4f * cqw).dp.coerceIn(17.dp, 22.dp))
                )
                Spacer(modifier = Modifier.width((0.9f * cqw).dp))
                Text(
                    text = if (isRtl) "یادداشت روزانه" else "Daily Note",
                    style = TextStyle(
                        fontFamily = EstedadFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = ((3.9f * cqw) * scale).coerceAtLeast(14f).sp,
                        color = theme.textPrimary
                    )
                )
                Spacer(modifier = Modifier.width((1.4f * cqw).dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(theme.surfaceSoft)
                        .border(1.dp, theme.panelBorder, CircleShape)
                        .clickable {
                            focusRequester.requestFocus()
                            keyboardController?.show()
                            coroutineScope.launch {
                                delay(120L)
                                bringIntoViewRequester.bringIntoView()
                            }
                        }
                        .testTag("focus_note_plus_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = if (isRtl) "نوشتن یادداشت" else "Focus note",
                        tint = theme.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((1.0f * cqw).dp)
            ) {
                AnimatedVisibility(
                    visible = showSavedBadge,
                    enter = if (reduceMotion) EnterTransition.None else fadeIn(tween(200)),
                    exit = if (reduceMotion) ExitTransition.None else fadeOut(tween(450))
                ) {
                    Text(
                        text = if (isRtl) "ذخیره شد ✓" else "Saved ✓",
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                            color = SuccessMint
                        )
                    )
                }

                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (hasChanges) theme.buttonBg else theme.surfaceSoft)
                        .border(
                            1.dp,
                            if (hasChanges) theme.accent else theme.panelBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable(enabled = hasChanges) {
                            onSaveNote(date, draft)
                            showSavedBadge = true
                        }
                        .alpha(if (hasChanges) 1f else 0.55f)
                        .testTag("save_note_button")
                        .padding(horizontal = (2.4f * cqw).dp, vertical = (0.9f * cqw).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = if (hasChanges) theme.buttonText else theme.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isRtl) "ذخیره" else "Save",
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                            color = if (hasChanges) theme.buttonText else theme.textMuted
                        )
                    )
                }

                if (persistedNote.isNotBlank() || draft.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRequestDelete)
                            .testTag("delete_note_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = if (isRtl) "حذف یادداشت" else "Delete note",
                            tint = theme.holiday,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        val noteFontSizeSp = ((4.1f * cqw) * scale).coerceAtLeast(14f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .drawBehind {
                    val lineSpacing = 24.dp.toPx()
                    var y = lineSpacing
                    while (y < size.height) {
                        drawLine(
                            color = theme.panelBorder.copy(alpha = 0.68f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                        y += lineSpacing
                    }
                }
                .padding(top = 4.dp)
        ) {
            if (draft.isEmpty()) {
                Text(
                    text = if (isRtl) "برای این روز یادداشتی بنویس…" else "Write a note for this day…",
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontSize = noteFontSizeSp.sp,
                        lineHeight = (noteFontSizeSp * 1.6f).sp,
                        color = theme.textMuted.copy(alpha = 0.72f)
                    )
                )
            }
            BasicTextField(
                value = draft,
                onValueChange = onDraftChange,
                textStyle = TextStyle(
                    fontFamily = VazirmatnFontFamily,
                    fontSize = noteFontSizeSp.sp,
                    lineHeight = (noteFontSizeSp * 1.6f).sp,
                    color = theme.textPrimary
                ),
                cursorBrush = SolidColor(theme.accent),
                maxLines = Int.MAX_VALUE,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused) {
                            coroutineScope.launch {
                                delay(160L)
                                bringIntoViewRequester.bringIntoView()
                            }
                        }
                    }
                    .testTag("daily_note_input")
            )
        }
    }
}

@Composable
private fun MiniThemedActionChip(
    label: String,
    cqw: Float,
    scale: Float,
    tag: String,
    onClick: () -> Unit
) {
    val theme = LocalMahnegarTheme.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(theme.cardBg)
            .border(1.dp, theme.panelBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(horizontal = (2.2f * cqw).dp, vertical = (0.85f * cqw).dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                color = theme.accent
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

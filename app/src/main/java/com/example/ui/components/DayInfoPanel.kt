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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.CalendarSystem
import com.example.calendar.CalendarType
import com.example.calendar.DigitStyle
import com.example.calendar.JalaliDate
import com.example.data.CountdownsRepository
import com.example.data.EventType
import com.example.data.EventsRepository
import com.example.data.InputSanitizer
import com.example.data.PersonalEvent
import com.example.data.ResolvedCountdown
import com.example.data.UserSettings
import com.example.i18n.AppStrings
import com.example.prayer.DailyPrayerTimes
import com.example.prayer.PrayerSlot
import com.example.prayer.PrayerTimeCalculator
import com.example.ui.CalendarDayCell
import com.example.ui.DayDetailState
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.LocalTextScale
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.displayFontFamilyFor
import com.example.ui.theme.fontFamilyFor
import com.example.weather.DailyForecast
import com.example.weather.WeatherUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class SummaryOccasionChip(
    val title: String,
    val isHoliday: Boolean
)

/**
 * Compact, uncluttered Today summary card shown below the calendar grid on Tab 1 (Today):
 * 1) Selected Full Date + City Selector chip
 * 2) Pinned Countdown banner (when a countdown is pinned)
 * 3) Selected day's Occasions & Personal Events (up to 3 pills + "+N more" or "No occasions")
 * 4) Next Prayer + live countdown + 1-line weather summary -> navigates to Tab 2 (Prayer & Weather)
 * 5) Note preview (if non-blank) + CTA button -> navigates to Tab 4 (Notes)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeSummaryCard(
    detail: DayDetailState,
    settings: UserSettings,
    selectedForecast: DailyForecast?,
    nearestCountdown: ResolvedCountdown?,
    cqw: Float,
    onOpenCitySelector: () -> Unit,
    onOpenPrayerWeather: () -> Unit,
    onOpenOccasions: () -> Unit,
    onOpenNotesTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalMahnegarTheme.current
    val lang = settings.language
    val strings = remember(lang) { AppStrings.forLanguage(lang) }
    val scale = LocalTextScale.current
    val isRtl = lang.isRtl
    val bodyFont = fontFamilyFor(lang)
    val displayFont = displayFontFamilyFor(lang)

    val cell = detail.cell
    val selectedFullDate = remember(settings.calendarType, cell.jdn, lang) {
        CalendarSystem.formatFullDate(settings.calendarType, cell.jdn, lang)
    }

    val summaryChips = remember(cell.occasions, cell.personalEvents, settings.digitStyle, lang) {
        val official = cell.occasions.map { occ ->
            SummaryOccasionChip(title = occ.localizedTitle(lang), isHoliday = occ.isHoliday)
        }
        val personal = cell.personalEvents.map { matched ->
            val label = EventsRepository.formatMatchedLabel(matched, settings.digitStyle, lang)
            SummaryOccasionChip(title = "${matched.event.type.emoji} $label", isHoliday = false)
        }
        official + personal
    }

    var nextSlot by remember(cell.isToday, detail.prayerTimes, detail.tomorrowFajrMinutes) {
        val cal = Calendar.getInstance()
        val nowSec = cal.get(Calendar.HOUR_OF_DAY) * 3600 +
            cal.get(Calendar.MINUTE) * 60 +
            cal.get(Calendar.SECOND)
        mutableStateOf(
            if (cell.isToday) {
                PrayerTimeCalculator.nextPrayerWithSeconds(
                    todayTimes = detail.prayerTimes,
                    tomorrowFajrMinutes = detail.tomorrowFajrMinutes,
                    nowSecondsOfDay = nowSec,
                    digitStyle = settings.digitStyle
                ).slot
            } else {
                PrayerSlot.FAJR
            }
        )
    }
    LaunchedEffect(cell.isToday, detail.prayerTimes, detail.tomorrowFajrMinutes) {
        if (!cell.isToday) {
            nextSlot = PrayerSlot.FAJR
            return@LaunchedEffect
        }
        while (true) {
            val cal = Calendar.getInstance()
            val nowSec = cal.get(Calendar.HOUR_OF_DAY) * 3600 +
                cal.get(Calendar.MINUTE) * 60 +
                cal.get(Calendar.SECOND)
            val next = PrayerTimeCalculator.nextPrayerWithSeconds(
                todayTimes = detail.prayerTimes,
                tomorrowFajrMinutes = detail.tomorrowFajrMinutes,
                nowSecondsOfDay = nowSec,
                digitStyle = settings.digitStyle
            )
            nextSlot = next.slot
            delay(((next.secondsUntil + 1L).coerceAtLeast(1L)) * 1_000L)
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Box(
            modifier = modifier
                .shadow(10.dp, RoundedCornerShape(20.dp), ambientColor = theme.shadowColor, spotColor = theme.shadowColor)
                .clip(RoundedCornerShape(20.dp))
                .background(theme.panelBg)
                .border(1.4.dp, theme.panelBorder, RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("home_summary_card")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1) Selected Full Date + City Chip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedFullDate,
                        style = TextStyle(
                            fontFamily = displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = ((4.1f * cqw) * scale).coerceAtLeast(15f).sp,
                            color = theme.textPrimary
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )

                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(theme.cardBg)
                            .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenCitySelector)
                            .testTag("panel_city_selector")
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = strings.changeCity,
                            tint = theme.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${settings.activeLocationLabel()} ▾",
                            style = TextStyle(
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                                color = theme.textPrimary
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 2) Compact Pinned Countdown Banner (only when a countdown is pinned)
                if (nearestCountdown != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(theme.cardBg)
                            .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenOccasions)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("panel_countdown_summary"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.HourglassTop,
                                contentDescription = null,
                                tint = theme.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = nearestCountdown.countdown.title,
                                style = TextStyle(
                                    fontFamily = bodyFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = ((3.7f * cqw) * scale).coerceAtLeast(13.5f).sp,
                                    color = theme.textPrimary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = CountdownsRepository.formatCountdownRemaining(
                                nearestCountdown.daysRemaining,
                                settings.digitStyle,
                                lang
                            ),
                            style = TextStyle(
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                                fontFeatureSettings = "tnum",
                                color = theme.accent
                            ),
                            maxLines = 1
                        )
                    }
                }

                // 3) Occasions & Personal Events summary (max 3 chips + "+N more" or "No occasions")
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenOccasions)
                        .testTag("home_occasions_summary"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (summaryChips.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(theme.cardBg)
                                .border(1.dp, theme.panelBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = strings.noOccasionsShort,
                                style = TextStyle(
                                    fontFamily = bodyFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                                    color = theme.textMuted
                                ),
                                maxLines = 1
                            )
                        }
                    } else {
                        val visible = summaryChips.take(3)
                        val extraCount = summaryChips.size - visible.size
                        visible.forEach { chip ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (chip.isHoliday) theme.holidaySoft else theme.cardBg)
                                    .border(
                                        1.dp,
                                        if (chip.isHoliday) theme.holiday.copy(alpha = 0.5f) else theme.panelBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (chip.isHoliday) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(theme.holiday)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = strings.holidayBadge,
                                            style = TextStyle(
                                                fontFamily = bodyFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = ((3.4f * cqw) * scale).coerceAtLeast(13f).sp,
                                                color = Color.White
                                            )
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = chip.title,
                                    style = TextStyle(
                                        fontFamily = bodyFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = ((3.7f * cqw) * scale).coerceAtLeast(13f).sp,
                                        color = if (chip.isHoliday) theme.holiday else theme.textPrimary
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (extraCount > 0) {
                            val extraFormatted = CalendarMath.formatInt(extraCount, settings.digitStyle)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(theme.accentSoft)
                                    .border(1.dp, theme.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = strings.todayOccasionsMore(extraCount).let { raw ->
                                        raw.replace(extraCount.toString(), extraFormatted)
                                    },
                                    style = TextStyle(
                                        fontFamily = bodyFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                                        color = theme.accent
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // 4) Next Prayer + 1-line Weather Summary -> opens Tab 2 (Prayer & Weather)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .background(theme.cardBg)
                        .border(1.2.dp, theme.panelBorder, RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenPrayerWeather)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("home_prayer_weather_summary"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (nextSlot == PrayerSlot.FAJR || nextSlot == PrayerSlot.MAGHRIB || nextSlot == PrayerSlot.MIDNIGHT) {
                                    Icons.Outlined.NightsStay
                                } else {
                                    Icons.Outlined.WbSunny
                                },
                                contentDescription = null,
                                tint = theme.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val slotLabel = PrayerTimeCalculator.slotLabel(nextSlot, lang)
                            val slotTime = PrayerTimeCalculator.formatTime24h(
                                detail.prayerTimes.minutesFor(nextSlot),
                                settings.digitStyle
                            )
                            Text(
                                text = "$slotLabel · $slotTime",
                                style = TextStyle(
                                    fontFamily = bodyFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = ((3.8f * cqw) * scale).coerceAtLeast(14f).sp,
                                    fontFeatureSettings = "tnum",
                                    color = theme.textPrimary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (cell.isToday) {
                            IsolatedPrayerCountdownBadge(
                                prayerTimes = detail.prayerTimes,
                                tomorrowFajrMinutes = detail.tomorrowFajrMinutes,
                                digitStyle = settings.digitStyle,
                                language = lang,
                                cqw = cqw,
                                scale = scale
                            )
                        } else {
                            val dhuhrTime = PrayerTimeCalculator.formatTime24h(
                                detail.prayerTimes.minutesFor(PrayerSlot.DHUHR),
                                settings.digitStyle
                            )
                            Text(
                                text = "${PrayerTimeCalculator.slotLabel(PrayerSlot.DHUHR, lang)} · $dhuhrTime",
                                style = TextStyle(
                                    fontFamily = bodyFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                                    fontFeatureSettings = "tnum",
                                    color = theme.textMuted
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedForecast != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                RoyalWeatherIcon(
                                    kind = selectedForecast.kind,
                                    outlineColor = theme.textPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = selectedForecast.kind.label(lang),
                                    style = TextStyle(
                                        fontFamily = bodyFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                                        color = theme.textMuted
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = formatTempPair(
                                            selectedForecast.maxTempC,
                                            selectedForecast.minTempC,
                                            settings.digitStyle
                                        ),
                                        style = TextStyle(
                                            fontFamily = bodyFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = ((3.7f * cqw) * scale).coerceAtLeast(13.5f).sp,
                                            fontFeatureSettings = "tnum",
                                            color = theme.textPrimary
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = strings.openPrayerWeather,
                                style = TextStyle(
                                    fontFamily = bodyFont,
                                    fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                                    color = theme.textMuted
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(theme.accentSoft)
                                .clickable(onClick = onOpenPrayerWeather)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("open_prayer_weather_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strings.navPrayerWeather,
                                style = TextStyle(
                                    fontFamily = bodyFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = ((3.4f * cqw) * scale).coerceAtLeast(13f).sp,
                                    color = theme.accent
                                ),
                                maxLines = 1
                            )
                            Icon(
                                imageVector = if (isRtl) {
                                    Icons.AutoMirrored.Outlined.KeyboardArrowLeft
                                } else {
                                    Icons.AutoMirrored.Outlined.KeyboardArrowRight
                                },
                                contentDescription = strings.openPrayerWeather,
                                tint = theme.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // 5) Concise Note Preview (if any) + "Add note or event" CTA -> opens Tab 4 (Notes)
                if (detail.noteText.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(theme.cardBg)
                            .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenNotesTab)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("home_note_preview"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = strings.dailyNoteTitle,
                            tint = theme.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = detail.noteText.trim(),
                            style = TextStyle(
                                fontFamily = bodyFont,
                                fontSize = ((3.7f * cqw) * scale).coerceAtLeast(13.5f).sp,
                                color = theme.textPrimary
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .background(theme.surfaceSoft)
                        .border(1.2.dp, theme.accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenNotesTab)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("home_add_note_event_cta"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.addNoteOrEventCta,
                        style = TextStyle(
                            fontFamily = bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = ((3.8f * cqw) * scale).coerceAtLeast(14f).sp,
                            color = theme.accent
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun PersonalEventsSection(
    cell: CalendarDayCell,
    settings: UserSettings,
    cqw: Float,
    scale: Float,
    onOpenAddEvent: () -> Unit,
    onOpenEditEvent: (PersonalEvent) -> Unit,
    onRequestDeleteEvent: (PersonalEvent) -> Unit,
    onOpenCardMaker: (EventType, String, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalMahnegarTheme.current
    val lang = settings.language
    val strings = AppStrings.forLanguage(lang)
    val displayFont = displayFontFamilyFor(lang)
    val bodyFont = fontFamilyFor(lang)

    Column(
        modifier = modifier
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
                    text = strings.personalEventsTitle,
                    style = TextStyle(
                        fontFamily = displayFont,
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
                    text = strings.addEventShort,
                    style = TextStyle(
                        fontFamily = bodyFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                        color = theme.buttonText
                    )
                )
            }
        }

        if (cell.personalEvents.isEmpty()) {
            Text(
                text = when (lang) {
                    AppLanguage.PERSIAN -> "برای این روز تولد، سالگرد یا یادآوری ثبت نشده است."
                    AppLanguage.ARABIC -> "لا توجد أعياد ميلاد أو ذكريات أو تذكيرات مسجلة لهذا اليوم."
                    AppLanguage.ENGLISH -> "No birthdays, anniversaries, or reminders for this day."
                },
                style = TextStyle(
                    fontFamily = bodyFont,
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
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = ((3.9f * cqw) * scale).coerceAtLeast(13.5f).sp,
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
                                    fontFamily = bodyFont,
                                    fontSize = ((3.5f * cqw) * scale).coerceAtLeast(13f).sp,
                                    color = theme.textMuted
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (ev.type == EventType.BIRTHDAY || ev.type == EventType.WEDDING || ev.type == EventType.ANNIVERSARY) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable {
                                    val dateTxt = CalendarSystem.formatCompactDate(settings.calendarType, cell.jdn, lang)
                                    onOpenCardMaker(ev.type, ev.title, dateTxt)
                                }
                                .testTag("panel_card_event_${ev.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CardGiftcard,
                                contentDescription = strings.greetingCardLabel,
                                tint = theme.accent,
                                modifier = Modifier.size(18.dp)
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
                            contentDescription = strings.edit,
                            tint = theme.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { onRequestDeleteEvent(ev) }
                            .testTag("panel_delete_event_${ev.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = strings.delete,
                            tint = theme.holiday,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun WeatherForecastStrip(
    weatherState: WeatherUiState,
    calendarType: CalendarType,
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
    val strings = AppStrings.forLanguage(language)
    val bodyFont = fontFamilyFor(language)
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
                            .heightIn(min = (22.0f * cqw).dp.coerceIn(82.dp, 112.dp))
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
                    text = weatherState.localizedMessage(language),
                    style = TextStyle(
                        fontFamily = bodyFont,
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
                        text = strings.retry,
                        style = TextStyle(
                            fontFamily = bodyFont,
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
                    val calDay = CalendarSystem.dayOfMonthForJdn(calendarType, day.jdn)
                    val isWeekend = CalendarSystem.isWeekend(calendarType, day.dayOfWeek)
                    val weekdayName = if (language.isRtl) {
                        CalendarMath.weekdaysFull(language)[day.dayOfWeek]
                    } else {
                        CalendarMath.weekdaysShort(language)[day.dayOfWeek]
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
                            .testTag("weather_day_$calDay")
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
                                    fontFamily = bodyFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = ((3.4f * cqw) * scale).coerceAtLeast(13f).sp,
                                    color = if (isWeekend) theme.fridayColor else theme.textPrimary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = CalendarMath.formatInt(calDay, digitStyle),
                                style = TextStyle(
                                    fontFamily = bodyFont,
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
                                        fontFamily = bodyFont,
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
                                        text = "${CalendarMath.formatInt(day.precipProbability, digitStyle)}${if (language.isRtl) "٪" else "%"}",
                                        style = TextStyle(
                                            fontFamily = bodyFont,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = ((3.3f * cqw) * scale).coerceAtLeast(13f).sp,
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

internal fun formatTempPair(maxC: Int, minC: Int, digitStyle: DigitStyle): String {
    val maxStr = if (maxC < 0) "−${CalendarMath.formatInt(-maxC, digitStyle)}" else CalendarMath.formatInt(maxC, digitStyle)
    val minStr = if (minC < 0) "−${CalendarMath.formatInt(-minC, digitStyle)}" else CalendarMath.formatInt(minC, digitStyle)
    return "$maxStr°/$minStr°"
}

internal fun formatUpdatedTime(updatedMillis: Long, digitStyle: DigitStyle): String {
    if (updatedMillis <= 0L) return ""
    val fmt = SimpleDateFormat("HH:mm", Locale.US)
    return CalendarMath.formatDigits(fmt.format(Date(updatedMillis)), digitStyle)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DailyNoteEditor(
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
    val strings = AppStrings.forLanguage(language)
    val displayFont = displayFontFamilyFor(language)
    val bodyFont = fontFamilyFor(language)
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
                    text = strings.dailyNoteTitle,
                    style = TextStyle(
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = ((3.9f * cqw) * scale).coerceAtLeast(14f).sp,
                        color = theme.textPrimary
                    )
                )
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
                        text = strings.savedBadge,
                        style = TextStyle(
                            fontFamily = bodyFont,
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
                        text = strings.save,
                        style = TextStyle(
                            fontFamily = bodyFont,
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
                            contentDescription = strings.deleteNoteDesc,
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
                    text = strings.writeNoteHint,
                    style = TextStyle(
                        fontFamily = bodyFont,
                        fontSize = noteFontSizeSp.sp,
                        lineHeight = (noteFontSizeSp * 1.6f).sp,
                        color = theme.textMuted.copy(alpha = 0.72f)
                    )
                )
            }
            BasicTextField(
                value = draft,
                onValueChange = { raw ->
                    val cleaned = InputSanitizer
                        .stripUnsafeControlChars(raw, preserveNewlines = true)
                        .take(InputSanitizer.MAX_NOTE_LENGTH)
                    onDraftChange(cleaned)
                },
                textStyle = TextStyle(
                    fontFamily = bodyFont,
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
internal fun IsolatedPrayerCountdownBadge(
    prayerTimes: DailyPrayerTimes,
    tomorrowFajrMinutes: Double,
    digitStyle: DigitStyle,
    language: AppLanguage,
    cqw: Float,
    scale: Float
) {
    val theme = LocalMahnegarTheme.current
    val strings = AppStrings.forLanguage(language)
    val bodyFont = fontFamilyFor(language)
    var nowTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(prayerTimes, tomorrowFajrMinutes) {
        while (true) {
            nowTick = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    val liveCountdown = remember(prayerTimes, tomorrowFajrMinutes, nowTick, digitStyle) {
        val cal = Calendar.getInstance().apply { timeInMillis = nowTick }
        val nowSec = cal.get(Calendar.HOUR_OF_DAY) * 3600 +
            cal.get(Calendar.MINUTE) * 60 +
            cal.get(Calendar.SECOND)
        PrayerTimeCalculator.nextPrayerWithSeconds(
            todayTimes = prayerTimes,
            tomorrowFajrMinutes = tomorrowFajrMinutes,
            nowSecondsOfDay = nowSec,
            digitStyle = digitStyle
        )
    }
    val hms = PrayerTimeCalculator.formatCountdownHMS(liveCountdown.secondsUntil, digitStyle)
    val slotName = PrayerTimeCalculator.slotLabel(liveCountdown.slot, language)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(theme.accentSoft)
            .border(1.dp, theme.accent.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(horizontal = (2.0f * cqw).dp, vertical = (0.55f * cqw).dp)
            .testTag("live_prayer_countdown")
    ) {
        Text(
            text = strings.untilLabel(hms, slotName),
            style = TextStyle(
                fontFamily = bodyFont,
                fontWeight = FontWeight.Bold,
                fontSize = ((3.6f * cqw) * scale).coerceAtLeast(13f).sp,
                fontFeatureSettings = "tnum",
                color = theme.textPrimary
            ),
            maxLines = 1
        )
    }
}

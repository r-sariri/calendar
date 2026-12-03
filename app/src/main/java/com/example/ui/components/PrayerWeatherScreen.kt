package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Brightness3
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.CalendarSystem
import com.example.calendar.CalendarType
import com.example.data.UserSettings
import com.example.i18n.AppStrings
import com.example.prayer.PrayerSlot
import com.example.prayer.PrayerTimeCalculator
import com.example.ui.DayDetailState
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.LocalTextScale
import com.example.ui.theme.displayFontFamilyFor
import com.example.ui.theme.fontFamilyFor
import com.example.weather.DailyForecast
import com.example.weather.WeatherUiState
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun PrayerWeatherScreen(
    detail: DayDetailState,
    todayJdn: Int,
    settings: UserSettings,
    weatherState: WeatherUiState,
    forecastMap: Map<Int, DailyForecast>,
    reduceMotion: Boolean,
    bottomBarPadding: Dp,
    onSelectWeatherDay: (Int) -> Unit,
    onRefreshWeather: () -> Unit,
    onOpenCitySelector: () -> Unit
) {
    val theme = LocalMahnegarTheme.current
    val lang = settings.language
    val strings = remember(lang) { AppStrings.forLanguage(lang) }
    val scale = LocalTextScale.current
    val isRtl = lang.isRtl
    val displayFont = displayFontFamilyFor(lang)
    val bodyFont = fontFamilyFor(lang)

    var upcomingSlot by remember(detail.cell.isToday, detail.prayerTimes, detail.tomorrowFajrMinutes) {
        val cal = Calendar.getInstance()
        val nowSec = cal.get(Calendar.HOUR_OF_DAY) * 3600 +
            cal.get(Calendar.MINUTE) * 60 +
            cal.get(Calendar.SECOND)
        mutableStateOf(
            if (detail.cell.isToday) {
                PrayerTimeCalculator.nextPrayerWithSeconds(
                    todayTimes = detail.prayerTimes,
                    tomorrowFajrMinutes = detail.tomorrowFajrMinutes,
                    nowSecondsOfDay = nowSec,
                    digitStyle = settings.digitStyle
                ).slot
            } else {
                null
            }
        )
    }
    LaunchedEffect(detail.cell.isToday, detail.prayerTimes, detail.tomorrowFajrMinutes) {
        if (!detail.cell.isToday) {
            upcomingSlot = null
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
            upcomingSlot = next.slot
            delay(((next.secondsUntil + 1L).coerceAtLeast(1L)) * 1_000L)
        }
    }

    val cell = detail.cell
    val times = detail.prayerTimes
    val selectedForecast = forecastMap[cell.jdn]

    CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        ThemedScreenBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = bottomBarPadding + 16.dp
                    )
                    .testTag("prayer_weather_screen"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header: Title + City Selector + Refresh
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.navPrayerWeather,
                            fontFamily = displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = theme.backdropTextColor()
                        )
                        Text(
                            text = CalendarSystem.formatFullDate(settings.calendarType, cell.jdn, lang),
                            style = TextStyle(
                                fontFamily = bodyFont,
                                fontSize = 13.5.sp,
                                color = theme.backdropTextColor().copy(alpha = 0.88f)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(theme.cardBg)
                                .border(1.2.dp, theme.panelBorder, RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenCitySelector)
                                .testTag("prayer_weather_city_selector")
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = strings.changeCity,
                                tint = theme.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${settings.activeLocationLabel()} ▾",
                                style = TextStyle(
                                    fontFamily = bodyFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = theme.textPrimary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(theme.cardBg)
                                .border(1.2.dp, theme.panelBorder, CircleShape)
                                .clickable(onClick = onRefreshWeather)
                                .testTag("prayer_weather_refresh_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = strings.retry,
                                tint = theme.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Prayer Times & Countdown Card
                ThemedCard(showAccentDivider = false) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (cell.isToday) strings.todayPrayerTimes else strings.dayPrayerTimes,
                                fontFamily = displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = theme.textPrimary
                            )
                            if (cell.isToday) {
                                IsolatedPrayerCountdownBadge(
                                    prayerTimes = detail.prayerTimes,
                                    tomorrowFajrMinutes = detail.tomorrowFajrMinutes,
                                    digitStyle = settings.digitStyle,
                                    language = lang,
                                    cqw = 3.8f,
                                    scale = scale
                                )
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

                        // Full-label 3 rows x 2 columns prayer grid
                        slots.chunked(2).forEach { rowSlots ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowSlots.forEach { (slot, icon) ->
                                    PrayerGridTile(
                                        icon = icon,
                                        label = PrayerTimeCalculator.slotLabel(slot, lang),
                                        time = PrayerTimeCalculator.formatTime24h(
                                            times.minutesFor(slot),
                                            settings.digitStyle
                                        ),
                                        isHighlighted = upcomingSlot == slot,
                                        language = lang,
                                        scale = scale,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (settings.calendarType == CalendarType.HIJRI) {
                            Text(
                                text = strings.hijriCaveat,
                                style = TextStyle(
                                    fontFamily = bodyFont,
                                    fontSize = 13.sp,
                                    color = theme.textMuted
                                ),
                                modifier = Modifier.testTag("hijri_sighting_disclaimer")
                            )
                        }
                    }
                }

                // 7-Day Weather Card
                ThemedCard(showAccentDivider = false) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.forecast7Day,
                                fontFamily = displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = theme.textPrimary
                            )
                            if (weatherState is WeatherUiState.Ready && weatherState.snapshot.updatedAtMillis > 0L) {
                                val timeLabel = formatUpdatedTime(weatherState.snapshot.updatedAtMillis, settings.digitStyle)
                                Text(
                                    text = "${strings.hourlyUpdatedPrefix}$timeLabel",
                                    style = TextStyle(
                                        fontFamily = bodyFont,
                                        fontSize = 13.sp,
                                        color = theme.textMuted
                                    ),
                                    modifier = Modifier.testTag("weather_last_updated_text")
                                )
                            }
                        }

                        WeatherForecastStrip(
                            weatherState = weatherState,
                            calendarType = settings.calendarType,
                            todayJdn = todayJdn,
                            selectedJdn = cell.jdn,
                            digitStyle = settings.digitStyle,
                            language = lang,
                            cqw = 3.8f,
                            scale = scale,
                            reduceMotion = reduceMotion,
                            onSelectDay = onSelectWeatherDay,
                            onRetry = onRefreshWeather
                        )

                        if (selectedForecast != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(theme.surfaceSoft)
                                    .border(1.dp, theme.panelBorder, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("selected_day_weather_summary"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RoyalWeatherIcon(
                                        kind = selectedForecast.kind,
                                        outlineColor = theme.textPrimary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = selectedForecast.kind.label(lang),
                                        style = TextStyle(
                                            fontFamily = bodyFont,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 15.sp,
                                            color = theme.textPrimary
                                        )
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (selectedForecast.precipProbability > 20) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.WaterDrop,
                                                contentDescription = null,
                                                tint = theme.accent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(
                                                text = "${CalendarMath.formatInt(selectedForecast.precipProbability, settings.digitStyle)}${if (isRtl) "٪" else "%"}",
                                                style = TextStyle(
                                                    fontFamily = bodyFont,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.5.sp,
                                                    color = theme.accent
                                                )
                                            )
                                        }
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = formatTempPair(selectedForecast.maxTempC, selectedForecast.minTempC, settings.digitStyle),
                                            style = TextStyle(
                                                fontFamily = bodyFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                fontFeatureSettings = "tnum",
                                                color = theme.textPrimary
                                            )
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
}

@Composable
private fun PrayerGridTile(
    icon: ImageVector,
    label: String,
    time: String,
    isHighlighted: Boolean,
    language: AppLanguage,
    scale: Float,
    modifier: Modifier = Modifier
) {
    val theme = LocalMahnegarTheme.current
    val bodyFont = fontFamilyFor(language)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isHighlighted) theme.accentSoft else theme.surfaceSoft)
            .border(
                width = if (isHighlighted) 1.6.dp else 1.dp,
                color = if (isHighlighted) theme.accent else theme.panelBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isHighlighted) theme.accent else theme.textMuted,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = bodyFont,
                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                    fontSize = (14f * scale).coerceAtLeast(13.5f).sp,
                    color = theme.textPrimary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = time,
            style = TextStyle(
                fontFamily = bodyFont,
                fontWeight = FontWeight.Bold,
                fontSize = (20f * scale).coerceAtLeast(18f).sp,
                fontFeatureSettings = "tnum",
                color = if (isHighlighted) theme.accent else theme.textPrimary
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

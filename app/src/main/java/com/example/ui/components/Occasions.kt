package com.example.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.data.DatedOccasion
import com.example.data.UserSettings
import com.example.ui.theme.LocalMahnegarTheme

private enum class OccasionFilter { UPCOMING, HOLIDAYS_ONLY, THIS_MONTH }

@Composable
fun Occasions(
    settings: UserSettings,
    displayedYear: Int,
    displayedMonth: Int,
    upcomingOccasions: List<DatedOccasion>,
    monthOccasions: List<DatedOccasion>,
    onSelectDate: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val theme = LocalMahnegarTheme.current
    val lang = settings.language
    val dir = if (lang == AppLanguage.PERSIAN) LayoutDirection.Rtl else LayoutDirection.Ltr
    var filter by remember { mutableStateOf(OccasionFilter.UPCOMING) }

    val itemsToShow = remember(filter, upcomingOccasions, monthOccasions) {
        when (filter) {
            OccasionFilter.UPCOMING -> upcomingOccasions
            OccasionFilter.HOLIDAYS_ONLY -> upcomingOccasions.filter { dated ->
                dated.occasions.any { it.isHoliday }
            }
            OccasionFilter.THIS_MONTH -> monthOccasions
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides dir) {
        ThemedScreenBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                RoyalTopBar(
                    title = if (lang == AppLanguage.PERSIAN) "مناسبت‌ها و تعطیلات" else "Holidays & Occasions",
                    subtitle = if (lang == AppLanguage.PERSIAN) "تقویم رسمی ایران" else "Official Iranian Calendar",
                    onBack = onBack,
                    backContentDescription = if (lang == AppLanguage.PERSIAN) "بازگشت" else "Back"
                )

                // Filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RoyalPillButton(
                        text = if (lang == AppLanguage.PERSIAN) "پیش‌رو" else "Upcoming",
                        selected = filter == OccasionFilter.UPCOMING,
                        onClick = { filter = OccasionFilter.UPCOMING },
                        modifier = Modifier.weight(1f),
                        testTag = "filter_upcoming"
                    )
                    RoyalPillButton(
                        text = if (lang == AppLanguage.PERSIAN) "تعطیلات" else "Holidays",
                        selected = filter == OccasionFilter.HOLIDAYS_ONLY,
                        onClick = { filter = OccasionFilter.HOLIDAYS_ONLY },
                        modifier = Modifier.weight(1f),
                        testTag = "filter_holidays"
                    )
                    RoyalPillButton(
                        text = if (lang == AppLanguage.PERSIAN) {
                            CalendarMath.jalaliMonthsFa[displayedMonth - 1]
                        } else {
                            CalendarMath.jalaliMonthsEn[displayedMonth - 1]
                        },
                        selected = filter == OccasionFilter.THIS_MONTH,
                        onClick = { filter = OccasionFilter.THIS_MONTH },
                        modifier = Modifier.weight(1f),
                        testTag = "filter_month"
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(itemsToShow, key = { it.jdn }) { dated ->
                        val hasOfficialHoliday = dated.occasions.any { it.isHoliday }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    if (hasOfficialHoliday) theme.holidaySoft.copy(alpha = 0.94f) else theme.cardBg
                                )
                                .border(
                                    1.5.dp,
                                    if (hasOfficialHoliday) theme.holiday.copy(alpha = 0.45f) else theme.panelBorder,
                                    RoundedCornerShape(22.dp)
                                )
                                .clickable { onSelectDate(dated.jdn) }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = CalendarMath.formatFullJalali(dated.jalali, dated.jdn, settings.digitStyle, lang),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (hasOfficialHoliday) theme.holiday else theme.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val greg = CalendarMath.jdnToGregorian(dated.jdn)
                                    val hijriStr = CalendarMath.formatHijriNumeric(dated.hijri, settings.digitStyle)
                                    val gregStr = CalendarMath.formatDigits(
                                        CalendarMath.formatGregorianNumeric(greg),
                                        settings.digitStyle
                                    )
                                    Text(
                                        text = "\u2066$hijriStr\u2069 · \u2066$gregStr\u2069",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = theme.textMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                dated.occasions.forEach { occ ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (occ.isHoliday) theme.holiday else theme.accent)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = occ.localizedTitle(lang),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (occ.isHoliday) theme.holiday else theme.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (occ.isHoliday) {
                                            Text(
                                                text = if (lang == AppLanguage.PERSIAN) "تعطیل رسمی" else "Holiday",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = theme.holiday
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

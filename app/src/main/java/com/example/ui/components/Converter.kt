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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppConstants
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.DigitStyle
import com.example.calendar.GregorianDate
import com.example.calendar.HijriCalendarType
import com.example.calendar.HijriDate
import com.example.calendar.JalaliDate
import com.example.data.UserSettings
import com.example.ui.theme.EstedadFontFamily
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.SuccessMint

@Composable
fun Converter(
    settings: UserSettings,
    initialJdn: Int,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val theme = LocalMahnegarTheme.current
    val lang = settings.language
    val clipboard = LocalClipboardManager.current

    // Pivot internally on GregorianDate using CalendarMath's explicit conversion functions
    var currentGregorian by remember {
        mutableStateOf(CalendarMath.jdnToGregorian(initialJdn))
    }
    var copiedNotice by remember { mutableStateOf(false) }

    val jalali = CalendarMath.gregorianToJalali(currentGregorian)
    val hijri = CalendarMath.gregorianToHijri(
        currentGregorian,
        AppConstants.HIJRI_OFFSET,
        HijriCalendarType.UMALQURA
    )
    val currentJdn = CalendarMath.gregorianToJdn(
        currentGregorian.year,
        currentGregorian.month,
        currentGregorian.day
    )
    val dow = CalendarMath.dayOfWeekSaturdayFirst(currentJdn)
    val weekdayName = if (lang == AppLanguage.PERSIAN) {
        CalendarMath.weekdaysFaFull[dow]
    } else {
        CalendarMath.weekdaysEnFull[dow]
    }

    val dir = if (lang == AppLanguage.PERSIAN) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides dir) {
        ThemedScreenBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                RoyalTopBar(
                    title = if (lang == AppLanguage.PERSIAN) "مبدل تاریخ" else "Date Converter",
                    subtitle = if (lang == AppLanguage.PERSIAN) "شمسی • قمری • میلادی" else "Jalali • Hijri Qamari • Gregorian",
                    onBack = onBack,
                    backContentDescription = if (lang == AppLanguage.PERSIAN) "بازگشت" else "Back"
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Weekday & RTL Three-Calendar Summary Banner (right-to-left: شمسی، قمری، میلادی)
                    ThemedCard(showAccentDivider = false) {
                        Text(
                            text = weekdayName,
                            fontFamily = EstedadFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = theme.textPrimary,
                            modifier = Modifier.testTag("converter_weekday")
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        CompositionLocalProvider(LocalLayoutDirection provides dir) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(theme.cardBg)
                                    .border(1.dp, theme.panelBorder, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SummaryCell(
                                    label = if (lang == AppLanguage.PERSIAN) "شمسی" else "Jalali",
                                    value = CalendarMath.formatCompactJalali(jalali, settings.digitStyle, lang),
                                    modifier = Modifier.weight(1f),
                                    tag = "converter_summary_jalali"
                                )
                                SummaryCell(
                                    label = if (lang == AppLanguage.PERSIAN) "قمری" else "Hijri",
                                    value = CalendarMath.formatHijriNumeric(hijri, settings.digitStyle),
                                    isLtrValue = true,
                                    modifier = Modifier.weight(1f),
                                    tag = "converter_summary_hijri"
                                )
                                SummaryCell(
                                    label = if (lang == AppLanguage.PERSIAN) "میلادی" else "Gregorian",
                                    value = CalendarMath.formatDigits(
                                        CalendarMath.formatGregorianShortLatin(currentGregorian),
                                        settings.digitStyle
                                    ),
                                    isLtrValue = true,
                                    modifier = Modifier.weight(1f),
                                    tag = "converter_summary_gregorian"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RoyalPillButton(
                                text = if (lang == AppLanguage.PERSIAN) "امروز" else "Today",
                                onClick = {
                                    currentGregorian = CalendarMath.todayGregorian()
                                    copiedNotice = false
                                },
                                selected = false,
                                modifier = Modifier.weight(1f),
                                testTag = "converter_today_button"
                            )
                            RoyalPillButton(
                                text = if (lang == AppLanguage.PERSIAN) "کپی تاریخ‌ها" else "Copy Dates",
                                onClick = {
                                    val summary = buildString {
                                        append(CalendarMath.formatFullJalali(jalali, currentJdn, settings.digitStyle, lang))
                                        append("\n")
                                        append(CalendarMath.formatHijri(hijri, settings.digitStyle, lang))
                                        append("\n")
                                        append(
                                            CalendarMath.formatDigits(
                                                CalendarMath.formatGregorianFullLatin(currentGregorian),
                                                settings.digitStyle
                                            )
                                        )
                                    }
                                    clipboard.setText(AnnotatedString(summary))
                                    copiedNotice = true
                                },
                                selected = true,
                                modifier = Modifier.weight(1f),
                                testTag = "converter_copy_button"
                            )
                        }
                        if (copiedNotice) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = null,
                                    tint = SuccessMint,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (lang == AppLanguage.PERSIAN) "در حافظه کپی شد" else "Copied to clipboard",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SuccessMint
                                )
                            }
                        }
                    }

                    // 1. شمسی (Jalali)
                    LinkedDateInputCard(
                        title = if (lang == AppLanguage.PERSIAN) "شمسی (خورشیدی)" else "Jalali (Solar)",
                        formattedSummary = CalendarMath.formatFullJalali(jalali, currentJdn, settings.digitStyle, lang),
                        year = jalali.year,
                        monthIndex = jalali.month,
                        day = jalali.day,
                        monthNames = if (lang == AppLanguage.PERSIAN) CalendarMath.jalaliMonthsFa else CalendarMath.jalaliMonthsEn,
                        maxDay = CalendarMath.jalaliMonthLength(jalali.year, jalali.month),
                        minYear = 1300,
                        maxYear = 1500,
                        digitStyle = settings.digitStyle,
                        language = lang,
                        testPrefix = "jalali",
                        onDateChanged = { y, m, d ->
                            val clampedDay = d.coerceIn(1, CalendarMath.jalaliMonthLength(y, m))
                            currentGregorian = CalendarMath.jalaliToGregorian(JalaliDate(y, m, clampedDay))
                            copiedNotice = false
                        }
                    )

                    // 2. قمری (Hijri Qamari — numeric YYYY/MM/DD & month 01..12)
                    LinkedDateInputCard(
                        title = if (lang == AppLanguage.PERSIAN) "قمری (هجری قمری)" else "Hijri Qamari (Lunar)",
                        formattedSummary = CalendarMath.formatHijriNumeric(hijri, settings.digitStyle),
                        year = hijri.year,
                        monthIndex = hijri.month,
                        day = hijri.day,
                        monthNames = CalendarMath.hijriMonthsNumeric(settings.digitStyle),
                        maxDay = CalendarMath.hijriMonthLength(hijri.year, hijri.month, HijriCalendarType.UMALQURA),
                        minYear = 1320,
                        maxYear = 1520,
                        digitStyle = settings.digitStyle,
                        language = lang,
                        testPrefix = "hijri",
                        onDateChanged = { y, m, d ->
                            val clampedDay = d.coerceIn(1, CalendarMath.hijriMonthLength(y, m, HijriCalendarType.UMALQURA))
                            currentGregorian = CalendarMath.hijriToGregorian(
                                HijriDate(y, m, clampedDay),
                                AppConstants.HIJRI_OFFSET,
                                HijriCalendarType.UMALQURA
                            )
                            copiedNotice = false
                        }
                    )

                    // 3. میلادی (Gregorian — numeric YYYY/MM/DD & month 01..12)
                    LinkedDateInputCard(
                        title = if (lang == AppLanguage.PERSIAN) "میلادی" else "Gregorian",
                        formattedSummary = CalendarMath.formatDigits(
                            CalendarMath.formatGregorianNumeric(currentGregorian),
                            settings.digitStyle
                        ),
                        year = currentGregorian.year,
                        monthIndex = currentGregorian.month,
                        day = currentGregorian.day,
                        monthNames = CalendarMath.gregorianMonthsNumeric.map {
                            CalendarMath.formatDigits(it, settings.digitStyle)
                        },
                        maxDay = CalendarMath.gregorianMonthLength(currentGregorian.year, currentGregorian.month),
                        minYear = 1920,
                        maxYear = 2120,
                        digitStyle = settings.digitStyle,
                        language = lang,
                        testPrefix = "gregorian",
                        onDateChanged = { y, m, d ->
                            val clampedDay = d.coerceIn(1, CalendarMath.gregorianMonthLength(y, m))
                            currentGregorian = GregorianDate(y, m, clampedDay)
                            copiedNotice = false
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun SummaryCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    isLtrValue: Boolean = false,
    tag: String
) {
    val theme = LocalMahnegarTheme.current
    Column(
        modifier = modifier.padding(horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = theme.textMuted,
            maxLines = 1
        )
        if (isLtrValue) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = theme.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag(tag)
                )
            }
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = theme.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag(tag)
            )
        }
    }
}

@Composable
private fun LinkedDateInputCard(
    title: String,
    formattedSummary: String,
    year: Int,
    monthIndex: Int,
    day: Int,
    monthNames: List<String>,
    maxDay: Int,
    minYear: Int,
    maxYear: Int,
    digitStyle: DigitStyle,
    language: AppLanguage,
    testPrefix: String,
    onDateChanged: (year: Int, month: Int, day: Int) -> Unit
) {
    val theme = LocalMahnegarTheme.current
    var monthDropdownOpen by remember { mutableStateOf(false) }

    ThemedCard(showAccentDivider = true) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = theme.accent
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = formattedSummary,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = theme.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Day stepper
            StepperBox(
                label = if (language == AppLanguage.PERSIAN) "روز" else "Day",
                valueText = CalendarMath.formatInt(day, digitStyle),
                onDec = {
                    val nextDay = if (day <= 1) maxDay else day - 1
                    onDateChanged(year, monthIndex, nextDay)
                },
                onInc = {
                    val nextDay = if (day >= maxDay) 1 else day + 1
                    onDateChanged(year, monthIndex, nextDay)
                },
                testPrefix = "${testPrefix}_day",
                modifier = Modifier.weight(0.95f)
            )

            // Month dropdown selector
            Box(modifier = Modifier.weight(1.25f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .background(theme.cardBg)
                        .border(1.dp, theme.panelBorder, RoundedCornerShape(16.dp))
                        .clickable { monthDropdownOpen = true }
                        .testTag("${testPrefix}_month_dropdown")
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (language == AppLanguage.PERSIAN) "ماه" else "Month",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textMuted
                    )
                    Text(
                        text = monthNames[(monthIndex - 1).coerceIn(0, 11)],
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = theme.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                DropdownMenu(
                    expanded = monthDropdownOpen,
                    onDismissRequest = { monthDropdownOpen = false },
                    modifier = Modifier.background(theme.cardBg)
                ) {
                    monthNames.forEachIndexed { idx, name ->
                        DropdownMenuItem(
                            text = {
                                val itemLabel = if (testPrefix == "gregorian" || testPrefix == "hijri") {
                                    name
                                } else {
                                    "${CalendarMath.formatInt(idx + 1, digitStyle)} - $name"
                                }
                                Text(
                                    text = itemLabel,
                                    color = theme.textPrimary
                                )
                            },
                            onClick = {
                                monthDropdownOpen = false
                                onDateChanged(year, idx + 1, day)
                            }
                        )
                    }
                }
            }

            // Year stepper
            StepperBox(
                label = if (language == AppLanguage.PERSIAN) "سال" else "Year",
                valueText = CalendarMath.formatInt(year, digitStyle),
                onDec = { onDateChanged((year - 1).coerceAtLeast(minYear), monthIndex, day) },
                onInc = { onDateChanged((year + 1).coerceAtMost(maxYear), monthIndex, day) },
                testPrefix = "${testPrefix}_year",
                modifier = Modifier.weight(1.05f)
            )
        }
    }
}

@Composable
private fun StepperBox(
    label: String,
    valueText: String,
    onDec: () -> Unit,
    onInc: () -> Unit,
    testPrefix: String,
    modifier: Modifier = Modifier
) {
    val theme = LocalMahnegarTheme.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(theme.cardBg)
            .border(1.dp, theme.panelBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(theme.surfaceSoft)
                    .clickable(onClick = onDec)
                    .testTag("${testPrefix}_dec"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Remove, contentDescription = null, tint = theme.textPrimary, modifier = Modifier.size(16.dp))
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = theme.textPrimary
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(theme.surfaceSoft)
                    .clickable(onClick = onInc)
                    .testTag("${testPrefix}_inc"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = theme.textPrimary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

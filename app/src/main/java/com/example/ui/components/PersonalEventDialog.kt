package com.example.ui.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.AppConstants
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.CalendarType
import com.example.calendar.HijriCalendarType
import com.example.calendar.JalaliDate
import com.example.data.EventCalendar
import com.example.data.EventRepeat
import com.example.data.EventType
import com.example.data.InputSanitizer
import com.example.data.PersonalEvent
import com.example.data.UserSettings
import com.example.i18n.AppStrings
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.displayFontFamilyFor
import com.example.ui.theme.fontFamilyFor
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalEventDialog(
    initialEvent: PersonalEvent?,
    defaultJalaliDate: JalaliDate,
    settings: UserSettings,
    onSave: (PersonalEvent) -> Unit,
    onDismiss: () -> Unit
) {
    val theme = LocalMahnegarTheme.current
    val lang = settings.language
    val strings = AppStrings.forLanguage(lang)
    val isRtl = lang.isRtl
    val displayFont = displayFontFamilyFor(lang)
    val bodyFont = fontFamilyFor(lang)
    val defaultHijri = remember(defaultJalaliDate) {
        CalendarMath.jalaliToHijri(defaultJalaliDate, AppConstants.HIJRI_OFFSET, HijriCalendarType.UMALQURA)
    }
    val defaultGregorian = remember(defaultJalaliDate) {
        CalendarMath.jalaliToGregorian(defaultJalaliDate)
    }
    val defaultCalendar = when (settings.calendarType) {
        CalendarType.JALALI -> EventCalendar.JALALI
        CalendarType.HIJRI -> EventCalendar.HIJRI
        CalendarType.GREGORIAN -> EventCalendar.GREGORIAN
    }

    var title by remember { mutableStateOf(initialEvent?.title.orEmpty()) }
    var type by remember { mutableStateOf(initialEvent?.type ?: EventType.REMINDER) }
    var calendar by remember { mutableStateOf(initialEvent?.calendar ?: defaultCalendar) }
    var year by remember {
        mutableIntStateOf(
            initialEvent?.year ?: when (calendar) {
                EventCalendar.JALALI -> defaultJalaliDate.year
                EventCalendar.HIJRI -> defaultHijri.year
                EventCalendar.GREGORIAN -> defaultGregorian.year
            }
        )
    }
    var month by remember {
        mutableIntStateOf(
            initialEvent?.month ?: when (calendar) {
                EventCalendar.JALALI -> defaultJalaliDate.month
                EventCalendar.HIJRI -> defaultHijri.month
                EventCalendar.GREGORIAN -> defaultGregorian.month
            }
        )
    }
    var day by remember {
        mutableIntStateOf(
            initialEvent?.day ?: when (calendar) {
                EventCalendar.JALALI -> defaultJalaliDate.day
                EventCalendar.HIJRI -> defaultHijri.day
                EventCalendar.GREGORIAN -> defaultGregorian.day
            }
        )
    }
    var repeat by remember { mutableStateOf(initialEvent?.repeat ?: EventRepeat.NONE) }
    var hasTime by remember { mutableStateOf(!initialEvent?.time.isNullOrBlank()) }
    var hour by remember {
        mutableIntStateOf(initialEvent?.time?.split(":")?.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9)
    }
    var minute by remember {
        mutableIntStateOf(initialEvent?.time?.split(":")?.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0)
    }
    var remindDayBefore by remember { mutableStateOf(initialEvent?.remindDayBefore ?: false) }
    var note by remember { mutableStateOf(initialEvent?.note.orEmpty()) }
    var showTitleError by remember { mutableStateOf(false) }

    val maxDaysInMonth = remember(calendar, year, month) {
        when (calendar) {
            EventCalendar.JALALI -> CalendarMath.jalaliMonthLength(year, month)
            EventCalendar.HIJRI -> CalendarMath.hijriMonthLength(year, month, HijriCalendarType.UMALQURA)
            EventCalendar.GREGORIAN -> CalendarMath.gregorianMonthLength(year, month)
        }
    }
    val clampedDay = day.coerceIn(1, maxDaysInMonth)
    if (clampedDay != day) day = clampedDay

    val monthOptions = remember(calendar, lang, settings.digitStyle) {
        when (calendar) {
            EventCalendar.JALALI -> CalendarMath.jalaliMonths(lang)
            EventCalendar.HIJRI -> CalendarMath.hijriMonthsNumeric(settings.digitStyle)
            EventCalendar.GREGORIAN -> (0..11).map { idx ->
                val num = CalendarMath.formatDigits("%02d".format(idx + 1), settings.digitStyle)
                "$num - ${CalendarMath.gregorianMonths(lang)[idx]}"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            ThemedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .heightIn(max = 640.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (initialEvent == null) strings.addEventTitle else strings.editEventTitle,
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = theme.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = strings.eventTitleLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.accent
                    )
                    ThemedDialogTextField(
                        value = title,
                        onValueChange = {
                            val clean = InputSanitizer.stripUnsafeControlChars(it, preserveNewlines = false)
                                .take(InputSanitizer.MAX_EVENT_TITLE_LENGTH)
                            title = clean
                            if (clean.isNotBlank()) showTitleError = false
                        },
                        placeholder = strings.eventTitlePlaceholder,
                        singleLine = true,
                        language = lang,
                        testTag = "event_title_input"
                    )
                    if (showTitleError) {
                        Text(
                            text = strings.eventTitleRequiredErr,
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.holiday
                        )
                    }

                    Text(
                        text = strings.eventTypeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.accent
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EventType.entries.forEach { item ->
                            val selected = type == item
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) theme.buttonBg else theme.cardBg)
                                    .border(
                                        1.dp,
                                        if (selected) theme.goldHighlight else theme.panelBorder,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable { type = item }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                    .testTag("event_type_${item.name.lowercase()}")
                            ) {
                                Text(
                                    text = "${item.emoji} ${item.localizedLabel(lang)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) theme.buttonText else theme.textPrimary
                                )
                            }
                        }
                    }

                    Text(
                        text = strings.eventCalendarLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.accent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EventCalendar.entries.forEach { cal ->
                            RoyalPillButton(
                                text = cal.localizedLabel(lang),
                                selected = calendar == cal,
                                onClick = {
                                    if (calendar != cal) {
                                        val currentJdn = when (calendar) {
                                            EventCalendar.JALALI -> {
                                                val safeY = year.coerceIn(1300, 1500)
                                                val safeM = month.coerceIn(1, 12)
                                                val safeD = day.coerceIn(1, CalendarMath.jalaliMonthLength(safeY, safeM))
                                                CalendarMath.jalaliToJdn(safeY, safeM, safeD)
                                            }
                                            EventCalendar.HIJRI -> {
                                                val safeY = year.coerceIn(1350, 1500)
                                                val safeM = month.coerceIn(1, 12)
                                                val safeD = day.coerceIn(1, CalendarMath.hijriMonthLength(safeY, safeM, HijriCalendarType.UMALQURA))
                                                CalendarMath.hijriToJdn(safeY, safeM, safeD, AppConstants.HIJRI_OFFSET, HijriCalendarType.UMALQURA)
                                            }
                                            EventCalendar.GREGORIAN -> {
                                                val safeY = year.coerceIn(1900, 2100)
                                                val safeM = month.coerceIn(1, 12)
                                                val safeD = day.coerceIn(1, CalendarMath.gregorianMonthLength(safeY, safeM))
                                                CalendarMath.gregorianToJdn(safeY, safeM, safeD)
                                            }
                                        }
                                        when (cal) {
                                            EventCalendar.JALALI -> {
                                                val converted = CalendarMath.jdnToJalali(currentJdn)
                                                year = converted.year
                                                month = converted.month
                                                day = converted.day
                                            }
                                            EventCalendar.HIJRI -> {
                                                val converted = CalendarMath.jdnToHijri(
                                                    currentJdn,
                                                    AppConstants.HIJRI_OFFSET,
                                                    HijriCalendarType.UMALQURA
                                                )
                                                year = converted.year
                                                month = converted.month
                                                day = converted.day
                                            }
                                            EventCalendar.GREGORIAN -> {
                                                val converted = CalendarMath.jdnToGregorian(currentJdn)
                                                year = converted.year
                                                month = converted.month
                                                day = converted.day
                                            }
                                        }
                                        calendar = cal
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "event_cal_${cal.name.lowercase()}"
                            )
                        }
                    }

                    Text(
                        text = when (lang) {
                            AppLanguage.PERSIAN -> "تاریخ"
                            AppLanguage.ARABIC -> "التاريخ"
                            AppLanguage.ENGLISH -> "Date"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.accent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CompactSelectorDropdown(
                            label = strings.eventDayLabel,
                            valueText = CalendarMath.formatInt(day, settings.digitStyle),
                            items = (1..maxDaysInMonth).map { it to CalendarMath.formatInt(it, settings.digitStyle) },
                            onSelect = { day = it },
                            language = lang,
                            modifier = Modifier.weight(0.9f),
                            testTag = "event_day_picker"
                        )
                        CompactSelectorDropdown(
                            label = strings.eventMonthLabel,
                            valueText = monthOptions[(month - 1).coerceIn(0, 11)],
                            items = monthOptions.mapIndexed { idx, name -> (idx + 1) to name },
                            onSelect = { month = it },
                            language = lang,
                            modifier = Modifier.weight(1.35f),
                            testTag = "event_month_picker"
                        )
                        val minYear = when (calendar) {
                            EventCalendar.JALALI -> 1320
                            EventCalendar.HIJRI -> 1360
                            EventCalendar.GREGORIAN -> 1920
                        }
                        val maxYear = when (calendar) {
                            EventCalendar.JALALI -> 1440
                            EventCalendar.HIJRI -> 1490
                            EventCalendar.GREGORIAN -> 2060
                        }
                        CompactSelectorDropdown(
                            label = strings.eventYearLabel,
                            valueText = CalendarMath.formatInt(year, settings.digitStyle),
                            items = (maxYear downTo minYear).map { it to CalendarMath.formatInt(it, settings.digitStyle) },
                            onSelect = { year = it },
                            language = lang,
                            modifier = Modifier.weight(1f),
                            testTag = "event_year_picker"
                        )
                    }

                    Text(
                        text = strings.eventRepeatLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.accent
                    )
                    CompactSelectorDropdown(
                        label = null,
                        valueText = repeat.localizedLabel(lang),
                        items = EventRepeat.entries.map { it to it.localizedLabel(lang) },
                        onSelect = { repeat = it },
                        language = lang,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "event_repeat_dropdown"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(theme.cardBg)
                            .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.eventTimeLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textPrimary
                        )
                        Switch(
                            checked = hasTime,
                            onCheckedChange = { hasTime = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = theme.buttonText,
                                checkedTrackColor = theme.buttonBg,
                                uncheckedThumbColor = theme.textPrimary,
                                uncheckedTrackColor = theme.surfaceSoft
                            ),
                            modifier = Modifier.testTag("event_has_time_switch")
                        )
                    }

                    if (hasTime) {
                        val hourLbl = when (lang) {
                            AppLanguage.PERSIAN -> "ساعت"
                            AppLanguage.ARABIC -> "الساعة"
                            AppLanguage.ENGLISH -> "Hour"
                        }
                        val minLbl = when (lang) {
                            AppLanguage.PERSIAN -> "دقیقه"
                            AppLanguage.ARABIC -> "الدقيقة"
                            AppLanguage.ENGLISH -> "Min"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompactSelectorDropdown(
                                label = hourLbl,
                                valueText = CalendarMath.formatDigits("%02d".format(hour), settings.digitStyle),
                                items = (0..23).map { it to CalendarMath.formatDigits("%02d".format(it), settings.digitStyle) },
                                onSelect = { hour = it },
                                language = lang,
                                modifier = Modifier.weight(1f),
                                testTag = "event_hour_picker"
                            )
                            CompactSelectorDropdown(
                                label = minLbl,
                                valueText = CalendarMath.formatDigits("%02d".format(minute), settings.digitStyle),
                                items = (0..55 step 5).map { it to CalendarMath.formatDigits("%02d".format(it), settings.digitStyle) },
                                onSelect = { minute = it },
                                language = lang,
                                modifier = Modifier.weight(1f),
                                testTag = "event_minute_picker"
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(theme.cardBg)
                            .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.eventRemindDayBefore,
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textPrimary
                        )
                        Switch(
                            checked = remindDayBefore,
                            onCheckedChange = { remindDayBefore = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = theme.buttonText,
                                checkedTrackColor = theme.buttonBg,
                                uncheckedThumbColor = theme.textPrimary,
                                uncheckedTrackColor = theme.surfaceSoft
                            ),
                            modifier = Modifier.testTag("event_day_before_switch")
                        )
                    }

                    Text(
                        text = strings.eventNoteLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.accent
                    )
                    ThemedDialogTextField(
                        value = note,
                        onValueChange = {
                            note = InputSanitizer.stripUnsafeControlChars(it, preserveNewlines = true)
                                .take(InputSanitizer.MAX_EVENT_NOTE_LENGTH)
                        },
                        placeholder = when (lang) {
                            AppLanguage.PERSIAN -> "هدیه، ساعت دقیق یا یادآوری…"
                            AppLanguage.ARABIC -> "هدية، وقت محدد أو تفاصيل…"
                            AppLanguage.ENGLISH -> "Gift idea or extra details…"
                        },
                        singleLine = false,
                        language = lang,
                        testTag = "event_note_input"
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RoyalPillButton(
                            text = strings.cancel,
                            selected = false,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            testTag = "event_cancel_button"
                        )
                        RoyalPillButton(
                            text = strings.save,
                            selected = true,
                            onClick = {
                                if (title.isBlank()) {
                                    showTitleError = true
                                } else {
                                    onSave(
                                        PersonalEvent(
                                            id = initialEvent?.id ?: UUID.randomUUID().toString(),
                                            title = title.trim(),
                                            type = type,
                                            calendar = calendar,
                                            month = month,
                                            day = day,
                                            year = year,
                                            repeat = repeat,
                                            time = if (hasTime) "%02d:%02d".format(hour, minute) else null,
                                            remindDayBefore = remindDayBefore,
                                            note = note.trim()
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "event_save_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemedDialogTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean,
    language: AppLanguage,
    testTag: String
) {
    val theme = LocalMahnegarTheme.current
    val bodyFont = fontFamilyFor(language)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(theme.cardBg)
            .border(1.2.dp, theme.panelBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = TextStyle(
                    fontFamily = bodyFont,
                    fontSize = 14.sp,
                    color = theme.textMuted.copy(alpha = 0.72f)
                )
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else 3,
            textStyle = TextStyle(
                fontFamily = bodyFont,
                fontSize = 15.sp,
                lineHeight = 23.sp,
                color = theme.textPrimary
            ),
            cursorBrush = SolidColor(theme.accent),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

@Composable
private fun <T> CompactSelectorDropdown(
    label: String?,
    valueText: String,
    items: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    language: AppLanguage,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val theme = LocalMahnegarTheme.current
    val bodyFont = fontFamilyFor(language)
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .background(theme.cardBg)
                .border(1.dp, theme.panelBorder, RoundedCornerShape(14.dp))
                .clickable { expanded = true }
                .testTag(testTag)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (label != null) {
                    Text(
                        text = label,
                        style = TextStyle(
                            fontFamily = bodyFont,
                            fontSize = 13.sp,
                            color = theme.textMuted
                        )
                    )
                }
                Text(
                    text = valueText,
                    style = TextStyle(
                        fontFamily = bodyFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = theme.textPrimary
                    ),
                    maxLines = 1
                )
            }
            Icon(
                imageVector = Icons.Filled.ArrowDropDown,
                contentDescription = null,
                tint = theme.accent,
                modifier = Modifier.size(20.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(theme.cardBg)
                .heightIn(max = 260.dp)
        ) {
            items.forEach { (value, display) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = display,
                            style = TextStyle(
                                fontFamily = bodyFont,
                                fontSize = 14.sp,
                                color = theme.textPrimary
                            )
                        )
                    },
                    onClick = {
                        onSelect(value)
                        expanded = false
                    }
                )
            }
        }
    }
}

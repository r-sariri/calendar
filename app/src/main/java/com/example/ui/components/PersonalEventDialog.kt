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
import com.example.calendar.DigitStyle
import com.example.calendar.HijriCalendarType
import com.example.calendar.JalaliDate
import com.example.data.EventCalendar
import com.example.data.EventRepeat
import com.example.data.EventType
import com.example.data.PersonalEvent
import com.example.data.UserSettings
import com.example.ui.theme.EstedadFontFamily
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.VazirmatnFontFamily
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
    val isRtl = lang == AppLanguage.PERSIAN
    val defaultHijri = remember(defaultJalaliDate) {
        CalendarMath.jalaliToHijri(defaultJalaliDate, AppConstants.HIJRI_OFFSET, HijriCalendarType.UMALQURA)
    }

    var title by remember { mutableStateOf(initialEvent?.title.orEmpty()) }
    var type by remember { mutableStateOf(initialEvent?.type ?: EventType.REMINDER) }
    var calendar by remember { mutableStateOf(initialEvent?.calendar ?: EventCalendar.JALALI) }
    var year by remember {
        mutableIntStateOf(
            initialEvent?.year ?: if (calendar == EventCalendar.JALALI) defaultJalaliDate.year else defaultHijri.year
        )
    }
    var month by remember {
        mutableIntStateOf(
            initialEvent?.month ?: if (calendar == EventCalendar.JALALI) defaultJalaliDate.month else defaultHijri.month
        )
    }
    var day by remember {
        mutableIntStateOf(
            initialEvent?.day ?: if (calendar == EventCalendar.JALALI) defaultJalaliDate.day else defaultHijri.day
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
        if (calendar == EventCalendar.JALALI) {
            CalendarMath.jalaliMonthLength(year, month)
        } else {
            CalendarMath.hijriMonthLength(year, month, HijriCalendarType.UMALQURA)
        }
    }
    val clampedDay = day.coerceIn(1, maxDaysInMonth)
    if (clampedDay != day) day = clampedDay

    val monthOptions = remember(calendar, lang, settings.digitStyle) {
        if (calendar == EventCalendar.JALALI) {
            if (isRtl) CalendarMath.jalaliMonthsFa else CalendarMath.jalaliMonthsEn
        } else {
            CalendarMath.hijriMonthsNumeric(settings.digitStyle)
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
                        text = if (initialEvent == null) {
                            if (isRtl) "افزودن رویداد شخصی" else "Add Personal Event"
                        } else {
                            if (isRtl) "ویرایش رویداد" else "Edit Event"
                        },
                        fontFamily = EstedadFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = theme.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Title input
                    Text(
                        text = if (isRtl) "عنوان رویداد" else "Event Title",
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.accent
                    )
                    ThemedDialogTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (it.isNotBlank()) showTitleError = false
                        },
                        placeholder = if (isRtl) "مثلاً: تولد مامان" else "e.g. Mom's Birthday",
                        singleLine = true,
                        testTag = "event_title_input"
                    )
                    if (showTitleError) {
                        Text(
                            text = if (isRtl) "لطفاً عنوان رویداد را وارد کنید" else "Please enter an event title",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.holiday
                        )
                    }

                    // Event type chips
                    Text(
                        text = if (isRtl) "نوع رویداد" else "Event Type",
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
                                    text = "${item.emoji} ${if (isRtl) item.labelFa else item.labelEn}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) theme.buttonText else theme.textPrimary
                                )
                            }
                        }
                    }

                    // Calendar toggle: Jalali (default) vs Hijri
                    Text(
                        text = if (isRtl) "تقویم رویداد" else "Calendar System",
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.accent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EventCalendar.entries.forEach { cal ->
                            RoyalPillButton(
                                text = if (isRtl) cal.labelFa else cal.labelEn,
                                selected = calendar == cal,
                                onClick = {
                                    if (calendar != cal) {
                                        if (cal == EventCalendar.HIJRI) {
                                            val j = JalaliDate(
                                                year.coerceIn(1300, 1500),
                                                month.coerceIn(1, 12),
                                                day.coerceIn(1, CalendarMath.jalaliMonthLength(year.coerceIn(1300, 1500), month.coerceIn(1, 12)))
                                            )
                                            val converted = CalendarMath.jalaliToHijri(
                                                j,
                                                AppConstants.HIJRI_OFFSET,
                                                HijriCalendarType.UMALQURA
                                            )
                                            year = converted.year
                                            month = converted.month
                                            day = converted.day
                                        } else {
                                            val hLen = CalendarMath.hijriMonthLength(year, month, HijriCalendarType.UMALQURA)
                                            val h = com.example.calendar.HijriDate(
                                                year.coerceIn(1350, 1500),
                                                month.coerceIn(1, 12),
                                                day.coerceIn(1, hLen)
                                            )
                                            val converted = CalendarMath.hijriToJalali(
                                                h,
                                                AppConstants.HIJRI_OFFSET,
                                                HijriCalendarType.UMALQURA
                                            )
                                            year = converted.year
                                            month = converted.month
                                            day = converted.day
                                        }
                                        calendar = cal
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "event_cal_${cal.name.lowercase()}"
                            )
                        }
                    }

                    // Date selectors: Day / Month / Year
                    Text(
                        text = if (isRtl) "تاریخ" else "Date",
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.accent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Day dropdown
                        CompactSelectorDropdown(
                            label = if (isRtl) "روز" else "Day",
                            valueText = CalendarMath.formatInt(day, settings.digitStyle),
                            items = (1..maxDaysInMonth).map { it to CalendarMath.formatInt(it, settings.digitStyle) },
                            onSelect = { day = it },
                            modifier = Modifier.weight(0.9f),
                            testTag = "event_day_picker"
                        )
                        // Month dropdown
                        CompactSelectorDropdown(
                            label = if (isRtl) "ماه" else "Month",
                            valueText = monthOptions[(month - 1).coerceIn(0, 11)],
                            items = monthOptions.mapIndexed { idx, name -> (idx + 1) to name },
                            onSelect = { month = it },
                            modifier = Modifier.weight(1.35f),
                            testTag = "event_month_picker"
                        )
                        // Year dropdown (supports past birth years e.g. 1320..1450)
                        val minYear = if (calendar == EventCalendar.JALALI) 1320 else 1360
                        val maxYear = if (calendar == EventCalendar.JALALI) 1440 else 1490
                        CompactSelectorDropdown(
                            label = if (isRtl) "سال" else "Year",
                            valueText = CalendarMath.formatInt(year, settings.digitStyle),
                            items = (maxYear downTo minYear).map { it to CalendarMath.formatInt(it, settings.digitStyle) },
                            onSelect = { year = it },
                            modifier = Modifier.weight(1f),
                            testTag = "event_year_picker"
                        )
                    }

                    // Repeat dropdown
                    Text(
                        text = if (isRtl) "تکرار" else "Repeat",
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.accent
                    )
                    CompactSelectorDropdown(
                        label = null,
                        valueText = if (isRtl) repeat.labelFa else repeat.labelEn,
                        items = EventRepeat.entries.map { it to if (isRtl) it.labelFa else it.labelEn },
                        onSelect = { repeat = it },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "event_repeat_dropdown"
                    )

                    // Optional reminder time + 1 day before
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
                            text = if (isRtl) "ساعت یادآوری (اختیاری)" else "Reminder Time (Optional)",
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompactSelectorDropdown(
                                label = if (isRtl) "ساعت" else "Hour",
                                valueText = CalendarMath.formatDigits("%02d".format(hour), settings.digitStyle),
                                items = (0..23).map { it to CalendarMath.formatDigits("%02d".format(it), settings.digitStyle) },
                                onSelect = { hour = it },
                                modifier = Modifier.weight(1f),
                                testTag = "event_hour_picker"
                            )
                            CompactSelectorDropdown(
                                label = if (isRtl) "دقیقه" else "Min",
                                valueText = CalendarMath.formatDigits("%02d".format(minute), settings.digitStyle),
                                items = (0..55 step 5).map { it to CalendarMath.formatDigits("%02d".format(it), settings.digitStyle) },
                                onSelect = { minute = it },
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
                            text = if (isRtl) "یادآوری ۱ روز قبل" else "Remind 1 day before",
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

                    // Optional note
                    Text(
                        text = if (isRtl) "توضیح کوتاه (اختیاری)" else "Note (Optional)",
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.accent
                    )
                    ThemedDialogTextField(
                        value = note,
                        onValueChange = { note = it },
                        placeholder = if (isRtl) "هدیه، ساعت دقیق یا یادآوری…" else "Gift idea or extra details…",
                        singleLine = false,
                        testTag = "event_note_input"
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RoyalPillButton(
                            text = if (isRtl) "انصراف" else "Cancel",
                            selected = false,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            testTag = "event_cancel_button"
                        )
                        RoyalPillButton(
                            text = if (isRtl) "ذخیره رویداد" else "Save Event",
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
    testTag: String
) {
    val theme = LocalMahnegarTheme.current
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
                    fontFamily = VazirmatnFontFamily,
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
                fontFamily = VazirmatnFontFamily,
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
    modifier: Modifier = Modifier,
    testTag: String
) {
    val theme = LocalMahnegarTheme.current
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
                            fontFamily = VazirmatnFontFamily,
                            fontSize = 11.sp,
                            color = theme.textMuted
                        )
                    )
                }
                Text(
                    text = valueText,
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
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
                                fontFamily = VazirmatnFontFamily,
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

package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.AppConstants
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.CalendarSystem
import com.example.calendar.CalendarType
import com.example.calendar.DigitStyle
import com.example.calendar.HijriCalendarType
import com.example.calendar.JalaliDate
import com.example.data.CalendarOccasion
import com.example.data.CountdownsRepository
import com.example.data.DatedOccasion
import com.example.data.EventCalendar
import com.example.data.InputSanitizer
import com.example.data.PinCountdownResult
import com.example.data.PinnedCountdown
import com.example.data.ResolvedCountdown
import com.example.data.UserSettings
import com.example.i18n.AppStrings
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.displayFontFamilyFor
import java.util.UUID

private enum class OccasionFilter { UPCOMING, HOLIDAYS_ONLY, THIS_MONTH }

@Composable
fun Occasions(
    settings: UserSettings,
    displayedYear: Int,
    displayedMonth: Int,
    todayJalali: JalaliDate = CalendarMath.todayJalali(),
    upcomingOccasions: List<DatedOccasion>,
    monthOccasions: List<DatedOccasion>,
    resolvedCountdowns: List<ResolvedCountdown> = emptyList(),
    isOccasionPinned: (CalendarOccasion) -> Boolean = { false },
    onToggleOccasionPin: (CalendarOccasion) -> PinCountdownResult = { PinCountdownResult.REMOVED },
    onAddCustomCountdown: (PinnedCountdown) -> PinCountdownResult = { PinCountdownResult.REMOVED },
    onRemoveCountdown: (String) -> Unit = {},
    onSelectDate: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val theme = LocalMahnegarTheme.current
    val lang = settings.language
    val strings = remember(lang) { AppStrings.forLanguage(lang) }
    val dir = if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    var filter by remember { mutableStateOf(OccasionFilter.UPCOMING) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var limitWarningMsg by remember { mutableStateOf<String?>(null) }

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
                    title = strings.occasionsTitle,
                    subtitle = CalendarSystem.fullCalendarTitle(settings.calendarType, lang),
                    onBack = onBack,
                    backContentDescription = strings.backBtn
                )

                // Filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RoyalPillButton(
                        text = strings.occasionsUpcomingTab,
                        selected = filter == OccasionFilter.UPCOMING,
                        onClick = { filter = OccasionFilter.UPCOMING },
                        modifier = Modifier.weight(1f),
                        testTag = "filter_upcoming"
                    )
                    RoyalPillButton(
                        text = when (lang) {
                            AppLanguage.PERSIAN -> "تعطیلات"
                            AppLanguage.ARABIC -> "العطلات"
                            AppLanguage.ENGLISH -> "Holidays"
                        },
                        selected = filter == OccasionFilter.HOLIDAYS_ONLY,
                        onClick = { filter = OccasionFilter.HOLIDAYS_ONLY },
                        modifier = Modifier.weight(1f),
                        testTag = "filter_holidays"
                    )
                    RoyalPillButton(
                        text = CalendarSystem.monthName(settings.calendarType, displayedMonth, lang),
                        selected = filter == OccasionFilter.THIS_MONTH,
                        onClick = { filter = OccasionFilter.THIS_MONTH },
                        modifier = Modifier.weight(1f),
                        testTag = "filter_month"
                    )
                }

                if (settings.calendarType == CalendarType.HIJRI) {
                    Text(
                        text = strings.hijriCaveat,
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.textMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        textAlign = TextAlign.Center
                    )
                }

                if (!limitWarningMsg.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(theme.holidaySoft)
                            .border(1.dp, theme.holiday.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .clickable { limitWarningMsg = null }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("countdown_limit_warning")
                    ) {
                        Text(
                            text = limitWarningMsg.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.holiday,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "pinned_countdowns_header") {
                        PinnedCountdownsSection(
                            resolvedCountdowns = resolvedCountdowns,
                            calendarType = settings.calendarType,
                            digitStyle = settings.digitStyle,
                            language = lang,
                            strings = strings,
                            onSelectDate = onSelectDate,
                            onRemoveCountdown = { id ->
                                limitWarningMsg = null
                                onRemoveCountdown(id)
                            },
                            onOpenAddCustom = {
                                if (resolvedCountdowns.size >= CountdownsRepository.MAX_PINNED_COUNTDOWNS) {
                                    limitWarningMsg = strings.countdownLimitReached
                                } else {
                                    limitWarningMsg = null
                                    showCustomDialog = true
                                }
                            }
                        )
                    }

                    items(itemsToShow, key = { it.jdn }) { dated ->
                        val hasOfficialHoliday = dated.occasions.any { it.isHoliday }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (hasOfficialHoliday) theme.holidaySoft.copy(alpha = 0.94f) else theme.cardBg
                                )
                                .border(
                                    1.4.dp,
                                    if (hasOfficialHoliday) theme.holiday.copy(alpha = 0.45f) else theme.panelBorder,
                                    RoundedCornerShape(20.dp)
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
                                        text = CalendarSystem.formatFullDate(settings.calendarType, dated.jdn, lang),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (hasOfficialHoliday) theme.holiday else theme.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val secondaryLine = CalendarSystem.otherCalendars(settings.calendarType)
                                        .joinToString(" · ") { calType ->
                                            "\u2066${CalendarSystem.formatNumericDate(calType, dated.jdn, lang)}\u2069"
                                        }
                                    Text(
                                        text = secondaryLine,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = theme.textMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                dated.occasions.forEach { occ ->
                                    val pinned = isOccasionPinned(occ)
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
                                                text = strings.holidayBadge,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = theme.holiday,
                                                modifier = Modifier.padding(end = 6.dp)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(if (pinned) theme.accentSoft else theme.surfaceSoft)
                                                .border(
                                                    1.dp,
                                                    if (pinned) theme.accent else theme.panelBorder,
                                                    CircleShape
                                                )
                                                .clickable {
                                                    val res = onToggleOccasionPin(occ)
                                                    limitWarningMsg = if (res == PinCountdownResult.LIMIT_REACHED) {
                                                        strings.countdownLimitReached
                                                    } else null
                                                }
                                                .testTag("pin_occasion_${occ.calendar.name.lowercase()}_${occ.month}_${occ.day}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                contentDescription = when {
                                                    pinned && lang == AppLanguage.PERSIAN -> "برداشتن سنجاق"
                                                    pinned && lang == AppLanguage.ARABIC -> "إلغاء التثبيت"
                                                    pinned -> "Unpin countdown"
                                                    lang == AppLanguage.PERSIAN -> "سنجاق شمارش معکوس"
                                                    lang == AppLanguage.ARABIC -> "تثبيت العد التنازلي"
                                                    else -> "Pin countdown"
                                                },
                                                tint = if (pinned) theme.accent else theme.textMuted,
                                                modifier = Modifier.size(16.dp)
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

    if (showCustomDialog) {
        CustomCountdownDialog(
            todayJalali = todayJalali,
            activeCalendarType = settings.calendarType,
            digitStyle = settings.digitStyle,
            language = lang,
            strings = strings,
            onSave = { cd ->
                val res = onAddCustomCountdown(cd)
                if (res == PinCountdownResult.LIMIT_REACHED) {
                    limitWarningMsg = strings.countdownLimitReached
                }
                showCustomDialog = false
            },
            onDismiss = { showCustomDialog = false }
        )
    }
}

@Composable
private fun PinnedCountdownsSection(
    resolvedCountdowns: List<ResolvedCountdown>,
    calendarType: CalendarType,
    digitStyle: DigitStyle,
    language: AppLanguage,
    strings: AppStrings,
    onSelectDate: (Int) -> Unit,
    onRemoveCountdown: (String) -> Unit,
    onOpenAddCustom: () -> Unit
) {
    val theme = LocalMahnegarTheme.current
    val displayFont = displayFontFamilyFor(language)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(theme.cardBg)
            .border(1.4.dp, theme.panelBorder, RoundedCornerShape(20.dp))
            .padding(14.dp)
            .testTag("pinned_countdowns_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val countStr = CalendarMath.formatInt(resolvedCountdowns.size, digitStyle)
            val maxStr = CalendarMath.formatInt(CountdownsRepository.MAX_PINNED_COUNTDOWNS, digitStyle)
            Text(
                text = "${strings.pinnedCountdownsTitle} ($countStr/$maxStr)",
                fontFamily = displayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = theme.textPrimary,
                modifier = Modifier.weight(1f)
            )

            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(theme.buttonBg)
                    .clickable(onClick = onOpenAddCustom)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("add_custom_countdown_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    tint = theme.buttonText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = when (language) {
                        AppLanguage.PERSIAN -> "شمارش معکوس سفارشی"
                        AppLanguage.ARABIC -> "عد تنازلي مخصص"
                        AppLanguage.ENGLISH -> "Custom"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = theme.buttonText
                )
            }
        }

        if (resolvedCountdowns.isEmpty()) {
            Text(
                text = when (language) {
                    AppLanguage.PERSIAN -> "مناسبتی سنجاق نشده است. با دکمه سنجاق روی مناسبت‌ها یا دکمه بالا اضافه کنید."
                    AppLanguage.ARABIC -> "لا يوجد عد تنازلي مثبت بعد. ثبّت مناسبة أدناه أو أضف مخصصاً."
                    AppLanguage.ENGLISH -> "No pinned countdowns yet. Pin any occasion below or tap + Custom."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = theme.textMuted
            )
        } else {
            resolvedCountdowns.forEach { item ->
                val cd = item.countdown
                val trackColor = theme.panelBorder
                val ringColor = if (cd.isHoliday) theme.holiday else theme.accent
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(theme.surfaceSoft)
                        .border(1.dp, theme.panelBorder, RoundedCornerShape(16.dp))
                        .clickable { onSelectDate(item.targetJdn) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("pinned_countdown_card_${cd.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = (item.progress * 360f).coerceIn(10f, 360f),
                                useCenter = false,
                                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = CalendarMath.formatInt(item.daysRemaining, digitStyle),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = ringColor
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cd.title,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = theme.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val targetDateLabel = CalendarSystem.formatCompactDate(calendarType, item.targetJdn, language)
                        val remLabel = CountdownsRepository.formatCountdownRemaining(item.daysRemaining, digitStyle, language)
                        Text(
                            text = "$remLabel · $targetDateLabel",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = if (item.daysRemaining == 0) theme.holiday else theme.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { onRemoveCountdown(cd.id) }
                            .testTag("remove_countdown_${cd.id}"),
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
private fun CustomCountdownDialog(
    todayJalali: JalaliDate,
    activeCalendarType: CalendarType,
    digitStyle: DigitStyle,
    language: AppLanguage,
    strings: AppStrings,
    onSave: (PinnedCountdown) -> Unit,
    onDismiss: () -> Unit
) {
    val theme = LocalMahnegarTheme.current
    val displayFont = displayFontFamilyFor(language)
    val todayGreg = remember(todayJalali) { CalendarMath.jalaliToGregorian(todayJalali) }
    val todayHijri = remember(todayJalali) {
        CalendarMath.jalaliToHijri(todayJalali, AppConstants.HIJRI_OFFSET, HijriCalendarType.UMALQURA)
    }

    val initialCal = remember(activeCalendarType) {
        when (activeCalendarType) {
            CalendarType.JALALI -> EventCalendar.JALALI
            CalendarType.HIJRI -> EventCalendar.HIJRI
            CalendarType.GREGORIAN -> EventCalendar.GREGORIAN
        }
    }
    var calendar by remember { mutableStateOf(initialCal) }
    var year by remember {
        mutableIntStateOf(
            when (initialCal) {
                EventCalendar.JALALI -> todayJalali.year
                EventCalendar.HIJRI -> todayHijri.year
                EventCalendar.GREGORIAN -> todayGreg.year
            }
        )
    }
    var month by remember {
        mutableIntStateOf(
            when (initialCal) {
                EventCalendar.JALALI -> todayJalali.month
                EventCalendar.HIJRI -> todayHijri.month
                EventCalendar.GREGORIAN -> todayGreg.month
            }
        )
    }
    var day by remember {
        mutableIntStateOf(
            when (initialCal) {
                EventCalendar.JALALI -> todayJalali.day
                EventCalendar.HIJRI -> todayHijri.day
                EventCalendar.GREGORIAN -> todayGreg.day
            }
        )
    }
    var title by remember { mutableStateOf("") }
    var isRecurring by remember { mutableStateOf(true) }
    var showError by remember { mutableStateOf(false) }

    val maxDays = remember(calendar, year, month) {
        when (calendar) {
            EventCalendar.JALALI -> CalendarMath.jalaliMonthLength(year, month)
            EventCalendar.HIJRI -> CalendarMath.hijriMonthLength(year, month, HijriCalendarType.UMALQURA)
            EventCalendar.GREGORIAN -> CalendarMath.gregorianMonthLength(year, month)
        }
    }
    if (day > maxDays) day = maxDays

    val monthOptions = remember(calendar, language, digitStyle) {
        when (calendar) {
            EventCalendar.JALALI -> CalendarMath.jalaliMonths(language)
            EventCalendar.HIJRI -> CalendarMath.hijriMonthsNumeric(digitStyle)
            EventCalendar.GREGORIAN -> CalendarMath.gregorianMonths(language)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            ThemedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .testTag("custom_countdown_dialog")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = when (language) {
                            AppLanguage.PERSIAN -> "افزودن شمارش معکوس سفارشی"
                            AppLanguage.ARABIC -> "إضافة عد تنازلي مخصص"
                            AppLanguage.ENGLISH -> "Add Custom Countdown"
                        },
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = theme.textPrimary
                    )

                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = InputSanitizer.stripUnsafeControlChars(it, preserveNewlines = false)
                                .take(InputSanitizer.MAX_EVENT_TITLE_LENGTH)
                            if (title.isNotBlank()) showError = false
                        },
                        label = { Text(strings.eventTitlePlaceholder) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = theme.accent,
                            unfocusedBorderColor = theme.panelBorder,
                            focusedTextColor = theme.textPrimary,
                            unfocusedTextColor = theme.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_countdown_title")
                    )
                    if (showError) {
                        Text(
                            text = strings.eventTitleRequiredErr,
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.holiday
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EventCalendar.entries.forEach { cal ->
                            RoyalPillButton(
                                text = cal.localizedLabel(language),
                                selected = calendar == cal,
                                onClick = {
                                    if (calendar != cal) {
                                        calendar = cal
                                        when (cal) {
                                            EventCalendar.JALALI -> {
                                                year = todayJalali.year; month = todayJalali.month; day = todayJalali.day
                                            }
                                            EventCalendar.HIJRI -> {
                                                year = todayHijri.year; month = todayHijri.month; day = todayHijri.day
                                            }
                                            EventCalendar.GREGORIAN -> {
                                                year = todayGreg.year; month = todayGreg.month; day = todayGreg.day
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "custom_cd_cal_${cal.name.lowercase()}"
                            )
                        }
                    }

                    val minY = when (calendar) {
                        EventCalendar.JALALI -> todayJalali.year
                        EventCalendar.HIJRI -> todayHijri.year
                        EventCalendar.GREGORIAN -> todayGreg.year
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CountdownIntDropdown(
                            label = strings.converterDayLabel,
                            valueText = CalendarMath.formatInt(day, digitStyle),
                            items = (1..maxDays).map { it to CalendarMath.formatInt(it, digitStyle) },
                            onSelect = { day = it },
                            modifier = Modifier.weight(0.9f)
                        )
                        CountdownIntDropdown(
                            label = strings.converterMonthLabel,
                            valueText = monthOptions[(month - 1).coerceIn(0, 11)],
                            items = monthOptions.mapIndexed { i, lbl -> (i + 1) to lbl },
                            onSelect = { month = it },
                            modifier = Modifier.weight(1.3f)
                        )
                        CountdownIntDropdown(
                            label = strings.converterYearLabel,
                            valueText = CalendarMath.formatInt(year, digitStyle),
                            items = (minY..(minY + 15)).map { it to CalendarMath.formatInt(it, digitStyle) },
                            onSelect = { year = it },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (language) {
                                AppLanguage.PERSIAN -> "تکرار سالانه"
                                AppLanguage.ARABIC -> "تكرار سنوي"
                                AppLanguage.ENGLISH -> "Repeat every year"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textPrimary
                        )
                        Switch(
                            checked = isRecurring,
                            onCheckedChange = { isRecurring = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = theme.buttonText,
                                checkedTrackColor = theme.accent
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoyalPillButton(
                            text = strings.cancel,
                            selected = false,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        )
                        RoyalPillButton(
                            text = strings.save,
                            selected = true,
                            onClick = {
                                val cleanTitle = title.trim()
                                if (cleanTitle.isBlank()) {
                                    showError = true
                                } else {
                                    onSave(
                                        PinnedCountdown(
                                            id = "custom_${UUID.randomUUID()}",
                                            title = cleanTitle,
                                            calType = calendar,
                                            month = month,
                                            day = day,
                                            year = year,
                                            isRecurring = isRecurring,
                                            isHoliday = false
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "custom_countdown_save"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> CountdownIntDropdown(
    label: String,
    valueText: String,
    items: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalMahnegarTheme.current
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .background(theme.surfaceSoft)
                .border(1.dp, theme.panelBorder, RoundedCornerShape(12.dp))
                .clickable { expanded = true }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = theme.textMuted)
                Text(
                    valueText,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = theme.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = theme.accent, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(theme.cardBg)
                .heightIn(max = 240.dp)
        ) {
            items.forEach { (v, txt) ->
                DropdownMenuItem(
                    text = { Text(txt, color = theme.textPrimary) },
                    onClick = {
                        onSelect(v)
                        expanded = false
                    }
                )
            }
        }
    }
}

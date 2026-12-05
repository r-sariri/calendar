package com.example.ui

import android.app.Application
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.AppConstants
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.CalendarSystem
import com.example.calendar.CalendarType
import com.example.calendar.GregorianDate
import com.example.calendar.HijriCalendarType
import com.example.calendar.HijriDate
import com.example.calendar.JalaliDate
import com.example.calendar.WeekStartDay
import com.example.data.BackupManager
import com.example.data.BackupParseResult
import com.example.data.CalendarOccasion
import com.example.data.CountdownsRepository
import com.example.data.DatedOccasion
import com.example.data.EventsRepository
import com.example.data.InputSanitizer
import com.example.data.MahnegarDatabase
import com.example.data.MatchedPersonalEvent
import com.example.data.NotesRepository
import com.example.data.OccasionsRepository
import com.example.data.ParsedBackupPayload
import com.example.data.PersonalEvent
import com.example.data.PinCountdownResult
import com.example.data.PinnedCountdown
import com.example.data.ResolvedCountdown
import com.example.data.SettingsRepository
import com.example.data.TextScale
import com.example.data.UserSettings
import com.example.data.WidgetCornerSize
import com.example.data.WidgetStyle
import com.example.data.WidgetTextScale
import com.example.i18n.AppStrings
import com.example.notifications.PrayerAlarmScheduler
import com.example.notifications.StatusWidgetNotifier
import com.example.prayer.DailyPrayerTimes
import com.example.prayer.PrayerTimeCalculator
import com.example.prayer.WorldCities
import com.example.ui.components.BackgroundAssetLoader
import com.example.weather.WeatherRepository
import com.example.weather.WeatherUiState
import com.example.widget.MahnegarWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class CalendarDayCell(
    val jdn: Int,
    val jalali: JalaliDate,
    val hijri: HijriDate,
    val gregorian: GregorianDate,
    val dayOfWeek: Int, // 0 = Saturday .. 6 = Friday
    val isToday: Boolean,
    val isFriday: Boolean,
    val isHoliday: Boolean,
    val hasOccasions: Boolean,
    val hasNote: Boolean,
    val occasions: List<CalendarOccasion>,
    val personalEvents: List<MatchedPersonalEvent> = emptyList(),
    val primaryDayNumber: Int = jalali.day,
    val isWeekend: Boolean = isFriday
)

@Immutable
data class GridCellEntry(
    val cell: CalendarDayCell,
    val isCurrentMonth: Boolean
)

@Immutable
data class DayDetailState(
    val cell: CalendarDayCell,
    val prayerTimes: DailyPrayerTimes,
    val tomorrowFajrMinutes: Double,
    val noteText: String
)

private data class MonthCursor(
    val calendarType: CalendarType,
    val year: Int,
    val month: Int
)

private data class CombinedMeta(
    val pickerOpen: Boolean,
    val userSettings: UserSettings,
    val notes: Map<String, String>,
    val events: List<PersonalEvent>
)

@Immutable
data class CalendarUiState(
    val todayJdn: Int,
    val todayJalali: JalaliDate,
    val displayedYear: Int,
    val displayedMonth: Int,
    val leadingEmptySlots: Int,
    val days: List<CalendarDayCell>,
    val gridCells: List<GridCellEntry>,
    val selectedJdn: Int,
    val selectedDayDetail: DayDetailState,
    val monthOccasions: List<DatedOccasion>,
    val isMonthPickerOpen: Boolean = false,
    val calendarType: CalendarType = CalendarType.JALALI,
    val weekStart: WeekStartDay = WeekStartDay.SATURDAY
)

class BanooViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    // SettingsRepository MUST be created before MahnegarDatabase repositories so legacy-install detection
    // checks pre-existing storage before SQLite creates an empty DB on fresh installs.
    private val settingsRepo = SettingsRepository(application)
    private val initialSettings = settingsRepo.readInitialSettings()

    private val db = MahnegarDatabase.getInstance(application)
    private val occasionsRepo = OccasionsRepository(application)
    private val notesRepo = NotesRepository(application, db)
    private val eventsRepo = EventsRepository(application, db)
    private val countdownsRepo = CountdownsRepository(application, db)
    private val weatherRepo = WeatherRepository(application)

    val settings: StateFlow<UserSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialSettings)

    val notesMap: StateFlow<Map<String, String>> = notesRepo.notesFlow
    val eventsList: StateFlow<List<PersonalEvent>> = eventsRepo.eventsFlow
    val pinnedCountdowns: StateFlow<List<PinnedCountdown>> = countdownsRepo.countdownsFlow

    private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()
    private var weatherJob: Job? = null

    private val initialTodayJdn = CalendarMath.todayJdn()
    private val initialTodayJalali = CalendarMath.jdnToJalali(initialTodayJdn)
    private val initialCalendarType = savedStateHandle.get<String>(KEY_CALENDAR_TYPE)
        ?.let { CalendarType.fromWire(it) }
        ?: initialSettings.calendarType
    private val initialYearMonth = CalendarSystem.yearMonthForJdn(initialCalendarType, initialTodayJdn)

    private val _monthCursor = MutableStateFlow(
        MonthCursor(
            calendarType = initialCalendarType,
            year = savedStateHandle.get<Int>(KEY_VIEW_YEAR) ?: initialYearMonth.first,
            month = savedStateHandle.get<Int>(KEY_VIEW_MONTH) ?: initialYearMonth.second
        )
    )
    private val _selectedJdn = MutableStateFlow(
        savedStateHandle.get<Int>(KEY_SELECTED_JDN) ?: initialTodayJdn
    )
    private val _todayJdn = MutableStateFlow(initialTodayJdn)
    private val _isMonthPickerOpen = MutableStateFlow(false)

    val resolvedCountdowns: StateFlow<List<ResolvedCountdown>> = combine(
        countdownsRepo.countdownsFlow,
        _todayJdn
    ) { list, todayJdn ->
        CountdownsRepository.resolveAndSort(list, todayJdn, AppConstants.HIJRI_OFFSET, HijriCalendarType.UMALQURA)
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        CountdownsRepository.resolveAndSort(
            countdownsRepo.countdownsFlow.value,
            initialTodayJdn,
            AppConstants.HIJRI_OFFSET,
            HijriCalendarType.UMALQURA
        )
    )

    private val _locationFeedback = MutableStateFlow<String?>(null)
    val locationFeedback: StateFlow<String?> = _locationFeedback.asStateFlow()

    private val _combinedMeta = combine(
        _isMonthPickerOpen,
        settings,
        notesRepo.notesFlow,
        eventsRepo.eventsFlow
    ) { pickerOpen, userSettings, notes, events ->
        CombinedMeta(pickerOpen, userSettings, notes, events)
    }

    val calendarState: StateFlow<CalendarUiState> = combine(
        _monthCursor,
        _selectedJdn,
        _todayJdn,
        _combinedMeta
    ) { cursor, selectedJdn, todayJdn, meta ->
        val (pickerOpen, userSettings, notes, events) = meta
        val calType = userSettings.calendarType
        val weekStart = userSettings.effectiveWeekStart
        val (year, month) = if (cursor.calendarType == calType) {
            cursor.year to cursor.month
        } else {
            CalendarSystem.yearMonthForJdn(calType, selectedJdn)
        }

        val monthLen = CalendarSystem.monthLength(calType, year, month)
        val firstJdn = CalendarSystem.toJdn(calType, year, month, 1)
        val firstDow = CalendarMath.dayOfWeekSaturdayFirst(firstJdn)
        val leadingEmpty = CalendarSystem.leadingDayCount(firstDow, weekStart)
        val rows = ((leadingEmpty + monthLen + 6) / 7).coerceAtLeast(5)
        val totalSlots = rows * 7

        val cells = (1..monthLen).map { day ->
            val jdn = firstJdn + (day - 1)
            buildCell(jdn, todayJdn, userSettings, notes, events)
        }

        val gridCells = (-leadingEmpty until (totalSlots - leadingEmpty)).map { offset ->
            if (offset in 0 until monthLen) {
                GridCellEntry(cell = cells[offset], isCurrentMonth = true)
            } else {
                GridCellEntry(
                    cell = buildCell(firstJdn + offset, todayJdn, userSettings, notes, events),
                    isCurrentMonth = false
                )
            }
        }

        val monthOccasions = occasionsRepo.getOccasionsInMonth(
            calendarType = calType,
            year = year,
            month = month,
            hijriOffset = AppConstants.HIJRI_OFFSET,
            hijriType = HijriCalendarType.UMALQURA
        )

        val selectedCell = buildCell(selectedJdn, todayJdn, userSettings, notes, events)
        val (lat, lon) = userSettings.activeCoordinates()
        val tzId = userSettings.activeTimezoneId()
        val selectedTimes = PrayerTimeCalculator.calculate(
            date = selectedCell.gregorian,
            latitude = lat,
            longitude = lon,
            method = userSettings.prayerMethod,
            timezoneMode = userSettings.timezoneMode,
            timezoneId = tzId
        )
        val nextDayGreg = CalendarMath.jdnToGregorian(selectedJdn + 1)
        val nextDayTimes = PrayerTimeCalculator.calculate(
            date = nextDayGreg,
            latitude = lat,
            longitude = lon,
            method = userSettings.prayerMethod,
            timezoneMode = userSettings.timezoneMode,
            timezoneId = tzId
        )
        val selectedNote = notes[NotesRepository.keyFor(selectedCell.jalali)].orEmpty()

        CalendarUiState(
            todayJdn = todayJdn,
            todayJalali = CalendarMath.jdnToJalali(todayJdn),
            displayedYear = year,
            displayedMonth = month,
            leadingEmptySlots = leadingEmpty,
            days = cells,
            gridCells = gridCells,
            selectedJdn = selectedJdn,
            selectedDayDetail = DayDetailState(
                cell = selectedCell,
                prayerTimes = selectedTimes,
                tomorrowFajrMinutes = nextDayTimes.fajrMinutes,
                noteText = selectedNote
            ),
            monthOccasions = monthOccasions,
            isMonthPickerOpen = pickerOpen,
            calendarType = calType,
            weekStart = weekStart
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        run {
            val notes = notesRepo.notesFlow.value
            val events = eventsRepo.eventsFlow.value
            val calType = initialSettings.calendarType
            val weekStart = initialSettings.effectiveWeekStart
            val initYear = _monthCursor.value.year
            val initMonth = _monthCursor.value.month
            val initSelected = _selectedJdn.value
            val cell = buildCell(initSelected, initialTodayJdn, initialSettings, notes, events)
            val (lat, lon) = initialSettings.activeCoordinates()
            val tzId = initialSettings.activeTimezoneId()
            val times = PrayerTimeCalculator.calculate(
                date = cell.gregorian,
                latitude = lat,
                longitude = lon,
                method = initialSettings.prayerMethod,
                timezoneMode = initialSettings.timezoneMode,
                timezoneId = tzId
            )
            val tomorrowTimes = PrayerTimeCalculator.calculate(
                date = CalendarMath.jdnToGregorian(initSelected + 1),
                latitude = lat,
                longitude = lon,
                method = initialSettings.prayerMethod,
                timezoneMode = initialSettings.timezoneMode,
                timezoneId = tzId
            )
            val firstJdn = CalendarSystem.toJdn(calType, initYear, initMonth, 1)
            CalendarUiState(
                todayJdn = initialTodayJdn,
                todayJalali = initialTodayJalali,
                displayedYear = initYear,
                displayedMonth = initMonth,
                leadingEmptySlots = CalendarSystem.leadingDayCount(
                    CalendarMath.dayOfWeekSaturdayFirst(firstJdn),
                    weekStart
                ),
                days = emptyList(),
                gridCells = emptyList(),
                selectedJdn = initSelected,
                selectedDayDetail = DayDetailState(
                    cell = cell,
                    prayerTimes = times,
                    tomorrowFajrMinutes = tomorrowTimes.fajrMinutes,
                    noteText = notes[NotesRepository.keyFor(cell.jalali)].orEmpty()
                ),
                monthOccasions = emptyList(),
                calendarType = calType,
                weekStart = weekStart
            )
        }
    )

    init {
        // Keep displayed month cursor synchronized when CalendarType changes
        viewModelScope.launch {
            settings
                .map { it.calendarType }
                .distinctUntilChanged()
                .collect { calType ->
                    if (_monthCursor.value.calendarType != calType) {
                        syncCursorToDate(calType, _selectedJdn.value)
                    }
                }
        }

        // Pre-warm active theme background immediately so first paint and sub-route returns never flash
        viewModelScope.launch {
            settings
                .map { it.selectedThemeId }
                .distinctUntilChanged()
                .collect { themeId ->
                    BackgroundAssetLoader.loadFullBackground(getApplication(), themeId)
                }
        }

        // Midnight rollover observer (no 60s wakeups or polling)
        viewModelScope.launch {
            while (true) {
                val cal = java.util.Calendar.getInstance()
                val nowSec = cal.get(java.util.Calendar.HOUR_OF_DAY) * 3600L +
                    cal.get(java.util.Calendar.MINUTE) * 60L +
                    cal.get(java.util.Calendar.SECOND)
                val waitMs = ((86_400L - nowSec + 2L).coerceAtLeast(5L)) * 1000L
                delay(waitMs)
                val latest = CalendarMath.todayJdn()
                if (latest != _todayJdn.value) {
                    _todayJdn.value = latest
                }
                refreshWidgetsAndOngoingNotification()
            }
        }

        // Automatically fetch/refresh 7-day weather whenever coordinates change or cache becomes stale
        viewModelScope.launch {
            settings
                .map { it.activeCoordinates() }
                .distinctUntilChanged()
                .collect { (lat, lon) ->
                    loadWeatherForCoordinates(lat, lon, force = false)
                }
        }

        // Keep ongoing notification-shade widget and home-screen AppWidget synced with settings, events, countdowns & day changes
        viewModelScope.launch {
            combine(
                settings,
                eventsRepo.eventsFlow,
                countdownsRepo.countdownsFlow,
                _todayJdn
            ) { s, _, _, _ -> s }
                .collect { latestSettings ->
                    StatusWidgetNotifier.updateOngoingNotification(
                        getApplication(),
                        latestSettings
                    )
                    MahnegarWidgetProvider.refreshAll(getApplication())
                }
        }
    }

    private fun syncCursorToDate(calType: CalendarType, jdn: Int) {
        val (y, m) = CalendarSystem.yearMonthForJdn(calType, jdn)
        _monthCursor.value = MonthCursor(calType, y, m)
        savedStateHandle[KEY_CALENDAR_TYPE] = calType.wire
        savedStateHandle[KEY_VIEW_YEAR] = y
        savedStateHandle[KEY_VIEW_MONTH] = m
    }

    fun onAppForegrounded() {
        val latest = CalendarMath.todayJdn()
        if (latest != _todayJdn.value) {
            _todayJdn.value = latest
        }
        refreshWidgetsAndOngoingNotification()
        val (lat, lon) = settings.value.activeCoordinates()
        val cached = weatherRepo.readCached(lat, lon)
        if (cached == null || weatherRepo.isStale(cached)) {
            loadWeatherForCoordinates(lat, lon, force = false)
        }
        viewModelScope.launch(Dispatchers.IO) {
            BackupManager.maybeRunWeeklyAutoBackup(
                context = getApplication(),
                settings = settings.value,
                notesMap = notesRepo.notesFlow.value,
                events = eventsRepo.eventsFlow.value,
                countdowns = countdownsRepo.countdownsFlow.value
            )
        }
    }

    private fun refreshWidgetsAndOngoingNotification() {
        val currentSettings = settings.value
        if (currentSettings.statusNotificationEnabled) {
            StatusWidgetNotifier.updateOngoingNotification(getApplication(), currentSettings)
        }
        MahnegarWidgetProvider.refreshAll(getApplication())
    }

    fun refreshWeather(force: Boolean = true) {
        val (lat, lon) = settings.value.activeCoordinates()
        loadWeatherForCoordinates(lat, lon, force = force)
    }

    private fun loadWeatherForCoordinates(lat: Double, lon: Double, force: Boolean) {
        weatherJob?.cancel()
        weatherJob = viewModelScope.launch {
            val cached = weatherRepo.readCached(lat, lon)
            val stale = cached == null || weatherRepo.isStale(cached)
            if (cached != null) {
                _weatherState.value = WeatherUiState.Ready(
                    snapshot = cached,
                    isRefreshing = force || stale
                )
                if (!force && !stale) return@launch
            } else {
                _weatherState.value = WeatherUiState.Loading
            }

            weatherRepo.fetchForecast(lat, lon)
                .onSuccess { fresh ->
                    _weatherState.value = WeatherUiState.Ready(
                        snapshot = fresh,
                        isRefreshing = false
                    )
                }
                .onFailure {
                    if (cached != null) {
                        _weatherState.value = WeatherUiState.Ready(
                            snapshot = cached.copy(isFromCacheFallback = true),
                            isRefreshing = false
                        )
                    } else {
                        _weatherState.value = WeatherUiState.Error(
                            messageFa = AppStrings.PERSIAN.weatherUnavailable,
                            messageAr = AppStrings.ARABIC.weatherUnavailable,
                            messageEn = AppStrings.ENGLISH.weatherUnavailable
                        )
                    }
                }
        }
    }

    private fun buildCell(
        jdn: Int,
        todayJdn: Int,
        userSettings: UserSettings,
        notes: Map<String, String>,
        events: List<PersonalEvent>
    ): CalendarDayCell {
        val calType = userSettings.calendarType
        val j = CalendarMath.jdnToJalali(jdn)
        val h = CalendarMath.jdnToHijri(jdn, AppConstants.HIJRI_OFFSET, HijriCalendarType.UMALQURA)
        val g = CalendarMath.jdnToGregorian(jdn)
        val dow = CalendarMath.dayOfWeekSaturdayFirst(jdn)
        val occs = occasionsRepo.getOccasionsForDate(calType, j, h, g, jdn)
        val matchedEvents = EventsRepository.eventsForDate(events, j, h, HijriCalendarType.UMALQURA, g)
        val isFri = dow == 6
        val isWknd = CalendarSystem.isWeekend(calType, dow)
        val isHol = isWknd || occs.any { it.isHoliday }
        val hasNote = !notes[NotesRepository.keyFor(j)].isNullOrBlank()
        val primaryDay = CalendarSystem.dayOfMonthForJdn(calType, jdn)
        return CalendarDayCell(
            jdn = jdn,
            jalali = j,
            hijri = h,
            gregorian = g,
            dayOfWeek = dow,
            isToday = jdn == todayJdn,
            isFriday = isFri,
            isHoliday = isHol,
            hasOccasions = occs.isNotEmpty(),
            hasNote = hasNote,
            occasions = occs,
            personalEvents = matchedEvents,
            primaryDayNumber = primaryDay,
            isWeekend = isWknd
        )
    }

    fun todayDetail(): DayDetailState {
        val current = calendarState.value
        if (current.selectedDayDetail.cell.isToday) return current.selectedDayDetail
        val s = settings.value
        val todayJdn = current.todayJdn
        val cell = buildCell(todayJdn, todayJdn, s, notesRepo.notesFlow.value, eventsRepo.eventsFlow.value)
        val (lat, lon) = s.activeCoordinates()
        val tzId = s.activeTimezoneId()
        val times = PrayerTimeCalculator.calculate(cell.gregorian, lat, lon, s.prayerMethod, s.timezoneMode, tzId)
        val nextTimes = PrayerTimeCalculator.calculate(
            CalendarMath.jdnToGregorian(todayJdn + 1),
            lat,
            lon,
            s.prayerMethod,
            s.timezoneMode,
            tzId
        )
        return DayDetailState(
            cell = cell,
            prayerTimes = times,
            tomorrowFajrMinutes = nextTimes.fajrMinutes,
            noteText = notesRepo.notesFlow.value[NotesRepository.keyFor(cell.jalali)].orEmpty()
        )
    }

    fun selectDay(jdn: Int) {
        _selectedJdn.value = jdn
        savedStateHandle[KEY_SELECTED_JDN] = jdn
    }

    fun saveNote(date: JalaliDate, text: String) {
        notesRepo.saveNote(date, text)
    }

    fun deleteNote(date: JalaliDate) {
        notesRepo.deleteNote(date)
    }

    fun upsertPersonalEvent(event: PersonalEvent) {
        eventsRepo.upsertEvent(event)
        syncAlarmsLater()
    }

    fun deletePersonalEvent(id: String) {
        eventsRepo.deleteEvent(id)
        syncAlarmsLater()
    }

    fun nextMonth() {
        val calType = settings.value.calendarType
        val cur = _monthCursor.value
        val bounds = CalendarSystem.yearBounds(calType)
        val (baseY, baseM) = if (cur.calendarType == calType) cur.year to cur.month else CalendarSystem.yearMonthForJdn(calType, _selectedJdn.value)
        val (rawNextY, nextM) = CalendarSystem.nextMonth(baseY, baseM)
        val nextY = rawNextY.coerceIn(bounds.first, bounds.last)
        _monthCursor.value = MonthCursor(calType, nextY, nextM)
        savedStateHandle[KEY_CALENDAR_TYPE] = calType.wire
        savedStateHandle[KEY_VIEW_YEAR] = nextY
        savedStateHandle[KEY_VIEW_MONTH] = nextM
    }

    fun previousMonth() {
        val calType = settings.value.calendarType
        val cur = _monthCursor.value
        val bounds = CalendarSystem.yearBounds(calType)
        val (baseY, baseM) = if (cur.calendarType == calType) cur.year to cur.month else CalendarSystem.yearMonthForJdn(calType, _selectedJdn.value)
        val (rawPrevY, prevM) = CalendarSystem.prevMonth(baseY, baseM)
        val prevY = rawPrevY.coerceIn(bounds.first, bounds.last)
        _monthCursor.value = MonthCursor(calType, prevY, prevM)
        savedStateHandle[KEY_CALENDAR_TYPE] = calType.wire
        savedStateHandle[KEY_VIEW_YEAR] = prevY
        savedStateHandle[KEY_VIEW_MONTH] = prevM
    }

    fun setMonthYear(year: Int, month: Int) {
        val calType = settings.value.calendarType
        val bounds = CalendarSystem.yearBounds(calType)
        val clampedY = year.coerceIn(bounds.first, bounds.last)
        val clampedM = month.coerceIn(1, 12)
        _monthCursor.value = MonthCursor(calType, clampedY, clampedM)
        savedStateHandle[KEY_CALENDAR_TYPE] = calType.wire
        savedStateHandle[KEY_VIEW_YEAR] = clampedY
        savedStateHandle[KEY_VIEW_MONTH] = clampedM
        _isMonthPickerOpen.value = false
    }

    fun jumpToToday(): Boolean {
        val latestToday = CalendarMath.todayJdn()
        _todayJdn.value = latestToday
        val calType = settings.value.calendarType
        val (y, m) = CalendarSystem.yearMonthForJdn(calType, latestToday)
        val cur = _monthCursor.value
        val alreadyViewingToday =
            cur.calendarType == calType &&
                cur.year == y &&
                cur.month == m &&
                _selectedJdn.value == latestToday
        syncCursorToDate(calType, latestToday)
        _selectedJdn.value = latestToday
        savedStateHandle[KEY_SELECTED_JDN] = latestToday
        return alreadyViewingToday
    }

    fun jumpToDate(jdn: Int) {
        val calType = settings.value.calendarType
        syncCursorToDate(calType, jdn)
        _selectedJdn.value = jdn
        savedStateHandle[KEY_SELECTED_JDN] = jdn
    }

    fun openMonthPicker() {
        _isMonthPickerOpen.value = true
    }

    fun closeMonthPicker() {
        _isMonthPickerOpen.value = false
    }

    fun getUpcomingOccasions(horizonDays: Int = 365): List<DatedOccasion> {
        return occasionsRepo.getUpcomingOccasions(
            fromJdn = _todayJdn.value,
            daysHorizon = horizonDays,
            hijriOffset = AppConstants.HIJRI_OFFSET,
            hijriType = HijriCalendarType.UMALQURA,
            calendarType = settings.value.calendarType
        )
    }

    fun getMonthOccasions(year: Int, month: Int): List<DatedOccasion> {
        return occasionsRepo.getOccasionsInMonth(
            calendarType = settings.value.calendarType,
            year = year,
            month = month,
            hijriOffset = AppConstants.HIJRI_OFFSET,
            hijriType = HijriCalendarType.UMALQURA
        )
    }

    fun markHotspotHintSeen() {
        viewModelScope.launch { settingsRepo.markHotspotHintSeen() }
    }

    fun setShowWeatherOnGrid(show: Boolean) {
        viewModelScope.launch { settingsRepo.setShowWeatherOnGrid(show) }
    }

    fun selectCity(cityId: String) {
        viewModelScope.launch {
            settingsRepo.selectCity(cityId)
            syncAlarmsLater()
        }
    }

    fun setManualCoordinates(lat: Double, lon: Double) {
        val (safeLat, safeLon) = InputSanitizer.sanitizeCoordinates(lat, lon) ?: return
        viewModelScope.launch {
            settingsRepo.setManualLocation(safeLat, safeLon)
            syncAlarmsLater()
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setNotificationsEnabled(enabled)
            delay(150)
            PrayerAlarmScheduler.syncAlarms(
                getApplication(),
                settings.value,
                eventsRepo.eventsFlow.value,
                countdownsRepo.countdownsFlow.value
            )
        }
    }

    fun setStatusNotificationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setStatusNotificationEnabled(enabled)
            delay(100)
            StatusWidgetNotifier.updateOngoingNotification(
                getApplication(),
                settings.value
            )
        }
    }

    fun setTextScale(scale: TextScale) {
        viewModelScope.launch { settingsRepo.setTextScale(scale) }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            settingsRepo.setLanguage(lang)
            syncAlarmsLater()
        }
    }

    fun setCalendarType(type: CalendarType) {
        syncCursorToDate(type, _selectedJdn.value)
        viewModelScope.launch {
            settingsRepo.setCalendarType(type)
            syncAlarmsLater()
        }
    }

    fun setGregorianWeekStart(day: WeekStartDay) {
        viewModelScope.launch { settingsRepo.setGregorianWeekStart(day) }
    }

    fun completeOnboarding(language: AppLanguage, calendarType: CalendarType) {
        val today = CalendarMath.todayJdn()
        _todayJdn.value = today
        _selectedJdn.value = today
        savedStateHandle[KEY_SELECTED_JDN] = today
        syncCursorToDate(calendarType, today)
        viewModelScope.launch {
            settingsRepo.completeOnboarding(language, calendarType)
            syncAlarmsLater()
        }
    }

    fun markQiblaGuideSeen() {
        setQiblaGuideSeen(true)
    }

    fun setQiblaGuideSeen(seen: Boolean) {
        viewModelScope.launch { settingsRepo.setHasSeenQiblaGuide(seen) }
    }

    fun setSelectedThemeId(themeId: String) {
        viewModelScope.launch { settingsRepo.setSelectedThemeId(themeId) }
    }

    fun setWidgetStyle(style: WidgetStyle) {
        viewModelScope.launch { settingsRepo.setWidgetStyle(style) }
    }

    fun setWidgetCustomColorArgb(argb: Int) {
        viewModelScope.launch { settingsRepo.setWidgetCustomColorArgb(argb) }
    }

    fun setWidgetOpacityPercent(percent: Int) {
        viewModelScope.launch { settingsRepo.setWidgetOpacityPercent(percent) }
    }

    fun setWidgetCornerSize(cornerSize: WidgetCornerSize) {
        viewModelScope.launch { settingsRepo.setWidgetCornerSize(cornerSize) }
    }

    fun setWidgetTextScale(scale: WidgetTextScale) {
        viewModelScope.launch { settingsRepo.setWidgetTextScale(scale) }
    }

    fun setShowCountdownInWidget(show: Boolean) {
        viewModelScope.launch { settingsRepo.setShowCountdownInWidget(show) }
    }

    fun setAutoWeeklyBackupEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setAutoWeeklyBackupEnabled(enabled)
            if (enabled) {
                withContext(Dispatchers.IO) {
                    BackupManager.maybeRunWeeklyAutoBackup(
                        context = getApplication(),
                        settings = settings.value.copy(autoWeeklyBackupEnabled = true),
                        notesMap = notesRepo.notesFlow.value,
                        events = eventsRepo.eventsFlow.value,
                        countdowns = countdownsRepo.countdownsFlow.value
                    )
                }
            }
        }
    }

    fun isOccasionPinned(occ: CalendarOccasion): Boolean = countdownsRepo.isOccasionPinned(occ)

    fun toggleOccasionCountdown(occ: CalendarOccasion): PinCountdownResult {
        val res = countdownsRepo.toggleOccasionPin(occ, _todayJdn.value, settings.value.language)
        if (res != PinCountdownResult.LIMIT_REACHED) {
            syncAlarmsLater()
            refreshWidgetsAndOngoingNotification()
        }
        return res
    }

    fun addCustomCountdown(cd: PinnedCountdown): PinCountdownResult {
        val res = countdownsRepo.addCustomCountdown(cd)
        if (res != PinCountdownResult.LIMIT_REACHED) {
            syncAlarmsLater()
            refreshWidgetsAndOngoingNotification()
        }
        return res
    }

    fun removeCountdown(id: String) {
        countdownsRepo.removeCountdown(id)
        syncAlarmsLater()
        refreshWidgetsAndOngoingNotification()
    }

    fun nearestWidgetCountdownLine(
        userSettings: UserSettings = settings.value,
        resolved: List<ResolvedCountdown> = resolvedCountdowns.value
    ): String? {
        if (!userSettings.showCountdownInWidget) return null
        val first = resolved.firstOrNull() ?: return null
        val rem = CountdownsRepository.formatCountdownRemaining(
            daysRemaining = first.daysRemaining,
            digitStyle = userSettings.digitStyle,
            language = userSettings.language
        )
        return "⏳ ${first.countdown.title}: $rem"
    }

    fun exportBackupJson(): String {
        val now = System.currentTimeMillis()
        val json = BackupManager.buildBackupJson(
            notesMap = notesRepo.notesFlow.value,
            events = eventsRepo.eventsFlow.value,
            countdowns = countdownsRepo.countdownsFlow.value,
            settings = settings.value,
            exportedAtMillis = now
        )
        viewModelScope.launch { settingsRepo.setLastBackupMillis(now) }
        return json
    }

    fun parseAndValidateBackup(raw: String): BackupParseResult {
        return BackupManager.parseAndVerifyBackup(raw)
    }

    fun applyBackup(payload: ParsedBackupPayload, merge: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                BackupManager.applyBackup(
                    payload = payload,
                    merge = merge,
                    db = db,
                    settingsRepo = settingsRepo,
                    notesRepo = notesRepo,
                    eventsRepo = eventsRepo,
                    countdownsRepo = countdownsRepo
                )
            }
            payload.settings?.let { syncCursorToDate(it.calendarType, _selectedJdn.value) }
            syncAlarmsLater()
            refreshWidgetsAndOngoingNotification()
            onDone()
        }
    }

    private fun syncAlarmsLater() {
        viewModelScope.launch {
            delay(150)
            PrayerAlarmScheduler.syncAlarms(
                getApplication(),
                settings.value,
                eventsRepo.eventsFlow.value,
                countdownsRepo.countdownsFlow.value
            )
        }
    }

    private fun applyDetectedCoordinates(lat: Double, lon: Double) {
        val nearest = WorldCities.findNearestCity(lat, lon, context = getApplication())
        val lang = settings.value.language
        viewModelScope.launch {
            if (nearest != null) {
                settingsRepo.selectCity(nearest.id)
            } else {
                settingsRepo.setGpsLocation(lat, lon)
            }
            syncAlarmsLater()
        }
        _locationFeedback.value = if (nearest != null) {
            val cityName = nearest.localizedName(lang)
            when (lang) {
                AppLanguage.PERSIAN -> "نزدیک‌ترین شهر انتخاب شد: $cityName"
                AppLanguage.ARABIC -> "تم اختيار أقرب مدينة: $cityName"
                AppLanguage.ENGLISH -> "Nearest city selected: $cityName"
            }
        } else {
            AppStrings.forLanguage(lang).gpsAppliedSuccess
        }
    }

    @Suppress("MissingPermission")
    fun detectDeviceLocation() {
        val context = getApplication<Application>()
        val lang = settings.value.language
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            _locationFeedback.value = when (lang) {
                AppLanguage.PERSIAN -> "سرویس موقعیت مکانی در دسترس نیست"
                AppLanguage.ARABIC -> "خدمة الموقع غير متوفرة"
                AppLanguage.ENGLISH -> "Location service unavailable"
            }
            return
        }

        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )

        var bestLocation: Location? = null
        for (p in providers) {
            val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull()
            if (loc != null && (bestLocation == null || loc.accuracy < bestLocation.accuracy)) {
                bestLocation = loc
            }
        }

        if (bestLocation != null) {
            applyDetectedCoordinates(bestLocation.latitude, bestLocation.longitude)
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val provider = when {
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                    lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                    else -> null
                }
                if (provider != null) {
                    runCatching {
                        lm.getCurrentLocation(provider, null, context.mainExecutor) { loc ->
                            if (loc != null) {
                                applyDetectedCoordinates(loc.latitude, loc.longitude)
                            } else {
                                _locationFeedback.value = when (lang) {
                                    AppLanguage.PERSIAN -> "مختصات دریافت نشد؛ از لیست شهرها انتخاب کنید"
                                    AppLanguage.ARABIC -> "تعذر تحديد الإحداثيات؛ اختر من قائمة المدن"
                                    AppLanguage.ENGLISH -> "Could not lock location; choose from cities"
                                }
                            }
                        }
                    }
                    return
                }
            }
            _locationFeedback.value = when (lang) {
                AppLanguage.PERSIAN -> "موقعیت مکانی در دسترس نیست؛ از لیست شهرها انتخاب کنید"
                AppLanguage.ARABIC -> "الموقع غير متاح؛ يرجى اختيار مدينة"
                AppLanguage.ENGLISH -> "Location unavailable; please pick a city"
            }
        }
    }

    fun clearLocationFeedback() {
        _locationFeedback.update { null }
    }

    companion object {
        private const val KEY_CALENDAR_TYPE = "calendar_type"
        private const val KEY_VIEW_YEAR = "view_year"
        private const val KEY_VIEW_MONTH = "view_month"
        private const val KEY_SELECTED_JDN = "selected_jdn"
    }
}

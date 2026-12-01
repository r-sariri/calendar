package com.example.ui

import android.app.Application
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.AppConstants
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.GregorianDate
import com.example.calendar.HijriCalendarType
import com.example.calendar.HijriDate
import com.example.calendar.JalaliDate
import com.example.data.CalendarOccasion
import com.example.data.DatedOccasion
import com.example.data.EventsRepository
import com.example.data.MatchedPersonalEvent
import com.example.data.NotesRepository
import com.example.data.OccasionsRepository
import com.example.data.PersonalEvent
import com.example.data.SettingsRepository
import com.example.data.TextScale
import com.example.data.UserSettings
import com.example.data.WidgetCornerSize
import com.example.data.WidgetStyle
import com.example.notifications.PrayerAlarmScheduler
import com.example.notifications.StatusWidgetNotifier
import com.example.prayer.DailyPrayerTimes
import com.example.prayer.IranCities
import com.example.prayer.PrayerTimeCalculator
import com.example.ui.components.BackgroundAssetLoader
import com.example.weather.WeatherRepository
import com.example.weather.WeatherUiState
import com.example.widget.MahnegarWidgetProvider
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
    val personalEvents: List<MatchedPersonalEvent> = emptyList()
)

data class GridCellEntry(
    val cell: CalendarDayCell,
    val isCurrentMonth: Boolean
)

data class DayDetailState(
    val cell: CalendarDayCell,
    val prayerTimes: DailyPrayerTimes,
    val tomorrowFajrMinutes: Double,
    val noteText: String
)

private data class CombinedMeta(
    val pickerOpen: Boolean,
    val userSettings: UserSettings,
    val notes: Map<String, String>,
    val events: List<PersonalEvent>
)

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
    val isMonthPickerOpen: Boolean = false
)

class BanooViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val occasionsRepo = OccasionsRepository(application)
    private val notesRepo = NotesRepository(application)
    private val eventsRepo = EventsRepository(application)
    private val weatherRepo = WeatherRepository(application)

    private val initialSettings = settingsRepo.readInitialSettings()

    val settings: StateFlow<UserSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialSettings)

    val notesMap: StateFlow<Map<String, String>> = notesRepo.notesFlow
    val eventsList: StateFlow<List<PersonalEvent>> = eventsRepo.eventsFlow

    private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()
    private var weatherJob: Job? = null

    private val initialTodayJdn = CalendarMath.todayJdn()
    private val initialTodayJalali = CalendarMath.jdnToJalali(initialTodayJdn)

    private val _displayedYear = MutableStateFlow(
        savedStateHandle.get<Int>(KEY_VIEW_YEAR) ?: initialTodayJalali.year
    )
    private val _displayedMonth = MutableStateFlow(
        savedStateHandle.get<Int>(KEY_VIEW_MONTH) ?: initialTodayJalali.month
    )
    private val _selectedJdn = MutableStateFlow(
        savedStateHandle.get<Int>(KEY_SELECTED_JDN) ?: initialTodayJdn
    )
    private val _todayJdn = MutableStateFlow(initialTodayJdn)
    private val _isMonthPickerOpen = MutableStateFlow(false)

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
        _displayedYear,
        _displayedMonth,
        _selectedJdn,
        _todayJdn,
        _combinedMeta
    ) { year, month, selectedJdn, todayJdn, meta ->
        val (pickerOpen, userSettings, notes, events) = meta
        val monthLen = CalendarMath.jalaliMonthLength(year, month)
        val firstJdn = CalendarMath.jalaliToJdn(year, month, 1)
        val leadingEmpty = CalendarMath.dayOfWeekSaturdayFirst(firstJdn)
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

        val monthOccasions = occasionsRepo.getOccasionsInJalaliMonth(
            jy = year,
            jm = month,
            hijriOffset = AppConstants.HIJRI_OFFSET,
            hijriType = HijriCalendarType.UMALQURA
        )

        val selectedCell = buildCell(selectedJdn, todayJdn, userSettings, notes, events)
        val (lat, lon) = userSettings.activeCoordinates()
        val selectedTimes = PrayerTimeCalculator.calculate(
            date = selectedCell.gregorian,
            latitude = lat,
            longitude = lon,
            method = userSettings.prayerMethod,
            timezoneMode = userSettings.timezoneMode
        )
        val nextDayGreg = CalendarMath.jdnToGregorian(selectedJdn + 1)
        val nextDayTimes = PrayerTimeCalculator.calculate(
            date = nextDayGreg,
            latitude = lat,
            longitude = lon,
            method = userSettings.prayerMethod,
            timezoneMode = userSettings.timezoneMode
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
            isMonthPickerOpen = pickerOpen
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        run {
            val notes = notesRepo.notesFlow.value
            val events = eventsRepo.eventsFlow.value
            val initYear = _displayedYear.value
            val initMonth = _displayedMonth.value
            val initSelected = _selectedJdn.value
            val cell = buildCell(initSelected, initialTodayJdn, initialSettings, notes, events)
            val (lat, lon) = initialSettings.activeCoordinates()
            val times = PrayerTimeCalculator.calculate(
                date = cell.gregorian,
                latitude = lat,
                longitude = lon,
                method = initialSettings.prayerMethod,
                timezoneMode = initialSettings.timezoneMode
            )
            val tomorrowTimes = PrayerTimeCalculator.calculate(
                date = CalendarMath.jdnToGregorian(initSelected + 1),
                latitude = lat,
                longitude = lon,
                method = initialSettings.prayerMethod,
                timezoneMode = initialSettings.timezoneMode
            )
            CalendarUiState(
                todayJdn = initialTodayJdn,
                todayJalali = initialTodayJalali,
                displayedYear = initYear,
                displayedMonth = initMonth,
                leadingEmptySlots = CalendarMath.dayOfWeekSaturdayFirst(
                    CalendarMath.jalaliToJdn(initYear, initMonth, 1)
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
                monthOccasions = emptyList()
            )
        }
    )

    init {
        runCatching {
            val failures = CalendarMath.runConversionSelfTests()
            if (failures.isEmpty()) {
                Log.i("BanooSelfTest", "Calendar conversion self-tests PASSED (26 Azar 1405 = 17 Dec 2026 Thu, 1 Farvardin 1405 = 21 Mar 2026)")
            } else {
                Log.e("BanooSelfTest", "Calendar conversion self-tests FAILED: $failures")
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

        viewModelScope.launch {
            while (true) {
                val nowMs = System.currentTimeMillis()
                val waitMs = (60_000L - (nowMs % 60_000L) + 150L).coerceIn(1_000L, 60_150L)
                delay(waitMs)
                val latest = CalendarMath.todayJdn()
                if (latest != _todayJdn.value) {
                    _todayJdn.value = latest
                }
                val currentSettings = settings.value
                if (currentSettings.statusNotificationEnabled) {
                    StatusWidgetNotifier.updateOngoingNotification(
                        getApplication(),
                        currentSettings
                    )
                }
                MahnegarWidgetProvider.refreshAll(getApplication())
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

        // Keep ongoing notification-shade widget and home-screen AppWidget synced with settings, events & day changes
        viewModelScope.launch {
            combine(settings, eventsRepo.eventsFlow, _todayJdn) { s, _, _ -> s }
                .collect { latestSettings ->
                    StatusWidgetNotifier.updateOngoingNotification(
                        getApplication(),
                        latestSettings
                    )
                    MahnegarWidgetProvider.refreshAll(getApplication())
                }
        }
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
                            messageFa = "دریافت پیش‌بینی آب‌وهوا ممکن نشد",
                            messageEn = "Unable to load weather forecast"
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
        val j = CalendarMath.jdnToJalali(jdn)
        val h = CalendarMath.jdnToHijri(jdn, AppConstants.HIJRI_OFFSET, HijriCalendarType.UMALQURA)
        val g = CalendarMath.jdnToGregorian(jdn)
        val dow = CalendarMath.dayOfWeekSaturdayFirst(jdn)
        val occs = occasionsRepo.getOccasionsForDate(j, h, jdn)
        val matchedEvents = EventsRepository.eventsForDate(events, j, h, HijriCalendarType.UMALQURA)
        val isFri = dow == 6
        val isHol = isFri || occs.any { it.isHoliday }
        val hasNote = !notes[NotesRepository.keyFor(j)].isNullOrBlank()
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
            personalEvents = matchedEvents
        )
    }

    fun todayDetail(): DayDetailState {
        val current = calendarState.value
        if (current.selectedDayDetail.cell.isToday) return current.selectedDayDetail
        val s = settings.value
        val todayJdn = current.todayJdn
        val cell = buildCell(todayJdn, todayJdn, s, notesRepo.notesFlow.value, eventsRepo.eventsFlow.value)
        val (lat, lon) = s.activeCoordinates()
        val times = PrayerTimeCalculator.calculate(cell.gregorian, lat, lon, s.prayerMethod, s.timezoneMode)
        val nextTimes = PrayerTimeCalculator.calculate(
            CalendarMath.jdnToGregorian(todayJdn + 1),
            lat,
            lon,
            s.prayerMethod,
            s.timezoneMode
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
        val m = _displayedMonth.value
        val y = _displayedYear.value
        val nextY = if (m == 12) y + 1 else y
        val nextM = if (m == 12) 1 else m + 1
        _displayedYear.value = nextY
        _displayedMonth.value = nextM
        savedStateHandle[KEY_VIEW_YEAR] = nextY
        savedStateHandle[KEY_VIEW_MONTH] = nextM
    }

    fun previousMonth() {
        val m = _displayedMonth.value
        val y = _displayedYear.value
        val prevY = if (m == 1) y - 1 else y
        val prevM = if (m == 1) 12 else m - 1
        _displayedYear.value = prevY
        _displayedMonth.value = prevM
        savedStateHandle[KEY_VIEW_YEAR] = prevY
        savedStateHandle[KEY_VIEW_MONTH] = prevM
    }

    fun setMonthYear(year: Int, month: Int) {
        val clampedY = year.coerceIn(1300, 1500)
        val clampedM = month.coerceIn(1, 12)
        _displayedYear.value = clampedY
        _displayedMonth.value = clampedM
        savedStateHandle[KEY_VIEW_YEAR] = clampedY
        savedStateHandle[KEY_VIEW_MONTH] = clampedM
        _isMonthPickerOpen.value = false
    }

    fun jumpToToday(): Boolean {
        val latestToday = CalendarMath.todayJdn()
        _todayJdn.value = latestToday
        val todayJ = CalendarMath.jdnToJalali(latestToday)
        val alreadyViewingToday =
            _displayedYear.value == todayJ.year &&
                _displayedMonth.value == todayJ.month &&
                _selectedJdn.value == latestToday
        _displayedYear.value = todayJ.year
        _displayedMonth.value = todayJ.month
        _selectedJdn.value = latestToday
        savedStateHandle[KEY_VIEW_YEAR] = todayJ.year
        savedStateHandle[KEY_VIEW_MONTH] = todayJ.month
        savedStateHandle[KEY_SELECTED_JDN] = latestToday
        return alreadyViewingToday
    }

    fun jumpToDate(jdn: Int) {
        val j = CalendarMath.jdnToJalali(jdn)
        _displayedYear.value = j.year
        _displayedMonth.value = j.month
        _selectedJdn.value = jdn
        savedStateHandle[KEY_VIEW_YEAR] = j.year
        savedStateHandle[KEY_VIEW_MONTH] = j.month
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
            hijriType = HijriCalendarType.UMALQURA
        )
    }

    fun getMonthOccasions(year: Int, month: Int): List<DatedOccasion> {
        return occasionsRepo.getOccasionsInJalaliMonth(
            jy = year,
            jm = month,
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
        viewModelScope.launch {
            settingsRepo.setManualLocation(lat.coerceIn(-90.0, 90.0), lon.coerceIn(-180.0, 180.0))
            syncAlarmsLater()
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setNotificationsEnabled(enabled)
            delay(150)
            PrayerAlarmScheduler.syncAlarms(getApplication(), settings.value, eventsRepo.eventsFlow.value)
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

    fun setShowBottomNav(show: Boolean) {
        viewModelScope.launch { settingsRepo.setShowBottomNav(show) }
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

    private fun syncAlarmsLater() {
        viewModelScope.launch {
            delay(150)
            PrayerAlarmScheduler.syncAlarms(getApplication(), settings.value, eventsRepo.eventsFlow.value)
        }
    }

    private fun applyDetectedCoordinates(lat: Double, lon: Double) {
        val nearest = IranCities.findNearestCity(lat, lon)
        viewModelScope.launch {
            if (nearest != null) {
                settingsRepo.selectCity(nearest.id)
            } else {
                settingsRepo.setGpsLocation(lat, lon)
            }
            syncAlarmsLater()
        }
        _locationFeedback.value = if (nearest != null) {
            if (settings.value.language == AppLanguage.PERSIAN) {
                "نزدیک‌ترین شهر انتخاب شد: ${nearest.nameFa}"
            } else {
                "Nearest city selected: ${nearest.nameEn}"
            }
        } else {
            if (settings.value.language == AppLanguage.PERSIAN) {
                "موقعیت مکانی ثبت شد"
            } else {
                "Current location saved"
            }
        }
    }

    @Suppress("MissingPermission")
    fun detectDeviceLocation() {
        val context = getApplication<Application>()
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            _locationFeedback.value = if (settings.value.language == AppLanguage.PERSIAN) {
                "سرویس موقعیت مکانی در دسترس نیست"
            } else {
                "Location service unavailable"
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
                                _locationFeedback.value = if (settings.value.language == AppLanguage.PERSIAN) {
                                    "مختصات دریافت نشد؛ از لیست شهرها انتخاب کنید"
                                } else {
                                    "Could not lock location; choose from cities"
                                }
                            }
                        }
                    }
                    return
                }
            }
            _locationFeedback.value = if (settings.value.language == AppLanguage.PERSIAN) {
                "موقعیت مکانی در دسترس نیست؛ از لیست شهرها انتخاب کنید"
            } else {
                "Location unavailable; please pick a city"
            }
        }
    }

    fun clearLocationFeedback() {
        _locationFeedback.update { null }
    }

    companion object {
        private const val KEY_VIEW_YEAR = "view_year"
        private const val KEY_VIEW_MONTH = "view_month"
        private const val KEY_SELECTED_JDN = "selected_jdn"
    }
}

package com.example.data

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.CalendarType
import com.example.calendar.DigitStyle
import com.example.calendar.WeekStartDay
import com.example.i18n.AppStrings
import com.example.prayer.GlobalCity
import com.example.prayer.PrayerMethod
import com.example.prayer.PrayerTimeCalculator
import com.example.prayer.TimezoneMode
import com.example.prayer.WorldCities
import com.example.ui.theme.MahnegarThemes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

private val Context.banooDataStore: DataStore<Preferences> by preferencesDataStore(name = "banoo_settings")

enum class LocationMode { CITY, GPS, MANUAL }

enum class TextScale(val factor: Float, val stepIndex: Int) {
    SMALL(0.88f, 0),
    MEDIUM(1.0f, 1),
    LARGE(1.14f, 2),
    EXTRA_LARGE(1.28f, 3);

    companion object {
        fun fromStepIndex(index: Int): TextScale =
            entries.firstOrNull { it.stepIndex == index } ?: MEDIUM
    }
}

enum class WidgetStyle {
    WHITE, DARK, APP_THEME, CUSTOM
}

enum class WidgetCornerSize(val stepIndex: Int, val radiusDp: Float) {
    SMALL(0, 10f),
    MEDIUM(1, 18f),
    LARGE(2, 26f);

    companion object {
        fun fromStepIndex(index: Int): WidgetCornerSize =
            entries.firstOrNull { it.stepIndex == index } ?: LARGE
    }
}

enum class WidgetTextScale(val stepIndex: Int, val factor: Float) {
    NORMAL(0, 1.0f),
    LARGE(1, 1.26f),
    EXTRA_LARGE(2, 1.42f);

    companion object {
        fun fromStepIndex(index: Int): WidgetTextScale =
            entries.firstOrNull { it.stepIndex == index } ?: LARGE

        fun fromWire(value: String?): WidgetTextScale =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LARGE
    }
}

@Immutable
data class UserSettings(
    val locationMode: LocationMode = LocationMode.CITY,
    val selectedCityId: String = "tehran",
    val gpsLatitude: Double = 35.6892,
    val gpsLongitude: Double = 51.3890,
    val manualLatitude: Double = 35.6892,
    val manualLongitude: Double = 51.3890,
    val notificationsEnabled: Boolean = false,
    val statusNotificationEnabled: Boolean = false,
    val language: AppLanguage = AppLanguage.PERSIAN,
    val calendarType: CalendarType = CalendarType.JALALI,
    val gregorianWeekStart: WeekStartDay = WeekStartDay.SUNDAY,
    val hasCompletedOnboarding: Boolean = false,
    val showBottomNav: Boolean = true,
    val hasSeenHotspotHint: Boolean = false,
    val hasSeenQiblaGuide: Boolean = false,
    val showWeatherOnGrid: Boolean = true,
    val textScale: TextScale = TextScale.MEDIUM,
    val selectedThemeId: String = MahnegarThemes.DEFAULT_THEME_ID,
    val widgetStyle: WidgetStyle = WidgetStyle.APP_THEME,
    val widgetCustomColorArgb: Int = DEFAULT_WIDGET_CUSTOM_COLOR,
    val widgetOpacityPercent: Int = 85,
    val widgetCornerSize: WidgetCornerSize = WidgetCornerSize.LARGE,
    val widgetTextScale: WidgetTextScale = WidgetTextScale.LARGE,
    val showCountdownInWidget: Boolean = false,
    val lastBackupMillis: Long = 0L,
    val autoWeeklyBackupEnabled: Boolean = false
) {
    val digitStyle: DigitStyle get() = CalendarMath.digitStyleFor(language)

    val effectiveWeekStart: WeekStartDay
        get() = when (calendarType) {
            CalendarType.JALALI, CalendarType.HIJRI -> WeekStartDay.SATURDAY
            CalendarType.GREGORIAN -> gregorianWeekStart
        }

    fun activeCity(): GlobalCity = WorldCities.findById(selectedCityId)

    val prayerMethod: PrayerMethod
        get() = when (locationMode) {
            LocationMode.CITY -> {
                val c = activeCity()
                PrayerTimeCalculator.resolveAutoMethod(c.countryCode, c.latitude, c.longitude)
            }
            LocationMode.GPS -> PrayerTimeCalculator.resolveAutoMethod(null, gpsLatitude, gpsLongitude)
            LocationMode.MANUAL -> PrayerTimeCalculator.resolveAutoMethod(null, manualLatitude, manualLongitude)
        }

    val timezoneMode: TimezoneMode
        get() = when (locationMode) {
            LocationMode.CITY -> if (activeCity().isIran) TimezoneMode.AUTO_TEHRAN else TimezoneMode.SYSTEM
            LocationMode.GPS -> if (isInsideIran(gpsLatitude, gpsLongitude)) TimezoneMode.AUTO_TEHRAN else TimezoneMode.SYSTEM
            LocationMode.MANUAL -> if (isInsideIran(manualLatitude, manualLongitude)) TimezoneMode.AUTO_TEHRAN else TimezoneMode.SYSTEM
        }

    fun activeTimezoneId(): String? = when (locationMode) {
        LocationMode.CITY -> activeCity().timezoneId
        LocationMode.GPS -> if (isInsideIran(gpsLatitude, gpsLongitude)) "Asia/Tehran" else null
        LocationMode.MANUAL -> if (isInsideIran(manualLatitude, manualLongitude)) "Asia/Tehran" else null
    }

    fun activeCoordinates(): Pair<Double, Double> = when (locationMode) {
        LocationMode.CITY -> {
            val c = activeCity()
            c.latitude to c.longitude
        }
        LocationMode.GPS -> gpsLatitude to gpsLongitude
        LocationMode.MANUAL -> manualLatitude to manualLongitude
    }

    fun activeLocationLabel(): String {
        val strings = AppStrings.forLanguage(language)
        return when (locationMode) {
            LocationMode.CITY -> activeCity().localizedName(language)
            LocationMode.GPS -> strings.myCurrentLocation
            LocationMode.MANUAL -> strings.customCoordinates
        }
    }

    companion object {
        const val DEFAULT_WIDGET_CUSTOM_COLOR: Int = 0xFF2F6FE0.toInt()

        private fun isInsideIran(lat: Double, lon: Double): Boolean =
            lat in 25.0..39.8 && lon in 44.0..63.4
    }
}

class SettingsRepository(private val context: Context) {

    init {
        WorldCities.ensureLoaded(context.applicationContext)
    }

    private val syncPrefs by lazy {
        context.getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)
    }

    // Evaluate legacy-install presence BEFORE SQLite DB or DataStore opens a new file on fresh install.
    private val existingUserAtInit: Boolean = detectExistingUserStorage(context)

    private fun detectExistingUserStorage(ctx: Context): Boolean {
        val sp = ctx.getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)
        if (sp.contains(SYNC_KEY_THEME) || sp.contains(SYNC_KEY_LANGUAGE)) return true
        val dsFile = File(ctx.filesDir, "datastore/banoo_settings.preferences_pb")
        if (dsFile.exists() && dsFile.length() > 0L) return true
        val dbFile = ctx.getDatabasePath(MahnegarDatabase.DATABASE_NAME)
        if (dbFile.exists() && dbFile.length() > 0L) return true
        return false
    }

    private object Keys {
        val LOCATION_MODE = stringPreferencesKey("location_mode")
        val CITY_ID = stringPreferencesKey("selected_city_id")
        val GPS_LAT = doublePreferencesKey("gps_lat")
        val GPS_LON = doublePreferencesKey("gps_lon")
        val MANUAL_LAT = doublePreferencesKey("manual_lat")
        val MANUAL_LON = doublePreferencesKey("manual_lon")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val LANGUAGE = stringPreferencesKey("language")
        val CALENDAR_TYPE = stringPreferencesKey("calendar_type")
        val GREGORIAN_WEEK_START = stringPreferencesKey("gregorian_week_start")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val SEEN_HINT = booleanPreferencesKey("has_seen_hotspot_hint")
        val SEEN_QIBLA_GUIDE = booleanPreferencesKey("has_seen_qibla_guide")
        val SHOW_WEATHER_GRID = booleanPreferencesKey("show_weather_on_grid")
        val TEXT_SCALE = stringPreferencesKey("text_scale")
        val STATUS_NOTIF = booleanPreferencesKey("status_notification_enabled")
        val SELECTED_THEME = stringPreferencesKey("mahnegar:theme")
        val WIDGET_STYLE = stringPreferencesKey("mahnegar:widget_style")
        val WIDGET_COLOR = intPreferencesKey("mahnegar:widget_custom_color")
        val WIDGET_OPACITY = intPreferencesKey("mahnegar:widget_opacity")
        val WIDGET_CORNER = stringPreferencesKey("mahnegar:widget_corner")
        val WIDGET_TEXT_SCALE = stringPreferencesKey("mahnegar:widget_text_scale")
        val WIDGET_SHOW_COUNTDOWN = booleanPreferencesKey("mahnegar:widget_show_countdown")
        val LAST_BACKUP_MILLIS = longPreferencesKey("mahnegar:last_backup_millis")
        val AUTO_WEEKLY_BACKUP = booleanPreferencesKey("mahnegar:auto_weekly_backup")
    }

    fun readInitialSettings(): UserSettings {
        val themeId = MahnegarThemes.byId(syncPrefs.getString(SYNC_KEY_THEME, null)).id
        val lang = syncPrefs.getString(SYNC_KEY_LANGUAGE, null)?.let { AppLanguage.fromWire(it) }
            ?: AppLanguage.PERSIAN
        val calType = syncPrefs.getString(SYNC_KEY_CALENDAR_TYPE, null)?.let { CalendarType.fromWire(it) }
            ?: CalendarType.JALALI
        val weekStart = syncPrefs.getString(SYNC_KEY_WEEK_START, null)?.let { WeekStartDay.fromWire(it) }
            ?: WeekStartDay.SUNDAY
        val onboardingDone = if (syncPrefs.contains(SYNC_KEY_ONBOARDING_DONE)) {
            syncPrefs.getBoolean(SYNC_KEY_ONBOARDING_DONE, false)
        } else {
            existingUserAtInit
        }
        return UserSettings(
            language = lang,
            calendarType = calType,
            gregorianWeekStart = weekStart,
            hasCompletedOnboarding = onboardingDone,
            selectedThemeId = themeId
        )
    }

    val settingsFlow: Flow<UserSettings> = context.banooDataStore.data.map { prefs ->
        val themeId = MahnegarThemes.byId(prefs[Keys.SELECTED_THEME]).id
        val lang = prefs[Keys.LANGUAGE]?.let { AppLanguage.fromWire(it) } ?: AppLanguage.PERSIAN
        val calType = prefs[Keys.CALENDAR_TYPE]?.let { CalendarType.fromWire(it) } ?: CalendarType.JALALI
        val weekStart = prefs[Keys.GREGORIAN_WEEK_START]?.let { WeekStartDay.fromWire(it) } ?: WeekStartDay.SUNDAY

        val explicitOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING]
        val onboardingDone = when {
            explicitOnboarding != null -> explicitOnboarding
            syncPrefs.contains(SYNC_KEY_ONBOARDING_DONE) -> syncPrefs.getBoolean(SYNC_KEY_ONBOARDING_DONE, false)
            else -> existingUserAtInit
        }

        syncPrefs.edit()
            .putString(SYNC_KEY_THEME, themeId)
            .putString(SYNC_KEY_LANGUAGE, lang.wire)
            .putString(SYNC_KEY_CALENDAR_TYPE, calType.wire)
            .putString(SYNC_KEY_WEEK_START, weekStart.wire)
            .apply()

        UserSettings(
            locationMode = prefs[Keys.LOCATION_MODE]?.let { runCatching { LocationMode.valueOf(it) }.getOrNull() }
                ?: LocationMode.CITY,
            selectedCityId = prefs[Keys.CITY_ID] ?: "tehran",
            gpsLatitude = prefs[Keys.GPS_LAT] ?: 35.6892,
            gpsLongitude = prefs[Keys.GPS_LON] ?: 51.3890,
            manualLatitude = prefs[Keys.MANUAL_LAT] ?: 35.6892,
            manualLongitude = prefs[Keys.MANUAL_LON] ?: 51.3890,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: false,
            statusNotificationEnabled = prefs[Keys.STATUS_NOTIF] ?: false,
            language = lang,
            calendarType = calType,
            gregorianWeekStart = weekStart,
            hasCompletedOnboarding = onboardingDone,
            showBottomNav = true,
            hasSeenHotspotHint = prefs[Keys.SEEN_HINT] ?: false,
            hasSeenQiblaGuide = prefs[Keys.SEEN_QIBLA_GUIDE] ?: false,
            showWeatherOnGrid = prefs[Keys.SHOW_WEATHER_GRID] ?: true,
            textScale = prefs[Keys.TEXT_SCALE]?.let { runCatching { TextScale.valueOf(it) }.getOrNull() }
                ?: TextScale.MEDIUM,
            selectedThemeId = themeId,
            widgetStyle = prefs[Keys.WIDGET_STYLE]?.let { runCatching { WidgetStyle.valueOf(it) }.getOrNull() }
                ?: WidgetStyle.APP_THEME,
            widgetCustomColorArgb = prefs[Keys.WIDGET_COLOR] ?: UserSettings.DEFAULT_WIDGET_CUSTOM_COLOR,
            widgetOpacityPercent = (prefs[Keys.WIDGET_OPACITY] ?: 85).coerceIn(0, 100),
            widgetCornerSize = prefs[Keys.WIDGET_CORNER]?.let { runCatching { WidgetCornerSize.valueOf(it) }.getOrNull() }
                ?: WidgetCornerSize.LARGE,
            widgetTextScale = WidgetTextScale.fromWire(prefs[Keys.WIDGET_TEXT_SCALE]),
            showCountdownInWidget = prefs[Keys.WIDGET_SHOW_COUNTDOWN] ?: false,
            lastBackupMillis = prefs[Keys.LAST_BACKUP_MILLIS] ?: 0L,
            autoWeeklyBackupEnabled = prefs[Keys.AUTO_WEEKLY_BACKUP] ?: false
        )
    }

    suspend fun selectCity(cityId: String) {
        val validId = WorldCities.findById(cityId, context).id
        context.banooDataStore.edit {
            it[Keys.LOCATION_MODE] = LocationMode.CITY.name
            it[Keys.CITY_ID] = validId
        }
    }

    suspend fun setGpsLocation(lat: Double, lon: Double) {
        context.banooDataStore.edit {
            it[Keys.LOCATION_MODE] = LocationMode.GPS.name
            it[Keys.GPS_LAT] = lat
            it[Keys.GPS_LON] = lon
        }
    }

    suspend fun setManualLocation(lat: Double, lon: Double) {
        context.banooDataStore.edit {
            it[Keys.LOCATION_MODE] = LocationMode.MANUAL.name
            it[Keys.MANUAL_LAT] = lat
            it[Keys.MANUAL_LON] = lon
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.banooDataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setLanguage(lang: AppLanguage) {
        syncPrefs.edit().putString(SYNC_KEY_LANGUAGE, lang.wire).apply()
        context.banooDataStore.edit {
            it[Keys.LANGUAGE] = lang.name
            if (it[Keys.HAS_COMPLETED_ONBOARDING] == null) {
                val done = if (syncPrefs.contains(SYNC_KEY_ONBOARDING_DONE)) {
                    syncPrefs.getBoolean(SYNC_KEY_ONBOARDING_DONE, false)
                } else {
                    existingUserAtInit
                }
                it[Keys.HAS_COMPLETED_ONBOARDING] = done
            }
        }
    }

    suspend fun setCalendarType(type: CalendarType) {
        syncPrefs.edit().putString(SYNC_KEY_CALENDAR_TYPE, type.wire).apply()
        context.banooDataStore.edit { it[Keys.CALENDAR_TYPE] = type.wire }
    }

    suspend fun setGregorianWeekStart(day: WeekStartDay) {
        syncPrefs.edit().putString(SYNC_KEY_WEEK_START, day.wire).apply()
        context.banooDataStore.edit { it[Keys.GREGORIAN_WEEK_START] = day.wire }
    }

    suspend fun completeOnboarding(language: AppLanguage, calendarType: CalendarType) {
        syncPrefs.edit()
            .putString(SYNC_KEY_LANGUAGE, language.wire)
            .putString(SYNC_KEY_CALENDAR_TYPE, calendarType.wire)
            .putBoolean(SYNC_KEY_ONBOARDING_DONE, true)
            .apply()
        context.banooDataStore.edit {
            it[Keys.LANGUAGE] = language.name
            it[Keys.CALENDAR_TYPE] = calendarType.wire
            it[Keys.HAS_COMPLETED_ONBOARDING] = true
        }
    }

    suspend fun markHotspotHintSeen() {
        context.banooDataStore.edit { it[Keys.SEEN_HINT] = true }
    }

    suspend fun markQiblaGuideSeen() {
        setHasSeenQiblaGuide(true)
    }

    suspend fun setHasSeenQiblaGuide(seen: Boolean) {
        context.banooDataStore.edit { it[Keys.SEEN_QIBLA_GUIDE] = seen }
    }

    suspend fun setShowWeatherOnGrid(show: Boolean) {
        context.banooDataStore.edit { it[Keys.SHOW_WEATHER_GRID] = show }
    }

    suspend fun setTextScale(scale: TextScale) {
        context.banooDataStore.edit { it[Keys.TEXT_SCALE] = scale.name }
    }

    suspend fun setStatusNotificationEnabled(enabled: Boolean) {
        context.banooDataStore.edit { it[Keys.STATUS_NOTIF] = enabled }
    }

    suspend fun setSelectedThemeId(themeId: String) {
        val validId = MahnegarThemes.byId(themeId).id
        syncPrefs.edit().putString(SYNC_KEY_THEME, validId).apply()
        context.banooDataStore.edit { it[Keys.SELECTED_THEME] = validId }
    }

    suspend fun setWidgetStyle(style: WidgetStyle) {
        context.banooDataStore.edit { it[Keys.WIDGET_STYLE] = style.name }
    }

    suspend fun setWidgetCustomColorArgb(argb: Int) {
        context.banooDataStore.edit {
            it[Keys.WIDGET_STYLE] = WidgetStyle.CUSTOM.name
            it[Keys.WIDGET_COLOR] = argb
        }
    }

    suspend fun setWidgetOpacityPercent(percent: Int) {
        context.banooDataStore.edit { it[Keys.WIDGET_OPACITY] = percent.coerceIn(0, 100) }
    }

    suspend fun setWidgetCornerSize(cornerSize: WidgetCornerSize) {
        context.banooDataStore.edit { it[Keys.WIDGET_CORNER] = cornerSize.name }
    }

    suspend fun setWidgetTextScale(scale: WidgetTextScale) {
        context.banooDataStore.edit { it[Keys.WIDGET_TEXT_SCALE] = scale.name }
    }

    suspend fun setShowCountdownInWidget(show: Boolean) {
        context.banooDataStore.edit { it[Keys.WIDGET_SHOW_COUNTDOWN] = show }
    }

    suspend fun setLastBackupMillis(millis: Long) {
        context.banooDataStore.edit { it[Keys.LAST_BACKUP_MILLIS] = millis.coerceAtLeast(0L) }
    }

    suspend fun setAutoWeeklyBackupEnabled(enabled: Boolean) {
        context.banooDataStore.edit { it[Keys.AUTO_WEEKLY_BACKUP] = enabled }
    }

    suspend fun applyRestoredSettings(restored: UserSettings) {
        val validTheme = MahnegarThemes.byId(restored.selectedThemeId).id
        val validCity = WorldCities.findById(restored.selectedCityId, context).id
        syncPrefs.edit()
            .putString(SYNC_KEY_THEME, validTheme)
            .putString(SYNC_KEY_LANGUAGE, restored.language.wire)
            .putString(SYNC_KEY_CALENDAR_TYPE, restored.calendarType.wire)
            .putString(SYNC_KEY_WEEK_START, restored.gregorianWeekStart.wire)
            .putBoolean(SYNC_KEY_ONBOARDING_DONE, true)
            .apply()
        context.banooDataStore.edit {
            it[Keys.LOCATION_MODE] = restored.locationMode.name
            it[Keys.CITY_ID] = validCity
            it[Keys.GPS_LAT] = restored.gpsLatitude
            it[Keys.GPS_LON] = restored.gpsLongitude
            it[Keys.MANUAL_LAT] = restored.manualLatitude
            it[Keys.MANUAL_LON] = restored.manualLongitude
            it[Keys.NOTIFICATIONS] = restored.notificationsEnabled
            it[Keys.STATUS_NOTIF] = restored.statusNotificationEnabled
            it[Keys.LANGUAGE] = restored.language.name
            it[Keys.CALENDAR_TYPE] = restored.calendarType.wire
            it[Keys.GREGORIAN_WEEK_START] = restored.gregorianWeekStart.wire
            it[Keys.HAS_COMPLETED_ONBOARDING] = true
            it[Keys.SHOW_WEATHER_GRID] = restored.showWeatherOnGrid
            it[Keys.TEXT_SCALE] = restored.textScale.name
            it[Keys.SELECTED_THEME] = validTheme
            it[Keys.WIDGET_STYLE] = restored.widgetStyle.name
            it[Keys.WIDGET_COLOR] = restored.widgetCustomColorArgb
            it[Keys.WIDGET_OPACITY] = restored.widgetOpacityPercent.coerceIn(0, 100)
            it[Keys.WIDGET_CORNER] = restored.widgetCornerSize.name
            it[Keys.WIDGET_TEXT_SCALE] = restored.widgetTextScale.name
            it[Keys.WIDGET_SHOW_COUNTDOWN] = restored.showCountdownInWidget
            it[Keys.AUTO_WEEKLY_BACKUP] = restored.autoWeeklyBackupEnabled
        }
    }

    companion object {
        private const val SYNC_PREFS_NAME = "mahnegar_sync_prefs"
        private const val SYNC_KEY_THEME = "sync_theme_id"
        private const val SYNC_KEY_LANGUAGE = "sync_language"
        private const val SYNC_KEY_CALENDAR_TYPE = "sync_calendar_type"
        private const val SYNC_KEY_WEEK_START = "sync_week_start"
        private const val SYNC_KEY_ONBOARDING_DONE = "sync_onboarding_done"

        fun isSystemReducedMotion(context: Context): Boolean = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

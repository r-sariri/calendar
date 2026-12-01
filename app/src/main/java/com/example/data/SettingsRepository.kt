package com.example.data

import android.content.Context
import android.provider.Settings
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.DigitStyle
import com.example.prayer.IranCities
import com.example.prayer.PrayerMethod
import com.example.prayer.TimezoneMode
import com.example.ui.theme.MahnegarThemes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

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
    val showBottomNav: Boolean = false,
    val hasSeenHotspotHint: Boolean = false,
    val showWeatherOnGrid: Boolean = true,
    val textScale: TextScale = TextScale.MEDIUM,
    val selectedThemeId: String = MahnegarThemes.DEFAULT_THEME_ID,
    val widgetStyle: WidgetStyle = WidgetStyle.APP_THEME,
    val widgetCustomColorArgb: Int = DEFAULT_WIDGET_CUSTOM_COLOR,
    val widgetOpacityPercent: Int = 85,
    val widgetCornerSize: WidgetCornerSize = WidgetCornerSize.LARGE
) {
    val digitStyle: DigitStyle get() = CalendarMath.digitStyleFor(language)
    val prayerMethod: PrayerMethod get() = PrayerMethod.TEHRAN
    val timezoneMode: TimezoneMode get() = TimezoneMode.AUTO_TEHRAN

    fun activeCoordinates(): Pair<Double, Double> = when (locationMode) {
        LocationMode.CITY -> {
            val c = IranCities.findById(selectedCityId)
            c.latitude to c.longitude
        }
        LocationMode.GPS -> gpsLatitude to gpsLongitude
        LocationMode.MANUAL -> manualLatitude to manualLongitude
    }

    fun activeLocationLabel(): String = when (locationMode) {
        LocationMode.CITY -> {
            val c = IranCities.findById(selectedCityId)
            if (language == AppLanguage.PERSIAN) c.nameFa else c.nameEn
        }
        LocationMode.GPS -> {
            if (language == AppLanguage.PERSIAN) "موقعیت فعلی" else "Current Location"
        }
        LocationMode.MANUAL -> {
            if (language == AppLanguage.PERSIAN) "مختصات دستی" else "Custom Coordinates"
        }
    }

    companion object {
        const val DEFAULT_WIDGET_CUSTOM_COLOR: Int = 0xFF2F6FE0.toInt()
    }
}

class SettingsRepository(private val context: Context) {

    private val syncPrefs by lazy {
        context.getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)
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
        val SHOW_BOTTOM_NAV = booleanPreferencesKey("show_bottom_nav")
        val SEEN_HINT = booleanPreferencesKey("has_seen_hotspot_hint")
        val SHOW_WEATHER_GRID = booleanPreferencesKey("show_weather_on_grid")
        val TEXT_SCALE = stringPreferencesKey("text_scale")
        val STATUS_NOTIF = booleanPreferencesKey("status_notification_enabled")
        val SELECTED_THEME = stringPreferencesKey("mahnegar:theme")
        val WIDGET_STYLE = stringPreferencesKey("mahnegar:widget_style")
        val WIDGET_COLOR = intPreferencesKey("mahnegar:widget_custom_color")
        val WIDGET_OPACITY = intPreferencesKey("mahnegar:widget_opacity")
        val WIDGET_CORNER = stringPreferencesKey("mahnegar:widget_corner")
    }

    fun readInitialSettings(): UserSettings {
        val themeId = MahnegarThemes.byId(syncPrefs.getString(SYNC_KEY_THEME, null)).id
        return UserSettings(
            selectedThemeId = themeId
        )
    }

    val settingsFlow: Flow<UserSettings> = context.banooDataStore.data.map { prefs ->
        val themeId = MahnegarThemes.byId(prefs[Keys.SELECTED_THEME]).id
        syncPrefs.edit()
            .putString(SYNC_KEY_THEME, themeId)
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
            language = prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                ?: AppLanguage.PERSIAN,
            showBottomNav = prefs[Keys.SHOW_BOTTOM_NAV] ?: false,
            hasSeenHotspotHint = prefs[Keys.SEEN_HINT] ?: false,
            showWeatherOnGrid = prefs[Keys.SHOW_WEATHER_GRID] ?: true,
            textScale = prefs[Keys.TEXT_SCALE]?.let { runCatching { TextScale.valueOf(it) }.getOrNull() }
                ?: TextScale.MEDIUM,
            selectedThemeId = themeId,
            widgetStyle = prefs[Keys.WIDGET_STYLE]?.let { runCatching { WidgetStyle.valueOf(it) }.getOrNull() }
                ?: WidgetStyle.APP_THEME,
            widgetCustomColorArgb = prefs[Keys.WIDGET_COLOR] ?: UserSettings.DEFAULT_WIDGET_CUSTOM_COLOR,
            widgetOpacityPercent = (prefs[Keys.WIDGET_OPACITY] ?: 85).coerceIn(0, 100),
            widgetCornerSize = prefs[Keys.WIDGET_CORNER]?.let { runCatching { WidgetCornerSize.valueOf(it) }.getOrNull() }
                ?: WidgetCornerSize.LARGE
        )
    }

    suspend fun selectCity(cityId: String) {
        context.banooDataStore.edit {
            it[Keys.LOCATION_MODE] = LocationMode.CITY.name
            it[Keys.CITY_ID] = cityId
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
        context.banooDataStore.edit { it[Keys.LANGUAGE] = lang.name }
    }

    suspend fun setShowBottomNav(show: Boolean) {
        context.banooDataStore.edit { it[Keys.SHOW_BOTTOM_NAV] = show }
    }

    suspend fun markHotspotHintSeen() {
        context.banooDataStore.edit { it[Keys.SEEN_HINT] = true }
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

    companion object {
        private const val SYNC_PREFS_NAME = "mahnegar_sync_prefs"
        private const val SYNC_KEY_THEME = "sync_theme_id"

        fun isSystemReducedMotion(context: Context): Boolean = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

package com.example.weather

import android.content.Context
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.GregorianDate
import com.example.calendar.JalaliDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

enum class WeatherKind {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    SNOW,
    STORM;

    fun label(lang: AppLanguage): String = when (this) {
        CLEAR -> if (lang == AppLanguage.PERSIAN) "آفتابی" else "Clear"
        PARTLY_CLOUDY -> if (lang == AppLanguage.PERSIAN) "نیمه‌ابری" else "Partly Cloudy"
        CLOUDY -> if (lang == AppLanguage.PERSIAN) "ابری" else "Cloudy"
        FOG -> if (lang == AppLanguage.PERSIAN) "مه‌آلود" else "Foggy"
        RAIN -> if (lang == AppLanguage.PERSIAN) "بارانی" else "Rainy"
        SNOW -> if (lang == AppLanguage.PERSIAN) "برفی" else "Snowy"
        STORM -> if (lang == AppLanguage.PERSIAN) "رعد و برق" else "Storm"
    }

    companion object {
        fun fromWmoCode(code: Int): WeatherKind = when (code) {
            0 -> CLEAR
            1, 2 -> PARTLY_CLOUDY
            3 -> CLOUDY
            45, 48 -> FOG
            in 51..67, in 80..82 -> RAIN
            in 71..77, in 85..86 -> SNOW
            in 95..99 -> STORM
            else -> PARTLY_CLOUDY
        }
    }
}

data class DailyForecast(
    val jdn: Int,
    val jalali: JalaliDate,
    val dayOfWeek: Int,
    val weatherCode: Int,
    val kind: WeatherKind,
    val maxTempC: Int,
    val minTempC: Int,
    val precipProbability: Int
)

data class WeatherCacheSnapshot(
    val locationKey: String,
    val days: List<DailyForecast>,
    val updatedAtMillis: Long,
    val isFromCacheFallback: Boolean = false
)

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Ready(
        val snapshot: WeatherCacheSnapshot,
        val isRefreshing: Boolean = false
    ) : WeatherUiState
    data class Error(val messageFa: String, val messageEn: String) : WeatherUiState
}

class WeatherRepository(context: Context) {

    private val prefs = context.getSharedPreferences("banoo_weather_cache", Context.MODE_PRIVATE)

    fun locationKey(lat: Double, lon: Double): String =
        String.format(Locale.US, "%.3f,%.3f", lat, lon)

    fun readCached(lat: Double, lon: Double): WeatherCacheSnapshot? {
        val key = locationKey(lat, lon)
        val cachedKey = prefs.getString(KEY_LOC, null) ?: return null
        if (cachedKey != key) return null
        val raw = prefs.getString(KEY_JSON, null) ?: return null
        val ts = prefs.getLong(KEY_TS, 0L)
        val parsed = runCatching { parseOpenMeteoResponse(raw) }.getOrNull() ?: return null
        if (parsed.isEmpty()) return null
        return WeatherCacheSnapshot(
            locationKey = key,
            days = parsed,
            updatedAtMillis = ts,
            isFromCacheFallback = false
        )
    }

    fun isStale(snapshot: WeatherCacheSnapshot, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return (nowMillis - snapshot.updatedAtMillis) >= THREE_HOURS_MS
    }

    suspend fun fetchForecast(lat: Double, lon: Double): Result<WeatherCacheSnapshot> =
        withContext(Dispatchers.IO) {
            runCatching {
                val urlStr = String.format(
                    Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=Asia/Tehran&forecast_days=7",
                    lat,
                    lon
                )
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 9000
                    readTimeout = 9000
                    requestMethod = "GET"
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        error("HTTP $code")
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val days = parseOpenMeteoResponse(body)
                    if (days.isEmpty()) error("Empty weather payload")
                    val now = System.currentTimeMillis()
                    val key = locationKey(lat, lon)
                    prefs.edit()
                        .putString(KEY_LOC, key)
                        .putString(KEY_JSON, body)
                        .putLong(KEY_TS, now)
                        .apply()
                    WeatherCacheSnapshot(
                        locationKey = key,
                        days = days,
                        updatedAtMillis = now,
                        isFromCacheFallback = false
                    )
                } finally {
                    conn.disconnect()
                }
            }
        }

    companion object {
        private const val KEY_LOC = "cached_location_key"
        private const val KEY_JSON = "cached_json"
        private const val KEY_TS = "cached_timestamp"
        private const val THREE_HOURS_MS = 3L * 60L * 60L * 1000L

        private fun extractDailySection(jsonText: String): String {
            val idx = jsonText.indexOf("\"daily\"")
            if (idx < 0) return jsonText
            val braceStart = jsonText.indexOf('{', idx)
            if (braceStart < 0) return jsonText
            var depth = 0
            for (i in braceStart until jsonText.length) {
                when (jsonText[i]) {
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) return jsonText.substring(braceStart, i + 1)
                    }
                }
            }
            return jsonText.substring(braceStart)
        }

        private fun extractArrayItems(section: String, fieldName: String): List<String> {
            val regex = Regex("\"${Regex.escape(fieldName)}\"\\s*:\\s*\\[(.*?)]", RegexOption.DOT_MATCHES_ALL)
            val match = regex.find(section) ?: return emptyList()
            val raw = match.groupValues[1].trim()
            if (raw.isEmpty()) return emptyList()
            return raw.split(',').map { it.trim().trim('"') }
        }

        fun parseOpenMeteoResponse(jsonText: String): List<DailyForecast> {
            val dailySection = extractDailySection(jsonText)
            val dates = extractArrayItems(dailySection, "time")
            val codes = extractArrayItems(dailySection, "weather_code")
            val maxT = extractArrayItems(dailySection, "temperature_2m_max")
            val minT = extractArrayItems(dailySection, "temperature_2m_min")
            val precip = extractArrayItems(dailySection, "precipitation_probability_max")

            return buildList {
                for (i in dates.indices) {
                    val dateParts = dates[i].split("-")
                    if (dateParts.size != 3) continue
                    val gy = dateParts[0].toIntOrNull() ?: continue
                    val gm = dateParts[1].toIntOrNull() ?: continue
                    val gd = dateParts[2].toIntOrNull() ?: continue
                    val g = GregorianDate(gy, gm, gd)
                    val jdn = CalendarMath.gregorianToJdn(g.year, g.month, g.day)
                    val jalali = CalendarMath.jdnToJalali(jdn)
                    val dow = CalendarMath.dayOfWeekSaturdayFirst(jdn)
                    val wCode = codes.getOrNull(i)?.toDoubleOrNull()?.roundToInt() ?: 1
                    val tMax = maxT.getOrNull(i)?.toDoubleOrNull()?.roundToInt() ?: 0
                    val tMin = minT.getOrNull(i)?.toDoubleOrNull()?.roundToInt() ?: 0
                    val pop = precip.getOrNull(i)?.toDoubleOrNull()?.roundToInt() ?: 0
                    add(
                        DailyForecast(
                            jdn = jdn,
                            jalali = jalali,
                            dayOfWeek = dow,
                            weatherCode = wCode,
                            kind = WeatherKind.fromWmoCode(wCode),
                            maxTempC = tMax,
                            minTempC = tMin,
                            precipProbability = pop
                        )
                    )
                }
            }
        }
    }
}

package com.example.weather

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.GregorianDate
import com.example.calendar.JalaliDate
import com.example.data.InputSanitizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

enum class WeatherProvider {
    OPEN_METEO,
    WTTR_IN;

    companion object {
        fun fromWire(value: String?): WeatherProvider =
            entries.firstOrNull { it.name == value } ?: OPEN_METEO
    }
}

enum class WeatherKind {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    SNOW,
    STORM;

    fun label(lang: AppLanguage): String = when (this) {
        CLEAR -> when (lang) {
            AppLanguage.PERSIAN -> "آفتابی"
            AppLanguage.ARABIC -> "صحو"
            AppLanguage.ENGLISH -> "Clear"
        }
        PARTLY_CLOUDY -> when (lang) {
            AppLanguage.PERSIAN -> "نیمه‌ابری"
            AppLanguage.ARABIC -> "غائم جزئياً"
            AppLanguage.ENGLISH -> "Partly Cloudy"
        }
        CLOUDY -> when (lang) {
            AppLanguage.PERSIAN -> "ابری"
            AppLanguage.ARABIC -> "غائم"
            AppLanguage.ENGLISH -> "Cloudy"
        }
        FOG -> when (lang) {
            AppLanguage.PERSIAN -> "مه‌آلود"
            AppLanguage.ARABIC -> "ضبابي"
            AppLanguage.ENGLISH -> "Foggy"
        }
        RAIN -> when (lang) {
            AppLanguage.PERSIAN -> "بارانی"
            AppLanguage.ARABIC -> "ممطر"
            AppLanguage.ENGLISH -> "Rainy"
        }
        SNOW -> when (lang) {
            AppLanguage.PERSIAN -> "برفی"
            AppLanguage.ARABIC -> "مثلج"
            AppLanguage.ENGLISH -> "Snowy"
        }
        STORM -> when (lang) {
            AppLanguage.PERSIAN -> "رعد و برق"
            AppLanguage.ARABIC -> "عاصفة رعدية"
            AppLanguage.ENGLISH -> "Storm"
        }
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

        fun wwoToWmoCode(wwoCode: Int): Int = when (wwoCode) {
            113 -> 0
            116 -> 2
            119, 122 -> 3
            143, 248, 260 -> 45
            176, 263, 266, 281, 284, 293, 296, 299, 302, 305, 308, 311, 314, 353, 356, 359 -> 61
            179, 182, 185, 227, 230, 317, 320, 323, 326, 329, 332, 335, 338, 350, 362, 365, 368, 371, 374, 377 -> 73
            200, 386, 389, 392, 395 -> 95
            else -> 2
        }
    }
}

@Immutable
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

@Immutable
data class WeatherCacheSnapshot(
    val locationKey: String,
    val days: List<DailyForecast>,
    val updatedAtMillis: Long,
    val isFromCacheFallback: Boolean = false,
    val provider: WeatherProvider = WeatherProvider.OPEN_METEO
)

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Ready(
        val snapshot: WeatherCacheSnapshot,
        val isRefreshing: Boolean = false
    ) : WeatherUiState
    data class Error(
        val messageFa: String,
        val messageEn: String,
        val messageAr: String = messageFa
    ) : WeatherUiState {
        fun localizedMessage(lang: AppLanguage): String = when (lang) {
            AppLanguage.PERSIAN -> messageFa
            AppLanguage.ARABIC -> messageAr
            AppLanguage.ENGLISH -> messageEn
        }
    }
}

/**
 * Offline-resilient WeatherRepository tailored for networks with intermittent blocking/throttling:
 * - Strict HTTPS-only connections with bounded timeouts
 * - Exponential backoff retries
 * - Automatic provider fallback: Open-Meteo -> wttr.in
 * - 3-hour on-device cache fallback preserving previous successful forecast
 */
class WeatherRepository(context: Context) {

    private val prefs = context.getSharedPreferences("banoo_weather_cache", Context.MODE_PRIVATE)

    fun locationKey(lat: Double, lon: Double): String =
        String.format(Locale.US, "%.3f,%.3f", lat, lon)

    fun readCached(lat: Double, lon: Double): WeatherCacheSnapshot? {
        val (safeLat, safeLon) = InputSanitizer.sanitizeCoordinates(lat, lon) ?: return null
        val key = locationKey(safeLat, safeLon)
        val cachedKey = prefs.getString(KEY_LOC, null) ?: return null
        if (cachedKey != key) return null
        val raw = prefs.getString(KEY_JSON, null) ?: return null
        val ts = prefs.getLong(KEY_TS, 0L)
        val provider = WeatherProvider.fromWire(prefs.getString(KEY_PROVIDER, null))
        val parsed = runCatching {
            when (provider) {
                WeatherProvider.OPEN_METEO -> parseOpenMeteoResponse(raw)
                WeatherProvider.WTTR_IN -> parseWttrResponse(raw)
            }
        }.getOrNull() ?: return null
        if (parsed.isEmpty()) return null
        return WeatherCacheSnapshot(
            locationKey = key,
            days = parsed,
            updatedAtMillis = ts,
            isFromCacheFallback = false,
            provider = provider
        )
    }

    fun isStale(snapshot: WeatherCacheSnapshot, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return (nowMillis - snapshot.updatedAtMillis) >= THREE_HOURS_MS
    }

    suspend fun fetchForecast(lat: Double, lon: Double): Result<WeatherCacheSnapshot> =
        withContext(Dispatchers.IO) {
            runCatching {
                val (safeLat, safeLon) = InputSanitizer.sanitizeCoordinates(lat, lon)
                    ?: error("Invalid coordinates")

                val openMeteoAttempt = fetchWithBackoff {
                    val urlStr = String.format(
                        Locale.US,
                        "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto&forecast_days=7",
                        safeLat,
                        safeLon
                    )
                    val body = executeHttpsGet(urlStr)
                    val days = parseOpenMeteoResponse(body)
                    if (days.isEmpty()) error("Empty Open-Meteo payload")
                    Triple(WeatherProvider.OPEN_METEO, body, days)
                }

                val (provider, rawBody, days) = openMeteoAttempt.getOrElse {
                    // Fallback provider for restricted or throttled networks
                    fetchWithBackoff {
                        val fallbackUrl = String.format(
                            Locale.US,
                            "https://wttr.in/%.4f,%.4f?format=j1",
                            safeLat,
                            safeLon
                        )
                        val body = executeHttpsGet(fallbackUrl)
                        val days = parseWttrResponse(body)
                        if (days.isEmpty()) error("Empty wttr.in payload")
                        Triple(WeatherProvider.WTTR_IN, body, days)
                    }.getOrThrow()
                }

                val now = System.currentTimeMillis()
                val key = locationKey(safeLat, safeLon)
                prefs.edit()
                    .putString(KEY_LOC, key)
                    .putString(KEY_JSON, rawBody)
                    .putString(KEY_PROVIDER, provider.name)
                    .putLong(KEY_TS, now)
                    .apply()
                WeatherCacheSnapshot(
                    locationKey = key,
                    days = days,
                    updatedAtMillis = now,
                    isFromCacheFallback = false,
                    provider = provider
                )
            }
        }

    private suspend fun <T> fetchWithBackoff(block: () -> T): Result<T> {
        val backoffDelaysMs = longArrayOf(400L, 1000L)
        var lastError: Throwable? = null
        for (attempt in 0..backoffDelaysMs.size) {
            val res = runCatching { block() }
            if (res.isSuccess) return res
            lastError = res.exceptionOrNull()
            if (attempt < backoffDelaysMs.size) {
                delay(backoffDelaysMs[attempt])
            }
        }
        return Result.failure(lastError ?: IllegalStateException("Weather fetch failed"))
    }

    private fun executeHttpsGet(urlStr: String): String {
        val url = URL(urlStr)
        require(url.protocol.equals("https", ignoreCase = true)) {
            "Only HTTPS URLs are permitted"
        }
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            requestMethod = "GET"
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "Mahnegar-Android/1.0")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                error("HTTP $code")
            }
            conn.inputStream.bufferedReader().use { reader ->
                val text = reader.readText()
                if (text.length > MAX_RESPONSE_CHARS) error("Weather payload too large")
                text
            }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val KEY_LOC = "cached_location_key"
        private const val KEY_JSON = "cached_json"
        private const val KEY_TS = "cached_timestamp"
        private const val KEY_PROVIDER = "cached_provider"
        private const val THREE_HOURS_MS = 3L * 60L * 60L * 1000L
        private const val CONNECT_TIMEOUT_MS = 8000
        private const val READ_TIMEOUT_MS = 8000
        private const val MAX_RESPONSE_CHARS = 512 * 1024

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
                            precipProbability = pop.coerceIn(0, 100)
                        )
                    )
                }
            }
        }

        private fun extractArraySection(jsonText: String, fieldName: String): String? {
            val match = Regex("\"${Regex.escape(fieldName)}\"\\s*:\\s*\\[").find(jsonText) ?: return null
            val start = match.range.last
            var depth = 0
            var inString = false
            var escaped = false
            for (i in start until jsonText.length) {
                val c = jsonText[i]
                if (escaped) {
                    escaped = false
                    continue
                }
                if (c == '\\' && inString) {
                    escaped = true
                    continue
                }
                if (c == '"') {
                    inString = !inString
                    continue
                }
                if (inString) continue
                when (c) {
                    '[' -> depth++
                    ']' -> {
                        depth--
                        if (depth == 0) return jsonText.substring(start, i + 1)
                    }
                }
            }
            return null
        }

        private fun splitTopLevelObjects(arrayText: String): List<String> {
            val out = mutableListOf<String>()
            var depth = 0
            var inString = false
            var escaped = false
            var objStart = -1
            for (i in arrayText.indices) {
                val c = arrayText[i]
                if (escaped) {
                    escaped = false
                    continue
                }
                if (c == '\\' && inString) {
                    escaped = true
                    continue
                }
                if (c == '"') {
                    inString = !inString
                    continue
                }
                if (inString) continue
                if (c == '{') {
                    if (depth == 0) objStart = i
                    depth++
                } else if (c == '}') {
                    depth--
                    if (depth == 0 && objStart >= 0) {
                        out.add(arrayText.substring(objStart, i + 1))
                        objStart = -1
                    }
                }
            }
            return out
        }

        private fun extractJsonStringField(objText: String, fieldName: String): String? {
            val regex = Regex("\"${Regex.escape(fieldName)}\"\\s*:\\s*\"([^\"]*)\"")
            return regex.find(objText)?.groupValues?.getOrNull(1)
        }

        fun parseWttrResponse(jsonText: String): List<DailyForecast> {
            val weatherArr = extractArraySection(jsonText, "weather") ?: return emptyList()
            return splitTopLevelObjects(weatherArr).mapNotNull { dayObj ->
                val dateStr = extractJsonStringField(dayObj, "date") ?: return@mapNotNull null
                val parts = dateStr.split("-")
                if (parts.size != 3) return@mapNotNull null
                val gy = parts[0].toIntOrNull() ?: return@mapNotNull null
                val gm = parts[1].toIntOrNull() ?: return@mapNotNull null
                val gd = parts[2].toIntOrNull() ?: return@mapNotNull null
                val g = GregorianDate(gy, gm, gd)
                val jdn = CalendarMath.gregorianToJdn(g.year, g.month, g.day)
                val jalali = CalendarMath.jdnToJalali(jdn)
                val dow = CalendarMath.dayOfWeekSaturdayFirst(jdn)
                val maxTemp = extractJsonStringField(dayObj, "maxtempC")?.toDoubleOrNull()?.roundToInt() ?: 0
                val minTemp = extractJsonStringField(dayObj, "mintempC")?.toDoubleOrNull()?.roundToInt() ?: 0

                val hourlyArr = extractArraySection(dayObj, "hourly")
                val hourlyObjs = hourlyArr?.let { splitTopLevelObjects(it) }.orEmpty()
                val midHour = hourlyObjs.getOrNull((hourlyObjs.size / 2).coerceAtLeast(0))
                val wwo = midHour?.let { extractJsonStringField(it, "weatherCode")?.toIntOrNull() } ?: 116
                val wmoCode = WeatherKind.wwoToWmoCode(wwo)
                val maxChance = hourlyObjs.maxOfOrNull { hr ->
                    extractJsonStringField(hr, "chanceofrain")?.toIntOrNull() ?: 0
                } ?: 0

                DailyForecast(
                    jdn = jdn,
                    jalali = jalali,
                    dayOfWeek = dow,
                    weatherCode = wmoCode,
                    kind = WeatherKind.fromWmoCode(wmoCode),
                    maxTempC = maxTemp,
                    minTempC = minTemp,
                    precipProbability = maxChance.coerceIn(0, 100)
                )
            }
        }
    }
}

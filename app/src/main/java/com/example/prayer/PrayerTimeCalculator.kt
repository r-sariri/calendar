package com.example.prayer

import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.DigitStyle
import com.example.calendar.GregorianDate
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

enum class PrayerMethod(
    val fajrAngle: Double,
    val maghribAngle: Double,
    val ishaAngle: Double,
    val ishaMinutesAfterSunset: Double? = null
) {
    /** Institute of Geophysics, University of Tehran */
    TEHRAN(fajrAngle = 17.7, maghribAngle = 4.5, ishaAngle = 14.0),
    /** Umm al-Qura University, Makkah (Saudi Arabia & Gulf) */
    UMM_AL_QURA(fajrAngle = 18.5, maghribAngle = 0.833, ishaAngle = 0.0, ishaMinutesAfterSunset = 90.0),
    /** Diyanet İşleri Başkanlığı (Turkey) */
    DIYANET(fajrAngle = 18.0, maghribAngle = 0.833, ishaAngle = 17.0),
    /** Egyptian General Authority of Survey (Egypt & Middle East) */
    EGYPTIAN(fajrAngle = 19.5, maghribAngle = 0.833, ishaAngle = 17.5),
    /** Islamic Society of North America (North America) */
    ISNA(fajrAngle = 15.0, maghribAngle = 0.833, ishaAngle = 15.0),
    /** Muslim World League (Global default) */
    MWL(fajrAngle = 18.0, maghribAngle = 0.833, ishaAngle = 17.0);

    fun localizedName(lang: AppLanguage): String = when (this) {
        TEHRAN -> when (lang) {
            AppLanguage.PERSIAN -> "مؤسسه ژئوفیزیک تهران"
            AppLanguage.ARABIC -> "معهد الجيوفيزياء بطهران"
            AppLanguage.ENGLISH -> "Tehran University"
        }
        UMM_AL_QURA -> when (lang) {
            AppLanguage.PERSIAN -> "ام‌القری (مکه)"
            AppLanguage.ARABIC -> "أم القرى (مكة)"
            AppLanguage.ENGLISH -> "Umm al-Qura"
        }
        DIYANET -> when (lang) {
            AppLanguage.PERSIAN -> "دیانت ترکیه"
            AppLanguage.ARABIC -> "رئاسة الشؤون الدينية التركية"
            AppLanguage.ENGLISH -> "Diyanet (Turkey)"
        }
        EGYPTIAN -> when (lang) {
            AppLanguage.PERSIAN -> "هیئت مساحی مصر"
            AppLanguage.ARABIC -> "الهيئة المصرية العامة للمساحة"
            AppLanguage.ENGLISH -> "Egyptian Authority"
        }
        ISNA -> when (lang) {
            AppLanguage.PERSIAN -> "انجمن اسلامی آمریکای شمالی (ISNA)"
            AppLanguage.ARABIC -> "الجمعية الإسلامية لأمريكا الشمالية"
            AppLanguage.ENGLISH -> "ISNA (North America)"
        }
        MWL -> when (lang) {
            AppLanguage.PERSIAN -> "رابطه عالم اسلامی (MWL)"
            AppLanguage.ARABIC -> "رابطة العالم الإسلامي"
            AppLanguage.ENGLISH -> "Muslim World League"
        }
    }
}

enum class TimezoneMode {
    AUTO_TEHRAN,
    IRST_330,
    IRDT_430,
    SYSTEM
}

enum class PrayerSlot {
    FAJR, SUNRISE, DHUHR, SUNSET, MAGHRIB, MIDNIGHT
}

data class DailyPrayerTimes(
    val fajrMinutes: Double,
    val sunriseMinutes: Double,
    val dhuhrMinutes: Double,
    val sunsetMinutes: Double,
    val maghribMinutes: Double,
    val midnightMinutes: Double
) {
    fun minutesFor(slot: PrayerSlot): Double = when (slot) {
        PrayerSlot.FAJR -> fajrMinutes
        PrayerSlot.SUNRISE -> sunriseMinutes
        PrayerSlot.DHUHR -> dhuhrMinutes
        PrayerSlot.SUNSET -> sunsetMinutes
        PrayerSlot.MAGHRIB -> maghribMinutes
        PrayerSlot.MIDNIGHT -> midnightMinutes
    }
}

data class NextPrayerInfo(
    val slot: PrayerSlot,
    val minutesUntil: Double,
    val targetHourMinute: String
)

object PrayerTimeCalculator {

    private const val DEG_TO_RAD = PI / 180.0
    private const val RAD_TO_DEG = 180.0 / PI

    private fun dSin(d: Double): Double = sin(d * DEG_TO_RAD)
    private fun dCos(d: Double): Double = cos(d * DEG_TO_RAD)
    private fun dAcos(x: Double): Double = acos(x.coerceIn(-1.0, 1.0)) * RAD_TO_DEG
    private fun dAsin(x: Double): Double = asin(x.coerceIn(-1.0, 1.0)) * RAD_TO_DEG
    private fun dAtan2(y: Double, x: Double): Double = atan2(y, x) * RAD_TO_DEG

    private fun fixAngle(a: Double): Double {
        var r = a % 360.0
        if (r < 0) r += 360.0
        return r
    }

    private fun fixHour(h: Double): Double {
        var r = h % 24.0
        if (r < 0) r += 24.0
        return r
    }

    fun resolveAutoMethod(countryCode: String?, latitude: Double, longitude: Double): PrayerMethod {
        val code = countryCode?.trim()?.uppercase()
        if (!code.isNullOrEmpty()) {
            return when (code) {
                "IR" -> PrayerMethod.TEHRAN
                "SA", "AE", "QA", "KW", "BH", "OM", "YE" -> PrayerMethod.UMM_AL_QURA
                "TR" -> PrayerMethod.DIYANET
                "EG", "IQ", "JO", "LB", "SY", "PS", "SD", "LY" -> PrayerMethod.EGYPTIAN
                "US", "CA", "MX" -> PrayerMethod.ISNA
                else -> PrayerMethod.MWL
            }
        }
        return when {
            latitude in 25.0..39.8 && longitude in 44.0..63.4 -> PrayerMethod.TEHRAN
            latitude in 12.0..32.0 && longitude in 34.5..60.0 -> PrayerMethod.UMM_AL_QURA
            latitude in 35.8..42.1 && longitude in 26.0..44.8 -> PrayerMethod.DIYANET
            latitude in 22.0..37.2 && longitude in 11.5..48.8 -> PrayerMethod.EGYPTIAN
            latitude in 15.0..72.0 && longitude in -170.0..-50.0 -> PrayerMethod.ISNA
            else -> PrayerMethod.MWL
        }
    }

    fun resolveTimezoneOffsetHours(date: GregorianDate, mode: TimezoneMode): Double =
        resolveTimezoneOffsetHours(date, mode, timezoneId = null)

    fun resolveTimezoneOffsetHours(
        date: GregorianDate,
        mode: TimezoneMode,
        timezoneId: String? = null
    ): Double {
        if (!timezoneId.isNullOrBlank()) {
            if (timezoneId.equals("Asia/Tehran", ignoreCase = true)) {
                return resolveIranOffsetHours(date)
            }
            val tz = TimeZone.getTimeZone(timezoneId)
            val cal = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(date.year, date.month - 1, date.day, 12, 0, 0)
            }
            return tz.getOffset(cal.timeInMillis) / 3_600_000.0
        }

        return when (mode) {
            TimezoneMode.IRST_330 -> 3.5
            TimezoneMode.IRDT_430 -> 4.5
            TimezoneMode.SYSTEM -> {
                val cal = java.util.Calendar.getInstance()
                cal.set(date.year, date.month - 1, date.day, 12, 0, 0)
                TimeZone.getDefault().getOffset(cal.timeInMillis) / 3_600_000.0
            }
            TimezoneMode.AUTO_TEHRAN -> resolveIranOffsetHours(date)
        }
    }

    private fun resolveIranOffsetHours(date: GregorianDate): Double {
        // Iran permanently ended Daylight Saving Time on 1 Farvardin 1402 (2023-03-21)
        val j = CalendarMath.jdnToJalali(CalendarMath.gregorianToJdn(date.year, date.month, date.day))
        return if (j.year >= 1402) {
            3.5
        } else if (j.year in 1387..1401) {
            val isDst = (j.month == 1 && j.day >= 2) || (j.month in 2..6)
            if (isDst) 4.5 else 3.5
        } else {
            3.5
        }
    }

    private data class SunPosition(val declination: Double, val equationOfTime: Double)

    private fun sunPosition(julianDate: Double): SunPosition {
        val d = julianDate - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dSin(g) + 0.020 * dSin(2.0 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = dAtan2(dCos(e) * dSin(l), dCos(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = dAsin(dSin(e) * dSin(l))
        return SunPosition(declination = decl, equationOfTime = eqt)
    }

    private fun computeMidDay(julianDay: Double, timeFraction: Double): Double {
        val eqt = sunPosition(julianDay + timeFraction).equationOfTime
        return fixHour(12.0 - eqt)
    }

    private fun computeSunAngleTime(
        julianDay: Double,
        latitude: Double,
        angleBelowHorizon: Double,
        timeFraction: Double,
        isMorning: Boolean
    ): Double {
        val decl = sunPosition(julianDay + timeFraction).declination
        val noon = computeMidDay(julianDay, timeFraction)
        val numerator = -dSin(angleBelowHorizon) - dSin(decl) * dSin(latitude)
        val denominator = dCos(decl) * dCos(latitude)
        val ratio = (numerator / denominator).coerceIn(-1.0, 1.0)
        val hourAngle = dAcos(ratio) / 15.0
        return noon + if (isMorning) -hourAngle else hourAngle
    }

    private fun computeDayHours(
        date: GregorianDate,
        latitude: Double,
        longitude: Double,
        tzOffsetHours: Double,
        method: PrayerMethod
    ): DailyPrayerTimes {
        val jdn = CalendarMath.gregorianToJdn(date.year, date.month, date.day)
        val jd0 = jdn.toDouble() - 0.5 - longitude / 360.0

        var fajr = 5.0 / 24.0
        var sunrise = 6.0 / 24.0
        var dhuhr = 12.0 / 24.0
        var sunset = 18.0 / 24.0
        var maghrib = 18.5 / 24.0

        val horizonAngle = 0.833

        repeat(2) {
            fajr = computeSunAngleTime(jd0, latitude, method.fajrAngle, fajr, isMorning = true) / 24.0
            sunrise = computeSunAngleTime(jd0, latitude, horizonAngle, sunrise, isMorning = true) / 24.0
            dhuhr = computeMidDay(jd0, dhuhr) / 24.0
            sunset = computeSunAngleTime(jd0, latitude, horizonAngle, sunset, isMorning = false) / 24.0
            maghrib = if (method == PrayerMethod.TEHRAN) {
                computeSunAngleTime(jd0, latitude, method.maghribAngle, maghrib, isMorning = false) / 24.0
            } else {
                sunset + (2.0 / (24.0 * 60.0)) // Sunni Maghrib = shortly after sunset
            }
        }

        val shift = tzOffsetHours - longitude / 15.0
        val fajrH = fixHour(fajr * 24.0 + shift)
        val sunriseH = fixHour(sunrise * 24.0 + shift)
        val dhuhrH = fixHour(dhuhr * 24.0 + shift)
        val sunsetH = fixHour(sunset * 24.0 + shift)
        val maghribH = fixHour(maghrib * 24.0 + shift)

        return DailyPrayerTimes(
            fajrMinutes = fajrH * 60.0,
            sunriseMinutes = sunriseH * 60.0,
            dhuhrMinutes = dhuhrH * 60.0,
            sunsetMinutes = sunsetH * 60.0,
            maghribMinutes = maghribH * 60.0,
            midnightMinutes = 0.0
        )
    }

    fun calculate(
        date: GregorianDate,
        latitude: Double,
        longitude: Double,
        method: PrayerMethod,
        timezoneMode: TimezoneMode,
        timezoneId: String? = null
    ): DailyPrayerTimes {
        val tz = resolveTimezoneOffsetHours(date, timezoneMode, timezoneId)
        val today = computeDayHours(date, latitude, longitude, tz, method)

        val nextJdn = CalendarMath.gregorianToJdn(date.year, date.month, date.day) + 1
        val nextDate = CalendarMath.jdnToGregorian(nextJdn)
        val nextTz = resolveTimezoneOffsetHours(nextDate, timezoneMode, timezoneId)
        val tomorrow = computeDayHours(nextDate, latitude, longitude, nextTz, method)

        val nightStart = if (method == PrayerMethod.TEHRAN) today.maghribMinutes else today.sunsetMinutes
        val nightDuration = (24.0 * 60.0 - nightStart) + tomorrow.fajrMinutes
        val midnight = (nightStart + nightDuration / 2.0) % (24.0 * 60.0)

        return today.copy(midnightMinutes = midnight)
    }

    fun formatTime24h(totalMinutes: Double, digitStyle: DigitStyle): String {
        val rounded = kotlin.math.round(totalMinutes).toInt().let { Math.floorMod(it, 1440) }
        val h = rounded / 60
        val m = rounded % 60
        val raw = "%02d:%02d".format(h, m)
        return CalendarMath.formatDigits(raw, digitStyle)
    }

    fun nextPrayer(
        times: DailyPrayerTimes,
        nowMinutesOfDay: Double,
        digitStyle: DigitStyle
    ): NextPrayerInfo {
        val ordered = listOf(
            PrayerSlot.FAJR to times.fajrMinutes,
            PrayerSlot.SUNRISE to times.sunriseMinutes,
            PrayerSlot.DHUHR to times.dhuhrMinutes,
            PrayerSlot.SUNSET to times.sunsetMinutes,
            PrayerSlot.MAGHRIB to times.maghribMinutes,
            PrayerSlot.MIDNIGHT to times.midnightMinutes
        )

        val upcoming = ordered
            .map { (slot, mins) ->
                val diff = if (mins > nowMinutesOfDay) mins - nowMinutesOfDay else (mins + 1440.0) - nowMinutesOfDay
                Triple(slot, mins, diff)
            }
            .minBy { it.third }

        return NextPrayerInfo(
            slot = upcoming.first,
            minutesUntil = upcoming.third,
            targetHourMinute = formatTime24h(upcoming.second, digitStyle)
        )
    }

    data class NextPrayerCountdown(
        val slot: PrayerSlot,
        val secondsUntil: Long,
        val targetHourMinute: String
    )

    fun nextPrayerWithSeconds(
        todayTimes: DailyPrayerTimes,
        tomorrowFajrMinutes: Double,
        nowSecondsOfDay: Int,
        digitStyle: DigitStyle
    ): NextPrayerCountdown {
        val todayOrdered = listOf(
            PrayerSlot.FAJR to todayTimes.fajrMinutes,
            PrayerSlot.SUNRISE to todayTimes.sunriseMinutes,
            PrayerSlot.DHUHR to todayTimes.dhuhrMinutes,
            PrayerSlot.SUNSET to todayTimes.sunsetMinutes,
            PrayerSlot.MAGHRIB to todayTimes.maghribMinutes,
            PrayerSlot.MIDNIGHT to todayTimes.midnightMinutes
        )

        val upcomingToday = todayOrdered
            .mapNotNull { (slot, mins) ->
                val targetSec = kotlin.math.round(mins * 60.0).toLong()
                val adjustedSec = if (slot == PrayerSlot.MIDNIGHT && mins < 180.0 && nowSecondsOfDay >= 12 * 3600) {
                    targetSec + 86400L
                } else {
                    targetSec
                }
                val diff = adjustedSec - nowSecondsOfDay
                if (diff > 0L) Triple(slot, mins, diff) else null
            }
            .minByOrNull { it.third }

        if (upcomingToday != null) {
            return NextPrayerCountdown(
                slot = upcomingToday.first,
                secondsUntil = upcomingToday.third,
                targetHourMinute = formatTime24h(upcomingToday.second, digitStyle)
            )
        }

        val tomorrowFajrSec = kotlin.math.round(tomorrowFajrMinutes * 60.0).toLong() + 86400L
        val diff = (tomorrowFajrSec - nowSecondsOfDay).coerceAtLeast(0L)
        return NextPrayerCountdown(
            slot = PrayerSlot.FAJR,
            secondsUntil = diff,
            targetHourMinute = formatTime24h(tomorrowFajrMinutes, digitStyle)
        )
    }

    fun formatCountdownHMS(secondsUntil: Long, digitStyle: DigitStyle): String {
        val clamped = secondsUntil.coerceAtLeast(0L)
        val h = clamped / 3600
        val m = (clamped % 3600) / 60
        val s = clamped % 60
        val raw = "%02d:%02d:%02d".format(h, m, s)
        return CalendarMath.formatDigits(raw, digitStyle)
    }

    fun formatCountdown(secondsUntil: Long, digitStyle: DigitStyle, lang: AppLanguage): String {
        val digits = formatCountdownHMS(secondsUntil, digitStyle)
        return when (lang) {
            AppLanguage.PERSIAN -> "$digits مانده"
            AppLanguage.ARABIC -> "المتبقي $digits"
            AppLanguage.ENGLISH -> "$digits left"
        }
    }

    fun slotLabel(slot: PrayerSlot, lang: AppLanguage): String = when (slot) {
        PrayerSlot.FAJR -> when (lang) {
            AppLanguage.PERSIAN -> "اذان صبح"
            AppLanguage.ARABIC -> "الفجر"
            AppLanguage.ENGLISH -> "Fajr"
        }
        PrayerSlot.SUNRISE -> when (lang) {
            AppLanguage.PERSIAN -> "طلوع آفتاب"
            AppLanguage.ARABIC -> "الشروق"
            AppLanguage.ENGLISH -> "Sunrise"
        }
        PrayerSlot.DHUHR -> when (lang) {
            AppLanguage.PERSIAN -> "اذان ظهر"
            AppLanguage.ARABIC -> "الظهر"
            AppLanguage.ENGLISH -> "Dhuhr"
        }
        PrayerSlot.SUNSET -> when (lang) {
            AppLanguage.PERSIAN -> "غروب آفتاب"
            AppLanguage.ARABIC -> "الغروب"
            AppLanguage.ENGLISH -> "Sunset"
        }
        PrayerSlot.MAGHRIB -> when (lang) {
            AppLanguage.PERSIAN -> "اذان مغرب"
            AppLanguage.ARABIC -> "المغرب"
            AppLanguage.ENGLISH -> "Maghrib"
        }
        PrayerSlot.MIDNIGHT -> when (lang) {
            AppLanguage.PERSIAN -> "نیمه شب شرعی"
            AppLanguage.ARABIC -> "منتصف الليل"
            AppLanguage.ENGLISH -> "Midnight"
        }
    }

    fun slotShortLabel(slot: PrayerSlot, lang: AppLanguage): String = when (slot) {
        PrayerSlot.FAJR -> when (lang) {
            AppLanguage.PERSIAN -> "صبح"
            AppLanguage.ARABIC -> "الفجر"
            AppLanguage.ENGLISH -> "Fajr"
        }
        PrayerSlot.SUNRISE -> when (lang) {
            AppLanguage.PERSIAN -> "طلوع"
            AppLanguage.ARABIC -> "الشروق"
            AppLanguage.ENGLISH -> "Sunrise"
        }
        PrayerSlot.DHUHR -> when (lang) {
            AppLanguage.PERSIAN -> "ظهر"
            AppLanguage.ARABIC -> "الظهر"
            AppLanguage.ENGLISH -> "Dhuhr"
        }
        PrayerSlot.SUNSET -> when (lang) {
            AppLanguage.PERSIAN -> "غروب"
            AppLanguage.ARABIC -> "الغروب"
            AppLanguage.ENGLISH -> "Sunset"
        }
        PrayerSlot.MAGHRIB -> when (lang) {
            AppLanguage.PERSIAN -> "مغرب"
            AppLanguage.ARABIC -> "المغرب"
            AppLanguage.ENGLISH -> "Maghrib"
        }
        PrayerSlot.MIDNIGHT -> when (lang) {
            AppLanguage.PERSIAN -> "نیمه‌شب"
            AppLanguage.ARABIC -> "المنتصف"
            AppLanguage.ENGLISH -> "Midnight"
        }
    }
}

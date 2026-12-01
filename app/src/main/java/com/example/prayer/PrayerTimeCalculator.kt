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
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

enum class PrayerMethod(val fajrAngle: Double, val maghribAngle: Double) {
    /** Institute of Geophysics, University of Tehran */
    TEHRAN(fajrAngle = 17.7, maghribAngle = 4.5)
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
    private fun dTan(d: Double): Double = tan(d * DEG_TO_RAD)
    private fun dAsin(x: Double): Double = asin(x.coerceIn(-1.0, 1.0)) * RAD_TO_DEG
    private fun dAcos(x: Double): Double = acos(x.coerceIn(-1.0, 1.0)) * RAD_TO_DEG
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

    /**
     * Resolves UTC offset in hours for a given Gregorian date, handling Iran's post-2023 no-DST law
     * explicitly so outdated device tzdata never introduces a spurious 1-hour shift.
     */
    fun resolveTimezoneOffsetHours(date: GregorianDate, mode: TimezoneMode): Double {
        return when (mode) {
            TimezoneMode.IRST_330 -> 3.5
            TimezoneMode.IRDT_430 -> 4.5
            TimezoneMode.SYSTEM -> {
                val cal = java.util.Calendar.getInstance()
                cal.set(date.year, date.month - 1, date.day, 12, 0, 0)
                TimeZone.getDefault().getOffset(cal.timeInMillis) / 3_600_000.0
            }
            TimezoneMode.AUTO_TEHRAN -> {
                // Iran permanently ended Daylight Saving Time on 1 Farvardin 1402 (2023-03-21)
                val j = CalendarMath.jdnToJalali(CalendarMath.gregorianToJdn(date.year, date.month, date.day))
                if (j.year >= 1402) {
                    3.5
                } else if (j.year in 1387..1401) {
                    // Historical Iran DST (2 Farvardin through 30 Shahrivar)
                    val isDst = (j.month == 1 && j.day >= 2) || (j.month in 2..6)
                    if (isDst) 4.5 else 3.5
                } else {
                    3.5
                }
            }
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
        // Julian date at 0h UT
        val jdn = CalendarMath.gregorianToJdn(date.year, date.month, date.day)
        val jd0 = jdn.toDouble() - 0.5 - longitude / 360.0

        // Iterative refinement (matching Adhan / PrayTimes accuracy)
        var fajr = 5.0 / 24.0
        var sunrise = 6.0 / 24.0
        var dhuhr = 12.0 / 24.0
        var sunset = 18.0 / 24.0
        var maghrib = 18.5 / 24.0

        // Horizon angle with atmospheric refraction (0.833 deg)
        val horizonAngle = 0.833

        repeat(2) {
            fajr = computeSunAngleTime(jd0, latitude, method.fajrAngle, fajr, isMorning = true) / 24.0
            sunrise = computeSunAngleTime(jd0, latitude, horizonAngle, sunrise, isMorning = true) / 24.0
            dhuhr = computeMidDay(jd0, dhuhr) / 24.0
            sunset = computeSunAngleTime(jd0, latitude, horizonAngle, sunset, isMorning = false) / 24.0
            maghrib = computeSunAngleTime(jd0, latitude, method.maghribAngle, maghrib, isMorning = false) / 24.0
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
            midnightMinutes = 0.0 // filled using next day's Fajr
        )
    }

    fun calculate(
        date: GregorianDate,
        latitude: Double,
        longitude: Double,
        method: PrayerMethod,
        timezoneMode: TimezoneMode
    ): DailyPrayerTimes {
        val tz = resolveTimezoneOffsetHours(date, timezoneMode)
        val today = computeDayHours(date, latitude, longitude, tz, method)

        // Islamic midnight = exact midpoint between today's Maghrib and next day's Fajr
        val nextJdn = CalendarMath.gregorianToJdn(date.year, date.month, date.day) + 1
        val nextDate = CalendarMath.jdnToGregorian(nextJdn)
        val nextTz = resolveTimezoneOffsetHours(nextDate, timezoneMode)
        val tomorrow = computeDayHours(nextDate, latitude, longitude, nextTz, method)

        val nightDuration = (24.0 * 60.0 - today.maghribMinutes) + tomorrow.fajrMinutes
        val midnight = (today.maghribMinutes + nightDuration / 2.0) % (24.0 * 60.0)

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

        // Handle midnight wrapping smoothly if midnight is after 00:00 (e.g. 00:15) vs before 24:00 (23:45)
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
                // Note: if midnight wrapped past 24:00 into early morning (e.g. < 03:00) while now is evening (>= 12:00),
                // midnight belongs to tonight (+86400s). Otherwise if targetSec > nowSecondsOfDay, it's ahead today.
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

        // Past all today's slots (including Islamic midnight): count down to tomorrow's Fajr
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
        return if (lang == AppLanguage.PERSIAN) "$digits مانده" else "$digits left"
    }

    fun slotLabel(slot: PrayerSlot, lang: AppLanguage): String = when (slot) {
        PrayerSlot.FAJR -> if (lang == AppLanguage.PERSIAN) "اذان صبح" else "Fajr"
        PrayerSlot.SUNRISE -> if (lang == AppLanguage.PERSIAN) "طلوع آفتاب" else "Sunrise"
        PrayerSlot.DHUHR -> if (lang == AppLanguage.PERSIAN) "اذان ظهر" else "Dhuhr"
        PrayerSlot.SUNSET -> if (lang == AppLanguage.PERSIAN) "غروب آفتاب" else "Sunset"
        PrayerSlot.MAGHRIB -> if (lang == AppLanguage.PERSIAN) "اذان مغرب" else "Maghrib"
        PrayerSlot.MIDNIGHT -> if (lang == AppLanguage.PERSIAN) "نیمه شب شرعی" else "Midnight"
    }

    fun slotShortLabel(slot: PrayerSlot, lang: AppLanguage): String = when (slot) {
        PrayerSlot.FAJR -> if (lang == AppLanguage.PERSIAN) "صبح" else "Fajr"
        PrayerSlot.SUNRISE -> if (lang == AppLanguage.PERSIAN) "طلوع" else "Sunrise"
        PrayerSlot.DHUHR -> if (lang == AppLanguage.PERSIAN) "ظهر" else "Dhuhr"
        PrayerSlot.SUNSET -> if (lang == AppLanguage.PERSIAN) "غروب" else "Sunset"
        PrayerSlot.MAGHRIB -> if (lang == AppLanguage.PERSIAN) "مغرب" else "Maghrib"
        PrayerSlot.MIDNIGHT -> if (lang == AppLanguage.PERSIAN) "نیمه‌شب" else "Midnight"
    }
}

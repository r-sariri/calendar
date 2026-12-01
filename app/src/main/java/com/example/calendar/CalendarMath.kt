package com.example.calendar

import android.icu.util.IslamicCalendar
import android.icu.util.TimeZone as IcuTimeZone

enum class DigitStyle { PERSIAN, LATIN }
enum class HijriCalendarType { UMALQURA, CIVIL }
enum class AppLanguage { PERSIAN, ENGLISH }

data class GregorianDate(val year: Int, val month: Int, val day: Int)
data class JalaliDate(val year: Int, val month: Int, val day: Int)
data class HijriDate(val year: Int, val month: Int, val day: Int)

object CalendarMath {

    private val JALALI_BREAKS = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
        1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
    )

    val jalaliMonthsFa = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    val jalaliMonthsEn = listOf(
        "Farvardin", "Ordibehesht", "Khordad",
        "Tir", "Mordad", "Shahrivar",
        "Mehr", "Aban", "Azar",
        "Dey", "Bahman", "Esfand"
    )

    val hijriMonthsFa = listOf(
        "محرم", "صفر", "ربیع‌الاول",
        "ربیع‌الثانی", "جمادی‌الاول", "جمادی‌الثانی",
        "رجب", "شعبان", "رمضان",
        "شوال", "ذی‌القعده", "ذی‌الحجه"
    )

    val hijriMonthsEn = listOf(
        "Muharram", "Safar", "Rabi' al-Awwal",
        "Rabi' al-Thani", "Jumada al-Awwal", "Jumada al-Thani",
        "Rajab", "Sha'ban", "Ramadan",
        "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )

    fun hijriMonthsNumeric(style: DigitStyle = DigitStyle.PERSIAN): List<String> =
        (1..12).map { formatDigits("%02d".format(it), style) }

    val gregorianMonthsFa = listOf(
        "ژانویه", "فوریه", "مارس",
        "آوریل", "مه", "ژوئن",
        "ژوئیه", "اوت", "سپتامبر",
        "اکتبر", "نوامبر", "دسامبر"
    )

    val gregorianMonthsEn = listOf(
        "January", "February", "March",
        "April", "May", "June",
        "July", "August", "September",
        "October", "November", "December"
    )

    val gregorianMonthsNumeric = (1..12).map { "%02d".format(it) }

    // Week starts on Saturday (index 0) through Friday (index 6)
    val weekdaysFaFull = listOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه"
    )

    val weekdaysFaShort = listOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه"
    )

    val weekdaysEnShort = listOf(
        "Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri"
    )

    val weekdaysEnFull = listOf(
        "Saturday", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday"
    )

    private data class JalaliCalInfo(val leap: Int, val gy: Int, val march: Int)

    private fun jalCal(jy: Int): JalaliCalInfo {
        val gy = jy + 621
        var leapJ = -14
        var jp = JALALI_BREAKS[0]
        var jump = 0
        for (i in 1 until JALALI_BREAKS.size) {
            val jm = JALALI_BREAKS[i]
            jump = jm - jp
            if (jy < jm) break
            leapJ += (jump / 33) * 8 + (jump % 33) / 4
            jp = jm
        }
        var n = jy - jp
        leapJ += (n / 33) * 8 + ((n % 33) + 3) / 4
        if (jump % 33 == 4 && jump - n == 4) {
            leapJ += 1
        }
        val leapG = (gy / 4) - (((gy / 100) + 1) * 3) / 4 - 150
        val march = 20 + leapJ - leapG
        if (jump - n < 6) {
            n = n - jump + ((jump + 4) / 33) * 33
        }
        var leap = (((n + 1) % 33) - 1) % 4
        if (leap < 0) leap += 4
        return JalaliCalInfo(leap = leap, gy = gy, march = march)
    }

    fun isJalaliLeapYear(jy: Int): Boolean {
        val clamped = jy.coerceIn(1, 3177)
        return jalCal(clamped).leap == 0
    }

    fun jalaliMonthLength(jy: Int, jm: Int): Int {
        return when {
            jm <= 6 -> 31
            jm <= 11 -> 30
            isJalaliLeapYear(jy) -> 30
            else -> 29
        }
    }

    fun isGregorianLeapYear(gy: Int): Boolean {
        return (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
    }

    fun gregorianMonthLength(gy: Int, gm: Int): Int {
        return when (gm) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isGregorianLeapYear(gy)) 29 else 28
            else -> 30
        }
    }

    fun gregorianToJdn(gy: Int, gm: Int, gd: Int): Int {
        val a = (14 - gm) / 12
        val y = gy + 4800 - a
        val m = gm + 12 * a - 3
        return gd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
    }

    fun jdnToGregorian(jdn: Int): GregorianDate {
        val a = jdn + 32044
        val b = (4 * a + 3) / 146097
        val c = a - (146097 * b) / 4
        val d = (4 * c + 3) / 1461
        val e = c - (1461 * d) / 4
        val m = (5 * e + 2) / 153
        val day = e - (153 * m + 2) / 5 + 1
        val month = m + 3 - 12 * (m / 10)
        val year = 100 * b + d - 4800 + (m / 10)
        return GregorianDate(year, month, day)
    }

    fun jalaliToJdn(jy: Int, jm: Int, jd: Int): Int {
        val info = jalCal(jy)
        return gregorianToJdn(info.gy, 3, info.march) + (jm - 1) * 31 - (jm / 7) * (jm - 7) + jd - 1
    }

    fun jdnToJalali(jdn: Int): JalaliDate {
        val gy = jdnToGregorian(jdn).year
        var jy = gy - 621
        val r = jalCal(jy)
        val jdn1f = gregorianToJdn(gy, 3, r.march)
        var k = jdn - jdn1f
        if (k >= 0) {
            if (k <= 185) {
                val jm = 1 + k / 31
                val jd = (k % 31) + 1
                return JalaliDate(jy, jm, jd)
            } else {
                k -= 186
            }
        } else {
            jy -= 1
            k += 179
            if (r.leap == 1) k += 1
        }
        val jm = 7 + k / 30
        val jd = (k % 30) + 1
        return JalaliDate(jy, jm, jd)
    }

    // Explicit central conversion functions pivoting through GregorianDate

    fun jalaliToGregorian(j: JalaliDate): GregorianDate {
        return jdnToGregorian(jalaliToJdn(j.year, j.month, j.day))
    }

    fun gregorianToJalali(g: GregorianDate): JalaliDate {
        return jdnToJalali(gregorianToJdn(g.year, g.month, g.day))
    }

    // Kuwaiti / Islamic Civil algorithmic fallback & CIVIL mode
    fun hijriCivilToJdn(hy: Int, hm: Int, hd: Int): Int {
        return hd +
            ((29.5 * (hm - 1) + 0.5).toInt()) +
            (hy - 1) * 354 +
            (3 + 11 * hy) / 30 +
            1948439
    }

    fun jdnToHijriCivil(jdn: Int): HijriDate {
        val l = jdn - 1948440 + 10632
        val n = (l - 1) / 10631
        val l2 = l - 10631 * n + 354
        val j = ((10985 - l2) / 5316) * ((50 * l2) / 17719) +
            (l2 / 5670) * ((43 * l2) / 15238)
        val l3 = l2 - ((30 - j) / 15) * ((17719 * j) / 50) -
            (j / 16) * ((15238 * j) / 43) + 29
        val month = (24 * l3) / 709
        val day = l3 - (709 * month) / 24
        val year = 30 * n + j - 30
        return HijriDate(year, month, day)
    }

    fun gregorianToHijri(
        g: GregorianDate,
        offsetDays: Int = 0,
        type: HijriCalendarType = HijriCalendarType.UMALQURA
    ): HijriDate {
        val adjustedJdn = gregorianToJdn(g.year, g.month, g.day) + offsetDays
        if (type == HijriCalendarType.CIVIL) {
            return jdnToHijriCivil(adjustedJdn)
        }
        val adjustedG = jdnToGregorian(adjustedJdn)
        return try {
            val utc = IcuTimeZone.getTimeZone("UTC")
            val gc = android.icu.util.GregorianCalendar(utc).apply {
                clear()
                set(adjustedG.year, adjustedG.month - 1, adjustedG.day, 12, 0, 0)
            }
            val ic = IslamicCalendar(utc).apply {
                calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
                timeInMillis = gc.timeInMillis
            }
            HijriDate(
                year = ic.get(IslamicCalendar.YEAR),
                month = ic.get(IslamicCalendar.MONTH) + 1,
                day = ic.get(IslamicCalendar.DAY_OF_MONTH)
            )
        } catch (_: Throwable) {
            jdnToHijriCivil(adjustedJdn)
        }
    }

    fun hijriToGregorian(
        h: HijriDate,
        offsetDays: Int = 0,
        type: HijriCalendarType = HijriCalendarType.UMALQURA
    ): GregorianDate {
        if (type == HijriCalendarType.CIVIL) {
            return jdnToGregorian(hijriCivilToJdn(h.year, h.month, h.day) - offsetDays)
        }
        val baseJdn = try {
            val utc = IcuTimeZone.getTimeZone("UTC")
            val ic = IslamicCalendar(utc).apply {
                calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
                clear()
                set(IslamicCalendar.YEAR, h.year)
                set(IslamicCalendar.MONTH, h.month - 1)
                set(IslamicCalendar.DAY_OF_MONTH, h.day)
                set(IslamicCalendar.HOUR_OF_DAY, 12)
                set(IslamicCalendar.MINUTE, 0)
                set(IslamicCalendar.SECOND, 0)
            }
            val gc = android.icu.util.GregorianCalendar(utc).apply {
                timeInMillis = ic.timeInMillis
            }
            gregorianToJdn(
                gc.get(android.icu.util.GregorianCalendar.YEAR),
                gc.get(android.icu.util.GregorianCalendar.MONTH) + 1,
                gc.get(android.icu.util.GregorianCalendar.DAY_OF_MONTH)
            )
        } catch (_: Throwable) {
            hijriCivilToJdn(h.year, h.month, h.day)
        }
        return jdnToGregorian(baseJdn - offsetDays)
    }

    fun jalaliToHijri(
        j: JalaliDate,
        offsetDays: Int = 0,
        type: HijriCalendarType = HijriCalendarType.UMALQURA
    ): HijriDate {
        return gregorianToHijri(jalaliToGregorian(j), offsetDays, type)
    }

    fun hijriToJalali(
        h: HijriDate,
        offsetDays: Int = 0,
        type: HijriCalendarType = HijriCalendarType.UMALQURA
    ): JalaliDate {
        return gregorianToJalali(hijriToGregorian(h, offsetDays, type))
    }

    fun jdnToHijri(jdn: Int, offsetDays: Int, type: HijriCalendarType): HijriDate {
        return gregorianToHijri(jdnToGregorian(jdn), offsetDays, type)
    }

    fun hijriToJdn(hy: Int, hm: Int, hd: Int, offsetDays: Int, type: HijriCalendarType): Int {
        val g = hijriToGregorian(HijriDate(hy, hm, hd), offsetDays, type)
        return gregorianToJdn(g.year, g.month, g.day)
    }

    fun hijriMonthLength(hy: Int, hm: Int, type: HijriCalendarType): Int {
        return try {
            if (type == HijriCalendarType.UMALQURA) {
                val utc = IcuTimeZone.getTimeZone("UTC")
                val ic = IslamicCalendar(utc).apply {
                    calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
                    clear()
                    set(IslamicCalendar.YEAR, hy)
                    set(IslamicCalendar.MONTH, hm - 1)
                    set(IslamicCalendar.DAY_OF_MONTH, 1)
                }
                ic.getActualMaximum(IslamicCalendar.DAY_OF_MONTH)
            } else {
                if (hm % 2 == 1 || (hm == 12 && ((11 * hy + 14) % 30) < 11)) 30 else 29
            }
        } catch (_: Throwable) {
            if (hm % 2 == 1 || (hm == 12 && ((11 * hy + 14) % 30) < 11)) 30 else 29
        }
    }

    /**
     * Returns 0 for Saturday (شنبه), 1 for Sunday (یکشنبه), ..., 6 for Friday (جمعه).
     */
    fun dayOfWeekSaturdayFirst(jdn: Int): Int {
        // JDN 0 is Monday; (jdn + 2) % 7 gives 0 = Saturday, 1 = Sunday, ..., 6 = Friday
        return Math.floorMod(jdn + 2, 7)
    }

    fun todayGregorian(): GregorianDate {
        val cal = java.util.Calendar.getInstance()
        return GregorianDate(
            year = cal.get(java.util.Calendar.YEAR),
            month = cal.get(java.util.Calendar.MONTH) + 1,
            day = cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
    }

    fun todayJdn(): Int {
        val g = todayGregorian()
        return gregorianToJdn(g.year, g.month, g.day)
    }

    fun todayJalali(): JalaliDate = jdnToJalali(todayJdn())

    fun formatDigits(input: String, style: DigitStyle): String {
        if (style == DigitStyle.LATIN) return input
        val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatInt(value: Int, style: DigitStyle): String = formatDigits(value.toString(), style)

    fun digitStyleFor(lang: AppLanguage): DigitStyle =
        if (lang == AppLanguage.PERSIAN) DigitStyle.PERSIAN else DigitStyle.LATIN

    fun formatNumber(value: Int, lang: AppLanguage): String =
        formatInt(value, digitStyleFor(lang))

    fun formatNumber(input: String, lang: AppLanguage): String =
        formatDigits(input, digitStyleFor(lang))

    val gregorianMonthsShortEn = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun formatFullJalali(j: JalaliDate, jdn: Int, style: DigitStyle, lang: AppLanguage): String {
        val dow = dayOfWeekSaturdayFirst(jdn)
        return if (lang == AppLanguage.PERSIAN) {
            "${weekdaysFaFull[dow]} ${formatInt(j.day, style)} ${jalaliMonthsFa[j.month - 1]} ${formatInt(j.year, style)}"
        } else {
            "${weekdaysEnFull[dow]}, ${formatInt(j.day, style)} ${jalaliMonthsEn[j.month - 1]} ${formatInt(j.year, style)}"
        }
    }

    fun formatCompactJalali(j: JalaliDate, style: DigitStyle, lang: AppLanguage): String {
        val mName = if (lang == AppLanguage.PERSIAN) jalaliMonthsFa[j.month - 1] else jalaliMonthsEn[j.month - 1]
        return "${formatInt(j.day, style)} $mName ${formatInt(j.year, style)}"
    }

    fun formatHijriNumeric(h: HijriDate, style: DigitStyle = DigitStyle.PERSIAN): String {
        val raw = "%04d/%02d/%02d".format(h.year, h.month.coerceIn(1, 12), h.day.coerceIn(1, 30))
        return formatDigits(raw, style)
    }

    fun formatHijriPersian(h: HijriDate, style: DigitStyle): String {
        return formatHijriNumeric(h, style)
    }

    fun formatHijri(h: HijriDate, style: DigitStyle, lang: AppLanguage): String {
        return formatHijriNumeric(h, style)
    }

    fun formatGregorianNumeric(g: GregorianDate): String {
        return "%04d/%02d/%02d".format(g.year, g.month, g.day)
    }

    fun formatGregorianShortLatin(g: GregorianDate): String {
        return formatGregorianNumeric(g)
    }

    fun formatGregorianFullLatin(g: GregorianDate): String {
        return formatGregorianNumeric(g)
    }

    fun formatGregorian(g: GregorianDate, style: DigitStyle, lang: AppLanguage): String {
        return formatGregorianNumeric(g)
    }

    /**
     * Runs built-in conversion self-tests verifying Jalali<->Gregorian<->Hijri accuracy.
     */
    fun runConversionSelfTests(): List<String> {
        val failures = mutableListOf<String>()

        // 1) 26 Azar 1405 -> 17 December 2026 (Thursday / پنجشنبه) + valid Hijri (14xx)
        val azar26 = JalaliDate(1405, 9, 26)
        val greg26 = jalaliToGregorian(azar26)
        if (greg26 != GregorianDate(2026, 12, 17)) {
            failures += "Expected 26 Azar 1405 -> 2026-12-17, got $greg26"
        }
        val jdn26 = gregorianToJdn(greg26.year, greg26.month, greg26.day)
        if (dayOfWeekSaturdayFirst(jdn26) != 5) {
            failures += "Expected 26 Azar 1405 weekday=5 (Thursday), got ${dayOfWeekSaturdayFirst(jdn26)}"
        }
        val hijri26 = jalaliToHijri(azar26, 0, HijriCalendarType.UMALQURA)
        if (hijri26.year !in 1447..1449) {
            failures += "Expected Hijri year ~1448 for 26 Azar 1405, got $hijri26"
        }
        if (hijriToJalali(hijri26, 0, HijriCalendarType.UMALQURA) != azar26) {
            failures += "Round-trip hijriToJalali failed for $hijri26"
        }

        // 2) 1 Farvardin 1405 -> 21 March 2026
        val farvardin1 = JalaliDate(1405, 1, 1)
        val gregNowruz = jalaliToGregorian(farvardin1)
        if (gregNowruz != GregorianDate(2026, 3, 21)) {
            failures += "Expected 1 Farvardin 1405 -> 2026-03-21, got $gregNowruz"
        }
        if (gregorianToJalali(gregNowruz) != farvardin1) {
            failures += "Round-trip gregorianToJalali failed for $gregNowruz"
        }
        return failures
    }
}

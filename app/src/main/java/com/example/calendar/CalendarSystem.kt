package com.example.calendar

import com.example.AppConstants

enum class CalendarType(val wire: String) {
    JALALI("jalali"),
    HIJRI("hijri"),
    GREGORIAN("gregorian");

    companion object {
        fun fromWire(value: String?): CalendarType {
            val normalized = value?.trim()?.lowercase() ?: return JALALI
            return entries.firstOrNull { it.wire == normalized || it.name.lowercase() == normalized } ?: JALALI
        }
    }
}

enum class WeekStartDay(val wire: String, val saturdayOffset: Int) {
    SATURDAY("sat", 0),
    SUNDAY("sun", 1),
    MONDAY("mon", 2);

    companion object {
        fun fromWire(value: String?): WeekStartDay {
            val normalized = value?.trim()?.lowercase() ?: return SUNDAY
            return entries.firstOrNull { it.wire == normalized || it.name.lowercase() == normalized } ?: SUNDAY
        }
    }
}

object CalendarSystem {

    fun yearBounds(type: CalendarType): IntRange = when (type) {
        CalendarType.JALALI -> 1300..1500
        CalendarType.HIJRI -> 1350..1550
        CalendarType.GREGORIAN -> 1920..2120
    }

    fun effectiveWeekStart(type: CalendarType, gregorianWeekStart: WeekStartDay): WeekStartDay = when (type) {
        CalendarType.JALALI, CalendarType.HIJRI -> WeekStartDay.SATURDAY
        CalendarType.GREGORIAN -> gregorianWeekStart
    }

    fun isWeekend(type: CalendarType, dayOfWeekSaturdayFirst: Int): Boolean = when (type) {
        CalendarType.JALALI, CalendarType.HIJRI -> dayOfWeekSaturdayFirst == 6 // Friday
        CalendarType.GREGORIAN -> dayOfWeekSaturdayFirst == 0 || dayOfWeekSaturdayFirst == 1 // Sat or Sun
    }

    fun weekdayHeadersShort(lang: AppLanguage, weekStart: WeekStartDay): List<Pair<Int, String>> {
        val labels = CalendarMath.weekdaysShort(lang)
        val offset = weekStart.saturdayOffset
        return (0 until 7).map { col ->
            val dow = (offset + col) % 7
            dow to labels[dow]
        }
    }

    fun leadingDayCount(firstDayDowSaturdayFirst: Int, weekStart: WeekStartDay): Int =
        Math.floorMod(firstDayDowSaturdayFirst - weekStart.saturdayOffset, 7)

    fun monthNames(type: CalendarType, lang: AppLanguage): List<String> = when (type) {
        CalendarType.JALALI -> CalendarMath.jalaliMonths(lang)
        CalendarType.HIJRI -> CalendarMath.hijriMonths(lang)
        CalendarType.GREGORIAN -> CalendarMath.gregorianMonths(lang)
    }

    fun monthName(type: CalendarType, month: Int, lang: AppLanguage): String =
        monthNames(type, lang)[month.coerceIn(1, 12) - 1]

    fun monthLength(type: CalendarType, year: Int, month: Int): Int = when (type) {
        CalendarType.JALALI -> CalendarMath.jalaliMonthLength(year, month)
        CalendarType.HIJRI -> CalendarMath.hijriMonthLength(year, month, HijriCalendarType.UMALQURA)
        CalendarType.GREGORIAN -> CalendarMath.gregorianMonthLength(year, month)
    }

    fun toJdn(type: CalendarType, year: Int, month: Int, day: Int): Int = when (type) {
        CalendarType.JALALI -> CalendarMath.jalaliToJdn(year, month, day)
        CalendarType.HIJRI -> CalendarMath.hijriToJdn(
            year,
            month,
            day,
            AppConstants.HIJRI_OFFSET,
            HijriCalendarType.UMALQURA
        )
        CalendarType.GREGORIAN -> CalendarMath.gregorianToJdn(year, month, day)
    }

    fun fromJdn(type: CalendarType, jdn: Int): Triple<Int, Int, Int> = when (type) {
        CalendarType.JALALI -> CalendarMath.jdnToJalali(jdn).let { Triple(it.year, it.month, it.day) }
        CalendarType.HIJRI -> CalendarMath.jdnToHijri(
            jdn,
            AppConstants.HIJRI_OFFSET,
            HijriCalendarType.UMALQURA
        ).let { Triple(it.year, it.month, it.day) }
        CalendarType.GREGORIAN -> CalendarMath.jdnToGregorian(jdn).let { Triple(it.year, it.month, it.day) }
    }

    fun yearMonthForJdn(type: CalendarType, jdn: Int): Pair<Int, Int> {
        val (y, m, _) = fromJdn(type, jdn)
        return y to m
    }

    fun dayOfMonthForJdn(type: CalendarType, jdn: Int): Int = fromJdn(type, jdn).third

    fun nextMonth(year: Int, month: Int): Pair<Int, Int> =
        if (month >= 12) (year + 1 to 1) else (year to month + 1)

    fun prevMonth(year: Int, month: Int): Pair<Int, Int> =
        if (month <= 1) (year - 1 to 12) else (year to month - 1)

    fun formatCompactDate(type: CalendarType, jdn: Int, lang: AppLanguage): String {
        val style = CalendarMath.digitStyleFor(lang)
        return when (type) {
            CalendarType.JALALI -> CalendarMath.formatCompactJalali(CalendarMath.jdnToJalali(jdn), style, lang)
            CalendarType.HIJRI -> CalendarMath.formatHijriCompact(
                CalendarMath.jdnToHijri(jdn, AppConstants.HIJRI_OFFSET, HijriCalendarType.UMALQURA),
                style,
                lang
            )
            CalendarType.GREGORIAN -> CalendarMath.formatGregorianCompact(CalendarMath.jdnToGregorian(jdn), style, lang)
        }
    }

    fun formatFullDate(type: CalendarType, jdn: Int, lang: AppLanguage): String {
        val style = CalendarMath.digitStyleFor(lang)
        return when (type) {
            CalendarType.JALALI -> CalendarMath.formatFullJalali(CalendarMath.jdnToJalali(jdn), jdn, style, lang)
            CalendarType.HIJRI -> CalendarMath.formatHijriFull(
                CalendarMath.jdnToHijri(jdn, AppConstants.HIJRI_OFFSET, HijriCalendarType.UMALQURA),
                jdn,
                style,
                lang
            )
            CalendarType.GREGORIAN -> CalendarMath.formatGregorianFull(CalendarMath.jdnToGregorian(jdn), jdn, style, lang)
        }
    }

    fun formatNumericDate(type: CalendarType, jdn: Int, lang: AppLanguage): String {
        val style = CalendarMath.digitStyleFor(lang)
        return when (type) {
            CalendarType.JALALI -> {
                val j = CalendarMath.jdnToJalali(jdn)
                CalendarMath.formatDigits("%04d/%02d/%02d".format(j.year, j.month, j.day), style)
            }
            CalendarType.HIJRI -> CalendarMath.formatHijriNumeric(
                CalendarMath.jdnToHijri(jdn, AppConstants.HIJRI_OFFSET, HijriCalendarType.UMALQURA),
                style
            )
            CalendarType.GREGORIAN -> CalendarMath.formatGregorianNumeric(CalendarMath.jdnToGregorian(jdn), style)
        }
    }

    fun otherCalendars(active: CalendarType): List<CalendarType> = when (active) {
        CalendarType.JALALI -> listOf(CalendarType.HIJRI, CalendarType.GREGORIAN)
        CalendarType.HIJRI -> listOf(CalendarType.JALALI, CalendarType.GREGORIAN)
        CalendarType.GREGORIAN -> listOf(CalendarType.JALALI, CalendarType.HIJRI)
    }

    fun shortCalendarLabel(type: CalendarType, lang: AppLanguage): String = when (type) {
        CalendarType.JALALI -> when (lang) {
            AppLanguage.PERSIAN -> "شمسی"
            AppLanguage.ARABIC -> "شمسي"
            AppLanguage.ENGLISH -> "Jalali"
        }
        CalendarType.HIJRI -> when (lang) {
            AppLanguage.PERSIAN -> "قمری"
            AppLanguage.ARABIC -> "هجري"
            AppLanguage.ENGLISH -> "Hijri"
        }
        CalendarType.GREGORIAN -> when (lang) {
            AppLanguage.PERSIAN -> "میلادی"
            AppLanguage.ARABIC -> "ميلادي"
            AppLanguage.ENGLISH -> "Gregorian"
        }
    }

    fun fullCalendarTitle(type: CalendarType, lang: AppLanguage): String = when (type) {
        CalendarType.JALALI -> when (lang) {
            AppLanguage.PERSIAN -> "هجری شمسی"
            AppLanguage.ARABIC -> "التقويم الهجري الشمسي"
            AppLanguage.ENGLISH -> "Solar Hijri (Jalali)"
        }
        CalendarType.HIJRI -> when (lang) {
            AppLanguage.PERSIAN -> "هجری قمری"
            AppLanguage.ARABIC -> "التقويم الهجري القمري"
            AppLanguage.ENGLISH -> "Lunar Hijri (Islamic)"
        }
        CalendarType.GREGORIAN -> when (lang) {
            AppLanguage.PERSIAN -> "میلادی"
            AppLanguage.ARABIC -> "التقويم الميلادي"
            AppLanguage.ENGLISH -> "Gregorian"
        }
    }
}

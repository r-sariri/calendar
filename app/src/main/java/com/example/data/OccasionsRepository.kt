package com.example.data

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.AppConstants
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.CalendarSystem
import com.example.calendar.CalendarType
import com.example.calendar.GregorianDate
import com.example.calendar.HijriCalendarType
import com.example.calendar.HijriDate
import com.example.calendar.JalaliDate
import org.json.JSONObject

enum class OccasionCalendar {
    JALALI, HIJRI, GREGORIAN;

    companion object {
        fun fromWire(value: String): OccasionCalendar = when (value.trim().lowercase()) {
            "hijri" -> HIJRI
            "gregorian" -> GREGORIAN
            else -> JALALI
        }
    }
}

@Immutable
data class CalendarOccasion(
    val id: String = "",
    val calendar: OccasionCalendar,
    val month: Int,
    val day: Int,
    val titleFa: String,
    val titleAr: String = titleFa,
    val titleEn: String,
    val isHoliday: Boolean,
    val durationDays: Int = 1,
    val rule: String? = null,
    val scope: String = "global"
) {
    fun localizedTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.PERSIAN -> titleFa
        AppLanguage.ARABIC -> titleAr
        AppLanguage.ENGLISH -> titleEn
    }
}

@Immutable
data class DatedOccasion(
    val jdn: Int,
    val jalali: JalaliDate,
    val hijri: HijriDate,
    val gregorian: GregorianDate,
    val occasions: List<CalendarOccasion>,
    val isHoliday: Boolean
)

class OccasionsRepository(context: Context) {

    private val jalaliDataset: List<CalendarOccasion> = loadDataset(context, "holidays-jalali.json")
    private val hijriDataset: List<CalendarOccasion> = loadDataset(context, "holidays-hijri.json")
    private val gregorianDataset: List<CalendarOccasion> = loadDataset(context, "holidays-gregorian.json")

    private fun loadDataset(context: Context, assetName: String): List<CalendarOccasion> {
        return try {
            val raw = context.assets.open(assetName).bufferedReader().use { it.readText() }
            val root = JSONObject(raw)
            val arr = root.getJSONArray("events")
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val titleObj = obj.getJSONObject("title")
                    val titleFa = titleObj.getString("fa")
                    val titleAr = titleObj.optString("ar", titleFa)
                    val titleEn = titleObj.optString("en", titleFa)
                    val rule = obj.optString("rule", "").takeIf { it.isNotBlank() && it != "null" }
                    add(
                        CalendarOccasion(
                            id = obj.optString("id", ""),
                            calendar = OccasionCalendar.fromWire(obj.optString("calendar", "jalali")),
                            month = if (obj.isNull("month")) 0 else obj.optInt("month", 0),
                            day = if (obj.isNull("day")) 0 else obj.optInt("day", 0),
                            titleFa = titleFa,
                            titleAr = titleAr,
                            titleEn = titleEn,
                            isHoliday = obj.optBoolean("isHoliday", false),
                            durationDays = obj.optInt("durationDays", 1).coerceAtLeast(1),
                            rule = rule,
                            scope = obj.optString("scope", "global")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun isChaharshanbeSuriEve(jalali: JalaliDate, jdn: Int): Boolean {
        if (jalali.month != 12) return false
        val esfandLen = CalendarMath.jalaliMonthLength(jalali.year, 12)
        val dow = CalendarMath.dayOfWeekSaturdayFirst(jdn)
        return dow == 3 && (esfandLen - jalali.day) in 1..7
    }

    /**
     * Anonymous Gregorian Easter algorithm (Meeus/Jones/Butcher). Valid for all Gregorian years.
     */
    fun easterSunday(year: Int): GregorianDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return GregorianDate(year, month, day)
    }

    private fun nthWeekdayOfGregorianMonthJdn(year: Int, month: Int, targetDowSatFirst: Int, nth: Int): Int {
        val firstJdn = CalendarMath.gregorianToJdn(year, month, 1)
        val firstDow = CalendarMath.dayOfWeekSaturdayFirst(firstJdn)
        val delta = Math.floorMod(targetDowSatFirst - firstDow, 7)
        return firstJdn + delta + (nth - 1) * 7
    }

    private fun matchesGregorianRule(rule: String, g: GregorianDate, jdn: Int): Boolean {
        return when (rule) {
            "easter_sunday" -> {
                val easter = easterSunday(g.year)
                g.month == easter.month && g.day == easter.day
            }
            "good_friday" -> {
                val easter = easterSunday(g.year)
                val easterJdn = CalendarMath.gregorianToJdn(easter.year, easter.month, easter.day)
                jdn == easterJdn - 2
            }
            "mothers_day" -> {
                // 2nd Sunday of May (Sunday = 1 in Saturday-first)
                g.month == 5 && jdn == nthWeekdayOfGregorianMonthJdn(g.year, 5, 1, 2)
            }
            "fathers_day" -> {
                // 3rd Sunday of June (Sunday = 1 in Saturday-first)
                g.month == 6 && jdn == nthWeekdayOfGregorianMonthJdn(g.year, 6, 1, 3)
            }
            "thanksgiving_us" -> {
                // 4th Thursday of November (Thursday = 5 in Saturday-first)
                g.month == 11 && jdn == nthWeekdayOfGregorianMonthJdn(g.year, 11, 5, 4)
            }
            "black_friday" -> {
                // Friday after 4th Thursday of November
                g.month == 11 && jdn == nthWeekdayOfGregorianMonthJdn(g.year, 11, 5, 4) + 1
            }
            else -> false
        }
    }

    private fun matchesDurationDay(
        eventMonth: Int,
        eventDay: Int,
        durationDays: Int,
        currentYear: Int,
        currentMonth: Int,
        currentDay: Int,
        monthLengthProvider: (Int, Int) -> Int
    ): Boolean {
        if (eventMonth <= 0 || eventDay <= 0) return false
        if (durationDays <= 1) return currentMonth == eventMonth && currentDay == eventDay
        var y = currentYear
        var m = eventMonth
        var d = eventDay
        repeat(durationDays) {
            if (m == currentMonth && d == currentDay) return true
            val len = monthLengthProvider(y, m)
            d += 1
            if (d > len) {
                d = 1
                m += 1
                if (m > 12) {
                    m = 1
                    y += 1
                }
            }
        }
        return false
    }

    fun getOccasionsForDate(
        jalali: JalaliDate,
        hijri: HijriDate,
        jdn: Int
    ): List<CalendarOccasion> = getOccasionsForDate(
        calendarType = CalendarType.JALALI,
        jalali = jalali,
        hijri = hijri,
        gregorian = CalendarMath.jdnToGregorian(jdn),
        jdn = jdn,
        includeRegional = false
    )

    fun getOccasionsForDate(
        calendarType: CalendarType,
        jalali: JalaliDate,
        hijri: HijriDate,
        gregorian: GregorianDate,
        jdn: Int,
        includeRegional: Boolean = false
    ): List<CalendarOccasion> {
        val dataset = when (calendarType) {
            CalendarType.JALALI -> jalaliDataset
            CalendarType.HIJRI -> hijriDataset
            CalendarType.GREGORIAN -> gregorianDataset
        }

        val result = mutableListOf<CalendarOccasion>()
        for (occ in dataset) {
            if (!includeRegional && occ.scope == "regional") continue

            val matched = when (occ.rule) {
                "chaharshanbe_suri" -> isChaharshanbeSuriEve(jalali, jdn)
                null -> when (occ.calendar) {
                    OccasionCalendar.JALALI -> matchesDurationDay(
                        occ.month, occ.day, occ.durationDays,
                        jalali.year, jalali.month, jalali.day
                    ) { y, m -> CalendarMath.jalaliMonthLength(y, m) }

                    OccasionCalendar.HIJRI -> matchesDurationDay(
                        occ.month, occ.day, occ.durationDays,
                        hijri.year, hijri.month, hijri.day
                    ) { y, m -> CalendarMath.hijriMonthLength(y, m, HijriCalendarType.UMALQURA) }

                    OccasionCalendar.GREGORIAN -> matchesDurationDay(
                        occ.month, occ.day, occ.durationDays,
                        gregorian.year, gregorian.month, gregorian.day
                    ) { y, m -> CalendarMath.gregorianMonthLength(y, m) }
                }
                else -> matchesGregorianRule(occ.rule, gregorian, jdn)
            }

            if (matched) {
                if (occ.rule != null) {
                    val m = when (calendarType) {
                        CalendarType.JALALI -> jalali.month
                        CalendarType.HIJRI -> hijri.month
                        CalendarType.GREGORIAN -> gregorian.month
                    }
                    val d = when (calendarType) {
                        CalendarType.JALALI -> jalali.day
                        CalendarType.HIJRI -> hijri.day
                        CalendarType.GREGORIAN -> gregorian.day
                    }
                    result.add(occ.copy(month = m, day = d))
                } else {
                    result.add(occ)
                }
            }
        }
        return result
    }

    fun isOfficialHoliday(
        jalali: JalaliDate,
        hijri: HijriDate,
        jdn: Int,
        calendarType: CalendarType = CalendarType.JALALI
    ): Boolean {
        val gregorian = CalendarMath.jdnToGregorian(jdn)
        val dow = CalendarMath.dayOfWeekSaturdayFirst(jdn)
        if (CalendarSystem.isWeekend(calendarType, dow)) return true
        return getOccasionsForDate(calendarType, jalali, hijri, gregorian, jdn).any { it.isHoliday }
    }

    fun getOccasionsInJalaliMonth(
        jy: Int,
        jm: Int,
        hijriOffset: Int,
        hijriType: HijriCalendarType
    ): List<DatedOccasion> = getOccasionsInMonth(
        calendarType = CalendarType.JALALI,
        year = jy,
        month = jm,
        hijriOffset = hijriOffset,
        hijriType = hijriType
    )

    fun getOccasionsInMonth(
        calendarType: CalendarType,
        year: Int,
        month: Int,
        hijriOffset: Int = AppConstants.HIJRI_OFFSET,
        hijriType: HijriCalendarType = HijriCalendarType.UMALQURA,
        includeRegional: Boolean = false
    ): List<DatedOccasion> {
        val daysInMonth = CalendarSystem.monthLength(calendarType, year, month)
        val result = mutableListOf<DatedOccasion>()
        for (d in 1..daysInMonth) {
            val jdn = CalendarSystem.toJdn(calendarType, year, month, d)
            val j = CalendarMath.jdnToJalali(jdn)
            val h = CalendarMath.jdnToHijri(jdn, hijriOffset, hijriType)
            val g = CalendarMath.jdnToGregorian(jdn)
            val occs = getOccasionsForDate(calendarType, j, h, g, jdn, includeRegional)
            if (occs.isNotEmpty()) {
                val dow = CalendarMath.dayOfWeekSaturdayFirst(jdn)
                val holiday = CalendarSystem.isWeekend(calendarType, dow) || occs.any { it.isHoliday }
                result.add(DatedOccasion(jdn, j, h, g, occs, holiday))
            }
        }
        return result
    }

    fun getUpcomingOccasions(
        fromJdn: Int,
        daysHorizon: Int,
        hijriOffset: Int,
        hijriType: HijriCalendarType,
        calendarType: CalendarType = CalendarType.JALALI,
        includeRegional: Boolean = false
    ): List<DatedOccasion> {
        val result = mutableListOf<DatedOccasion>()
        for (offset in 0..daysHorizon) {
            val jdn = fromJdn + offset
            val j = CalendarMath.jdnToJalali(jdn)
            val h = CalendarMath.jdnToHijri(jdn, hijriOffset, hijriType)
            val g = CalendarMath.jdnToGregorian(jdn)
            val occs = getOccasionsForDate(calendarType, j, h, g, jdn, includeRegional)
            if (occs.isNotEmpty()) {
                val dow = CalendarMath.dayOfWeekSaturdayFirst(jdn)
                val holiday = CalendarSystem.isWeekend(calendarType, dow) || occs.any { it.isHoliday }
                result.add(DatedOccasion(jdn, j, h, g, occs, holiday))
            }
        }
        return result
    }
}

package com.example.data

import android.content.Context
import com.example.R
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.HijriCalendarType
import com.example.calendar.HijriDate
import com.example.calendar.JalaliDate
import org.json.JSONArray

enum class OccasionCalendar { JALALI, HIJRI }

data class CalendarOccasion(
    val calendar: OccasionCalendar,
    val month: Int,
    val day: Int,
    val titleFa: String,
    val titleEn: String,
    val isHoliday: Boolean
) {
    fun localizedTitle(lang: AppLanguage): String =
        if (lang == AppLanguage.PERSIAN) titleFa else titleEn
}

data class DatedOccasion(
    val jdn: Int,
    val jalali: JalaliDate,
    val hijri: HijriDate,
    val occasions: List<CalendarOccasion>,
    val isHoliday: Boolean
)

class OccasionsRepository(context: Context) {

    private val allOccasions: List<CalendarOccasion> = loadOccasions(context)

    private fun loadOccasions(context: Context): List<CalendarOccasion> {
        return try {
            val raw = context.resources.openRawResource(R.raw.iranian_occasions)
                .bufferedReader()
                .use { it.readText() }
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val cal = if (obj.getString("calendar") == "hijri") {
                        OccasionCalendar.HIJRI
                    } else {
                        OccasionCalendar.JALALI
                    }
                    add(
                        CalendarOccasion(
                            calendar = cal,
                            month = obj.getInt("month"),
                            day = obj.getInt("day"),
                            titleFa = obj.getString("title_fa"),
                            titleEn = obj.optString("title_en", obj.getString("title_fa")),
                            isHoliday = obj.getBoolean("isHoliday")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Checks if a given Jalali date is Chaharshanbe Suri (last Tuesday evening / eve of last Wednesday of Esfand).
     */
    private fun isChaharshanbeSuriEve(jalali: JalaliDate, jdn: Int): Boolean {
        if (jalali.month != 12) return false
        val esfandLen = CalendarMath.jalaliMonthLength(jalali.year, 12)
        // Last Wednesday of Esfand is the day in [esfandLen-6 .. esfandLen] with dow == 4 (Wednesday)
        // Chaharshanbe Suri is celebrated on the Tuesday evening (dow == 3) right before the last Wednesday
        val dow = CalendarMath.dayOfWeekSaturdayFirst(jdn)
        return dow == 3 && (esfandLen - jalali.day) in 1..7
    }

    fun getOccasionsForDate(jalali: JalaliDate, hijri: HijriDate, jdn: Int): List<CalendarOccasion> {
        val list = mutableListOf<CalendarOccasion>()
        for (occ in allOccasions) {
            when (occ.calendar) {
                OccasionCalendar.JALALI -> {
                    if (occ.month == jalali.month && occ.day == jalali.day) {
                        list.add(occ)
                    }
                }
                OccasionCalendar.HIJRI -> {
                    if (occ.month == hijri.month && occ.day == hijri.day) {
                        list.add(occ)
                    }
                }
            }
        }
        if (isChaharshanbeSuriEve(jalali, jdn)) {
            list.add(
                CalendarOccasion(
                    calendar = OccasionCalendar.JALALI,
                    month = 12,
                    day = jalali.day,
                    titleFa = "جشن چهارشنبه‌سوری (غروب آخرین سه‌شنبه سال)",
                    titleEn = "Chaharshanbe Suri (Festival of Fire)",
                    isHoliday = false
                )
            )
        }
        return list
    }

    fun isOfficialHoliday(jalali: JalaliDate, hijri: HijriDate, jdn: Int): Boolean {
        if (CalendarMath.dayOfWeekSaturdayFirst(jdn) == 6) return true // Friday
        return getOccasionsForDate(jalali, hijri, jdn).any { it.isHoliday }
    }

    fun getOccasionsInJalaliMonth(
        jy: Int,
        jm: Int,
        hijriOffset: Int,
        hijriType: HijriCalendarType
    ): List<DatedOccasion> {
        val daysInMonth = CalendarMath.jalaliMonthLength(jy, jm)
        val result = mutableListOf<DatedOccasion>()
        for (d in 1..daysInMonth) {
            val j = JalaliDate(jy, jm, d)
            val jdn = CalendarMath.jalaliToJdn(jy, jm, d)
            val h = CalendarMath.jdnToHijri(jdn, hijriOffset, hijriType)
            val occs = getOccasionsForDate(j, h, jdn)
            if (occs.isNotEmpty()) {
                val holiday = CalendarMath.dayOfWeekSaturdayFirst(jdn) == 6 || occs.any { it.isHoliday }
                result.add(DatedOccasion(jdn, j, h, occs, holiday))
            }
        }
        return result
    }

    fun getUpcomingOccasions(
        fromJdn: Int,
        daysHorizon: Int,
        hijriOffset: Int,
        hijriType: HijriCalendarType
    ): List<DatedOccasion> {
        val result = mutableListOf<DatedOccasion>()
        for (offset in 0..daysHorizon) {
            val jdn = fromJdn + offset
            val j = CalendarMath.jdnToJalali(jdn)
            val h = CalendarMath.jdnToHijri(jdn, hijriOffset, hijriType)
            val occs = getOccasionsForDate(j, h, jdn)
            if (occs.isNotEmpty()) {
                val holiday = CalendarMath.dayOfWeekSaturdayFirst(jdn) == 6 || occs.any { it.isHoliday }
                result.add(DatedOccasion(jdn, j, h, occs, holiday))
            }
        }
        return result
    }
}

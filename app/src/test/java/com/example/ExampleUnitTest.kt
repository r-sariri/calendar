package com.example

import com.example.calendar.CalendarMath
import com.example.calendar.DigitStyle
import com.example.calendar.GregorianDate
import com.example.calendar.HijriCalendarType
import com.example.calendar.JalaliDate
import com.example.data.BackupManager
import com.example.data.CountdownsRepository
import com.example.data.EventCalendar
import com.example.data.EventRepeat
import com.example.data.EventType
import com.example.data.EventsRepository
import com.example.data.PersonalEvent
import com.example.data.PinnedCountdown
import com.example.data.UserSettings
import com.example.prayer.PrayerMethod
import com.example.prayer.PrayerTimeCalculator
import com.example.prayer.QiblaCalculator
import com.example.prayer.TimezoneMode
import com.example.calendar.AppLanguage
import com.example.i18n.AppStrings
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun jalaliGregorianConversionsAndLeapYearsAreAccurate() {
        // 1403 was a Jalali leap year (1403/12/30 = 2025-03-20)
        assertTrue(CalendarMath.isJalaliLeapYear(1403))
        assertEquals(30, CalendarMath.jalaliMonthLength(1403, 12))
        val jdn1403End = CalendarMath.jalaliToJdn(1403, 12, 30)
        assertEquals(GregorianDate(2025, 3, 20), CalendarMath.jdnToGregorian(jdn1403End))

        // 1404 & 1405 are non-leap, 1408 is leap
        assertFalse(CalendarMath.isJalaliLeapYear(1404))
        assertFalse(CalendarMath.isJalaliLeapYear(1405))
        assertEquals(29, CalendarMath.jalaliMonthLength(1405, 12))
        assertTrue(CalendarMath.isJalaliLeapYear(1408))

        // 2026-11-29 = Sunday 8 Azar 1405; Azar has 30 days and 1 Azar 1405 is Sunday
        assertEquals(30, CalendarMath.jalaliMonthLength(1405, 9))
        val jdnAzar1 = CalendarMath.jalaliToJdn(1405, 9, 1)
        assertEquals(1, CalendarMath.dayOfWeekSaturdayFirst(jdnAzar1)) // 1 = Sunday
        val jdnNov29 = CalendarMath.gregorianToJdn(2026, 11, 29)
        assertEquals(JalaliDate(1405, 9, 8), CalendarMath.jdnToJalali(jdnNov29))
        assertEquals(1, CalendarMath.dayOfWeekSaturdayFirst(jdnNov29)) // 0=Sat, 1=Sun
    }

    @Test
    fun hijriOffsetShiftsDatesAccurately() {
        val jdn = CalendarMath.gregorianToJdn(2026, 11, 29)
        val h0 = CalendarMath.jdnToHijri(jdn, 0, HijriCalendarType.CIVIL)
        val hPlus1 = CalendarMath.jdnToHijri(jdn, 1, HijriCalendarType.CIVIL)
        val jdnBack = CalendarMath.hijriToJdn(hPlus1.year, hPlus1.month, hPlus1.day, 1, HijriCalendarType.CIVIL)
        assertEquals(jdn, jdnBack)
        assertTrue(h0 != hPlus1)
    }

    @Test
    fun prayerTimesTehranAreOrderedAndMidnightIsMidpoint() {
        val date = GregorianDate(2026, 11, 29)
        // Iran no-DST post-2023 rule must resolve to +3.5 hours
        assertEquals(3.5, PrayerTimeCalculator.resolveTimezoneOffsetHours(date, TimezoneMode.AUTO_TEHRAN), 0.001)

        val tehran = PrayerTimeCalculator.calculate(
            date = date,
            latitude = 35.6892,
            longitude = 51.3890,
            method = PrayerMethod.TEHRAN,
            timezoneMode = TimezoneMode.AUTO_TEHRAN
        )
        assertTrue(tehran.fajrMinutes < tehran.sunriseMinutes)
        assertTrue(tehran.sunriseMinutes < tehran.dhuhrMinutes)
        assertTrue(tehran.dhuhrMinutes < tehran.sunsetMinutes)
        assertTrue(tehran.sunsetMinutes < tehran.maghribMinutes)
        assertEquals(
            listOf(
                PrayerMethod.TEHRAN,
                PrayerMethod.UMM_AL_QURA,
                PrayerMethod.DIYANET,
                PrayerMethod.EGYPTIAN,
                PrayerMethod.ISNA,
                PrayerMethod.MWL
            ),
            PrayerMethod.entries
        )
    }

    @Test
    fun persianDigitsFormatCorrectly() {
        assertEquals("۱۴۰۵/۰۹/۰۸", CalendarMath.formatDigits("1405/09/08", DigitStyle.PERSIAN))
        assertEquals("1405/09/08", CalendarMath.formatDigits("1405/09/08", DigitStyle.LATIN))
    }

    @Test
    fun azar26_1405_mapsToThursdayDec17_2026_andComputesPrayerTimes() {
        val jdn = CalendarMath.jalaliToJdn(1405, 9, 26)
        val greg = CalendarMath.jdnToGregorian(jdn)
        assertEquals(GregorianDate(2026, 12, 17), greg)
        assertEquals(5, CalendarMath.dayOfWeekSaturdayFirst(jdn)) // 5 = Thursday (پنجشنبه)
        assertEquals("2026/12/17", CalendarMath.formatGregorianShortLatin(greg))
        assertEquals("2026/11/30", CalendarMath.formatGregorianNumeric(GregorianDate(2026, 11, 30)))
        assertEquals("۲۶ آذر ۱۴۰۵", CalendarMath.formatCompactJalali(JalaliDate(1405, 9, 26), DigitStyle.PERSIAN, com.example.calendar.AppLanguage.PERSIAN))

        val times = PrayerTimeCalculator.calculate(
            date = greg,
            latitude = 35.6892,
            longitude = 51.3890,
            method = PrayerMethod.TEHRAN,
            timezoneMode = TimezoneMode.AUTO_TEHRAN
        )
        assertTrue(times.fajrMinutes < times.sunriseMinutes)
        assertTrue(times.sunriseMinutes < times.dhuhrMinutes)
        assertTrue(times.dhuhrMinutes < times.sunsetMinutes)
        assertTrue(times.sunsetMinutes < times.maghribMinutes)
        assertEquals("note:1405-09-26", com.example.data.NotesRepository.keyFor(JalaliDate(1405, 9, 26)))
    }

    @Test
    fun weatherWmoCodesAndOpenMeteoJsonParseCorrectly() {
        assertEquals(com.example.weather.WeatherKind.CLEAR, com.example.weather.WeatherKind.fromWmoCode(0))
        assertEquals(com.example.weather.WeatherKind.PARTLY_CLOUDY, com.example.weather.WeatherKind.fromWmoCode(2))
        assertEquals(com.example.weather.WeatherKind.CLOUDY, com.example.weather.WeatherKind.fromWmoCode(3))
        assertEquals(com.example.weather.WeatherKind.FOG, com.example.weather.WeatherKind.fromWmoCode(45))
        assertEquals(com.example.weather.WeatherKind.RAIN, com.example.weather.WeatherKind.fromWmoCode(61))
        assertEquals(com.example.weather.WeatherKind.RAIN, com.example.weather.WeatherKind.fromWmoCode(80))
        assertEquals(com.example.weather.WeatherKind.SNOW, com.example.weather.WeatherKind.fromWmoCode(73))
        assertEquals(com.example.weather.WeatherKind.STORM, com.example.weather.WeatherKind.fromWmoCode(95))

        val sampleJson = """
            {
              "daily": {
                "time": ["2026-11-29", "2026-11-30"],
                "weather_code": [0, 61],
                "temperature_2m_max": [12.4, 8.7],
                "temperature_2m_min": [3.6, 1.2],
                "precipitation_probability_max": [5, 75]
              }
            }
        """.trimIndent()
        val parsed = com.example.weather.WeatherRepository.parseOpenMeteoResponse(sampleJson)
        assertEquals(2, parsed.size)
        assertEquals(JalaliDate(1405, 9, 8), parsed[0].jalali)
        assertEquals(com.example.weather.WeatherKind.CLEAR, parsed[0].kind)
        assertEquals(12, parsed[0].maxTempC)
        assertEquals(4, parsed[0].minTempC)
        assertEquals(5, parsed[0].precipProbability)

        assertEquals(com.example.weather.WeatherKind.RAIN, parsed[1].kind)
        assertEquals(9, parsed[1].maxTempC)
        assertEquals(75, parsed[1].precipProbability)
    }

    @Test
    fun iranCitiesNormalizationAndNearestCityWork() {
        assertEquals(
            com.example.prayer.IranCities.normalizePersian("شیراز"),
            com.example.prayer.IranCities.normalizePersian("شيراز")
        )
        assertEquals(
            com.example.prayer.IranCities.normalizePersian("کرمان"),
            com.example.prayer.IranCities.normalizePersian("كرمان")
        )
        val nearTehran = com.example.prayer.IranCities.findNearestCity(35.70, 51.40)
        assertEquals("tehran", nearTehran?.id)
        val farOcean = com.example.prayer.IranCities.findNearestCity(0.0, 0.0)
        assertEquals(null, farOcean)
    }

    @Test
    fun notesSortingAndParsingWorkChronologically() {
        val sorted = com.example.data.NotesRepository.sortNotes(
            mapOf(
                "note:1405-12-01" to "آخر سال",
                "note:1405-01-01" to "نوروز",
                "note:1405-09-26" to "قرار مهم",
                "note:1405-05-10" to "   "
            )
        )
        assertEquals(3, sorted.size)
        assertEquals(JalaliDate(1405, 1, 1), sorted[0].first)
        assertEquals(JalaliDate(1405, 9, 26), sorted[1].first)
        assertEquals(JalaliDate(1405, 12, 1), sorted[2].first)
    }

    @Test
    fun centralConversionPivotFunctionsAndSelfTestsPass() {
        val failures = CalendarMath.runConversionSelfTests()
        assertEquals("Self-tests failed: $failures", emptyList<String>(), failures)

        // Check explicit conversion functions: 26 Azar 1405 = 17 December 2026
        val j = JalaliDate(1405, 9, 26)
        val g = CalendarMath.jalaliToGregorian(j)
        assertEquals(GregorianDate(2026, 12, 17), g)
        assertEquals(j, CalendarMath.gregorianToJalali(g))

        val h = CalendarMath.gregorianToHijri(g, 0, HijriCalendarType.CIVIL)
        assertEquals(1448, h.year)
        assertEquals(g, CalendarMath.hijriToGregorian(h, 0, HijriCalendarType.CIVIL))
        assertEquals(h, CalendarMath.jalaliToHijri(j, 0, HijriCalendarType.CIVIL))
        assertEquals(j, CalendarMath.hijriToJalali(h, 0, HijriCalendarType.CIVIL))

        // 1 Farvardin 1405 = 21 March 2026 = 2 Shawwal 1447 (civil)
        val nowruzG = CalendarMath.jalaliToGregorian(JalaliDate(1405, 1, 1))
        assertEquals(GregorianDate(2026, 3, 21), nowruzG)
        assertEquals(
            com.example.calendar.HijriDate(1447, 10, 2),
            CalendarMath.gregorianToHijri(nowruzG, 0, HijriCalendarType.CIVIL)
        )

        // With non-zero Hijri offset
        val hOffset = CalendarMath.jalaliToHijri(j, 1, HijriCalendarType.CIVIL)
        assertEquals(j, CalendarMath.hijriToJalali(hOffset, 1, HijriCalendarType.CIVIL))
    }

    @Test
    fun monthBoundaryRolloversAndDeySelectionWork() {
        fun nextMonth(y: Int, m: Int): Pair<Int, Int> = if (m == 12) (y + 1 to 1) else (y to m + 1)
        fun prevMonth(y: Int, m: Int): Pair<Int, Int> = if (m == 1) (y - 1 to 12) else (y to m - 1)

        assertEquals(1406 to 1, nextMonth(1405, 12))
        assertEquals(1404 to 12, prevMonth(1405, 1))

        val dey15 = CalendarMath.jdnToJalali(CalendarMath.jalaliToJdn(1405, 10, 15))
        val dey20 = CalendarMath.jdnToJalali(CalendarMath.jalaliToJdn(1405, 10, 20))
        assertEquals(JalaliDate(1405, 10, 15), dey15)
        assertEquals(JalaliDate(1405, 10, 20), dey20)
    }

    @Test
    fun nextPrayerWithSecondsWrapsToTomorrowFajrAfterMidnight() {
        val sampleTimes = com.example.prayer.DailyPrayerTimes(
            fajrMinutes = 300.0,     // 05:00
            sunriseMinutes = 400.0,  // 06:40
            dhuhrMinutes = 720.0,    // 12:00
            sunsetMinutes = 1040.0,  // 17:20
            maghribMinutes = 1060.0, // 17:40
            midnightMinutes = 1400.0 // 23:20
        )
        // At 06:00:00 (21600s) -> 40 minutes = 2400s until Sunrise
        val morning = PrayerTimeCalculator.nextPrayerWithSeconds(sampleTimes, 302.0, 21600, DigitStyle.PERSIAN)
        assertEquals(com.example.prayer.PrayerSlot.SUNRISE, morning.slot)
        assertEquals(2400L, morning.secondsUntil)
        assertEquals("۰۰:۴۰:۰۰", PrayerTimeCalculator.formatCountdownHMS(morning.secondsUntil, DigitStyle.PERSIAN))

        // At 23:30:00 (84600s, past Islamic midnight 23:20) -> wraps to tomorrow Fajr (302 min = 05:02)
        val lateNight = PrayerTimeCalculator.nextPrayerWithSeconds(sampleTimes, 302.0, 84600, DigitStyle.LATIN)
        assertEquals(com.example.prayer.PrayerSlot.FAJR, lateNight.slot)
        assertEquals(86400L + 302L * 60L - 84600L, lateNight.secondsUntil)
    }

    @Test
    fun personalEventsMatchingClampingAgesAndJsonRoundTripWork() {
        val birthday = com.example.data.PersonalEvent(
            id = "ev_bday",
            title = "تولد سارا",
            type = com.example.data.EventType.BIRTHDAY,
            calendar = com.example.data.EventCalendar.JALALI,
            month = 9,
            day = 9,
            year = 1380,
            repeat = com.example.data.EventRepeat.YEARLY,
            time = "09:30",
            remindDayBefore = true,
            note = "کیک شکلاتی"
        )
        val match1405 = com.example.data.EventsRepository.matchEventOnDate(
            birthday,
            JalaliDate(1405, 9, 9),
            com.example.calendar.HijriDate(1448, 6, 19),
            HijriCalendarType.UMALQURA
        )
        assertEquals(25, match1405?.ageOrCount)
        assertEquals(
            "تولد سارا • تولد ۲۵ ساله",
            com.example.data.EventsRepository.formatMatchedLabel(
                match1405!!,
                DigitStyle.PERSIAN,
                com.example.calendar.AppLanguage.PERSIAN
            )
        )

        // Monthly day 31 clamps to 30 in Aban and 29 in non-leap Esfand
        val monthly31 = com.example.data.PersonalEvent(
            id = "ev_m31",
            title = "پرداخت اجاره",
            type = com.example.data.EventType.REMINDER,
            calendar = com.example.data.EventCalendar.JALALI,
            month = 1,
            day = 31,
            year = 1405,
            repeat = com.example.data.EventRepeat.MONTHLY
        )
        assertTrue(
            com.example.data.EventsRepository.matchEventOnDate(
                monthly31,
                JalaliDate(1405, 8, 30),
                com.example.calendar.HijriDate(1448, 5, 10),
                HijriCalendarType.UMALQURA
            ) != null
        )
        assertTrue(
            com.example.data.EventsRepository.matchEventOnDate(
                monthly31,
                JalaliDate(1405, 12, 29),
                com.example.calendar.HijriDate(1448, 9, 10),
                HijriCalendarType.UMALQURA
            ) != null
        )

        // 30 Esfand yearly clamps to 29 Esfand in non-leap year 1405
        val leapEsfand30 = com.example.data.PersonalEvent(
            id = "ev_leap",
            title = "پایان سال کبیسه",
            type = com.example.data.EventType.ANNIVERSARY,
            calendar = com.example.data.EventCalendar.JALALI,
            month = 12,
            day = 30,
            year = 1403,
            repeat = com.example.data.EventRepeat.YEARLY
        )
        val matchedEsfand = com.example.data.EventsRepository.matchEventOnDate(
            leapEsfand30,
            JalaliDate(1405, 12, 29),
            com.example.calendar.HijriDate(1448, 9, 10),
            HijriCalendarType.UMALQURA
        )
        assertEquals(2, matchedEsfand?.ageOrCount)

        // Hijri yearly event matching
        val hijriEid = com.example.data.PersonalEvent(
            id = "ev_hijri",
            title = "جشن عید",
            type = com.example.data.EventType.CUSTOM,
            calendar = com.example.data.EventCalendar.HIJRI,
            month = 10,
            day = 1,
            year = 1445,
            repeat = com.example.data.EventRepeat.YEARLY
        )
        val matchedHijri = com.example.data.EventsRepository.matchEventOnDate(
            hijriEid,
            JalaliDate(1405, 1, 1),
            com.example.calendar.HijriDate(1447, 10, 1),
            HijriCalendarType.UMALQURA
        )
        assertEquals(2, matchedHijri?.ageOrCount)

        // JSON serialization round-trip
        val serialized = com.example.data.EventsRepository.serializeEventsJsonArray(listOf(birthday, monthly31))
        val parsed = com.example.data.EventsRepository.parseEventsJsonArray(serialized)
        assertEquals(2, parsed.size)
        assertEquals(birthday.title, parsed[0].title)
        assertEquals(birthday.time, parsed[0].time)
        assertEquals(birthday.remindDayBefore, parsed[0].remindDayBefore)
    }

    @Test
    fun textScaleStepsResolveExpectedFactors() {
        assertEquals(com.example.data.TextScale.SMALL, com.example.data.TextScale.fromStepIndex(0))
        assertEquals(com.example.data.TextScale.MEDIUM, com.example.data.TextScale.fromStepIndex(1))
        assertEquals(com.example.data.TextScale.LARGE, com.example.data.TextScale.fromStepIndex(2))
        assertEquals(com.example.data.TextScale.EXTRA_LARGE, com.example.data.TextScale.fromStepIndex(3))
        assertEquals(1.0f, com.example.data.TextScale.MEDIUM.factor, 0.001f)
    }

    @Test
    fun hijriNumericFormattingAndMonthsListWork() {
        val sampleHijri = com.example.calendar.HijriDate(1448, 6, 20)
        assertEquals("۱۴۴۸/۰۶/۲۰", CalendarMath.formatHijriNumeric(sampleHijri, DigitStyle.PERSIAN))
        assertEquals("1448/06/20", CalendarMath.formatHijriNumeric(sampleHijri, DigitStyle.LATIN))
        assertEquals(
            "۱۴۴۸/۰۶/۲۰",
            CalendarMath.formatHijri(sampleHijri, DigitStyle.PERSIAN, com.example.calendar.AppLanguage.PERSIAN)
        )
        assertEquals(
            "۱۴۴۸/۰۶/۲۰",
            CalendarMath.formatHijriPersian(sampleHijri, DigitStyle.PERSIAN)
        )

        val monthsFa = CalendarMath.hijriMonthsNumeric(DigitStyle.PERSIAN)
        assertEquals(12, monthsFa.size)
        assertEquals("۰۱", monthsFa.first())
        assertEquals("۱۲", monthsFa.last())

        val monthsEn = CalendarMath.hijriMonthsNumeric(DigitStyle.LATIN)
        assertEquals(listOf("01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12"), monthsEn)
    }

    @Test
    fun mahnegarThemesRegistryFallbackAndWcagContrastPass() {
        assertEquals("ماه\u200Cنگار", AppConstants.APP_NAME_FA)
        assertFalse(AppConstants.APP_NAME_FA.contains("ماهنگار"))

        val all = com.example.ui.theme.MahnegarThemes.all
        assertEquals(9, all.size)
        assertEquals("teddy", com.example.ui.theme.MahnegarThemes.DEFAULT_THEME_ID)
        assertEquals(9, all.map { it.id }.toSet().size)
        assertTrue(all.none { it.assetPath.contains("tea") || it.thumbAssetPath.contains("tea") })
        assertTrue(all.none { it.nameFa.contains("ماهنگار") })

        assertEquals("teddy", com.example.ui.theme.MahnegarThemes.byId(null).id)
        assertEquals("teddy", com.example.ui.theme.MahnegarThemes.byId("unknown_id").id)
        assertEquals("cyber", com.example.ui.theme.MahnegarThemes.byId("cyber").id)

        all.forEach { t ->
            assertTrue("${t.id} panelBg alpha ${t.panelBg.alpha} < 0.85", t.panelBg.alpha >= 0.85f)
            val effectivePanel = com.example.ui.theme.MahnegarThemes.compositeOver(t.panelBg, t.backdropColor)
            val primaryContrast = com.example.ui.theme.MahnegarThemes.contrastRatio(t.textPrimary, effectivePanel)
            val mutedContrast = com.example.ui.theme.MahnegarThemes.contrastRatio(t.textMuted, effectivePanel)
            val holidayContrast = com.example.ui.theme.MahnegarThemes.contrastRatio(t.holiday, effectivePanel)
            assertTrue("${t.id} primary contrast $primaryContrast < 4.5", primaryContrast >= 4.5f)
            assertTrue("${t.id} muted contrast $mutedContrast < 4.5", mutedContrast >= 4.5f)
            assertTrue("${t.id} holiday contrast $holidayContrast < 4.5", holidayContrast >= 4.5f)
        }
    }

    @Test
    fun appDefaultsLanguageDigitsAndZeroPersianInEnglishWork() {
        assertEquals(0, AppConstants.HIJRI_OFFSET)
        val defaults = com.example.data.UserSettings()
        assertEquals("teddy", defaults.selectedThemeId)
        assertEquals("tehran", defaults.selectedCityId)
        assertEquals(com.example.data.WidgetStyle.APP_THEME, defaults.widgetStyle)
        assertEquals(85, defaults.widgetOpacityPercent)
        assertEquals(com.example.data.WidgetCornerSize.LARGE, defaults.widgetCornerSize)
        assertEquals(DigitStyle.PERSIAN, defaults.digitStyle)

        val enSettings = defaults.copy(language = com.example.calendar.AppLanguage.ENGLISH)
        assertEquals(DigitStyle.LATIN, enSettings.digitStyle)

        val persianRegex = Regex("[\\u0600-\\u06FF\\u06F0-\\u06F9]")
        val sampleJdn = CalendarMath.jalaliToJdn(1405, 9, 26)
        val sampleJalali = JalaliDate(1405, 9, 26)
        val sampleHijri = com.example.calendar.HijriDate(1448, 7, 5)
        val fullEn = CalendarMath.formatFullJalali(sampleJalali, sampleJdn, DigitStyle.LATIN, com.example.calendar.AppLanguage.ENGLISH)
        val compactEn = CalendarMath.formatCompactJalali(sampleJalali, DigitStyle.LATIN, com.example.calendar.AppLanguage.ENGLISH)
        val hijriEn = CalendarMath.formatHijri(sampleHijri, DigitStyle.LATIN, com.example.calendar.AppLanguage.ENGLISH)
        assertFalse("English full Jalali leaked Persian: $fullEn", persianRegex.containsMatchIn(fullEn))
        assertFalse("English compact Jalali leaked Persian: $compactEn", persianRegex.containsMatchIn(compactEn))
        assertFalse("English Hijri leaked Persian: $hijriEn", persianRegex.containsMatchIn(hijriEn))

        com.example.prayer.PrayerSlot.entries.forEach { slot ->
            val l = PrayerTimeCalculator.slotLabel(slot, com.example.calendar.AppLanguage.ENGLISH)
            val s = PrayerTimeCalculator.slotShortLabel(slot, com.example.calendar.AppLanguage.ENGLISH)
            assertFalse("Slot label leaked Persian: $l", persianRegex.containsMatchIn(l))
            assertFalse("Slot short label leaked Persian: $s", persianRegex.containsMatchIn(s))
        }
        com.example.prayer.IranCities.all.forEach { city ->
            assertFalse("City nameEn leaked Persian: ${city.nameEn}", persianRegex.containsMatchIn(city.nameEn))
            assertFalse("City provinceEn leaked Persian: ${city.provinceEn}", persianRegex.containsMatchIn(city.provinceEn))
        }
    }

    @Test
    fun iranDstHistoricalVsPost1402AndWttrFallbackParseCorrectly() {
        // Historical Iran DST in summer 2021 (UTC+4.5) vs winter 2021 (UTC+3.5)
        assertEquals(4.5, PrayerTimeCalculator.resolveTimezoneOffsetHours(GregorianDate(2021, 6, 15), TimezoneMode.AUTO_TEHRAN), 0.001)
        assertEquals(3.5, PrayerTimeCalculator.resolveTimezoneOffsetHours(GregorianDate(2021, 12, 15), TimezoneMode.AUTO_TEHRAN), 0.001)
        // Post-2023 Iran permanently +3.5 all year
        assertEquals(3.5, PrayerTimeCalculator.resolveTimezoneOffsetHours(GregorianDate(2026, 6, 15), TimezoneMode.AUTO_TEHRAN), 0.001)

        val wttrSample = """
            {
              "weather": [
                {
                  "date": "2026-12-17",
                  "maxtempC": "11",
                  "mintempC": "2",
                  "hourly": [
                    { "weatherCode": "113", "chanceofrain": "5" },
                    { "weatherCode": "296", "chanceofrain": "80" }
                  ]
                }
              ]
            }
        """.trimIndent()
        val parsed = com.example.weather.WeatherRepository.parseWttrResponse(wttrSample)
        assertEquals(1, parsed.size)
        assertEquals(JalaliDate(1405, 9, 26), parsed[0].jalali)
        assertEquals(com.example.weather.WeatherKind.RAIN, parsed[0].kind)
        assertEquals(11, parsed[0].maxTempC)
        assertEquals(2, parsed[0].minTempC)
        assertEquals(80, parsed[0].precipProbability)
    }

    @Test
    fun inputSanitizerEnforcesBoundsAndControlCharHygiene() {
        val dirtyNote = "سلام\u0000\u202E دنیا\n\n\n\nخوب"
        val cleaned = com.example.data.InputSanitizer.sanitizeNote(dirtyNote)
        assertFalse(cleaned.contains('\u0000'))
        assertFalse(cleaned.contains('\u202E'))
        assertTrue(cleaned.contains("\n\n"))

        val oversized = "آ".repeat(5000)
        assertEquals(
            com.example.data.InputSanitizer.MAX_NOTE_LENGTH,
            com.example.data.InputSanitizer.sanitizeNote(oversized).length
        )

        assertEquals("08:05", com.example.data.InputSanitizer.sanitizeTimeHHmm("8:05"))
        assertEquals(null, com.example.data.InputSanitizer.sanitizeTimeHHmm("25:99"))
        assertEquals(null, com.example.data.InputSanitizer.sanitizeTimeHHmm("not-a-time"))

        assertEquals(null, com.example.data.InputSanitizer.sanitizeCoordinates(91.0, 51.0))
        assertEquals(null, com.example.data.InputSanitizer.sanitizeCoordinates(Double.NaN, 51.0))
        assertEquals(35.6892 to 51.3890, com.example.data.InputSanitizer.sanitizeCoordinates(35.6892, 51.3890))

        val blankTitleEvent = com.example.data.PersonalEvent(
            title = "   \u0007 ",
            month = 15,
            day = 40,
            year = 1405
        )
        assertEquals(null, com.example.data.InputSanitizer.sanitizeEvent(blankTitleEvent))

        val validEvent = com.example.data.PersonalEvent(
            id = "bad id with spaces!",
            title = "  جلسه   مهم \n بعدی ",
            month = 15,
            day = 40,
            year = 999,
            time = "9:05"
        )
        val sanitizedEvent = com.example.data.InputSanitizer.sanitizeEvent(validEvent)!!
        assertEquals(12, sanitizedEvent.month)
        assertEquals(31, sanitizedEvent.day)
        assertEquals(1200, sanitizedEvent.year)
        assertEquals("09:05", sanitizedEvent.time)
        assertFalse(sanitizedEvent.id.contains(' '))
        assertEquals("جلسه مهم بعدی", sanitizedEvent.title)
    }

    @Test
    fun appConstantsUseFullAndShortNamesWithZwnj() {
        assertEquals("تقویم ماه\u200Cنگار", AppConstants.APP_NAME_FULL_FA)
        assertEquals("Mahnegar Calendar", AppConstants.APP_NAME_FULL_EN)
        assertEquals("ماه\u200Cنگار", AppConstants.APP_NAME_SHORT_FA)
        assertEquals("Mahnegar", AppConstants.APP_NAME_SHORT_EN)
        assertFalse(AppConstants.APP_NAME_FULL_FA.contains("ماهنگار"))
        assertFalse(AppConstants.APP_NAME_SHORT_FA.contains("ماهنگار"))
        assertTrue(AppConstants.APP_NAME_FULL_EN.length <= 30)
    }

    @Test
    fun gregorianPersonalEventsMatchClampLeapYearAndRoundTrip() {
        val gregBday = PersonalEvent(
            id = "ev_greg_bday",
            title = "Alex Birthday",
            type = EventType.BIRTHDAY,
            calendar = EventCalendar.GREGORIAN,
            month = 12,
            day = 17,
            year = 2000,
            repeat = EventRepeat.YEARLY
        )
        val dec17Jdn = CalendarMath.gregorianToJdn(2026, 12, 17)
        val dec17Jalali = CalendarMath.jdnToJalali(dec17Jdn)
        val dec17Hijri = CalendarMath.jdnToHijri(dec17Jdn, 0, HijriCalendarType.UMALQURA)
        val matchedBday = EventsRepository.matchEventOnDate(
            event = gregBday,
            jalali = dec17Jalali,
            hijri = dec17Hijri,
            hijriType = HijriCalendarType.UMALQURA,
            gregorian = GregorianDate(2026, 12, 17)
        )
        assertEquals(26, matchedBday?.ageOrCount)

        // Monthly day 31 clamps to Feb 28 in non-leap 2026 and Apr 30
        val gregMonthly31 = PersonalEvent(
            id = "ev_greg_m31",
            title = "Month End",
            type = EventType.REMINDER,
            calendar = EventCalendar.GREGORIAN,
            month = 1,
            day = 31,
            year = 2026,
            repeat = EventRepeat.MONTHLY
        )
        val feb28 = GregorianDate(2026, 2, 28)
        val feb28Jdn = CalendarMath.gregorianToJdn(2026, 2, 28)
        assertTrue(
            EventsRepository.matchEventOnDate(
                gregMonthly31,
                CalendarMath.jdnToJalali(feb28Jdn),
                CalendarMath.jdnToHijri(feb28Jdn, 0, HijriCalendarType.UMALQURA),
                HijriCalendarType.UMALQURA,
                feb28
            ) != null
        )

        // Leap Feb 29 clamps to Feb 28 in non-leap year 2026 with elapsed year count = 2
        val feb29Event = PersonalEvent(
            id = "ev_greg_leap",
            title = "Leap Day",
            type = EventType.ANNIVERSARY,
            calendar = EventCalendar.GREGORIAN,
            month = 2,
            day = 29,
            year = 2024,
            repeat = EventRepeat.YEARLY
        )
        val matchedLeap = EventsRepository.matchEventOnDate(
            feb29Event,
            CalendarMath.jdnToJalali(feb28Jdn),
            CalendarMath.jdnToHijri(feb28Jdn, 0, HijriCalendarType.UMALQURA),
            HijriCalendarType.UMALQURA,
            feb28
        )
        assertEquals(2, matchedLeap?.ageOrCount)

        // JSON round-trip preserves EventCalendar.GREGORIAN
        val json = EventsRepository.serializeEventsJsonArray(listOf(gregBday))
        val restored = EventsRepository.parseEventsJsonArray(json)
        assertEquals(1, restored.size)
        assertEquals(EventCalendar.GREGORIAN, restored[0].calendar)

        // 3-way JDN conversion round-trip check
        val gTest = GregorianDate(2026, 6, 15)
        val jdnTest = CalendarMath.gregorianToJdn(gTest.year, gTest.month, gTest.day)
        val jTest = CalendarMath.jdnToJalali(jdnTest)
        val hTest = CalendarMath.jdnToHijri(jdnTest, 0, HijriCalendarType.UMALQURA)
        assertEquals(jdnTest, CalendarMath.jalaliToJdn(jTest.year, jTest.month, jTest.day))
        assertEquals(jdnTest, CalendarMath.hijriToJdn(hTest.year, hTest.month, hTest.day, 0, HijriCalendarType.UMALQURA))
    }

    @Test
    fun qiblaCalculatorBearingDistanceSmoothingAndAlignmentWork() {
        val tehranBearing = QiblaCalculator.calculateQiblaBearing(35.6892, 51.3890)
        assertTrue("Tehran Qibla bearing $tehranBearing out of range", tehranBearing in 217.0..220.5)
        val tehranDist = QiblaCalculator.distanceToKaabaKm(35.6892, 51.3890)
        assertTrue("Tehran distance $tehranDist out of expected range", tehranDist in 1900..1990)

        val mashhadBearing = QiblaCalculator.calculateQiblaBearing(36.2605, 59.6168)
        assertTrue(mashhadBearing in 230.0..240.0)
        val isfahanBearing = QiblaCalculator.calculateQiblaBearing(32.6539, 51.6660)
        assertTrue(isfahanBearing in 220.0..232.0)

        assertEquals(10.0, QiblaCalculator.shortestSignedAngleDelta(355.0, 5.0), 0.001)
        assertEquals(-10.0, QiblaCalculator.shortestSignedAngleDelta(5.0, 355.0), 0.001)

        val wrappedSmooth = QiblaCalculator.smoothAzimuth(359.0, 1.0, alpha = 0.5)
        assertTrue("Circular smooth jumped to $wrappedSmooth", wrappedSmooth < 2.0 || wrappedSmooth > 358.0)

        assertTrue(QiblaCalculator.isAligned(217.5, 219.0, 3.0))
        assertFalse(QiblaCalculator.isAligned(210.0, 219.0, 3.0))

        val persianRegex = Regex("[\\u0600-\\u06FF\\u06F0-\\u06F9]")
        val dirEn = QiblaCalculator.cardinalDirection(tehranBearing, AppLanguage.ENGLISH)
        assertFalse(persianRegex.containsMatchIn(dirEn))

        val dirAr = QiblaCalculator.cardinalDirection(tehranBearing, AppLanguage.ARABIC)
        assertTrue(dirAr.isNotBlank())
        assertFalse(Regex("[A-Za-z]").containsMatchIn(dirAr))

        listOf(AppLanguage.PERSIAN, AppLanguage.ARABIC, AppLanguage.ENGLISH).forEach { lang ->
            val s = AppStrings.forLanguage(lang)
            assertTrue(s.navPrayerWeather.isNotBlank())
            assertTrue(s.navTools.isNotBlank())
            assertTrue(s.navNotes.isNotBlank())
            assertTrue(s.compassTitle.isNotBlank())
            assertTrue(s.qiblaGuideTitle.isNotBlank())
            assertTrue(s.hijriCaveat.isNotBlank())
            assertTrue(s.shareTodayCard.isNotBlank())
        }
    }

    @Test
    fun pinnedCountdownsResolveSortRolloverAndFormatAccurately() {
        val fromJdn = CalendarMath.jalaliToJdn(1405, 9, 10)
        val farRecurring = PinnedCountdown(
            id = "cd_far",
            title = "نوروز",
            calType = EventCalendar.JALALI,
            month = 1,
            day = 1,
            year = 1405, // already passed relative to 1405/09/10 -> must roll over to 1406/01/01
            isRecurring = true,
            createdAt = 100L
        )
        val nearSingle = PinnedCountdown(
            id = "cd_near",
            title = "شب یلدا",
            calType = EventCalendar.JALALI,
            month = 9,
            day = 30,
            year = 1405,
            isRecurring = false,
            createdAt = 200L
        )
        val expiredSingle = PinnedCountdown(
            id = "cd_expired",
            title = "رویداد گذشته",
            calType = EventCalendar.JALALI,
            month = 1,
            day = 15,
            year = 1405,
            isRecurring = false,
            createdAt = 50L
        )
        val resolved = CountdownsRepository.resolveAndSort(
            countdowns = listOf(farRecurring, expiredSingle, nearSingle),
            fromJdn = fromJdn,
            hijriOffset = 0,
            hijriType = HijriCalendarType.UMALQURA
        )
        assertEquals(2, resolved.size)
        assertEquals("cd_near", resolved[0].countdown.id)
        assertEquals(20, resolved[0].daysRemaining)
        assertEquals("cd_far", resolved[1].countdown.id)
        assertTrue(resolved[1].targetJdn > fromJdn)
        assertEquals(CalendarMath.jalaliToJdn(1406, 1, 1), resolved[1].targetJdn)
    }

    @Test
    fun backupOverdueThresholdAndConstantsWork() {
        val now = 1_780_000_000_000L
        assertFalse(BackupManager.isBackupOverdue(UserSettings(lastBackupMillis = 0L), now))
        assertFalse(BackupManager.isBackupOverdue(UserSettings(lastBackupMillis = now - 29L * 86_400_000L), now))
        assertTrue(BackupManager.isBackupOverdue(UserSettings(lastBackupMillis = now - 30L * 86_400_000L), now))
        assertEquals("mahnegar", BackupManager.APP_IDENTIFIER)
        assertEquals(1, BackupManager.BACKUP_VERSION)
    }

    @Test
    fun qiblaFlatTiltAndWordingAreAccurate() {
        assertEquals(0.0, QiblaCalculator.tiltDegreesFromRotationMatrixZ(1.0), 0.01)
        assertTrue(QiblaCalculator.isPhoneFlat(0.0))
        assertTrue(QiblaCalculator.isPhoneFlat(35.0))
        assertFalse(QiblaCalculator.isPhoneFlat(35.1))
        val tilt60 = QiblaCalculator.tiltDegreesFromRotationMatrixZ(0.5)
        assertEquals(60.0, tilt60, 0.05)
        assertFalse(QiblaCalculator.isPhoneFlat(tilt60))

        listOf(AppLanguage.PERSIAN, AppLanguage.ARABIC, AppLanguage.ENGLISH).forEach { lang ->
            val s = AppStrings.forLanguage(lang)
            assertEquals(5, s.qiblaGuideSteps.lines().size)
            assertFalse("Infinity symbol must not appear in Qibla guide", s.qiblaGuideSteps.contains('∞'))
            assertFalse("Infinity symbol must not appear in calibration tip", s.qiblaCalibrationTip.contains('∞'))
            assertTrue(s.qiblaPhoneFrontLabel.isNotBlank())
            assertTrue(s.qiblaHoldFlatWarning.isNotBlank())
        }
        assertTrue(AppStrings.PERSIAN.qiblaGuideSteps.contains("۸"))
        assertTrue(AppStrings.ARABIC.qiblaGuideSteps.contains("٨"))
        assertTrue(AppStrings.ENGLISH.qiblaGuideSteps.contains("8"))
        assertEquals("جلوی گوشی", AppStrings.PERSIAN.qiblaPhoneFrontLabel)
    }
}

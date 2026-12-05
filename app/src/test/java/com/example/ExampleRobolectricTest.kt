package com.example

import android.content.Context
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.test.core.app.ApplicationProvider
import com.example.billing.StoreBillingFactory
import com.example.billing.StoreChannel
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.CalendarType
import com.example.calendar.HijriCalendarType
import com.example.calendar.JalaliDate
import com.example.data.BackupManager
import com.example.data.BackupParseResult
import com.example.data.CountdownsRepository
import com.example.data.EventCalendar
import com.example.data.EventType
import com.example.data.EventsRepository
import com.example.data.MahnegarDatabase
import com.example.data.NotesRepository
import com.example.data.OccasionsRepository
import com.example.data.PersonalEvent
import com.example.data.PinCountdownResult
import com.example.data.PinnedCountdown
import com.example.data.SettingsRepository
import com.example.data.UserSettings
import com.example.data.WidgetCornerSize
import com.example.data.WidgetStyle
import com.example.data.WidgetTextScale
import com.example.notifications.PrayerAlarmScheduler
import com.example.notifications.StatusWidgetNotifier
import com.example.prayer.PrayerMethod
import com.example.prayer.PrayerTimeCalculator
import com.example.prayer.QiblaCalculator
import com.example.prayer.TimezoneMode
import com.example.ui.CalendarDayCell
import com.example.ui.DayDetailState
import com.example.ui.components.CardFontChoice
import com.example.ui.components.CardInkChoice
import com.example.ui.components.CardSizeOption
import com.example.ui.components.GreetingCardRenderer
import com.example.ui.components.GreetingCardRequest
import com.example.ui.components.QiblaCompassScreen
import com.example.ui.components.ToolsScreen
import com.example.ui.components.TrueHeadingState
import com.example.ui.theme.BanooRoyalTheme
import com.example.ui.theme.MahnegarThemes
import com.example.weather.WeatherRepository
import com.example.widget.MahnegarWidgetSpec
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import kotlin.math.abs
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `read string from context and verify occasions json loads with english translations`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals(AppConstants.APP_NAME_FA, appName)

        val repo = OccasionsRepository(context)
        val farvardinOccasions = repo.getOccasionsInJalaliMonth(1405, 1, 0, HijriCalendarType.UMALQURA)
        assertTrue(farvardinOccasions.any { it.jalali.day == 1 && it.isHoliday })
        assertTrue(farvardinOccasions.any { it.jalali.day == 13 && it.isHoliday })

        val persianRegex = Regex("[\\u0600-\\u06FF\\u06F0-\\u06F9]")
        farvardinOccasions.flatMap { it.occasions }.forEach { occ ->
            val en = occ.localizedTitle(AppLanguage.ENGLISH)
            assertFalse("Occasion English leaked Persian: $en", persianRegex.containsMatchIn(en))
        }
    }

    @Test
    fun `widget appearance contrast opacity and corners are consistent across styles and presets`() {
        val theme = MahnegarThemes.defaultTheme
        val customSamples = MahnegarWidgetSpec.WIDGET_COLOR_PRESETS + listOf(
            0xFFFFFFFF.toInt(),
            0xFF000000.toInt(),
            0xFFFFFF00.toInt()
        )
        val configs = mutableListOf(
            UserSettings(widgetStyle = WidgetStyle.WHITE),
            UserSettings(widgetStyle = WidgetStyle.DARK),
            UserSettings(widgetStyle = WidgetStyle.APP_THEME)
        )
        customSamples.forEach { c ->
            configs += UserSettings(
                widgetStyle = WidgetStyle.CUSTOM,
                widgetCustomColorArgb = c
            )
        }

        configs.forEach { cfg ->
            val app = MahnegarWidgetSpec.resolveAppearance(cfg, theme)
            listOf(app.textPrimaryInt, app.textMutedInt, app.accentInt, app.holidayInt).forEach { ink ->
                val c1 = ColorUtils.calculateContrast(ink, app.bgStartInt or (0xFF shl 24))
                val c2 = ColorUtils.calculateContrast(ink, app.bgEndInt or (0xFF shl 24))
                assertTrue("Contrast < 4.5 for ${cfg.widgetStyle}: c1=$c1 c2=$c2", minOf(c1, c2) >= 4.5)
            }
        }

        val lowOpacity = MahnegarWidgetSpec.resolveAppearance(
            UserSettings(
                widgetOpacityPercent = 40,
                widgetCornerSize = WidgetCornerSize.SMALL
            ),
            theme
        )
        assertEquals(0.40f, lowOpacity.bgAlpha, 0.001f)
        assertEquals(10f, lowOpacity.cornerRadiusDp, 0.001f)
        assertTrue(lowOpacity.needsTextShadow)
        assertEquals(0xFF, (lowOpacity.textPrimaryInt ushr 24) and 0xFF)

        val highOpacity = MahnegarWidgetSpec.resolveAppearance(
            UserSettings(
                widgetOpacityPercent = 85,
                widgetCornerSize = WidgetCornerSize.MEDIUM
            ),
            theme
        )
        assertEquals(0.85f, highOpacity.bgAlpha, 0.001f)
        assertEquals(18f, highOpacity.cornerRadiusDp, 0.001f)
        assertFalse(highOpacity.needsTextShadow)
    }

    @Test
    fun `widget spec builds snapshot and renders bitmap across styles opacity and corners`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val occasionsRepo = OccasionsRepository(context)
        val eventsRepo = EventsRepository(context)
        val persianRegex = Regex("[\\u0600-\\u06FF\\u06F0-\\u06F9]")

        val variants = listOf(
            UserSettings(widgetStyle = WidgetStyle.WHITE, widgetOpacityPercent = 100, widgetCornerSize = WidgetCornerSize.SMALL),
            UserSettings(widgetStyle = WidgetStyle.DARK, widgetOpacityPercent = 50, widgetCornerSize = WidgetCornerSize.MEDIUM),
            UserSettings(widgetStyle = WidgetStyle.APP_THEME, widgetOpacityPercent = 85, widgetCornerSize = WidgetCornerSize.LARGE),
            UserSettings(
                language = AppLanguage.ARABIC,
                calendarType = CalendarType.HIJRI,
                widgetStyle = WidgetStyle.APP_THEME,
                widgetOpacityPercent = 85,
                widgetCornerSize = WidgetCornerSize.LARGE
            ),
            UserSettings(
                language = AppLanguage.ENGLISH,
                widgetStyle = WidgetStyle.CUSTOM,
                widgetCustomColorArgb = MahnegarWidgetSpec.WIDGET_COLOR_PRESETS[0],
                widgetOpacityPercent = 0,
                widgetCornerSize = WidgetCornerSize.LARGE
            )
        )

        variants.forEach { settings ->
            val snapshot = MahnegarWidgetSpec.buildSnapshot(
                context = context,
                settings = settings,
                occasionsRepo = occasionsRepo,
                eventsRepo = eventsRepo,
                includeSeconds = false
            )
            assertEquals(6, snapshot.slots.size)
            assertEquals(AppConstants.appNameShort(settings.language), snapshot.appName)
            when (settings.language) {
                AppLanguage.ENGLISH -> {
                    assertFalse(persianRegex.containsMatchIn(snapshot.primaryDateFull))
                    assertFalse(persianRegex.containsMatchIn(snapshot.subDateLeft))
                    assertFalse(persianRegex.containsMatchIn(snapshot.subDateRight))
                    assertFalse(persianRegex.containsMatchIn(snapshot.countdownText))
                    snapshot.slots.forEach { slot ->
                        assertFalse(persianRegex.containsMatchIn(slot.shortLabel))
                        assertFalse(persianRegex.containsMatchIn(slot.formattedTime))
                    }
                }
                AppLanguage.ARABIC -> {
                    assertTrue(snapshot.isRtl)
                    assertTrue(snapshot.primaryDateFull.isNotBlank())
                }
                AppLanguage.PERSIAN -> {
                    assertTrue(snapshot.isRtl)
                }
            }

            val bitmap = MahnegarWidgetSpec.renderBitmap(context, snapshot, widthPx = 720)
            assertTrue(bitmap.width == 720 && bitmap.height >= 320)
            bitmap.recycle()
        }
    }

    @Test
    fun `ongoing status notification shows 6-slot compact and 3x2 expanded views for fa ar en`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StatusWidgetNotifier.ensureChannel(context)
        val persianRegex = Regex("[\\u0600-\\u06FF\\u06F0-\\u06F9]")

        val compactSlotLabelIds = intArrayOf(
            R.id.notif_compact_slot_label_0,
            R.id.notif_compact_slot_label_1,
            R.id.notif_compact_slot_label_2,
            R.id.notif_compact_slot_label_3,
            R.id.notif_compact_slot_label_4,
            R.id.notif_compact_slot_label_5
        )
        val compactSlotTimeIds = intArrayOf(
            R.id.notif_compact_slot_time_0,
            R.id.notif_compact_slot_time_1,
            R.id.notif_compact_slot_time_2,
            R.id.notif_compact_slot_time_3,
            R.id.notif_compact_slot_time_4,
            R.id.notif_compact_slot_time_5
        )
        val gridSlotLabelIds = intArrayOf(
            R.id.notif_grid_slot_label_0,
            R.id.notif_grid_slot_label_1,
            R.id.notif_grid_slot_label_2,
            R.id.notif_grid_slot_label_3,
            R.id.notif_grid_slot_label_4,
            R.id.notif_grid_slot_label_5
        )
        val gridSlotTimeIds = intArrayOf(
            R.id.notif_grid_slot_time_0,
            R.id.notif_grid_slot_time_1,
            R.id.notif_grid_slot_time_2,
            R.id.notif_grid_slot_time_3,
            R.id.notif_grid_slot_time_4,
            R.id.notif_grid_slot_time_5
        )

        assertEquals(0, context.resources.getIdentifier("notif_subdates", "id", context.packageName))
        assertEquals(0, context.resources.getIdentifier("notif_next_two", "id", context.packageName))
        assertEquals(0, context.resources.getIdentifier("notif_slots_single_row", "id", context.packageName))

        listOf(AppLanguage.PERSIAN, AppLanguage.ARABIC, AppLanguage.ENGLISH).forEach { lang ->
            val settings = UserSettings(statusNotificationEnabled = true, language = lang)
            val (compact, expanded) = StatusWidgetNotifier.buildOngoingRemoteViewsPair(context, settings)

            if (lang.isRtl) {
                assertEquals(R.layout.mahnegar_status_notification_compact, compact.layoutId)
                assertEquals(R.layout.mahnegar_status_notification, expanded.layoutId)
            } else {
                assertEquals(R.layout.mahnegar_status_notification_compact_en, compact.layoutId)
                assertEquals(R.layout.mahnegar_status_notification_en, expanded.layoutId)
            }

            val compactHost = FrameLayout(context)
            val expandedHost = FrameLayout(context)
            val compactView = compact.apply(context, compactHost)
            val expandedView = expanded.apply(context, expandedHost)
            assertNotNull(compactView)
            assertNotNull(expandedView)

            compactHost.addView(compactView)
            expandedHost.addView(expandedView)
            val wSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
            val hSpec = View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.AT_MOST)
            compactHost.measure(wSpec, hSpec)
            compactHost.layout(0, 0, 1080, compactHost.measuredHeight)
            expandedHost.measure(wSpec, hSpec)
            expandedHost.layout(0, 0, 1080, expandedHost.measuredHeight)
            assertTrue(compactHost.measuredHeight > 0)
            assertTrue(expandedHost.measuredHeight > 0)

            val expectedDir = if (lang.isRtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            assertEquals(expectedDir, compactView.layoutDirection)
            assertEquals(expectedDir, expandedView.layoutDirection)

            listOf(compactView, expandedView).forEach { root ->
                val countdown = root.findViewById<TextView>(R.id.notif_countdown).text.toString()
                val day = root.findViewById<TextView>(R.id.notif_day).text.toString()
                val weekday = root.findViewById<TextView>(R.id.notif_weekday).text.toString()
                val month = root.findViewById<TextView>(R.id.notif_month).text.toString()
                assertTrue(countdown.isNotBlank())
                assertTrue(day.isNotBlank())

                if (lang == AppLanguage.ENGLISH) {
                    assertFalse("Countdown leaked Persian: $countdown", persianRegex.containsMatchIn(countdown))
                    assertFalse("Weekday leaked Persian: $weekday", persianRegex.containsMatchIn(weekday))
                    assertFalse("Month leaked Persian: $month", persianRegex.containsMatchIn(month))
                }
            }

            assertEquals(View.VISIBLE, expandedView.findViewById<View>(R.id.notif_slots_two_rows).visibility)
            for (i in 0..5) {
                val compactLabel = compactView.findViewById<TextView>(compactSlotLabelIds[i]).text.toString()
                val compactTime = compactView.findViewById<TextView>(compactSlotTimeIds[i]).text.toString()
                val label = expandedView.findViewById<TextView>(gridSlotLabelIds[i]).text.toString()
                val time = expandedView.findViewById<TextView>(gridSlotTimeIds[i]).text.toString()
                assertTrue("Compact slot $i label empty", compactLabel.isNotBlank())
                assertTrue("Compact slot $i time empty", compactTime.isNotBlank())
                assertTrue("Grid slot $i label empty", label.isNotBlank())
                assertTrue("Grid slot $i time empty", time.isNotBlank())
                if (lang == AppLanguage.ENGLISH) {
                    assertFalse("Compact slot $i leaked Persian: $compactLabel", persianRegex.containsMatchIn(compactLabel))
                    assertFalse("Slot $i label leaked Persian: $label", persianRegex.containsMatchIn(label))
                    assertFalse("Slot $i time leaked Persian: $time", persianRegex.containsMatchIn(time))
                }
            }
        }
    }

    @Test
    fun `sqlite schema v1 upgrades cleanly to v2 and migrates legacy SharedPreferences`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1) Verify schema v1 -> v2 upgrade path on an in-memory SQLiteDatabase
        val memDb = SQLiteDatabase.create(null)
        MahnegarDatabase.createSchemaV1ForTest(memDb)
        memDb.execSQL("INSERT INTO daily_notes(note_key, jy, jm, jd, content) VALUES ('note:1405-01-01', 1405, 1, 1, 'نوروز')")
        val helper = MahnegarDatabase(context)
        helper.onUpgrade(memDb, 1, MahnegarDatabase.DATABASE_VERSION)
        memDb.rawQuery("PRAGMA table_info(daily_notes)", null).use { c ->
            val cols = mutableListOf<String>()
            while (c.moveToNext()) cols += c.getString(1)
            assertTrue("updated_at missing after v1->v2 upgrade", cols.contains("updated_at"))
        }
        memDb.rawQuery("SELECT content FROM daily_notes WHERE note_key = ?", arrayOf("note:1405-01-01")).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("نوروز", c.getString(0))
        }
        memDb.close()
        helper.close()

        // 2) Verify SharedPreferences -> SQLite automatic migration & bounded JSON import
        val testDb = MahnegarDatabase(context)
        val legacyNotesPrefs = context.getSharedPreferences(MahnegarDatabase.LEGACY_NOTES_PREFS, Context.MODE_PRIVATE)
        legacyNotesPrefs.edit().putString("note:1405-09-26", "یادداشت قدیمی").commit()

        val legacyEventsPrefs = context.getSharedPreferences(MahnegarDatabase.LEGACY_EVENTS_PREFS, Context.MODE_PRIVATE)
        val seedEvents = EventsRepository.serializeEventsJsonArray(
            listOf(PersonalEvent(id = "legacy_1", title = "جشن نمونه", month = 9, day = 26, year = 1405))
        )
        legacyEventsPrefs.edit().putString("events", seedEvents).commit()

        val notesRepo = NotesRepository(context, testDb)
        val eventsRepo = EventsRepository(context, testDb)

        assertEquals("یادداشت قدیمی", notesRepo.getNote(JalaliDate(1405, 9, 26)))
        assertTrue(eventsRepo.eventsFlow.value.any { it.id == "legacy_1" && it.title == "جشن نمونه" })
        // Legacy prefs cleared after migration
        assertTrue(legacyNotesPrefs.all.isEmpty())
        assertTrue(legacyEventsPrefs.all.isEmpty())

        // CRUD & JSON import safety checks
        notesRepo.saveNote(JalaliDate(1405, 10, 1), "شب یلدا\u0000 مبارک")
        assertEquals("شب یلدا مبارک", notesRepo.getNote(JalaliDate(1405, 10, 1)))
        assertEquals(0, notesRepo.importFromJson("{invalid json"))
        testDb.close()
    }

    @Test
    fun `weather cache persistence and store billing channels work offline`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val weatherRepo = WeatherRepository(context)
        val prefs = context.getSharedPreferences("banoo_weather_cache", Context.MODE_PRIVATE)
        val key = weatherRepo.locationKey(35.6892, 51.3890)
        val sampleJson = """
            {"daily":{"time":["2026-12-17"],"weather_code":[0],"temperature_2m_max":[14.0],"temperature_2m_min":[4.0],"precipitation_probability_max":[0]}}
        """.trimIndent()
        val now = System.currentTimeMillis()
        prefs.edit()
            .putString("cached_location_key", key)
            .putString("cached_json", sampleJson)
            .putString("cached_provider", "OPEN_METEO")
            .putLong("cached_timestamp", now)
            .commit()

        val snapshot = weatherRepo.readCached(35.6892, 51.3890)
        assertNotNull(snapshot)
        assertFalse(weatherRepo.isStale(snapshot!!, now + 60_000L))
        assertTrue(weatherRepo.isStale(snapshot, now + 4L * 60L * 60L * 1000L))

        val playClient = StoreBillingFactory.create(context, StoreChannel.GOOGLE_PLAY)
        val bazaarClient = StoreBillingFactory.create(context, StoreChannel.CAFE_BAZAAR)
        val myketClient = StoreBillingFactory.create(context, StoreChannel.MYKET)
        assertEquals(StoreChannel.GOOGLE_PLAY, playClient.channel)
        assertEquals(StoreChannel.CAFE_BAZAAR, bazaarClient.channel)
        assertEquals(StoreChannel.MYKET, myketClient.channel)
        assertEquals("کافه‌بازار", StoreBillingFactory.channelDisplayName(StoreChannel.CAFE_BAZAAR, AppLanguage.PERSIAN))
        assertEquals("Myket", StoreBillingFactory.channelDisplayName(StoreChannel.MYKET, AppLanguage.ENGLISH))
    }

    @Test
    fun `home 5-tab navigation cuj exercises today summary prayer weather tools qibla compass notes and settings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            SettingsRepository(context).completeOnboarding(AppLanguage.PERSIAN, CalendarType.JALALI)
        }

        composeRule.setContent {
            BanooRoyalTheme(
                themeTokens = MahnegarThemes.defaultTheme,
                textScale = 1.0f,
                reduceMotion = true
            ) {
                BanooApp(effectiveReduceMotion = true)
            }
        }
        composeRule.waitForIdle()

        // 1) Tab 1 (Today) + always-visible 5-tab NavigationBar
        composeRule.onNodeWithTag("mahnegar_bottom_nav").assertIsDisplayed()
        composeRule.onNodeWithTag("top_settings_gear").assertIsDisplayed()
        composeRule.onNodeWithTag("home_summary_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("home_prayer_weather_summary").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("home_add_note_event_cta").performScrollTo().assertIsDisplayed()

        // 2) Tap Prayer & Weather summary -> switches to Tab 2; hijri disclaimer hidden under Jalali
        composeRule.onNodeWithTag("home_prayer_weather_summary").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("prayer_weather_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("hijri_sighting_disclaimer").assertDoesNotExist()

        // 3) Tab 3 (Tools) -> Compass & Qibla are separate routes
        composeRule.onNodeWithTag("nav_tools").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tools_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tool_card_compass").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tool_card_qibla").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qibla_guide_card").assertIsDisplayed()
        composeRule.onNodeWithTag("qibla_help_button").assertIsDisplayed()
        composeRule.onNodeWithTag("qibla_guide_dismiss").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        // 4) Tab 4 (Notes) -> no '+' focus button, save note & search
        composeRule.onNodeWithTag("nav_notes").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("notes_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("focus_note_plus_button").assertDoesNotExist()
        composeRule.onNodeWithTag("daily_note_input").performScrollTo().performTextInput("قرار آزمایشی ماه‌نگار")
        composeRule.onNodeWithTag("save_note_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("notes_search_input").performScrollTo().performTextInput("آزمایشی")
        composeRule.waitForIdle()

        // 5) Tab 5 (Settings) -> collapsible Display, text_scale_slider, no toggle_bottom_nav, Privacy Policy
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_bottom_nav").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_display_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("text_scale_slider").performScrollTo().performTouchInput { swipeRight() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_privacy_policy_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("privacy_policy_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("close_privacy_policy_button").performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `sqlite v2 upgrades cleanly to v3 creating pinned_countdowns and preserving existing data`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val memDb = SQLiteDatabase.create(null)
        MahnegarDatabase.createSchemaV2ForTest(memDb)
        memDb.execSQL(
            "INSERT INTO daily_notes(note_key, jy, jm, jd, content, updated_at) " +
                "VALUES ('note:1405-06-15', 1405, 6, 15, 'یادداشت حفظ‌شده', 1000)"
        )
        memDb.execSQL(
            "INSERT INTO personal_events(id, title, type, calendar, month, day, year, repeat_mode) " +
                "VALUES ('ev_keep', 'سالگرد', 'anniversary', 'jalali', 6, 15, 1400, 'yearly')"
        )
        val helper = MahnegarDatabase(context)
        helper.onUpgrade(memDb, 2, 3)

        val tables = mutableListOf<String>()
        memDb.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
            while (c.moveToNext()) tables += c.getString(0)
        }
        assertTrue("pinned_countdowns table missing after v2->v3", tables.contains("pinned_countdowns"))

        memDb.rawQuery("SELECT content FROM daily_notes WHERE note_key = ?", arrayOf("note:1405-06-15")).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("یادداشت حفظ‌شده", c.getString(0))
        }
        memDb.rawQuery("SELECT title FROM personal_events WHERE id = ?", arrayOf("ev_keep")).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("سالگرد", c.getString(0))
        }
        memDb.close()
        helper.close()
    }

    @Test
    fun `countdowns repository enforces max 5 limit and syncs countdown alarms safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MahnegarDatabase(context)
        db.replaceAllUserData(emptyList(), emptyList(), emptyList())
        val repo = CountdownsRepository(context, db)

        for (i in 1..5) {
            val res = repo.addCustomCountdown(
                PinnedCountdown(
                    id = "cd_limit_$i",
                    title = "مناسبت $i",
                    calType = EventCalendar.JALALI,
                    month = 10,
                    day = i,
                    year = 1405
                )
            )
            assertEquals(PinCountdownResult.ADDED, res)
        }
        assertEquals(5, repo.countdownsFlow.value.size)

        val overflow = repo.addCustomCountdown(
            PinnedCountdown(
                id = "cd_limit_6",
                title = "ششم",
                calType = EventCalendar.JALALI,
                month = 11,
                day = 1,
                year = 1405
            )
        )
        assertEquals(PinCountdownResult.LIMIT_REACHED, overflow)
        assertEquals(5, repo.countdownsFlow.value.size)

        repo.removeCountdown("cd_limit_1")
        assertEquals(4, repo.countdownsFlow.value.size)

        val afterRemove = repo.addCustomCountdown(
            PinnedCountdown(
                id = "cd_limit_6",
                title = "ششم مجاز",
                calType = EventCalendar.GREGORIAN,
                month = 12,
                day = 25,
                year = 2026
            )
        )
        assertEquals(PinCountdownResult.ADDED, afterRemove)

        PrayerAlarmScheduler.syncAlarms(
            context = context,
            settings = UserSettings(notificationsEnabled = true),
            personalEvents = emptyList(),
            pinnedCountdowns = repo.countdownsFlow.value
        )
        db.close()
    }

    @Test
    fun `greeting card renderer creates 11 templates and compresses under 400KB JPEG`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(11, GreetingCardRenderer.allTemplates.size)

        val reqPortrait = GreetingCardRequest(
            templateId = "teddy",
            message = "تولدت مبارک دوست عزیز!",
            recipient = "سارا",
            dateLine = "۲۶ آذر ۱۴۰۵",
            eventType = EventType.BIRTHDAY,
            inkChoice = CardInkChoice.INK_WHITE,
            fontChoice = CardFontChoice.ESTEDAD,
            sizeOption = CardSizeOption.PORTRAIT_4_5,
            language = AppLanguage.PERSIAN
        )
        val bmpPortrait = GreetingCardRenderer.renderGreetingCardBitmap(context, reqPortrait, previewScale = 1f)
        assertEquals(1080, bmpPortrait.width)
        assertEquals(1350, bmpPortrait.height)
        val jpegBytes = GreetingCardRenderer.compressUnderLimitJpeg(bmpPortrait)
        assertTrue("JPEG exceeded 400KB: ${jpegBytes.size}", jpegBytes.size <= GreetingCardRenderer.MAX_CARD_BYTES)
        bmpPortrait.recycle()

        val bmpStory = GreetingCardRenderer.renderGreetingCardBitmap(
            context,
            reqPortrait.copy(templateId = "cream", sizeOption = CardSizeOption.STORY_9_16, inkChoice = CardInkChoice.INK_CHARCOAL),
            previewScale = 0.5f
        )
        assertEquals(540, bmpStory.width)
        assertEquals(960, bmpStory.height)
        bmpStory.recycle()

        val todayJdn = CalendarMath.jalaliToJdn(1405, 9, 26)
        val greg = CalendarMath.jdnToGregorian(todayJdn)
        val detail = DayDetailState(
            cell = CalendarDayCell(
                jdn = todayJdn,
                jalali = JalaliDate(1405, 9, 26),
                hijri = CalendarMath.jdnToHijri(todayJdn, 0, HijriCalendarType.UMALQURA),
                gregorian = greg,
                dayOfWeek = CalendarMath.dayOfWeekSaturdayFirst(todayJdn),
                isToday = true,
                isFriday = false,
                isHoliday = false,
                hasOccasions = false,
                hasNote = false,
                occasions = emptyList()
            ),
            prayerTimes = PrayerTimeCalculator.calculate(
                date = greg,
                latitude = 35.6892,
                longitude = 51.3890,
                method = PrayerMethod.TEHRAN,
                timezoneMode = TimezoneMode.AUTO_TEHRAN
            ),
            tomorrowFajrMinutes = 310.0,
            noteText = ""
        )
        val todayBmp = GreetingCardRenderer.renderTodayInfoCardBitmap(context, detail, UserSettings())
        assertEquals(1080, todayBmp.width)
        assertEquals(1350, todayBmp.height)
        todayBmp.recycle()
    }

    @Test
    fun `backup manager verifies sha256 checksums rejects tampering and supports merge vs replace`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MahnegarDatabase(context)
        val settingsRepo = SettingsRepository(context)
        val notesRepo = NotesRepository(context, db)
        val eventsRepo = EventsRepository(context, db)
        val countdownsRepo = CountdownsRepository(context, db)

        val backupJson = BackupManager.buildBackupJson(
            notesMap = mapOf("note:1405-01-01" to "عید نوروز"),
            events = listOf(
                PersonalEvent(
                    id = "bk_ev_1",
                    title = "جلسه سالانه",
                    calendar = EventCalendar.GREGORIAN,
                    month = 5,
                    day = 10,
                    year = 2026
                )
            ),
            countdowns = listOf(
                PinnedCountdown(
                    id = "bk_cd_1",
                    title = "سفر بهاری",
                    calType = EventCalendar.JALALI,
                    month = 2,
                    day = 15,
                    year = 1406
                )
            ),
            settings = UserSettings(selectedThemeId = "emerald", widgetTextScale = WidgetTextScale.EXTRA_LARGE)
        )

        val valid = BackupManager.parseAndVerifyBackup(backupJson)
        assertTrue(valid is BackupParseResult.Valid)
        val payload = (valid as BackupParseResult.Valid).payload
        assertEquals(1, payload.notesCount)
        assertEquals(1, payload.eventsCount)
        assertEquals(1, payload.countdownsCount)

        // Tamper payload -> checksum mismatch
        val tampered = backupJson.replace("عید نوروز", "هک‌شده")
        assertEquals(
            BackupParseResult.Invalid(BackupParseResult.Reason.CHECKSUM_MISMATCH),
            BackupManager.parseAndVerifyBackup(tampered)
        )

        // Wrong app -> wrong app error
        val wrongApp = backupJson.replace("\"app\": \"mahnegar\"", "\"app\": \"other\"")
        assertEquals(
            BackupParseResult.Invalid(BackupParseResult.Reason.WRONG_APP),
            BackupManager.parseAndVerifyBackup(wrongApp)
        )

        // Malformed JSON
        assertEquals(
            BackupParseResult.Invalid(BackupParseResult.Reason.MALFORMED_JSON),
            BackupManager.parseAndVerifyBackup("{bad json")
        )

        // Too large payload
        val giant = " ".repeat(2_100_000)
        assertEquals(
            BackupParseResult.Invalid(BackupParseResult.Reason.TOO_LARGE),
            BackupManager.parseAndVerifyBackup(giant)
        )

        // Merge preserves pre-existing note alongside backed-up note
        db.replaceAllUserData(
            notes = listOf(JalaliDate(1405, 8, 8) to "یادداشت قبلی"),
            events = emptyList(),
            countdowns = emptyList()
        )
        notesRepo.reloadFromDatabase()
        runBlocking {
            BackupManager.applyBackup(payload, merge = true, db, settingsRepo, notesRepo, eventsRepo, countdownsRepo)
        }
        assertEquals("یادداشت قبلی", notesRepo.getNote(JalaliDate(1405, 8, 8)))
        assertEquals("عید نوروز", notesRepo.getNote(JalaliDate(1405, 1, 1)))
        assertEquals(1, eventsRepo.eventsFlow.value.size)

        // Replace wipes pre-existing note and applies backed-up settings
        runBlocking {
            BackupManager.applyBackup(payload, merge = false, db, settingsRepo, notesRepo, eventsRepo, countdownsRepo)
            val updatedSettings = settingsRepo.settingsFlow.first()
            assertEquals("emerald", updatedSettings.selectedThemeId)
            assertEquals(WidgetTextScale.EXTRA_LARGE, updatedSettings.widgetTextScale)
        }
        assertEquals("", notesRepo.getNote(JalaliDate(1405, 8, 8)))
        assertEquals("عید نوروز", notesRepo.getNote(JalaliDate(1405, 1, 1)))
        db.close()
    }

    @Test
    fun `backup canonical ordering produces identical string regardless of key insertion order`() {
        val objA = org.json.JSONObject().apply {
            put("b", 2)
            put("a", "first")
            put("nested", org.json.JSONObject().apply {
                put("z", true)
                put("y", false)
            })
        }
        val objB = org.json.JSONObject().apply {
            put("nested", org.json.JSONObject().apply {
                put("y", false)
                put("z", true)
            })
            put("a", "first")
            put("b", 2)
        }
        assertEquals(BackupManager.canonicalDataString(objA), BackupManager.canonicalDataString(objB))
    }

    @Test
    fun `widget text scale enlarges default typography and notification remains bounded at high fontScale`() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()

        val normalTypo = MahnegarWidgetSpec.resolveTypography(WidgetTextScale.NORMAL)
        val largeTypo = MahnegarWidgetSpec.resolveTypography(WidgetTextScale.LARGE)
        val xlTypo = MahnegarWidgetSpec.resolveTypography(WidgetTextScale.EXTRA_LARGE)

        assertTrue(largeTypo.jalaliTitleSp > normalTypo.jalaliTitleSp * 1.20f)
        assertTrue(largeTypo.slotTimeSp > normalTypo.slotTimeSp * 1.20f)
        assertTrue(xlTypo.slotTimeSp > largeTypo.slotTimeSp)

        val settings = UserSettings(
            statusNotificationEnabled = true,
            widgetTextScale = WidgetTextScale.NORMAL
        )

        listOf(1.0f, 1.3f, 2.0f).forEach { sysFontScale ->
            val bigFontCfg = android.content.res.Configuration(baseContext.resources.configuration).apply {
                screenWidthDp = 411
                fontScale = sysFontScale
            }
            val bigFontCtx = baseContext.createConfigurationContext(bigFontCfg)
            val density = bigFontCtx.resources.displayMetrics.density
            val (compact, expanded) = StatusWidgetNotifier.buildOngoingRemoteViewsPair(bigFontCtx, settings)

            val compactHost = FrameLayout(bigFontCtx)
            val compactView = compact.apply(bigFontCtx, compactHost)
            compactHost.addView(compactView)
            val wSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
            val hSpec = View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.AT_MOST)
            compactHost.measure(wSpec, hSpec)
            compactHost.layout(0, 0, 1080, compactHost.measuredHeight)
            val compactDp = compactHost.measuredHeight / density
            assertTrue("Compact height invalid at fontScale=$sysFontScale: $compactDp", compactDp in 40f..66f)

            val expandedHost = FrameLayout(bigFontCtx)
            val expandedView = expanded.apply(bigFontCtx, expandedHost)
            expandedHost.addView(expandedView)
            expandedHost.measure(wSpec, hSpec)
            expandedHost.layout(0, 0, 1080, expandedHost.measuredHeight)
            val expandedDp = expandedHost.measuredHeight / density
            assertTrue("Expanded height exceeds 256dp at fontScale=$sysFontScale: $expandedDp", expandedDp in 100f..256f)
            assertEquals(View.VISIBLE, expandedView.findViewById<View>(R.id.notif_slots_two_rows).visibility)
        }
    }

    @Test
    fun `qibla guide shows hold illustration 5 steps flat warning and green aligned state`() {
        val qiblaBearing = QiblaCalculator.calculateQiblaBearing(35.6892, 51.3890)
        var headingState by mutableStateOf(
            TrueHeadingState(
                hasCompassSensor = true,
                smoothedHeadingDeg = qiblaBearing,
                declinationDeg = 4.0,
                sensorAccuracy = android.hardware.SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
                tiltFromHorizontalDeg = 45.0
            )
        )
        var guideSeen by mutableStateOf(false)

        composeRule.setContent {
            BanooRoyalTheme(
                themeTokens = MahnegarThemes.defaultTheme,
                textScale = 1.0f,
                reduceMotion = true
            ) {
                QiblaCompassScreen(
                    settings = UserSettings(language = AppLanguage.PERSIAN),
                    hasSeenGuide = guideSeen,
                    onSetGuideSeen = { guideSeen = it },
                    onRequestGps = {},
                    onBack = {},
                    overrideHeadingState = headingState
                )
            }
        }

        // First launch shows guide diagram + 5 steps + checkbox + got-it button; dismiss then inspect dial & flat warning
        composeRule.onNodeWithTag("qibla_guide_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("qibla_guide_diagram").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("qibla_guide_dont_show_checkbox").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("qibla_guide_dismiss").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qibla_phone_front_label").performScrollTo().assertIsDisplayed().assertTextContains("جلوی گوشی")

        // While phone is tilted > 35 deg: orange flat warning shown and NEVER green facing-qibla state
        composeRule.onNodeWithTag("qibla_alignment_status").performScrollTo().assertTextContains("گوشی را افقی (خوابیده روی کف دست) نگه دارید")
        assertFalse(
            composeRule.onNodeWithTag("qibla_alignment_status")
                .fetchSemanticsNode().config.toString().contains("رو به قبله هستید")
        )

        // When phone is held flat and aligned within 3 deg: green Facing Qibla state shown
        composeRule.runOnIdle {
            headingState = headingState.copy(tiltFromHorizontalDeg = 4.0)
        }
        composeRule.onNodeWithTag("qibla_alignment_status").performScrollTo().assertTextContains("رو به قبله هستید ✓")
    }

    @Test
    fun `backup manager stores up to 3 weekly copies in filesDir backups`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        BackupManager.autoBackupDir(context).listFiles()?.forEach { it.delete() }

        val settings = UserSettings(autoWeeklyBackupEnabled = true)
        val base = 1_780_000_000_000L
        repeat(4) { idx ->
            val created = BackupManager.maybeRunWeeklyAutoBackup(
                context = context,
                settings = settings,
                notesMap = mapOf("note:1405-01-0${idx + 1}" to "یادداشت $idx"),
                events = emptyList(),
                countdowns = emptyList(),
                nowMillis = base + idx * 8L * 86_400_000L
            )
            assertNotNull(created)
        }

        val entries = BackupManager.listAutoBackups(context)
        assertEquals("Should retain strictly last 3 auto-backup copies", 3, entries.size)
        assertEquals("backups", entries.first().file.parentFile?.name)
        assertTrue(entries[0].timestampMillis >= entries[1].timestampMillis)
        assertTrue(entries[1].timestampMillis >= entries[2].timestampMillis)
        val parsed = BackupManager.parseAndVerifyBackup(BackupManager.readAutoBackupText(entries[0].file)!!)
        assertTrue(parsed is BackupParseResult.Valid)
    }

    @Test
    fun `tools screen renders 7 equal square cards across widths and large fontScale`() {
        var containerWidthDp by mutableStateOf(360)
        var sysFontScale by mutableStateOf(1.0f)

        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2.0f, fontScale = sysFontScale)) {
                BanooRoyalTheme(
                    themeTokens = MahnegarThemes.defaultTheme,
                    textScale = 1.0f,
                    reduceMotion = true
                ) {
                    Box(modifier = androidx.compose.ui.Modifier.width(containerWidthDp.dp)) {
                        ToolsScreen(
                            settings = UserSettings(language = AppLanguage.PERSIAN),
                            todayJdn = CalendarMath.todayJdn(),
                            bottomBarPadding = 0.dp,
                            onOpenConverter = {},
                            onOpenQibla = {},
                            onOpenCompass = {},
                            onOpenOccasions = {},
                            onOpenCardMaker = {},
                            onShareTodayImage = {},
                            onOpenWidgetPreview = {}
                        )
                    }
                }
            }
        }

        val tags = listOf(
            "tool_card_converter",
            "tool_card_qibla",
            "tool_card_compass",
            "tool_card_occasions",
            "tool_card_card_maker",
            "tool_card_share_today",
            "tool_card_widget"
        )

        listOf(360 to 1.0f, 390 to 1.0f, 412 to 1.0f, 360 to 1.6f).forEach { (w, fs) ->
            composeRule.runOnIdle {
                containerWidthDp = w
                sysFontScale = fs
            }
            composeRule.waitForIdle()
            val boundsList = tags.map { tag ->
                composeRule.onNodeWithTag("tools_screen").performScrollToNode(
                    androidx.compose.ui.test.hasTestTag(tag)
                )
                composeRule.waitForIdle()
                composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
            }
            val firstW = boundsList[0].width
            val firstH = boundsList[0].height
            assertTrue("Width must be positive at ($w, $fs)", firstW > 100f)
            assertTrue("Height must be positive at ($w, $fs)", firstH > 100f)
            boundsList.forEachIndexed { idx, rect ->
                assertTrue("Card $idx width mismatch at ($w, $fs): ${rect.width} vs $firstW", abs(rect.width - firstW) <= 2f)
                assertTrue("Card $idx height mismatch at ($w, $fs): ${rect.height} vs $firstH", abs(rect.height - firstH) <= 2f)
            }
        }
    }

    @Test
    fun `manifest permission audit keeps strictly the four original permissions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        val allowed = setOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.POST_NOTIFICATIONS"
        )
        assertTrue(
            "Unexpected permissions found: ${perms - allowed}",
            perms.all { it in allowed || it.startsWith("${context.packageName}.") }
        )
        assertFalse(perms.contains("android.permission.VIBRATE"))
        assertFalse(perms.contains("android.permission.ACCESS_FINE_LOCATION"))
        assertFalse(perms.contains("android.permission.WRITE_EXTERNAL_STORAGE"))
        assertFalse(perms.contains("android.permission.READ_MEDIA_IMAGES"))
    }
}

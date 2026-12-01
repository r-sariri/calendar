package com.example

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.test.core.app.ApplicationProvider
import com.example.calendar.AppLanguage
import com.example.calendar.HijriCalendarType
import com.example.data.EventsRepository
import com.example.data.OccasionsRepository
import com.example.data.UserSettings
import com.example.data.WidgetCornerSize
import com.example.data.WidgetStyle
import com.example.notifications.StatusWidgetNotifier
import com.example.ui.theme.MahnegarThemes
import com.example.widget.MahnegarWidgetSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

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
            if (settings.language == AppLanguage.ENGLISH) {
                assertEquals(AppConstants.APP_NAME_EN, snapshot.appName)
                assertFalse(persianRegex.containsMatchIn(snapshot.jalaliFull))
                assertFalse(persianRegex.containsMatchIn(snapshot.hijriText))
                assertFalse(persianRegex.containsMatchIn(snapshot.gregorianText))
                assertFalse(persianRegex.containsMatchIn(snapshot.countdownText))
                snapshot.slots.forEach { slot ->
                    assertFalse(persianRegex.containsMatchIn(slot.shortLabel))
                    assertFalse(persianRegex.containsMatchIn(slot.formattedTime))
                }
            } else {
                assertEquals(AppConstants.APP_NAME_FA, snapshot.appName)
            }

            val bitmap = MahnegarWidgetSpec.renderBitmap(context, snapshot, widthPx = 720)
            assertTrue(bitmap.width == 720 && bitmap.height >= 320)
            bitmap.recycle()
        }
    }

    @Test
    fun `ongoing status notification shows all 6 prayer slots in collapsed and expanded views for fa and en`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StatusWidgetNotifier.ensureChannel(context)
        val persianRegex = Regex("[\\u0600-\\u06FF\\u06F0-\\u06F9]")

        val slotLabelIds = intArrayOf(
            R.id.notif_slot_label_0,
            R.id.notif_slot_label_1,
            R.id.notif_slot_label_2,
            R.id.notif_slot_label_3,
            R.id.notif_slot_label_4,
            R.id.notif_slot_label_5
        )
        val slotTimeIds = intArrayOf(
            R.id.notif_slot_time_0,
            R.id.notif_slot_time_1,
            R.id.notif_slot_time_2,
            R.id.notif_slot_time_3,
            R.id.notif_slot_time_4,
            R.id.notif_slot_time_5
        )

        listOf(AppLanguage.PERSIAN, AppLanguage.ENGLISH).forEach { lang ->
            val settings = UserSettings(statusNotificationEnabled = true, language = lang)
            val (compact, expanded) = StatusWidgetNotifier.buildOngoingRemoteViewsPair(context, settings)

            if (lang == AppLanguage.PERSIAN) {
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
            val hSpec = View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.AT_MOST)
            compactHost.measure(wSpec, hSpec)
            compactHost.layout(0, 0, 1080, compactHost.measuredHeight)
            expandedHost.measure(wSpec, hSpec)
            expandedHost.layout(0, 0, 1080, expandedHost.measuredHeight)

            val expectedDir = if (lang == AppLanguage.PERSIAN) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            assertEquals(expectedDir, compactView.layoutDirection)
            assertEquals(expectedDir, expandedView.layoutDirection)

            listOf(compactView, expandedView).forEach { root ->
                val countdown = root.findViewById<TextView>(R.id.notif_countdown).text.toString()
                val subdates = root.findViewById<TextView>(R.id.notif_subdates).text.toString()
                val day = root.findViewById<TextView>(R.id.notif_day).text.toString()
                val weekday = root.findViewById<TextView>(R.id.notif_weekday).text.toString()
                val month = root.findViewById<TextView>(R.id.notif_month).text.toString()
                assertTrue(countdown.isNotBlank())
                assertTrue(subdates.isNotBlank())
                assertTrue(day.isNotBlank())

                if (lang == AppLanguage.ENGLISH) {
                    assertFalse("Countdown leaked Persian: $countdown", persianRegex.containsMatchIn(countdown))
                    assertFalse("Subdates leaked Persian: $subdates", persianRegex.containsMatchIn(subdates))
                    assertFalse("Weekday leaked Persian: $weekday", persianRegex.containsMatchIn(weekday))
                    assertFalse("Month leaked Persian: $month", persianRegex.containsMatchIn(month))
                }

                for (i in 0..5) {
                    val label = root.findViewById<TextView>(slotLabelIds[i]).text.toString()
                    val time = root.findViewById<TextView>(slotTimeIds[i]).text.toString()
                    assertTrue("Slot $i label empty", label.isNotBlank())
                    assertTrue("Slot $i time empty", time.isNotBlank())
                    if (lang == AppLanguage.ENGLISH) {
                        assertFalse("Slot $i label leaked Persian: $label", persianRegex.containsMatchIn(label))
                        assertFalse("Slot $i time leaked Persian: $time", persianRegex.containsMatchIn(time))
                    }
                }
            }
        }
    }
}

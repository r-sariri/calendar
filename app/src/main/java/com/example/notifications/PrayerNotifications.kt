package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.example.AppConstants
import com.example.MainActivity
import com.example.R
import com.example.calendar.AppLanguage
import com.example.calendar.CalendarMath
import com.example.calendar.HijriCalendarType
import com.example.data.EventsRepository
import com.example.data.PersonalEvent
import com.example.data.SettingsRepository
import com.example.data.UserSettings
import com.example.prayer.DailyPrayerTimes
import com.example.prayer.PrayerSlot
import com.example.prayer.PrayerTimeCalculator
import com.example.ui.theme.MahnegarThemeTokens
import com.example.ui.theme.MahnegarThemes
import com.example.widget.MahnegarWidgetProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Calendar

data class NotificationDiagnosticStatus(
    val osNotificationsEnabled: Boolean,
    val hasPostPermission: Boolean,
    val statusChannelBlocked: Boolean,
    val alarmChannelBlocked: Boolean,
    val isOngoingEnabledInSettings: Boolean
) {
    val canPostNotifications: Boolean
        get() = osNotificationsEnabled && hasPostPermission

    val statusWidgetHealthy: Boolean
        get() = canPostNotifications && !statusChannelBlocked && isOngoingEnabledInSettings
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: AppConstants.APP_NAME_FA
        val body = intent.getStringExtra(EXTRA_BODY) ?: "زمان اذان فرا رسید"
        val id = intent.getIntExtra(EXTRA_ID, 1001)
        val accentColor = intent.getIntExtra(EXTRA_COLOR, MahnegarThemes.defaultTheme.widgetAccentHex)

        PrayerAlarmScheduler.ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, PrayerAlarmScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mahnegar)
            .setColor(accentColor)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (hasPostNotificationPermission(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            nm.notify(id, notification)
        }
    }

    companion object {
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_ID = "extra_id"
        const val EXTRA_COLOR = "extra_color"
    }
}

class StatusWidgetUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        Thread {
            try {
                val settings = runBlocking { SettingsRepository(context).settingsFlow.first() }
                StatusWidgetNotifier.updateOngoingNotification(context, settings)
                MahnegarWidgetProvider.refreshAll(context)
            } finally {
                pendingResult.finish()
            }
        }.start()
    }
}

fun hasPostNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
    ) == PackageManager.PERMISSION_GRANTED
}

object PrayerAlarmScheduler {
    const val CHANNEL_ID = "banoo_prayer_times"
    private val notifiedSlots = listOf(
        PrayerSlot.FAJR,
        PrayerSlot.DHUHR,
        PrayerSlot.MAGHRIB
    )

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.prayer_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.prayer_channel_desc)
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun syncAlarms(
        context: Context,
        settings: UserSettings,
        personalEvents: List<PersonalEvent> = emptyList()
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        notifiedSlots.forEachIndexed { idx, _ ->
            val cancelIntent = Intent(context, PrayerAlarmReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                2000 + idx,
                cancelIntent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
            }
        }

        for (req in 5000..5200) {
            val cancelIntent = Intent(context, PrayerAlarmReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                req,
                cancelIntent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
            }
        }

        if (!settings.notificationsEnabled) return
        ensureChannel(context)

        val themeAccent = MahnegarThemes.byId(settings.selectedThemeId).widgetAccentHex
        val (lat, lon) = settings.activeCoordinates()
        val g = CalendarMath.todayGregorian()
        val times = PrayerTimeCalculator.calculate(g, lat, lon, settings.prayerMethod, settings.timezoneMode)
        val now = Calendar.getInstance()

        notifiedSlots.forEachIndexed { idx, slot ->
            val mins = times.minutesFor(slot)
            val h = (mins / 60).toInt()
            val m = (mins % 60).toInt()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, m)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now.timeInMillis) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }

            val label = PrayerTimeCalculator.slotLabel(slot, settings.language)
            val formattedTime = PrayerTimeCalculator.formatTime24h(mins, settings.digitStyle)
            val title = if (settings.language == AppLanguage.PERSIAN) {
                "${AppConstants.APP_NAME_FA} • $label"
            } else {
                "${AppConstants.APP_NAME_EN} • $label"
            }
            val body = if (settings.language == AppLanguage.PERSIAN) {
                "زمان $label ($formattedTime) فرا رسید"
            } else {
                "$label time ($formattedTime) has arrived"
            }

            val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                putExtra(PrayerAlarmReceiver.EXTRA_TITLE, title)
                putExtra(PrayerAlarmReceiver.EXTRA_BODY, body)
                putExtra(PrayerAlarmReceiver.EXTRA_ID, 2000 + idx)
                putExtra(PrayerAlarmReceiver.EXTRA_COLOR, themeAccent)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                2000 + idx,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.timeInMillis, pending)
        }

        val todayJdn = CalendarMath.todayJdn()
        var nextReqCode = 5000
        personalEvents.forEach { ev ->
            val timeStr = ev.time ?: return@forEach
            if (nextReqCode > 5190) return@forEach
            val parts = timeStr.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: return@forEach
            val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: return@forEach

            val occJdn = EventsRepository.findNextOccurrenceJdn(
                event = ev,
                fromJdn = todayJdn,
                hijriOffset = AppConstants.HIJRI_OFFSET,
                hijriType = HijriCalendarType.UMALQURA
            )
            val occGreg = CalendarMath.jdnToGregorian(occJdn)
            val dayCal = Calendar.getInstance().apply {
                set(occGreg.year, occGreg.month - 1, occGreg.day, hour, minute, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (dayCal.timeInMillis > now.timeInMillis) {
                val req = nextReqCode++
                val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                    putExtra(PrayerAlarmReceiver.EXTRA_TITLE, "${ev.type.emoji} ${ev.title}")
                    putExtra(
                        PrayerAlarmReceiver.EXTRA_BODY,
                        if (settings.language == AppLanguage.PERSIAN) {
                            "یادآوری رویداد امروز (${CalendarMath.formatDigits(timeStr, settings.digitStyle)})"
                        } else {
                            "Event reminder today ($timeStr)"
                        }
                    )
                    putExtra(PrayerAlarmReceiver.EXTRA_ID, req)
                    putExtra(PrayerAlarmReceiver.EXTRA_COLOR, themeAccent)
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    req,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, dayCal.timeInMillis, pi)
            }

            if (ev.remindDayBefore) {
                val beforeCal = (dayCal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, -1)
                }
                if (beforeCal.timeInMillis > now.timeInMillis) {
                    val req = nextReqCode++
                    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                        putExtra(PrayerAlarmReceiver.EXTRA_TITLE, "${ev.type.emoji} ${ev.title}")
                        putExtra(
                            PrayerAlarmReceiver.EXTRA_BODY,
                            if (settings.language == AppLanguage.PERSIAN) {
                                "یادآوری: فردا روز این رویداد است"
                            } else {
                                "Reminder: tomorrow is this event"
                            }
                        )
                        putExtra(PrayerAlarmReceiver.EXTRA_ID, req)
                        putExtra(PrayerAlarmReceiver.EXTRA_COLOR, themeAccent)
                    }
                    val pi = PendingIntent.getBroadcast(
                        context,
                        req,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, beforeCal.timeInMillis, pi)
                }
            }
        }
    }
}

object StatusWidgetNotifier {
    const val CHANNEL_ID = "mahnegar_status_widget"
    private const val NOTIFICATION_ID = 7701
    private const val REFRESH_ALARM_REQ = 7702

    fun inspectStatus(context: Context, settings: UserSettings): NotificationDiagnosticStatus {
        val osEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val hasPerm = hasPostNotificationPermission(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val statusBlocked = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ensureChannel(context)
            nm.getNotificationChannel(CHANNEL_ID)?.importance == NotificationManager.IMPORTANCE_NONE
        } else {
            false
        }
        val alarmBlocked = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PrayerAlarmScheduler.ensureChannel(context)
            nm.getNotificationChannel(PrayerAlarmScheduler.CHANNEL_ID)?.importance == NotificationManager.IMPORTANCE_NONE
        } else {
            false
        }
        return NotificationDiagnosticStatus(
            osNotificationsEnabled = osEnabled,
            hasPostPermission = hasPerm,
            statusChannelBlocked = statusBlocked,
            alarmChannelBlocked = alarmBlocked,
            isOngoingEnabledInSettings = settings.statusNotificationEnabled
        )
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.status_widget_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.status_widget_channel_desc)
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private data class DailySummaryPayload(
        val title: String,
        val weekdayLabel: String,
        val dayNumberLabel: String,
        val monthLabel: String,
        val countdownSummary: String,
        val subDatesLine: String,
        val prayerTimes: DailyPrayerTimes,
        val nextSlot: PrayerSlot,
        val secondsUntilMidnight: Long
    )

    private fun buildDailyPayload(settings: UserSettings): DailySummaryPayload {
        val todayJdn = CalendarMath.todayJdn()
        val jalali = CalendarMath.jdnToJalali(todayJdn)
        val greg = CalendarMath.jdnToGregorian(todayJdn)
        val hijri = CalendarMath.jdnToHijri(todayJdn, AppConstants.HIJRI_OFFSET, HijriCalendarType.UMALQURA)
        val (lat, lon) = settings.activeCoordinates()
        val times = PrayerTimeCalculator.calculate(greg, lat, lon, settings.prayerMethod, settings.timezoneMode)

        val nextGreg = CalendarMath.jdnToGregorian(todayJdn + 1)
        val tomorrowTimes = PrayerTimeCalculator.calculate(nextGreg, lat, lon, settings.prayerMethod, settings.timezoneMode)
        val cal = Calendar.getInstance()
        val nowSec = cal.get(Calendar.HOUR_OF_DAY) * 3600 + cal.get(Calendar.MINUTE) * 60 + cal.get(Calendar.SECOND)
        val secondsUntilMidnight = (86400L - nowSec + 2L).coerceAtLeast(30L)
        val nextCountdown = PrayerTimeCalculator.nextPrayerWithSeconds(
            todayTimes = times,
            tomorrowFajrMinutes = tomorrowTimes.fajrMinutes,
            nowSecondsOfDay = nowSec,
            digitStyle = settings.digitStyle
        )

        val dow = CalendarMath.dayOfWeekSaturdayFirst(todayJdn)
        val isRtl = settings.language == AppLanguage.PERSIAN
        val weekdayLabel = if (isRtl) CalendarMath.weekdaysFaFull[dow] else CalendarMath.weekdaysEnShort[dow]
        val dayNumberLabel = CalendarMath.formatInt(jalali.day, settings.digitStyle)
        val monthLabel = if (isRtl) {
            CalendarMath.jalaliMonthsFa[jalali.month - 1]
        } else {
            CalendarMath.jalaliMonthsEn[jalali.month - 1]
        }

        val title = CalendarMath.formatFullJalali(jalali, todayJdn, settings.digitStyle, settings.language)
        val hijriText = CalendarMath.formatHijriNumeric(hijri, settings.digitStyle)
        val gregText = CalendarMath.formatDigits(CalendarMath.formatGregorianNumeric(greg), settings.digitStyle)
        val secondLine = if (isRtl) {
            "\u2066$hijriText\u2069 · \u2066$gregText\u2069"
        } else {
            "$hijriText · $gregText"
        }

        val remainingMins = ((nextCountdown.secondsUntil + 59L) / 60L).coerceAtLeast(1L)
        val remH = CalendarMath.formatDigits("%02d".format(remainingMins / 60L), settings.digitStyle)
        val remM = CalendarMath.formatDigits("%02d".format(remainingMins % 60L), settings.digitStyle)
        val nextLabel = PrayerTimeCalculator.slotLabel(nextCountdown.slot, settings.language)
        val countdownSummary = if (isRtl) {
            "$remH:$remM تا $nextLabel"
        } else {
            "$remH:$remM until $nextLabel"
        }

        return DailySummaryPayload(
            title = title,
            weekdayLabel = weekdayLabel,
            dayNumberLabel = dayNumberLabel,
            monthLabel = monthLabel,
            countdownSummary = countdownSummary,
            subDatesLine = secondLine,
            prayerTimes = times,
            nextSlot = nextCountdown.slot,
            secondsUntilMidnight = secondsUntilMidnight
        )
    }

    internal fun buildOngoingRemoteViewsPair(
        context: Context,
        settings: UserSettings
    ): Pair<RemoteViews, RemoteViews> {
        val payload = buildDailyPayload(settings)
        val theme = MahnegarThemes.byId(settings.selectedThemeId)
        return createOngoingRemoteViews(context, settings, payload, theme)
    }

    private fun createOngoingRemoteViews(
        context: Context,
        settings: UserSettings,
        payload: DailySummaryPayload,
        theme: MahnegarThemeTokens
    ): Pair<RemoteViews, RemoteViews> {
        val isNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val isRtl = settings.language == AppLanguage.PERSIAN

        val primaryColor = if (isNight) 0xFFF8FAFC.toInt() else theme.widgetTextHex
        val mutedColor = if (isNight) 0xFFCBD5E1.toInt() else theme.widgetMutedHex
        val dividerColor = if (isNight) 0x2EFFFFFF else ColorUtils.setAlphaComponent(theme.widgetBorderHex, 0x66)
        val accentHex = theme.widgetAccentHex
        val tileColor = ensureWhiteContrastTileColor(accentHex)
        val slotHighlightTextColor = if (isNight) {
            ColorUtils.blendARGB(accentHex, Color.WHITE, 0.44f)
        } else {
            ensureLightSurfaceAccentContrast(accentHex)
        }
        val slotHighlightBgColor = if (isNight) {
            ColorUtils.setAlphaComponent(accentHex, 0x48)
        } else {
            ColorUtils.setAlphaComponent(accentHex, 0x24)
        }

        val tileBitmap = createRoundedRectBitmap(widthPx = 144, heightPx = 144, radiusPx = 30f, fillColor = tileColor)
        val slotHighlightBitmap = createRoundedRectBitmap(widthPx = 120, heightPx = 88, radiusPx = 20f, fillColor = slotHighlightBgColor)

        val orderedSlots = listOf(
            PrayerSlot.FAJR,
            PrayerSlot.SUNRISE,
            PrayerSlot.DHUHR,
            PrayerSlot.SUNSET,
            PrayerSlot.MAGHRIB,
            PrayerSlot.MIDNIGHT
        )
        val slotBgIds = intArrayOf(
            R.id.notif_slot_bg_0,
            R.id.notif_slot_bg_1,
            R.id.notif_slot_bg_2,
            R.id.notif_slot_bg_3,
            R.id.notif_slot_bg_4,
            R.id.notif_slot_bg_5
        )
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

        fun populateCommon(views: RemoteViews) {
            views.setImageViewBitmap(R.id.notif_date_tile_bg, tileBitmap)
            views.setTextViewText(R.id.notif_weekday, payload.weekdayLabel)
            views.setTextViewText(R.id.notif_day, payload.dayNumberLabel)
            views.setTextViewText(R.id.notif_month, payload.monthLabel)
            views.setTextViewText(R.id.notif_countdown, payload.countdownSummary)
            views.setTextColor(R.id.notif_countdown, primaryColor)
            views.setTextViewText(R.id.notif_subdates, payload.subDatesLine)
            views.setTextColor(R.id.notif_subdates, mutedColor)

            orderedSlots.forEachIndexed { idx, slot ->
                val isNext = slot == payload.nextSlot
                val label = PrayerTimeCalculator.slotShortLabel(slot, settings.language)
                val formattedTime = PrayerTimeCalculator.formatTime24h(
                    payload.prayerTimes.minutesFor(slot),
                    settings.digitStyle
                )
                views.setTextViewText(slotLabelIds[idx], label)
                views.setTextViewText(slotTimeIds[idx], formattedTime)
                views.setTextColor(slotLabelIds[idx], if (isNext) slotHighlightTextColor else mutedColor)
                views.setTextColor(slotTimeIds[idx], if (isNext) slotHighlightTextColor else primaryColor)
                views.setImageViewBitmap(slotBgIds[idx], if (isNext) slotHighlightBitmap else null)
            }
        }

        val compactLayoutId = if (isRtl) {
            R.layout.mahnegar_status_notification_compact
        } else {
            R.layout.mahnegar_status_notification_compact_en
        }
        val expandedLayoutId = if (isRtl) {
            R.layout.mahnegar_status_notification
        } else {
            R.layout.mahnegar_status_notification_en
        }

        val compact = RemoteViews(context.packageName, compactLayoutId).apply {
            populateCommon(this)
        }
        val expanded = RemoteViews(context.packageName, expandedLayoutId).apply {
            populateCommon(this)
            setInt(R.id.notif_divider, "setBackgroundColor", dividerColor)
        }

        return compact to expanded
    }

    private fun createRoundedRectBitmap(
        widthPx: Int,
        heightPx: Int,
        radiusPx: Float,
        fillColor: Int
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()), radiusPx, radiusPx, paint)
        return bmp
    }

    private fun ensureWhiteContrastTileColor(baseAccent: Int): Int {
        var candidate = baseAccent or (0xFF shl 24)
        repeat(8) {
            if (ColorUtils.calculateContrast(Color.WHITE, candidate) >= 4.6) {
                return candidate
            }
            candidate = ColorUtils.blendARGB(candidate, 0xFF102A24.toInt(), 0.25f)
        }
        return 0xFF1B7F5C.toInt()
    }

    private fun ensureLightSurfaceAccentContrast(baseAccent: Int): Int {
        var candidate = baseAccent or (0xFF shl 24)
        val approxLightBg = 0xFFF5F6F8.toInt()
        repeat(8) {
            if (ColorUtils.calculateContrast(candidate, approxLightBg) >= 4.5) {
                return candidate
            }
            candidate = ColorUtils.blendARGB(candidate, Color.BLACK, 0.20f)
        }
        return candidate
    }

    fun updateOngoingNotification(
        context: Context,
        settings: UserSettings
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val cancelIntent = Intent(context, StatusWidgetUpdateReceiver::class.java)
        val existingPi = PendingIntent.getBroadcast(
            context,
            REFRESH_ALARM_REQ,
            cancelIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existingPi != null) {
            alarmManager.cancel(existingPi)
        }

        val osEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!settings.statusNotificationEnabled || !hasPostNotificationPermission(context) || !osEnabled) {
            nm.cancel(NOTIFICATION_ID)
            return
        }

        ensureChannel(context)
        val payload = buildDailyPayload(settings)
        val theme = MahnegarThemes.byId(settings.selectedThemeId)
        val (compactViews, expandedViews) = createOngoingRemoteViews(context, settings, payload, theme)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mahnegar)
            .setColor(theme.widgetAccentHex)
            .setContentTitle(payload.title)
            .setContentText(payload.countdownSummary)
            .setCustomContentView(compactViews)
            .setCustomBigContentView(expandedViews)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(contentPending)
            .build()

        nm.notify(NOTIFICATION_ID, notification)

        // Sync ongoing notification at every minute boundary so countdown stays up to date
        val calNow = Calendar.getInstance()
        val waitSec = minOf(
            (60 - calNow.get(Calendar.SECOND)) + 1L,
            payload.secondsUntilMidnight
        ).coerceIn(15L, 62L)
        val nextTriggerMillis = System.currentTimeMillis() + waitSec * 1000L
        val refreshPi = PendingIntent.getBroadcast(
            context,
            REFRESH_ALARM_REQ,
            Intent(context, StatusWidgetUpdateReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTriggerMillis, refreshPi)
    }
}

package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.EventsRepository
import com.example.data.OccasionsRepository
import com.example.data.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MahnegarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    companion object {
        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, MahnegarWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                updateWidgets(context, mgr, ids)
            }
        }

        private fun updateWidgets(
            context: Context,
            mgr: AppWidgetManager,
            ids: IntArray
        ) {
            val settings = runBlocking { SettingsRepository(context).settingsFlow.first() }
            val occasionsRepo = OccasionsRepository(context)
            val eventsRepo = EventsRepository(context)
            val snapshot = MahnegarWidgetSpec.buildSnapshot(
                context = context,
                settings = settings,
                occasionsRepo = occasionsRepo,
                eventsRepo = eventsRepo,
                includeSeconds = false
            )
            val bitmap = MahnegarWidgetSpec.renderBitmap(
                context = context,
                snapshot = snapshot,
                widthPx = 920
            )

            val clickPending = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            ids.forEach { appWidgetId ->
                val views = RemoteViews(context.packageName, R.layout.mahnegar_widget).apply {
                    setImageViewBitmap(R.id.widget_bitmap_view, bitmap)
                    setOnClickPendingIntent(R.id.widget_root, clickPending)
                }
                mgr.updateAppWidget(appWidgetId, views)
            }
        }
    }
}

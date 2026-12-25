package com.getmoddevice.glassvaultlauncher.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.getmoddevice.glassvaultlauncher.MainActivity
import com.getmoddevice.glassvaultlauncher.R

class GlassVaultWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id -> updateWidget(context, appWidgetManager, id) }
    }

    companion object {
        fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_glassvault_quick)
            views.setOnClickPendingIntent(R.id.widget_btn_home, tabIntent(context, appWidgetId, "home", 1))
            views.setOnClickPendingIntent(R.id.widget_btn_vault, tabIntent(context, appWidgetId, "vault", 2))
            views.setOnClickPendingIntent(R.id.widget_btn_control, tabIntent(context, appWidgetId, "control", 3))
            views.setOnClickPendingIntent(R.id.widget_btn_studio, tabIntent(context, appWidgetId, "studio", 4))
            views.setOnClickPendingIntent(R.id.widget_root, tabIntent(context, appWidgetId, "home", 5))
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun tabIntent(context: Context, widgetId: Int, tab: String, req: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra("open_tab", tab)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            return PendingIntent.getActivity(context, widgetId * 10 + req, intent, flags)
        }
    }
}

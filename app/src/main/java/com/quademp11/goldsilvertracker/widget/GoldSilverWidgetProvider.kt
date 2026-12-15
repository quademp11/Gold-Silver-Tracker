package com.quademp11.goldsilvertracker.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.quademp11.goldsilvertracker.MainActivity
import com.quademp11.goldsilvertracker.R

class GoldSilverWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        Thread {
            try {
                for (id in appWidgetIds) {
                    updateWidget(context, appWidgetManager, id)
                }
            } finally {
                pending.finish()
            }
        }.start()
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: android.os.Bundle) {
        val pending = goAsync()
        Thread {
            try {
                updateWidget(context, appWidgetManager, appWidgetId)
            } finally {
                pending.finish()
            }
        }.start()
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, GoldSilverWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val pending = (context.applicationContext as? android.app.Application)?.let { null }
            Thread {
                for (id in ids) {
                    updateWidget(context, manager, id)
                }
            }.start()
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val data = WidgetDataProvider.load(context)
            val views = RemoteViews(context.packageName, R.layout.widget_layout)
            views.setTextViewText(R.id.widget_gold_pkr, data.goldPkr)
            views.setTextViewText(R.id.widget_silver_pkr, data.silverPkr)
            views.setTextViewText(R.id.widget_gold_usd, data.goldUsd)
            views.setTextViewText(R.id.widget_silver_usd, data.silverUsd)
            views.setTextViewText(R.id.widget_portfolio, data.portfolioValue)
            views.setTextViewText(R.id.widget_pl, data.unrealizedPl)
            views.setTextViewText(R.id.widget_updated, data.lastUpdated)
            views.setTextViewText(R.id.widget_stale, if (data.stale) "Stale" else "")

            val clickIntent = Intent(context, MainActivity::class.java)
            val clickPending = PendingIntent.getActivity(context, 0, clickIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_root, clickPending)

            val refreshIntent = Intent(context, GoldSilverWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(id))
            }
            val refreshPending = PendingIntent.getBroadcast(context, id, refreshIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_refresh, refreshPending)

            manager.updateAppWidget(id, views)
        }
    }
}
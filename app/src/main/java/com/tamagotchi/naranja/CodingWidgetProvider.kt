package com.tamagotchi.naranja

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews

class CodingWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateCoding(context, appWidgetManager, id)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            WidgetPrefs.deleteAllForWidget(context, id)
        }
    }

    companion object {
        fun updateCoding(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_coding)
            val mascot = WidgetPrefs.getMascot(context, appWidgetId, MascotType.CLAUDE)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)

            WidgetRenderHelper.attachFlipper(
                context, views, R.id.mascot_slot,
                FlipperResolver.coding(mascot),
                speed.intervalMs
            )

            views.setTextViewText(R.id.coding_label, mascot.codingTitle)
            views.setTextColor(R.id.coding_label, mascot.accentColor())

            val pi = WidgetRenderHelper.createAppPendingIntent(
                context, appWidgetId, 1,
                WidgetPrefs.getTargetPackage(context, appWidgetId),
                mascot
            )
            views.setOnClickPendingIntent(R.id.widget_root, pi)
            manager.updateAppWidget(appWidgetId, views)
        }
    }
}

package com.tamagotchi.naranja

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews

class DockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateDock(context, appWidgetManager, id)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            WidgetPrefs.deleteAllForWidget(context, id)
        }
    }

    companion object {
        fun updateDock(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_dock)
            val skin = WidgetPrefs.getSkin(context, appWidgetId)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)

            val slots = listOf(
                Triple(MascotType.CLAUDE,  R.id.slot_claude,  R.id.zone_claude),
                Triple(MascotType.CHATGPT, R.id.slot_chatgpt, R.id.zone_chatgpt),
                Triple(MascotType.GEMINI,  R.id.slot_gemini,  R.id.zone_gemini)
            )
            val offsets = if (skin == SkinType.LOGO) listOf(0, 3, 5) else listOf(0, 7, 13)

            slots.forEachIndexed { idx, (mascot, slotId, zoneId) ->
                WidgetRenderHelper.attachFlipper(
                    context, views, slotId,
                    FlipperResolver.standard(mascot, skin),
                    speed.intervalMs,
                    offsets[idx]
                )
                val pi = WidgetRenderHelper.createAppPendingIntent(
                    context, appWidgetId, idx + 1,
                    WidgetPrefs.getMascotTargetPackage(context, appWidgetId, mascot),
                    mascot
                )
                views.setOnClickPendingIntent(zoneId, pi)
            }

            manager.updateAppWidget(appWidgetId, views)
        }
    }
}

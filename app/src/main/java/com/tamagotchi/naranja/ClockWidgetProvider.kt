package com.tamagotchi.naranja

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews

class ClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateClock(context, appWidgetManager, id)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            WidgetPrefs.deleteAllForWidget(context, id)
        }
    }

    companion object {
        fun updateClock(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_clock)
            val mascot = WidgetPrefs.getMascot(context, appWidgetId, MascotType.CLAUDE)
            val skin = WidgetPrefs.getSkin(context, appWidgetId)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)
            val mode = WidgetPrefs.getBehavior(context, appWidgetId)

            val (flipperLayout, ms) = when (mode) {
                BehaviorMode.SLEEP -> Pair(FlipperResolver.sleep(mascot), maxOf(speed.intervalMs, 260))
                BehaviorMode.DAY_NIGHT -> {
                    if (WidgetRenderHelper.isNightTime()) {
                        Pair(FlipperResolver.sleep(mascot), maxOf(speed.intervalMs, 260))
                    } else {
                        Pair(FlipperResolver.standard(mascot, skin), speed.intervalMs)
                    }
                }
                BehaviorMode.CODING -> Pair(FlipperResolver.coding(mascot), speed.intervalMs)
                BehaviorMode.NORMAL -> Pair(FlipperResolver.standard(mascot, skin), speed.intervalMs)
            }

            WidgetRenderHelper.attachFlipper(context, views, R.id.mascot_slot, flipperLayout, ms)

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

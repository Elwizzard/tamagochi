package com.tamagotchi.naranja

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class RotatorWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateRotator(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_SWAP) {
            val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                WidgetPrefs.nextRotatorIndex(context, id)
                updateRotator(context, AppWidgetManager.getInstance(context), id)
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            WidgetPrefs.deleteAllForWidget(context, id)
        }
    }

    companion object {
        const val ACTION_SWAP = "com.tamagotchi.naranja.ACTION_SWAP_MASCOT"

        fun updateRotator(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_rotator)
            val idx = WidgetPrefs.getRotatorIndex(context, appWidgetId)
            val mascot = MascotType.byIndex(idx)
            val skin = WidgetPrefs.getSkin(context, appWidgetId)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)

            WidgetRenderHelper.attachFlipper(
                context, views, R.id.mascot_slot,
                FlipperResolver.standard(mascot, skin),
                speed.intervalMs
            )

            views.setTextViewText(R.id.rotator_label, mascot.displayName)
            views.setTextColor(R.id.rotator_label, mascot.accentColor())
            val dots = when (idx % 3) {
                0 -> "● ○ ○"
                1 -> "○ ● ○"
                else -> "○ ○ ●"
            }
            views.setTextViewText(R.id.rotator_dots, dots)

            // Tap mascot -> opens active mascot's assigned app
            val launchPi = WidgetRenderHelper.createAppPendingIntent(
                context, appWidgetId, 1,
                WidgetPrefs.getMascotTargetPackage(context, appWidgetId, mascot),
                mascot
            )
            views.setOnClickPendingIntent(R.id.rotator_launch_zone, launchPi)

            // Tap corner button -> rotate to next AI
            val swapIntent = Intent(context, RotatorWidgetProvider::class.java).apply {
                action = ACTION_SWAP
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val swapPi = PendingIntent.getBroadcast(
                context,
                appWidgetId * 20 + 2,
                swapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_swap_mascot, swapPi)

            manager.updateAppWidget(appWidgetId, views)
        }
    }
}

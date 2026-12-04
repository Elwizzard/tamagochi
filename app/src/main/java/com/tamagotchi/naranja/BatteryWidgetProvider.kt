package com.tamagotchi.naranja

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.BatteryManager
import android.widget.RemoteViews

class BatteryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateBattery(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                updateBattery(context, AppWidgetManager.getInstance(context), id)
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            WidgetPrefs.deleteAllForWidget(context, id)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.tamagotchi.naranja.ACTION_REFRESH_BATTERY"

        fun updateBattery(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_battery)
            val mascot = WidgetPrefs.getMascot(context, appWidgetId, MascotType.CLAUDE)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)

            val batIntent = context.applicationContext.registerReceiver(
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )
            val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 80
            val status = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

            val flipperLayout: Int
            val bgRes: Int
            val textColor: Int
            val statusText: String

            when {
                isCharging -> {
                    flipperLayout = FlipperResolver.batteryCharging(mascot)
                    bgRes = R.drawable.bg_bat_chg
                    textColor = Color.parseColor("#FACC15")
                    statusText = "⚡ $pct% · Cargando"
                }
                pct <= 20 -> {
                    flipperLayout = FlipperResolver.batteryLow(mascot)
                    bgRes = R.drawable.bg_bat_low
                    textColor = Color.parseColor("#FF5C7A")
                    statusText = "💧 $pct% · Baja"
                }
                else -> {
                    flipperLayout = FlipperResolver.standard(mascot, SkinType.STICKER)
                    bgRes = R.drawable.bg_bat_happy
                    textColor = Color.parseColor("#2ED573")
                    statusText = "♥ $pct% · Feliz"
                }
            }

            views.setInt(R.id.battery_card_bg, "setBackgroundResource", bgRes)
            views.setTextViewText(R.id.battery_percent_text, statusText)
            views.setTextColor(R.id.battery_percent_text, textColor)

            WidgetRenderHelper.attachFlipper(context, views, R.id.mascot_slot, flipperLayout, speed.intervalMs)

            // Tap mascot -> open assigned app
            val launchPi = WidgetRenderHelper.createAppPendingIntent(
                context, appWidgetId, 1,
                WidgetPrefs.getTargetPackage(context, appWidgetId),
                mascot
            )
            views.setOnClickPendingIntent(R.id.mascot_slot, launchPi)

            // Tap battery pill -> instant refresh
            val refreshIntent = Intent(context, BatteryWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val refreshPi = PendingIntent.getBroadcast(
                context,
                appWidgetId * 20 + 2,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.battery_refresh_pill, refreshPi)

            manager.updateAppWidget(appWidgetId, views)
        }
    }
}

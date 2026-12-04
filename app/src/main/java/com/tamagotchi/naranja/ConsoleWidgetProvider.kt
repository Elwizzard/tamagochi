package com.tamagotchi.naranja

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews

class ConsoleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            WidgetPrefs.setCelebrating(context, id, false)
            updateConsole(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return

        when (intent.action) {
            ACTION_PET -> {
                WidgetPrefs.recordPet(context, id)
                updateConsole(context, AppWidgetManager.getInstance(context), id)
                scheduleCalmDown(context, id)
            }
            ACTION_CALM -> {
                WidgetPrefs.setCelebrating(context, id, false)
                updateConsole(context, AppWidgetManager.getInstance(context), id)
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            WidgetPrefs.deleteAllForWidget(context, id)
        }
    }

    companion object {
        const val ACTION_PET = "com.tamagotchi.naranja.ACTION_PET_CONSOLE"
        const val ACTION_CALM = "com.tamagotchi.naranja.ACTION_CALM_CONSOLE"

        fun updateConsole(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val mascot = WidgetPrefs.getMascot(context, appWidgetId, MascotType.GEMINI)
            val shell = WidgetPrefs.getShell(context, appWidgetId)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)
            val celebrating = WidgetPrefs.isCelebrating(context, appWidgetId)

            val containerLayout = if (shell == ConsoleShell.LCD) {
                R.layout.widget_console_lcd
            } else {
                R.layout.widget_console_oled
            }
            val views = RemoteViews(context.packageName, containerLayout)

            val streak = WidgetPrefs.getStreak(context, appWidgetId)
            val hearts = WidgetPrefs.getHearts(context, appWidgetId)
            val heartsStr = buildString {
                for (i in 1..3) {
                    append(if (i <= hearts) "♥" else "♡")
                    if (i < 3) append(" ")
                }
            }

            views.setTextViewText(R.id.console_streak_text, "RACHA: ${streak}d")
            views.setTextViewText(R.id.console_hearts_text, heartsStr)

            val flipperLayout = if (shell == ConsoleShell.LCD) {
                if (celebrating) FlipperResolver.consoleLcdPet(mascot) else FlipperResolver.consoleLcdIdle(mascot)
            } else {
                if (celebrating) FlipperResolver.consoleOledPet(mascot) else FlipperResolver.standard(mascot, SkinType.STICKER)
            }
            val ms = if (celebrating) minOf(speed.intervalMs, 140) else speed.intervalMs
            WidgetRenderHelper.attachFlipper(context, views, R.id.mascot_slot, flipperLayout, ms)

            if (celebrating) {
                views.setTextViewText(R.id.btn_console_pet, "♥ ¡Feliz!")
                views.setInt(R.id.btn_console_pet, "setBackgroundResource", R.drawable.bg_console_pet_active)
            } else {
                views.setTextViewText(R.id.btn_console_pet, "♥ Mimar")
                val idleBtnBg = if (shell == ConsoleShell.LCD) R.drawable.bg_console_lcd_btn else R.drawable.bg_console_oled_btn
                views.setInt(R.id.btn_console_pet, "setBackgroundResource", idleBtnBg)
            }

            // Button 1: Mimar
            val petIntent = Intent(context, ConsoleWidgetProvider::class.java).apply {
                action = ACTION_PET
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val petPi = PendingIntent.getBroadcast(
                context,
                appWidgetId * 20 + 1,
                petIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_console_pet, petPi)

            // Button 2: Abrir app
            val openPi = WidgetRenderHelper.createAppPendingIntent(
                context, appWidgetId, 2,
                WidgetPrefs.getTargetPackage(context, appWidgetId),
                mascot
            )
            views.setOnClickPendingIntent(R.id.btn_console_open, openPi)

            manager.updateAppWidget(appWidgetId, views)
        }

        private fun scheduleCalmDown(context: Context, appWidgetId: Int) {
            try {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
                val calmIntent = Intent(context, ConsoleWidgetProvider::class.java).apply {
                    action = ACTION_CALM
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                val calmPi = PendingIntent.getBroadcast(
                    context,
                    appWidgetId * 20 + 3,
                    calmIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.set(
                    AlarmManager.ELAPSED_REALTIME,
                    SystemClock.elapsedRealtime() + 10_000L,
                    calmPi
                )
            } catch (_: Exception) {
                // Non-critical if system defers alarm
            }
        }
    }
}

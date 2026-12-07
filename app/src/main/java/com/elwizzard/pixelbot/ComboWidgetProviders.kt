package com.elwizzard.pixelbot

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.BatteryManager
import android.widget.RemoteViews

// --- DOCK 3 EN 1 (4x1) ---
class DockWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateDock(context, appWidgetManager, id)
    }
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) WidgetPrefs.deleteAllForWidget(context, id)
    }
    companion object {
        fun updateDock(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_dock)
            val skin = WidgetPrefs.getSkin(context, appWidgetId)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)
            WidgetRenderHelper.applySceneBackground(views, WidgetPrefs.getScene(context, appWidgetId))

            val slots = listOf(
                Triple(MascotType.CLAUDE,  R.id.slot_claude,  R.id.zone_claude),
                Triple(MascotType.CHATGPT, R.id.slot_chatgpt, R.id.zone_chatgpt),
                Triple(MascotType.GEMINI,  R.id.slot_gemini,  R.id.zone_gemini)
            )
            val offsets = if (skin == SkinType.LOGO) listOf(0, 2, 4) else listOf(0, 5, 10)
            slots.forEachIndexed { idx, (mascot, slotId, zoneId) ->
                WidgetRenderHelper.attachStaticFlipper(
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

// --- RELOJ CON MASCOTA (4x2) ---
class ClockWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateClock(context, appWidgetManager, id)
    }
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) WidgetPrefs.deleteAllForWidget(context, id)
    }
    companion object {
        fun updateClock(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_clock)
            val mascot = WidgetPrefs.getMascot(context, appWidgetId, MascotType.CLAUDE)
            val skin = WidgetPrefs.getSkin(context, appWidgetId)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)
            val mode = WidgetPrefs.getBehavior(context, appWidgetId)
            WidgetRenderHelper.applySceneBackground(views, WidgetPrefs.getScene(context, appWidgetId))

            when (mode) {
                BehaviorMode.SLEEP -> WidgetRenderHelper.attachStaticFlipper(
                    context, views, R.id.mascot_slot, FlipperResolver.sleep(mascot), maxOf(speed.intervalMs, 260)
                )
                BehaviorMode.DAY_NIGHT -> {
                    if (WidgetRenderHelper.isNightTime()) {
                        WidgetRenderHelper.attachStaticFlipper(
                            context, views, R.id.mascot_slot, FlipperResolver.sleep(mascot), maxOf(speed.intervalMs, 260)
                        )
                    } else {
                        WidgetRenderHelper.attachSmartMascotFlipper(context, views, R.id.mascot_slot, mascot, skin, speed.intervalMs)
                    }
                }
                BehaviorMode.CODING -> WidgetRenderHelper.attachStaticFlipper(
                    context, views, R.id.mascot_slot, FlipperResolver.coding(mascot), speed.intervalMs
                )
                BehaviorMode.NORMAL -> WidgetRenderHelper.attachSmartMascotFlipper(
                    context, views, R.id.mascot_slot, mascot, skin, speed.intervalMs
                )
            }
            val pi = WidgetRenderHelper.createAppPendingIntent(
                context, appWidgetId, 1, WidgetPrefs.getTargetPackage(context, appWidgetId), mascot
            )
            views.setOnClickPendingIntent(R.id.widget_root, pi)
            manager.updateAppWidget(appWidgetId, views)
        }
    }
}

// --- ROTATIVO (2x2) ---
class RotatorWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateRotator(context, appWidgetManager, id)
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
        for (id in appWidgetIds) WidgetPrefs.deleteAllForWidget(context, id)
    }
    companion object {
        const val ACTION_SWAP = "com.elwizzard.pixelbot.ACTION_SWAP_MASCOT"
        fun updateRotator(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_rotator)
            val idx = WidgetPrefs.getRotatorIndex(context, appWidgetId)
            val mascot = MascotType.coreThree(idx)
            val skin = WidgetPrefs.getSkin(context, appWidgetId)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)

            WidgetRenderHelper.attachSmartMascotFlipper(context, views, R.id.mascot_slot, mascot, skin, speed.intervalMs)
            views.setTextViewText(R.id.rotator_label, mascot.displayName)
            views.setTextColor(R.id.rotator_label, mascot.accentColor())
            views.setTextViewText(R.id.rotator_dots, when (idx % 3) { 0 -> "● ○ ○"; 1 -> "○ ● ○"; else -> "○ ○ ●" })

            val launchPi = WidgetRenderHelper.createAppPendingIntent(
                context, appWidgetId, 1, WidgetPrefs.getMascotTargetPackage(context, appWidgetId, mascot), mascot
            )
            views.setOnClickPendingIntent(R.id.rotator_launch_zone, launchPi)

            val swapIntent = Intent(context, RotatorWidgetProvider::class.java).apply {
                action = ACTION_SWAP
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val swapPi = PendingIntent.getBroadcast(
                context, appWidgetId * 30 + 2, swapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_swap_mascot, swapPi)
            manager.updateAppWidget(appWidgetId, views)
        }
    }
}

// --- BATERÍA (2x2) ---
class BatteryWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateBattery(context, appWidgetManager, id)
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
        for (id in appWidgetIds) WidgetPrefs.deleteAllForWidget(context, id)
    }
    companion object {
        const val ACTION_REFRESH = "com.elwizzard.pixelbot.ACTION_REFRESH_BATTERY"
        fun updateBattery(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_battery)
            val mascot = WidgetPrefs.getMascot(context, appWidgetId, MascotType.CLAUDE)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)

            val batIntent = context.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 80
            val status = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

            val bgRes: Int
            val textColor: Int
            val statusText: String
            when {
                isCharging -> {
                    bgRes = R.drawable.bg_bat_chg
                    textColor = Color.parseColor("#FACC15")
                    statusText = "⚡ $pct% · Cargando"
                    WidgetRenderHelper.attachStaticFlipper(context, views, R.id.mascot_slot, FlipperResolver.batteryCharging(mascot), speed.intervalMs)
                }
                pct <= 20 -> {
                    bgRes = R.drawable.bg_bat_low
                    textColor = Color.parseColor("#FF5C7A")
                    statusText = "💧 $pct% · Baja"
                    WidgetRenderHelper.attachStaticFlipper(context, views, R.id.mascot_slot, FlipperResolver.batteryLow(mascot), speed.intervalMs)
                }
                else -> {
                    bgRes = R.drawable.bg_bat_happy
                    textColor = Color.parseColor("#2ED573")
                    statusText = "♥ $pct% · Feliz"
                    WidgetRenderHelper.attachSmartMascotFlipper(context, views, R.id.mascot_slot, mascot, SkinType.STICKER, speed.intervalMs)
                }
            }

            views.setInt(R.id.battery_card_bg, "setBackgroundResource", bgRes)
            views.setTextViewText(R.id.battery_percent_text, statusText)
            views.setTextColor(R.id.battery_percent_text, textColor)

            views.setOnClickPendingIntent(
                R.id.mascot_slot,
                WidgetRenderHelper.createAppPendingIntent(context, appWidgetId, 1, WidgetPrefs.getTargetPackage(context, appWidgetId), mascot)
            )
            val refreshIntent = Intent(context, BatteryWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            views.setOnClickPendingIntent(
                R.id.battery_refresh_pill,
                PendingIntent.getBroadcast(context, appWidgetId * 30 + 2, refreshIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            manager.updateAppWidget(appWidgetId, views)
        }
    }
}

// --- MODO CHAMBA / CODING (4x2) ---
class CodingWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateCoding(context, appWidgetManager, id)
    }
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) WidgetPrefs.deleteAllForWidget(context, id)
    }
    companion object {
        fun updateCoding(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_coding)
            val mascot = WidgetPrefs.getMascot(context, appWidgetId, MascotType.CLAUDE)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)
            WidgetRenderHelper.applySceneBackground(views, WidgetPrefs.getScene(context, appWidgetId))
            WidgetRenderHelper.attachStaticFlipper(context, views, R.id.mascot_slot, FlipperResolver.coding(mascot), speed.intervalMs)
            views.setTextViewText(R.id.coding_label, mascot.codingTitle)
            views.setTextColor(R.id.coding_label, mascot.accentColor())
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetRenderHelper.createAppPendingIntent(context, appWidgetId, 1, WidgetPrefs.getTargetPackage(context, appWidgetId), mascot)
            )
            manager.updateAppWidget(appWidgetId, views)
        }
    }
}

// --- ATAJOS RÁPIDOS (4x1) ---
class ShortcutsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateShortcuts(context, appWidgetManager, id)
    }
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) WidgetPrefs.deleteAllForWidget(context, id)
    }
    companion object {
        fun updateShortcuts(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_shortcuts)
            val mascot = WidgetPrefs.getMascot(context, appWidgetId, MascotType.CLAUDE)
            val skin = WidgetPrefs.getSkin(context, appWidgetId)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)
            WidgetRenderHelper.attachSmartMascotFlipper(context, views, R.id.mascot_slot, mascot, skin, speed.intervalMs)
            views.setTextViewText(R.id.btn_shortcut_voice, "🎙 Voz")

            val primaryPkg = WidgetPrefs.getTargetPackage(context, appWidgetId)
            val chatPi = WidgetRenderHelper.createAppPendingIntent(context, appWidgetId, 1, primaryPkg, mascot)
            views.setOnClickPendingIntent(R.id.mascot_slot, chatPi)
            views.setOnClickPendingIntent(R.id.btn_shortcut_chat, chatPi)
            views.setOnClickPendingIntent(
                R.id.btn_shortcut_voice,
                WidgetRenderHelper.createVoicePendingIntent(context, appWidgetId, 2, WidgetPrefs.getVoicePackage(context, appWidgetId), primaryPkg, mascot)
            )
            val webUrl = WidgetPrefs.getWebUrl(context, appWidgetId)?.takeIf { it.isNotBlank() } ?: mascot.defaultWebUrl
            views.setOnClickPendingIntent(R.id.btn_shortcut_web, WidgetRenderHelper.createUrlPendingIntent(context, appWidgetId, 3, webUrl))
            manager.updateAppWidget(appWidgetId, views)
        }
    }
}

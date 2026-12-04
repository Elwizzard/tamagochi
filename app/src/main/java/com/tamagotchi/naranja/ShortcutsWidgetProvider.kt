package com.tamagotchi.naranja

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews

class ShortcutsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateShortcuts(context, appWidgetManager, id)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            WidgetPrefs.deleteAllForWidget(context, id)
        }
    }

    companion object {
        fun updateShortcuts(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_shortcuts)
            val mascot = WidgetPrefs.getMascot(context, appWidgetId, MascotType.CLAUDE)
            val skin = WidgetPrefs.getSkin(context, appWidgetId)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)

            WidgetRenderHelper.attachFlipper(
                context, views, R.id.mascot_slot,
                FlipperResolver.standard(mascot, skin),
                speed.intervalMs
            )

            views.setTextViewText(
                R.id.btn_shortcut_voice,
                if (mascot == MascotType.GEMINI) "🎙 Live" else "🎙 Voz"
            )

            val primaryPkg = WidgetPrefs.getTargetPackage(context, appWidgetId)
            val chatPi = WidgetRenderHelper.createAppPendingIntent(
                context, appWidgetId, 1, primaryPkg, mascot
            )
            views.setOnClickPendingIntent(R.id.mascot_slot, chatPi)
            views.setOnClickPendingIntent(R.id.btn_shortcut_chat, chatPi)

            val voicePi = WidgetRenderHelper.createVoicePendingIntent(
                context, appWidgetId, 2,
                WidgetPrefs.getVoicePackage(context, appWidgetId),
                primaryPkg,
                mascot
            )
            views.setOnClickPendingIntent(R.id.btn_shortcut_voice, voicePi)

            val webUrl = WidgetPrefs.getWebUrl(context, appWidgetId)
                ?.takeIf { it.isNotBlank() }
                ?: mascot.defaultWebUrl
            val webPi = WidgetRenderHelper.createUrlPendingIntent(context, appWidgetId, 3, webUrl)
            views.setOnClickPendingIntent(R.id.btn_shortcut_web, webPi)

            manager.updateAppWidget(appWidgetId, views)
        }
    }
}

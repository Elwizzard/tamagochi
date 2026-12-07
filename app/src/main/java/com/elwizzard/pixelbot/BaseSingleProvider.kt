package com.elwizzard.pixelbot

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews

abstract class BaseSingleProvider : AppWidgetProvider() {

    abstract val mascot: MascotType

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateSingle(context, appWidgetManager, id, mascot)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) WidgetPrefs.deleteAllForWidget(context, id)
    }

    companion object {
        fun updateSingle(context: Context, manager: AppWidgetManager, appWidgetId: Int, mascot: MascotType) {
            val views = RemoteViews(context.packageName, R.layout.widget_single)
            val skin = WidgetPrefs.getSkin(context, appWidgetId)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)
            val mode = WidgetPrefs.getBehavior(context, appWidgetId)
            val scene = WidgetPrefs.getScene(context, appWidgetId)

            WidgetRenderHelper.applySceneBackground(views, scene)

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

class TamagotchiWidgetProvider : BaseSingleProvider() {
    override val mascot: MascotType = MascotType.CLAUDE
}

class ChatGptWidgetProvider : BaseSingleProvider() {
    override val mascot: MascotType = MascotType.CHATGPT
}

class GeminiWidgetProvider : BaseSingleProvider() {
    override val mascot: MascotType = MascotType.GEMINI
}

class ExtraAiWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateExtra(context, appWidgetManager, id)
    }
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) WidgetPrefs.deleteAllForWidget(context, id)
    }
    companion object {
        fun updateExtra(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val mascot = WidgetPrefs.getMascot(context, appWidgetId, MascotType.DEEPSEEK)
            BaseSingleProvider.updateSingle(context, manager, appWidgetId, mascot)
        }
    }
}

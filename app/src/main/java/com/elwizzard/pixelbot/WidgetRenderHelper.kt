package com.elwizzard.pixelbot

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar

object WidgetRenderHelper {

    fun isNightTime(): Boolean {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return hour >= 22 || hour < 7
    }

    fun applySceneBackground(views: RemoteViews, scene: SceneType) {
        if (scene != SceneType.NONE && scene.bgResId != 0) {
            views.setViewVisibility(R.id.scene_bg_image, View.VISIBLE)
            views.setImageViewResource(R.id.scene_bg_image, scene.bgResId)
        } else {
            views.setViewVisibility(R.id.scene_bg_image, View.GONE)
        }
    }

    fun attachStaticFlipper(
        context: Context,
        parent: RemoteViews,
        slotViewId: Int,
        flipperLayoutId: Int,
        intervalMs: Int,
        startChildOffset: Int = 0
    ) {
        parent.removeAllViews(slotViewId)
        val flipper = RemoteViews(context.packageName, flipperLayoutId)
        flipper.setInt(R.id.tamagotchi_flipper, "setFlipInterval", intervalMs)
        if (startChildOffset > 0) {
            flipper.setInt(R.id.tamagotchi_flipper, "setDisplayedChild", startChildOffset)
        }
        parent.addView(slotViewId, flipper)
    }

    fun attachDynamicFlipper(
        context: Context,
        parent: RemoteViews,
        slotViewId: Int,
        frames: List<Bitmap>,
        intervalMs: Int
    ) {
        parent.removeAllViews(slotViewId)
        val flipper = RemoteViews(context.packageName, R.layout.flipper_dynamic_6)
        flipper.setInt(R.id.tamagotchi_flipper, "setFlipInterval", intervalMs)
        val frameIds = intArrayOf(
            R.id.dyn_frame_0, R.id.dyn_frame_1, R.id.dyn_frame_2,
            R.id.dyn_frame_3, R.id.dyn_frame_4, R.id.dyn_frame_5
        )
        for (i in frameIds.indices) {
            val bmp = frames[i % frames.size]
            flipper.setImageViewBitmap(frameIds[i], bmp)
        }
        parent.addView(slotViewId, flipper)
    }

    /**
     * Smart mascot flipper: uses fast static XML when normal/unequipped, and automatically
     * switches to Dynamic 6-frame compositor when Accessories, Evolution, or Custom Pet are active!
     */
    fun attachSmartMascotFlipper(
        context: Context,
        parent: RemoteViews,
        slotViewId: Int,
        mascot: MascotType,
        skin: SkinType,
        intervalMs: Int,
        allowWardrobe: Boolean = true,
        startChildOffset: Int = 0
    ) {
        val evo = if (allowWardrobe) WidgetPrefs.getGlobalEvolution(context) else EvolutionStage.NORMAL
        val acc = if (allowWardrobe) WidgetPrefs.getGlobalAccessory(context) else AccessoryType.NONE

        if (evo == EvolutionStage.EGG) {
            attachStaticFlipper(context, parent, slotViewId, R.layout.flipper_evo_egg, maxOf(intervalMs, 240))
            return
        }

        val needsDynamic = (mascot == MascotType.CUSTOM && WidgetPrefs.hasCustomPet(context)) ||
            (allowWardrobe && (evo != EvolutionStage.NORMAL || acc != AccessoryType.NONE) && skin != SkinType.LOGO)

        if (needsDynamic) {
            val frames = SpriteComposer.buildDynamicFrames(context, mascot, skin, evo, acc)
            attachDynamicFlipper(context, parent, slotViewId, frames, maxOf(intervalMs, 140))
        } else {
            attachStaticFlipper(
                context, parent, slotViewId,
                FlipperResolver.standard(mascot, skin),
                intervalMs,
                startChildOffset
            )
        }
    }

    fun findDefaultAppForMascot(context: Context, mascot: MascotType): Pair<String, String>? {
        val pm = context.packageManager
        for (pkg in mascot.candidatePackages) {
            val launch = pm.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                val label = try {
                    val ai = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(ai).toString()
                } catch (_: Exception) {
                    mascot.displayName
                }
                return Pair(pkg, label)
            }
        }
        return null
    }

    fun createAppPendingIntent(
        context: Context,
        appWidgetId: Int,
        requestOffset: Int,
        targetPackage: String?,
        fallbackMascot: MascotType? = null
    ): PendingIntent {
        val resolvedPkg = targetPackage?.takeIf { it.isNotBlank() }
            ?: fallbackMascot?.let { findDefaultAppForMascot(context, it)?.first }

        val intent: Intent = if (!resolvedPkg.isNullOrBlank()) {
            context.packageManager.getLaunchIntentForPackage(resolvedPkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            } ?: createConfigIntent(context, appWidgetId)
        } else {
            createConfigIntent(context, appWidgetId)
        }

        return PendingIntent.getActivity(
            context,
            appWidgetId * 30 + requestOffset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun createUrlPendingIntent(context: Context, appWidgetId: Int, requestOffset: Int, rawUrl: String): PendingIntent {
        val cleanUrl = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) rawUrl else "https://$rawUrl"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return PendingIntent.getActivity(
            context,
            appWidgetId * 30 + requestOffset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun createVoicePendingIntent(
        context: Context,
        appWidgetId: Int,
        requestOffset: Int,
        voicePkg: String?,
        fallbackPkg: String?,
        mascot: MascotType
    ): PendingIntent {
        val pm = context.packageManager
        val chosenPkg = voicePkg?.takeIf { it.isNotBlank() }
        val intent: Intent = if (chosenPkg != null) {
            pm.getLaunchIntentForPackage(chosenPkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            } ?: createConfigIntent(context, appWidgetId)
        } else if (mascot == MascotType.GEMINI) {
            val voiceIntent = Intent(Intent.ACTION_VOICE_COMMAND).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (voiceIntent.resolveActivity(pm) != null) voiceIntent
            else {
                val mainPkg = fallbackPkg?.takeIf { it.isNotBlank() } ?: findDefaultAppForMascot(context, mascot)?.first
                mainPkg?.let { pm.getLaunchIntentForPackage(it) }?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                } ?: createConfigIntent(context, appWidgetId)
            }
        } else {
            val mainPkg = fallbackPkg?.takeIf { it.isNotBlank() } ?: findDefaultAppForMascot(context, mascot)?.first
            mainPkg?.let { pm.getLaunchIntentForPackage(it) }?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            } ?: createConfigIntent(context, appWidgetId)
        }

        return PendingIntent.getActivity(
            context,
            appWidgetId * 30 + requestOffset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun createConfigIntent(context: Context, appWidgetId: Int): Intent {
        return Intent(context, ConfigActivity::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun dispatchUpdate(context: Context, appWidgetId: Int) {
        val manager = AppWidgetManager.getInstance(context)
        when (WidgetKind.fromWidgetId(context, appWidgetId)) {
            WidgetKind.CLAUDE_SINGLE -> BaseSingleProvider.updateSingle(context, manager, appWidgetId, MascotType.CLAUDE)
            WidgetKind.CHATGPT_SINGLE -> BaseSingleProvider.updateSingle(context, manager, appWidgetId, MascotType.CHATGPT)
            WidgetKind.GEMINI_SINGLE -> BaseSingleProvider.updateSingle(context, manager, appWidgetId, MascotType.GEMINI)
            WidgetKind.EXTRA_AI -> ExtraAiWidgetProvider.updateExtra(context, manager, appWidgetId)
            WidgetKind.DOCK -> DockWidgetProvider.updateDock(context, manager, appWidgetId)
            WidgetKind.CLOCK -> ClockWidgetProvider.updateClock(context, manager, appWidgetId)
            WidgetKind.ROTATOR -> RotatorWidgetProvider.updateRotator(context, manager, appWidgetId)
            WidgetKind.BATTERY -> BatteryWidgetProvider.updateBattery(context, manager, appWidgetId)
            WidgetKind.CODING -> CodingWidgetProvider.updateCoding(context, manager, appWidgetId)
            WidgetKind.CONSOLE -> ConsoleWidgetProvider.updateConsole(context, manager, appWidgetId)
            WidgetKind.SHORTCUTS -> ShortcutsWidgetProvider.updateShortcuts(context, manager, appWidgetId)
            WidgetKind.NOTE -> NoteWidgetProvider.updateNote(context, manager, appWidgetId)
            WidgetKind.POMODORO -> PomodoroWidgetProvider.updatePomodoro(context, manager, appWidgetId)
            WidgetKind.COUNTDOWN -> CountdownWidgetProvider.updateCountdown(context, manager, appWidgetId)
            WidgetKind.TICTACTOE -> TicTacToeWidgetProvider.updateBoard(context, manager, appWidgetId)
            WidgetKind.LOOK_GUESS -> LookGuessWidgetProvider.updateLookGuess(context, manager, appWidgetId)
            WidgetKind.WHAC_BUG -> WhacBugWidgetProvider.updateWhacBug(context, manager, appWidgetId)
        }
    }

    fun updateAllActiveWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        for (kind in WidgetKind.entries) {
            val ids = manager.getAppWidgetIds(ComponentName(context, kind.providerClass))
            for (id in ids) {
                dispatchUpdate(context, id)
            }
        }
    }
}

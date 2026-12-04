package com.tamagotchi.naranja

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import java.util.Calendar

object WidgetRenderHelper {

    fun isNightTime(): Boolean {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return hour >= 22 || hour < 7
    }

    fun attachFlipper(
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
            appWidgetId * 20 + requestOffset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun createUrlPendingIntent(
        context: Context,
        appWidgetId: Int,
        requestOffset: Int,
        rawUrl: String
    ): PendingIntent {
        val cleanUrl = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
            rawUrl
        } else {
            "https://$rawUrl"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return PendingIntent.getActivity(
            context,
            appWidgetId * 20 + requestOffset,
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
            if (voiceIntent.resolveActivity(pm) != null) {
                voiceIntent
            } else {
                val mainPkg = fallbackPkg?.takeIf { it.isNotBlank() }
                    ?: findDefaultAppForMascot(context, mascot)?.first
                mainPkg?.let { pm.getLaunchIntentForPackage(it) }?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                } ?: createConfigIntent(context, appWidgetId)
            }
        } else {
            val mainPkg = fallbackPkg?.takeIf { it.isNotBlank() }
                ?: findDefaultAppForMascot(context, mascot)?.first
            mainPkg?.let { pm.getLaunchIntentForPackage(it) }?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            } ?: createConfigIntent(context, appWidgetId)
        }

        return PendingIntent.getActivity(
            context,
            appWidgetId * 20 + requestOffset,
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
            WidgetKind.DOCK -> DockWidgetProvider.updateDock(context, manager, appWidgetId)
            WidgetKind.CLOCK -> ClockWidgetProvider.updateClock(context, manager, appWidgetId)
            WidgetKind.ROTATOR -> RotatorWidgetProvider.updateRotator(context, manager, appWidgetId)
            WidgetKind.BATTERY -> BatteryWidgetProvider.updateBattery(context, manager, appWidgetId)
            WidgetKind.CODING -> CodingWidgetProvider.updateCoding(context, manager, appWidgetId)
            WidgetKind.CONSOLE -> ConsoleWidgetProvider.updateConsole(context, manager, appWidgetId)
            WidgetKind.SHORTCUTS -> ShortcutsWidgetProvider.updateShortcuts(context, manager, appWidgetId)
        }
    }
}

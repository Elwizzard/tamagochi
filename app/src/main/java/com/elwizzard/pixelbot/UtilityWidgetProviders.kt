package com.elwizzard.pixelbot

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.random.Random

// --- 10. CONSOLA RETRO (Mimar + Alimentar + Minijuego Piedra/Papel/Tijera) ---
class ConsoleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            WidgetPrefs.setConsoleIdle(context, id)
            updateConsole(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return

        when (intent.action) {
            ACTION_PET -> {
                WidgetPrefs.recordConsoleAction(context, id, "pet", "♥ ¡Feliz! +5 XP", 5)
                updateConsole(context, AppWidgetManager.getInstance(context), id)
                scheduleCalmDown(context, id)
            }
            ACTION_FEED -> {
                val foodNames = listOf("☕ Café", "🌮 Taco", "💾 RAM")
                val foodIdx = WidgetPrefs.getConsoleFoodIdx(context, id) % 3
                WidgetPrefs.recordConsoleAction(context, id, "feed", "Comió ${foodNames[foodIdx]} +5 XP", 5, bumpFood = true)
                updateConsole(context, AppWidgetManager.getInstance(context), id)
                scheduleCalmDown(context, id)
            }
            ACTION_RPS -> {
                val userChoice = intent.getIntExtra(EXTRA_RPS_CHOICE, 0) // 0=Rock, 1=Paper, 2=Scissors
                val aiChoice = Random.nextInt(3)
                val icons = listOf("✊", "✋", "✌")
                val (resultStr, state, xp) = when {
                    userChoice == aiChoice -> Triple("Empate ${icons[userChoice]}=${icons[aiChoice]} +2XP", "pet", 2)
                    (userChoice == 0 && aiChoice == 2) || (userChoice == 1 && aiChoice == 0) || (userChoice == 2 && aiChoice == 1) ->
                        Triple("¡Ganaste! ${icons[userChoice]} vs ${icons[aiChoice]} +8XP", "pet", 8)
                    else -> Triple("Ganó Bot ${icons[userChoice]} vs ${icons[aiChoice]} +2XP", "idle", 2)
                }
                WidgetPrefs.recordConsoleAction(context, id, state, resultStr, xp)
                updateConsole(context, AppWidgetManager.getInstance(context), id)
                scheduleCalmDown(context, id)
            }
            ACTION_CALM -> {
                WidgetPrefs.setConsoleIdle(context, id)
                updateConsole(context, AppWidgetManager.getInstance(context), id)
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) WidgetPrefs.deleteAllForWidget(context, id)
    }

    companion object {
        const val ACTION_PET = "com.elwizzard.pixelbot.ACTION_PET_CONSOLE"
        const val ACTION_FEED = "com.elwizzard.pixelbot.ACTION_FEED_CONSOLE"
        const val ACTION_RPS = "com.elwizzard.pixelbot.ACTION_RPS_CONSOLE"
        const val ACTION_CALM = "com.elwizzard.pixelbot.ACTION_CALM_CONSOLE"
        const val EXTRA_RPS_CHOICE = "rps_choice"

        fun updateConsole(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val mascot = WidgetPrefs.getMascot(context, appWidgetId, MascotType.GEMINI)
            val shell = WidgetPrefs.getShell(context, appWidgetId)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)
            val state = WidgetPrefs.getConsoleState(context, appWidgetId)
            val statusMsg = WidgetPrefs.getConsoleStatusMsg(context, appWidgetId)
            val isLcd = (shell == ConsoleShell.LCD)

            val views = RemoteViews(context.packageName, if (isLcd) R.layout.widget_console_lcd else R.layout.widget_console_oled)
            val streak = WidgetPrefs.getStreak(context, appWidgetId)
            val lvl = WidgetPrefs.getLevel(context)
            val hearts = WidgetPrefs.getHearts(context, appWidgetId)
            val heartsStr = (1..3).joinToString(" ") { if (it <= hearts) "♥" else "♡" }

            views.setTextViewText(R.id.console_streak_text, "RACHA:${streak}d · Nv.$lvl")
            views.setTextViewText(R.id.console_hearts_text, heartsStr)
            views.setTextViewText(R.id.console_status_line, statusMsg)

            when (state) {
                "feed" -> {
                    val foodIdx = (WidgetPrefs.getConsoleFoodIdx(context, appWidgetId) + 2) % 3
                    val frames = SpriteComposer.buildFeedingFrames(context, mascot, foodIdx, isLcd)
                    WidgetRenderHelper.attachDynamicFlipper(context, views, R.id.mascot_slot, frames, 200)
                }
                "pet" -> {
                    val fl = if (isLcd) FlipperResolver.consoleLcdPet(mascot) else FlipperResolver.consoleOledPet(mascot)
                    WidgetRenderHelper.attachStaticFlipper(context, views, R.id.mascot_slot, fl, minOf(speed.intervalMs, 140))
                }
                else -> {
                    if (isLcd) {
                        WidgetRenderHelper.attachStaticFlipper(context, views, R.id.mascot_slot, FlipperResolver.consoleLcdIdle(mascot), speed.intervalMs)
                    } else {
                        WidgetRenderHelper.attachSmartMascotFlipper(context, views, R.id.mascot_slot, mascot, SkinType.STICKER, speed.intervalMs)
                    }
                }
            }

            fun bcast(action: String, reqOff: Int, extraRps: Int = -1): PendingIntent {
                val i = Intent(context, ConsoleWidgetProvider::class.java).apply {
                    this.action = action
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    if (extraRps >= 0) putExtra(EXTRA_RPS_CHOICE, extraRps)
                }
                return PendingIntent.getBroadcast(
                    context, appWidgetId * 30 + reqOff, i,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

            views.setOnClickPendingIntent(R.id.btn_console_pet, bcast(ACTION_PET, 1))
            views.setOnClickPendingIntent(R.id.btn_console_feed, bcast(ACTION_FEED, 2))
            views.setOnClickPendingIntent(
                R.id.btn_console_open,
                WidgetRenderHelper.createAppPendingIntent(context, appWidgetId, 3, WidgetPrefs.getTargetPackage(context, appWidgetId), mascot)
            )
            views.setOnClickPendingIntent(R.id.btn_rps_rock, bcast(ACTION_RPS, 4, 0))
            views.setOnClickPendingIntent(R.id.btn_rps_paper, bcast(ACTION_RPS, 5, 1))
            views.setOnClickPendingIntent(R.id.btn_rps_scissors, bcast(ACTION_RPS, 6, 2))

            manager.updateAppWidget(appWidgetId, views)
        }

        private fun scheduleCalmDown(context: Context, appWidgetId: Int) {
            try {
                val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
                val i = Intent(context, ConsoleWidgetProvider::class.java).apply {
                    action = ACTION_CALM
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                val pi = PendingIntent.getBroadcast(
                    context, appWidgetId * 30 + 9, i,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                am.set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 8_000L, pi)
            } catch (_: Exception) { }
        }
    }
}

// --- 12. POST-IT / GLOBO DE DIÁLOGO (4x2) ---
class NoteWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateNote(context, appWidgetManager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT_QUOTE) {
            val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                WidgetPrefs.nextQuoteIndex(context, id, QUOTES.size)
                WidgetPrefs.addXp(context, 1)
                updateNote(context, AppWidgetManager.getInstance(context), id)
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) WidgetPrefs.deleteAllForWidget(context, id)
    }

    companion object {
        const val ACTION_NEXT_QUOTE = "com.elwizzard.pixelbot.ACTION_NEXT_QUOTE"
        private val QUOTES = listOf(
            "Recuerda tomar agua y estirar la espalda un minuto.",
            "Guarda una copia antes de probar un cambio grande.",
            "Un paso chiquito hoy vale más que planear perfecto mañana.",
            "Si el código funciona a la primera… revisa dos veces.",
            "Tómate un café y divide el problema en bloques pequeños.",
            "¡Tú puedes! Ya llevas más avanzado de lo que crees.",
            "Tip: toca a tu mascota para abrir tu app favorita."
        )

        fun updateNote(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_note)
            val mascot = WidgetPrefs.getMascot(context, appWidgetId, MascotType.DEEPSEEK)
            val skin = WidgetPrefs.getSkin(context, appWidgetId)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)
            WidgetRenderHelper.applySceneBackground(views, WidgetPrefs.getScene(context, appWidgetId))
            WidgetRenderHelper.attachSmartMascotFlipper(context, views, R.id.mascot_slot, mascot, skin, speed.intervalMs)

            val customNote = WidgetPrefs.getNoteText(context, appWidgetId)
            if (customNote.isNotBlank()) {
                views.setTextViewText(R.id.note_text_content, customNote)
                views.setTextViewText(R.id.note_hint_footer, "Toca el globo para editar nota")
                val editPi = PendingIntent.getActivity(
                    context, appWidgetId * 30 + 2,
                    WidgetRenderHelper.createConfigIntent(context, appWidgetId),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.note_bubble_box, editPi)
            } else {
                val qIdx = WidgetPrefs.getQuoteIndex(context, appWidgetId) % QUOTES.size
                views.setTextViewText(R.id.note_text_content, QUOTES[qIdx])
                views.setTextViewText(R.id.note_hint_footer, "Toca el globo para otra frase ↻")
                val nextI = Intent(context, NoteWidgetProvider::class.java).apply {
                    action = ACTION_NEXT_QUOTE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                views.setOnClickPendingIntent(
                    R.id.note_bubble_box,
                    PendingIntent.getBroadcast(context, appWidgetId * 30 + 2, nextI, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                )
            }

            views.setOnClickPendingIntent(
                R.id.mascot_slot,
                WidgetRenderHelper.createAppPendingIntent(context, appWidgetId, 1, WidgetPrefs.getTargetPackage(context, appWidgetId), mascot)
            )
            manager.updateAppWidget(appWidgetId, views)
        }
    }
}

// --- 13. TEMPORIZADOR POMODORO (4x2 — Native Chronometer Countdown!) ---
class PomodoroWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updatePomodoro(context, appWidgetManager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val now = SystemClock.elapsedRealtime()
        val isBreak = WidgetPrefs.isPomoBreak(context, id)

        when (intent.action) {
            ACTION_TOGGLE -> {
                if (WidgetPrefs.isPomoRunning(context, id)) {
                    // Pause
                    val rem = (WidgetPrefs.getPomoEndElapsed(context, id) - now).coerceAtLeast(0L)
                    WidgetPrefs.savePomodoroState(context, id, false, isBreak, 0L, rem, false)
                    cancelDoneAlarm(context, id)
                } else {
                    // Start / Resume
                    var rem = WidgetPrefs.getPomoRemainingMs(context, id)
                    if (rem <= 1000L || WidgetPrefs.isPomoFinished(context, id)) {
                        rem = if (isBreak) BREAK_MS else WORK_MS
                    }
                    val end = now + rem
                    WidgetPrefs.savePomodoroState(context, id, true, isBreak, end, rem, false)
                    scheduleDoneAlarm(context, id, end)
                }
                updatePomodoro(context, AppWidgetManager.getInstance(context), id)
            }
            ACTION_RESET -> {
                val full = if (isBreak) BREAK_MS else WORK_MS
                WidgetPrefs.savePomodoroState(context, id, false, isBreak, 0L, full, false)
                cancelDoneAlarm(context, id)
                updatePomodoro(context, AppWidgetManager.getInstance(context), id)
            }
            ACTION_SWITCH -> {
                val nextBreak = !isBreak
                val full = if (nextBreak) BREAK_MS else WORK_MS
                WidgetPrefs.savePomodoroState(context, id, false, nextBreak, 0L, full, false)
                cancelDoneAlarm(context, id)
                updatePomodoro(context, AppWidgetManager.getInstance(context), id)
            }
            ACTION_DONE -> {
                WidgetPrefs.savePomodoroState(context, id, false, isBreak, 0L, 0L, true)
                WidgetPrefs.addXp(context, 15)
                updatePomodoro(context, AppWidgetManager.getInstance(context), id)
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            cancelDoneAlarm(context, id)
            WidgetPrefs.deleteAllForWidget(context, id)
        }
    }

    companion object {
        const val ACTION_TOGGLE = "com.elwizzard.pixelbot.ACTION_POMO_TOGGLE"
        const val ACTION_RESET = "com.elwizzard.pixelbot.ACTION_POMO_RESET"
        const val ACTION_SWITCH = "com.elwizzard.pixelbot.ACTION_POMO_SWITCH"
        const val ACTION_DONE = "com.elwizzard.pixelbot.ACTION_POMO_DONE"
        private const val WORK_MS = 25 * 60_000L
        private const val BREAK_MS = 5 * 60_000L

        fun updatePomodoro(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_pomodoro)
            val mascot = WidgetPrefs.getMascot(context, appWidgetId, MascotType.CLAUDE)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)
            val now = SystemClock.elapsedRealtime()
            var running = WidgetPrefs.isPomoRunning(context, appWidgetId)
            val isBreak = WidgetPrefs.isPomoBreak(context, appWidgetId)
            val endElapsed = WidgetPrefs.getPomoEndElapsed(context, appWidgetId)
            var finished = WidgetPrefs.isPomoFinished(context, appWidgetId)

            if (running && now >= endElapsed) {
                running = false
                finished = true
                WidgetPrefs.savePomodoroState(context, appWidgetId, false, isBreak, 0L, 0L, true)
            }

            WidgetRenderHelper.applySceneBackground(views, WidgetPrefs.getScene(context, appWidgetId))

            if (finished) {
                views.setTextViewText(R.id.pomo_mode_badge, "🎉 ¡TIEMPO CUMPLIDO! +15 XP")
                views.setViewVisibility(R.id.pomo_chronometer, View.GONE)
                views.setViewVisibility(R.id.pomo_static_time, View.VISIBLE)
                views.setTextViewText(R.id.pomo_static_time, "00:00")
                views.setTextViewText(R.id.btn_pomo_toggle, "▶ Nuevo")
                WidgetRenderHelper.attachStaticFlipper(context, views, R.id.mascot_slot, FlipperResolver.consoleOledPet(mascot), 130)
            } else if (running) {
                views.setTextViewText(R.id.pomo_mode_badge, if (isBreak) "☕ DESCANSO · 5 MIN" else "🔥 ENFOQUE · 25 MIN")
                views.setViewVisibility(R.id.pomo_chronometer, View.VISIBLE)
                views.setViewVisibility(R.id.pomo_static_time, View.GONE)
                views.setChronometerCountDown(R.id.pomo_chronometer, true)
                views.setChronometer(R.id.pomo_chronometer, endElapsed, "%s", true)
                views.setTextViewText(R.id.btn_pomo_toggle, "⏸ Pausar")
                val flipper = if (isBreak) FlipperResolver.sleep(mascot) else FlipperResolver.coding(mascot)
                WidgetRenderHelper.attachStaticFlipper(context, views, R.id.mascot_slot, flipper, minOf(speed.intervalMs, 140))
            } else {
                val rem = WidgetPrefs.getPomoRemainingMs(context, appWidgetId).coerceAtLeast(0L)
                val mins = (rem / 60_000L).toInt()
                val secs = ((rem % 60_000L) / 1000L).toInt()
                views.setTextViewText(R.id.pomo_mode_badge, if (isBreak) "☕ DESCANSO · PAUSA" else "🍅 ENFOQUE · LISTO")
                views.setViewVisibility(R.id.pomo_chronometer, View.GONE)
                views.setViewVisibility(R.id.pomo_static_time, View.VISIBLE)
                views.setTextViewText(R.id.pomo_static_time, String.format(Locale.US, "%02d:%02d", mins, secs))
                views.setTextViewText(R.id.btn_pomo_toggle, "▶ Iniciar")
                WidgetRenderHelper.attachStaticFlipper(context, views, R.id.mascot_slot, FlipperResolver.coding(mascot), maxOf(speed.intervalMs, 260))
            }

            views.setTextViewText(R.id.btn_pomo_switch, if (isBreak) "25m" else "5m")

            fun bcast(action: String, off: Int): PendingIntent {
                val i = Intent(context, PomodoroWidgetProvider::class.java).apply {
                    this.action = action
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                return PendingIntent.getBroadcast(context, appWidgetId * 30 + off, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }

            views.setOnClickPendingIntent(R.id.btn_pomo_toggle, bcast(ACTION_TOGGLE, 1))
            views.setOnClickPendingIntent(R.id.btn_pomo_reset, bcast(ACTION_RESET, 2))
            views.setOnClickPendingIntent(R.id.btn_pomo_switch, bcast(ACTION_SWITCH, 3))
            views.setOnClickPendingIntent(
                R.id.mascot_slot,
                WidgetRenderHelper.createAppPendingIntent(context, appWidgetId, 4, WidgetPrefs.getTargetPackage(context, appWidgetId), mascot)
            )
            manager.updateAppWidget(appWidgetId, views)
        }

        private fun scheduleDoneAlarm(context: Context, id: Int, triggerAtElapsed: Long) {
            try {
                val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
                val i = Intent(context, PomodoroWidgetProvider::class.java).apply {
                    action = ACTION_DONE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
                val pi = PendingIntent.getBroadcast(context, id * 30 + 9, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                am.set(AlarmManager.ELAPSED_REALTIME, triggerAtElapsed, pi)
            } catch (_: Exception) { }
        }

        private fun cancelDoneAlarm(context: Context, id: Int) {
            try {
                val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
                val i = Intent(context, PomodoroWidgetProvider::class.java).apply {
                    action = ACTION_DONE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
                val pi = PendingIntent.getBroadcast(context, id * 30 + 9, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                am.cancel(pi)
            } catch (_: Exception) { }
        }
    }
}

// --- 14. CUENTA REGRESIVA DE EVENTOS (4x2 — 100% Offline!) ---
class CountdownWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateCountdown(context, appWidgetManager, id)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) WidgetPrefs.deleteAllForWidget(context, id)
    }

    companion object {
        fun updateCountdown(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_countdown)
            val mascot = WidgetPrefs.getMascot(context, appWidgetId, MascotType.PERPLEXITY)
            val skin = WidgetPrefs.getSkin(context, appWidgetId)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)
            val title = WidgetPrefs.getEventTitle(context, appWidgetId)
            val dateStr = WidgetPrefs.getEventDate(context, appWidgetId)

            WidgetRenderHelper.applySceneBackground(views, WidgetPrefs.getScene(context, appWidgetId))

            val daysLeft = computeDaysUntil(dateStr)
            val (daysLabel, colorHex, excited) = when {
                daysLeft == null -> Triple("FECHA ?", "#FACC15", false)
                daysLeft > 1 -> Triple("$daysLeft DÍAS", if (daysLeft <= 7) "#FACC15" else "#38BDF8", daysLeft <= 7)
                daysLeft == 1L -> Triple("¡MAÑANA!", "#FACC15", true)
                daysLeft == 0L -> Triple("🎉 ¡ES HOY!", "#2ED573", true)
                else -> Triple("PASÓ ${-daysLeft}d", "#94A3B8", false)
            }

            views.setTextViewText(R.id.countdown_days_text, daysLabel)
            views.setTextColor(R.id.countdown_days_text, Color.parseColor(colorHex))
            views.setTextViewText(R.id.countdown_title_text, title)
            views.setTextViewText(R.id.countdown_date_sub, "Objetivo: $dateStr")

            val ms = if (excited) minOf(speed.intervalMs, 110) else speed.intervalMs
            if (excited && mascot != MascotType.CUSTOM) {
                WidgetRenderHelper.attachStaticFlipper(context, views, R.id.mascot_slot, FlipperResolver.consoleOledPet(mascot), ms)
            } else {
                WidgetRenderHelper.attachSmartMascotFlipper(context, views, R.id.mascot_slot, mascot, skin, ms)
            }

            val editPi = PendingIntent.getActivity(
                context, appWidgetId * 30 + 1,
                WidgetRenderHelper.createConfigIntent(context, appWidgetId),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, editPi)
            manager.updateAppWidget(appWidgetId, views)
        }

        private fun computeDaysUntil(dateStr: String): Long? {
            return try {
                val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }
                val targetDate = fmt.parse(dateStr) ?: return null
                val todayCal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                val targetCal = Calendar.getInstance().apply {
                    time = targetDate
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                val diffMs = targetCal.timeInMillis - todayCal.timeInMillis
                Math.round(diffMs / 86_400_000.0)
            } catch (_: Exception) {
                null
            }
        }
    }
}

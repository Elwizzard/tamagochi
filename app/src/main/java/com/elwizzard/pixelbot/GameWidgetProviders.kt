package com.elwizzard.pixelbot

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import kotlin.random.Random

// --- 15. GATO / TIC-TAC-TOE 3x3 ---
class TicTacToeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateBoard(context, appWidgetManager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return

        when (intent.action) {
            ACTION_RESET -> {
                WidgetPrefs.saveTtt(context, id, "_________", "Tu turno (X)", false, WidgetPrefs.getTttWins(context, id))
                updateBoard(context, AppWidgetManager.getInstance(context), id)
            }
            ACTION_MOVE -> {
                val cell = intent.getIntExtra(EXTRA_CELL, -1)
                if (cell !in 0..8) return
                if (WidgetPrefs.isTttOver(context, id)) {
                    // Tapping any cell after game over starts a fresh round automatically!
                    WidgetPrefs.saveTtt(context, id, "_________", "Tu turno (X)", false, WidgetPrefs.getTttWins(context, id))
                    updateBoard(context, AppWidgetManager.getInstance(context), id)
                    return
                }
                val board = WidgetPrefs.getTttBoard(context, id).padEnd(9, '_').toCharArray()
                if (board[cell] != '_') return

                // Player move (X)
                board[cell] = 'X'
                var wins = WidgetPrefs.getTttWins(context, id)

                if (findWinLine(board, 'X') != null) {
                    wins++
                    WidgetPrefs.addXp(context, 10)
                    WidgetPrefs.saveTtt(context, id, String(board), "🎉 ¡Ganaste! +10 XP", true, wins)
                } else if (!board.contains('_')) {
                    WidgetPrefs.addXp(context, 3)
                    WidgetPrefs.saveTtt(context, id, String(board), "🤝 ¡Empate! +3 XP", true, wins)
                } else {
                    // Smart-ish AI move (O)
                    val aiCell = pickAiMove(board)
                    if (aiCell >= 0) board[aiCell] = 'O'
                    if (findWinLine(board, 'O') != null) {
                        WidgetPrefs.addXp(context, 2)
                        WidgetPrefs.saveTtt(context, id, String(board), "🤖 Ganó PixelBot · Toca ↻", true, wins)
                    } else if (!board.contains('_')) {
                        WidgetPrefs.addXp(context, 3)
                        WidgetPrefs.saveTtt(context, id, String(board), "🤝 ¡Empate! +3 XP", true, wins)
                    } else {
                        WidgetPrefs.saveTtt(context, id, String(board), "Tu turno (X)", false, wins)
                    }
                }
                updateBoard(context, AppWidgetManager.getInstance(context), id)
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) WidgetPrefs.deleteAllForWidget(context, id)
    }

    companion object {
        const val ACTION_MOVE = "com.elwizzard.pixelbot.ACTION_TTT_MOVE"
        const val ACTION_RESET = "com.elwizzard.pixelbot.ACTION_TTT_RESET"
        const val EXTRA_CELL = "ttt_cell"

        private val WIN_LINES = arrayOf(
            intArrayOf(0, 1, 2), intArrayOf(3, 4, 5), intArrayOf(6, 7, 8),
            intArrayOf(0, 3, 6), intArrayOf(1, 4, 7), intArrayOf(2, 5, 8),
            intArrayOf(0, 4, 8), intArrayOf(2, 4, 6)
        )

        private fun findWinLine(b: CharArray, ch: Char): IntArray? =
            WIN_LINES.firstOrNull { b[it[0]] == ch && b[it[1]] == ch && b[it[2]] == ch }

        private fun pickAiMove(b: CharArray): Int {
            val empty = (0..8).filter { b[it] == '_' }
            if (empty.isEmpty()) return -1
            // 1. Win if possible
            for (c in empty) {
                b[c] = 'O'
                val won = findWinLine(b, 'O') != null
                b[c] = '_'
                if (won) return c
            }
            // 2. Block player X 75% of the time (fun & beatable!)
            if (Random.nextInt(100) < 75) {
                for (c in empty) {
                    b[c] = 'X'
                    val threat = findWinLine(b, 'X') != null
                    b[c] = '_'
                    if (threat) return c
                }
            }
            // 3. Center or random
            if (b[4] == '_' && Random.nextBoolean()) return 4
            return empty[Random.nextInt(empty.size)]
        }

        fun updateBoard(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_tictactoe)
            val mascot = WidgetPrefs.getMascot(context, appWidgetId, MascotType.CLAUDE)
            val speed = WidgetPrefs.getSpeed(context, appWidgetId)
            val board = WidgetPrefs.getTttBoard(context, appWidgetId).padEnd(9, '_').toCharArray()
            val status = WidgetPrefs.getTttStatus(context, appWidgetId)
            val wins = WidgetPrefs.getTttWins(context, appWidgetId)
            val over = WidgetPrefs.isTttOver(context, appWidgetId)

            val winLine = findWinLine(board, 'X') ?: findWinLine(board, 'O')

            if (over && findWinLine(board, 'X') != null && mascot != MascotType.CUSTOM) {
                WidgetRenderHelper.attachStaticFlipper(context, views, R.id.mascot_slot, FlipperResolver.consoleOledPet(mascot), 130)
            } else {
                WidgetRenderHelper.attachSmartMascotFlipper(context, views, R.id.mascot_slot, mascot, SkinType.STICKER, speed.intervalMs)
            }

            views.setTextViewText(R.id.ttt_status_text, status)
            views.setTextViewText(R.id.ttt_score_text, "Victorias: $wins · vs ${mascot.effectiveName(context)}")

            val cellIds = intArrayOf(
                R.id.btn_ttt_0, R.id.btn_ttt_1, R.id.btn_ttt_2,
                R.id.btn_ttt_3, R.id.btn_ttt_4, R.id.btn_ttt_5,
                R.id.btn_ttt_6, R.id.btn_ttt_7, R.id.btn_ttt_8
            )
            for (i in 0..8) {
                val ch = board[i]
                views.setTextViewText(cellIds[i], if (ch == '_') "" else ch.toString())
                views.setTextColor(
                    cellIds[i],
                    when (ch) {
                        'X' -> Color.parseColor("#DA7757")
                        'O' -> Color.parseColor("#38BDF8")
                        else -> Color.WHITE
                    }
                )
                val isWinCell = winLine != null && winLine.contains(i)
                views.setInt(cellIds[i], "setBackgroundResource", if (isWinCell) R.drawable.bg_ttt_cell_win else R.drawable.bg_ttt_cell)

                val moveI = Intent(context, TicTacToeWidgetProvider::class.java).apply {
                    action = ACTION_MOVE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    putExtra(EXTRA_CELL, i)
                }
                val pi = PendingIntent.getBroadcast(
                    context, appWidgetId * 30 + i + 1, moveI,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(cellIds[i], pi)
            }

            val resetI = Intent(context, TicTacToeWidgetProvider::class.java).apply {
                action = ACTION_RESET
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            views.setOnClickPendingIntent(
                R.id.btn_ttt_reset,
                PendingIntent.getBroadcast(context, appWidgetId * 30 + 15, resetI, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            manager.updateAppWidget(appWidgetId, views)
        }
    }
}

// --- 16. ADIVINA EL LADO (TAMAGOTCHI 90s · 5 RONDAS) ---
class LookGuessWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateLookGuess(context, appWidgetManager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return

        when (intent.action) {
            ACTION_RESET -> {
                WidgetPrefs.saveLg(context, id, 0, 0, "idle", "¿Hacia qué lado volteará?")
                updateLookGuess(context, AppWidgetManager.getInstance(context), id)
            }
            ACTION_GUESS -> {
                var round = WidgetPrefs.getLgRound(context, id)
                var score = WidgetPrefs.getLgScore(context, id)
                if (round >= 5) {
                    round = 0
                    score = 0
                }
                val guess = intent.getStringExtra(EXTRA_DIR) ?: "left"
                val actual = if (Random.nextBoolean()) "left" else "right"
                val hit = (guess == actual)
                round++
                if (hit) {
                    score++
                    WidgetPrefs.addXp(context, 3)
                }
                val dirLabel = if (actual == "left") "◀ Izquierda" else "Derecha ▶"
                val msg = if (round >= 5) {
                    if (score >= 3) {
                        WidgetPrefs.addXp(context, 8)
                        "🎉 ¡Ganaste $score/5! +8 XP"
                    } else {
                        "Fin $score/5 · Toca ◀ o ▶"
                    }
                } else {
                    if (hit) "✅ ¡Atinaste! ($dirLabel)" else "❌ Miró $dirLabel"
                }
                val visualDir = if (round >= 5 && score >= 3) "happy" else actual
                WidgetPrefs.saveLg(context, id, round, score, visualDir, msg)
                updateLookGuess(context, AppWidgetManager.getInstance(context), id)
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) WidgetPrefs.deleteAllForWidget(context, id)
    }

    companion object {
        const val ACTION_GUESS = "com.elwizzard.pixelbot.ACTION_LG_GUESS"
        const val ACTION_RESET = "com.elwizzard.pixelbot.ACTION_LG_RESET"
        const val EXTRA_DIR = "lg_dir"

        fun updateLookGuess(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_lookguess)
            val mascot = WidgetPrefs.getMascot(context, appWidgetId, MascotType.CHATGPT)
            val round = WidgetPrefs.getLgRound(context, appWidgetId)
            val score = WidgetPrefs.getLgScore(context, appWidgetId)
            val dir = WidgetPrefs.getLgDir(context, appWidgetId)
            val msg = WidgetPrefs.getLgMsg(context, appWidgetId)

            val showRound = if (round == 0) 1 else round
            views.setTextViewText(R.id.lg_round_text, "Ronda $showRound/5 · Aciertos: $score")
            views.setTextViewText(R.id.lg_status_text, msg)
            views.setImageViewResource(R.id.lg_mascot_image, FlipperResolver.lookSpriteRes(mascot, dir))

            fun guessPi(d: String, off: Int): PendingIntent {
                val i = Intent(context, LookGuessWidgetProvider::class.java).apply {
                    action = ACTION_GUESS
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    putExtra(EXTRA_DIR, d)
                }
                return PendingIntent.getBroadcast(context, appWidgetId * 30 + off, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            views.setOnClickPendingIntent(R.id.btn_lg_left, guessPi("left", 1))
            views.setOnClickPendingIntent(R.id.btn_lg_right, guessPi("right", 2))

            val resetI = Intent(context, LookGuessWidgetProvider::class.java).apply {
                action = ACTION_RESET
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            views.setOnClickPendingIntent(
                R.id.btn_lg_reset,
                PendingIntent.getBroadcast(context, appWidgetId * 30 + 3, resetI, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            manager.updateAppWidget(appWidgetId, views)
        }
    }
}

// --- 17. ¡ATRAPA EL BUG! (WHAC-A-MOLE 3x2) ---
class WhacBugWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateWhacBug(context, appWidgetManager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return

        when (intent.action) {
            ACTION_RESET -> {
                val best = WidgetPrefs.getBugBest(context, id)
                WidgetPrefs.saveBug(context, id, Random.nextInt(6), 0, best)
                updateWhacBug(context, AppWidgetManager.getInstance(context), id)
            }
            ACTION_TAP -> {
                val tapped = intent.getIntExtra(EXTRA_HOLE, -1)
                val curPos = WidgetPrefs.getBugPos(context, id)
                var combo = WidgetPrefs.getBugCombo(context, id)
                var best = WidgetPrefs.getBugBest(context, id)

                if (tapped == curPos) {
                    combo++
                    if (combo > best) best = combo
                    WidgetPrefs.addXp(context, 2)
                } else {
                    combo = 0
                }
                // Spawn bug in a different hole immediately!
                var nextPos = Random.nextInt(6)
                if (nextPos == curPos) nextPos = (curPos + 1 + Random.nextInt(5)) % 6
                WidgetPrefs.saveBug(context, id, nextPos, combo, best)
                updateWhacBug(context, AppWidgetManager.getInstance(context), id)
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (id in appWidgetIds) WidgetPrefs.deleteAllForWidget(context, id)
    }

    companion object {
        const val ACTION_TAP = "com.elwizzard.pixelbot.ACTION_BUG_TAP"
        const val ACTION_RESET = "com.elwizzard.pixelbot.ACTION_BUG_RESET"
        const val EXTRA_HOLE = "bug_hole"

        fun updateWhacBug(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_whacbug)
            val bugPos = WidgetPrefs.getBugPos(context, appWidgetId).coerceIn(0, 5)
            val combo = WidgetPrefs.getBugCombo(context, appWidgetId)
            val best = WidgetPrefs.getBugBest(context, appWidgetId)

            views.setTextViewText(R.id.bug_status_text, "🐛 Combo: $combo · Récord: $best")

            val holeIds = intArrayOf(
                R.id.btn_bug_0, R.id.btn_bug_1, R.id.btn_bug_2,
                R.id.btn_bug_3, R.id.btn_bug_4, R.id.btn_bug_5
            )
            for (i in 0..5) {
                val hasBug = (i == bugPos)
                views.setImageViewResource(holeIds[i], if (hasBug) R.drawable.arcade_bug else android.R.color.transparent)
                views.setInt(holeIds[i], "setBackgroundResource", if (hasBug) R.drawable.bg_bug_hole_hot else R.drawable.bg_bug_hole)

                val tapI = Intent(context, WhacBugWidgetProvider::class.java).apply {
                    action = ACTION_TAP
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    putExtra(EXTRA_HOLE, i)
                }
                views.setOnClickPendingIntent(
                    holeIds[i],
                    PendingIntent.getBroadcast(context, appWidgetId * 30 + i + 1, tapI, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                )
            }

            val resetI = Intent(context, WhacBugWidgetProvider::class.java).apply {
                action = ACTION_RESET
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            views.setOnClickPendingIntent(
                R.id.btn_bug_reset,
                PendingIntent.getBroadcast(context, appWidgetId * 30 + 12, resetI, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            manager.updateAppWidget(appWidgetId, views)
        }
    }
}

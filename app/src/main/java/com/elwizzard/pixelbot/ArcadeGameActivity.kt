package com.elwizzard.pixelbot

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class ArcadeGameActivity : Activity() {

    private lateinit var gameType: ArcadeGameType
    private lateinit var hudText: TextView
    private lateinit var stageView: ArcadeStageView
    private var toneGen: ToneGenerator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_arcade_game)

        gameType = ArcadeGameType.fromKey(intent.getStringExtra(EXTRA_GAME_KEY))
        hudText = findViewById(R.id.txt_game_hud)
        findViewById<TextView>(R.id.txt_game_title).text = gameType.title

        toneGen = try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        } catch (_: Exception) {
            null
        }

        val container = findViewById<FrameLayout>(R.id.arcade_stage_container)
        stageView = ArcadeStageView(this, gameType)
        container.addView(
            stageView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        findViewById<View>(R.id.btn_game_exit).setOnClickListener { finish() }
        findViewById<View>(R.id.btn_game_restart).setOnClickListener { stageView.resetGame() }

        if (gameType == ArcadeGameType.SNAKE) {
            findViewById<View>(R.id.snake_dpad_panel).visibility = View.VISIBLE
            val themeBtn = findViewById<TextView>(R.id.btn_snake_theme)
            themeBtn.visibility = View.VISIBLE
            fun syncThemeLabel() {
                val lcd = WidgetPrefs.isSnakeLcd(this)
                themeBtn.text = if (lcd) "LCD" else "OLED"
                themeBtn.setTextColor(Color.parseColor(if (lcd) "#A3E635" else "#C084FC"))
            }
            syncThemeLabel()
            themeBtn.setOnClickListener {
                WidgetPrefs.setSnakeLcd(this, !WidgetPrefs.isSnakeLcd(this))
                syncThemeLabel()
                stageView.invalidate()
            }
            findViewById<View>(R.id.btn_dpad_up).setOnClickListener { stageView.steerSnake(0, -1) }
            findViewById<View>(R.id.btn_dpad_down).setOnClickListener { stageView.steerSnake(0, 1) }
            findViewById<View>(R.id.btn_dpad_left).setOnClickListener { stageView.steerSnake(-1, 0) }
            findViewById<View>(R.id.btn_dpad_right).setOnClickListener { stageView.steerSnake(1, 0) }
        }
    }

    override fun onResume() {
        super.onResume()
        stageView.startLoop()
    }

    override fun onPause() {
        stageView.stopLoop()
        super.onPause()
    }

    override fun onDestroy() {
        stageView.stopLoop()
        try { toneGen?.release() } catch (_: Exception) { }
        toneGen = null
        super.onDestroy()
    }

    private fun playTone(idx: Int) {
        val tones = intArrayOf(
            ToneGenerator.TONE_DTMF_1,
            ToneGenerator.TONE_DTMF_4,
            ToneGenerator.TONE_DTMF_7,
            ToneGenerator.TONE_DTMF_9,
            ToneGenerator.TONE_PROP_BEEP2
        )
        try {
            toneGen?.startTone(tones[idx.coerceIn(0, tones.lastIndex)], 160)
        } catch (_: Exception) { }
    }

    private fun updateHud(text: String) {
        hudText.text = text
    }

    // =========================================================================
    // UNIFIED 60 FPS CANVAS VIEW FOR ALL 5 ARCADE GAMES
    // =========================================================================
    private inner class ArcadeStageView(context: Context, val game: ArcadeGameType) : View(context) {

        private val handler = Handler(Looper.getMainLooper())
        private var loopRunning = false
        private var lastFrameMs = 0L
        private var tick = 0

        // Shared assets
        private val mascot = WidgetPrefs.getArcadeMascot(context)
        private val evo = WidgetPrefs.getGlobalEvolution(context)
        private val acc = WidgetPrefs.getGlobalAccessory(context)
        private val petFrames: List<Bitmap> = SpriteComposer.buildDynamicFrames(context, mascot, SkinType.STICKER, evo, acc)
        private val bugBmp = decodeRes(R.drawable.arcade_bug)
        private val virusBmp = decodeRes(R.drawable.arcade_virus)
        private val coinBmp = decodeRes(R.drawable.arcade_coin)
        private val coffeeBmp = decodeRes(R.drawable.food_coffee)
        private val tacoBmp = decodeRes(R.drawable.food_taco)
        private val ramBmp = decodeRes(R.drawable.food_ram)
        private val simonBmps: List<Bitmap> = listOf(
            MascotType.CLAUDE, MascotType.CHATGPT, MascotType.GEMINI, MascotType.DEEPSEEK
        ).map { SpriteComposer.renderSinglePreview(context, it, SkinType.STICKER, EvolutionStage.NORMAL, AccessoryType.NONE, "jump_peak", 144) }

        private val crispPaint = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
        private val paint = Paint().apply { isAntiAlias = true }
        private val textPaint = Paint().apply { isAntiAlias = true; textAlign = Paint.Align.CENTER; isFakeBoldText = true }

        // Shared game state
        private var score = 0
        private var best = WidgetPrefs.getArcadeBest(context, game)
        private var started = false
        private var gameOver = false
        private var lastXpEarned = 0
        private var isNewRecord = false

        // --- 1. BUG RUNNER STATE ---
        private data class RunnerObj(var x: Float, var y: Float, var w: Float, var h: Float, val kind: Int, var collected: Boolean = false) // 0=bug, 1=404, 2=coin
        private var runY = 0f
        private var runVy = 0f
        private var runDist = 0f
        private var runSpawnTimer = 0f
        private val runObjs = mutableListOf<RunnerObj>()

        // --- 2. RAM RAIN STATE ---
        private data class DropItem(var x: Float, var y: Float, var vy: Float, val kind: Int) // 0=coffee,1=taco,2=ram,3=virus
        private var rainPlayerX = 0.5f
        private var rainLives = 3
        private var rainSpawnTimer = 0f
        private val drops = mutableListOf<DropItem>()

        // --- 3. FLAPPY PET STATE ---
        private data class PipePair(var x: Float, val gapY: Float, var scored: Boolean = false)
        private var flapY = 0.45f
        private var flapVy = 0f
        private var flapSpawnTimer = 0f
        private val pipes = mutableListOf<PipePair>()

        // --- 4. SIMON IA STATE ---
        private val simonSeq = mutableListOf<Int>()
        private var simonInputIdx = 0
        private var simonShowing = false
        private var simonShowIdx = 0
        private var simonLitPanel = -1
        private var simonTimerMs = 0L
        private var simonStatusMsg = "Toca cualquier panel para iniciar"

        // --- 5. SNAKE RETRO STATE ---
        private val snakeGridW = 15
        private val snakeGridH = 19
        private val snakeBody = mutableListOf<Pair<Int, Int>>()
        private var snakeDx = 1
        private var snakeDy = 0
        private var nextDx = 1
        private var nextDy = 0
        private var snakeFood = Pair(10, 10)
        private var snakeAccumMs = 0L
        private var swipeStartX = 0f
        private var swipeStartY = 0f

        private val frameRunnable = object : Runnable {
            override fun run() {
                if (!loopRunning) return
                val now = System.currentTimeMillis()
                val dt = ((now - lastFrameMs).coerceIn(8L, 45L)) / 1000f
                lastFrameMs = now
                tick++
                updateGame(dt, (dt * 1000f).toLong())
                invalidate()
                handler.postDelayed(this, 16L) // ~60 FPS
            }
        }

        init {
            resetGame()
        }

        private fun decodeRes(resId: Int): Bitmap {
            val opts = BitmapFactory.Options().apply { inScaled = false }
            return BitmapFactory.decodeResource(resources, resId, opts)
        }

        fun startLoop() {
            if (loopRunning) return
            loopRunning = true
            lastFrameMs = System.currentTimeMillis()
            handler.post(frameRunnable)
        }

        fun stopLoop() {
            loopRunning = false
            handler.removeCallbacks(frameRunnable)
        }

        fun resetGame() {
            score = 0
            best = WidgetPrefs.getArcadeBest(context, game)
            started = false
            gameOver = false
            lastXpEarned = 0
            isNewRecord = false

            // Runner
            runY = 0f; runVy = 0f; runDist = 0f; runSpawnTimer = 0.8f; runObjs.clear()
            // Rain
            rainPlayerX = 0.5f; rainLives = 3; rainSpawnTimer = 0.5f; drops.clear()
            // Flappy
            flapY = 0.45f; flapVy = 0f; flapSpawnTimer = 0.7f; pipes.clear()
            // Simon
            simonSeq.clear(); simonInputIdx = 0; simonShowing = false; simonLitPanel = -1
            simonStatusMsg = "Toca para comenzar la secuencia"
            // Snake
            snakeBody.clear()
            snakeBody.add(Pair(7, 9)); snakeBody.add(Pair(6, 9)); snakeBody.add(Pair(5, 9))
            snakeDx = 1; snakeDy = 0; nextDx = 1; nextDy = 0; snakeAccumMs = 0L
            spawnSnakeFood()

            syncHud()
            invalidate()
        }

        private fun syncHud() {
            val extra = when (game) {
                ArcadeGameType.RAIN -> "  ·  " + "♥".repeat(rainLives.coerceAtLeast(0))
                ArcadeGameType.SIMON -> "  ·  Ronda ${simonSeq.size}"
                else -> ""
            }
            updateHud("Puntos: $score  ·  Récord: $best$extra")
        }

        private fun triggerGameOver() {
            if (gameOver) return
            gameOver = true
            playTone(4)
            isNewRecord = WidgetPrefs.recordArcadeScore(context, game, score)
            best = WidgetPrefs.getArcadeBest(context, game)
            val xp = when (game) {
                ArcadeGameType.RUNNER -> (score / 6).coerceIn(2, 40)
                ArcadeGameType.RAIN -> (score / 3).coerceIn(2, 40)
                ArcadeGameType.FLAPPY -> (score * 2).coerceIn(2, 45)
                ArcadeGameType.SIMON -> (score * 3).coerceIn(2, 45)
                ArcadeGameType.SNAKE -> (score * 2).coerceIn(2, 45)
            }
            lastXpEarned = if (score > 0) xp else 1
            WidgetPrefs.addXp(context, lastXpEarned)
            syncHud()
        }

        fun steerSnake(dx: Int, dy: Int) {
            if (game != ArcadeGameType.SNAKE) return
            if (gameOver) { resetGame(); return }
            if (!started) started = true
            if (dx == -snakeDx && dy == -snakeDy) return
            nextDx = dx
            nextDy = dy
        }

        private fun spawnSnakeFood() {
            for (attempt in 0..80) {
                val fx = Random.nextInt(snakeGridW)
                val fy = Random.nextInt(snakeGridH)
                if (!snakeBody.contains(Pair(fx, fy))) {
                    snakeFood = Pair(fx, fy)
                    return
                }
            }
        }

        private fun startSimonRound() {
            simonSeq.add(Random.nextInt(4))
            simonInputIdx = 0
            simonShowing = true
            simonShowIdx = 0
            simonLitPanel = -1
            simonTimerMs = 450L
            simonStatusMsg = "Observa la secuencia (${simonSeq.size})..."
            syncHud()
        }

        private fun updateGame(dt: Float, dtMs: Long) {
            if (width <= 0 || height <= 0 || !started || gameOver) return

            when (game) {
                ArcadeGameType.RUNNER -> updateRunner(dt)
                ArcadeGameType.RAIN -> updateRain(dt)
                ArcadeGameType.FLAPPY -> updateFlappy(dt)
                ArcadeGameType.SIMON -> updateSimon(dtMs)
                ArcadeGameType.SNAKE -> updateSnake(dtMs)
            }
        }

        private fun updateRunner(dt: Float) {
            val w = width.toFloat()
            val h = height.toFloat()
            val groundY = h * 0.78f
            val petSize = w * 0.17f
            val speed = w * (0.58f + min(0.55f, score * 0.0028f))

            // Gravity
            runVy += h * 2.65f * dt
            runY += runVy * dt
            if (runY > 0f) { runY = 0f; runVy = 0f }

            runDist += speed * dt
            val distPts = (runDist / (w * 0.22f)).toInt()
            if (distPts > score) { score = distPts; syncHud() }

            runSpawnTimer -= dt
            if (runSpawnTimer <= 0f) {
                val roll = Random.nextInt(100)
                if (roll < 32) {
                    // Floating coin/coffee above jump arc!
                    runObjs.add(RunnerObj(w + 20f, groundY - petSize * (1.25f + Random.nextFloat() * 0.45f), petSize * 0.55f, petSize * 0.55f, 2))
                } else if (roll < 66) {
                    // Red pixel bug on ground
                    runObjs.add(RunnerObj(w + 20f, groundY - petSize * 0.68f, petSize * 0.68f, petSize * 0.68f, 0))
                } else {
                    // Error 404 server block
                    runObjs.add(RunnerObj(w + 20f, groundY - petSize * 0.78f, petSize * 0.72f, petSize * 0.78f, 1))
                }
                runSpawnTimer = (1.15f - min(0.45f, score * 0.0022f)) + Random.nextFloat() * 0.55f
            }

            val petX = w * 0.14f
            val petRect = RectF(
                petX + petSize * 0.18f,
                groundY - petSize + runY + petSize * 0.15f,
                petX + petSize * 0.82f,
                groundY + runY - petSize * 0.08f
            )

            val iter = runObjs.iterator()
            while (iter.hasNext()) {
                val o = iter.next()
                o.x -= speed * dt
                if (o.x + o.w < -20f) { iter.remove(); continue }
                val oRect = RectF(o.x + o.w * 0.12f, o.y + o.h * 0.12f, o.x + o.w * 0.88f, o.y + o.h * 0.88f)
                if (!o.collected && RectF.intersects(petRect, oRect)) {
                    if (o.kind == 2) {
                        o.collected = true
                        score += 5
                        playTone(2)
                        syncHud()
                        iter.remove()
                    } else {
                        triggerGameOver()
                        return
                    }
                }
            }
        }

        private fun updateRain(dt: Float) {
            val w = width.toFloat()
            val h = height.toFloat()
            val petSize = w * 0.18f
            val petY = h * 0.82f

            rainSpawnTimer -= dt
            if (rainSpawnTimer <= 0f) {
                val kind = if (Random.nextInt(100) < 28) 3 else Random.nextInt(3)
                val spd = h * (0.34f + min(0.36f, score * 0.0045f)) * (0.85f + Random.nextFloat() * 0.35f)
                val rx = (0.08f + Random.nextFloat() * 0.84f) * w
                drops.add(DropItem(rx, -petSize * 0.6f, spd, kind))
                rainSpawnTimer = (0.68f - min(0.34f, score * 0.0035f)).coerceAtLeast(0.26f)
            }

            val px = rainPlayerX * w
            val petRect = RectF(px - petSize * 0.42f, petY - petSize * 0.42f, px + petSize * 0.42f, petY + petSize * 0.42f)
            val itemR = petSize * 0.34f

            val iter = drops.iterator()
            while (iter.hasNext()) {
                val d = iter.next()
                d.y += d.vy * dt
                val iRect = RectF(d.x - itemR, d.y - itemR, d.x + itemR, d.y + itemR)
                if (RectF.intersects(petRect, iRect)) {
                    if (d.kind == 3) {
                        rainLives--
                        playTone(4)
                        iter.remove()
                        syncHud()
                        if (rainLives <= 0) { triggerGameOver(); return }
                    } else {
                        score += if (d.kind == 2) 3 else 1
                        playTone(d.kind)
                        iter.remove()
                        syncHud()
                    }
                } else if (d.y > h + itemR * 2) {
                    iter.remove()
                }
            }
        }

        private fun updateFlappy(dt: Float) {
            val w = width.toFloat()
            val h = height.toFloat()
            val petSize = w * 0.15f
            val pipeW = w * 0.17f
            val gapH = h * 0.25f
            val speed = w * 0.42f

            flapVy += 1.85f * dt
            flapY += flapVy * dt

            if (flapY < 0.04f || flapY > 0.94f) {
                triggerGameOver()
                return
            }

            flapSpawnTimer -= dt
            if (flapSpawnTimer <= 0f) {
                val gapCenter = h * (0.28f + Random.nextFloat() * 0.44f)
                pipes.add(PipePair(w + 20f, gapCenter))
                flapSpawnTimer = 1.62f
            }

            val px = w * 0.24f
            val py = flapY * h
            val petRect = RectF(px - petSize * 0.34f, py - petSize * 0.34f, px + petSize * 0.34f, py + petSize * 0.34f)

            val iter = pipes.iterator()
            while (iter.hasNext()) {
                val p = iter.next()
                p.x -= speed * dt
                if (p.x + pipeW < -20f) { iter.remove(); continue }
                val topRect = RectF(p.x, 0f, p.x + pipeW, p.gapY - gapH / 2f)
                val botRect = RectF(p.x, p.gapY + gapH / 2f, p.x + pipeW, h)
                if (RectF.intersects(petRect, topRect) || RectF.intersects(petRect, botRect)) {
                    triggerGameOver()
                    return
                }
                if (!p.scored && p.x + pipeW < px) {
                    p.scored = true
                    score++
                    playTone(1)
                    syncHud()
                }
            }
        }

        private fun updateSimon(dtMs: Long) {
            if (!simonShowing) {
                if (simonLitPanel >= 0) {
                    simonTimerMs -= dtMs
                    if (simonTimerMs <= 0L) simonLitPanel = -1
                }
                return
            }
            simonTimerMs -= dtMs
            if (simonTimerMs > 0L) return

            val stepSpeed = max(210L, 480L - simonSeq.size * 22L)
            if (simonLitPanel >= 0) {
                // Brief dark gap between flashes
                simonLitPanel = -1
                simonShowIdx++
                simonTimerMs = 150L
            } else {
                if (simonShowIdx < simonSeq.size) {
                    simonLitPanel = simonSeq[simonShowIdx]
                    playTone(simonLitPanel)
                    simonTimerMs = stepSpeed
                } else {
                    simonShowing = false
                    simonStatusMsg = "¡Tu turno! Repite (${simonSeq.size})"
                }
            }
        }

        private fun updateSnake(dtMs: Long) {
            snakeAccumMs += dtMs
            val stepMs = max(78L, 170L - score * 3L)
            if (snakeAccumMs < stepMs) return
            snakeAccumMs -= stepMs

            snakeDx = nextDx
            snakeDy = nextDy
            val head = snakeBody.first()
            val nx = head.first + snakeDx
            val ny = head.second + snakeDy

            if (nx < 0 || nx >= snakeGridW || ny < 0 || ny >= snakeGridH || snakeBody.contains(Pair(nx, ny))) {
                triggerGameOver()
                return
            }
            snakeBody.add(0, Pair(nx, ny))
            if (nx == snakeFood.first && ny == snakeFood.second) {
                score++
                playTone(2)
                spawnSnakeFood()
                syncHud()
            } else {
                snakeBody.removeAt(snakeBody.lastIndex)
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (gameOver) {
                if (event.action == MotionEvent.ACTION_DOWN) resetGame()
                return true
            }

            when (game) {
                ArcadeGameType.RUNNER -> {
                    if (event.action == MotionEvent.ACTION_DOWN) {
                        if (!started) started = true
                        if (runY >= -2f) {
                            runVy = -height * 1.15f
                            playTone(0)
                        }
                    }
                }
                ArcadeGameType.RAIN -> {
                    if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
                        if (!started) started = true
                        if (width > 0) {
                            rainPlayerX = (event.x / width.toFloat()).coerceIn(0.08f, 0.92f)
                        }
                    }
                }
                ArcadeGameType.FLAPPY -> {
                    if (event.action == MotionEvent.ACTION_DOWN) {
                        if (!started) started = true
                        flapVy = -0.58f
                        playTone(0)
                    }
                }
                ArcadeGameType.SIMON -> {
                    if (event.action == MotionEvent.ACTION_DOWN) {
                        if (!started) {
                            started = true
                            startSimonRound()
                            return true
                        }
                        if (simonShowing) return true
                        val col = if (event.x < width / 2f) 0 else 1
                        val row = if (event.y < height / 2f) 0 else 1
                        val panel = row * 2 + col
                        simonLitPanel = panel
                        simonTimerMs = 190L
                        playTone(panel)

                        if (simonSeq.getOrNull(simonInputIdx) == panel) {
                            simonInputIdx++
                            if (simonInputIdx >= simonSeq.size) {
                                score = simonSeq.size
                                syncHud()
                                startSimonRound()
                            }
                        } else {
                            triggerGameOver()
                        }
                    }
                }
                ArcadeGameType.SNAKE -> {
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            swipeStartX = event.x
                            swipeStartY = event.y
                            if (!started) started = true
                        }
                        MotionEvent.ACTION_UP -> {
                            val dx = event.x - swipeStartX
                            val dy = event.y - swipeStartY
                            if (abs(dx) > 28f || abs(dy) > 28f) {
                                if (abs(dx) > abs(dy)) steerSnake(if (dx > 0) 1 else -1, 0)
                                else steerSnake(0, if (dy > 0) 1 else -1)
                            }
                        }
                    }
                }
            }
            return true
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            when (game) {
                ArcadeGameType.RUNNER -> drawRunner(canvas, w, h)
                ArcadeGameType.RAIN -> drawRain(canvas, w, h)
                ArcadeGameType.FLAPPY -> drawFlappy(canvas, w, h)
                ArcadeGameType.SIMON -> drawSimon(canvas, w, h)
                ArcadeGameType.SNAKE -> drawSnake(canvas, w, h)
            }

            if (!started && !gameOver && game != ArcadeGameType.SIMON) {
                drawOverlayCard(
                    canvas, w, h,
                    game.title,
                    when (game) {
                        ArcadeGameType.RUNNER -> "Toca la pantalla para saltar"
                        ArcadeGameType.RAIN -> "Arrastra tu dedo para atrapar comida"
                        ArcadeGameType.FLAPPY -> "Toca para volar entre servidores"
                        ArcadeGameType.SNAKE -> "Desliza o usa las flechas de abajo"
                        else -> "Toca para iniciar"
                    },
                    "¡TOCA PARA EMPEZAR!"
                )
            } else if (gameOver) {
                val recStr = if (isNewRecord) "🏆 ¡NUEVO RÉCORD: $score!" else "Puntaje: $score  ·  Récord: $best"
                drawOverlayCard(
                    canvas, w, h,
                    "FIN DE LA PARTIDA",
                    "$recStr\n+$lastXpEarned XP · ${game.medalFor(best)}",
                    "TOCA PARA REINTENTAR"
                )
            }
        }

        private fun drawRunner(canvas: Canvas, w: Float, h: Float) {
            canvas.drawColor(Color.parseColor("#111526"))
            val groundY = h * 0.78f
            // Subtle pixel floor
            paint.color = Color.parseColor("#1D243C")
            canvas.drawRect(0f, groundY, w, h, paint)
            paint.color = Color.parseColor("#DA7757")
            canvas.drawRect(0f, groundY, w, groundY + 6f, paint)

            // Scrolling floor dashes
            paint.color = Color.parseColor("#33416B")
            val dashOff = ((runDist % 90f))
            var dx = -dashOff
            while (dx < w) {
                canvas.drawRect(dx, groundY + 26f, dx + 38f, groundY + 34f, paint)
                dx += 90f
            }

            // Obstacles & coins
            for (o in runObjs) {
                val rect = Rect(o.x.toInt(), o.y.toInt(), (o.x + o.w).toInt(), (o.y + o.h).toInt())
                when (o.kind) {
                    0 -> canvas.drawBitmap(bugBmp, null, rect, crispPaint)
                    2 -> canvas.drawBitmap(coinBmp, null, rect, crispPaint)
                    else -> {
                        paint.color = Color.parseColor("#BE123C")
                        canvas.drawRoundRect(RectF(rect), 12f, 12f, paint)
                        paint.color = Color.parseColor("#FDA4AF")
                        paint.style = Paint.Style.STROKE; paint.strokeWidth = 4f
                        canvas.drawRoundRect(RectF(rect), 12f, 12f, paint)
                        paint.style = Paint.Style.FILL
                        textPaint.color = Color.WHITE; textPaint.textSize = o.h * 0.34f
                        canvas.drawText("404", o.x + o.w / 2f, o.y + o.h * 0.62f, textPaint)
                    }
                }
            }

            // Player mascot
            val petSize = w * 0.17f
            val petX = w * 0.14f
            val fIdx = if (runY < -4f) 5 else ((tick / 5) % 5)
            val bmp = petFrames[fIdx % petFrames.size]
            canvas.drawBitmap(bmp, null, Rect(petX.toInt(), (groundY - petSize + runY).toInt(), (petX + petSize).toInt(), (groundY + runY).toInt()), crispPaint)
        }

        private fun drawRain(canvas: Canvas, w: Float, h: Float) {
            canvas.drawColor(Color.parseColor("#0F1F24"))
            paint.color = Color.parseColor("#19343B")
            canvas.drawRect(0f, h * 0.88f, w, h, paint)

            val petSize = w * 0.18f
            val itemR = petSize * 0.38f
            for (d in drops) {
                val b = when (d.kind) {
                    0 -> coffeeBmp; 1 -> tacoBmp; 2 -> ramBmp; else -> virusBmp
                }
                canvas.drawBitmap(b, null, Rect((d.x - itemR).toInt(), (d.y - itemR).toInt(), (d.x + itemR).toInt(), (d.y + itemR).toInt()), crispPaint)
            }

            val px = rainPlayerX * w
            val py = h * 0.82f
            val bmp = petFrames[(tick / 6) % petFrames.size]
            canvas.drawBitmap(bmp, null, Rect((px - petSize / 2f).toInt(), (py - petSize / 2f).toInt(), (px + petSize / 2f).toInt(), (py + petSize / 2f).toInt()), crispPaint)
        }

        private fun drawFlappy(canvas: Canvas, w: Float, h: Float) {
            canvas.drawColor(Color.parseColor("#12152E"))
            val pipeW = w * 0.17f
            val gapH = h * 0.25f

            for (p in pipes) {
                paint.color = Color.parseColor("#3730A3")
                canvas.drawRect(p.x, 0f, p.x + pipeW, p.gapY - gapH / 2f, paint)
                canvas.drawRect(p.x, p.gapY + gapH / 2f, p.x + pipeW, h, paint)
                // Glowing server rack LEDs!
                paint.color = Color.parseColor("#818CF8")
                canvas.drawRect(p.x - 6f, p.gapY - gapH / 2f - 22f, p.x + pipeW + 6f, p.gapY - gapH / 2f, paint)
                canvas.drawRect(p.x - 6f, p.gapY + gapH / 2f, p.x + pipeW + 6f, p.gapY + gapH / 2f + 22f, paint)
            }

            val petSize = w * 0.15f
            val px = w * 0.24f
            val py = flapY * h
            val bmp = petFrames[if (flapVy < 0f) 5 else 0]
            canvas.drawBitmap(bmp, null, Rect((px - petSize / 2f).toInt(), (py - petSize / 2f).toInt(), (px + petSize / 2f).toInt(), (py + petSize / 2f).toInt()), crispPaint)

            // Big score watermark
            textPaint.color = Color.argb(180, 255, 255, 255)
            textPaint.textSize = w * 0.13f
            canvas.drawText(score.toString(), w / 2f, h * 0.14f, textPaint)
        }

        private fun drawSimon(canvas: Canvas, w: Float, h: Float) {
            canvas.drawColor(Color.parseColor("#10121E"))
            val pad = w * 0.045f
            val topOff = h * 0.12f
            val pw = (w - pad * 3f) / 2f
            val ph = (h - topOff - pad * 3f) / 2f

            val colorsDim = intArrayOf(
                Color.parseColor("#6B3627"), Color.parseColor("#0B5442"),
                Color.parseColor("#3B3782"), Color.parseColor("#23347A")
            )
            val colorsLit = intArrayOf(
                Color.parseColor("#F97316"), Color.parseColor("#10B981"),
                Color.parseColor("#8B5CF6"), Color.parseColor("#3B82F6")
            )
            val labels = arrayOf("Coralín", "Mentabot", "Nova", "Baleo")

            textPaint.color = Color.parseColor("#FACC15")
            textPaint.textSize = w * 0.046f
            canvas.drawText(simonStatusMsg, w / 2f, topOff * 0.65f, textPaint)

            for (i in 0..3) {
                val r = i / 2
                val c = i % 2
                val x0 = pad + c * (pw + pad)
                val y0 = topOff + pad + r * (ph + pad)
                val lit = (simonLitPanel == i)
                paint.color = if (lit) colorsLit[i] else colorsDim[i]
                canvas.drawRoundRect(RectF(x0, y0, x0 + pw, y0 + ph), 28f, 28f, paint)
                if (lit) {
                    paint.style = Paint.Style.STROKE; paint.strokeWidth = 8f; paint.color = Color.WHITE
                    canvas.drawRoundRect(RectF(x0, y0, x0 + pw, y0 + ph), 28f, 28f, paint)
                    paint.style = Paint.Style.FILL
                }
                val spSize = (min(pw, ph) * 0.56f).toInt()
                val cx = (x0 + pw / 2f).toInt()
                val cy = (y0 + ph * 0.44f).toInt()
                canvas.drawBitmap(simonBmps[i], null, Rect(cx - spSize / 2, cy - spSize / 2, cx + spSize / 2, cy + spSize / 2), crispPaint)
                textPaint.color = Color.WHITE
                textPaint.textSize = w * 0.042f
                canvas.drawText(labels[i], x0 + pw / 2f, y0 + ph * 0.86f, textPaint)
            }
        }

        private fun drawSnake(canvas: Canvas, w: Float, h: Float) {
            val lcd = WidgetPrefs.isSnakeLcd(context)
            val bgColor = Color.parseColor(if (lcd) "#9BBC0F" else "#0E101E")
            val gridColor = Color.parseColor(if (lcd) "#8BAC0F" else "#1D2036")
            val headColor = Color.parseColor(if (lcd) "#0F380F" else "#C084FC")
            val bodyColor = Color.parseColor(if (lcd) "#306230" else "#6366F1")
            val foodColor = Color.parseColor(if (lcd) "#0F380F" else "#FACC15")

            canvas.drawColor(bgColor)
            val cell = min(w / snakeGridW, h / snakeGridH)
            val ox = (w - cell * snakeGridW) / 2f
            val oy = (h - cell * snakeGridH) / 2f

            // Subtle pixel grid
            paint.color = gridColor; paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.5f
            for (x in 0..snakeGridW) canvas.drawLine(ox + x * cell, oy, ox + x * cell, oy + snakeGridH * cell, paint)
            for (y in 0..snakeGridH) canvas.drawLine(ox, oy + y * cell, ox + snakeGridW * cell, oy + y * cell, paint)
            paint.style = Paint.Style.FILL

            // Food
            val fx = ox + snakeFood.first * cell
            val fy = oy + snakeFood.second * cell
            paint.color = foodColor
            canvas.drawRoundRect(RectF(fx + 3f, fy + 3f, fx + cell - 3f, fy + cell - 3f), 8f, 8f, paint)

            // Snake body
            snakeBody.forEachIndexed { idx, seg ->
                val sx = ox + seg.first * cell
                val sy = oy + seg.second * cell
                paint.color = if (idx == 0) headColor else bodyColor
                canvas.drawRoundRect(RectF(sx + 2f, sy + 2f, sx + cell - 2f, sy + cell - 2f), 6f, 6f, paint)
            }
        }

        private fun drawOverlayCard(canvas: Canvas, w: Float, h: Float, title: String, body: String, cta: String) {
            paint.color = Color.argb(185, 10, 12, 22)
            canvas.drawRect(0f, 0f, w, h, paint)

            val cw = w * 0.84f
            val ch = h * 0.34f
            val rect = RectF((w - cw) / 2f, (h - ch) / 2f, (w + cw) / 2f, (h + ch) / 2f)
            paint.color = Color.parseColor("#1E2134")
            canvas.drawRoundRect(rect, 28f, 28f, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 4f; paint.color = Color.parseColor("#8A85FF")
            canvas.drawRoundRect(rect, 28f, 28f, paint)
            paint.style = Paint.Style.FILL

            textPaint.color = Color.WHITE; textPaint.textSize = w * 0.062f
            canvas.drawText(title, w / 2f, rect.top + ch * 0.28f, textPaint)

            textPaint.color = Color.parseColor("#D0D6EE"); textPaint.textSize = w * 0.040f
            val lines = body.split("\n")
            lines.forEachIndexed { idx, ln ->
                canvas.drawText(ln, w / 2f, rect.top + ch * (0.50f + idx * 0.14f), textPaint)
            }

            textPaint.color = Color.parseColor("#FACC15"); textPaint.textSize = w * 0.044f
            canvas.drawText(cta, w / 2f, rect.bottom - ch * 0.14f, textPaint)
        }
    }

    companion object {
        const val EXTRA_GAME_KEY = "arcade_game_key"
    }
}

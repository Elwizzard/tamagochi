package com.elwizzard.pixelbot

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

class TamagotchiWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = TamagotchiEngine()

    private inner class TamagotchiEngine : Engine() {

        private data class PetWalker(
            val mascot: MascotType,
            var x: Float,
            var y: Float,
            var vx: Float,
            var vy: Float = 0f,
            var hopFrames: Int = 0,
            var greetCooldown: Int = 0,
            var animPhase: Int = 0,
            var frames: List<Bitmap> = emptyList()
        )

        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var width = 1080
        private var height = 2400
        private var tick = 0
        private val pets = mutableListOf<PetWalker>()
        private var bgSceneBmp: Bitmap? = null
        private var loadedSceneKey: String = ""
        private var tapRippleX = -1f
        private var tapRippleY = -1f
        private var tapRippleLife = 0

        private val starXs = FloatArray(45) { Random.nextFloat() }
        private val starYs = FloatArray(45) { Random.nextFloat() * 0.78f }
        private val starSizes = FloatArray(45) { Random.nextFloat() * 4f + 2f }

        private val crispPaint = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
        private val fxPaint = Paint().apply { isAntiAlias = true }
        private val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#FF6B9B")
            textSize = 42f
            textAlign = Paint.Align.CENTER
        }

        private val drawLoop = object : Runnable {
            override fun run() {
                if (!visible) return
                stepPhysics()
                drawFrame()
                handler.postDelayed(this, 33L) // ~30 FPS, pauses immediately when screen off/hidden
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            initPets()
        }

        private fun initPets() {
            pets.clear()
            val evo = WidgetPrefs.getGlobalEvolution(this@TamagotchiWallpaperService)
            val acc = WidgetPrefs.getGlobalAccessory(this@TamagotchiWallpaperService)
            val roster = mutableListOf(MascotType.CLAUDE, MascotType.CHATGPT, MascotType.GEMINI)
            if (WidgetPrefs.hasCustomPet(this@TamagotchiWallpaperService)) {
                roster.add(MascotType.CUSTOM)
            }
            roster.forEachIndexed { i, m ->
                val fr = SpriteComposer.buildDynamicFrames(
                    this@TamagotchiWallpaperService, m, SkinType.STICKER, evo, acc
                )
                val startX = 180f + i * 240f
                val floorY = height * (0.68f + (i % 2) * 0.08f)
                val speed = if (i % 2 == 0) 3.4f else -3.0f
                pets.add(PetWalker(m, startX, floorY, speed, animPhase = i * 4, frames = fr))
            }
        }

        private fun refreshBgIfNeeded() {
            val scene = WidgetPrefs.getWallpaperScene(this@TamagotchiWallpaperService)
            if (scene.key != loadedSceneKey) {
                loadedSceneKey = scene.key
                bgSceneBmp = if (scene.bgResId != 0) {
                    val opts = BitmapFactory.Options().apply { inScaled = false }
                    BitmapFactory.decodeResource(resources, scene.bgResId, opts)
                } else null
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
            super.onSurfaceChanged(holder, format, w, h)
            width = w.coerceAtLeast(1)
            height = h.coerceAtLeast(1)
            pets.forEachIndexed { i, p ->
                p.x = (width * (0.2f + 0.22f * i)).coerceIn(80f, width - 80f)
                p.y = height * (0.68f + (i % 2) * 0.08f)
            }
        }

        override fun onVisibilityChanged(isVisible: Boolean) {
            visible = isVisible
            handler.removeCallbacks(drawLoop)
            if (visible) {
                refreshBgIfNeeded()
                initPets()
                handler.post(drawLoop)
            }
        }

        override fun onTouchEvent(event: MotionEvent) {
            if (event.action == MotionEvent.ACTION_DOWN) {
                val tx = event.x
                val ty = event.y
                tapRippleX = tx
                tapRippleY = ty
                tapRippleLife = 18
                for (p in pets) {
                    p.hopFrames = 18
                    p.vy = -17f
                    // Walk toward tap!
                    val dir = if (tx > p.x) 1f else -1f
                    p.vx = dir * (abs(p.vx).coerceIn(3.0f, 5.2f))
                }
            }
            super.onTouchEvent(event)
        }

        override fun onDestroy() {
            visible = false
            handler.removeCallbacks(drawLoop)
            super.onDestroy()
        }

        private fun stepPhysics() {
            tick++
            val petSize = (width * 0.19f).coerceIn(130f, 220f)
            val margin = petSize * 0.55f

            for (i in pets.indices) {
                val p = pets[i]
                val floorY = height * (0.68f + (i % 2) * 0.08f)
                p.x += p.vx
                if (p.x < margin) {
                    p.x = margin
                    p.vx = abs(p.vx)
                } else if (p.x > width - margin) {
                    p.x = width - margin
                    p.vx = -abs(p.vx)
                }

                // Gravity hop
                if (p.hopFrames > 0 || p.y < floorY) {
                    p.y += p.vy
                    p.vy += 1.5f
                    if (p.y >= floorY) {
                        p.y = floorY
                        p.vy = 0f
                    }
                    if (p.hopFrames > 0) p.hopFrames--
                }
                if (p.greetCooldown > 0) p.greetCooldown--
                if (Random.nextInt(140) == 0 && p.hopFrames == 0) {
                    p.hopFrames = 14
                    p.vy = -14f
                }
            }

            // Friendly greeting hop when two pets cross paths!
            for (i in pets.indices) {
                for (j in i + 1 until pets.size) {
                    val a = pets[i]
                    val b = pets[j]
                    if (abs(a.x - b.x) < 110f && a.greetCooldown == 0 && b.greetCooldown == 0) {
                        a.hopFrames = 16; a.vy = -15f; a.greetCooldown = 90
                        b.hopFrames = 16; b.vy = -15f; b.greetCooldown = 90
                    }
                }
            }

            if (tapRippleLife > 0) tapRippleLife--
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas() ?: return
                drawBackground(canvas)

                val petSize = (width * 0.19f).coerceIn(130f, 220f).toInt()
                val half = petSize / 2

                // Subtle ground shadow + crisp pets
                for (p in pets) {
                    val frames = p.frames
                    if (frames.isEmpty()) continue
                    val fIdx = if (p.hopFrames > 0) 5 else ((tick / 6 + p.animPhase) % 5)
                    val bmp = frames[fIdx % frames.size]

                    // Soft floor shadow
                    fxPaint.style = Paint.Style.FILL
                    fxPaint.color = Color.argb(90, 0, 0, 0)
                    val shW = (half * 0.72f)
                    canvas.drawOval(p.x - shW, p.y + half - 18f, p.x + shW, p.y + half + 4f, fxPaint)

                    val dst = Rect((p.x - half).toInt(), (p.y - half).toInt(), (p.x + half).toInt(), (p.y + half).toInt())
                    canvas.drawBitmap(bmp, null, dst, crispPaint)

                    if (p.hopFrames > 6) {
                        canvas.drawText("♥", p.x, p.y - half - 10f, textPaint)
                    }
                }

                // Touch ripple feedback
                if (tapRippleLife > 0 && tapRippleX >= 0f) {
                    fxPaint.style = Paint.Style.STROKE
                    fxPaint.strokeWidth = 5f
                    val radius = (20 - tapRippleLife) * 8f
                    fxPaint.color = Color.argb((tapRippleLife * 12).coerceIn(0, 220), 138, 133, 255)
                    canvas.drawCircle(tapRippleX, tapRippleY, radius, fxPaint)
                }
            } catch (_: Exception) {
            } finally {
                if (canvas != null) {
                    try { holder.unlockCanvasAndPost(canvas) } catch (_: Exception) { }
                }
            }
        }

        private fun drawBackground(canvas: Canvas) {
            val sceneBmp = bgSceneBmp
            if (sceneBmp != null) {
                canvas.drawBitmap(sceneBmp, null, Rect(0, 0, width, height), crispPaint)
                // Darken slightly so home icons & pets remain super legible
                fxPaint.style = Paint.Style.FILL
                fxPaint.color = Color.argb(85, 10, 12, 22)
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fxPaint)
            } else {
                fxPaint.style = Paint.Style.FILL
                fxPaint.shader = LinearGradient(
                    0f, 0f, 0f, height.toFloat(),
                    intArrayOf(Color.parseColor("#0D1021"), Color.parseColor("#181633"), Color.parseColor("#11131E")),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fxPaint)
                fxPaint.shader = null
            }

            // Twinkling pixel stars
            fxPaint.style = Paint.Style.FILL
            for (i in starXs.indices) {
                val alpha = (110 + 130 * sin((tick * 0.08 + i * 1.3))).toInt().coerceIn(40, 250)
                fxPaint.color = Color.argb(alpha, 215, 230, 255)
                val sx = starXs[i] * width
                val sy = starYs[i] * height
                val sz = starSizes[i]
                canvas.drawRect(sx, sy, sx + sz, sy + sz, fxPaint)
            }
        }
    }
}

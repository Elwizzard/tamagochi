package com.elwizzard.pixelbot

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import kotlin.math.abs

object SpriteComposer {

    private const val DYN_SIZE = 120 // 120x120 ARGB_8888 * 6 frames = 345 KB (safely under 1 MB Binder limit!)

    private fun decodeCrisp(context: Context, resId: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        return BitmapFactory.decodeResource(context.resources, resId, opts)
    }

    fun loadCustomPetBitmap(context: Context): Bitmap? {
        val file = WidgetPrefs.customPetFile(context)
        if (!file.exists()) return null
        return BitmapFactory.decodeFile(file.absolutePath)
    }

    /**
     * Composes a single crisp frame for Wardrobe preview, Live Wallpaper, or Shimeji.
     */
    fun renderSinglePreview(
        context: Context,
        mascot: MascotType,
        skin: SkinType,
        evolution: EvolutionStage,
        accessory: AccessoryType,
        pose: String = "idle_up",
        size: Int = 160
    ): Bitmap {
        if (evolution == EvolutionStage.EGG) {
            val egg = decodeCrisp(context, R.drawable.evo_egg_0)
            return if (egg != null) Bitmap.createScaledBitmap(egg, size, size, false)
            else Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        }

        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint().apply { isFilterBitmap = false; isAntiAlias = false }

        val baseBmp: Bitmap? = if (mascot == MascotType.CUSTOM && WidgetPrefs.hasCustomPet(context)) {
            loadCustomPetBitmap(context)
        } else {
            decodeCrisp(context, FlipperResolver.coreSpriteRes(mascot, skin, pose))
        }

        if (baseBmp != null) {
            val scale = if (evolution == EvolutionStage.BABY) 0.72f else 1.0f
            val drawW = (size * scale).toInt()
            val drawH = (size * scale).toInt()
            val left = (size - drawW) / 2
            val top = if (evolution == EvolutionStage.BABY) (size - drawH - size / 14) else 0

            val drawPaint = Paint(paint)
            if (evolution == EvolutionStage.GOLDEN) {
                val cm = ColorMatrix(floatArrayOf(
                    1.18f, 0.25f, 0.0f,  0f, 34f,
                    0.18f, 1.02f, 0.0f,  0f, 18f,
                    0.0f,  0.05f, 0.35f, 0f, -15f,
                    0f,    0f,    0f,    1f, 0f
                ))
                drawPaint.colorFilter = ColorMatrixColorFilter(cm)
            }
            canvas.drawBitmap(baseBmp, null, Rect(left, top, left + drawW, top + drawH), drawPaint)

            // Draw accessory tracking pose offset
            if (accessory != AccessoryType.NONE && accessory.resId != 0) {
                val accBmp = decodeCrisp(context, accessory.resId)
                if (accBmp != null) {
                    val yShift = when (pose) {
                        "jump_peak" -> -(size * 0.11f).toInt()
                        "idle_down" -> (size * 0.015f).toInt()
                        else -> 0
                    }
                    val xShift = when (pose) {
                        "step_l" -> -(size * 0.012f).toInt()
                        "step_r" -> (size * 0.012f).toInt()
                        else -> 0
                    }
                    canvas.drawBitmap(
                        accBmp, null,
                        Rect(left + xShift, top + yShift, left + drawW + xShift, top + drawH + yShift),
                        paint
                    )
                }
            }

            // Extra subtle golden sparkles when Golden evolution is active
            if (evolution == EvolutionStage.GOLDEN && accessory != AccessoryType.AURA) {
                decodeCrisp(context, R.drawable.acc_aura)?.let { aura ->
                    canvas.drawBitmap(aura, null, Rect(0, 0, size, size), paint)
                }
            }
        }
        return out
    }

    /**
     * Generates 6 smooth frames for RemoteViews dynamic ViewFlipper (Accessories, Evolution, Custom Pet).
     */
    fun buildDynamicFrames(
        context: Context,
        mascot: MascotType,
        skin: SkinType,
        evolution: EvolutionStage,
        accessory: AccessoryType
    ): List<Bitmap> {
        if (mascot == MascotType.CUSTOM && WidgetPrefs.hasCustomPet(context) && evolution != EvolutionStage.EGG) {
            return buildCustomPetFrames(context, evolution, accessory)
        }
        val poses = listOf("idle_up", "idle_down", "blink", "step_l", "step_r", "jump_peak")
        return poses.map { p ->
            renderSinglePreview(context, mascot, skin, evolution, accessory, p, DYN_SIZE)
        }
    }

    /**
     * Animates a user-uploaded gallery image (breathing squash, tilt waddle, happy hop!)
     */
    private fun buildCustomPetFrames(
        context: Context,
        evolution: EvolutionStage,
        accessory: AccessoryType
    ): List<Bitmap> {
        val src = loadCustomPetBitmap(context) ?: return List(6) {
            Bitmap.createBitmap(DYN_SIZE, DYN_SIZE, Bitmap.Config.ARGB_8888)
        }
        val accBmp = if (accessory != AccessoryType.NONE && accessory.resId != 0) decodeCrisp(context, accessory.resId) else null
        val paint = Paint().apply { isFilterBitmap = false }
        if (evolution == EvolutionStage.GOLDEN) {
            val cm = ColorMatrix(floatArrayOf(
                1.18f, 0.25f, 0.0f,  0f, 34f,
                0.18f, 1.02f, 0.0f,  0f, 18f,
                0.0f,  0.05f, 0.35f, 0f, -15f,
                0f,    0f,    0f,    1f, 0f
            ))
            paint.colorFilter = ColorMatrixColorFilter(cm)
        }

        // 6 lively Tamagotchi motion keyframes: (scaleX, scaleY, dx, dy)
        val baseScale = if (evolution == EvolutionStage.BABY) 0.68f else 0.84f
        val keyframes = listOf(
            floatArrayOf(1.00f, 1.00f,  0f,  0f),
            floatArrayOf(1.04f, 0.94f,  0f,  4f),
            floatArrayOf(1.00f, 1.00f, -4f, -2f),
            floatArrayOf(1.00f, 1.00f,  4f, -2f),
            floatArrayOf(1.06f, 0.90f,  0f,  6f),
            floatArrayOf(0.96f, 1.06f,  0f, -14f)
        )
        return keyframes.map { kf ->
            val out = Bitmap.createBitmap(DYN_SIZE, DYN_SIZE, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val w = (DYN_SIZE * baseScale * kf[0]).toInt()
            val h = (DYN_SIZE * baseScale * kf[1]).toInt()
            val cx = DYN_SIZE / 2 + kf[2].toInt()
            val bottom = (DYN_SIZE * 0.90f).toInt() + kf[3].toInt()
            val dst = Rect(cx - w / 2, bottom - h, cx + w / 2, bottom)
            canvas.drawBitmap(src, null, dst, paint)
            if (accBmp != null) {
                canvas.drawBitmap(accBmp, null, Rect(0, kf[3].toInt() - 4, DYN_SIZE, DYN_SIZE + kf[3].toInt() - 4), Paint().apply { isFilterBitmap = false })
            }
            out
        }
    }

    /**
     * Generates 6 feeding frames for Console Retro (pixel food drops from top and mascot chomps happily!).
     */
    fun buildFeedingFrames(context: Context, mascot: MascotType, foodIndex: Int, isLcd: Boolean): List<Bitmap> {
        val foodRes = when (foodIndex % 3) {
            0 -> R.drawable.food_coffee
            1 -> R.drawable.food_taco
            else -> R.drawable.food_ram
        }
        val foodBmp = decodeCrisp(context, foodRes)
        val skin = if (isLcd) SkinType.MONO else SkinType.STICKER
        val poses = listOf("idle_up", "idle_up", "idle_down", "jump_peak", "idle_down", "jump_peak")
        val foodYs = listOf(-12, 16, 44, -999, -999, -999)
        val paint = Paint().apply { isFilterBitmap = false }

        return List(6) { i ->
            val out = renderSinglePreview(
                context, mascot, skin, EvolutionStage.NORMAL, AccessoryType.NONE, poses[i], DYN_SIZE
            )
            val canvas = Canvas(out)
            val fy = foodYs[i]
            if (foodBmp != null && fy > -100) {
                val fs = 46
                val fx = (DYN_SIZE - fs) / 2
                canvas.drawBitmap(foodBmp, null, Rect(fx, fy, fx + fs, fy + fs), paint)
            }
            out
        }
    }

    /**
     * Processes a user-picked image from Gallery: resizes to 160x160, optionally removes solid
     * corner background via flood-fill, and optionally adds a crisp white sticker outline!
     */
    fun processGalleryImage(src: Bitmap, removeBg: Boolean, addOutline: Boolean): Bitmap {
        val target = 160
        val inner = 132
        val aspect = src.width.toFloat() / src.height.coerceAtLeast(1).toFloat()
        val nw = if (aspect >= 1f) inner else (inner * aspect).toInt().coerceAtLeast(1)
        val nh = if (aspect >= 1f) (inner / aspect).toInt().coerceAtLeast(1) else inner

        val scaled = Bitmap.createScaledBitmap(src, nw, nh, true)
        val work = Bitmap.createBitmap(target, target, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(work)
        val ox = (target - nw) / 2
        val oy = (target - nh) / 2
        canvas.drawBitmap(scaled, ox.toFloat(), oy.toFloat(), null)

        val pixels = IntArray(target * target)
        work.getPixels(pixels, 0, target, 0, 0, target, target)

        if (removeBg) {
            // Sample top-left pixel of the actual scaled image (ox, oy)
            val bgPixel = pixels[oy * target + ox]
            if (Color.alpha(bgPixel) > 200) {
                val bgR = Color.red(bgPixel)
                val bgG = Color.green(bgPixel)
                val bgB = Color.blue(bgPixel)
                val tol = 46

                val visited = BooleanArray(target * target)
                val queue = IntArray(target * target)
                var head = 0
                var tail = 0

                fun tryPush(x: Int, y: Int) {
                    if (x < 0 || x >= target || y < 0 || y >= target) return
                    val idx = y * target + x
                    if (visited[idx]) return
                    val c = pixels[idx]
                    val a = Color.alpha(c)
                    val similar = a < 25 || (
                        abs(Color.red(c) - bgR) <= tol &&
                        abs(Color.green(c) - bgG) <= tol &&
                        abs(Color.blue(c) - bgB) <= tol
                    )
                    if (similar) {
                        visited[idx] = true
                        pixels[idx] = Color.TRANSPARENT
                        queue[tail++] = idx
                    }
                }

                // Flood fill from all 4 image corners
                for (x in 0 until target) {
                    tryPush(x, 0)
                    tryPush(x, target - 1)
                }
                for (y in 0 until target) {
                    tryPush(0, y)
                    tryPush(target - 1, y)
                }
                while (head < tail) {
                    val cur = queue[head++]
                    val cx = cur % target
                    val cy = cur / target
                    tryPush(cx + 1, cy)
                    tryPush(cx - 1, cy)
                    tryPush(cx, cy + 1)
                    tryPush(cx, cy - 1)
                }
            }
        }

        if (addOutline) {
            val outPixels = pixels.copyOf()
            val radius = 4
            val r2 = radius * radius
            for (y in 0 until target) {
                for (x in 0 until target) {
                    val idx = y * target + x
                    if (Color.alpha(pixels[idx]) < 40) {
                        var nearFg = false
                        loop@ for (dy in -radius..radius) {
                            val ny = y + dy
                            if (ny < 0 || ny >= target) continue
                            for (dx in -radius..radius) {
                                if (dx * dx + dy * dy > r2) continue
                                val nx = x + dx
                                if (nx < 0 || nx >= target) continue
                                if (Color.alpha(pixels[ny * target + nx]) > 140) {
                                    nearFg = true
                                    break@loop
                                }
                            }
                        }
                        if (nearFg) {
                            outPixels[idx] = Color.WHITE
                        }
                    }
                }
            }
            work.setPixels(outPixels, 0, target, 0, 0, target, target)
        } else {
            work.setPixels(pixels, 0, target, 0, 0, target, target)
        }
        return work
    }
}

package com.elwizzard.pixelbot

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import kotlin.math.abs

class ShimejiOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var petView: ShimejiView? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private val handler = Handler(Looper.getMainLooper())

    private var frames: List<Bitmap> = emptyList()
    private var screenW = 1080
    private var screenH = 2200
    private var petSizePx = 156
    private var posX = 120f
    private var posY = 1800f
    private var vx = 3.2f
    private var vy = 0f
    private var isDragging = false
    private var hopTicks = 0
    private var tick = 0

    private val loop = object : Runnable {
        override fun run() {
            stepShimeji()
            petView?.invalidate()
            handler.postDelayed(this, 36L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            WidgetPrefs.setShimejiRunning(this, false)
            stopSelf()
            return START_NOT_STICKY
        }
        startAsForeground()
        setupOverlay()
        WidgetPrefs.setShimejiRunning(this, true)
        return START_STICKY
    }

    private fun startAsForeground() {
        val chId = "shimeji_overlay_channel"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ch = NotificationChannel(chId, "Mascota Flotante PixelBot", NotificationManager.IMPORTANCE_MIN)
        ch.setShowBadge(false)
        nm.createNotificationChannel(ch)

        val stopIntent = Intent(this, ShimejiOverlayService::class.java).apply { action = ACTION_STOP }
        val stopPi = PendingIntent.getService(
            this, 77, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = Notification.Builder(this, chId)
            .setSmallIcon(R.drawable.ic_tile_tamagotchi)
            .setContentTitle("PixelBot Flotante activo")
            .setContentText("Toca aquí para ocultar la mascota flotante")
            .setOngoing(true)
            .setContentIntent(stopPi)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun setupOverlay() {
        val mascot = WidgetPrefs.getShimejiMascot(this)
        val evo = WidgetPrefs.getGlobalEvolution(this)
        val acc = WidgetPrefs.getGlobalAccessory(this)
        frames = SpriteComposer.buildDynamicFrames(this, mascot, SkinType.STICKER, evo, acc)

        if (petView != null) {
            petView?.invalidate()
            return
        }

        val dm = resources.displayMetrics
        screenW = dm.widthPixels
        screenH = dm.heightPixels
        petSizePx = (dm.density * 68f).toInt().coerceIn(120, 220)
        posX = screenW * 0.25f
        posY = screenH - petSizePx - dm.density * 64f

        val params = WindowManager.LayoutParams(
            petSizePx,
            petSizePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = posX.toInt()
            y = posY.toInt()
        }
        overlayParams = params
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val view = ShimejiView(this)
        petView = view
        windowManager?.addView(view, params)
        handler.removeCallbacks(loop)
        handler.post(loop)
    }

    private fun stepShimeji() {
        tick++
        if (isDragging) return
        val floorY = screenH - petSizePx - resources.displayMetrics.density * 48f
        posX += vx
        if (posX < 8f) {
            posX = 8f
            vx = abs(vx)
        } else if (posX > screenW - petSizePx - 8f) {
            posX = (screenW - petSizePx - 8f)
            vx = -abs(vx)
        }

        if (posY < floorY || vy < 0f) {
            posY += vy
            vy += 1.9f
            if (posY >= floorY) {
                posY = floorY
                vy = 0f
            }
        }
        if (hopTicks > 0) hopTicks--

        overlayParams?.let { lp ->
            lp.x = posX.toInt()
            lp.y = posY.toInt()
            try {
                windowManager?.updateViewLayout(petView, lp)
            } catch (_: Exception) { }
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(loop)
        WidgetPrefs.setShimejiRunning(this, false)
        petView?.let { v ->
            try { windowManager?.removeView(v) } catch (_: Exception) { }
        }
        petView = null
        super.onDestroy()
    }

    private inner class ShimejiView(context: Context) : View(context) {
        private val paint = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
        private var downRawX = 0f
        private var downRawY = 0f
        private var startX = 0f
        private var startY = 0f
        private var moved = false
        private var lastTapMs = 0L

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (frames.isEmpty()) return
            val idx = if (hopTicks > 0 || isDragging) 5 else ((tick / 6) % 5)
            canvas.drawBitmap(frames[idx % frames.size], null, Rect(0, 0, width, height), paint)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    isDragging = true
                    moved = false
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = posX
                    startY = posY
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (abs(dx) > 10f || abs(dy) > 10f) moved = true
                    posX = (startX + dx).coerceIn(0f, (screenW - petSizePx).toFloat())
                    posY = (startY + dy).coerceIn(40f, (screenH - petSizePx).toFloat())
                    overlayParams?.let { lp ->
                        lp.x = posX.toInt()
                        lp.y = posY.toInt()
                        try { windowManager?.updateViewLayout(this, lp) } catch (_: Exception) { }
                    }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isDragging = false
                    if (!moved) {
                        val now = System.currentTimeMillis()
                        if (now - lastTapMs < 350L) {
                            // Double tap hides Shimeji immediately!
                            stopSelf()
                            return true
                        }
                        lastTapMs = now
                        hopTicks = 16
                        vy = -18f
                        WidgetPrefs.addXp(this@ShimejiOverlayService, 1)
                    } else {
                        vy = 2f // gentle gravity drop back to bottom edge
                    }
                    return true
                }
            }
            return super.onTouchEvent(event)
        }
    }

    companion object {
        const val ACTION_STOP = "com.elwizzard.pixelbot.STOP_SHIMEJI"
        private const val NOTIF_ID = 4042
    }
}

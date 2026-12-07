package com.elwizzard.pixelbot

import android.app.Activity
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<View>(R.id.btn_open_arcade).setOnClickListener {
            startActivity(Intent(this, ArcadeHubActivity::class.java))
        }

        findViewById<View>(R.id.btn_open_wardrobe).setOnClickListener {
            startActivity(Intent(this, WardrobeActivity::class.java))
        }

        findViewById<View>(R.id.btn_open_custom_pet).setOnClickListener {
            startActivity(Intent(this, CustomPetActivity::class.java))
        }

        findViewById<View>(R.id.btn_live_wallpaper).setOnClickListener {
            try {
                val i = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                    putExtra(
                        WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                        ComponentName(this@MainActivity, TamagotchiWallpaperService::class.java)
                    )
                }
                startActivity(i)
            } catch (_: Exception) {
                try {
                    startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
                } catch (_: Exception) {
                    Toast.makeText(this, "Abre Fondos de Pantalla en tu teléfono y busca PixelBot", Toast.LENGTH_LONG).show()
                }
            }
        }

        findViewById<View>(R.id.btn_toggle_shimeji).setOnClickListener {
            if (WidgetPrefs.isShimejiRunning(this)) {
                stopService(Intent(this, ShimejiOverlayService::class.java))
                WidgetPrefs.setShimejiRunning(this, false)
                refreshHubUi()
            } else {
                if (!Settings.canDrawOverlays(this)) {
                    Toast.makeText(this, "Activa \"Mostrar sobre otras apps\" para PixelBot", Toast.LENGTH_LONG).show()
                    val i = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                    startActivity(i)
                } else {
                    val svc = Intent(this, ShimejiOverlayService::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc) else startService(svc)
                    WidgetPrefs.setShimejiRunning(this, true)
                    Toast.makeText(this, "¡Mascota flotante activa! Arrástrala o haz doble toque para ocultarla.", Toast.LENGTH_SHORT).show()
                    refreshHubUi()
                }
            }
        }

        findViewById<View>(R.id.btn_cycle_shimeji_pet).setOnClickListener {
            val cur = WidgetPrefs.getShimejiMascot(this)
            val next = MascotType.byIndex(cur.ordinal + 1)
            WidgetPrefs.setShimejiMascot(this, next)
            if (WidgetPrefs.isShimejiRunning(this) && Settings.canDrawOverlays(this)) {
                val svc = Intent(this, ShimejiOverlayService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc) else startService(svc)
            }
            refreshHubUi()
        }

        findViewById<View>(R.id.btn_cycle_wp_scene).setOnClickListener {
            val cur = WidgetPrefs.getWallpaperScene(this)
            WidgetPrefs.setWallpaperScene(this, SceneType.next(cur))
            refreshHubUi()
        }

        findViewById<View>(R.id.btn_cycle_tile_mode).setOnClickListener {
            val cur = WidgetPrefs.getTileMode(this)
            WidgetPrefs.setTileMode(this, if (cur == "pet") "launch" else "pet")
            refreshHubUi()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshHubUi()
        refreshActiveWidgets()
    }

    private fun refreshHubUi() {
        val xp = WidgetPrefs.getXp(this)
        val lvl = WidgetPrefs.getLevel(this)
        val evo = WidgetPrefs.getGlobalEvolution(this).label
        val acc = WidgetPrefs.getGlobalAccessory(this).label
        val medals = WidgetPrefs.countArcadeMedals(this)
        findViewById<TextView>(R.id.txt_xp_banner).text = "Nivel $lvl · $xp XP · 🏅 $medals/5 · $evo"

        val running = WidgetPrefs.isShimejiRunning(this)
        findViewById<TextView>(R.id.btn_toggle_shimeji).text = if (running) "🐾 Ocultar Flotante" else "🐾 Mascota Flotante"
        findViewById<View>(R.id.btn_toggle_shimeji).setBackgroundResource(if (running) R.drawable.bg_btn_save else R.drawable.bg_btn_green)

        val sm = WidgetPrefs.getShimejiMascot(this)
        findViewById<TextView>(R.id.btn_cycle_shimeji_pet).text = "Flotante: ${sm.effectiveName(this)} ↻"

        val wpScene = WidgetPrefs.getWallpaperScene(this)
        findViewById<TextView>(R.id.btn_cycle_wp_scene).text = "Fondo: ${wpScene.label} ↻"

        val tileMode = WidgetPrefs.getTileMode(this)
        findViewById<TextView>(R.id.btn_cycle_tile_mode).text =
            if (tileMode == "launch") "Panel de Control (Tile): Abrir ${sm.effectiveName(this)} ↻"
            else "Panel de Control (Tile): Mimar rápido (+5 XP) ↻"
    }

    private fun refreshActiveWidgets() {
        val manager = AppWidgetManager.getInstance(this)
        val container = findViewById<LinearLayout>(R.id.active_widgets_container)
        val emptyText = findViewById<TextView>(R.id.empty_widgets_text)
        container.removeAllViews()

        var total = 0
        val pad = (resources.displayMetrics.density * 12).toInt()
        val marginB = (resources.displayMetrics.density * 8).toInt()

        for (kind in WidgetKind.entries) {
            val ids = manager.getAppWidgetIds(ComponentName(this, kind.providerClass))
            for (widgetId in ids) {
                total++
                val tv = TextView(this).apply {
                    text = "${kind.title}  ·  ${WidgetPrefs.getMascot(this@MainActivity, widgetId, kind.fixedMascot ?: MascotType.CLAUDE).effectiveName(this@MainActivity)} ▸"
                    setTextColor(Color.WHITE)
                    textSize = 13.5f
                    setBackgroundResource(R.drawable.bg_card)
                    setPadding(pad, pad, pad, pad)
                    val lp = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    lp.bottomMargin = marginB
                    layoutParams = lp
                    setOnClickListener {
                        startActivity(WidgetRenderHelper.createConfigIntent(this@MainActivity, widgetId))
                    }
                }
                container.addView(tv)
            }
        }
        emptyText.visibility = if (total == 0) View.VISIBLE else View.GONE
    }
}

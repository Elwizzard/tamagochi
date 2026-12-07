package com.elwizzard.pixelbot

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast

class TamagotchiTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val mode = WidgetPrefs.getTileMode(this)
        tile.label = if (mode == "launch") "Abrir App" else "Mimar Nv.${WidgetPrefs.getLevel(this)}"
        tile.state = Tile.STATE_ACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (mode == "launch") "PixelBot" else "${WidgetPrefs.getXp(this)} XP"
        }
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        val mode = WidgetPrefs.getTileMode(this)
        if (mode == "launch") {
            val mascot = WidgetPrefs.getShimejiMascot(this)
            val pkg = WidgetRenderHelper.findDefaultAppForMascot(this, mascot)?.first
            val launchIntent = pkg?.let { packageManager.getLaunchIntentForPackage(it) }
                ?: Intent(this, MainActivity::class.java)
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pi = PendingIntent.getActivity(
                    this, 909, launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                startActivityAndCollapse(pi)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(launchIntent)
            }
        } else {
            val newXp = WidgetPrefs.addXp(this, 5)
            Toast.makeText(
                this,
                "♥ ¡Mimaste a tu PixelBot! ($newXp XP · Nivel ${WidgetPrefs.getLevel(this)})",
                Toast.LENGTH_SHORT
            ).show()
            refreshTile()
        }
    }
}

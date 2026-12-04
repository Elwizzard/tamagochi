package com.tamagotchi.naranja

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView

class MainActivity : Activity() {

    private data class ActiveWidgetItem(
        val widgetId: Int,
        val displayLine: String
    )

    private val activeItems = mutableListOf<ActiveWidgetItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val listView = findViewById<ListView>(R.id.widgets_list)
        listView.setOnItemClickListener { _, _, position, _ ->
            if (position in activeItems.indices) {
                val intent = Intent(this, ConfigActivity::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, activeItems[position].widgetId)
                }
                startActivity(intent)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshWidgetsList()
    }

    private fun refreshWidgetsList() {
        val manager = AppWidgetManager.getInstance(this)
        activeItems.clear()

        for (kind in WidgetKind.entries) {
            val provider = ComponentName(this, kind.providerClass)
            val ids = manager.getAppWidgetIds(provider)
            for (widgetId in ids) {
                val summary = buildSummary(kind, widgetId)
                activeItems.add(ActiveWidgetItem(widgetId, summary))
            }
        }

        val emptyText = findViewById<TextView>(R.id.empty_widgets_text)
        val listView = findViewById<ListView>(R.id.widgets_list)

        if (activeItems.isEmpty()) {
            emptyText.visibility = View.VISIBLE
            listView.adapter = null
            return
        }

        emptyText.visibility = View.GONE
        listView.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            activeItems.map { it.displayLine }
        )
    }

    private fun buildSummary(kind: WidgetKind, widgetId: Int): String {
        val speed = WidgetPrefs.getSpeed(this, widgetId).label
        return when (kind) {
            WidgetKind.DOCK, WidgetKind.ROTATOR -> {
                val skin = WidgetPrefs.getSkin(this, widgetId).label
                "${kind.title} · $skin · $speed"
            }
            WidgetKind.CONSOLE -> {
                val m = WidgetPrefs.getMascot(this, widgetId, MascotType.GEMINI).displayName
                val shell = WidgetPrefs.getShell(this, widgetId).label
                val streak = WidgetPrefs.getStreak(this, widgetId)
                "Consola $m ($shell) · Racha ${streak}d"
            }
            WidgetKind.BATTERY -> {
                val m = WidgetPrefs.getMascot(this, widgetId).displayName
                val app = WidgetPrefs.getTargetLabel(this, widgetId) ?: m
                "Batería ($m) → $app"
            }
            WidgetKind.CODING -> {
                val m = WidgetPrefs.getMascot(this, widgetId).displayName
                val app = WidgetPrefs.getTargetLabel(this, widgetId) ?: m
                "Chamba ($m) → $app"
            }
            WidgetKind.SHORTCUTS -> {
                val m = WidgetPrefs.getMascot(this, widgetId).displayName
                "Atajos ($m) · Chat / Voz / Web"
            }
            WidgetKind.CLOCK -> {
                val m = WidgetPrefs.getMascot(this, widgetId).displayName
                "Reloj ($m) · $speed"
            }
            else -> {
                val skin = WidgetPrefs.getSkin(this, widgetId).label
                val app = WidgetPrefs.getTargetLabel(this, widgetId) ?: "Sin app"
                "${kind.title} ($skin) → $app"
            }
        }
    }
}

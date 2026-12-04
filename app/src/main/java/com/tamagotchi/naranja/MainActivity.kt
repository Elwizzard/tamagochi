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

    private var activeIds: IntArray = intArrayOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val listView = findViewById<ListView>(R.id.widgets_list)
        listView.setOnItemClickListener { _, _, position, _ ->
            if (position in activeIds.indices) {
                val intent = Intent(this, ConfigActivity::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, activeIds[position])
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
        val provider = ComponentName(this, TamagotchiWidgetProvider::class.java)
        activeIds = manager.getAppWidgetIds(provider)

        val emptyText = findViewById<TextView>(R.id.empty_widgets_text)
        val listView = findViewById<ListView>(R.id.widgets_list)

        if (activeIds.isEmpty()) {
            emptyText.visibility = View.VISIBLE
            listView.adapter = null
            return
        }

        emptyText.visibility = View.GONE
        val labels = activeIds.mapIndexed { index, widgetId ->
            val appName = WidgetPrefs.getTargetLabel(this, widgetId) ?: "Sin app asignada"
            "Tamagotchi #${index + 1}  →  $appName"
        }

        listView.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            labels
        )
    }
}

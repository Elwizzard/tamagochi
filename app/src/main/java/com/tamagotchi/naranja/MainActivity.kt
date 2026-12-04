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

        for (mascot in MascotType.entries) {
            val provider = ComponentName(this, mascot.providerClass)
            val ids = manager.getAppWidgetIds(provider)
            ids.forEachIndexed { index, widgetId ->
                val appName = WidgetPrefs.getTargetLabel(this, widgetId) ?: "Sin app asignada"
                activeItems.add(
                    ActiveWidgetItem(
                        widgetId = widgetId,
                        displayLine = "${mascot.displayName} #${index + 1}  →  $appName"
                    )
                )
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
}

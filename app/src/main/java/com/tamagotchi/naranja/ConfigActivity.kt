package com.tamagotchi.naranja

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView

class ConfigActivity : Activity() {

    private data class AppEntry(
        val label: String,
        val packageName: String,
        val icon: Drawable
    )

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var mascot = MascotType.CLAUDE
    private val allApps = mutableListOf<AppEntry>()
    private val filteredApps = mutableListOf<AppEntry>()
    private lateinit var adapter: AppListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setResult(RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        mascot = MascotType.fromWidgetId(this, appWidgetId)

        setContentView(R.layout.activity_config)

        findViewById<ImageView>(R.id.config_mascot_icon).setImageResource(mascot.previewResId)
        findViewById<TextView>(R.id.config_title_text).text = "Tamagotchi ${mascot.displayName}"
        findViewById<TextView>(R.id.config_subtitle_text).text =
            "Elige la app que abrirá al tocar tu Tamagotchi ${mascot.displayName}"

        val searchInput = findViewById<EditText>(R.id.search_input)
        val loadingText = findViewById<TextView>(R.id.loading_text)
        val listView = findViewById<ListView>(R.id.apps_list)

        adapter = AppListAdapter()
        listView.adapter = adapter

        listView.setOnItemClickListener { _, _, position, _ ->
            val selected = filteredApps[position]
            WidgetPrefs.saveTarget(this, appWidgetId, selected.packageName, selected.label)

            val appWidgetManager = AppWidgetManager.getInstance(this)
            BaseTamagotchiProvider.updateWidget(this, appWidgetManager, appWidgetId, mascot.layoutResId)

            val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            setResult(RESULT_OK, resultValue)
            finish()
        }

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterApps(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        Thread {
            val loaded = loadInstalledApps()
            runOnUiThread {
                allApps.clear()
                allApps.addAll(loaded)
                loadingText.visibility = View.GONE
                filterApps(searchInput.text?.toString().orEmpty())
            }
        }.start()
    }

    private fun loadInstalledApps(): List<AppEntry> {
        val pm = packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val seenPackages = HashSet<String>()
        val result = mutableListOf<AppEntry>()

        for (info in resolveInfos) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == packageName || !seenPackages.add(pkg)) continue
            val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
            val icon = info.loadIcon(pm)
            result.add(AppEntry(label, pkg, icon))
        }

        result.sortBy { it.label.lowercase() }
        return result
    }

    private fun filterApps(query: String) {
        val q = query.trim().lowercase()
        filteredApps.clear()
        if (q.isEmpty()) {
            filteredApps.addAll(allApps)
        } else {
            for (app in allApps) {
                if (app.label.lowercase().contains(q) || app.packageName.lowercase().contains(q)) {
                    filteredApps.add(app)
                }
            }
        }
        adapter.notifyDataSetChanged()
    }

    private inner class AppListAdapter : BaseAdapter() {
        override fun getCount(): Int = filteredApps.size
        override fun getItem(position: Int): Any = filteredApps[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = convertView ?: LayoutInflater.from(this@ConfigActivity)
                .inflate(R.layout.item_app, parent, false)
            val entry = filteredApps[position]
            view.findViewById<ImageView>(R.id.app_icon).setImageDrawable(entry.icon)
            view.findViewById<TextView>(R.id.app_label).text = entry.label
            view.findViewById<TextView>(R.id.app_package).text = entry.packageName
            return view
        }
    }
}

package com.elwizzard.pixelbot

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

    private data class AppEntry(val label: String, val packageName: String, val icon: Drawable)
    private enum class PickSlot { PRIMARY, CLAUDE, CHATGPT, GEMINI, VOICE }

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var kind = WidgetKind.CLAUDE_SINGLE

    private var selectedMascot = MascotType.CLAUDE
    private var selectedScene = SceneType.NONE
    private var selectedSkin = SkinType.STICKER
    private var selectedSpeed = SpeedType.NORMAL
    private var selectedMode = BehaviorMode.NORMAL
    private var selectedShell = ConsoleShell.OLED

    private var primaryPkg: String? = null
    private var primaryLabel: String? = null
    private val triplePkgs = mutableMapOf<MascotType, String?>()
    private val tripleLabels = mutableMapOf<MascotType, String?>()
    private var voicePkg: String? = null
    private var voiceLabel: String? = null

    private var activeSlot = PickSlot.PRIMARY
    private val allApps = mutableListOf<AppEntry>()
    private val filteredApps = mutableListOf<AppEntry>()
    private lateinit var adapter: AppListAdapter
    private var appsLoaded = false

    private lateinit var mainPanel: View
    private lateinit var pickerPanel: View
    private lateinit var searchInput: EditText
    private lateinit var loadingText: TextView
    private lateinit var inputWebUrl: EditText
    private lateinit var inputNoteText: EditText
    private lateinit var inputEventTitle: EditText
    private lateinit var inputEventDate: EditText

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

        kind = WidgetKind.fromWidgetId(this, appWidgetId)
        setContentView(R.layout.activity_config)

        mainPanel = findViewById(R.id.config_main_panel)
        pickerPanel = findViewById(R.id.app_picker_panel)
        searchInput = findViewById(R.id.search_input)
        loadingText = findViewById(R.id.loading_text)
        inputWebUrl = findViewById(R.id.input_web_url)
        inputNoteText = findViewById(R.id.input_note_text)
        inputEventTitle = findViewById(R.id.input_event_title)
        inputEventDate = findViewById(R.id.input_event_date)

        loadInitialState()
        setupHeaderAndSections()
        setupPillSelectors()
        setupAppPicker()
        refreshUi()

        findViewById<View>(R.id.btn_save_widget).setOnClickListener { saveAndFinish() }
    }

    private fun loadInitialState() {
        val defaultMascot = kind.fixedMascot ?: when (kind) {
            WidgetKind.EXTRA_AI -> MascotType.DEEPSEEK
            WidgetKind.CONSOLE -> MascotType.GEMINI
            WidgetKind.NOTE -> MascotType.DEEPSEEK
            WidgetKind.COUNTDOWN -> MascotType.PERPLEXITY
            WidgetKind.TICTACTOE -> MascotType.CLAUDE
            WidgetKind.LOOK_GUESS -> MascotType.CHATGPT
            WidgetKind.WHAC_BUG -> MascotType.GEMINI
            else -> MascotType.CLAUDE
        }
        selectedMascot = kind.fixedMascot ?: WidgetPrefs.getMascot(this, appWidgetId, defaultMascot)
        selectedScene = WidgetPrefs.getScene(this, appWidgetId)
        selectedSkin = WidgetPrefs.getSkin(this, appWidgetId)
        selectedSpeed = WidgetPrefs.getSpeed(this, appWidgetId)
        selectedMode = WidgetPrefs.getBehavior(this, appWidgetId)
        selectedShell = WidgetPrefs.getShell(this, appWidgetId)

        primaryPkg = WidgetPrefs.getTargetPackage(this, appWidgetId)
        primaryLabel = WidgetPrefs.getTargetLabel(this, appWidgetId)
        if (primaryPkg.isNullOrBlank()) {
            WidgetRenderHelper.findDefaultAppForMascot(this, selectedMascot)?.let { (pkg, lbl) ->
                primaryPkg = pkg
                primaryLabel = lbl
            }
        }

        for (m in listOf(MascotType.CLAUDE, MascotType.CHATGPT, MascotType.GEMINI)) {
            var p = WidgetPrefs.getMascotTargetPackage(this, appWidgetId, m)
            var l = WidgetPrefs.getMascotTargetLabel(this, appWidgetId, m)
            if (p.isNullOrBlank()) {
                WidgetRenderHelper.findDefaultAppForMascot(this, m)?.let { (dp, dl) -> p = dp; l = dl }
            }
            triplePkgs[m] = p
            tripleLabels[m] = l
        }

        voicePkg = WidgetPrefs.getVoicePackage(this, appWidgetId)
        voiceLabel = WidgetPrefs.getVoiceLabel(this, appWidgetId)
        inputWebUrl.setText(WidgetPrefs.getWebUrl(this, appWidgetId)?.takeIf { it.isNotBlank() } ?: selectedMascot.defaultWebUrl)
        inputNoteText.setText(WidgetPrefs.getNoteText(this, appWidgetId))
        inputEventTitle.setText(WidgetPrefs.getEventTitle(this, appWidgetId))
        inputEventDate.setText(WidgetPrefs.getEventDate(this, appWidgetId))
    }

    private fun setupHeaderAndSections() {
        findViewById<TextView>(R.id.config_title_text).text = kind.title
        findViewById<TextView>(R.id.config_subtitle_text).text = kind.subtitle
        findViewById<ImageView>(R.id.config_preview_icon).setImageResource(kind.previewResId)

        val showMascot = kind in setOf(
            WidgetKind.EXTRA_AI, WidgetKind.CLOCK, WidgetKind.BATTERY, WidgetKind.CODING,
            WidgetKind.CONSOLE, WidgetKind.SHORTCUTS, WidgetKind.NOTE, WidgetKind.POMODORO, WidgetKind.COUNTDOWN, WidgetKind.TICTACTOE, WidgetKind.LOOK_GUESS
        )
        val showScene = kind in setOf(
            WidgetKind.CLAUDE_SINGLE, WidgetKind.CHATGPT_SINGLE, WidgetKind.GEMINI_SINGLE, WidgetKind.EXTRA_AI,
            WidgetKind.DOCK, WidgetKind.CLOCK, WidgetKind.CODING, WidgetKind.NOTE, WidgetKind.POMODORO, WidgetKind.COUNTDOWN
        )
        val showSkin = kind in setOf(
            WidgetKind.CLAUDE_SINGLE, WidgetKind.CHATGPT_SINGLE, WidgetKind.GEMINI_SINGLE, WidgetKind.EXTRA_AI,
            WidgetKind.DOCK, WidgetKind.CLOCK, WidgetKind.ROTATOR, WidgetKind.SHORTCUTS, WidgetKind.NOTE, WidgetKind.COUNTDOWN
        )
        val showBehavior = kind in setOf(
            WidgetKind.CLAUDE_SINGLE, WidgetKind.CHATGPT_SINGLE, WidgetKind.GEMINI_SINGLE, WidgetKind.EXTRA_AI, WidgetKind.CLOCK
        )
        val showShell = (kind == WidgetKind.CONSOLE)
        val showNote = (kind == WidgetKind.NOTE)
        val showCountdown = (kind == WidgetKind.COUNTDOWN)
        val showTriple = kind in setOf(WidgetKind.DOCK, WidgetKind.ROTATOR)
        val showSingleApp = !showTriple && !showCountdown && kind !in setOf(WidgetKind.TICTACTOE, WidgetKind.LOOK_GUESS, WidgetKind.WHAC_BUG)
        val showShortcutsExtra = (kind == WidgetKind.SHORTCUTS)

        findViewById<View>(R.id.section_mascot).visibility = if (showMascot) View.VISIBLE else View.GONE
        findViewById<View>(R.id.section_scene).visibility = if (showScene) View.VISIBLE else View.GONE
        findViewById<View>(R.id.section_skin).visibility = if (showSkin) View.VISIBLE else View.GONE
        findViewById<View>(R.id.section_speed).visibility = View.VISIBLE
        findViewById<View>(R.id.section_behavior).visibility = if (showBehavior) View.VISIBLE else View.GONE
        findViewById<View>(R.id.section_console_shell).visibility = if (showShell) View.VISIBLE else View.GONE
        findViewById<View>(R.id.section_note_config).visibility = if (showNote) View.VISIBLE else View.GONE
        findViewById<View>(R.id.section_countdown_config).visibility = if (showCountdown) View.VISIBLE else View.GONE
        findViewById<View>(R.id.section_single_app).visibility = if (showSingleApp) View.VISIBLE else View.GONE
        findViewById<View>(R.id.section_triple_apps).visibility = if (showTriple) View.VISIBLE else View.GONE
        findViewById<View>(R.id.section_shortcuts_extra).visibility = if (showShortcutsExtra) View.VISIBLE else View.GONE

        findViewById<View>(R.id.row_pick_primary_app).setOnClickListener { openPicker(PickSlot.PRIMARY, "App principal") }
        findViewById<View>(R.id.row_pick_claude_app).setOnClickListener { openPicker(PickSlot.CLAUDE, "App para Coralín") }
        findViewById<View>(R.id.row_pick_chatgpt_app).setOnClickListener { openPicker(PickSlot.CHATGPT, "App para Mentabot") }
        findViewById<View>(R.id.row_pick_gemini_app).setOnClickListener { openPicker(PickSlot.GEMINI, "App para Nova") }
        findViewById<View>(R.id.row_pick_voice_app).setOnClickListener { openPicker(PickSlot.VOICE, "App para botón Voz") }
    }

    private fun setupPillSelectors() {
        mapOf(
            R.id.pill_mascot_claude to MascotType.CLAUDE,
            R.id.pill_mascot_chatgpt to MascotType.CHATGPT,
            R.id.pill_mascot_gemini to MascotType.GEMINI,
            R.id.pill_mascot_perplexity to MascotType.PERPLEXITY,
            R.id.pill_mascot_deepseek to MascotType.DEEPSEEK,
            R.id.pill_mascot_copilot to MascotType.COPILOT,
            R.id.pill_mascot_github to MascotType.GITHUB,
            R.id.pill_mascot_custom to MascotType.CUSTOM
        ).forEach { (id, m) ->
            findViewById<View>(id).setOnClickListener {
                val oldUrl = selectedMascot.defaultWebUrl
                selectedMascot = m
                WidgetRenderHelper.findDefaultAppForMascot(this, m)?.let { (pkg, lbl) ->
                    primaryPkg = pkg
                    primaryLabel = lbl
                }
                if (inputWebUrl.text.toString().trim() == oldUrl || inputWebUrl.text.isNullOrBlank()) {
                    inputWebUrl.setText(m.defaultWebUrl)
                }
                refreshUi()
            }
        }

        mapOf(
            R.id.pill_scene_none to SceneType.NONE,
            R.id.pill_scene_gamer to SceneType.GAMER,
            R.id.pill_scene_rain to SceneType.RAIN,
            R.id.pill_scene_space to SceneType.SPACE
        ).forEach { (id, sc) -> findViewById<View>(id).setOnClickListener { selectedScene = sc; refreshUi() } }

        mapOf(
            R.id.pill_skin_sticker to SkinType.STICKER,
            R.id.pill_skin_no_outline to SkinType.NO_OUTLINE,
            R.id.pill_skin_mono to SkinType.MONO,
            R.id.pill_skin_logo to SkinType.LOGO
        ).forEach { (id, sk) -> findViewById<View>(id).setOnClickListener { selectedSkin = sk; refreshUi() } }

        mapOf(
            R.id.pill_speed_slow to SpeedType.SLOW,
            R.id.pill_speed_normal to SpeedType.NORMAL,
            R.id.pill_speed_fast to SpeedType.FAST
        ).forEach { (id, sp) -> findViewById<View>(id).setOnClickListener { selectedSpeed = sp; refreshUi() } }

        mapOf(
            R.id.pill_mode_normal to BehaviorMode.NORMAL,
            R.id.pill_mode_day_night to BehaviorMode.DAY_NIGHT,
            R.id.pill_mode_sleep to BehaviorMode.SLEEP,
            R.id.pill_mode_coding to BehaviorMode.CODING
        ).forEach { (id, md) -> findViewById<View>(id).setOnClickListener { selectedMode = md; refreshUi() } }

        mapOf(
            R.id.pill_shell_oled to ConsoleShell.OLED,
            R.id.pill_shell_lcd to ConsoleShell.LCD
        ).forEach { (id, sh) -> findViewById<View>(id).setOnClickListener { selectedShell = sh; refreshUi() } }
    }

    private fun refreshUi() {
        if (findViewById<View>(R.id.section_mascot).visibility == View.VISIBLE) {
            if (selectedMascot == MascotType.CUSTOM && WidgetPrefs.hasCustomPet(this)) {
                findViewById<ImageView>(R.id.config_preview_icon).setImageBitmap(SpriteComposer.loadCustomPetBitmap(this))
            } else {
                findViewById<ImageView>(R.id.config_preview_icon).setImageResource(selectedMascot.previewResId)
            }
        }

        fun setPill(id: Int, sel: Boolean) {
            findViewById<View>(id).setBackgroundResource(if (sel) R.drawable.bg_pill_selected else R.drawable.bg_pill_idle)
        }
        setPill(R.id.pill_mascot_claude, selectedMascot == MascotType.CLAUDE)
        setPill(R.id.pill_mascot_chatgpt, selectedMascot == MascotType.CHATGPT)
        setPill(R.id.pill_mascot_gemini, selectedMascot == MascotType.GEMINI)
        setPill(R.id.pill_mascot_perplexity, selectedMascot == MascotType.PERPLEXITY)
        setPill(R.id.pill_mascot_deepseek, selectedMascot == MascotType.DEEPSEEK)
        setPill(R.id.pill_mascot_copilot, selectedMascot == MascotType.COPILOT)
        setPill(R.id.pill_mascot_github, selectedMascot == MascotType.GITHUB)
        setPill(R.id.pill_mascot_custom, selectedMascot == MascotType.CUSTOM)

        setPill(R.id.pill_scene_none, selectedScene == SceneType.NONE)
        setPill(R.id.pill_scene_gamer, selectedScene == SceneType.GAMER)
        setPill(R.id.pill_scene_rain, selectedScene == SceneType.RAIN)
        setPill(R.id.pill_scene_space, selectedScene == SceneType.SPACE)

        setPill(R.id.pill_skin_sticker, selectedSkin == SkinType.STICKER)
        setPill(R.id.pill_skin_no_outline, selectedSkin == SkinType.NO_OUTLINE)
        setPill(R.id.pill_skin_mono, selectedSkin == SkinType.MONO)
        setPill(R.id.pill_skin_logo, selectedSkin == SkinType.LOGO)

        setPill(R.id.pill_speed_slow, selectedSpeed == SpeedType.SLOW)
        setPill(R.id.pill_speed_normal, selectedSpeed == SpeedType.NORMAL)
        setPill(R.id.pill_speed_fast, selectedSpeed == SpeedType.FAST)

        setPill(R.id.pill_mode_normal, selectedMode == BehaviorMode.NORMAL)
        setPill(R.id.pill_mode_day_night, selectedMode == BehaviorMode.DAY_NIGHT)
        setPill(R.id.pill_mode_sleep, selectedMode == BehaviorMode.SLEEP)
        setPill(R.id.pill_mode_coding, selectedMode == BehaviorMode.CODING)

        setPill(R.id.pill_shell_oled, selectedShell == ConsoleShell.OLED)
        setPill(R.id.pill_shell_lcd, selectedShell == ConsoleShell.LCD)

        findViewById<TextView>(R.id.txt_primary_app_label).text = primaryLabel ?: "Toca para elegir app"
        findViewById<TextView>(R.id.txt_primary_app_pkg).text = primaryPkg ?: "Sin app seleccionada"
        findViewById<TextView>(R.id.txt_claude_app).text = tripleLabels[MascotType.CLAUDE] ?: "Sin seleccionar"
        findViewById<TextView>(R.id.txt_chatgpt_app).text = tripleLabels[MascotType.CHATGPT] ?: "Sin seleccionar"
        findViewById<TextView>(R.id.txt_gemini_app).text = tripleLabels[MascotType.GEMINI] ?: "Sin seleccionar"
        findViewById<TextView>(R.id.txt_voice_app).text = voiceLabel ?: "Asistente de voz / App principal"
    }

    private fun setupAppPicker() {
        val listView = findViewById<ListView>(R.id.apps_list)
        adapter = AppListAdapter()
        listView.adapter = adapter

        findViewById<View>(R.id.btn_picker_back).setOnClickListener { closePicker() }
        listView.setOnItemClickListener { _, _, position, _ ->
            val selected = filteredApps[position]
            when (activeSlot) {
                PickSlot.PRIMARY -> { primaryPkg = selected.packageName; primaryLabel = selected.label }
                PickSlot.CLAUDE -> { triplePkgs[MascotType.CLAUDE] = selected.packageName; tripleLabels[MascotType.CLAUDE] = selected.label }
                PickSlot.CHATGPT -> { triplePkgs[MascotType.CHATGPT] = selected.packageName; tripleLabels[MascotType.CHATGPT] = selected.label }
                PickSlot.GEMINI -> { triplePkgs[MascotType.GEMINI] = selected.packageName; tripleLabels[MascotType.GEMINI] = selected.label }
                PickSlot.VOICE -> { voicePkg = selected.packageName; voiceLabel = selected.label }
            }
            closePicker()
            refreshUi()
        }

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = filterApps(s?.toString().orEmpty())
            override fun afterTextChanged(s: Editable?) = Unit
        })

        Thread {
            val loaded = loadInstalledApps()
            runOnUiThread {
                allApps.clear(); allApps.addAll(loaded)
                appsLoaded = true
                loadingText.visibility = View.GONE
                filterApps(searchInput.text?.toString().orEmpty())
            }
        }.start()
    }

    private fun openPicker(slot: PickSlot, title: String) {
        activeSlot = slot
        findViewById<TextView>(R.id.picker_header_title).text = title
        searchInput.setText("")
        loadingText.visibility = if (appsLoaded) View.GONE else View.VISIBLE
        filterApps("")
        mainPanel.visibility = View.GONE
        pickerPanel.visibility = View.VISIBLE
    }

    private fun closePicker() {
        pickerPanel.visibility = View.GONE
        mainPanel.visibility = View.VISIBLE
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (pickerPanel.visibility == View.VISIBLE) closePicker() else super.onBackPressed()
    }

    private fun saveAndFinish() {
        WidgetPrefs.saveMascot(this, appWidgetId, selectedMascot)
        WidgetPrefs.saveScene(this, appWidgetId, selectedScene)
        WidgetPrefs.saveSkin(this, appWidgetId, selectedSkin)
        WidgetPrefs.saveSpeed(this, appWidgetId, selectedSpeed)
        WidgetPrefs.saveBehavior(this, appWidgetId, selectedMode)
        WidgetPrefs.saveShell(this, appWidgetId, selectedShell)

        if (!primaryPkg.isNullOrBlank()) {
            WidgetPrefs.saveTarget(this, appWidgetId, primaryPkg!!, primaryLabel ?: primaryPkg!!)
        }
        for (m in listOf(MascotType.CLAUDE, MascotType.CHATGPT, MascotType.GEMINI)) {
            val p = triplePkgs[m]
            if (!p.isNullOrBlank()) WidgetPrefs.saveMascotTarget(this, appWidgetId, m, p, tripleLabels[m] ?: p)
        }
        if (!voicePkg.isNullOrBlank()) {
            WidgetPrefs.saveVoiceTarget(this, appWidgetId, voicePkg!!, voiceLabel ?: voicePkg!!)
        }
        val urlText = inputWebUrl.text?.toString()?.trim().orEmpty()
        if (urlText.isNotBlank()) WidgetPrefs.saveWebUrl(this, appWidgetId, urlText)

        WidgetPrefs.saveNoteText(this, appWidgetId, inputNoteText.text?.toString().orEmpty())
        WidgetPrefs.saveEvent(
            this, appWidgetId,
            inputEventTitle.text?.toString().orEmpty(),
            inputEventDate.text?.toString().orEmpty()
        )

        WidgetRenderHelper.dispatchUpdate(this, appWidgetId)
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        finish()
    }

    private fun loadInstalledApps(): List<AppEntry> {
        val pm = packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }
        val seen = HashSet<String>()
        val result = mutableListOf<AppEntry>()
        for (info in resolveInfos) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == packageName || !seen.add(pkg)) continue
            val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
            result.add(AppEntry(label, pkg, info.loadIcon(pm)))
        }
        result.sortBy { it.label.lowercase() }
        return result
    }

    private fun filterApps(query: String) {
        val q = query.trim().lowercase()
        filteredApps.clear()
        if (q.isEmpty()) filteredApps.addAll(allApps)
        else filteredApps.addAll(allApps.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) })
        adapter.notifyDataSetChanged()
    }

    private inner class AppListAdapter : BaseAdapter() {
        override fun getCount(): Int = filteredApps.size
        override fun getItem(position: Int): Any = filteredApps[position]
        override fun getItemId(position: Int): Long = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = convertView ?: LayoutInflater.from(this@ConfigActivity).inflate(R.layout.item_app, parent, false)
            val entry = filteredApps[position]
            view.findViewById<ImageView>(R.id.app_icon).setImageDrawable(entry.icon)
            view.findViewById<TextView>(R.id.app_label).text = entry.label
            view.findViewById<TextView>(R.id.app_package).text = entry.packageName
            return view
        }
    }
}

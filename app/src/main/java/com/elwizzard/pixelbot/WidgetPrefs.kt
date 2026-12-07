package com.elwizzard.pixelbot

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object WidgetPrefs {
    private const val PREFS_NAME = "tamagotchi_widget_prefs"
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // --- GLOBAL PROGRESSION, EVOLUTION & WARDROBE ---
    fun getXp(context: Context): Int = prefs(context).getInt("global_xp", 0)
    fun addXp(context: Context, delta: Int): Int {
        val next = (getXp(context) + delta).coerceAtLeast(0)
        prefs(context).edit().putInt("global_xp", next).apply()
        return next
    }
    fun getLevel(context: Context): Int = 1 + (getXp(context) / 20)
    fun isSandboxUnlocked(context: Context): Boolean = prefs(context).getBoolean("sandbox_unlock", false)
    fun setSandboxUnlocked(context: Context, unlocked: Boolean) { prefs(context).edit().putBoolean("sandbox_unlock", unlocked).apply() }
    fun getGlobalEvolution(context: Context): EvolutionStage = EvolutionStage.fromKey(prefs(context).getString("global_evo", EvolutionStage.NORMAL.key))
    fun setGlobalEvolution(context: Context, stage: EvolutionStage) { prefs(context).edit().putString("global_evo", stage.key).apply() }
    fun getGlobalAccessory(context: Context): AccessoryType = AccessoryType.fromKey(prefs(context).getString("global_acc", AccessoryType.NONE.key))
    fun setGlobalAccessory(context: Context, acc: AccessoryType) { prefs(context).edit().putString("global_acc", acc.key).apply() }

    // --- ARCADE BEST SCORES, MEDALS & SETTINGS ---
    fun getArcadeBest(context: Context, game: ArcadeGameType): Int = prefs(context).getInt("arc_best_${game.key}", 0)
    fun recordArcadeScore(context: Context, game: ArcadeGameType, score: Int): Boolean {
        val prev = getArcadeBest(context, game)
        if (score > prev) {
            prefs(context).edit().putInt("arc_best_${game.key}", score).apply()
            return true
        }
        return false
    }
    fun countArcadeMedals(context: Context): Int = ArcadeGameType.entries.count { it.hasMedal(getArcadeBest(context, it)) }
    fun getArcadeMascot(context: Context): MascotType = MascotType.fromKey(prefs(context).getString("arc_mascot", MascotType.CLAUDE.key))
    fun setArcadeMascot(context: Context, m: MascotType) { prefs(context).edit().putString("arc_mascot", m.key).apply() }
    fun isSnakeLcd(context: Context): Boolean = prefs(context).getBoolean("snake_lcd", true)
    fun setSnakeLcd(context: Context, lcd: Boolean) { prefs(context).edit().putBoolean("snake_lcd", lcd).apply() }

    // --- CUSTOM GALLERY PET ---
    fun customPetFile(context: Context): File = File(context.filesDir, "custom_pet.png")
    fun hasCustomPet(context: Context): Boolean = customPetFile(context).exists()
    fun getCustomPetName(context: Context): String = prefs(context).getString("custom_pet_name", "Tu Mascota")?.takeIf { it.isNotBlank() } ?: "Tu Mascota"
    fun setCustomPetName(context: Context, name: String) { prefs(context).edit().putString("custom_pet_name", name.trim().ifEmpty { "Tu Mascota" }).apply() }

    // --- LIVE WALLPAPER, SHIMEJI & TILE ---
    fun isShimejiRunning(context: Context): Boolean = prefs(context).getBoolean("shimeji_on", false)
    fun setShimejiRunning(context: Context, on: Boolean) { prefs(context).edit().putBoolean("shimeji_on", on).apply() }
    fun getShimejiMascot(context: Context): MascotType = MascotType.fromKey(prefs(context).getString("shimeji_mascot", MascotType.CLAUDE.key))
    fun setShimejiMascot(context: Context, m: MascotType) { prefs(context).edit().putString("shimeji_mascot", m.key).apply() }
    fun getWallpaperScene(context: Context): SceneType = SceneType.fromKey(prefs(context).getString("wp_scene", SceneType.SPACE.key))
    fun setWallpaperScene(context: Context, s: SceneType) { prefs(context).edit().putString("wp_scene", s.key).apply() }
    fun getTileMode(context: Context): String = prefs(context).getString("tile_mode", "pet") ?: "pet"
    fun setTileMode(context: Context, mode: String) { prefs(context).edit().putString("tile_mode", mode).apply() }

    // --- PER-WIDGET COMMON SETTINGS ---
    fun saveTarget(context: Context, id: Int, pkg: String, label: String) {
        prefs(context).edit().putString("target_pkg_$id", pkg).putString("target_label_$id", label).apply()
    }
    fun getTargetPackage(context: Context, id: Int): String? = prefs(context).getString("target_pkg_$id", null)
    fun getTargetLabel(context: Context, id: Int): String? = prefs(context).getString("target_label_$id", null)

    fun saveMascotTarget(context: Context, id: Int, mascot: MascotType, pkg: String, label: String) {
        prefs(context).edit().putString("m_pkg_${mascot.key}_$id", pkg).putString("m_lbl_${mascot.key}_$id", label).apply()
    }
    fun getMascotTargetPackage(context: Context, id: Int, mascot: MascotType): String? = prefs(context).getString("m_pkg_${mascot.key}_$id", null)
    fun getMascotTargetLabel(context: Context, id: Int, mascot: MascotType): String? = prefs(context).getString("m_lbl_${mascot.key}_$id", null)

    fun saveMascot(context: Context, id: Int, mascot: MascotType) { prefs(context).edit().putString("mascot_$id", mascot.key).apply() }
    fun getMascot(context: Context, id: Int, default: MascotType = MascotType.CLAUDE): MascotType {
        val raw = prefs(context).getString("mascot_$id", null) ?: return default
        return MascotType.fromKey(raw)
    }

    fun saveSkin(context: Context, id: Int, skin: SkinType) { prefs(context).edit().putString("skin_$id", skin.key).apply() }
    fun getSkin(context: Context, id: Int): SkinType = SkinType.fromKey(prefs(context).getString("skin_$id", null))
    fun saveSpeed(context: Context, id: Int, speed: SpeedType) { prefs(context).edit().putString("speed_$id", speed.key).apply() }
    fun getSpeed(context: Context, id: Int): SpeedType = SpeedType.fromKey(prefs(context).getString("speed_$id", null))
    fun saveBehavior(context: Context, id: Int, mode: BehaviorMode) { prefs(context).edit().putString("mode_$id", mode.key).apply() }
    fun getBehavior(context: Context, id: Int): BehaviorMode = BehaviorMode.fromKey(prefs(context).getString("mode_$id", null))
    fun saveScene(context: Context, id: Int, scene: SceneType) { prefs(context).edit().putString("scene_$id", scene.key).apply() }
    fun getScene(context: Context, id: Int): SceneType = SceneType.fromKey(prefs(context).getString("scene_$id", null))
    fun saveShell(context: Context, id: Int, shell: ConsoleShell) { prefs(context).edit().putString("shell_$id", shell.key).apply() }
    fun getShell(context: Context, id: Int): ConsoleShell = ConsoleShell.fromKey(prefs(context).getString("shell_$id", null))

    fun getRotatorIndex(context: Context, id: Int): Int = prefs(context).getInt("rot_idx_$id", 0)
    fun nextRotatorIndex(context: Context, id: Int): Int {
        val next = (getRotatorIndex(context, id) + 1) % 3
        prefs(context).edit().putInt("rot_idx_$id", next).apply()
        return next
    }

    fun saveVoiceTarget(context: Context, id: Int, pkg: String, label: String) {
        prefs(context).edit().putString("voice_pkg_$id", pkg).putString("voice_lbl_$id", label).apply()
    }
    fun getVoicePackage(context: Context, id: Int): String? = prefs(context).getString("voice_pkg_$id", null)
    fun getVoiceLabel(context: Context, id: Int): String? = prefs(context).getString("voice_lbl_$id", null)
    fun saveWebUrl(context: Context, id: Int, url: String) { prefs(context).edit().putString("web_url_$id", url).apply() }
    fun getWebUrl(context: Context, id: Int): String? = prefs(context).getString("web_url_$id", null)

    fun saveNoteText(context: Context, id: Int, text: String) { prefs(context).edit().putString("note_txt_$id", text.trim()).apply() }
    fun getNoteText(context: Context, id: Int): String = prefs(context).getString("note_txt_$id", "") ?: ""
    fun nextQuoteIndex(context: Context, id: Int, total: Int): Int {
        val next = (prefs(context).getInt("note_q_$id", 0) + 1) % total
        prefs(context).edit().putInt("note_q_$id", next).apply()
        return next
    }
    fun getQuoteIndex(context: Context, id: Int): Int = prefs(context).getInt("note_q_$id", 0)

    fun saveEvent(context: Context, id: Int, title: String, dateStr: String) {
        prefs(context).edit().putString("evt_title_$id", title.trim()).putString("evt_date_$id", dateStr.trim()).apply()
    }
    fun getEventTitle(context: Context, id: Int): String = prefs(context).getString("evt_title_$id", "Mi evento")?.takeIf { it.isNotBlank() } ?: "Mi evento"
    fun getEventDate(context: Context, id: Int): String = prefs(context).getString("evt_date_$id", "31/12/2026")?.takeIf { it.isNotBlank() } ?: "31/12/2026"

    fun savePomodoroState(context: Context, id: Int, running: Boolean, isBreak: Boolean, endElapsedMs: Long, remainingMs: Long, finished: Boolean) {
        prefs(context).edit()
            .putBoolean("pomo_run_$id", running).putBoolean("pomo_brk_$id", isBreak)
            .putLong("pomo_end_$id", endElapsedMs).putLong("pomo_rem_$id", remainingMs)
            .putBoolean("pomo_fin_$id", finished).apply()
    }
    fun isPomoRunning(context: Context, id: Int): Boolean = prefs(context).getBoolean("pomo_run_$id", false)
    fun isPomoBreak(context: Context, id: Int): Boolean = prefs(context).getBoolean("pomo_brk_$id", false)
    fun getPomoEndElapsed(context: Context, id: Int): Long = prefs(context).getLong("pomo_end_$id", 0L)
    fun getPomoRemainingMs(context: Context, id: Int): Long = prefs(context).getLong("pomo_rem_$id", 25 * 60_000L)
    fun isPomoFinished(context: Context, id: Int): Boolean = prefs(context).getBoolean("pomo_fin_$id", false)

    // Console
    fun getStreak(context: Context, id: Int): Int = prefs(context).getInt("con_streak_$id", 1)
    fun getHearts(context: Context, id: Int): Int = prefs(context).getInt("con_hearts_$id", 1).coerceIn(1, 3)
    fun getConsoleState(context: Context, id: Int): String = prefs(context).getString("con_state_$id", "idle") ?: "idle"
    fun getConsoleStatusMsg(context: Context, id: Int): String = prefs(context).getString("con_msg_$id", "Listo para jugar") ?: "Listo para jugar"
    fun getConsoleFoodIdx(context: Context, id: Int): Int = prefs(context).getInt("con_food_$id", 0)
    fun setConsoleIdle(context: Context, id: Int) {
        prefs(context).edit().putString("con_state_$id", "idle").putString("con_msg_$id", "Listo para jugar").apply()
    }
    fun recordConsoleAction(context: Context, id: Int, state: String, msg: String, xpGain: Int, bumpFood: Boolean = false) {
        val p = prefs(context)
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val today = fmt.format(Date())
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterday = fmt.format(cal.time)
        val lastDate = p.getString("con_last_day_$id", null)
        var streak = p.getInt("con_streak_$id", 0)
        var hearts = p.getInt("con_hearts_$id", 0)
        when (lastDate) {
            today -> { hearts = (hearts + 1).coerceAtMost(3); if (streak < 1) streak = 1 }
            yesterday -> { streak += 1; hearts = 1 }
            else -> { streak = 1; hearts = 1 }
        }
        val nextFood = if (bumpFood) (p.getInt("con_food_$id", 0) + 1) % 3 else p.getInt("con_food_$id", 0)
        p.edit().putString("con_last_day_$id", today).putInt("con_streak_$id", streak)
            .putInt("con_hearts_$id", hearts).putString("con_state_$id", state)
            .putString("con_msg_$id", msg).putInt("con_food_$id", nextFood).apply()
        addXp(context, xpGain)
    }

    // --- 15. TIC-TAC-TOE STATE ---
    fun getTttBoard(context: Context, id: Int): String = prefs(context).getString("ttt_board_$id", "_________") ?: "_________"
    fun getTttStatus(context: Context, id: Int): String = prefs(context).getString("ttt_status_$id", "Tu turno (X)") ?: "Tu turno (X)"
    fun getTttWins(context: Context, id: Int): Int = prefs(context).getInt("ttt_wins_$id", 0)
    fun isTttOver(context: Context, id: Int): Boolean = prefs(context).getBoolean("ttt_over_$id", false)
    fun saveTtt(context: Context, id: Int, board: String, status: String, over: Boolean, wins: Int) {
        prefs(context).edit().putString("ttt_board_$id", board).putString("ttt_status_$id", status)
            .putBoolean("ttt_over_$id", over).putInt("ttt_wins_$id", wins).apply()
    }

    // --- 16. LOOK GUESS (ADIVINA EL LADO) STATE ---
    fun getLgRound(context: Context, id: Int): Int = prefs(context).getInt("lg_rnd_$id", 0)
    fun getLgScore(context: Context, id: Int): Int = prefs(context).getInt("lg_scr_$id", 0)
    fun getLgDir(context: Context, id: Int): String = prefs(context).getString("lg_dir_$id", "idle") ?: "idle"
    fun getLgMsg(context: Context, id: Int): String = prefs(context).getString("lg_msg_$id", "¿Hacia qué lado volteará?") ?: "¿Hacia qué lado volteará?"
    fun saveLg(context: Context, id: Int, round: Int, score: Int, dir: String, msg: String) {
        prefs(context).edit().putInt("lg_rnd_$id", round).putInt("lg_scr_$id", score)
            .putString("lg_dir_$id", dir).putString("lg_msg_$id", msg).apply()
    }

    // --- 17. WHAC-A-BUG STATE ---
    fun getBugPos(context: Context, id: Int): Int = prefs(context).getInt("bug_pos_$id", 4)
    fun getBugCombo(context: Context, id: Int): Int = prefs(context).getInt("bug_cmb_$id", 0)
    fun getBugBest(context: Context, id: Int): Int = prefs(context).getInt("bug_best_$id", 0)
    fun saveBug(context: Context, id: Int, pos: Int, combo: Int, best: Int) {
        prefs(context).edit().putInt("bug_pos_$id", pos).putInt("bug_cmb_$id", combo).putInt("bug_best_$id", best).apply()
    }

    fun deleteAllForWidget(context: Context, id: Int) {
        val e = prefs(context).edit()
        listOf(
            "target_pkg_$id", "target_label_$id", "mascot_$id", "skin_$id", "speed_$id",
            "mode_$id", "scene_$id", "shell_$id", "rot_idx_$id", "voice_pkg_$id", "voice_lbl_$id",
            "web_url_$id", "note_txt_$id", "note_q_$id", "evt_title_$id", "evt_date_$id",
            "pomo_run_$id", "pomo_brk_$id", "pomo_end_$id", "pomo_rem_$id", "pomo_fin_$id",
            "con_streak_$id", "con_hearts_$id", "con_last_day_$id", "con_state_$id",
            "con_msg_$id", "con_food_$id", "ttt_board_$id", "ttt_status_$id", "ttt_wins_$id",
            "ttt_over_$id", "lg_rnd_$id", "lg_scr_$id", "lg_dir_$id", "lg_msg_$id",
            "bug_pos_$id", "bug_cmb_$id", "bug_best_$id"
        ).forEach { e.remove(it) }
        MascotType.entries.forEach { m -> e.remove("m_pkg_${m.key}_$id"); e.remove("m_lbl_${m.key}_$id") }
        e.apply()
    }
}

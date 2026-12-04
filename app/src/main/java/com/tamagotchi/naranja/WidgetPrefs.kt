package com.tamagotchi.naranja

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object WidgetPrefs {
    private const val PREFS_NAME = "tamagotchi_widget_prefs"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // Primary target app (backward-compatible keys!)
    fun saveTarget(context: Context, id: Int, pkg: String, label: String) {
        prefs(context).edit()
            .putString("target_pkg_$id", pkg)
            .putString("target_label_$id", label)
            .apply()
    }

    fun getTargetPackage(context: Context, id: Int): String? =
        prefs(context).getString("target_pkg_$id", null)

    fun getTargetLabel(context: Context, id: Int): String? =
        prefs(context).getString("target_label_$id", null)

    // Per-mascot target app (for Dock 3-en-1 & Rotator)
    fun saveMascotTarget(context: Context, id: Int, mascot: MascotType, pkg: String, label: String) {
        prefs(context).edit()
            .putString("m_pkg_${mascot.key}_$id", pkg)
            .putString("m_lbl_${mascot.key}_$id", label)
            .apply()
    }

    fun getMascotTargetPackage(context: Context, id: Int, mascot: MascotType): String? =
        prefs(context).getString("m_pkg_${mascot.key}_$id", null)

    fun getMascotTargetLabel(context: Context, id: Int, mascot: MascotType): String? =
        prefs(context).getString("m_lbl_${mascot.key}_$id", null)

    // Mascot choice (for Clock, Battery, Coding, Console, Shortcuts)
    fun saveMascot(context: Context, id: Int, mascot: MascotType) {
        prefs(context).edit().putString("mascot_$id", mascot.key).apply()
    }

    fun getMascot(context: Context, id: Int, default: MascotType = MascotType.CLAUDE): MascotType {
        val raw = prefs(context).getString("mascot_$id", null) ?: return default
        return MascotType.fromKey(raw)
    }

    // Skin (4A)
    fun saveSkin(context: Context, id: Int, skin: SkinType) {
        prefs(context).edit().putString("skin_$id", skin.key).apply()
    }

    fun getSkin(context: Context, id: Int): SkinType =
        SkinType.fromKey(prefs(context).getString("skin_$id", null))

    // Speed (4B)
    fun saveSpeed(context: Context, id: Int, speed: SpeedType) {
        prefs(context).edit().putString("speed_$id", speed.key).apply()
    }

    fun getSpeed(context: Context, id: Int): SpeedType =
        SpeedType.fromKey(prefs(context).getString("speed_$id", null))

    // Behavior Mode (2B / 2C)
    fun saveBehavior(context: Context, id: Int, mode: BehaviorMode) {
        prefs(context).edit().putString("mode_$id", mode.key).apply()
    }

    fun getBehavior(context: Context, id: Int): BehaviorMode =
        BehaviorMode.fromKey(prefs(context).getString("mode_$id", null))

    // Console Shell (3A)
    fun saveShell(context: Context, id: Int, shell: ConsoleShell) {
        prefs(context).edit().putString("shell_$id", shell.key).apply()
    }

    fun getShell(context: Context, id: Int): ConsoleShell =
        ConsoleShell.fromKey(prefs(context).getString("shell_$id", null))

    // Rotator current index (1C)
    fun getRotatorIndex(context: Context, id: Int): Int =
        prefs(context).getInt("rot_idx_$id", 0)

    fun nextRotatorIndex(context: Context, id: Int): Int {
        val next = (getRotatorIndex(context, id) + 1) % MascotType.entries.size
        prefs(context).edit().putInt("rot_idx_$id", next).apply()
        return next
    }

    // Shortcuts extras (3B: Voice app & Web URL)
    fun saveVoiceTarget(context: Context, id: Int, pkg: String, label: String) {
        prefs(context).edit()
            .putString("voice_pkg_$id", pkg)
            .putString("voice_lbl_$id", label)
            .apply()
    }

    fun getVoicePackage(context: Context, id: Int): String? =
        prefs(context).getString("voice_pkg_$id", null)

    fun getVoiceLabel(context: Context, id: Int): String? =
        prefs(context).getString("voice_lbl_$id", null)

    fun saveWebUrl(context: Context, id: Int, url: String) {
        prefs(context).edit().putString("web_url_$id", url).apply()
    }

    fun getWebUrl(context: Context, id: Int): String? =
        prefs(context).getString("web_url_$id", null)

    // Console Petting & Daily Streak (3A)
    fun getStreak(context: Context, id: Int): Int =
        prefs(context).getInt("con_streak_$id", 1)

    fun getHearts(context: Context, id: Int): Int =
        prefs(context).getInt("con_hearts_$id", 1).coerceIn(1, 3)

    fun isCelebrating(context: Context, id: Int): Boolean =
        prefs(context).getBoolean("con_celebrate_$id", false)

    fun setCelebrating(context: Context, id: Int, celebrating: Boolean) {
        prefs(context).edit().putBoolean("con_celebrate_$id", celebrating).apply()
    }

    fun recordPet(context: Context, id: Int) {
        val p = prefs(context)
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val today = fmt.format(Date())
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterday = fmt.format(cal.time)

        val lastDate = p.getString("con_last_day_$id", null)
        var streak = p.getInt("con_streak_$id", 0)
        var hearts = p.getInt("con_hearts_$id", 0)

        when (lastDate) {
            today -> {
                hearts = if (hearts >= 3) 3 else hearts + 1
                if (streak < 1) streak = 1
            }
            yesterday -> {
                streak += 1
                hearts = 1
            }
            else -> {
                streak = 1
                hearts = 1
            }
        }

        p.edit()
            .putString("con_last_day_$id", today)
            .putInt("con_streak_$id", streak)
            .putInt("con_hearts_$id", hearts)
            .putBoolean("con_celebrate_$id", true)
            .apply()
    }

    fun deleteAllForWidget(context: Context, id: Int) {
        val e = prefs(context).edit()
        val keys = listOf(
            "target_pkg_$id", "target_label_$id",
            "mascot_$id", "skin_$id", "speed_$id", "mode_$id", "shell_$id",
            "rot_idx_$id", "voice_pkg_$id", "voice_lbl_$id", "web_url_$id",
            "con_streak_$id", "con_hearts_$id", "con_last_day_$id", "con_celebrate_$id"
        )
        keys.forEach { e.remove(it) }
        MascotType.entries.forEach { m ->
            e.remove("m_pkg_${m.key}_$id")
            e.remove("m_lbl_${m.key}_$id")
        }
        e.apply()
    }
}

package com.elwizzard.pixelbot

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Color

enum class MascotType(
    val key: String,
    val displayName: String,
    val codingTitle: String,
    val accentHex: String,
    val defaultWebUrl: String,
    val candidatePackages: List<String>,
    val previewResId: Int
) {
    CLAUDE("claude", "Coralín", "Coralín · Programando", "#DA7757", "https://www.wikipedia.org", emptyList(), R.drawable.preview_claude),
    CHATGPT("chatgpt", "Mentabot", "Mentabot · Programando", "#2ACCA2", "https://www.wikipedia.org", emptyList(), R.drawable.preview_chatgpt),
    GEMINI("gemini", "Nova", "Nova · Programando", "#8A85FF", "https://www.wikipedia.org", emptyList(), R.drawable.preview_gemini),
    PERPLEXITY("perplexity", "Prisma", "Prisma · Explorando", "#20B8CD", "https://www.wikipedia.org", emptyList(), R.drawable.preview_perplexity),
    DEEPSEEK("deepseek", "Baleo", "Baleo · Pensando", "#4D6BFE", "https://www.wikipedia.org", emptyList(), R.drawable.preview_deepseek),
    COPILOT("copilot", "Aero", "Aero · En vuelo", "#C084FC", "https://www.wikipedia.org", emptyList(), R.drawable.preview_copilot),
    GITHUB("github", "Octomichi", "Octomichi · Codificando", "#A371F7", "https://www.wikipedia.org", emptyList(), R.drawable.preview_github),
    CUSTOM("custom", "Tu Mascota", "Tu Mascota · Programando", "#FACC15", "https://www.wikipedia.org", emptyList(), R.drawable.preview_extra_ai);

    fun accentColor(): Int = Color.parseColor(accentHex)

    fun effectiveName(context: Context): String =
        if (this == CUSTOM) WidgetPrefs.getCustomPetName(context) else displayName

    companion object {
        fun fromKey(key: String?): MascotType = entries.firstOrNull { it.key == key } ?: CLAUDE
        fun coreThree(idx: Int): MascotType {
            val list = listOf(CLAUDE, CHATGPT, GEMINI)
            return list[((idx % list.size) + list.size) % list.size]
        }
        fun byIndex(idx: Int): MascotType = entries[((idx % entries.size) + entries.size) % entries.size]
    }
}

enum class SkinType(val key: String, val label: String) {
    STICKER("sticker", "Sticker"),
    NO_OUTLINE("no_outline", "Sin contorno"),
    MONO("mono", "Monocromático"),
    LOGO("logo", "Emblema flotante");
    companion object { fun fromKey(key: String?): SkinType = entries.firstOrNull { it.key == key } ?: STICKER }
}

enum class SpeedType(val key: String, val label: String, val intervalMs: Int) {
    SLOW("slow", "Relajado", 320),
    NORMAL("normal", "Normal", 160),
    FAST("fast", "Inquieto", 80);
    companion object { fun fromKey(key: String?): SpeedType = entries.firstOrNull { it.key == key } ?: NORMAL }
}

enum class BehaviorMode(val key: String, val label: String) {
    NORMAL("normal", "Siempre activo"),
    DAY_NIGHT("day_night", "Auto Día/Noche"),
    SLEEP("sleep", "Dormido (Zzz)"),
    CODING("coding", "Modo Programador");
    companion object { fun fromKey(key: String?): BehaviorMode = entries.firstOrNull { it.key == key } ?: NORMAL }
}

enum class SceneType(val key: String, val label: String, val bgResId: Int) {
    NONE("none", "Sin fondo", 0),
    GAMER("gamer", "Cuarto Gamer", R.drawable.bg_scene_gamer),
    RAIN("rain", "Lluvia", R.drawable.bg_scene_rain),
    SPACE("space", "Espacio", R.drawable.bg_scene_space);
    companion object {
        fun fromKey(key: String?): SceneType = entries.firstOrNull { it.key == key } ?: NONE
        fun next(current: SceneType): SceneType = entries[(current.ordinal + 1) % entries.size]
    }
}

enum class EvolutionStage(val key: String, val label: String, val requiredXp: Int) {
    EGG("egg", "Huevo", 0),
    BABY("baby", "Bebé", 15),
    NORMAL("normal", "Normal", 0),
    GOLDEN("gold", "Edición Dorada", 60);
    companion object { fun fromKey(key: String?): EvolutionStage = entries.firstOrNull { it.key == key } ?: NORMAL }
}

enum class AccessoryType(val key: String, val label: String, val resId: Int, val requiredXp: Int) {
    NONE("none", "Ninguno", 0, 0),
    GLASSES("glasses", "Lentes", R.drawable.acc_glasses, 10),
    HEADPHONES("headphones", "Audífonos", R.drawable.acc_headphones, 25),
    CAP("cap", "Gorra", R.drawable.acc_cap, 40),
    CROWN("crown", "Coronita", R.drawable.acc_crown, 60),
    AURA("aura", "Aura brillante", R.drawable.acc_aura, 80);
    companion object { fun fromKey(key: String?): AccessoryType = entries.firstOrNull { it.key == key } ?: NONE }
}

enum class ConsoleShell(val key: String, val label: String) {
    OLED("oled", "Neo-Retro OLED"),
    LCD("lcd", "LCD Verde Clásico");
    companion object { fun fromKey(key: String?): ConsoleShell = entries.firstOrNull { it.key == key } ?: OLED }
}

enum class ArcadeGameType(
    val key: String,
    val title: String,
    val bronze: Int,
    val silver: Int,
    val gold: Int
) {
    RUNNER("runner", "Bug Runner", 25, 70, 150),
    RAIN("rain", "Lluvia de RAM y Tacos", 15, 40, 80),
    FLAPPY("flappy", "Vuelo Pixel", 5, 15, 30),
    SIMON("simon", "Eco Memoria", 4, 8, 14),
    SNAKE("snake", "Snake Retro", 8, 20, 40);

    fun medalFor(score: Int): String = when {
        score >= gold -> "🥇 Oro"
        score >= silver -> "🥈 Plata"
        score >= bronze -> "🥉 Bronce"
        else -> "Sin medalla"
    }

    fun hasMedal(score: Int): Boolean = score >= bronze

    companion object {
        fun fromKey(key: String?): ArcadeGameType = entries.firstOrNull { it.key == key } ?: RUNNER
    }
}

enum class WidgetKind(
    val title: String,
    val subtitle: String,
    val providerClass: Class<*>,
    val previewResId: Int,
    val fixedMascot: MascotType? = null
) {
    CLAUDE_SINGLE("Mascota Coralín", "Skin, escenario, velocidad, Día/Noche y app", TamagotchiWidgetProvider::class.java, R.drawable.preview_claude, MascotType.CLAUDE),
    CHATGPT_SINGLE("Mascota Mentabot", "Skin, escenario, velocidad, Día/Noche y app", ChatGptWidgetProvider::class.java, R.drawable.preview_chatgpt, MascotType.CHATGPT),
    GEMINI_SINGLE("Mascota Nova", "Skin, escenario, velocidad, Día/Noche y app", GeminiWidgetProvider::class.java, R.drawable.preview_gemini, MascotType.GEMINI),
    EXTRA_AI("Más Mascotas / Tu Foto", "Prisma, Baleo, Aero, Octomichi o tu propia foto", ExtraAiWidgetProvider::class.java, R.drawable.preview_extra_ai),
    DOCK("Barra 3 en 1 (4×1)", "Coralín, Mentabot y Nova en una barra con 3 zonas", DockWidgetProvider::class.java, R.drawable.preview_dock),
    CLOCK("Reloj con Mascota (4×2)", "Reloj nativo con tu mascota animada encima", ClockWidgetProvider::class.java, R.drawable.preview_clock),
    ROTATOR("Rotativo (2×2)", "Alterna entre Coralín, Mentabot y Nova al tocar ↻", RotatorWidgetProvider::class.java, R.drawable.preview_rotator),
    BATTERY("Monitor de Batería", "Reacciona a tu carga real: feliz, baja o cargando", BatteryWidgetProvider::class.java, R.drawable.preview_battery),
    CODING("Modo Programador", "Tu mascota tecleando en laptop con café humeante", CodingWidgetProvider::class.java, R.drawable.preview_coding),
    CONSOLE("Consola Retro + PPT", "Mimar, Alimentar (café/taco/RAM) y Piedra-Papel-Tijera", ConsoleWidgetProvider::class.java, R.drawable.preview_console),
    SHORTCUTS("Atajos Rápidos (4×1)", "Mascota animada + botones de Chat, Voz y Web", ShortcutsWidgetProvider::class.java, R.drawable.preview_shortcuts),
    NOTE("Nota Rápida (4×2)", "Nota fija editable o frases/tips que cambian al tocar", NoteWidgetProvider::class.java, R.drawable.preview_note),
    POMODORO("Temporizador Enfoque (4×2)", "Cuenta regresiva 25m/5m con mascota tecleando", PomodoroWidgetProvider::class.java, R.drawable.preview_pomodoro),
    COUNTDOWN("Cuenta Regresiva (4×2)", "Días restantes para un evento (100% offline)", CountdownWidgetProvider::class.java, R.drawable.preview_countdown),
    TICTACTOE("Juego: Gato 3×3", "Juega Gato contra tu mascota directo en el escritorio", TicTacToeWidgetProvider::class.java, R.drawable.preview_tictactoe),
    LOOK_GUESS("Juego: Adivina el Lado", "Clásico retro: adivina ◀ o ▶ en 5 rondas", LookGuessWidgetProvider::class.java, R.drawable.preview_lookguess),
    WHAC_BUG("Juego: ¡Atrapa el Bug!", "Toca los bugs pixel art en 6 casillas y suma combo", WhacBugWidgetProvider::class.java, R.drawable.preview_whacbug);

    companion object {
        fun fromWidgetId(context: Context, appWidgetId: Int): WidgetKind {
            val info = AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId)
            val className = info?.provider?.className
            return entries.firstOrNull { it.providerClass.name == className } ?: CLAUDE_SINGLE
        }
    }
}

object FlipperResolver {
    fun standard(mascot: MascotType, skin: SkinType): Int = when (mascot) {
        MascotType.CLAUDE -> when (skin) {
            SkinType.STICKER -> R.layout.flipper_claude_sticker
            SkinType.NO_OUTLINE -> R.layout.flipper_claude_no_outline
            SkinType.MONO -> R.layout.flipper_claude_mono
            SkinType.LOGO -> R.layout.flipper_claude_logo
        }
        MascotType.CHATGPT -> when (skin) {
            SkinType.STICKER -> R.layout.flipper_chatgpt_sticker
            SkinType.NO_OUTLINE -> R.layout.flipper_chatgpt_no_outline
            SkinType.MONO -> R.layout.flipper_chatgpt_mono
            SkinType.LOGO -> R.layout.flipper_chatgpt_logo
        }
        MascotType.GEMINI -> when (skin) {
            SkinType.STICKER -> R.layout.flipper_gemini_sticker
            SkinType.NO_OUTLINE -> R.layout.flipper_gemini_no_outline
            SkinType.MONO -> R.layout.flipper_gemini_mono
            SkinType.LOGO -> R.layout.flipper_gemini_logo
        }
        MascotType.PERPLEXITY -> when (skin) {
            SkinType.STICKER -> R.layout.flipper_perplexity_sticker
            SkinType.NO_OUTLINE -> R.layout.flipper_perplexity_no_outline
            SkinType.MONO -> R.layout.flipper_perplexity_mono
            SkinType.LOGO -> R.layout.flipper_perplexity_logo
        }
        MascotType.DEEPSEEK -> when (skin) {
            SkinType.STICKER -> R.layout.flipper_deepseek_sticker
            SkinType.NO_OUTLINE -> R.layout.flipper_deepseek_no_outline
            SkinType.MONO -> R.layout.flipper_deepseek_mono
            SkinType.LOGO -> R.layout.flipper_deepseek_logo
        }
        MascotType.COPILOT -> when (skin) {
            SkinType.STICKER -> R.layout.flipper_copilot_sticker
            SkinType.NO_OUTLINE -> R.layout.flipper_copilot_no_outline
            SkinType.MONO -> R.layout.flipper_copilot_mono
            SkinType.LOGO -> R.layout.flipper_copilot_logo
        }
        MascotType.GITHUB, MascotType.CUSTOM -> when (skin) {
            SkinType.STICKER -> R.layout.flipper_github_sticker
            SkinType.NO_OUTLINE -> R.layout.flipper_github_no_outline
            SkinType.MONO -> R.layout.flipper_github_mono
            SkinType.LOGO -> R.layout.flipper_github_logo
        }
    }

    fun sleep(mascot: MascotType): Int = when (mascot) {
        MascotType.CLAUDE -> R.layout.flipper_claude_sleep
        MascotType.CHATGPT -> R.layout.flipper_chatgpt_sleep
        MascotType.GEMINI -> R.layout.flipper_gemini_sleep
        MascotType.PERPLEXITY -> R.layout.flipper_perplexity_sleep
        MascotType.DEEPSEEK -> R.layout.flipper_deepseek_sleep
        MascotType.COPILOT -> R.layout.flipper_copilot_sleep
        MascotType.GITHUB, MascotType.CUSTOM -> R.layout.flipper_github_sleep
    }

    fun coding(mascot: MascotType): Int = when (mascot) {
        MascotType.CLAUDE -> R.layout.flipper_claude_coding
        MascotType.CHATGPT -> R.layout.flipper_chatgpt_coding
        MascotType.GEMINI -> R.layout.flipper_gemini_coding
        MascotType.PERPLEXITY -> R.layout.flipper_perplexity_coding
        MascotType.DEEPSEEK -> R.layout.flipper_deepseek_coding
        MascotType.COPILOT -> R.layout.flipper_copilot_coding
        MascotType.GITHUB, MascotType.CUSTOM -> R.layout.flipper_github_coding
    }

    fun batteryLow(mascot: MascotType): Int = when (mascot) {
        MascotType.CLAUDE -> R.layout.flipper_claude_bat_low
        MascotType.CHATGPT -> R.layout.flipper_chatgpt_bat_low
        MascotType.GEMINI -> R.layout.flipper_gemini_bat_low
        MascotType.PERPLEXITY -> R.layout.flipper_perplexity_bat_low
        MascotType.DEEPSEEK -> R.layout.flipper_deepseek_bat_low
        MascotType.COPILOT -> R.layout.flipper_copilot_bat_low
        MascotType.GITHUB, MascotType.CUSTOM -> R.layout.flipper_github_bat_low
    }

    fun batteryCharging(mascot: MascotType): Int = when (mascot) {
        MascotType.CLAUDE -> R.layout.flipper_claude_bat_chg
        MascotType.CHATGPT -> R.layout.flipper_chatgpt_bat_chg
        MascotType.GEMINI -> R.layout.flipper_gemini_bat_chg
        MascotType.PERPLEXITY -> R.layout.flipper_perplexity_bat_chg
        MascotType.DEEPSEEK -> R.layout.flipper_deepseek_bat_chg
        MascotType.COPILOT -> R.layout.flipper_copilot_bat_chg
        MascotType.GITHUB, MascotType.CUSTOM -> R.layout.flipper_github_bat_chg
    }

    fun consoleLcdIdle(mascot: MascotType): Int = when (mascot) {
        MascotType.CLAUDE -> R.layout.flipper_claude_lcd_idle
        MascotType.CHATGPT -> R.layout.flipper_chatgpt_lcd_idle
        MascotType.GEMINI -> R.layout.flipper_gemini_lcd_idle
        MascotType.PERPLEXITY -> R.layout.flipper_perplexity_lcd_idle
        MascotType.DEEPSEEK -> R.layout.flipper_deepseek_lcd_idle
        MascotType.COPILOT -> R.layout.flipper_copilot_lcd_idle
        MascotType.GITHUB, MascotType.CUSTOM -> R.layout.flipper_github_lcd_idle
    }

    fun consoleLcdPet(mascot: MascotType): Int = when (mascot) {
        MascotType.CLAUDE -> R.layout.flipper_claude_lcd_pet
        MascotType.CHATGPT -> R.layout.flipper_chatgpt_lcd_pet
        MascotType.GEMINI -> R.layout.flipper_gemini_lcd_pet
        MascotType.PERPLEXITY -> R.layout.flipper_perplexity_lcd_pet
        MascotType.DEEPSEEK -> R.layout.flipper_deepseek_lcd_pet
        MascotType.COPILOT -> R.layout.flipper_copilot_lcd_pet
        MascotType.GITHUB, MascotType.CUSTOM -> R.layout.flipper_github_lcd_pet
    }

    fun consoleOledPet(mascot: MascotType): Int = when (mascot) {
        MascotType.CLAUDE -> R.layout.flipper_claude_oled_pet
        MascotType.CHATGPT -> R.layout.flipper_chatgpt_oled_pet
        MascotType.GEMINI -> R.layout.flipper_gemini_oled_pet
        MascotType.PERPLEXITY -> R.layout.flipper_perplexity_oled_pet
        MascotType.DEEPSEEK -> R.layout.flipper_deepseek_oled_pet
        MascotType.COPILOT -> R.layout.flipper_copilot_oled_pet
        MascotType.GITHUB, MascotType.CUSTOM -> R.layout.flipper_github_oled_pet
    }

    fun lookSpriteRes(mascot: MascotType, dir: String): Int {
        val m = if (mascot == MascotType.CUSTOM) MascotType.CLAUDE else mascot
        return when (dir) {
            "left" -> when (m) {
                MascotType.CLAUDE -> R.drawable.claude_sticker_look_l
                MascotType.CHATGPT -> R.drawable.chatgpt_sticker_look_l
                MascotType.GEMINI -> R.drawable.gemini_sticker_look_l
                MascotType.PERPLEXITY -> R.drawable.perplexity_sticker_look_l
                MascotType.DEEPSEEK -> R.drawable.deepseek_sticker_look_l
                MascotType.COPILOT -> R.drawable.copilot_sticker_look_l
                else -> R.drawable.github_sticker_look_l
            }
            "right" -> when (m) {
                MascotType.CLAUDE -> R.drawable.claude_sticker_look_r
                MascotType.CHATGPT -> R.drawable.chatgpt_sticker_look_r
                MascotType.GEMINI -> R.drawable.gemini_sticker_look_r
                MascotType.PERPLEXITY -> R.drawable.perplexity_sticker_look_r
                MascotType.DEEPSEEK -> R.drawable.deepseek_sticker_look_r
                MascotType.COPILOT -> R.drawable.copilot_sticker_look_r
                else -> R.drawable.github_sticker_look_r
            }
            "happy" -> coreSpriteRes(m, SkinType.STICKER, "jump_peak")
            else -> coreSpriteRes(m, SkinType.STICKER, "idle_up")
        }
    }

    fun coreSpriteRes(mascot: MascotType, skin: SkinType, pose: String): Int {
        val m = if (mascot == MascotType.CUSTOM) MascotType.CLAUDE else mascot
        val sk = if (skin == SkinType.LOGO) SkinType.STICKER else skin
        return when (m) {
            MascotType.CLAUDE -> pickPose(sk, pose,
                R.drawable.claude_sticker_idle_up, R.drawable.claude_sticker_idle_down, R.drawable.claude_sticker_blink,
                R.drawable.claude_sticker_step_l, R.drawable.claude_sticker_step_r, R.drawable.claude_sticker_jump_peak,
                R.drawable.claude_no_outline_idle_up, R.drawable.claude_no_outline_idle_down, R.drawable.claude_no_outline_blink,
                R.drawable.claude_no_outline_step_l, R.drawable.claude_no_outline_step_r, R.drawable.claude_no_outline_jump_peak,
                R.drawable.claude_mono_idle_up, R.drawable.claude_mono_idle_down, R.drawable.claude_mono_blink,
                R.drawable.claude_mono_step_l, R.drawable.claude_mono_step_r, R.drawable.claude_mono_jump_peak)
            MascotType.CHATGPT -> pickPose(sk, pose,
                R.drawable.chatgpt_sticker_idle_up, R.drawable.chatgpt_sticker_idle_down, R.drawable.chatgpt_sticker_blink,
                R.drawable.chatgpt_sticker_step_l, R.drawable.chatgpt_sticker_step_r, R.drawable.chatgpt_sticker_jump_peak,
                R.drawable.chatgpt_no_outline_idle_up, R.drawable.chatgpt_no_outline_idle_down, R.drawable.chatgpt_no_outline_blink,
                R.drawable.chatgpt_no_outline_step_l, R.drawable.chatgpt_no_outline_step_r, R.drawable.chatgpt_no_outline_jump_peak,
                R.drawable.chatgpt_mono_idle_up, R.drawable.chatgpt_mono_idle_down, R.drawable.chatgpt_mono_blink,
                R.drawable.chatgpt_mono_step_l, R.drawable.chatgpt_mono_step_r, R.drawable.chatgpt_mono_jump_peak)
            MascotType.GEMINI -> pickPose(sk, pose,
                R.drawable.gemini_sticker_idle_up, R.drawable.gemini_sticker_idle_down, R.drawable.gemini_sticker_blink,
                R.drawable.gemini_sticker_step_l, R.drawable.gemini_sticker_step_r, R.drawable.gemini_sticker_jump_peak,
                R.drawable.gemini_no_outline_idle_up, R.drawable.gemini_no_outline_idle_down, R.drawable.gemini_no_outline_blink,
                R.drawable.gemini_no_outline_step_l, R.drawable.gemini_no_outline_step_r, R.drawable.gemini_no_outline_jump_peak,
                R.drawable.gemini_mono_idle_up, R.drawable.gemini_mono_idle_down, R.drawable.gemini_mono_blink,
                R.drawable.gemini_mono_step_l, R.drawable.gemini_mono_step_r, R.drawable.gemini_mono_jump_peak)
            MascotType.PERPLEXITY -> pickPose(sk, pose,
                R.drawable.perplexity_sticker_idle_up, R.drawable.perplexity_sticker_idle_down, R.drawable.perplexity_sticker_blink,
                R.drawable.perplexity_sticker_step_l, R.drawable.perplexity_sticker_step_r, R.drawable.perplexity_sticker_jump_peak,
                R.drawable.perplexity_no_outline_idle_up, R.drawable.perplexity_no_outline_idle_down, R.drawable.perplexity_no_outline_blink,
                R.drawable.perplexity_no_outline_step_l, R.drawable.perplexity_no_outline_step_r, R.drawable.perplexity_no_outline_jump_peak,
                R.drawable.perplexity_mono_idle_up, R.drawable.perplexity_mono_idle_down, R.drawable.perplexity_mono_blink,
                R.drawable.perplexity_mono_step_l, R.drawable.perplexity_mono_step_r, R.drawable.perplexity_mono_jump_peak)
            MascotType.DEEPSEEK -> pickPose(sk, pose,
                R.drawable.deepseek_sticker_idle_up, R.drawable.deepseek_sticker_idle_down, R.drawable.deepseek_sticker_blink,
                R.drawable.deepseek_sticker_step_l, R.drawable.deepseek_sticker_step_r, R.drawable.deepseek_sticker_jump_peak,
                R.drawable.deepseek_no_outline_idle_up, R.drawable.deepseek_no_outline_idle_down, R.drawable.deepseek_no_outline_blink,
                R.drawable.deepseek_no_outline_step_l, R.drawable.deepseek_no_outline_step_r, R.drawable.deepseek_no_outline_jump_peak,
                R.drawable.deepseek_mono_idle_up, R.drawable.deepseek_mono_idle_down, R.drawable.deepseek_mono_blink,
                R.drawable.deepseek_mono_step_l, R.drawable.deepseek_mono_step_r, R.drawable.deepseek_mono_jump_peak)
            MascotType.COPILOT -> pickPose(sk, pose,
                R.drawable.copilot_sticker_idle_up, R.drawable.copilot_sticker_idle_down, R.drawable.copilot_sticker_blink,
                R.drawable.copilot_sticker_step_l, R.drawable.copilot_sticker_step_r, R.drawable.copilot_sticker_jump_peak,
                R.drawable.copilot_no_outline_idle_up, R.drawable.copilot_no_outline_idle_down, R.drawable.copilot_no_outline_blink,
                R.drawable.copilot_no_outline_step_l, R.drawable.copilot_no_outline_step_r, R.drawable.copilot_no_outline_jump_peak,
                R.drawable.copilot_mono_idle_up, R.drawable.copilot_mono_idle_down, R.drawable.copilot_mono_blink,
                R.drawable.copilot_mono_step_l, R.drawable.copilot_mono_step_r, R.drawable.copilot_mono_jump_peak)
            else -> pickPose(sk, pose,
                R.drawable.github_sticker_idle_up, R.drawable.github_sticker_idle_down, R.drawable.github_sticker_blink,
                R.drawable.github_sticker_step_l, R.drawable.github_sticker_step_r, R.drawable.github_sticker_jump_peak,
                R.drawable.github_no_outline_idle_up, R.drawable.github_no_outline_idle_down, R.drawable.github_no_outline_blink,
                R.drawable.github_no_outline_step_l, R.drawable.github_no_outline_step_r, R.drawable.github_no_outline_jump_peak,
                R.drawable.github_mono_idle_up, R.drawable.github_mono_idle_down, R.drawable.github_mono_blink,
                R.drawable.github_mono_step_l, R.drawable.github_mono_step_r, R.drawable.github_mono_jump_peak)
        }
    }

    private fun pickPose(
        sk: SkinType, pose: String,
        s0: Int, s1: Int, s2: Int, s3: Int, s4: Int, s5: Int,
        n0: Int, n1: Int, n2: Int, n3: Int, n4: Int, n5: Int,
        m0: Int, m1: Int, m2: Int, m3: Int, m4: Int, m5: Int
    ): Int {
        val idx = when (pose) {
            "idle_up" -> 0; "idle_down" -> 1; "blink" -> 2; "step_l" -> 3; "step_r" -> 4; else -> 5
        }
        return when (sk) {
            SkinType.NO_OUTLINE -> listOf(n0, n1, n2, n3, n4, n5)[idx]
            SkinType.MONO -> listOf(m0, m1, m2, m3, m4, m5)[idx]
            else -> listOf(s0, s1, s2, s3, s4, s5)[idx]
        }
    }
}

package com.tamagotchi.naranja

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
    CLAUDE(
        key = "claude",
        displayName = "Claude",
        codingTitle = "Claude Code · En chamba",
        accentHex = "#DA7757",
        defaultWebUrl = "https://claude.ai",
        candidatePackages = listOf("com.anthropic.claude"),
        previewResId = R.drawable.preview_claude
    ),
    CHATGPT(
        key = "chatgpt",
        displayName = "ChatGPT",
        codingTitle = "ChatGPT Dev · En chamba",
        accentHex = "#2ACCA2",
        defaultWebUrl = "https://chatgpt.com",
        candidatePackages = listOf("com.openai.chatgpt"),
        previewResId = R.drawable.preview_chatgpt
    ),
    GEMINI(
        key = "gemini",
        displayName = "Gemini",
        codingTitle = "Gemini Pro · En chamba",
        accentHex = "#8A85FF",
        defaultWebUrl = "https://gemini.google.com",
        candidatePackages = listOf(
            "com.google.android.apps.bard",
            "com.google.android.googlequicksearchbox"
        ),
        previewResId = R.drawable.preview_gemini
    );

    fun accentColor(): Int = Color.parseColor(accentHex)

    companion object {
        fun fromKey(key: String?): MascotType =
            entries.firstOrNull { it.key == key } ?: CLAUDE

        fun byIndex(idx: Int): MascotType =
            entries[((idx % entries.size) + entries.size) % entries.size]
    }
}

enum class SkinType(val key: String, val label: String) {
    STICKER("sticker", "Sticker"),
    NO_OUTLINE("no_outline", "Sin contorno"),
    MONO("mono", "Monocromático"),
    LOGO("logo", "Logo flotante");

    companion object {
        fun fromKey(key: String?): SkinType =
            entries.firstOrNull { it.key == key } ?: STICKER
    }
}

enum class SpeedType(val key: String, val label: String, val intervalMs: Int) {
    SLOW("slow", "Relajado", 320),
    NORMAL("normal", "Normal", 160),
    FAST("fast", "Inquieto", 80);

    companion object {
        fun fromKey(key: String?): SpeedType =
            entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

enum class BehaviorMode(val key: String, val label: String) {
    NORMAL("normal", "Siempre activo"),
    DAY_NIGHT("day_night", "Auto Día/Noche"),
    SLEEP("sleep", "Dormido (Zzz)"),
    CODING("coding", "Modo Chamba");

    companion object {
        fun fromKey(key: String?): BehaviorMode =
            entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

enum class ConsoleShell(val key: String, val label: String) {
    OLED("oled", "Neo-Retro OLED"),
    LCD("lcd", "LCD Verde Clásico");

    companion object {
        fun fromKey(key: String?): ConsoleShell =
            entries.firstOrNull { it.key == key } ?: OLED
    }
}

enum class WidgetKind(
    val title: String,
    val subtitle: String,
    val providerClass: Class<*>,
    val previewResId: Int,
    val fixedMascot: MascotType? = null
) {
    CLAUDE_SINGLE(
        "Tamagotchi Claude",
        "Personaliza skin, velocidad, modo Día/Noche y app",
        TamagotchiWidgetProvider::class.java,
        R.drawable.preview_claude,
        MascotType.CLAUDE
    ),
    CHATGPT_SINGLE(
        "Tamagotchi ChatGPT",
        "Personaliza skin, velocidad, modo Día/Noche y app",
        ChatGptWidgetProvider::class.java,
        R.drawable.preview_chatgpt,
        MascotType.CHATGPT
    ),
    GEMINI_SINGLE(
        "Tamagotchi Gemini",
        "Personaliza skin, velocidad, modo Día/Noche y app",
        GeminiWidgetProvider::class.java,
        R.drawable.preview_gemini,
        MascotType.GEMINI
    ),
    DOCK(
        "Dock 3 en 1 (4×1)",
        "Claude, ChatGPT y Gemini juntos con 3 zonas táctiles",
        DockWidgetProvider::class.java,
        R.drawable.preview_dock
    ),
    CLOCK(
        "Reloj con Mascota (4×2)",
        "Reloj nativo con tu mascota animada encima",
        ClockWidgetProvider::class.java,
        R.drawable.preview_clock
    ),
    ROTATOR(
        "Rotativo (2×2)",
        "Rota entre Claude, ChatGPT y Gemini desde la esquina",
        RotatorWidgetProvider::class.java,
        R.drawable.preview_rotator
    ),
    BATTERY(
        "Tamagotchi Batería",
        "Reacciona a tu batería: feliz, sudando o cargando",
        BatteryWidgetProvider::class.java,
        R.drawable.preview_battery
    ),
    CODING(
        "Modo Chamba / Coding",
        "Tu mascota tecleando en laptop con café humeante",
        CodingWidgetProvider::class.java,
        R.drawable.preview_coding
    ),
    CONSOLE(
        "Consola Retro (3A)",
        "Carcasa LCD u OLED con racha diaria y botón Mimar",
        ConsoleWidgetProvider::class.java,
        R.drawable.preview_console
    ),
    SHORTCUTS(
        "Atajos Rápidos (4×1)",
        "Mascota animada + botones de Chat, Voz y Web",
        ShortcutsWidgetProvider::class.java,
        R.drawable.preview_shortcuts
    );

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
    }

    fun sleep(mascot: MascotType): Int = when (mascot) {
        MascotType.CLAUDE -> R.layout.flipper_claude_sleep
        MascotType.CHATGPT -> R.layout.flipper_chatgpt_sleep
        MascotType.GEMINI -> R.layout.flipper_gemini_sleep
    }

    fun coding(mascot: MascotType): Int = when (mascot) {
        MascotType.CLAUDE -> R.layout.flipper_claude_coding
        MascotType.CHATGPT -> R.layout.flipper_chatgpt_coding
        MascotType.GEMINI -> R.layout.flipper_gemini_coding
    }

    fun batteryLow(mascot: MascotType): Int = when (mascot) {
        MascotType.CLAUDE -> R.layout.flipper_claude_bat_low
        MascotType.CHATGPT -> R.layout.flipper_chatgpt_bat_low
        MascotType.GEMINI -> R.layout.flipper_gemini_bat_low
    }

    fun batteryCharging(mascot: MascotType): Int = when (mascot) {
        MascotType.CLAUDE -> R.layout.flipper_claude_bat_chg
        MascotType.CHATGPT -> R.layout.flipper_chatgpt_bat_chg
        MascotType.GEMINI -> R.layout.flipper_gemini_bat_chg
    }

    fun consoleLcdIdle(mascot: MascotType): Int = when (mascot) {
        MascotType.CLAUDE -> R.layout.flipper_claude_lcd_idle
        MascotType.CHATGPT -> R.layout.flipper_chatgpt_lcd_idle
        MascotType.GEMINI -> R.layout.flipper_gemini_lcd_idle
    }

    fun consoleLcdPet(mascot: MascotType): Int = when (mascot) {
        MascotType.CLAUDE -> R.layout.flipper_claude_lcd_pet
        MascotType.CHATGPT -> R.layout.flipper_chatgpt_lcd_pet
        MascotType.GEMINI -> R.layout.flipper_gemini_lcd_pet
    }

    fun consoleOledPet(mascot: MascotType): Int = when (mascot) {
        MascotType.CLAUDE -> R.layout.flipper_claude_oled_pet
        MascotType.CHATGPT -> R.layout.flipper_chatgpt_oled_pet
        MascotType.GEMINI -> R.layout.flipper_gemini_oled_pet
    }
}

package com.tamagotchi.naranja

import android.appwidget.AppWidgetManager
import android.content.Context

enum class MascotType(
    val displayName: String,
    val layoutResId: Int,
    val previewResId: Int,
    val providerClass: Class<out BaseTamagotchiProvider>
) {
    CLAUDE(
        displayName = "Claude",
        layoutResId = R.layout.widget_claude,
        previewResId = R.drawable.preview_claude,
        providerClass = TamagotchiWidgetProvider::class.java
    ),
    CHATGPT(
        displayName = "ChatGPT",
        layoutResId = R.layout.widget_chatgpt,
        previewResId = R.drawable.preview_chatgpt,
        providerClass = ChatGptWidgetProvider::class.java
    ),
    GEMINI(
        displayName = "Gemini",
        layoutResId = R.layout.widget_gemini,
        previewResId = R.drawable.preview_gemini,
        providerClass = GeminiWidgetProvider::class.java
    );

    companion object {
        fun fromWidgetId(context: Context, appWidgetId: Int): MascotType {
            val info = AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId)
            val className = info?.provider?.className
            return entries.firstOrNull { it.providerClass.name == className } ?: CLAUDE
        }
    }
}

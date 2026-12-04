package com.tamagotchi.naranja

import android.content.Context

object WidgetPrefs {
    private const val PREFS_NAME = "tamagotchi_widget_prefs"
    private const val KEY_PKG_PREFIX = "target_pkg_"
    private const val KEY_LABEL_PREFIX = "target_label_"

    fun saveTarget(context: Context, appWidgetId: Int, packageName: String, label: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PKG_PREFIX + appWidgetId, packageName)
            .putString(KEY_LABEL_PREFIX + appWidgetId, label)
            .apply()
    }

    fun getTargetPackage(context: Context, appWidgetId: Int): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PKG_PREFIX + appWidgetId, null)
    }

    fun getTargetLabel(context: Context, appWidgetId: Int): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LABEL_PREFIX + appWidgetId, null)
    }

    fun deleteTarget(context: Context, appWidgetId: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PKG_PREFIX + appWidgetId)
            .remove(KEY_LABEL_PREFIX + appWidgetId)
            .apply()
    }
}

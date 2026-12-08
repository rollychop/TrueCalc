package com.brohit.truecalc.ui.utils

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import com.brohit.truecalc.domain.ThemeMode

/**
 * Keeps AppCompat's night mode in step with the theme setting. DataStore answers asynchronously,
 * so the last value is mirrored in a tiny SharedPreferences file that can be read before the
 * window is created.
 */
object NightMode {
    private const val FILE = "night_mode"
    private const val KEY = "theme_mode"

    fun toDelegate(mode: ThemeMode): Int = when (mode) {
        ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
        ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
    }

    fun cached(context: Context): Int {
        val name = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null)
        val mode = ThemeMode.entries.firstOrNull { it.name == name } ?: ThemeMode.SYSTEM
        return toDelegate(mode)
    }

    fun save(context: Context, mode: ThemeMode) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, mode.name).apply()
    }
}

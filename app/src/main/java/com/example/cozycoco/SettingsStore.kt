package com.example.cozycoco

import android.content.Context
import android.graphics.Typeface
import androidx.appcompat.app.AppCompatDelegate

/** Saves the Settings screen choices in SharedPreferences. */
class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("cozycoco_settings", Context.MODE_PRIVATE)

    /** 0 = follow system, 1 = light, 2 = dark */
    var theme: Int
        get() = prefs.getInt("theme", 0)
        set(value) = prefs.edit().putInt("theme", value).apply()

    /** -1 = no music, 0..4 = track index */
    var defaultMusic: Int
        get() = prefs.getInt("default_music", -1)
        set(value) = prefs.edit().putInt("default_music", value).apply()

    /** 0 = small, 1 = medium, 2 = large */
    var fontSize: Int
        get() = prefs.getInt("font_size", 1)
        set(value) = prefs.edit().putInt("font_size", value).apply()

    /** 0 = default, 1 = serif, 2 = monospace */
    var fontStyle: Int
        get() = prefs.getInt("font_style", 0)
        set(value) = prefs.edit().putInt("font_style", value).apply()

    val fontScale: Float
        get() = when (fontSize) {
            0 -> 0.85f
            2 -> 1.2f
            else -> 1.0f
        }

    fun typeface(): Typeface = when (fontStyle) {
        1 -> Typeface.SERIF
        2 -> Typeface.MONOSPACE
        else -> Typeface.DEFAULT
    }

    fun nightMode(): Int = when (theme) {
        1 -> AppCompatDelegate.MODE_NIGHT_NO
        2 -> AppCompatDelegate.MODE_NIGHT_YES
        else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
    }

    /** Changes when font size/style changes, so screens know they must redraw. */
    fun appearanceKey(): String = "$fontSize-$fontStyle"
}

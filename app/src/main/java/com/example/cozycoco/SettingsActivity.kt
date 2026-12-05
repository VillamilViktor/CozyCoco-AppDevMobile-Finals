package com.example.cozycoco

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate

/** Settings: theme, default music, font size, font style (activity_settings) */
class SettingsActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val spTheme = findViewById<Spinner>(R.id.spTheme)
        val spMusic = findViewById<Spinner>(R.id.spMusic)
        val spFontSize = findViewById<Spinner>(R.id.spFontSize)
        val spFontStyle = findViewById<Spinner>(R.id.spFontStyle)

        spTheme.adapter = adapterOf(listOf("Follow system", "Light", "Dark"))
        spMusic.adapter = adapterOf(listOf("No music") + MusicTracks.titles)
        spFontSize.adapter = adapterOf(listOf("Small", "Medium", "Large"))
        spFontStyle.adapter = adapterOf(listOf("Default", "Serif", "Monospace"))

        // Show what is saved now
        spTheme.setSelection(settings.theme)
        spMusic.setSelection(settings.defaultMusic + 1) // -1 (none) -> position 0
        spFontSize.setSelection(settings.fontSize)
        spFontStyle.setSelection(settings.fontStyle)

        applyFont(findViewById(android.R.id.content)) // style the spinner texts too

        findViewById<Button>(R.id.btnSaveSettings).setOnClickListener {
            settings.theme = spTheme.selectedItemPosition
            settings.defaultMusic = spMusic.selectedItemPosition - 1
            settings.fontSize = spFontSize.selectedItemPosition
            settings.fontStyle = spFontStyle.selectedItemPosition

            Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show()
            AppCompatDelegate.setDefaultNightMode(settings.nightMode())
            finish() // screens underneath redraw themselves with the new font
        }

        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
    }

    private fun adapterOf(items: List<String>) =
        ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
}

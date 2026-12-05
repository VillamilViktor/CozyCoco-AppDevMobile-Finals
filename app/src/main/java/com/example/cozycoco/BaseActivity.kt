package com.example.cozycoco

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * Every screen extends this. It handles the things all screens share:
 * edge-to-edge padding, the saved font size / font style, the login check
 * and the bottom navigation.
 */
open class BaseActivity : AppCompatActivity() {

    protected val settings by lazy { SettingsStore(this) }
    private var appliedKey = ""

    // ---- font size (Settings) ----
    override fun attachBaseContext(newBase: Context) {
        val config = Configuration(newBase.resources.configuration)
        config.fontScale = SettingsStore(newBase).fontScale
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    // Keeps the font scale when AppCompat applies dark/light mode
    override fun applyOverrideConfiguration(overrideConfiguration: Configuration?) {
        if (overrideConfiguration != null) {
            val uiMode = overrideConfiguration.uiMode
            overrideConfiguration.setTo(baseContext.resources.configuration)
            overrideConfiguration.uiMode = uiMode
        }
        super.applyOverrideConfiguration(overrideConfiguration)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appliedKey = settings.appearanceKey()
        enableEdgeToEdge()
    }

    override fun onContentChanged() {
        super.onContentChanged()
        // Every layout's outer view has the id "root"
        findViewById<View>(R.id.root)?.let { root ->
            ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
                val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                insets
            }
        }
        applyFont(findViewById(android.R.id.content))
    }

    override fun onResume() {
        super.onResume()
        // User changed font size/style in Settings -> redraw this screen
        if (settings.appearanceKey() != appliedKey) recreate()
    }

    // ---- font style (Settings) ----
    protected fun applyFont(view: View) {
        if (view is TextView) {
            view.setTypeface(settings.typeface(), view.typeface?.style ?: Typeface.NORMAL)
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) applyFont(view.getChildAt(i))
        }
    }

    protected fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    // ---- login helpers ----
    protected fun requireLogin(): Boolean {
        if (Firebase.auth.currentUser != null) return true
        goToLogin()
        return false
    }

    protected fun goToLogin() {
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    protected fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    // ---- bottom navigation (timer, to-do, history, profile only) ----
    protected fun setupBottomNav(selectedId: Int) {
        val nav = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        nav.selectedItemId = selectedId // set BEFORE the listener

        nav.setOnItemSelectedListener { item ->
            if (item.itemId == selectedId) return@setOnItemSelectedListener true

            val target = when (item.itemId) {
                R.id.nav_timer -> MainActivity::class.java
                R.id.nav_todo -> TodoActivity::class.java
                R.id.nav_history -> HistoryActivity::class.java
                R.id.nav_profile -> ProfileActivity::class.java
                else -> return@setOnItemSelectedListener false
            }

            val intent = Intent(this, target).addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
            if (target == MainActivity::class.java) {
                // Go back to the timer that is already running (keeps the countdown)
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(intent)

            // The timer stays alive in the background; other tabs close themselves
            if (this !is MainActivity && target != MainActivity::class.java) finish()

            // Timer keeps its own tab highlighted because it is still the current screen
            this !is MainActivity
        }
    }
}

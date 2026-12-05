package com.example.cozycoco

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Stats/History: calendar heatmap (darker square = more study minutes)
 * plus daily total sessions and minutes. (activity_history)
 */
class HistoryActivity : BaseActivity() {

    private class DayStat(var sessions: Int = 0, var minutes: Int = 0)

    private val db = Firebase.firestore
    private val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    // The month being shown (always set to day 1)
    private val month: Calendar = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }

    private var stats: Map<String, DayStat> = emptyMap()
    private var selectedDate = dateKey.format(Calendar.getInstance().time)

    private lateinit var tvMonth: TextView
    private lateinit var grid: GridLayout
    private lateinit var tvSelectedDate: TextView
    private lateinit var tvSelectedStats: TextView
    private lateinit var llDayList: LinearLayout

    private val heatColors = intArrayOf(
        R.color.heat_0, R.color.heat_1, R.color.heat_2, R.color.heat_3, R.color.heat_4
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireLogin()) return
        setContentView(R.layout.activity_history)

        tvMonth = findViewById(R.id.tvMonth)
        grid = findViewById(R.id.gridHeatmap)
        tvSelectedDate = findViewById(R.id.tvSelectedDate)
        tvSelectedStats = findViewById(R.id.tvSelectedStats)
        llDayList = findViewById(R.id.llDayList)

        findViewById<Button>(R.id.btnPrevMonth).setOnClickListener { changeMonth(-1) }
        findViewById<Button>(R.id.btnNextMonth).setOnClickListener { changeMonth(1) }

        setupBottomNav(R.id.nav_history)
    }

    override fun onResume() {
        super.onResume()
        // Reload every time so a session finished on the timer shows up
        if (::tvMonth.isInitialized) loadMonth()
    }

    private fun changeMonth(delta: Int) {
        month.add(Calendar.MONTH, delta)
        // Select today if it is in this month, otherwise the 1st
        val today = Calendar.getInstance()
        val sameMonth = today.get(Calendar.YEAR) == month.get(Calendar.YEAR) &&
                today.get(Calendar.MONTH) == month.get(Calendar.MONTH)
        selectedDate = dateKey.format(if (sameMonth) today.time else month.time)
        loadMonth()
    }

    /** Reads this month's sessions from users/{uid}/sessions and adds them up per day. */
    private fun loadMonth() {
        val uid = Firebase.auth.currentUser?.uid ?: return

        val last = (month.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
        }
        val start = dateKey.format(month.time)
        val end = dateKey.format(last.time)

        db.collection("users").document(uid).collection("sessions")
            .whereGreaterThanOrEqualTo("date", start)
            .whereLessThanOrEqualTo("date", end)
            .get()
            .addOnSuccessListener { snap ->
                val map = HashMap<String, DayStat>()
                for (d in snap.documents) {
                    val date = d.getString("date") ?: continue
                    val stat = map.getOrPut(date) { DayStat() }
                    stat.sessions += 1
                    stat.minutes += (d.getLong("minutes") ?: 0L).toInt()
                }
                stats = map
                drawAll()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Could not load history: ${e.message}", Toast.LENGTH_LONG).show()
                stats = emptyMap()
                drawAll()
            }
    }

    private fun drawAll() {
        tvMonth.text = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(month.time)
        drawCalendar()
        drawSelectedDay()
        drawDayList()
    }

    // Minutes studied -> color level 0..4
    private fun levelFor(minutes: Int): Int = when {
        minutes <= 0 -> 0
        minutes <= 30 -> 1
        minutes <= 60 -> 2
        minutes <= 120 -> 3
        else -> 4
    }

    private fun drawCalendar() {
        grid.removeAllViews()

        val year = month.get(Calendar.YEAR)
        val monthIndex = month.get(Calendar.MONTH)
        val daysInMonth = month.getActualMaximum(Calendar.DAY_OF_MONTH)
        val blanks = month.get(Calendar.DAY_OF_WEEK) - 1 // Sunday = 0 blanks

        // Empty squares before day 1
        for (i in 0 until blanks) grid.addView(View(this), cellParams())

        for (day in 1..daysInMonth) {
            val date = String.format(Locale.US, "%04d-%02d-%02d", year, monthIndex + 1, day)
            val level = levelFor(stats[date]?.minutes ?: 0)

            val bg = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(ContextCompat.getColor(this@HistoryActivity, heatColors[level]))
                if (date == selectedDate) {
                    setStroke(dp(2), ContextCompat.getColor(this@HistoryActivity, R.color.cozy_text))
                }
            }

            val cell = TextView(this).apply {
                text = day.toString()
                gravity = Gravity.CENTER
                textSize = 13f
                background = bg
                setTextColor(
                    ContextCompat.getColor(
                        this@HistoryActivity,
                        if (level >= 3) R.color.heat_text_high else R.color.heat_text_low
                    )
                )
                setOnClickListener {
                    selectedDate = date
                    drawCalendar()
                    drawSelectedDay()
                }
            }
            applyFont(cell)
            grid.addView(cell, cellParams())
        }
    }

    private fun cellParams(): GridLayout.LayoutParams =
        GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f)).apply {
            width = 0
            height = dp(44)
            setMargins(dp(2), dp(2), dp(2), dp(2))
        }

    private fun drawSelectedDay() {
        val stat = stats[selectedDate]
        val sessions = stat?.sessions ?: 0
        val minutes = stat?.minutes ?: 0
        tvSelectedDate.text = prettyDate(selectedDate)
        tvSelectedStats.text = "$sessions ${if (sessions == 1) "session" else "sessions"}, $minutes minutes"
    }

    // Day-by-day record, newest first
    private fun drawDayList() {
        llDayList.removeAllViews()

        if (stats.isEmpty()) {
            llDayList.addView(makeRow("No sessions this month."))
            return
        }
        for (date in stats.keys.sortedDescending()) {
            val s = stats[date]!!
            val label = "${prettyDate(date)}: ${s.sessions} ${if (s.sessions == 1) "session" else "sessions"}, ${s.minutes} min"
            llDayList.addView(makeRow(label))
        }
    }

    private fun makeRow(text: String): TextView = TextView(this).apply {
        this.text = text
        setTextColor(ContextCompat.getColor(this@HistoryActivity, R.color.cozy_text_muted))
        setPadding(0, dp(4), 0, dp(4))
        applyFont(this)
    }

    private fun prettyDate(date: String): String {
        val parsed = dateKey.parse(date) ?: return date
        return SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(parsed)
    }
}

package com.example.cozycoco

import android.media.MediaPlayer
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pomodoro Timer (Main Activity): focus / break countdown with start, pause, reset
 * and a music note icon that opens a picker with 5 tracks. (activity_main)
 */
class MainActivity : BaseActivity() {

    // Change these to 1 if you want to test quickly
    private enum class Mode(val minutes: Int) {
        FOCUS(25), SHORT_BREAK(5), LONG_BREAK(15)
    }

    private val auth = Firebase.auth
    private val db = Firebase.firestore
    private var mode = Mode.FOCUS
    private var timeLeftMs = Mode.FOCUS.minutes * 60_000L
    private var isRunning = false
    private var completedFocus = 0
    private var timer: CountDownTimer? = null

    private var player: MediaPlayer? = null
    private var selectedTrack = -1 // -1 = no music

    private lateinit var tvTimer: TextView
    private lateinit var tvMusic: TextView
    private lateinit var tvModeFocus: TextView
    private lateinit var tvModeShort: TextView
    private lateinit var tvModeLong: TextView
    private lateinit var btnStart: Button
    private lateinit var btnPause: Button
    private lateinit var btnReset: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireLogin()) return // not signed in -> LoginActivity
        setContentView(R.layout.activity_main)

        tvTimer = findViewById(R.id.tvTimer)
        tvMusic = findViewById(R.id.tvMusic)
        tvModeFocus = findViewById(R.id.tvModeFocus)
        tvModeShort = findViewById(R.id.tvModeShort)
        tvModeLong = findViewById(R.id.tvModeLong)
        btnStart = findViewById(R.id.btnStart)
        btnPause = findViewById(R.id.btnPause)
        btnReset = findViewById(R.id.btnReset)

        // Default music comes from Settings
        selectedTrack = settings.defaultMusic
        loadTrack()

        btnStart.setOnClickListener { startTimer() }
        btnPause.setOnClickListener { pauseTimer() }
        btnReset.setOnClickListener { resetTimer() }
        findViewById<ImageButton>(R.id.btnMusic).setOnClickListener { showMusicPicker() }

        tvModeFocus.setOnClickListener { switchMode(Mode.FOCUS) }
        tvModeShort.setOnClickListener { switchMode(Mode.SHORT_BREAK) }
        tvModeLong.setOnClickListener { switchMode(Mode.LONG_BREAK) }

        updateUi()
        setupBottomNav(R.id.nav_timer)
    }

    override fun onDestroy() {
        timer?.cancel()
        player?.release()
        player = null
        super.onDestroy()
    }




    // pomodoro timer
    private fun startTimer() {
        if (isRunning) return
        isRunning = true

        timer = object : CountDownTimer(timeLeftMs, 1000) {
            override fun onTick(msLeft: Long) {
                timeLeftMs = msLeft
                updateUi()
            }

            override fun onFinish() {
                timeLeftMs = 0
                onSessionFinished()
            }
        }.start()

        if (mode == Mode.FOCUS) playMusic()
        updateUi()
    }

    private fun pauseTimer() {
        timer?.cancel()
        isRunning = false
        pauseMusic()
        updateUi()
    }

    private fun resetTimer() {
        timer?.cancel()
        isRunning = false
        stopMusic()
        timeLeftMs = mode.minutes * 60_000L
        updateUi()
    }

    private fun switchMode(newMode: Mode) {
        if (newMode == mode) return
        mode = newMode
        resetTimer()
    }

    private fun onSessionFinished() {
        isRunning = false
        stopMusic()

        if (mode == Mode.FOCUS) {
            completedFocus++
            saveSession(Mode.FOCUS.minutes)
            // Every 4th focus session earns a long break
            mode = if (completedFocus % 4 == 0) Mode.LONG_BREAK else Mode.SHORT_BREAK
            Toast.makeText(this, "Time to take a break!", Toast.LENGTH_LONG).show()
        } else {
            mode = Mode.FOCUS
            Toast.makeText(this, "Break over. Ready to focus?", Toast.LENGTH_LONG).show()
        }

        timeLeftMs = mode.minutes * 60_000L
        updateUi()
    }

    private fun updateUi() {
        val totalSeconds = (timeLeftMs + 999) / 1000
        tvTimer.text = String.format(Locale.US, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)

        tvModeFocus.isSelected = mode == Mode.FOCUS
        tvModeShort.isSelected = mode == Mode.SHORT_BREAK
        tvModeLong.isSelected = mode == Mode.LONG_BREAK

        btnStart.isEnabled = !isRunning
        btnPause.isEnabled = isRunning

        tvMusic.text = if (selectedTrack >= 0) "Music: ${MusicTracks.titles[selectedTrack]}" else "Music: off"
    }

    /** Saves one finished focus session so the History heatmap can show it. */
    private fun saveSession(minutes: Int) {
        val uid = auth.currentUser?.uid ?: return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val session = hashMapOf(
            "date" to today,
            "minutes" to minutes,
            "createdAt" to System.currentTimeMillis()
        )
        db.collection("users").document(uid).collection("sessions").add(session)
    }

    // ---------------- Music ----------------

    private fun showMusicPicker() {
        val items = (listOf("No music") + MusicTracks.titles).toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Choose music")
            .setSingleChoiceItems(items, selectedTrack + 1) { dialog, which ->
                selectedTrack = which - 1
                loadTrack()
                if (isRunning && mode == Mode.FOCUS) playMusic()
                updateUi()
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun loadTrack() {
        player?.release()
        player = null
        if (selectedTrack < 0) return

        val resId = MusicTracks.resId(this, selectedTrack)
        if (resId == 0) {
            Toast.makeText(
                this,
                "Add ${MusicTracks.rawName(selectedTrack)}.mp3 to res/raw",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        player = MediaPlayer.create(this, resId)?.apply { isLooping = true }
    }

    private fun playMusic() {
        player?.let { if (!it.isPlaying) it.start() }
    }

    private fun pauseMusic() {
        player?.let { if (it.isPlaying) it.pause() }
    }

    private fun stopMusic() {
        player?.let {
            if (it.isPlaying) it.pause()
            it.seekTo(0)
        }
    }
}

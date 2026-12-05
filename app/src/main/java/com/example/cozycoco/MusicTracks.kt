package com.example.cozycoco

import android.content.Context

/**
 * The 5 relaxing tracks.
 *
 * Put 5 royalty-free / CC0 audio files in app/src/main/res/raw/ named exactly:
 * track_1.mp3, track_2.mp3, track_3.mp3, track_4.mp3, track_5.mp3
 * Then rename the titles below to the real song names (and list the credits in your proposal).
 */
object MusicTracks {

    val titles = listOf(
        "Relaxing Track 1",
        "Relaxing Track 2",
        "Relaxing Track 3",
        "Relaxing Track 4",
        "Relaxing Track 5"
    )

    private val rawNames = listOf("track_1", "track_2", "track_3", "track_4", "track_5")

    fun rawName(index: Int): String = rawNames[index]

    /** Returns the R.raw id of the track, or 0 if the file is missing. */
    fun resId(context: Context, index: Int): Int =
        context.resources.getIdentifier(rawNames[index], "raw", context.packageName)
}

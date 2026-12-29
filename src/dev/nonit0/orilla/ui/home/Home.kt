package dev.nonit0.orilla.ui.home

import dev.nonit0.orilla.weather.Weather

/** How long the whole day takes to play, in ms. */
const val PLAYBACK = 12_000

/** What the app is showing, already worked out: a place, a day and a time, or the screen for adding a place. */
class Home(
    val snapshot: Weather.Snapshot,
    val palette: IntArray,
    val forecast: Weather.Forecast?,
    /** Day of the forecast that is showing, and which one is today. */
    val day: Int,
    val today: Int,
    /** Selected minute of the day, or -1 for the present. */
    val minute: Int,
    val now: Long,
    val onPlus: Boolean,
    val playing: Boolean,
    /** The last download failed. */
    val failed: Boolean,
    /** The screens go in a circle: how many places there are, which one this is and what is on either side. */
    val places: Int,
    val position: Int,
    val roomForMore: Boolean,
    val before: Int,
    val after: Int,
) {
    val hasData get() = snapshot.state.hasData && forecast != null
    val hour get() = snapshot.state.hour
}

/** A version newer than the installed one. */
data class Release(val version: String, val installed: String, val error: String, val downloading: Boolean = false)

interface HomeActions : LandscapeView.Listener {
    fun onNow()
    fun onPlay()
    fun onPickDay(day: Int)
    /** Downloads the rain map. */
    fun onLoadMap()
    fun onOpenSettings()
    /** Sends what is showing, as text, to another app. */
    fun onShare()
    fun onOpenCredits()
    /** Shows what is left to port from the original project. */
    fun onOpenUpstream()
    fun onInstall()
    /** "Not now", tapping outside the dialog or going back. */
    fun onPostpone()
    fun onSkipVersion()
}

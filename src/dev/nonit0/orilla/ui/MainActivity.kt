package dev.nonit0.orilla.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import dev.nonit0.orilla.R
import dev.nonit0.orilla.places.Places
import dev.nonit0.orilla.scene.Scene
import dev.nonit0.orilla.ui.home.Home
import dev.nonit0.orilla.ui.home.HomeActions
import dev.nonit0.orilla.ui.home.HomeScreen
import dev.nonit0.orilla.ui.home.LandscapeView
import dev.nonit0.orilla.ui.home.PLAYBACK
import dev.nonit0.orilla.ui.home.RainMapState
import dev.nonit0.orilla.ui.home.Release
import dev.nonit0.orilla.ui.home.shareText
import dev.nonit0.orilla.update.AppUpdater
import dev.nonit0.orilla.update.Upstream
import dev.nonit0.orilla.weather.RainGrid
import dev.nonit0.orilla.weather.Weather
import dev.nonit0.orilla.widget.Widget
import java.io.IOException
import kotlin.concurrent.thread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The app: decides what [HomeScreen] shows. */
class MainActivity : ComponentActivity(), HomeActions {
    private var forecast: Weather.Forecast? = null
    private var places: List<Int> = emptyList()
    private var place by mutableIntStateOf(0)
    /** On the "+" screen, which goes after the last place and before the first. */
    private var onPlus = false
    /** Day selected in the list of the forecast (-1, today) and minute of the day (-1, now). */
    private var day = -1
    private var minute = -1
    /** Place being downloaded, or -1. */
    private var fetching by mutableIntStateOf(-1)
    /** The rain map, the place it is for (-1 when it has to be read again) and the place whose map is being downloaded, or -1. */
    private var rain by mutableStateOf<RainGrid?>(null)
    private var rainPlace = -1
    private var fetchingRain by mutableIntStateOf(-1)
    private var rainFailed by mutableStateOf(false)
    private var playing = false
    private var playback: Job? = null

    /** Widget the app was opened from, or 0. */
    private var fromWidget = 0
    /** The settings were opened and we are coming back. */
    private var returning = false
    private var visible = false

    private var home by mutableStateOf<Home?>(null)
    private var release by mutableStateOf<Release?>(null)
    /** Commits of the original project that are left to port. */
    private var pending by mutableIntStateOf(0)
    private var askToUpdate by mutableStateOf(false)
    private val scroll = ScrollState(0)
    private val settings = registerForActivityResult(StartActivityForResult()) { if (it.resultCode == RESULT_OK) startOver() }

    override fun onCreate(savedInstanceState: Bundle?) {
        val b = savedInstanceState
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(b)
        if (b == null) readIntent(intent)
        else { day = b.getInt("day", -1); minute = b.getInt("minute", -1); onPlus = b.getBoolean("onPlus"); fromWidget = b.getInt("widget") }
        places = Places.all(this)
        place = Places.viewed(this)
        forecast = Weather.forecast(this, place)
        refresh()
        setContent { home?.let { HomeScreen(it, RainMapState(rain, fetchingRain == place, rainFailed), fetching == place, release, pending, askToUpdate, scroll, this) } }
    }

    private fun readIntent(i: Intent) {
        fromWidget = i.getIntExtra("widget", 0)
        if (i.hasExtra("place")) Places.setViewed(this, i.getIntExtra("place", 0))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIntent(intent)
        stop()
        startOver()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("day", day)
        outState.putInt("minute", minute)
        outState.putBoolean("onPlus", onPlus)
        outState.putInt("widget", fromWidget)
    }

    override fun onStart() { super.onStart(); AppUpdater.foreground++ }

    override fun onResume() {
        super.onResume()
        visible = true
        returning = false
        places = Places.all(this)
        if (!roomForMore()) onPlus = false
        if (place != Places.viewed(this)) { place = Places.viewed(this); startOver() }
        forecast = Weather.forecast(this, place)
        rainPlace = -1
        refresh()
        update(10 * Weather.MINUTE)
        followDevice()
        AppUpdater.listener = Runnable { refreshRelease() }
        refreshRelease()
        if (AppUpdater.shouldCheck(this)) lifecycleScope.launch {
            withContext(Dispatchers.IO) { AppUpdater.check(applicationContext) }
            refreshRelease()
        }
        pending = Upstream.pending(this)
        if (Upstream.shouldCheck(this)) lifecycleScope.launch {
            withContext(Dispatchers.IO) { Upstream.check(applicationContext) }
            pending = Upstream.pending(applicationContext)
        }
    }

    override fun onPause() {
        super.onPause()
        visible = false
        val c = applicationContext
        val w = fromWidget
        val s = place
        if (s in places) thread { Widget.follow(c, w, s) }
        AppUpdater.listener = null
        stop()
    }

    override fun onStop() {
        super.onStop()
        AppUpdater.foreground--
        if (!returning && !isChangingConfigurations) fromWidget = 0
    }

    // ---------- what is showing ----------
    /** Back to the present, at the top of the screen. */
    private fun startOver() {
        onPlus = false
        day = -1
        minute = -1
        lifecycleScope.launch { scroll.scrollTo(0) }
    }

    private fun today(now: Long = System.currentTimeMillis()): Int = forecast?.day(now) ?: -1

    /** Works out again what the screen shows. */
    private fun refresh(failed: Boolean = false) {
        if (rainPlace != place) readRain()
        val now = System.currentTimeMillis()
        val o = forecast
        val today = today(now)
        val d = if (day >= 0 && o != null && o.isValid(day)) day else today
        if (o != null && d != today && minute < 0) minute = NOON
        val f = Weather.snapshot(this, place, o, d, minute, now)
        f.state.sweep = playing
        home = Home(
            snapshot = if (onPlus) Weather.plusSnapshot(resources, f.state) else f,
            palette = Scene.pal(f.state),
            forecast = o, day = d, today = today, minute = minute, now = now,
            onPlus = onPlus, playing = playing, failed = failed,
            places = places.size, position = position(), roomForMore = roomForMore(), before = neighbor(-1), after = neighbor(1),
        )
    }

    private fun roomForMore() = places.size < Places.LIMIT
    private fun position() = if (onPlus) places.size else places.indexOf(place)

    /** The screens go in a circle: the places and, if there is room for another, the "+" one. */
    private fun neighbor(step: Int): Int = places.getOrElse((position() + step).mod(places.size + if (roomForMore()) 1 else 0)) { LandscapeView.PLUS }

    // ---------- downloads ----------
    private fun update(maxAge: Long) {
        if (fetching == place) return
        val mine = place
        fetching = mine
        lifecycleScope.launch {
            val (ok, o) = withContext(Dispatchers.IO) {
                Widget.refresh(applicationContext, setOf(mine), true, maxAge) to Weather.forecast(applicationContext, mine)
            }
            if (fetching == mine) fetching = -1
            if (place != mine) return@launch
            forecast = o
            refresh(failed = !ok)
        }
    }

    /** Reads the saved rain map, if there is one; if it is old, asks for another. */
    private fun readRain() {
        val mine = place
        if (rainPlace >= 0) rain = null     // that of another place
        rainPlace = mine
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) { RainGrid.saved(applicationContext, mine) }
            if (rainPlace != mine) return@launch
            rain = saved
            rainFailed = false
            if (saved != null && RainGrid.isStale(applicationContext, mine)) onLoadMap()
        }
    }

    override fun onLoadMap() {
        if (fetchingRain == place) return
        val mine = place
        fetchingRain = mine
        lifecycleScope.launch {
            val fetched = withContext(Dispatchers.IO) { if (RainGrid.update(applicationContext, mine)) RainGrid.saved(applicationContext, mine) else null }
            if (fetchingRain == mine) fetchingRain = -1
            if (place != mine) return@launch
            rainFailed = fetched == null
            if (fetched != null) rain = fetched
        }
    }

    /** If the place that follows the phone changes, starts again with the new one. */
    private fun followDevice() = lifecycleScope.launch {
        if (!withContext(Dispatchers.IO) { Places.followDevice(applicationContext) }) return@launch
        if (!visible || place != Places.here(applicationContext)) return@launch
        forecast = null
        day = -1
        minute = -1
        fetching = -1
        rainPlace = -1
        fetchingRain = -1
        refresh()
        update(0)
    }

    private fun refreshRelease() {
        val v = AppUpdater.available(this)
        release = v?.let { Release(it, AppUpdater.installed(this), AppUpdater.error) }
        if (v == null) askToUpdate = false
        else if (visible && AppUpdater.shouldPrompt(this)) askToUpdate = true
    }

    // ---------- taps ----------
    private fun stop() {
        playback?.cancel()
        playing = false
    }

    override fun onPickMinute(minute: Int) { stop(); this.minute = minute; refresh() }
    override fun onNow() { stop(); day = -1; minute = -1; refresh() }

    override fun onPickDay(day: Int) {
        stop()
        this.day = day
        minute = if (day == today()) -1 else NOON
        refresh()
    }

    override fun onPlay() {
        if (playing) { stop(); refresh(); return }
        if (forecast == null) return
        playing = true
        playback = lifecycleScope.launch {
            val start = SystemClock.uptimeMillis()
            while (true) {
                // By the clock, so that a slow phone skips minutes instead of taking longer
                val m = ((SystemClock.uptimeMillis() - start) * 24 * 60 / PLAYBACK).toInt() / STEP * STEP
                if (m >= 24 * 60) break
                if (m != minute) { minute = m; refresh() }
                delay(16)
            }
            playing = false
            minute = -1     // on another day, refresh() leaves it at noon
            refresh()
        }
    }

    override fun onMove(step: Int): String {
        val to = neighbor(step)
        stop()
        day = -1
        minute = -1
        onPlus = to == LandscapeView.PLUS
        if (onPlus) { refresh(); return getString(R.string.add_place) }
        place = to
        Places.setViewed(this, place)
        forecast = Weather.forecast(this, place)
        refresh()
        update(10 * Weather.MINUTE)
        return Weather.placeName(this, place)
    }

    override fun onUpdate() = update(0)
    override fun onAdd() = openSettings(true)
    override fun onOpenSettings() = openSettings(false)

    override fun onShare() {
        val shown = home ?: return
        val o = shown.forecast ?: return
        if (!shown.hasData) return
        val text = shareText(resources, shown, o, Weather.isFahrenheit(this))
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
    }

    private fun openSettings(search: Boolean) {
        returning = true
        settings.launch(Intent(this, SettingsActivity::class.java).putExtra("search", search))
    }

    override fun onOpenCredits() = openPage("https://open-meteo.com/")
    override fun onOpenUpstream() = openPage(Upstream.CHANGES)

    private fun openPage(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (e: ActivityNotFoundException) { /* no browser */ }
    }

    override fun onInstall() {
        AppUpdater.error = ""
        release = release?.copy(error = "", downloading = true)
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { AppUpdater.install(applicationContext, true) }
            } catch (e: IOException) {
                AppUpdater.error = AppUpdater.reason(applicationContext, e)
                refreshRelease()
            }
        }
    }

    override fun onPostpone() { AppUpdater.postponed = AppUpdater.available(this); askToUpdate = false }
    override fun onSkipVersion() { AppUpdater.mute(this); onPostpone() }

    private companion object {
        const val NOON = 12 * 60
        /** Minutes of the day between one image and the next while it plays. */
        const val STEP = 5
    }
}

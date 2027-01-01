package dev.nonit0.orilla.ui

import android.Manifest
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.lifecycleScope
import dev.nonit0.orilla.R
import dev.nonit0.orilla.places.DeviceLocation
import dev.nonit0.orilla.places.FoundPlace
import dev.nonit0.orilla.places.PlaceSearch
import dev.nonit0.orilla.places.Places
import dev.nonit0.orilla.scene.Scene
import dev.nonit0.orilla.ui.settings.Place
import dev.nonit0.orilla.ui.settings.Purpose
import dev.nonit0.orilla.ui.settings.Saved
import dev.nonit0.orilla.ui.settings.SettingsActions
import dev.nonit0.orilla.ui.settings.SettingsScreen
import dev.nonit0.orilla.ui.settings.SettingsState
import dev.nonit0.orilla.ui.settings.Versions
import dev.nonit0.orilla.update.AppUpdater
import dev.nonit0.orilla.update.UpdateJob
import dev.nonit0.orilla.update.Upstream
import dev.nonit0.orilla.weather.Weather
import dev.nonit0.orilla.widget.TapReceiver
import dev.nonit0.orilla.widget.Widget
import java.io.IOException
import kotlin.concurrent.thread
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext

/** Does what is asked for in [SettingsScreen]. */
class SettingsActivity : ComponentActivity(), SettingsActions {
    /** Widget being configured, or 0. */
    private var widgetId = 0
    private lateinit var state: SettingsState
    /** While it is finding out where the phone is. */
    private var locating: Job? = null
    private val permission = registerForActivityResult(RequestPermission()) { granted ->
        if (granted) onLocate()
        else state.notice = getString(R.string.locate_denied)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0)
        // Anyone can open this screen: only the number of an existing widget of Orilla will do
        if (widgetId != 0 && !Widget.exists(this, widgetId)) widgetId = 0
        if (widgetId != 0) setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        val purpose = when {
            widgetId != 0 -> Purpose.CONFIGURE_WIDGET
            intent.getBooleanExtra("search", false) -> Purpose.ADD_PLACE
            else -> Purpose.SETTINGS
        }
        state = SettingsState(purpose, readSaved(), readVersions())
        setContent { SettingsScreen(state, this) }
        download()
    }

    override fun onStart() { super.onStart(); AppUpdater.foreground++ }
    override fun onStop() {
        super.onStop()
        AppUpdater.foreground--
        // The location is only used with the screen in view
        if (locating?.isActive == true) { locating?.cancel(); state.notice = "" }
    }

    override fun onResume() {
        super.onResume()
        AppUpdater.listener = Runnable { state.versions = readVersions() }
        UpdateJob.scheduleVersionCheck(this)
        state.versions = readVersions()
    }

    override fun onPause() { super.onPause(); AppUpdater.listener = null }

    // ---------- what is saved ----------
    private fun readSaved(): Saved {
        val places = Places.all(this).map { Place(it, Weather.placeName(this, it), Weather.originalName(this, it)) }
        val viewed = Places.viewed(this)
        return Saved(
            places, places.first { it.id == viewed },
            automatic = Weather.automaticLandscape(this, viewed), manual = Weather.manualLandscape(this, viewed),
            roomForMore = places.size < Places.LIMIT, fahrenheit = Weather.isFahrenheit(this), miles = Weather.isMiles(this), clock24 = Weather.is24Hour(this),
            palette = Scene.pal(Weather.snapshot(this, viewed, System.currentTimeMillis()).state),
        )
    }

    private fun reload() { state.saved = readSaved(); state.cannotPin = false }

    /** Paints the widgets again. It has to finish even if this screen is closed. */
    private fun repaintWidgets() { val c = applicationContext; thread { Widget.paintAll(c) } }

    private fun download() = lifecycleScope.launch {
        val ok = withContext(Dispatchers.IO) { Widget.refresh(applicationContext, Places.all(applicationContext), true, 10 * Weather.MINUTE) }
        reload()
        if (!ok) state.notice = getString(R.string.places_failed)
    }

    // ---------- places ----------
    /** In the app, opens that place; when configuring a widget, assigns it. */
    override fun onOpenPlace(place: Int) {
        Places.setViewed(this, place)
        if (widgetId == 0) setResult(RESULT_OK)
        else { Places.setWidget(this, widgetId, place); repaintWidgets() }
        finish()
    }

    override fun onRemovePlace(place: Place) {
        Places.remove(this, place.id)
        reload()
        state.notice = getString(R.string.removed, place.name)
        repaintWidgets()
    }

    override fun onRenamePlace(place: Place, name: String) {
        Weather.rename(this, place.id, name)
        reload()
        repaintWidgets()
    }

    override fun onSortPlaces(order: List<Int>) {
        if (order == state.saved.places.map { it.id }) return
        Places.sort(this, order)
        reload()
    }

    override fun onSearch() {
        val q = state.query.text.toString().trim()
        if (q.length < 2) { state.notice = getString(R.string.search_short); return }
        state.notice = getString(R.string.searching)
        state.results = emptyList()
        lifecycleScope.launch {
            try {
                state.results = withContext(Dispatchers.IO) { PlaceSearch.find(q, getString(R.string.language)) }
                state.notice = if (state.results.isEmpty()) getString(R.string.search_none, q) else getString(R.string.search_choose)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.notice = getString(R.string.search_failed)
            }
        }
    }

    override fun onChoose(found: FoundPlace) = add(found.name, found.lat, found.lon, here = false)

    private fun add(name: String, lat: Double, lon: Double, here: Boolean) {
        // Near the one that already follows the phone, that one is used instead of adding another
        val following = if (here) Places.here(this) else -1
        val place = if (following >= 0 && Places.isNear(this, following, lat, lon)) following else Places.add(this, name, lat, lon)
        if (here) Places.setHere(this, place)
        state.results = emptyList()
        state.query.clearText()
        state.notice = getString(R.string.place_loading, name)
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) { Widget.refresh(applicationContext, setOf(place), true, 10 * Weather.MINUTE) }
            if (ok) { onOpenPlace(place); return@launch }
            reload()
            state.notice = getString(R.string.place_failed, name)
        }
    }

    override fun onLocate() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            return
        }
        val c = applicationContext
        if (DeviceLocation.lastKnown(c, RECENT) == null) {
            if (!DeviceLocation.isOn(c)) { state.notice = getString(R.string.locate_off); return }
            state.notice = getString(R.string.locating)
        }
        locating?.cancel()
        locating = lifecycleScope.launch {
            val found = runInterruptible(Dispatchers.IO) { DeviceLocation.locate(c, RECENT, 15)?.let { it to DeviceLocation.name(c, it) } }
            if (found == null) state.notice = getString(R.string.locate_failed)
            else add(found.second, found.first.latitude, found.first.longitude, here = true)
        }
    }

    // ---------- landscape, widget and units ----------
    override fun onPickLandscape(landscape: Int) {
        Weather.setLandscape(this, state.saved.viewed.id, landscape)
        reload()
        repaintWidgets()
    }

    override fun onOpenSkymere() {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/biplov13b/Skymere"))) } catch (e: ActivityNotFoundException) { /* no browser */ }
    }

    override fun onPinWidget(place: Int) {
        val m = AppWidgetManager.getInstance(this)
        // Android adds the widget number to this intent, so it has to be mutable
        val placed = PendingIntent.getBroadcast(
            this, 200_000 + place * 4 + state.size, Intent(this, TapReceiver::class.java).putExtra("place", place).putExtra("hour", TapReceiver.PLACED),
            PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0,
        )
        state.cannotPin = !m.isRequestPinAppWidgetSupported || !m.requestPinAppWidget(ComponentName(this, Widget.SIZES[state.size]), null, placed)
    }

    override fun onPickFahrenheit(on: Boolean) { Weather.setFahrenheit(this, on); reload(); repaintWidgets() }
    override fun onPickMiles(on: Boolean) { Weather.setMiles(this, on); reload() }
    override fun onPick24Hour(on: Boolean) { Weather.set24Hour(this, on); reload(); repaintWidgets() }

    // ---------- versions ----------
    private fun readVersions(note: String = "") = Versions(
        AppUpdater.installed(this), AppUpdater.available(this), AppUpdater.checksOnOpen(this), AppUpdater.canAutoInstall(), AppUpdater.wantsAuto(this), AppUpdater.isAuto(this),
        Upstream.isWatched(this), AppUpdater.error.ifEmpty { note },
    )

    override fun onToggleCheck() {
        AppUpdater.setChecksOnOpen(this, !AppUpdater.checksOnOpen(this))
        UpdateJob.scheduleVersionCheck(this)
        state.versions = readVersions()
    }

    override fun onToggleAuto() {
        val wants = !AppUpdater.isAuto(this)
        // Saved before asking for the permission: when it is granted, Android may close the app
        AppUpdater.prefs(this).edit().putBoolean("sola", wants).commit()
        UpdateJob.scheduleVersionCheck(this)
        var note = ""
        if (wants && !AppUpdater.hasPermission(this)) {
            try { startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))) }
            catch (e: ActivityNotFoundException) { note = getString(R.string.auto_look) }
        }
        state.versions = readVersions(note)
    }

    override fun onToggleUpstream() {
        Upstream.setWatched(this, !Upstream.isWatched(this))
        state.versions = readVersions()
    }

    override fun onVersion() {
        val c = applicationContext
        val available = AppUpdater.available(c) != null
        AppUpdater.error = ""
        state.versions = readVersions().copy(busy = true)
        lifecycleScope.launch {
            val note = if (available) {
                // If it goes well, Android takes it from here
                try { withContext(Dispatchers.IO) { AppUpdater.install(c, true) }; return@launch }
                catch (e: IOException) { AppUpdater.reason(c, e) }
            } else if (!withContext(Dispatchers.IO) { AppUpdater.check(c) }) getString(R.string.check_failed)
            else if (AppUpdater.available(c) == null) getString(R.string.check_latest)
            else ""
            state.versions = readVersions(note)
        }
    }

    private companion object { const val RECENT = 2 * Weather.HOUR }
}

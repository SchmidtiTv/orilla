package dev.nonit0.orilla.ui.settings

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.nonit0.orilla.places.FoundPlace

/** What the screen was opened for. */
enum class Purpose { SETTINGS, ADD_PLACE, CONFIGURE_WIDGET }

/** [original]: what it is called when it has not been renamed. */
class Place(val id: Int, val name: String, val original: String)

/** What is saved on the phone. A new one is made after every change, which repaints the previews. */
class Saved(
    val places: List<Place>,
    /** The one that was being viewed in the app. */
    val viewed: Place,
    /** The landscape that suits the viewed place, and the one chosen by hand, or -1. */
    val automatic: Int,
    val manual: Int,
    val roomForMore: Boolean,
    val fahrenheit: Boolean,
    val miles: Boolean,
    val clock24: Boolean,
    val palette: IntArray,
)

data class Versions(
    val installed: String,
    /** The new one, or null if there is none. */
    val available: String?,
    /** If off, new versions are neither looked for nor installed by themselves. */
    val checksOnOpen: Boolean,
    val canAutoInstall: Boolean,
    /** They want automatic installs, and whether Android allows them already. */
    val wantsAuto: Boolean,
    val isAuto: Boolean,
    /** Tells when the original project has changes to port. */
    val watchesUpstream: Boolean,
    val note: String,
    val busy: Boolean = false,
)

class SettingsState(val purpose: Purpose, saved: Saved, versions: Versions) {
    var saved by mutableStateOf(saved)
    var versions by mutableStateOf(versions)
    val query = TextFieldState()
    var notice by mutableStateOf("")
    var results by mutableStateOf(emptyList<FoundPlace>())
    /** Size chosen for the new widget: position in Widget.SIZES. */
    var size by mutableIntStateOf(2)
    /** The home screen does not let apps add widgets. */
    var cannotPin by mutableStateOf(false)
}

interface SettingsActions {
    fun onOpenPlace(place: Int)
    fun onRemovePlace(place: Place)
    /** With an empty [name] it goes back to the original one. */
    fun onRenamePlace(place: Place, name: String)
    /** [order]: the numbers of all the places. */
    fun onSortPlaces(order: List<Int>)
    fun onSearch()
    fun onLocate()
    fun onChoose(found: FoundPlace)
    fun onPickLandscape(landscape: Int)
    /** The project that the scenes of the cities come from. */
    fun onOpenSkymere()
    fun onPinWidget(place: Int)
    fun onPickFahrenheit(on: Boolean)
    fun onPickMiles(on: Boolean)
    fun onPick24Hour(on: Boolean)
    fun onToggleCheck()
    fun onToggleAuto()
    fun onToggleUpstream()
    /** Installs the new version or, if there is none, checks for one. */
    fun onVersion()
}

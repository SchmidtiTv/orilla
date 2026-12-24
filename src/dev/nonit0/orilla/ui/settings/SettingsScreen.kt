package dev.nonit0.orilla.ui.settings

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.nonit0.orilla.R
import dev.nonit0.orilla.places.Places
import dev.nonit0.orilla.ui.parts.Option
import dev.nonit0.orilla.ui.parts.OptionRow
import dev.nonit0.orilla.ui.parts.PixelTheme
import dev.nonit0.orilla.ui.parts.Title
import dev.nonit0.orilla.ui.parts.background
import dev.nonit0.orilla.ui.parts.cellFor

/** Places, widget and version. It is also the configuration screen of the widget. */
@Composable
fun SettingsScreen(state: SettingsState, actions: SettingsActions) {
    val metrics = LocalResources.current.displayMetrics
    PixelTheme(state.saved.palette, cellFor(metrics.widthPixels, metrics.density)) {
        BoxWithConstraints(Modifier.fillMaxSize().background().windowInsetsPadding(WindowInsets.safeDrawing)) {
            val width = constraints.maxWidth - Math.round(32 * metrics.density)
            val scroll = rememberScrollState()
            Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(16.dp, 24.dp, 16.dp, 24.dp)) { Sections(state, width, scroll, actions) }
        }
    }
}

@Composable
private fun Sections(state: SettingsState, width: Int, scroll: ScrollState, actions: SettingsActions) {
    val saved = state.saved
    Title(
        when (state.purpose) {
            Purpose.SETTINGS -> stringResource(R.string.your_places)
            Purpose.ADD_PLACE -> stringResource(R.string.add_place)
            Purpose.CONFIGURE_WIDGET -> stringResource(R.string.widget_which_place)
        },
        size = 28,
    )
    if (state.purpose == Purpose.ADD_PLACE) { PlaceFinder(state, actions); return }

    PlaceList(saved, width, scroll, canEdit = saved.places.size > 1 && state.purpose == Purpose.SETTINGS, actions)
    Title(
        if (saved.roomForMore) stringResource(R.string.add_another)
        else stringResource(R.string.places_full, "${Places.LIMIT}"),
        Modifier.padding(top = 28.dp),
    )
    PlaceFinder(state, actions)
    if (state.purpose == Purpose.SETTINGS) {
        LandscapePicker(saved, width, actions)
        WidgetSection(state, actions)
        Units(saved, actions)
    }
    VersionSection(state.versions, actions)
}

@Composable
private fun Units(saved: Saved, actions: SettingsActions) {
    Title(stringResource(R.string.units), Modifier.padding(top = 32.dp))
    OptionRow(
        listOf(Option(stringResource(R.string.celsius_short), stringResource(R.string.celsius)), Option(stringResource(R.string.fahrenheit_short), stringResource(R.string.fahrenheit))),
        if (saved.fahrenheit) 1 else 0, Modifier.padding(top = 10.dp),
    ) { actions.onPickFahrenheit(it == 1) }
    OptionRow(
        listOf(Option(stringResource(R.string.kmh), stringResource(R.string.kilometers)), Option(stringResource(R.string.mph), stringResource(R.string.miles))),
        if (saved.miles) 1 else 0, Modifier.padding(top = 8.dp),
    ) { actions.onPickMiles(it == 1) }
    OptionRow(
        listOf(Option(stringResource(R.string.clock_24_short), stringResource(R.string.clock_24)), Option(stringResource(R.string.clock_12_short), stringResource(R.string.clock_12))),
        if (saved.clock24) 0 else 1, Modifier.padding(top = 8.dp),
    ) { actions.onPick24Hour(it == 0) }
}

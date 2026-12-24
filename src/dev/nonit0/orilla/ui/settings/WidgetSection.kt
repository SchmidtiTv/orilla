package dev.nonit0.orilla.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.nonit0.orilla.R
import dev.nonit0.orilla.ui.parts.Option
import dev.nonit0.orilla.ui.parts.OptionRow
import dev.nonit0.orilla.ui.parts.PixelButton
import dev.nonit0.orilla.ui.parts.PixelText
import dev.nonit0.orilla.ui.parts.Title
import dev.nonit0.orilla.ui.parts.Tone

@Composable
private fun help(state: SettingsState): String =
    if (state.cannotPin) stringResource(R.string.widget_by_hand)
    else stringResource(R.string.widget_help) + " " + stringResource(if (state.saved.places.size > 1) R.string.widget_help_several else R.string.widget_help_one)

/** Adds a widget to the home screen, in the size chosen here. */
@Composable
fun WidgetSection(state: SettingsState, actions: SettingsActions) {
    Title(stringResource(R.string.widget), Modifier.padding(top = 32.dp))
    PixelText(help(state), 18, Tone.SOFT, Modifier.padding(top = 10.dp))
    OptionRow(listOf("2×2", "4×2", "4×4").map { Option(it, stringResource(R.string.widget_size, it)) }, state.size, Modifier.padding(top = 14.dp)) { state.size = it }
    for (place in state.saved.places) PixelButton(
        if (state.saved.places.size == 1) stringResource(R.string.widget_add) else stringResource(R.string.widget_add_for, place.name),
        Modifier.fillMaxWidth().padding(top = 8.dp),
    ) { actions.onPinWidget(place.id) }
}

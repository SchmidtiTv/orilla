package dev.nonit0.orilla.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.nonit0.orilla.R
import dev.nonit0.orilla.ui.parts.LiveText
import dev.nonit0.orilla.ui.parts.PixelButton
import dev.nonit0.orilla.ui.parts.PixelField
import dev.nonit0.orilla.ui.parts.Tone

/** Finds a place by its name or by where the phone is. */
@Composable
fun PlaceFinder(state: SettingsState, actions: SettingsActions) {
    if (state.saved.roomForMore) {
        val keyboard = LocalSoftwareKeyboardController.current
        val search = { keyboard?.hide(); actions.onSearch() }
        PixelField(
            state.query, stringResource(R.string.search_hint), 100, ImeAction.Search, Modifier.fillMaxWidth().padding(top = 10.dp),
            focused = state.purpose == Purpose.ADD_PLACE, onAction = search,
        )
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(8.dp)) {
            PixelButton(stringResource(R.string.search), Modifier.weight(1f), primary = true, onClick = search)
            PixelButton(stringResource(R.string.locate), Modifier.weight(1f), onClick = actions::onLocate)
        }
    }
    LiveText(state.notice, 18, Tone.SOFT, Modifier.padding(top = 14.dp))
    for (found in state.results)
        PixelButton(found.label, Modifier.fillMaxWidth().padding(top = 8.dp), align = Alignment.CenterStart) { actions.onChoose(found) }
}

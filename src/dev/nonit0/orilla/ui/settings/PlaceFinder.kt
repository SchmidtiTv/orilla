package dev.nonit0.orilla.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nonit0.orilla.R
import dev.nonit0.orilla.ui.parts.Frame
import dev.nonit0.orilla.ui.parts.LiveText
import dev.nonit0.orilla.ui.parts.LocalPalette
import dev.nonit0.orilla.ui.parts.PixelButton
import dev.nonit0.orilla.ui.parts.PixelFont
import dev.nonit0.orilla.ui.parts.PixelText
import dev.nonit0.orilla.ui.parts.Tone
import dev.nonit0.orilla.ui.parts.color
import dev.nonit0.orilla.ui.parts.frame

/** Finds a place by its name or by where the phone is. */
@Composable
fun PlaceFinder(state: SettingsState, actions: SettingsActions) {
    if (state.saved.roomForMore) {
        val keyboard = LocalSoftwareKeyboardController.current
        val search = { keyboard?.hide(); actions.onSearch() }
        SearchBox(state, search)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(8.dp)) {
            PixelButton(stringResource(R.string.search), Modifier.weight(1f), primary = true, onClick = search)
            PixelButton(stringResource(R.string.locate), Modifier.weight(1f), onClick = actions::onLocate)
        }
    }
    LiveText(state.notice, 18, Tone.SOFT, Modifier.padding(top = 14.dp))
    for (found in state.results)
        PixelButton(found.label, Modifier.fillMaxWidth().padding(top = 8.dp), align = Alignment.CenterStart) { actions.onChoose(found) }
}

@Composable
private fun SearchBox(state: SettingsState, onSearch: () -> Unit) {
    val focus = remember { FocusRequester() }
    val light = LocalPalette.current.color(Tone.LIGHT)
    // Coming from the "+", the keyboard is ready
    if (state.purpose == Purpose.ADD_PLACE) LaunchedEffect(Unit) { focus.requestFocus() }
    BasicTextField(
        state.query, Modifier.fillMaxWidth().padding(top = 10.dp).focusRequester(focus),
        textStyle = TextStyle(light, 20.sp, fontFamily = PixelFont),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { onSearch() },
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(light),
        decorator = { field ->
            Box(Modifier.frame(Frame.BOARD).padding(16.dp, 14.dp, 16.dp, 18.dp)) {
                if (state.query.text.isEmpty()) PixelText(stringResource(R.string.search_hint), 20, Tone.SOFT)
                field()
            }
        },
    )
}

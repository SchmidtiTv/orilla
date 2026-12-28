package dev.nonit0.orilla.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.nonit0.orilla.R
import dev.nonit0.orilla.ui.parts.PixelButton
import dev.nonit0.orilla.ui.parts.PixelField
import dev.nonit0.orilla.ui.parts.PixelText
import dev.nonit0.orilla.ui.parts.Title
import dev.nonit0.orilla.ui.parts.Tone
import dev.nonit0.orilla.ui.parts.board
import dev.nonit0.orilla.weather.Weather

/** Asks what to call a [place]. */
@Composable
fun RenameDialog(place: Place, onSave: (String) -> Unit, onDismiss: () -> Unit) = Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
    val name = rememberTextFieldState(place.name)
    val save = { onSave(name.text.toString()) }
    Column(Modifier.padding(horizontal = 16.dp).widthIn(max = 380.dp).fillMaxWidth().board().verticalScroll(rememberScrollState())) {
        Title(stringResource(R.string.rename_title))
        PixelField(name, place.original, Weather.MAX_NAME, ImeAction.Done, Modifier.fillMaxWidth().padding(top = 12.dp), focused = true, onAction = save)
        PixelText(stringResource(R.string.rename_help), 17, Tone.SOFT, Modifier.padding(top = 8.dp))
        PixelButton(stringResource(R.string.save), Modifier.fillMaxWidth().padding(top = 14.dp), primary = true, onClick = save)
        PixelButton(stringResource(R.string.cancel), Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onDismiss)
    }
}

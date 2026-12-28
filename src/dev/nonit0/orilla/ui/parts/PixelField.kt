package dev.nonit0.orilla.ui.parts

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Text field of one line, for up to [max] characters. With [focused], the keyboard is ready when it appears. */
@Composable
fun PixelField(text: TextFieldState, hint: String, max: Int, action: ImeAction, modifier: Modifier = Modifier, focused: Boolean = false, onAction: () -> Unit) {
    val focus = remember { FocusRequester() }
    val light = LocalPalette.current.color(Tone.LIGHT)
    if (focused) LaunchedEffect(Unit) { focus.requestFocus() }
    BasicTextField(
        text, modifier.focusRequester(focus),
        // One that was already longer can still be shortened
        inputTransformation = InputTransformation { if (length > max && length > originalText.length) revertAllChanges() },
        textStyle = TextStyle(light, 20.sp, fontFamily = PixelFont),
        keyboardOptions = KeyboardOptions(imeAction = action),
        onKeyboardAction = { onAction() },
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(light),
        decorator = { field ->
            Box(Modifier.frame(Frame.BOARD).padding(16.dp, 14.dp, 16.dp, 18.dp)) {
                if (text.text.isEmpty()) PixelText(hint, 20, Tone.SOFT)
                field()
            }
        },
    )
}

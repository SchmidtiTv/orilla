package dev.nonit0.orilla.ui.parts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class Option(val text: String, val spoken: String)

/** Several options side by side; the selected one is light. */
@Composable
fun OptionRow(options: List<Option>, selected: Int, modifier: Modifier = Modifier, onPick: (Int) -> Unit) =
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        for ((i, o) in options.withIndex())
            PixelButton(o.text, Modifier.weight(1f), primary = i == selected, description = o.spoken, selected = i == selected) { onPick(i) }
    }

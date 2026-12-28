package dev.nonit0.orilla.ui.home

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import dev.nonit0.orilla.ui.parts.PixelText
import dev.nonit0.orilla.ui.parts.SpriteImage
import dev.nonit0.orilla.ui.parts.Tone
import dev.nonit0.orilla.ui.parts.board
import dev.nonit0.orilla.weather.Alert
import dev.nonit0.orilla.weather.Weather

/** Warns about what is coming, if there is anything. */
@Composable
fun AlertBoard(o: Weather.Forecast, now: Long, modifier: Modifier) {
    val r = LocalResources.current
    val alert = remember(o, now / Weather.MINUTE) { Alert.next(r, o, now) } ?: return
    Row(modifier.board(), verticalAlignment = Alignment.CenterVertically) {
        SpriteImage(alert.sprite)
        PixelText(alert.text, 20, Tone.WARM, Modifier.weight(1f).padding(start = 12.dp))
    }
}

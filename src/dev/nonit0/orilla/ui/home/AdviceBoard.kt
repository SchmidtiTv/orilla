package dev.nonit0.orilla.ui.home

import android.content.res.Resources
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import dev.nonit0.orilla.scene.Drawings
import dev.nonit0.orilla.ui.parts.PixelText
import dev.nonit0.orilla.ui.parts.SpriteImage
import dev.nonit0.orilla.ui.parts.Tone
import dev.nonit0.orilla.ui.parts.board
import dev.nonit0.orilla.ui.parts.rememberBeat
import dev.nonit0.orilla.weather.Advice
import dev.nonit0.orilla.weather.Weather

internal fun adviceFor(r: Resources, o: Weather.Forecast, day: Int, hour: Int, now: Long) = Advice.forHour(r, o, day, hour, o.night(o.instant(day, hour * 60)), now)

/** The cat and what it says. */
@Composable
fun AdviceBoard(o: Weather.Forecast, day: Int, hour: Int, now: Long, modifier: Modifier) {
    val r = LocalResources.current
    val advice = remember(o, day, hour) { adviceFor(r, o, day, hour, now) }
    Row(modifier.board(), verticalAlignment = Alignment.CenterVertically) {
        Cat(advice)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            PixelText(advice.title, 24, Tone.LIGHT)
            PixelText(advice.detail, 18, Tone.SOFT, Modifier.padding(top = 6.dp))
        }
    }
}

/** It moves its tail and blinks now and then. */
@Composable
private fun Cat(advice: Advice) {
    val beat = rememberBeat(600)
    val frame = if (beat % 9 == 8) 3 else beat / 3 % 2 * 2
    SpriteImage(remember(advice, frame) { Drawings.cat(advice.item, advice.asleep, frame) })
}

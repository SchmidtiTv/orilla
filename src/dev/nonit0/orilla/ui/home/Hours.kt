package dev.nonit0.orilla.ui.home

import android.content.res.Resources
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import dev.nonit0.orilla.R
import dev.nonit0.orilla.scene.Drawings
import dev.nonit0.orilla.scene.Sprite
import dev.nonit0.orilla.ui.parts.Frame
import dev.nonit0.orilla.ui.parts.LocalCell
import dev.nonit0.orilla.ui.parts.PixelText
import dev.nonit0.orilla.ui.parts.SpriteImage
import dev.nonit0.orilla.ui.parts.Title
import dev.nonit0.orilla.ui.parts.Tone
import dev.nonit0.orilla.ui.parts.framedButton
import dev.nonit0.orilla.weather.Weather
import kotlinx.coroutines.flow.first

private class Hour(val time: String, val sprite: Sprite, val degrees: String, val rain: String?, val spoken: String)

private fun hours(r: Resources, o: Weather.Forecast, day: Int) = List(24) { h ->
    val i = o.slot(day, h)
    val code = o.value("weather_code", i).toInt()
    val night = o.night(o.instant(day, h * 60))
    val p = o.value("precipitation_probability", i)
    val t = degrees(o.value("temperature_2m", i))
    val time = Weather.clock(h)
    Hour(time, Drawings.weather(code, night), t, rain(p), withRain(r, "$time, ${Weather.name(r, code, night)}, $t", p))
}

/** The day hour by hour, in a strip that follows the selected one. */
@Composable
fun Hours(o: Weather.Forecast, day: Int, today: Int, selected: Int, playing: Boolean, onPick: (Int) -> Unit, side: Modifier) {
    val r = LocalResources.current
    val hours = remember(o, day) { hours(r, o, day) }
    val wet = hours.any { it.rain != null }
    val range = stringResource(R.string.range, degrees(o.dayValue("temperature_2m_min", day)), degrees(o.dayValue("temperature_2m_max", day)))
    Title(dayName(r, o, day, today, true) + ", " + range, side.padding(top = 8.dp))

    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val width = with(density) { max(58.dp, (21 * LocalCell.current).toDp()) }
    LaunchedEffect(o, day, selected) {
        val viewport = snapshotFlow { scroll.viewportSize }.first { it > 0 }
        val center = with(density) { (16.dp + (width + 4.dp) * selected + width / 2).roundToPx() } - viewport / 2
        if (playing) scroll.animateScrollTo(center, tween(PLAYBACK / 24, easing = LinearEasing)) else scroll.animateScrollTo(center)
    }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(scroll).padding(horizontal = 16.dp), Arrangement.spacedBy(4.dp)) {
        for ((h, hour) in hours.withIndex()) {
            val on = h == selected
            Column(
                Modifier.width(width).framedButton(if (on) Frame.BUTTON else Frame.BOARD, hour.spoken, on) { onPick(h) }.padding(top = 10.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PixelText(hour.time, 18, if (on) Tone.LIGHT else Tone.SOFT)
                SpriteImage(hour.sprite, Modifier.padding(top = 8.dp))
                PixelText(hour.degrees, 22, Tone.LIGHT, Modifier.padding(top = 6.dp))
                if (wet) PixelText(hour.rain ?: " ", 16, Tone.COLD, Modifier.padding(top = 4.dp))
            }
        }
    }
}

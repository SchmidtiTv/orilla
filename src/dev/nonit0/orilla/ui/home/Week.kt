package dev.nonit0.orilla.ui.home

import android.content.res.Resources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.nonit0.orilla.R
import dev.nonit0.orilla.scene.Drawings
import dev.nonit0.orilla.scene.Sprite
import dev.nonit0.orilla.ui.parts.Frame
import dev.nonit0.orilla.ui.parts.PixelText
import dev.nonit0.orilla.ui.parts.SpriteImage
import dev.nonit0.orilla.ui.parts.Title
import dev.nonit0.orilla.ui.parts.Tone
import dev.nonit0.orilla.ui.parts.WideSprite
import dev.nonit0.orilla.ui.parts.framedButton
import dev.nonit0.orilla.weather.Weather
import kotlin.math.max

/** [from] and [to] are where the day falls within the range of the whole week, from 0 to 1. */
private class Day(
    val index: Int, val name: String, val sprite: Sprite, val rain: String?,
    val low: String, val high: String, val from: Float, val to: Float, val spoken: String,
)

private fun days(r: Resources, o: Weather.Forecast, today: Int): List<Day> {
    val valid = (0 until o.dayCount()).filter { o.isValid(it) }
    val coldest = valid.minOf { o.dayValue("temperature_2m_min", it) }
    val span = max(1.0, valid.maxOf { o.dayValue("temperature_2m_max", it) } - coldest)
    return valid.map { i ->
        val code = o.dayValue("weather_code", i).toInt()
        val a = o.dayValue("temperature_2m_min", i)
        val b = o.dayValue("temperature_2m_max", i)
        val p = o.dayValue("precipitation_probability_max", i)
        Day(
            i, dayName(r, o, i, today, false), Drawings.weather(code, false), rain(p), degrees(a), degrees(b),
            ((a - coldest) / span).toFloat(), ((b - coldest) / span).toFloat(),
            withRain(r, r.getString(R.string.spoken_day, dayName(r, o, i, today, true), Weather.name(r, code, false), degrees(a), degrees(b)), p),
        )
    }
}

@Composable
fun Week(o: Weather.Forecast, selected: Int, today: Int, onPick: (Int) -> Unit, modifier: Modifier) = Column(modifier) {
    val r = LocalResources.current
    val days = remember(o, today) { days(r, o, today) }
    // The names of the days are longer in English
    val (name, range) = if (stringResource(R.string.language) == "es") 1.1f to 1.5f else 1.5f to 1.1f
    Title(stringResource(R.string.week))
    Column(Modifier.padding(top = 8.dp), Arrangement.spacedBy(4.dp)) {
        for (d in days) Row(
            Modifier.fillMaxWidth().framedButton(if (d.index == selected) Frame.BUTTON else Frame.BOARD, d.spoken, d.index == selected) { onPick(d.index) }
                .defaultMinSize(minHeight = 52.dp).padding(12.dp, 6.dp, 12.dp, 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PixelText(d.name, 20, if (d.index < today) Tone.SOFT else Tone.LIGHT, Modifier.weight(name))
            SpriteImage(d.sprite)
            PixelText(d.rain ?: "", 17, Tone.COLD, Modifier.weight(.9f), TextAlign.Center)
            PixelText(d.low, 20, Tone.COLD, Modifier.weight(.6f), TextAlign.End)
            Spacer(Modifier.width(8.dp))
            WideSprite(Modifier.weight(range)) { Drawings.range(it, d.from, d.to, -1f) }
            Spacer(Modifier.width(8.dp))
            PixelText(d.high, 20, Tone.WARM, Modifier.weight(.6f), TextAlign.End)
        }
    }
}

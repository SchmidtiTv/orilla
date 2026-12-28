package dev.nonit0.orilla.ui.home

import android.content.res.Resources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.nonit0.orilla.R
import dev.nonit0.orilla.scene.Drawings
import dev.nonit0.orilla.ui.parts.PixelText
import dev.nonit0.orilla.ui.parts.SpriteImage
import dev.nonit0.orilla.ui.parts.Title
import dev.nonit0.orilla.ui.parts.Tone
import dev.nonit0.orilla.ui.parts.WideSprite
import dev.nonit0.orilla.ui.parts.board
import dev.nonit0.orilla.weather.Astronomy
import dev.nonit0.orilla.weather.Weather

private fun sunText(r: Resources, o: Weather.Forecast, day: Int): String {
    val rise = o.sunrise(day)
    val set = o.sunset(day)
    if (set <= rise) return r.getString(R.string.sun_none)
    val daylight = (set - rise) / Weather.MINUTE
    return r.getString(R.string.sun_text, Weather.clock(rise, o.zone), Weather.clock(set, o.zone), "${daylight / 60}", "${daylight % 60}")
}

/** The name of the phase, and when it rises and sets, in the order it happens. */
private fun moonTexts(r: Resources, o: Weather.Forecast, day: Int, phase: Float): List<String> {
    // The moon is calculated with an error of a few minutes: it is given in steps of 5
    fun rounded(ms: Long) = Weather.clock((ms + 150_000) / 300_000 * 300_000, o.zone)
    val (rise, set) = Astronomy.moon(o.startOf(day), o.startOf(day + 1), o.lat, o.lon)
    val events = listOf(rise to r.getString(R.string.rises_at, rounded(rise)), set to r.getString(R.string.sets_at, rounded(set)))
    return listOf(r.getStringArray(R.array.moon_phases)[Astronomy.phaseIndex(phase)]) + events.filter { it.first != 0L }.sortedBy { it.first }.map { it.second }
}

@Composable
fun SunAndMoon(o: Weather.Forecast, day: Int, minute: Int, modifier: Modifier) = Column(modifier) {
    val r = LocalResources.current
    val phase = remember(o, day) { Astronomy.phase(o.instant(day, 12 * 60)) }
    val sun = remember(o, day) { sunText(r, o, day) }
    val moon = remember(o, day) { moonTexts(r, o, day, phase) }
    Title(stringResource(R.string.sun_and_moon))
    Column(Modifier.fillMaxWidth().padding(top = 8.dp).board()) {
        WideSprite(Modifier.fillMaxWidth()) { Drawings.sunPath(it, o.minute(o.sunrise(day)) / 1440f, o.minute(o.sunset(day)) / 1440f, minute / 1440f) }
        PixelText(sun, 18, Tone.LIGHT, Modifier.padding(top = 10.dp))
        Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            SpriteImage(remember(phase) { Drawings.moon(phase) })
            Column(Modifier.padding(start = 16.dp).semantics(mergeDescendants = true) {}, Arrangement.spacedBy(4.dp)) {
                for (line in moon) PixelText(line, 18, Tone.LIGHT)
            }
        }
    }
}

package dev.nonit0.orilla.ui.home

import android.content.res.Resources
import android.graphics.Bitmap
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.nonit0.orilla.R
import dev.nonit0.orilla.scene.RainMap
import dev.nonit0.orilla.scene.Scene
import dev.nonit0.orilla.scene.Sprite
import dev.nonit0.orilla.ui.parts.LiveText
import dev.nonit0.orilla.ui.parts.PixelButton
import dev.nonit0.orilla.ui.parts.PixelText
import dev.nonit0.orilla.ui.parts.SpriteImage
import dev.nonit0.orilla.ui.parts.Title
import dev.nonit0.orilla.ui.parts.Tone
import dev.nonit0.orilla.ui.parts.board
import dev.nonit0.orilla.ui.parts.rememberBeat
import dev.nonit0.orilla.weather.RainGrid
import dev.nonit0.orilla.weather.Weather
import java.lang.Math.round
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.min

/** Cells on each side of the map. */
private const val SIDE = 96

/** What is known about the rain map of the place. [grid] is null until it is downloaded for the first time. */
class RainMapState(val grid: RainGrid?, val loading: Boolean, val failed: Boolean)

/** The rain around the place in the next hours. It is only downloaded when the button is tapped; from then on, it is kept up to date. */
@Composable
fun RainMapBoard(map: RainMapState, zone: TimeZone, palette: Int, onLoad: () -> Unit, modifier: Modifier) = Column(modifier) {
    Title(stringResource(R.string.rain_map))
    Column(Modifier.fillMaxWidth().padding(top = 8.dp).board()) {
        val beat = rememberBeat(1200)
        val now = remember(beat, map.grid) { System.currentTimeMillis() }
        val grid = map.grid
        val current = grid != null && grid.hourAt(now) >= 0
        if (grid != null && current) Forecast(grid, zone, palette, beat, now)
        val note = when {
            map.failed -> stringResource(R.string.map_failed)
            grid == null -> stringResource(R.string.map_about)
            !current -> stringResource(R.string.map_expired, Weather.date(LocalResources.current, grid.fetchedAt, zone, true), Weather.clock(grid.fetchedAt, zone))
            else -> ""
        }
        if (note.isNotEmpty()) LiveText(note, 17, Tone.SOFT, if (current) Modifier.padding(top = 8.dp) else Modifier)
        PixelButton(
            stringResource(if (map.loading) R.string.map_loading else if (current) R.string.map_refresh else R.string.map_load),
            Modifier.fillMaxWidth().padding(top = 10.dp), enabled = !map.loading, onClick = onLoad,
        )
    }
}

/** The map with its hour, its legend and its buttons. */
@Composable
private fun Forecast(grid: RainGrid, zone: TimeZone, palette: Int, beat: Int, now: Long) {
    val r = LocalResources.current
    var percent by rememberSaveable { mutableStateOf(false) }
    var hour by remember(grid.fetchedAt) { mutableIntStateOf(grid.hourAt(now)) }
    var playing by remember(grid.fetchedAt) { mutableStateOf(false) }
    LaunchedEffect(beat) { if (playing) hour = (hour + 1) % grid.hours.size }
    val rain = (if (percent) grid.chances else grid.amounts)[hour]
    val status = remember(grid, hour, percent, now / Weather.MINUTE) { status(r, grid, zone, hour, percent, now) }
    Map(remember(grid, rain, palette, beat) { RainMap.paint(SIDE, grid.relief, rain, percent, palette, beat) }, hour, grid.hours.size, status) { playing = false; hour = it }
    PixelText(status, 17, Tone.SOFT, Modifier.padding(top = 8.dp))
    Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        // In percent the colors say how likely it is, not how much falls
        val each = Modifier.weight(1f)
        Key(Scene.RAIN_BLUE, stringResource(if (percent) R.string.map_possible else R.string.map_light), each)
        Key(if (percent) Scene.CAT else Scene.SUN, stringResource(if (percent) R.string.map_likely else R.string.map_moderate), each)
        Key(Scene.RED, stringResource(if (percent) R.string.map_certain else R.string.map_heavy), each)
    }
    Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(8.dp)) {
        PixelButton(if (playing) stringResource(R.string.map_pause) else stringResource(R.string.map_play, "${grid.hours.size}"), Modifier.weight(1f)) { playing = !playing }
        val unit = if (percent) "%" else Weather.rainUnit(r)
        PixelButton(unit, Modifier.weight(1f), description = stringResource(R.string.map_unit, unit)) { percent = !percent }
    }
}

/** What falls on the place at that hour, and the most that falls around it. */
private fun status(r: Resources, grid: RainGrid, zone: TimeZone, hour: Int, percent: Boolean, now: Long): String {
    val rain = (if (percent) grid.chances else grid.amounts)[hour]
    fun text(v: Float) = if (v.isNaN()) r.getString(R.string.map_no_data) else if (percent) "${round(v)} %" else Weather.rainAmount(r, v.toDouble())
    val most = rain.filterNot { it.isNaN() }.maxOrNull() ?: Float.NaN
    var s = r.getString(R.string.map_status, Weather.clock(grid.hours[hour], zone), text(rain[RainMap.POINTS / 2]), text(most))
    if (grid.relief != null) s = r.getString(R.string.map_relief, s)
    val age = (now - grid.fetchedAt) / Weather.HOUR
    return if (age >= 3) r.getString(R.string.old_hours, s, "$age") else s
}

/** The map itself: tapping it or dragging sideways goes through the hours, like the bars of the landscape. */
@Composable
private fun Map(px: IntArray, hour: Int, hours: Int, status: String, onPick: (Int) -> Unit) = BoxWithConstraints(Modifier.fillMaxWidth(), Alignment.Center) {
    val image = remember(px) { Bitmap.createBitmap(px, SIDE, SIDE, Bitmap.Config.ARGB_8888).asImageBitmap() }
    val pick by rememberUpdatedState(onPick)
    val spoken = stringResource(R.string.map_spoken)
    with(LocalDensity.current) {
        // A whole number of pixels per cell, so that all of them are the same size
        val side = SIDE * max(1, min(constraints.maxWidth, 300.dp.roundToPx()) / SIDE)
        fun hourAt(x: Float) = (x / side * hours).toInt().coerceIn(0, hours - 1)
        Spacer(
            Modifier.size(side.toDp())
                .pointerInput(hours, side) { detectTapGestures { pick(hourAt(it.x)) } }
                .pointerInput(hours, side) { detectHorizontalDragGestures { change, _ -> change.consume(); pick(hourAt(change.position.x)) } }
                .semantics {
                    contentDescription = spoken
                    stateDescription = status
                    progressBarRangeInfo = ProgressBarRangeInfo(hour.toFloat(), 0f..(hours - 1).toFloat(), max(0, hours - 2))
                    setProgress { pick(round(it).coerceIn(0, hours - 1)); true }
                }
                .drawBehind { drawImage(image, dstSize = IntSize(side, side), filterQuality = FilterQuality.None) }
        )
    }
}

/** One color of the legend. */
@Composable
private fun Key(tone: Int, text: String, modifier: Modifier) = Row(modifier, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
    SpriteImage(remember(tone) { Sprite(4, 4).rect(0, 0, 4, 4, tone) })
    PixelText(text, 15, Tone.SOFT)
}

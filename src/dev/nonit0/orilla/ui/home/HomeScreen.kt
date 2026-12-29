package dev.nonit0.orilla.ui.home

import android.content.res.Resources
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.nonit0.orilla.R
import dev.nonit0.orilla.scene.Drawings
import dev.nonit0.orilla.scene.Scene
import dev.nonit0.orilla.ui.parts.PixelButton
import dev.nonit0.orilla.ui.parts.PixelText
import dev.nonit0.orilla.ui.parts.PixelTheme
import dev.nonit0.orilla.ui.parts.Tone
import dev.nonit0.orilla.ui.parts.WideSprite
import dev.nonit0.orilla.ui.parts.background
import dev.nonit0.orilla.ui.parts.cellFor
import dev.nonit0.orilla.weather.Weather
import java.lang.Math.round
import java.util.TimeZone
import kotlinx.coroutines.launch

/** The landscape on top, explored with a finger, and below it the data for the selected hour. In landscape orientation, side by side. */
@Composable
fun HomeScreen(home: Home, map: RainMapState, updating: Boolean, release: Release?, pending: Int, askToUpdate: Boolean, scroll: ScrollState, actions: HomeActions) {
    val metrics = LocalResources.current.displayMetrics
    val wide = metrics.widthPixels > metrics.heightPixels || metrics.widthPixels / metrics.density >= 700
    val column = if (wide) metrics.widthPixels * 9 / 20 else metrics.widthPixels
    PixelTheme(home.palette, cellFor(column, metrics.density)) {
        val density = LocalDensity.current
        val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        val top = WindowInsets.systemBars.getTop(density)
        val bars = insets.asPaddingValues()
        val bottom = 24.dp + bars.calculateBottomPadding()
        Box(Modifier.fillMaxSize().background()) {
            if (wide) Row {
                Scenery(home, top, actions, Modifier.weight(9f).fillMaxHeight())
                Sections(
                    home, map, updating, release, pending, scroll, actions,
                    Modifier.weight(11f).fillMaxHeight().verticalScroll(scroll)
                        .padding(top = 8.dp + bars.calculateTopPadding(), end = bars.calculateEndPadding(LocalLayoutDirection.current), bottom = bottom),
                )
            } else {
                // Part of what is below is left showing, so it is clear that there is more
                val sceneryHeight = round(metrics.heightPixels * .6f)
                Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                    Scenery(home, top, actions, Modifier.fillMaxWidth().height(with(density) { sceneryHeight.toDp() }))
                    Sections(home, map, updating, release, pending, scroll, actions, Modifier.fillMaxWidth().padding(top = 8.dp, bottom = bottom))
                }
                // Keeps the texts from going under the status bar
                val veiled by remember(sceneryHeight, top) { derivedStateOf { scroll.value > sceneryHeight - top } }
                if (veiled) Box(Modifier.fillMaxWidth().height(with(density) { top.toDp() }).background())
            }
        }
        if (askToUpdate && release != null) ReleaseDialog(home, release, actions)
    }
}

@Composable
private fun Sections(home: Home, map: RainMapState, updating: Boolean, release: Release?, pending: Int, scroll: ScrollState, actions: HomeActions, modifier: Modifier) = Column(modifier) {
    val scope = rememberCoroutineScope()
    val side = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
    if (release != null) ReleaseBanner(release, actions, side.padding(top = 8.dp))
    if (pending > 0 && !home.onPlus) UpstreamNote(pending, actions, side.padding(top = 8.dp))
    if (home.onPlus) AddPlace(actions, side.padding(top = 8.dp))
    val o = home.forecast
    if (home.hasData && o != null) {
        // It is about what comes from now on, so it only shows with today
        if (home.day == home.today) AlertBoard(o, home.now, side.padding(top = 8.dp, bottom = 8.dp))
        Hours(o, home.day, home.today, home.hour, home.playing, { actions.onPickMinute(it * 60) }, side)
        AdviceBoard(o, home.day, home.hour, home.now, side.padding(top = 16.dp))
        Week(o, home.day, home.today, { actions.onPickDay(it); scope.launch { scroll.animateScrollTo(0) } }, side.padding(top = 28.dp))
        SunAndMoon(o, home.day, if (home.minute < 0) o.minute(home.now) else home.minute, side.padding(top = 28.dp))
        Air(o, home.day, home.hour, side.padding(top = 28.dp))
        RainMapBoard(map, o.zone, Scene.palette(home.snapshot.state), actions::onLoadMap, side.padding(top = 28.dp))
    } else if (!home.onPlus) PixelText(
        stringResource(R.string.no_data),
        20, Tone.LIGHT, side.padding(top = 12.dp),
    )
    if (!home.onPlus) PixelText(status(LocalResources.current, home), 17, Tone.SOFT, side.padding(top = 28.dp))
    Row(side.padding(top = 12.dp).height(IntrinsicSize.Min), Arrangement.spacedBy(8.dp)) {
        val each = Modifier.weight(1f).fillMaxHeight()
        if (!home.onPlus) PixelButton(if (updating) stringResource(R.string.updating) else stringResource(R.string.update), each, onClick = actions::onUpdate)
        PixelButton(stringResource(R.string.places_and_settings), each, onClick = actions::onOpenSettings)
    }
    if (home.hasData) PixelButton(stringResource(R.string.share), side.padding(top = 8.dp), onClick = actions::onShare)
    Box(side.padding(top = 8.dp).heightIn(min = 48.dp).clickable(null, null, role = Role.Button, onClick = actions::onOpenCredits), Alignment.CenterStart) {
        PixelText(stringResource(R.string.credits), 17, Tone.SOFT)
    }
}

/** When the data is from, or why there is none. */
private fun status(r: Resources, home: Home): String {
    val o = home.forecast
    if (home.failed) return r.getString(R.string.download_failed)
    if (!home.hasData || o == null) return home.snapshot.text
    val zone = TimeZone.getDefault()
    val time = Weather.clock(o.fetchedAt, zone)
    return if (home.now - o.fetchedAt > 20 * Weather.HOUR) r.getString(R.string.updated_on, time, Weather.date(r, o.fetchedAt, zone, true)) else r.getString(R.string.updated_at, time)
}

@Composable
private fun AddPlace(actions: HomeActions, modifier: Modifier) = Column(modifier) {
    PixelText(stringResource(R.string.add_place_text), 20, Tone.LIGHT)
    PixelButton(stringResource(R.string.find_place), Modifier.fillMaxWidth().padding(top = 14.dp), primary = true, onClick = actions::onAdd)
    WideSprite(Modifier.fillMaxWidth().padding(top = 20.dp), Drawings::placeholders)
}

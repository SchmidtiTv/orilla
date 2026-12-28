package dev.nonit0.orilla.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.nonit0.orilla.R
import dev.nonit0.orilla.scene.Drawings
import dev.nonit0.orilla.ui.parts.Frame
import dev.nonit0.orilla.ui.parts.LocalCell
import dev.nonit0.orilla.ui.parts.PixelButton
import dev.nonit0.orilla.ui.parts.SpriteImage
import dev.nonit0.orilla.ui.parts.Tone
import dev.nonit0.orilla.ui.parts.framedButton

/** The landscape with its controls on top. [top] is the height of the status bar, in pixels. */
@Composable
fun Scenery(home: Home, top: Int, actions: HomeActions, modifier: Modifier) = Box(modifier.clipToBounds()) {
    val cell = LocalCell.current
    var view by remember { mutableStateOf<LandscapeView?>(null) }
    AndroidView(
        factory = { LandscapeView(it, actions).also { v -> view = v } },
        // Its own layer, so that its animation does not redraw the controls on top
        modifier = Modifier.fillMaxSize().graphicsLayer(),
        onRelease = { it.close() },
        update = { it.show(home.snapshot, cell, top, home.before, home.after, home.playing) },
    )
    LifecycleResumeEffect(view) {
        view?.setAnimating(true)
        onPauseOrDispose { view?.setAnimating(false) }
    }
    with(LocalDensity.current) {
        val places = stringResource(R.string.your_places)
        // The landscape writes the name of the city; its touch area goes on top
        if (!home.onPlus) Spacer(
            Modifier.padding(top = top.toDp()).size((95 * cell).toDp(), max(48.dp, (30 * cell).toDp()))
                .clickable(null, null, role = Role.Button, onClick = actions::onOpenSettings)
                .semantics { contentDescription = places }
        )
        val bottom = (46 * cell).toDp()
        if (home.hasData) Row(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = (12 * cell).toDp()).padding(bottom = bottom),
            Arrangement.SpaceBetween, Alignment.CenterVertically,
        ) {
            if (home.minute >= 0 || home.day != home.today) PixelButton(stringResource(R.string.now), minHeight = 48.dp, onClick = actions::onNow)
            else Spacer(Modifier.width(1.dp))
            Box(
                Modifier.size(56.dp, 48.dp).framedButton(Frame.BUTTON, stringResource(R.string.play_day), onClick = actions::onPlay),
                Alignment.Center,
            ) { SpriteImage(if (home.playing) Drawings.pause(Tone.LIGHT) else Drawings.play(Tone.LIGHT)) }
        }
        // The dots are centered on the screen, level with the controls
        SpriteImage(
            Drawings.dots(home.places, home.position, home.roomForMore),
            Modifier.align(Alignment.BottomCenter).padding(bottom = bottom + 24.dp - (3 * cell).toDp()),
        )
    }
}

package dev.nonit0.orilla.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.nonit0.orilla.R
import dev.nonit0.orilla.scene.Drawings
import dev.nonit0.orilla.ui.parts.LiveText
import dev.nonit0.orilla.ui.parts.PixelButton
import dev.nonit0.orilla.ui.parts.SpriteImage
import dev.nonit0.orilla.ui.parts.Title
import dev.nonit0.orilla.ui.parts.Tone
import dev.nonit0.orilla.ui.parts.board

@Composable
fun ReleaseBanner(release: Release, actions: HomeActions, modifier: Modifier) = Column(modifier.board()) {
    val error = if (release.error.isEmpty()) "" else " " + release.error
    LiveText(stringResource(R.string.release_banner, release.version) + error, 20, Tone.LIGHT)
    PixelButton(
        if (release.downloading) stringResource(R.string.downloading) else stringResource(R.string.install_version, release.version),
        Modifier.fillMaxWidth().padding(top = 12.dp), primary = true, enabled = !release.downloading, onClick = actions::onInstall,
    )
}

/** Small reminder that the original project has changes that are not here yet. */
@Composable
fun UpstreamNote(pending: Int, actions: HomeActions, modifier: Modifier) =
    PixelButton(stringResource(R.string.upstream_pending, "$pending"), modifier, size = 17, minHeight = 48.dp, onClick = actions::onOpenUpstream)

/** It stays open during the download, to show that it is working on it and whether it fails. */
@Composable
fun ReleaseDialog(home: Home, release: Release, actions: HomeActions) = Dialog(actions::onPostpone, DialogProperties(usePlatformDefaultWidth = false)) {
    Column(Modifier.padding(horizontal = 16.dp).widthIn(max = 420.dp).fillMaxWidth().board().verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val r = LocalResources.current
            val item = remember(home.forecast, home.day, home.hour) {
                if (home.forecast != null && home.hasData) adviceFor(r, home.forecast, home.day, home.hour, home.now).item else Drawings.NONE
            }
            SpriteImage(remember(item) { Drawings.cat(item, false, 0) })
            Title(stringResource(R.string.release_title), Modifier.weight(1f).padding(start = 12.dp))
        }
        val text = release.error.ifEmpty {
            stringResource(R.string.release_text, release.version, release.installed)
        }
        LiveText(text, 20, Tone.LIGHT, Modifier.padding(top = 14.dp))
        val below = Modifier.fillMaxWidth().padding(top = 8.dp)
        PixelButton(
            if (release.downloading) stringResource(R.string.downloading) else stringResource(R.string.update),
            Modifier.fillMaxWidth().padding(top = 18.dp), primary = true, enabled = !release.downloading, onClick = actions::onInstall,
        )
        PixelButton(stringResource(R.string.not_now), below, onClick = actions::onPostpone)
        PixelButton(stringResource(R.string.skip_version), below, onClick = actions::onSkipVersion)
    }
}

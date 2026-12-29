package dev.nonit0.orilla.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.nonit0.orilla.R
import dev.nonit0.orilla.ui.parts.LiveText
import dev.nonit0.orilla.ui.parts.PixelButton
import dev.nonit0.orilla.ui.parts.PixelText
import dev.nonit0.orilla.ui.parts.Title
import dev.nonit0.orilla.ui.parts.Tone

@Composable
private fun summary(v: Versions): String {
    val which = if (v.available == null) stringResource(R.string.version_current, v.installed) else stringResource(R.string.version_new, v.installed, v.available)
    val auto = when {
        !v.checksOnOpen -> " " + stringResource(R.string.check_off)
        v.isAuto -> " " + stringResource(R.string.auto_on)
        v.wantsAuto -> " " + stringResource(R.string.auto_pending)
        v.canAutoInstall -> " " + stringResource(R.string.auto_offer)
        else -> ""
    }
    return which + auto + if (v.note.isEmpty()) "" else "\n" + v.note
}

@Composable
fun VersionSection(v: Versions, actions: SettingsActions) {
    Title(stringResource(R.string.versions), Modifier.padding(top = 32.dp))
    LiveText(summary(v), 18, Tone.SOFT, Modifier.padding(top = 10.dp))
    PixelButton(
        stringResource(if (v.checksOnOpen) R.string.check_on_open else R.string.no_check_on_open),
        Modifier.fillMaxWidth().padding(top = 14.dp), onClick = actions::onToggleCheck,
    )
    if (v.canAutoInstall && v.checksOnOpen) PixelButton(
        when {
            v.isAuto -> stringResource(R.string.auto_stop)
            v.wantsAuto -> stringResource(R.string.auto_permission)
            else -> stringResource(R.string.auto_start)
        },
        Modifier.fillMaxWidth().padding(top = 8.dp), onClick = actions::onToggleAuto,
    )
    PixelButton(
        when {
            v.busy && v.available != null -> stringResource(R.string.downloading)
            v.busy -> stringResource(R.string.searching)
            v.available != null -> stringResource(R.string.install_version, v.available)
            else -> stringResource(R.string.check_version)
        },
        Modifier.fillMaxWidth().padding(top = 8.dp), enabled = !v.busy, onClick = actions::onVersion,
    )
    PixelText(stringResource(R.string.upstream_about), 18, Tone.SOFT, Modifier.padding(top = 20.dp))
    PixelButton(
        stringResource(if (v.watchesUpstream) R.string.upstream_on else R.string.upstream_off),
        Modifier.fillMaxWidth().padding(top = 14.dp), onClick = actions::onToggleUpstream,
    )
}

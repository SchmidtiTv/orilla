package dev.nonit0.orilla.ui.settings

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import dev.nonit0.orilla.R
import dev.nonit0.orilla.landscape.Landscape
import dev.nonit0.orilla.scene.Scene
import dev.nonit0.orilla.ui.parts.PixelButton
import dev.nonit0.orilla.ui.parts.PixelText
import dev.nonit0.orilla.ui.parts.Title
import dev.nonit0.orilla.ui.parts.Tone
import dev.nonit0.orilla.weather.Weather
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [place] with another landscape, in its current light. */
private fun thumbnail(c: Context, place: Int, landscape: Int, width: Int, height: Int): ImageBitmap {
    val f = Weather.snapshot(c, place, System.currentTimeMillis())
    f.state.landscape = landscape
    f.state.fallback = landscape     // however small it is
    f.state.hasData = false
    val cell = max(1, width / 125)
    val e = Scene(width / cell, height / cell, f.state)
    return Bitmap.createBitmap(e.paint(1), e.w, e.h, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/** One thumbnail per landscape, for the place that was being viewed. */
@Composable
fun LandscapePicker(saved: Saved, width: Int, actions: SettingsActions) {
    val names = stringArrayResource(R.array.landscapes)
    Title(stringResource(R.string.landscape_of, saved.viewed.name), Modifier.padding(top = 32.dp))
    PixelText(
        (if (saved.automatic == Landscape.LANDMARK) stringResource(R.string.landscape_own)
        else stringResource(R.string.landscape_auto, stringArrayResource(R.array.landscapes_inline)[saved.automatic])) +
            if (saved.places.size > 1) " " + stringResource(R.string.landscape_others) else "",
        18, Tone.SOFT, Modifier.padding(top = 10.dp),
    )
    val each = (width - with(LocalDensity.current) { 16.dp.roundToPx() }) / 3
    Column(Modifier.padding(top = 14.dp), Arrangement.spacedBy(8.dp)) {
        for (three in (-1 until Landscape.COUNT).chunked(3)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            for (i in three) Column(Modifier.weight(1f)) {
                Thumbnail(saved, if (i < 0) saved.automatic else i, each) { actions.onPickLandscape(i) }
                PixelButton(
                    if (i < 0) stringResource(R.string.auto) else names[i], Modifier.fillMaxWidth().padding(top = 2.dp), primary = i == saved.manual, side = 4.dp,
                    description = if (i < 0) stringResource(R.string.automatic) else names[i], selected = i == saved.manual,
                ) { actions.onPickLandscape(i) }
            }
        }
    }
    Box(Modifier.padding(top = 8.dp).heightIn(min = 48.dp).clickable(null, null, role = Role.Button, onClick = actions::onOpenSkymere), Alignment.CenterStart) {
        PixelText(stringResource(R.string.city_scenes_credit), 17, Tone.SOFT)
    }
}

/** A screen reader skips it: the button below does the same. */
@Composable
private fun Thumbnail(saved: Saved, landscape: Int, width: Int, onClick: () -> Unit) {
    val c = LocalContext.current.applicationContext
    val height = width * 5 / 9
    val image by produceState<ImageBitmap?>(null, saved, landscape, width) { value = withContext(Dispatchers.Default) { thumbnail(c, saved.viewed.id, landscape, width, height) } }
    Box(Modifier.fillMaxWidth().height(with(LocalDensity.current) { height.toDp() }).clearAndSetSemantics {}.clickable(onClick = onClick)) {
        image?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.None) }
    }
}

package dev.nonit0.orilla.ui.settings

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.nonit0.orilla.R
import dev.nonit0.orilla.scene.Scene
import dev.nonit0.orilla.ui.Painter
import dev.nonit0.orilla.ui.parts.LocalCell
import dev.nonit0.orilla.ui.parts.PixelButton
import dev.nonit0.orilla.ui.parts.rememberBeat
import dev.nonit0.orilla.weather.Weather
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class Preview(val frames: List<ImageBitmap>, val description: String)

private fun preview(c: Context, place: Int, width: Int, height: Int): Preview {
    val f = Weather.snapshot(c, place, System.currentTimeMillis())
    return Preview(Painter.paint(c, f, width, height, Scene.FRAMES, false).frames.map { it.asImageBitmap() }, f.description(c.resources))
}

/** Each place with its landscape, as in the widget. With [canEdit] they can be renamed and, if there are several, removed and dragged to another spot. */
@Composable
fun PlaceList(saved: Saved, width: Int, scroll: ScrollState, canEdit: Boolean, actions: SettingsActions) {
    val pitch = 74 * LocalCell.current + with(LocalDensity.current) { 8.dp.roundToPx() }.toFloat()
    val sorting = rememberSorting(scroll, pitch)
    val places = sorting.sorted(saved.places)
    val several = places.size > 1
    var renaming by remember { mutableStateOf<Place?>(null) }
    Spacer(Modifier.height(4.dp))
    for ((i, place) in places.withIndex()) key(place.id) {
        Box(Modifier.sortable(sorting, place.id, i, pitch).fillMaxWidth().padding(top = 8.dp)) {
            PlacePreview(saved, place, width) { actions.onOpenPlace(place.id) }
            if (canEdit && several) SortHandle(sorting, places, place, Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 10.dp), actions::onSortPlaces)
            if (canEdit) Row(Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 10.dp), Arrangement.spacedBy(8.dp)) {
                if (several) SmallButton(stringResource(R.string.remove), stringResource(R.string.remove_place, place.name)) { actions.onRemovePlace(place) }
                SmallButton(stringResource(R.string.rename), stringResource(R.string.rename_place, place.name)) { renaming = place }
            }
        }
    }
    renaming?.let { RenameDialog(it, { name -> renaming = null; actions.onRenamePlace(it, name) }, { renaming = null }) }
}

@Composable
private fun SmallButton(text: String, description: String, onClick: () -> Unit) = PixelButton(text, size = 17, minHeight = 48.dp, description = description, onClick = onClick)

@Composable
private fun PlacePreview(saved: Saved, place: Place, width: Int, onClick: () -> Unit) {
    val c = LocalContext.current.applicationContext
    val height = 74 * LocalCell.current
    val beat = rememberBeat(420)
    val preview by produceState<Preview?>(null, saved, width, height) { value = withContext(Dispatchers.Default) { preview(c, place.id, width, height) } }
    Box(
        Modifier.fillMaxWidth().height(with(LocalDensity.current) { height.toDp() })
            .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = preview?.description ?: place.name }
    ) { preview?.let { Image(it.frames[beat % it.frames.size], null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) } }
}

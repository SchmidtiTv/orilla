package dev.nonit0.orilla.ui.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.nonit0.orilla.R
import dev.nonit0.orilla.scene.Drawings
import dev.nonit0.orilla.ui.parts.Frame
import dev.nonit0.orilla.ui.parts.SpriteImage
import dev.nonit0.orilla.ui.parts.Tone
import dev.nonit0.orilla.ui.parts.frame
import kotlin.math.roundToInt

/** The place being dragged to another spot of the list, whose rows are [pitch] pixels apart. */
@Stable
class Sorting(private val scroll: ScrollState, private val pitch: Float) {
    /** The dragged one, or null. */
    var dragged by mutableStateOf<Int?>(null)
        private set
    private var order by mutableStateOf(emptyList<Int>())
    /** Where the finger is on the screen, and where it and the list were at the start. */
    private var finger by mutableFloatStateOf(0f)
    private var fingerAtStart = 0f
    private var scrollAtStart = 0
    private var topAtStart = 0f

    /** The list as it has to be shown. */
    fun sorted(places: List<Place>): List<Place> = if (dragged == null) places else places.sortedBy { order.indexOf(it.id).let { i -> if (i < 0) places.size else i } }

    /** Where the dragged one would be if the list had no ends. */
    private fun wanted() = topAtStart + finger - fingerAtStart + scroll.value - scrollAtStart
    /** Distance from the top of the list to the dragged one. */
    fun top(): Float = wanted().coerceIn(0f, (order.size - 1) * pitch)

    fun start(place: Int, places: List<Place>, y: Float) {
        order = places.map { it.id }
        finger = y
        fingerAtStart = y
        scrollAtStart = scroll.value
        topAtStart = order.indexOf(place) * pitch
        dragged = place
    }

    fun moveTo(y: Float) { finger = y; settle() }

    private fun settle() {
        val place = dragged ?: return
        val i = (top() / pitch).roundToInt()
        if (order.indexOf(place) != i) order = (order - place).toMutableList().apply { add(i, place) }
    }

    /** Lets go of it. [save] gets the new order. */
    fun end(save: (List<Int>) -> Unit) {
        if (dragged == null) return
        save(order)
        dragged = null
    }

    /** With the finger near the top or the bottom of the screen, brings the rest of the list. [edge] is how near, in pixels. */
    suspend fun scrollAtEdges(edge: Float) {
        var before = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val most = (now - before) / 1e9f * edge * SPEED
            before = now
            val last = (order.size - 1) * pitch
            val up = ((edge - finger) / edge).coerceIn(0f, 1f)
            val down = ((finger - scroll.viewportSize + edge) / edge).coerceIn(0f, 1f)
            val by = if (up > 0 && wanted() > 0) -up * most else if (down > 0 && wanted() < last) down * most else continue
            scroll.dispatchRawDelta(by)
            settle()
        }
    }

    private companion object { const val SPEED = 8 }
}

@Composable
fun rememberSorting(scroll: ScrollState, pitch: Float): Sorting {
    val sorting = remember(scroll, pitch) { Sorting(scroll, pitch) }
    val edge = with(LocalDensity.current) { 110.dp.toPx() }
    if (sorting.dragged != null) LaunchedEffect(sorting) { sorting.scrollAtEdges(edge) }
    return sorting
}

/** Puts row [i] in its spot, or under the finger; when its spot changes, it slides there. */
@Composable
fun Modifier.sortable(sorting: Sorting, place: Int, i: Int, pitch: Float): Modifier {
    val held = sorting.dragged == place
    val y by animateFloatAsState(if (held) sorting.top() else i * pitch, if (held) snap() else tween(180), label = "row")
    return zIndex(if (held) 1f else 0f).graphicsLayer { translationY = y - i * pitch }
}

/** What a place is dragged by. A screen reader offers to move it up or down instead. */
@Composable
fun SortHandle(sorting: Sorting, places: List<Place>, place: Place, modifier: Modifier, onSort: (List<Int>) -> Unit) {
    val now by rememberUpdatedState(places)
    val save by rememberUpdatedState(onSort)
    var spot by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val i = places.indexOf(place)
    val description = stringResource(R.string.move_place, place.name)
    val up = stringResource(R.string.move_up)
    val down = stringResource(R.string.move_down)
    fun step(label: String, by: Int) = CustomAccessibilityAction(label) {
        save(now.map { it.id }.toMutableList().apply { add(i + by, removeAt(i)) })
        true
    }
    Box(
        modifier.size(56.dp, 48.dp).onPlaced { spot = it }
            .semantics {
                contentDescription = description
                customActions = listOfNotNull(if (i > 0) step(up, -1) else null, if (i < places.size - 1) step(down, 1) else null)
            }
            .pointerInput(place.id) {
                awaitEachGesture {
                    val touch = awaitFirstDown()
                    touch.consume()
                    // On the screen and not on the handle, which moves along with the finger
                    fun y(p: Offset) = spot?.takeIf { it.isAttached }?.localToRoot(p)?.y
                    sorting.start(place.id, now, y(touch.position) ?: return@awaitEachGesture)
                    try { drag(touch.id) { c -> c.consume(); y(c.position)?.let(sorting::moveTo) } }
                    finally { sorting.end { save(it) } }
                }
            }
            .frame(Frame.BUTTON, sorting.dragged == place.id),
        Alignment.Center,
    ) { SpriteImage(Drawings.grip(Tone.LIGHT)) }
}

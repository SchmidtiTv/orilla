package dev.nonit0.orilla.ui.parts

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import dev.nonit0.orilla.R
import dev.nonit0.orilla.scene.Scene
import java.lang.Math.round
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.delay

/** The palette of the moment: everything on the screen takes its colors from it. */
val LocalPalette = staticCompositionLocalOf { Palette(Scene.ramps(3)[Scene.SKY]) }

/** Side of one cell of the drawings, in screen pixels. */
val LocalCell = staticCompositionLocalOf { 5 }

val PixelFont = FontFamily(Font(R.font.pixel))

/** Tones for texts. INK is for letters on a light background. */
object Tone {
    const val LIGHT = 5
    const val SOFT = 4
    const val INK = 0
    const val COLD = Scene.RAIN_BLUE
    const val WARM = Scene.CAT
}

/** How long a change of light or weather takes, in ms. */
const val MORPH = 450

/** The colors on the screen. They turn into others little by little; whoever reads them while drawing is redrawn, not recomposed. */
@Stable
class Palette(start: IntArray) {
    var now by mutableStateOf(start)
        private set

    operator fun get(tone: Int): Int = now[tone]
    fun color(tone: Int) = Color(Scene.OPAQUE or now[tone])

    suspend fun morphTo(next: IntArray) {
        val from = now
        if (from.contentEquals(next)) return
        animate(0f, 1f, animationSpec = tween(MORPH, easing = LinearEasing)) { f, _ -> now = IntArray(next.size) { mixed(from[it], next[it], f) } }
    }
}

@Composable
fun PixelTheme(palette: IntArray, cell: Int, content: @Composable () -> Unit) {
    val colors = remember { Palette(palette) }
    LaunchedEffect(palette) { colors.morphTo(palette) }
    CompositionLocalProvider(LocalPalette provides colors, LocalCell provides cell, content = content)
}

/** The drawings are 195 cells wide, up to 480 dp. */
fun cellFor(widthPx: Int, density: Float): Int = max(1, round(min(widthPx, round(480 * density)) / 195f))

/** A color between two others. */
fun mix(a: Int, b: Int, f: Float) = Color(Scene.OPAQUE or mixed(a, b, f))

fun mixed(a: Int, b: Int, f: Float): Int {
    var r = 0
    for (d in 0 until 24 step 8) {
        val from = a shr d and 255
        r = r or (round(from + ((b shr d and 255) - from) * f) shl d)
    }
    return r
}

/** Counts up every [period] ms while the screen is in use. */
@Composable
fun rememberBeat(period: Long): Int {
    val owner = LocalLifecycleOwner.current
    val beat by produceState(0, owner, period) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) { delay(period); value++ }
        }
    }
    return beat
}

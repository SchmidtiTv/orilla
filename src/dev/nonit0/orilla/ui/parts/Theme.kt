package dev.nonit0.orilla.ui.parts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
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
val LocalPalette = compositionLocalOf { Scene.ramps(3)[Scene.SKY] }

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

@Composable
fun PixelTheme(palette: IntArray, cell: Int, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalPalette provides palette, LocalCell provides cell, content = content)

/** The drawings are 195 cells wide, up to 480 dp. */
fun cellFor(widthPx: Int, density: Float): Int = max(1, round(min(widthPx, round(480 * density)) / 195f))

fun IntArray.color(tone: Int) = Color(Scene.OPAQUE or this[tone])

/** A color between two others. */
fun mix(a: Int, b: Int, f: Float): Color {
    var r = 0
    for (d in 0 until 24 step 8) {
        val from = a shr d and 255
        r = r or (round(from + ((b shr d and 255) - from) * f) shl d)
    }
    return Color(Scene.OPAQUE or r)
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

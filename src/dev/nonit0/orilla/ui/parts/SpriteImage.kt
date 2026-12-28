package dev.nonit0.orilla.ui.parts

import android.graphics.Bitmap
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import dev.nonit0.orilla.scene.Scene
import dev.nonit0.orilla.scene.Sprite
import kotlin.math.max

/** Shows a [Sprite] at its own size: each cell is a square of [LocalCell] pixels. */
@Composable
fun SpriteImage(sprite: Sprite, modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    val s = LocalCell.current
    Spacer(
        modifier
            .layout { measurable, _ ->
                val w = sprite.w * s
                val h = sprite.h * s
                val p = measurable.measure(Constraints.fixed(w, h))
                layout(w, h) { p.place(0, 0) }     // not p.height, which is 0 when a row asks for the natural height
            }
            // One small bitmap that is stretched, instead of a rectangle per run of cells: it is drawn again with every frame of the landscape
            .drawWithCache {
                val colors = pal.now
                val px = IntArray(sprite.t.size) { val tone = sprite.t[it]; if (tone >= 0) Scene.OPAQUE or colors[tone] else 0 }
                val image = Bitmap.createBitmap(px, sprite.w, sprite.h, Bitmap.Config.ARGB_8888).asImageBitmap()
                onDrawBehind { drawImage(image, dstSize = IntSize(sprite.w * s, sprite.h * s), filterQuality = FilterQuality.None) }
            }
    )
}

/** Asks for a drawing as many cells wide as fit. */
@Composable
fun WideSprite(modifier: Modifier = Modifier, draw: (cells: Int) -> Sprite) {
    val s = LocalCell.current
    BoxWithConstraints(modifier) { SpriteImage(draw(max(8, constraints.maxWidth / s))) }
}

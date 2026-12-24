package dev.nonit0.orilla.ui.parts

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import dev.nonit0.orilla.scene.Sprite
import dev.nonit0.orilla.ui.Painter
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
            .drawBehind { drawIntoCanvas { Painter.paste(it.nativeCanvas, sprite, pal.now, 0, 0, s) } }
    )
}

/** Asks for a drawing as many cells wide as fit. */
@Composable
fun WideSprite(modifier: Modifier = Modifier, draw: (cells: Int) -> Sprite) {
    val s = LocalCell.current
    BoxWithConstraints(modifier) { SpriteImage(draw(max(8, constraints.maxWidth / s))) }
}

package dev.nonit0.orilla.ui.parts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PixelText(text: String, size: Int, tone: Int, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) {
    val pal = LocalPalette.current
    BasicText(text, modifier, TextStyle(fontSize = size.sp, fontFamily = PixelFont, textAlign = align), color = { pal.color(tone) })
}

/** Fills it with the color of the background. */
@Composable
fun Modifier.background(): Modifier {
    val pal = LocalPalette.current
    return drawBehind { drawRect(pal.color(0)) }
}

/** Heading of a section. */
@Composable
fun Title(text: String, modifier: Modifier = Modifier, size: Int = 24) = PixelText(text, size, Tone.LIGHT, modifier.semantics { heading() })

/** Text that a screen reader reads out when it changes. */
@Composable
fun LiveText(text: String, size: Int, tone: Int, modifier: Modifier = Modifier) =
    PixelText(text, size, tone, modifier.semantics { liveRegion = LiveRegionMode.Polite })

enum class Frame { BOARD, BUTTON, FILLED }

/** Box with stepped corners and a bottom edge, like a wooden board. */
@Composable
fun Modifier.frame(kind: Frame, pressed: Boolean = false): Modifier {
    val pal = LocalPalette.current
    val s = LocalCell.current.toFloat()
    return drawBehind {
        val face = when {
            kind == Frame.FILLED -> pal.color(if (pressed) 4 else 5)
            pressed -> pal.color(1)
            else -> mix(pal[0], pal[1], if (kind == Frame.BUTTON) .75f else .38f)
        }
        val edge = if (kind == Frame.FILLED) mix(pal[4], pal[3], .5f) else mix(pal[0], 0, .35f)
        steppedBox(s, size.height, s, edge)
        if (pressed) steppedBox(s, size.height, s, face) else steppedBox(0f, size.height - s, s, face)
    }
}

private fun DrawScope.steppedBox(top: Float, bottom: Float, s: Float, color: Color) {
    for (i in 0..2) drawRect(color, Offset((2 - i) * s, top + i * s), Size(size.width - 2 * (2 - i) * s, bottom - top - 2 * i * s))
}

/** Frame and padding of the boards that hold the data. */
@Composable
fun Modifier.board(): Modifier = frame(Frame.BOARD).padding(14.dp, 14.dp, 14.dp, 18.dp)

/** Makes a button of anything. With a [description], a screen reader reads that instead of what is inside. */
@Composable
fun Modifier.framedButton(kind: Frame, description: String? = null, selected: Boolean? = null, enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val button = frame(kind, kind != Frame.BOARD && (pressed || focused)).clickable(source, null, enabled, role = Role.Button, onClick = onClick)
    return if (description == null) button else button.clearAndSetSemantics {
        contentDescription = description
        if (selected != null) this.selected = selected
    }
}

@Composable
fun PixelButton(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    size: Int = 20,
    minHeight: Dp = 52.dp,
    side: Dp = 16.dp,
    align: Alignment = Alignment.Center,
    enabled: Boolean = true,
    description: String? = null,
    selected: Boolean? = null,
    onClick: () -> Unit,
) = Box(
    modifier.framedButton(if (primary) Frame.FILLED else Frame.BUTTON, description, selected, enabled, onClick)
        .defaultMinSize(minHeight = minHeight).padding(PaddingValues(side, 8.dp, side, 12.dp)),
    align,
) { PixelText(text, size, if (primary) Tone.INK else Tone.LIGHT, align = if (align == Alignment.Center) TextAlign.Center else TextAlign.Start) }

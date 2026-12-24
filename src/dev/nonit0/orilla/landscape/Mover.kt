package dev.nonit0.orilla.landscape

import dev.nonit0.orilla.scene.Scene
import dev.nonit0.orilla.scene.Sprite
import java.lang.Math.round
import kotlin.math.floor

/** A loose drawing on top of the landscape. The given y is where its feet are. */
class Mover(@JvmField val sprite: Sprite, x: Float, y: Float) {
    @JvmField val x: Int = round(x)
    @JvmField val y: Int = round(y) - sprite.h
}

/** Bakes it into the frame. */
internal fun Scene.stamp(v: Mover) {
    material = Scene.SKY
    for (j in 0 until v.sprite.h) for (i in 0 until v.sprite.w) {
        val t = v.sprite.read(i, j)
        if (t < 0) continue
        put(v.x + i, v.y + j, if (t == 0) 0f else 1f)
        fix(v.x + i, v.y + j, t)
    }
}

/** Turns rows of letters into a sprite: each letter of [key] gets the tone at the same position in [tones]. */
internal fun sprite(mirror: Boolean, key: String, tones: IntArray, rows: Array<String>): Sprite {
    val c = Sprite(rows[0].length, rows.size)
    for (j in 0 until c.h) for (i in 0 until c.w) {
        val q = key.indexOf(rows[j][i])
        if (q >= 0) c.put(if (mirror) c.w - 1 - i else i, j, tones[q])
    }
    return c
}

/** Wraps [x] around so it always falls between 0 and [p]. */
internal fun wrap(x: Double, p: Float): Float = (x - floor(x / p) * p).toFloat()

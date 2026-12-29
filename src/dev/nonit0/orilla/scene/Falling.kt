package dev.nonit0.orilla.scene

import java.lang.Math.round
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import dev.nonit0.orilla.landscape.Landscape

/**
 * Rain and snow of a [Scene.live] scene, at whatever second it is. They do not depend on the hour being shown, so they
 * keep falling while the day plays. [amount] goes from 0 to 1, to start and stop little by little. No Android dependencies.
 */
object Falling {
    /** Gets each cell to paint; the bright ones stand out. */
    fun interface Cells { fun add(x: Int, y: Int, bright: Boolean) }

    /** [slant] is that of the scene, or on its way to it: here it can change without the drops jumping. */
    fun rain(s: Scene, seconds: Double, amount: Float, slant: Float, to: Cells) {
        // Wide enough for any slant, so that the drops keep their place when the wind changes
        val width = s.w + max(80, round(s.ground * Scene.MAX_SLANT))
        val drops = width * s.ground / 260 * s.w / (s.w + 80)
        for (i in 0 until round(drops * amount)) {
            val long = 4 + (Scene.hash(i, 101) * 5).toInt()
            val speed = .8 + .35 * Scene.hash(i, 104)       // heights of the scene per second
            val y = ((Scene.hash(i, 102) + seconds * speed) % 1 * s.ground).toInt()
            val x = round(Scene.hash(i, 103) * width) - round(y * slant)
            for (j in 0 until min(long, s.ground - 4 - y)) to.add(x - round(j * slant), y + j, i % 3 == 0)
        }
        if (s.state.landscape == Landscape.MEADOW || s.state.landscape == Landscape.DESERT) return
        for (i in 0 until round(16 * amount)) ripple(s, i, seconds / 1.4 + Scene.hash(i, 113), to)
    }

    /** Rings on the water or the asphalt; each one that ends starts again somewhere else. */
    private fun ripple(s: Scene, i: Int, turns: Double, to: Cells) {
        val turn = turns.toInt() % 1000
        val age = (turns % 1).toFloat() * 4
        val p = .15f + .75f * Scene.hash(i + turn * 16, 111)
        val cx = round(Scene.hash(i + turn * 16, 112) * s.w)
        val cy = s.horizon + round(p * (s.ground - s.horizon))
        val rx = (1.5f + age * 2.2f) * (.5f + p)
        for (g in Scene.RING_X.indices) {
            val y = cy + round(Scene.RING_Y[g] * rx * .36f).toInt()
            if (y < s.ground - 5) to.add(cx + round(Scene.RING_X[g] * rx).toInt(), y, false)
        }
    }

    fun snow(s: Scene, seconds: Double, amount: Float, to: Cells) {
        for (i in 0 until round(s.w * s.ground / 210 * amount)) {
            val speed = .16 + .1 * Scene.hash(i, 123)
            val y = ((Scene.hash(i, 121) + seconds * speed) % 1 * s.ground).toInt()
            val x = round(Scene.hash(i, 122) * s.w + sin(y / 9f + i) * 3)
            to.add(x, y, true)
            if (i % 4 == 0) { to.add(x + 1, y, true); to.add(x, y + 1, true); to.add(x + 1, y + 1, true) }
        }
    }
}

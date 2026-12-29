package dev.nonit0.orilla.scene

import java.lang.Math.round
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Map of the rain around a place, from a grid of [N] by [N] points whose first row is the northernmost one.
 * Points without data are NaN. No Android dependencies, like [Scene].
 */
object RainMap {
    /** Points on each side of the grid, and in all of it. */
    const val N = 7
    const val POINTS = N * N
    /** From the center to each side. */
    const val RADIUS_KM = 100.0

    private const val SEA = 1.2f
    private const val SHORE = 18f
    /** Meters between contour lines. */
    private const val CONTOUR = 300f

    private val NORTH = arrayOf("1...1", "11..1", "1.1.1", "1..11", "1...1")

    /** Colors of the ground, from the lowest to the highest, and of the sea. */
    private class Ground(ramps: Array<IntArray>, night: Boolean) {
        private val dark = if (night) 1 else 0
        val water = ramps[Scene.WATER][2 - dark]
        val wave = ramps[Scene.WATER][3 - dark]
        val shore = ramps[Scene.WATER][4 - dark]
        val levels = intArrayOf(ramps[Scene.FOREST][1 - dark], ramps[Scene.FOREST][2 - dark], ramps[Scene.ROCK][2 - dark], ramps[Scene.ROCK][3 - dark])
    }

    /**
     * Returns the [side] * [side] ARGB pixels. [relief] is in meters, or null if it is not known. [rain] is in mm or,
     * with [percent], the chance of it. [palette] is one of those of [Scene.palette] and [step] goes up to move the waves and the radar.
     */
    fun paint(side: Int, relief: FloatArray?, rain: FloatArray, percent: Boolean, palette: Int, step: Int): IntArray {
        val ramps = Scene.ramps(palette)
        val pal = ramps[Scene.SKY]
        val night = palette == 0 || palette == 6
        val ground = Ground(ramps, night)
        val land = relief?.filter { it > .5f }.orEmpty()     // leaves out NaN too
        val lowest = land.minOrNull() ?: 0f
        val range = max(80f, (land.maxOrNull() ?: 0f) - lowest)
        val px = IntArray(side * side)
        for (y in 0 until side) for (x in 0 until side) {
            val dither = Scene.BAYER[(y and 3) * 4 + (x and 3)] / 16f
            val elevation = if (relief == null || land.isEmpty()) Float.NaN else sample(relief, x, y, side)
            var c = when {
                elevation.isNaN() -> mixed(pal[0], pal[1], (if (night) .38f else .52f) * .6f + dither * .15f)
                elevation <= SEA -> if (Scene.noise(x / 6f + step * .35f, y / 2.2f) > .72f) ground.wave else ground.water
                elevation <= SHORE -> if (dither > .55f) ground.levels[0] else ground.shore
                else -> {
                    val level = (elevation - lowest) / range * 2.4f + (dither - .5f) * .45f
                    val color = ground.levels[if (level < .7f) 0 else if (level < 1.35f) 1 else if (level < 2f) 2 else 3]
                    val left = if (x > 0 && y > 0) sample(relief!!, x - 1, y, side) else Float.NaN
                    if (!left.isNaN() && floor(elevation / CONTOUR) != floor(left / CONTOUR)) mixed(color, pal[0], .35f) else color
                }
            }
            if ((x == side / 3 || x == side * 2 / 3 || y == side / 3 || y == side * 2 / 3) && (x + y) % 2 == 0) c = mixed(c, pal[4], .18f)
            val v = sample(rain, x, y, side)
            // Without data it is hatched, so that it is not taken for a zero
            if (v.isNaN()) { if ((x + y) % 4 == 0) c = mixed(c, pal[3], .38f) }
            else if (dither < (if (percent) chanceCover(v) else amountCover(v))) c = if (percent) chanceColor(v, pal) else amountColor(v, pal)
            px[y * side + x] = Scene.OPAQUE or c
        }
        radar(px, side, pal, step)
        marks(px, side, pal)
        return px
    }

    // ---------- rain: its color, and how much of the ground it covers ----------
    private fun amountColor(mm: Float, pal: IntArray): Int = pal[if (mm < 1.5f) Scene.RAIN_BLUE else if (mm < 4) Scene.SUN else if (mm < 8) Scene.CAT else Scene.RED]

    private fun amountCover(mm: Float): Float = when {
        mm < .08f -> 0f
        mm < .4f -> .42f + (mm - .08f) / .32f * .28f
        mm < 1.5f -> .82f
        mm < 4 -> .88f
        mm < 8 -> .92f
        else -> .95f
    }

    /** From 0 at 12 %, below which nothing is painted, to 1 at 100 %. */
    private fun likelihood(chance: Float) = min(1f, (chance - 12) / 88)

    private fun chanceColor(chance: Float, pal: IntArray): Int {
        val q = likelihood(chance)
        return if (q < .35f) pal[Scene.RAIN_BLUE] else if (q < .68f) mixed(pal[Scene.RAIN_BLUE], pal[5], .28f) else if (q < .85f) pal[Scene.CAT] else pal[Scene.RED]
    }

    private fun chanceCover(chance: Float): Float {
        val q = likelihood(chance)
        return if (q < 0) 0f else if (q < .25f) .45f else if (q < .55f) .7f else .88f
    }

    // ---------- what goes on top ----------
    /** A ring that grows from the center. */
    private fun radar(px: IntArray, side: Int, pal: IntArray, step: Int) {
        val r = 6 + step * 5 % max(12, side / 2 - 4)
        for (i in 0 until 36 step 2) {
            val a = i * PI / 18
            val x = side / 2 + round(cos(a) * r).toInt()
            val y = side / 2 + round(sin(a) * r).toInt()
            if (x > 1 && y > 1 && x < side - 2 && y < side - 2) px[y * side + x] = Scene.OPAQUE or mixed(px[y * side + x], pal[5], .28f)
        }
    }

    /** The place, in the middle; a scale of 50 km and where the north is. */
    private fun marks(px: IntArray, side: Int, pal: IntArray) {
        fun put(x: Int, y: Int, tone: Int) { if (x in 0 until side && y in 0 until side) px[y * side + x] = Scene.OPAQUE or pal[tone] }
        val center = side / 2
        for (d in -5..5) if (abs(d) >= 2) { put(center + d, center, 0); put(center, center + d, 0) }
        val pin = Drawings.pin(5)
        for (j in 0 until pin.h) for (i in 0 until pin.w) {
            val v = pin.read(i, j)
            if (v < 0) continue
            put(center - pin.w / 2 + i, center - pin.h + 2 + j, 0)
            put(center - pin.w / 2 + i, center - pin.h + 1 + j, v)
        }
        val left = 4
        val right = left + max(14, round(side * 50 / (RADIUS_KM * 2)).toInt())
        val bottom = side - 5
        for (x in left - 1..right + 1) put(x, bottom + 1, 0)
        for (x in left..right) put(x, bottom, 5)
        put(left, bottom - 1, 5)
        put(right, bottom - 1, 5)
        for (j in NORTH.indices) for (i in 0 until 5) if (NORTH[j][i] == '1') { put(side - 8 + i, 5 + j, 0); put(side - 9 + i, 4 + j, 5) }
    }

    // ---------- the grid ----------
    /** Value at a pixel of a map with that [side], between the four points around it. Those without data do not count; if none has any, it is NaN. */
    private fun sample(grid: FloatArray, x: Int, y: Int, side: Int): Float {
        val gx = min(N - 1.001f, x / max(1, side - 1).toFloat() * (N - 1))
        val gy = min(N - 1.001f, y / max(1, side - 1).toFloat() * (N - 1))
        val x0 = gx.toInt()
        val y0 = gy.toInt()
        var sum = 0f
        var weights = 0f
        for (j in 0..1) for (i in 0..1) {
            val v = grid[(y0 + j) * N + x0 + i]
            if (v.isNaN()) continue
            val weight = (if (i == 0) 1 - (gx - x0) else gx - x0) * (if (j == 0) 1 - (gy - y0) else gy - y0)
            sum += v * weight
            weights += weight
        }
        return if (weights > 0) sum / weights else Float.NaN
    }

    /** A color between two others. */
    private fun mixed(a: Int, b: Int, f: Float): Int {
        var r = 0
        for (d in 0 until 24 step 8) {
            val from = a shr d and 255
            r = r or (round(from + ((b shr d and 255) - from) * f) shl d)
        }
        return r
    }
}

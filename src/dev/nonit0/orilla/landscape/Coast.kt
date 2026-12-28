package dev.nonit0.orilla.landscape

import dev.nonit0.orilla.scene.Scene
import java.lang.Math.round
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Cliff with a lighthouse, sea and beach. */
internal fun Scene.paintCoast(n: Int) {
    val hor = horizon
    material = Scene.ROCK
    for (x in 0 until w) {      // distant headland
        val f = x / w.toFloat()
        val a = hor * .17f * (1 - smooth(.02f, .40f, f)) * (.75f + .5f * Scene.fbm(f * 14, 40f))
        if (a >= 1) for (y in hor - round(a) until hor) put(x, y, Scene.mix(haze, 2.1f, (hor - y) / (hor * .17f)) * brightness)
    }
    // cliff with grass on top
    val summit = IntArray(w)
    for (x in 0 until w) {
        val f = x / w.toFloat()
        val a = hor * .17f * smooth(.60f, .74f, f) * (.86f + .3f * Scene.fbm(f * 11, 63f))
        summit[x] = hor - round(a)
        if (a < 1) continue
        for (y in summit[x]..hor) {
            val g = Scene.fbm(x / 3f, y / 6f + x / 11f)
            val grass = y < summit[x] + 3 + g * 4
            material = if (grass) Scene.FOREST else Scene.ROCK
            val v = if (grass) (if (snowing) 4.6f else 2.5f + (g - .5f) * 2) else 2.7f + (g - .5f) * 3.4f - (if (hor - y < 2) 1.2f else 0f)
            put(x, y, v * brightness)
        }
    }
    // lighthouse
    val fx = round(w * .80f)
    val base = summit[fx] + 1
    val free = base - (top + margin + digitHeight()) - 11
    val tall = max(9, min(free, round(hor * .25f)))
    val half = if (tall > 18) 3 else 2
    material = Scene.HOUSE
    val white = if (night) 2.3f else if (overcast) 4f else 5f
    val red = if (night) .8f else 1.3f
    for (j in 0 until tall) {
        val width = half + (if (j > tall * .55f) 1 else 0)
        val stripe = j * 5 / tall
        for (i in -width..width) put(fx + i, base - tall + j, (if (stripe % 2 == 0) white else red) - (if (i > 0) .8f * brightness else 0f))
    }
    rect(fx - half - 1, base - tall - 1, 2 * half + 3, 1, .3f)
    rect(fx - half + 1, base - tall - 5, 2 * half - 1, 4, if (lightsOn) 5f else 3.2f)
    for (j in 0 until 3) rect(fx - half + j, base - tall - 6 - j, 2 * (half - j) + 1, 1, red)
    // keeper's cottage
    rect(fx + 6, base - 5, 12, 6, white - .5f * brightness)
    for (j in 0 until 3) rect(fx + 5 + j, base - 6 - j, 14 - 2 * j, 1, if (snowing) 5f else red)
    rect(fx + 11, base - 3, 2, 2, if (lightsOn) 5f else .6f)
    if (night || overcast) beam(fx, base - tall - 3, n)

    material = Scene.WATER; water(n)
    if (!overcast) wake(n)
    material = Scene.WATER; waves(n)
    material = Scene.HOUSE; sailboat()
    shore(n)
    if (state.tropical) { material = Scene.GROUND; palm(round(w * .07f), ground + 1, round(depth * .9f) + 14, 0f, 5) }
    material = Scene.GROUND; foreground(false)
}

/** The rotating light of the lighthouse: to one side, straight ahead and to the other. */
private fun Scene.beam(x0: Int, y0: Int, n: Int) {
    val side = if (n % 4 == 1) 1 else if (n % 4 == 3) -1 else return
    val long = round(w * .34f)
    for (d in 4 until long) {
        val a = round(1 + d * .13f)
        val x = x0 + side * d
        for (y in y0 - a..y0 + a) if (x >= 0 && x < w && y >= 0 && y < horizon && materials[y * w + x].toInt() == Scene.SKY)
            tones[y * w + x] = min(4.6f, tones[y * w + x] + 1.5f * (1 - d / long.toFloat()))
    }
}

private fun Scene.waves(n: Int) {
    for (y in horizon + 3 until ground) {
        val p = (y - horizon) / depth.toFloat()
        if (y % (if (p > .5f) 6 else 4) != 0) continue
        for (x in 0 until w)
            if (Scene.noise(x / (4 + 12 * p) + n * .22f, (y * 7).toFloat()) > .70f) put(x, y, (if (overcast) 3.8f else 4.4f) * (if (night) .75f else 1f))
    }
}

private fun Scene.sailboat() {
    val x = round(w * .41f)
    val y = horizon + round(depth * .20f)
    val a = max(9, round(horizon * .15f))
    val v = if (night) 2.8f else 4.9f
    for (j in 0 until a) {
        rect(x + 1, y - a + j, 1 + j * 6 / a, 1, v)
        if (j > 2) rect(x - 1 - j * 4 / a, y - a + j, 1 + j * 4 / a, 1, v - .9f)
    }
    rect(x, y - a - 1, 1, a + 1, .3f)
    rect(x - 6, y + 1, 14, 1, 1.2f); rect(x - 5, y + 2, 11, 1, .6f)
}

/** Strip of sand with the foam coming and going. */
private fun Scene.shore(n: Int) {
    val up = if (n % 4 == 3) 1 else n % 4
    for (x in 0 until w) {
        val f = x / w.toFloat()
        val off = abs(f - .52f) * 2
        val y0 = ground - round(depth * .17f) - 6 - round(off * off * 13 + 4 * Scene.fbm(f * 7, 88f))
        material = Scene.SAND
        for (y in y0..ground) put(x, y, (if (y < y0 + 3) 2.8f else 3.9f + (Scene.hash(x, y) - .5f)) * (if (night) .5f else if (overcast) .85f else 1f))
        material = Scene.WATER
        rect(x, y0 - 1 + up, 1, if (Scene.hash(x / 2, 4) > .4f) 2 else 1, if (night) 3.4f else 5f)
    }
}

private fun smooth(a: Float, b: Float, x: Float): Float {
    val q = max(0f, min(1f, (x - a) / (b - a)))
    return q * q * (3 - 2 * q)
}

package dev.nonit0.orilla.landscape

import dev.nonit0.orilla.scene.Scene
import java.lang.Math.round
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Hills, a farmhouse, an oak and flowers. */
internal fun Scene.paintMeadow(n: Int) {
    val hor = horizon
    val deep = depth
    material = Scene.ROCK
    for (x in 0 until w) {      // mountain range in the background
        val f = x / w.toFloat()
        val a = hor * (.24f + .20f * exp(-((f - .16f) / .15f).toDouble().pow(2)).toFloat() + (Scene.fbm(f * 9, 140f) - .5f) * .16f)
        for (y in hor - round(a)..hor) put(x, y, Scene.mix(haze, 2.2f, (hor - y) / a) * brightness)
    }
    hill(.27f, .55f, .30f, 151, 3.3f)
    hill(.20f, .98f, .34f, 152, 2.9f)
    hill(.16f, .06f, .36f, 153, 2.5f)
    material = Scene.HOUSE; house(n)
    // grass
    for (y in hor until h) for (x in 0 until w) {
        val p = (y - hor) / deep.toFloat()
        var v = 3.25f - .75f * p + (Scene.fbm(x / (16f + 26 * p), y / (3f + 5 * p)) - .5f) * 2.1f
        if (Scene.hash(x, y / 2) > .90f) v -= .8f
        if (snowing) v = 4.55f + (v - 3) * .3f
        material = if (snowing) Scene.ROCK else Scene.FOREST
        put(x, y, v * brightness)
    }
    // daisies and poppies
    if (!snowing) for (i in 0 until w * deep / 75) {
        val p = sqrt(Scene.hash(i, 251))
        val x = round(Scene.fbm(i * 1.7f, 252f) * 1.6f * w - .3f * w + Scene.hash(i, 253) * 14)
        val y = hor + 3 + round(p * (deep - 6))
        val c = if (i % 5 == 0) (if (night) Scene.DARK_RED else Scene.RED)
            else if (i % 5 < 3) (if (night) Scene.CLOUD3 else Scene.CLOUD)
            else if (night) Scene.CAT_DARK else Scene.SUN
        fix(x, y, c)
        if (p > .75f) { fix(x + 1, y, c); fix(x, y - 1, c) }
    }
    fence()
    oak(round(w * .13f), hor + round(deep * .34f), round(min(46f, hor * .40f)))
    if (!live) for (v in goats(this, n / 4.0, false)) stamp(v)
    material = Scene.GROUND; foreground(false)
    // the dark grass covers the flowers
    for (y in ground - 25 until h) for (x in 0 until w) if (y >= ground + 4 || read(x, y) == 0f) clearFixed(x, y)
}

private fun Scene.hill(tall: Float, center: Float, spread: Float, seed: Int, v: Float) {
    for (x in 0 until w) {
        val f = x / w.toFloat()
        val d = (f - center) / spread
        val a = horizon * tall * (exp(-d * d) + (Scene.fbm(f * 4, seed.toFloat()) - .5f) * .2f)
        material = if (snowing) Scene.ROCK else Scene.FOREST
        for (y in horizon - round(a)..horizon) {
            val b = (horizon - y) / max(1f, a)
            val q = v + b * .8f - (if (d > 0) d * .5f else 0f) + (Scene.fbm(x / 9f, y / 2.5f + seed) - .5f) * 1.1f
            put(x, y, (if (snowing) 4.1f + b * .6f else q) * brightness)
        }
        // hedges and scattered trees on the slope
        if (Scene.hash(x, seed) > .93f && a > 6)
            canopy(x.toFloat(), horizon - a * (.25f + .6f * Scene.hash(x, seed + 1)), 1.6f + 1.4f * Scene.hash(x, seed + 2), 1.1f)
    }
}

private fun Scene.fence() {
    val y = horizon + round(depth * .16f)
    val a = max(5, round(depth * .15f))
    material = Scene.HOUSE
    val v = if (night) 1.2f else if (overcast) 3f else 3.8f
    for (x in round(w * .30f) until w) {
        val dip = round(2 * sin(x / 26f))
        put(x, y - a + 2 + dip, v); put(x, y - a / 2 + 1 + dip, v - .7f)
        if (x % 10 == 0) for (j in 0..a) { put(x, y - j + dip, v + .4f); put(x + 1, y - j + dip, v - 1.2f) }
    }
}

private fun Scene.oak(x: Int, base: Int, tall: Int) {
    material = if (snowing) Scene.ROCK else Scene.FOREST
    for (i in -tall / 2..tall / 2) for (j in -2..2)       // shadow
        if (i * i / (tall * tall / 4).toFloat() + j * j / 5f < 1) put(x + i + 4, base + j, (if (snowing) 3f else 1.4f) * brightness)
    material = Scene.HOUSE
    for (j in 0 until below(tall * .55f)) { val g = if (j < 3) 3 else 2; for (i in -g..g) put(x + i, base - j, if (i < 0) brightness else .3f) }
    val r = tall * .27f
    canopy(x - r * 1.0f, base - tall * .56f, r * .85f, 1.3f)
    canopy(x + r * 1.1f, base - tall * .54f, r * .8f, 1.0f)
    canopy(x.toFloat(), base - tall * .74f, r, 1.7f)
}

private fun Scene.canopy(cx: Float, cy: Float, r: Float, v: Float) {
    for (y in round(-r)..floor(r).toInt()) for (x in round(-r * 1.25f)..floor(r * 1.25f).toInt()) {
        val d = sqrt(x * x / 1.5f + y * y) / r + (Scene.hash(round(cx) + x, y + 400) - .5f) * .35f
        if (d > 1) continue
        var light = v + (if (x < 0) .5f else -.3f) - y / r * .9f
        val white = snowing && y < -r * .3f
        if (white) light = 4.8f
        material = if (white) Scene.ROCK else Scene.FOREST
        put(round(cx) + x, round(cy) + y, max(.1f, light * brightness + (if (Scene.hash(x + 50, round(cx) + y) > .8f) .8f * brightness else 0f)))
    }
    material = Scene.FOREST
}

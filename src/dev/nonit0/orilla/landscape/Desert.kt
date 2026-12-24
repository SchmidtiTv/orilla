package dev.nonit0.orilla.landscape

import dev.nonit0.orilla.scene.Scene
import java.lang.Math.round
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** A palm tree of the oasis: x, distance from the horizon and height. */
private val PALMS = arrayOf(floatArrayOf(.055f, .10f, 34f), floatArrayOf(.125f, .22f, 46f), floatArrayOf(.80f, .06f, 27f), floatArrayOf(.875f, .20f, 44f), floatArrayOf(.955f, .10f, 35f))

/** Dunes with an oasis and an adobe village. */
internal fun Scene.paintDesert(n: Int) {
    val hor = horizon
    val deep = depth
    mesa(ROCK_LEFT, ROCK_RIGHT, .24f, 183, .35f)
    dune(.20f, .12f, .30f, 191)
    dune(.15f, .86f, .32f, 192)
    village()
    // Sea of dunes: each crest covers the previous one and has its own shaded side
    material = Scene.SAND
    for (c in 0 until 4) for (x in 0 until w) {
        val f = x / w.toFloat()
        val z = c * 2.1f + .6f
        val wave = sin(f * (7.5f - c) + z)
        val y0 = hor + (if (c == 0) 0 else round(deep * (.02f + .25f * c) - wave * deep * .11f))
        val slope = cos(f * (7.5f - c) + z)      // which way the slope faces
        for (y in y0 until h) {
            val b = (y - y0) / deep.toFloat()
            var v = 3.9f - b * 1.2f
            if (c > 0 && slope < -.15f && b < .07f - slope * .16f) v = 2.35f
            else if (y == y0 && c > 0) v = 4.9f
            if (Scene.noise(x / 8f + y * .7f, y * 1.4f) > .72f) v -= .45f
            if (snowing) v = max(v, 3.4f) + .8f
            put(x, y, v * (if (night) .5f else if (overcast) .85f else 1f))
        }
    }
    val free = hor + round(deep * .2f) - (top + margin + digitHeight()) - 4
    val e = min(1.25f, hor / 95f)
    val v = if (night) .5f else 1.2f
    for ((i, p) in PALMS.withIndex()) {
        val x = round(w * p[0])
        val base = hor + round(deep * p[1])
        val a = min(round(e * p[2]), free + round(deep * (p[1] - .2f)))
        material = Scene.SAND
        for (q in 0 until below(a * .7f)) rect(x + q, base + 1 + q / 6, 2, 1, if (night) .9f else 2.2f)       // long shadow
        material = Scene.FOREST
        for (q in -4..4) rect(x + q, base - round(Scene.hash(q + 9, i) * 4), 1, 4, v)
        palm(x, base + 1, max(12, a), v, i)
    }
    if (!live) for (c in camels(this, n / 4.0, false)) stamp(c)
    // foreground: a smooth dune in the shade, with two agaves
    for (x in 0 until w) {
        val f = x / w.toFloat()
        val off = abs(f - .55f) * 2
        val y0 = ground - round(off * off * 12 + 2 + 2 * sin(f * 9))
        for (y in y0 until h) { material = if (y < ground + 4) Scene.GROUND else Scene.SKY; put(x, y, 0f) }
    }
    material = Scene.GROUND
    agave(round(w * .06f), ground - 7, round(deep * .26f) + 4)
    agave(round(w * .95f), ground - 7, round(deep * .20f) + 4)
}

/** The adobe houses: center, height and width. The first [HOUSES_BEHIND] stand behind the rest. */
private val HOUSES = arrayOf(
    floatArrayOf(.27f, .20f, 15f), floatArrayOf(.36f, .29f, 13f), floatArrayOf(.45f, .22f, 18f), floatArrayOf(.54f, .33f, 11f), floatArrayOf(.63f, .21f, 16f),
    floatArrayOf(.22f, .11f, 17f), floatArrayOf(.315f, .15f, 15f), floatArrayOf(.41f, .12f, 19f), floatArrayOf(.50f, .16f, 14f), floatArrayOf(.585f, .12f, 17f), floatArrayOf(.675f, .10f, 14f),
)
private const val HOUSES_BEHIND = 5

/** Square adobe houses, one behind the other. */
private fun Scene.village() {
    val g = max(.8f, w / 195f)
    val light = if (night) 1.7f else if (overcast) 3.2f else 4.3f
    val window = if (lightsOn) 5f else .5f
    for ((i, c) in HOUSES.withIndex()) {
        val width = round(c[2] * g)
        val a = max(6, round(c[1] * horizon))
        val x = round(c[0] * w) - width / 2
        val y0 = horizon - a
        val behind = i < HOUSES_BEHIND
        val v = light - (if (behind) .9f else 0f) * brightness - Scene.hash(i, 261) * .5f * brightness
        material = Scene.SAND
        rect(x, y0, width, a + 1, v)
        rect(x + width - max(3, width / 4), y0, max(3, width / 4), a + 1, v - 1.2f * brightness)
        rect(x - 1, y0 - 1, width + 2, 2, if (snowing) 5f else v + .5f * brightness)      // parapet
        if (i % 3 == 0) rect(x + 3, y0 - 4, 5, 3, v - .5f * brightness)          // rooftop room
        for (q in 2 until width - 5 step 5) for (y in y0 + 4 until horizon - (if (behind) 8 else 6) step 7)
            if (Scene.hash(i * 7 + q, y - y0) > .25f) { material = Scene.HOUSE; rect(x + q, y, 2, 3, if (Scene.hash(q, i) > .3f) window else .6f) }
        if (behind) continue
        material = Scene.HOUSE; rect(x + width / 2 - 2, horizon - 5, 3, 6, .5f)
        if (i % 2 == 0) for (q in 0 until 8)
            fix(x + width / 2 - 5 + q, horizon - 6, if (q / 2 % 2 == 0) (if (night) Scene.DARK_RED else Scene.RED) else if (night) Scene.CLOUD3 else Scene.CLOUD)
    }
}

/** Edges of the big rock. */
internal const val ROCK_LEFT = .70f
internal const val ROCK_RIGHT = .98f

private fun Scene.mesa(a: Float, b: Float, tall: Float, seed: Int, near: Float) {
    material = Scene.SAND
    val c = (a + b) / 2
    val m = (b - a) / 2
    for (x in 0 until w) {
        val f = x / w.toFloat()
        val edge = abs(f - c) / m + (Scene.noise(f * 60, seed.toFloat()) - .5f) * .14f
        // almost vertical wall and, at its foot, the scree
        val up = if (edge < .72f) 1 - .05f * Scene.noise(f * 40, (seed + 1).toFloat())
            else if (edge < .84f) 1 - (edge - .72f) / .12f * .5f
            else .5f * max(0f, 1 - (edge - .84f) / .75f)
        val t = up * tall * horizon
        if (t < 1) continue
        for (y in horizon - round(t)..horizon) {
            val q = (horizon - y) / (tall * horizon)
            val sunny = (f < c) == (sunX < c * w)
            var v = (if (sunny) 3.1f else 1.9f) + (Scene.fbm(x / 2.5f, y / 9f + seed) - .5f) * 1.7f - (if ((y + seed) % 7 == 0 && q > .4f) .7f else 0f)
            if (snowing && y - horizon + round(t) < 3) v = 5f
            put(x, y, Scene.mix(haze, v, .25f + q * 1.5f * near) * brightness)
        }
    }
}

private fun Scene.dune(tall: Float, center: Float, spread: Float, seed: Int) {
    material = Scene.SAND
    for (x in 0 until w) {
        val f = x / w.toFloat()
        val d = (f - center) / spread
        val a = horizon * tall * exp(-d * d * (if (d > 0) 2.2f else 1f)) + horizon * .035f * (1 + sin(f * 17 + seed))
        for (y in horizon - round(a)..horizon) {
            val b = (horizon - y) / max(1f, a)
            val shade = d > (1 - b) * .55f - .02f && d < 1.4f
            val wave = if (Scene.noise(x / 7f + y * .8f, y * 1.3f) > .66f) -.4f else 0f
            put(x, y, (if (snowing) 4.7f else if (shade) 2.5f + wave else 3.9f + wave + b * .3f) * brightness)
        }
    }
}

internal fun Scene.palm(x: Int, base: Int, tall: Int, v: Float, i: Int) {
    val curve = (Scene.hash(i, 231) - .35f) * tall * .28f
    var cx = x
    val cy = base - tall
    for (j in 0..tall) {
        val f = j / tall.toFloat()
        cx = x + round(curve * f * f)
        rect(cx, base - j, if (tall > 28) 2 else 1, 1, v * .5f + (if (j % 3 == 0) .5f * v else 0f))
    }
    val r = tall * .36f + 2
    for (q in 0 until 9) {
        val z = -PI * q / 8
        val dx = cos(z).toFloat()
        val dy = sin(z).toFloat() * .75f
        for (j in 0..floor(r * 2).toInt()) {
            val f = j / (r * 2)
            val px = cx + dx * r * f
            val py = cy + dy * r * f + r * (if (q % 2 == 0) .62f else .38f) * f * f
            put(round(px), round(py), v + (if (dy < -.3f) .7f * v else 0f))
            if (f > .2f && f < .95f) put(round(px), round(py) + 1, v * .7f)
            if (f > .35f && f < .85f && j % 2 == 0) put(round(px), round(py) + 2, v * .6f)
        }
    }
}

/** Agave: pointed leaves growing from the same spot. */
private fun Scene.agave(x: Int, base: Int, r: Int) {
    for (q in 0 until 9) {
        val z = -PI * (q + .5) / 9
        for (j in 0..r) {
            val g = if (j / r.toFloat() < .55f) 1 else 0
            rect(round(x + cos(z).toFloat() * j) - g, round(base + sin(z).toFloat() * j), 1 + 2 * g, 1, 0f)
        }
    }
}

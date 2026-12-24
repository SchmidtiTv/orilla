package dev.nonit0.orilla.landscape

import dev.nonit0.orilla.scene.Scene
import java.lang.Math.round
import kotlin.math.max
import kotlin.math.min

/** Roofs of the skyscrapers. */
private const val FLAT = 0
private const val STEPPED = 1
private const val WEDGE = 2
private const val SPIRE = 3

/** One skyscraper of the skyline: center, height (as a fraction of the horizon), half width and roof. */
private class Tower(val center: Float, val height: Float, val half: Float, val roof: Int)

private val TOWERS = arrayOf(
    Tower(.04f, .40f, 6f, FLAT), Tower(.13f, .55f, 6f, WEDGE), Tower(.225f, .44f, 7f, FLAT), Tower(.315f, .74f, 6f, SPIRE),
    Tower(.41f, .47f, 6f, FLAT), Tower(.495f, .50f, 7f, STEPPED), Tower(.59f, .42f, 6f, WEDGE), Tower(.675f, .35f, 7f, FLAT),
    Tower(.77f, .43f, 6f, STEPPED), Tower(.86f, .33f, 7f, FLAT), Tower(.95f, .40f, 6f, WEDGE),
)
internal val Scene.streetTop get() = horizon + max(2, round(depth * .12f))
internal val Scene.streetBottom get() = ground - max(6, round(depth * .28f))

/** Skyline, shops and a street with traffic. */
internal fun Scene.paintCity(n: Int) {
    val hor = horizon
    val scale = max(.75f, w / 195f)
    material = Scene.BUILDING
    var x = 0
    var b = 0
    while (x < w) {     // blocks in the background, faded by the haze
        val width = round((8 + Scene.hash(b, 201) * 9) * scale)
        val a = round(hor * (.30f + .22f * Scene.hash(b, 202)))
        rect(x, hor - a, width, a, Scene.mix(haze, 2.4f, .35f) * brightness)
        x += width + (if (Scene.hash(b, 203) > .6f) 3 else 0)
        b++
    }
    // Under the digits the towers stay short so they can be read
    val limit = hor - (top + margin + digitHeight()) - 6
    for ((i, t) in TOWERS.withIndex()) {
        val cx = round(t.center * w)
        val m = round(t.half * scale)
        var a = round(t.height * hor)
        if (cx + m > digitsLeft() - 3) a = min(a, limit - (if (t.roof == STEPPED) 12 else 4))
        else if (hasBars) {      // and the others, below the name
            val roof = if (t.roof == SPIRE) 2 * m + 9 else if (t.roof == STEPPED) 9 else m
            a = min(a, hor - top - margin - 25 - roof + (i % 3) * 2)
        }
        tower(cx, m, max(12, a), t.roof, 1.3f + .8f * Scene.hash(i, 213), i, n)
    }
    shops()
    street(n)
    if (!live) for (v in traffic(this, n / 4.0, false)) stamp(v)
    streetlights()
}

private fun Scene.tower(cx: Int, m: Int, a: Int, roof: Int, v: Float, i: Int, n: Int) {
    val y0 = horizon - a
    if (roof == STEPPED) {
        floors(cx - m + 3, a, 2 * m - 5, v, i, true)
        floors(cx - m, round(a * .72f), 2 * m + 1, v, i + 40, true)
    } else floors(cx - m, a, 2 * m + 1, v, i, roof == FLAT)
    material = Scene.BUILDING
    if (roof == FLAT) { rect(cx - m + 2, y0 - 2, 4, 2, v * brightness); rect(cx + 1, y0 - 4, 1, 4, v * brightness) }
    if (roof == WEDGE) for (j in 0 until m) rect(cx - m, y0 - j - 1, 2 * m + 1 - j * 2, 1, (v + (if (j == m - 1 || snowing) 1.6f else .3f)) * brightness)
    if (roof == SPIRE) for (j in 0 until m * 2) { val q = m - 1 - j / 2; rect(cx - q, y0 - j - 1, 2 * q + 1, 1, (v + (if (j % 4 == 0) 1.5f else .5f)) * brightness) }
    if (roof == STEPPED || roof == SPIRE) {
        val foot = y0 - (if (roof == SPIRE) m * 2 else 0)
        rect(cx, foot - 8, 1, 8, 1.1f * brightness)
        if (lightsOn && (n + i) % 4 < 2) fix(cx, foot - 9, Scene.RED)
    }
}

private fun Scene.floors(x: Int, tall: Int, width: Int, v: Float, i: Int, roof: Boolean) {
    val y0 = horizon - tall
    material = Scene.BUILDING
    for (y in y0 until horizon) for (q in 0 until width) put(x + q, y, (v + (if (q >= width * 2 / 3) -.6f else 0f) + (if (q == 0) .7f else 0f)) * brightness)
    if (roof) rect(x, y0, width, 1, if (snowing) 5f else (v + 1.2f) * brightness)
    for (y in y0 + 3 until horizon - 3 step 4) for (q in 2 until width - 2 step 3) {
        val z = Scene.hash(i * 31 + q, y - y0 + 300)
        if (lightsOn && z > (if (night) .5f else .68f)) { material = Scene.HOUSE; rect(x + q, y, 1, 2, if (z > .8f) 5f else 4f) }
        else { material = Scene.BUILDING; rect(x + q, y, 1, 2, if (night) .25f else v - 1.1f + (if (z > .75f) 2.6f else 0f)) }
    }
}

/** The ground floors across the street, with awnings and shop windows. */
private fun Scene.shops() {
    val hor = horizon
    val awning = if (night) intArrayOf(Scene.DARK_RED, Scene.CAT_DARK, 3) else intArrayOf(Scene.RED, Scene.SUN, Scene.LEAF, Scene.RAIN_BLUE)
    var x = -3
    var i = 0
    while (x < w) {
        val width = 13 + round(Scene.hash(i, 241) * 7)
        val c = awning[i % awning.size]
        material = Scene.SAND; rect(x, hor - 9, width, 10, (2.2f + Scene.hash(i, 242) * 1.2f) * brightness)
        material = Scene.HOUSE; rect(x + 2, hor - 5, width - 4, 5, if (lightsOn) 4.6f else 1.2f)
        material = Scene.BUILDING; rect(x + width / 2, hor - 5, 1, 6, .5f)
        for (q in 1 until width - 1) {
            fix(x + q, hor - 7, if (snowing) Scene.CLOUD else c)
            fix(x + q, hor - 6, if (q / 2 % 2 == 0) c else if (night) Scene.CLOUD3 else Scene.CLOUD)
        }
        x += width
        i++
    }
}

private fun Scene.street(n: Int) {
    val a = streetTop
    val b = streetBottom
    val day = if (night) .55f else if (overcast) .85f else 1f
    for (y in horizon until h) for (x in 0 until w) {
        val road = y >= a && y < b
        var v = if (road) 1.35f + (Scene.hash(x, y) - .5f) * .35f else 3.3f + (Scene.hash(x / 2, y) - .5f) * .3f
        if (snowing) v += if (road) .9f else 1.4f
        if (y == a - 1 || y == b) v = if (road) v else 4.4f                             // curbs
        if (y > b && (x + (y - b)) % 11 == 0) v -= .7f                                  // paving slabs
        if (road && y == (a + b) / 2 && b - a >= 14 && x % 12 < 6) v = 4.2f             // lane line
        v *= day
        if (road && (raining || night)) {        // the asphalt reflects the lights
            val light = read(x + round((Scene.noise(x / 5f, (y + n).toFloat()) - .5f) * 4), 2 * horizon - y - 1)
            v = max(v, light * (if (raining) .55f else .32f))
        }
        material = if (y < ground) Scene.BUILDING else Scene.SKY
        put(x, y, if (y < ground) v else 0f)
    }
    // crosswalk, widening toward the viewer
    material = Scene.BUILDING
    for (y in a + 1 until b - 1) for (q in 0 until 5) {
        val p = (y - a) / (b - a).toFloat()
        val g = if (p > .5f) 4 else 3
        val x = round(w * .70f + (q - 2) * (6 + 3 * p))
        rect(x - g / 2, y, g, 1, 4.3f * day)
    }
}

private fun Scene.streetlights() {
    val b = streetBottom
    val tall = round(depth * .8f) + 8
    for (f in floatArrayOf(.10f, .90f)) {
        val x = round(w * f)
        val y = b + 3 - tall
        val side = if (f < .5f) 1 else -1
        material = Scene.GROUND
        for (j in 0 until tall) { put(x, y + j, .2f); clearFixed(x, y + j) }
        for (j in 0 until 6) { put(x + side * j, y, .2f); clearFixed(x + side * j, y) }
        rect(x - 1, b, 3, 3, .2f)
        material = Scene.HOUSE
        for (j in 0 until 4) { put(x + side * (4 + j), y + 1, if (lightsOn) 5f else 3f); clearFixed(x + side * (4 + j), y + 1) }
        if (!night) continue
        for (j in 2 until tall - 2) for (i in -j / 3 - 2..j / 3 + 2) {       // cone of light
            val px = x + side * 6 + i
            val py = y + j
            if (px >= 0 && py >= 0 && px < w && py < ground) tones[py * w + px] = min(4.4f, tones[py * w + px] + .8f * (1 - j / tall.toFloat()))
        }
    }
}

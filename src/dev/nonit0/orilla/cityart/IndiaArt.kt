// Adapted from Skymere (https://github.com/biplov13b/Skymere), Copyright 2026 biplov13b, and changed for this app.
// Licensed under the Apache License, Version 2.0: see res/raw/skymere_license.txt.
package dev.nonit0.orilla.cityart

import dev.nonit0.orilla.cityart.Accent.GOLD
import dev.nonit0.orilla.cityart.Accent.GREEN
import dev.nonit0.orilla.cityart.Accent.PINK
import dev.nonit0.orilla.cityart.Accent.RED
import dev.nonit0.orilla.cityart.Mat.BOAT
import dev.nonit0.orilla.cityart.Mat.FAR_HILL
import dev.nonit0.orilla.cityart.Mat.LANDMARK
import dev.nonit0.orilla.cityart.Mat.MOUNTAIN
import dev.nonit0.orilla.cityart.Mat.ROOF
import dev.nonit0.orilla.cityart.Mat.SHORE
import dev.nonit0.orilla.cityart.Mat.SKY
import dev.nonit0.orilla.cityart.Mat.TREE
import dev.nonit0.orilla.cityart.Mat.WINDOW
import dev.nonit0.orilla.cityart.Mat.WIRE
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

// More cities of India, each around what it is known by.

/** A dome that swells before it comes to a point. */
private fun Brush.bulb(x: Double, y: Double, q: Double, high: Double, hue: Double = 0.0, ribs: Boolean = false, tip: Double = GOLD) {
    for (j in 0 until rnd(high * u)) { val t = j / u / high; val half = q * if (t < .32) .84 + .16 * sin(t / .32 * 1.57) else (1 - ((t - .32) / .68).pow(1.8)).coerceAtLeast(0.0)
        var a = -half; while (a <= half) { at(x + a, y + j / u, LANDMARK, .98 - max(0.0, a / q + .15) * .5 - (if (ribs && stripe(a / max(.6, half) * 3.5 + 40, 1.0)) .16 else 0.0), hue); a += 1 / u } }
    line(x, y + high - 1, x, y + high + max(2.5, q * .4), LANDMARK, 1.0, tip)
}
/** A pointed arch, dark unless told otherwise. */
private fun Brush.arch(x: Double, y: Double, half: Double, high: Double, m: Int = ROOF, t: Double = .04, n: Double = 0.0) {
    for (j in 0 until max(1, rnd(high * u))) { val q = j / u / high; val wide = half * if (q < .5) 1.0 else sqrt(max(0.0, 1 - ((q - .5) / .5).pow(1.7))); var a = -wide; while (a <= wide) { at(x + a, y + j / u, m, t, n); a += 1 / u } }
}
private fun Brush.arches(from: Double, to: Double, y: Double, half: Double, high: Double, gap: Double, m: Int = WINDOW) { var a = from + gap / 2; while (a <= to - gap / 2 + .01) { arch(a, y, half, high, m, if (m == WINDOW) 1.0 else .05); a += gap } }
/** The curved spire of a northern temple, with a flag. */
private fun Brush.spire(x: Double, y: Double, q: Double, high: Double, hue: Double, flag: Boolean = true) {
    for (j in 0 until rnd(high * u)) { val t = j / u / high; val half = q * (1 - t.pow(2.3)) + q * .13; var a = -half
        while (a <= half) { at(x + a, y + j / u, LANDMARK, (if (abs(a) % (q * .42) < q * .12) .58 else .94) - (if (a > half * .4) .26 else 0.0) - if ((j / u) % 4.6 < .9) .2 else 0.0, hue); a += 1 / u } }
    disc(x, y + high, q * .36, max(1.0, q * .18), LANDMARK, 1.0, GOLD); line(x, y + high, x, y + high + q * 1.1, LANDMARK, 1.0, GOLD)
    if (flag) poly(x at y + high + q * 1.1, x at y + high + q * .6, x + q * .8 at y + high + q * .74, m = LANDMARK, t = .85, n = RED)
}
/** Plain town houses in warm colours, side by side from [a] to [b]. */
private fun Brush.town(a: Double, b: Double, y: Double, low: Double, high: Double, hues: DoubleArray) {
    var x = a; while (x < b) { val q = 9 + r.next() * 8; val h = low + r.next() * (high - low); val wall = .66 + r.next() * .3; val x0 = x
        box(x, y, q, h, LANDMARK, hues[(r.next() * hues.size).toInt()]) { i, _ -> if (i > x0 + q * .72) wall * .58 else wall }; box(x - .5, y + h - 1, q + 1, 1.4, LANDMARK, wall * .66)
        var j = 3.0; while (j < h - 3) { var i = 1.8; while (i < q - 2) { box(x + i, y + j, 1.6, 2.6, if (r.next() < .7) WINDOW else ROOF, .2); i += 3.7 }; j += 5.6 }; x += q * .98 }
}
private fun Brush.shoreTrees(size: Double, free: (Double) -> Boolean) { var x = left; while (x < right) { if (!free(x)) tree(x, .5, size + r.next() * size * .6); x += 8 + r.next() * 6 } }

internal fun Brush.kolkata(): Near {
    skyline(left, right, 10.0, 42.0, .34)
    // The white memorial with its dome
    val m = if (roomy) 132.0 else 88.0
    box(m - 29.0, 0.0, 58.0, 15.0, LANDMARK) { a, _ -> if (a > m + 18) .62 else .95 }; arches(m - 28, m + 28, 2.0, 1.5, 8.0, 5.1); box(m - 30, 14.6, 60, 1.6, LANDMARK, 1.0)
    for (q in SIDES) { box(m + q * 25 - 4.4, 15.0, 8.8, 7.0, LANDMARK) { a, _ -> if (a > m + q * 25 + 1.6) .56 else .92 }; bulb(m + q * 25, 22.0, 4.4, 7.4) }
    box(m - 12.0, 15.0, 24.0, 11.0, LANDMARK) { a, _ -> if (a > m + 6) .6 else .97 }; arch(m, 1.0, 4.2, 15.0, WINDOW, 1.0); box(m - 9.0, 26.0, 18.0, 8.0, LANDMARK) { a, _ -> (if (a > m + 4) .54 else .94) - if (stripe(a + 300, .5)) .28 else 0.0 }
    disc(m, 34.0, 10.2, 13.4, LANDMARK, half = true) { a, b -> .98 - max(0.0, a) * .5 - if (stripe(a * 6 / (1.2 - b * .5) + 60, .5)) .1 else 0.0 }; box(m - 1.6, 46.6, 3.2, 3.6, LANDMARK, .9); line(m, 50, m, 56, LANDMARK, .5)
    shoreTrees(7.0) { it < m - 34 && !roomy || abs(it - m) < 22 }
    // The bridge: two steel towers, and arms that reach out from them to both sides
    val c = if (roomy) -52.0 else -34.0; val half = if (roomy) 88.0 else 50.0; val arm = if (roomy) 74.0 else 50.0; val deck = 21.0; val high = 90.0
    fun top(x: Double): Double { val d = abs(x - c); return if (d <= half) deck + 18 + (high - deck - 18) * (d / half).pow(2.5) else deck + 5 + (high - deck - 5) * (1 - (d - half) / arm).coerceAtLeast(0.0).pow(1.45) }
    fun low(x: Double): Double { val d = abs(x - c); return deck + 3 + 7 * if (d <= half) 1.0 else (1 - (d - half) / arm).coerceAtLeast(0.0) }
    var x = max(left, c - half - arm); while (x <= min(right, c + half + arm)) { val a = top(x); val b = low(x)
        val e = (x - c + 4000) % 8; val s = if (floor((x - c + 4000) / 8).toInt() % 2 == 0) e / 8 else 1 - e / 8; at(x, b + (a - b) * s, LANDMARK, .24); if (e < 1 / u) { line(x, b, x, a, LANDMARK, .22); line(x, deck, x, b, WIRE, .8) }
        for (q in 0 until max(2, rnd(2 * u))) at(x, a - q / u, LANDMARK, if (q == 0) .46 else .12); for (q in 0 until max(1, rnd(1.4 * u))) at(x, b + q / u, LANDMARK, .16); x += 1 / u }
    for (q in SIDES) { val t = c + q * half
        for (s in SIDES) { val foot = t + s * 5.6; poly(foot - 1.7 at 0, foot + 1.7 at 0, t + s * 3 + 1.4 at high, t + s * 3 - 1.4 at high, m = LANDMARK, t = if (s < 0) .5 else .14) }
        var y = 2.0; while (y < high - 6) { val a = 5.6 - 2.6 * y / high; line(t - a, y, t + a, y + 8, LANDMARK, .3); line(t + a, y, t - a, y + 8, LANDMARK, .2); line(t - a, y + 8, t + a, y + 8, LANDMARK, .4); y += 8 }
        box(t - 5, high - 1, 10, 3, LANDMARK, .4); box(t - 9, 0, 18, 5, SHORE, .8); disc(t, high + 3, 1.0, 1.2, WINDOW, 1.0) }
    box(left, deck - 4.0, min(right, c + half + arm + 4) - left, 4.0, LANDMARK) { a, y -> if (y > deck - 1.3) .95 else if (stripe(a + 400, .36)) .52 else .3 }; x = left; while (x < c + half + arm) { box(x, deck, .9, 2.6, WINDOW, 1.0); x += 9 }
    quay(2.5); return Near.RAIL
}

/** The gate tower of a southern temple in full: storey over storey of painted figures. */
private fun Brush.gopuram(x: Double, wide: Double, high: Double) {
    val base = high * .2; val rise = high * .68; val tiers = 9; val hues = doubleArrayOf(GOLD, PINK, GREEN, GOLD, RED, 0.0)
    box(x - wide, 0.0, wide * 2, base, LANDMARK, GOLD) { a, y -> (if (a > x + wide * .6) .46 else .8) - (if (stripe(a + 300, .34)) .22 else 0.0) + if (y > base - 1.4 || y in base * .48..base * .48 + 1.2) .2 else 0.0 }; box(x - wide - 1.6, 0, wide * 2 + 3.2, 2, LANDMARK, .6, GOLD)
    for (i in 0 until tiers) { val y0 = base + rise * i / tiers; val step = rise / tiers; val h0 = wide * (.96 - .6 * i / tiers); val h1 = h0 - wide * .045
        for (j in 0 until rnd(step * u) + 1) { val y = j / u; val half = h0 + (h1 - h0) * y / step; var a = -half; while (a <= half) { val k = noise.n1((floor((a + 200) / 2.5).toInt() * 13 + i * 101).toDouble()); val ledge = y > step - 1.4
            at(x + a, y0 + y, LANDMARK, (if (ledge) 1.0 else if ((a + 200) / 2.5 % 1 < .26) .3 else .6 + k * .4) - if (a > half * .5) .24 else 0.0, if (ledge) GOLD else hues[(k * 5.99).toInt()]); a += 1 / u } }
        if (i < tiers - 1) arch(x, y0 + .6, 1.5, step * .74, WINDOW, 1.0) }
    val y = base + rise; val q = wide * .4; val top = high * .085 // a barrel roof with a face at each end and a row of finials
    for (j in 0 until rnd(top * u)) { val t = j / u / top; val half = q * (1.06 - .22 * t.pow(2.4)); var a = -half; while (a <= half) { at(x + a, y + j / u, LANDMARK, (if (t > .8) 1.0 else if (stripe(a * 1.1 + 60, .5)) .66 else .92) - if (a > half * .5) .26 else 0.0, GOLD); a += 1 / u } }
    for (s in SIDES) disc(x + s * q, y + top * .5, max(1.4, q * .17), top * .6, LANDMARK, if (s < 0) .95 else .6, RED); for (i in -2..2) line(x + i * q * .36, y + top, x + i * q * .36, y + top + high * .045, LANDMARK, 1.0, GOLD)
    arch(x, 0.0, wide * .2, base * .84); box(x - wide * .27, base * .84, wide * .54, 1.4, LANDMARK, 1.0, GOLD)
}

internal fun Brush.chennai(): Near {
    skyline(left, right, 10.0, 40.0, .32); town(left, right, 0.0, 9.0, 18.0, doubleArrayOf(0.0, GOLD, PINK, GREEN))
    // The red railway station with its clock tower
    val s = if (roomy) -128.0 else -84.0
    box(s - 36.0, 0.0, 72.0, 21.0, LANDMARK, RED) { a, _ -> if (a > s + 24) .52 else .8 }; for (y in intArrayOf(0, 10, 20)) box(s - 37, y, 74, 1.5, LANDMARK, 1.0); arches(s - 35, s + 35, 2.0, 1.7, 6.6, 5.4); arches(s - 35, s + 35, 12.0, 1.5, 6.0, 5.4)
    for (q in SIDES) { box(s + q * 32 - 5, 0.0, 10.0, 34.0, LANDMARK, RED) { a, _ -> if (a > s + q * 32 + 2) .5 else .84 }; box(s + q * 32 - 5.8, 33, 11.6, 1.5, LANDMARK, 1.0); poly(s + q * 32 - 5 at 34.4, s + q * 32 + 5 at 34.4, s + q * 32 at 46, m = LANDMARK, t = .9); for (y in intArrayOf(12, 23)) arch(s + q * 32, y.toDouble(), 1.6, 6.6, WINDOW, 1.0) }
    box(s - 7.0, 0.0, 14.0, 56.0, LANDMARK, RED) { a, _ -> if (a > s + 3) .5 else .86 }; for (y in intArrayOf(21, 32, 44, 55)) box(s - 8, y, 16, 1.6, LANDMARK, 1.0); for (y in doubleArrayOf(23.6, 34.0)) for (q in SIDES) arch(s + q * 3, y, 1.4, 7.0, WINDOW, 1.0)
    disc(s, 50.0, 4.0, 4.0, WINDOW, 1.0); line(s, 50, s, 53, ROOF, 0.0); line(s, 50, s + 2, 50, ROOF, 0.0); box(s - 6, 56.6, 12, 5, LANDMARK, .95); disc(s, 61.0, 5.4, 7.4, LANDMARK, .8, 0.0, true); line(s, 68, s, 75, LANDMARK, 1.0, GOLD); arch(s, 0.0, 4.0, 13.0)
    // The striped lighthouse by the beach
    val l = if (roomy) 118.0 else 82.0
    spindle(l, LANDMARK, 0.0, 0 at 7.0, 72 at 4.6) { a, _ -> if (a > l + 1.6) .58 else .98 }; for (y in intArrayOf(12, 36, 60)) spindle(l, LANDMARK, RED, y at 7.0 - y * .033, y + 12 at 7.0 - (y + 12) * .033) { a, _ -> if (a > l + 1.6) .5 else .86 }
    box(l - 7.4, 72, 14.8, 2, LANDMARK, 1.0); box(l - 4.0, 74, 8, 8, WINDOW, 1.0); for (i in -1..1) line(l + i * 3.6, 74, l + i * 3.6, 82, ROOF, .2); disc(l, 82, 4.8, 4.0, LANDMARK, .8, RED, true); line(l, 86, l, 92, WIRE, 1.0)
    gopuram(0.0, 27.0, 108.0)
    var x = left; while (x < right) { if (abs(x) > 31 && abs(x - l) > 10) palm(x, 1.0, 13 + r.next() * 11, TREE, r.next() * .4 - .2); x += 12 + r.next() * 12 }
    map.tint = SAND; for (i in 0 until w) for (j in 0 until max(2, rnd((3 + noise.n1(i * .05 + 3) * 2.4) * u))) map.put(i, hy - 1 - j, SHORE, .95 - r.next() * .2); map.tint = 0
    return Near.PALMS
}

internal fun Brush.hyderabad(): Near {
    hills(6.0, 22.0, .024, 26.0, FAR_HILL, .3); skyline(if (roomy) 70.0 else 48.0, right, 14.0, 66.0, .42); skyline(left, right, 8.0, 22.0, .32); town(left, right, 0.0, 8.0, 19.0, doubleArrayOf(0.0, GOLD, GOLD, GREEN))
    // The standing figure in the lake
    val b = if (roomy) -112.0 else -80.0
    poly(b - 19 at 0, b + 19 at 0, b + 15 at 5, b - 15 at 5, m = SHORE, t = .9); box(b - 11.0, 5.0, 22.0, 8.0, LANDMARK) { a, _ -> if (a > b + 5) .5 else .82 }; spindle(b, LANDMARK, 0.0, 13 at 7.4, 15 at 6.0) { a, _ -> if (a > b + 2) .56 else .92 }
    spindle(b, LANDMARK, 0.0, 15 at 5.4, 30 at 6.2, 38 at 7.4, 43 at 7.6, 46 at 4.0, 47 at 2.0) { a, y -> (if (a > b + 2.4) .56 else .98) - if (y < 38 && stripe(a + y * .16 + 90, .5)) .16 else 0.0 }; box(b - 1.6, 46, 3.2, 2.4, LANDMARK, .8); disc(b, 51.0, 3.4, 4.2, LANDMARK) { a, _ -> if (a > .3) .6 else 1.0 }; disc(b, 55.4, 1.6, 1.4, LANDMARK, .8)
    // The gate with four minarets
    val stone: Tone = { a, y -> (if (a > 17) .56 else .93) + (noise.n2(a * .4, y * .4) - .5) * .12 }
    fun minaret(x: Double, foot: Double, h: Double, q: Double, lit: Double) {
        box(x - q, foot, q * 2, h - foot, LANDMARK, GOLD) { a, _ -> if (a > x + q * .3) lit * .56 else lit }
        for (y in doubleArrayOf(.5, .64, .78, .92)) { box(x - q * 1.6, h * y, q * 3.2, 1.8, LANDMARK, lit, GOLD); box(x - q * 1.3, h * y - 1, q * 2.6, 1, LANDMARK, .3, GOLD); for (i in -1..1) arch(x + i * q * .62, h * y + 2.4, .7, 4.4) }
        bulb(x, h, q * 1.15, q * 2.5, GOLD, true)
    }
    for (q in SIDES) minaret(q * 17.0, 44.0, 88.0, 3.0, .74)
    box(-33.0, 0.0, 66.0, 47.0, LANDMARK, GOLD, stone); for (y in doubleArrayOf(33.6, 40.0, 46.4)) box(-34.6, y, 69.2, 1.7, LANDMARK, 1.0, GOLD); arches(-31.0, 31.0, 35.6, 1.4, 4.4, 4.4, ROOF); arches(-31.0, 31.0, 42.0, 1.2, 4.2, 4.4)
    box(-29.0, 48.0, 58.0, 7.0, LANDMARK, GOLD, stone); arches(-28.0, 28.0, 49.0, 1.5, 5.4, 4.6, ROOF); box(-30, 54.6, 60, 1.6, LANDMARK, 1.0, GOLD); var x = -29.0; while (x < 29) { arch(x + 1.4, 56.0, 1.0, 2.6, LANDMARK, .86, GOLD); x += 3.4 }
    for (i in 0..24) { val a = i / 24.0 * 2 - 1; val y = 7 + 24 * (1 - abs(a).pow(2.6)); for (k in 0..2) at(a * 15.4, y + k / u, LANDMARK, 1.0, GOLD) }; arch(0.0, 0.0, 13.6, 30.0); arch(0.0, 0.0, 9.0, 23.0, SKY, 0.0); arch(0.0, 0.0, 8.0, 7.0, LANDMARK, .5, GOLD)
    for (q in SIDES) { arch(q * 22.4, 4.0, 3.4, 11.0); arch(q * 22.4, 19.0, 3.4, 10.0) }; disc(0.0, 38.0, 3.6, 3.6, LANDMARK, 1.0); disc(0.0, 38.0, 2.6, 2.6, WINDOW, 1.0)
    for (q in SIDES) minaret(q * 34.0, 0.0, 96.0, 4.0, .97)
    shoreTrees(8.0) { abs(it) < 42 || abs(it - b) < 22 }
    quay(2.5); return Near.LAMPS
}

internal fun Brush.jaipur(): Near {
    // The long wall and the fort on the hills behind the town
    map.tint = SAND; hills(24.0, 42.0, .013, 71.0, MOUNTAIN, .22); map.tint = 0
    fun ridge(x: Double) = 24 + 42 * noise.f1((x - left) * .013 + 71)
    var x = left; while (x < right) { val y = ridge(x); for (j in 0 until max(2, rnd(3.4 * u))) at(x, y + j / u, LANDMARK, if (j / u > 2.2 && stripe(x + 400, .5)) .2 else .72, GOLD); x += 1 / u }
    val f = if (roomy) -112.0 else -74.0; val top = ridge(f) - 3; box(f - 27.0, top, 54.0, 15.0, LANDMARK, GOLD) { a, _ -> if (a > f + 16) .48 else .82 }; arches(f - 26, f + 26, top + 6, 1.4, 5.0, 4.8); box(f - 28, top + 14.4, 56, 1.4, LANDMARK, 1.0, GOLD); for (i in -2..2) pavilion(f + i * 11.5, top + 15.6, 3.2, GOLD); box(f - 9.0, top + 15.6, 18.0, 8.0, LANDMARK, GOLD) { a, _ -> if (a > f + 4) .5 else .9 }; pavilion(f, top + 23.4, 4.4, GOLD)
    x = left; while (x < right) { val q = 15 + r.next() * 6; if (abs(x) > 56) balconyHouse(x, 0.0, q); x += q * .96 }
    // The palace of winds: five storeys of small domed bays
    fun bay(c: Double, y: Double, q: Double, high: Double, dome: Boolean) {
        poly(c - q at y, c + q at y, c + q * .92 at y + high, c - q * .92 at y + high, m = LANDMARK, n = RED) { a, _ -> if (a > c + q * .42) .5 else if (a < c - q * .5) .7 else .92 }
        for (i in -1..1) { arch(c + i * q * .56, y + high * .2, q * .2, high * .5, if (r.next() < .7) WINDOW else ROOF, if (i == 1) .1 else 1.0) }; box(c - q * 1.06, y + high * .8, q * 2.12, .9, LANDMARK, 1.0)
        if (dome) { disc(c, y + high, q * .92, q * .8, LANDMARK, RED, true) { a, _ -> .95 - max(0.0, a) * .5 }; line(c, y + high + q * .8, c, y + high + q * .8 + 2, LANDMARK, 1.0, GOLD) }
    }
    val rows = listOf(Triple(0.0, 54.0, 19.0), Triple(19.0, 54.0, 17.0), Triple(36.0, 45.0, 15.0), Triple(51.0, 27.0, 14.0), Triple(65.0, 13.5, 13.0))
    for ((k, row) in rows.withIndex()) { val (y, half, high) = row
        box(-half, y, half * 2, high, LANDMARK, RED) { a, _ -> if (a > half * .7) .42 else .66 }
        val n = (half * 2 / 9).toInt(); for (i in 0 until n) { val c = (i - (n - 1) / 2.0) * 9; if (k == 0) { arch(c, 2.0, 2.3, 10.0, WINDOW, 1.0); box(c - 3.6, 13, 7.2, 1, LANDMARK, 1.0) } else bay(c, y, 3.9, high - 4.6, true) }
        box(-half - .8, y + high - .8, half * 2 + 1.6, 1.3, LANDMARK, 1.0) }
    for ((y, half) in listOf(36.0 to 50.0, 51.0 to 36.0, 65.0 to 20.0)) for (q in SIDES) pavilion(q * half, y, 3.4, RED); for (i in -1..1) pavilion(i * 9.0, 78.0, 3.6, RED)
    arch(0.0, 0.0, 5.0, 14.0); box(-56, 0, 112, 1.8, LANDMARK, 1.0)
    x = left; while (x < right) { if (abs(x) > 58) palm(x, .5, 15 + r.next() * 8, TREE, r.next() * .3 - .15); x += 26 + r.next() * 18 }
    quay(2.5, .3); return Near.LAMPS
}

internal fun Brush.agra(): Near {
    map.tint = LEAF; hills(5.0, 10.0, .03, 12.0, FAR_HILL, .3); map.tint = 0; shoreTrees(13.0) { abs(it) < 46 }
    // Red halls to both sides, and the terrace over the river
    for (q in SIDES) { val m = q * if (roomy) 124.0 else 98.0
        box(m - 22.0, 6.0, 44.0, 20.0, LANDMARK, RED) { a, _ -> if (a > m + 13) .46 else .76 }; box(m - 23, 25.4, 46, 1.6, LANDMARK, 1.0); arch(m, 7.0, 5.6, 17.0); for (s in SIDES) { arch(m + s * 14, 7.0, 3.4, 12.0); bulb(m + s * 13, 27.0, 5.4, 10.0) }; bulb(m, 27.0, 7.6, 14.0); for (s in SIDES) pavilion(m + s * 22, 26.0, 2.6, RED, 0.0) }
    box(left, 0.0, right - left, 7.0, LANDMARK, RED) { a, y -> if (y > 5.8) .95 else (if (stripe(a + 400, .2)) .62 else .48) }; arches(left, right, .6, 1.3, 4.0, 10.0, ROOF)
    // The white tomb on its platform
    val lit: Tone = { a, _ -> if (a > 21) .64 else .97 }
    box(-62.0, 7.0, 124.0, 7.0, LANDMARK) { a, y -> if (y > 12.8) 1.0 else if (a > 50) .5 else .78 }; arches(-60.0, 60.0, 8.0, 1.6, 4.0, 6.0, ROOF)
    fun minaret(x: Double) { spindle(x, LANDMARK, 0.0, 14 at 3.4, 72 at 2.3) { a, _ -> if (a > x + .7) .6 else 1.0 }; for (y in intArrayOf(33, 52, 70)) { box(x - 4, y, 8, 1.6, LANDMARK, 1.0); box(x - 3, y - 1, 6, 1, LANDMARK, .4) }; pavilion(x, 72.0, 2.8, 0.0) }
    for (q in SIDES) minaret(q * 57.0)
    poly(-32 at 14, 32 at 14, 32 at 48, -32 at 48, m = LANDMARK, t = lit); for (q in SIDES) poly(q * 32 at 14, q * 27 at 14, q * 27 at 48, q * 32 at 48, m = LANDMARK, t = if (q < 0) .74 else .5); box(-33, 47.4, 66, 1.6, LANDMARK, 1.0)
    for (q in SIDES) { for (y in doubleArrayOf(16.0, 32.0)) { arch(q * 20.4, y, 3.7, 13.2, LANDMARK, .5); arch(q * 20.4, y, 2.6, 11.4, LANDMARK, .3); arch(q * 29.6, y, 1.2, 12.0, LANDMARK, .3) }; pavilion(q * 21.0, 49.0, 5.4, 0.0) }
    box(-13.4, 14.0, 26.8, 40.0, LANDMARK) { a, _ -> if (a > 8) .8 else 1.0 }; arch(0.0, 14.6, 10.2, 35.0, LANDMARK, .56); arch(0.0, 14.6, 8.6, 31.6, LANDMARK, .3); arch(0.0, 14.6, 3.6, 13.0, WINDOW, 1.0); for (q in SIDES) { line(q * 13, 54, q * 13, 60, LANDMARK, 1.0, 0.0, max(1, rnd(u))); box(q * 11.6 - .5, 16, 1, 35, LANDMARK, .74) }
    box(-14.6, 49.0, 29.2, 10.0, LANDMARK) { a, _ -> .96 - max(0.0, a) * .03 }; box(-15.2, 58, 30.4, 1.4, LANDMARK, .74); bulb(0.0, 59.0, 18.6, 35.0); line(0, 92, 0, 104, LANDMARK, 1.0, GOLD)
    var x = left; while (x < right) { if (abs(x) in 64.0..76.0 || abs(x) > 122) disc(x, 14.0, 2.2, 9.0, TREE) { i, _ -> max(0.0, .3 - i * .3 + (r.next() - .5) * .3) }; x += 6 }
    quay(2.0, .3); return Near.GARDEN
}

internal fun Brush.varanasi(): Near {
    skyline(left, right, 18.0, 34.0, .3); val hues = doubleArrayOf(GOLD, GOLD, 0.0, PINK, RED, GOLD); val foot = 19.0
    // The town over the river, temple towers rising out of it
    town(left, right, foot + 8, if (small) 6.0 else 14.0, if (small) 17.0 else 34.0, hues)
    for ((x, q, h) in listOf(Triple(-62.0, 8.4, 50.0), Triple(40.0, 7.2, 40.0), Triple(92.0, 9.0, 54.0), Triple(-108.0, 7.4, 44.0), Triple(146.0, 8.0, 46.0), Triple(-168.0, 9.0, 50.0))) if (x > left - 9 && x < right + 9 && (!small || abs(x) < 70)) { val hue = if (q > 8) RED else GOLD; box(x - q - 1.0, foot, q * 2 + 2, 18.0, LANDMARK, hue) { a, _ -> if (a > x + q * .4) .5 else .85 }; spire(x, foot + 17, q, h, hue) }
    town(left, right, foot - 1, 8.0, if (small) 13.0 else 21.0, hues)
    // A palace with round bastions
    val p = if (roomy) 66.0 else 64.0; box(p - 19.0, foot - 4, 38.0, 32.0, LANDMARK, GOLD) { a, y -> (if (a > p + 10) .56 else .9) - if (y % 5 < .9) .12 else 0.0 }; for (q in SIDES) { box(p + q * 19 - 5, foot - 6, 10.0, 38.0, LANDMARK, GOLD) { a, y -> (if (a > p + q * 19 + 1.6) .5 else .96) - if (y % 5 < .9) .12 else 0.0 }; pavilion(p + q * 19, foot + 32, 4.6, GOLD) }; arches(p - 13, p + 13, foot + 17, 1.7, 7.0, 5.2); arches(p - 13, p + 13, foot + 6, 1.4, 6.0, 5.2, ROOF)
    // The great temple group in the middle
    box(-27.0, foot, 54.0, 13.0, LANDMARK) { a, _ -> if (a > 17) .6 else .95 }; arches(-26.0, 26.0, foot + 2, 1.7, 8.0, 5.8); box(-28, foot + 12.4, 56, 1.6, LANDMARK, 1.0, GOLD)
    spire(-17.0, foot + 13, 6.4, 34.0, GOLD); spire(17.0, foot + 13, 6.4, 34.0, GOLD); box(-11, foot + 13, 22, 9, LANDMARK, .9, GOLD); spire(0.0, foot + 20, 10.4, 58.0, GOLD)
    // Steps down to the water, broken by landings
    for (i in 0 until w) { val x = (i - cx) / u; val bay = floor((x + 400) / 31); val part = (x + 400) % 31; val pier = part < 6
        for (j in 0 until rnd(foot * u)) { val y = j / u; val k = y % 2.5 < 1.1; val high = if (pier) 13.0 else foot; if (pier && y >= high) continue
            map.put(i, hy - 1 - j, LANDMARK, if (pier) (if (y > high - 1.4) 1.0 else if (part > 4) .42 else .66) else (if (k) .5 else .88) - (if (bay.toInt() % 2 == 0) .1 else 0.0), if (bay.toInt() % 3 == 0) RED else GOLD) } }
    // Shades and lamps on the steps
    var x = left + 4; while (x < right) { val y = 5 + r.next() * 5; val hue = doubleArrayOf(RED, 0.0, GOLD, PINK)[(r.next() * 4).toInt()]; line(x, y - 3, x + .6, y + 3, WIRE, .3); disc(x + .6, y + 2.6, 4.2, 3.0, LANDMARK, hue, true) { a, _ -> (if (stripe(a * 3 + 30, 1.0)) .7 else 1.0) - max(0.0, a) * .3 }; x += 13 + r.next() * 11 }
    x = left; while (x < right) { box(x, 1.0, 1.1, 1.6, WINDOW, 1.0); if (r.next() < .6) box(x + 2, 13.6, 1.1, 1.6, WINDOW, 1.0); x += 5 + r.next() * 4 }
    return Near.JETTY
}

internal fun Brush.amritsar(): Near {
    // White halls with arcades all around the pool
    skyline(left, right, 12.0, 28.0, .3); shoreTrees(17.0) { false }
    box(left, 0.0, right - left, 17.0, LANDMARK) { a, _ -> if (stripe(a + 400, .1)) .74 else .84 }; box(left, 8, right - left, 1.2, LANDMARK, 1.0); box(left, 16.4, right - left, 1.8, LANDMARK, 1.0); arches(left, right, 1.6, 1.7, 5.4, 5.6, ROOF); arches(left, right, 9.8, 1.5, 5.4, 5.6)
    var x = left + 6; while (x < right) { if (abs(x) > 46) pavilion(x, 18.0, 2.8, 0.0); x += 19 }
    for (q in SIDES) { val t = q * if (roomy) 118.0 else 88.0 // two tall watchtowers
        box(t - 5.4, 0.0, 10.8, 62.0, LANDMARK, GOLD) { a, y -> (if (a > t + 2) .5 else .84) - if (y % 9 < 1.2) .2 else 0.0 }; for (y in intArrayOf(24, 36, 48)) arch(t, y.toDouble(), 1.6, 6.0, WINDOW, 1.0); box(t - 7.4, 61, 14.8, 2, LANDMARK, 1.0, GOLD); pavilion(t, 63.0, 5.4, GOLD) }
    // The path over the water and its gate
    val g = if (roomy) 76.0 else 60.0; box(30.0, 0.0, right - 30, 4.0, LANDMARK) { _, y -> if (y > 2.8) 1.0 else .6 }; x = 36.0; while (x < right) { line(x, 4, x, 10, LANDMARK, .9, GOLD); disc(x, 10.4, 1.2, 1.2, WINDOW, 1.0); x += 7 }
    box(g - 9.0, 4.0, 18.0, 25.0, LANDMARK) { a, _ -> if (a > g + 4) .62 else .98 }; arch(g, 4.0, 4.4, 15.0); box(g - 10, 23, 20, 1.4, LANDMARK, 1.0, GOLD); box(g - 10, 28.6, 20, 1.6, LANDMARK, 1.0, GOLD); for (i in -1..1) bulb(g + i * 6.6, 30.0, 2.8, 5.0, GOLD, true)
    // The temple: marble below, gold above
    val gilt: Tone = { a, _ -> if (a > 19) .62 else 1.0 }
    box(-37, 0, 74, 4, LANDMARK, .74); box(-37, 3.2, 74, 1.2, LANDMARK, 1.0); box(-30.0, 4.4, 60.0, 14.0, LANDMARK) { a, _ -> if (a > 19) .64 else 1.0 }; arches(-29.0, 29.0, 5.4, 2.3, 10.0, 8.2); box(-32.4, 18.0, 64.8, 2.2, LANDMARK, 1.0, GOLD); box(-31, 17, 62, 1, LANDMARK, .4, GOLD)
    box(-30.0, 20.2, 60.0, 19.0, LANDMARK, GOLD) { a, y -> gilt(a, y) - if (stripe(a + 300, .5) && y % 6 < 4) .1 else 0.0 }; arches(-29.0, 29.0, 22.0, 2.3, 11.4, 8.2); for (i in -3..3) { box(i * 8.2 - 3.2, 21.4, 6.4, 1, LANDMARK, .5, GOLD); box(i * 8.2 - 3.4, 34.2, 6.8, .9, LANDMARK, .6, GOLD) }; box(-32.4, 39.0, 64.8, 2.2, LANDMARK, 1.0, GOLD); box(-31, 38, 62, 1, LANDMARK, .4, GOLD)
    x = -29.0; while (x < 30) { bulb(x, 41.0, 1.5, 2.8, GOLD); x += 5.8 }; for (q in SIDES) { pavilion(q * 27.0, 41.0, 5.4, GOLD) }
    box(-15.0, 41.2, 30.0, 10.0, LANDMARK, GOLD, gilt); arches(-14.0, 14.0, 42.4, 1.9, 7.4, 5.6); box(-17, 50.8, 34, 2, LANDMARK, 1.0, GOLD); for (q in SIDES) bulb(q * 15.0, 52.6, 2.2, 4.4, GOLD)
    disc(0.0, 60.0, 15.4, 12.4, LANDMARK, GOLD) { a, b -> if (b < -.6) .7 else 1.0 - max(0.0, a + .05) * .5 - if (stripe(a * 8 / (1.25 - abs(b) * .6) + 40, .5)) .22 else 0.0 }; poly(-7 at 70, 7 at 70, .6 at 80, -.6 at 80, m = LANDMARK, n = GOLD) { a, _ -> if (a > 1.4) .6 else 1.0 }; disc(0.0, 80.6, 2.0, 1.8, LANDMARK, 1.0, GOLD); line(0, 80, 0, 90, LANDMARK, 1.0, GOLD)
    return Near.RAIL
}

internal fun Brush.lucknow(): Near {
    skyline(left, right, 9.0, 26.0, .32); shoreTrees(15.0) { abs(it) < 30 }
    // The mosque with two high minarets
    val m = if (roomy) -118.0 else -86.0
    box(m - 26.0, 0.0, 52.0, 24.0, LANDMARK) { a, _ -> if (a > m + 16) .62 else .93 }; box(m - 27, 23.4, 54, 1.8, LANDMARK, 1.0); arch(m, 1.0, 5.4, 19.0); for (q in SIDES) for (i in 1..2) arch(m + q * (4 + i * 7.4), 1.0, 2.8, 14.0); for (q in SIDES) bulb(m + q * 14, 25.0, 7.0, 14.0); bulb(m, 25.0, 9.6, 21.0)
    for (q in SIDES) { val t = m + q * 28; spindle(t, LANDMARK, 0.0, 0 at 3.6, 64 at 2.4) { a, _ -> if (a > t + .7) .58 else 1.0 }; for (y in intArrayOf(24, 42, 60)) box(t - 4, y, 8, 1.6, LANDMARK, .9); bulb(t, 64.0, 3.0, 6.0) }
    // The brick clock tower
    val c = if (roomy) 112.0 else 86.0
    box(c - 7.4, 0.0, 14.8, 60.0, LANDMARK, RED) { a, y -> (if (a > c + 3) .5 else .86) - if (y % 4 < 1) .08 else 0.0 }; for (y in intArrayOf(14, 28, 42, 59)) box(c - 8.6, y, 17.2, 1.7, LANDMARK, 1.0); for (y in doubleArrayOf(3.0, 17.0, 31.0)) arch(c, y, 2.4, 9.4, WINDOW, 1.0); disc(c, 51.0, 5.0, 5.0, LANDMARK, 1.0); disc(c, 51.0, 4.0, 4.0, WINDOW, 1.0); line(c, 51, c, 54, ROOF, 0.0); line(c, 51, c + 2.2, 51, ROOF, 0.0)
    pavilion(c, 60.6, 6.4, RED, 0.0); for (q in SIDES) line(c + q * 7, 60, c + q * 7, 67, LANDMARK, .9)
    // The great gate: a deep half dome with a fringe of stone buds
    for (q in SIDES) { val t = q * 47.0
        box(min(q * 66.0, q * 40.0), 0.0, 26.0, 30.0, LANDMARK, GOLD) { a, _ -> if (a > q * 52 + 4) .56 else .86 }; arch(q * 59.0, 2.0, 3.2, 12.0); arch(q * 59.0, 17.0, 2.6, 9.0); box(min(q * 67.0, q * 40.0), 29.4, 27, 1.6, LANDMARK, 1.0, GOLD); pavilion(q * 60.0, 31.0, 3.8, GOLD)
        box(t - 7, 0.0, 14.0, 54.0, LANDMARK, GOLD) { a, _ -> if (a > t + 3) .56 else .97 }; for (y in doubleArrayOf(3.0, 20.0, 37.0)) { arch(t, y, 3.2, 12.4); box(t - 8, y + 14, 16, 1.5, LANDMARK, 1.0, GOLD) }; pavilion(t, 54.0, 5.0, GOLD) }
    val high = 74.0; val wide = 41.0
    for (j in 0 until rnd(high * u)) { val y = j / u; val half = wide * (if (y < 26) 1.0 else sqrt(max(0.0, 1 - ((y - 26) / (high - 26)).pow(2.1)))); var a = -half; while (a <= half) {
        val d = if (y < 26) abs(a) / wide else sqrt((a / wide).pow(2) + ((y - 26) / (high - 26)).pow(2.1)); val turn = if (y < 26) y / 4.4 else 6 + (kotlin.math.atan2(y - 26, abs(a)) * 9)
        at(a, y, LANDMARK, if (d > .8) (if (turn % 1 < .34) .6 else 1.0) - (if (a > 24) .22 else 0.0) else if (d > .74) .36 else if (d > .5 && y > 30) (if (turn % 1 < .4) .56 else .74) else .66 - max(0.0, -a) * .008, GOLD); a += 1 / u } }
    for (i in 0..26) { val e = Math.PI * i / 26; disc(kotlin.math.cos(e) * (wide + 2.2), 26 + sin(e) * (high - 24), 1.3, 1.5, LANDMARK, if (i < 9) .64 else 1.0, GOLD) }
    box(-29.0, 0.0, 58.0, 31.0, LANDMARK, GOLD) { a, _ -> if (a > 16) .54 else .76 }; for (y in doubleArrayOf(16.0, 30.4)) box(-29, y, 58, 1.3, LANDMARK, 1.0, GOLD); for (q in SIDES) { arch(q * 20.0, 1.0, 4.4, 13.0); arch(q * 20.0, 18.6, 3.4, 10.4, WINDOW, 1.0) }; arch(0.0, 0.0, 10.4, 29.0); arch(0.0, 0.0, 7.6, 23.0, SKY, 0.0); arch(0.0, 34.0, 5.0, 14.0); arch(0.0, 34.6, 3.4, 11.4, WINDOW, 1.0)
    pavilion(0.0, high - .6, 7.0, GOLD); for (q in SIDES) pavilion(q * 20.0, 66.0, 3.0, GOLD)
    quay(2.5); return Near.LAMPS
}

internal fun Brush.kochi(): Near {
    map.tint = LEAF; hills(5.0, 12.0, .03, 44.0, FAR_HILL, .3); map.tint = 0; skyline(if (roomy) 96.0 else 68.0, right, 12.0, 44.0, .36)
    var x = left; while (x < right) { val low = x in -56.0..14.0; tree(x, 3.0, if (low) 8 + r.next() * 4 else 12 + r.next() * 9); if (r.next() < .7 && !low) palm(x + 4, 2.0, 22 + r.next() * 17, TREE, r.next() * .3 - .15); x += 9 + r.next() * 5 }
    // The old church, and tiled houses under the palms
    val f = if (roomy) -118.0 else -84.0
    box(f - 15.0, 0.0, 30.0, 25.0, LANDMARK) { a, _ -> if (a > f + 9) .6 else .96 }; poly(f - 16 at 25, f + 16 at 25, f + 9 at 32, f + 6 at 39, f - 6 at 39, f - 9 at 32, m = LANDMARK) { a, _ -> if (a > f + 5) .56 else .96 }; for (q in SIDES) { box(f + q * 15 - 2, 0, 4, 30, LANDMARK, if (q < 0) 1.0 else .6); poly(f + q * 15 - 2 at 30, f + q * 15 + 2 at 30, f + q * 15 at 37, m = LANDMARK, t = .86) }
    box(f - 16, 24.4, 32, 1.3, LANDMARK, .6); arch(f, 0.0, 4.0, 12.0); for (q in SIDES) arch(f + q * 8.6, 12.0, 1.8, 8.0, WINDOW, 1.0); arch(f, 15.0, 2.2, 8.0, WINDOW, 1.0); arch(f, 30.0, 1.8, 6.0); line(f, 39, f, 47, LANDMARK, 1.0); line(f - 2.4, 44, f + 2.4, 44, LANDMARK, 1.0)
    for (a in doubleArrayOf(-46.0, -20.0, 34.0, 62.0, 98.0, 124.0, 160.0, -160.0, -190.0)) if (a > left - 12 && a < right + 12) tiledHouse(a, 0.0, 17 + r.next() * 5)
    // Fishing nets on long bent poles, lifted out of the water
    fun net(c: Double, s: Double, d: Int) {
        val wood = .3; val n = max(1, rnd(1.7 * s * u)); val ax = c - d * 13 * s; val ay = 74 * s; fun p(a: Double) = c + d * a * s
        for (i in -2..2) line(p(i * 7.0), 0, p(i * 7.0), 7 * s, LANDMARK, .26, GOLD, max(1, n - 1)); box(p(0.0) - 19 * s, 6 * s, 38 * s, 2.4 * s, LANDMARK, .62, GOLD)
        for (q in SIDES) line(c + q * 7 * s, 8 * s, ax + q * 1.4 * s, ay, LANDMARK, if (q < 0) .5 else wood, GOLD, n); line(p(4.0), 24 * s, p(-9.0), 24 * s, LANDMARK, wood, GOLD)
        // the counterweight: a beam behind, stones hanging from it
        line(ax, ay, p(30.0), 40 * s, LANDMARK, wood, GOLD, n); for ((a, y) in listOf(12.0 to 54.5, 19.0 to 49.0, 26.0 to 43.5)) { line(p(a), y * s, p(a), (y - 17) * s, WIRE, .8); disc(p(a), (y - 19) * s, 2.2 * s, 2.6 * s, LANDMARK, .5) }
        // four arms bend down to the corners of the net
        val corner = listOf(-66.0 to 44.0, -56.0 to 30.0, -8.0 to 30.0, -20.0 to 45.0)
        for ((a, y) in corner) { var i = 0.0; while (i <= 1) { val bx = ax + (p(a) - ax) * i; val by = ay + 7 * s * sin(i * 3.14) + (y * s - ay) * i.pow(1.25); for (k in 0 until n) at(bx, by - k / u, LANDMARK, wood + .12, GOLD); i += .5 / (62 * s * u) } }
        fun hang(i: Double, k: Double): P2 { val a = corner[0]; val b = corner[1]; val e = corner[2]; val g = corner[3]; val lx = a.first + (b.first - a.first) * k; val ly = a.second + (b.second - a.second) * k; val rx = g.first + (e.first - g.first) * k; val ry = g.second + (e.second - g.second) * k
            return p(lx + (rx - lx) * i) to (ly + (ry - ly) * i - 22 * sin(i * 3.14) * (.35 + .65 * sin(k * 3.14))) * s }
        for (k in 0..6) { var i = 0.0; while (i <= 1) { val (a, y) = hang(i, k / 6.0); at(a, y, LANDMARK, .3, GOLD); i += .5 / (56 * s * u) } }; for (k in 0..11) { var i = 0.0; while (i <= 1) { val (a, y) = hang(k / 11.0, i); at(a, y, LANDMARK, .3, GOLD); i += .02 } }
    }
    if (small) Unit else if (roomy) { net(132.0, .8, 1); net(-34.0, .74, 1) } else net(96.0, .74, 1); net(22.0, 1.06, 1)
    x = left; while (x < right) { if (r.next() < .6) tree(x, .5, 5 + r.next() * 4); x += 9 + r.next() * 6 }
    quay(2.5, .3); return Near.PALMS
}

/** A long boat with a woven roof, lying in the water at [q] and [z]. */
internal fun Brush.riceBoat(q: Double, z: Double, s: Double) {
    val bx = w * q; val by = hy + (gy - hy) * z; val k = .8 / s; fun p(x: Double, y: Double, m: Int, t: Double, n: Double = 0.0) = map.put(rnd(bx + x * s), rnd(by - y * s), m, t, n)
    var x = -27.0; while (x <= 27) { val e = abs(x) / 27; val top = 2 + e.pow(5) * 8; val low = -3.4 * (1 - e.pow(4)) + e.pow(5) * 5; var y = top; while (y > low) { p(x, y, BOAT, if (y > top - 1.2) .6 else 0.0); y -= k }
        val roof = if (abs(x) < 18) 13 * (1 - (abs(x) / 18.5).pow(3.4)) else 0.0; y = 2.0; while (y < roof) { val open = y < 7 && (abs(x - 9) < 3 || abs(x + 1) < 3); p(x, y, if (open) WINDOW else LANDMARK, if (open) 1.0 else (if (stripe(x + 60, .4)) .62 else .92) - if (x > 9) .24 else 0.0, GOLD); y += k }; x += k }
}

internal fun Brush.udaipur(): Near {
    hills(34.0, 46.0, .013, 5.0, MOUNTAIN, .16); map.tint = LEAF; hills(12.0, 34.0, .02, 88.0, FAR_HILL, .28); map.tint = 0
    // A palace alone on its hill
    val f = if (roomy) -126.0 else -82.0; val y0 = 34 + 46 * noise.f1((f - left) * .013 + 5) - 3; if (!small) { box(f - 12.0, y0, 24.0, 9.0, LANDMARK) { a, _ -> if (a > f + 6) .56 else .92 }; for (i in -1..1) pavilion(f + i * 9.0, y0 + 9, 2.8, 0.0); arches(f - 11, f + 11, y0 + 1, 1.1, 5.0, 4.0) }
    // The city palace over the bank
    val p = if (roomy) 62.0 else 38.0; town(left, right, 0.0, 8.0, 19.0, doubleArrayOf(0.0, 0.0, GOLD))
    var x = p; var i = 0; while (x < right) { val q = 17 + noise.n1(i * 3.0 + 4) * 9; val h = (44 + 24 * noise.n1(i * 5.0 + 9)) * if (small) .46 else 1.0; val x0 = x
        box(x, 6.0, q, h, LANDMARK, GOLD) { a, y -> (if (a > x0 + q * .76) .56 else .95) - if (y % 11 < 1) .22 else 0.0 }; box(x - .8, 6 + h - 1, q + 1.6, 1.6, LANDMARK, 1.0, GOLD); var y = 18.0; while (y < h - 6) { arches(x + 1, x + q - 1, y, 1.2, 5.6, 4.4); y += 11 }
        if (i % 2 == 0) { for (s in SIDES) pavilion(x + q / 2 + s * q * .36, 6 + h, 3.0, GOLD); pavilion(x + q / 2, 6 + h, 4.6, GOLD) } else pavilion(x + q / 2, 6 + h, 5.4, GOLD); x += q; i++ }
    box(p - 4, 0, right - p + 4, 12, LANDMARK, .54, GOLD); box(p - 4, 11.4, right - p + 4, 1.4, LANDMARK, .9, GOLD); shoreTrees(9.0) { abs(it) < 52 }
    // The white palace that seems to float on the lake
    val m = -8.0; val half = 54.0
    box(m - half - 3, 0, half * 2 + 6, 3, LANDMARK, .58); box(m - half, 3.0, half * 2, 15.0, LANDMARK) { a, _ -> if (a > m + 38) .64 else 1.0 }; arches(m - half + 1, m + half - 1, 4.4, 1.9, 9.4, 5.9); box(m - half - 1, 16.6, half * 2 + 2, 1.8, LANDMARK, .8); x = m - half; while (x < m + half) { arch(x + 1.2, 18.4, .9, 2.4, LANDMARK, 1.0); x += 3.2 }
    for ((a, wide, high) in listOf(Triple(-36.0, 20.0, 10.0), Triple(0.0, 30.0, 15.0), Triple(35.0, 18.0, 9.0))) { box(m + a - wide / 2, 18.4, wide, high, LANDMARK) { c, _ -> if (c > m + a + wide * .26) .62 else .97 }; arches(m + a - wide / 2 + 1, m + a + wide / 2 - 1, 20.0, 1.4, min(8.0, high - 2.4), 4.6); box(m + a - wide / 2 - 1, 18 + high, wide + 2, 1.6, LANDMARK, .84) }
    pavilion(m, 34.0, 5.4, 0.0); for (q in SIDES) { pavilion(m + q * 12.4, 34.0, 3.2, 0.0); pavilion(m + q * 26, 18.4, 3.0, 0.0); pavilion(m + q * half, 18.4, 4.6, 0.0) }; pavilion(m - 36, 29.4, 4.0, 0.0); pavilion(m + 35, 28.4, 4.0, 0.0)
    for (a in doubleArrayOf(-20.0, 20.0, 47.0, -48.0)) palm(m + a, 16.0, 15.0, TREE, .1); quay(1.5); return Near.LAMPS
}

internal fun Brush.pune(): Near {
    map.tint = LEAF; hills(20.0, 40.0, .014, 93.0, MOUNTAIN, .2); map.tint = 0; skyline(if (roomy) 78.0 else 52.0, right, 18.0, 74.0, .44); skyline(left, right, 8.0, 24.0, .32)
    // The temple on its green hill
    val t = if (roomy) -124.0 else -82.0; map.tint = LEAF; for (i in max(0, rnd(cx + (t - 52) * u)) until min(w, rnd(cx + (t + 52) * u))) { val x = (i - cx) / u; val q = abs(x - t) / 52; val top = 38 * (1 - q.pow(2.0)).coerceAtLeast(0.0) + (noise.n1(x * .3) - .5) * 2; for (j in 0 until rnd(top * u)) map.put(i, hy - 1 - j, FAR_HILL, .2 + (noise.n2(x * .3, j / u * .3) - .5) * .4, (x - t) / 90) }; map.tint = 0
    box(t - 17.0, 36.0, 34.0, 8.0, LANDMARK) { a, _ -> if (a > t + 9) .6 else .95 }; arches(t - 16, t + 16, 37.0, 1.3, 5.4, 4.8); spire(t, 44.0, 6.4, 21.0, 0.0); for (q in SIDES) spire(t + q * 12, 44.0, 3.2, 10.0, 0.0, false); for (k in 0..15) box(t + 6 + k * .9, 34 - k * 2.1, 6, 1.1, LANDMARK, if (k % 2 == 0) .9 else .5)
    // The fort of the city: stone below, brick above, and a gate between two bastions
    val wallLeft = if (roomy) -86.0 else -72.0; val wallRight = if (roomy) 92.0 else 74.0
    box(wallLeft, 0.0, wallRight - wallLeft, 17.0, LANDMARK, GOLD) { a, y -> .56 + (noise.n2(floor(a / 5.4) * 5.4 * .5, floor(y / 3.4) * 9) - .5) * .4 - if (y % 3.4 < .8 || (a + 400 + floor(y / 3.4) * 2.7) % 5.4 < .8) .18 else 0.0 }; box(wallLeft, 17.0, wallRight - wallLeft, 15.0, LANDMARK, RED) { a, y -> (if ((y * u).toInt() % 3 == 0) .52 else .7) - if (stripe(a + 300, .16)) .06 else 0.0 }
    fun crown(a: Double, b: Double, y: Double, hue: Double) { var x = a; while (x < b - 1) { box(x, y, 3.0, 3.2, LANDMARK, .86, hue); box(x + .8, y + 3, 1.5, 1.4, LANDMARK, .86, hue); x += 4.6 } }
    crown(wallLeft, wallRight, 32.0, RED); var x = wallLeft + 6; while (x < wallRight) { arch(x, 21.0, 1.0, 5.0); x += 9 }
    fun bastion(c: Double, q: Double, h: Double) { spindle(c, LANDMARK, GOLD, 0 at q * 1.12, h * .52 at q) { a, y -> (if (a > c + q * .5) .4 else if (a < c - q * .6) .62 else .84) - (if (y % 3.4 < .8) .14 else 0.0) }; box(c - q, h * .52, q * 2, h * .48, LANDMARK, RED) { a, y -> (if (a > c + q * .5) .4 else if (a < c - q * .6) .62 else .82) - if ((y * u).toInt() % 3 == 0) .1 else 0.0 }; box(c - q - .8, h * .52, q * 2 + 1.6, 1.6, LANDMARK, 1.0, GOLD); crown(c - q, c + q, h, RED); for (i in -1..1) arch(c + i * q * .56, h * .68, 1.1, 5.4) }
    bastion(wallLeft + 4, 9.0, 40.0); bastion(wallRight - 4, 9.0, 40.0)
    box(-20.0, 0.0, 40.0, 42.0, LANDMARK, GOLD) { a, y -> (if (a > 12) .52 else .8) - if (y % 3.4 < .8) .12 else 0.0 }; for (i in 0..24) { val a = i / 24.0 * 2 - 1; for (k in 0..2) at(a * 12.6, 8 + 24 * (1 - abs(a).pow(2.6)) + k / u, LANDMARK, 1.0, GOLD) }
    arch(0.0, 0.0, 11.0, 31.0, BOAT, .12); var y = 3.0; while (y < 24) { var a = -8.4; while (a < 9) { box(a, y, 1.2, 1.2, LANDMARK, .8, GOLD); a += 3.4 }; y += 4 }; line(0, 0, 0, 29, ROOF, 0.0); for (q in SIDES) { arch(q * 16.0, 24.0, 2.0, 9.0); disc(q * 15.8, 38.0, 1.8, 1.8, LANDMARK, 1.0, RED) }
    bastion(-31.0, 13.0, 50.0); bastion(31.0, 13.0, 50.0)
    box(-21.0, 42.0, 42.0, 15.0, LANDMARK, RED) { a, _ -> if (a > 13) .44 else .72 }; box(-22.6, 41.4, 45.2, 1.8, LANDMARK, 1.0, GOLD); arches(-20.4, 20.4, 44.0, 2.3, 10.6, 6.8); poly(-24 at 56.6, 24 at 56.6, 17 at 65, -17 at 65, m = LANDMARK, n = RED) { a, b -> (if ((b * u).toInt() % 3 == 0) .4 else .7) - if (a > 12) .2 else 0.0 }
    line(0, 65, 0, 92, WIRE, .6, 0.0, max(1, rnd(.9 * u))); poly(0 at 92, 0 at 80, 15 at 79, 9 at 85.4, 16 at 91, m = LANDMARK, n = RED) { a, _ -> if (stripe(a + 60, .22)) .76 else 1.0 }
    for (a in doubleArrayOf(-58.0, 60.0, 92.0, -104.0, 118.0, 150.0, -150.0, 180.0)) if (a > left && a < right) tree(a, 1.0, 25 + r.next() * 7, LANDMARK, RED, 1.05); shoreTrees(7.0) { abs(it) < 24 }
    quay(2.5); return Near.GARDEN
}

internal fun Brush.ahmedabad(): Near {
    skyline(left, right, 14.0, 34.0, .32); skyline(if (roomy) 60.0 else 40.0, right, 20.0, 76.0, .44)
    var x = left; while (x < right) { val q = 15 + r.next() * 6; if (x < 40) balconyHouse(x, 5.0, q); x += q * .96 }
    // A mosque of carved stone with two slender towers
    val stone: Tone = { a, y -> (if (a > 22) .54 else .86) - if (stripe(a + 300, .3) && y % 7 > 1.4) .1 else 0.0 }
    box(-58.0, 0.0, 116.0, 26.0, LANDMARK, GOLD, stone); for (y in intArrayOf(12, 25)) box(-59, y, 118, 1.5, LANDMARK, 1.0, GOLD); for (q in SIDES) { arch(q * 47.0, 1.0, 4.4, 18.0); arch(q * 33.0, 1.0, 4.4, 18.0); for (a in doubleArrayOf(33.0, 47.0)) disc(q * a, 27.0, 6.2, 5.8, LANDMARK, GOLD, true) { i, _ -> .92 - max(0.0, i) * .5 }; box(q * 40.0 - 1, 0, 2, 26, LANDMARK, .96, GOLD) }
    box(-24.0, 0.0, 48.0, 40.0, LANDMARK, GOLD, stone); box(-25, 39.4, 50, 1.8, LANDMARK, 1.0, GOLD); disc(0.0, 41.0, 13.0, 11.0, LANDMARK, GOLD, true) { a, b -> .95 - max(0.0, a) * .5 - if (abs(b) < .12) .3 else 0.0 }; line(0, 52, 0, 57, LANDMARK, 1.0, GOLD); for (i in 0..24) { val a = i / 24.0 * 2 - 1; for (k in 0..2) at(a * 9.8, 9 + 25 * (1 - abs(a).pow(2.6)) + k / u, LANDMARK, 1.0, GOLD) }; arch(0.0, 0.0, 8.4, 33.0); arch(0.0, 4.0, 4.4, 15.0, WINDOW, 1.0)
    for (q in SIDES) { val t = q * 19.0
        spindle(t, LANDMARK, GOLD, 0 at 5.6, 40 at 4.8, 41 at 4.0, 88 at 2.7) { a, y -> (if (a > t + 1.2) .5 else .96) - if (y % 5 < 1.1) .2 else 0.0 }
        for ((y, k) in listOf(42.0 to 6.4, 57.0 to 5.8, 72.0 to 5.2)) { poly(t - k * .55 at y - 3.4, t + k * .55 at y - 3.4, t + k at y, t - k at y, m = LANDMARK, t = .44, n = GOLD); box(t - k, y, k * 2, 2.6, LANDMARK, GOLD) { a, _ -> if (stripe(a + 200, .6)) .7 else 1.0 } }
        poly(t - 3.4 at 88, t + 3.4 at 88, t + .3 at 98, t - .3 at 98, m = LANDMARK, n = GOLD) { a, _ -> if (a > t + .6) .56 else .95 }; line(t, 97, t, 102, LANDMARK, 1.0, GOLD) }
    // The new footbridge with its coloured roof
    val a0 = if (roomy) 74.0 else 50.0; val deck = 9.0; val hues = doubleArrayOf(RED, GOLD, PINK, GREEN, GOLD, RED, PINK, GREEN)
    fun roof(x: Double) = deck + 9 + 17 * abs(sin((x - a0) / 62 * 3.1416)).pow(.8)
    x = a0; while (x < right) { val y = roof(x); val e = (x - a0) % 7.75; val k = ((x - a0) / 7.75).toInt(); val s = if (k % 2 == 0) e / 7.75 else 1 - e / 7.75; val split = deck + 2 + (y - deck - 2) * s
        var j = deck + 6; while (j < y) { at(x, j, LANDMARK, if (j > split) .96 else .62, hues[(k + if (j > split) 0 else 3) % 8]); j += 1 / u }; for (q in 0 until max(2, rnd(1.8 * u))) { at(x, y + q / u, LANDMARK, if (q == 0) .7 else 1.0); at(x, split + q / u * .7, LANDMARK, .98) }; x += 1 / u }
    box(a0 - 2, deck - 3.0, right - a0 + 2, 3.4, LANDMARK) { _, y -> if (y > deck - 1) 1.0 else .5 }; x = a0 + 8; while (x < right) { poly(x - 3 at 0, x + 3 at 0, x + 1.4 at deck - 3, x - 1.4 at deck - 3, m = LANDMARK, t = .7); x += 31 }; x = a0; while (x < right) { box(x, deck + .6, 1, 1.4, WINDOW, 1.0); x += 5 }
    shoreTrees(7.0) { it > a0 - 4 || abs(it) < 26 }
    quay(3.6, .3); return Near.RAIL
}

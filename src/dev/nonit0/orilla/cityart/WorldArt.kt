// Adapted from Skymere (https://github.com/biplov13b/Skymere), Copyright 2026 biplov13b, and changed for this app.
// Licensed under the Apache License, Version 2.0: see res/raw/skymere_license.txt.
package dev.nonit0.orilla.cityart

import dev.nonit0.orilla.cityart.Accent.GOLD
import dev.nonit0.orilla.cityart.Accent.GREEN
import dev.nonit0.orilla.cityart.Accent.PINK
import dev.nonit0.orilla.cityart.Accent.RED
import dev.nonit0.orilla.cityart.Mat.BOAT
import dev.nonit0.orilla.cityart.Mat.BUILDING
import dev.nonit0.orilla.cityart.Mat.FAR_HILL
import dev.nonit0.orilla.cityart.Mat.LANDMARK
import dev.nonit0.orilla.cityart.Mat.MOUNTAIN
import dev.nonit0.orilla.cityart.Mat.ROOF
import dev.nonit0.orilla.cityart.Mat.SHORE
import dev.nonit0.orilla.cityart.Mat.TREE
import dev.nonit0.orilla.cityart.Mat.WINDOW
import dev.nonit0.orilla.cityart.Mat.WIRE
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Large cities around the world, each around what it is known by. */

/** A shape that is as wide on both sides: pairs of height and half-width, from the ground up. */
internal fun Brush.spindle(x: Double, m: Int, n: Double, vararg p: P2, t: Tone) = poly(*(p.map { (y, q) -> x - q at y } + p.reversed().map { (y, q) -> x + q at y }).toTypedArray(), m = m, n = n, t = t)
/** Lights scattered over a front, seen after dark. */
private fun Brush.lights(x: Double, y: Double, wide: Double, high: Double, share: Double = .16) { repeat((wide * high * u * u * share).toInt()) { at(x + r.next() * wide, y + r.next() * high, WINDOW, 1.0) } }
/** Land from a profile, rough and lit from the left. */
private fun Brush.rock(a: Double, b: Double, m: Int, tone: Double, top: (Double) -> Double) {
    for (i in max(0, rnd(cx + a * u)) until min(w, rnd(cx + b * u))) { val x = (i - cx) / u; val high = top(x) + (noise.n1(x * .3 + 11) - .5) * 2.4; val slope = ((top(x + 2) - top(x - 2)) / 8).coerceIn(-.6, .6)
        for (j in 0 until rnd(high * u)) map.put(i, hy - 1 - j, m, (tone + (noise.n2(x * .3, j / u * .16) - .5) * .3).coerceIn(0.0, .39), -slope + (noise.n2(x * .16 + 40, j / u * .07) - .5) * .7) }
}
/** A flat-topped pine as it grows around the Mediterranean. */
internal fun Brush.stonePine(x: Double, y: Double, s: Double) {
    line(x, y, x + s * .04, y + s * .74, SHORE, .1, 0.0, max(1, rnd(u))); for (q in SIDES) line(x + s * .02, y + s * .5, x + q * s * .26, y + s * .76, SHORE, .1)
    for ((a, b, q) in listOf(Triple(-.2, .78, .3), Triple(.22, .8, .28), Triple(.0, .88, .36))) disc(x + a * s, y + b * s, q * s, s * .13, TREE) { i, j -> max(0.0, .34 - i * .22 + j * .4 + (r.next() - .5) * .3) }
}
private fun Brush.sand() { map.tint = SAND; for (x in 0 until w) for (y in 0 until max(2, rnd((3 + noise.n1(x * .05 + 3) * 2.4) * u))) map.put(x, hy - 1 - y, SHORE, .95 - r.next() * .2); map.tint = 0 }

internal fun Brush.dubai(): Near {
    skyline(left, right, 12.0, 46.0, .36) { abs(it) < 13 }; skyline(24.0, right, 18.0, 82.0, .5); skyline(left, if (roomy) -160.0 else -98.0, 16.0, 60.0, .5)
    // The tallest tower, stepping back on one side and then the other
    val p = listOf(Triple(0, 16.5, 16.5), Triple(14, 16.5, 13.5), Triple(27, 13.0, 13.5), Triple(39, 13.0, 10.8), Triple(51, 10.2, 10.8), Triple(63, 10.2, 8.2), Triple(75, 7.6, 8.2), Triple(87, 7.6, 5.6), Triple(98, 5.0, 5.6), Triple(108, 5.0, 3.4), Triple(117, 2.8, 3.4), Triple(126, 1.8, 1.8), Triple(137, .9, .9), Triple(146, .0, .0))
    for (i in 0 until p.size - 1) { val (y, a, b) = p[i]; val top = p[i + 1].first
        box(-a, y.toDouble(), a + b, (top - y).toDouble(), LANDMARK) { x, c -> (if (x > b * .3) .34 else if (x > -a * .26) .96 else .64) - if (stripe(x + 80, .46)) .14 else 0.0 }
        lights(-a, y + 1.0, a + b, top - y - 2.0, .05); box(-a, top - 1, a + b, 1, LANDMARK, .86) }
    line(0, 144, 0, 156, LANDMARK, 1.0)
    // The hotel shaped like a sail, on an island of its own
    if (!simple) { val s = if (roomy) -118.0 else -72.0
        poly(s - 22 at 0, s + 34 at 0, s + 29 at 5, s - 17 at 5, m = SHORE, t = .7)
        for (j in 0 until rnd(66 * u)) { val y = j / u; val wide = 27 * sqrt(1 - (y / 67).pow(1.9)); var a = 0.0; while (a < wide) { at(s + a, 5 + y, LANDMARK, (if (a > wide - 2.2) .5 else if (a < 2) .7 else .99) - if (y % 5 < 1.1) .24 else 0.0); a += 1 / u } }
        lights(s + 3, 8.0, 14.0, 40.0, .08); line(s, 4, s, 82, LANDMARK, .85, 0.0, max(1, rnd(1.6 * u))); line(s, 76, s + 9, 66, LANDMARK, .8); box(s - 9, 58, 10, 1.6, LANDMARK, .95); line(s, 52, s - 8, 58, LANDMARK, .6) }
    var x = left; while (x < right) { if (abs(x) > 15) palm(x, 1.0, 13 + r.next() * 7, TREE, r.next() * .3 - .15); x += 13 + r.next() * 10 }
    sand(); return Near.PALMS
}

internal fun Brush.singapore(): Near {
    skyline(left, -56.0, 26.0, 92.0, .48); skyline(left, right, 10.0, 32.0, .34) { abs(it) < 54 }
    // Three towers that carry a garden shaped like a ship
    for (i in -1..1) { val c = i * 33.0
        spindle(c, LANDMARK, 0.0, 0 at 12.5, 16 at 10.6, 34 at 9.4, 72 at 8.8) { x, y -> (if (x > c + 4.4) .5 else .92) - if (y % 4 < 1.2) .3 else 0.0 }
        poly(c - 2.6 at 0, c + 4.6 at 0, c + 1.4 at 38, c + .2 at 38, m = ROOF, t = .05); lights(c - 8, 6.0, 16.0, 62.0, .1) }
    poly(-58 at 77.4, -50 at 72, 48 at 72, 68 at 77.6, 64 at 80, -54 at 80, m = LANDMARK) { _, y -> if (y < 74.4) .42 else .98 }
    var x = -48.0; while (x < 54) { disc(x, 80.4, 2.2 + r.next(), 1.8 + r.next() * 1.6, TREE) { a, b -> max(0.0, .4 - a * .3 + b * .3) }; x += 4.4 }
    // The museum that opens like a lotus
    val m = if (roomy) 106.0 else 84.0
    for ((a, h) in listOf(-1.24 to 20, 1.24 to 21, -.86 to 26, .86 to 27, -.46 to 29, .46 to 30, .0 to 31)) { val dx = sin(a); val dy = cos(a); val nx = dy; val ny = -dx
        poly(m - nx * 1.2 at 2 - ny * 1.2, m + nx * 1.2 at 2 + ny * 1.2, m + dx * h * .8 + nx * 4.4 at 2 + dy * h * .8 + ny * 4.4, m + dx * h + nx * 1.4 at 2 + dy * h + ny * 1.4, m + dx * h - nx * 2.4 at 2 + dy * h - ny * 2.4, m + dx * h * .74 - nx * 4 at 2 + dy * h * .74 - ny * 4, m = LANDMARK) { c, y -> val e = ((c - m) * nx + (y - 2) * ny) / 3.6; if (e > .55) .3 else if (e > .1) .7 else 1.0 } }
    // Steel trees with plants and lights on them
    fun superTree(c: Double, h: Double, hue: Double) {
        spindle(c, LANDMARK, hue, 0 at 3.0, h * .3 at 1.9, h * .72 at 1.7) { a, b -> if (stripe(a + b * .5 + 90, .5)) .8 else .42 }
        for (i in -7..7) { val e = i / 7.0; var q = 0.0; while (q <= 1) { at(c + e * h * .34 * q.pow(1.5) + (1 - q) * e * 2, h * .7 + h * .26 * q.pow(.72) - abs(e) * q * 1.4, LANDMARK, if (i > 3) .44 else .74, hue); q += .5 / (h * .3 * u) } }
        for (q in SIDES) line(c, h * .97, c + q * h * .34, h * .945, LANDMARK, 1.0, hue)
    }
    for ((c, h, hue) in if (roomy) listOf(Triple(-86.0, 54.0, PINK), Triple(-112.0, 66.0, GREEN), Triple(-138.0, 48.0, PINK), Triple(152.0, 58.0, PINK), Triple(178.0, 46.0, GREEN)) else listOf(Triple(-80.0, 50.0, PINK), Triple(-104.0, 64.0, GREEN), Triple(122.0, 54.0, PINK))) superTree(c, h, hue)
    x = left; while (x < right) { if (abs(x) > 50 && abs(x - m) > 20) tree(x, .5, 9 + r.next() * 6); x += 8 + r.next() * 5 }
    quay(2.5); return Near.GARDEN
}

internal fun Brush.sydney(): Near {
    hills(3.0, 12.0, .03, 9.0, FAR_HILL, .2); skyline(if (roomy) -20.0 else -34.0, right, 16.0, 70.0, .42)
    val t = if (roomy) 96.0 else 70.0; line(t, 40, t, 94, LANDMARK, .8, 0.0, max(1, rnd(1.6 * u))); spindle(t, LANDMARK, GOLD, 92 at 2.0, 96 at 5.4, 101 at 5.4, 104 at 3.0) { a, _ -> if (a > t + 1.5) .6 else 1.0 }; box(t - 4.6, 97.4, 9.2, 1.6, WINDOW, 1.0); line(t, 104, t, 116, WIRE, 1.0)
    // The arch of the harbour bridge
    val half = if (roomy) 92.0 else 62.0; val c = if (roomy) -146.0 else -98.0; val high = if (roomy) 62.0 else 58.0; val deck = 23.0
    fun outer(x: Double) = 24 + high * (1 - ((x - c) / half).pow(2))
    fun inner(x: Double) = 9 + (high + 4) * (1 - ((x - c) / (half * 1.02)).pow(2))
    var x = c - half; while (x <= c + half) { val a = outer(x); val b = inner(x); for (q in listOf(a, a - 1, b, b + 1)) at(x, q, LANDMARK, .3)
        val e = (x - c + half) % 7; val s = b + (a - b) * e / 7; at(x, s, LANDMARK, .22); if (e < 1 / u) { var y = min(a, max(b, deck)); while (y <= a) { at(x, y, LANDMARK, .4); y += 1 / u }; if (b > deck) line(x, deck, x, b, WIRE, 1.0) }; x += 1 / u }
    box(left, deck, c + half + 22 - left, 3.6, LANDMARK) { _, y -> if (y > deck + 2.4) .8 else .34 }; x = left; while (x < c + half + 20) { if (abs(x - c) > half) box(x, 0, 2.2, deck, LANDMARK, .42); x += 11 }
    for (q in SIDES) for (e in doubleArrayOf(-5.6, 5.6)) { val a = c + q * (half + 3) + e; spindle(a, LANDMARK, GOLD, 0 at 4.4, 40 at 3.6, 46 at 3.2) { i, _ -> if (i > a + 1) .54 else .88 }; box(a - 4, 42, 8, 1.6, LANDMARK, 1.0, GOLD) }
    // The opera house: shells one behind the other on a broad base
    /** From its foot at [a] a shell bends up to a point [wide] further, and falls back steeply. */
    fun shell(a: Double, wide: Double, h: Double, d: Double, y: Double = 10.0) {
        val back = List(13) { val q = it / 12.0; a + d * wide * q at y + h * (1 - (1 - q).pow(2.1)) }; val front = List(6) { val q = 1 - it / 5.0; a + d * wide * (.46 + .54 * q.pow(1.5)) at y + h * q }
        poly(*(back + front).toTypedArray(), m = LANDMARK) { i, j -> val q = (i - a) * d / wide; (if (d < 0) .99 else .74) - (if (stripe((j - y) / max(2.0, h) * 14 + q * 5 + 40, .5)) .1 else 0.0) - if (q < .24 && d < 0) .2 else 0.0 }
        poly(a + d * wide * .46 at y, a + d * wide at y + h, a + d * wide * .8 at y + h * .52, a + d * wide * .72 at y, m = ROOF, t = .1); lights(min(a + d * wide * .5, a + d * wide * .7), y, wide * .2, h * .4, .3)
        for (i in 0..24) { val q = i / 24.0; at(a + d * wide * (.46 + .54 * q.pow(1.5)), y + h * q, LANDMARK, .42) }
    }
    poly(-58 at 0, 60 at 0, 56 at 10.4, -52 at 10.4, m = LANDMARK, n = GOLD) { a, y -> (if (y > 9) 1.0 else if (stripe(a + 90, .32)) .74 else .5) }
    shell(28.0, 20.0, 17.0, 1.0); shell(12.0, 42.0, 45.0, -1.0); shell(30.0, 36.0, 33.0, -1.0); shell(42.0, 27.0, 21.0, -1.0); shell(-28.0, 21.0, 20.0, -1.0); shell(-18.0, 17.0, 13.0, -1.0)
    x = 64.0; while (x < right) { tree(x, .5, 10 + r.next() * 7); x += 8 + r.next() * 5 }
    quay(2.5); return Near.JETTY
}

internal fun Brush.sanFrancisco(): Near {
    map.tint = LEAF; hills(18.0, 42.0, .012, 21.0, MOUNTAIN, .2); hills(6.0, 24.0, .02, 60.0, FAR_HILL, .3); map.tint = 0
    val b = if (roomy) 190.0 else 122.0; skyline(if (roomy) 40.0 else 24.0, b - 12, 10.0, 46.0, .5)
    val p = if (roomy) 96.0 else 60.0; spindle(p, BUILDING, 0.0, 0 at 9.0, 74 at 1.6, 86 at .4) { a, y -> (if (a > p + (80 - y) * .02) .46 else .92) - if (y % 4 < 1.3) .2 else 0.0 }; for (q in SIDES) poly(p + q * 3 at 44, p + q * 6 at 40, p + q * 3 at 62, m = BUILDING, t = .7)
    // The bridge: two red towers, long cables and a thin deck
    val deck = 27.0; val top = 118.0; val far = 92.0
    fun cable(x: Double) = if (x < 0) deck + 3 + (top - deck - 5) * (1 + x / (if (roomy) 190.0 else 118.0)).coerceAtLeast(0.0).pow(1.7) else if (x < b) { val q = x / b; val base = deck + 5; base + (top - 2 - base) * max(0.0, 1 - q / .56).pow(2) + (far - 2 - base) * max(0.0, (q - .56) / .44).pow(2) } else deck + 3 + (far - deck - 5) * (1 - (x - b) / 100).coerceAtLeast(0.0).pow(1.7)
    var x = left; while (x < right) { val y = cable(x); for (i in 0 until max(1, rnd(1.4 * u))) at(x, y + i / u, LANDMARK, .74, RED); if (((x - left) * u).toInt() % max(3, rnd(6 * u)) == 0) line(x, deck, x, y, WIRE, .8); x += 1 / u }
    fun tower(c: Double, h: Double, s: Double) {
        for (q in SIDES) spindle(c + q * 7.4 * s, LANDMARK, RED, 0 at 3.4 * s, h * .3 at 3.0 * s, h * .32 at 2.7 * s, h * .62 at 2.5 * s, h * .64 at 2.2 * s, h at 2.0 * s) { a, _ -> if (a > c + q * 7.4 * s + .6 * s) .46 else .82 }
        for ((y, k) in listOf(.98 to 5.0, .8 to 5.4, .6 to 5.8, .4 to 6.4)) { box(c - 9.4 * s, h * y - k * s, 18.8 * s, k * s, LANDMARK, .7, RED); box(c - 5 * s, h * y - k * s, 10 * s, 1.2, LANDMARK, .36, RED) }
        for (q in SIDES) line(c - q * 5 * s, 3, c + q * 5 * s, deck - 4, LANDMARK, .5, RED); box(c - 13 * s, 0, 26 * s, 4, SHORE, .7); for (q in SIDES) disc(c + q * 7.4 * s, h + 1, 1.0, 1.4, WINDOW, 1.0)
    }
    tower(b, far, .8); tower(0.0, top, 1.0)
    box(left, deck - 4.6, right - left, 4.6, LANDMARK, RED) { a, y -> if (y > deck - 1.4) .86 else if (stripe(a + 400, .4)) .5 else .3 }; x = left; while (x < right) { box(x, deck, 1, 2, LANDMARK, .6, RED); x += 8 }
    map.tint = LEAF; val h = if (roomy) 100.0 else 60.0; rock(left, left + h, FAR_HILL, .3) { a -> 34 * (1 - (a - left) / h).coerceAtLeast(0.0).pow(.7) }; map.tint = 0
    quay(2.0, .3); return Near.ROCKS
}

internal fun Brush.rome(): Near {
    hills(8.0, 24.0, .018, 14.0, FAR_HILL, .3)
    fun home(x: Double, y: Double, wide: Double, high: Double, hue: Double) { box(x, y, wide, high, LANDMARK, hue) { a, _ -> if (a > x + wide * .7) .5 else .82 }; var j = 3.0; while (j < high - 3) { var i = 2.0; while (i < wide - 2) { box(x + i, y + j, 1.8, 3, if (r.next() < .7) WINDOW else ROOF, .3); i += 4.4 }; j += 6 }
        poly(x - 1.4 at y + high, x + wide + 1.4 at y + high, x + wide - 2 at y + high + wide * .2, x + 2 at y + high + wide * .2, m = LANDMARK, n = RED) { a, c -> (if ((c * u).toInt() % 2 == 0) .5 else .72) - if (a > x + wide * .7) .2 else 0.0 } }
    var x = left - 4; while (x < right) { val q = 14 + r.next() * 9; home(x, 2.0, q, 16 + r.next() * 13, if (r.next() < .6) GOLD else PINK); x += q - 1 }
    // The great dome across the river
    if (!simple) { val c = if (roomy) -134.0 else -96.0
        box(c - 26.0, 0.0, 52.0, 27.0, LANDMARK) { a, _ -> (if (a > c + 14) .58 else .92) - if (stripe(a + 300, .3)) .16 else 0.0 }; box(c - 27, 26, 54, 2, LANDMARK, 1.0); for (q in SIDES) { box(c + q * 18 - 4, 28, 8, 5, LANDMARK, .7); disc(c + q * 18, 33, 4.4, 5.0, LANDMARK, .84, 0.0, true) }
        box(c - 13.4, 28.0, 26.8, 11.0, LANDMARK) { a, _ -> (if (a > c + 6) .56 else .96) - if (stripe(a + 300, .52)) .36 else 0.0 }; box(c - 14.4, 38.4, 28.8, 1.6, LANDMARK, 1.0)
        disc(c, 40.0, 13.4, 17.0, LANDMARK, half = true) { a, b -> .92 - max(0.0, a) * .5 - if (stripe(a * 9 / (1.2 - b * .55) + 60, .5)) .2 else 0.0 }; box(c - 2.4, 56, 4.8, 6, LANDMARK, .8); disc(c, 62, 2.4, 2.6, LANDMARK, .9, 0.0, true); line(c, 64, c, 70, LANDMARK, 1.0, GOLD) }
    // The arena: rows of arches around a curve, the outer wall broken off on the right
    val half = 60.0; fun edge(a: Double) = if (a < 8) 53.0 else if (a < 15) 53 - floor((a - 8) / 2.4) * 4.4 else 38.0
    for (i in rnd(-half * u)..rnd(half * u)) { val a = i / u; val k = sqrt(max(0.0, 1 - (a / half).pow(2))); val lift = 3.4 * (1 - k)
        var y = lift; while (y < edge(a) + lift * .4) { at(a, y, LANDMARK, (if (a < -38) .66 else if (a < 14) .98 else .62 - a * .002) - (if (listOf(15.0, 29.6, 43.0).any { y - lift in it - .9..it + .9 }) .3 else 0.0) + (noise.n2(a * .4, y * .4) - .5) * .16, GOLD); y += 1 / u } }
    for (a in 9..44) { var y = 38.0; while (y < 41 - noise.n1(a * .6) * 5 + 3) { at(a.toDouble(), y, LANDMARK, .5, GOLD); y += 1 / u } }
    var e = -1.45; while (e < 1.46) { val c = sin(e) * half; val q = max(.9, cos(e) * 3.1); val lift = 3.4 * (1 - cos(e))
        for (y in doubleArrayOf(2.0, 17.0, 31.4)) if (y < 30 || c < 40) { box(c - q, y + lift, q * 2, 7.4, ROOF, .06); disc(c, y + 7.4 + lift, q, min(3.4, q * 1.1), ROOF, .06, 0.0, true); if (r.next() < .55) box(c - q * .5, y + lift, q, 3.4, WINDOW, 1.0) }
        if (c < 7) box(c - .9, 46.4 + lift * .7, 1.8, 2.4, ROOF, .06); e += .131 }
    // Three columns left standing, and pines
    val c = if (roomy) 108.0 else 82.0; for (i in 0..2) box(c + i * 6, 2.0, 2.8, 30.0, LANDMARK) { a, _ -> if (a > c + i * 6 + 1.6) .56 else 1.0 }; box(c - 1.4, 32, 17.6, 4.6, LANDMARK, .94); box(c - 1.4, 34, 17.6, .9, LANDMARK, .5); box(c - 2, 0, 19, 2.4, LANDMARK, .7)
    for ((a, h) in listOf(-74 to 40, -114 to 34, 66 to 30, 116 to 44, 132 to 34, -160 to 42, -190 to 36, 160 to 42, 190 to 36, 226 to 44, -230 to 40)) if (a > left - 8 && a < right + 8) stonePine(a.toDouble(), 1.0, h.toDouble())
    x = left; while (x < right) { if (abs(x) > 60) tree(x, .5, 6 + r.next() * 4); x += 7 + r.next() * 5 }
    quay(3.0, .3); return Near.LAMPS
}

internal fun Brush.istanbul(): Near {
    hills(10.0, 26.0, .02, 33.0, FAR_HILL, .25)
    for (row in 2 downTo 0) { var x = left - 4 + row * 5; while (x < right) { val q = 9 + r.next() * 7; val y = row * 10.0 * (.6 + .5 * noise.n1(x * .03 + 7)); val h = 10 + r.next() * 7; val wall = .62 + r.next() * .3; val hue = if (r.next() < .3) GOLD else if (r.next() < .16) PINK else 0.0; val a0 = x
        box(x, y, q, h, LANDMARK, hue) { a, _ -> if (a > a0 + q * .7) wall * .6 else wall }; var j = 2.6; while (j < h - 2) { var i = 1.6; while (i < q - 1.6) { box(x + i, y + j, 1.5, 2.4, if (r.next() < .7) WINDOW else ROOF, .2); i += 3.4 }; j += 5 }
        poly(x - .8 at y + h, x + q + .8 at y + h, x + q * .7 at y + h + 3.4, x + q * .3 at y + h + 3.4, m = LANDMARK, t = .56, n = RED); x += q * .94 } }
    // The round tower on the hill across the water
    val g = if (roomy) 134.0 else 100.0
    spindle(g, LANDMARK, GOLD, 8 at 9.0, 52 at 8.4) { a, y -> (if (a > g + 3) .5 else .9) - if (y % 6 < 1) .14 else 0.0 }; for (y in intArrayOf(22, 34)) for (i in -1..1) box(g + i * 5 - 1, y, 2, 4, WINDOW, 1.0)
    box(g - 9.4, 52.0, 18.8, 8.0, LANDMARK, GOLD) { a, _ -> if (stripe(a + 300, .4)) .4 else 1.0 }; box(g - 10.4, 51, 20.8, 1.6, LANDMARK, 1.0, GOLD); poly(g - 10 at 60, g + 10 at 60, g + .3 at 82, g - .3 at 82, m = ROOF) { a, _ -> if (a > g + 1) .1 else .6 }; line(g, 81, g, 88, LANDMARK, 1.0, GOLD)
    // The mosque: domes falling from the middle to all sides, between six minarets
    fun minaret(x: Double, h: Double) { spindle(x, LANDMARK, 0.0, 0 at 2.6, h * .3 at 2.0, h at 1.5) { a, _ -> if (a > x + .5) .56 else 1.0 }; for (y in doubleArrayOf(.5, .68, .86)) { box(x - 3.2, h * y, 6.4, 1.6, LANDMARK, 1.0); box(x - 2.4, h * y - 1, 4.8, 1, LANDMARK, .4) }; poly(x - 2 at h, x + 2 at h, x + .2 at h + 13, x - .2 at h + 13, m = ROOF, t = .5); line(x, h + 12, x, h + 16, LANDMARK, 1.0, GOLD) }
    for (q in SIDES) { minaret(q * 58, 66.0); minaret(q * 27, 78.0) }
    fun dome(x: Double, y: Double, q: Double, h: Double) { disc(x, y, q, h, LANDMARK, half = true) { a, b -> .9 - max(0.0, a + .1) * .5 - if (stripe(a * 8 / (1.2 - b * .5) + 60, .5)) .1 else 0.0 }; line(x, y + h, x, y + h + max(2.0, q * .24), LANDMARK, 1.0, GOLD) }
    dome(0.0, 44.0, 20.0, 19.0); box(-20.6, 38.0, 41.2, 6.4, LANDMARK) { a, _ -> if (a > 11) .56 else .94 }; for (i in -18..17 step 4) box(i, 39.4, 1.8, 3.4, WINDOW, 1.0)
    for (q in SIDES) { dome(q * 21, 33.0, 11.5, 9.5); dome(q * 32, 24.0, 7.0, 6.4) }; dome(0.0, 30.0, 17.0, 10.0)
    box(-36.0, 0.0, 72.0, 24.0, LANDMARK) { a, _ -> if (a > 24) .6 else .95 }; box(-28.0, 24.0, 56.0, 9.0, LANDMARK) { a, _ -> if (a > 16) .54 else .88 }; box(-37, 23.4, 74, 1.4, LANDMARK, 1.0); box(-29, 32.4, 58, 1.2, LANDMARK, 1.0)
    for (y in doubleArrayOf(4.0, 13.4)) { var a = -33.0; while (a < 33) { box(a, y, 2.4, 5, WINDOW, 1.0); disc(a + 1.1, y + 5, 1.3, 1.6, WINDOW, 1.0, 0.0, true); a += 5.2 } }; var a = -25.0; while (a < 25) { box(a, 26, 2, 4, WINDOW, 1.0); a += 5 }
    for (q in SIDES) minaret(q * 41, 86.0)
    var x = left; while (x < right) { if (abs(x) > 34) tree(x, .5, 7 + r.next() * 6); x += 8 + r.next() * 6 }
    quay(2.5); return Near.RAIL
}

internal fun Brush.cairo(): Near {
    map.tint = SAND; hills(7.0, 9.0, .02, 5.0, FAR_HILL, .5); map.tint = 0
    /** Two faces of a pyramid, laid in courses. [cap] is how much of the smooth casing is left at the top. */
    fun pyramid(c: Double, half: Double, h: Double, cap: Double) { val turn = half * .3
        for (j in 0 until rnd(h * u)) { val y = j / u; val q = 1 - y / h; val rough = (noise.n1(y * .8 + c) - .5) * 1.4; var a = -half * q + rough; while (a <= half * q + rough) { val lit = a < turn * q
            val smooth = y / h > 1 - cap && y / h > 1 - cap + (noise.n1(a * .3 + 50) - .5) * .1
            at(c + a, y, LANDMARK, if (smooth) (if (lit) 1.0 else .62) else (if (lit) .84 else .4) - (if (y % 4 < 1.1) .13 else 0.0) + (noise.n2(a * .5, y * .7) - .5) * .12, if (smooth) 0.0 else GOLD); a += 1 / u } } }
    if (roomy) { pyramid(-150.0, 62.0, 72.0, 0.0); pyramid(118.0, 84.0, 96.0, .2) } else { pyramid(-88.0, 40.0, 47.0, 0.0); pyramid(96.0, 74.0, 90.0, .2) }
    pyramid(0.0, 84.0, 106.0, .0)
    // The lion with a human head, lying before them
    val s = if (small) -16.0 else -34.0; val g = GOLD
    fun shape(vararg p: P2, t: Tone) { poly(*p.map { (x, y) -> s + x at y }.toTypedArray(), m = LANDMARK, n = g, t = t) }
    poly(s - 30 at 0, s + 52 at 0, s + 52 at 10, s + 46 at 18.4, s + 36 at 21, s + 13 at 19.6, s + 10.4 at 36, s + 2 at 38, s - 6 at 38, s - 13.4 at 34, s - 13.4 at 14, s - 10 at 6.8, s - 30 at 6.6, m = LANDMARK, t = .22, n = g)
    shape(8 at 0, 50 at 0, 51 at 9, 46 at 17, 36 at 19.5, 24 at 16.5, 8 at 18) { a, y -> (if (y > 13) 1.0 else .72) - if (a > s + 36 && a < s + 38.4 && y < 13) .4 else 0.0 }; shape(-29 at 0, 12 at 0, 12 at 5.4, -26 at 5.4, -29 at 4) { a, y -> (if (y > 4) 1.0 else .8) - if (y in 2.2..3.0 && a < s - 8) .4 else 0.0 }
    shape(-9 at 4, 14 at 4, 12 at 20, -5 at 20) { a, _ -> if (a > s + 4) .62 else .95 }
    shape(-12 at 16, 9 at 16, 8.6 at 26, 5.4 at 34, 1 at 36.6, -5 at 36.6, -9.4 at 34, -12 at 26) { a, y -> (if (y % 2.6 < 1.2) .9 else .6) - if (a > s + 3) .2 else 0.0 }
    disc(s - 2.2, 26.6, 5.6, 7.4, LANDMARK, .98, g); box(s - 5.6, 28, 2.2, 1.4, ROOF, 0.0); box(s - .4, 28, 2.2, 1.4, ROOF, 0.0); box(s - 4.4, 22.6, 4.6, 1, ROOF, .1); box(s - 2.6, 25, 1.2, 3, LANDMARK, .6, g)
    // Low houses and date palms along the river
    var x = left; while (x < right) { val q = 9 + r.next() * 8; if (abs(x + q / 2 - s - 10) > 46) { val a0 = x; val h = 5 + r.next() * 7; box(x, 0.0, q, h, LANDMARK, GOLD) { a, _ -> if (a > a0 + q * .7) .5 else .9 }; box(x - .4, h, q + .8, 1.2, LANDMARK, 1.0, GOLD); box(x + q * .3, h * .4, 1.8, 2.4, WINDOW, 1.0); box(x + q * .66, h * .4, 1.8, 2.4, WINDOW, 1.0) }; x += q + r.next() * 5 }
    for ((a, h) in listOf(-66 to 34, -78 to 26, -112 to 36, 44 to 30, 58 to 38, 92 to 30, 118 to 36, -150 to 38, -168 to 28, 150 to 34, 176 to 40, 214 to 32, -206 to 34, -240 to 30, 246 to 38)) if (a > left - 5 && a < right + 5) palm(a.toDouble(), 1.0, h.toDouble(), TREE, r.next() * .24 - .12)
    sand(); return Near.REEDS
}

internal fun Brush.rio(): Near {
    map.tint = LEAF; hills(20.0, 40.0, .014, 50.0, MOUNTAIN, .2)
    // The hunchback mountain with the statue, and the sugarloaf by the sea
    val top = 90.0; rock(-104.0, 78.0, MOUNTAIN, .26) { x -> val q = if (x < 0) -x / 104 else x / 78; if (q < .035) top else top * (1 - ((q - .035) / .965).pow(if (x < 0) .78 else .56)) * .92 + top * .08 * (1 - q) }
    val m = if (roomy) 150.0 else 108.0; rock(m - 70, m + 10, MOUNTAIN, .2) { x -> 37 * (1 - abs((x - m + 46) / 26).coerceAtMost(1.0).pow(2.6)) }; map.tint = 0
    for (i in max(0, rnd(cx + (m - 31) * u)) until min(w, rnd(cx + (m + 36) * u))) { val x = (i - cx) / u; val q = (x - m) / (if (x < m) 31 else 36); val high = 84 * (1 - abs(q).pow(2.9)) + (noise.n1(x * .3) - .5) * 2
        for (j in 0 until rnd(high * u)) { val y = j / u; val crack = noise.n2(x * .34 + sin(y * .06) * 2, y * .05); val edge = high - y; at(x, y, LANDMARK, ((if (q < -.1) .62 else .46 - q * .3) + (crack - .5) * .5 + if (edge < 2) .2 else 0.0).coerceIn(.08, .9)) } }
    map.tint = LEAF; rock(m - 36, m + 52, FAR_HILL, .2) { x -> 19 * (1 - abs((x - m - 6) / 46).coerceAtMost(1.0).pow(2.0)) }; map.tint = 0
    for (i in 0..60) { val q = i / 60.0; at(m - 46 + 44 * q, 38 + 47 * q - sin(q * 3.14) * 5, WIRE, 1.0) }; box(m - 27, 52, 6, 4, LANDMARK, .95, RED); box(m - 26, 53.4, 4, 1.6, WINDOW, 1.0); box(m - 5, 83, 9, 3, LANDMARK, .9)
    // The statue with open arms
    val y = top - 1; box(-4, y, 8, 5, LANDMARK, .6); spindle(0.0, LANDMARK, 0.0, y + 5 at 3.6, y + 12 at 3.0, y + 25 at 3.8, y + 28 at 2.4, y + 30 at 1.6) { a, b -> (if (a > .8) .3 else 1.0) - if (b < y + 21 && stripe(a * 1.2 + 30, .8)) .12 else 0.0 }
    poly(-16.6 at y + 23.4, -16.6 at y + 25.4, -3 at y + 27.2, 3 at y + 27.2, 16.6 at y + 25.4, 16.6 at y + 23.4, 4 at y + 20.4, -4 at y + 20.4, m = LANDMARK) { a, b -> if (b < y + 23) .26 else 1.0 }; disc(0, y + 31, 2.3, 2.9, LANDMARK, 1.0); box(.6, y + 29, 1.4, 3, LANDMARK, .3)
    // White blocks along the bay, small painted houses on the slope
    repeat(if (roomy) 60 else 34) { val x = -70 + r.next() * 96; val b = 4 + r.next() * 20 * (1 - abs(x + 22) / 60).coerceAtLeast(0.2); box(x, b, 5, 4, LANDMARK, .74 + r.next() * .2, doubleArrayOf(RED, GOLD, PINK, 0.0, GREEN)[(r.next() * 5).toInt()]); box(x + 1.4, b + 1, 1.4, 1.6, WINDOW, 1.0) }
    skyline(left, m - 30, 8.0, 30.0, .84); if (m + 40 < right) skyline(m + 42, right, 8.0, 26.0, .84)
    var x = left; while (x < right) { palm(x, 1.0, 13 + r.next() * 9, TREE, r.next() * .34 - .17); x += 10 + r.next() * 9 }
    sand(); return Near.PALMS
}

internal fun Brush.hongKong(): Near {
    map.tint = LEAF; hills(40.0, 62.0, .014, 71.0, MOUNTAIN, .16); hills(22.0, 40.0, .022, 12.0, FAR_HILL, .3); map.tint = 0
    skyline(left, right, 26.0, 84.0, .34) { abs(it) < 13 }; skyline(left, right, 18.0, 58.0, .56) { abs(it) < 14 }
    /** Glass towers. */
    fun glass(x: Double, h: Double, q: Double) { spindle(x, LANDMARK, 0.0, 0 at q, h * .55 at q * .95, h * .8 at q * .82, h at q * .64) { a, y -> (if (a > x + q * .3) .32 else .66) - if (y % 3.4 < 1.1) .16 else 0.0 }; for (i in -3..3) line(x + i * q * .2, h, x + i * q * .17, h + 6 - abs(i) * .7, LANDMARK, .95); lights(x - q * .8, 4.0, q * 1.6, h - 8, .05) }
    glass(if (roomy) 78.0 else 50.0, 112.0, 10.4); glass(if (roomy) -96.0 else -66.0, 104.0, 9.6)
    // The tower of triangles
    val tiers = listOf(Triple(0.0, 38.0, 0), Triple(38.0, 62.0, 1), Triple(62.0, 86.0, 2), Triple(86.0, 112.0, 3)); val q = 13.0
    fun reach(y: Double): P2 = when { y < 38 -> -q to q; y < 50 -> -q to q - (y - 38) / 12 * q * .5; y < 62 -> -q to q * .5; y < 74 -> -q + (y - 62) / 12 * q * .5 to q * .5; y < 90 -> -q * .5 to q * .5; else -> -q * .5 + (y - 90) / 22 * q * .5 to q * .5 }
    for (j in 0 until rnd(112 * u)) { val y = j / u; val (a0, b0) = reach(y); var a = a0; while (a <= b0) { val e = y % 24 / 24; val v = (a + q) / (2 * q); val brace = abs(v - e) < .045 || abs(1 - v - e) < .045 || e < .045 || a < a0 + 1 || a > b0 - 1; at(a, y, if (!brace && r.next() < .1) WINDOW else LANDMARK, if (brace) 1.0 else if (a > 2) .3 else .52); a += 1 / u } }
    for (s in doubleArrayOf(2.2, 5.4)) line(s, 108, s, 134, LANDMARK, 1.0)
    // The hall with the wing-shaped roof on the water
    val c = if (roomy) 142.0 else 92.0; box(c - 26.0, 0.0, 52.0, 10.0, LANDMARK) { a, _ -> if (stripe(a + 300, .34)) .4 else .8 }; for (i in 0..2) { val y = 10 + i * 4.0; val half = 32 - i * 8.0; for (k in rnd(-half * u)..rnd(half * u)) { val e = k / u / half; var j = 0.0; while (j < 2.6) { at(c + k / u, y + 5 * (1 - e * e) + j, LANDMARK, if (j > 1.6) 1.0 else .6); j += 1 / u } } }
    quay(2.5); return Near.RAIL
}

internal fun Brush.barcelona(): Near {
    map.tint = LEAF; hills(16.0, 34.0, .013, 80.0, MOUNTAIN, .2); hills(8.0, 18.0, .02, 31.0, FAR_HILL, .3); map.tint = 0
    // City blocks with balconies and cut corners
    var x = left - 6; while (x < right) { val q = 17 + r.next() * 8; val h = 20 + r.next() * 8; val a0 = x; val hue = doubleArrayOf(GOLD, GOLD, PINK, 0.0)[(r.next() * 4).toInt()]
        box(x, 0.0, q, h, LANDMARK, hue) { a, _ -> if (a > a0 + q * .74) .5 else .8 }; var j = 4.0; while (j < h - 3) { var i = 2.2; while (i < q - 2) { box(x + i, j, 1.9, 3.6, if (r.next() < .72) WINDOW else ROOF, .2); box(x + i - .7, j - .9, 3.3, .9, ROOF, .1); i += 4.6 }; j += 6.4 }; box(x - .6, h, q + 1.2, 1.4, LANDMARK, 1.0, hue); if (r.next() < .5) box(x + q * .3, h, 4, 3.4, LANDMARK, .6, hue); x += q + .4 }
    // The rounded glass tower
    if (!simple) { val g = if (roomy) 128.0 else 92.0; spindle(g, LANDMARK, 0.0, 0 at 8.6, 40 at 8.8, 58 at 7.4, 70 at 4.6, 76 at 1.4) { a, y -> (if (a > g + 2.6) .3 else .56) + if (stripe(a * 1.3 + y * 1.7 + 200, .44)) .2 else 0.0 }; for (i in 0 until 60) { val y = 4 + r.next() * 62; at(g + (r.next() - .5) * 13, y, if (i % 2 == 0) WINDOW else LANDMARK, 1.0, if (i % 4 == 1) RED else PINK) } }
    /** A tower like a tall loaf, open in rows, with a coloured tip. */
    fun loaf(c: Double, y0: Double, h: Double, q: Double, hue: Double, tip: Double, pale: Double = .0) {
        for (j in 0 until rnd(h * u)) { val v = j / u / h; val half = q * (1 - v.pow(2.6)).pow(.8); var a = -half; while (a <= half) { val y = j / u; val open = v in .3..0.93 && y % 4.4 > 1.5 && abs(a) < half * .72 && (abs(a) % 2.7) > 1.1
                at(c + a, y0 + y, if (open) ROOF else LANDMARK, if (open) .08 else (if (a > half * .3) .5 else .9) + pale - if (y % 4.4 < .9) .12 else 0.0, GOLD); a += 1 / u } }
        line(c, y0 + h - 2, c, y0 + h + 7, LANDMARK, 1.0, tip); disc(c, y0 + h + 3.6, 1.9, 2.2, LANDMARK, 1.0, tip); for (k in SIDES) at(c + k * 2.6, y0 + h + 4, LANDMARK, 1.0, hue)
    }
    for (k in SIDES) loaf(k * 15, 20.0, 78.0, 5.6, RED, GOLD, .04); loaf(-5.0, 20.0, 88.0, 5.4, 0.0, 0.0, .06); loaf(0.0, 20.0, 108.0, 8.2, GOLD, GOLD, .08)
    line(0, 126, 0, 145, LANDMARK, 1.0, 0.0, max(1, rnd(1.6 * u))); line(-5.4, 138, 5.4, 138, LANDMARK, 1.0, 0.0, max(1, rnd(1.6 * u))); lights(-3.0, 130.0, 6.0, 8.0, .2)
    for (k in SIDES) { loaf(k * 31, 0.0, 78.0, 5.6, RED, GREEN); loaf(k * 20.5, 0.0, 90.0, 6.0, GOLD, RED) }
    // The front under them: three deep doors below pointed gables
    box(-35.0, 0.0, 70.0, 22.0, LANDMARK, GOLD) { a, y -> (if (a > 22) .52 else .84) + (noise.n2(a * .5, y * .6) - .5) * .24 }
    for ((c, q, h) in listOf(Triple(-19.0, 9.0, 34.0), Triple(19.0, 9.0, 34.0), Triple(0.0, 13.0, 50.0))) { poly(c - q at 0, c + q at 0, c + q at h * .5, c at h, c - q at h * .5, m = LANDMARK, n = GOLD) { a, y -> (if (a > c + q * .3) .6 else .98) + (noise.n2(a * .7 + 9, y * .7) - .5) * .3 }
        spindle(c, ROOF, 0.0, 0 at q * .5, h * .34 at q * .46, h * .56 at .3) { _, _ -> .06 }; box(c - 1, 1, 2, h * .2, WINDOW, 1.0); disc(c, h * .66, 1.9, 2.2, WINDOW, 1.0) }
    x = left; while (x < right) { if (abs(x) > 34) tree(x, .5, 10 + r.next() * 5); x += 9 + r.next() * 4 }
    quay(3.0, .3); return Near.PALMS
}

/** A sailing boat: a slanting sail as on the Nile, or the ribbed red sails of a junk. */
internal fun Brush.sail(q: Double, z: Double, s: Double, junk: Boolean) {
    val bx = w * q; val by = hy + (gy - hy) * z; fun p(x: Double, y: Double, m: Int, t: Double, n: Double = 0.0) = map.put(rnd(bx + x * s), rnd(by - y * s), m, t, n)
    val k = .8 / s
    fun fill(a: P2, b: P2, c: P2, d: P2, m: Int, n: Double, t: Tone) { var e = 0.0; while (e <= 1) { var f = 0.0; val l = a.first + (d.first - a.first) * e to a.second + (d.second - a.second) * e; val g = b.first + (c.first - b.first) * e to b.second + (c.second - b.second) * e; while (f <= 1) { p(l.first + (g.first - l.first) * f, l.second + (g.second - l.second) * f, m, t(f, e), n); f += k / 24 }; e += k / 34 } }
    if (junk) { for ((x, h, wide) in listOf(Triple(-13.0, 22.0, 9.0), Triple(-3.0, 32.0, 14.0), Triple(12.0, 20.0, 9.0))) { fill(x at 5, x + wide at 6, x + wide * .7 at h, x - wide * .1 at h - 3, LANDMARK, RED) { f, e -> (if (e * 6 % 1 < .2) .4 else .82) - if (f > .7) .2 else 0.0 }; var y = 0.0; while (y < h + 3) { p(x + wide * .3, y, BOAT, 0.0); y += k } } }
    else { fill(-9 at 5, 13 at 4, 3 at 24, -2 at 36, LANDMARK, 0.0) { f, _ -> .98 - f * .34 }; var y = 0.0; while (y < 20) { p(-3.0, y, BOAT, 0.0); y += k } }
    val half = if (junk) 21.0 else 15.0; var x = -half; while (x <= half) { val e = abs(x) / half; var y = 3 + e * e * (if (junk) 5 else 3) * if (x < 0 && !junk) 1.4 else 1.0; val low = -3 * (1 - e * e * e); val top = y; while (y > low) { p(x, y, BOAT, if (y > top - 1.2) .7 else 0.0); y -= k }; x += k }
}

// Adapted from Skymere (https://github.com/biplov13b/Skymere), Copyright 2026 biplov13b, and changed for this app.
// Licensed under the Apache License, Version 2.0: see res/raw/skymere_license.txt.
package dev.nonit0.orilla.cityart

import dev.nonit0.orilla.cityart.Accent.GOLD
import dev.nonit0.orilla.cityart.Accent.GREEN
import dev.nonit0.orilla.cityart.Accent.PINK
import dev.nonit0.orilla.cityart.Accent.RED
import dev.nonit0.orilla.cityart.Mat.BANK
import dev.nonit0.orilla.cityart.Mat.BUILDING
import dev.nonit0.orilla.cityart.Mat.LANDMARK
import dev.nonit0.orilla.cityart.Mat.ROOF
import dev.nonit0.orilla.cityart.Mat.SKY
import dev.nonit0.orilla.cityart.Mat.WINDOW
import dev.nonit0.orilla.cityart.Mat.WIRE
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

internal enum class Near { RAIL, TRACK, LAMPS, GARDEN, PALMS, REEDS, WIRES, ROCKS, JETTY, FENCE }

/** True for every other stripe of width 1/[k]. */
internal fun stripe(x: Double, k: Double) = floor(x * k).toLong() % 2 != 0L

internal fun drawCity(c: City, b: Brush) {
    val near = when (c) {
        City.MUMBAI -> b.mumbai()
        City.DELHI -> b.delhi()
        City.BANGALORE -> b.bangalore()
        City.KANDY -> b.kandy()
        City.TOKYO -> b.tokyo()
        City.KAWAGUCHIKO -> b.kawaguchiko()
        City.LONDON -> b.london()
        City.PARIS -> b.paris()
        City.NEW_YORK -> b.newYork(); City.DUBAI -> b.dubai(); City.SINGAPORE -> b.singapore(); City.SYDNEY -> b.sydney(); City.SAN_FRANCISCO -> b.sanFrancisco(); City.ROME -> b.rome()
        City.ISTANBUL -> b.istanbul(); City.CAIRO -> b.cairo(); City.RIO -> b.rio(); City.HONG_KONG -> b.hongKong(); City.BARCELONA -> b.barcelona()
        City.KOLKATA -> b.kolkata(); City.CHENNAI -> b.chennai(); City.HYDERABAD -> b.hyderabad(); City.JAIPUR -> b.jaipur(); City.AGRA -> b.agra(); City.VARANASI -> b.varanasi()
        City.AMRITSAR -> b.amritsar(); City.LUCKNOW -> b.lucknow(); City.KOCHI -> b.kochi(); City.UDAIPUR -> b.udaipur(); City.PUNE -> b.pune(); City.AHMEDABAD -> b.ahmedabad()
    }
    b.map.water()
    if (b.simple) return
    // Boats do not sail on ice
    if (!b.small && !b.map.frozen) { if (c == City.MUMBAI) b.boat(.7, .2); if (c == City.KAWAGUCHIKO) b.boat(.4, .27)
        if (c == City.CAIRO) { b.sail(.7, .3, 1.0 * b.u, false); b.sail(.24, .13, .6 * b.u, false) }; if (c == City.HONG_KONG) b.sail(.34, .3, 1.0 * b.u, true); if (c == City.SYDNEY || c == City.RIO) b.boat(.3, .22); if (c == City.ISTANBUL) b.boat(.68, .24)
        if (c == City.KOLKATA || c == City.AGRA) b.boat(.7, .22); if (c == City.VARANASI) { b.boat(.28, .14); b.boat(.64, .26) }; if (c == City.UDAIPUR || c == City.HYDERABAD) b.boat(.28, .24); if (c == City.KOCHI) b.riceBoat(.32, .3, 1.0 * b.u) }
    b.nearBank(near)
}

private fun Brush.mumbai(): Near {
    skyline(left, min(right, left + (right - left) * .36), 16.0, 74.0, .42)
    skyline(left + (right - left) * .72, right, 14.0, 58.0, .42)
    skyline(left, right, 7.0, 20.0, .3); quay()
    fun pylon(x: Double, h: Double) {
        var y = h * .42
        while (y < h * .97) { for (s in SIDES) line(x, y, x + s * (y - h * .36) * 1.28, 14, WIRE, 1.0); y += h * .062 }
        for (s in SIDES) poly(x + s * 8 at 0, x + s * 11.5 at 0, x + s * 9 at 16, x + 1.6 * s at h * .62, x + 1.2 * s at h,
            x - .6 * s at h, x - .4 * s at h * .6, x + s * 6 at 16, m = LANDMARK, t = if (s < 0) .98 else .3)
        box(x - 8, 20, 16, 2.4, LANDMARK, .7)
        box(x - 1.6, h * .62, 3.4, h * .38, LANDMARK) { a, _ -> if (a < x + .4) .98 else .6 }
    }
    pylon(0.0, 112.0)
    if (!small || !simple) pylon(if (roomy) 118.0 else 92.0, if (roomy) 112.0 else 86.0)
    box(left, 12.0, right - left, 3.0, LANDMARK) { _, y -> if (y > 14) .95 else .4 }
    box(left, 11.2, right - left, .9, ROOF, 0.0)
    var x = left
    while (x < right) { box(x, 0, 4, 11, LANDMARK, .42); x += 27 }
    return Near.TRACK
}

private fun Brush.delhi(): Near {
    skyline(left, right, 6.0, 15.0, .34)
    val q = if (roomy) -112.0 else -74.0
    if (!simple) {
        for ((y0, y1, w0, w1) in listOf(listOf(0.0, 22.0, 6.5, 5.4), listOf(22.0, 38.0, 5.0, 4.2), listOf(38.0, 51.0, 4.0, 3.4),
            listOf(51.0, 64.0, 3.2, 2.7), listOf(64.0, 76.0, 2.6, 2.0))) {
            poly(q - w0 at y0, q + w0 at y0, q + w1 at y1, q - w1 at y1, m = LANDMARK, n = RED) { x, _ ->
                .42 + .4 * (floor((x - q + 40) * 1.1) % 2) - (if (x > q + 1) .2 else 0.0)
            }
            box(q - w1 - 1.4, y1 - 1.6, w1 * 2 + 2.8, 1.7, LANDMARK, .95, RED)
        }
        disc(q, 76, 2.0, 3.0, LANDMARK, .9, RED, true)
    }
    val count = if (wide) 22 else 14
    for (i in 0 until count) {
        val x = left + (right - left) * (i + r.next()) / count
        if (abs(x) > 32 && abs(x - q) > 9) tree(x, 1.0, 15 + r.next() * 13)
    }
    val stone: Tone = { x, y -> if (x > 19) .55 else .86 + if ((y * u).toInt() % 5 == 0) -.16 else 0.0 }
    box(-31, 0, 62, 3, LANDMARK, .5, GOLD); box(-27.0, 3.0, 54.0, 46.0, LANDMARK, GOLD, stone); box(-29, 46, 58, 3, LANDMARK, .98, GOLD)
    box(-28, 44.6, 56, 1.4, LANDMARK, .3, GOLD); box(-25.0, 49.0, 50.0, 9.0, LANDMARK, GOLD, stone); box(-26.5, 57, 53, 2.2, LANDMARK, .98, GOLD)
    box(-18, 59, 36, 5, LANDMARK, .8, GOLD); box(-11, 64, 22, 4, LANDMARK, .92, GOLD); disc(0, 68, 7.0, 3.4, LANDMARK, .75, GOLD, true)
    box(-9.5, 3, 19, 30, SKY, 0.0); disc(0, 33, 9.5, 9.5, SKY, 0.0, 0.0, true)
    for (s in SIDES) {
        var a = 0.0
        while (a < 3.15) { at(cos(a) * 11, 33 + sin(a) * 11, LANDMARK, .36, GOLD); a += .03 }
        box(s * 19 - 3.4, 3, 6.8, 17, ROOF, 0.0); disc(s * 19, 20, 3.4, 3.4, ROOF, 0.0, 0.0, true); box(s * 19 - 3.4, 30, 6.8, 8, LANDMARK, .36, GOLD)
    }
    box(-9, 51.5, 18, 3, LANDMARK, .3, GOLD); quay(2.5)
    return Near.LAMPS
}

private fun Brush.bangalore(): Near {
    skyline(left, -38.0, 18.0, 72.0, .4); skyline(40.0, right, 18.0, 66.0, .4); skyline(-46.0, 46.0, 12.0, 34.0, .32)
    val stone: Tone = { x, _ -> .9 - if (x > 34) .22 else 0.0 }
    box(-66, 0, 132, 4, LANDMARK, .55); box(-62.0, 4.0, 124.0, 24.0, LANDMARK, t = stone)
    for (x in -60 until 61 step 5) { box(x, 7, 2.4, 7, WINDOW, 1.0); box(x, 17, 2.4, 7, WINDOW, 1.0) }
    box(-64, 27, 128, 2.4, LANDMARK, 1.0); box(-62, 14.6, 124, 1.3, LANDMARK, .42)
    for (s in SIDES) {
        box(s * 58 - 7, 4.0, 14.0, 30.0, LANDMARK, t = stone); box(s * 58 - 8, 33, 16, 2, LANDMARK, 1.0)
        disc(s * 58, 35.0, 5.4, 6.5, LANDMARK, half = true) { a, _ -> .95 - a * .4 }
        line(s * 58, 41, s * 58, 45, LANDMARK, 1.0); box(s * 58 - 2, 10, 4, 14, WINDOW, 1.0)
    }
    box(-21, 4, 42, 36, LANDMARK, .94)
    var c = -18.5
    while (c < 19) { box(c, 8, 2.6, 25, ROOF, .1); c += 5.2 }
    box(-23, 38, 46, 3, LANDMARK, 1.0); box(-23, 36.8, 46, 1.2, LANDMARK, .35)
    poly(-26 at 0, 26 at 0, 21 at 6, -21 at 6, m = LANDMARK) { _, y -> if ((y * u).toInt() % 2 != 0) .98 else .5 }
    box(-12.0, 41.0, 24.0, 7.0, LANDMARK) { x, _ -> if (stripe(x + 30, .6)) .9 else .4 }
    box(-13.5, 47.5, 27, 1.8, LANDMARK, 1.0); disc(0.0, 49.0, 11.5, 13.0, LANDMARK, half = true) { a, _ -> .98 - max(0.0, a + .1) * .6 }
    box(-1.6, 61, 3.2, 4, LANDMARK, .9); line(0, 65, 0, 71, LANDMARK, 1.0, GOLD)
    for (x in intArrayOf(-118, -96, -78, 74, 90, 110, 132, -140, -160, 156, 178)) if (x > left && x < right) tree(x.toDouble(), 1.0, 24 + r.next() * 12, LANDMARK, PINK, 1.25)
    var x = left
    while (x < right) { if (abs(x) > 30) tree(x, 0.0, 7 + r.next() * 3); x += 9 }
    quay(2.5)
    return Near.GARDEN
}

private fun Brush.kandy(): Near {
    hills(54.0, 62.0, .017, 3.0, Mat.MOUNTAIN, .1); hills(26.0, 44.0, .022, 17.0, Mat.FAR_HILL, .3); hills(8.0, 26.0, .034, 31.0, Mat.FAR_HILL, .1)
    repeat(if (simple) 10 else 46) { val x = left + (right - left) * r.next(); tree(x, 2 + r.next() * 9, 9 + r.next() * 9) }
    fun roof(x: Double, y: Double, w: Double, h: Double, n: Double) {
        poly(x - w / 2 - 3 at y, x + w / 2 + 3 at y, x + w * .33 at y + h * .42, x + w * .2 at y + h, x - w * .2 at y + h, x - w * .33 at y + h * .42,
            m = LANDMARK, n = n) { a, q -> (if ((q * u).toInt() % 3 == 0) .36 else .62) - if (a > x + w * .12) .2 else 0.0 }
        box(x - w / 2 - 3, y - .8, w + 6, 1, ROOF, 0.0)
    }
    box(-44, 0, 84, 17, LANDMARK, .97)
    for (x in -41 until 38 step 6) box(x, 5, 2.6, 7, WINDOW, 1.0)
    roof(-20.0, 17.0, 46.0, 12.0, RED); box(-32, 28, 24, 8, LANDMARK, .95); roof(-20.0, 36.0, 26.0, 11.0, RED)
    box(20, 16, 20, 9, LANDMARK, .95); roof(30.0, 25.0, 22.0, 13.0, GOLD); line(30, 38, 30, 44, LANDMARK, 1.0, GOLD)
    box(44.0, 0.0, 24.0, 21.0, LANDMARK) { x, _ -> if (x > 60) .62 else if (x < 50) .8 else 1.0 }
    for (x in doubleArrayOf(46.5, 54.0, 61.5)) box(x, 5, 3, 9, WINDOW, 1.0)
    box(42, 20, 28, 2, LANDMARK, 1.0); roof(56.0, 22.0, 26.0, 15.0, RED); line(56, 37, 56, 42, LANDMARK, 1.0, GOLD)
    for (i in 0 until w) {
        val x = (i - cx) / u; val s = abs(((x + 400) / 6) % 1 - .5) * 2
        var j = 0
        while (j < (4 + 3 * s) * u) { map.put(i, hy - 1 - j, LANDMARK, if (j < 1) .4 else if (s < .45 && j > 1.6 * u && j < 3.2 * u) .2 else .97); j++ }
    }
    for ((x, h) in listOf(-62 to 44, -74 to 33, 82 to 40, -104 to 38, 110 to 46, 138 to 34, -150 to 42, 176 to 40, -190 to 36))
        if (x > left - 5 && x < right + 5) palm(x.toDouble(), 3.0, h.toDouble(), Mat.TREE, r.next() * .3 - .15)
    return Near.PALMS
}

private fun Brush.tokyo(): Near {
    skyline(left, right, 30.0, 86.0, .3) { abs(it) < 30 }; skyline(left, right, 14.0, 46.0, .46) { abs(it) < 17 }
    lattice(listOf(0 at 23, 14 at 17, 32 at 11.5, 54 at 7, 90 at 3, 110 at 1.6, 134 at .5), listOf(0 at 13, 14 at 9.5, 24 at 6, 32 at 0, 134 at 0), 134.0, RED) { x, y ->
        (if (y > 56 && y < 74 || y > 92 && y < 104 || y > 114) 1.0 else .72) * if (x > 2) .8 else 1.0
    }
    box(-10, 53, 20, 7, LANDMARK, .98); box(-9, 55, 18, 2.2, WINDOW, 1.0); box(-11, 52, 22, 1.3, LANDMARK, .5, RED)
    box(-4.6, 90, 9.2, 5, LANDMARK, .98); box(-4, 91.6, 8, 1.4, WINDOW, 1.0); box(-15, 0, 30, 8, BUILDING, .7)
    for (x in -13 until 13 step 3) box(x, 3, 1.6, 2.6, WINDOW, 1.0)
    var x = left
    while (x < right) { tree(x, 0.0, 8 + r.next() * 5); x += 8 + r.next() * 6 }
    quay()
    return Near.RAIL
}

private fun Brush.kawaguchiko(): Near {
    val half = if (roomy) 205.0 else 158.0; val top = if (roomy) 118.0 else 148.0
    for (i in 0 until w) {
        val x = (i - cx) / u; val q = max(0.0, 1 - max(0.0, abs(x) - 9) / half)
        val y = top * q.pow(1.75) - (if (abs(x) < 9) 1.6 + 1.3 * sin(x * .9) else 0.0) + (noise.n1(i * .35) - .5) * 1.6
        var j = 0
        while (j < y * u) {
            val e = j / u / top; val jag = (noise.n1(x * .21 + 70) - .5) * .34 + (noise.n1(x * .62 + 20) - .5) * .16
            if (e > .6 + jag * (1.25 - e))
                map.put(i, hy - 1 - j, LANDMARK, (if (x < 2 + 3 * sin(j * .13)) .98 else .85) - if (noise.n1(x * .5 + e * 3 + 30) > .72 && e < .72) .3 else 0.0)
            else map.put(i, hy - 1 - j, Mat.MOUNTAIN, if (e > .52 + jag) .3 else .04,
                (x / 70).coerceIn(-.32, .32) + (noise.n1(x * .3 + j * .02 * sign(x) + 9) - .5) * .3)
            j++
        }
    }
    hills(10.0, 22.0, .026, 9.0, Mat.FAR_HILL, .2); hills(3.0, 15.0, .05, 44.0, Mat.FAR_HILL, 0.0)
    for ((xi, wi) in listOf(-88 to 22, -60 to 17, -40 to 24, 6 to 18, -122 to 20, 122 to 22, 150 to 18, -160 to 24)) if (xi > left - 9 && xi + wi < right + 9) {
        val x = xi.toDouble(); val w = wi.toDouble(); val h = w * .36 // thatched farmhouse
        box(x, 0.0, w, h, LANDMARK) { b, _ -> if (b > x + w * .62) .55 else .9 }
        var i = x + 2
        while (i < x + w - 3) { box(i, 2, 2.6, h * .5, WINDOW, 1.0); i += 5 }
        poly(x - 3 at h * .8, x + w + 3 at h * .8, x + w * .74 at h + w * .52, x + w * .26 at h + w * .52, m = ROOF) { _, c -> if ((c * u).toInt() % 3 == 0) 0.0 else .92 }
        box(x + w * .24, h + w * .5, w * .52, 1.6, LANDMARK, .7)
    }
    val px = if (roomy) 96.0 else if (small) 64.0 else 88.0
    if (!simple) {
        for (i in -52..70) {
            val e = 16 * cos(min(1.57, abs(i) / (if (i < 0) 34.0 else 46.0))) + 1
            var j = 0
            while (j < e * u) { var z = 0; while (z < u) { at(px + i + z, j / u, Mat.TREE, .1 + r.next() * .4); z++ }; j++ }
        }
        for (i in 0 until 14) { val x = px - 34 + i * 7; if (abs(x - px) > 13) tree(x, 6.0, 10 + r.next() * 8) }
        for (i in 0 until 5) { // five-storey pagoda
            val y = 15 + i * 10.6; val w = 13.5 - i * 1.5
            box(px - w * .62, y, w * 1.24, 7.5, LANDMARK, RED) { b, _ -> if (b > px + 2) .55 else .8 }
            var b = -w * .5
            while (b < w * .5) { box(px + b, y + 2, 1.3, 3.4, WINDOW, 1.0); b += 3.4 }
            poly(px - w - 4 at y + 7.6, px - w - 2.4 at y + 6.4, px + w + 2.4 at y + 6.4, px + w + 4 at y + 7.6, px + w * .6 at y + 10.8, px - w * .6 at y + 10.8,
                m = ROOF) { _, c -> if (c > y + 9.6) .92 else .12 }
        }
        line(px, 68, px, 80, LANDMARK, 1.0, GOLD)
    }
    quay(2.0)
    return Near.REEDS
}

private fun Brush.london(): Near {
    skyline(left, right, 8.0, 30.0, .3)
    val ex = if (roomy) -128.0 else -80.0; val er = if (roomy) 40.0 else 34.0
    if (!simple) {
        ring(ex, er + 7, er, WIRE, 1.0); ring(ex, er + 7, er - 1.6, WIRE, 1.0)
        for (i in 0 until 16) {
            val a = i / 16.0 * 6.283
            line(ex, er + 7, ex + cos(a) * er, er + 7 + sin(a) * er, WIRE, .4)
            disc(ex + cos(a) * (er + 2), er + 7 + sin(a) * (er + 2), 1.5, 1.5, LANDMARK, 1.0)
        }
        line(ex, er + 7, ex - 13, 0, LANDMARK, .9, 0.0, 2); line(ex, er + 7, ex + 13, 0, LANDMARK, .6, 0.0, 2)
    }
    fun stone(x: Double) = .86 - if (stripe(x + 300, .5)) .16 else 0.0
    val len = min(104.0, right - 8)
    box(8.0, 0.0, len, 25.0, LANDMARK, GOLD) { x, _ -> stone(x) }
    var x = 11.0
    while (x < min(108.0, right)) { box(x, 5, 2.2, 6, WINDOW, 1.0); box(x, 14, 2.2, 6, WINDOW, 1.0); line(x + 4, 25, x + 4, 31, LANDMARK, .7, GOLD); x += 6 }
    box(8, 24, len, 1.4, LANDMARK, .35, GOLD); box(44, 25, 14, 12, LANDMARK, .8, GOLD)
    poly(43 at 37, 59 at 37, 52 at 62, 50 at 62, m = LANDMARK, t = .45, n = GOLD)
    val vx = if (wide || small) 96.0 else 84.0
    box(vx, 0.0, 21.0, 70.0, LANDMARK, GOLD) { a, _ -> if (a > vx + 14) .5 else stone(a) }
    for (y in 12 until 60 step 14) for (q in doubleArrayOf(4.0, 9.5, 15.0)) box(vx + q, y, 2.4, 8, WINDOW, 1.0)
    for (q in doubleArrayOf(0.0, 18.6)) box(vx + q, 68, 2.4, 10, LANDMARK, .9, GOLD)
    line(vx + 10, 70, vx + 10, 90, WIRE, 1.0)
    arches(left, -9.0, 13.0, 26.0)
    val bx = if (roomy) -62.0 else -46.0 // the bus
    box(bx, 13.5, 20.0, 10.5, LANDMARK, RED) { a, _ -> if (a > bx + 17) .5 else .72 }
    box(bx + 1.4, 20, 17, 2, WINDOW, 1.0); box(bx + 1.4, 15.8, 17, 2, WINDOW, 1.0); box(bx + 3, 12.6, 3, 2.4, ROOF, 0.0); box(bx + 14, 12.6, 3, 2.4, ROOF, 0.0)
    box(-8.0, 0.0, 16.0, 68.0, LANDMARK, GOLD) { a, _ -> (if (a > 3.6) .52 else .95) - if (stripe(a + 30, .62)) .2 else 0.0 }
    for (y in intArrayOf(18, 34, 50)) box(-8.6, y, 17.2, 1.5, LANDMARK, .4, GOLD)
    box(-9.5, 66.0, 19.0, 18.0, LANDMARK, GOLD) { a, _ -> if (a > 5) .6 else .96 }
    box(-10.4, 83.5, 20.8, 2, LANDMARK, .35, GOLD); disc(0, 75, 7.2, 7.2, ROOF, 0.0); disc(0, 75, 6.0, 6.0, Mat.BOAT, 1.0)
    line(0, 75, 0, 80, ROOF, 0.0); line(0, 75, 3.6, 73, ROOF, 0.0)
    box(-8.0, 85.5, 16.0, 7.0, LANDMARK, GOLD) { a, _ -> if (stripe(a + 30, .45)) .9 else .15 }
    poly(-9.4 at 92, 9.4 at 92, 4 at 104, -4 at 104, m = ROOF, t = .12); box(-4.4, 104, 8.8, 4, LANDMARK, .95, GOLD)
    poly(-4.8 at 108, 4.8 at 108, .5 at 123, -.5 at 123, m = ROOF, t = .12); line(0, 122, 0, 129, LANDMARK, 1.0, GOLD)
    quay(2.5)
    return Near.LAMPS
}

private fun Brush.paris(): Near {
    skyline(left, right, 8.0, 17.0, .32)
    fun house(x: Double, w: Double) {
        val h = 17 + r.next() * 4
        box(x, 0, w, h, BUILDING, .8)
        var y = 3
        while (y < h - 3) { var i = 2; while (i < w - 2) { box(x + i, y, 1.7, 3, if (r.next() < .6) WINDOW else BUILDING, .4); i += 4 }; y += 5 }
        poly(x - .6 at h, x + w + .6 at h, x + w - 2.5 at h + 6, x + 2.5 at h + 6, m = ROOF, t = .9); box(x - .6, h - .4, w + 1.2, 1, ROOF, 0.0)
        for (q in doubleArrayOf(.25, .7)) box(x + w * q, h + 5, 2.4, 4, BUILDING, .55)
    }
    var x = left - 5
    while (x < right) { val w = 17 + r.next() * 9; if (abs(x + w / 2) > 38) house(x, w); x += w }
    lattice(listOf(0 at 31, 10 at 24.5, 24 at 16.5, 36 at 11.5, 48 at 8, 70 at 5, 108 at 2.3, 140 at .9),
        listOf(0 at 17.5, 10 at 14, 24 at 8.5, 36 at 4.6, 48 at 2.5, 56 at 0, 140 at 0), 140.0, GOLD) { a, _ -> if (a > 2) .68 else .92 }
    var a = .12
    while (a < 3.03) { for (q in 0..1) at(cos(a) * (17 - q), 4 + sin(a) * (17 - q), LANDMARK, if (q == 1) .5 else .85, GOLD); a += .012 }
    box(-18.5, 23.0, 37.0, 3.4, LANDMARK, GOLD) { _, y -> if (y > 25) 1.0 else .5 }
    box(-10.0, 46.5, 20.0, 3.0, LANDMARK, GOLD) { _, y -> if (y > 48) 1.0 else .5 }
    box(-3.6, 107, 7.2, 3.6, LANDMARK, .95, GOLD); line(0, 138, 0, 150, LANDMARK, 1.0, GOLD)
    x = left
    while (x < right) { if (abs(abs(x) - 24) > 8) tree(x, 1.0, 10 + r.next() * 5); x += 8 + r.next() * 3 }
    if (!simple) arches(if (roomy) 52.0 else 46.0, right + 30, 11.0, 29.0)
    quay(3.5, .3)
    return Near.LAMPS
}

private fun Brush.newYork(): Near {
    skyline(left, right, 14.0, 44.0, .28); skyline(if (small) -60.0 else 18.0, right, 26.0, 92.0, .42)
    val e = if (roomy) 128.0 else if (small) 52.0 else 104.0
    block(e - 9, 18.0, 64.0, .6); block(e - 6.5, 13.0, 90.0, .62); block(e - 4, 8.0, 104.0, .66)
    poly(e - 2.4 at 104, e + 2.4 at 104, e + .6 at 114, e - .6 at 114, m = BUILDING, t = .8); line(e, 113, e, 128, WIRE, 1.0)
    val w1 = if (roomy) 66.0 else if (small) 88.0 else 58.0
    poly(w1 - 9 at 0, w1 + 9 at 0, w1 + 5 at 112, w1 - 5 at 112, m = BUILDING) { x, y -> if (abs(x - w1) < 9 - y * .09 - .5 && x < w1 + (y - 56) * .08) .82 else .5 }
    var k = 0
    while (k < 60 * u * u) { val x = w1 - 5 + r.next() * 10; at(x, 6 + r.next() * 98, WINDOW, 1.0); k++ }
    line(w1, 112, w1, 132, WIRE, 1.0)
    if (roomy) {
        val c = 200.0
        block(c - 7, 14.0, 70.0, .55)
        for (i in 0 until 5) box(c - 6 + i * 1.2, 70 + i * 4, 12 - i * 2.4, 4.4, BUILDING, if (i % 2 == 1) .95 else .5)
        line(c, 90, c, 106, WIRE, 1.0)
    }
    quay()
    // Liberty Island, pedestal, robe, tablet, torch, crown
    for (i in -44..44) {
        var j = 0
        while (j < (6 * cos(i / 28.1) + 1.5) * u) { var z = 0; while (z < u) { at((i + z).toDouble(), j / u, Mat.SHORE, .2 + r.next() * .3); z++ }; j++ }
    }
    for (x in intArrayOf(-37, -31, 30, 36)) tree(x.toDouble(), 2.0, 10 + r.next() * 4)
    poly(-24 at 4, 24 at 4, 21 at 12, -21 at 12, m = LANDMARK) { x, _ -> if (x > 12) .5 else .82 }
    poly(-12 at 12, 12 at 12, 9 at 38, -9 at 38, m = LANDMARK) { x, y -> (if (x > 5) .55 else .95) - if ((y * u).toInt() % 6 == 0) .25 else 0.0 }
    box(-10.5, 36, 21, 2.6, LANDMARK, 1.0); box(-3.5, 19, 7, 10, ROOF, .1)
    poly(-9 at 38.6, 9.5 at 38.6, 8.4 at 60, 7 at 72, 4 at 78, -4.5 at 78, -7 at 70, -7.6 at 56, m = LANDMARK, n = GREEN) { x, y ->
        (if (x > 3) .5 else .86) - if (stripe(x * 1.1 - y * .08 + 50, .75)) .22 else 0.0
    }
    poly(3 at 76, 7.5 at 73, 12.4 at 62, 9 at 58, 4 at 63, m = LANDMARK, t = .62, n = GREEN)
    poly(7.4 at 58, 13.4 at 61, 11.8 at 73, 6.4 at 70, m = LANDMARK, t = 1.0, n = GREEN)
    poly(-6.8 at 69, -3.2 at 77, -8.6 at 95, -12.2 at 94, m = LANDMARK, n = GREEN) { x, _ -> if (x < -8) .95 else .7 }
    box(-13, 94, 5.4, 2, LANDMARK, 1.0, GREEN); box(-11.6, 96, 2.6, 3, LANDMARK, .7, GREEN); disc(-10.3, 101.4, 2.5, 3.6, LANDMARK, 1.1, GOLD)
    disc(0.0, 82.5, 4.0, 5.0, LANDMARK, GREEN) { x, _ -> if (x > .3) .55 else .98 }
    box(-2, 77, 4, 3, LANDMARK, .5, GREEN); box(-4.8, 85, 9.6, 1.8, LANDMARK, 1.0, GREEN)
    for (i in 0 until 7) { val q = .35 + i * .407; line(cos(q) * 3.6, 86 + sin(q) * 1.5, cos(q) * 9.4, 86 + sin(q) * 8.4, LANDMARK, .95, GREEN) }
    return Near.RAIL
}

internal val SIDES = doubleArrayOf(-1.0, 1.0)

/** The dark strip closest to the viewer. */
internal fun Brush.nearBank(near: Near) {
    val g = gy - (if (small) -2 else 4) * u
    val thin = if (near == Near.RAIL || near == Near.LAMPS || near == Near.TRACK || near == Near.WIRES || near == Near.JETTY || near == Near.FENCE) 1.0 else 0.0 // posts and railings show on dark water
    fun f(x: Number, y: Double) = map.put(x.toDouble(), y, BANK, thin)
    for (y in g.toInt() until h) for (x in 0 until w) map.put(x, y, BANK)
    if (small) return
    fun column(x: Double, height: Double) { var j = 0; while (j < height) { f(x, g - j); j++ } }
    fun lamp(x: Int, height: Int) {
        for (j in 0 until height) { f(x, g - j); if (j < 4) { f(x + 1, g - j); f(x - 1, g - j) } }
        for (i in -3..3) f(x + i, g - height)
        for (j in 1..6) for (i in -2..2) map.put((x + i).toDouble(), g - height - j, if (abs(i) == 2 || j == 6) BANK else WINDOW, 1.0)
        f(x, g - height - 7); f(x, g - height - 8)
    }
    if (near == Near.RAIL || near == Near.LAMPS || near == Near.GARDEN) for (x in 0 until w) {
        f(x, g - 13 * u); f(x, g - 13 * u + 1); f(x, g - 4 * u)
        if (x % 4 == 0) column(x.toDouble(), 12 * u)
        if (x % 44 < 3) column(x.toDouble(), 16 * u)
    }
    if (near == Near.LAMPS) for (q in if (wide) doubleArrayOf(.07, .32, .68, .93) else doubleArrayOf(.1, .88)) lamp(rnd(w * q), rnd(52 * u))
    if (near == Near.GARDEN || near == Near.PALMS) {
        for (x in 0 until w) { val e = abs(x.toDouble() / w - .5) * 2; column(x.toDouble(), (5 + 15 * e * e + 7 * noise.n1(x * .22) + r.next() * 3) * u) }
        val spots = if (wide) listOf(Triple(.05, 96, .12), Triple(.12, 70, -.1), Triple(.95, 88, -.16)) else listOf(Triple(.07, 92, .14), Triple(.19, 62, -.06), Triple(.95, 78, -.18))
        for ((q, height, lean) in spots) palm((w * q - cx) / u, (hy - g) / u - 2, height * if (near == Near.GARDEN) .8 else 1.0, BANK, lean)
    }
    if (near == Near.REEDS) for (x in 0 until w) {
        val q = abs(x.toDouble() / w - .5) * 2; val height = (4 + r.next() * r.next() * (9 + 18 * q) + 13 * q * q) * u
        var j = 0
        while (j < height) { f(if (r.next() < .02) x + j else x, g - j); j++ }
    }
    if (near == Near.WIRES) { // a line of poles along the shore, with birds
        val gap = if (wide) 118 else 104; val first = rnd(gap * (.2 + r.next() * .5)) - gap
        for (x0 in first until w + gap step gap) {
            column(x0.toDouble(), 62 * u); column(x0 + 1.0, 62 * u); for (i in -9..10) { f(x0 + i, g - 57 * u); f(x0 + i, g - 50 * u) }
            for ((off, y) in listOf(-8 to 58, 9 to 58, -8 to 51)) for (i in 0..gap) { val q = i / gap.toDouble() * 2 - 1; f(x0 + off + i, g - y * u + (1 - q * q) * 9 * u) }
            repeat(2 + (r.next() * 4).toInt()) { val i = 14 + (r.next() * (gap - 28)).toInt(); val q = i / gap.toDouble() * 2 - 1; val y = g - 58 * u + (1 - q * q) * 9 * u
                for ((a, b) in listOf(0 to 1, 1 to 1, 0 to 2, 1 to 2, 2 to 2, 1 to 3, 2 to 3, -1 to 1)) f(x0 - 8 + i + a, y - b) }
        }
    }
    if (near == Near.ROCKS) repeat(if (wide) 16 else 11) {
        val e = r.next(); val x = (if (r.next() < .5) e * e * .42 else 1 - e * e * .42) * w; val s = (7 + r.next() * 15) * u; val skew = r.next() - .5
        var i = -s; while (i <= s) { val q = i / s; column(x + i, (1 - abs(q + skew * (1 - q * q)).coerceAtMost(1.0).pow(2.4)) * s * .8 + noise.n1(i * .4 + x) * 2); i++ }
    }
    if (near == Near.JETTY) {
        val a = w * (.56 + r.next() * .1); val high = rnd(26 * u)
        for (x in a.toInt() until w) { f(x, g - 10 * u); f(x, g - 10 * u + 1); if ((x - a.toInt()) % 7 != 6) f(x, g - 10 * u + 2); if ((x - a.toInt()) % 24 < 3) { column(x.toDouble(), 10 * u); for (j in 0 until rnd(9 * u)) f(x, g - 10 * u - j) } }
        lamp(rnd(a + 26 * u), high + rnd(10 * u))
    }
    if (near == Near.FENCE) {
        for (x in 0 until w) { val rise = noise.n1(x * .012 + 5) * 8 * u; column(x.toDouble(), rise + noise.n1(x * .5) * 3 * u + r.next() * 2)
            f(x, g - rise - 9 * u); f(x, g - rise - 9 * u + 1); f(x, g - rise - 15 * u); if (x % 21 < 2) column(x.toDouble(), rise + 19 * u) }
    }
    if (near == Near.TRACK) {
        for (x in 0 until w) {
            f(x, g - 2 * u); if (x % 5 < 3) f(x, g - 1); f(x, g - 37 * u)
            if (x % 6 == 0) for (j in 0 until 3) f(x, g - 37 * u - j)
            f(x, g - 37 * u - 3 - rnd(2 * abs((x % 62 - 31) / 31.0)))
        }
        for (x in 12 until w step 62) { column(x.toDouble(), 46 * u); column(x + 1.0, 46 * u); for (i in 0 until 13) f(x + i, g - 41 * u) }
    }
}

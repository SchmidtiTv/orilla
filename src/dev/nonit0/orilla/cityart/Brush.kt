// Adapted from Skymere (https://github.com/biplov13b/Skymere), Copyright 2026 biplov13b, and changed for this app.
// Licensed under the Apache License, Version 2.0: see res/raw/skymere_license.txt.
package dev.nonit0.orilla.cityart

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

typealias Tone = (Double, Double) -> Double
typealias P2 = Pair<Double, Double>

internal infix fun Number.at(y: Number): P2 = toDouble() to y.toDouble()

/** Draws in landmark units: x runs from the landmark at [cx], y runs up from the waterline [hy], both times [u]. */
class Brush(val map: ArtMap, var hy: Int, val gy: Int, val u: Double, val cx: Double, val r: Rng, val noise: Noise, val simple: Boolean) {
    val w = map.w
    val h = map.h
    val small = h < 100
    val wide = w > h
    val roomy = wide && !small
    val left = -cx / u
    val right = (w - cx) / u

    fun at(x: Double, y: Double, m: Int, t: Double = .5, n: Double = 0.0) = map.put(rnd(cx + x * u), rnd(hy - 1 - y * u), m, t, n)

    fun poly(vararg p: P2, m: Int, n: Double = 0.0, t: Tone) {
        val qx = DoubleArray(p.size) { cx + p[it].first * u }
        val qy = DoubleArray(p.size) { hy - p[it].second * u }
        val end = qy.max()
        var y = floor(qy.min()).toInt()
        val xs = ArrayList<Double>()
        while (y < end) {
            xs.clear()
            val c = y + .5
            for (i in p.indices) {
                val b = (i + 1) % p.size
                if ((qy[i] <= c) != (qy[b] <= c)) xs += qx[i] + (c - qy[i]) / (qy[b] - qy[i]) * (qx[b] - qx[i])
            }
            xs.sort()
            for (i in 0 until xs.size - 1 step 2) {
                val s = rnd(xs[i])
                for (x in s until max(s + 1, rnd(xs[i + 1]))) map.put(x, y, m, t((x + .5 - cx) / u, (hy - y - .5) / u), n)
            }
            y++
        }
    }

    fun poly(vararg p: P2, m: Int, t: Double, n: Double = 0.0) = poly(*p, m = m, n = n) { _, _ -> t }
    fun box(x: Double, y: Double, w: Double, h: Double, m: Int, n: Double = 0.0, t: Tone) =
        poly(x at y, x + w at y, x + w at y + h, x at y + h, m = m, n = n, t = t)
    fun box(x: Number, y: Number, w: Number, h: Number, m: Int, t: Double, n: Double = 0.0) =
        box(x.toDouble(), y.toDouble(), w.toDouble(), h.toDouble(), m, n) { _, _ -> t }

    fun line(x0: Number, y0: Number, x1: Number, y1: Number, m: Int, t: Double, n: Double = 0.0, w: Int = 1) {
        val ax = x0.toDouble(); val ay = y0.toDouble(); val dx = x1.toDouble() - ax; val dy = y1.toDouble() - ay
        val k = ceil(max(abs(dx), abs(dy)) * u).toInt() + 1
        for (i in 0..k) for (j in 0 until w) map.put(rnd(cx + (ax + dx * i / k) * u) + j, rnd(hy - 1 - (ay + dy * i / k) * u), m, t, n)
    }

    fun disc(x: Double, y: Double, rx: Double, ry: Double, m: Int, n: Double = 0.0, half: Boolean = false, t: Tone) {
        var j = if (half) 0 else -ceil(ry * u).toInt()
        while (j <= ry * u) {
            var i = -ceil(rx * u).toInt()
            while (i <= rx * u) {
                val a = i / u / rx; val b = j / u / ry
                if (a * a + b * b <= 1.02) at(x + i / u, y + j / u, m, t(a, b), n)
                i++
            }
            j++
        }
    }
    fun disc(x: Number, y: Number, rx: Double, ry: Double, m: Int, t: Double, n: Double = 0.0, half: Boolean = false) =
        disc(x.toDouble(), y.toDouble(), rx, ry, m, n, half) { _, _ -> t }

    fun ring(x: Double, y: Double, rad: Double, m: Int, t: Double) {
        var a = 0.0
        while (a < 6.283) { at(x + cos(a) * rad, y + sin(a) * rad, m, t); a += .5 / (rad * u) }
    }

    /** Flats or offices: lit face, shaded side, some windows lit after dark. */
    fun block(x: Double, w: Double, height: Double, t: Double = .5, roof: Int = 0) {
        var h = height; var top = roof
        if (small && !simple) {
            val lim = 15 + max(0.0, (cx + x * u) / this.w - .49) * 620
            if (h > lim) { h = lim; top = 0 }
        }
        val side = w * .28
        box(x, 0.0, w, h, Mat.BUILDING) { a, _ -> if (a > x + w - side) t * .55 else t }
        box(x, h - 1, w, 1.2, Mat.ROOF, .9)
        val x0 = rnd(cx + x * u); val pw = rnd(w * u); val ph = rnd(h * u)
        for (j in 3 until ph - 2 step 3) for (i in 1 until pw - 1 step 2)
            if (r.next() < .62) map.put(x0 + i, hy - j, if (r.next() < .42) Mat.WINDOW else Mat.BUILDING, max(0.0, t - .26))
        if (top == 1) line(x + w / 2, h, x + w / 2, h + 7 + r.next() * 7, Mat.WIRE, 1.0)
        if (top == 2) box(x + w * .2, h, w * .5, 3 + r.next() * 3, Mat.BUILDING, t * .6)
    }

    fun skyline(a: Double, b: Double, lo: Double, hi: Double, t: Double, skip: ((Double) -> Boolean)? = null) {
        var x = a
        while (x < b) {
            val w = 6 + r.next() * 10; val e = r.next().pow(1.5)
            if (skip == null || !skip(x + w / 2)) {
                val tone = t * (.8 + r.next() * .35)
                block(x, w, lo + (hi - lo) * e, tone, if (e > .55) 1 else if (r.next() > .6) 2 else 0)
            }
            x += w * (.72 + r.next() * .4)
        }
    }

    fun tree(x: Double, y: Double, s: Double, m: Int = Mat.TREE, n: Double = 0.0, hi: Double = .62) {
        line(x, y, x, y + s * .6, Mat.SHORE, 0.0, 0.0, max(1, rnd(s * u * .09)))
        repeat(9) {
            val a = r.next() * 6.28; val d = r.next() * s * .42
            val q = s * (.2 + r.next() * .13)
            disc(x + cos(a) * d * 1.15, y + s * .72 + sin(a) * d * .6, q, q * .85, m, n) { i, j ->
                max(0.0, hi * (.55 - i * .3 + j * .45) + (r.next() - .5) * .35)
            }
        }
    }

    fun palm(x: Double, y: Double, h: Double, m: Int, lean: Double = .1) {
        var j = 0
        while (j < h * u) {
            val q = j / u / h; val px = rnd(cx + (x + lean * h * q * q) * u); val py = rnd(hy - 1 - (y + j / u) * u)
            map.put(px, py, m, .1)
            if (u > .6 && q < .5) map.put(px + 1, py, m, .1)
            j++
        }
        val tx = x + lean * h; val ty = y + h; val rad = h * .36 + 3
        for (a in doubleArrayOf(-.35, .1, .55, 1.05, 1.6, 2.1, 2.6, 3.05, 3.5)) {
            var i = 0
            while (i <= rad * u) {
                val q = i / u / rad; val px = tx + cos(a) * rad * q; val py = ty + sin(a) * rad * q * .75 - rad * .55 * q * q
                var k = 0
                while (k <= (1 - abs(q - .45)) * 3.2 * u) {
                    if ((i + k) % 3 != 0 || k < 2) map.put(rnd(cx + px * u), rnd(hy - 1 - py * u) + k, m, .12 + r.next() * .3)
                    k++
                }
                i++
            }
        }
    }

    /** A lattice tower: [outer] and [inner] list height to half-width. */
    fun lattice(outer: List<P2>, inner: List<P2>, top: Double, n: Double, t: Tone) {
        fun width(p: List<P2>, y: Double): Double {
            for (i in 1 until p.size) if (y <= p[i].first) {
                val a = p[i - 1]; val b = p[i]
                return a.second + (b.second - a.second) * (y - a.first) / (b.first - a.first)
            }
            return p.last().second
        }
        var j = 0
        while (j < top * u) {
            val y = j / u; val o = width(outer, y); val c = width(inner, y); val pw = o * u
            var i = -ceil(pw).toInt()
            while (i <= pw) {
                val x = abs(i / u)
                if (x <= o + .3 && x >= c) {
                    val q = (o - c).let { if (it == 0.0) 1.0 else it }; val v = (x - c) / q
                    val s = (y / max(3.2, q * .95)) % 1
                    val edge = (o - x) * u < 1.3 || (x - c) * u < 1.1 && c > .8
                    val brace = abs(v - s) * q * u < .8 || abs(v - 1 + s) * q * u < .8 || s * q * u < .7
                    if (edge || brace || pw < 3.2) at(i / u, y, Mat.LANDMARK, t(i / u, y) * (if (edge) 1.0 else .72), n)
                }
                i++
            }
            j++
        }
    }

    fun hills(base: Double, amp: Double, freq: Double, off: Double, m: Int, t: Double) {
        for (x in 0 until w) {
            val top = (base + amp * noise.f1(x / u * freq + off)) * u
            for (y in rnd(hy - top) until hy)
                map.put(x, y, m, t + (noise.n2(x / u * .3, y / u * .35) - .5) * .5, (noise.n2(x / u * .06, y / u * .07) - .5) * .5)
        }
    }

    fun quay(h: Double = 3.0, t: Double = .16) {
        for (x in 0 until w) { var y = 0; while (y < max(2.0, h * u)) { map.put(x, hy - 1 - y, Mat.SHORE, if (y > h * u - 1.5) .8 else t); y++ } }
    }

    fun arches(a: Double, b: Double, h: Double, span: Double, t: Double = .72) {
        var j = 0
        while (j <= h * u) {
            var i = floor(a * u).toInt()
            while (i <= b * u) {
                val x = i / u; val y = j / u; val s = (((x - a) / span) % 1) * 2 - 1
                if ((s / .84).pow(2) + (y / (h * .68)).pow(2) >= 1)
                    at(x, y, Mat.BUILDING, if (y > h - 1.4) t * 1.15 else if (y > h * .72) t * .55 else t * .8)
                i++
            }
            j++
        }
        var x = a
        while (x < b) { line(x, h, x, h + 4, Mat.WIRE, 1.0); x += span / 2 }
    }

    fun boat(q: Double, z: Double) = boatAt(rnd(w * q), rnd(hy + (gy - hy) * z))

    fun boatAt(bx: Int, by: Int) {
        for (i in -14..14) {
            val e = abs(i) / 14.0; val up = rnd(e * e * e * 4); val bot = 5 - rnd(e * e * 3)
            for (j in -up until bot) map.put(bx + i, by + j, Mat.BOAT, if (j == -up) 1.0 else if (j == -up + 1) .34 else 0.0)
        }
        for (j in 0 until 9) map.put(bx + 4 + j, by - 5 + j, Mat.BOAT, if (j > 6) .67 else 0.0)
    }
}

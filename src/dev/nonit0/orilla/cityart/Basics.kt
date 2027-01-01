// Adapted from Skymere (https://github.com/biplov13b/Skymere), Copyright 2026 biplov13b, and changed for this app.
// Licensed under the Apache License, Version 2.0: see res/raw/skymere_license.txt.
package dev.nonit0.orilla.cityart

import kotlin.math.floor

/** What the cities are drawn with. [ArtMap.put] turns these into the materials of our scene. */
object Mat {
    const val SKY = 0; const val MOUNTAIN = 1; const val FAR_HILL = 2; const val SHORE = 3; const val TREE = 4
    const val ROOF = 6; const val WINDOW = 7; const val WATER = 8; const val BANK = 9
    const val BOAT = 10; const val BUILDING = 12; const val LANDMARK = 13; const val WIRE = 14
}

/** Quiet colours for land, stronger by day than by night. */
const val LEAF = 6
const val SAND = 7

/** Landmark colours that hold in every weather. */
object Accent { const val RED = 1.0; const val PINK = .5; const val GOLD = -.5; const val GREEN = -1.0 }

/** Small seeded generator (mulberry32), so a place looks the same on every phone. */
class Rng(private var s: Int) {
    fun next(): Double {
        s += 0x6D2B79F5
        var t = (s xor (s ushr 15)) * (1 or s)
        t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
        return ((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL).toDouble() / 4294967296.0
    }
}

class Noise(r: Rng) {
    private val table = FloatArray(4096) { r.next().toFloat() }
    fun n1(x: Double): Double {
        val i = floor(x); val f = x - i; val s = f * f * (3 - 2 * f); val k = i.toLong().toInt()
        return table[k and 4095] * (1 - s) + table[(k + 1) and 4095] * s
    }
    fun f1(x: Double) = n1(x) * .5 + n1(x * 2.1 + 50) * .27 + n1(x * 4.4 + 90) * .15 + n1(x * 9 + 20) * .08
    fun n2(x: Double, y: Double): Double {
        val j = floor(y); val f = y - j; val s = f * f * (3 - 2 * f)
        return n1(x + j * 57.3) * (1 - s) + n1(x + (j + 1) * 57.3) * s
    }
}

/** Half always rounds up, so shapes keep one-cell symmetry on both sides of zero. */
internal fun rnd(v: Double): Int = floor(v + .5).toInt()

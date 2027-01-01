package dev.nonit0.orilla.cityart

import dev.nonit0.orilla.landscape.haze
import dev.nonit0.orilla.landscape.lightsOn
import dev.nonit0.orilla.landscape.snowing
import dev.nonit0.orilla.scene.Scene
import kotlin.math.min

/** What the brushes of Skymere paint on: it turns their materials into ours, in our light and weather. [n] is the frame. */
class ArtMap(private val s: Scene, private val n: Int) {
    val w = s.w
    val h = s.h
    val frozen = s.frozen
    /** Color of hills, trees and shore as they are drawn: 0 none, [LEAF] or [SAND]. */
    var tint = 0
    private val sky = s.backdrop()

    /** [t] is how bright it is, from 0 to 1, and [n] a slope or, on landmarks, an [Accent]. */
    fun put(x: Int, y: Int, m: Int, t: Double = .5, n: Double = 0.0) {
        if (x < 0 || y < 0 || x >= w || y >= h) return
        val v = t.coerceIn(0.0, 1.0).toFloat()
        val slope = n.toFloat()
        when (m) {
            Mat.SKY -> sky.restore(x, y)
            Mat.MOUNTAIN -> if (tint == 0 && v > .4f) cell(x, y, Scene.ROCK, 4.6f + slope) else hill(x, y, 1.3f + v * 3 + slope, .7f)
            Mat.FAR_HILL -> hill(x, y, 1f + v * 2.6f + slope, .8f)
            Mat.SHORE -> cell(x, y, land(Scene.BUILDING), .4f + v * 2.6f)
            Mat.TREE -> if (s.snowing && v > .3f) cell(x, y, Scene.ROCK, 3.9f + v) else cell(x, y, land(Scene.FOREST), .4f + v * 3.4f)
            Mat.ROOF -> cell(x, y, Scene.BUILDING, .3f + v * 2.2f)
            Mat.WINDOW -> if (s.lightsOn) cell(x, y, Scene.HOUSE, 4.7f, 1f) else cell(x, y, Scene.BUILDING, 1.1f)
            Mat.BANK -> cell(x, y, if (y < s.ground + 4) Scene.GROUND else Scene.SKY, 0f)
            Mat.BOAT -> cell(x, y, Scene.HOUSE, .4f + v * 4.2f)
            Mat.BUILDING -> cell(x, y, Scene.BUILDING, .8f + v * 3.6f)
            Mat.WIRE -> cell(x, y, Scene.BUILDING, 1f)
            // At night they are lit from below, and even dark steel stands out
            Mat.LANDMARK -> if (s.night) cell(x, y, stone(n), 1.5f + v * 3.3f, .88f) else cell(x, y, stone(n), .6f + v * 4f)
        }
    }

    fun put(x: Double, y: Double, m: Int, t: Double = .5, n: Double = 0.0) = put(x.toInt(), y.toInt(), m, t, n)

    private fun cell(x: Int, y: Int, m: Int, v: Float, light: Float = s.brightness) {
        s.material = m
        s.put(x, y, v.coerceIn(0f, 5f) * light)
    }

    private fun hill(x: Int, y: Int, v: Float, near: Float) {
        val white = s.snowing && Scene.hash(x, y) < .92f
        cell(x, y, if (white) Scene.ROCK else land(Scene.ROCK), Scene.mix(s.haze, if (white) v + 1.9f else v, near))
    }

    private fun land(other: Int) = if (tint == LEAF) Scene.FOREST else if (tint == SAND) Scene.SAND else other

    private fun stone(accent: Double) = when {
        accent > .8 -> Scene.RED_STONE
        accent > .2 -> Scene.PINK_STONE
        accent < -.8 -> Scene.GREEN_STONE
        accent < -.2 -> Scene.GOLD_STONE
        else -> Scene.BUILDING
    }

    /** Once the far shore is finished: the snow that has settled on it, and our own water, which reflects it. */
    fun water() {
        if (s.snowing) for (x in 0 until w) for (y in s.horizon downTo s.top + 1) {
            val own = s.materials[y * w + x].toInt()
            if (own == Scene.SKY || s.materials[(y - 1) * w + x].toInt() != Scene.SKY) continue
            // None on cables, and less on the landmarks, many of which are made of thin beams
            if (y < s.horizon && s.materials[(y + 1) * w + x].toInt() == Scene.SKY) continue
            if (Scene.hash(x, y) < if (own >= Scene.RED_STONE) .45f else .9f) cell(x, y, Scene.ROCK, 5f)
        }
        s.material = Scene.WATER
        s.water(n)
        if (!s.overcast) s.wake(n)
    }
}

/** Paints [city] in front of the sky. */
internal fun Scene.paintLandmark(city: City, n: Int) {
    // The tallest landmarks have about 150 units
    val unit = min(w / 272.0, (horizon - top - margin * .6) / 150) * if (hasBars) city.size else 1.0
    val x = if (narrow) .32 else if (w > h) city.wideX else city.tallX
    val random = Rng(city.seed)
    val noise = Noise(random)
    drawCity(city, Brush(ArtMap(this, n), horizon + 1, ground, unit, w * x, random, noise, false))
}

package dev.nonit0.orilla.landscape

import dev.nonit0.orilla.scene.Scene
import dev.nonit0.orilla.scene.Sprite
import java.lang.Math.round
import kotlin.math.floor
import kotlin.math.max

// Cars and people of the city

private val CAR = arrayOf(
    ".....CCCCCCC......",
    "....CvvvCvvvC.....",
    "...CvvvvCvvvvC....",
    "rCCCCCCCCCCCCCCCCl",
    "CCCCCCCCCCCCCCCCCC",
    "DDkkkDDDDDDDkkkDDD",
    "..kgk.......kgk...",
    "...k.........k....",
)
private val TAXI = arrayOf(
    ".......ll.........",
    ".....CCCCCCC......",
    "....CvvvCvvvC.....",
    "...CvvvvCvvvvC....",
    "rCCCCCCCCCCCCCCCCl",
    "CkCkCkCkCkCkCkCkCC",
    "DDkkkDDDDDDDkkkDDD",
    "..kgk.......kgk...",
    "...k.........k....",
)
private val BUS = arrayOf(
    ".CCCCCCCCCCCCCCCCCCCCCCCCCCC.",
    "CCCCCCCCCCCCCCCCCCCCCCCCCCCCC",
    "CvvvvCvvvvCvvvvCvvvvCvvvvCvvv",
    "CvvvvCvvvvCvvvvCvvvvCvvvvCvvv",
    "CvvvvCvvvvCvvvvCvvvvCvvvvCvvv",
    "CCCCCCCCCCCCCCCCCCCCCCCCCCCCC",
    "rCCCCCCCCCCCCCCCCCCCCCCCCCCCl",
    "DDDDDDDDDDDDDDDDDDDDDDDDDDDDD",
    "DDDkkkDDDDDDDDDDDDDDDDkkkDDDD",
    "...kgk................kgk....",
    "....k..................k.....",
)
private val DAY_CARS = arrayOf(intArrayOf(Scene.SUN, Scene.CAT), intArrayOf(Scene.RED, Scene.DARK_RED), intArrayOf(Scene.RAIN_BLUE, 2), intArrayOf(Scene.CLOUD, Scene.CLOUD2))
private val NIGHT_CARS = arrayOf(intArrayOf(Scene.CAT, Scene.CAT_DARK), intArrayOf(Scene.DARK_RED, 1), intArrayOf(3, 2), intArrayOf(Scene.CLOUD3, 2))

private fun car(s: Scene, i: Int, left: Boolean): Sprite {
    val q = (if (s.night) NIGHT_CARS else DAY_CARS)[i % 4]
    val rows = if (i % 4 == 0) TAXI else if (i % 7 == 5) BUS else CAR
    return sprite(left, "CDvkglr", intArrayOf(q[0], q[1], if (s.lightsOn) 5 else 1, 0, Scene.CLOUD3, if (s.lightsOn) 5 else Scene.CLOUD, Scene.RED), rows)
}

private val UMBRELLA = arrayOf("..RRRR..", ".RRRRRR.", "RRMRRMRR", "....p...")
private val BODY = arrayOf("...oo...", "...ss...", "..tttt..", "..tttt..", "..tttt..", "...tt...", "...pp...")
private val STRIDING = arrayOf("..p.p...", "..p..p..")
private val STANDING = arrayOf("...pp...", "...pp...")

private fun person(s: Scene, i: Int, striding: Boolean, left: Boolean): Sprite {
    val clothes = if (s.night) intArrayOf(Scene.DARK_RED, 3, Scene.CAT_DARK, Scene.CLOUD3)
        else intArrayOf(Scene.RED, Scene.RAIN_BLUE, Scene.SUN, Scene.LEAF, Scene.CLOUD)
    val hair = intArrayOf(0, Scene.CAT_DARK, 1, Scene.DARK_RED)
    val skin = intArrayOf(4, Scene.CAT, 4)
    val tones = intArrayOf(hair[i % 4], skin[i % 3], clothes[i * 3 % clothes.size], 0, Scene.RED, Scene.DARK_RED)
    val body = if (s.raining) UMBRELLA + BODY else BODY
    return sprite(left, "ostpRM", tones, body + (if (striding) STRIDING else STANDING))
}

internal fun traffic(s: Scene, t: Double, app: Boolean): List<Mover> {
    val r = ArrayList<Mover>()
    val a = s.streetTop
    val b = s.streetBottom
    val w = s.w
    // In the widget all the cars in a lane are the same, so the fourth frame links up with the first
    for (c in (if (b - a >= 14) 0 else 1) until 2) {
        val left = c == 0
        val y = (if (left) a + round((b - a) * .46f) else b - 1).toFloat()
        if (app) {
            val p = (w + 70 + c * 40).toFloat()
            val m = max(2, round(p / 62))
            for (i in 0 until m) {
                val x = wrap(p / m * (i + .3f * Scene.hash(i, 271 + c)) + (if (left) -1 else 1) * t * (if (left) 17 else 23), p) - 35
                r.add(Mover(car(s, i * 3 + c * 5 + (if (left) 1 else 0), left), x, y))
            }
        } else {
            var x = wrap((if (left) -t else t) * 60 + c * 21, 60f) - 60
            while (x < w) { r.add(Mover(car(s, if (left) 1 else 0, left), x, y)); x += 60 }
        }
    }
    // people on the near sidewalk
    val tall = s.ground - b
    val m = max(3, w / 24)
    for (i in 0 until m) {
        val left = i % 2 == 0
        val speed = 4 + 3 * Scene.hash(i, 281)
        val p = (w + 20).toFloat()
        val x0 = p / m * (i + .6f * Scene.hash(i, 282))
        val y = b + 3 + round((tall - 4) * Scene.hash(i, 283))
        val x = if (app) wrap(x0 + (if (left) -1 else 1) * t * speed, p) - 10 else x0 - 6 + round(t * 4).toInt() % 2
        r.add(Mover(person(s, i, floor(t * (if (app) 2.6 else 4.0) + i).toInt() % 2 == 0, left), x, y.toFloat()))
    }
    r.sortBy { it.y + it.sprite.h }
    return r
}

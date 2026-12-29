package dev.nonit0.orilla.scene

import java.lang.Math.round
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** All the small drawings of the app. No Android dependencies, like [Scene], so they can be viewed on a computer. */
object Drawings {
    // ---------- weather icons, 17x14 ----------
    fun weather(code: Int, night: Boolean): Sprite {
        val c = Sprite(17, 14)
        when (Scene.skyOf(code)) {
            Scene.CLEAR -> if (night) moon(c, 8f, 6.5f, 5.2f) else sun(c, 8, 7, 3.3f)
            Scene.CLOUDS -> {
                if (night) moon(c, 11f, 4.5f, 4.4f) else sun(c, 11, 5, 2.6f)
                cloud(c, 0, 6, Scene.CLOUD, Scene.CLOUD2)
            }
            Scene.OVERCAST -> { cloud(c, 4, 1, Scene.CLOUD2, Scene.CLOUD3); cloud(c, 1, 5, Scene.CLOUD, Scene.CLOUD2) }
            Scene.FOG -> for (i in 0 until 4) c.rect(if (i % 2 == 0) 2 else 4, 2 + i * 3, 11 - (if (i == 3) 3 else 0), 1, if (i % 2 == 0) 5 else 4)
            Scene.RAIN -> {
                cloud(c, 1, 0, Scene.CLOUD, Scene.CLOUD2)
                for (i in 0 until 4) c.line(4f + i * 3, 10f + i % 2, 3f + i * 3, 12f + i % 2, Scene.RAIN_BLUE)
            }
            Scene.SNOW -> {
                cloud(c, 1, 0, Scene.CLOUD, Scene.CLOUD2)
                for (i in 0 until 4) c.put(3 + i * 3, 11 + i % 2 * 2, 5)
                c.put(5, 13, 4).put(11, 13, 4).put(8, 11, 4)
            }
            else -> {
                cloud(c, 1, 0, Scene.CLOUD2, Scene.CLOUD3)
                c.rows(6, 7, false, "..66.", ".66..", "6666.", "..66.", ".66..", ".6...")
            }
        }
        return c
    }

    private fun sun(c: Sprite, x: Int, y: Int, r: Float) {
        c.disc(x.toFloat(), y.toFloat(), r, Scene.SUN)
        val d = round(r) + 2
        for (i in -1..1) for (j in -1..1) {
            if (i == 0 && j == 0) continue
            val q = if (i != 0 && j != 0) .72f else 1f
            c.line(x + i * d * q, y + j * d * q, x + i * (d + 1) * q, y + j * (d + 1) * q, Scene.CAT)
        }
    }

    private fun moon(c: Sprite, x: Float, y: Float, r: Float) {
        for (j in 0 until c.h) for (i in 0 until c.w) {
            val a = i - x
            val b = j - y
            val m = a - r * .5f
            val n = b + r * .35f
            if (a * a + b * b <= r * r && m * m + n * n > r * r * .72f) c.put(i, j, 5)
        }
    }

    private val CLOUD_ROWS = arrayOf(
        ".....LLL.....", "...LLLLLL....", "..LLLLLLLLL..", ".LLLLLLLLLLL.", "LLLLLLLLLLLLL", "LSLLSSLLLLSSL", "SSSSSSSSSSSSS", ".SSSSSSSSSSS.",
    )

    private fun cloud(c: Sprite, x: Int, y: Int, light: Int, shade: Int) {
        c.rows(x, y, false, *Array(CLOUD_ROWS.size) { CLOUD_ROWS[it].replace('L', '0' + light).replace('S', '0' + shade) })
    }

    // ---------- buttons and signs ----------
    fun play(v: Int): Sprite = Sprite(7, 9).rows(0, 0, false, *inTone(v, "1......", "111....", "11111..", "1111111", "1111111", "11111..", "111....", "1......"))
    fun pause(v: Int): Sprite = Sprite(7, 9).rect(0, 0, 2, 8, v).rect(5, 0, 2, 8, v)
    fun pin(v: Int): Sprite = Sprite(7, 9).rows(0, 0, false, *inTone(v, ".11111.", "1111111", "11...11", "11...11", "1111111", ".11111.", "..111..", "...1..."))
    fun grip(v: Int): Sprite = Sprite(9, 7).rect(0, 0, 9, 1, v).rect(0, 3, 9, 1, v).rect(0, 6, 9, 1, v)
    fun drop(v: Int): Sprite = Sprite(5, 7).rows(0, 0, false, *inTone(v, "..1..", "..1..", ".111.", "11111", "11111", ".111."))

    private fun inTone(v: Int, vararg f: String): Array<String> = Array(f.size) { f[it].replace('1', '0' + v) }

    // ---------- the cat on the shore, 34x34 ----------
    const val NONE = 0
    const val SCARF = 1
    const val UMBRELLA = 2
    const val SUNGLASSES = 3
    const val HAT = 4

    /** Half of the cat; the other half is its mirror image. */
    private val HALF_CAT = arrayOf(
        "..0.......", ".080......", ".0880.....", ".089800000", ".088888899",
        "0888888889", "0888808888", "0888808888", "088888888;", "0888885555",
        ".088885555", "..00888888", "...0888888", "..08888855", "..08888555",
        "..08888555", ".088888555", ".088888555", ".085580555", "..00000000",
    )

    fun cat(item: Int, sleeping: Boolean, n: Int): Sprite {
        val c = Sprite(34, 34)
        val x = 5
        val y = 13
        // tail, moving slowly
        val q = if (n % 4 < 2) 0 else 1
        c.rows(x + 18, y + 7 + q, false, "...00.", "..0880", "..0890", "..0880", ".0890.", "0880..", "880...", "90....")
        c.rect(x + 18, y + 15 + q, 2, 3 - q, Scene.CAT)
        c.rows(x, y, false, *HALF_CAT).rows(x + 10, y, true, *HALF_CAT)
        if (sleeping || n == 3) {   // eyes closed
            c.put(x + 5, y + 6, Scene.CAT).put(x + 14, y + 6, Scene.CAT).rect(x + 4, y + 7, 3, 1, 0).rect(x + 13, y + 7, 3, 1, 0)
        }
        if (item == SCARF || item == HAT) {
            c.rect(x + 3, y + 11, 14, 3, Scene.RED).rect(x + 12, y + 13, 3, 6, Scene.RED)
            for (i in 0 until 5) c.rect(x + 4 + i * 3, y + 11, 1, 3, Scene.DARK_RED)
            c.rect(x + 12, y + 15, 3, 1, Scene.DARK_RED).rect(x + 12, y + 17, 3, 1, Scene.DARK_RED)
        }
        if (item == HAT) {
            c.disc(x + 9.5f, y - 3f, 1.8f, 5)
            for (j in 0 until 5) c.rect(x + 6 - min(3, j), y - 2 + j, 8 + 2 * min(3, j), 1, Scene.RED)
            c.rect(x + 2, y + 3, 16, 2, Scene.DARK_RED)
            for (i in 0 until 8) c.put(x + 2 + i * 2, y + 4, 4)
        }
        if (item == SUNGLASSES) {
            c.rect(x + 2, y + 6, 16, 1, 0).rect(x + 3, y + 6, 5, 3, 0).rect(x + 12, y + 6, 5, 3, 0).put(x + 4, y + 7, 5).put(x + 13, y + 7, 5)
        }
        if (item == UMBRELLA) {
            for (i in -14..14) {
                val tall = round(sqrt((196 - i * i).toFloat()) * .72f)
                for (j in 0 until tall) c.put(x + 11 + i, 11 - j, if ((i + 14) / 6 % 2 == 0) Scene.RED else Scene.DARK_RED)
                if ((i + 14) % 6 == 0) c.put(x + 11 + i, 11, -1)
            }
            c.rect(x + 11, 0, 1, 2, 5)
            c.rect(x + 20, 12, 1, 18, 5).put(x + 19, 30, 5).put(x + 18, 29, 5)
            return c
        }
        // Without an umbrella the gap at the top is not needed
        val cut = if (item == HAT) 8 else 12
        return Sprite(34, 34 - cut).paste(c, 0, -cut)
    }

    // ---------- sun and moon ----------
    /** Path of the sun: it rises and sets at fractions [a] and [b] of the day; [f] is the selected time. */
    fun sunPath(w: Int, a: Float, b: Float, f: Float): Sprite {
        val h = 40
        val hor = 29
        val c = Sprite(w, h)
        for (x in 0 until w) {     // hills and water
            val m = round(3 + 6 * Scene.fbm(x / w.toFloat() * 7, 5f))
            c.rect(x, hor - m, 1, m, 1)
            if (Scene.hash(x, 7) > .5f) c.put(x, hor - m - 1, 1)
        }
        c.rect(0, hor, w, 1, 2)
        for (x in 0 until w step 2) c.put(x, sunY(x / w.toFloat(), a, b, hor), if (x / w.toFloat() <= f) Scene.SUN else 3)
        for (y in hor + 2 until h step 2) for (x in 0 until w) if (Scene.noise(x / 6f, y * 3f) > .55f) c.put(x, y, 1)
        val sx = round(f * w)
        val sy = sunY(f, a, b, hor)
        val day = f >= a && f <= b
        c.disc(sx.toFloat(), sy.toFloat(), 5.4f, 0).disc(sx.toFloat(), sy.toFloat(), 4.3f, if (day) Scene.SUN else 3)
        if (day) for (y in hor + 1 until h) {
            val m = 2 + round(Scene.hash(y, 3) * 4)
            if (y % 3 != 0) c.rect(sx - m, y, 2 * m, 1, Scene.CAT)
        }
        return c
    }

    private fun sunY(q: Float, a: Float, b: Float, hor: Int): Int {
        if (b <= a) return hor - 12
        val middle = (a + b) / 2
        val semi = cos(PI * (b - a)).toFloat()
        // cosine of the hour angle minus that of the horizon: positive in the daytime
        val v = cos((q - middle) * 2 * PI).toFloat() - semi
        return round(hor - (if (v > 0) v / (1 - semi) * 23 else v / (1 + semi) * 7))
    }

    fun moon(phase: Float): Sprite = Sprite(27, 27).also { moon(it, 13, 13, 13, phase) }

    private fun moon(c: Sprite, cx: Int, cy: Int, r: Int, phase: Float) {
        val new = phase < .034f || phase > .966f
        for (y in -r..r) for (x in -r..r) {
            if (x * x + y * y > r * r + r * .5f) continue
            val edge = sqrt(max(0, r * r - y * y).toDouble()) * cos(phase * 2 * PI)
            val lit = !new && (abs(phase - .5f) < .034f || (if (phase < .5f) x >= edge else x <= -edge))
            val crater = Scene.craters(x, y, r / 11f)
            c.put(x + cx, y + cy, if (lit) (if (crater) 4 else 5) else if (crater) 1 else 2)
        }
    }

    // ---------- gauges, 26 tall ----------
    private const val GAUGE_W = 46
    private const val GAUGE_H = 26

    /** Staircase of [n] steps with the first [lit] switched on. */
    fun steps(n: Int, lit: Int): Sprite {
        val c = Sprite(GAUGE_W, GAUGE_H)
        val width = (GAUGE_W + 1) / n
        for (i in 0 until n) {
            val height = 5 + i * 18 / max(1, n - 1)
            c.rect(i * width, GAUGE_H - 1 - height, width - 1, height, if (i < lit) levelTone(i / max(1, n - 1).toFloat()) else 2)
        }
        return c
    }

    /** From green to red depending on how high the step is. */
    private fun levelTone(f: Float): Int = if (f < .25f) Scene.LEAF else if (f < .5f) Scene.SUN else if (f < .75f) Scene.CAT else Scene.RED

    fun jar(level: Float, n: Int): Sprite {
        val c = Sprite(GAUGE_W, GAUGE_H)
        val width = 24
        val surface = round(GAUGE_H - 3 - 17 * max(0f, min(1f, level)))
        c.rect(3, 0, width - 6, 3, 3)
        c.rect(1, 4, width - 2, GAUGE_H - 5, 4).rect(0, 6, width, GAUGE_H - 9, 4).rect(1, 5, width - 2, GAUGE_H - 7, 0)
        for (i in 1 until width - 1) {
            val o = surface + (i + n) / 3 % 2
            for (y in o until GAUGE_H - 2) c.put(i, y, if (y == o) 5 else Scene.RAIN_BLUE)
        }
        c.rect(3, 8, 1, 6, 5)
        return c
    }

    /** Compass rose; [toward] is the direction the wind blows to, in degrees. */
    fun compass(toward: Float): Sprite {
        val c = Sprite(GAUGE_W, GAUGE_H)
        val cx = 12.5f
        val cy = 12.5f
        for (i in 0 until 80) {
            val z = i * PI / 40
            c.put(round(cx + cos(z) * 12).toInt(), round(cy + sin(z) * 12).toInt(), 3)
        }
        for (i in 0 until 4) c.put(round(cx + (i - 1) % 2 * 9.6f), round(cy + (i - 2) % 2 * 9.6f), 4)
        val z = Math.toRadians(toward.toDouble())
        val dx = sin(z).toFloat()
        val dy = -cos(z).toFloat()
        for (y in 0 until 26) for (x in 0 until 26) {
            val a = (x - cx) * dx + (y - cy) * dy
            val b = abs((x - cx) * dy - (y - cy) * dx)
            if (a >= 1 && a <= 9 && b <= (9 - a) * .62f) c.put(x, y, Scene.RED)
            else if (a >= -8 && a < 1 && b <= 1.05f) c.put(x, y, 4)
        }
        return c
    }

    /** Needle barometer, [level] from 0 to 1. */
    fun barometer(level: Float): Sprite {
        val c = Sprite(GAUGE_W, GAUGE_H)
        val cx = 21f
        val cy = 23f
        val f = max(0f, min(1f, level))
        for (i in 0..90) {
            val z = PI + i * PI / 90
            for (r in 18..20) c.put(round(cx + cos(z) * r).toInt(), round(cy + sin(z) * r).toInt(), if (i / 90f <= f) 5 else 2)
        }
        val z = PI + f * PI
        return c.line(cx, cy, cx + cos(z).toFloat() * 14, cy + sin(z).toFloat() * 14, 4).disc(cx, cy, 2.3f, 4)
    }

    /** Three mountain ranges: those farther away than you can see fade out. */
    fun ridges(km: Double): Sprite {
        val c = Sprite(GAUGE_W, GAUGE_H)
        val away = intArrayOf(20, 8, 2)
        val tone = intArrayOf(3, 4, Scene.LEAF)
        for (k in 0 until 3) for (x in 0 until GAUGE_W) {
            val a = round(4 + (2 - k) * 6 + 9 * Scene.fbm(x / (9f + k * 3), 11f + k * 9))
            for (y in GAUGE_H - 1 - a until GAUGE_H) c.put(x, y, if (km >= away[k]) tone[k] else if ((x + y) % 3 == 0) 2 else -1)
        }
        return c
    }

    /** Rain gauge that fills up to 10 mm or, if there is no amount, with the [chance] in percent. Drops fall next to it when rain is expected. */
    fun rainGauge(mm: Double, chance: Double, n: Int): Sprite {
        val c = Sprite(GAUGE_W, GAUGE_H)
        val x = 6
        val width = 16
        val level = (if (mm > 0) mm / 10 else chance / 160).coerceIn(0.0, 1.0).toFloat()
        val surface = round(GAUGE_H - 3 - 15 * level)
        c.rect(x - 1, 5, width + 2, 1, 4).rect(x, 6, width, GAUGE_H - 7, 4).rect(x + 1, 6, width - 2, GAUGE_H - 8, 0)
        for (i in 1 until 4) c.rect(x + width - 4, GAUGE_H - 3 - i * 4, 3, 1, 3)
        if (level > .02f) for (i in x + 1 until x + width - 1) {
            val o = surface + (i + n) / 3 % 2
            for (y in o until GAUGE_H - 2) c.put(i, y, if (y == o) 5 else Scene.RAIN_BLUE)
        }
        if (chance >= 20 || mm > 0) for (k in 0 until 3) c.rect(28 + k * 5, 3 + (n * 4 + k * 7) % 18, 1, 3, if (k == 1) 5 else Scene.RAIN_BLUE)
        return c
    }

    /** Sun up to 33 % of clouds, half covered up to 66 % and only clouds from there. At night, instead of the sun, the moon with its [phase]. */
    fun cloudiness(percent: Double, phase: Float?): Sprite {
        val c = Sprite(GAUGE_W, GAUGE_H)
        val p = round(percent)
        when {
            p <= 33 -> if (phase == null) sun(c, GAUGE_W / 2, GAUGE_H / 2, 5f) else moon(c, GAUGE_W / 2, GAUGE_H / 2, 9, phase)
            p <= 66 -> {
                if (phase == null) sun(c, 16, 9, 4f) else moon(c, 15, 9, 8, phase)
                cloud(c, 18, 11, Scene.CLOUD, Scene.CLOUD2)
            }
            else -> {
                cloud(c, 6, 5, Scene.CLOUD2, Scene.CLOUD3)
                cloud(c, 24, 4, Scene.CLOUD2, Scene.CLOUD3)
                cloud(c, 15, 11, Scene.CLOUD, Scene.CLOUD2)
            }
        }
        return c
    }

    /** Temperature span of a day within the range of the week. */
    fun range(w: Int, a: Float, b: Float, point: Float): Sprite {
        val c = Sprite(w, 4)
        c.rect(0, 1, w, 2, 2)
        for (x in round(a * (w - 3)) until round(b * (w - 3)) + 3) c.rect(x, 0, 1, 4, if (x < w * .34f) Scene.RAIN_BLUE else if (x < w * .67f) Scene.SUN else Scene.CAT)
        if (point >= 0) c.rect(round(point * (w - 3)), 0, 3, 4, 5)
        return c
    }

    /** One dot per place, the one being viewed lighter and bigger. With [plus], a "+" goes at the end. */
    fun dots(n: Int, which: Int, plus: Boolean): Sprite {
        val c = Sprite(n * 7 + (if (plus) 8 else 0), 7)
        for (i in 0 until n) {
            val x = i * 7 + 1
            if (i == which) c.rect(x, 1, 5, 5, 0).rect(x + 1, 0, 3, 7, 0).rect(x - 1, 2, 7, 3, 0).rect(x, 2, 5, 3, 5).rect(x + 1, 1, 3, 5, 5)
            else c.rect(x, 1, 5, 5, 0).rect(x + 1, 2, 3, 3, 4)
        }
        if (plus) {
            val x = n * 7 + 1
            val v = if (which == n) 5 else 4
            c.rect(x + 1, 0, 5, 7, 0).rect(x, 1, 7, 5, 0).rect(x + 3, 1, 1, 5, v).rect(x + 1, 3, 5, 1, v)
            if (which == n) c.rect(x + 2, 1, 3, 5, v).rect(x + 1, 2, 5, 3, v).put(x + 2, 1, 0).put(x + 4, 1, 0).put(x + 2, 5, 0).put(x + 4, 5, 0)
        }
        return c
    }

    /** Placeholders for the hours and the days, for the screen that adds a place. */
    fun placeholders(w: Int): Sprite {
        val c = Sprite(w, 92)
        val n = max(1, (w + 3) / 24)
        var x = 0
        for (i in 0 until n) {
            val end = round((i + 1) * (w + 3) / n.toFloat()) - 3
            board(c, x, 0, end - x, 36, Scene.PANEL)
            x = end + 3
        }
        for (i in 0 until 3) board(c, 0, 44 + i * 16, w, 14, Scene.PANEL)
        return c
    }

    private fun board(c: Sprite, x: Int, y: Int, width: Int, height: Int, v: Int) {
        c.rect(x + 1, y, width - 2, height, v).rect(x, y + 1, width, height - 2, v)
    }
}

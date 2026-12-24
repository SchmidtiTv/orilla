package dev.nonit0.orilla.scene

import java.lang.Math.round
import kotlin.math.abs
import kotlin.math.max

/** Small pixel grid: each cell holds a palette tone (0-5) or -1 when transparent. */
class Sprite(@JvmField val w: Int, @JvmField val h: Int) {
    @JvmField val t = IntArray(w * h) { -1 }

    fun put(x: Int, y: Int, v: Int): Sprite {
        if (x >= 0 && y >= 0 && x < w && y < h) t[y * w + x] = v
        return this
    }

    fun read(x: Int, y: Int): Int = if (x >= 0 && y >= 0 && x < w && y < h) t[y * w + x] else -1

    fun rect(x: Int, y: Int, width: Int, height: Int, v: Int): Sprite {
        for (j in y until y + height) for (i in x until x + width) put(i, j, v)
        return this
    }

    fun disc(cx: Float, cy: Float, r: Float, v: Int): Sprite {
        for (y in 0 until h) for (x in 0 until w)
            if ((x - cx) * (x - cx) + (y - cy) * (y - cy) <= r * r) put(x, y, v)
        return this
    }

    fun line(x0: Float, y0: Float, x1: Float, y1: Float, v: Int): Sprite {
        val n = max(1, round(max(abs(x1 - x0), abs(y1 - y0))))
        for (i in 0..n) put(round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n), v)
        return this
    }

    fun paste(o: Sprite, x: Int, y: Int): Sprite {
        for (j in 0 until o.h) for (i in 0 until o.w) if (o.t[j * o.w + i] >= 0) put(x + i, y + j, o.t[j * o.w + i])
        return this
    }

    /** Draws rows of text; each character is a tone (0-5) and a dot is transparent. */
    fun rows(x: Int, y: Int, mirror: Boolean, vararg f: String): Sprite {
        for (j in f.indices) for (i in f[j].indices) {
            val c = f[j][i]
            if (c != '.') put(x + (if (mirror) f[j].length - 1 - i else i), y + j, c - '0')
        }
        return this
    }
}

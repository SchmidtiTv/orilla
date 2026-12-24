package dev.nonit0.orilla.weather

import dev.nonit0.orilla.Language
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.tan

/** Approximate position of the moon (off by a few minutes): phase, rise and set. */
object Astronomy {
    private fun days(ms: Long): Double = ms / 86400000.0 - 10957.5
    private fun sin(deg: Double): Double = kotlin.math.sin(Math.toRadians(deg))
    private fun cos(deg: Double): Double = kotlin.math.cos(Math.toRadians(deg))

    private fun moonLongitude(d: Double): Double =
        218.316 + 13.176396 * d + 6.289 * sin(134.963 + 13.064993 * d) +
            1.274 * sin(2 * (218.316 + 13.176396 * d - sunLongitude(d)) - 134.963 - 13.064993 * d) +
            .658 * sin(2 * (218.316 + 13.176396 * d - sunLongitude(d)))

    private fun sunLongitude(d: Double): Double {
        val m = 357.5291 + .98560028 * d
        return m + 1.9148 * sin(m) + .02 * sin(2 * m) + 282.9372
    }

    /** 0 new, 0.25 first quarter, 0.5 full, 0.75 last quarter. */
    @JvmStatic
    fun phase(ms: Long): Float {
        val d = days(ms)
        val f = (moonLongitude(d) - sunLongitude(d)) / 360
        return (f - floor(f)).toFloat()
    }

    @JvmStatic
    fun moonAltitude(ms: Long, lat: Double, lon: Double): Double {
        val d = days(ms)
        val l = moonLongitude(d)
        val b = 5.128 * sin(93.272 + 13.22935 * d)
        val e = 23.4397
        val ra = Math.toDegrees(atan2(sin(l) * cos(e) - tan(Math.toRadians(b)) * sin(e), cos(l)))
        val dec = Math.toDegrees(asin(sin(b) * cos(e) + cos(b) * sin(e) * sin(l)))
        val h = 280.16 + 360.9856235 * d + lon - ra
        return Math.toDegrees(asin(sin(lat) * sin(dec) + cos(lat) * cos(dec) * cos(h)))
    }

    /** {rise, set} between two instants; 0 if there is none that day. */
    @JvmStatic
    fun moon(from: Long, to: Long, lat: Double, lon: Double): LongArray {
        val r = LongArray(2)
        val step = 300_000L
        var before = moonAltitude(from, lat, lon) - .13
        for (t in from + step..to step step) {
            val a = moonAltitude(t, lat, lon) - .13
            val i = if (before < 0 && a >= 0) 0 else if (before >= 0 && a < 0) 1 else -1
            if (i >= 0 && r[i] == 0L) r[i] = t - step + (step * before / (before - a)).toLong()
            before = a
        }
        return r
    }

    @JvmStatic
    fun name(f: Float): String {
        val n = arrayOf(
            Language.t("Luna nueva", "New moon"), Language.t("Luna creciente", "Waxing crescent"),
            Language.t("Cuarto creciente", "First quarter"), Language.t("Gibosa creciente", "Waxing gibbous"),
            Language.t("Luna llena", "Full moon"), Language.t("Gibosa menguante", "Waning gibbous"),
            Language.t("Cuarto menguante", "Last quarter"), Language.t("Luna menguante", "Waning crescent"),
        )
        // The four main phases last a day and a half on each side
        for (i in 0..4) if (abs(f - i / 4f) < .034f) return n[i % 4 * 2]
        return n[(f * 4).toInt() % 4 * 2 + 1]
    }
}

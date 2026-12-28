package dev.nonit0.orilla.weather

import android.content.res.Resources
import dev.nonit0.orilla.R
import dev.nonit0.orilla.scene.Drawings
import dev.nonit0.orilla.scene.Scene
import dev.nonit0.orilla.scene.Sprite
import kotlin.math.abs
import kotlin.math.max

/** The worst that is coming in the next 12 hours, with its drawing. */
class Alert(val text: String, val sprite: Sprite) {
    companion object {
        /** Null if there is nothing to warn about. The worst comes before the soonest; what is already happening can be seen in the landscape. */
        fun next(r: Resources, o: Weather.Forecast, now: Long): Alert? {
            val today = o.day(now)
            if (today < 0) return null
            val h = o.hour(now)
            val current = o.slot(today, h)
            val sky = Scene.skyOf(o.value("weather_code", current).toInt())
            var gusts: Alert? = null
            var snow: Alert? = null
            var rain: Alert? = null
            for (k in h + 1..h + 12) {
                val d = today + k / 24
                if (!o.isValid(d)) break
                val i = o.slot(d, k % 24)
                val code = o.value("weather_code", i).toInt()
                val then = Scene.skyOf(code)
                val night = o.night(o.instant(d, k % 24 * 60))
                val time = Weather.clock(k % 24)
                val gust = o.value("wind_gusts_10m", i)
                if (then == Scene.STORM && sky != Scene.STORM) return Alert(r.getString(R.string.alert_storm, time), Drawings.weather(code, night))
                if (gusts == null && gust >= 60 && !(o.value("wind_gusts_10m", current) >= 50))
                    gusts = Alert(r.getString(R.string.alert_gusts, Weather.wind(r, gust), time), Drawings.compass(o.value("wind_direction_10m", i).toFloat() + 180))
                if (snow == null && then == Scene.SNOW && sky != Scene.SNOW) snow = Alert(r.getString(R.string.alert_snow, time), Drawings.weather(code, night))
                val wet = then == Scene.RAIN && !(o.value("precipitation_probability", i) < 30) || o.value("precipitation", i) >= .5
                if (rain == null && wet && sky < Scene.RAIN) rain = Alert(r.getString(R.string.alert_rain, time), Drawings.weather(max(code, 61), night))
            }
            return gusts ?: snow ?: rain ?: air(r, o.air("european_aqi", now))
        }

        /** European index: from 60 on it is poor. */
        private fun air(r: Resources, aqi: Double): Alert? =
            if (aqi > 60) Alert(r.getString(R.string.alert_air), Drawings.steps(6, if (aqi <= 80) 4 else if (aqi <= 100) 5 else 6)) else null
    }
}

/** What the cat says: what to wear at that hour and the best time of the day to go out. */
class Advice {
    var item = Drawings.NONE
    var asleep = false
    var title = ""
    var detail = ""

    private fun wear(title: String, item: Int = Drawings.NONE) {
        this.title = title
        this.item = item
    }

    companion object {
        fun forHour(r: Resources, o: Weather.Forecast, day: Int, h: Int, night: Boolean, now: Long): Advice {
            val c = Advice()
            val i = o.slot(day, h)
            val sky = Scene.skyOf(o.value("weather_code", i).toInt())
            var feels = o.value("apparent_temperature", i)
            val rain = o.value("precipitation_probability", i)
            val gust = o.value("wind_gusts_10m", i)
            val uv = o.value("uv_index", i)
            if (feels.isNaN()) feels = o.value("temperature_2m", i)
            val shades = if (night) Drawings.NONE else Drawings.SUNGLASSES
            when {
                sky == Scene.STORM -> c.wear(r.getString(R.string.wear_storm), Drawings.UMBRELLA)
                sky == Scene.SNOW -> c.wear(r.getString(R.string.wear_snow), Drawings.HAT)
                sky == Scene.RAIN || rain >= 50 -> c.wear(r.getString(R.string.wear_rain), Drawings.UMBRELLA)
                gust >= 60 -> c.wear(r.getString(R.string.wear_wind), Drawings.HAT)
                feels < 4 -> c.wear(r.getString(R.string.wear_freezing), Drawings.HAT)
                feels < 11 -> c.wear(r.getString(R.string.wear_cold), Drawings.SCARF)
                feels < 17 -> c.wear(r.getString(R.string.wear_cool))
                feels < 23 -> c.wear(r.getString(R.string.wear_mild))
                feels < 31 -> c.wear(r.getString(R.string.wear_warm), shades)
                else -> c.wear(r.getString(R.string.wear_hot), shades)
            }
            if (uv >= 6 && c.item != Drawings.UMBRELLA) c.wear(r.getString(R.string.wear_sunscreen, c.title), Drawings.SUNGLASSES)
            c.asleep = night && (h < 7 || h >= 23)
            c.detail = listOf(r.getString(R.string.feels_like, "${Weather.degrees(feels)}°"), bestTimeOut(r, o, day, now)).filter { it.isNotEmpty() }.joinToString(" ")
            return c
        }

        /** The three daylight hours in a row with the best temperature, least rain and least wind. */
        private fun bestTimeOut(r: Resources, o: Weather.Forecast, day: Int, now: Long): String {
            val today = o.day(now)
            if (day < today) return ""
            var from = o.hour(o.sunrise(day)) + 1
            var to = o.hour(o.sunset(day) + 30 * Weather.MINUTE) - 1
            var best = -1
            if (o.sunset(day) <= o.sunrise(day)) { from = 9; to = 20 }
            if (day == today) from = max(from, o.hour(now))
            var score = -1e9
            var dry = false
            for (h in from..to - 2) {
                var n = 0.0
                var s = true
                for (k in h until h + 3) {
                    val i = o.slot(day, k)
                    val t = o.value("apparent_temperature", i)
                    val p = o.value("precipitation_probability", i)
                    val gust = o.value("wind_gusts_10m", i)
                    if (t.isNaN()) return ""
                    val wet = o.value("weather_code", i) >= 51
                    n -= abs(t - 21) + (if (wet) 25 else 0) + (if (p > 0) p * .3 else 0.0) + (if (gust > 30) (gust - 30) * .4 else 0.0)
                    if (wet || p >= 50) s = false
                }
                if (n > score) { score = n; best = h; dry = s }
            }
            if (best < 0) return if (day == today) r.getString(R.string.little_daylight) else ""
            return r.getString(if (dry) R.string.go_out else R.string.go_out_wet, Weather.clock(best), Weather.clock(best + 3))
        }
    }
}

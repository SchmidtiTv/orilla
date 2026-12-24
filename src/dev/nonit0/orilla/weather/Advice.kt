package dev.nonit0.orilla.weather

import dev.nonit0.orilla.Language
import dev.nonit0.orilla.scene.Drawings
import dev.nonit0.orilla.scene.Scene
import kotlin.math.abs
import kotlin.math.max

/** What the cat says: what to wear at that hour and the best time of the day to go out. */
class Advice {
    @JvmField var item = Drawings.NONE
    @JvmField var asleep = false
    @JvmField var title = ""
    @JvmField var detail = ""

    private fun wear(title: String, item: Int = Drawings.NONE) {
        this.title = title
        this.item = item
    }

    companion object {
        @JvmStatic
        fun forHour(o: Weather.Forecast, day: Int, h: Int, night: Boolean, now: Long): Advice {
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
                sky == Scene.STORM -> c.wear(Language.t("Mejor a cubierto", "Better stay in"), Drawings.UMBRELLA)
                sky == Scene.SNOW -> c.wear(Language.t("Botas y guantes", "Boots and gloves"), Drawings.HAT)
                sky == Scene.RAIN || rain >= 50 -> c.wear(Language.t("Coge el paraguas", "Take an umbrella"), Drawings.UMBRELLA)
                gust >= 60 -> c.wear(Language.t("Sujeta bien el gorro", "Hold on to your hat"), Drawings.HAT)
                feels < 4 -> c.wear(Language.t("Abrigo, gorro y bufanda", "Coat, hat and scarf"), Drawings.HAT)
                feels < 11 -> c.wear(Language.t("Abrigo y bufanda", "Coat and scarf"), Drawings.SCARF)
                feels < 17 -> c.wear(Language.t("Con chaqueta vas bien", "A jacket will do"))
                feels < 23 -> c.wear(Language.t("Manga larga y poco más", "Long sleeves are enough"))
                feels < 31 -> c.wear(Language.t("Manga corta", "Short sleeves"), shades)
                else -> c.wear(Language.t("Agua y sombra", "Water and shade"), shades)
            }
            if (uv >= 6 && c.item != Drawings.UMBRELLA) c.wear(c.title + Language.t(", y crema solar", ", and sunscreen"), Drawings.SUNGLASSES)
            c.asleep = night && (h < 7 || h >= 23)
            c.detail = Language.t("Sensación de ", "Feels like ") + Weather.degrees(feels) + "°. " + bestTimeOut(o, day, now)
            return c
        }

        /** The three daylight hours in a row with the best temperature, least rain and least wind. */
        private fun bestTimeOut(o: Weather.Forecast, day: Int, now: Long): String {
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
                    val r = o.value("wind_gusts_10m", i)
                    if (t.isNaN()) return ""
                    val wet = o.value("weather_code", i) >= 51
                    n -= abs(t - 21) + (if (wet) 25 else 0) + (if (p > 0) p * .3 else 0.0) + (if (r > 30) (r - 30) * .4 else 0.0)
                    if (wet || p >= 50) s = false
                }
                if (n > score) { score = n; best = h; dry = s }
            }
            if (best < 0) return if (day == today) Language.t("Por hoy ya queda poca luz.", "Not much daylight left today.") else ""
            val span = Language.t("de\u00a0", "from\u00a0") + best + Language.t(":00 a\u00a0", ":00 to\u00a0") + (best + 3) + ":00"
            return if (dry) Language.t("Para salir, mejor ", "Best time to go out: ") + span + "."
            else Language.t("No se ve un rato seco; lo menos malo, ", "No dry spell in sight; least bad, ") + span + "."
        }
    }
}

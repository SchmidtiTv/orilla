package dev.nonit0.orilla.weather

import android.content.Context
import dev.nonit0.orilla.scene.RainMap
import java.io.IOException
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** The rain of the next hours around a place, as [RainMap] paints it. It is only downloaded when asked for. */
class RainGrid private constructor(
    /** When each hour starts. */
    val hours: LongArray,
    /** For each hour, what falls on each point, in mm, and the chance of it, in percent. */
    val amounts: List<FloatArray>,
    val chances: List<FloatArray>,
    /** Height of each point, or null if it could not be downloaded. */
    val relief: FloatArray?,
    val fetchedAt: Long,
) {
    /** Position of the current hour, or -1 if all of them have gone by. */
    fun hourAt(now: Long): Int = if (now >= hours.last() + Weather.HOUR) -1 else max(0, hours.indexOfLast { it <= now })

    companion object {
        private const val HOURS = 12

        fun isStale(c: Context, s: Int): Boolean {
            val age = System.currentTimeMillis() - Weather.prefs(c, s).getLong("mapaEn", 0)
            return age < 0 || age > 20 * Weather.MINUTE
        }

        /** The one that was saved, or null. */
        fun saved(c: Context, s: Int): RainGrid? {
            val p = Weather.prefs(c, s)
            return try {
                val points = JSONArray(p.getString("mapa", null) ?: return null)
                if (points.length() != RainMap.POINTS) return null
                val hourly = List(RainMap.POINTS) { points.getJSONObject(it).getJSONObject("hourly") }
                val times = hourly[0].getJSONArray("time")
                if (times.length() == 0) return null
                fun read(field: String): List<FloatArray> {
                    val values = hourly.map { it.optJSONArray(field) }
                    return List(times.length()) { h -> FloatArray(RainMap.POINTS) { (values[it]?.optDouble(h) ?: Double.NaN).toFloat() } }
                }
                RainGrid(
                    LongArray(times.length()) { times.getLong(it) * 1000 }, read("precipitation"), read("precipitation_probability"),
                    p.getString("relieve", null)?.let(::readRelief), p.getLong("mapaEn", 0),
                )
            } catch (e: JSONException) {
                null
            }
        }

        private fun readRelief(saved: String): FloatArray? = try {
            val e = JSONObject(saved).getJSONArray("elevation")
            if (e.length() == RainMap.POINTS) FloatArray(RainMap.POINTS) { e.optDouble(it).toFloat() } else null
        } catch (e: JSONException) {
            null
        }

        /** Downloads the rain and, the first time for each place, the relief. Returns false if it was not possible. */
        fun update(c: Context, s: Int): Boolean {
            val lat = Weather.latitude(c, s)
            val lon = Weather.longitude(c, s)
            val where = points(lat, lon)
            try {
                val rain = Weather.fetch(
                    "https://api.open-meteo.com/v1/forecast?$where&hourly=precipitation,precipitation_probability&forecast_hours=$HOURS&timeformat=unixtime"
                )
                if (JSONArray(rain).length() != RainMap.POINTS) return false
                val p = Weather.prefs(c, s)
                val relief = if (p.contains("relieve")) null else fetchRelief(where)
                // If the city was changed during the download, this data is no longer valid
                if (lat != Weather.latitude(c, s) || lon != Weather.longitude(c, s)) return false
                val e = p.edit().putString("mapa", rain).putLong("mapaEn", System.currentTimeMillis())
                if (relief != null) e.putString("relieve", relief)
                e.commit()
                return true
            } catch (e: IOException) {
                return false
            } catch (e: JSONException) {
                return false
            }
        }

        /** The map is just as good without it. */
        private fun fetchRelief(where: String): String? = try {
            Weather.fetch("https://api.open-meteo.com/v1/elevation?$where").takeIf { readRelief(it) != null }
        } catch (e: IOException) {
            null
        }

        /** The points of the grid, by rows from the northwest. */
        private fun points(lat: Double, lon: Double): String {
            val middle = RainMap.N / 2
            val stepLat = RainMap.RADIUS_KM / 111.2 / middle
            val stepLon = stepLat / max(.2, cos(Math.toRadians(lat)))
            val lats = List(RainMap.POINTS) { (lat + (middle - it / RainMap.N) * stepLat).coerceIn(-90.0, 90.0) }
            val lons = List(RainMap.POINTS) { (lon + (it % RainMap.N - middle) * stepLon).let { x -> if (x > 180) x - 360 else if (x < -180) x + 360 else x } }
            fun list(l: List<Double>) = l.joinToString(",") { "%.2f".format(Locale.ROOT, it) }
            return "latitude=${list(lats)}&longitude=${list(lons)}"
        }
    }
}

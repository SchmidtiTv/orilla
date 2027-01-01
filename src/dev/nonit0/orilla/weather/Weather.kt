package dev.nonit0.orilla.weather

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Resources
import android.location.Location
import android.net.Uri
import android.text.format.DateFormat
import dev.nonit0.orilla.R
import dev.nonit0.orilla.cityart.City
import dev.nonit0.orilla.landscape.Landscape
import dev.nonit0.orilla.scene.Scene
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Data for each place: its name, the Open-Meteo download and reading what was saved.
 * The keys of the saved data are still the original Spanish ones, so that nobody loses their places.
 */
object Weather {
    const val MINUTE = 60_000L
    const val HOUR = 60 * MINUTE

    /** Goes up when the download brings new fields, so old incomplete data is not used. */
    private const val SCHEMA = 4

    /** The answers of Open-Meteo do not reach 100 KB. */
    private const val MAX_BYTES = 2 shl 20

    /** Longest name that can be given to a place. */
    const val MAX_NAME = 40

    // Madrid is shown until a place is chosen
    private const val DEFAULT_NAME = "Madrid"
    private const val DEFAULT_LAT = "40.42"
    private const val DEFAULT_LON = "-3.70"

    fun isStale(c: Context, s: Int, maxAge: Long): Boolean {
        val p = prefs(c, s)
        val age = System.currentTimeMillis() - p.getLong("bajado", 0)
        return age > maxAge || age < 0 || p.getInt("esquema", 0) != SCHEMA || !p.contains("paraje")
    }

    fun prefs(c: Context, s: Int): SharedPreferences = c.getSharedPreferences(if (s == 0) "orilla" else "sitio$s", Context.MODE_PRIVATE)
    private fun SharedPreferences.text(key: String, default: String): String = getString(key, default) ?: default
    private fun SharedPreferences.lat() = text("lat", DEFAULT_LAT)
    private fun SharedPreferences.lon() = text("lon", DEFAULT_LON)

    /** The name given to it by hand or, if none, its own. */
    fun placeName(c: Context, s: Int): String = prefs(c, s).text("apodo", originalName(c, s))
    fun originalName(c: Context, s: Int): String = prefs(c, s).text("lugar", DEFAULT_NAME)

    /** It is kept apart from the original one, which is needed to find out what the place is like. When empty, it goes back to that one. */
    fun rename(c: Context, s: Int, name: String) {
        var n = name.replace(Regex("\\p{Cntrl}"), " ").trim()
        val e = prefs(c, s).edit()
        if (n.isEmpty() || n == originalName(c, s)) e.remove("apodo")
        else {
            if (n.codePointCount(0, n.length) > MAX_NAME) n = n.substring(0, n.offsetByCodePoints(0, MAX_NAME)).trim()
            e.putString("apodo", n)
        }
        e.commit()
    }

    fun latitude(c: Context, s: Int): Double = prefs(c, s).lat().toDouble()
    fun longitude(c: Context, s: Int): Double = prefs(c, s).lon().toDouble()

    fun savePlace(c: Context, s: Int, name: String, lat: Double, lon: Double) {
        prefs(c, s).edit().putString("lugar", name)
            .putString("lat", twoDecimals(lat))
            .putString("lon", twoDecimals(lon))
            .remove("apodo").remove("datos").remove("paraje").remove("aire").remove("bajado").remove("elegida").remove("elegidaEn")
            .remove("mapa").remove("mapaEn").remove("relieve").commit()
    }

    private fun twoDecimals(g: Double): String = "%.2f".format(Locale.ROOT, g)

    fun isAt(c: Context, s: Int, lat: Double, lon: Double): Boolean {
        val p = prefs(c, s)
        return twoDecimals(lat) == p.getString("lat", "") && twoDecimals(lon) == p.getString("lon", "")
    }

    /** Open-Meteo never redirects, so a redirect counts as an error. */
    @Throws(IOException::class)
    fun fetch(url: String): String {
        val h = URL(url).openConnection() as HttpURLConnection
        h.instanceFollowRedirects = false
        h.connectTimeout = 4000
        h.readTimeout = 4000
        try {
            if (h.responseCode != 200) throw IOException("http ${h.responseCode}")
            val o = ByteArrayOutputStream()
            h.inputStream.use { input ->
                val b = ByteArray(8192)
                while (true) {
                    val n = input.read(b)
                    if (n <= 0) break
                    if (o.size() + n > MAX_BYTES) throw IOException("too big")
                    o.write(b, 0, n)
                }
            }
            return o.toString("UTF-8")
        } finally {
            h.disconnect()
        }
    }

    /** Downloads the forecast and saves it. Returns false if it was not possible. */
    fun update(c: Context, s: Int): Boolean {
        val p = prefs(c, s)
        val lat = p.lat()
        val lon = p.lon()
        val where = "latitude=$lat&longitude=$lon"
        try {
            val t = fetch(
                "https://api.open-meteo.com/v1/forecast?" + where +
                    "&current=temperature_2m,weather_code,wind_speed_10m&hourly=temperature_2m,weather_code,apparent_temperature,relative_humidity_2m," +
                    "dew_point_2m,precipitation_probability,precipitation,cloud_cover,wind_speed_10m,wind_direction_10m,wind_gusts_10m,pressure_msl,visibility,uv_index" +
                    "&daily=sunrise,sunset,temperature_2m_max,temperature_2m_min,weather_code,precipitation_probability_max,precipitation_sum" +
                    "&timezone=auto&timeformat=unixtime&past_days=1&forecast_days=8"
            )
            JSONObject(t).getJSONObject("hourly").getJSONArray("temperature_2m").getDouble(0)
            val air = fetchAir(where)
            // If the city was changed during the download, this data is no longer valid
            if (lat != p.lat() || lon != p.lon()) return false
            val e = p.edit().putString("datos", t).putLong("bajado", System.currentTimeMillis()).putInt("esquema", SCHEMA)
            if (air != null) e.putString("aire", air)
            e.commit()
            if (!p.contains("paraje")) findLandscape(p, c.getString(R.string.language), lat, lon)
            return true
        } catch (e: IOException) {
            return false
        } catch (e: JSONException) {
            return false
        }
    }

    /** Air quality, or null if there is none today; the rest is just as good without it. */
    private fun fetchAir(where: String): String? =
        try {
            val t = fetch(
                "https://air-quality-api.open-meteo.com/v1/air-quality?" + where +
                    "&hourly=european_aqi,pm10,pm2_5&timezone=auto&timeformat=unixtime&past_days=1&forecast_days=5"
            )
            JSONObject(t).getJSONObject("hourly")
            t
        } catch (e: IOException) {
            null
        } catch (e: JSONException) {
            null
        }

    // ---------- the landscape of the place ----------
    /** The one picked by hand or, if none, the one that suits the place. */
    fun landscape(c: Context, s: Int): Int = manualLandscape(c, s).let { if (it >= 0) it else automaticLandscape(c, s) }
    /** [Landscape.LANDMARK] in a city with a scene of its own. */
    fun automaticLandscape(c: Context, s: Int): Int = if (city(c, s) != null) Landscape.LANDMARK else usualLandscape(c, s)
    /** Without taking the scenes of the cities into account. */
    private fun usualLandscape(c: Context, s: Int): Int = prefs(c, s).getInt("paraje", Landscape.LAKE)
    private fun city(c: Context, s: Int): City? = City.at(latitude(c, s), longitude(c, s))
    /** Picked in the settings, or -1 when automatic. */
    fun manualLandscape(c: Context, s: Int): Int = prefs(c, s).getInt("paisaje", -1)
    fun setLandscape(c: Context, s: Int, p: Int) { prefs(c, s).edit().putInt("paisaje", p).commit() }

    /** Checks once per place what it is like: sea and mountains nearby, population and rainfall. If something fails, the next download tries again. */
    private fun findLandscape(p: SharedPreferences, language: String, lat: String, lon: String) {
        val la = lat.toDouble()
        val lo = lon.toDouble()
        val scale = max(.05, cos(Math.toRadians(la)))
        val lats = StringBuilder(lat)
        val lons = StringBuilder(lon)
        for (km in intArrayOf(3, 7, 12)) for (i in 0 until 8) {
            val a = i * PI / 4
            val x = lo + km / 111.2 / scale * sin(a)
            lats.append(',').append("%.3f".format(Locale.ROOT, max(-90.0, min(90.0, la + km / 111.2 * cos(a)))))
            lons.append(',').append("%.3f".format(Locale.ROOT, if (x > 180) x - 360 else if (x < -180) x + 360 else x))
        }
        try {
            val e = JSONObject(fetch("https://api.open-meteo.com/v1/elevation?latitude=$lats&longitude=$lons")).getJSONArray("elevation")
            val elevations = DoubleArray(e.length()) { e.optDouble(it) }
            val people = population(p.text("lugar", DEFAULT_NAME), language, la, lo)
            var r = Landscape.classify(elevations, people, Double.NaN)
            if (r != Landscape.COAST && r != Landscape.CITY) {
                val year = Calendar.getInstance().get(Calendar.YEAR) - 1
                val d = JSONObject(
                    fetch(
                        "https://archive-api.open-meteo.com/v1/archive?latitude=$lat&longitude=$lon" +
                            "&start_date=$year-01-01&end_date=$year-12-31&daily=precipitation_sum&timezone=UTC"
                    )
                ).getJSONObject("daily").getJSONArray("precipitation_sum")
                var mm = 0.0
                var days = 0
                for (i in 0 until d.length()) if (!d.isNull(i)) { mm += d.optDouble(i); days++ }
                r = Landscape.classify(elevations, people, if (days < 300) Double.NaN else mm)
            }
            if (lat == p.lat() && lon == p.lon()) p.edit().putInt("paraje", r).commit()
        } catch (e: IOException) {
            // keeps the previous one
        } catch (e: JSONException) {
            // keeps the previous one
        }
    }

    /** Population of the place with that name that is close by, or NaN. */
    private fun population(name: String, language: String, la: Double, lo: Double): Double {
        val r = JSONObject(fetch("https://geocoding-api.open-meteo.com/v1/search?count=10&language=$language&name=" + Uri.encode(name)))
            .optJSONArray("results") ?: return Double.NaN
        var best = Double.NaN
        for (i in 0 until r.length()) {
            val x = r.getJSONObject(i)
            val n = x.optDouble("population")
            val m = FloatArray(1)
            Location.distanceBetween(la, lo, x.getDouble("latitude"), x.getDouble("longitude"), m)
            if (m[0] < 20_000 && !n.isNaN() && (best.isNaN() || n > best)) best = n
        }
        return best
    }

    /** Saved forecast, already parsed. */
    class Forecast internal constructor(p: SharedPreferences) {
        private val hourly: JSONObject
        private val daily: JSONObject
        val current: JSONObject?
        private val air: JSONObject?
        val zone: TimeZone
        private val hourTimes: JSONArray
        private val dayTimes: JSONArray
        val lat = p.lat().toDouble()
        val lon = p.lon().toDouble()
        val fetchedAt = p.getLong("bajado", 0)
        /** When each day starts and, at the end, when the last one ends. */
        private val starts: LongArray
        /** Reused, because making one for every hour that is looked up is slow. Only inside [at]. */
        private val calendar: Calendar
        /** For each day, the position of each of its 24 hours in the list; null if the day has no data. */
        private val slots: Array<IntArray?>

        init {
            val o = JSONObject(p.text("datos", ""))
            zone = TimeZone.getTimeZone(o.getString("timezone"))
            hourly = o.getJSONObject("hourly")
            daily = o.getJSONObject("daily")
            current = o.optJSONObject("current")
            hourTimes = hourly.getJSONArray("time")
            dayTimes = daily.getJSONArray("time")
            air = try { JSONObject(p.text("aire", "")).getJSONObject("hourly") } catch (e: JSONException) { null }
            calendar = Calendar.getInstance(zone)
            val days = LongArray(dayTimes.length()) { dayTimes.optLong(it) * 1000 }
            starts = if (days.isEmpty()) days else days + at(days.last()) { add(Calendar.DAY_OF_MONTH, 1); timeInMillis }
            slots = findSlots()
        }

        /** Hours are looked up by their clock time, so daylight saving changes do not shift the bars. */
        private fun findSlots(): Array<IntArray?> {
            val found = arrayOfNulls<IntArray>(dayCount())
            var d = 0
            for (i in 0 until hourTimes.length()) {
                val ms = hourTimes.getLong(i) * 1000
                while (d < found.size && ms >= starts[d + 1]) d++
                if (d == found.size) break
                if (ms < starts[d] || value("temperature_2m", i).isNaN() || value("weather_code", i).isNaN()) continue
                val r = found[d] ?: IntArray(24) { -1 }.also { found[d] = it }
                r[hour(ms)] = i
            }
            for (r in found) if (r != null) {
                for (i in 1 until 24) if (r[i] < 0) r[i] = r[i - 1]
                for (i in 22 downTo 0) if (r[i] < 0) r[i] = r[i + 1]
            }
            return found
        }

        private inline fun <T> at(ms: Long, read: Calendar.() -> T): T = synchronized(calendar) { calendar.timeInMillis = ms; calendar.read() }

        fun dayCount(): Int = dayTimes.length()
        fun isValid(d: Int): Boolean = d >= 0 && d < slots.size && slots[d] != null

        fun startOf(d: Int): Long = starts[d.coerceIn(starts.indices)]

        /** Day of the list that an instant belongs to, or -1 if the forecast does not cover it. */
        fun day(ms: Long): Int {
            for (d in 0 until dayCount()) if (ms >= starts[d] && ms < starts[d + 1]) return if (isValid(d)) d else -1
            return -1
        }

        fun hour(ms: Long): Int = at(ms) { get(Calendar.HOUR_OF_DAY) }
        fun minute(ms: Long): Int = at(ms) { get(Calendar.HOUR_OF_DAY) * 60 + get(Calendar.MINUTE) }

        /** Position in the hourly list. Only for days that are valid. */
        fun slot(d: Int, h: Int): Int = checkNotNull(slots[d]) { "no data for day $d" }[h]
        fun instant(d: Int, min: Int): Long = hourTimes.optLong(slot(d, min / 60)) * 1000 + min % 60 * MINUTE

        /** Hourly value, or NaN if there is none. */
        fun value(field: String, i: Int): Double = hourly.optJSONArray(field)?.optDouble(i) ?: Double.NaN
        fun dayValue(field: String, d: Int): Double = daily.optJSONArray(field)?.optDouble(d) ?: Double.NaN

        fun air(field: String, ms: Long): Double {
            val t = air?.optJSONArray("time")
            val a = air?.optJSONArray(field)
            if (t == null || a == null || t.length() == 0) return Double.NaN
            val i = Math.floorDiv(ms / 1000 - t.optLong(0), 3600L)
            return if (i < 0 || i >= a.length()) Double.NaN else a.optDouble(i.toInt())
        }

        fun sunrise(d: Int): Long = dayValue("sunrise", d).toLong() * 1000
        fun sunset(d: Int): Long = dayValue("sunset", d).toLong() * 1000

        fun night(ms: Long): Boolean {
            val d = day(ms)
            return d >= 0 && sunset(d) > sunrise(d) && (ms < sunrise(d) || ms > sunset(d))
        }
    }

    // ---------- units ----------
    private fun settings(c: Context): SharedPreferences = c.getSharedPreferences("sitios", Context.MODE_PRIVATE)

    // Data is always stored in Celsius; only what is shown changes
    @Volatile private var fahrenheit = false

    /** The one chosen in the settings or, if untouched, the usual one in the phone's country. */
    fun isFahrenheit(c: Context): Boolean {
        val l = Locale.getDefault()
        val mu = l.getUnicodeLocaleType("mu")     // temperature preference of Android 14
        val usual = if (mu != null) mu.startsWith("fahr") else l.country.isNotEmpty() && "US PR GU VI AS MP UM LR BS BZ KY PW FM MH".contains(l.country)
        fahrenheit = settings(c).getBoolean("fahrenheit", usual)
        return fahrenheit
    }

    fun setFahrenheit(c: Context, on: Boolean) {
        settings(c).edit().putBoolean("fahrenheit", on).commit()
        fahrenheit = on
    }

    fun degrees(celsius: Double): Long = Math.round(if (fahrenheit) celsius * 1.8 + 32 else celsius)

    // Same with wind and distances: they are stored in kilometers
    @Volatile private var miles = false

    fun isMiles(c: Context): Boolean {
        val p = Locale.getDefault().country
        miles = settings(c).getBoolean("millas", p.isNotEmpty() && "US PR GU VI AS MP UM GB LR".contains(p))
        return miles
    }

    fun setMiles(c: Context, on: Boolean) {
        settings(c).edit().putBoolean("millas", on).commit()
        miles = on
    }

    private fun inUnit(km: Double): Double = if (miles) km / 1.609344 else km
    fun wind(r: Resources, kmh: Double): String = "${gust(kmh)} " + r.getString(if (miles) R.string.mph else R.string.kmh)
    fun gust(kmh: Double): String = Math.round(inUnit(kmh)).toString()

    fun distance(r: Resources, km: Double): String {
        val v = inUnit(km)
        val near = v < 1
        return when {
            miles -> (if (near) "%.1f".format(Locale.ROOT, v).replace(".", r.getString(R.string.decimal_mark)) else "${Math.round(v)}") + " " + r.getString(R.string.mi)
            near -> "${Math.round(v * 1000)} " + r.getString(R.string.m)
            else -> "${Math.round(v)} " + r.getString(R.string.km)
        }
    }

    /** What the rain is measured in. */
    fun rainUnit(r: Resources): String = r.getString(if (miles) R.string.inches else R.string.mm)

    fun rainAmount(r: Resources, mm: Double): String {
        val number = if (miles) "%.2f".format(Locale.ROOT, mm / 25.4) else if (mm < 10) "%.1f".format(Locale.ROOT, mm) else "${Math.round(mm)}"
        return number.replace(".", r.getString(R.string.decimal_mark)) + " " + rainUnit(r)
    }

    // And with the time: every one that is shown is written here
    @Volatile private var twelveHours = false

    /** The clock chosen in the settings or, if untouched, that of the phone. */
    fun is24Hour(c: Context): Boolean {
        val on = settings(c).getBoolean("en24", DateFormat.is24HourFormat(c))
        twelveHours = !on
        return on
    }

    fun isClockChosen(c: Context): Boolean = settings(c).contains("en24")

    fun set24Hour(c: Context, on: Boolean) {
        settings(c).edit().putBoolean("en24", on).commit()
        twelveHours = !on
    }

    /** "17:05" or "5:05 pm", with a hard space so that it does not break. */
    fun clock(hour: Int, minute: Int): String =
        if (twelveHours) "%d:%02d\u00a0%s".format(Locale.ROOT, (hour + 11) % 12 + 1, minute, half(hour)) else "%d:%02d".format(Locale.ROOT, hour, minute)

    /** On the hour: "17:00" or "5 pm". */
    fun clock(hour: Int): String = if (twelveHours) "${(hour + 11) % 12 + 1}\u00a0${half(hour)}" else "$hour:00"
    private fun half(hour: Int) = if (hour % 24 < 12) "am" else "pm"

    // ---------- what is shown ----------
    /** The saved forecast, or null if there is none or it cannot be read. */
    fun forecast(c: Context, s: Int): Forecast? {
        isFahrenheit(c)
        isMiles(c)
        is24Hour(c)
        return try {
            Forecast(prefs(c, s))
        } catch (e: JSONException) {
            null
        } catch (e: RuntimeException) {
            null
        }
    }

    /** What is shown at a given moment. */
    class Snapshot {
        val state = Scene.State()
        var placeName = ""
        var text = ""
        var clock = ""

        /** For a screen reader. */
        fun description(r: Resources): String =
            if (state.hasData) r.getString(R.string.spoken_weather, placeName, "${state.degrees}", text) else "$placeName, $text"
    }

    /** The screen for adding a place, in the light of the one being viewed. */
    fun plusSnapshot(r: Resources, light: Scene.State): Snapshot {
        val f = Snapshot()
        f.text = r.getString(R.string.add_place)
        f.state.sky = light.sky
        f.state.dayPart = light.dayPart
        f.state.hasData = false
        f.state.skeleton = true
        return f
    }

    /** For the widget: now, or the hour tapped less than a minute ago. */
    fun snapshot(c: Context, s: Int, now: Long): Snapshot {
        val d = forecast(c, s)
        return snapshot(c, s, d, d?.day(now) ?: 0, pickedMinute(c, s, now), now)
    }

    /** Minute of the day picked by tapping a bar of the widget, or -1. */
    fun pickedMinute(c: Context, s: Int, now: Long): Int {
        val p = prefs(c, s)
        val age = now - p.getLong("elegidaEn", 0)
        return if (p.contains("elegida") && age >= 0 && age < MINUTE) p.getInt("elegida", 0) * 60 else -1
    }

    /** Landscape of a day and a minute; [pickedMinute] -1 is the present. */
    fun snapshot(c: Context, placeId: Int, o: Forecast?, day: Int, pickedMinute: Int, now: Long): Snapshot {
        val f = Snapshot()
        f.placeName = placeName(c, placeId)
        val e = f.state
        e.landscape = landscape(c, placeId)
        e.city = city(c, placeId)
        e.fallback = usualLandscape(c, placeId)
        e.tropical = abs(o?.lat ?: latitude(c, placeId)) < 30
        if (o == null || !o.isValid(day)) {
            // No data: landscape based on the phone's clock, and a notice
            e.hasData = false
            val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            e.hour = h
            e.dayPart = if (h < 7 || h > 20) Scene.NIGHT else if (h < 12) Scene.MORNING else Scene.DAY
            f.text = c.getString(if (prefs(c, placeId).getBoolean("fallo", false)) R.string.offline else R.string.loading)
            return f
        }
        val today = day == o.day(now)
        val present = pickedMinute < 0
        val minute = if (present) o.minute(now) else pickedMinute
        val h = minute / 60
        val i = o.slot(day, h)
        e.temps = FloatArray(24) { o.value("temperature_2m", o.slot(day, it)).toFloat() }
        e.wet = BooleanArray(24) { o.value("weather_code", o.slot(day, it)) >= 51 }
        e.hour = h
        if (!present) e.hourPart = minute % 60 / 60f
        e.now = if (today) o.hour(now) else -1
        f.clock = clock(h, if (present) 0 else minute % 60)
        val instant = if (present) now else o.instant(day, minute)
        var code = o.value("weather_code", i).toInt()
        var degrees = o.value("temperature_2m", i)
        val next = o.value("temperature_2m", i + 1)
        var wind = o.value("wind_speed_10m", i)
        if (!next.isNaN()) degrees += (next - degrees) * (minute % 60) / 60.0
        val current = o.current
        if (present && current != null && abs(now - current.optLong("time") * 1000) < HOUR) {
            degrees = current.optDouble("temperature_2m", degrees)
            code = current.optInt("weather_code", code)
            wind = current.optDouble("wind_speed_10m", wind)
        }
        if (!wind.isNaN()) e.wind = wind.toFloat()
        e.degrees = degrees(degrees).toInt()
        e.sky = Scene.skyOf(code)
        e.freezing = Scene.freezes(e.sky, degrees)
        e.phase = Astronomy.phase(instant)
        val rise = o.sunrise(day)
        val set = o.sunset(day)
        setDayPart(
            e, instant, rise, set,
            if (day > 0) o.sunset(day - 1) else set - 24 * HOUR,
            if (day + 1 < o.dayCount()) o.sunrise(day + 1) else rise + 24 * HOUR,
        )
        f.text = name(c.resources, code, e.dayPart == Scene.NIGHT)
        if (e.sky < Scene.OVERCAST) {
            if (e.dayPart == Scene.DAWN) f.text = c.getString(R.string.sunrise, clock(rise, o.zone))
            if (e.dayPart == Scene.SUNSET) f.text = c.getString(R.string.sunset, clock(set, o.zone))
        }
        if (!today) {
            val d = date(c.resources, instant, o.zone, true)
            f.text = d.substring(0, 1).uppercase(Locale.ROOT) + d.substring(1) + ". " + f.text
        }
        if (now - o.fetchedAt > 3 * HOUR) {
            val age = (now - o.fetchedAt) / HOUR
            f.text = if (age < 48) c.getString(R.string.old_hours, f.text, "$age") else c.getString(R.string.old_days, f.text, "${age / 24}")
        }
        return f
    }

    private fun setDayPart(e: Scene.State, m: Long, rise: Long, set: Long, yesterdaySet: Long, tomorrowRise: Long) {
        // At extreme latitudes there may be no dawn or sunset; Open-Meteo then gives equal times or zero
        if (set <= rise) { e.dayPart = Scene.DAY; e.progress = .5f; return }
        val margin = 40 * MINUTE
        if (m < rise - margin) { e.dayPart = Scene.NIGHT; e.progress = fraction(m, yesterdaySet, rise); e.travel = fraction(m, yesterdaySet + margin, rise - margin) }
        else if (m > set + margin) { e.dayPart = Scene.NIGHT; e.progress = fraction(m, set, tomorrowRise); e.travel = fraction(m, set + margin, tomorrowRise - margin) }
        else {
            e.progress = fraction(m, rise, set)
            e.travel = fraction(m, rise - margin, set + margin)
            e.dayPart = when {
                m < rise + margin -> Scene.DAWN
                m > set - margin -> Scene.SUNSET
                e.progress < .33f -> Scene.MORNING
                else -> Scene.DAY
            }
        }
    }

    private fun fraction(m: Long, a: Long, b: Long): Float = max(0f, min(1f, (m - a) / max(1L, b - a).toFloat()))

    // ---------- texts ----------
    fun clock(ms: Long, z: TimeZone): String {
        val c = Calendar.getInstance(z)
        c.timeInMillis = ms
        return clock(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
    }

    /** "Thursday 24" or "Thu 24". */
    fun date(r: Resources, ms: Long, z: TimeZone, long: Boolean): String {
        val c = Calendar.getInstance(z)
        c.timeInMillis = ms
        val names = r.getStringArray(if (long) R.array.weekdays else R.array.weekdays_short)
        return names[c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY] + " " + c.get(Calendar.DAY_OF_MONTH)
    }

    /** What a WMO weather code is called. */
    fun name(r: Resources, code: Int, night: Boolean): String = when (code) {
        0 -> if (night) R.string.clear_night else R.string.clear
        1 -> R.string.mostly_clear
        2 -> R.string.partly_cloudy
        3 -> R.string.cloudy
        45 -> R.string.fog
        48 -> R.string.freezing_fog
        51, 53, 55 -> R.string.drizzle
        56, 57, 66, 67 -> R.string.freezing_rain
        61 -> R.string.light_rain
        63 -> R.string.rain
        65 -> R.string.heavy_rain
        71 -> R.string.light_snow
        73, 77 -> R.string.snow
        75 -> R.string.heavy_snow
        80, 81 -> R.string.showers
        82 -> R.string.heavy_showers
        85, 86 -> R.string.snow_showers
        95 -> R.string.storm
        96, 99 -> R.string.hail_storm
        else -> null
    }?.let { r.getString(it) } ?: ""
}

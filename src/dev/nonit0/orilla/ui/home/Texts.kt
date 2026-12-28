package dev.nonit0.orilla.ui.home

import android.content.res.Resources
import dev.nonit0.orilla.R
import dev.nonit0.orilla.weather.Weather
import java.util.Locale

internal fun degrees(g: Double): String = if (g.isNaN()) "–" else "${Weather.degrees(g)}°"

/** "Today", or "Today, Thursday 24" when [full]. */
internal fun dayName(r: Resources, o: Weather.Forecast, d: Int, today: Int, full: Boolean): String {
    val near = when (d) {
        today -> r.getString(R.string.today)
        today - 1 -> r.getString(R.string.yesterday)
        today + 1 -> r.getString(R.string.tomorrow)
        else -> null
    }
    if (near != null && !full) return near
    val date = Weather.date(r, o.startOf(d) + 6 * Weather.HOUR, o.zone, full)
    return if (near != null) "$near, $date" else date.replaceFirstChar { it.titlecase(Locale.getDefault()) }
}

/** Chance of rain, or null when it is not worth showing. */
internal fun rain(p: Double): String? = if (p >= 5) "${Math.round(p)} %" else null
/** Adds the chance of rain to what a screen reader says. */
internal fun withRain(r: Resources, spoken: String, p: Double): String = rain(p)?.let { r.getString(R.string.spoken_rain, spoken, it) } ?: spoken

/** What is showing, to send it to someone. */
internal fun shareText(r: Resources, home: Home, o: Weather.Forecast, fahrenheit: Boolean): String {
    val f = home.snapshot
    val low = degrees(o.dayValue("temperature_2m_min", home.day))
    val high = degrees(o.dayValue("temperature_2m_max", home.day))
    val p = o.dayValue("precipitation_probability_max", home.day)
    return listOf(
        "${f.placeName}, ${f.clock}: ${f.state.degrees} ${r.getString(if (fahrenheit) R.string.fahrenheit_short else R.string.celsius_short)}. ${f.text}.",
        if (p.isNaN()) r.getString(R.string.share_range, low, high) else r.getString(R.string.share_range_rain, low, high, "${Math.round(p)} %"),
        adviceFor(r, o, home.day, home.hour, home.now).title + ".",
    ).joinToString("\n")
}

internal fun bearing(r: Resources, deg: Double): String = r.getStringArray(R.array.bearings)[Math.floorMod(Math.round(deg / 45), 8L).toInt()]

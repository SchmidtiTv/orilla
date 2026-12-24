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

internal fun bearing(r: Resources, deg: Double): String = r.getStringArray(R.array.bearings)[Math.floorMod(Math.round(deg / 45), 8L).toInt()]

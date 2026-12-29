package dev.nonit0.orilla.ui.home

import android.content.res.Resources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.nonit0.orilla.R
import dev.nonit0.orilla.scene.Drawings
import dev.nonit0.orilla.scene.Sprite
import dev.nonit0.orilla.ui.parts.PixelText
import dev.nonit0.orilla.ui.parts.SpriteImage
import dev.nonit0.orilla.ui.parts.Title
import dev.nonit0.orilla.ui.parts.Tone
import dev.nonit0.orilla.ui.parts.board
import dev.nonit0.orilla.ui.parts.rememberBeat
import dev.nonit0.orilla.weather.Astronomy
import dev.nonit0.orilla.weather.Weather
import java.lang.Math.round
import kotlin.math.abs

/** [draw] gets a counter that goes up, for the ones that move. */
private class Gauge(val title: String, val detail: String, val draw: (beat: Int) -> Sprite)

/** A gauge, or a note if there is no [value] for that hour. */
private fun gauge(r: Resources, value: Double, name: String, title: String, detail: String, draw: (Int) -> Sprite) =
    if (value.isNaN()) Gauge(name, r.getString(R.string.no_gauge)) { Sprite(46, 26) } else Gauge(title, detail, draw)

private fun gauges(r: Resources, o: Weather.Forecast, day: Int, hour: Int): List<Gauge> {
    val i = o.slot(day, hour)
    val instant = o.instant(day, hour * 60)
    return listOf(
        wind(r, o.value("wind_speed_10m", i), o.value("wind_gusts_10m", i), o.value("wind_direction_10m", i)),
        humidity(r, o.value("relative_humidity_2m", i), o.value("dew_point_2m", i)),
        ultraviolet(r, o.value("uv_index", i)),
        airQuality(r, o.air("european_aqi", instant), o.air("pm2_5", instant), o.air("pm10", instant)),
        pressure(r, o.value("pressure_msl", i), o.value("pressure_msl", i - 3)),
        visibility(r, o.value("visibility", i) / 1000),
        rain(r, o.value("precipitation", i), o.value("precipitation_probability", i), o.dayValue("precipitation_sum", day)),
        clouds(r, o.value("cloud_cover", i), if (o.night(instant)) Astronomy.phase(instant) else null),
    )
}

private fun wind(r: Resources, speed: Double, gusts: Double, from: Double): Gauge {
    val name = r.getString(R.string.wind)
    return gauge(r, speed, name, "$name ${Weather.wind(r, speed)}", r.getString(R.string.wind_detail, bearing(r, from), Weather.gust(gusts))) { Drawings.compass(from.toFloat() + 180) }
}

private fun humidity(r: Resources, v: Double, dewPoint: Double): Gauge {
    val name = r.getString(R.string.humidity)
    return gauge(r, v, name, "$name ${round(v)} %", r.getString(R.string.dew_point, degrees(dewPoint))) { Drawings.jar(v.toFloat() / 100, it) }
}

private fun ultraviolet(r: Resources, v: Double): Gauge {
    val u = round(v).toInt()
    val level = when {
        u < 3 -> r.getString(R.string.uv_low)
        u < 6 -> r.getString(R.string.uv_moderate)
        u < 8 -> r.getString(R.string.uv_high)
        u < 11 -> r.getString(R.string.uv_very_high)
        else -> r.getString(R.string.uv_extreme)
    }
    val advice = when {
        u < 3 -> r.getString(R.string.uv_safe)
        u < 8 -> r.getString(R.string.uv_sunscreen)
        else -> r.getString(R.string.uv_avoid)
    }
    return gauge(r, v, r.getString(R.string.uv), r.getString(R.string.uv_value, "$u", level), advice) { Drawings.steps(11, u) }
}

/** European index: 20 points per level. */
private fun airQuality(r: Resources, aqi: Double, pm25: Double, pm10: Double): Gauge {
    val level = (1..5).firstOrNull { aqi <= it * 20 } ?: 6
    return gauge(
        r, aqi, r.getString(R.string.air), r.getString(R.string.air_value, r.getStringArray(R.array.air_levels)[level - 1]),
        r.getString(R.string.particles, "${round(pm25)}", "${round(pm10)}"),
    ) { Drawings.steps(6, level) }
}

/** [before] is the pressure three hours earlier. */
private fun pressure(r: Resources, v: Double, before: Double): Gauge {
    val change = v - before
    val trend = when {
        change.isNaN() || abs(change) < 1 -> r.getString(R.string.pressure_steady)
        change > 0 -> r.getString(R.string.pressure_rising)
        else -> r.getString(R.string.pressure_falling)
    }
    return gauge(r, v, r.getString(R.string.pressure), r.getString(R.string.pressure_value, "${round(v)}"), trend) { Drawings.barometer((v - 980).toFloat() / 65) }
}

private fun visibility(r: Resources, km: Double): Gauge {
    val detail = when {
        km >= 20 -> r.getString(R.string.visibility_far)
        km >= 8 -> r.getString(R.string.visibility_haze)
        km >= 2 -> r.getString(R.string.visibility_poor)
        else -> r.getString(R.string.visibility_fog)
    }
    return gauge(r, km, r.getString(R.string.visibility), r.getString(R.string.visibility_value, Weather.distance(r, km)), detail) { Drawings.ridges(km) }
}

/** If only the amount or only the chance is missing, it says so instead of showing a zero. */
private fun rain(r: Resources, mm: Double, chance: Double, wholeDay: Double): Gauge {
    val title = if (mm.isNaN()) r.getString(R.string.rain_no_amount) else r.getString(R.string.rain_value, Weather.rainAmount(r, mm))
    val detail = listOfNotNull(
        if (chance.isNaN()) null else "${round(chance)} %",
        if (wholeDay.isNaN()) null else r.getString(R.string.rain_day, Weather.rainAmount(r, wholeDay)),
    ).joinToString(" · ")
    return gauge(r, if (mm.isNaN()) chance else mm, r.getString(R.string.rain), title, detail) {
        Drawings.rainGauge(if (mm.isNaN()) 0.0 else mm, if (chance.isNaN()) 0.0 else chance, it)
    }
}

/** [phase] is that of the moon, or null in the daytime. */
private fun clouds(r: Resources, v: Double, phase: Float?): Gauge {
    val name = r.getString(R.string.clouds)
    val p = round(v)
    val detail = when {
        p < 15 -> r.getString(R.string.clouds_none)
        p <= 33 -> r.getString(R.string.clouds_few)
        p <= 66 -> r.getString(R.string.partly_cloudy)
        else -> r.getString(R.string.cloudy)
    }
    return gauge(r, v, name, "$name $p %", detail) { Drawings.cloudiness(v, phase) }
}

@Composable
fun Air(o: Weather.Forecast, day: Int, hour: Int, modifier: Modifier) = Column(modifier) {
    val r = LocalResources.current
    val gauges = remember(o, day, hour) { gauges(r, o, day, hour) }
    Title(stringResource(R.string.air_title))
    Column(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp)) {
        for (pair in gauges.chunked(2)) Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(8.dp)) {
            for (g in pair) Column(Modifier.weight(1f).fillMaxHeight().board()) {
                Dial(g)
                PixelText(g.title, 22, Tone.LIGHT, Modifier.padding(top = 12.dp))
                PixelText(g.detail, 17, Tone.SOFT, Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun Dial(g: Gauge) = SpriteImage(g.draw(rememberBeat(600)))

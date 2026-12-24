package dev.nonit0.orilla.places

import android.net.Uri
import dev.nonit0.orilla.weather.Weather
import org.json.JSONObject

/** A city or town with the name that was searched for. */
class FoundPlace(val name: String, val region: String, val country: String, val lat: Double, val lon: Double) {
    val label get() = name + (if (region.isEmpty()) "" else ", $region") + (if (country.isEmpty()) "" else " ($country)")
}

object PlaceSearch {
    /** With the names in that [language]. Not on the main thread. Throws an exception if there is no connection. */
    fun find(name: String, language: String): List<FoundPlace> {
        val url = "https://geocoding-api.open-meteo.com/v1/search?count=6&language=$language&name=${Uri.encode(name)}"
        val found = JSONObject(Weather.fetch(url)).optJSONArray("results") ?: return emptyList()
        return List(found.length()) {
            val o = found.getJSONObject(it)
            FoundPlace(o.optString("name"), o.optString("admin1"), o.optString("country"), o.optDouble("latitude"), o.optDouble("longitude"))
        }
    }
}

package dev.nonit0.orilla.places

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.Location
import dev.nonit0.orilla.weather.Weather

/** The saved places, by number, and which one each widget shows. 0 is the original one: it keeps the data of earlier versions. */
object Places {
    const val LIMIT = 8

    private fun p(c: Context): SharedPreferences = c.getSharedPreferences("sitios", Context.MODE_PRIVATE)

    @JvmStatic fun all(c: Context): MutableList<Int> = (p(c).getString("lista", null) ?: "0").split(",").mapTo(ArrayList()) { it.toInt() }
    private fun save(c: Context, l: List<Int>) { p(c).edit().putString("lista", l.joinToString(",")).commit() }

    /** The last one viewed in the app. */
    @JvmStatic
    fun viewed(c: Context): Int {
        val l = all(c)
        val s = p(c).getInt("visto", l[0])
        return if (s in l) s else l[0]
    }

    @JvmStatic fun setViewed(c: Context, s: Int) { p(c).edit().putInt("visto", s).commit() }

    @JvmStatic
    fun add(c: Context, name: String, lat: Double, lon: Double): Int = synchronized(this) {
        val l = all(c)
        l.firstOrNull { Weather.isAt(c, it, lat, lon) }?.let { return it }
        // Madrid is shown while nothing has been chosen: the first choice takes its spot
        var s = 0
        if (l.size > 1 || l[0] != 0 || Weather.prefs(c, 0).contains("lugar")) {
            s = p(c).getInt("siguiente", 1)
            p(c).edit().putInt("siguiente", s + 1).commit()
            l.add(s)
        }
        Weather.prefs(c, s).edit().remove("paisaje").remove("aqui").commit()
        Weather.savePlace(c, s, name, lat, lon)
        save(c, l)
        return s
    }

    @JvmStatic
    fun remove(c: Context, s: Int) {
        synchronized(this) {
            val l = all(c)
            if (l.size < 2 || !l.remove(s)) return
            save(c, l)
            Weather.prefs(c, s).edit().clear().commit()
        }
    }

    /** The place added with "Use my location", which follows the phone, or -1. */
    @JvmStatic fun here(c: Context): Int = all(c).firstOrNull { Weather.prefs(c, it).getBoolean("aqui", false) } ?: -1
    @JvmStatic fun setHere(c: Context, s: Int) { for (i in all(c)) Weather.prefs(c, i).edit().putBoolean("aqui", i == s).commit() }

    /** If the phone has gone far away, that place becomes wherever it is now. Not on the main thread. Returns whether it changed. */
    @JvmStatic
    fun followDevice(c: Context): Boolean {
        val s = here(c)
        if (s < 0 || c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return false
        val x = DeviceLocation.locate(c) ?: return false
        val m = FloatArray(1)
        Location.distanceBetween(Weather.latitude(c, s), Weather.longitude(c, s), x.latitude, x.longitude, m)
        if (m[0] < 6000) return false
        val n = DeviceLocation.name(c, x)
        synchronized(this) {
            if (here(c) != s) return false
            Weather.savePlace(c, s, n, x.latitude, x.longitude)
        }
        return true
    }

    /** A new widget takes the first place that no other widget has yet. */
    @JvmStatic
    fun forWidget(c: Context, widget: Int, placed: IntArray): Int = synchronized(this) {
        val l = all(c)
        val saved = p(c).getInt("w$widget", -1)
        if (saved in l) return saved
        val free = ArrayList(l)
        for (w in placed) free.remove(p(c).getInt("w$w", -1))
        val s = free.firstOrNull() ?: l[0]
        setWidget(c, widget, s)
        return s
    }

    @JvmStatic fun setWidget(c: Context, widget: Int, s: Int) { p(c).edit().putInt("w$widget", s).commit() }
    @JvmStatic fun removeWidget(c: Context, widget: Int) { p(c).edit().remove("w$widget").commit() }
}

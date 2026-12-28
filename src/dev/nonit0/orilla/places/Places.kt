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

    fun all(c: Context): MutableList<Int> {
        val saved = (p(c).getString("lista", null) ?: "0").split(",").mapNotNull { it.toIntOrNull() }.filter { it >= 0 }.distinct()
        return saved.ifEmpty { listOf(0) }.toMutableList()
    }

    private fun save(c: Context, l: List<Int>) { p(c).edit().putString("lista", l.joinToString(",")).commit() }

    /** Puts them in that order, which is also that of the screens of the app. */
    fun sort(c: Context, order: List<Int>) = synchronized(this) {
        save(c, all(c).sortedBy { order.indexOf(it).let { i -> if (i < 0) order.size else i } })
    }

    /** The last one viewed in the app. */
    fun viewed(c: Context): Int {
        val l = all(c)
        val s = p(c).getInt("visto", l[0])
        return if (s in l) s else l[0]
    }

    fun setViewed(c: Context, s: Int) { p(c).edit().putInt("visto", s).commit() }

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

    fun remove(c: Context, s: Int) {
        synchronized(this) {
            val l = all(c)
            if (l.size < 2 || !l.remove(s)) return
            save(c, l)
            Weather.prefs(c, s).edit().clear().commit()
        }
    }

    /** The place added with "Use my location", which follows the phone, or -1. */
    fun here(c: Context): Int = all(c).firstOrNull { Weather.prefs(c, it).getBoolean("aqui", false) } ?: -1
    fun setHere(c: Context, s: Int) { for (i in all(c)) Weather.prefs(c, i).edit().putBoolean("aqui", i == s).commit() }

    /** Less than 6 km away. The approximate location wanders a couple of kilometers without the phone moving. */
    fun isNear(c: Context, s: Int, lat: Double, lon: Double): Boolean {
        val m = FloatArray(1)
        Location.distanceBetween(Weather.latitude(c, s), Weather.longitude(c, s), lat, lon, m)
        return m[0] < 6000
    }

    /** If the phone has gone far away, that place becomes wherever it is now. Not on the main thread. Returns whether it changed. */
    fun followDevice(c: Context): Boolean {
        val s = here(c)
        if (s < 0 || c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return false
        val x = DeviceLocation.locate(c) ?: return false
        if (isNear(c, s, x.latitude, x.longitude)) return false
        val n = DeviceLocation.name(c, x)
        synchronized(this) {
            if (here(c) != s) return false
            Weather.savePlace(c, s, n, x.latitude, x.longitude)
        }
        return true
    }

    /** A new widget takes the first place that no other widget has yet. */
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

    fun setWidget(c: Context, widget: Int, s: Int) { p(c).edit().putInt("w$widget", s).commit() }
    fun removeWidget(c: Context, widget: Int) { p(c).edit().remove("w$widget").commit() }
}

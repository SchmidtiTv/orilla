package dev.nonit0.orilla.places

import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import dev.nonit0.orilla.Language
import dev.nonit0.orilla.weather.Weather
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Where the phone is, with approximate location. The permission must already be granted. */
object DeviceLocation {
    /** The last known one, if not older than [maxAge], or null. */
    @JvmStatic
    fun lastKnown(c: Context, maxAge: Long): Location? {
        val m = c.getSystemService(LocationManager::class.java)
        var best: Location? = null
        for (p in m.getProviders(true)) {
            try {
                val x = m.getLastKnownLocation(p) ?: continue
                if (best == null || x.time > best.time) best = x
            } catch (e: SecurityException) {
                // that provider requires precise location
            }
        }
        return best?.takeIf { System.currentTimeMillis() - it.time < maxAge }
    }

    /** A recent one or, if there is none, waits up to 10 s for a new one. Not on the main thread. */
    fun locate(c: Context): Location? {
        lastKnown(c, 20 * Weather.MINUTE)?.let { return it }
        val m = c.getSystemService(LocationManager::class.java)
        if (!m.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) return null
        val ready = CountDownLatch(1)
        // All of its methods are needed: before Android 11 they have no default implementation
        val listener = object : LocationListener {
            @Volatile var found: Location? = null
            override fun onLocationChanged(l: Location) { found = l; ready.countDown() }
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
            override fun onProviderEnabled(p: String) {}
            override fun onProviderDisabled(p: String) {}
        }
        try {
            m.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0f, listener, Looper.getMainLooper())
            ready.await(10, TimeUnit.SECONDS)
        } catch (e: SecurityException) {
            return null
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
        } finally {
            m.removeUpdates(listener)
        }
        return listener.found
    }

    @JvmStatic
    fun name(c: Context, x: Location): String {
        try {
            @Suppress("DEPRECATION")
            val a = Geocoder(c, Locale(Language.code())).getFromLocation(x.latitude, x.longitude, 1)
            a?.firstOrNull()?.locality?.let { return it }
        } catch (e: Exception) {
            // no name, but the coordinates are good
        }
        return Language.t("Mi ubicación", "My location")
    }
}

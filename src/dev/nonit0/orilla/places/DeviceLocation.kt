package dev.nonit0.orilla.places

import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import dev.nonit0.orilla.R
import dev.nonit0.orilla.weather.Weather
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Where the phone is, with approximate location. The permission must already be granted. */
object DeviceLocation {
    /** The last known one, if not older than [maxAge], or null. */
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

    fun isOn(c: Context): Boolean = c.getSystemService(LocationManager::class.java).isProviderEnabled(LocationManager.NETWORK_PROVIDER)

    /** The last known one, if not older than [maxAge], or else a new one, waiting for it up to [seconds]. Not on the main thread. */
    fun locate(c: Context, maxAge: Long = 20 * Weather.MINUTE, seconds: Long = 10): Location? {
        lastKnown(c, maxAge)?.let { return it }
        if (!isOn(c)) return null
        val m = c.getSystemService(LocationManager::class.java)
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
            ready.await(seconds, TimeUnit.SECONDS)
        } catch (e: SecurityException) {
            return null
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
        } finally {
            m.removeUpdates(listener)
        }
        return listener.found
    }

    fun name(c: Context, x: Location): String {
        try {
            @Suppress("DEPRECATION")
            val a = Geocoder(c, Locale(c.getString(R.string.language))).getFromLocation(x.latitude, x.longitude, 1)
            a?.firstOrNull()?.locality?.let { return it }
        } catch (e: Exception) {
            // no name, but the coordinates are good
        }
        return c.getString(R.string.my_location)
    }
}

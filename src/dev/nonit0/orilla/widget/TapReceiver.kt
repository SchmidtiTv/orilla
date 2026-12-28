package dev.nonit0.orilla.widget

import android.app.AlarmManager
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import dev.nonit0.orilla.places.Places
import dev.nonit0.orilla.weather.Weather
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.math.max

/** Taps on the widget: a bar shows that hour for a couple of minutes (the alarm is inexact) and the button plays the whole day. */
class TapReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val h = i.getIntExtra("hour", BACK_TO_NOW)
        val s = i.getIntExtra("place", Places.all(c)[0])
        if (h == PLACED) {
            // The widget that was added from the app, with the place chosen there
            val w = i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0)
            if (w != 0) { Places.setWidget(c, w, s); Places.setViewed(c, s) }
            Widget.runAsync(this, c, true)
            return
        }
        val mine = turn.incrementAndGet()
        if (h >= 0) {
            Weather.prefs(c, s).edit().putInt("elegida", h).putLong("elegidaEn", System.currentTimeMillis()).commit()
            c.getSystemService(AlarmManager::class.java)
                .set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 61_000, Widget.tapIntent(c, s, BACK_TO_NOW))
            Widget.runAsync(this, c, false)
            return
        }
        Weather.prefs(c, s).edit().remove("elegida").commit()
        if (h != PLAY || playing) { Widget.runAsync(this, c, h == BACK_TO_NOW); return }
        val pending = goAsync()
        val app = c.applicationContext
        playing = true
        thread {
            try { playDay(app, s, mine) } finally { playing = false; pending.finish() }
        }
    }

    companion object {
        const val BACK_TO_NOW = -2
        const val PLAY = -3
        const val PLACED = -4

        /** Changes with every tap; if it changes while the day is playing, playback stops. */
        private val turn = AtomicInteger()
        @Volatile private var playing = false

        /** The 24 hours in a row, well under the 10 s that Android gives a receiver. */
        private fun playDay(c: Context, s: Int, mine: Int) {
            val now = System.currentTimeMillis()
            val start = SystemClock.elapsedRealtime()
            val d = Weather.forecast(c, s)
            val day = d?.day(now) ?: -1
            var h = 0
            while (day >= 0 && h < 24 && turn.get() == mine) {
                Widget.paint(c, s, Weather.snapshot(c, s, d, day, h * 60, now), 1)
                val elapsed = SystemClock.elapsedRealtime() - start
                val due = (h + 1) * 270L
                if (due > elapsed) SystemClock.sleep(due - elapsed)
                h = max(h + 1, ((SystemClock.elapsedRealtime() - start) / 270).toInt())   // on a slow phone, skips hours
            }
            if (turn.get() == mine) Widget.paintAll(c)
        }
    }
}

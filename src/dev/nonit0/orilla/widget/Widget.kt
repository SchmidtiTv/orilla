package dev.nonit0.orilla.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import dev.nonit0.orilla.R
import dev.nonit0.orilla.places.Places
import dev.nonit0.orilla.scene.Scene
import dev.nonit0.orilla.ui.MainActivity
import dev.nonit0.orilla.ui.Painter
import dev.nonit0.orilla.update.UpdateJob
import dev.nonit0.orilla.weather.Weather
import java.lang.Math.round
import java.util.TreeSet
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import kotlin.math.max

/** The 4x4 widget; the other two sizes only differ in how they are listed in the widget picker. */
open class Widget : AppWidgetProvider() {
    class Small : Widget()
    class Wide : Widget()

    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        UpdateJob.schedule(c)
        runAsync(this, c, true)
    }

    override fun onAppWidgetOptionsChanged(c: Context, m: AppWidgetManager, id: Int, o: Bundle?) = runAsync(this, c, false)
    override fun onDeleted(c: Context, ids: IntArray) { for (id in ids) Places.removeWidget(c, id) }
    override fun onDisabled(c: Context) { if (placed(c).isEmpty()) UpdateJob.cancel(c) }

    companion object {
        /** The three sizes of the widget picker. All of them can be stretched afterwards. */
        val SIZES: Array<Class<*>> = arrayOf(Small::class.java, Wide::class.java, Widget::class.java)

        private val FRAME_IDS = intArrayOf(
            R.id.f0, R.id.f1, R.id.f2, R.id.f3, R.id.f4, R.id.f5, R.id.f6, R.id.f7,
            R.id.f8, R.id.f9, R.id.f10, R.id.f11, R.id.f12, R.id.f13, R.id.f14, R.id.f15,
        )

        private val HOUR_IDS = intArrayOf(
            R.id.h0, R.id.h1, R.id.h2, R.id.h3, R.id.h4, R.id.h5, R.id.h6, R.id.h7,
            R.id.h8, R.id.h9, R.id.h10, R.id.h11, R.id.h12, R.id.h13, R.id.h14, R.id.h15,
            R.id.h16, R.id.h17, R.id.h18, R.id.h19, R.id.h20, R.id.h21, R.id.h22, R.id.h23,
        )

        /** Repaints off the main thread and, if [fetch], downloads new data when it is due. */
        fun runAsync(r: BroadcastReceiver, c: Context, fetch: Boolean) {
            val pending = r.goAsync()
            val app = c.applicationContext
            thread {
                try { refresh(app, placesWithWidget(app), fetch, 20 * Weather.MINUTE) } finally { pending.finish() }
            }
        }

        /** Downloads all stale places at once and repaints the widgets. Returns false if one was needed and could not be downloaded. */
        fun refresh(c: Context, places: Collection<Int>, fetch: Boolean, maxAge: Long): Boolean {
            val ok = AtomicBoolean(true)
            val threads = ArrayList<Thread>()
            if (fetch) for (s in places) {
                if (!Weather.isStale(c, s, maxAge)) continue
                if (!Weather.prefs(c, s).contains("datos")) paint(c, s, Weather.snapshot(c, s, System.currentTimeMillis()), Scene.FRAMES)
                threads += thread {
                    val done = Weather.update(c, s)
                    Weather.prefs(c, s).edit().putBoolean("fallo", !done).commit()
                    if (!done) ok.set(false)
                }
            }
            for (t in threads) try {
                t.join()
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                return false
            }
            paintAll(c)
            return ok.get()
        }

        /** Whether that number is that of a widget of Orilla. */
        fun exists(c: Context, id: Int): Boolean = AppWidgetManager.getInstance(c).getAppWidgetInfo(id)?.provider?.packageName == c.packageName

        private fun placed(c: Context): IntArray {
            val m = AppWidgetManager.getInstance(c)
            return SIZES.flatMap { m.getAppWidgetIds(ComponentName(c, it)).asList() }.toIntArray()
        }

        /** When leaving the app, the widget it was opened from (or the only one there is) keeps the place that was being viewed. */
        fun follow(c: Context, opened: Int, s: Int) {
            val w = placed(c)
            val which = if (opened in w) opened else w.singleOrNull() ?: return
            if (which == 0 || Places.forWidget(c, which, w) == s) return
            Places.setWidget(c, which, s)
            paintAll(c)
        }

        /** Places that are shown in some widget. */
        fun placesWithWidget(c: Context): Collection<Int> {
            val w = placed(c)
            return w.mapTo(TreeSet()) { Places.forWidget(c, it, w) }
        }

        fun paintAll(c: Context) {
            for (s in placesWithWidget(c)) paint(c, s, Weather.snapshot(c, s, System.currentTimeMillis()), Scene.FRAMES)
        }

        /** Repaints the widgets of a place. */
        @Synchronized
        fun paint(c: Context, s: Int, f: Weather.Snapshot, frames: Int) {
            val m = AppWidgetManager.getInstance(c)
            val d = c.resources.displayMetrics.density
            val all = placed(c)
            for (id in all) {
                if (Places.forWidget(c, id, all) != s) continue
                val o = m.getAppWidgetOptions(id)
                var width = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
                var height = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
                if (width <= 0 || height <= 0) { width = 320; height = 330 }
                val v = RemoteViews(c.packageName, R.layout.widget)
                val rainy = f.state.sky == Scene.RAIN || f.state.sky == Scene.STORM
                val count = if (frames > 1 && rainy) FRAME_IDS.size else frames
                val h = Painter.paint(c, f, round(width * d), round(height * d), count, frames == 1)
                // Hold each ordinary frame for four ticks, or the playback still for the whole loop.
                for (i in FRAME_IDS.indices) v.setImageViewBitmap(FRAME_IDS[i], h.frames[i * count / FRAME_IDS.size])
                v.setContentDescription(android.R.id.background, f.description(c.resources))
                // The landscape opens the app; the bars and the button stay in the widget
                v.setOnClickPendingIntent(
                    android.R.id.background,
                    PendingIntent.getActivity(
                        c, 100_000 + id,
                        Intent(c, MainActivity::class.java).putExtra("place", s).putExtra("widget", id)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    ),
                )
                placeClock(c, v, h, width * d, height * d, f.state.skeleton)
                val bars = h.hasBars && f.state.temps != null
                v.setViewVisibility(R.id.hours, if (bars) View.VISIBLE else View.INVISIBLE)
                v.setViewVisibility(R.id.play, if (bars) View.VISIBLE else View.GONE)
                v.setOnClickPendingIntent(R.id.play, tapIntent(c, s, TapReceiver.PLAY))
                val area = round(height * d * h.barsArea)
                v.setViewPadding(R.id.play_box, 0, 0, 0, area)
                for ((i, bar) in HOUR_IDS.withIndex()) {
                    v.setViewPadding(bar, 0, area, 0, 0)
                    v.setContentDescription(bar, Weather.clock(i))
                    v.setOnClickPendingIntent(bar, tapIntent(c, s, i))
                }
                m.updateAppWidget(id, v)
            }
        }

        /** [width] and [height] are those of the widget on the screen. */
        private fun placeClock(c: Context, v: RemoteViews, h: Painter.Sheet, width: Float, height: Float, hidden: Boolean) {
            val in24 = Weather.is24Hour(c)
            val left = round(width * h.clockMargin)
            val size = height * h.clockSize
            if (PixelClock.works) {
                v.removeAllViews(R.id.clock_box)
                if (hidden) return
                val pixel = max(1, round(size * .07f))
                v.addView(R.id.clock_box, PixelClock.views(c, pixel, h.clockColor, h.clockShadow, in24))
                v.setViewPadding(R.id.clock_box, left, max(0, round(height * h.clockBaseline) - pixel * PixelClock.ASCENT), 0, 0)
                return
            }
            v.setViewVisibility(R.id.clock, if (hidden) View.GONE else View.VISIBLE)
            v.setTextViewTextSize(R.id.clock, TypedValue.COMPLEX_UNIT_PX, size)
            v.setTextColor(R.id.clock, h.clockColor)
            // With nothing chosen the clock follows the phone; otherwise both formats are the chosen one
            val chosen = Weather.isClockChosen(c)
            v.setCharSequence(R.id.clock, "setFormat24Hour", if (chosen && !in24) "h:mm" else "H:mm")
            v.setCharSequence(R.id.clock, "setFormat12Hour", if (chosen && in24) "H:mm" else "h:mm")
            v.setViewPadding(R.id.clock_box, left, round(height * (h.clockBaseline - h.clockSize * .93f)), 0, 0)
        }

        fun tapIntent(c: Context, s: Int, hour: Int): PendingIntent =
            PendingIntent.getBroadcast(
                c, s * 100 + hour + 10, Intent(c, TapReceiver::class.java).putExtra("place", s).putExtra("hour", hour),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
    }
}

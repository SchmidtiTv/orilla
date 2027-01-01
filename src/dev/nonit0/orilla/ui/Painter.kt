package dev.nonit0.orilla.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Build
import android.text.TextPaint
import android.text.TextUtils
import dev.nonit0.orilla.R
import dev.nonit0.orilla.landscape.Landscape
import dev.nonit0.orilla.scene.Drawings
import dev.nonit0.orilla.scene.Scene
import dev.nonit0.orilla.scene.Sprite
import dev.nonit0.orilla.weather.Weather
import java.lang.Math.round
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Turns the scene into bitmaps at the actual size of the widget and writes the texts on top. */
object Painter {
    private var font: Typeface? = null

    fun font(c: Context): Typeface = font ?: c.resources.getFont(R.font.pixel).also { font = it }

    /** The painted frames, and where the widget has to place its own views over them. */
    class Sheet(
        val frames: Array<Bitmap>,
        val hasBars: Boolean,
        /** Fraction of the height, from the bottom, taken up by the bars and their hour. */
        val barsArea: Float,
        // Clock of the widget, as fractions of the height: text size and baseline. And, as a fraction of the width, its margin
        val clockSize: Float,
        val clockBaseline: Float,
        val clockMargin: Float,
        val clockColor: Int,
        val clockShadow: Int,
    )

    /** Text size of the clock, in pixels of the drawing. */
    private const val CLOCK_SIZE = 20
    private const val SHORT_CLOCK_SIZE = 16

    fun paint(c: Context, f: Weather.Snapshot, widthPx: Int, heightPx: Int, frames: Int, playing: Boolean): Sheet {
        var width = max(200, widthPx)
        var height = max(120, heightPx)
        // Memory limit Android gives a widget: with this the 4 frames fit with room to spare
        val excess = sqrt(width * height.toDouble() / 1_300_000)
        if (excess > 1) { width = (width / excess).toInt(); height = (height / excess).toInt() }
        // On narrow widgets the pixel never goes below 1.4 dp, so it can be read
        val screen = c.resources.displayMetrics
        val dp = screen.density
        val size = max(1, round(if (width / dp < 185) max(width / 195f, 1.4f * dp) else width / 195f))
        val scene = Scene(round(width / size.toFloat()), round(height / size.toFloat()), f.state)
        // More frames only make the bitmaps smaller, never the scene. Android allows 6 bytes per pixel of the screen for all of them; this uses 80%
        val bytes = if (Build.VERSION.SDK_INT < 31) 4 else 2
        val room = .8 * 6 * screen.widthPixels * screen.heightPixels / (frames * bytes)
        val s = if (frames <= Scene.FRAMES) size else sqrt(room / (scene.w * scene.h)).toInt().coerceIn(1, size)
        val w = scene.w * s
        val h = scene.h * s
        val rounded = Build.VERSION.SDK_INT < 31
        val small = Bitmap.createBitmap(scene.w, scene.h, Bitmap.Config.ARGB_8888)
        val whole = Rect(0, 0, w, h)
        val cells = Paint().apply { isFilterBitmap = false; isDither = false }
        val sheets = Array(frames) { n ->
            val px = scene.paint(n, frames)
            val b = Bitmap.createBitmap(w, h, if (rounded) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565)
            small.setPixels(px, 0, scene.w, 0, 0, scene.w, scene.h)
            val cv = Canvas(b)
            cv.drawBitmap(small, null, whole, cells)
            drawTexts(c, cv, scene, f, s, h)
            val tone = if (scene.landscape == Landscape.CITY && !scene.night) 0 else 4     // dark on the light sidewalk
            if (scene.hasBars && f.state.temps != null) {
                val x = scene.w - scene.margin - 7
                // The railings and the ice of the cities would hide it
                if (scene.landscape == Landscape.LANDMARK) {
                    cells.color = Scene.OPAQUE or scene.pal[0]
                    cv.drawRect(((x - 3) * s).toFloat(), ((scene.ground - 11) * s).toFloat(), ((x + 9) * s).toFloat(), ((scene.ground + 2) * s).toFloat(), cells)
                }
                paste(cv, if (playing) Drawings.pause(tone) else Drawings.play(tone), scene.pal, x, scene.ground - 8, s)
            }
            if (rounded) roundCorners(cv, w, h, 24 * dp)
            b
        }
        small.recycle()
        return Sheet(
            frames = sheets,
            hasBars = scene.hasBars,
            barsArea = 47f / scene.h,
            clockSize = (if (scene.short) SHORT_CLOCK_SIZE else CLOCK_SIZE) / scene.h.toFloat(),
            clockBaseline = (if (scene.short) scene.h - 20 else if (scene.narrow) scene.h - 34 else scene.margin + 13) / scene.h.toFloat(),
            clockMargin = scene.margin / scene.w.toFloat(),
            clockColor = Scene.OPAQUE or scene.pal[5],
            clockShadow = Scene.OPAQUE or scene.pal[0],
        )
    }

    fun paste(cv: Canvas, q: Sprite, pal: IntArray, x: Int, y: Int, s: Int) {
        val p = Paint()
        for (j in 0 until q.h) {
            var i = 0
            while (i < q.w) {
                val v = q.t[j * q.w + i]
                var n = 1
                if (v >= 0) {
                    // cells of the same tone in a row are drawn in one go
                    while (i + n < q.w && q.t[j * q.w + i + n] == v) n++
                    p.color = Scene.OPAQUE or pal[v]
                    cv.drawRect(((x + i) * s).toFloat(), ((y + j) * s).toFloat(), ((x + i + n) * s).toFloat(), ((y + j + 1) * s).toFloat(), p)
                }
                i += n
            }
        }
    }

    private fun textPaint(c: Context, scene: Scene, s: Int): TextPaint {
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG)
        p.typeface = font(c)
        p.color = Scene.OPAQUE or scene.pal[5]
        p.setShadowLayer(.01f, s * .6f, s * .6f, Scene.OPAQUE or scene.pal[0])
        p.textSize = (14 * s).toFloat()
        return p
    }

    private fun fit(text: String, p: TextPaint, width: Float): String = TextUtils.ellipsize(text, p, width, TextUtils.TruncateAt.END).toString()

    fun drawTexts(c: Context, cv: Canvas, scene: Scene, f: Weather.Snapshot, s: Int, h: Int) {
        val p = textPaint(c, scene, s)
        if (f.state.skeleton) {
            p.textAlign = Paint.Align.CENTER
            cv.drawText(f.text, scene.w * s / 2f, ((scene.plusTop() + Scene.PLUS_SIZE + 16) * s).toFloat(), p)
            return
        }
        val m = (scene.margin * s).toFloat()
        if (scene.narrow && scene.top == 0) {
            val whole = ((scene.w - 2 * scene.margin) * s).toFloat()
            cv.drawText(fit(f.placeName, p, whole), m, (h - (if (scene.short) 7 else 20) * s).toFloat(), p)
            if (scene.short) return
            p.textSize = 10.5f * s
            cv.drawText(fit(f.text, p, whole), m, (h - 8 * s).toFloat(), p)
            return
        }
        val room = scene.digitsLeft() * s - m - 6 * s
        val app = scene.top > 0     // in the app the name can be tapped: it has a pin
        var y = ((scene.top + scene.margin + (if (app) 8 else 27)) * s).toFloat()     // in the widget, the clock goes above
        val name = fit(f.placeName, p, room - (if (app) 11 * s else 0))
        cv.drawText(name, m, y, p)
        if (app) paste(cv, Drawings.pin(5), scene.pal, scene.margin + round(p.measureText(name) / s) + 4, round(y / s) - 8, s)
        p.textSize = 10.5f * s
        // The second line is split by words if it does not fit
        var line = ""
        y += 12 * s
        for (word in f.text.trimEnd(' ').split(" ")) {
            val attempt = if (line.isEmpty()) word else "$line $word"
            if (p.measureText(attempt) > room && line.isNotEmpty()) {
                cv.drawText(line, m, y, p)
                y += 10 * s
                line = word
            } else line = attempt
        }
        cv.drawText(line, m, y, p)
        p.clearShadowLayer()
        if (!scene.hasBars || f.state.temps == null) return
        p.textAlign = Paint.Align.CENTER
        p.textSize = (9 * s).toFloat()
        p.color = Scene.OPAQUE or scene.pal[4]
        for (k in 0 until 24 step 6) {
            val t = Weather.clock(k)
            cv.drawText(t, max(scene.barCenter(k) * s, m + p.measureText(t) / 2), (h - 5 * s).toFloat(), p)
        }
        p.color = Scene.OPAQUE or scene.pal[5]
        p.textSize = (11 * s).toFloat()
        val half = p.measureText(f.clock) / 2
        cv.drawText(f.clock, max(m + half, min(scene.w * s - m - half, scene.markCenter() * s)), ((scene.barsBase() - 21) * s).toFloat(), p)
    }

    private fun roundCorners(cv: Canvas, w: Int, h: Int, r: Float) {
        val outside = Path()
        outside.fillType = Path.FillType.INVERSE_WINDING
        outside.addRoundRect(0f, 0f, w.toFloat(), h.toFloat(), r, r, Path.Direction.CW)
        val q = Paint(Paint.ANTI_ALIAS_FLAG)
        q.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        cv.drawPath(outside, q)
    }
}

package dev.nonit0.orilla.ui.home

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.SystemClock
import dev.nonit0.orilla.landscape.Landscape
import dev.nonit0.orilla.scene.Falling
import dev.nonit0.orilla.scene.Scene
import dev.nonit0.orilla.ui.Painter
import dev.nonit0.orilla.ui.parts.MORPH
import dev.nonit0.orilla.ui.parts.mixed
import kotlin.math.max
import kotlin.math.min

/** Draws the sheets. When the weather or the light changes, the one on the screen turns into the next one little by little. */
internal class SheetPainter(private val context: Context) {
    /** What is on the screen, or null. */
    var shown: Sheet? = null
        private set

    // What it was before, already mixed if it was still changing
    private var before: Bitmap? = null
    /** Of that, what is in front of the sun or the moon. */
    private var frontBefore: Bitmap? = null
    private var beforeSheet: Sheet? = null
    private var start = 0L

    /** Whether the whole day is playing. */
    var playing = false

    // How much is falling right now, from 0 to 1
    private var rain = 0f
    private var snow = 0f
    private var lastDraw = 0L
    private val disc = SkyDisc()

    private val cells = Paint().apply { isFilterBitmap = false }
    private val target = Rect()
    private val bright = Points()
    private val soft = Points()

    /** Changes to [next], blending if it looks different. */
    fun morph(next: Sheet) {
        val now = shown
        val frame = now?.frame()
        if (now == null || now.scene.w != next.scene.w || now.scene.h != next.scene.h || !ValueAnimator.areAnimatorsEnabled()) { cut(next); return }
        if (frame != null && now.look != next.look) {
            val b = Bitmap.createBitmap(frame.width, frame.height, Bitmap.Config.ARGB_8888)
            blend(Canvas(b), frame, 1)
            val f = Bitmap.createBitmap(frame.width, frame.height, Bitmap.Config.ARGB_8888)
            disc.front(Canvas(f), now, frontBefore, progress(), 1)
            before = b
            frontBefore = f
            beforeSheet = now
            start = SystemClock.uptimeMillis()
        }
        shown = next
    }

    /** Changes to [next] at once. */
    fun cut(next: Sheet?) {
        shown = next
        disc.cut(next)
        before = null
        frontBefore = null
        beforeSheet = null
        rain = if (next?.raining == true) 1f else 0f
        snow = if (next?.snowing == true) 1f else 0f
    }

    /** How often it has to be drawn, in ms: at every chance while something changes, and slower the rest of the time to save battery. */
    fun pace(): Long {
        val s = shown ?: return 420
        return when {
            before != null || playing || disc.moving(s) || rain != (if (s.raining) 1f else 0f) || snow != (if (s.snowing) 1f else 0f) -> 0
            s.raining || s.snowing -> 33
            Landscape.movers(s.scene, 0.0).isNotEmpty() -> 90
            else -> 420
        }
    }

    /** The one on the screen. */
    fun draw(c: Canvas, cell: Int) {
        val s = shown ?: return
        val now = SystemClock.uptimeMillis()
        val ms = min(100, now - lastDraw)
        val change = ms / MORPH.toFloat()
        lastDraw = now
        rain = toward(rain, s.raining, change)
        snow = toward(snow, s.snowing, change)
        disc.move(s, ms, change)
        if (progress() >= 1) { before = null; frontBefore = null; beforeSheet = null }
        draw(c, s, cell, rain, snow)
    }

    /** One of the sides, which comes in while swiping. */
    fun drawSide(c: Canvas, s: Sheet, cell: Int) = draw(c, s, cell, if (s.raining) 1f else 0f, if (s.snowing) 1f else 0f, side = true)

    private fun draw(c: Canvas, s: Sheet, cell: Int, rain: Float, snow: Float, side: Boolean = false) {
        val e = s.scene
        val old = if (side) null else beforeSheet
        val seconds = SystemClock.uptimeMillis() / 1000.0
        c.drawColor(Scene.OPAQUE or if (old == null) e.pal[0] else mixed(old.scene.pal[0], e.pal[0], progress()))
        s.frame()?.let { if (side) paste(c, it, cell) else blend(c, it, cell) }
        if (side) disc.drawStill(c, s, cell) else disc.draw(c, s, frontBefore, progress(), cell)
        if (old != null) movers(c, old.scene, seconds, cell)
        val layer = if (old == null) -1 else c.saveLayerAlpha(0f, 0f, (e.w * cell).toFloat(), (e.h * cell).toFloat(), (progress() * 255).toInt())
        movers(c, e, seconds, cell)
        if (layer >= 0) c.restoreToCount(layer)
        if (rain > 0) falling(c, e, cell) { Falling.rain(e, seconds, rain, it) }
        if (snow > 0) falling(c, e, cell) { Falling.snow(e, seconds, snow, it) }
        if (!side) disc.outline(c, s, cell)
        s.front?.let { paste(c, it, cell) }
        Painter.drawTexts(context, c, e, s.snapshot, cell, e.h * cell)
    }

    private fun progress(): Float = if (before == null) 1f else min(1f, (SystemClock.uptimeMillis() - start) / MORPH.toFloat())
    private fun toward(v: Float, on: Boolean, change: Float) = if (on) min(1f, v + change) else max(0f, v - change)

    private fun blend(c: Canvas, frame: Bitmap, cell: Int) {
        val b = before
        if (b != null) { paste(c, b, cell); cells.alpha = (progress() * 255).toInt() }
        paste(c, frame, cell)
        cells.alpha = 255
    }

    private fun paste(c: Canvas, b: Bitmap, cell: Int) {
        target.set(0, 0, b.width * cell, b.height * cell)
        c.drawBitmap(b, null, target, cells)
    }

    private fun movers(c: Canvas, e: Scene, seconds: Double, cell: Int) {
        for (v in Landscape.movers(e, seconds)) Painter.paste(c, v.sprite, e.pal, v.x, v.y, cell)
    }

    private inline fun falling(c: Canvas, e: Scene, cell: Int, fall: (Falling.Cells) -> Unit) {
        bright.clear()
        soft.clear()
        fall { x, y, light -> if (y >= 0) (if (light) bright else soft).add((x + .5f) * cell, (y + .5f) * cell) }
        soft.draw(c, cell, e.pal[4])
        bright.draw(c, cell, e.pal[5])
    }

    /** Loose cells of the same color, drawn in one go. */
    private class Points {
        private var xy = FloatArray(4096)
        private var n = 0
        private val paint = Paint().apply { strokeCap = Paint.Cap.SQUARE }
        fun clear() { n = 0 }
        fun add(x: Float, y: Float) {
            if (n + 2 > xy.size) xy = xy.copyOf(xy.size * 2)
            xy[n++] = x
            xy[n++] = y
        }
        fun draw(c: Canvas, cell: Int, color: Int) {
            paint.strokeWidth = cell.toFloat()
            paint.color = Scene.OPAQUE or color
            c.drawPoints(xy, 0, n, paint)
        }
    }
}

package dev.nonit0.orilla.ui.home

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import dev.nonit0.orilla.scene.Scene
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/** The sun or the moon: it glides over the sky, behind the clouds and the landscape, instead of jumping from cell to cell. */
internal class SkyDisc {
    /** One of the two, with its center in cells and how visible it is, from 0 to 1. */
    private class Body(var sheet: Sheet, var x: Float, var y: Float, var alpha: Float)

    private var body: Body? = null
    /** The moon when the sun has just come out, or the other way around, while it fades. */
    private var leaving: Body? = null

    private val cells = Paint().apply { isFilterBitmap = false }
    private val adding = Paint().apply { isFilterBitmap = false; xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD) }
    private val box = RectF()
    private val target = RectF()
    private val circle = Path()

    fun cut(s: Sheet?) {
        body = s?.let { at(it, if (it.disc != null) 1f else 0f) }
        leaving = null
    }

    private fun at(s: Sheet, alpha: Float) = Body(s, s.scene.discX, s.scene.discY, alpha)

    /** Moves it toward where [s] has it. [ms] have gone by, which are [change] of a whole blend. */
    fun move(s: Sheet, ms: Long, change: Float) {
        var b = body ?: at(s, 0f)
        if (b.sheet.scene.night != s.scene.night) { leaving = b; b = at(s, 0f) }
        if (b.alpha == 0f) { b.x = s.scene.discX; b.y = s.scene.discY }
        else {
            val f = 1 - exp(-ms / GLIDE)
            b.x = near(b.x + (s.scene.discX - b.x) * f, s.scene.discX)
            b.y = near(b.y + (s.scene.discY - b.y) * f, s.scene.discY)
        }
        b.alpha = if (s.disc != null) min(1f, b.alpha + change) else max(0f, b.alpha - change)
        if (s.disc != null || b.alpha == 0f) b.sheet = s      // with no disc in the new one, the last one fades
        leaving?.let { it.alpha -= change; if (it.alpha <= 0) leaving = null }
        body = b
    }

    private fun near(v: Float, to: Float) = if (abs(v - to) < .05f) to else v

    /** Whether it still has some way to go toward where [s] has it. */
    fun moving(s: Sheet): Boolean {
        val b = body ?: return false
        return leaving != null || b.alpha != (if (s.disc != null) 1f else 0f) || b.alpha > 0 && (b.x != s.scene.discX || b.y != s.scene.discY)
    }

    /** Over the landscape of [s], which is [progress] of the way from another; what is in front of it, [before] and now, is drawn again on top. */
    fun draw(c: Canvas, s: Sheet, before: Bitmap?, progress: Float, cell: Int) {
        for (b in listOf(leaving, body)) if (b != null) draw(c, b, s, before, progress, cell)
    }

    /** Still, for the sides. */
    fun drawStill(c: Canvas, s: Sheet, cell: Int) { if (s.disc != null) draw(c, at(s, 1f), s, null, 1f, cell) }

    private fun draw(c: Canvas, b: Body, s: Sheet, before: Bitmap?, progress: Float, cell: Int) {
        val disc = b.sheet.disc
        if (disc == null || b.alpha <= 0) return
        place(b, cell)
        val saved = c.save()
        c.clipRect(box)
        cells.alpha = (b.alpha * 255).toInt()
        c.drawBitmap(disc, null, box, cells)
        cells.alpha = 255
        val layer = if (before != null) c.saveLayer(box, null) else -1
        front(c, s, before, progress, cell)
        if (layer >= 0) c.restoreToCount(layer)
        c.restoreToCount(saved)
    }

    /** What is in front of the disc, [progress] of the way from [before] to that of [s]. On an empty canvas, as it adds them up. */
    fun front(c: Canvas, s: Sheet, before: Bitmap?, progress: Float, cell: Int) {
        val now = s.frontFrame() ?: return
        if (before == null) { whole(c, now, cell, cells); return }
        val p = (progress * 255).toInt()
        cells.alpha = 255 - p
        whole(c, before, cell, cells)
        cells.alpha = 255
        adding.alpha = p
        whole(c, now, cell, adding)
    }

    /** A dark edge for the temperature where it passes in front of the disc, which is as light as the digits. */
    fun outline(c: Canvas, s: Sheet, cell: Int) {
        val digits = s.front ?: return
        val b = body ?: return
        val e = s.scene
        if (b.alpha <= 0 || b.x + e.sunR < e.digitsLeft() - 1 || b.y - e.sunR > e.top + e.margin + e.digitHeight() + 1) return
        place(b, cell)
        circle.rewind()
        circle.addOval(box, Path.Direction.CW)
        val saved = c.save()
        c.clipPath(circle)
        cells.colorFilter = PorterDuffColorFilter(Scene.OPAQUE or e.pal[0], PorterDuff.Mode.SRC_IN)
        cells.alpha = (b.alpha * 255).toInt()
        for (dy in -1..1) for (dx in -1..1) if (dx != 0 || dy != 0) whole(c, digits, cell, cells, dx, dy)
        cells.colorFilter = null
        cells.alpha = 255
        c.restoreToCount(saved)
    }

    private fun place(b: Body, cell: Int) {
        val r = b.sheet.scene.sunR
        box.set((b.x - r) * cell, (b.y - r) * cell, (b.x + r + 1) * cell, (b.y + r + 1) * cell)
    }

    private fun whole(c: Canvas, b: Bitmap, cell: Int, p: Paint, dx: Int = 0, dy: Int = 0) {
        target.set((dx * cell).toFloat(), (dy * cell).toFloat(), ((b.width + dx) * cell).toFloat(), ((b.height + dy) * cell).toFloat())
        c.drawBitmap(b, null, target, p)
    }

    private companion object {
        /** How lazily it follows its place, in ms: enough to hide the steps of the minutes. */
        const val GLIDE = 90f
    }
}

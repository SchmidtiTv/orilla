package dev.nonit0.orilla.ui.home

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction
import android.view.animation.DecelerateInterpolator
import dev.nonit0.orilla.R
import dev.nonit0.orilla.landscape.Landscape
import dev.nonit0.orilla.scene.Scene
import dev.nonit0.orilla.ui.Painter
import dev.nonit0.orilla.weather.Weather
import java.lang.Math.round
import java.util.concurrent.Executors
import kotlin.math.abs

/** The landscape on the full screen. The bars go through the day; swiping the landscape moves to the next screen, which is already painted. */
@SuppressLint("ViewConstructor")
class LandscapeView(c: Context, private val listener: Listener) : View(c) {
    interface Listener {
        fun onPickMinute(minute: Int)
        /** Moves to the next or the previous screen, and returns its name to read it out. */
        fun onMove(step: Int): String
        fun onAdd()
    }

    /** A painted screen: its scene, its texts and its frames, which are filled in as they get painted. */
    private class Sheet(val scene: Scene, val snapshot: Weather.Snapshot, val frames: Array<Bitmap?>)

    /** The screen on one side: what it is, what it was painted with and, once painted, its first frame. */
    private class Side { var place = PLUS; var key = ""; var sheet: Sheet? = null }

    private val sides = arrayOf(Side(), Side())
    /** How far everything has been moved with the finger. */
    private var offset = 0f
    private var slide: ValueAnimator? = null
    private var turning = false
    private var velocity: VelocityTracker? = null
    private val worker = Executors.newSingleThreadExecutor()
    @Volatile private var requested = 0
    private var snapshot: Weather.Snapshot? = null
    /** Side of a cell, in pixels. */
    private var cell = 1
    private var top = 0
    /** What is showing right now. */
    private var shown: Sheet? = null
    private var step = 0
    private val unfiltered = Paint().apply { isFilterBitmap = false }
    private val target = Rect()
    private var x0 = 0f
    private var y0 = 0f
    private var dragging = false
    private var onBars = false
    private val tick = object : Runnable {
        override fun run() {
            // With people, cars or animals it repaints more often; the rest keeps its own pace
            val now = (SystemClock.uptimeMillis() / 420).toInt()
            val moving = shown?.let { Landscape.movers(it.scene, 0.0).isNotEmpty() } ?: false
            if (moving || now != step) { step = now; invalidate() }
            postDelayed(this, if (moving) 90 else 420)
        }
    }

    init { isFocusable = true }

    fun setAnimating(on: Boolean) {
        removeCallbacks(tick)
        if (on) postDelayed(tick, 420)
    }

    fun close() { worker.shutdownNow() }

    /** Shows [f]; [topPx] is the height of the status bar. */
    fun show(f: Weather.Snapshot, cellPx: Int, topPx: Int, before: Int, after: Int) {
        snapshot = f
        cell = cellPx
        top = (topPx + cell - 1) / cell
        contentDescription = if (f.state.hasData) resources.getString(R.string.spoken_weather, f.clock, "${f.state.degrees}", f.text) else f.text
        request()
        sides[0].place = before
        sides[1].place = after
        paintSides()
    }

    override fun onSizeChanged(w: Int, h: Int, oldW: Int, oldH: Int) { request(); paintSides() }

    // ---------- painting ----------
    private fun scene(w: Int, h: Int, f: Weather.Snapshot, top: Int) = Scene(w, h, f.state, top).also { it.live = true }
    private fun Scene.frame(n: Int): Bitmap = Bitmap.createBitmap(paint(n), w, h, Bitmap.Config.ARGB_8888)

    private fun request() {
        val f = snapshot ?: return
        if (width == 0 || worker.isShutdown) return
        val mine = ++requested
        val w = width / cell + 1
        val h = height / cell
        val t = top
        worker.execute {
            if (mine != requested) return@execute     // a newer one is already waiting
            val sheet = Sheet(scene(w, h, f, t), f, arrayOfNulls(Scene.FRAMES))
            for (n in 0 until Scene.FRAMES) {
                if (n > 0 && mine != requested) return@execute
                sheet.frames[n] = sheet.scene.frame(n)
                if (n == 0) post {
                    if (!turning && !worker.isShutdown && f.state.skeleton == snapshot?.state?.skeleton) { shown = sheet; invalidate() }
                }
            }
        }
    }

    private fun paintSides() {
        val light = snapshot?.state ?: return
        if (width == 0 || worker.isShutdown) return
        val w = width / cell + 1
        val h = height / cell
        val t = top
        for (side in sides) {
            val s = side.place
            val key = if (s == PLUS) "$s $w $h $t ${Scene.palette(light)}"
                else "$s ${Weather.landscape(context, s)} $w $h $t ${System.currentTimeMillis() / (10 * Weather.MINUTE)}"
            if (key == side.key) continue
            side.key = key
            side.sheet = null
            worker.execute {
                val f = if (s == PLUS) Weather.plusSnapshot(resources, light) else now(s)
                val e = scene(w, h, f, t)
                val sheet = Sheet(e, f, arrayOf(e.frame(0)))
                post { if (key == side.key) { side.sheet = sheet; if (offset != 0f) invalidate() } }
            }
        }
    }

    private fun now(s: Int): Weather.Snapshot {
        val m = System.currentTimeMillis()
        val o = Weather.forecast(context, s)
        return Weather.snapshot(context, s, o, o?.day(m) ?: -1, -1, m)
    }

    override fun onDraw(c: Canvas) {
        shown?.let { draw(c, it, it.frames[step.mod(it.frames.size)] ?: it.frames[0], offset) }
        if (offset == 0f) return
        sides[if (offset < 0) 1 else 0].sheet?.let { draw(c, it, it.frames[0], if (offset < 0) offset + width else offset - width) }
    }

    private fun draw(c: Canvas, sheet: Sheet, b: Bitmap?, x: Float) {
        val e = sheet.scene
        val saved = c.save()
        c.translate(round(x).toFloat(), 0f)
        c.clipRect(0, 0, width, height)
        c.drawColor(Scene.OPAQUE or e.pal[0])
        target.set(0, 0, e.w * cell, e.h * cell)
        if (b != null) c.drawBitmap(b, null, target, unfiltered)
        for (v in Landscape.movers(e, SystemClock.uptimeMillis() / 1000.0)) Painter.paste(c, v.sprite, e.pal, v.x, v.y, cell)
        Painter.drawTexts(context, c, e, sheet.snapshot, cell, e.h * cell)
        c.restoreToCount(saved)
    }

    // ---------- moving to the next screen ----------
    private fun slideTo(x: Float, ms: Long, done: () -> Unit = {}) {
        slide = ValueAnimator.ofFloat(offset, x).apply {
            duration = ms
            interpolator = DecelerateInterpolator()
            addUpdateListener { offset = it.animatedValue as Float; invalidate() }
            addListener(object : AnimatorListenerAdapter() { override fun onAnimationEnd(a: Animator) = done() })
            start()
        }
    }

    private fun release(dx: Float, v: Float) {
        val fast = abs(v) > 400 * resources.displayMetrics.density && (v < 0) == (dx < 0)
        if (dx == 0f || abs(dx) <= width / 3f && !fast) { slideTo(0f, 150); return }
        val step = if (dx < 0) 1 else -1
        turning = true
        slideTo(-step * width.toFloat(), 200) {
            // The one next to it becomes the middle one, with no gap while its other frames are painted
            requested++
            shown = sides[if (step > 0) 1 else 0].sheet
            offset = 0f
            turning = false
            invalidate()
            @Suppress("DEPRECATION")
            announceForAccessibility(listener.onMove(step))
        }
    }

    // ---------- touch ----------
    private fun minuteAt(x: Float, e: Scene): Int = (round((x / cell - e.margin) / (e.w - 2 * e.margin) * 144) * 10).coerceIn(0, 1430)

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val scene = shown?.scene
        val state = snapshot?.state
        if (scene == null || state == null) return super.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (turning) return false
                slide?.cancel()
                x0 = e.rawX - offset
                y0 = e.y
                dragging = false
                velocity?.recycle()
                velocity = VelocityTracker.obtain()
                track(e)
                onBars = state.temps != null && y0 > (scene.ground + 2) * cell
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = e.rawX - x0
                track(e)
                if (!dragging && abs(dx) > ViewConfiguration.get(context).scaledTouchSlop && abs(dx) > abs(e.y - y0)) {
                    dragging = true
                    parent.requestDisallowInterceptTouchEvent(true)
                }
                if (dragging && onBars) listener.onPickMinute(minuteAt(e.x, scene))
                else if (dragging) { offset = dx.coerceIn(-width.toFloat(), width.toFloat()); invalidate() }
            }
            MotionEvent.ACTION_CANCEL -> if (offset != 0f) release(0f, 0f)
            MotionEvent.ACTION_UP -> when {
                dragging && !onBars -> {
                    track(e)
                    velocity?.computeCurrentVelocity(1000)
                    release(offset, velocity?.xVelocity ?: 0f)
                }
                offset != 0f -> release(0f, 0f)
                !dragging && onBars -> { listener.onPickMinute(minuteAt(e.x, scene) / 60 * 60); performClick() }
                !dragging && state.skeleton -> performClick()
            }
        }
        return true
    }

    /** Velocity is measured in screen coordinates, like the drag. */
    private fun track(e: MotionEvent) {
        val x = MotionEvent.obtain(e)
        x.setLocation(e.rawX, e.rawY)
        velocity?.addMovement(x)
        x.recycle()
    }

    private fun isPlus() = snapshot?.state?.skeleton == true

    override fun performClick(): Boolean {
        if (isPlus()) listener.onAdd()
        return super.performClick()
    }

    // ---------- with a screen reader or a keyboard it moves hour by hour ----------
    override fun onInitializeAccessibilityNodeInfo(i: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(i)
        if (isPlus()) { i.className = "android.widget.Button"; i.addAction(AccessibilityAction.ACTION_CLICK); return }
        i.className = "android.widget.SeekBar"
        i.addAction(AccessibilityAction.ACTION_SCROLL_FORWARD)
        i.addAction(AccessibilityAction.ACTION_SCROLL_BACKWARD)
    }

    override fun performAccessibilityAction(a: Int, b: Bundle?): Boolean = when {
        a == AccessibilityNodeInfo.ACTION_CLICK && isPlus() -> performClick()
        a == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> moveHour(1)
        a == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> moveHour(-1)
        else -> super.performAccessibilityAction(a, b)
    }

    override fun onKeyDown(k: Int, e: KeyEvent): Boolean = when {
        isPlus() && (k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_DPAD_CENTER) -> performClick()
        k == KeyEvent.KEYCODE_DPAD_RIGHT -> moveHour(1)
        k == KeyEvent.KEYCODE_DPAD_LEFT -> moveHour(-1)
        else -> super.onKeyDown(k, e)
    }

    private fun moveHour(d: Int): Boolean {
        val state = snapshot?.state ?: return false
        if (state.temps == null) return false
        listener.onPickMinute((state.hour + d).coerceIn(0, 23) * 60)
        return true
    }

    companion object {
        /** Instead of a place, the screen for adding one. */
        const val PLUS = -1
    }
}

package dev.nonit0.orilla.ui.home

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction
import android.view.animation.DecelerateInterpolator
import dev.nonit0.orilla.R
import dev.nonit0.orilla.scene.Scene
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
        fun onUpdate()
    }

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
    private val painter = SheetPainter(c)
    private var animating = false
    private var x0 = 0f
    private var y0 = 0f
    private var dragging = false
    private var onBars = false
    private val tick = object : Runnable {
        override fun run() {
            invalidate()
            postOnAnimationDelayed(this, painter.pace())
        }
    }

    init { isFocusable = true }

    fun setAnimating(on: Boolean) {
        animating = on
        removeCallbacks(tick)
        if (on) postOnAnimation(tick)
    }

    fun close() {
        removeCallbacks(tick)
        // Without listeners, because when cancelled it also says that it has arrived at the next screen
        slide?.removeAllListeners()
        slide?.cancel()
        stopTracking()
        worker.shutdownNow()
    }

    /** Shows [f]; [topPx] is the height of the status bar. */
    fun show(f: Weather.Snapshot, cellPx: Int, topPx: Int, before: Int, after: Int, playing: Boolean) {
        snapshot = f
        painter.playing = playing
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
    private fun request() {
        val f = snapshot ?: return
        if (width == 0 || worker.isShutdown) return
        val mine = ++requested
        val w = width / cell + 1
        val h = height / cell
        val t = top
        worker.execute {
            if (mine != requested) return@execute     // a newer one is already waiting
            val sheet = Sheet(w, h, f, t)
            sheet.paintFirst()
            post { if (!turning && !worker.isShutdown && f.state.skeleton == snapshot?.state?.skeleton) show(sheet) }
            sheet.paintRest { mine == requested }
        }
    }

    private fun show(sheet: Sheet) {
        painter.morph(sheet)
        setAnimating(animating)     // it may have to go faster now
        invalidate()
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
                else "$s ${Weather.placeName(context, s)} ${Weather.landscape(context, s)} $w $h $t ${System.currentTimeMillis() / (10 * Weather.MINUTE)}"
            if (key == side.key) continue
            side.key = key
            side.sheet = null
            worker.execute {
                val f = if (s == PLUS) Weather.plusSnapshot(resources, light) else now(s)
                val sheet = Sheet(w, h, f, t)
                sheet.paintFirst()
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
        at(c, offset) { painter.draw(c, cell) }
        if (offset == 0f) return
        sides[if (offset < 0) 1 else 0].sheet?.let { at(c, if (offset < 0) offset + width else offset - width) { painter.drawSide(c, it, cell) } }
    }

    private inline fun at(c: Canvas, x: Float, draw: () -> Unit) {
        val saved = c.save()
        c.translate(round(x).toFloat(), 0f)
        c.clipRect(0, 0, width, height)
        draw()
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
            painter.cut(sides[if (step > 0) 1 else 0].sheet)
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
        val scene = painter.shown?.scene
        val state = snapshot?.state
        if (scene == null || state == null) return super.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (turning) return false
                slide?.cancel()
                x0 = e.rawX - offset
                y0 = e.y
                dragging = false
                stopTracking()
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
            MotionEvent.ACTION_CANCEL -> { stopTracking(); if (offset != 0f) release(0f, 0f) }
            MotionEvent.ACTION_UP -> {
                track(e)
                velocity?.computeCurrentVelocity(1000)
                val speed = velocity?.xVelocity ?: 0f
                stopTracking()
                when {
                    dragging && !onBars -> release(offset, speed)
                    offset != 0f -> release(0f, 0f)
                    !dragging && onBars -> { listener.onPickMinute(minuteAt(e.x, scene) / 60 * 60); performClick() }
                    !dragging && isButton() -> performClick()
                }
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

    private fun stopTracking() { velocity?.recycle(); velocity = null }

    private fun isPlus() = snapshot?.state?.skeleton == true
    /** Without a weather to go through, all of it is a button: to add a place or to try the download again. */
    private fun isButton() = snapshot?.state?.hasData == false

    override fun performClick(): Boolean {
        if (isPlus()) listener.onAdd() else if (isButton()) listener.onUpdate()
        return super.performClick()
    }

    // ---------- with a screen reader or a keyboard it moves hour by hour ----------
    override fun onInitializeAccessibilityNodeInfo(i: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(i)
        if (isButton()) { i.className = "android.widget.Button"; i.addAction(AccessibilityAction.ACTION_CLICK); return }
        i.className = "android.widget.SeekBar"
        i.addAction(AccessibilityAction.ACTION_SCROLL_FORWARD)
        i.addAction(AccessibilityAction.ACTION_SCROLL_BACKWARD)
    }

    override fun performAccessibilityAction(a: Int, b: Bundle?): Boolean = when {
        a == AccessibilityNodeInfo.ACTION_CLICK && isButton() -> performClick()
        a == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> moveHour(1)
        a == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> moveHour(-1)
        else -> super.performAccessibilityAction(a, b)
    }

    override fun onKeyDown(k: Int, e: KeyEvent): Boolean = when {
        isButton() && (k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_DPAD_CENTER) -> performClick()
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

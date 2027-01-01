package dev.nonit0.orilla.ui.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Picture
import android.os.SystemClock
import dev.nonit0.orilla.landscape.Landscape
import dev.nonit0.orilla.scene.Scene
import dev.nonit0.orilla.ui.Painter
import dev.nonit0.orilla.weather.Weather

/** A painted screen: its scene, its texts and its frames, which are filled in as they get painted. */
internal class Sheet(width: Int, height: Int, val snapshot: Weather.Snapshot, top: Int) {
    val scene = Scene(width, height, snapshot.state, top).also { it.live = true }
    val raining = scene.state.sky == Scene.RAIN || scene.state.sky == Scene.STORM
    val snowing = scene.state.sky == Scene.SNOW
    private val frames = arrayOfNulls<Bitmap>(Scene.FRAMES)
    /** Of each frame, what is in front of the sun or the moon. */
    private val fronts = arrayOfNulls<Bitmap>(Scene.FRAMES)
    /** The sun or the moon, if it can be seen. */
    var disc: Bitmap? = null
        private set
    /** The frame of the moment it was painted, which is ready before the others. */
    private val first = step().mod(Scene.FRAMES)
    /** The temperature and the mark of the hour, apart from the landscape: they do not blend, so that they can always be read. */
    var front: Bitmap? = null
        private set

    /** Two sheets with the same look can replace each other without it being noticed. */
    val look = with(scene.state) { listOf(Scene.palette(this), sky, dayPart, scene.landscape, city, scene.frozen, skeleton) } + Landscape.sunnySides(scene)

    /** Not on the main thread. */
    fun paintFirst() {
        paint(first)
        if (scene.hasDisc) disc = bitmap(scene.paintDisc(), 2 * scene.sunR + 1, 2 * scene.sunR + 1)
        if (scene.state.hasData) front = bitmap(scene.paintFront())
    }

    fun paintRest(goOn: () -> Boolean) {
        for (n in frames.indices) if (frames[n] == null) { if (!goOn()) return; paint(n) }
    }

    private fun paint(n: Int) {
        val px = scene.paint(n)
        fronts[n] = scene.ahead(px)?.let { bitmap(it) }
        frames[n] = bitmap(px)
    }

    fun frame(): Bitmap? = frames[now()]
    fun frontFrame(): Bitmap? = fronts[now()]
    private fun now() = step().mod(Scene.FRAMES).let { if (frames[it] != null) it else first }

    private var texts: Picture? = null
    private var textsCell = 0

    /** The texts, laid out only once: they do not change while the sheet is on the screen. */
    fun texts(c: Context, cell: Int): Picture {
        texts?.let { if (textsCell == cell) return it }
        val p = Picture()
        Painter.drawTexts(c, p.beginRecording(scene.w * cell, scene.h * cell), scene, snapshot, cell, scene.h * cell)
        p.endRecording()
        texts = p
        textsCell = cell
        return p
    }

    private fun bitmap(px: IntArray, w: Int = scene.w, h: Int = scene.h) = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)

    companion object {
        /** Which frame it is time for. */
        fun step(): Int = (SystemClock.uptimeMillis() / 420).toInt()
    }
}

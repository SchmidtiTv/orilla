package dev.nonit0.orilla.ui.home

import android.graphics.Bitmap
import android.os.SystemClock
import dev.nonit0.orilla.scene.Scene
import dev.nonit0.orilla.weather.Weather

/** A painted screen: its scene, its texts and its frames, which are filled in as they get painted. */
internal class Sheet(width: Int, height: Int, val snapshot: Weather.Snapshot, top: Int) {
    val scene = Scene(width, height, snapshot.state, top).also { it.live = true }
    val raining = scene.state.sky == Scene.RAIN || scene.state.sky == Scene.STORM
    val snowing = scene.state.sky == Scene.SNOW
    private val frames = arrayOfNulls<Bitmap>(Scene.FRAMES)
    /** The frame of the moment it was painted, which is ready before the others. */
    private val first = step().mod(Scene.FRAMES)
    /** The temperature and the mark of the hour, apart from the landscape: they do not blend, so that they can always be read. */
    var front: Bitmap? = null
        private set

    /** Two sheets with the same look can replace each other without it being noticed. */
    val look = with(scene.state) { listOf(Scene.palette(this), sky, dayPart, landscape, skeleton) }

    /** Not on the main thread. */
    fun paintFirst() {
        frames[first] = bitmap(scene.paint(first))
        if (scene.state.hasData) front = bitmap(scene.paintFront())
    }

    fun paintRest(goOn: () -> Boolean) {
        for (n in frames.indices) if (frames[n] == null) { if (!goOn()) return; frames[n] = bitmap(scene.paint(n)) }
    }

    fun frame(): Bitmap? = frames[step().mod(Scene.FRAMES)] ?: frames[first]

    private fun bitmap(px: IntArray) = Bitmap.createBitmap(px, scene.w, scene.h, Bitmap.Config.ARGB_8888)

    companion object {
        /** Which frame it is time for. */
        fun step(): Int = (SystemClock.uptimeMillis() / 420).toInt()
    }
}

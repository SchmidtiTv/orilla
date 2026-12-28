import dev.nonit0.orilla.scene.Scene
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.PI
import kotlin.math.cos

/** Generates the icon and the previews of the widget picker. */
object Assets {
    @JvmStatic
    fun main(a: Array<String>) {
        val e = Scene.State()
        e.sky = Scene.CLEAR
        e.dayPart = Scene.MORNING
        e.hour = 10
        e.progress = .3f
        e.degrees = 15
        e.temps = sampleTemps()
        e.wet = BooleanArray(24)
        save(e, 195, 205, 3, 0, 0, 195, 205, a[0] + "/preview.png")
        save(e, 184, 90, 3, 0, 0, 184, 90, a[0] + "/preview_wide.png")
        save(e, 115, 125, 4, 0, 0, 115, 125, a[0] + "/preview_small.png")
        e.hasData = false
        e.temps = null
        save(e, 195, 205, 2, 20, 18, 96, 96, a[0] + "/icon_background.png")
    }

    /** Saves the part of the scene that starts at [x0], [y0], enlarged [s] times. */
    private fun save(e: Scene.State, w: Int, h: Int, s: Int, x0: Int, y0: Int, width: Int, height: Int, f: String) {
        val p = Scene(w, h, e).paint(1)
        val b = BufferedImage(width * s, height * s, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until height * s) for (x in 0 until width * s) b.setRGB(x, y, p[(y0 + y / s) * w + x0 + x / s])
        ImageIO.write(b, "png", File(f))
    }
}

/** A made-up day: 4° at 3:00 and 16° at 15:00. */
internal fun sampleTemps() = FloatArray(24) { 10 - 6 * cos((it - 3) * PI / 12).toFloat() }

/** Pastes the pixels of a scene of width [w] at [x0], [y0], enlarged [s] times. */
internal fun BufferedImage.paste(p: IntArray, w: Int, s: Int, x0: Int, y0: Int) {
    for (y in 0 until p.size / w * s) for (x in 0 until w * s) setRGB(x0 + x, y0 + y, p[y / s * w + x / s])
}

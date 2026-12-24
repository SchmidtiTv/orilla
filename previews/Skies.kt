import dev.nonit0.orilla.scene.Scene
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** Sheet with the lake under twelve skies. */
object Skies {
    private class Look(val sky: Int, val dayPart: Int, val hour: Int, val progress: Float, val degrees: Int)

    private val LOOKS = arrayOf(
        Look(Scene.CLEAR, Scene.DAWN, 8, .03f, 7), Look(Scene.CLEAR, Scene.MORNING, 10, .3f, 15), Look(Scene.CLOUDS, Scene.DAY, 13, .5f, 17),
        Look(Scene.CLEAR, Scene.SUNSET, 18, .96f, 12), Look(Scene.CLEAR, Scene.NIGHT, 22, .35f, 8), Look(Scene.RAIN, Scene.DAY, 15, .6f, 14),
        Look(Scene.OVERCAST, Scene.DAY, 12, .5f, 10), Look(Scene.FOG, Scene.MORNING, 9, .2f, 3), Look(Scene.SNOW, Scene.DAY, 11, .4f, -2),
        Look(Scene.STORM, Scene.NIGHT, 3, .5f, 9), Look(Scene.CLOUDS, Scene.NIGHT, 4, .6f, -11), Look(Scene.CLEAR, Scene.DAY, 14, .7f, 26),
    )

    @JvmStatic
    fun main(a: Array<String>) {
        val w = 195
        val h = 205
        val s = 3
        val o = BufferedImage(w * s * 4 + 30, h * s * 3 + 20, BufferedImage.TYPE_INT_RGB)
        for ((i, c) in LOOKS.withIndex()) {
            val e = Scene.State()
            e.sky = c.sky
            e.dayPart = c.dayPart
            e.hour = c.hour
            e.progress = c.progress
            e.degrees = c.degrees
            e.phase = if (i == 4) .45f else .2f
            e.temps = sampleTemps()
            e.wet = BooleanArray(24) { it in 15..16 }
            val p = Scene(w, if (i == 11) 95 else h, e).paint(if (i % 4 == 1) 1 else 2)
            o.paste(p, w, s, i % 4 * (w * s + 10), i / 4 * (h * s + 10))
        }
        ImageIO.write(o, "png", File(a[0]))
    }
}

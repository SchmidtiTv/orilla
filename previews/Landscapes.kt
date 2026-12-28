import dev.nonit0.orilla.landscape.Landscape
import dev.nonit0.orilla.scene.Scene
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** Sheet with the landscapes (rows) under several skies (columns) and in the three sizes, plus the 2×2 of phones with a low grid. */
object Landscapes {
    /** Sky, part of the day, hour, progress and degrees. */
    private class Look(val sky: Int, val dayPart: Int, val hour: Int, val progress: Float, val degrees: Int)

    private val LOOKS = arrayOf(
        Look(Scene.CLEAR, Scene.MORNING, 10, .3f, 15), Look(Scene.CLEAR, Scene.SUNSET, 18, .96f, 14), Look(Scene.CLEAR, Scene.NIGHT, 22, .35f, 8),
        Look(Scene.RAIN, Scene.DAY, 15, .6f, 10), Look(Scene.SNOW, Scene.DAY, 11, .4f, -1),
    )

    @JvmStatic
    fun main(a: Array<String>) {
        val s = 2
        val sizes = List(5) { 195 to 205 } + listOf(184 to 90, 115 to 125, 97 to 97, 89 to 89, 80 to 72)
        val row = 205 * s + 8
        val o = BufferedImage(sizes.sumOf { it.first * s + 8 }, row * Landscape.COUNT, BufferedImage.TYPE_INT_RGB)
        for (f in 0 until Landscape.COUNT) {
            var left = 0
            for ((i, size) in sizes.withIndex()) {
                val c = LOOKS[i % 5]
                val e = Scene.State()
                e.landscape = f
                e.tropical = i == 3 || i == 6
                e.sky = c.sky
                e.dayPart = c.dayPart
                e.hour = c.hour
                e.progress = c.progress
                e.degrees = c.degrees
                e.temps = sampleTemps()
                e.wet = BooleanArray(24)
                val (w, h) = size
                o.paste(Scene(w, h, e).paint(1), w, s, left, f * row)
                left += w * s + 8
            }
        }
        ImageIO.write(o, "png", File(a[0]))
    }
}

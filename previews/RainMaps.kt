import dev.nonit0.orilla.scene.RainMap
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.hypot
import kotlin.math.sin

/** A made-up rain map by day (above) and at night, in millimeters and in percent. */
object RainMaps {
    @JvmStatic
    fun main(a: Array<String>) {
        val side = 96
        val s = 4
        // Sea on the left and mountains on the right; the lower right corner has no data, which has to look hatched and not like a zero
        fun grid(value: (x: Int, y: Int) -> Double) = FloatArray(RainMap.POINTS) { value(it % RainMap.N, it / RainMap.N).toFloat() }
        fun rain(value: (distance: Double) -> Double) = grid { x, y -> if (x >= 5 && y >= 5) Double.NaN else value(hypot(x - 2.6, y - 3.1)) }
        val relief = grid { x, y -> if (x < 2) 0.0 else (x - 1.5) * 260 + sin(y * .9) * 140 }
        val mm = rain { maxOf(0.0, 9 - it * 3.1) }
        val chance = rain { (100 - it * 24).coerceIn(0.0, 100.0) }
        val o = BufferedImage((side * s + 12) * 3, (side * s + 12) * 2, BufferedImage.TYPE_INT_RGB)
        for ((row, palette) in intArrayOf(5, 6).withIndex()) {
            val top = row * (side * s + 12)
            o.paste(RainMap.paint(side, relief, mm, false, palette, 1), side, s, 0, top)
            o.paste(RainMap.paint(side, relief, chance, true, palette, 3), side, s, side * s + 12, top)
            o.paste(RainMap.paint(side, null, mm, false, palette, 5), side, s, 2 * (side * s + 12), top)
        }
        ImageIO.write(o, "png", File(a[0]))
    }
}

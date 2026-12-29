import dev.nonit0.orilla.scene.Drawings
import dev.nonit0.orilla.scene.Scene
import dev.nonit0.orilla.scene.Sprite
import dev.nonit0.orilla.weather.Astronomy
import java.awt.image.BufferedImage
import java.io.File
import java.util.Date
import javax.imageio.ImageIO

/** Sheet with all the small drawings, and a check of the moon. */
object SpriteSheet {
    private const val W = 1500
    private const val H = 1250
    private const val SCALE = 5
    private val sheet = BufferedImage(W, H, BufferedImage.TYPE_INT_RGB)
    private val pal = Scene.pal(Scene.State().apply { dayPart = Scene.DAY })
    private var left = 10
    private var top = 10
    private var tallest = 0

    private fun add(c: Sprite) {
        if (left + c.w * SCALE > W - 10) { left = 10; top += tallest + 14; tallest = 0 }
        for (y in 0 until c.h * SCALE) for (x in 0 until c.w * SCALE) {
            val v = c.t[y / SCALE * c.w + x / SCALE]
            if (v >= 0 && top + y < H) sheet.setRGB(left + x, top + y, pal[v])
        }
        left += c.w * SCALE + 14
        tallest = maxOf(tallest, c.h * SCALE)
    }

    @JvmStatic
    fun main(a: Array<String>) {
        for (y in 0 until H) for (x in 0 until W) sheet.setRGB(x, y, pal[Scene.PANEL])
        for (k in intArrayOf(0, 2, 3, 45, 61, 71, 95)) {
            add(Drawings.weather(k, false))
            if (k < 3) add(Drawings.weather(k, true))
        }
        add(Drawings.play(5)); add(Drawings.pause(5)); add(Drawings.pin(5)); add(Drawings.drop(4))
        for (i in 0 until 5) add(Drawings.cat(i, false, i % 4))
        add(Drawings.moon(.5f)); add(Drawings.moon(.2f))
        add(Drawings.sunPath(170, .355f, .74f, .55f))
        add(Drawings.steps(11, 3)); add(Drawings.steps(5, 2)); add(Drawings.jar(.61f, 0)); add(Drawings.compass(30f))
        add(Drawings.barometer(.6f))
        for (p in intArrayOf(0, 33, 34, 66, 67, 98)) add(Drawings.cloudiness(p.toDouble(), null))
        for (p in intArrayOf(10, 50, 90)) for (i in 0 until 8) add(Drawings.cloudiness(p.toDouble(), i / 8f))
        add(Drawings.rainGauge(3.0, 80.0, 0)); add(Drawings.ridges(11.0)); add(Drawings.ridges(48.0)); add(Drawings.range(50, .2f, .8f, .5f))
        ImageIO.write(sheet, "png", File(a[0]))
        val day = 86_400_000L
        for (i in 0 until 3) {
            val d = 1797980400000L + i * day
            val r = Astronomy.moon(d, d + day, 40.42, -3.70)
            val f = Astronomy.phase(d + day / 2)
            println("Madrid: moon rises ${Date(r[0])}, sets ${Date(r[1])}, phase ${Astronomy.phaseIndex(f)} of 8 ($f)")
        }
    }
}

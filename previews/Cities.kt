import dev.nonit0.orilla.cityart.City
import dev.nonit0.orilla.landscape.Landscape
import dev.nonit0.orilla.scene.Scene
import java.awt.Font
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO

/**
 * Checks how cities are found and when water freezes, and then draws every city (rows) under several skies, with the size it has
 * in the app and in the widgets. The last two rows are the lake, which freezes, and the coast, which does not.
 */
object Cities {
    private class Look(val sky: Int, val dayPart: Int, val hour: Int, val progress: Float, val degrees: Int)
    private class Size(val w: Int, val h: Int, val top: Int, val look: Look)

    private val NOON = Look(Scene.CLEAR, Scene.DAY, 13, .5f, 21)
    private val SUNSET = Look(Scene.CLEAR, Scene.SUNSET, 18, .96f, 17)
    private val NIGHT = Look(Scene.CLEAR, Scene.NIGHT, 22, .35f, 12)
    private val RAIN = Look(Scene.RAIN, Scene.DAY, 15, .6f, 14)
    private val SNOW = Look(Scene.SNOW, Scene.DAY, 11, .4f, -4)
    private val SIZES = listOf(NOON, SUNSET, NIGHT, RAIN, SNOW).map { Size(180, 234, 17, it) } +
        listOf(Size(195, 205, 0, NOON), Size(184, 90, 0, SUNSET), Size(115, 125, 0, NIGHT), Size(97, 97, 0, NOON), Size(80, 72, 0, NOON))

    @JvmStatic
    fun main(a: Array<String>) {
        checkPlaces()
        checkFreezing()
        draw(File(a[0]))
    }

    private fun checkPlaces() {
        fun saved(degrees: Double) = "%.2f".format(Locale.ROOT, degrees).toDouble()
        for (c in City.entries) check(City.at(saved(c.lat), saved(c.lon)) == c) { "$c is not found at its own place" }
        check(City.at(48.80, 2.13) == City.PARIS) { "Versailles should be Paris" }
        check(City.at(40.42, -3.70) == null) { "Madrid has no scene of its own" }
        check(City.at(35.44, 139.64) == null) { "Yokohama is too far from Tokyo" }
        check(City.at(.0, .0) == null) { "There is nothing at 0, 0" }
        check(City.entries.count { it.freshWater } == 19 && City.entries.size == 31) { "19 of the 31 cities have fresh water" }
    }

    private fun checkFreezing() {
        check(Scene.freezes(Scene.SNOW, .0) && Scene.freezes(Scene.SNOW, -12.0)) { "Snow at 0 °C or less freezes" }
        check(Scene.freezes(Scene.SNOW, .4)) { "0.4 °C is shown as 0°" }
        check(!Scene.freezes(Scene.SNOW, 1.0) && !Scene.freezes(Scene.SNOW, Double.NaN)) { "Not above 0 °C, nor without data" }
        check(!Scene.freezes(Scene.RAIN, -3.0) && !Scene.freezes(Scene.CLEAR, -20.0)) { "Only when it snows" }
        for (c in City.entries) check(scene(c, Landscape.LANDMARK, SIZES[4]).frozen == c.freshWater) { "$c" }
        check(scene(null, Landscape.LAKE, SIZES[4]).frozen && !scene(null, Landscape.COAST, SIZES[4]).frozen) { "The lake freezes and the sea does not" }
    }

    private fun scene(city: City?, landscape: Int, z: Size): Scene {
        val e = Scene.State()
        e.landscape = landscape
        e.city = city
        e.fallback = Landscape.CITY
        e.sky = z.look.sky
        e.dayPart = z.look.dayPart
        e.hour = z.look.hour
        e.progress = z.look.progress
        e.degrees = z.look.degrees
        e.freezing = Scene.freezes(e.sky, e.degrees.toDouble())
        e.temps = sampleTemps()
        e.wet = BooleanArray(24)
        return Scene(z.w, z.h, e, z.top)
    }

    private fun draw(file: File) {
        val s = 2
        val row = SIZES.maxOf { it.h } * s + 8
        val rows = City.entries.map { it to Landscape.LANDMARK } + listOf(null to Landscape.LAKE, null to Landscape.COAST)
        val o = BufferedImage(SIZES.sumOf { it.w * s + 8 }, row * rows.size, BufferedImage.TYPE_INT_RGB)
        val g = o.createGraphics()
        g.font = Font.createFont(Font.TRUETYPE_FONT, File("res/font/pixel.ttf")).deriveFont(14f * s)
        for ((f, r) in rows.withIndex()) {
            var left = 0
            for (z in SIZES) {
                val e = scene(r.first, r.second, z)
                o.paste(e.paint(1), z.w, s, left, f * row)
                // More or less where the app writes the name
                if (!e.narrow) for ((d, tone) in listOf(1 to 0, 0 to 5)) {
                    g.color = Color(e.pal[tone])
                    g.drawString(r.first?.name ?: "-", left + e.margin * s + d * s, f * row + (z.top + e.margin + (if (z.top > 0) 8 else 27) + d) * s)
                }
                left += z.w * s + 8
            }
        }
        ImageIO.write(o, "png", file)
    }
}

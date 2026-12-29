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
        icon(File(a[0]))
    }

    private fun icon(directory: File) {
        val sky = BufferedImage(36, 36, BufferedImage.TYPE_INT_RGB)
        val weather = BufferedImage(36, 36, BufferedImage.TYPE_INT_ARGB)
        val silhouette = BufferedImage(36, 36, BufferedImage.TYPE_INT_ARGB)
        val colors = mapOf(
            'y' to 0xffdc55, 'o' to 0xffa43c, 'w' to 0xfffef5,
            'b' to 0xc3e6f4, 's' to 0x78b6db
        )
        val sprite = listOf(
            "......yy..............",
            "......yy..............",
            "..y........y..........",
            "......................",
            ".....yyyy.............",
            "....yyyyyy............",
            "...yyyyyyyy...........",
            "yy.yyyyyyooowww.......",
            "yy.yyyyyooowwwww......",
            "...oyyyooowwwwwww.....",
            "....ooowwwwwwwwww.....",
            ".....wwwwwwwwwwwww....",
            "....wwwwwwwwwwwwwww...",
            "...wwwwwwwwwwwwwwwww..",
            "..wwwwwwwwwwwwwwwwww..",
            "..wwwwwwwwwwwwwwwwwb..",
            "..bwwwwwwwwwwwwwwwbb..",
            "...bbbbbbbbbbbbbbbb...",
            "....ssssssssssssss...."
        )
        for (y in 0 until 36) for (x in 0 until 36) {
            sky.setRGB(x, y, when {
                y < 12 -> 0x287bb9
                y < 21 -> 0x328fc6
                else -> 0x40a3ce
            })
        }
        sprite.forEachIndexed { y, row ->
            row.forEachIndexed pixelLoop@ { x, pixel ->
                val color = colors[pixel] ?: return@pixelLoop
                weather.setRGB(x + 7, y + 9, color or (0xff shl 24))
                silhouette.setRGB(x + 7, y + 9, -1)
            }
        }
        // Enlarge the pixels before Android scales the layers for the launcher.
        for ((name, layer) in mapOf("background" to sky, "foreground" to weather, "monochrome" to silhouette)) {
            val enlarged = BufferedImage(432, 432, BufferedImage.TYPE_INT_ARGB)
            enlarged.paste(layer.getRGB(0, 0, 36, 36, null, 0, 36), 36, 12, 0, 0)
            ImageIO.write(enlarged, "png", File(directory, "icon_$name.png"))
        }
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

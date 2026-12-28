package dev.nonit0.orilla.landscape

import dev.nonit0.orilla.scene.Scene
import java.lang.Math.round
import kotlin.math.floor

// Caravan of the desert

private val CAMEL = arrayOf(
    ".cc..................",
    "cccc.......rr........",
    "ccdcc.....rrrr.......",
    "...cc....rrrrrr......",
    "...cc...crrrrrrc.....",
    "...ccc.ccrrrrrrccc...",
    "....cccccccrrccccccc.",
    ".....ccccccccccccccdc",
    "......cccccccccccccdd",
    ".......ccccccccccccd.",
    ".......cc.dd...cc.dd.",
    ".......cc.dd...cc.dd.",
)
private val CAMEL_STRIDING = arrayOf("......cc..dd..cc...dd", "......cc..dd..cc...dd", ".....cc....d.cc.....d", ".....cc....d.cc.....d")
private val CAMEL_STANDING = Array(4) { ".......c..d....c..d.." }

internal fun camels(s: Scene, t: Double, app: Boolean): List<Mover> {
    val y = (s.horizon + round(s.depth * .56f)).toFloat()
    val blanket = if (s.night) intArrayOf(Scene.DARK_RED, 3, Scene.CAT_DARK) else intArrayOf(Scene.RED, Scene.RAIN_BLUE, Scene.SUN)
    val p = (s.w + 30).toFloat()
    return List(if (s.w > 150) 3 else 2) { i ->
        val x = if (app) wrap(s.w * .42f + i * 27 - t * 5, p) - 24 else s.w * .30f + i * 27
        val striding = floor(if (app) t * 2 + i else t * 4 + i).toInt() % 2 == 0
        val tones = intArrayOf(Scene.CAT_DARK, blanket[i], if (s.night) 1 else Scene.DARK_RED)
        Mover(sprite(false, "crd", tones, CAMEL + (if (striding) CAMEL_STRIDING else CAMEL_STANDING)), x, y)
    }
}

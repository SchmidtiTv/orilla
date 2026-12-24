package dev.nonit0.orilla.landscape

import dev.nonit0.orilla.scene.Scene
import java.lang.Math.round

// Goats of the meadow

private val GRAZING = arrayOf(
    "........................",
    "........................",
    "......................W.",
    ".....................WW.",
    "......ccWWWWWWWWWWWWWW..",
    ".....cccWWWWWWWWWWWWWWg.",
    "....ccccWWWWWWWWWWWWWWg.",
    ".h.ccccgWWWWWWWWWWWWWWg.",
    "hh.cccggWWWWWWWWWWWWWWg.",
    "h.hccc..gWWWWWWWWWWWgg..",
    "hhcccee.gWWggggggggWWg..",
    ".ccccc..WW.gg.....WWgg..",
    "cdccc...WW.gg.....W..gg.",
    "cccc....WW.gg.....WW.gg.",
    ".Wb.....WW.gg.....WW.gg.",
    "..b.....kk.kk.....kk.kk.",
)
private val LOOKING = arrayOf(
    ".....hh.................",
    "....h.hh................",
    "...hh..h................",
    "...hhcc.................",
    "..ccccee................",
    ".cdcccce.............W..",
    "ccccccc..............WW.",
    ".ccccccWWWWWWWWWWWWWWW..",
    "..bcccccWWWWWWWWWWWWWWg.",
    "..b.ccccWWWWWWWWWWWWWWg.",
    ".....cccWWWWWWWWWWWWWWg.",
    "......cgWWWWWWWWWWWWWWg.",
    ".......ggWWWWWWWWWWWgg..",
    "........gWWggggggggWWg..",
    "........WW.gg.....WWgg..",
    "........WW.gg.....W..gg.",
    "........WW.gg.....WW.gg.",
    "........WW.gg.....WW.gg.",
    "........kk.kk.....kk.kk.",
)
private val WALKING = arrayOf(
    ".....hh.................",
    "....h.hh................",
    "...hh..h................",
    "...hhcc.................",
    "..ccccee................",
    ".cdcccce.............W..",
    "ccccccc..............WW.",
    ".ccccccWWWWWWWWWWWWWWW..",
    "..bcccccWWWWWWWWWWWWWWg.",
    "..b.ccccWWWWWWWWWWWWWWg.",
    ".....cccWWWWWWWWWWWWWWg.",
    "......cgWWWWWWWWWWWWWWg.",
    ".......ggWWWWWWWWWWWgg..",
    "........gWWggggggggWWg..",
    ".......WW...gg...WW.gg..",
    ".......WW...gg...WW..gg.",
    "......WW.....gg.WW...gg.",
    "......WW.....gg.WW....gg",
    "......kk.....kk.kk....kk",
)
private val KID = arrayOf(
    "hh........",
    "ccc.....W.",
    ".cccWWWWW.",
    "...cWWWWW.",
    "...WWWWWg.",
    "...W.g.W.g",
    "...k.k.k.k",
)
private val DAY_GOAT = intArrayOf(Scene.CLOUD, Scene.CLOUD2, Scene.CAT_DARK, Scene.CLOUD3, 0, 0, Scene.CLOUD, Scene.DARK_RED)
private val NIGHT_GOAT = intArrayOf(Scene.CLOUD2, Scene.CLOUD3, Scene.DARK_RED, Scene.CLOUD3, 0, 0, Scene.CLOUD2, 1)

private fun goat(s: Scene, rows: Array<String>, mirror: Boolean) = sprite(mirror, "Wgchkdbe", if (s.night) NIGHT_GOAT else DAY_GOAT, rows)

internal fun goats(s: Scene, t: Double, app: Boolean): List<Mover> {
    val r = ArrayList<Mover>()
    val w = s.w
    val y = (s.horizon + round(s.depth * .80f)).toFloat()
    r.add(Mover(goat(s, KID, false), w * .82f, s.horizon + s.depth * .42f))
    if (w > 150) r.add(Mover(goat(s, KID, true), w * .33f + (if (app) (t / 7).toInt() % 2 else 0), s.horizon + s.depth * .50f))
    if (!app) {
        val n = round(t.toFloat() * 4)
        r.add(Mover(goat(s, if (n == 3) LOOKING else GRAZING, false), w * .50f - (if (n == 1) 1 else 0), y))
        return r
    }
    // Grazes, raises its head, crosses and comes back
    val left = w * .40f
    val right = w * .64f
    val back = t % 44 >= 22
    val q = if (back) t % 44 - 22 else t % 44
    var x = if (back) left else right
    val pose: Array<String>
    if (q < 9) { pose = GRAZING; x += if (q % 1.2 < .5) 1 else 0 }
    else if (q < 12) pose = LOOKING
    else if (q < 14) pose = GRAZING
    else { x += (if (back) right - left else left - right) * (q - 14).toFloat() / 8; pose = if (q % .8 < .4) WALKING else LOOKING }
    r.add(Mover(goat(s, pose, back), x, y))
    return r
}

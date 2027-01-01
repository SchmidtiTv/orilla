// Adapted from Skymere (https://github.com/biplov13b/Skymere), Copyright 2026 biplov13b, and changed for this app.
// Licensed under the Apache License, Version 2.0: see res/raw/skymere_license.txt.
package dev.nonit0.orilla.cityart

import dev.nonit0.orilla.cityart.Accent.GOLD
import dev.nonit0.orilla.cityart.Accent.PINK
import dev.nonit0.orilla.cityart.Accent.RED
import dev.nonit0.orilla.cityart.Mat.LANDMARK
import dev.nonit0.orilla.cityart.Mat.ROOF
import dev.nonit0.orilla.cityart.Mat.WINDOW
import kotlin.math.max
import kotlin.math.min

/** What several cities are built with. */

/** A small domed pavilion on four posts. */
internal fun Brush.pavilion(x: Double, y: Double, q: Double, hue: Double, dome: Double = hue) {
    for (i in -1..1) box(x + i * q * .82 - .6, y, 1.3, q * 1.25, LANDMARK, if (i == 1) .55 else .92, hue)
    box(x - q * 1.15, y + q * 1.25, q * 2.3, 1.2, LANDMARK, 1.0, hue); disc(x, y + q * 1.25 + 1, q * .95, q * .95, LANDMARK, dome, true) { a, _ -> .96 - max(0.0, a + .1) * .5 }; line(x, y + q * 2.2, x, y + q * 2.2 + 3, LANDMARK, 1.0, GOLD)
}

/** White walls under a steep roof of red tiles that reaches far over a veranda. */
internal fun Brush.tiledHouse(x: Double, y: Double, wide: Double) {
    val w = wide * 1.12; val h = w * .3 + if (r.next() < .3) 5.0 else 0.0; val high = w * .36; val wall = .9 + r.next() * .1
    box(x - w * .42, y, w * .84, h, LANDMARK) { a, _ -> if (a > x + w * .2) wall * .62 else wall }; box(x - 1.2, y, 2.6, min(h - .8, 4.6), ROOF, 0.0); for (q in SIDES) box(x + q * w * .26 - 1, y + h * .3, 2.2, 2.4, WINDOW, 1.0)
    for (i in -2..2) line(x + i * w * .24, y, x + i * w * .24, y + h, LANDMARK, .55, GOLD)
    poly(x - w * .6 at y + h - 1.6, x + w * .6 at y + h - 1.6, x + w * .26 at y + h + high, x - w * .26 at y + h + high, m = LANDMARK, n = RED) { a, c -> (if (c > y + h + high - 1) .95 else if ((c * u).toInt() % 3 == 0) .4 else .7) - if (a > x + w * .24) .2 else 0.0 }
    if (r.next() < .5) { val g = x - w * .08; poly(g - w * .15 at y + h + high * .3, g + w * .15 at y + h + high * .3, g at y + h + high * .98, m = LANDMARK, t = .95); poly(g - w * .19 at y + h + high * .26, g - w * .15 at y + h + high * .26, g at y + h + high, g at y + h + high * 1.08, m = LANDMARK, t = .9, n = RED) }
}

/** A tall sandstone house with carved, domed balconies and a flat roof. */
internal fun Brush.balconyHouse(x: Double, y: Double, wide: Double) {
    val w = wide * .92; val h = w * (.86 + r.next() * .5); val hue = if (r.next() < .3) PINK else GOLD; val wall = .72 + r.next() * .2
    box(x - w / 2, y, w, h, LANDMARK, hue) { a, _ -> if (a > x + w * .24) wall * .62 else wall }; box(x - 1.5, y, 3, 4, ROOF, 0.0); disc(x, y + 4, 1.6, 1.8, ROOF, 0.0, 0.0, true)
    var c = y + 7.0; while (c < y + h - 4) { for (q in if (w > 11) doubleArrayOf(-.27, .27) else doubleArrayOf(0.0)) { val b = x + q * w; box(b - 2.4, c, 4.8, 4.2, LANDMARK, 1.0, hue); box(b - 1.3, c + 1.2, 2.6, 2.2, WINDOW, 1.0); disc(b, c + 4.2, 2.4, 1.7, LANDMARK, .9, hue, true); box(b - 1.6, c - 1, 3.2, 1, LANDMARK, .4, hue) }; c += 7.6 }
    var a = x - w / 2; while (a < x + w / 2 - .6) { box(a, y + h, 1.2, 1.7, LANDMARK, .95, hue); a += 2.2 }; if (r.next() < .32) pavilion(x + w * .2, y + h, 2.4, hue)
}

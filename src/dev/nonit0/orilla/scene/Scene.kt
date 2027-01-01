package dev.nonit0.orilla.scene

import dev.nonit0.orilla.cityart.City
import dev.nonit0.orilla.landscape.Landscape
import java.lang.Math.round
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Draws the landscape as pixel art. No Android dependencies, so it can be tried out on a computer.
 * [top]: rows at the top covered by the status bar.
 */
class Scene constructor(
    val w: Int,
    val h: Int,
    val state: State,
    val top: Int = 0,
) {
    /** Everything needed to know what to paint. */
    class State {
        var sky = 0
        var dayPart = 0
        /** How far along its path the sun or moon is, from 0 to 1. */
        var progress = .5f
        /** While the day plays, the sun and the moon cross the whole sky, from one side of the horizon to the other. */
        var sweep = false
        /** How far along that crossing it is, from 0 to 1. */
        var travel = .5f
        /** Moon phase: 0 new, 0.5 full, 1 new. */
        var phase = .5f
        var degrees = 0
        var hasData = true
        /** The screen for adding a place: the lake in gray, with a "+". */
        var skeleton = false
        /** Which landscape to paint: one of those in [Landscape]. */
        var landscape = 0
        /** The city of [Landscape.LANDMARK], or null if the place has no scene of its own. */
        var city: City? = null
        /** Which one to paint where there is no room for the scene of a city. */
        var fallback = 0
        /** It is cold enough for still water to freeze: see [freezes]. */
        var freezing = false
        /** Coast with palm trees. */
        var tropical = false
        /** Selected hour, 0-23. */
        var hour = 0
        /** How much of that hour has gone by, from 0 to 1, when a minute was picked: the mark of the hour moves along with it. */
        var hourPart = 0f
        /** Current hour, to mark it even when looking at another one; -1 on a different day. */
        var now = -1
        /** Speed of the wind in km/h, which slants the rain. */
        var wind = 0f
        var temps: FloatArray? = null
        var wet: BooleanArray? = null
    }

    val hasBars = h >= 125 && w >= 160
    /** Narrow widget: no bars, and the name goes at the bottom, on the shore, instead of next to the temperature. */
    val narrow = w < 160 && h >= 70
    /** Narrow and also short, like the 2×2 of some phones: a smaller clock and no line about the sky, to leave room for the landscape. */
    val short = narrow && top == 0 && h < 110
    val margin = max(8, round(w * .07f))
    val ground = if (hasBars) h - 50 else if (narrow) h - (if (top == 0 && !short) 50 else 34) else h - 7
    val horizon = round(ground * (if (hasBars) .67f else .74f))
    /** The landscape that is really painted: in a very small widget a city could not be recognized. */
    val landscape = if (state.landscape == Landscape.LANDMARK && horizon < MIN_CITY_HORIZON) state.fallback else state.landscape
    /** The water is ice. The sea does not freeze. */
    val frozen = state.freezing && !state.skeleton && (landscape == Landscape.LAKE || landscape == Landscape.LANDMARK && state.city?.freshWater == true)
    val night = state.dayPart == NIGHT
    val overcast = state.sky >= OVERCAST
    /** Whether the sun or the moon can be seen. */
    val hasDisc = !overcast && !state.skeleton
    /** How many columns the rain moves to the left per row it falls. */
    val slant = (.25f + state.wind / 85f).coerceIn(.2f, MAX_SLANT)
    /** Overall brightness. */
    val brightness = if (night) .58f else 1f
    private val ramps = ramps(palette(state))
    val pal: IntArray = ramps[SKY]
    val tones = FloatArray(w * h)
    val materials = ByteArray(w * h)
    /** Pixels with a fixed color from the extended palette, or 0. */
    private val fixed = ByteArray(w * h)
    /** Material that [put] paints with. */
    var material = SKY
    /** Moving things, what is falling, the temperature and the mark of the hour are painted separately by whoever shows the scene (the app), instead of being baked into the frame. */
    var live = false
    val sunR = max(6, round(min(w.toFloat(), h * 1.1f) * .058f))
    val sunX: Int
    val sunY: Int
    /** Center of the sun or the moon without rounding it to a cell. */
    val discX: Float
    val discY: Float
    /** Which pixels of a [live] scene are in front of the sun or the moon. */
    private var ahead: BooleanArray? = null

    init {
        val f = max(0f, min(1f, state.progress))
        var x = round(w * (.13f + .50f * f))
        val rise = horizon * (if (hasBars) .62f else .55f)
        val y = round(horizon - sunR * 1.1f - sin(PI * f).toFloat() * (rise - sunR * .4f))
        val gap = digitsLeft() - sunR - 4     // between the text and the digits
        if (y - sunR < top + margin + digitHeight() + 3) x = min(x, gap)
        val up = max(0f, min(1f, (top + margin + (if (top == 0) 52 else 34) - (y - sunR)) / 16f))
        if (x < gap) x += round((gap - x) * up * up * (3 - 2 * up))
        if (state.sweep) {
            val t = max(0f, min(1f, state.travel))
            discX = w * (.06f + .88f * t)
            discY = horizon + sunR * 1.2f - sin(PI * t).toFloat() * (rise + sunR * 1.9f)
        } else {
            discX = x.toFloat()
            discY = y.toFloat()
        }
        sunX = round(discX)
        sunY = round(discY)
    }

    // ---------- helpers ----------
    private fun inside(x: Int, y: Int) = x >= 0 && y >= 0 && x < w && y < h

    fun put(x: Int, y: Int, v: Float) {
        if (inside(x, y)) { tones[y * w + x] = v; materials[y * w + x] = material.toByte(); ahead?.set(y * w + x, true) }
    }

    fun read(x: Int, y: Int): Float = tones[max(0, min(h - 1, y)) * w + max(0, min(w - 1, x))]

    fun rect(x: Int, y: Int, width: Int, height: Int, v: Float) {
        for (j in y until y + height) for (i in x until x + width) put(i, j, v)
    }

    /** What is painted so far, to be able to go back to it in places. */
    internal inner class Backdrop {
        private val tones = this@Scene.tones.copyOf()
        private val materials = this@Scene.materials.copyOf()
        private val ahead = this@Scene.ahead?.copyOf()

        fun restore(x: Int, y: Int) {
            if (!inside(x, y)) return
            val p = y * w + x
            this@Scene.tones[p] = tones[p]
            this@Scene.materials[p] = materials[p]
            ahead?.let { this@Scene.ahead?.set(p, it[p]) }
        }
    }

    internal fun backdrop() = Backdrop()

    /** Removes whatever fixed tone was underneath. */
    fun clearFixed(x: Int, y: Int) { if (inside(x, y)) fixed[y * w + x] = 0 }

    /** One pixel with a fixed tone from the extended palette. */
    fun fix(x: Int, y: Int, tone: Int) { if (inside(x, y)) fixed[y * w + x] = tone.toByte() }

    // ---------- painting ----------
    /** Returns the w*h ARGB pixels of frame [n]. */
    fun paint(frame: Int, frames: Int = FRAMES): IntArray {
        val n = if (frames > FRAMES) frame * FRAMES / frames else frame
        tones.fill(0f)
        materials.fill(SKY.toByte())
        fixed.fill(0)
        if (state.skeleton) return skeleton(n)
        material = SKY
        sky(n)
        // Of a live scene it is only painted so that the ground reflects it, and it is removed at the end
        val behind = if (live && hasDisc) tones.copyOf() else null
        if (hasDisc) sunOrMoon()
        if (live) ahead = BooleanArray(w * h)
        clouds()
        if (landscape == Landscape.LAKE) lake(n) else Landscape.paint(this, n)
        material = SKY
        if (state.sky == FOG) mist()
        if (!live) {
            if (state.sky == RAIN || state.sky == STORM) rain(frame, frames)
            if (state.sky == SNOW) snow(n)
            if (state.hasData) digits()
        }
        if (hasBars && state.temps != null) bars()
        if (behind != null) ahead?.let { for (p in tones.indices) if (!it[p]) tones[p] = behind[p] }
        // With less dithering, flat areas stay clean and the dots only soften the edges
        val dither = .5f
        return IntArray(w * h) { p ->
            val x = p % w
            val y = p / w
            val u = .5f + ((BAYER[(y and 3) * 4 + (x and 3)] + .5f) / 16f - .5f) * dither
            val i = floor(tones[p] + u).toInt()
            OPAQUE or (if (fixed[p] > 0) pal[fixed[p].toInt()] else ramps[materials[p].toInt()][max(0, min(5, i))])
        }
    }

    /** The frame [px] that [paint] has just returned, with only what is in front of the sun or the moon. */
    fun ahead(px: IntArray): IntArray? = ahead?.let { a -> IntArray(px.size) { if (a[it]) px[it] else 0 } }

    /** The sun or the moon on its own: a square with sides of 2 * [sunR] + 1. */
    fun paintDisc(): IntArray {
        val side = 2 * sunR + 1
        return IntArray(side * side) { val v = discTone(it % side - sunR, it / side - sunR); if (v < 0) 0 else OPAQUE or pal[v.toInt()] }
    }

    /** Only the temperature and the mark of the hour, with everything else transparent. It uses the same memory as [paint]. */
    fun paintFront(): IntArray {
        ahead = null
        tones.fill(-1f)
        material = SKY
        digits()
        if (hasBars && state.temps != null) mark()
        return IntArray(w * h) { if (tones[it] < 0) 0 else OPAQUE or pal[tones[it].toInt()] }
    }

    private fun lake(n: Int) {
        material = ROCK; mountains()
        material = FOREST; farShore()
        material = HOUSE; house(n)
        material = FOREST; firs()
        material = WATER; water(n)
        if (!overcast) wake(n)
        material = HOUSE; boat()
        material = GROUND; foreground()
    }

    /** The same lake without light or data, with gaps where the name, temperature and bars will go. */
    private fun skeleton(n: Int): IntArray {
        for (y in 0..horizon) for (x in 0 until w) put(x, y, 3.2f)
        mountains(); farShore(); firs(); water(0); foreground()
        // Silhouette in flat areas
        val px = IntArray(w * h) { i ->
            val v = tones[i]
            val c = if (i / w >= ground || v < .3f) 0
                else if (i / w > horizon) (if (v > 1.9f) 13 else 14)
                else if (v > 3.1f) 15 else if (v > 1.3f) 14 else 13
            OPAQUE or mutedTone(c)
        }
        val gap = OPAQUE or mutedTone(if (n % 4 < 2) 16 else 17)
        val a = digitHeight()
        val width = round(a * .44f) + 3
        block(px, margin, top + margin, 66, 9, gap)
        block(px, margin, top + margin + 14, 44, 6, gap)
        for (i in 0 until 2) block(px, w - margin - width - i * (width + 5), top + margin, width, a, gap)
        if (hasBars) for (i in 0 until 24) {
            val g = max(2, ((w - 2 * margin) / 24f * .62f).toInt())
            val height = 5 + round(9 * sin(i * PI / 23).toFloat())
            block(px, round(barCenter(i) - g / 2f), barsBase() - height, g, height, gap)
        }
        // The button: a board with a dashed border and a light "+"
        val side = PLUS_SIZE
        val x0 = (w - side) / 2
        val y0 = plusTop()
        val light = OPAQUE or pal[5]
        val border = OPAQUE or pal[4]
        block(px, x0, y0 + 2, side, side, OPAQUE or pal[0])
        block(px, x0, y0, side, side, OPAQUE or pal[PANEL])
        for (i in 3 until side - 3) if ((i + 1) % 6 < 4) {
            dot(px, x0 + i, y0, border); dot(px, x0 + i, y0 + side - 1, border)
            dot(px, x0, y0 + i, border); dot(px, x0 + side - 1, y0 + i, border)
        }
        val c = side / 2
        val up = if (n % 4 < 2) 0 else 1
        for (k in 0 until 2) {
            val col = if (k == 0) OPAQUE or pal[CAT_DARK] else light
            val dy = if (k == 0) 2 else 0
            block(px, x0 + c - 11, y0 + c - 2 + dy - up, 23, 5, col)
            block(px, x0 + c - 2, y0 + c - 11 + dy - up, 5, 23, col)
        }
        return px
    }

    /** Row where the "+" button starts. */
    fun plusTop(): Int = max(top + margin + digitHeight() + 6, horizon - 58)

    /** Muted tones between the background and the second color of the palette. */
    private fun mutedTone(c: Int): Int {
        val f = if (c == 0) 0f else MUTED[c - 13]
        var r = 0
        for (d in 0 until 24 step 8) {
            val a = channel(pal[0], d)
            val b = channel(pal[1], d)
            val q = channel(pal[2], d)
            r = r or (round(if (f <= 1) mix(a, b, f) else mix(b, q, f - 1)) shl d)
        }
        return r
    }

    private fun dot(px: IntArray, x: Int, y: Int, c: Int) { if (inside(x, y)) px[y * w + x] = c }

    private fun block(px: IntArray, x: Int, y: Int, width: Int, height: Int, c: Int) {
        for (j in 0 until height) for (i in 0 until width) {
            val corner = width > 5 && height > 5 && (i == 0 || i == width - 1) && (j == 0 || j == height - 1)
            if (!corner) dot(px, x + i, y + j, c)
        }
    }

    private fun sky(n: Int) {
        val glow = if (night) 1.9f * moonlight() else 1.7f
        for (y in 0..horizon) {
            val v = y / horizon.toFloat()
            val base = if (overcast) mix(.55f, 3.3f, v * v) else mix(if (night) .35f else 1.75f, if (night) 3.5f else 3.35f, v.toDouble().pow(1.5).toFloat())
            val dy = (y - sunY).toFloat()
            for (x in 0 until w) {
                var s: Float
                if (overcast) {
                    val m = fbm(x / 34f + y / 60f, y / 11f)
                    s = base + (m - .5f) * 2.6f * (1 - v * .6f)
                    if (state.sky == SNOW || state.sky == OVERCAST) s += .5f
                    if (state.sky == FOG) s = 2.4f + v * 1.3f + (m - .5f)
                } else {
                    val dx = (x - sunX).toFloat()
                    val d = sqrt(dx * dx + dy * dy) / sunR
                    s = min(base + glow * exp(-(d - 1) / 2.1f), 4.3f)
                }
                tones[y * w + x] = s * brightness
            }
        }
        if (state.sky == STORM && n == 2) {   // lightning
            for (p in 0 until (horizon + 1) * w) tones[p] += .7f
            var x = round(w * .2f)
            for (y in horizon / 4 until horizon - 8) {
                x += if (hash(y / 3, 77) > .45f) 1 else -1
                put(x, y, 5f); put(x + 1, y, 5f)
            }
        }
        if (night && !overcast) {
            for (i in 0 until w * horizon / 190) {
                val x = (hash(i, 1) * w).toInt()
                val y = (hash(i, 2) * horizon * .8f).toInt()
                val twinkles = i % 5 == n
                put(x, y, if (twinkles) 2.5f else if (hash(i, 3) > .5f) 5f else 4f)
                if (i % 13 == 0 && !twinkles) {
                    put(x - 1, y, 4f); put(x + 1, y, 4f); put(x, y - 1, 4f); put(x, y + 1, 4f); put(x, y, 5f)
                }
            }
        }
        // birds
        if (!night && !overcast) {
            val bx = round(w * .50f)
            val by = round(horizon * .47f)
            for (i in BIRDS.indices) {
                val x = bx + BIRDS[i][0]
                val y = by + BIRDS[i][1]
                val a = if ((n + i) % 4 < 2) -1 else 0
                put(x, y, .6f); put(x - 1, y + a, .6f); put(x + 1, y + a, .6f); put(x - 2, y + a, .6f); put(x + 2, y + a, .6f)
            }
        }
    }

    private fun moonlight(): Float = (1 - cos(state.phase * 2 * PI).toFloat()) / 2

    private fun sunOrMoon() {
        for (y in -sunR..sunR) for (x in -sunR..sunR) {
            val v = discTone(x, y)
            if (v >= 0) put(sunX + x, sunY + y, v)
        }
    }

    /** Tone of the sun or the moon at that distance from its center, or -1 outside it. */
    private fun discTone(x: Int, y: Int): Float {
        if (x * x + y * y > sunR * sunR + sunR * .6f) return -1f
        if (!night) return 5f
        // terminator of the phase: on the right when waxing, on the left when waning
        val edge = sqrt(max(0, sunR * sunR - y * y).toDouble()) * cos(state.phase * 2 * PI)
        val lit = if (state.phase < .5f) x >= edge else x <= -edge
        return if (!lit) 1.1f else if (craters(x, y, sunR / 11f)) 4f else 5f
    }

    private fun clouds() {
        if (overcast) return
        for (a in if (state.sky == CLOUDS) MANY_CLOUDS else FEW_CLOUDS) {
            val cx = round(a[0] * w)
            val base = round(a[1] * horizon)
            val r = a[2] * min(w.toFloat(), h * 1.2f) / 200f
            val width = round(36 * r)
            val height = round(21 * r)
            for (y in -height..2) for (x in -width..width) {
                var near = 9f
                for (b in PUFFS) {
                    val dx = x - b[0] * r
                    val dy = (y - b[1] * r) * 1.12f
                    near = min(near, sqrt(dx * dx + dy * dy) / (b[2] * r))
                }
                near += (fbm((cx + x) / 5f, (base + y) / 4f) - .5f) * .5f
                if (near > 1 || y > 0 && hash(cx + x, y) > .4f) continue
                val up = -y / height.toFloat()
                val v = 3.1f + up * 2.6f + (if (near > .8f && y < -3) .5f else 0f)
                put(cx + x, base + y, min(5f, v) * (if (night) .5f else 1f))
            }
        }
    }

    /** Outline of the big mountain, 0..1. */
    private fun crest(x: Float): Float {
        val d = abs(x - .34f) / (if (x < .34f) .27f else .31f)
        var v = max(0f, 1 - d)
        v = v.toDouble().pow(1.12).toFloat() + (noise(x * 26, 3f) - .5f) * .13f * min(1f, v * 4) + (noise(x * 70, 8f) - .5f) * .08f * min(1f, v * 4)
        return max(0f, v)
    }

    private fun mountains() {
        val tall = horizon * .56f
        val haze = if (overcast) 2.2f else 3.0f
        val snowy = state.sky == SNOW || state.dayPart == DAY || state.dayPart == MORNING
        for (x in 0 until w) {
            val fx = x / w.toFloat()
            // range in the background
            val s2 = (.16f + .20f * exp(-((fx - .86f) / .16f).toDouble().pow(2)).toFloat() + .10f * exp(-((fx - .02f) / .12f).toDouble().pow(2)).toFloat() +
                (fbm(fx * 13, 40f) - .5f) * .13f) * horizon
            for (y in horizon - round(s2)..horizon) {
                val b = (horizon - y) / max(1f, s2)
                put(x, y, mix(haze, 2.3f, b) * brightness)
            }
            val a = crest(fx) * tall
            if (a < 1) continue
            for (y in horizon - round(a)..horizon) {
                val b = (horizon - y) / tall                       // 1 at the summit
                val ridge = .34f * w + (noise(y / 5f, 21f) - .5f) * 13 + (1 - b) * 9
                val grain = fbm(x / 3.2f + y / 5f, y / 4f - x / 9f)
                val sunny = (x < ridge) == (sunX < .34f * w || overcast || state.dayPart == DAWN)
                var v = if (sunny) 2.55f else 1.55f
                v += (grain - .5f) * 1.5f
                if (snowy && b > .42f && grain + (b - .42f) * 1.1f > .62f) v = if (sunny) 4.7f else 3.3f
                v = mix(haze, v, b * 2.6f)
                put(x, y, v * brightness)
            }
        }
    }

    private fun fir(cx: Int, base: Int, tall: Int, v: Float) {
        val step = 4
        for (y in 0 until tall) {
            val f = y / tall.toFloat()
            val spread = tall * .23f * f + 0.4f + ((y % step) - 1.5f) * .45f * min(1f, f * 3)
            var half = round(spread + (hash(cx + y, tall) - .5f) * 1.4f)
            if (y > tall - 3) half = 0
            for (x in -max(0, half)..max(0, half)) {
                var vv = v + (if (x < 0 && hash(cx + x, y) > .62f) .9f * brightness else 0f)
                if (state.sky == SNOW && (y % step) == 0 && hash(cx + x, y) > .3f) vv = 4.4f * brightness
                put(cx + x, base - tall + y, vv)
            }
        }
    }

    private fun farShore() {
        for (x in 0 until w) {
            val f = x / w.toFloat()
            val a = 3 + 6.5f * fbm(f * 9, 60f) + 7 * max(0f, 1 - f * 3.2f).toDouble().pow(1.2).toFloat()
            for (y in horizon - round(a)..horizon) put(x, y, (1.15f + (hash(x, y) - .5f) * .8f) * (if (night) .7f else 1f))
        }
        for (i in 0 until w / 7) {
            val x = round(hash(i, 31) * w)
            fir(x, horizon + 1, 7 + round(hash(i, 32) * 8), .55f)
        }
        for (i in 0 until 5) fir(round(w * (.21f + i * .021f)), horizon + 1, 9 + round(hash(i, 35) * 8), .3f)
        rect(0, horizon, w, 1, .2f)
    }

    /** House seen from a corner: the gable with the door in front, and the long side with the roof going back to the right. */
    fun house(n: Int) {
        val x = round(w * .655f)
        val y = horizon - 1
        val wall = if (night) 2f else if (overcast || state.dayPart == SUNSET) 4f else 5f
        val side = if (night) 1f else wall - .9f
        val roof = if (night) .2f else .85f
        val dark = if (night) 0f else .2f
        // long side, in the shadow of the eaves at the top
        rect(x + 11, y - 9, 18, 9, side)
        rect(x + 11, y - 9, 18, 1, if (night) .4f else side - 1.2f)
        // gable, with the peak at x + 5
        rect(x, y - 9, 11, 9, wall)
        for (j in 0 until 6) rect(x + 5 - j, y - 15 + j, 1 + 2 * j, 1, wall)
        // The roof has the slope of the gable at both ends
        rect(x + 5, y - 16, 19, 1, dark)
        for (j in 0 until 6) {
            rect(x + 6 + j, y - 15 + j, 19, 1, roof)
            put(x + 4 - j, y - 15 + j, dark); put(x + 6 + j, y - 15 + j, dark)
        }
        val own = material
        val snowy = state.sky == SNOW
        val white = if (night) 3f else 5f
        // The snow stays below the ridge, which separates it from a white hill
        if (snowy) { material = ROCK; for (j in 0 until 3) rect(x + 7 + j, y - 15 + j, 18, 1, white); material = own }
        // chimney and smoke
        rect(x + 18, y - 19, 3, 5, roof)
        material = if (snowy) ROCK else own
        rect(x + 18, y - 20, 3, 1, if (snowy) white else dark)
        material = ROCK
        if (!overcast || snowy) for (i in 0 until 7) {
            val hx = x + 19 + round(sin((i + n) * 1.57f) * 1.2f + i * .5f)
            if ((i + n) % 4 != 0) put(hx, y - 22 - i * 2, if (night) 2.2f else 4.4f)
        }
        material = own
        // door and windows: lit at night, at dusk and in bad weather
        rect(x + 4, y - 6, 3, 6, dark)
        val lit = night || overcast || state.dayPart == SUNSET
        val window = if (lit) 5f else dark
        for (v in intArrayOf(x + 14, x + 22)) {
            if (lit && !night) rect(v - 1, y - 7, 5, 5, 1f)
            rect(v, y - 6, 3, 3, window)
        }
        rect(x + 5, y - 11, 1, 2, window)
        if (landscape != Landscape.LAKE) return
        // jetty
        rect(x - 10, y + 1, 50, 1, .1f)
        for (i in 0 until 5) rect(x - 8 + i * 9, y + 1, 1, 3, .1f)
    }

    private fun firs() {
        for (i in 0 until 17) {
            val f = i / 16f
            val x = round(w * (.83f + .18f * f)) + round((hash(i, 51) - .5f) * 5)
            val a = round((14 + 20 * f + hash(i, 52) * 11) * min(1.15f, horizon / 100f + .12f))
            fir(x, horizon + 1, a, .12f + (i % 3) * .22f)
        }
    }

    /** Still ice, with a dull reflection, patches of snow and some cracks. */
    private fun ice() {
        val deep = ground + 6
        for (y in horizon + 1 until min(h, deep)) {
            val p = (y - horizon) / (deep - horizon).toFloat()
            val mirror = horizon - round((y - horizon) * 1.25f)
            for (x in 0 until w) {
                val snow = fbm(x / (20 + 34 * p), y / (3 + 7 * p) + 300)
                val crack = abs(noise(x / (16 + 20 * p) + y / 7f, y / (5 + 8 * p) + 500) - .5f)
                if (snow > .57f) { material = ROCK; put(x, y, (if (snow > .585f) 4.9f else 4.3f) * brightness) }
                else if (crack < .02f) { material = WATER; put(x, y, (if (night) 2.1f else 1.7f) * brightness) }
                else {
                    var v = 0f
                    for (k in -2..2) v += read(x + k, mirror + k * 2) / 5      // blurred, since it does not shine like water
                    val from = max(0, mirror) * w + x
                    material = if (materials[from].toInt() != SKY && hash(x / 2, y) > .35f + p) materials[from].toInt() else BUILDING
                    put(x, y, mix(v, 3.75f * brightness, .5f + .4f * p))
                }
            }
        }
        // Snow blown against the shore
        material = ROCK
        for (x in 0 until w) if (hash(x / 3, 611) > .3f) put(x, horizon + 1, 4.8f * brightness)
    }

    fun water(n: Int) {
        if (frozen) { ice(); return }
        val deep = ground + 6
        for (y in horizon + 1 until min(h, deep)) {
            val p = (y - horizon) / (deep - horizon).toFloat()
            val mirror = horizon - round((y - horizon) * 1.25f)
            for (x in 0 until w) {
                val wave = fbm(x / (12f + 22 * p) + n * .06f, y / 1.7f + n * .13f) - .5f
                val from = x + round(wave * (3 + 10 * p))
                var v = read(from, mirror)
                v = mix(v * .84f, (if (night) 1.05f else if (overcast) 2.1f else 2.35f) * (1 - .22f * p), .25f + p * .5f)
                v += wave * (if (night) 1.7f else 2.5f) * (.5f + p * .6f)
                put(x, y, max(0f, min(4.2f, v)))
                // Near the shore the water gives back the color of what it reflects
                val o = max(0, mirror) * w + max(0, min(w - 1, from))
                if (hash(x / 3, y) > p * 1.6f + (if (materials[o].toInt() == SKY) .25f else 0f)) materials[y * w + x] = materials[o]
            }
        }
    }

    /** Trail of light that the sun or moon leaves on the water. */
    fun wake(n: Int) {
        val strength = if (night) moonlight() else 1f
        if (strength < .12f) return
        val end = ground + 2
        for (y in horizon + 2 until end) {
            val p = (y - horizon) / (end - horizon).toFloat()
            var half = sunR * (.55f + 1.15f * p) * (.7f + .3f * strength)
            val cut = hash(y, 90 + n)
            val cx = sunX + round(sin(y * 1.9f + n * 1.57f) * (1 + 2 * p))
            if (y % 3 == 0 && cut < .55f) half *= .45f
            half *= .72f + .5f * cut
            for (x in round(cx - half)..floor(cx + half).toInt()) {
                val b = abs(x - cx) / half
                if ((y % 3 == 1) && noise(x / 4f + n * 2.3f, y.toFloat()) > .50f) continue
                if (b > .75f && hash(x + n, y) > .5f) continue
                put(x, y, 5f)
            }
        }
    }

    private fun boat() {
        // When the lake freezes it is pulled up on the far shore
        val x = round(w * (if (frozen) .47f else .41f))
        val y = if (frozen) horizon - 2 else horizon + round((ground - horizon) * .27f)
        val v = if (night) 3.2f else 4.8f
        rect(x, y, 15, 1, v); put(x - 1, y - 1, v); put(x + 15, y - 1, v)
        rect(x + 1, y + 1, 13, 1, .5f); rect(x + 3, y + 2, 9, 1, .5f)
    }

    /** Without reeds only the grass is left. */
    fun foreground(reeds: Boolean = true) {
        for (x in 0 until w) {
            val f = x / w.toFloat()
            val off = abs(f - .52f) * 2
            val a = off * off * 15 + 2 + fbm(f * 16, 70f) * 4
            val blade = if (hash(x, 71) > .45f) hash(x, 72) * 6 else 0f
            for (y in ground - round(a + blade) until h) { material = if (y < ground + 4) GROUND else SKY; put(x, y, 0f) }
        }
        material = GROUND
        if (!reeds) return
        for (i in 0 until 15) {
            val right = i >= 11
            val x = if (right) w - 3 - round(hash(i, 81) * w * .09f) else 1 + round(hash(i, 81) * w * .19f)
            val near = if (right) .55f else 1 - x / (w * .27f)
            val a = round((17 + 19 * hash(i, 82)) * near * min(1f, (ground - horizon) / 48f)) + 9
            val lean = if (hash(i, 83) > .5f) 1 else -1
            for (j in 0 until a) put(x + (if (j > a * .6f) lean else 0), ground - 5 - j, 0f)
            if (i % 2 == 0 && a > 17) rect(x + lean, ground - 5 - a, 2, 6, 0f)
        }
    }

    private fun mist() {
        for (y in horizon / 3 until ground) for (x in 0 until w) {
            val d = abs(y - horizon) / (ground - horizon).toFloat()
            val m = fbm(x / 40f, y / 7f) * 1.5f - d * .55f
            tones[y * w + x] = mix(tones[y * w + x], 3.6f * brightness, m * .85f * min(1f, (ground - 4 - y) / 18f))
        }
    }

    private fun rain(frame: Int, frames: Int) {
        val phase = frame.toFloat() / frames
        // The more it slants, the farther to the right the drops start: otherwise that corner stays dry
        val width = w + max(40, round(ground * slant))
        for (i in 0 until width * ground / 260 * w / (w + 40)) {
            val long = 4 + (hash(i, 101) * 5).toInt()
            val y0 = hash(i, 102) * ground + phase * ground
            val y = round(y0) % ground
            val x = round(hash(i, 103) * width) - round(y * slant)
            for (j in 0 until min(long, ground - 4 - y)) put(x - round(j * slant), y + j, if (i % 3 == 0) 5f else 4f)
        }
        val tall = ground - horizon
        if (landscape == Landscape.MEADOW || landscape == Landscape.DESERT) return
        for (i in 0 until 16) {       // ripples on the water or the asphalt
            val age = (phase * FRAMES + i) % FRAMES
            val p = .15f + .75f * hash(i, 111)
            val cx = round(hash(i, 112) * w)
            val cy = horizon + round(p * tall)
            val rx = (1.5f + age * 2.2f) * (.5f + p)
            val ry = rx * .36f
            for (g in RING_X.indices) {
                val y = cy + round(RING_Y[g] * ry).toInt()
                if (y < ground - 5) put(cx + round(RING_X[g] * rx).toInt(), y, if (age >= 3) 3f else 4.3f)
            }
        }
    }

    private fun snow(n: Int) {
        for (i in 0 until w * ground / 210) {
            val y = round(hash(i, 121) * ground + n * ground / 4f) % ground
            val x = round(hash(i, 122) * w + sin(y / 9f + i) * 3)
            put(x, y, 5f)
            if (i % 4 == 0) { put(x + 1, y, 5f); put(x, y + 1, 5f); put(x + 1, y + 1, 5f) }
        }
    }

    // ---------- temperature ----------
    fun digitHeight(): Int {
        var a = ground * .27f
        if (narrow && top == 0) a = max(a, min(20f, ground * .45f))     // with little sky, so that they can still be read
        return round(min(min(40f, w * .33f), a))
    }

    /** Left edge of the digits, so the text does not run into them. */
    fun digitsLeft(): Int = if (state.hasData) w - margin - digitsWidth() else w - margin

    private fun digitsWidth(): Int {
        val a = digitHeight()
        val width = round(a * .44f)
        val gap = round(a * .24f)
        val g = max(3, round(a * .14f))
        return state.degrees.toString().length * (width + gap) + round(a * .32f) + g / 2
    }

    private fun digits() {
        val a = digitHeight()
        val width = round(a * .44f)
        val gap = round(a * .24f)
        val g = max(3, round(a * .14f))
        val s = state.degrees.toString()
        for (layer in 0 until 2) {
            val d = if (layer == 0) 1 else 0
            val v = if (layer == 0) 0f else 5f
            var x = digitsLeft() + g / 2 + d
            val y = top + margin + g / 2 - 1 + d
            for (c in s) {
                if (c == '-') stroke(x.toFloat(), (y + a / 2).toFloat(), (x + width - 2).toFloat(), (y + a / 2).toFloat(), g, v)
                else for (tr in DIGITS[c - '0']) for (q in 0 until tr.size - 3 step 2)
                    stroke(x + tr[q] * width / 4f, y + tr[q + 1] * a / 10f, x + tr[q + 2] * width / 4f, y + tr[q + 3] * a / 10f, g, v)
                x += width + gap
            }
            val r = a * .13f
            val cx = x + r
            val cy = y + r
            for (q in 0 until 48) {
                val z = q * PI / 24
                val px = cx + cos(z).toFloat() * r
                val py = cy + sin(z).toFloat() * r
                stroke(px, py, px, py, max(2, g * 2 / 3), v)
            }
        }
    }

    private fun stroke(x0: Float, y0: Float, x1: Float, y1: Float, g: Int, v: Float) {
        val steps = max(1, round(max(abs(x1 - x0), abs(y1 - y0)) * 2))
        for (i in 0..steps) {
            val ix = round(x0 + (x1 - x0) * i / steps) - g / 2
            val iy = round(y0 + (y1 - y0) * i / steps) - g / 2
            for (b in 0 until g) for (a in 0 until g) {
                val corner = g > 3 && (a == 0 || a == g - 1) && (b == 0 || b == g - 1)
                if (!corner) { put(ix + a, iy + b, v); clearFixed(ix + a, iy + b) }     // the temperature goes over cars and animals
            }
        }
    }

    // ---------- 24-hour bars ----------
    fun barCenter(i: Int): Float = barCenter(i.toFloat())
    private fun barCenter(i: Float): Float = margin + (w - 2 * margin) * (i + .5f) / 24f
    /** Where the mark of the selected hour is. */
    fun markCenter(): Float = barCenter(state.hour + state.hourPart)
    fun barsBase(): Int = h - 15

    private fun bars() {
        val temps = state.temps ?: return
        val wet = state.wet ?: BooleanArray(temps.size)
        var mn = 99f
        var mx = -99f
        for (v in temps) { mn = min(mn, v); mx = max(mx, v) }
        val range = max(6f, mx - mn)
        val step = (w - 2 * margin) / 24f
        val width = max(2, (step * .62f).toInt())
        val base = barsBase()
        for (i in 0 until min(24, temps.size)) {
            if (i == state.hour || abs(i - state.hour - state.hourPart) * step < 7) continue
            val x = round(barCenter(i) - width / 2f)
            val a = 4 + round((temps[i] - mn) / range * 15)
            val v = if (i < state.hour) 4f else if (night) 3f else 2f
            for (y in base - a until base) for (q in 0 until width)
                if (!wet[i] || ((x + q + y) and 1) == 0) {
                    put(x + q, y, v)
                    if (i < state.hour) fixed[y * w + x + q] = (if (wet[i]) RAIN_BLUE else CAT).toByte()
                }
        }
        if (state.now >= 0 && state.now != state.hour) rect(round(barCenter(state.now) - width / 2f), base + 1, width, 1, 5f)
        if (!live) mark()
    }

    /** The weather of the selected hour, over its place in the bars. */
    private fun mark() = icon(round(markCenter()), barsBase() - 9)

    private fun icon(cx: Int, cy: Int) {
        for (y in -8..8) for (x in -8..8) {
            val on = when (state.sky) {
                STORM ->
                    if (y < 0) (x >= -1 - (y + 8) / 3 && x <= 4 - (y + 8) / 3) || y > -3 && x > -5 && x < 5
                    else x >= 1 - y * 5 / 7 && x <= 4 - y
                RAIN -> if (y > 0) x * x + (y - 2) * (y - 2) <= 32 else abs(x) <= (y + 8) * .68f
                SNOW -> abs(x) + abs(y) <= 8 && (x == 0 || y == 0 || abs(x) == abs(y)) ||
                    abs(x) + abs(y) == 6 && (abs(x) == 1 || abs(y) == 1)
                FOG -> abs(y) <= 5 && (y + 6) % 3 != 0 && abs(x + (if (y > 0) 1 else -1)) <= 6
                OVERCAST -> y <= 4 && (crater(x, y, -4f, 1f, 3.7f) || crater(x, y, 0f, -1f, 5.2f) || crater(x, y, 5f, 1.5f, 3.3f))
                else -> if (night) x * x + y * y <= 46 && !crater(x, y, 3.5f, -2.5f, 6f) else x * x + y * y <= 40
            }
            if (on) put(cx + x, cy + y, 5f)
        }
    }

    companion object {
        // What the sky looks like
        const val CLEAR = 0
        const val CLOUDS = 1
        const val OVERCAST = 2
        const val FOG = 3
        const val RAIN = 4
        const val SNOW = 5
        const val STORM = 6

        // What part of the day it is
        const val NIGHT = 0
        const val DAWN = 1
        const val MORNING = 2
        const val DAY = 3
        const val SUNSET = 4

        const val FRAMES = 4
        private const val MIN_CITY_HORIZON = 36

        /** That of the rain in a gale. */
        const val MAX_SLANT = .75f
        /** The points of a ring of radius 1. */
        internal val RING_X = DoubleArray(40) { cos(it * PI / 20) }
        internal val RING_Y = DoubleArray(40) { sin(it * PI / 20) }

        // What each pixel is made of: every material has its own 6 tones
        const val SKY = 0
        const val ROCK = 1
        const val FOREST = 2
        const val WATER = 3
        const val HOUSE = 4
        const val GROUND = 5
        const val SAND = 6
        const val BUILDING = 7
        // Nothing uses number 8
        const val RED_STONE = 9
        const val PINK_STONE = 10
        const val GOLD_STONE = 11
        const val GREEN_STONE = 12

        // Fixed tones added to the palette's 6: used by the drawings, the texts and the bars
        const val SUN = 6
        const val RAIN_BLUE = 7
        const val CAT = 8
        const val CAT_DARK = 9
        const val LEAF = 10
        const val RED = 11
        const val DARK_RED = 12
        const val PANEL = 13
        const val CLOUD = 14
        const val CLOUD2 = 15
        const val CLOUD3 = 16

        /** Side of the "+" button. */
        const val PLUS_SIZE = 45
        /** Alpha bits of an opaque color. */
        const val OPAQUE = 0xff shl 24

        private val MATERIALS = arrayOf(
            null,
            intArrayOf(0x1f1a33, 0x3b3557, 0x5f5a80, 0x8d8aa6, 0xbdbccb, 0xfbf6e6),
            intArrayOf(0x0b1c20, 0x15382f, 0x27583c, 0x4b8049, 0x8bb05c, 0xe6eaa8),
            intArrayOf(0x0c1a3c, 0x143c6b, 0x1f6a96, 0x3f9fb8, 0x8ed3d0, 0xfff6dc),
            intArrayOf(0x2a1420, 0x7a2c2c, 0xb5502f, 0xdd8f4a, 0xf5d49a, 0xfff3d6),
            null,
            intArrayOf(0x2e1626, 0x6b3230, 0xa85f3a, 0xd99a55, 0xf0cd8c, 0xfff0cc),
            intArrayOf(0x141a33, 0x2c3a5e, 0x4d6288, 0x8093ad, 0xb9c4cc, 0xf6f2e2),
            intArrayOf(0x1f1a14, 0x4a3f22, 0x7d6c30, 0xb59a48, 0xd9c878, 0xf7f0c0),
            intArrayOf(0x3a1420, 0x7c2430, 0xb83a38, 0xdb5a48, 0xf0937a, 0xffe0cc),
            intArrayOf(0x3a1a30, 0x7c3a55, 0xb86078, 0xdc8a98, 0xf2b8bc, 0xffe8e4),
            intArrayOf(0x2e1f1a, 0x64452a, 0x9c7038, 0xcc9c50, 0xeaca84, 0xfff2cc),
            intArrayOf(0x10282a, 0x1f5048, 0x34806a, 0x5cac8c, 0x9cd2b0, 0xe8f6dc),
        )
        private val ACCENTS = intArrayOf(0xffcf5c, 0x74c7ee, 0xf5a742, 0xd9702a, 0x86c46c, 0xe0574a, 0x9c2f3a)
        private val WHITES = intArrayOf(0xe4e8f2, 0xa9b4cf, 0x78839f)

        /** Palettes of 6 tones, from dark to light. The dark ones lean toward violet or blue. */
        private val SKIES = arrayOf(
            intArrayOf(0x0a1030, 0x1b2257, 0x33397f, 0x5a5fa8, 0x9a97cf, 0xfff0c0),
            intArrayOf(0x2a2350, 0x6a3d7c, 0xb8557f, 0xee7f74, 0xfbb483, 0xffeec2),
            intArrayOf(0x123a5c, 0x1f6f9c, 0x3fa3c4, 0x86cfd0, 0xd3ecc8, 0xfff6d8),
            intArrayOf(0x10305c, 0x1a5a9e, 0x2b88cf, 0x63b7e6, 0xb4e1ee, 0xfff6d8),
            intArrayOf(0x2b1a3f, 0x6b2c5e, 0xb8405a, 0xec7044, 0xf9ae4a, 0xffe9a8),
            intArrayOf(0x17223a, 0x2c405c, 0x486580, 0x7190a3, 0xa6bfc4, 0xf4f1dc),
            intArrayOf(0x090d22, 0x161f3e, 0x28355c, 0x43547c, 0x7284a0, 0xeae6cf),
            intArrayOf(0x1e2c48, 0x3d5878, 0x66859f, 0x97b0bd, 0xc9d8d6, 0xfaf3de),
            intArrayOf(0x28345a, 0x506a96, 0x86a0c4, 0xb8cbe0, 0xe2ebf3, 0xffffff),
            intArrayOf(0x2c3848, 0x586a76, 0x879698, 0xb0b9b0, 0xd6d8c6, 0xf7f1de),
        )
        private val CACHE = arrayOfNulls<Array<IntArray>>(SKIES.size)
        private val MUTED = floatArrayOf(.35f, .55f, .8f, 1.15f, 1.35f)
        internal val BAYER = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
        private val BIRDS = arrayOf(intArrayOf(0, 0), intArrayOf(9, 4), intArrayOf(-8, 5), intArrayOf(16, -1))

        // {x, y, size} as fractions
        private val MANY_CLOUDS = arrayOf(floatArrayOf(.10f, .50f, 1.25f), floatArrayOf(.52f, .56f, 1.0f), floatArrayOf(.88f, .66f, 1.35f), floatArrayOf(.33f, .30f, .8f))
        private val FEW_CLOUDS = arrayOf(floatArrayOf(.07f, .58f, .85f), floatArrayOf(.86f, .68f, .95f))
        private val PUFFS = arrayOf(
            floatArrayOf(-19f, -2f, 5f), floatArrayOf(-11f, -5f, 7f), floatArrayOf(0f, -9f, 10f),
            floatArrayOf(11f, -5f, 8f), floatArrayOf(20f, -2f, 5f), floatArrayOf(29f, 0f, 3f),
        )

        /** Strokes of each digit on a 4x10 grid. */
        private val DIGITS = arrayOf(
            arrayOf(intArrayOf(1, 0, 3, 0, 4, 1, 4, 9, 3, 10, 1, 10, 0, 9, 0, 1, 1, 0)),
            arrayOf(intArrayOf(0, 1, 2, 0, 2, 10), intArrayOf(0, 10, 4, 10)),
            arrayOf(intArrayOf(0, 2, 0, 1, 1, 0, 3, 0, 4, 1, 4, 4, 0, 9, 0, 10, 4, 10)),
            arrayOf(intArrayOf(0, 1, 1, 0, 3, 0, 4, 1, 4, 4, 3, 5, 1, 5), intArrayOf(3, 5, 4, 6, 4, 9, 3, 10, 1, 10, 0, 9)),
            arrayOf(intArrayOf(3, 0, 0, 7, 4, 7), intArrayOf(3, 4, 3, 10)),
            arrayOf(intArrayOf(4, 0, 0, 0, 0, 4, 3, 4, 4, 5, 4, 9, 3, 10, 1, 10, 0, 9)),
            arrayOf(intArrayOf(4, 1, 3, 0, 1, 0, 0, 1, 0, 9, 1, 10, 3, 10, 4, 9, 4, 6, 3, 5, 0, 5)),
            arrayOf(intArrayOf(0, 0, 4, 0, 4, 2, 1, 10)),
            arrayOf(intArrayOf(1, 0, 3, 0, 4, 1, 4, 4, 3, 5, 1, 5, 0, 4, 0, 1, 1, 0), intArrayOf(1, 5, 0, 6, 0, 9, 1, 10, 3, 10, 4, 9, 4, 6, 3, 5)),
            arrayOf(intArrayOf(4, 5, 1, 5, 0, 4, 0, 1, 1, 0, 3, 0, 4, 1, 4, 9, 3, 10, 1, 10, 0, 9)),
        )

        fun pal(e: State): IntArray = ramps(palette(e))[SKY]

        @Synchronized
        fun ramps(p: Int): Array<IntArray> {
            CACHE[p]?.let { return it }
            val b = SKIES[p].copyOf(17)
            WHITES.copyInto(b, CLOUD)
            ACCENTS.copyInto(b, 6)
            for (d in 0 until 24 step 8) b[PANEL] = b[PANEL] or (round(mix(channel(b[0], d), channel(b[1], d), .45f)) shl d)
            val r = Array(MATERIALS.size) { m ->
                val own = MATERIALS[m]
                if (own == null) b
                else IntArray(6) { i -> tint(own[i], b[i], if (p == 9) .62f else if (m == HOUSE) .15f else if (m == WATER) .42f else .3f) }
            }
            CACHE[p] = r
            return r
        }

        /** One color channel, 0-255; [d] is its shift: 0 blue, 8 green, 16 red. */
        private fun channel(c: Int, d: Int): Float = (c shr d and 255).toFloat()

        private fun lightOf(c: Int): Float = (.3f * channel(c, 16) + .59f * channel(c, 8) + .11f * channel(c, 0)) / 255

        /** The material's own color with the brightness of the current light, and tinted by it. */
        private fun tint(own: Int, light: Int, f: Float): Int {
            val q = mix(1f, lightOf(light) / max(.02f, lightOf(own)), .75f)
            var r = 0
            for (d in 0 until 24 step 8) r = r or (round(min(255f, mix(channel(own, d) * q, channel(light, d), f))) shl d)
            return r
        }

        /** Sky that matches a WMO weather code. */
        fun skyOf(c: Int): Int = when {
            c >= 95 -> STORM
            c in 71..77 || c == 85 || c == 86 -> SNOW
            c >= 51 -> RAIN
            c == 45 || c == 48 -> FOG
            c == 3 -> OVERCAST
            c == 2 -> CLOUDS
            else -> CLEAR
        }

        /** Whether still water freezes: when it snows at 0 °C or less, rounded as it is on the screen. */
        fun freezes(sky: Int, celsius: Double): Boolean = sky == SNOW && !celsius.isNaN() && Math.round(celsius) <= 0

        fun palette(e: State): Int {
            if (e.dayPart == NIGHT) return if (e.sky >= OVERCAST && e.sky != SNOW) 6 else 0
            return when (e.sky) {
                OVERCAST -> 7
                FOG -> 9
                RAIN, STORM -> 5
                SNOW -> 8
                else -> e.dayPart
            }
        }

        /** Repeatable pseudo-random number from 0 to 1. */
        fun hash(x: Int, y: Int): Float {
            var n = x * 374761393 + y * 668265263
            n = (n xor (n ushr 13)) * 1274126177
            n = n xor (n ushr 16)
            return (n and 0xffff) / 65535f
        }

        fun noise(x: Float, y: Float): Float {
            val xi = floor(x).toInt()
            val yi = floor(y).toInt()
            var fx = x - xi
            var fy = y - yi
            fx = fx * fx * (3 - 2 * fx)
            fy = fy * fy * (3 - 2 * fy)
            val a = hash(xi, yi)
            val b = hash(xi + 1, yi)
            val c = hash(xi, yi + 1)
            val d = hash(xi + 1, yi + 1)
            return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy
        }

        /** Several layers of noise, coarse to fine. */
        fun fbm(x: Float, y: Float): Float =
            noise(x, y) * .53f + noise(x * 2.1f + 9, y * 2.1f) * .28f + noise(x * 4.3f, y * 4.3f + 5) * .19f

        fun mix(a: Float, b: Float, f: Float): Float = a + (b - a) * max(0f, min(1f, f))

        private fun crater(x: Int, y: Int, cx: Float, cy: Float, r: Float): Boolean =
            (x - cx) * (x - cx) + (y - cy) * (y - cy) < r * r

        /** Whether a point of the moon falls in a crater; [a] is the scale. */
        fun craters(x: Int, y: Int, a: Float): Boolean =
            crater(x, y, -3 * a, -4 * a, 3.4f * a) || crater(x, y, 4 * a, 2 * a, 2.6f * a) ||
                crater(x, y, -4 * a, 5 * a, 1.8f * a) || crater(x, y, 3 * a, -6 * a, 1.5f * a)
    }
}

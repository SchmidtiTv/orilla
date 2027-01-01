package dev.nonit0.orilla.landscape

import dev.nonit0.orilla.cityart.paintLandmark
import dev.nonit0.orilla.scene.Scene
import kotlin.math.ceil
import kotlin.math.min

/**
 * The landscapes other than the lake. They share the sky and the texts with it; only the coast shares the water.
 * Each one is painted in its own file. No Android dependencies.
 */
object Landscape {
    const val LAKE = 0
    const val COAST = 1
    const val CITY = 2
    const val MEADOW = 3
    const val DESERT = 4
    /** How many can be picked for any place. */
    const val COUNT = 5
    /** The scene of its own that some cities have. It is never saved: it comes from the coordinates. */
    const val LANDMARK = 5

    /**
     * The one that suits a place. [elevations]: that of the place and those of three circles of 8 points at 3, 7 and 12 km
     * (the sea comes out as 0). [population] and [rainfall] (mm a year) are NaN when unknown.
     */
    fun classify(elevations: DoubleArray, population: Double, rainfall: Double): Int {
        val sea = (1..min(16, elevations.size - 1)).count { elevations[it] == 0.0 }
        val highest = elevations.max()
        return when {
            population >= 2_000_000 -> CITY
            sea >= 3 -> COAST
            population >= 250_000 -> CITY
            rainfall < 300 -> DESERT
            highest >= 1700 && highest - elevations[0] >= 600 -> LAKE
            else -> MEADOW
        }
    }

    fun paint(s: Scene, n: Int) = when (s.landscape) {
        LANDMARK -> s.paintLandmark(checkNotNull(s.state.city), n)
        COAST -> s.paintCoast(n)
        CITY -> s.paintCity(n)
        MEADOW -> s.paintMeadow(n)
        else -> s.paintDesert(n)
    }

    /** Which sides of the mountains and rocks get the sun, so the app can blend them when it goes past. */
    fun sunnySides(s: Scene): Boolean = when (s.landscape) {
        LAKE -> s.sunX < .34f * s.w
        DESERT -> s.sunX < (ROCK_LEFT + ROCK_RIGHT) / 2 * s.w
        else -> false
    }

    /** Whether that landscape has cars, people or animals moving on it. */
    fun hasMovers(s: Scene): Boolean = !s.state.skeleton && s.landscape in CITY..DESERT

    /** The app draws them separately, at whatever second it is; in the widget they are part of its 4 frames. */
    fun movers(s: Scene, seconds: Double): List<Mover> = when (if (s.state.skeleton) LAKE else s.landscape) {
        CITY -> traffic(s, seconds, true)
        MEADOW -> goats(s, seconds, true)
        DESERT -> camels(s, seconds, true)
        else -> emptyList()
    }
}

// What all of them need to know about the scene
internal val Scene.haze get() = if (overcast) 2.2f else 3.0f
internal val Scene.snowing get() = state.sky == Scene.SNOW
internal val Scene.raining get() = state.sky == Scene.RAIN || state.sky == Scene.STORM
internal val Scene.lightsOn get() = night || overcast || state.dayPart == Scene.SUNSET
/** Rows between the horizon and the foreground. */
internal val Scene.depth get() = ground - horizon

/** Exclusive upper bound of a loop that runs while i < [limit]. */
internal fun below(limit: Float): Int = ceil(limit).toInt()

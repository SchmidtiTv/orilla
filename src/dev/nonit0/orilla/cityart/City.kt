// Adapted from Skymere (https://github.com/biplov13b/Skymere), Copyright 2026 biplov13b, and changed for this app.
// Licensed under the Apache License, Version 2.0: see res/raw/skymere_license.txt.
package dev.nonit0.orilla.cityart

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The cities with a scene of their own.
 * [seed]: always draws the same city. [lat], [lon] and [reachKm]: its center and how far around it the scene is used.
 * [freshWater]: it is by a river or a lake, which can freeze, and not by the sea.
 * [tallX] and [wideX]: where the landmark stands across the scene, from 0 to 1, when the scene is tall or wide.
 * [size]: smaller than 1 for the landmarks that the temperature would cover, where it is written large.
 */
enum class City(
    val seed: Int, val lat: Double, val lon: Double, val reachKm: Double, val freshWater: Boolean,
    val tallX: Double, val wideX: Double, val size: Double = 1.0,
) {
    MUMBAI(201, 19.07283, 72.88261, 25.0, false, 0.42, .5),
    DELHI(202, 28.65195, 77.23149, 25.0, true, .5, .5),
    BANGALORE(203, 12.97194, 77.59369, 25.0, true, .5, .5),
    KANDY(204, 7.2906, 80.6336, 10.0, true, .6, .6),
    TOKYO(205, 35.6895, 139.69171, 25.0, true, .4, .5),
    KAWAGUCHIKO(206, 35.48933, 138.68832, 10.0, true, 0.36, .48, .8),
    LONDON(207, 51.50853, -0.12574, 25.0, true, .47, .47),
    PARIS(208, 48.85341, 2.3488, 25.0, true, .42, .5),
    NEW_YORK(209, 40.71427, -74.00597, 25.0, false, .3, .36),
    DUBAI(210, 25.07725, 55.30927, 25.0, false, 0.44, .5),
    SINGAPORE(211, 1.28967, 103.85007, 20.0, false, 0.42, .5),
    SYDNEY(212, -33.86785, 151.20732, 25.0, false, .6, .58),
    SAN_FRANCISCO(213, 37.77493, -122.41942, 11.0, false, .4, .36),
    ROME(214, 41.89193, 12.51133, 20.0, true, .52, .5),
    ISTANBUL(215, 41.01384, 28.94966, 25.0, false, 0.34, .48),
    CAIRO(216, 30.06263, 31.24967, 25.0, true, 0.37, .48, .88),
    RIO(217, -22.90642, -43.18223, 25.0, false, .42, .42),
    HONG_KONG(218, 22.27832, 114.17469, 25.0, false, .46, .46),
    BARCELONA(219, 41.38879, 2.15899, 15.0, false, 0.38, .48, .85),
    KOLKATA(220, 22.56263, 88.36304, 25.0, true, 0.44, .5),
    CHENNAI(221, 13.08784, 80.27847, 25.0, false, 0.40, .48),
    HYDERABAD(222, 17.38405, 78.45636, 25.0, true, 0.40, .5, .85),
    JAIPUR(223, 26.91962, 75.78781, 20.0, true, .5, .5, .8),
    AGRA(224, 27.18333, 78.01667, 15.0, true, 0.34, .5),
    VARANASI(225, 25.31668, 83.01041, 15.0, true, 0.36, .48),
    AMRITSAR(226, 31.62234, 74.87534, 12.0, true, 0.37, .46),
    LUCKNOW(227, 26.83928, 80.92313, 20.0, true, .5, .5, .8),
    KOCHI(228, 9.93988, 76.26022, 20.0, false, .5, .48),
    UDAIPUR(229, 24.58584, 73.71346, 12.0, true, .44, .44),
    PUNE(230, 18.51957, 73.85535, 20.0, true, .5, .48, .82),
    AHMEDABAD(231, 23.02579, 72.58727, 20.0, true, 0.39, .42);

    private fun kmTo(la: Double, lo: Double): Double {
        val r = PI / 180
        val a = sin((la - lat) * r / 2).pow(2) + cos(lat * r) * cos(la * r) * sin((lo - lon) * r / 2).pow(2)
        return 12742 * asin(sqrt(a.coerceIn(.0, 1.0)))
    }

    companion object {
        /** The closest one within reach, or null. */
        fun at(lat: Double, lon: Double): City? = entries.filter { it.kmTo(lat, lon) <= it.reachKm }.minByOrNull { it.kmTo(lat, lon) }
    }
}

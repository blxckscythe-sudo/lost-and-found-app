/**
 * Header: Provides haversineDistanceKm, computing the great-circle distance in kilometers between two lat/lng coordinate pairs.
 * A small, dependency-free math utility with no Android/Firebase coupling.
 * Used by HomeViewModel's "Nearest first" sort and by ItemRow to show "X km away" on each row.
 */

package com.example.lostandfound.util

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private const val EARTH_RADIUS_KM = 6371.0

/** Great-circle distance between two lat/lng points, in kilometers. */
fun haversineDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return EARTH_RADIUS_KM * c
}

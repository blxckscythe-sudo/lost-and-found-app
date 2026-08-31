package com.example.lostandfound.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Covers [haversineDistanceKm]'s edge cases and known-distance sanity checks. */
class GeoUtilsTest {

    @Test
    fun `same point is zero distance`() {
        val distance = haversineDistanceKm(40.7128, -74.0060, 40.7128, -74.0060)
        assertEquals(0.0, distance, 0.0001)
    }

    @Test
    fun `known city pair is approximately correct`() {
        // New York City to Los Angeles is ~3936 km great-circle.
        val distance = haversineDistanceKm(40.7128, -74.0060, 34.0522, -118.2437)
        assertTrue("expected ~3936km, was $distance", distance in 3900.0..3970.0)
    }

    @Test
    fun `distance is symmetric`() {
        val a = haversineDistanceKm(51.5074, -0.1278, 48.8566, 2.3522)
        val b = haversineDistanceKm(48.8566, 2.3522, 51.5074, -0.1278)
        assertEquals(a, b, 0.0001)
    }

    @Test
    fun `nearby points are a small distance apart`() {
        // Roughly 1.1km of latitude difference.
        val distance = haversineDistanceKm(40.0, -74.0, 40.01, -74.0)
        assertTrue("expected small distance, was $distance", distance in 0.5..2.0)
    }
}

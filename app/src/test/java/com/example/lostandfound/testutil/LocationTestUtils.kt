package com.example.lostandfound.testutil

import android.location.Location
import io.mockk.every
import io.mockk.mockk

/** [android.location.Location] is an Android SDK stub on the unit-test classpath (real methods
 *  throw); mock it instead of constructing one so tests can set just lat/lng. */
fun fakeLocation(latitude: Double, longitude: Double): Location =
    mockk<Location>(relaxed = true) {
        every { this@mockk.latitude } returns latitude
        every { this@mockk.longitude } returns longitude
    }

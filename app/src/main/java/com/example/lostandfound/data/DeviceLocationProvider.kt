/**
 * Header: Abstraction for fetching the device's last known location via FusedLocationProviderClient.
 * Returns null rather than throwing when location permission is missing or no fix is cached, so callers can degrade gracefully.
 * Backs HomeViewModel's "Nearest first" sort and is swappable with a fake in tests via DeviceLocationProviderProvider.
 */

package com.example.lostandfound.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.example.lostandfound.LostAndFoundApplication
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

interface DeviceLocationProvider {
    /** Null means no location permission or no cached fix — callers should degrade gracefully
     *  (e.g. fall back to an alphabetical sort) rather than treat this as an error. */
    suspend fun getLastKnownLocation(): Location?
}

/** [com.google.android.gms.location.FusedLocationProviderClient]-backed [DeviceLocationProvider]. */
class FusedDeviceLocationProvider(private val context: Context) : DeviceLocationProvider {

    private val client = LocationServices.getFusedLocationProviderClient(context)

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    override suspend fun getLastKnownLocation(): Location? {
        if (!hasLocationPermission()) return null
        return try {
            suspendCancellableCoroutine { continuation ->
                @Suppress("MissingPermission") // checked just above
                client.lastLocation
                    .addOnSuccessListener { location -> continuation.resume(location) }
                    .addOnFailureListener { continuation.resume(null) }
            }
        } catch (e: SecurityException) {
            null
        }
    }
}

object DeviceLocationProviderProvider {
    val provider: DeviceLocationProvider by lazy {
        FusedDeviceLocationProvider(LostAndFoundApplication.instance)
    }
}

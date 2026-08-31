/**
 * Header: Google Maps Compose wrappers for the app's two map use cases.
 * LocationPickerMap is a tap-to-drop-a-pin picker; ReadOnlySingleMap is a static, gesture-disabled single-marker view.
 * Used by Add/Edit Item to set coordinates and by Item Detail to display them.
 */

package com.example.lostandfound.ui.components.map

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

private const val DEFAULT_ZOOM = 15f

/** Center used for the picker's initial camera before any pin has been dropped — an
 *  arbitrary, zoomed-out starting point (not a real "current location" guess). */
private val UNSET_CENTER = LatLng(0.0, 0.0)
private const val UNSET_ZOOM = 1f

/** Tap-to-drop-a-pin location picker for Add/Edit Item. Only ever shows one marker — a new tap
 *  replaces it rather than accumulating pins. [initialPosition] is expected to be the caller's
 *  own state (e.g. the ViewModel's current lat/lng), so the marker/camera reflect it directly
 *  rather than tracking separate internal state. */
@Composable
fun LocationPickerMap(
    initialPosition: LatLng?,
    onLocationSelected: (LatLng) -> Unit,
    modifier: Modifier = Modifier
) {
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            initialPosition ?: UNSET_CENTER,
            if (initialPosition != null) DEFAULT_ZOOM else UNSET_ZOOM
        )
    }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        onMapClick = onLocationSelected
    ) {
        initialPosition?.let { position ->
            Marker(state = MarkerState(position = position))
        }
    }
}

/** Static, non-interactive map with one marker — used on Item Detail when coordinates are set. */
@Composable
fun ReadOnlySingleMap(position: LatLng, modifier: Modifier = Modifier) {
    val cameraPositionState = rememberCameraPositionState {
        this.position = CameraPosition.fromLatLngZoom(position, DEFAULT_ZOOM)
    }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        uiSettings = MapUiSettings(
            zoomControlsEnabled = false,
            scrollGesturesEnabled = false,
            zoomGesturesEnabled = false,
            tiltGesturesEnabled = false,
            rotationGesturesEnabled = false,
            myLocationButtonEnabled = false
        )
    ) {
        Marker(state = MarkerState(position = position))
    }
}

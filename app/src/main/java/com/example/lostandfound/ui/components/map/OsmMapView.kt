package com.example.lostandfound.ui.components.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.MapEventsOverlay

private const val DEFAULT_ZOOM = 15.0

/** Creates a single [MapView] tied to the current lifecycle — resume/pause forwarded so tile
 *  loading pauses in the background, and `onDetach()` called when the composable leaves
 *  composition to release tile-cache resources. Keep the returned instance stable (don't
 *  recreate it on every recomposition) by only calling this once per call site. */
@Composable
private fun rememberMapViewWithLifecycle(): MapView {
    val context = LocalContext.current
    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }
    return mapView
}

/** Tap-to-drop-a-pin location picker for Add/Edit Item. Only ever shows one marker — a new tap
 *  replaces it rather than accumulating pins. */
@Composable
fun LocationPickerMap(
    initialPosition: GeoPoint?,
    onLocationSelected: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier
) {
    val mapView = rememberMapViewWithLifecycle()
    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            view.overlays.clear()
            view.overlays.add(
                MapEventsOverlay(
                    object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                            onLocationSelected(p)
                            return true
                        }

                        override fun longPressHelper(p: GeoPoint): Boolean = false
                    }
                )
            )
            if (initialPosition != null) {
                view.overlays.add(
                    Marker(view).apply {
                        position = initialPosition
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                )
                view.controller.setCenter(initialPosition)
            }
            view.controller.setZoom(DEFAULT_ZOOM)
            view.invalidate()
        }
    )
}

/** Static, non-interactive map with one marker — used on Item Detail when coordinates are set. */
@Composable
fun ReadOnlySingleMap(position: GeoPoint, modifier: Modifier = Modifier) {
    val mapView = rememberMapViewWithLifecycle()
    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            view.overlays.clear()
            view.overlays.add(
                Marker(view).apply {
                    this.position = position
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                }
            )
            view.controller.setZoom(DEFAULT_ZOOM)
            view.controller.setCenter(position)
            view.invalidate()
        }
    )
}

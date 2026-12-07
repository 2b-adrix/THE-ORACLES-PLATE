package com.example.theoraclesplate.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.preference.PreferenceManager
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@Composable
fun OsmMapView(
    driverLat: Double,
    driverLng: Double,
    customerLat: Double = -33.8688,
    customerLng: Double = 151.2093,
    modifier: Modifier = Modifier.fillMaxSize()
) {
    val context = LocalContext.current

    // Initialize osmdroid configuration
    remember(context) {
        Configuration.getInstance().load(
            context,
            PreferenceManager.getDefaultSharedPreferences(context)
        )
        Configuration.getInstance().userAgentValue = context.packageName
        true
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(15.0)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { map ->
            map.overlays.clear()

            val driverPoint = GeoPoint(driverLat, driverLng)
            val customerPoint = GeoPoint(customerLat, customerLng)

            // Driver Marker
            val driverMarker = Marker(map).apply {
                position = driverPoint
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = "Delivery Rider (Live)"
            }

            // Customer Marker
            val customerMarker = Marker(map).apply {
                position = customerPoint
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = "Delivery Address"
            }

            map.overlays.add(driverMarker)
            map.overlays.add(customerMarker)

            // Center map on driver position
            map.controller.animateTo(driverPoint)
            map.invalidate()
        }
    )
}

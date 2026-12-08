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
    driverLat: Double?,
    driverLng: Double?,
    customerLat: Double,
    customerLng: Double,
    pickupLat: Double? = null,
    pickupLng: Double? = null,
    modifier: Modifier = Modifier.fillMaxSize()
) {
    val context = LocalContext.current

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

            if (pickupLat != null && pickupLng != null) {
                val pickupMarker = Marker(map).apply {
                    position = GeoPoint(pickupLat, pickupLng)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = "Restaurant Pickup"
                }
                map.overlays.add(pickupMarker)
            }

            if (driverLat != null && driverLng != null) {
                val driverMarker = Marker(map).apply {
                    position = GeoPoint(driverLat, driverLng)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = "Delivery Rider (Live)"
                }
                map.overlays.add(driverMarker)
            }

            val customerPoint = GeoPoint(customerLat, customerLng)
            val customerMarker = Marker(map).apply {
                position = customerPoint
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = "Delivery Address"
            }
            map.overlays.add(customerMarker)

            val focusPoint = when {
                driverLat != null && driverLng != null -> GeoPoint(driverLat, driverLng)
                pickupLat != null && pickupLng != null -> GeoPoint(pickupLat, pickupLng)
                else -> customerPoint
            }
            map.controller.animateTo(focusPoint)
            map.invalidate()
        }
    )
}

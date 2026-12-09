package com.example.theoraclesplate.ui.components

import android.graphics.Paint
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
import org.osmdroid.views.overlay.Polyline

@Composable
fun OsmMapView(
    driverLat: Double?,
    driverLng: Double?,
    customerLat: Double,
    customerLng: Double,
    pickupLat: Double? = null,
    pickupLng: Double? = null,
    routeToPickupFirst: Boolean = false,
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

            val pickupPoint = if (pickupLat != null && pickupLng != null) GeoPoint(pickupLat, pickupLng) else null
            val driverPoint = if (driverLat != null && driverLng != null) GeoPoint(driverLat, driverLng) else null
            val customerPoint = GeoPoint(customerLat, customerLng)

            if (pickupPoint != null) {
                val restaurantRouteLine = Polyline(map).apply {
                    setPoints(listOf(pickupPoint, customerPoint))
                    outlinePaint.color = 0xFF3B82F6.toInt()
                    outlinePaint.strokeWidth = 8f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    outlinePaint.isAntiAlias = true
                }
                map.overlays.add(restaurantRouteLine)
            }

            if (driverPoint != null) {
                val activeLegPoints = if (routeToPickupFirst && pickupPoint != null) {
                    listOf(driverPoint, pickupPoint)
                } else {
                    listOf(driverPoint, customerPoint)
                }
                val activeLegLine = Polyline(map).apply {
                    setPoints(activeLegPoints)
                    outlinePaint.color = 0xFF22C55E.toInt()
                    outlinePaint.strokeWidth = 10f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    outlinePaint.isAntiAlias = true
                }
                map.overlays.add(activeLegLine)
            }

            if (pickupPoint != null) {
                val pickupMarker = Marker(map).apply {
                    position = pickupPoint
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = "Restaurant Pickup"
                }
                map.overlays.add(pickupMarker)
            }

            if (driverPoint != null) {
                val driverMarker = Marker(map).apply {
                    position = driverPoint
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = "Delivery Rider (Live)"
                }
                map.overlays.add(driverMarker)
            }

            val customerMarker = Marker(map).apply {
                position = customerPoint
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = "Delivery Address"
            }
            map.overlays.add(customerMarker)

            val focusPoint = driverPoint ?: pickupPoint ?: customerPoint
            map.controller.animateTo(focusPoint)
            map.invalidate()
        }
    )
}

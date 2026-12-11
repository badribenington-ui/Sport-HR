package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.SportType
import com.example.data.model.TrackPointEntity
import com.example.ui.theme.CyclingBlue
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HeartRose
import com.example.ui.theme.SportOutline
import com.example.ui.theme.SportSurface
import com.example.ui.theme.SportSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.util.Locale

@Composable
fun RouteMapCard(
    trackPoints: List<TrackPointEntity>,
    sportType: SportType,
    useOnlineTiles: Boolean,
    isOnline: Boolean,
    modifier: Modifier = Modifier,
    showEmptyPlaceholder: Boolean = true
) {
    var forceOfflineCanvas by remember { mutableStateOf(false) }
    val showOsmMap = useOnlineTiles && isOnline && !forceOfflineCanvas

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(SportSurfaceVariant)
    ) {
        if (trackPoints.isEmpty() && showEmptyPlaceholder) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = "Peta GPS",
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Menunggu koordinat rute GPS",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Jalur perjalanan akan tergambar otomatis saat sinyal GPS terkunci, baik online maupun offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        } else if (showOsmMap) {
            OsmRouteMapView(
                trackPoints = trackPoints,
                sportType = sportType,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            OfflineVectorRouteCanvas(
                trackPoints = trackPoints,
                sportType = sportType,
                isOfflineNetwork = !isOnline,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top overlay badge + mode toggle
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = SportSurface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(12.dp),
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!isOnline) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = "Mode Offline",
                            tint = TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = when {
                            !isOnline -> "Offline Vector Map"
                            forceOfflineCanvas -> "Mode Jalur Minimal"
                            !useOnlineTiles -> "Peta Offline"
                            else -> "OpenStreetMap"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (useOnlineTiles && isOnline) {
                FilledTonalIconButton(
                    onClick = { forceOfflineCanvas = !forceOfflineCanvas },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = "Ubah tampilan peta",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OsmRouteMapView(
    trackPoints: List<TrackPointEntity>,
    sportType: SportType,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            setUseDataConnection(true)
            controller.setZoom(16.0)
            // Default center Indonesia (Jakarta) before first GPS lock
            controller.setCenter(GeoPoint(-6.2088, 106.8456))
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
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

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            view.overlays.clear()
            if (trackPoints.isNotEmpty()) {
                val geoPoints = trackPoints.map { GeoPoint(it.latitude, it.longitude) }
                val lineColor = if (sportType == SportType.RUNNING) {
                    AndroidColor.parseColor("#007A6E")
                } else {
                    AndroidColor.parseColor("#0284C7")
                }

                if (geoPoints.size >= 2) {
                    val polyline = Polyline(view).apply {
                        setPoints(geoPoints)
                        outlinePaint.color = lineColor
                        outlinePaint.strokeWidth = 11f
                        outlinePaint.isAntiAlias = true
                    }
                    view.overlays.add(polyline)
                }

                val startMarker = Marker(view).apply {
                    position = geoPoints.first()
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = "Titik Mulai"
                }
                view.overlays.add(startMarker)

                if (geoPoints.size > 1) {
                    val endMarker = Marker(view).apply {
                        position = geoPoints.last()
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        title = "Posisi Terakhir"
                    }
                    view.overlays.add(endMarker)

                    val box = BoundingBox.fromGeoPointsSafe(geoPoints)
                    view.post {
                        runCatching {
                            view.zoomToBoundingBox(box, true, 80)
                        }
                    }
                } else {
                    view.controller.animateTo(geoPoints.first())
                }
            }
            view.invalidate()
        }
    )
}

@Composable
fun OfflineVectorRouteCanvas(
    trackPoints: List<TrackPointEntity>,
    sportType: SportType,
    isOfflineNetwork: Boolean,
    modifier: Modifier = Modifier
) {
    val routeColor = if (sportType == SportType.RUNNING) EmeraldPrimary else CyclingBlue

    Box(
        modifier = modifier
            .background(Color(0xFFF3F6F9))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridStep = 28.dp.toPx()
            var gx = 0f
            while (gx < size.width) {
                drawLine(
                    color = SportOutline.copy(alpha = 0.7f),
                    start = Offset(gx, 0f),
                    end = Offset(gx, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                gx += gridStep
            }
            var gy = 0f
            while (gy < size.height) {
                drawLine(
                    color = SportOutline.copy(alpha = 0.7f),
                    start = Offset(0f, gy),
                    end = Offset(size.width, gy),
                    strokeWidth = 1.dp.toPx()
                )
                gy += gridStep
            }

            if (trackPoints.isNotEmpty()) {
                val pad = 36.dp.toPx()
                val drawW = (size.width - pad * 2).coerceAtLeast(10f)
                val drawH = (size.height - pad * 2).coerceAtLeast(10f)

                val minLat = trackPoints.minOf { it.latitude }
                val maxLat = trackPoints.maxOf { it.latitude }
                val minLon = trackPoints.minOf { it.longitude }
                val maxLon = trackPoints.maxOf { it.longitude }

                val latSpan = (maxLat - minLat).coerceAtLeast(0.0005)
                val lonSpan = (maxLon - minLon).coerceAtLeast(0.0005)

                fun toOffset(pt: TrackPointEntity): Offset {
                    val nx = ((pt.longitude - minLon) / lonSpan).toFloat()
                    val ny = ((pt.latitude - minLat) / latSpan).toFloat()
                    return Offset(
                        x = pad + nx * drawW,
                        y = pad + (1f - ny) * drawH
                    )
                }

                val path = Path()
                val mapped = trackPoints.map(::toOffset)
                mapped.forEachIndexed { idx, offset ->
                    if (idx == 0) path.moveTo(offset.x, offset.y) else path.lineTo(offset.x, offset.y)
                }

                if (mapped.size >= 2) {
                    drawPath(
                        path = path,
                        color = routeColor.copy(alpha = 0.22f),
                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = path,
                        color = routeColor,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Start point
                drawCircle(
                    color = Color.White,
                    radius = 8.dp.toPx(),
                    center = mapped.first()
                )
                drawCircle(
                    color = EmeraldPrimary,
                    radius = 5.dp.toPx(),
                    center = mapped.first()
                )

                // Current / End point
                drawCircle(
                    color = Color.White,
                    radius = 9.dp.toPx(),
                    center = mapped.last()
                )
                drawCircle(
                    color = HeartRose,
                    radius = 6.dp.toPx(),
                    center = mapped.last()
                )
            }
        }

        if (trackPoints.isNotEmpty()) {
            val last = trackPoints.last()
            Surface(
                color = SportSurface.copy(alpha = 0.9f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = String.format(
                        Locale.US,
                        "%.5f, %.5f • %d titik GPS%s",
                        last.latitude,
                        last.longitude,
                        trackPoints.size,
                        if (isOfflineNetwork) " (Offline)" else ""
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

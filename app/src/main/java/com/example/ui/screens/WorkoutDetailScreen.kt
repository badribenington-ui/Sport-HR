package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.SportType
import com.example.data.model.WorkoutWithDetails
import com.example.ui.components.MetricLineChart
import com.example.ui.components.RouteMapCard
import com.example.ui.theme.CyclingBlue
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.HeartRose
import com.example.ui.theme.SportBackground
import com.example.ui.theme.SportOutline
import com.example.ui.theme.SportSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.Formatters
import java.util.Locale

@Composable
fun WorkoutDetailScreen(
    detail: WorkoutWithDetails?,
    useOnlineTiles: Boolean,
    isOnline: Boolean,
    onBack: () -> Unit,
    onDeleteWorkout: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SportBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        if (detail == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Data latihan tidak ditemukan", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onBack) { Text("Kembali") }
            }
            return
        }

        val w = detail.workout
        val isRun = w.sportType == SportType.RUNNING
        val sportColor = if (isRun) EmeraldPrimary else CyclingBlue

        val paceSeries = remember(detail.trackPoints) {
            detail.trackPoints
                .filter { it.speedMps > 0.4f }
                .map { (1000f / it.speedMps).coerceIn(120f, 1200f) }
        }
        val speedSeries = remember(detail.trackPoints) {
            detail.trackPoints.map { it.speedMps * 3.6f }
        }
        val hrSeries = remember(detail.heartRateSamples) {
            detail.heartRateSamples.map { it.bpm.toFloat() }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                        }
                        Column {
                            Text(
                                text = "Detail ${w.sportType.labelId}",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = Formatters.formatDateTime(w.startTimeMillis),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                    }

                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = ErrorRed)
                    }
                }
            }

            // Route Map
            item {
                RouteMapCard(
                    trackPoints = detail.trackPoints,
                    sportType = w.sportType,
                    useOnlineTiles = useOnlineTiles,
                    isOnline = isOnline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                )
            }

            // Metrics summary grid
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SportSurface)
                        .border(1.dp, SportOutline, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        DetailMetric("Total Jarak", Formatters.formatDistanceKm(w.distanceMeters), sportColor)
                        DetailMetric("Durasi", Formatters.formatDuration(w.durationMillis), TextPrimary)
                        DetailMetric("Kalori Est.", "${w.caloriesEstimate} kkal", TextPrimary)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        DetailMetric(
                            if (isRun) "Rata-rata Pace" else "Kec. Rata-rata",
                            if (isRun) Formatters.formatPace(w.avgPaceSecPerKm) else Formatters.formatSpeedKmh(w.avgSpeedMps),
                            TextPrimary
                        )
                        DetailMetric(
                            if (isRun) "Pace Terbaik" else "Kec. Maksimum",
                            if (isRun) Formatters.formatPace(w.bestPaceSecPerKm) else Formatters.formatSpeedKmh(w.maxSpeedMps),
                            sportColor
                        )
                        DetailMetric(
                            "Titik GPS",
                            "${detail.trackPoints.size}",
                            TextMuted
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        DetailMetric("HR Rata-rata", w.avgBpm?.let { "$it BPM" } ?: "--", HeartRose)
                        DetailMetric("HR Maks", w.maxBpm?.let { "$it BPM" } ?: "--", HeartRose)
                        DetailMetric("HR Min", w.minBpm?.let { "$it BPM" } ?: "--", TextSecondary)
                    }
                    if (!w.hrDeviceName.isNullOrBlank()) {
                        Text(
                            text = "Sensor HR: ${w.hrDeviceName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                    }
                    if (w.notes.isNotBlank()) {
                        Text(
                            text = "Catatan: ${w.notes}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Pace / Speed Chart
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SportSurface)
                        .border(1.dp, SportOutline, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = if (isRun) "Grafik Perubahan Pace" else "Grafik Kecepatan Bersepeda",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (isRun) {
                        MetricLineChart(
                            values = paceSeries,
                            lineColor = EmeraldPrimary,
                            emptyText = "Belum cukup koordinat GPS untuk grafik perubahan pace.",
                            valueFormatter = { Formatters.formatPace(it.toDouble()) },
                            invertY = true
                        )
                    } else {
                        MetricLineChart(
                            values = speedSeries,
                            lineColor = CyclingBlue,
                            emptyText = "Belum cukup koordinat GPS untuk grafik kecepatan.",
                            valueFormatter = { String.format(Locale("id", "ID"), "%.1f km/j", it) }
                        )
                    }
                }
            }

            // Heart Rate Chart
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SportSurface)
                        .border(1.dp, SportOutline, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Grafik Detak Jantung (BPM)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    MetricLineChart(
                        values = hrSeries,
                        lineColor = HeartRose,
                        emptyText = "Tidak ada data detak jantung BLE pada sesi ini.",
                        valueFormatter = { "${it.toInt()} BPM" }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showDeleteConfirm && detail != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus Sesi Ini?") },
            text = { Text("Data GPS dan detak jantung untuk sesi ini akan dihapus permanen.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteWorkout(detail.workout.id)
                        onBack()
                    }
                ) {
                    Text("Hapus", color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun DetailMetric(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

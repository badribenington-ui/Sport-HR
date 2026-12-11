package com.example.ui.screens

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ble.BleConnectionStatus
import com.example.ble.BleHeartRateUiState
import com.example.data.model.SportType
import com.example.service.GpsSignalState
import com.example.service.LiveTrackingState
import com.example.service.TrackingStatus
import com.example.ui.components.MetricLineChart
import com.example.ui.components.RouteMapCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldContainer
import com.example.ui.theme.CyclingBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedContainer
import com.example.ui.theme.HeartRose
import com.example.ui.theme.HeartRoseContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SportBackground
import com.example.ui.theme.SportOutline
import com.example.ui.theme.SportSurface
import com.example.ui.theme.SportSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.Formatters

@Composable
fun LiveTrackingScreen(
    liveState: LiveTrackingState,
    bleState: BleHeartRateUiState,
    keepScreenOn: Boolean,
    useOnlineTiles: Boolean,
    isOnline: Boolean,
    onBackToDashboard: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStopAndSave: (String) -> Unit,
    onDiscard: () -> Unit,
    onOpenBleSheet: () -> Unit,
    onOpenFullMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activity = LocalActivity.current
    DisposableEffect(keepScreenOn, activity) {
        if (keepScreenOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    BackHandler { onBackToDashboard() }

    var showFinishDialog by remember { mutableStateOf(false) }
    var workoutNotes by remember { mutableStateOf("") }

    val primarySportColor = if (liveState.sportType == SportType.RUNNING) EmeraldPrimary else CyclingBlue

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SportBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackToDashboard) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali ke Beranda")
                    }
                    Column {
                        Text(
                            text = "Pelacakan ${liveState.sportType.labelId}",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = if (liveState.status == TrackingStatus.PAUSED) "Dijeda" else "Aktif di Latar Belakang",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (liveState.status == TrackingStatus.PAUSED) AmberGold else primarySportColor
                        )
                    }
                }

                GpsStatusPill(gpsState = liveState.gpsState)
            }

            // GPS Unavailable / Error Banner
            if (liveState.gpsState is GpsSignalState.Unavailable) {
                Surface(
                    color = ErrorRedContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.GpsOff, contentDescription = null, tint = ErrorRed)
                        Text(
                            text = liveState.gpsState.reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Primary Timer & Distance Hero Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(SportSurface)
                    .border(1.dp, SportOutline, RoundedCornerShape(24.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "DURASI LATIHAN",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted
                )
                Text(
                    text = Formatters.formatDuration(liveState.elapsedMillis),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 46.sp,
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("JARAK", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(
                            text = Formatters.formatKmValue(liveState.distanceMeters / 1000.0),
                            style = MaterialTheme.typography.displayMedium,
                            color = primarySportColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text("kilometer", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (liveState.sportType == SportType.RUNNING) {
                            Text("PACE SAAT INI", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = Formatters.formatPace(liveState.currentPaceSecPerKm),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text("menit / km", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        } else {
                            Text("KECEPATAN", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = Formatters.formatSpeedNumber(liveState.currentSpeedMps.toDouble()),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text("km / jam", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }
            }

            // Secondary Speed / Pace Breakdown Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (liveState.sportType == SportType.RUNNING) {
                    LiveMetricBox(
                        label = "Rata-rata Pace",
                        value = Formatters.formatPace(liveState.avgPaceSecPerKm),
                        modifier = Modifier.weight(1f)
                    )
                    LiveMetricBox(
                        label = "Pace Terbaik",
                        value = Formatters.formatPace(liveState.bestPaceSecPerKm),
                        modifier = Modifier.weight(1f)
                    )
                    LiveMetricBox(
                        label = "Kecepatan Maks",
                        value = Formatters.formatSpeedKmh(liveState.maxSpeedMps),
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LiveMetricBox(
                        label = "Kec. Rata-rata",
                        value = Formatters.formatSpeedKmh(liveState.avgSpeedMps),
                        modifier = Modifier.weight(1f)
                    )
                    LiveMetricBox(
                        label = "Kec. Maksimum",
                        value = Formatters.formatSpeedKmh(liveState.maxSpeedMps),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Large, High-Readability Heart Rate (BPM) Card for Huawei Band 11
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(SportSurface)
                    .border(1.dp, HeartRose.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenBleSheet)
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(HeartRoseContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = "Detak Jantung",
                                tint = HeartRose,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Detak Jantung (BPM)",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = when (val st = bleState.status) {
                                    is BleConnectionStatus.Connected -> "Terhubung: ${st.deviceName}"
                                    is BleConnectionStatus.Reconnecting -> "Menyambung ulang (${st.attempt})…"
                                    is BleConnectionStatus.Incompatible -> "Protokol BLE tidak kompatibel — ketuk info"
                                    else -> "Ketuk untuk hubungkan Huawei Band 11"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (bleState.status is BleConnectionStatus.Connected) EmeraldPrimary else TextMuted
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = (liveState.currentBpm ?: bleState.currentBpm)?.toString() ?: "--",
                            style = MaterialTheme.typography.displayLarge,
                            color = HeartRose,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "BPM",
                            style = MaterialTheme.typography.labelLarge,
                            color = HeartRose,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }

                if (liveState.heartRateSamples.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Rata-rata: ${liveState.avgBpm ?: "--"} BPM",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "Maksimum: ${liveState.maxBpm ?: "--"} BPM",
                            style = MaterialTheme.typography.labelMedium,
                            color = HeartRose,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    MetricLineChart(
                        values = liveState.heartRateSamples.takeLast(45).map { it.bpm.toFloat() },
                        lineColor = HeartRose,
                        emptyText = "Mengumpulkan data BPM…",
                        valueFormatter = { "${it.toInt()} BPM" }
                    )
                }
            }

            // Live Route Mini-Map
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(SportSurface)
                    .border(1.dp, SportOutline, RoundedCornerShape(20.dp))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Rute Perjalanan (${liveState.trackPoints.size} titik)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    TextButton(onClick = onOpenFullMap) {
                        Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Peta Penuh")
                    }
                }
                RouteMapCard(
                    trackPoints = liveState.trackPoints,
                    sportType = liveState.sportType,
                    useOnlineTiles = useOnlineTiles,
                    isOnline = isOnline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                )
            }

            // Controls: Pause/Resume & Finish
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (liveState.status == TrackingStatus.ACTIVE) {
                    OutlinedButton(
                        onClick = onPause,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("pause_workout_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Jeda", style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    Button(
                        onClick = onResume,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("resume_workout_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primarySportColor)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Lanjut", style = MaterialTheme.typography.titleMedium)
                    }
                }

                Button(
                    onClick = { showFinishDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("finish_workout_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HeartRose),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Selesai", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }

    if (showFinishDialog) {
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text("Simpan Sesi ${liveState.sportType.labelId}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Jarak: ${Formatters.formatDistanceKm(liveState.distanceMeters)} • Durasi: ${Formatters.formatDuration(liveState.elapsedMillis)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = workoutNotes,
                        onValueChange = { workoutNotes = it },
                        label = { Text("Catatan latihan (opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFinishDialog = false
                        onStopAndSave(workoutNotes)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showFinishDialog = false
                            onDiscard()
                        }
                    ) {
                        Text("Buang", color = ErrorRed)
                    }
                    TextButton(onClick = { showFinishDialog = false }) {
                        Text("Batal")
                    }
                }
            }
        )
    }
}

@Composable
private fun GpsStatusPill(gpsState: GpsSignalState) {
    val (bg, fg, label) = when (gpsState) {
        is GpsSignalState.Locked -> Triple(EmeraldContainer, EmeraldPrimary, "GPS ±${gpsState.accuracyMeters.toInt()}m")
        GpsSignalState.Searching -> Triple(AmberGoldContainer, AmberGold, "Cari GPS…")
        is GpsSignalState.Unavailable -> Triple(ErrorRedContainer, ErrorRed, "GPS Mati")
        GpsSignalState.Idle -> Triple(SportSurfaceVariant, TextMuted, "GPS Siap")
    }
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = if (gpsState is GpsSignalState.Unavailable) Icons.Rounded.GpsOff else Icons.Rounded.GpsFixed,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun LiveMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(SportSurface)
            .border(1.dp, SportOutline, RoundedCornerShape(16.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

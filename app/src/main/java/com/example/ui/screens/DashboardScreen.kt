package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ble.BleConnectionStatus
import com.example.ble.BleHeartRateUiState
import com.example.data.model.DashboardSummary
import com.example.data.model.SportType
import com.example.data.model.UserSettings
import com.example.service.LiveTrackingState
import com.example.service.TrackingStatus
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldContainer
import com.example.ui.theme.CyclingBlue
import com.example.ui.theme.CyclingBlueContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HeartRose
import com.example.ui.theme.HeartRoseContainer
import com.example.ui.theme.SportBackground
import com.example.ui.theme.SportOutline
import com.example.ui.theme.SportSurface
import com.example.ui.theme.SportSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.Formatters

@Composable
fun DashboardScreen(
    summary: DashboardSummary,
    settings: UserSettings,
    bleState: BleHeartRateUiState,
    liveTracking: LiveTrackingState,
    onStartWorkout: (SportType) -> Unit,
    onOpenLiveTracking: () -> Unit,
    onOpenBleSheet: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onDismissHyperOsTip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SportBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header & BLE Pill
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SportTrack HR",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Lari • Bersepeda • Huawei Band 11",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }

                    BleQuickPill(
                        bleState = bleState,
                        onClick = onOpenBleSheet
                    )
                }
            }

            // Active Workout Resume Banner
            item {
                AnimatedVisibility(visible = liveTracking.status != TrackingStatus.IDLE) {
                    Surface(
                        color = if (liveTracking.sportType == SportType.RUNNING) EmeraldPrimary else CyclingBlue,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenLiveTracking)
                            .testTag("resume_active_workout_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${liveTracking.sportType.labelId} Sedang Berjalan",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${Formatters.formatDuration(liveTracking.elapsedMillis)} • ${Formatters.formatDistanceKm(liveTracking.distanceMeters)}${liveTracking.currentBpm?.let { " • $it BPM" } ?: ""}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Buka Tracking",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
            }

            // Hero Athletic Illustration Card + Big Action Buttons
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(SportSurface)
                        .border(1.dp, SportOutline, RoundedCornerShape(24.dp))
                        .padding(16.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_sport),
                        contentDescription = "Ilustrasi lari dan bersepeda dengan detak jantung",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Siap Latihan Hari Ini?",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "GPS foreground tetap merekam saat layar mati & tanpa internet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BigSportStartButton(
                            label = "Mulai Lari",
                            icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                            gradientColors = listOf(Color(0xFF007A6E), Color(0xFF0D9488)),
                            testTag = "start_running_button",
                            onClick = { onStartWorkout(SportType.RUNNING) },
                            modifier = Modifier.weight(1f)
                        )
                        BigSportStartButton(
                            label = "Mulai Bersepeda",
                            icon = Icons.AutoMirrored.Rounded.DirectionsBike,
                            gradientColors = listOf(Color(0xFF0284C7), Color(0xFF0369A1)),
                            testTag = "start_cycling_button",
                            onClick = { onStartWorkout(SportType.CYCLING) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // HyperOS / POCO X6 Pro Battery Stability Tip
            if (!settings.hyperOsTipDismissed) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(AmberGoldContainer)
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BatteryChargingFull,
                                    contentDescription = null,
                                    tint = AmberGold
                                )
                                Text(
                                    text = "Optimasi HyperOS POCO X6 Pro",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }
                            IconButton(
                                onClick = onDismissHyperOsTip,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Tutup tips",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = "Agar pelacakan GPS & BLE tidak dihentikan sistem saat layar mati, atur Baterai aplikasi ke 'Tanpa pembatasan' (No restrictions).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenBatterySettings,
                            modifier = Modifier.height(40.dp)
                        ) {
                            Text("Buka Pengaturan Baterai")
                        }
                    }
                }
            }

            // Distance Summary Cards (Today, Week, Month)
            item {
                Text(
                    text = "Ringkasan Jarak",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DistanceSummaryTile(
                        title = "Hari Ini",
                        km = summary.todayDistanceKm,
                        accent = EmeraldPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    DistanceSummaryTile(
                        title = "Minggu Ini",
                        km = summary.weekDistanceKm,
                        accent = CyclingBlue,
                        modifier = Modifier.weight(1f)
                    )
                    DistanceSummaryTile(
                        title = "Bulan Ini",
                        km = summary.monthDistanceKm,
                        accent = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Weekly Goal Quick Progress Card
            item {
                val weekPct = (summary.weekDistanceKm / settings.weeklyTargetKm.coerceAtLeast(1.0))
                    .toFloat()
                    .coerceIn(0f, 1f)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SportSurface)
                        .border(1.dp, SportOutline, RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenGoals)
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Target Jarak Mingguan",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "${Formatters.formatKmValue(summary.weekDistanceKm)} / ${Formatters.formatKmValue(settings.weeklyTargetKm)} km",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { weekPct },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape),
                        color = EmeraldPrimary,
                        trackColor = SportSurfaceVariant
                    )
                }
            }

            // Detailed Performance Metrics (5 remaining dashboard metrics)
            item {
                Text(
                    text = "Statistik Kebugaran",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTileCard(
                            icon = Icons.Rounded.Timer,
                            iconTint = EmeraldPrimary,
                            iconBg = EmeraldContainer,
                            label = "Total Waktu Olahraga",
                            value = Formatters.formatDurationReadable(summary.totalDurationMillis),
                            modifier = Modifier.weight(1f)
                        )
                        StatTileCard(
                            icon = Icons.Rounded.FitnessCenter,
                            iconTint = CyclingBlue,
                            iconBg = CyclingBlueContainer,
                            label = "Jumlah Sesi",
                            value = "${summary.totalSessions} sesi",
                            subtext = "${summary.runningSessions} lari • ${summary.cyclingSessions} sepeda",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTileCard(
                            icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                            iconTint = EmeraldPrimary,
                            iconBg = EmeraldContainer,
                            label = "Rata-rata Pace Lari",
                            value = if (summary.avgRunningPaceSecPerKm > 0) {
                                "${Formatters.formatPace(summary.avgRunningPaceSecPerKm)} /km"
                            } else "--'--\"",
                            modifier = Modifier.weight(1f)
                        )
                        StatTileCard(
                            icon = Icons.Rounded.Speed,
                            iconTint = CyclingBlue,
                            iconBg = CyclingBlueContainer,
                            label = "Rata-rata Sepeda",
                            value = if (summary.avgCyclingSpeedKmh > 0) {
                                String.format(java.util.Locale("id", "ID"), "%.1f km/j", summary.avgCyclingSpeedKmh)
                            } else "0.0 km/j",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    StatTileCard(
                        icon = Icons.Rounded.Favorite,
                        iconTint = HeartRose,
                        iconBg = HeartRoseContainer,
                        label = "Rata-rata Detak Jantung (Semua Sesi)",
                        value = summary.avgHeartRateBpm?.let { "$it BPM" } ?: "Belum ada data HR",
                        subtext = if (summary.avgHeartRateBpm == null) {
                            "Hubungkan Huawei Band 11 saat berolahraga"
                        } else "Dihitung dari rekaman BLE Heart Rate",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun BleQuickPill(
    bleState: BleHeartRateUiState,
    onClick: () -> Unit
) {
    val isConnected = bleState.status is BleConnectionStatus.Connected
    val bg = if (isConnected) HeartRoseContainer else SportSurface
    val border = if (isConnected) HeartRose.copy(alpha = 0.4f) else SportOutline
    val tint = if (isConnected) HeartRose else TextSecondary

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("ble_status_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (isConnected) Icons.Rounded.BluetoothConnected else Icons.Rounded.Bluetooth,
            contentDescription = "Status Huawei Band 11",
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = when (val st = bleState.status) {
                is BleConnectionStatus.Connected -> bleState.currentBpm?.let { "$it BPM" } ?: st.deviceName.take(12)
                is BleConnectionStatus.Reconnecting -> "Menyambung…"
                is BleConnectionStatus.Scanning -> "Mencari…"
                else -> "Band HR"
            },
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun BigSportStartButton(
    label: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .height(64.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(gradientColors))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DistanceSummaryTile(
    title: String,
    km: Double,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(SportSurface)
            .border(1.dp, SportOutline, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = Formatters.formatKmValue(km),
            style = MaterialTheme.typography.headlineMedium,
            color = accent,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "km",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
    }
}

@Composable
private fun StatTileCard(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    label: String,
    value: String,
    subtext: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(SportSurface)
            .border(1.dp, SportOutline, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = TextMuted)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        if (subtext != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtext, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
    }
}

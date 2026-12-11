package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.SportType
import com.example.data.model.WorkoutWithDetails
import com.example.service.LiveTrackingState
import com.example.service.TrackingStatus
import com.example.ui.components.RouteMapCard
import com.example.ui.theme.CyclingBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SportBackground
import com.example.ui.theme.SportOutline
import com.example.ui.theme.SportSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.util.Formatters

@Composable
fun MapScreen(
    liveTracking: LiveTrackingState,
    workoutsWithDetails: List<WorkoutWithDetails>,
    useOnlineTiles: Boolean,
    isOnline: Boolean,
    modifier: Modifier = Modifier
) {
    val hasActiveSession = liveTracking.status != TrackingStatus.IDLE
    var selectedWorkoutId by remember(workoutsWithDetails, hasActiveSession) {
        mutableLongStateOf(
            if (hasActiveSession) -1L else workoutsWithDetails.firstOrNull()?.workout?.id ?: -1L
        )
    }

    val selectedWorkout = workoutsWithDetails.firstOrNull { it.workout.id == selectedWorkoutId }
    val displayPoints = if (selectedWorkoutId == -1L && hasActiveSession) {
        liveTracking.trackPoints
    } else {
        selectedWorkout?.trackPoints ?: liveTracking.trackPoints
    }
    val displaySport = if (selectedWorkoutId == -1L && hasActiveSession) {
        liveTracking.sportType
    } else {
        selectedWorkout?.workout?.sportType ?: SportType.RUNNING
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SportBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    text = "Peta Rute GPS",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = if (isOnline && useOnlineTiles) {
                        "OpenStreetMap aktif • Jalur tersimpan lokal"
                    } else {
                        "Mode Offline Vector • Tetap berjalan tanpa internet"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }

            if (hasActiveSession || workoutsWithDetails.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    if (hasActiveSession) {
                        item {
                            FilterChip(
                                selected = selectedWorkoutId == -1L,
                                onClick = { selectedWorkoutId = -1L },
                                label = { Text("Latihan Aktif") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldContainer,
                                    selectedLabelColor = EmeraldPrimary
                                )
                            )
                        }
                    }
                    items(workoutsWithDetails.take(12), key = { it.workout.id }) { item ->
                        FilterChip(
                            selected = selectedWorkoutId == item.workout.id,
                            onClick = { selectedWorkoutId = item.workout.id },
                            label = {
                                Text("${item.workout.sportType.labelId} • ${Formatters.formatDateShort(item.workout.startTimeMillis)}")
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldPrimary
                            )
                        )
                    }
                }
            }

            RouteMapCard(
                trackPoints = displayPoints,
                sportType = displaySport,
                useOnlineTiles = useOnlineTiles,
                isOnline = isOnline,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            // Bottom route telemetry strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SportSurface)
                    .border(1.dp, SportOutline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val distMeters = if (selectedWorkoutId == -1L && hasActiveSession) {
                    liveTracking.distanceMeters
                } else {
                    selectedWorkout?.workout?.distanceMeters ?: 0.0
                }
                val durMillis = if (selectedWorkoutId == -1L && hasActiveSession) {
                    liveTracking.elapsedMillis
                } else {
                    selectedWorkout?.workout?.durationMillis ?: 0L
                }
                val metricValue = if (displaySport == SportType.RUNNING) {
                    val pace = if (selectedWorkoutId == -1L && hasActiveSession) {
                        liveTracking.avgPaceSecPerKm
                    } else {
                        selectedWorkout?.workout?.avgPaceSecPerKm ?: 0.0
                    }
                    Formatters.formatPace(pace)
                } else {
                    val spd = if (selectedWorkoutId == -1L && hasActiveSession) {
                        liveTracking.avgSpeedMps
                    } else {
                        selectedWorkout?.workout?.avgSpeedMps ?: 0.0
                    }
                    Formatters.formatSpeedKmh(spd)
                }

                MapStatItem("Jarak", Formatters.formatDistanceKm(distMeters), if (displaySport == SportType.RUNNING) EmeraldPrimary else CyclingBlue)
                MapStatItem("Durasi", Formatters.formatDuration(durMillis), TextPrimary)
                MapStatItem(if (displaySport == SportType.RUNNING) "Pace" else "Kecepatan", metricValue, TextPrimary)
                MapStatItem("Titik GPS", "${displayPoints.size}", TextMuted)
            }
        }
    }
}

@Composable
private fun MapStatItem(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
    }
}

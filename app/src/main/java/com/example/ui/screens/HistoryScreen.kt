package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.SportType
import com.example.data.model.WorkoutEntity
import com.example.ui.theme.CyclingBlue
import com.example.ui.theme.CyclingBlueContainer
import com.example.ui.theme.EmeraldContainer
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

@Composable
fun HistoryScreen(
    workouts: List<WorkoutEntity>,
    onOpenWorkoutDetail: (Long) -> Unit,
    onDeleteWorkout: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf<SportType?>(null) }
    var pendingDelete by remember { mutableStateOf<WorkoutEntity?>(null) }

    val filtered = remember(workouts, selectedFilter) {
        if (selectedFilter == null) workouts else workouts.filter { it.sportType == selectedFilter }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SportBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Riwayat Aktivitas",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "${workouts.size} sesi tersimpan permanen di memori HP (Room DB)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedFilter == null,
                            onClick = { selectedFilter = null },
                            label = { Text("Semua (${workouts.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldPrimary
                            )
                        )
                        FilterChip(
                            selected = selectedFilter == SportType.RUNNING,
                            onClick = { selectedFilter = SportType.RUNNING },
                            label = { Text("Lari") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldPrimary
                            )
                        )
                        FilterChip(
                            selected = selectedFilter == SportType.CYCLING,
                            onClick = { selectedFilter = SportType.CYCLING },
                            label = { Text("Bersepeda") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyclingBlueContainer,
                                selectedLabelColor = CyclingBlue
                            )
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(SportSurface)
                            .border(1.dp, SportOutline, RoundedCornerShape(20.dp))
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Belum ada riwayat aktivitas",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Rekaman lari atau bersepeda Anda akan muncul di sini dan tetap tersimpan meski aplikasi ditutup atau HP direstart.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { workout ->
                    WorkoutHistoryCard(
                        workout = workout,
                        onClick = { onOpenWorkoutDetail(workout.id) },
                        onDeleteClick = { pendingDelete = workout }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus Aktivitas?") },
            text = {
                Text(
                    "Sesi ${target.sportType.labelId} (${Formatters.formatDistanceKm(target.distanceMeters)}) pada ${Formatters.formatDateTime(target.startTimeMillis)} akan dihapus permanen."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteWorkout(target.id)
                        pendingDelete = null
                    }
                ) {
                    Text("Hapus", color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun WorkoutHistoryCard(
    workout: WorkoutEntity,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val isRun = workout.sportType == SportType.RUNNING
    val accent = if (isRun) EmeraldPrimary else CyclingBlue
    val iconBg = if (isRun) EmeraldContainer else CyclingBlueContainer
    val icon = if (isRun) Icons.AutoMirrored.Rounded.DirectionsRun else Icons.AutoMirrored.Rounded.DirectionsBike

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SportSurface)
            .border(1.dp, SportOutline, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = workout.sportType.labelId, tint = accent)
                }
                Column {
                    Text(
                        text = workout.sportType.labelId,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = Formatters.formatDateTime(workout.startTimeMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDeleteClick, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus sesi",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Lihat detail",
                    tint = TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            HistoryMetric("Jarak", Formatters.formatDistanceKm(workout.distanceMeters), accent)
            HistoryMetric("Durasi", Formatters.formatDuration(workout.durationMillis), TextPrimary)
            HistoryMetric(
                label = if (isRun) "Pace" else "Kecepatan",
                value = if (isRun) {
                    Formatters.formatPace(workout.avgPaceSecPerKm)
                } else {
                    Formatters.formatSpeedKmh(workout.avgSpeedMps)
                },
                color = TextPrimary
            )
            HistoryMetric(
                label = "Detak Jantung",
                value = workout.avgBpm?.let { "$it BPM" } ?: "--",
                color = if (workout.avgBpm != null) HeartRose else TextMuted,
                leadingHeart = workout.avgBpm != null
            )
        }

        if (workout.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = workout.notes,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun HistoryMetric(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    leadingHeart: Boolean = false
) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (leadingHeart) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = HeartRose, modifier = Modifier.size(12.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

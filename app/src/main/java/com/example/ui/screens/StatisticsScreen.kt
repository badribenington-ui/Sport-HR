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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PersonalRecords
import com.example.data.model.ProgressBucket
import com.example.data.model.SportType
import com.example.data.model.WorkoutEntity
import com.example.ui.components.MetricLineChart
import com.example.ui.components.ProgressStackedBarChart
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldContainer
import com.example.ui.theme.CyclingBlue
import com.example.ui.theme.CyclingBlueContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HeartRose
import com.example.ui.theme.SportBackground
import com.example.ui.theme.SportOutline
import com.example.ui.theme.SportSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.util.Formatters
import java.util.Locale

@Composable
fun StatisticsScreen(
    workouts: List<WorkoutEntity>,
    personalRecords: PersonalRecords,
    dailyBuckets: List<ProgressBucket>,
    weeklyBuckets: List<ProgressBucket>,
    monthlyBuckets: List<ProgressBucket>,
    onOpenWorkoutDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPeriod by remember { mutableIntStateOf(0) } // 0=Harian, 1=Mingguan, 2=Bulanan
    val activeBuckets = when (selectedPeriod) {
        0 -> dailyBuckets
        1 -> weeklyBuckets
        else -> monthlyBuckets
    }

    val runPaces = remember(workouts) {
        workouts
            .filter { it.sportType == SportType.RUNNING && it.avgPaceSecPerKm > 0.0 }
            .reversed()
            .map { it.avgPaceSecPerKm.toFloat() }
    }
    val cycleSpeeds = remember(workouts) {
        workouts
            .filter { it.sportType == SportType.CYCLING && it.avgSpeedMps > 0.0 }
            .reversed()
            .map { (it.avgSpeedMps * 3.6).toFloat() }
    }
    val hrSeries = remember(workouts) {
        workouts
            .mapNotNull { it.avgBpm?.toFloat() }
            .reversed()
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Statistik & Rekor Pribadi",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Analisis progres harian, mingguan, bulanan, dan PR",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            }

            // Progress Bar Chart (Daily / Weekly / Monthly)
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
                        text = "Grafik Progres Jarak",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Harian", "Mingguan", "Bulanan").forEachIndexed { idx, title ->
                            FilterChip(
                                selected = selectedPeriod == idx,
                                onClick = { selectedPeriod = idx },
                                label = { Text(title) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldContainer,
                                    selectedLabelColor = EmeraldPrimary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    ProgressStackedBarChart(buckets = activeBuckets)
                }
            }

            // Personal Records (Running)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SportSurface)
                        .border(1.dp, SportOutline, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AmberGoldContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = AmberGold, modifier = Modifier.size(20.dp))
                        }
                        Text(
                            text = "Rekor Lari (PR)",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PrTile(
                            label = "Tercepat 1 km",
                            value = personalRecords.bestRun1KmMillis?.let { Formatters.formatDuration(it) } ?: "--:--",
                            accent = EmeraldPrimary,
                            onClick = personalRecords.bestRun1KmWorkoutId?.let { id -> { onOpenWorkoutDetail(id) } },
                            modifier = Modifier.weight(1f)
                        )
                        PrTile(
                            label = "Tercepat 5 km",
                            value = personalRecords.bestRun5KmMillis?.let { Formatters.formatDuration(it) } ?: "--:--",
                            accent = EmeraldPrimary,
                            onClick = personalRecords.bestRun5KmWorkoutId?.let { id -> { onOpenWorkoutDetail(id) } },
                            modifier = Modifier.weight(1f)
                        )
                        PrTile(
                            label = "Tercepat 10 km",
                            value = personalRecords.bestRun10KmMillis?.let { Formatters.formatDuration(it) } ?: "--:--",
                            accent = EmeraldPrimary,
                            onClick = personalRecords.bestRun10KmWorkoutId?.let { id -> { onOpenWorkoutDetail(id) } },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PrTile(
                            label = "Lari Terjauh",
                            value = if (personalRecords.longestRunKm > 0) {
                                "${Formatters.formatKmValue(personalRecords.longestRunKm)} km"
                            } else "0.00 km",
                            accent = TextPrimary,
                            onClick = personalRecords.longestRunWorkoutId?.let { id -> { onOpenWorkoutDetail(id) } },
                            modifier = Modifier.weight(1f)
                        )
                        PrTile(
                            label = "Pace Lari Terbaik",
                            value = personalRecords.fastestRunAvgPaceSecPerKm?.let {
                                "${Formatters.formatPace(it)} /km"
                            } ?: "--'--\"",
                            accent = EmeraldPrimary,
                            onClick = null,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Personal Records (Cycling)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SportSurface)
                        .border(1.dp, SportOutline, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CyclingBlueContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.DirectionsBike, contentDescription = null, tint = CyclingBlue, modifier = Modifier.size(20.dp))
                        }
                        Text(
                            text = "Rekor Bersepeda (PR)",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PrTile(
                            label = "Jarak Terjauh",
                            value = if (personalRecords.longestCycleKm > 0) {
                                "${Formatters.formatKmValue(personalRecords.longestCycleKm)} km"
                            } else "0.00 km",
                            accent = CyclingBlue,
                            onClick = personalRecords.longestCycleWorkoutId?.let { id -> { onOpenWorkoutDetail(id) } },
                            modifier = Modifier.weight(1f)
                        )
                        PrTile(
                            label = "Kecepatan Maks",
                            value = String.format(Locale("id", "ID"), "%.1f km/j", personalRecords.maxCycleSpeedKmh),
                            accent = CyclingBlue,
                            onClick = personalRecords.maxCycleSpeedWorkoutId?.let { id -> { onOpenWorkoutDetail(id) } },
                            modifier = Modifier.weight(1f)
                        )
                        PrTile(
                            label = "Rata-rata Terbaik",
                            value = String.format(Locale("id", "ID"), "%.1f km/j", personalRecords.fastestCycleAvgSpeedKmh),
                            accent = TextPrimary,
                            onClick = null,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Pace Trend Chart
            item {
                TrendChartCard(
                    title = "Tren Pace Lari (menit/km)",
                    icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                    accent = EmeraldPrimary
                ) {
                    MetricLineChart(
                        values = runPaces,
                        lineColor = EmeraldPrimary,
                        emptyText = "Butuh minimal 2 sesi lari untuk menampilkan grafik tren pace.",
                        valueFormatter = { Formatters.formatPace(it.toDouble()) },
                        invertY = true
                    )
                }
            }

            // Cycling Speed Trend Chart
            item {
                TrendChartCard(
                    title = "Tren Kecepatan Bersepeda (km/j)",
                    icon = Icons.Rounded.Speed,
                    accent = CyclingBlue
                ) {
                    MetricLineChart(
                        values = cycleSpeeds,
                        lineColor = CyclingBlue,
                        emptyText = "Butuh minimal 2 sesi bersepeda untuk menampilkan grafik kecepatan.",
                        valueFormatter = { String.format(Locale("id", "ID"), "%.1f km/j", it) }
                    )
                }
            }

            // Heart Rate Trend Chart
            item {
                TrendChartCard(
                    title = "Tren Detak Jantung Rata-rata (BPM)",
                    icon = Icons.Rounded.Favorite,
                    accent = HeartRose
                ) {
                    MetricLineChart(
                        values = hrSeries,
                        lineColor = HeartRose,
                        emptyText = "Butuh minimal 2 sesi dengan rekaman BLE Huawei Band 11 untuk menampilkan grafik detak jantung.",
                        valueFormatter = { "${it.toInt()} BPM" }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun PrTile(
    label: String,
    value: String,
    accent: Color,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SportBackground)
            .border(1.dp, SportOutline, RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(10.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = accent,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun TrendChartCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SportSurface)
            .border(1.dp, SportOutline, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

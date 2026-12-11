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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.DashboardSummary
import com.example.data.model.UserSettings
import com.example.ui.theme.CyclingBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SportBackground
import com.example.ui.theme.SportOutline
import com.example.ui.theme.SportSurface
import com.example.ui.theme.SportSurfaceVariant
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.Formatters

@Composable
fun GoalsScreen(
    summary: DashboardSummary,
    settings: UserSettings,
    onUpdateTargets: (Double, Double) -> Unit,
    onToggleGoalNotifications: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var weeklyInput by remember(settings.weeklyTargetKm) {
        mutableStateOf(settings.weeklyTargetKm.toInt().toString())
    }
    var monthlyInput by remember(settings.monthlyTargetKm) {
        mutableStateOf(settings.monthlyTargetKm.toInt().toString())
    }
    var savedBanner by remember { mutableStateOf(false) }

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
                        text = "Target Olahraga",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Atur target jarak mingguan & bulanan dengan notifikasi otomatis",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            }

            item {
                GoalProgressCard(
                    title = "Target Mingguan",
                    achievedKm = summary.weekDistanceKm,
                    targetKm = settings.weeklyTargetKm,
                    accent = EmeraldPrimary
                )
            }

            item {
                GoalProgressCard(
                    title = "Target Bulanan",
                    achievedKm = summary.monthDistanceKm,
                    targetKm = settings.monthlyTargetKm,
                    accent = CyclingBlue
                )
            }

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
                    Text(
                        text = "Ubah Target Jarak",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = weeklyInput,
                            onValueChange = {
                                weeklyInput = it.filter { ch -> ch.isDigit() || ch == '.' }
                                savedBanner = false
                            },
                            label = { Text("Mingguan (km)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("weekly_target_input")
                        )
                        OutlinedTextField(
                            value = monthlyInput,
                            onValueChange = {
                                monthlyInput = it.filter { ch -> ch.isDigit() || ch == '.' }
                                savedBanner = false
                            },
                            label = { Text("Bulanan (km)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("monthly_target_input")
                        )
                    }

                    // Quick presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("Pemula", "15", "60"),
                            Triple("Aktif", "30", "120"),
                            Triple("Atlet", "60", "250")
                        ).forEach { (label, wVal, mVal) ->
                            OutlinedButton(
                                onClick = {
                                    weeklyInput = wVal
                                    monthlyInput = mVal
                                    savedBanner = false
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val w = weeklyInput.toDoubleOrNull()?.coerceIn(1.0, 2000.0) ?: settings.weeklyTargetKm
                            val m = monthlyInput.toDoubleOrNull()?.coerceIn(1.0, 10000.0) ?: settings.monthlyTargetKm
                            onUpdateTargets(w, m)
                            savedBanner = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_targets_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Text("Simpan Target")
                    }

                    if (savedBanner) {
                        Text(
                            text = "Target tersimpan. Notifikasi akan muncul saat jarak tercapai.",
                            style = MaterialTheme.typography.labelMedium,
                            color = SuccessGreen
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SportSurface)
                        .border(1.dp, SportOutline, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(EmeraldContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = EmeraldPrimary)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Notifikasi Target Tercapai",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Beri notifikasi saat target mingguan atau bulanan tercapai",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = settings.goalNotificationsEnabled,
                        onCheckedChange = onToggleGoalNotifications
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalProgressCard(
    title: String,
    achievedKm: Double,
    targetKm: Double,
    accent: Color
) {
    val safeTarget = targetKm.coerceAtLeast(1.0)
    val fraction = (achievedKm / safeTarget).toFloat().coerceIn(0f, 1f)
    val percent = ((achievedKm / safeTarget) * 100.0).toInt()
    val reached = achievedKm >= safeTarget
    val remaining = (safeTarget - achievedKm).coerceAtLeast(0.0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SportSurface)
            .border(1.dp, SportOutline, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = if (reached) Icons.Rounded.CheckCircle else Icons.Rounded.Flag,
                    contentDescription = null,
                    tint = if (reached) SuccessGreen else accent
                )
                Text(text = title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (reached) SuccessGreenContainer else SportSurfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (reached) "Tercapai!" else "$percent%",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (reached) SuccessGreen else accent,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(CircleShape),
            color = if (reached) SuccessGreen else accent,
            trackColor = SportSurfaceVariant
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Tercapai: ${Formatters.formatKmValue(achievedKm)} km",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (reached) {
                    "Target ${Formatters.formatKmValue(safeTarget)} km terpenuhi"
                } else {
                    "Kurang ${Formatters.formatKmValue(remaining)} km lagi"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )
        }
    }
}

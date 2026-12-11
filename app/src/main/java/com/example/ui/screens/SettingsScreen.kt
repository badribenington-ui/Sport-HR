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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ble.BleConnectionStatus
import com.example.ble.BleHeartRateUiState
import com.example.data.model.UserSettings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HeartRose
import com.example.ui.theme.SportBackground
import com.example.ui.theme.SportOutline
import com.example.ui.theme.SportSurface
import com.example.ui.theme.SportSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: UserSettings,
    bleState: BleHeartRateUiState,
    onOpenBleSheet: () -> Unit,
    onDisconnectBle: () -> Unit,
    onToggleAutoReconnectBle: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleOnlineMap: (Boolean) -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAppPermissions: () -> Unit,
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
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Pengaturan",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Konfigurasi BLE Huawei Band 11, GPS, peta, dan baterai POCO X6 Pro",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            }

            // Huawei Band 11 BLE Settings Card
            item {
                SectionCard(
                    icon = Icons.Rounded.Bluetooth,
                    iconTint = HeartRose,
                    title = "Sensor Huawei Band 11 (BLE HR)"
                ) {
                    val statusDesc = when (val st = bleState.status) {
                        is BleConnectionStatus.Connected -> "Terhubung ke ${st.deviceName} (${st.address})"
                        is BleConnectionStatus.Connecting -> "Menghubungkan ke ${st.deviceName}…"
                        is BleConnectionStatus.Reconnecting -> "Menyambung ulang ke ${st.deviceName}…"
                        is BleConnectionStatus.Incompatible -> "${st.deviceName}: Tidak mengekspos layanan BLE 0x180D"
                        is BleConnectionStatus.Error -> st.message
                        BleConnectionStatus.Scanning -> "Sedang memindai perangkat BLE…"
                        BleConnectionStatus.Disconnected -> settings.pairedBandName?.let {
                            "Tersimpan: $it (${settings.pairedBandAddress})"
                        } ?: "Belum ada perangkat tersimpan"
                    }

                    Text(
                        text = statusDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenBleSheet,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Pindai / Hubungkan")
                        }
                        if (bleState.status is BleConnectionStatus.Connected || settings.pairedBandAddress != null) {
                            OutlinedButton(
                                onClick = onDisconnectBle,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Lupakan Band")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    SettingToggleRow(
                        title = "Sambungkan ulang otomatis",
                        subtitle = "Otomatis mencoba koneksi ulang jika BLE terputus saat latihan",
                        checked = settings.autoReconnectBle,
                        onCheckedChange = onToggleAutoReconnectBle
                    )
                }
            }

            // Compatibility & Developer Notes for Huawei Band 11
            item {
                SectionCard(
                    icon = Icons.Rounded.Code,
                    iconTint = EmeraldPrimary,
                    title = "Dokumentasi Kompatibilitas Huawei Band 11"
                ) {
                    Text(
                        text = "Aplikasi menggunakan standar Bluetooth SIG Heart Rate Service (UUID 0x180D, Characteristic 0x2A37). Kompatibilitas langsung dengan Huawei Band 11 baru dapat dipastikan setelah pengujian perangkat nyata dengan fitur 'HR Data Broadcasts' aktif.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SportSurfaceVariant)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Jika Huawei Band 11 tidak terbaca sebagai HRS 0x180D:",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "1. Pastikan di Huawei Band 11 fitur 'HR Data Broadcasts' diaktifkan sebelum scan.\n" +
                                "2. Verifikasi GATT Service UUID memakai aplikasi nRF Connect pada POCO X6 Pro.\n" +
                                "3. Jika firmware Huawei memakai protokol proprietary terenkripsi (bukan 0x180D), jalur integrasi alternatif adalah Huawei Health Kit SDK (memerlukan registrasi Huawei Developer AppGallery Connect & aplikasi Huawei Health terpasang).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Map & Tracking Preferences
            item {
                SectionCard(
                    icon = Icons.Rounded.Map,
                    iconTint = EmeraldPrimary,
                    title = "Peta & Tampilan Latihan"
                ) {
                    SettingToggleRow(
                        title = "Muat peta online (OpenStreetMap)",
                        subtitle = "Internet hanya digunakan untuk mengunduh peta. Jika offline, peta vektor tetap berjalan.",
                        checked = settings.useOnlineMapTiles,
                        onCheckedChange = onToggleOnlineMap
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingToggleRow(
                        title = "Layar tetap menyala saat latihan",
                        subtitle = "Mencegah layar mati otomatis saat melihat halaman Pelacakan Live",
                        checked = settings.keepScreenOn,
                        onCheckedChange = onToggleKeepScreenOn
                    )
                }
            }

            // HyperOS / POCO X6 Pro Battery & Permissions
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(AmberGoldContainer)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = AmberGold)
                        Text(
                            text = "Stabilitas GPS HyperOS (POCO X6 Pro)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "HyperOS memiliki penghemat baterai agresif saat layar mati. Untuk hasil GPS terbaik saat berlari:\n" +
                            "• Buka Pengaturan Baterai -> pilih 'Tanpa pembatasan' (No restrictions).\n" +
                            "• Di Pengaturan Lokasi aplikasi -> pilih 'Izinkan sepanjang waktu' atau 'Saat digunakan' dengan GPS Presisi Tinggi.\n" +
                            "• Kunci aplikasi di Recent Apps jika diperlukan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenBatterySettings, modifier = Modifier.weight(1f)) {
                            Text("Baterai")
                        }
                        OutlinedButton(onClick = onOpenAppPermissions, modifier = Modifier.weight(1f)) {
                            Text("Izin Aplikasi")
                        }
                    }
                }
            }

            // Local Storage Info
            item {
                SectionCard(
                    icon = Icons.Rounded.Storage,
                    iconTint = TextSecondary,
                    title = "Penyimpanan Lokal Permanen"
                ) {
                    Text(
                        text = "Seluruh aktivitas, titik GPS, dan rekaman detak jantung disimpan secara lokal di database SQLite (Room: sporttrack_hr.db). Data tidak akan hilang saat aplikasi ditutup atau POCO X6 Pro direstart.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SectionCard(
    icon: ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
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
            Icon(icon, contentDescription = null, tint = iconTint)
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ble.BleConnectionStatus
import com.example.ble.BleHeartRateUiState
import com.example.ble.DiscoveredBleDevice
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedContainer
import com.example.ui.theme.HeartRose
import com.example.ui.theme.HeartRoseContainer
import com.example.ui.theme.SportOutline
import com.example.ui.theme.SportSurface
import com.example.ui.theme.SportSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BleScannerSheet(
    bleState: BleHeartRateUiState,
    onDismiss: () -> Unit,
    onRequestPermissionsAndScan: () -> Unit,
    onStopScan: () -> Unit,
    onConnectDevice: (DiscoveredBleDevice) -> Unit,
    onDisconnect: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SportSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(HeartRoseContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Watch,
                        contentDescription = "Huawei Band 11",
                        tint = HeartRose
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Huawei Band 11 & BLE HR",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Standar Bluetooth Heart Rate Service (0x180D)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Visual guide card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SportSurfaceVariant)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_band_sync),
                    contentDescription = "Ilustrasi siaran detak jantung Huawei Band",
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Aktifkan HR Data Broadcasts",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Di Huawei Band 11, buka Pengaturan / Latihan -> aktifkan 'HR Data Broadcasts' agar jam menyiarkan detak jantung melalui BLE.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Status Banner
            BleStatusBanner(bleState = bleState, onDisconnect = onDisconnect)

            Spacer(modifier = Modifier.height(14.dp))

            // Scan controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val isScanning = bleState.status is BleConnectionStatus.Scanning
                Button(
                    onClick = {
                        if (isScanning) onStopScan() else onRequestPermissionsAndScan()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("ble_scan_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isScanning) TextSecondary else EmeraldPrimary
                    )
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = SportSurface,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Hentikan Scan")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.BluetoothSearching,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cari Huawei Band 11")
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Perangkat Ditemukan (${bleState.discoveredDevices.size})",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (bleState.discoveredDevices.isEmpty()) {
                Surface(
                    color = SportSurfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Belum ada perangkat BLE ditemukan. Pastikan Bluetooth aktif dan HR Data Broadcasts menyala di Huawei Band 11, lalu tekan Cari.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(bleState.discoveredDevices, key = { it.address }) { device ->
                        BleDeviceRow(
                            device = device,
                            onClick = { onConnectDevice(device) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BleStatusBanner(
    bleState: BleHeartRateUiState,
    onDisconnect: () -> Unit
) {
    when (val st = bleState.status) {
        is BleConnectionStatus.Connected -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(EmeraldContainer)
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
                        Icon(Icons.Rounded.BluetoothConnected, contentDescription = null, tint = EmeraldPrimary)
                        Column {
                            Text(
                                text = st.deviceName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "BLE HRS 0x180D aktif${st.batteryPercent?.let { " • Baterai $it%" } ?: ""}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldPrimary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Favorite, contentDescription = "BPM", tint = HeartRose, modifier = Modifier.size(18.dp))
                        Text(
                            text = bleState.currentBpm?.let { "$it BPM" } ?: "-- BPM",
                            style = MaterialTheme.typography.titleMedium,
                            color = HeartRose,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onDisconnect,
                    modifier = Modifier.height(40.dp)
                ) {
                    Text("Putuskan Koneksi")
                }
            }
        }

        is BleConnectionStatus.Connecting -> {
            StatusCard(
                bg = SportSurfaceVariant,
                tint = EmeraldPrimary,
                title = "Menghubungkan ke ${st.deviceName}…",
                body = "Memeriksa layanan GATT Heart Rate Service (0x180D)."
            )
        }

        is BleConnectionStatus.Reconnecting -> {
            StatusCard(
                bg = AmberGoldContainer,
                tint = AmberGold,
                title = "Koneksi Terputus — Menyambung Ulang (#${st.attempt})",
                body = "Mencoba menghubungkan kembali ke ${st.deviceName} secara otomatis."
            )
        }

        is BleConnectionStatus.Incompatible -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AmberGoldContainer)
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberGold)
                    Text(
                        text = "${st.deviceName}: Tidak Kompatibel HRS Standar",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Perangkat tidak mengekspos Bluetooth Heart Rate Service standar (UUID 0x180D / 0x2A37). Pastikan fitur 'HR Data Broadcasts' diaktifkan pada Huawei Band 11. Jika masih belum muncul, firmware mungkin memakai protokol proprietary Huawei Health Kit.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                if (st.discoveredServiceUuids.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "UUID terdeteksi (${st.discoveredServiceUuids.size}): ${st.discoveredServiceUuids.take(3).joinToString { it.substring(0, 8) }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onDisconnect, modifier = Modifier.height(40.dp)) {
                    Text("Tutup Koneksi")
                }
            }
        }

        is BleConnectionStatus.Error -> {
            StatusCard(
                bg = ErrorRedContainer,
                tint = ErrorRed,
                title = "Kendala Bluetooth BLE",
                body = st.message
            )
        }

        BleConnectionStatus.Scanning -> {
            StatusCard(
                bg = SportSurfaceVariant,
                tint = EmeraldPrimary,
                title = "Memindai perangkat BLE sekitar…",
                body = "Dekatkan Huawei Band 11 ke POCO X6 Pro Anda."
            )
        }

        BleConnectionStatus.Disconnected -> {
            StatusCard(
                bg = SportSurfaceVariant,
                tint = TextMuted,
                title = "Belum ada sensor detak jantung terhubung",
                body = "Kompatibilitas Huawei Band 11 bergantung pada dukungan standar BLE 0x180D saat pengujian perangkat nyata."
            )
        }
    }
}

@Composable
private fun StatusCard(
    bg: androidx.compose.ui.graphics.Color,
    tint: androidx.compose.ui.graphics.Color,
    title: String,
    body: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(text = title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = body, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
}

@Composable
private fun BleDeviceRow(
    device: DiscoveredBleDevice,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, SportOutline, RoundedCornerShape(14.dp))
            .background(SportSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (device.isLikelyHuaweiBand) Icons.Rounded.Watch else Icons.Rounded.Bluetooth,
                contentDescription = null,
                tint = if (device.advertisesHeartRateService) EmeraldPrimary else TextSecondary
            )
            Column {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = buildString {
                        append(device.address)
                        append(" • ${device.rssi} dBm")
                        if (device.advertisesHeartRateService) append(" • Siar HR 0x180D")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (device.advertisesHeartRateService) EmeraldPrimary else TextMuted
                )
            }
        }
        Icon(
            imageVector = if (device.advertisesHeartRateService) Icons.Rounded.CheckCircle else Icons.Rounded.Refresh,
            contentDescription = "Hubungkan",
            tint = EmeraldPrimary
        )
    }
}

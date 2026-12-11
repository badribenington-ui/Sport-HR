package com.example.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import androidx.core.content.ContextCompat
import com.example.data.local.PreferencesRepository
import com.example.data.model.HeartRateSampleEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class DiscoveredBleDevice(
    val name: String,
    val address: String,
    val rssi: Int,
    val advertisesHeartRateService: Boolean,
    val isLikelyHuaweiBand: Boolean
)

sealed class BleConnectionStatus {
    data object Disconnected : BleConnectionStatus()
    data object Scanning : BleConnectionStatus()
    data class Connecting(val deviceName: String) : BleConnectionStatus()
    data class Connected(val deviceName: String, val address: String, val batteryPercent: Int? = null) : BleConnectionStatus()
    data class Reconnecting(val deviceName: String, val attempt: Int) : BleConnectionStatus()
    data class Incompatible(
        val deviceName: String,
        val address: String,
        val discoveredServiceUuids: List<String>
    ) : BleConnectionStatus()
    data class Error(val message: String) : BleConnectionStatus()
}

data class BleHeartRateUiState(
    val status: BleConnectionStatus = BleConnectionStatus.Disconnected,
    val currentBpm: Int? = null,
    val lastUpdatedMillis: Long? = null,
    val discoveredDevices: List<DiscoveredBleDevice> = emptyList(),
    val isBluetoothEnabled: Boolean = true,
    val hasBlePermissions: Boolean = false
)

class BleHeartRateManager(
    private val context: Context,
    private val preferencesRepository: PreferencesRepository
) {
    companion object {
        val HEART_RATE_SERVICE_UUID: UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
        val HEART_RATE_MEASUREMENT_CHAR_UUID: UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
        val BATTERY_SERVICE_UUID: UUID = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
        val BATTERY_LEVEL_CHAR_UUID: UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val _state = MutableStateFlow(BleHeartRateUiState())
    val state: StateFlow<BleHeartRateUiState> = _state.asStateFlow()

    private val _liveHeartRateSamples = MutableStateFlow<HeartRateSampleEntity?>(null)
    val liveHeartRateSamples: StateFlow<HeartRateSampleEntity?> = _liveHeartRateSamples.asStateFlow()

    private var activeGatt: BluetoothGatt? = null
    private var scanJob: Job? = null
    private var reconnectJob: Job? = null
    private var userInitiatedDisconnect = false
    private var targetAddress: String? = null
    private var targetName: String? = null
    private var reconnectAttempt = 0
    private val scannedMap = linkedMapOf<String, DiscoveredBleDevice>()

    init {
        refreshEnvironmentState()
    }

    fun refreshEnvironmentState() {
        val adapter = bluetoothAdapter
        val enabled = adapter?.isEnabled == true
        val perms = hasRequiredPermissions()
        _state.update {
            it.copy(
                isBluetoothEnabled = enabled,
                hasBlePermissions = perms
            )
        }
    }

    fun hasRequiredPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan(durationMillis: Long = 12_000L) {
        refreshEnvironmentState()
        if (!hasRequiredPermissions()) {
            _state.update {
                it.copy(status = BleConnectionStatus.Error("Izin Bluetooth (Nearby Devices) belum diberikan."))
            }
            return
        }
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _state.update {
                it.copy(
                    isBluetoothEnabled = false,
                    status = BleConnectionStatus.Error("Bluetooth nonaktif. Aktifkan Bluetooth terlebih dahulu.")
                )
            }
            return
        }
        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            _state.update {
                it.copy(status = BleConnectionStatus.Error("Perangkat BLE Scanner tidak tersedia."))
            }
            return
        }

        stopScanInternal(keepStatus = false)
        scannedMap.clear()

        // Also seed with bonded/paired devices that match Huawei / Band / HR
        runCatching {
            adapter.bondedDevices?.forEach { bonded ->
                val dName = bonded.name ?: "Perangkat Terpasang"
                val isHuawei = dName.contains("huawei", ignoreCase = true) || dName.contains("band", ignoreCase = true)
                scannedMap[bonded.address] = DiscoveredBleDevice(
                    name = dName,
                    address = bonded.address,
                    rssi = -50,
                    advertisesHeartRateService = false,
                    isLikelyHuaweiBand = isHuawei
                )
            }
        }

        _state.update {
            it.copy(
                status = BleConnectionStatus.Scanning,
                discoveredDevices = sortedDevices()
            )
        }

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        try {
            scanner.startScan(null, settings, scanCallback)
        } catch (e: SecurityException) {
            _state.update {
                it.copy(status = BleConnectionStatus.Error("Izin scan BLE ditolak: ${e.message}"))
            }
            return
        } catch (e: Exception) {
            _state.update {
                it.copy(status = BleConnectionStatus.Error("Gagal memulai pemindaian BLE: ${e.message}"))
            }
            return
        }

        scanJob = scope.launch {
            delay(durationMillis)
            stopScanInternal(keepStatus = true)
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        stopScanInternal(keepStatus = true)
    }

    @SuppressLint("MissingPermission")
    private fun stopScanInternal(keepStatus: Boolean) {
        scanJob?.cancel()
        scanJob = null
        if (hasRequiredPermissions()) {
            runCatching {
                bluetoothAdapter?.bluetoothLeScanner?.stopScan(scanCallback)
            }
        }
        if (keepStatus && _state.value.status is BleConnectionStatus.Scanning) {
            _state.update { it.copy(status = BleConnectionStatus.Disconnected) }
        }
    }

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val address = device.address ?: return
            val rawName = runCatching {
                result.scanRecord?.deviceName ?: device.name
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Perangkat BLE ($address)"

            val serviceUuids = result.scanRecord?.serviceUuids.orEmpty()
            val hasHrUuid = serviceUuids.any { it == ParcelUuid(HEART_RATE_SERVICE_UUID) }
            val isHuawei = rawName.contains("huawei", ignoreCase = true) ||
                rawName.contains("band 11", ignoreCase = true) ||
                rawName.contains("band", ignoreCase = true)

            scannedMap[address] = DiscoveredBleDevice(
                name = rawName,
                address = address,
                rssi = result.rssi,
                advertisesHeartRateService = hasHrUuid,
                isLikelyHuaweiBand = isHuawei
            )
            _state.update { it.copy(discoveredDevices = sortedDevices()) }
        }

        override fun onScanFailed(errorCode: Int) {
            _state.update {
                it.copy(status = BleConnectionStatus.Error("Pemindaian BLE gagal (kode $errorCode)."))
            }
        }
    }

    private fun sortedDevices(): List<DiscoveredBleDevice> {
        return scannedMap.values.sortedWith(
            compareByDescending<DiscoveredBleDevice> { it.advertisesHeartRateService }
                .thenByDescending { it.isLikelyHuaweiBand }
                .thenByDescending { it.rssi }
        )
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(address: String, name: String? = null) {
        refreshEnvironmentState()
        if (!hasRequiredPermissions()) {
            _state.update { it.copy(status = BleConnectionStatus.Error("Izin Bluetooth Connect belum diberikan.")) }
            return
        }
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _state.update { it.copy(status = BleConnectionStatus.Error("Bluetooth sedang nonaktif.")) }
            return
        }

        stopScanInternal(keepStatus = false)
        reconnectJob?.cancel()
        userInitiatedDisconnect = false
        reconnectAttempt = 0
        targetAddress = address

        val device: BluetoothDevice = try {
            adapter.getRemoteDevice(address)
        } catch (e: IllegalArgumentException) {
            _state.update { it.copy(status = BleConnectionStatus.Error("Alamat MAC BLE tidak valid.")) }
            return
        }

        val resolvedName = name ?: runCatching { device.name }.getOrNull() ?: "Huawei Band"
        targetName = resolvedName

        scope.launch {
            preferencesRepository.savePairedBand(address, resolvedName)
        }

        closeCurrentGatt()
        _state.update {
            it.copy(
                status = BleConnectionStatus.Connecting(resolvedName),
                currentBpm = null
            )
        }

        activeGatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } else {
            device.connectGatt(context, false, gattCallback)
        }
    }

    fun tryReconnectSavedDevice() {
        scope.launch {
            val settings = preferencesRepository.getSettingsOnce()
            val savedAddress = settings.pairedBandAddress ?: return@launch
            val currentStatus = _state.value.status
            if (currentStatus is BleConnectionStatus.Connected ||
                currentStatus is BleConnectionStatus.Connecting
            ) {
                return@launch
            }
            if (hasRequiredPermissions() && bluetoothAdapter?.isEnabled == true) {
                connectToDevice(savedAddress, settings.pairedBandName)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect(clearSavedDevice: Boolean = false) {
        userInitiatedDisconnect = true
        reconnectJob?.cancel()
        reconnectJob = null
        closeCurrentGatt()
        _state.update {
            it.copy(
                status = BleConnectionStatus.Disconnected,
                currentBpm = null
            )
        }
        if (clearSavedDevice) {
            targetAddress = null
            targetName = null
            scope.launch {
                preferencesRepository.savePairedBand(null, null)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun closeCurrentGatt() {
        runCatching {
            activeGatt?.disconnect()
            activeGatt?.close()
        }
        activeGatt = null
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_DISCONNECTED) {
                closeCurrentGatt()
                handleUnexpectedDisconnect("Koneksi GATT terputus (status $status)")
                return
            }

            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    reconnectAttempt = 0
                    val name = targetName ?: runCatching { gatt.device.name }.getOrNull() ?: "Huawei Band"
                    _state.update { it.copy(status = BleConnectionStatus.Connecting(name)) }
                    runCatching { gatt.discoverServices() }.onFailure {
                        handleUnexpectedDisconnect("Gagal menemukan layanan GATT")
                    }
                }

                BluetoothProfile.STATE_DISCONNECTED -> {
                    closeCurrentGatt()
                    if (!userInitiatedDisconnect) {
                        handleUnexpectedDisconnect("Perangkat terputus")
                    } else {
                        _state.update {
                            it.copy(status = BleConnectionStatus.Disconnected, currentBpm = null)
                        }
                    }
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            val deviceName = targetName ?: runCatching { gatt.device.name }.getOrNull() ?: "Perangkat BLE"
            val address = gatt.device.address ?: targetAddress.orEmpty()

            if (status != BluetoothGatt.GATT_SUCCESS) {
                _state.update {
                    it.copy(status = BleConnectionStatus.Error("Gagal membaca layanan GATT (kode $status)."))
                }
                return
            }

            val hrService = gatt.getService(HEART_RATE_SERVICE_UUID)
            val hrChar = hrService?.getCharacteristic(HEART_RATE_MEASUREMENT_CHAR_UUID)

            if (hrService == null || hrChar == null) {
                val discoveredUuids = gatt.services.map { it.uuid.toString() }
                _state.update {
                    it.copy(
                        status = BleConnectionStatus.Incompatible(
                            deviceName = deviceName,
                            address = address,
                            discoveredServiceUuids = discoveredUuids
                        ),
                        currentBpm = null
                    )
                }
                return
            }

            val enabledLocally = gatt.setCharacteristicNotification(hrChar, true)
            val descriptor = hrChar.getDescriptor(CCCD_UUID)
            if (enabledLocally && descriptor != null) {
                writeDescriptorCompat(gatt, descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                _state.update {
                    it.copy(
                        status = BleConnectionStatus.Connected(
                            deviceName = deviceName,
                            address = address
                        )
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        status = BleConnectionStatus.Incompatible(
                            deviceName = deviceName,
                            address = address,
                            discoveredServiceUuids = gatt.services.map { s -> s.uuid.toString() }
                        )
                    )
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int
        ) {
            if (descriptor.uuid == CCCD_UUID && status == BluetoothGatt.GATT_SUCCESS) {
                // Read battery level if available
                val batteryChar = gatt.getService(BATTERY_SERVICE_UUID)
                    ?.getCharacteristic(BATTERY_LEVEL_CHAR_UUID)
                if (batteryChar != null) {
                    runCatching { gatt.readCharacteristic(batteryChar) }
                }
            }
        }

        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                @Suppress("DEPRECATION")
                val bytes = characteristic.value ?: return
                handleCharacteristicBytes(characteristic.uuid, bytes)
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            handleCharacteristicBytes(characteristic.uuid, value)
        }

        @Deprecated("Deprecated in Java")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                @Suppress("DEPRECATION")
                val bytes = characteristic.value ?: return
                handleCharacteristicBytes(characteristic.uuid, bytes)
            }
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                handleCharacteristicBytes(characteristic.uuid, value)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun writeDescriptorCompat(
        gatt: BluetoothGatt,
        descriptor: BluetoothGattDescriptor,
        value: ByteArray
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeDescriptor(descriptor, value)
        } else {
            @Suppress("DEPRECATION")
            descriptor.value = value
            @Suppress("DEPRECATION")
            gatt.writeDescriptor(descriptor)
        }
    }

    private fun handleCharacteristicBytes(uuid: UUID, bytes: ByteArray) {
        when (uuid) {
            HEART_RATE_MEASUREMENT_CHAR_UUID -> {
                val bpm = parseHeartRateMeasurement(bytes) ?: return
                val now = System.currentTimeMillis()
                _state.update {
                    it.copy(
                        currentBpm = bpm,
                        lastUpdatedMillis = now
                    )
                }
                _liveHeartRateSamples.value = HeartRateSampleEntity(
                    workoutId = 0L,
                    timestampMillis = now,
                    bpm = bpm
                )
            }

            BATTERY_LEVEL_CHAR_UUID -> {
                if (bytes.isNotEmpty()) {
                    val battery = bytes[0].toInt() and 0xFF
                    _state.update { current ->
                        val st = current.status
                        if (st is BleConnectionStatus.Connected) {
                            current.copy(status = st.copy(batteryPercent = battery))
                        } else {
                            current
                        }
                    }
                }
            }
        }
    }

    internal fun parseHeartRateMeasurement(bytes: ByteArray): Int? =
        BleHeartRateParser.parseHeartRateMeasurement(bytes)

    private fun handleUnexpectedDisconnect(reason: String) {
        val address = targetAddress
        val name = targetName ?: "Huawei Band"
        _state.update { it.copy(currentBpm = null) }

        scope.launch {
            val settings = preferencesRepository.getSettingsOnce()
            if (!settings.autoReconnectBle || address.isNullOrBlank()) {
                _state.update { it.copy(status = BleConnectionStatus.Error(reason)) }
                return@launch
            }
            if (reconnectAttempt >= 6) {
                _state.update {
                    it.copy(status = BleConnectionStatus.Error("$reason. Gagal menyambung ulang otomatis."))
                }
                return@launch
            }
            reconnectAttempt++
            _state.update { it.copy(status = BleConnectionStatus.Reconnecting(name, reconnectAttempt)) }
            reconnectJob?.cancel()
            reconnectJob = scope.launch {
                val backoffMs = (2000L * reconnectAttempt).coerceAtMost(10_000L)
                delay(backoffMs)
                if (!userInitiatedDisconnect && bluetoothAdapter?.isEnabled == true && hasRequiredPermissions()) {
                    connectToDevice(address, name)
                }
            }
        }
    }
}

package ru.mirea.module6.task07.data

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class NearbyDevice(val name: String, val address: String, val rssi: Int)
data class BleState(val devices: List<NearbyDevice> = emptyList(),
    val scanning: Boolean = false, val status: String = "Не подключено",
    val connected: Boolean = false, val bpm: Int? = null)

fun heartRate(value: ByteArray): Int? {
    if (value.size < 2) return null
    return if (value[0].toInt() and 1 == 0) value[1].toInt() and 255
    else if (value.size >= 3)
        (value[1].toInt() and 255) or ((value[2].toInt() and 255) shl 8)
    else null
}

@SuppressLint("MissingPermission")
class HeartRateRepository(context: Context) {
    private val app = context.applicationContext
    private val adapter = app.getSystemService(BluetoothManager::class.java)?.adapter
    private val serviceId = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
    private val heartId = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
    private val descriptorId = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    private val _state = MutableStateFlow(BleState())
    val state = _state.asStateFlow()
    private var scanner: BluetoothLeScanner? = null
    private var gatt: BluetoothGatt? = null

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            val item = NearbyDevice(result.scanRecord?.deviceName
                ?: device.name ?: "Без имени", device.address, result.rssi)
            _state.update { old ->
                old.copy(devices = (old.devices.filterNot { it.address == item.address }
                    + item).sortedByDescending { it.rssi })
            }
        }
        override fun onScanFailed(errorCode: Int) {
            _state.update { it.copy(scanning = false, status = "Ошибка сканирования: $errorCode") }
        }
    }
    fun scan() {
        disconnect()
        if (adapter?.isEnabled != true) {
            _state.update { it.copy(status = "Включите Bluetooth") }
            return
        }
        try {
            scanner = adapter.bluetoothLeScanner
            _state.value = BleState(scanning = true, status = "Сканирование")
            requireNotNull(scanner).startScan(scanCallback)
        } catch (e: Exception) {
            _state.update { it.copy(scanning = false, status = "Не удалось начать сканирование") }
        }
    }
    fun stopScan() {
        runCatching { scanner?.stopScan(scanCallback) }
        scanner = null
        _state.update { it.copy(scanning = false) }
    }
    fun connect(address: String) {
        disconnect()
        try {
            val device = requireNotNull(adapter).getRemoteDevice(address)
            _state.update { it.copy(status = "Connecting", bpm = null) }
            gatt = device.connectGatt(app, false, callback, BluetoothDevice.TRANSPORT_LE)
        } catch (e: Exception) { _state.update { it.copy(status = "Ошибка подключения") } }
    }
    private fun fail(connection: BluetoothGatt, message: String) {
        if (gatt !== connection) { connection.close(); return }
        gatt = null
        runCatching { connection.disconnect() }
        connection.close()
        _state.update { it.copy(connected = false, bpm = null, status = message) }
    }
    private fun measure(connection: BluetoothGatt, characteristic: BluetoothGattCharacteristic,
        bytes: ByteArray) {
        if (connection !== gatt || characteristic.uuid != heartId) return
        heartRate(bytes)?.let { rate -> _state.update { it.copy(bpm = rate) } }
    }
    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(connection: BluetoothGatt, status: Int, newState: Int) {
            if (connection !== gatt) return
            if (status != BluetoothGatt.GATT_SUCCESS || newState == BluetoothProfile.STATE_DISCONNECTED) {
                fail(connection, "Отключено")
            } else if (newState == BluetoothProfile.STATE_CONNECTED) {
                _state.update { it.copy(connected = true, status = "Connected") }
                if (!connection.discoverServices()) fail(connection, "Ошибка поиска сервисов")
            }
        }
        @Suppress("DEPRECATION")
        override fun onServicesDiscovered(connection: BluetoothGatt, status: Int) {
            if (connection !== gatt) return
            val characteristic = connection.getService(serviceId)?.getCharacteristic(heartId)
            if (status != BluetoothGatt.GATT_SUCCESS || characteristic == null ||
                characteristic.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY == 0) {
                fail(connection, "Heart Rate Service не найден")
                return
            }
            val descriptor = characteristic.getDescriptor(descriptorId)
            if (descriptor == null || !connection.setCharacteristicNotification(characteristic, true)) {
                fail(connection, "Уведомления недоступны")
                return
            }
            val bytes = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            val ok = if (Build.VERSION.SDK_INT >= 33)
                connection.writeDescriptor(descriptor, bytes) == BluetoothStatusCodes.SUCCESS
            else {
                descriptor.value = bytes
                connection.writeDescriptor(descriptor)
            }
            if (!ok) fail(connection, "Ошибка подписки")
        }
        override fun onDescriptorWrite(connection: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            if (connection !== gatt || descriptor.uuid != descriptorId) return
            if (status == BluetoothGatt.GATT_SUCCESS)
                _state.update { it.copy(status = "Connected — Heart Rate") }
            else fail(connection, "Ошибка подписки")
        }
        override fun onCharacteristicChanged(connection: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic, value: ByteArray) {
            measure(connection, characteristic, value)
        }
        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(connection: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic) {
            measure(connection, characteristic, characteristic.value ?: return)
        }
    }
    fun disconnect() {
        stopScan()
        val old = gatt
        gatt = null
        runCatching { old?.disconnect(); old?.close() }
        _state.update { it.copy(connected = false, bpm = null, status = "Не подключено") }
    }
}

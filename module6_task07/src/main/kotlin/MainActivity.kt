package ru.mirea.module6.task07

import android.Manifest
import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.mirea.module4.common.PracticeActivity
import ru.mirea.module6.task07.data.HeartRateRepository

class HeartViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = HeartRateRepository(app)
    val state = repo.state
    private var timer: Job? = null
    fun scan() {
        timer?.cancel()
        repo.scan()
        timer = viewModelScope.launch { delay(12000); repo.stopScan() }
    }
    fun stop() { timer?.cancel(); repo.stopScan() }
    fun connect(address: String) { stop(); repo.connect(address) }
    fun disconnect() { stop(); repo.disconnect() }
    override fun onCleared() { repo.disconnect(); super.onCleared() }
}
class MainActivity : PracticeActivity() {
    @Composable override fun Screen() {
        val vm: HeartViewModel = viewModel()
        val state by vm.state.collectAsStateWithLifecycle()
        val context = LocalContext.current
        var message by remember { mutableStateOf("") }
        val permissions = remember {
            if (Build.VERSION.SDK_INT >= 31) arrayOf(
                Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
            else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        val request = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()) { result ->
            if (permissions.all { result[it] == true || ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) { message = ""; vm.scan() }
            else message = "Разрешите доступ к Bluetooth"
        }
        val enable = rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult()) { vm.scan() }
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Монитор сердечного ритма", style = MaterialTheme.typography.headlineSmall)
            Text(state.status)
            Text("Heart Rate: ${state.bpm?.let { "$it bpm" } ?: "—"}",
                style = MaterialTheme.typography.headlineMedium)
            if (message.isNotBlank()) Text(message)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    if (permissions.all { ContextCompat.checkSelfPermission(context, it)
                        == PackageManager.PERMISSION_GRANTED }) {
                        message = ""; vm.scan()
                    } else request.launch(permissions)
                }) { Text("Начать сканирование") }
                OutlinedButton(onClick = vm::stop) { Text("Стоп") }
            }
            if (state.status == "Включите Bluetooth") Button(onClick = {
                runCatching { enable.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) }
                    .onFailure { message = "Bluetooth недоступен" }
            }) { Text("Включить Bluetooth") }
            if (state.scanning) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (state.connected || state.status == "Connecting")
                Button(onClick = vm::disconnect) { Text("Отключиться") }
            LazyColumn(Modifier.weight(1f)) {
                items(state.devices, key = { it.address }) { device ->
                    Column(Modifier.fillMaxWidth().clickable { vm.connect(device.address) }
                        .padding(vertical = 10.dp)) {
                        Text(device.name)
                        Text(device.address)
                        Text("RSSI: ${device.rssi} dBm")
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

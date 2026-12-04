package ru.mirea.module4.task07

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.mirea.module4.common.*
import kotlinx.coroutines.*
import android.app.Service
import android.content.*
import android.os.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.random.Random


class RandomService : Service() {
    val number = MutableStateFlow(0)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    inner class LocalBinder : Binder() { fun service() = this@RandomService }
    private val binder = LocalBinder()
    override fun onCreate() {
        super.onCreate()
        scope.launch {
            while (isActive) {
                number.value = Random.nextInt(101)
                delay(1000)
            }
        }
    }
    override fun onBind(intent: Intent?): IBinder = binder
    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}

class MainActivity : PracticeActivity() {
    @Composable override fun Screen() {
        var service by remember { mutableStateOf<RandomService?>(null) }
        var bound by remember { mutableStateOf(false) }
        val connection = remember {
            object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                    service = (binder as RandomService.LocalBinder).service()
                }
                override fun onServiceDisconnected(name: ComponentName?) { service = null }
            }
        }
        fun disconnect() {
            if (bound) unbindService(connection)
            bound = false
            service = null
        }
        DisposableEffect(Unit) { onDispose { disconnect() } }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Случайное число", fontSize = 26.sp)
            val current = service
            if (current != null) {
                val number by current.number.collectAsState()
                Text(number.toString(), fontSize = 56.sp)
            } else Text("—", fontSize = 56.sp)
            Button(enabled = !bound, onClick = {
                bound = bindService(Intent(this@MainActivity, RandomService::class.java), connection, Context.BIND_AUTO_CREATE)
            }) { Text("Подключиться") }
            Button(enabled = bound, onClick = { disconnect() }) { Text("Отключиться") }
        }
    }
}

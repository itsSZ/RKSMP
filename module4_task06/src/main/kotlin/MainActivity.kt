package ru.mirea.module4.task06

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
import android.content.Intent
import android.os.IBinder
import kotlinx.coroutines.flow.MutableStateFlow


class CountdownService : Service() {
    companion object { val remaining = MutableStateFlow(0) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val seconds = intent?.getIntExtra("seconds", 30) ?: 30
        job?.cancel()
        job = scope.launch {
            for (i in seconds downTo 1) {
                remaining.value = i
                delay(1000)
            }
            remaining.value = 0
            publish(this@CountdownService, 2, "Таймер завершён!", "Время вышло")
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }
    override fun onDestroy() {
        scope.cancel()
        remaining.value = 0
        super.onDestroy()
    }
}

class MainActivity : PracticeActivity() {
    @Composable override fun Screen() {
        var input by remember { mutableStateOf("30") }
        val remaining by CountdownService.remaining.collectAsState()
        val seconds = input.toIntOrNull()
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Таймер", fontSize = 26.sp)
            NotificationPermission(this@MainActivity)
            OutlinedTextField(input, { input = it }, label = { Text("Секунды") })
            Button(enabled = seconds != null && seconds > 0, onClick = {
                startService(Intent(this@MainActivity, CountdownService::class.java).putExtra("seconds", seconds!!))
            }) { Text("Запустить таймер") }
            Text(if (remaining > 0) "Осталось: $remaining с" else "Таймер не запущен", fontSize = 24.sp)
        }
    }
}

package ru.mirea.module4.task05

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
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow


class TimerService : Service() {
    companion object {
        val seconds = MutableStateFlow(0)
        val running = MutableStateFlow(false)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (job?.isActive == true) return START_NOT_STICKY
        seconds.value = 0
        running.value = true
        startForeground(1, notification(this, "Секундомер", "Прошло 0 секунд", true))
        job = scope.launch {
            while (isActive) {
                delay(1000)
                seconds.value++
                publish(this@TimerService, 1, "Секундомер", "Прошло ${seconds.value} секунд", true)
            }
        }
        return START_NOT_STICKY
    }
    override fun onDestroy() {
        scope.cancel()
        running.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}

class MainActivity : PracticeActivity() {
    @Composable override fun Screen() {
        val seconds by TimerService.seconds.collectAsState()
        val running by TimerService.running.collectAsState()
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Секундомер", fontSize = 26.sp)
            NotificationPermission(this@MainActivity)
            Text("$seconds с", fontSize = 56.sp)
            Button(enabled = !running, onClick = {
                ContextCompat.startForegroundService(this@MainActivity, Intent(this@MainActivity, TimerService::class.java))
            }) { Text("Старт") }
            Button(enabled = running, onClick = {
                stopService(Intent(this@MainActivity, TimerService::class.java))
            }) { Text("Стоп") }
        }
    }
}

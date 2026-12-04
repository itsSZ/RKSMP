package ru.mirea.module4.task09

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
import android.os.IBinder
import androidx.core.content.ContextCompat
import androidx.work.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.random.Random


class CityWorker(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    override suspend fun doWork(): Result {
        val city = inputData.getString("city") ?: return Result.failure()
        delay(Random.nextLong(1500, 5000))
        val temp = Random.nextInt(-5, 25)
        return Result.success(workDataOf(city to temp))
    }
}

class ReportWorker(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    override suspend fun doWork(): Result {
        delay(1000)
        val data = inputData.keyValueMap.filterValues { it is Int }
        if (data.isEmpty()) return Result.failure()
        val average = data.values.map { it as Int }.average()
        val report = "Отчёт готов! Средняя температура %.1f°C".format(average)
        publish(applicationContext, 91, "Погода", report)
        return Result.success(workDataOf("report" to report))
    }
}

class WeatherService : Service() {
    companion object {
        val status = MutableStateFlow("Нажмите кнопку для сбора прогноза")
        val running = MutableStateFlow(false)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (running.value) return START_NOT_STICKY
        running.value = true
        status.value = "Загружаем погоду для 3 городов…"
        startForeground(90, notification(this, "Погода", status.value, true))
        val cities = listOf("Москва", "Лондон", "Нью-Йорк")
        val manager = WorkManager.getInstance(this)
        val requests = cities.map { city -> OneTimeWorkRequestBuilder<CityWorker>().setInputData(workDataOf("city" to city)).build() }
        val report = OneTimeWorkRequestBuilder<ReportWorker>().build()
        manager.beginWith(requests).then(report).enqueue()
        scope.launch {
            try {
                while (isActive) {
                    val infos = withContext(Dispatchers.IO) { (requests + report).map { manager.getWorkInfoById(it.id).get() } }
                    val final = infos.last()
                    if (infos.any { it?.state == WorkInfo.State.FAILED || it?.state == WorkInfo.State.CANCELLED }) {
                        status.value = "Ошибка сбора данных"; break
                    }
                    if (final?.state == WorkInfo.State.SUCCEEDED) {
                        status.value = final.outputData.getString("report") ?: "Отчёт готов"; break
                    }
                    val done = cities.filterIndexed { i, _ -> infos[i]?.state == WorkInfo.State.SUCCEEDED }
                    val waiting = cities - done.toSet()
                    status.value = when {
                        waiting.isEmpty() -> "Все данные получены, формируем отчёт…"
                        done.isEmpty() -> "Загружаем погоду для 3 городов…"
                        else -> "Готово: ${done.joinToString()}; в процессе: ${waiting.joinToString()}"
                    }
                    publish(this@WeatherService, 90, "Погода", status.value, true)
                    delay(400)
                }
            } finally {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }
    override fun onDestroy() { scope.cancel(); running.value = false; super.onDestroy() }
}

class MainActivity : PracticeActivity() {
    @Composable override fun Screen() {
        val status by WeatherService.status.collectAsState()
        val running by WeatherService.running.collectAsState()
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Прогноз погоды", fontSize = 26.sp)
            NotificationPermission(this@MainActivity)
            Button(enabled = !running, onClick = {
                ContextCompat.startForegroundService(this@MainActivity, Intent(this@MainActivity, WeatherService::class.java))
            }) { Text("Собрать прогноз") }
            Text(status, fontSize = 20.sp)
            if (running) LinearProgressIndicator()
        }
    }
}

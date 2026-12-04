package ru.mirea.module4.task11

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.mirea.module4.common.*
import kotlinx.coroutines.*
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.*
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import java.util.Calendar


object Reminder {
    fun prefs(c: Context) = c.getSharedPreferences("reminder", Context.MODE_PRIVATE)
    fun enabled(c: Context) = prefs(c).getBoolean("enabled", false)
    fun next(): Calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 20)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
    }
    fun pending(c: Context) = PendingIntent.getBroadcast(c, 1, Intent(c, ReminderReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    fun allowed(c: Context) = Build.VERSION.SDK_INT < 31 || c.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    fun schedule(c: Context) {
        c.getSystemService(AlarmManager::class.java).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next().timeInMillis, pending(c))
    }
    fun cancel(c: Context) { c.getSystemService(AlarmManager::class.java).cancel(pending(c)) }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (!Reminder.enabled(context)) return
        publish(context, 20, "Напоминание о таблетке", "Время принять таблетку!")
        if (Reminder.allowed(context)) Reminder.schedule(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (Reminder.enabled(context) && Reminder.allowed(context)) Reminder.schedule(context)
    }
}

class MainActivity : PracticeActivity() {
    private var allowed by mutableStateOf(false)
    override fun onResume() { super.onResume(); allowed = Reminder.allowed(this) }
    @Composable override fun Screen() {
        var enabled by remember { mutableStateOf(Reminder.enabled(this)) }
        var error by remember { mutableStateOf("") }
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Напоминание о таблетке", fontSize = 26.sp)
            Spacer(Modifier.height(20.dp))
            NotificationPermission(this@MainActivity)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(18.dp).background(if (enabled) Color(0xff258b38) else Color.Gray, CircleShape))
                Spacer(Modifier.width(10.dp))
                Text(if (enabled) "Включено" else "Выключено")
            }
            if (enabled) {
                val today = Reminder.next().get(Calendar.DAY_OF_YEAR) == Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
                Text("Следующее напоминание: ${if (today) "сегодня" else "завтра"} в 20:00")
            }
            Button(onClick = {
                if (enabled) {
                    Reminder.cancel(this@MainActivity)
                    enabled = false
                    Reminder.prefs(this@MainActivity).edit().putBoolean("enabled", false).apply()
                } else if (!allowed && Build.VERSION.SDK_INT >= 31) {
                    startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
                } else {
                    try {
                        Reminder.schedule(this@MainActivity)
                        Reminder.prefs(this@MainActivity).edit().putBoolean("enabled", true).apply()
                        enabled = true
                    } catch (e: SecurityException) { error = "Нет разрешения на точный будильник" }
                }
            }) { Text(if (enabled) "Выключить напоминание" else "Включить напоминание") }
            if (!allowed && !enabled) Text("Разрешите точные будильники в настройках")
            Text(error)
        }
    }
}

package ru.mirea.module4.common

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

abstract class PracticeActivity : ComponentActivity() {
    @Composable abstract fun Screen()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.safeDrawingPadding().padding(20.dp)) {
                        Screen()
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationPermission(context: Context) {
    var granted by remember {
        mutableStateOf(canNotify(context))
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted = it }
    if (!granted && Build.VERSION.SDK_INT >= 33) {
        OutlinedButton(onClick = {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }) { Text("Разрешить уведомления") }
        Text("Для показа уведомлений требуется разрешение.")
    }
}

fun canNotify(c: Context) = Build.VERSION.SDK_INT < 33 ||
    ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

fun notification(c: Context, title: String, text: String,
                 ongoing: Boolean = false): Notification {
    val manager = c.getSystemService(NotificationManager::class.java)
    val channel = if (ongoing) "progress" else "reminders"
    manager.createNotificationChannel(NotificationChannel(
        channel, if (ongoing) "Выполнение задач" else "Уведомления",
        if (ongoing) NotificationManager.IMPORTANCE_LOW else NotificationManager.IMPORTANCE_DEFAULT))
    val intent = c.packageManager.getLaunchIntentForPackage(c.packageName)
    val builder = NotificationCompat.Builder(c, channel)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle(title).setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setOnlyAlertOnce(true).setOngoing(ongoing).setAutoCancel(!ongoing)
    if (intent != null) builder.setContentIntent(PendingIntent.getActivity(
        c, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
    return builder.build()
}

fun publish(c: Context, id: Int, title: String, text: String,
            ongoing: Boolean = false) {
    if (canNotify(c)) c.getSystemService(NotificationManager::class.java)
        .notify(id, notification(c, title, text, ongoing))
}

package ru.mirea.module4.task10

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.mirea.module4.common.*
import kotlinx.coroutines.*
import android.Manifest
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import java.util.Locale


class MainActivity : PracticeActivity() {
    @Composable override fun Screen() {
        val scope = rememberCoroutineScope()
        var address by remember { mutableStateOf("") }
        var coordinates by remember { mutableStateOf("") }
        var loading by remember { mutableStateOf(false) }
        fun permitted(permission: String) = ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
        fun locate() {
            scope.launch {
                loading = true
                address = ""
                coordinates = ""
                val token = CancellationTokenSource()
                try {
                    val manager = getSystemService(LocationManager::class.java)
                    if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER) && !manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) error("Включите геолокацию")
                    val priority = if (permitted(Manifest.permission.ACCESS_FINE_LOCATION)) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY
                    val location = withTimeoutOrNull(20000) {
                        LocationServices.getFusedLocationProviderClient(this@MainActivity).getCurrentLocation(priority, token.token).await()
                    } ?: error("Не удалось получить координаты")
                    coordinates = "lat: %.5f, lng: %.5f".format(Locale.US, location.latitude, location.longitude)
                    val result = withContext(Dispatchers.IO) {
                        Geocoder(this@MainActivity, Locale.getDefault()).getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()?.getAddressLine(0)
                    }
                    address = result ?: "Адрес не найден"
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) { address = "Ошибка: ${e.localizedMessage ?: "проверьте интернет и GPS"}" }
                finally { token.cancel(); loading = false }
            }
        }
        val permissions = arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            if (result.values.any { it }) locate() else address = "Нет разрешения на геолокацию"
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Мой адрес", fontSize = 26.sp)
            Button(enabled = !loading, onClick = {
                if (permissions.any { permitted(it) }) locate() else launcher.launch(permissions)
            }) { Text("Получить мой адрес") }
            if (loading) CircularProgressIndicator()
            Text(address, fontSize = 24.sp)
            Text(coordinates)
        }
    }
}

package ru.mirea.module4.task14

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.mirea.module4.common.*
import kotlinx.coroutines.*
import android.hardware.*
import android.os.Bundle
import android.view.Surface
import androidx.activity.viewModels
import androidx.lifecycle.ViewModel
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.roundToInt


class CompassViewModel : ViewModel() {
    var azimuth by mutableFloatStateOf(0f)
    var needle by mutableFloatStateOf(0f)
    fun update(value: Float) {
        azimuth = value
        val target = -value
        val delta = ((target - needle + 180f) % 360f + 360f) % 360f - 180f
        needle += delta
    }
}

class MainActivity : PracticeActivity(), SensorEventListener {
    private val vm: CompassViewModel by viewModels()
    private lateinit var manager: SensorManager
    private var sensor: Sensor? = null
    private var supported by mutableStateOf(true)
    override fun onCreate(savedInstanceState: Bundle?) {
        manager = getSystemService(SensorManager::class.java)
        sensor = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        supported = sensor != null
        super.onCreate(savedInstanceState)
    }
    override fun onResume() {
        super.onResume()
        sensor?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }
    override fun onPause() { manager.unregisterListener(this); super.onPause() }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    override fun onSensorChanged(event: SensorEvent) {
        val matrix = FloatArray(9)
        val remapped = FloatArray(9)
        val orientation = FloatArray(3)
        SensorManager.getRotationMatrixFromVector(matrix, event.values)
        val axes = when (windowManager.defaultDisplay.rotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
        SensorManager.remapCoordinateSystem(matrix, axes.first, axes.second, remapped)
        SensorManager.getOrientation(remapped, orientation)
        vm.update(((Math.toDegrees(orientation[0].toDouble()) + 360) % 360).toFloat())
    }
    @Composable override fun Screen() {
        val angle by animateFloatAsState(vm.needle, tween(180), label = "needle")
        Column(Modifier.fillMaxSize().background(Color(0xff17212b)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Компас", fontSize = 28.sp, color = Color.White)
            if (!supported) Text("Устройство не поддерживает датчик ориентации", color = Color.Red, fontSize = 24.sp)
            else {
                Spacer(Modifier.height(24.dp))
                Text("N", color = Color.White, fontSize = 32.sp)
                BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val diameter = minOf(maxWidth * 0.8f, 260.dp)
                Canvas(Modifier.size(diameter)) {
                    drawCircle(Color(0xffd5dbe0))
                    rotate(angle) {
                        val x = center.x; val y = center.y; val len = size.minDimension * 0.4f
                        val north = Path().apply { moveTo(x, y-len); lineTo(x-len*0.2f, y); lineTo(x+len*0.2f, y); close() }
                        val south = Path().apply { moveTo(x, y+len); lineTo(x-len*0.2f, y); lineTo(x+len*0.2f, y); close() }
                        drawPath(north, Color.Red); drawPath(south, Color.DarkGray)
                    }
                }
                }
                Text("Азимут: ${vm.azimuth.roundToInt() % 360}°", color = Color.White, fontSize = 30.sp)
            }
        }
    }
}

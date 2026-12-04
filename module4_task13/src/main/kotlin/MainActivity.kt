package ru.mirea.module4.task13

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.mirea.module4.common.*
import kotlinx.coroutines.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.random.Random
import kotlin.math.round


class RateViewModel : ViewModel() {
    val rate = MutableStateFlow(90.5)
    val direction = MutableStateFlow(0)
    init {
        viewModelScope.launch {
            while (isActive) { delay(5000); refresh() }
        }
    }
    fun refresh() {
        val value = round((90.5 + Random.nextDouble(-2.0, 2.0)) * 100) / 100
        direction.value = value.compareTo(rate.value)
        rate.value = value
    }
}

class MainActivity : PracticeActivity() {
    @Composable override fun Screen() {
        val vm: RateViewModel = viewModel()
        val rate by vm.rate.collectAsState()
        val direction by vm.direction.collectAsState()
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Курс USD / RUB", fontSize = 26.sp)
            Text("%.2f ₽".format(rate), fontSize = 52.sp)
            Text(when { direction > 0 -> "↑"; direction < 0 -> "↓"; else -> "—" },
                color = when { direction > 0 -> Color(0xff258b38); direction < 0 -> Color.Red; else -> Color.Gray }, fontSize = 40.sp)
            Button(onClick = vm::refresh) { Text("Обновить сейчас") }
            Text("Имитация курса · обновление каждые 5 секунд")
        }
    }
}

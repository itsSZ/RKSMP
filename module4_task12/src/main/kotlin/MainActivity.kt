package ru.mirea.module4.task12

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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import kotlinx.coroutines.flow.*
import kotlin.random.Random


class FactViewModel : ViewModel() {
    private val facts = listOf(
        "У осьминогов три сердца.", "Колибри умеют летать назад.",
        "У жирафа семь шейных позвонков.", "Морские выдры используют камни для вскрытия раковин.",
        "Пингвины не умеют летать.", "Совы способны поворачивать голову на 270 градусов.",
        "Вомбаты оставляют помёт кубической формы.", "Дельфины используют эхолокацию.",
        "Крокодилы могут заменять зубы на протяжении жизни.", "Синие киты — крупнейшие современные животные.",
        "У бабочек вкусовые рецепторы есть на лапках.", "Кошки не ощущают сладкий вкус так, как люди.",
        "Летучие мыши — единственные млекопитающие, способные к активному полёту.",
        "У морских коньков потомство вынашивает самец.", "Бобры строят плотины."
    )
    val fact = MutableStateFlow("")
    val loading = MutableStateFlow(false)
    fun getRandomFact(): Flow<String> = flow {
        delay(Random.nextLong(1500, 3001))
        emit(facts.filter { it != fact.value }.random())
    }
    fun next() {
        if (loading.value) return
        loading.value = true
        fact.value = ""
        viewModelScope.launch {
            try { getRandomFact().collect { fact.value = it } }
            finally { loading.value = false }
        }
    }
}

class MainActivity : PracticeActivity() {
    @Composable override fun Screen() {
        val vm: FactViewModel = viewModel()
        val fact by vm.fact.collectAsState()
        val loading by vm.loading.collectAsState()
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text("Факты о животных", fontSize = 26.sp)
            Button(enabled = !loading, onClick = vm::next) { Text("Новый факт!") }
            if (loading) CircularProgressIndicator()
            AnimatedVisibility(visible = fact.isNotEmpty(), enter = fadeIn()) {
                Card(Modifier.fillMaxWidth()) { Text(fact, Modifier.padding(24.dp), fontSize = 22.sp) }
            }
        }
    }
}

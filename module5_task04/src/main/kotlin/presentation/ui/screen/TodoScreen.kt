package ru.mirea.module5.task04.presentation.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.mirea.module5.task04.presentation.ui.component.TaskRow
import ru.mirea.module5.task04.presentation.viewmodel.TodoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoScreen(vm: TodoViewModel, onEdit: (Long) -> Unit) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val color by vm.color.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var menu by remember { mutableStateOf(false) }
    val background = when (color) {
        "blue" -> Color(0xffc7e4ff)
        "gray" -> Color(0xffdedede)
        else -> Color(0xffc8e6c9)
    }
    Scaffold(topBar = {
        TopAppBar(title = { Text("TodoList") }, actions = {
            Box {
                TextButton(onClick = { menu = true }) { Text("Цвет завершенных") }
                DropdownMenu(menu, { menu = false }) {
                    listOf("green" to "Зелёный", "blue" to "Синий",
                        "gray" to "Серый").forEach { (key, name) ->
                        DropdownMenuItem(text = {
                            Text(if (color == key) "$name ✓" else name)
                        }, onClick = { vm.color(key); menu = false })
                    }
                }
            }
        })
    }, floatingActionButton = {
        ExtendedFloatingActionButton(onClick = { onEdit(0) }) { Text("+ Задача") }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (error.isNotBlank()) Text(error)
            if (tasks.isEmpty()) Text("Задач пока нет")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 80.dp)) {
                items(tasks, key = { it.id }) { task ->
                    TaskRow(task, background, { vm.toggle(task) },
                        { onEdit(task.id) }, { vm.delete(task) })
                }
            }
        }
    }
}

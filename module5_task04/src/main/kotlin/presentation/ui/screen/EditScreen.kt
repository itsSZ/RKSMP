package ru.mirea.module5.task04.presentation.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.mirea.module5.task04.domain.model.Task

@Composable
fun EditScreen(task: Task, onSave: (Task) -> Unit, onBack: () -> Unit) {
    var title by rememberSaveable(task.id) { mutableStateOf(task.title) }
    var description by rememberSaveable(task.id) { mutableStateOf(task.description) }
    var done by rememberSaveable(task.id) { mutableStateOf(task.done) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (task.id == 0L) "Новая задача" else "Редактирование",
            style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(title, { title = it }, label = { Text("Название") },
            modifier = Modifier.fillMaxWidth())
        OutlinedTextField(description, { description = it },
            label = { Text("Описание") }, modifier = Modifier.fillMaxWidth())
        Row { Checkbox(done, { done = it }); Text("Выполнена") }
        Button(enabled = title.isNotBlank(), onClick = {
            onSave(task.copy(title = title, description = description, done = done))
        }) { Text("Сохранить") }
        OutlinedButton(onClick = onBack) { Text("Назад") }
    }
}

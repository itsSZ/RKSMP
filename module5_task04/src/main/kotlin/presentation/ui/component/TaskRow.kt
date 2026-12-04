package ru.mirea.module5.task04.presentation.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ru.mirea.module5.task04.domain.model.Task

@Composable
fun TaskRow(task: Task, color: Color, onToggle: () -> Unit,
    onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor =
        if (task.done) color else MaterialTheme.colorScheme.surfaceVariant)) {
        Row(Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Checkbox(task.done, { onToggle() })
            Column(Modifier.weight(1f).clickable(onClick = onEdit)) {
                Text(task.title)
                Text(task.description, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onDelete) { Text("Удалить") }
        }
    }
}

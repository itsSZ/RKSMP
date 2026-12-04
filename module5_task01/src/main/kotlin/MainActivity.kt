package ru.mirea.module5.task01

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import ru.mirea.module4.common.PracticeActivity

data class Entry(val name: String, val title: String, val body: String) {
    val date: String get() = SimpleDateFormat(
        "dd.MM.yyyy HH:mm", Locale.getDefault()
    ).format(Date(name.substringBefore("_").substringBefore(".").toLong()))
}

class DiaryViewModel(app: Application) : AndroidViewModel(app) {
    private val dir = app.filesDir
    var entries by mutableStateOf<List<Entry>>(emptyList())
        private set

    init {
        entries = dir.listFiles().orEmpty().filter {
            it.isFile && it.extension == "txt" &&
                it.name.substringBefore("_").substringBefore(".")
                    .toLongOrNull() != null
        }.mapNotNull { f ->
            runCatching {
                val parts = f.readText().split("\n", limit = 2)
                Entry(f.name, parts[0], parts.getOrElse(1) { "" })
            }.getOrNull()
        }.sortedByDescending { it.name }
    }

    fun save(old: String?, title: String, body: String) {
        val safe = title.replace(Regex("[^\\p{L}\\p{N}_-]"), "_").take(40)
        val time = old?.substringBefore("_")?.substringBefore(".")
            ?: System.currentTimeMillis().toString()
        val name = time + if (safe.isBlank()) ".txt" else "_$safe.txt"
        File(dir, name).writeText(title.replace("\n", " ") + "\n" + body)
        if (old != null && old != name) File(dir, old).delete()
        val item = Entry(name, title, body)
        entries = if (old == null) listOf(item) + entries
        else entries.map { if (it.name == old) item else it }
    }

    fun delete(name: String) {
        check(File(dir, name).delete()) { "Не удалось удалить запись" }
        entries = entries.filterNot { it.name == name }
    }
}

class MainActivity : PracticeActivity() {
    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    override fun Screen() {
        val vm: DiaryViewModel = viewModel()
        var editing by rememberSaveable { mutableStateOf(false) }
        var selected by rememberSaveable { mutableStateOf<String?>(null) }
        var title by rememberSaveable { mutableStateOf("") }
        var body by rememberSaveable { mutableStateOf("") }
        var menu by remember { mutableStateOf<String?>(null) }
        var error by remember { mutableStateOf("") }

        fun open(entry: Entry?) {
            selected = entry?.name
            title = entry?.title.orEmpty()
            body = entry?.body.orEmpty()
            error = ""
            editing = true
        }

        BackHandler(editing) { editing = false }
        if (editing) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Запись", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(title, { title = it },
                    label = { Text("Заголовок (необязательно)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(body, { body = it },
                    label = { Text("Текст") },
                    modifier = Modifier.fillMaxWidth().weight(1f))
                Text(error)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        runCatching { vm.save(selected, title, body) }
                            .onSuccess { editing = false }
                            .onFailure { error = "Не удалось сохранить запись" }
                    }, enabled = body.isNotBlank()) { Text("Сохранить") }
                    OutlinedButton(onClick = { editing = false }) {
                        Text("Назад")
                    }
                }
            }
        } else {
            Scaffold(floatingActionButton = {
                ExtendedFloatingActionButton(onClick = { open(null) }) {
                    Text("+ Новая запись")
                }
            }) { padding ->
                Column(Modifier.padding(padding).fillMaxSize()) {
                    Text("Дневник", style = MaterialTheme.typography.headlineMedium)
                    Text(error)
                    if (vm.entries.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("У вас пока нет записей")
                                Text("Нажмите +, чтобы создать первую")
                            }
                        }
                    } else LazyColumn {
                        items(vm.entries, key = { it.name }) { entry ->
                            Box {
                                Column(Modifier.fillMaxWidth().combinedClickable(
                                    onClick = { open(entry) },
                                    onLongClick = { menu = entry.name }
                                ).padding(vertical = 12.dp)) {
                                    Text(entry.title.ifBlank { "Без заголовка" })
                                    Text(entry.date)
                                    Text(entry.body.take(40))
                                }
                                DropdownMenu(menu == entry.name, { menu = null }) {
                                    DropdownMenuItem(text = { Text("Удалить") },
                                        onClick = {
                                            menu = null
                                            runCatching { vm.delete(entry.name) }
                                                .onFailure { error = "Ошибка удаления" }
                                        })
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

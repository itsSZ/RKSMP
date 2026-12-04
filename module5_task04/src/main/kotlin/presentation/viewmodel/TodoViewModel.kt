package ru.mirea.module5.task04.presentation.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.mirea.module5.task04.data.local.TaskDatabase
import ru.mirea.module5.task04.data.preferences.TaskPreferences
import ru.mirea.module5.task04.data.repository.RoomTaskRepository
import ru.mirea.module5.task04.domain.model.Task
import ru.mirea.module5.task04.domain.usecase.*

class TodoViewModel(app: Application) : AndroidViewModel(app) {
    private val db = Room.databaseBuilder(app, TaskDatabase::class.java,
        "todo.db").build()
    private val repo = RoomTaskRepository(app, db)
    private val prefs = TaskPreferences(app)
    private val saveTask = SaveTask(repo)
    private val deleteTask = DeleteTask(repo)
    val tasks = repo.tasks.stateIn(viewModelScope,
        SharingStarted.WhileSubscribed(5000), emptyList())
    val color = prefs.color.stateIn(viewModelScope,
        SharingStarted.WhileSubscribed(5000), "green")
    private val _error = MutableStateFlow("")
    val error = _error.asStateFlow()

    init { execute { repo.importOnce() } }

    private fun execute(action: suspend () -> Unit) {
        viewModelScope.launch {
            try { action(); _error.value = "" }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { _error.value = e.message ?: "Ошибка" }
        }
    }

    fun save(task: Task) = execute { saveTask(task) }
    fun delete(task: Task) = execute { deleteTask(task) }
    fun toggle(task: Task) = save(task.copy(done = !task.done))
    fun color(value: String) = execute { prefs.setColor(value) }
}

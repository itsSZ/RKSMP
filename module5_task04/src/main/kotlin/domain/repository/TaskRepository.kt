package ru.mirea.module5.task04.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.mirea.module5.task04.domain.model.Task

interface TaskRepository {
    val tasks: Flow<List<Task>>
    suspend fun importOnce()
    suspend fun save(task: Task)
    suspend fun delete(task: Task)
}

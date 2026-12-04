package ru.mirea.module5.task04.domain.usecase

import ru.mirea.module5.task04.domain.model.Task
import ru.mirea.module5.task04.domain.repository.TaskRepository

class DeleteTask(private val repo: TaskRepository) {
    suspend operator fun invoke(task: Task) = repo.delete(task)
}

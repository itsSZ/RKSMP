package ru.mirea.module5.task04.domain.usecase

import ru.mirea.module5.task04.domain.model.Task
import ru.mirea.module5.task04.domain.repository.TaskRepository

class SaveTask(private val repo: TaskRepository) {
    suspend operator fun invoke(task: Task) {
        require(task.title.isNotBlank())
        repo.save(task.copy(title = task.title.trim()))
    }
}

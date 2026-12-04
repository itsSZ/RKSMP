package ru.mirea.module5.task04.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import ru.mirea.module5.task04.domain.model.Task

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val done: Boolean
)

@Entity(tableName = "imports")
data class ImportMarker(@PrimaryKey val name: String)

fun TaskEntity.toDomain() = Task(id, title, description, done)
fun Task.toEntity() = TaskEntity(id, title, description, done)

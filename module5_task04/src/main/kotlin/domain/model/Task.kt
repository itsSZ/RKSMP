package ru.mirea.module5.task04.domain.model

data class Task(
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val done: Boolean = false
)

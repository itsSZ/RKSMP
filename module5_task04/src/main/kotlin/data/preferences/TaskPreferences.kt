package ru.mirea.module5.task04.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.settings by preferencesDataStore("todo_settings")

class TaskPreferences(private val context: Context) {
    private val key = stringPreferencesKey("done_color")
    val color = context.settings.data.map { it[key] ?: "green" }

    suspend fun setColor(value: String) {
        context.settings.edit { it[key] = value }
    }
}

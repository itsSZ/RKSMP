package ru.mirea.module5.task04.data.repository

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import ru.mirea.module5.task04.data.local.TaskDatabase
import ru.mirea.module5.task04.data.model.*
import ru.mirea.module5.task04.domain.model.Task
import ru.mirea.module5.task04.domain.repository.TaskRepository

class RoomTaskRepository(private val context: Context,
    private val db: TaskDatabase) : TaskRepository {
    private val dao = db.taskDao()
    override val tasks = dao.observe().map { list ->
        list.map { it.toDomain() }
    }

    override suspend fun importOnce() = withContext(Dispatchers.IO) {
        db.withTransaction {
            if (dao.imported("tasks.json") == 0) {
                val data = context.assets.open("tasks.json")
                    .bufferedReader().use { JSONArray(it.readText()) }
                for (i in 0 until data.length()) {
                    val item = data.getJSONObject(i)
                    dao.insert(TaskEntity(title = item.getString("title"),
                        description = item.optString("description"),
                        done = item.optBoolean("done")))
                }
                dao.mark(ImportMarker("tasks.json"))
            }
        }
    }

    override suspend fun save(task: Task) {
        if (task.id == 0L) dao.insert(task.toEntity())
        else dao.update(task.toEntity())
    }

    override suspend fun delete(task: Task) = dao.delete(task.toEntity())
}

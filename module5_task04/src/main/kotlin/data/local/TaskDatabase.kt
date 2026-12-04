package ru.mirea.module5.task04.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import ru.mirea.module5.task04.data.model.*

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY done, id DESC")
    fun observe(): Flow<List<TaskEntity>>

    @Insert
    suspend fun insert(task: TaskEntity)

    @Update
    suspend fun update(task: TaskEntity)

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("SELECT COUNT(*) FROM imports WHERE name = :name")
    suspend fun imported(name: String): Int

    @Insert
    suspend fun mark(marker: ImportMarker)
}

@Database(entities = [TaskEntity::class, ImportMarker::class],
    version = 1, exportSchema = false)
abstract class TaskDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
}

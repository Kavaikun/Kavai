package com.example.calendartasker

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface TaskDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<Task>): List<Long>

    @Update
    suspend fun updateTask(task: Task)

    @Delete
    suspend fun deleteTask(task: Task)

    @Query("UPDATE tasks_table SET isDone = :isDone WHERE id = :id")
    suspend fun setTaskDone(id: Int, isDone: Boolean)

    @Query("SELECT DISTINCT date FROM tasks_table")
    fun getDatesWithTasks(): LiveData<List<String>>

    @Query("SELECT * FROM tasks_table WHERE id = :id LIMIT 1")
    fun getTaskById(id: Int): LiveData<Task?>

    @Query("SELECT * FROM tasks_table WHERE id = :id LIMIT 1")
    suspend fun getTaskSync(id: Int): Task?

    @Query("SELECT * FROM tasks_table WHERE isDone = 0 AND remindBefore >= 0")
    suspend fun getPendingTasksWithReminders(): List<Task>

    @Query("SELECT * FROM tasks_table ORDER BY date ASC, startTime ASC, id ASC")
    suspend fun getAllTasksSync(): List<Task>

    @Query(
        "SELECT * FROM tasks_table WHERE date = :selectedDate " +
            "ORDER BY isDone ASC, priority DESC, CASE WHEN startTime = '' THEN 1 ELSE 0 END, startTime ASC"
    )
    suspend fun getTasksByDateSync(selectedDate: String): List<Task>

    @Query(
        "SELECT * FROM tasks_table WHERE date = :selectedDate " +
            "ORDER BY CASE WHEN startTime = '' THEN 1 ELSE 0 END, startTime ASC, id DESC"
    )
    fun getTasksByDateOrderByTime(selectedDate: String): LiveData<List<Task>>

    @Query(
        "SELECT * FROM tasks_table WHERE date = :selectedDate " +
            "ORDER BY title COLLATE NOCASE ASC"
    )
    fun getTasksByDateOrderByTitle(selectedDate: String): LiveData<List<Task>>

    @Query(
        "SELECT * FROM tasks_table WHERE date = :selectedDate " +
            "ORDER BY isDone ASC, CASE WHEN startTime = '' THEN 1 ELSE 0 END, startTime ASC, id DESC"
    )
    fun getTasksByDateOrderByStatus(selectedDate: String): LiveData<List<Task>>

    @Query(
        "SELECT * FROM tasks_table WHERE date = :selectedDate " +
            "ORDER BY priority DESC, isDone ASC, CASE WHEN startTime = '' THEN 1 ELSE 0 END, startTime ASC"
    )
    fun getTasksByDateOrderByPriority(selectedDate: String): LiveData<List<Task>>

    @Query(
        "SELECT * FROM tasks_table " +
            "WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' " +
            "ORDER BY date ASC, CASE WHEN startTime = '' THEN 1 ELSE 0 END, startTime ASC, id DESC"
    )
    fun searchTasksOrderByDate(query: String): LiveData<List<Task>>

    @Query(
        "SELECT * FROM tasks_table " +
            "WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' " +
            "ORDER BY title COLLATE NOCASE ASC"
    )
    fun searchTasksOrderByTitle(query: String): LiveData<List<Task>>

    @Query(
        "SELECT * FROM tasks_table " +
            "WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' " +
            "ORDER BY isDone ASC, date ASC, CASE WHEN startTime = '' THEN 1 ELSE 0 END, startTime ASC, id DESC"
    )
    fun searchTasksOrderByStatus(query: String): LiveData<List<Task>>

    @Query(
        "SELECT * FROM tasks_table " +
            "WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' " +
            "ORDER BY priority DESC, isDone ASC, date ASC, CASE WHEN startTime = '' THEN 1 ELSE 0 END, startTime ASC"
    )
    fun searchTasksOrderByPriority(query: String): LiveData<List<Task>>
}

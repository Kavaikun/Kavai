package com.example.calendartasker

import androidx.lifecycle.LiveData

class TaskRepository(
    private val taskDao: TaskDao,
    private val scheduleDao: ScheduleDao
) {

    fun getDatesWithTasks(): LiveData<List<String>> = taskDao.getDatesWithTasks()

    fun getTaskById(id: Int): LiveData<Task?> = taskDao.getTaskById(id)

    fun getTasksByDate(date: String, sortOrder: SortOrder): LiveData<List<Task>> {
        return when (sortOrder) {
            SortOrder.BY_DATE -> taskDao.getTasksByDateOrderByTime(date)
            SortOrder.BY_TITLE -> taskDao.getTasksByDateOrderByTitle(date)
            SortOrder.BY_STATUS -> taskDao.getTasksByDateOrderByStatus(date)
            SortOrder.BY_PRIORITY -> taskDao.getTasksByDateOrderByPriority(date)
        }
    }

    fun searchTasks(query: String, sortOrder: SortOrder): LiveData<List<Task>> {
        return when (sortOrder) {
            SortOrder.BY_DATE -> taskDao.searchTasksOrderByDate(query)
            SortOrder.BY_TITLE -> taskDao.searchTasksOrderByTitle(query)
            SortOrder.BY_STATUS -> taskDao.searchTasksOrderByStatus(query)
            SortOrder.BY_PRIORITY -> taskDao.searchTasksOrderByPriority(query)
        }
    }

    suspend fun getAllTasksSync(): List<Task> = taskDao.getAllTasksSync()

    suspend fun getTaskSync(id: Int): Task? = taskDao.getTaskSync(id)

    suspend fun getPendingTasksWithReminders(): List<Task> = taskDao.getPendingTasksWithReminders()

    suspend fun insertTask(task: Task): Long = taskDao.insertTask(task)

    suspend fun insertTasks(tasks: List<Task>): List<Long> = taskDao.insertTasks(tasks)

    suspend fun updateTask(task: Task) = taskDao.updateTask(task)

    suspend fun deleteTask(task: Task) = taskDao.deleteTask(task)

    suspend fun setTaskDone(id: Int, isDone: Boolean) = taskDao.setTaskDone(id, isDone)

    fun getAllSchedules(): LiveData<List<Schedule>> = scheduleDao.getAllSchedules()

    suspend fun getScheduleSync(id: Int): Schedule? = scheduleDao.getScheduleSync(id)

    suspend fun insertSchedule(schedule: Schedule): Long = scheduleDao.insertSchedule(schedule)

    suspend fun updateSchedule(schedule: Schedule) = scheduleDao.updateSchedule(schedule)

    suspend fun deleteSchedule(schedule: Schedule) = scheduleDao.deleteSchedule(schedule)
}

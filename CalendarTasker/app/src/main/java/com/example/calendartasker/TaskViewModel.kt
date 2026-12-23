package com.example.calendartasker

import android.app.Application
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TaskRepository
    private val appScope: CoroutineScope get() = getApplication<CalendarApp>().applicationScope

    val datesWithTasks: LiveData<List<String>>
    val schedules: LiveData<List<Schedule>>

    private val _selectedDate = MutableLiveData(todayString())
    val selectedDate: LiveData<String> = _selectedDate

    private val _showAllTasks = MutableLiveData(false)
    val showAllTasks: LiveData<Boolean> = _showAllTasks

    private val _searchQuery = MutableLiveData("")
    val searchQuery: LiveData<String> = _searchQuery

    private val _sortOrder = MutableLiveData(SortOrder.BY_DATE)
    val sortOrder: LiveData<SortOrder> = _sortOrder

    private var currentSource: LiveData<List<Task>>? = null
    val displayedTasks = MediatorLiveData<List<Task>>()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = TaskRepository(database.taskDao(), database.scheduleDao())
        datesWithTasks = repository.getDatesWithTasks()
        schedules = repository.getAllSchedules()
        refreshSource()
    }

    fun selectDate(date: String) {
        if (_selectedDate.value != date) {
            _selectedDate.value = date
        }
        _showAllTasks.value = false
        refreshSource()
    }

    fun toggleShowAllTasks() {
        _showAllTasks.value = !(_showAllTasks.value ?: false)
        refreshSource()
    }

    fun setSearchQuery(query: String) {
        if (_searchQuery.value != query) {
            _searchQuery.value = query
            refreshSource()
        }
    }

    fun setSortOrder(order: SortOrder) {
        if (_sortOrder.value != order) {
            _sortOrder.value = order
            refreshSource()
        }
    }

    private fun refreshSource() {
        val showAll = _showAllTasks.value ?: false
        val date = _selectedDate.value ?: todayString()
        val query = _searchQuery.value.orEmpty().trim()
        val sort = _sortOrder.value ?: SortOrder.BY_DATE

        val newSource = if (query.isNotEmpty() || showAll) {
            repository.searchTasks(query, sort)
        } else {
            repository.getTasksByDate(date, sort)
        }

        currentSource?.let { displayedTasks.removeSource(it) }
        currentSource = newSource
        displayedTasks.addSource(newSource) { tasks ->
            displayedTasks.value = tasks
        }
    }

    fun insertTask(task: Task) {
        appScope.launch {
            val newId = repository.insertTask(task).toInt()
            val savedTask = task.copy(id = newId)
            AlarmScheduler.scheduleTaskReminder(getApplication(), savedTask)
            TaskWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun updateTask(task: Task) {
        appScope.launch {
            repository.updateTask(task)
            AlarmScheduler.cancelTaskReminder(getApplication(), task.id)
            if (task.isDone) {
                NotificationManagerCompat.from(getApplication()).cancel(task.id)
            } else {
                AlarmScheduler.scheduleTaskReminder(getApplication(), task)
            }
            TaskWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun deleteTask(task: Task) {
        appScope.launch {
            repository.deleteTask(task)
            AlarmScheduler.cancelTaskReminder(getApplication(), task.id)
            NotificationManagerCompat.from(getApplication()).cancel(task.id)
            TaskWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun rescheduleAllReminders() {
        appScope.launch {
            val tasks = repository.getPendingTasksWithReminders()
            tasks.forEach { task ->
                AlarmScheduler.scheduleTaskReminder(getApplication(), task)
            }
        }
    }

    fun taskById(id: Int): LiveData<Task?> = repository.getTaskById(id)

    fun getTask(id: Int, onReady: (Task?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val task = repository.getTaskSync(id)
            withContext(Dispatchers.Main) {
                onReady(task)
            }
        }
    }

    fun exportTasksToJson(onReady: (String, Int) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val tasks = repository.getAllTasksSync()
            val json = TaskJsonHelper.tasksToJson(tasks)
            withContext(Dispatchers.Main) {
                onReady(json, tasks.size)
            }
        }
    }

    fun importTasksFromJson(json: String, onComplete: (addedCount: Int?, skippedCount: Int) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val parsedTasks = TaskJsonHelper.jsonToTasks(json)
            if (parsedTasks == null) {
                withContext(Dispatchers.Main) { onComplete(null, 0) }
                return@launch
            }

            val existingKeys = repository.getAllTasksSync()
                .map { buildTaskKey(it) }
                .toMutableSet()

            val newTasks = mutableListOf<Task>()
            var skippedCount = 0
            for (task in parsedTasks) {
                if (existingKeys.add(buildTaskKey(task))) {
                    newTasks.add(task)
                } else {
                    skippedCount++
                }
            }

            if (newTasks.isNotEmpty()) {
                val insertedIds = repository.insertTasks(newTasks)
                newTasks.forEachIndexed { index, task ->
                    val newId = insertedIds.getOrNull(index)?.toInt() ?: 0
                    if (newId != 0 && !task.isDone) {
                        AlarmScheduler.scheduleTaskReminder(getApplication(), task.copy(id = newId))
                    }
                }
                TaskWidgetProvider.updateAllWidgets(getApplication())
            }

            withContext(Dispatchers.Main) {
                onComplete(newTasks.size, skippedCount)
            }
        }
    }

    private fun buildTaskKey(task: Task): String {
        return listOf(
            task.title.trim().lowercase(Locale.getDefault()),
            task.date.trim(),
            task.startTime.trim(),
            task.endTime.trim(),
            task.description.trim()
        ).joinToString("|")
    }

    fun loadSchedule(id: Int, onReady: (Schedule?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val schedule = repository.getScheduleSync(id)
            withContext(Dispatchers.Main) {
                onReady(schedule)
            }
        }
    }

    fun insertSchedule(schedule: Schedule) {
        appScope.launch {
            repository.insertSchedule(schedule)
        }
    }

    fun updateSchedule(schedule: Schedule) {
        appScope.launch {
            repository.updateSchedule(schedule)
        }
    }

    fun deleteSchedule(schedule: Schedule) {
        appScope.launch {
            repository.deleteSchedule(schedule)
        }
    }
}

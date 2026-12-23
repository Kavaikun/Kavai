package com.example.calendartasker

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.time.LocalDate
import java.time.YearMonth

class MainActivity : AppCompatActivity() {

    private val viewModel: TaskViewModel by viewModels()

    private lateinit var tasksAdapter: TasksAdapter
    private lateinit var calendarAdapter: CalendarAdapter
    private lateinit var monthTitle: TextView
    private lateinit var tasksHeader: TextView
    private lateinit var emptyState: TextView
    private lateinit var toggleAllButton: MaterialButton
    private lateinit var scheduleInfoText: TextView

    private var currentMonth: YearMonth = YearMonth.now()
    private var pendingExportJson: String? = null

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val exportLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            val json = pendingExportJson
            pendingExportJson = null
            if (uri == null || json == null) return@registerForActivityResult
            try {
                contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(this, "Задачи экспортированы", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(this, "Не удалось сохранить файл", Toast.LENGTH_SHORT).show()
            }
        }

    private val importLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@registerForActivityResult
            val text = try {
                contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            } catch (_: Exception) {
                null
            }
            if (text == null) {
                Toast.makeText(this, "Не удалось прочитать файл", Toast.LENGTH_SHORT).show()
                return@registerForActivityResult
            }
            viewModel.importTasksFromJson(text) { addedCount, skippedCount ->
                val message = if (addedCount == null) {
                    "Некорректный JSON-файл"
                } else {
                    "Добавлено задач: $addedCount, пропущено дубликатов: $skippedCount"
                }
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        monthTitle = findViewById(R.id.tvMonthYear)
        tasksHeader = findViewById(R.id.tvTasksHeader)
        emptyState = findViewById(R.id.tvEmptyState)
        toggleAllButton = findViewById(R.id.btnToggleAllTasks)
        scheduleInfoText = findViewById(R.id.tvScheduleInfo)

        val searchView: SearchView = findViewById(R.id.searchViewTasks)
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                viewModel.setSearchQuery(query.orEmpty())
                searchView.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                viewModel.setSearchQuery(newText.orEmpty())
                return true
            }
        })

        findViewById<MaterialButton>(R.id.btnSchedules).setOnClickListener {
            startActivity(Intent(this, ScheduleListActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.btnBackup).setOnClickListener { showBackupDialog() }
        findViewById<MaterialButton>(R.id.btnSort).setOnClickListener { showSortDialog() }
        findViewById<MaterialButton>(R.id.btnTheme).setOnClickListener { showThemeDialog() }
        findViewById<MaterialButton>(R.id.btnPrevMonth).setOnClickListener { changeMonth(-1) }
        findViewById<MaterialButton>(R.id.btnNextMonth).setOnClickListener { changeMonth(1) }
        toggleAllButton.setOnClickListener { viewModel.toggleShowAllTasks() }
        findViewById<FloatingActionButton>(R.id.fabAdd).setOnClickListener { openAddTask() }

        val calendarRecycler: RecyclerView = findViewById(R.id.recyclerViewCalendar)
        calendarAdapter = CalendarAdapter { date -> viewModel.selectDate(date) }
        calendarRecycler.layoutManager = GridLayoutManager(this, 7)
        calendarRecycler.adapter = calendarAdapter

        val tasksRecycler: RecyclerView = findViewById(R.id.recyclerTasks)
        tasksAdapter = TasksAdapter(
            onClick = { task ->
                startActivity(
                    Intent(this, DetailActivity::class.java)
                        .putExtra(DetailActivity.EXTRA_TASK_ID, task.id)
                )
            },
            onDoneToggle = { task, isDone -> viewModel.updateTask(task.copy(isDone = isDone)) }
        )
        tasksRecycler.layoutManager = LinearLayoutManager(this)
        tasksRecycler.adapter = tasksAdapter
        attachSwipeToDelete(tasksRecycler)

        setupObservers()
        requestNotificationPermissionIfNeeded()
        handleOpenDate(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.rescheduleAllReminders()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOpenDate(intent)
    }

    private fun setupObservers() {
        viewModel.datesWithTasks.observe(this) { updateCalendar() }

        viewModel.schedules.observe(this) {
            updateCalendar()
            updateScheduleInfo()
        }

        viewModel.selectedDate.observe(this) { date ->
            val parsed = parseDateSafe(date)
            if (parsed != null) {
                val selectedMonth = YearMonth.from(parsed)
                if (selectedMonth != currentMonth) currentMonth = selectedMonth
            }
            updateHeader()
            updateCalendar()
            updateScheduleInfo()
        }

        viewModel.showAllTasks.observe(this) { showAll ->
            toggleAllButton.text = if (showAll) "По дню" else "Все задачи"
            updateHeader()
            updateEmptyState()
        }

        viewModel.searchQuery.observe(this) {
            updateHeader()
            updateEmptyState()
        }

        viewModel.displayedTasks.observe(this) { tasks ->
            tasksAdapter.submitList(tasks)
            updateEmptyState()
        }
    }

    private fun handleOpenDate(intent: Intent?) {
        val date = intent?.getStringExtra(EXTRA_OPEN_DATE) ?: return
        if (parseDateSafe(date) != null) {
            viewModel.selectDate(date)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun updateHeader() {
        val query = viewModel.searchQuery.value.orEmpty().trim()
        val showAll = viewModel.showAllTasks.value == true
        val date = viewModel.selectedDate.value ?: todayString()
        tasksHeader.text = when {
            query.isNotEmpty() -> "Поиск: «$query»"
            showAll -> "Все задачи"
            else -> "Задачи на ${formatDateFull(date)}"
        }
    }

    private fun updateEmptyState() {
        val tasks = viewModel.displayedTasks.value
        val empty = tasks.isNullOrEmpty()
        emptyState.visibility = if (empty) View.VISIBLE else View.GONE
        if (!empty) return
        emptyState.text = when {
            !viewModel.searchQuery.value.isNullOrBlank() -> "По запросу ничего не найдено"
            viewModel.showAllTasks.value == true -> "Задач пока нет. Нажмите +, чтобы добавить первую"
            else -> "На этот день задач нет"
        }
    }

    private fun updateCalendar() {
        monthTitle.text = formatMonthTitle(currentMonth)

        val datesWithTasks = viewModel.datesWithTasks.value.orEmpty().toSet()
        val schedules = viewModel.schedules.value.orEmpty()
        val selected = viewModel.selectedDate.value ?: todayString()
        val today = todayString()

        val firstOfMonth = currentMonth.atDay(1)
        val leadingBlanks = firstOfMonth.dayOfWeek.value - 1
        val daysInMonth = currentMonth.lengthOfMonth()

        val cells = mutableListOf<CalendarDay>()
        repeat(leadingBlanks) { cells.add(CalendarDay(date = null)) }

        for (day in 1..daysInMonth) {
            val date = LocalDate.of(currentMonth.year, currentMonth.monthValue, day)
            val dateStr = formatDateValue(date)
            cells.add(
                CalendarDay(
                    date = dateStr,
                    dayNumber = day,
                    isToday = dateStr == today,
                    isSelected = dateStr == selected,
                    hasTasks = dateStr in datesWithTasks,
                    isWorkDay = schedules.any { it.isWorkDay(dateStr) }
                )
            )
        }
        while (cells.size % 7 != 0) {
            cells.add(CalendarDay(date = null))
        }

        calendarAdapter.submitList(cells)
    }

    private fun updateScheduleInfo() {
        val selected = viewModel.selectedDate.value ?: todayString()
        val schedules = viewModel.schedules.value.orEmpty()
        if (schedules.isEmpty()) {
            scheduleInfoText.visibility = View.GONE
            return
        }
        scheduleInfoText.visibility = View.VISIBLE
        scheduleInfoText.text = schedules.joinToString("\n") { schedule ->
            if (schedule.isWorkDay(selected)) {
                "График «${schedule.name}»: рабочий день, смена ${schedule.shiftStart}–${schedule.shiftEnd}"
            } else {
                "График «${schedule.name}»: выходной"
            }
        }
    }

    private fun changeMonth(delta: Long) {
        currentMonth = currentMonth.plusMonths(delta)
        updateCalendar()
    }

    private fun openAddTask() {
        startActivity(
            Intent(this, AddTaskActivity::class.java)
                .putExtra(AddTaskActivity.EXTRA_DATE, viewModel.selectedDate.value ?: todayString())
        )
    }

    private fun attachSwipeToDelete(recyclerView: RecyclerView) {
        val callback = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                val task = tasksAdapter.getItemAt(position)
                if (task == null) {
                    tasksAdapter.notifyItemChanged(position)
                    return
                }
                MaterialAlertDialogBuilder(this@MainActivity)
                    .setTitle("Удалить задачу?")
                    .setMessage("«${task.title}» будет удалена вместе с напоминанием.")
                    .setPositiveButton("Удалить") { _, _ -> viewModel.deleteTask(task) }
                    .setNegativeButton("Отмена") { _, _ -> tasksAdapter.notifyItemChanged(position) }
                    .setOnCancelListener { tasksAdapter.notifyItemChanged(position) }
                    .show()
            }
        }
        ItemTouchHelper(callback).attachToRecyclerView(recyclerView)
    }

    private fun showSortDialog() {
        val orders = SortOrder.entries.toTypedArray()
        val checked = orders.indexOf(viewModel.sortOrder.value ?: SortOrder.BY_DATE).coerceAtLeast(0)
        MaterialAlertDialogBuilder(this)
            .setTitle("Сортировка")
            .setSingleChoiceItems(orders.map { it.title }.toTypedArray(), checked) { dialog, which ->
                viewModel.setSortOrder(orders[which])
                dialog.dismiss()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showThemeDialog() {
        val modes = listOf(ThemePreferences.MODE_SYSTEM, ThemePreferences.MODE_LIGHT, ThemePreferences.MODE_DARK)
        val labels = arrayOf("Как в системе", "Светлая", "Тёмная")
        val checked = modes.indexOf(ThemePreferences.getSavedThemeMode(this)).coerceAtLeast(0)
        MaterialAlertDialogBuilder(this)
            .setTitle("Тема оформления")
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                ThemePreferences.saveAndApplyTheme(this, modes[which])
                dialog.dismiss()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showBackupDialog() {
        val items = arrayOf("Экспортировать задачи в JSON", "Импортировать задачи из JSON")
        MaterialAlertDialogBuilder(this)
            .setTitle("Резервная копия")
            .setItems(items) { _, which ->
                if (which == 0) {
                    viewModel.exportTasksToJson { json, _ ->
                        pendingExportJson = json
                        exportLauncher.launch("tasks_backup.json")
                    }
                } else {
                    importLauncher.launch(arrayOf("*/*"))
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    companion object {
        const val EXTRA_OPEN_DATE = "extra_open_date"
    }
}

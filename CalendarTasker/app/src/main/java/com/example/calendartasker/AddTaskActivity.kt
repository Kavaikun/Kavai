package com.example.calendartasker

import android.app.DatePickerDialog
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.time.LocalDate

class AddTaskActivity : AppCompatActivity() {

    private val viewModel: TaskViewModel by viewModels()

    private var taskId: Int = 0
    private var editingTask: Task? = null
    private var dateValue: String = todayString()
    private var startTime: String = "09:00"
    private var endTime: String = "10:00"

    private lateinit var toolbar: MaterialToolbar
    private lateinit var titleLayout: TextInputLayout
    private lateinit var titleEdit: TextInputEditText
    private lateinit var descriptionEdit: TextInputEditText
    private lateinit var dateButton: MaterialButton
    private lateinit var startButton: MaterialButton
    private lateinit var endSwitch: MaterialSwitch
    private lateinit var endButton: MaterialButton
    private lateinit var durationText: TextView
    private lateinit var reminderSwitch: MaterialSwitch
    private lateinit var reminderContainer: View
    private lateinit var remindMinutesEdit: TextInputEditText
    private lateinit var remindChips: ChipGroup
    private lateinit var alarmSwitch: MaterialSwitch
    private lateinit var alarmPermissionHint: TextView
    private lateinit var categoryChips: ChipGroup
    private lateinit var priorityChips: ChipGroup
    private lateinit var saveButton: MaterialButton
    private lateinit var deleteButton: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_task)

        toolbar = findViewById(R.id.toolbar)
        titleLayout = findViewById(R.id.titleLayout)
        titleEdit = findViewById(R.id.titleEdit)
        descriptionEdit = findViewById(R.id.descriptionEdit)
        dateButton = findViewById(R.id.dateButton)
        startButton = findViewById(R.id.startButton)
        endSwitch = findViewById(R.id.endSwitch)
        endButton = findViewById(R.id.endButton)
        durationText = findViewById(R.id.durationText)
        reminderSwitch = findViewById(R.id.reminderSwitch)
        reminderContainer = findViewById(R.id.reminderContainer)
        remindMinutesEdit = findViewById(R.id.remindMinutesEdit)
        remindChips = findViewById(R.id.remindChips)
        alarmSwitch = findViewById(R.id.alarmSwitch)
        alarmPermissionHint = findViewById(R.id.alarmPermissionHint)
        categoryChips = findViewById(R.id.categoryChips)
        priorityChips = findViewById(R.id.priorityChips)
        saveButton = findViewById(R.id.saveButton)
        deleteButton = findViewById(R.id.deleteButton)

        toolbar.setNavigationOnClickListener { finish() }

        taskId = intent.getIntExtra(EXTRA_TASK_ID, 0)
        val dateExtra = intent.getStringExtra(EXTRA_DATE)
        if (parseDateSafe(dateExtra) != null) {
            dateValue = dateExtra.orEmpty()
        }

        setupReminderChips()
        setupListeners()

        if (taskId != 0) {
            viewModel.getTask(taskId) { task ->
                if (task == null) {
                    finish()
                } else {
                    editingTask = task
                    populate(task)
                }
            }
        } else {
            applyDefaults()
        }
    }

    private fun setupReminderChips() {
        val presets = listOf(
            0 to "В начале",
            5 to "За 5 мин",
            15 to "За 15 мин",
            30 to "За 30 мин",
            60 to "За 1 час",
            120 to "За 2 часа"
        )
        for ((minutes, label) in presets) {
            val chip = Chip(this)
            chip.text = label
            chip.isCheckable = false
            chip.setOnClickListener {
                remindMinutesEdit.setText(minutes.toString())
                remindMinutesEdit.setSelection(remindMinutesEdit.text?.length ?: 0)
            }
            remindChips.addView(chip)
        }
    }

    private fun setupListeners() {
        dateButton.setOnClickListener { pickDate() }
        startButton.setOnClickListener { pickStartTime() }
        endButton.setOnClickListener { pickEndTime() }
        endSwitch.setOnCheckedChangeListener { _, _ -> updateDateTimeViews() }
        reminderSwitch.setOnCheckedChangeListener { _, _ -> updateReminderVisibility() }
        alarmSwitch.setOnCheckedChangeListener { _, _ -> updateReminderVisibility() }
        alarmPermissionHint.setOnClickListener { openFullScreenSettings() }
        saveButton.setOnClickListener { saveTask() }
        deleteButton.setOnClickListener { confirmDelete() }
    }

    private fun applyDefaults() {
        toolbar.title = getString(R.string.title_new_task)
        deleteButton.visibility = View.GONE
        endSwitch.isChecked = false
        reminderSwitch.isChecked = false
        remindMinutesEdit.setText(DEFAULT_REMIND_MINUTES.toString())
        alarmSwitch.isChecked = false
        categoryChips.check(R.id.chipCategoryPersonal)
        priorityChips.check(R.id.chipPriorityMedium)
        updateDateTimeViews()
        updateReminderVisibility()
    }

    private fun populate(task: Task) {
        toolbar.title = getString(R.string.title_edit_task)
        deleteButton.visibility = View.VISIBLE

        dateValue = task.date
        startTime = task.startTime.ifBlank { "09:00" }
        endTime = task.endTime.ifBlank { plusHour(startTime) }

        titleEdit.setText(task.title)
        descriptionEdit.setText(task.description)
        endSwitch.isChecked = task.endTime.isNotBlank()
        reminderSwitch.isChecked = task.remindBefore >= 0
        remindMinutesEdit.setText(
            (if (task.remindBefore >= 0) task.remindBefore else DEFAULT_REMIND_MINUTES).toString()
        )
        alarmSwitch.isChecked = task.alarmStyle
        selectCategory(task.category)
        selectPriority(task.priority)
        updateDateTimeViews()
        updateReminderVisibility()
    }

    private fun selectCategory(category: String) {
        val chipId = when (category) {
            "Учёба" -> R.id.chipCategoryStudy
            "Работа" -> R.id.chipCategoryWork
            "Здоровье" -> R.id.chipCategoryHealth
            "Покупки" -> R.id.chipCategoryShopping
            "Другое" -> R.id.chipCategoryOther
            else -> R.id.chipCategoryPersonal
        }
        categoryChips.check(chipId)
    }

    private fun selectedCategory(): String = when (categoryChips.checkedChipId) {
        R.id.chipCategoryStudy -> "Учёба"
        R.id.chipCategoryWork -> "Работа"
        R.id.chipCategoryHealth -> "Здоровье"
        R.id.chipCategoryShopping -> "Покупки"
        R.id.chipCategoryOther -> "Другое"
        else -> "Личное"
    }

    private fun selectPriority(priority: Int) {
        val chipId = when (priority) {
            2 -> R.id.chipPriorityHigh
            0 -> R.id.chipPriorityLow
            else -> R.id.chipPriorityMedium
        }
        priorityChips.check(chipId)
    }

    private fun selectedPriority(): Int = when (priorityChips.checkedChipId) {
        R.id.chipPriorityHigh -> 2
        R.id.chipPriorityLow -> 0
        else -> 1
    }

    private fun updateDateTimeViews() {
        dateButton.text = formatDateFull(dateValue)
        startButton.text = startTime
        endButton.text = endTime

        val hasEnd = endSwitch.isChecked
        endButton.isEnabled = hasEnd
        endButton.alpha = if (hasEnd) 1f else 0.4f

        if (hasEnd) {
            val startMinutes = parseTimeToMinutes(startTime)
            val endMinutes = parseTimeToMinutes(endTime)
            durationText.visibility = View.VISIBLE
            durationText.text = if (startMinutes != null && endMinutes != null && endMinutes > startMinutes) {
                "Длительность: ${formatDuration(endMinutes - startMinutes)}"
            } else {
                "Окончание должно быть позже начала"
            }
        } else {
            durationText.visibility = View.GONE
        }
    }

    private fun updateReminderVisibility() {
        val reminderOn = reminderSwitch.isChecked
        reminderContainer.visibility = if (reminderOn) View.VISIBLE else View.GONE
        val showHint = reminderOn && alarmSwitch.isChecked &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !canUseFullScreen()
        alarmPermissionHint.visibility = if (showHint) View.VISIBLE else View.GONE
    }

    private fun canUseFullScreen(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val manager = getSystemService(NotificationManager::class.java)
        return manager.canUseFullScreenIntent()
    }

    private fun openFullScreenSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            try {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        Uri.parse("package:$packageName")
                    )
                )
            } catch (_: Exception) {
                Toast.makeText(this, "Не удалось открыть настройки", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun pickDate() {
        val current = parseDateSafe(dateValue) ?: LocalDate.now()
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                dateValue = formatDateValue(LocalDate.of(year, month + 1, dayOfMonth))
                updateDateTimeViews()
            },
            current.year,
            current.monthValue - 1,
            current.dayOfMonth
        ).show()
    }

    private fun pickStartTime() {
        val minutes = parseTimeToMinutes(startTime) ?: 9 * 60
        TimePickerDialog(
            this,
            { _, hour, minute ->
                startTime = minutesToTime(hour * 60 + minute)
                val startMinutes = parseTimeToMinutes(startTime) ?: 0
                val endMinutes = parseTimeToMinutes(endTime) ?: 0
                if (endMinutes <= startMinutes) {
                    endTime = plusHour(startTime)
                }
                updateDateTimeViews()
            },
            minutes / 60,
            minutes % 60,
            true
        ).show()
    }

    private fun pickEndTime() {
        val minutes = parseTimeToMinutes(endTime) ?: 10 * 60
        TimePickerDialog(
            this,
            { _, hour, minute ->
                endTime = minutesToTime(hour * 60 + minute)
                updateDateTimeViews()
            },
            minutes / 60,
            minutes % 60,
            true
        ).show()
    }

    private fun saveTask() {
        val title = titleEdit.text?.toString()?.trim().orEmpty()
        if (title.isEmpty()) {
            titleLayout.error = "Введите название задачи"
            return
        }
        titleLayout.error = null

        val description = descriptionEdit.text?.toString()?.trim().orEmpty()
        val hasEnd = endSwitch.isChecked
        val startMinutes = parseTimeToMinutes(startTime)
        val endMinutes = parseTimeToMinutes(endTime)
        if (hasEnd && (startMinutes == null || endMinutes == null || endMinutes <= startMinutes)) {
            Toast.makeText(this, "Время окончания должно быть позже времени начала", Toast.LENGTH_SHORT).show()
            return
        }

        var remindBefore = -1
        var alarmStyle = false
        val reminderOn = reminderSwitch.isChecked
        if (reminderOn) {
            val minutes = remindMinutesEdit.text?.toString()?.trim()?.toIntOrNull()
            if (minutes == null || minutes < 0 || minutes > MAX_REMIND_MINUTES) {
                Toast.makeText(
                    this,
                    "Укажите, за сколько минут напомнить (от 0 до $MAX_REMIND_MINUTES)",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }
            remindBefore = minutes
            alarmStyle = alarmSwitch.isChecked
        }

        val task = Task(
            id = taskId,
            title = title,
            description = description,
            date = dateValue,
            startTime = startTime,
            endTime = if (hasEnd) endTime else "",
            remindBefore = remindBefore,
            alarmStyle = alarmStyle,
            isDone = editingTask?.isDone ?: false,
            category = selectedCategory(),
            priority = selectedPriority()
        )

        if (taskId == 0) {
            viewModel.insertTask(task)
        } else {
            viewModel.updateTask(task)
        }

        if (reminderOn) {
            val triggerAt = AlarmScheduler.triggerAtMillis(task)
            if (triggerAt == null || triggerAt <= System.currentTimeMillis()) {
                Toast.makeText(this, "Время напоминания уже прошло — оно не сработает", Toast.LENGTH_LONG).show()
                finish()
                return
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !AlarmScheduler.canScheduleExact(this)) {
                MaterialAlertDialogBuilder(this)
                    .setTitle("Точные напоминания")
                    .setMessage("Задача сохранена. Чтобы напоминание сработало точно в нужную минуту, разрешите приложению «Будильники и напоминания».")
                    .setPositiveButton("Разрешить") { _, _ ->
                        try {
                            startActivity(
                                Intent(
                                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    Uri.parse("package:$packageName")
                                )
                            )
                        } catch (_: Exception) {
                        }
                        finish()
                    }
                    .setNegativeButton("Позже") { _, _ -> finish() }
                    .setCancelable(false)
                    .show()
                return
            }
        }

        finish()
    }

    private fun confirmDelete() {
        val task = editingTask ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle("Удалить задачу?")
            .setMessage("Задача и её напоминание будут удалены.")
            .setPositiveButton("Удалить") { _, _ ->
                viewModel.deleteTask(task)
                finish()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    companion object {
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_DATE = "extra_date"
        private const val MAX_REMIND_MINUTES = 60 * 24 * 30
        private const val DEFAULT_REMIND_MINUTES = 15
    }
}

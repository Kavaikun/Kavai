package com.example.calendartasker

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.time.LocalDate

class ScheduleEditActivity : AppCompatActivity() {

    private val viewModel: TaskViewModel by viewModels()

    private var scheduleId: Int = 0
    private var anchorDate: String = todayString()
    private var shiftStart: String = "09:00"
    private var shiftEnd: String = "18:00"
    private var updatingFields = false

    private lateinit var toolbar: MaterialToolbar
    private lateinit var nameLayout: TextInputLayout
    private lateinit var nameEdit: TextInputEditText
    private lateinit var presetChips: ChipGroup
    private lateinit var workDaysEdit: TextInputEditText
    private lateinit var offDaysEdit: TextInputEditText
    private lateinit var anchorButton: MaterialButton
    private lateinit var shiftStartButton: MaterialButton
    private lateinit var shiftEndButton: MaterialButton
    private lateinit var previewText: TextView
    private lateinit var deleteButton: MaterialButton

    private val presetList = listOf(
        R.id.chipPreset11 to (1 to 1),
        R.id.chipPreset22 to (2 to 2),
        R.id.chipPreset33 to (3 to 3),
        R.id.chipPreset44 to (4 to 4),
        R.id.chipPreset52 to (5 to 2),
        R.id.chipPreset23 to (2 to 3),
        R.id.chipPreset3030 to (30 to 30),
        R.id.chipPreset102 to (10 to 2)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_schedule_edit)

        toolbar = findViewById(R.id.toolbar)
        nameLayout = findViewById(R.id.nameLayout)
        nameEdit = findViewById(R.id.nameEdit)
        presetChips = findViewById(R.id.presetChips)
        workDaysEdit = findViewById(R.id.workDaysEdit)
        offDaysEdit = findViewById(R.id.offDaysEdit)
        anchorButton = findViewById(R.id.anchorButton)
        shiftStartButton = findViewById(R.id.shiftStartButton)
        shiftEndButton = findViewById(R.id.shiftEndButton)
        previewText = findViewById(R.id.previewText)
        deleteButton = findViewById(R.id.deleteButton)

        toolbar.setNavigationOnClickListener { finish() }

        scheduleId = intent.getIntExtra(EXTRA_SCHEDULE_ID, 0)
        setupListeners()

        if (scheduleId != 0) {
            viewModel.loadSchedule(scheduleId) { schedule ->
                if (schedule == null) {
                    finish()
                } else {
                    populate(schedule)
                }
            }
        } else {
            applyDefaults()
        }
    }

    private fun setupListeners() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                if (updatingFields) return
                presetChips.clearCheck()
                updatePreview()
            }
        }
        workDaysEdit.addTextChangedListener(watcher)
        offDaysEdit.addTextChangedListener(watcher)

        presetChips.setOnCheckedStateChangeListener { _, checkedIds ->
            if (updatingFields) return@setOnCheckedStateChangeListener
            val preset = presetList.firstOrNull { it.first == checkedIds.firstOrNull() }?.second
                ?: return@setOnCheckedStateChangeListener
            updatingFields = true
            workDaysEdit.setText(preset.first.toString())
            offDaysEdit.setText(preset.second.toString())
            updatingFields = false
            updatePreview()
        }

        anchorButton.setOnClickListener { pickDate() }
        shiftStartButton.setOnClickListener { pickShiftStart() }
        shiftEndButton.setOnClickListener { pickShiftEnd() }
        findViewById<MaterialButton>(R.id.saveButton).setOnClickListener { saveSchedule() }
        deleteButton.setOnClickListener { confirmDelete() }
    }

    private fun applyDefaults() {
        toolbar.title = getString(R.string.title_new_schedule)
        deleteButton.visibility = View.GONE
        anchorDate = todayString()
        shiftStart = "09:00"
        shiftEnd = "18:00"
        updatingFields = true
        workDaysEdit.setText("2")
        offDaysEdit.setText("2")
        updatingFields = false
        syncPresetChips()
        updateDateTimeViews()
    }

    private fun populate(schedule: Schedule) {
        toolbar.title = getString(R.string.title_edit_schedule)
        deleteButton.visibility = View.VISIBLE
        nameEdit.setText(schedule.name)
        anchorDate = schedule.anchorDate
        shiftStart = schedule.shiftStart
        shiftEnd = schedule.shiftEnd
        updatingFields = true
        workDaysEdit.setText(schedule.workDays.toString())
        offDaysEdit.setText(schedule.offDays.toString())
        updatingFields = false
        syncPresetChips()
        updateDateTimeViews()
    }

    private fun syncPresetChips() {
        val work = workDaysEdit.text?.toString()?.trim()?.toIntOrNull()
        val off = offDaysEdit.text?.toString()?.trim()?.toIntOrNull()
        val chipId = presetList.firstOrNull { it.second.first == work && it.second.second == off }?.first
        if (chipId == null) {
            presetChips.clearCheck()
        } else {
            presetChips.check(chipId)
        }
    }

    private fun updateDateTimeViews() {
        anchorButton.text = formatDateFull(anchorDate)
        shiftStartButton.text = shiftStart
        shiftEndButton.text = shiftEnd
        updatePreview()
    }

    private fun updatePreview() {
        val work = workDaysEdit.text?.toString()?.trim()?.toIntOrNull() ?: 0
        val off = offDaysEdit.text?.toString()?.trim()?.toIntOrNull() ?: -1
        if (work < 1 || off < 0) {
            previewText.text = "Укажите количество рабочих дней (минимум 1) и выходных дней (0 или больше)."
            return
        }

        val schedule = Schedule(
            name = "",
            workDays = work,
            offDays = off,
            anchorDate = anchorDate,
            shiftStart = shiftStart,
            shiftEnd = shiftEnd
        )

        val today = LocalDate.now()
        val todayStr = formatDateValue(today)
        val nextDays = ArrayList<String>()
        for (i in 1..9) {
            val dayStr = formatDateValue(today.plusDays(i.toLong()))
            nextDays.add(formatDateShort(dayStr) + " " + (if (schedule.isWorkDay(dayStr)) "раб." else "вых."))
        }
        previewText.text = buildString {
            append("Сегодня (${formatDateFull(todayStr)}): ")
            append(if (schedule.isWorkDay(todayStr)) "рабочий день" else "выходной")
            append("\nДалее: ")
            append(nextDays.joinToString(" · "))
        }
    }

    private fun pickDate() {
        val current = parseDateSafe(anchorDate) ?: LocalDate.now()
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                anchorDate = formatDateValue(LocalDate.of(year, month + 1, dayOfMonth))
                updateDateTimeViews()
            },
            current.year,
            current.monthValue - 1,
            current.dayOfMonth
        ).show()
    }

    private fun pickShiftStart() {
        val minutes = parseTimeToMinutes(shiftStart) ?: 9 * 60
        TimePickerDialog(
            this,
            { _, hour, minute ->
                shiftStart = minutesToTime(hour * 60 + minute)
                updateDateTimeViews()
            },
            minutes / 60,
            minutes % 60,
            true
        ).show()
    }

    private fun pickShiftEnd() {
        val minutes = parseTimeToMinutes(shiftEnd) ?: 18 * 60
        TimePickerDialog(
            this,
            { _, hour, minute ->
                shiftEnd = minutesToTime(hour * 60 + minute)
                updateDateTimeViews()
            },
            minutes / 60,
            minutes % 60,
            true
        ).show()
    }

    private fun saveSchedule() {
        val name = nameEdit.text?.toString()?.trim().orEmpty()
        if (name.isEmpty()) {
            nameLayout.error = "Введите название графика"
            return
        }
        nameLayout.error = null

        val work = workDaysEdit.text?.toString()?.trim()?.toIntOrNull()
        if (work == null || work < 1 || work > MAX_DAYS) {
            Toast.makeText(this, "Рабочих дней должно быть от 1 до $MAX_DAYS", Toast.LENGTH_SHORT).show()
            return
        }
        val off = offDaysEdit.text?.toString()?.trim()?.toIntOrNull()
        if (off == null || off < 0 || off > MAX_DAYS) {
            Toast.makeText(this, "Выходных дней должно быть от 0 до $MAX_DAYS", Toast.LENGTH_SHORT).show()
            return
        }

        val schedule = Schedule(
            id = scheduleId,
            name = name,
            workDays = work,
            offDays = off,
            anchorDate = anchorDate,
            shiftStart = shiftStart,
            shiftEnd = shiftEnd
        )
        if (scheduleId == 0) {
            viewModel.insertSchedule(schedule)
        } else {
            viewModel.updateSchedule(schedule)
        }
        finish()
    }

    private fun confirmDelete() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Удалить график?")
            .setMessage("График будет удалён с календаря.")
            .setPositiveButton("Удалить") { _, _ ->
                viewModel.deleteSchedule(
                    Schedule(id = scheduleId, name = "", workDays = 0, offDays = 0, anchorDate = anchorDate)
                )
                finish()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    companion object {
        const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
        private const val MAX_DAYS = 1000
    }
}

package com.example.calendartasker

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class DetailActivity : AppCompatActivity() {

    private val viewModel: TaskViewModel by viewModels()
    private var taskId: Int = 0
    private var currentTask: Task? = null

    private lateinit var toolbar: MaterialToolbar
    private lateinit var tvTitle: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvDescription: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvTime: TextView
    private lateinit var tvDuration: TextView
    private lateinit var tvReminder: TextView
    private lateinit var tvCategory: TextView
    private lateinit var tvPriority: TextView
    private lateinit var btnToggleDone: MaterialButton
    private lateinit var btnEdit: MaterialButton
    private lateinit var btnDelete: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        taskId = intent.getIntExtra(EXTRA_TASK_ID, 0)
        if (taskId == 0) {
            finish()
            return
        }

        toolbar = findViewById(R.id.toolbar)
        tvTitle = findViewById(R.id.tvDetailTitle)
        tvStatus = findViewById(R.id.tvDetailStatus)
        tvDescription = findViewById(R.id.tvDetailDescription)
        tvDate = findViewById(R.id.tvDetailDate)
        tvTime = findViewById(R.id.tvDetailTime)
        tvDuration = findViewById(R.id.tvDetailDuration)
        tvReminder = findViewById(R.id.tvDetailReminder)
        tvCategory = findViewById(R.id.tvDetailCategory)
        tvPriority = findViewById(R.id.tvDetailPriority)
        btnToggleDone = findViewById(R.id.btnToggleDone)
        btnEdit = findViewById(R.id.btnEdit)
        btnDelete = findViewById(R.id.btnDelete)

        toolbar.setNavigationOnClickListener { finish() }

        btnToggleDone.setOnClickListener {
            val task = currentTask ?: return@setOnClickListener
            viewModel.updateTask(task.copy(isDone = !task.isDone))
        }
        btnEdit.setOnClickListener {
            startActivity(
                Intent(this, AddTaskActivity::class.java)
                    .putExtra(AddTaskActivity.EXTRA_TASK_ID, taskId)
            )
        }
        btnDelete.setOnClickListener { confirmDelete() }

        viewModel.taskById(taskId).observe(this) { task ->
            if (task == null) {
                finish()
                return@observe
            }
            currentTask = task
            bind(task)
        }
    }

    private fun bind(task: Task) {
        tvTitle.text = task.title

        tvStatus.text = if (task.isDone) "Выполнено" else "В работе"
        tvStatus.setTextColor(
            ContextCompat.getColor(
                this,
                if (task.isDone) R.color.cal_text_secondary else R.color.cal_accent
            )
        )

        if (task.description.isBlank()) {
            tvDescription.visibility = View.GONE
        } else {
            tvDescription.visibility = View.VISIBLE
            tvDescription.text = task.description
        }

        tvDate.text = formatDateWithWeekday(task.date)
        tvTime.text = task.timeRangeLabel()
        tvDuration.text = if (task.hasEndTime()) formatDuration(task.durationMinutes()) else "Не указана"
        tvReminder.text = buildString {
            append(task.reminderLabel())
            if (task.remindBefore >= 0) {
                append(if (task.alarmStyle) " · режим будильника" else " · всплывающее уведомление")
            }
        }
        tvCategory.text = task.category
        tvPriority.text = priorityTitle(task.priority)
        tvPriority.setTextColor(ContextCompat.getColor(this, priorityColorRes(task.priority)))

        btnToggleDone.text = if (task.isDone) "Вернуть в работу" else "Отметить выполненной"
    }

    private fun confirmDelete() {
        val task = currentTask ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle("Удалить задачу?")
            .setMessage("«${task.title}» будет удалена вместе с напоминанием.")
            .setPositiveButton("Удалить") { _, _ ->
                viewModel.deleteTask(task)
                finish()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    companion object {
        const val EXTRA_TASK_ID = "extra_task_id"
    }
}

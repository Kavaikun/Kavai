package com.example.calendartasker

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

class TasksAdapter(
    private val onClick: (Task) -> Unit,
    private val onDoneToggle: (Task, Boolean) -> Unit
) : RecyclerView.Adapter<TasksAdapter.TaskViewHolder>() {

    private var items: List<Task> = emptyList()

    fun submitList(tasks: List<Task>) {
        items = tasks
        notifyDataSetChanged()
    }

    fun getItemAt(position: Int): Task? = items.getOrNull(position)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        holder.bind(items[position])
    }

    inner class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val priorityIndicator: View = itemView.findViewById(R.id.viewPriorityIndicator)
        private val checkBoxDone: CheckBox = itemView.findViewById(R.id.checkBoxDone)
        private val textTitle: TextView = itemView.findViewById(R.id.textViewTitle)
        private val textDate: TextView = itemView.findViewById(R.id.textViewDate)
        private val textMeta: TextView = itemView.findViewById(R.id.textViewMeta)

        fun bind(task: Task) {
            val context = itemView.context
            priorityIndicator.setBackgroundColor(
                ContextCompat.getColor(context, priorityColorRes(task.priority))
            )

            textTitle.text = task.title
            if (task.isDone) {
                textTitle.paintFlags = textTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                itemView.alpha = 0.6f
            } else {
                textTitle.paintFlags = textTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                itemView.alpha = 1f
            }

            textDate.text = buildString {
                append(formatDateShort(task.date))
                append(" · ")
                append(task.timeRangeLabel())
                if (task.remindBefore >= 0) {
                    append(" · напоминание ")
                    append(if (task.remindBefore == 0) "в начале" else "за ${formatDuration(task.remindBefore)}")
                }
            }

            textMeta.text = buildString {
                append(task.category)
                append(" • ")
                append(priorityTitle(task.priority))
                append(" приоритет")
                if (task.alarmStyle && task.remindBefore >= 0) {
                    append(" • будильник")
                }
            }

            checkBoxDone.setOnCheckedChangeListener(null)
            checkBoxDone.isChecked = task.isDone
            checkBoxDone.setOnCheckedChangeListener { _, isChecked -> onDoneToggle(task, isChecked) }

            itemView.setOnClickListener { onClick(task) }
        }
    }
}

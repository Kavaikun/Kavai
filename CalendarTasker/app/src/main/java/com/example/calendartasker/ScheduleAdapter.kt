package com.example.calendartasker

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ScheduleAdapter(
    private val onClick: (Schedule) -> Unit,
    private val onLongClick: (Schedule) -> Unit
) : RecyclerView.Adapter<ScheduleAdapter.ScheduleViewHolder>() {

    private var items: List<Schedule> = emptyList()

    fun submitList(schedules: List<Schedule>) {
        items = schedules
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ScheduleViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_schedule, parent, false)
        return ScheduleViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ScheduleViewHolder, position: Int) {
        holder.bind(items[position])
    }

    inner class ScheduleViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val name: TextView = itemView.findViewById(R.id.scheduleName)
        private val pattern: TextView = itemView.findViewById(R.id.schedulePattern)
        private val info: TextView = itemView.findViewById(R.id.scheduleInfo)
        private val status: TextView = itemView.findViewById(R.id.scheduleStatus)

        fun bind(schedule: Schedule) {
            val today = todayString()
            val cycle = (schedule.workDays + schedule.offDays).coerceAtLeast(1)
            val work = schedule.isWorkDay(today)
            val dayNo = schedule.dayNumberInCycle(today)

            name.text = schedule.name
            pattern.text = "Шаблон ${schedule.patternLabel()} · цикл $cycle дн."
            info.text = "Смена ${schedule.shiftStart}–${schedule.shiftEnd} · отсчёт с ${formatDateFull(schedule.anchorDate)}"
            status.text = if (work) {
                "Сегодня: рабочий день (день $dayNo из $cycle)"
            } else {
                "Сегодня: выходной (день $dayNo из $cycle)"
            }

            itemView.setOnClickListener { onClick(schedule) }
            itemView.setOnLongClickListener {
                onLongClick(schedule)
                true
            }
        }
    }
}

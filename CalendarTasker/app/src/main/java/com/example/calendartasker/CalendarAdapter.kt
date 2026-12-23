package com.example.calendartasker

import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

class CalendarAdapter(
    private val onDayClick: (String) -> Unit
) : RecyclerView.Adapter<CalendarAdapter.CalendarViewHolder>() {

    private var items: List<CalendarDay> = emptyList()

    fun submitList(days: List<CalendarDay>) {
        items = days
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CalendarViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_calendar_day, parent, false)
        return CalendarViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: CalendarViewHolder, position: Int) {
        holder.bind(items[position])
    }

    inner class CalendarViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvDay: TextView = itemView.findViewById(R.id.tvDay)
        private val viewTaskDot: View = itemView.findViewById(R.id.viewTaskDot)
        private val viewWorkDot: View = itemView.findViewById(R.id.viewWorkDot)

        fun bind(day: CalendarDay) {
            val context = itemView.context
            val date = day.date
            if (date == null) {
                tvDay.text = ""
                tvDay.background = null
                viewTaskDot.visibility = View.INVISIBLE
                viewWorkDot.visibility = View.INVISIBLE
                itemView.setOnClickListener(null)
                itemView.isClickable = false
                return
            }

            tvDay.text = day.dayNumber.toString()
            tvDay.background = when {
                day.isSelected -> ContextCompat.getDrawable(context, R.drawable.bg_calendar_selected)
                day.isToday -> ContextCompat.getDrawable(context, R.drawable.bg_calendar_today)
                else -> null
            }
            tvDay.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (day.isSelected) R.color.cal_selected_text else R.color.cal_text_primary
                )
            )
            tvDay.setTypeface(
                null,
                if (day.isToday || day.isSelected) Typeface.BOLD else Typeface.NORMAL
            )

            viewTaskDot.visibility = if (day.hasTasks) View.VISIBLE else View.INVISIBLE
            viewWorkDot.visibility = if (day.isWorkDay) View.VISIBLE else View.INVISIBLE

            itemView.isClickable = true
            itemView.setOnClickListener { onDayClick(date) }
        }
    }
}

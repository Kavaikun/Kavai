package com.example.calendartasker

data class CalendarDay(
    val date: String?,
    val dayNumber: Int = 0,
    val isToday: Boolean = false,
    val isSelected: Boolean = false,
    val hasTasks: Boolean = false,
    val isWorkDay: Boolean = false
)

package com.example.calendartasker

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks_table")
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val description: String = "",
    val date: String,
    val startTime: String = "09:00",
    val endTime: String = "",
    val remindBefore: Int = -1,
    val alarmStyle: Boolean = false,
    val isDone: Boolean = false,
    val category: String = "Личное",
    val priority: Int = 1
)

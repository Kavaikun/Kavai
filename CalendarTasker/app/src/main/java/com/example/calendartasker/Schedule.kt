package com.example.calendartasker

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "schedules_table")
data class Schedule(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val workDays: Int,
    val offDays: Int,
    val anchorDate: String,
    val shiftStart: String = "09:00",
    val shiftEnd: String = "18:00"
)

package com.example.calendartasker

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface ScheduleDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: Schedule): Long

    @Update
    suspend fun updateSchedule(schedule: Schedule)

    @Delete
    suspend fun deleteSchedule(schedule: Schedule)

    @Query("SELECT * FROM schedules_table ORDER BY id ASC")
    fun getAllSchedules(): LiveData<List<Schedule>>

    @Query("SELECT * FROM schedules_table ORDER BY id ASC")
    suspend fun getAllSchedulesSync(): List<Schedule>

    @Query("SELECT * FROM schedules_table WHERE id = :id LIMIT 1")
    suspend fun getScheduleSync(id: Int): Schedule?
}

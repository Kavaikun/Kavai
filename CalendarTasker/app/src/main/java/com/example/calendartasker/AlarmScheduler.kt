package com.example.calendartasker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.ZoneId

object AlarmScheduler {

    const val ACTION_FIRE = "com.example.calendartasker.action.FIRE_REMINDER"
    const val ACTION_DONE = "com.example.calendartasker.action.TASK_DONE"
    const val ACTION_SNOOZE = "com.example.calendartasker.action.SNOOZE"
    const val EXTRA_TASK_ID = "extra_task_id"

    private const val SNOOZE_REQUEST_OFFSET = 100_000
    private const val SNOOZE_DELAY_MS = 10 * 60 * 1000L

    fun triggerAtMillis(task: Task): Long? {
        if (task.remindBefore < 0) return null
        val date = parseDateSafe(task.date) ?: return null
        val startMinutes = parseTimeToMinutes(task.startTime) ?: return null
        val trigger = date.atStartOfDay(ZoneId.systemDefault())
            .plusMinutes(startMinutes.toLong())
            .minusMinutes(task.remindBefore.toLong())
        return trigger.toInstant().toEpochMilli()
    }

    fun scheduleTaskReminder(context: Context, task: Task): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = firePendingIntent(context, task.id, task.id)
        alarmManager.cancel(pendingIntent)

        if (task.id == 0 || task.date.isBlank() || task.startTime.isBlank() ||
            task.isDone || task.remindBefore < 0
        ) {
            return false
        }

        val triggerAt = triggerAtMillis(task) ?: return false
        if (triggerAt <= System.currentTimeMillis()) return false

        setAlarm(context, alarmManager, triggerAt, pendingIntent)
        return true
    }

    fun cancelTaskReminder(context: Context, taskId: Int) {
        if (taskId == 0) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(firePendingIntent(context, taskId, taskId))
        alarmManager.cancel(firePendingIntent(context, taskId, taskId + SNOOZE_REQUEST_OFFSET))
    }

    fun snoozeTaskReminder(context: Context, taskId: Int) {
        if (taskId == 0) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = firePendingIntent(context, taskId, taskId + SNOOZE_REQUEST_OFFSET)
        setAlarm(context, alarmManager, System.currentTimeMillis() + SNOOZE_DELAY_MS, pendingIntent)
    }

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarmManager.canScheduleExactAlarms()
    }

    private fun setAlarm(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        if (canScheduleExact(context)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                return
            } catch (_: SecurityException) {
            }
        }
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
    }

    private fun firePendingIntent(context: Context, taskId: Int, requestCode: Int): PendingIntent {
        val intent = Intent(context, TaskAlarmReceiver::class.java).apply {
            action = ACTION_FIRE
            putExtra(EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

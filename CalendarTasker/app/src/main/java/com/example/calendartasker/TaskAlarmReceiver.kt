package com.example.calendartasker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TaskAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getIntExtra(AlarmScheduler.EXTRA_TASK_ID, 0)
        if (taskId == 0) return

        when (intent.action) {
            AlarmScheduler.ACTION_DONE -> handleDone(context, taskId)
            AlarmScheduler.ACTION_SNOOZE -> handleSnooze(context, taskId)
            else -> handleFire(context, taskId)
        }
    }

    private fun handleFire(context: Context, taskId: Int) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val task = AppDatabase.getDatabase(context).taskDao().getTaskSync(taskId)
                if (task != null && !task.isDone && task.remindBefore >= 0) {
                    withContext(Dispatchers.Main) {
                        NotificationHelper.showTaskNotification(context, task)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleDone(context: Context, taskId: Int) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                AppDatabase.getDatabase(context).taskDao().setTaskDone(taskId, true)
                AlarmScheduler.cancelTaskReminder(context, taskId)
                NotificationManagerCompat.from(context).cancel(taskId)
                TaskWidgetProvider.updateAllWidgets(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleSnooze(context: Context, taskId: Int) {
        NotificationManagerCompat.from(context).cancel(taskId)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val task = AppDatabase.getDatabase(context).taskDao().getTaskSync(taskId)
                if (task != null && !task.isDone) {
                    AlarmScheduler.snoozeTaskReminder(context, taskId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

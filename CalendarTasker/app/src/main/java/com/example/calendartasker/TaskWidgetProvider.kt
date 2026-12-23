package com.example.calendartasker

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TaskWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val tasks = loadTodayTasks(appContext)
                withContext(Dispatchers.Main) {
                    appWidgetIds.forEach { widgetId ->
                        renderWidget(appContext, appWidgetManager, widgetId, tasks)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH) {
            updateAllWidgets(context)
        } else {
            super.onReceive(context, intent)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.example.calendartasker.action.REFRESH_WIDGET"
        private const val REQUEST_OPEN = 101
        private const val REQUEST_ADD = 102
        private const val REQUEST_REFRESH = 103
        private const val MAX_TASKS = 6

        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val widgetIds = manager.getAppWidgetIds(
                ComponentName(appContext, TaskWidgetProvider::class.java)
            )
            if (widgetIds.isEmpty()) return

            CoroutineScope(Dispatchers.IO).launch {
                val tasks = loadTodayTasks(appContext)
                withContext(Dispatchers.Main) {
                    widgetIds.forEach { widgetId ->
                        renderWidget(appContext, manager, widgetId, tasks)
                    }
                }
            }
        }

        private suspend fun loadTodayTasks(context: Context): List<Task> {
            return try {
                AppDatabase.getDatabase(context).taskDao().getTasksByDateSync(todayString())
            } catch (_: Exception) {
                emptyList()
            }
        }

        private fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
            tasks: List<Task>
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_tasks)
            views.setTextViewText(R.id.widgetTitle, "Задачи на ${formatDateFull(todayString())}")
            views.removeAllViews(R.id.widgetTasksContainer)

            if (tasks.isEmpty()) {
                val emptyRow = RemoteViews(context.packageName, R.layout.widget_task_row)
                emptyRow.setViewVisibility(R.id.widgetPriorityBar, View.GONE)
                emptyRow.setViewVisibility(R.id.widgetTaskTime, View.GONE)
                emptyRow.setTextViewText(R.id.widgetTaskTitle, "На сегодня задач нет")
                views.addView(R.id.widgetTasksContainer, emptyRow)
                views.setViewVisibility(R.id.widgetMoreText, View.GONE)
            } else {
                tasks.take(MAX_TASKS).forEach { task ->
                    val row = RemoteViews(context.packageName, R.layout.widget_task_row)
                    val barColor = ContextCompat.getColor(context, priorityColorRes(task.priority))
                    row.setInt(R.id.widgetPriorityBar, "setBackgroundColor", barColor)

                    val prefix = if (task.isDone) "✓ " else ""
                    row.setTextViewText(R.id.widgetTaskTitle, prefix + task.title)
                    val titleColor = if (task.isDone) {
                        ContextCompat.getColor(context, R.color.cal_text_secondary)
                    } else {
                        ContextCompat.getColor(context, R.color.cal_text_primary)
                    }
                    row.setTextColor(R.id.widgetTaskTitle, titleColor)
                    row.setTextViewText(R.id.widgetTaskTime, task.timeRangeLabel())
                    views.addView(R.id.widgetTasksContainer, row)
                }

                if (tasks.size > MAX_TASKS) {
                    views.setViewVisibility(R.id.widgetMoreText, View.VISIBLE)
                    views.setTextViewText(R.id.widgetMoreText, "И ещё ${tasks.size - MAX_TASKS}...")
                } else {
                    views.setViewVisibility(R.id.widgetMoreText, View.GONE)
                }
            }

            val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            views.setOnClickPendingIntent(
                R.id.widgetRoot,
                PendingIntent.getActivity(context, REQUEST_OPEN, openAppIntent, piFlags)
            )

            val addIntent = Intent(context, AddTaskActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(AddTaskActivity.EXTRA_DATE, todayString())
            }
            views.setOnClickPendingIntent(
                R.id.widgetBtnAdd,
                PendingIntent.getActivity(context, REQUEST_ADD, addIntent, piFlags)
            )

            val refreshIntent = Intent(context, TaskWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            views.setOnClickPendingIntent(
                R.id.widgetBtnRefresh,
                PendingIntent.getBroadcast(context, REQUEST_REFRESH, refreshIntent, piFlags)
            )

            manager.updateAppWidget(widgetId, views)
        }
    }
}

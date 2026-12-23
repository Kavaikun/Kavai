package com.example.calendartasker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object NotificationHelper {

    const val CHANNEL_REMINDER = "task_reminders_channel"
    const val CHANNEL_ALARM = "task_alarm_channel"

    private const val DONE_REQUEST_OFFSET = 200_000
    private const val SNOOZE_REQUEST_OFFSET = 300_000

    fun createNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDER,
            "Напоминания о задачах",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Всплывающие уведомления о запланированных задачах из календаря"
            enableVibration(true)
            enableLights(true)
        }
        manager.createNotificationChannel(reminderChannel)

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val alarmChannel = NotificationChannel(
            CHANNEL_ALARM,
            "Будильник",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Напоминания со звуком будильника"
            enableVibration(true)
            enableLights(true)
            setSound(
                alarmSound,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }
        manager.createNotificationChannel(alarmChannel)
    }

    fun showTaskNotification(context: Context, task: Task) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        createNotificationChannel(context)

        val channelId = if (task.alarmStyle) CHANNEL_ALARM else CHANNEL_REMINDER
        val timeText = "${task.timeRangeLabel()} · ${formatDateFull(task.date)}"
        val bigText = if (task.description.isBlank()) timeText else "$timeText\n${task.description}"

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_DATE, task.date)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            task.id,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val actionIntent = Intent(context, TaskAlarmReceiver::class.java).apply {
            putExtra(AlarmScheduler.EXTRA_TASK_ID, task.id)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val donePendingIntent = PendingIntent.getBroadcast(
            context,
            task.id + DONE_REQUEST_OFFSET,
            Intent(actionIntent).setAction(AlarmScheduler.ACTION_DONE),
            flags
        )
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            task.id + SNOOZE_REQUEST_OFFSET,
            Intent(actionIntent).setAction(AlarmScheduler.ACTION_SNOOZE),
            flags
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(task.title)
            .setContentText(timeText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(
                if (task.alarmStyle) NotificationCompat.CATEGORY_ALARM
                else NotificationCompat.CATEGORY_EVENT
            )
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, "Выполнено", donePendingIntent)
            .addAction(0, "Через 10 минут", snoozePendingIntent)

        if (task.alarmStyle && canUseFullScreenIntent(context)) {
            builder.setFullScreenIntent(contentPendingIntent, true)
        }

        try {
            NotificationManagerCompat.from(context).notify(task.id, builder.build())
        } catch (_: SecurityException) {
        }
    }

    private fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return manager.canUseFullScreenIntent()
    }
}

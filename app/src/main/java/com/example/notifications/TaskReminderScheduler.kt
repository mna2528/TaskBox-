package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.TaskEntity

object TaskReminderScheduler {
  const val CHANNEL_ID = "taskbox_reminders"
  const val EXTRA_TASK_ID = "extra_task_id"
  const val EXTRA_TASK_NAME = "extra_task_name"
  const val EXTRA_TASK_SUBTITLE = "extra_task_subtitle"

  fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel =
          NotificationChannel(
              CHANNEL_ID,
              "Task Reminders",
              NotificationManager.IMPORTANCE_HIGH,
            )
            .apply { description = "Local reminders for scheduled tasks in TaskBox" }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun scheduleReminder(context: Context, task: TaskEntity) {
    ensureNotificationChannel(context)
    val triggerAt = task.reminderTimeMillis
    if (!task.reminderEnabled || task.isCompleted || triggerAt == null || triggerAt <= System.currentTimeMillis()) {
      cancelReminder(context, task.id)
      return
    }

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val pendingIntent = buildAlarmPendingIntent(context, task)
    val canScheduleExact =
      Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    if (canScheduleExact) {
      alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    } else {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }
  }

  fun cancelReminder(context: Context, taskId: Long) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, TaskReminderReceiver::class.java)
    val pendingIntent =
      PendingIntent.getBroadcast(
        context,
        taskId.toInt(),
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
      )
    if (pendingIntent != null) {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }

  fun cancelReminders(context: Context, taskIds: List<Long>) {
    taskIds.forEach { cancelReminder(context, it) }
  }

  fun showNotification(
    context: Context,
    taskId: Long,
    taskName: String,
    subtitle: String,
  ) {
    ensureNotificationChannel(context)
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) {
      return
    }

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val contentPendingIntent =
      PendingIntent.getActivity(
        context,
        taskId.toInt(),
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(taskName)
        .setContentText(subtitle.ifBlank { "Task reminder from TaskBox" })
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentPendingIntent)
        .build()

    NotificationManagerCompat.from(context).notify(taskId.toInt(), notification)
  }

  private fun buildAlarmPendingIntent(context: Context, task: TaskEntity): PendingIntent {
    val subtitle =
      buildString {
        if (task.status.name != "NONE") {
          append(task.status.label)
          if (task.statusDescription.isNotBlank()) append(": ${task.statusDescription}")
        } else if (task.description.isNotBlank()) {
          append(task.description)
        } else {
          append("Scheduled task reminder")
        }
      }
    val intent =
      Intent(context, TaskReminderReceiver::class.java).apply {
        putExtra(EXTRA_TASK_ID, task.id)
        putExtra(EXTRA_TASK_NAME, task.name)
        putExtra(EXTRA_TASK_SUBTITLE, subtitle)
      }
    return PendingIntent.getBroadcast(
      context,
      task.id.toInt(),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}

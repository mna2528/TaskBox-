package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TaskReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val taskId = intent.getLongExtra(TaskReminderScheduler.EXTRA_TASK_ID, -1L)
    val taskName = intent.getStringExtra(TaskReminderScheduler.EXTRA_TASK_NAME) ?: return
    val subtitle = intent.getStringExtra(TaskReminderScheduler.EXTRA_TASK_SUBTITLE).orEmpty()
    if (taskId != -1L) {
      TaskReminderScheduler.showNotification(
        context = context,
        taskId = taskId,
        taskName = taskName,
        subtitle = subtitle,
      )
    }
  }
}

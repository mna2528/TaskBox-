package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.TaskBoxDatabase
import com.example.data.TaskBoxRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val repo = TaskBoxRepository(TaskBoxDatabase.getDatabase(context).taskBoxDao())
        val activeReminders = repo.getActiveReminderTasks()
        activeReminders.forEach { task ->
          TaskReminderScheduler.scheduleReminder(context, task)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}

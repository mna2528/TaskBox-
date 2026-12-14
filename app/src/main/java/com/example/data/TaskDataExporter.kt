package com.example.data

import com.example.ui.theme.TaskColorPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object TaskDataExporter {

  fun buildJsonBackup(
    categories: List<CategoryEntity>,
    subCategories: List<SubCategoryEntity>,
    tasks: List<TaskEntity>,
  ): String {
    val catMap = categories.associateBy { it.id }
    val subMap = subCategories.associateBy { it.id }

    val sb = StringBuilder()
    sb.appendLine("{")
    sb.appendLine("  \"app\": \"TaskBox\",")
    sb.appendLine("  \"exportedAt\": ${jsonString(formatIsoLocal(System.currentTimeMillis()))},")
    sb.appendLine("  \"categoryCount\": ${categories.size},")
    sb.appendLine("  \"subCategoryCount\": ${subCategories.size},")
    sb.appendLine("  \"taskCount\": ${tasks.size},")

    sb.appendLine("  \"categories\": [")
    categories.forEachIndexed { idx, cat ->
      val comma = if (idx < categories.lastIndex) "," else ""
      sb.appendLine("    {")
      sb.appendLine("      \"id\": ${cat.id},")
      sb.appendLine("      \"name\": ${jsonString(cat.name)},")
      sb.appendLine("      \"color\": ${jsonString(TaskColorPalette.getSwatch(cat.colorIndex).name)},")
      sb.appendLine("      \"iconKey\": ${jsonString(cat.iconKey)},")
      sb.appendLine("      \"createdAt\": ${jsonString(formatIsoLocal(cat.createdAt))}")
      sb.appendLine("    }$comma")
    }
    sb.appendLine("  ],")

    sb.appendLine("  \"subCategories\": [")
    subCategories.forEachIndexed { idx, sub ->
      val comma = if (idx < subCategories.lastIndex) "," else ""
      sb.appendLine("    {")
      sb.appendLine("      \"id\": ${sub.id},")
      sb.appendLine("      \"categoryId\": ${sub.categoryId},")
      sb.appendLine("      \"categoryName\": ${jsonString(catMap[sub.categoryId]?.name.orEmpty())},")
      sb.appendLine("      \"name\": ${jsonString(sub.name)},")
      sb.appendLine("      \"createdAt\": ${jsonString(formatIsoLocal(sub.createdAt))}")
      sb.appendLine("    }$comma")
    }
    sb.appendLine("  ],")

    sb.appendLine("  \"tasks\": [")
    tasks.forEachIndexed { idx, task ->
      val comma = if (idx < tasks.lastIndex) "," else ""
      val subName = task.subCategoryId?.let { subMap[it]?.name }
      val dueDateIso = task.dueDate?.let { formatIsoUtcDate(it) }
      val reminderIso = task.reminderTimeMillis?.let { formatIsoLocal(it) }
      sb.appendLine("    {")
      sb.appendLine("      \"id\": ${task.id},")
      sb.appendLine("      \"name\": ${jsonString(task.name)},")
      sb.appendLine("      \"completed\": ${task.isCompleted},")
      sb.appendLine("      \"categoryId\": ${task.categoryId},")
      sb.appendLine("      \"categoryName\": ${jsonString(catMap[task.categoryId]?.name.orEmpty())},")
      sb.appendLine("      \"subCategoryId\": ${task.subCategoryId?.toString() ?: "null"},")
      sb.appendLine("      \"subCategoryName\": ${subName?.let(::jsonString) ?: "null"},")
      sb.appendLine("      \"description\": ${jsonString(task.description)},")
      sb.appendLine("      \"enteredAt\": ${jsonString(formatIsoLocal(task.enteredAt))},")
      sb.appendLine("      \"dueDate\": ${dueDateIso?.let(::jsonString) ?: "null"},")
      sb.appendLine("      \"status\": ${jsonString(task.status.label)},")
      sb.appendLine("      \"statusDescription\": ${jsonString(task.statusDescription)},")
      sb.appendLine("      \"color\": ${jsonString(TaskColorPalette.getSwatch(task.colorIndex).name)},")
      sb.appendLine("      \"reminderEnabled\": ${task.reminderEnabled},")
      sb.appendLine("      \"reminderTime\": ${reminderIso?.let(::jsonString) ?: "null"},")
      sb.appendLine("      \"recurrence\": ${jsonString(task.recurrence.label)}")
      sb.appendLine("    }$comma")
    }
    sb.appendLine("  ]")
    sb.append("}")
    return sb.toString()
  }

  fun buildCsvExport(
    categories: List<CategoryEntity>,
    subCategories: List<SubCategoryEntity>,
    tasks: List<TaskEntity>,
  ): String {
    val catMap = categories.associateBy { it.id }
    val subMap = subCategories.associateBy { it.id }

    val sb = StringBuilder()
    sb.appendLine(
      "Task Name,Category,Sub-category,Completed,Status,Status Reason,Color,Entered Date,Due Date,Reminder Enabled,Reminder Time,Recurrence,Description"
    )
    tasks.forEach { task ->
      val fields =
        listOf(
          task.name,
          catMap[task.categoryId]?.name.orEmpty(),
          task.subCategoryId?.let { subMap[it]?.name }.orEmpty(),
          if (task.isCompleted) "Yes" else "No",
          task.status.label,
          task.statusDescription,
          TaskColorPalette.getSwatch(task.colorIndex).name,
          formatIsoLocal(task.enteredAt),
          task.dueDate?.let { formatIsoUtcDate(it) }.orEmpty(),
          if (task.reminderEnabled) "Yes" else "No",
          task.reminderTimeMillis?.let { formatIsoLocal(it) }.orEmpty(),
          task.recurrence.label,
          task.description,
        )
      sb.appendLine(fields.joinToString(",") { escapeCsv(it) })
    }
    return sb.toString()
  }

  fun buildPlainTextSummary(
    categories: List<CategoryEntity>,
    subCategories: List<SubCategoryEntity>,
    tasks: List<TaskEntity>,
  ): String {
    val subMap = subCategories.associateBy { it.id }
    val sb = StringBuilder()
    sb.appendLine(
      "TaskBox Summary (${tasks.count { !it.isCompleted }} pending, ${tasks.count { it.isCompleted }} done)"
    )
    sb.appendLine()
    categories.forEach { cat ->
      val catTasks = tasks.filter { it.categoryId == cat.id }
      sb.appendLine("== ${cat.name} (${catTasks.size} tasks) ==")
      if (catTasks.isEmpty()) {
        sb.appendLine("  (empty)")
      } else {
        catTasks.forEach { task ->
          val check = if (task.isCompleted) "[x]" else "[ ]"
          val subName = task.subCategoryId?.let { subMap[it]?.name }
          val prefix = if (subName != null) "[$subName] " else ""
          val statusPart = if (task.status != TaskStatus.NONE) " — ${task.status.label}" else ""
          sb.appendLine("  $check $prefix${task.name}$statusPart")
        }
      }
      sb.appendLine()
    }
    return sb.toString().trim()
  }

  private fun jsonString(value: String): String {
    val sb = StringBuilder("\"")
    value.forEach { ch ->
      when (ch) {
        '\\' -> sb.append("\\\\")
        '"' -> sb.append("\\\"")
        '\n' -> sb.append("\\n")
        '\r' -> sb.append("\\r")
        '\t' -> sb.append("\\t")
        else -> {
          if (ch.code < 0x20) {
            sb.append(String.format(Locale.US, "\\u%04x", ch.code))
          } else {
            sb.append(ch)
          }
        }
      }
    }
    sb.append('"')
    return sb.toString()
  }

  private fun escapeCsv(value: String): String {
    val needsQuotes =
      value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
    val escaped = value.replace("\"", "\"\"")
    return if (needsQuotes) "\"$escaped\"" else escaped
  }

  private fun formatIsoLocal(epochMillis: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
    return fmt.format(Date(epochMillis))
  }

  private fun formatIsoUtcDate(utcMillis: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    fmt.timeZone = TimeZone.getTimeZone("UTC")
    return fmt.format(Date(utcMillis))
  }
}

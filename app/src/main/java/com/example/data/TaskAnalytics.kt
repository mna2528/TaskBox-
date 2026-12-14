package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class AnalyticsTimelineFilter(val label: String) {
  ALL_TIME("All Time"),
  LAST_7_DAYS("7 Days"),
  LAST_30_DAYS("30 Days"),
  THIS_MONTH("This Month"),
}

data class TimelineBucket(
  val label: String,
  val pendingCount: Int,
  val completedCount: Int,
) {
  val total: Int get() = pendingCount + completedCount
}

data class DueHorizonStats(
  val overdueCount: Int = 0,
  val dueTodayCount: Int = 0,
  val dueNext7DaysCount: Int = 0,
  val dueLaterCount: Int = 0,
  val noDueDateCount: Int = 0,
)

data class StatusAnalyticsItem(
  val status: TaskStatus,
  val totalCount: Int,
  val pendingCount: Int,
  val completedCount: Int,
  val percentage: Float,
)

data class CategoryAnalyticsItem(
  val category: CategoryEntity,
  val totalCount: Int,
  val pendingCount: Int,
  val completedCount: Int,
  val waitingOrBlockedCount: Int,
  val overdueCount: Int,
  val directTaskCount: Int,
  val subCategoryTaskCount: Int,
  val subCategoryCount: Int,
  val completionRate: Float,
)

data class SubCategoryAnalyticsItem(
  val subCategory: SubCategoryEntity,
  val categoryName: String,
  val categoryColorIndex: Int,
  val totalCount: Int,
  val pendingCount: Int,
  val completedCount: Int,
  val waitingOrBlockedCount: Int,
  val overdueCount: Int,
  val completionRate: Float,
)

data class ColorAnalyticsItem(
  val colorIndex: Int,
  val totalCount: Int,
  val pendingCount: Int,
  val completedCount: Int,
)

data class TaskAnalyticsUiState(
  val filter: AnalyticsTimelineFilter = AnalyticsTimelineFilter.ALL_TIME,
  val totalTasks: Int = 0,
  val pendingTasks: Int = 0,
  val completedTasks: Int = 0,
  val completionRate: Float = 0f,
  val recurringTasksCount: Int = 0,
  val reminderTasksCount: Int = 0,
  val tasksWithNotesCount: Int = 0,
  val dueHorizon: DueHorizonStats = DueHorizonStats(),
  val activityTimeline: List<TimelineBucket> = emptyList(),
  val statusBreakdown: List<StatusAnalyticsItem> = emptyList(),
  val categoryBreakdown: List<CategoryAnalyticsItem> = emptyList(),
  val subCategoryBreakdown: List<SubCategoryAnalyticsItem> = emptyList(),
  val colorBreakdown: List<ColorAnalyticsItem> = emptyList(),
)

object TaskAnalyticsCalculator {

  fun compute(
    categories: List<CategoryEntity>,
    subCategories: List<SubCategoryEntity>,
    allTasks: List<TaskEntity>,
    filter: AnalyticsTimelineFilter,
    nowMillis: Long = System.currentTimeMillis(),
  ): TaskAnalyticsUiState {
    val todayUtc = todayUtcMidnight(nowMillis)
    val cutoffLocalMillis = filterCutoffMillis(filter, nowMillis)

    val filteredTasks =
      if (cutoffLocalMillis == null) allTasks
      else allTasks.filter { it.enteredAt >= cutoffLocalMillis }

    val total = filteredTasks.size
    val completed = filteredTasks.count { it.isCompleted }
    val pending = total - completed
    val completionRate = if (total > 0) completed.toFloat() / total.toFloat() else 0f

    val oneDayMs = 24L * 60L * 60L * 1000L
    val sevenDaysEndUtc = todayUtc + 7L * oneDayMs

    var overdue = 0
    var dueToday = 0
    var dueNext7 = 0
    var dueLater = 0
    var noDue = 0

    filteredTasks.forEach { task ->
      val due = task.dueDate
      when {
        due == null -> noDue++
        !task.isCompleted && due < todayUtc -> overdue++
        due == todayUtc -> dueToday++
        due in (todayUtc + 1)..sevenDaysEndUtc -> dueNext7++
        else -> dueLater++
      }
    }

    val dueHorizon =
      DueHorizonStats(
        overdueCount = overdue,
        dueTodayCount = dueToday,
        dueNext7DaysCount = dueNext7,
        dueLaterCount = dueLater,
        noDueDateCount = noDue,
      )

    val timelineBuckets = buildActivityTimeline(filteredTasks, filter, nowMillis)

    val statusBreakdown =
      TaskStatus.entries.map { status ->
        val matching = filteredTasks.filter { it.status == status }
        val statusCompleted = matching.count { it.isCompleted }
        val statusPending = matching.size - statusCompleted
        StatusAnalyticsItem(
          status = status,
          totalCount = matching.size,
          pendingCount = statusPending,
          completedCount = statusCompleted,
          percentage = if (total > 0) matching.size.toFloat() / total.toFloat() else 0f,
        )
      }

    val catMap = categories.associateBy { it.id }

    val categoryBreakdown =
      categories.map { category ->
        val catTasks = filteredTasks.filter { it.categoryId == category.id }
        val catSubs = subCategories.filter { it.categoryId == category.id }
        val catCompleted = catTasks.count { it.isCompleted }
        val catPending = catTasks.size - catCompleted
        val catWaiting = catTasks.count { !it.isCompleted && it.status != TaskStatus.NONE }
        val catOverdue =
          catTasks.count { !it.isCompleted && it.dueDate != null && it.dueDate < todayUtc }
        val directCount = catTasks.count { it.subCategoryId == null }
        val subCount = catTasks.size - directCount
        CategoryAnalyticsItem(
          category = category,
          totalCount = catTasks.size,
          pendingCount = catPending,
          completedCount = catCompleted,
          waitingOrBlockedCount = catWaiting,
          overdueCount = catOverdue,
          directTaskCount = directCount,
          subCategoryTaskCount = subCount,
          subCategoryCount = catSubs.size,
          completionRate =
            if (catTasks.isNotEmpty()) catCompleted.toFloat() / catTasks.size.toFloat() else 0f,
        )
      }

    val subCategoryBreakdown =
      subCategories.mapNotNull { sub ->
        val parent = catMap[sub.categoryId] ?: return@mapNotNull null
        val subTasks = filteredTasks.filter { it.subCategoryId == sub.id }
        val subCompleted = subTasks.count { it.isCompleted }
        val subPending = subTasks.size - subCompleted
        val subWaiting = subTasks.count { !it.isCompleted && it.status != TaskStatus.NONE }
        val subOverdue =
          subTasks.count { !it.isCompleted && it.dueDate != null && it.dueDate < todayUtc }
        SubCategoryAnalyticsItem(
          subCategory = sub,
          categoryName = parent.name,
          categoryColorIndex = parent.colorIndex,
          totalCount = subTasks.size,
          pendingCount = subPending,
          completedCount = subCompleted,
          waitingOrBlockedCount = subWaiting,
          overdueCount = subOverdue,
          completionRate =
            if (subTasks.isNotEmpty()) subCompleted.toFloat() / subTasks.size.toFloat() else 0f,
        )
      }

    val colorBreakdown =
      (0..7)
        .mapNotNull { idx ->
          val colorTasks = filteredTasks.filter { it.colorIndex == idx }
          if (colorTasks.isEmpty()) null
          else {
            val done = colorTasks.count { it.isCompleted }
            ColorAnalyticsItem(
              colorIndex = idx,
              totalCount = colorTasks.size,
              pendingCount = colorTasks.size - done,
              completedCount = done,
            )
          }
        }
        .sortedByDescending { it.totalCount }

    return TaskAnalyticsUiState(
      filter = filter,
      totalTasks = total,
      pendingTasks = pending,
      completedTasks = completed,
      completionRate = completionRate,
      recurringTasksCount = filteredTasks.count { it.recurrence != RecurrenceInterval.NONE },
      reminderTasksCount = filteredTasks.count { it.reminderEnabled && !it.isCompleted },
      tasksWithNotesCount = filteredTasks.count { it.description.isNotBlank() },
      dueHorizon = dueHorizon,
      activityTimeline = timelineBuckets,
      statusBreakdown = statusBreakdown,
      categoryBreakdown = categoryBreakdown,
      subCategoryBreakdown = subCategoryBreakdown,
      colorBreakdown = colorBreakdown,
    )
  }

  private fun filterCutoffMillis(filter: AnalyticsTimelineFilter, nowMillis: Long): Long? {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    return when (filter) {
      AnalyticsTimelineFilter.ALL_TIME -> null
      AnalyticsTimelineFilter.LAST_7_DAYS -> {
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_YEAR, -6)
        cal.timeInMillis
      }
      AnalyticsTimelineFilter.LAST_30_DAYS -> {
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_YEAR, -29)
        cal.timeInMillis
      }
      AnalyticsTimelineFilter.THIS_MONTH -> {
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.timeInMillis
      }
    }
  }

  private fun buildActivityTimeline(
    tasks: List<TaskEntity>,
    filter: AnalyticsTimelineFilter,
    nowMillis: Long,
  ): List<TimelineBucket> {
    val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
    val dateFmt = SimpleDateFormat("M/d", Locale.getDefault())
    val monthFmt = SimpleDateFormat("MMM", Locale.getDefault())

    return when (filter) {
      AnalyticsTimelineFilter.LAST_7_DAYS -> {
        (6 downTo 0).map { offset ->
          val startCal = startOfDayOffset(nowMillis, -offset)
          val endCal = startOfDayOffset(nowMillis, -offset + 1)
          val bucketTasks =
            tasks.filter { it.enteredAt >= startCal.timeInMillis && it.enteredAt < endCal.timeInMillis }
          val done = bucketTasks.count { it.isCompleted }
          TimelineBucket(
            label = dayFmt.format(Date(startCal.timeInMillis)),
            pendingCount = bucketTasks.size - done,
            completedCount = done,
          )
        }
      }
      AnalyticsTimelineFilter.LAST_30_DAYS,
      AnalyticsTimelineFilter.THIS_MONTH -> {
        // 5 buckets of 6 days covering the last 30 days
        (4 downTo 0).map { chunk ->
          val startOffset = -(chunk * 6 + 5)
          val endOffset = -(chunk * 6) + 1
          val startCal = startOfDayOffset(nowMillis, startOffset)
          val endCal = startOfDayOffset(nowMillis, endOffset)
          val bucketTasks =
            tasks.filter { it.enteredAt >= startCal.timeInMillis && it.enteredAt < endCal.timeInMillis }
          val done = bucketTasks.count { it.isCompleted }
          TimelineBucket(
            label = dateFmt.format(Date(startCal.timeInMillis)),
            pendingCount = bucketTasks.size - done,
            completedCount = done,
          )
        }
      }
      AnalyticsTimelineFilter.ALL_TIME -> {
        // Last 6 months
        (5 downTo 0).map { monthsBack ->
          val startCal =
            Calendar.getInstance().apply {
              timeInMillis = nowMillis
              set(Calendar.DAY_OF_MONTH, 1)
              set(Calendar.HOUR_OF_DAY, 0)
              set(Calendar.MINUTE, 0)
              set(Calendar.SECOND, 0)
              set(Calendar.MILLISECOND, 0)
              add(Calendar.MONTH, -monthsBack)
            }
          val endCal =
            Calendar.getInstance().apply {
              timeInMillis = startCal.timeInMillis
              add(Calendar.MONTH, 1)
            }
          val bucketTasks =
            tasks.filter { it.enteredAt >= startCal.timeInMillis && it.enteredAt < endCal.timeInMillis }
          val done = bucketTasks.count { it.isCompleted }
          TimelineBucket(
            label = monthFmt.format(Date(startCal.timeInMillis)),
            pendingCount = bucketTasks.size - done,
            completedCount = done,
          )
        }
      }
    }
  }

  private fun startOfDayOffset(nowMillis: Long, dayOffset: Int): Calendar {
    return Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      add(Calendar.DAY_OF_YEAR, dayOffset)
    }
  }

  private fun todayUtcMidnight(nowMillis: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = nowMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      set(Calendar.YEAR, local.get(Calendar.YEAR))
      set(Calendar.MONTH, local.get(Calendar.MONTH))
      set(Calendar.DAY_OF_MONTH, local.get(Calendar.DAY_OF_MONTH))
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }
}

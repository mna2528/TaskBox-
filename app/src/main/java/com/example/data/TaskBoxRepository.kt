package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class TaskWithContext(
  val task: TaskEntity,
  val categoryName: String,
  val categoryColorIndex: Int,
  val subCategoryName: String?,
)

data class CategorySummary(
  val category: CategoryEntity,
  val subCategoryCount: Int,
  val totalTasks: Int,
  val pendingTasks: Int,
  val completedTasks: Int,
  val waitingTasks: Int,
)

data class SubCategorySection(
  val subCategory: SubCategoryEntity,
  val tasks: List<TaskEntity>,
)

data class CategoryDetailData(
  val category: CategoryEntity,
  val directTasks: List<TaskEntity>,
  val subCategories: List<SubCategorySection>,
)

sealed class TaskCompletionResult {
  data class Toggled(val isCompleted: Boolean) : TaskCompletionResult()
  data class RecurringAdvanced(val updatedTask: TaskEntity) : TaskCompletionResult()
}

class TaskBoxRepository(private val dao: TaskBoxDao) {

  val categoriesFlow: Flow<List<CategoryEntity>> = dao.observeCategories()
  val subCategoriesFlow: Flow<List<SubCategoryEntity>> = dao.observeAllSubCategories()
  val tasksFlow: Flow<List<TaskEntity>> = dao.observeAllTasks()

  val categorySummaries: Flow<List<CategorySummary>> =
    combine(categoriesFlow, subCategoriesFlow, tasksFlow) { categories, subCategories, tasks ->
      categories.map { category ->
        val catTasks = tasks.filter { it.categoryId == category.id }
        val catSubs = subCategories.filter { it.categoryId == category.id }
        CategorySummary(
          category = category,
          subCategoryCount = catSubs.size,
          totalTasks = catTasks.size,
          pendingTasks = catTasks.count { !it.isCompleted },
          completedTasks = catTasks.count { it.isCompleted },
          waitingTasks =
            catTasks.count { !it.isCompleted && it.status != TaskStatus.NONE },
        )
      }
    }

  val tasksWithContext: Flow<List<TaskWithContext>> =
    combine(categoriesFlow, subCategoriesFlow, tasksFlow) { categories, subCategories, tasks ->
      val catMap = categories.associateBy { it.id }
      val subMap = subCategories.associateBy { it.id }
      tasks.mapNotNull { task ->
        val cat = catMap[task.categoryId] ?: return@mapNotNull null
        val sub = task.subCategoryId?.let { subMap[it] }
        TaskWithContext(
          task = task,
          categoryName = cat.name,
          categoryColorIndex = cat.colorIndex,
          subCategoryName = sub?.name,
        )
      }
    }

  fun observeSubCategoriesForCategory(categoryId: Long): Flow<List<SubCategoryEntity>> =
    dao.observeSubCategoriesForCategory(categoryId)

  fun observeCategoryDetail(categoryId: Long): Flow<CategoryDetailData?> {
    return combine(
      categoriesFlow,
      dao.observeSubCategoriesForCategory(categoryId),
      dao.observeTasksForCategory(categoryId),
    ) { categories, subCategories, tasks ->
      val category = categories.firstOrNull { it.id == categoryId } ?: return@combine null
      val directTasks = tasks.filter { it.subCategoryId == null }
      val sections =
        subCategories.map { sub ->
          SubCategorySection(
            subCategory = sub,
            tasks = tasks.filter { it.subCategoryId == sub.id },
          )
        }
      CategoryDetailData(
        category = category,
        directTasks = directTasks,
        subCategories = sections,
      )
    }
  }

  suspend fun getTaskById(taskId: Long): TaskEntity? = dao.getTaskById(taskId)

  suspend fun getActiveReminderTasks(): List<TaskEntity> = dao.getActiveReminderTasks()

  suspend fun addCategory(name: String, colorIndex: Int, iconKey: String): Long {
    return dao.insertCategory(
      CategoryEntity(
        name = name.trim(),
        colorIndex = colorIndex,
        iconKey = iconKey,
      )
    )
  }

  suspend fun updateCategory(category: CategoryEntity) {
    dao.updateCategory(category.copy(name = category.name.trim()))
  }

  suspend fun deleteCategory(categoryId: Long): List<Long> {
    val taskIds = dao.getTaskIdsForCategory(categoryId)
    dao.deleteCategoryById(categoryId)
    return taskIds
  }

  suspend fun addSubCategory(categoryId: Long, name: String): Long {
    return dao.insertSubCategory(
      SubCategoryEntity(categoryId = categoryId, name = name.trim())
    )
  }

  suspend fun updateSubCategory(subCategory: SubCategoryEntity) {
    dao.updateSubCategory(subCategory.copy(name = subCategory.name.trim()))
  }

  suspend fun deleteSubCategory(subCategoryId: Long): List<Long> {
    val taskIds = dao.getTaskIdsForSubCategory(subCategoryId)
    dao.deleteSubCategoryById(subCategoryId)
    return taskIds
  }

  suspend fun addTask(
    categoryId: Long,
    subCategoryId: Long?,
    name: String,
    isCompleted: Boolean = false,
    description: String = "",
    dueDate: Long? = null,
    status: TaskStatus = TaskStatus.NONE,
    statusDescription: String = "",
    colorIndex: Int = 0,
    reminderEnabled: Boolean = false,
    reminderTimeMillis: Long? = null,
    recurrence: RecurrenceInterval = RecurrenceInterval.NONE,
  ): TaskEntity {
    val entity =
      TaskEntity(
        categoryId = categoryId,
        subCategoryId = subCategoryId,
        name = name.trim(),
        isCompleted = isCompleted,
        description = description.trim(),
        enteredAt = System.currentTimeMillis(),
        dueDate = dueDate,
        status = status,
        statusDescription = statusDescription.trim(),
        colorIndex = colorIndex,
        reminderEnabled = reminderEnabled,
        reminderTimeMillis = if (reminderEnabled) reminderTimeMillis else null,
        recurrence = recurrence,
      )
    val id = dao.insertTask(entity)
    return entity.copy(id = id)
  }

  suspend fun updateTask(task: TaskEntity): TaskEntity {
    val cleaned =
      task.copy(
        name = task.name.trim(),
        description = task.description.trim(),
        statusDescription = task.statusDescription.trim(),
        reminderTimeMillis = if (task.reminderEnabled) task.reminderTimeMillis else null,
      )
    dao.updateTask(cleaned)
    return cleaned
  }

  suspend fun toggleTaskCompleted(taskId: Long, isCompleted: Boolean): TaskCompletionResult {
    val task = dao.getTaskById(taskId)
    if (task != null && isCompleted && task.recurrence != RecurrenceInterval.NONE) {
      val nextDue = computeNextUtcDate(task.dueDate, task.recurrence)
      val nextReminder =
        if (task.reminderEnabled && task.reminderTimeMillis != null) {
          computeNextReminderMillis(task.reminderTimeMillis, task.recurrence)
        } else {
          null
        }
      val advanced =
        task.copy(
          isCompleted = false,
          dueDate = nextDue,
          reminderTimeMillis = nextReminder,
        )
      dao.updateTask(advanced)
      return TaskCompletionResult.RecurringAdvanced(advanced)
    }

    dao.setTaskCompleted(taskId, isCompleted)
    return TaskCompletionResult.Toggled(isCompleted)
  }

  suspend fun deleteTask(taskId: Long) {
    dao.deleteTaskById(taskId)
  }

  companion object {
    fun todayUtcMidnightMillis(): Long {
      val local = Calendar.getInstance()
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

    fun computeNextUtcDate(
      currentUtcMillis: Long?,
      recurrence: RecurrenceInterval,
      todayUtcMillis: Long = todayUtcMidnightMillis(),
    ): Long {
      val start = maxOf(currentUtcMillis ?: todayUtcMillis, todayUtcMillis)
      val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = start }
      when (recurrence) {
        RecurrenceInterval.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
        RecurrenceInterval.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
        RecurrenceInterval.MONTHLY -> cal.add(Calendar.MONTH, 1)
        RecurrenceInterval.NONE -> {}
      }
      return cal.timeInMillis
    }

    fun computeNextReminderMillis(
      currentReminderMillis: Long,
      recurrence: RecurrenceInterval,
      nowMillis: Long = System.currentTimeMillis(),
    ): Long {
      val cal = Calendar.getInstance().apply { timeInMillis = currentReminderMillis }
      do {
        when (recurrence) {
          RecurrenceInterval.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
          RecurrenceInterval.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
          RecurrenceInterval.MONTHLY -> cal.add(Calendar.MONTH, 1)
          RecurrenceInterval.NONE -> break
        }
      } while (cal.timeInMillis <= nowMillis)
      return cal.timeInMillis
    }
  }
}

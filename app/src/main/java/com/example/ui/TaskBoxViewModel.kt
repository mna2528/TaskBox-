package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AnalyticsTimelineFilter
import com.example.data.CategoryDetailData
import com.example.data.CategoryEntity
import com.example.data.CategorySummary
import com.example.data.RecurrenceInterval
import com.example.data.SubCategoryEntity
import com.example.data.TaskAnalyticsCalculator
import com.example.data.TaskAnalyticsUiState
import com.example.data.TaskBoxDatabase
import com.example.data.TaskBoxRepository
import com.example.data.TaskCompletionResult
import com.example.data.TaskDataExporter
import com.example.data.TaskEntity
import com.example.data.TaskStatus
import com.example.data.TaskWithContext
import com.example.notifications.TaskReminderScheduler
import com.example.ui.components.formatDateShort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeStats(
  val pendingCount: Int = 0,
  val waitingForMeCount: Int = 0,
  val waitingForOthersCount: Int = 0,
  val unableCount: Int = 0,
  val completedCount: Int = 0,
)

class TaskBoxViewModel(application: Application) : AndroidViewModel(application) {

  private val repository: TaskBoxRepository =
    TaskBoxRepository(TaskBoxDatabase.getDatabase(application).taskBoxDao())

  val searchQuery = MutableStateFlow("")
  val selectedStatusFilter = MutableStateFlow<TaskStatus?>(null)
  val analyticsFilter = MutableStateFlow(AnalyticsTimelineFilter.ALL_TIME)

  private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

  private val allCategories =
    repository.categoriesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = emptyList(),
    )

  private val allSubCategories =
    repository.subCategoriesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = emptyList(),
    )

  private val allTasks =
    repository.tasksFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = emptyList(),
    )

  val categorySummaries: StateFlow<List<CategorySummary>> =
    repository.categorySummaries.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val homeStats: StateFlow<HomeStats> =
    repository.tasksFlow
      .map { tasks ->
        HomeStats(
          pendingCount = tasks.count { !it.isCompleted },
          waitingForMeCount =
            tasks.count { !it.isCompleted && it.status == TaskStatus.WAITING_FOR_ME },
          waitingForOthersCount =
            tasks.count { !it.isCompleted && it.status == TaskStatus.WAITING_FOR_SOMEONE_ELSE },
          unableCount =
            tasks.count { !it.isCompleted && it.status == TaskStatus.NOT_ABLE_TO_EXECUTE },
          completedCount = tasks.count { it.isCompleted },
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeStats(),
      )

  val analyticsState: StateFlow<TaskAnalyticsUiState> =
    combine(
        repository.categoriesFlow,
        repository.subCategoriesFlow,
        repository.tasksFlow,
        analyticsFilter,
      ) { categories, subCategories, tasks, filter ->
        TaskAnalyticsCalculator.compute(
          categories = categories,
          subCategories = subCategories,
          allTasks = tasks,
          filter = filter,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TaskAnalyticsUiState(),
      )

  val searchResults: StateFlow<List<TaskWithContext>> =
    combine(
        repository.tasksWithContext,
        searchQuery,
        selectedStatusFilter,
      ) { tasks, query, statusFilter ->
        val trimmed = query.trim().lowercase()
        val hasQuery = trimmed.isNotEmpty()
        if (!hasQuery && statusFilter == null) {
          emptyList()
        } else {
          tasks.filter { item ->
            val matchesStatus = statusFilter == null || item.task.status == statusFilter
            val matchesText =
              !hasQuery ||
                item.task.name.lowercase().contains(trimmed) ||
                item.task.status.label.lowercase().contains(trimmed) ||
                item.task.statusDescription.lowercase().contains(trimmed) ||
                item.categoryName.lowercase().contains(trimmed) ||
                (item.subCategoryName?.lowercase()?.contains(trimmed) == true)
            matchesStatus && matchesText
          }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  fun observeSubCategoriesForCategory(categoryId: Long): Flow<List<SubCategoryEntity>> =
    repository.observeSubCategoriesForCategory(categoryId)

  fun observeCategoryDetail(categoryId: Long): Flow<CategoryDetailData?> =
    repository.observeCategoryDetail(categoryId)

  fun setAnalyticsFilter(filter: AnalyticsTimelineFilter) {
    analyticsFilter.value = filter
  }

  fun updateSearchQuery(query: String) {
    searchQuery.value = query
  }

  fun toggleStatusFilter(status: TaskStatus) {
    selectedStatusFilter.value = if (selectedStatusFilter.value == status) null else status
  }

  fun clearSearchAndFilters() {
    searchQuery.value = ""
    selectedStatusFilter.value = null
  }

  fun addCategory(name: String, colorIndex: Int, iconKey: String) {
    if (name.isBlank()) return
    viewModelScope.launch { repository.addCategory(name, colorIndex, iconKey) }
  }

  fun updateCategory(category: CategoryEntity) {
    if (category.name.isBlank()) return
    viewModelScope.launch { repository.updateCategory(category) }
  }

  fun deleteCategory(categoryId: Long) {
    viewModelScope.launch {
      val removedTaskIds = repository.deleteCategory(categoryId)
      TaskReminderScheduler.cancelReminders(getApplication(), removedTaskIds)
    }
  }

  fun addSubCategory(categoryId: Long, name: String) {
    if (name.isBlank()) return
    viewModelScope.launch { repository.addSubCategory(categoryId, name) }
  }

  fun updateSubCategory(subCategory: SubCategoryEntity) {
    if (subCategory.name.isBlank()) return
    viewModelScope.launch { repository.updateSubCategory(subCategory) }
  }

  fun deleteSubCategory(subCategoryId: Long) {
    viewModelScope.launch {
      val removedTaskIds = repository.deleteSubCategory(subCategoryId)
      TaskReminderScheduler.cancelReminders(getApplication(), removedTaskIds)
    }
  }

  fun addTask(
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
  ) {
    if (name.isBlank()) return
    viewModelScope.launch {
      val created =
        repository.addTask(
          categoryId = categoryId,
          subCategoryId = subCategoryId,
          name = name,
          isCompleted = isCompleted,
          description = description,
          dueDate = dueDate,
          status = status,
          statusDescription = statusDescription,
          colorIndex = colorIndex,
          reminderEnabled = reminderEnabled,
          reminderTimeMillis = reminderTimeMillis,
          recurrence = recurrence,
        )
      TaskReminderScheduler.scheduleReminder(getApplication(), created)
    }
  }

  fun updateTask(task: TaskEntity) {
    if (task.name.isBlank()) return
    viewModelScope.launch {
      val updated = repository.updateTask(task)
      TaskReminderScheduler.scheduleReminder(getApplication(), updated)
    }
  }

  fun toggleTaskCompleted(taskId: Long, isCompleted: Boolean) {
    viewModelScope.launch {
      when (val result = repository.toggleTaskCompleted(taskId, isCompleted)) {
        is TaskCompletionResult.RecurringAdvanced -> {
          TaskReminderScheduler.scheduleReminder(getApplication(), result.updatedTask)
          val nextDateText =
            result.updatedTask.dueDate?.let { formatDateShort(it) } ?: "next cycle"
          _snackbarEvents.tryEmit(
            "\"${result.updatedTask.name}\" done! Next repeat: $nextDateText"
          )
        }
        is TaskCompletionResult.Toggled -> {
          if (result.isCompleted) {
            TaskReminderScheduler.cancelReminder(getApplication(), taskId)
          } else {
            repository.getTaskById(taskId)?.let {
              TaskReminderScheduler.scheduleReminder(getApplication(), it)
            }
          }
        }
      }
    }
  }

  fun deleteTask(taskId: Long) {
    viewModelScope.launch {
      TaskReminderScheduler.cancelReminder(getApplication(), taskId)
      repository.deleteTask(taskId)
    }
  }

  fun buildJsonExport(): String =
    TaskDataExporter.buildJsonBackup(allCategories.value, allSubCategories.value, allTasks.value)

  fun buildCsvExport(): String =
    TaskDataExporter.buildCsvExport(allCategories.value, allSubCategories.value, allTasks.value)

  fun buildPlainTextSummary(): String =
    TaskDataExporter.buildPlainTextSummary(
      allCategories.value,
      allSubCategories.value,
      allTasks.value,
    )

  fun emitMessage(message: String) {
    _snackbarEvents.tryEmit(message)
  }
}

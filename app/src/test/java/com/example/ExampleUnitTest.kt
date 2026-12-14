package com.example

import com.example.data.AnalyticsTimelineFilter
import com.example.data.CategoryEntity
import com.example.data.RecurrenceInterval
import com.example.data.SubCategoryEntity
import com.example.data.TaskAnalyticsCalculator
import com.example.data.TaskBoxDao
import com.example.data.TaskBoxRepository
import com.example.data.TaskCompletionResult
import com.example.data.TaskDataExporter
import com.example.data.TaskEntity
import com.example.data.TaskStatus
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  private class FakeTaskBoxDao : TaskBoxDao {
    private val categories = MutableStateFlow<List<CategoryEntity>>(emptyList())
    private val subCategories = MutableStateFlow<List<SubCategoryEntity>>(emptyList())
    private val tasks = MutableStateFlow<List<TaskEntity>>(emptyList())
    private var nextCatId = 1L
    private var nextSubId = 1L
    private var nextTaskId = 1L

    override fun observeCategories(): Flow<List<CategoryEntity>> = categories

    override fun observeAllSubCategories(): Flow<List<SubCategoryEntity>> = subCategories

    override fun observeSubCategoriesForCategory(categoryId: Long): Flow<List<SubCategoryEntity>> =
      subCategories.map { list -> list.filter { it.categoryId == categoryId } }

    override fun observeAllTasks(): Flow<List<TaskEntity>> = tasks

    override fun observeTasksForCategory(categoryId: Long): Flow<List<TaskEntity>> =
      tasks.map { list -> list.filter { it.categoryId == categoryId } }

    override suspend fun getTaskById(taskId: Long): TaskEntity? =
      tasks.value.firstOrNull { it.id == taskId }

    override suspend fun getTaskIdsForCategory(categoryId: Long): List<Long> =
      tasks.value.filter { it.categoryId == categoryId }.map { it.id }

    override suspend fun getTaskIdsForSubCategory(subCategoryId: Long): List<Long> =
      tasks.value.filter { it.subCategoryId == subCategoryId }.map { it.id }

    override suspend fun getActiveReminderTasks(): List<TaskEntity> =
      tasks.value.filter { it.reminderEnabled && !it.isCompleted }

    override suspend fun insertCategory(category: CategoryEntity): Long {
      val id = if (category.id == 0L) nextCatId++ else category.id
      categories.value = categories.value + category.copy(id = id)
      return id
    }

    override suspend fun updateCategory(category: CategoryEntity) {
      categories.value = categories.value.map { if (it.id == category.id) category else it }
    }

    override suspend fun deleteCategoryById(categoryId: Long) {
      categories.value = categories.value.filterNot { it.id == categoryId }
      subCategories.value = subCategories.value.filterNot { it.categoryId == categoryId }
      tasks.value = tasks.value.filterNot { it.categoryId == categoryId }
    }

    override suspend fun insertSubCategory(subCategory: SubCategoryEntity): Long {
      val id = if (subCategory.id == 0L) nextSubId++ else subCategory.id
      subCategories.value = subCategories.value + subCategory.copy(id = id)
      return id
    }

    override suspend fun updateSubCategory(subCategory: SubCategoryEntity) {
      subCategories.value =
        subCategories.value.map { if (it.id == subCategory.id) subCategory else it }
    }

    override suspend fun deleteSubCategoryById(subCategoryId: Long) {
      subCategories.value = subCategories.value.filterNot { it.id == subCategoryId }
      tasks.value = tasks.value.filterNot { it.subCategoryId == subCategoryId }
    }

    override suspend fun insertTask(task: TaskEntity): Long {
      val id = if (task.id == 0L) nextTaskId++ else task.id
      tasks.value = tasks.value + task.copy(id = id)
      return id
    }

    override suspend fun updateTask(task: TaskEntity) {
      tasks.value = tasks.value.map { if (it.id == task.id) task else it }
    }

    override suspend fun setTaskCompleted(taskId: Long, isCompleted: Boolean) {
      tasks.value =
        tasks.value.map { if (it.id == taskId) it.copy(isCompleted = isCompleted) else it }
    }

    override suspend fun deleteTaskById(taskId: Long) {
      tasks.value = tasks.value.filterNot { it.id == taskId }
    }
  }

  @Test
  fun createCategorySubCategoryDirectTaskAndSubTask() = runBlocking {
    val repo = TaskBoxRepository(FakeTaskBoxDao())
    val catId = repo.addCategory(name = "Home Renovation", colorIndex = 1, iconKey = "home")
    val subId = repo.addSubCategory(categoryId = catId, name = "Kitchen")

    val directTask = repo.addTask(categoryId = catId, subCategoryId = null, name = "Measure hallway")
    val subTask =
      repo.addTask(
        categoryId = catId,
        subCategoryId = subId,
        name = "Order cabinet handles",
        status = TaskStatus.WAITING_FOR_SOMEONE_ELSE,
        statusDescription = "Waiting for supplier quote",
        colorIndex = 3,
      )

    val detail = repo.observeCategoryDetail(catId).first()!!
    assertEquals(1, detail.directTasks.size)
    assertEquals(directTask.id, detail.directTasks.first().id)
    assertNull(detail.directTasks.first().subCategoryId)
    assertEquals(1, detail.subCategories.size)
    assertEquals(subTask.id, detail.subCategories.first().tasks.first().id)
    assertEquals(
      TaskStatus.WAITING_FOR_SOMEONE_ELSE,
      detail.subCategories.first().tasks.first().status,
    )
    assertEquals(
      "Waiting for supplier quote",
      detail.subCategories.first().tasks.first().statusDescription,
    )
  }

  @Test
  fun recurringTaskAdvancesDueDateAndReminderWhenChecked() = runBlocking {
    val repo = TaskBoxRepository(FakeTaskBoxDao())
    val catId = repo.addCategory(name = "Health", colorIndex = 2, iconKey = "fitness")
    val todayUtc = TaskBoxRepository.todayUtcMidnightMillis()
    val futureReminder = System.currentTimeMillis() + 3600_000L

    val created =
      repo.addTask(
        categoryId = catId,
        subCategoryId = null,
        name = "Take vitamins",
        dueDate = todayUtc,
        reminderEnabled = true,
        reminderTimeMillis = futureReminder,
        recurrence = RecurrenceInterval.DAILY,
      )

    val result = repo.toggleTaskCompleted(created.id, true)
    assertTrue(result is TaskCompletionResult.RecurringAdvanced)
    val advanced = (result as TaskCompletionResult.RecurringAdvanced).updatedTask
    assertFalse(advanced.isCompleted)

    val expectedCal =
      Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = todayUtc
        add(Calendar.DAY_OF_YEAR, 1)
      }
    assertEquals(expectedCal.timeInMillis, advanced.dueDate)
    assertTrue((advanced.reminderTimeMillis ?: 0L) > futureReminder)
  }

  @Test
  fun deleteTaskSubCategoryAndCategoryCascadesCorrectly() = runBlocking {
    val repo = TaskBoxRepository(FakeTaskBoxDao())
    val catId = repo.addCategory(name = "Work", colorIndex = 0, iconKey = "work")
    val subId = repo.addSubCategory(categoryId = catId, name = "Reports")
    val t1 = repo.addTask(categoryId = catId, subCategoryId = null, name = "Direct 1")
    val t2 = repo.addTask(categoryId = catId, subCategoryId = subId, name = "Sub 1")

    repo.deleteTask(t1.id)
    assertEquals(listOf(t2.id), repo.tasksFlow.first().map { it.id })

    val removedFromSub = repo.deleteSubCategory(subId)
    assertEquals(listOf(t2.id), removedFromSub)
    assertTrue(repo.tasksFlow.first().isEmpty())

    repo.addTask(categoryId = catId, subCategoryId = null, name = "Direct 2")
    val removedFromCat = repo.deleteCategory(catId)
    assertEquals(1, removedFromCat.size)
    assertTrue(repo.categoriesFlow.first().isEmpty())
    assertTrue(repo.tasksFlow.first().isEmpty())
  }

  @Test
  fun analyticsCalculatorComputesCategorySubCategoryStatusAndTimeline() {
    val now = System.currentTimeMillis()
    val todayUtc = TaskBoxRepository.todayUtcMidnightMillis()
    val yesterdayUtc = todayUtc - 24L * 60L * 60L * 1000L

    val catWork = CategoryEntity(id = 1, name = "Work", colorIndex = 3, iconKey = "work")
    val subSprint = SubCategoryEntity(id = 10, categoryId = 1, name = "Sprint")

    val tasks =
      listOf(
        TaskEntity(
          id = 100,
          categoryId = 1,
          subCategoryId = null,
          name = "Direct done",
          isCompleted = true,
          enteredAt = now,
          colorIndex = 2,
        ),
        TaskEntity(
          id = 101,
          categoryId = 1,
          subCategoryId = 10,
          name = "Overdue waiting",
          isCompleted = false,
          enteredAt = now,
          dueDate = yesterdayUtc,
          status = TaskStatus.WAITING_FOR_SOMEONE_ELSE,
          statusDescription = "Review pending",
          colorIndex = 1,
          reminderEnabled = true,
          reminderTimeMillis = now + 3600_000L,
          recurrence = RecurrenceInterval.WEEKLY,
        ),
      )

    val analytics =
      TaskAnalyticsCalculator.compute(
        categories = listOf(catWork),
        subCategories = listOf(subSprint),
        allTasks = tasks,
        filter = AnalyticsTimelineFilter.LAST_7_DAYS,
        nowMillis = now,
      )

    assertEquals(2, analytics.totalTasks)
    assertEquals(1, analytics.completedTasks)
    assertEquals(1, analytics.pendingTasks)
    assertEquals(1, analytics.dueHorizon.overdueCount)
    assertEquals(1, analytics.recurringTasksCount)
    assertEquals(1, analytics.reminderTasksCount)
    assertEquals(7, analytics.activityTimeline.size)

    val workStats = analytics.categoryBreakdown.first()
    assertEquals(2, workStats.totalCount)
    assertEquals(1, workStats.directTaskCount)
    assertEquals(1, workStats.subCategoryTaskCount)
    assertEquals(1, workStats.waitingOrBlockedCount)

    val sprintStats = analytics.subCategoryBreakdown.first()
    assertEquals(1, sprintStats.totalCount)
    assertEquals(1, sprintStats.overdueCount)

    val waitingStatus =
      analytics.statusBreakdown.first { it.status == TaskStatus.WAITING_FOR_SOMEONE_ELSE }
    assertEquals(1, waitingStatus.totalCount)
  }

  @Test
  fun dataExporterProducesValidCsvAndJson() {
    val cat = CategoryEntity(id = 1, name = "Personal", colorIndex = 0, iconKey = "person")
    val sub = SubCategoryEntity(id = 2, categoryId = 1, name = "Bills")
    val task =
      TaskEntity(
        id = 3,
        categoryId = 1,
        subCategoryId = 2,
        name = "Pay \"Internet\", Fiber",
        status = TaskStatus.WAITING_FOR_ME,
        statusDescription = "Need card",
        recurrence = RecurrenceInterval.MONTHLY,
      )

    val csv = TaskDataExporter.buildCsvExport(listOf(cat), listOf(sub), listOf(task))
    assertTrue(csv.contains("\"Pay \"\"Internet\"\", Fiber\""))
    assertTrue(csv.contains("Waiting for me"))
    assertTrue(csv.contains("Monthly"))

    val json = TaskDataExporter.buildJsonBackup(listOf(cat), listOf(sub), listOf(task))
    assertTrue(json.contains("\"app\": \"TaskBox\""))
    assertTrue(json.contains("\"categoryName\": \"Personal\""))
    assertTrue(json.contains("\"subCategoryName\": \"Bills\""))
  }
}

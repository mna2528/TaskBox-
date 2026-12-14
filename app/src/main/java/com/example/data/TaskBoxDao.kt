package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskBoxDao {
  @Query("SELECT * FROM categories ORDER BY createdAt ASC")
  fun observeCategories(): Flow<List<CategoryEntity>>

  @Query("SELECT * FROM sub_categories ORDER BY createdAt ASC")
  fun observeAllSubCategories(): Flow<List<SubCategoryEntity>>

  @Query("SELECT * FROM sub_categories WHERE categoryId = :categoryId ORDER BY createdAt ASC")
  fun observeSubCategoriesForCategory(categoryId: Long): Flow<List<SubCategoryEntity>>

  @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, enteredAt DESC")
  fun observeAllTasks(): Flow<List<TaskEntity>>

  @Query("SELECT * FROM tasks WHERE categoryId = :categoryId ORDER BY isCompleted ASC, enteredAt DESC")
  fun observeTasksForCategory(categoryId: Long): Flow<List<TaskEntity>>

  @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
  suspend fun getTaskById(taskId: Long): TaskEntity?

  @Query("SELECT id FROM tasks WHERE categoryId = :categoryId")
  suspend fun getTaskIdsForCategory(categoryId: Long): List<Long>

  @Query("SELECT id FROM tasks WHERE subCategoryId = :subCategoryId")
  suspend fun getTaskIdsForSubCategory(subCategoryId: Long): List<Long>

  @Query("SELECT * FROM tasks WHERE reminderEnabled = 1 AND isCompleted = 0")
  suspend fun getActiveReminderTasks(): List<TaskEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCategory(category: CategoryEntity): Long

  @Update
  suspend fun updateCategory(category: CategoryEntity)

  @Query("DELETE FROM categories WHERE id = :categoryId")
  suspend fun deleteCategoryById(categoryId: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSubCategory(subCategory: SubCategoryEntity): Long

  @Update
  suspend fun updateSubCategory(subCategory: SubCategoryEntity)

  @Query("DELETE FROM sub_categories WHERE id = :subCategoryId")
  suspend fun deleteSubCategoryById(subCategoryId: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTask(task: TaskEntity): Long

  @Update
  suspend fun updateTask(task: TaskEntity)

  @Query("UPDATE tasks SET isCompleted = :isCompleted WHERE id = :taskId")
  suspend fun setTaskCompleted(taskId: Long, isCompleted: Boolean)

  @Query("DELETE FROM tasks WHERE id = :taskId")
  suspend fun deleteTaskById(taskId: Long)
}

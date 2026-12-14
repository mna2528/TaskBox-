package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val colorIndex: Int = 0,
  val iconKey: String = "folder",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "sub_categories",
  foreignKeys =
    [
      ForeignKey(
        entity = CategoryEntity::class,
        parentColumns = ["id"],
        childColumns = ["categoryId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("categoryId")],
)
data class SubCategoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val categoryId: Long,
  val name: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "tasks",
  foreignKeys =
    [
      ForeignKey(
        entity = CategoryEntity::class,
        parentColumns = ["id"],
        childColumns = ["categoryId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = SubCategoryEntity::class,
        parentColumns = ["id"],
        childColumns = ["subCategoryId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices = [Index("categoryId"), Index("subCategoryId")],
)
data class TaskEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val categoryId: Long,
  val subCategoryId: Long? = null,
  val name: String,
  val isCompleted: Boolean = false,
  val description: String = "",
  val enteredAt: Long = System.currentTimeMillis(),
  val dueDate: Long? = null,
  val status: TaskStatus = TaskStatus.NONE,
  val statusDescription: String = "",
  val colorIndex: Int = 0,
  val reminderEnabled: Boolean = false,
  val reminderTimeMillis: Long? = null,
  val recurrence: RecurrenceInterval = RecurrenceInterval.NONE,
)

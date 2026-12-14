package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
  entities = [CategoryEntity::class, SubCategoryEntity::class, TaskEntity::class],
  version = 2,
  exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class TaskBoxDatabase : RoomDatabase() {
  abstract fun taskBoxDao(): TaskBoxDao

  companion object {
    @Volatile private var INSTANCE: TaskBoxDatabase? = null

    val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE tasks ADD COLUMN reminderEnabled INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL("ALTER TABLE tasks ADD COLUMN reminderTimeMillis INTEGER")
          db.execSQL(
            "ALTER TABLE tasks ADD COLUMN recurrence TEXT NOT NULL DEFAULT 'NONE'"
          )
        }
      }

    fun getDatabase(context: Context): TaskBoxDatabase {
      return INSTANCE
        ?: synchronized(this) {
          val instance =
            Room.databaseBuilder(
                context.applicationContext,
                TaskBoxDatabase::class.java,
                "taskbox_local.db",
              )
              .addMigrations(MIGRATION_1_2)
              .addCallback(SeedDatabaseCallback())
              .build()
          INSTANCE = instance
          instance
        }
    }

    private class SeedDatabaseCallback : Callback() {
      override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        INSTANCE?.let { database ->
          CoroutineScope(Dispatchers.IO).launch {
            val dao = database.taskBoxDao()
            val now = System.currentTimeMillis()
            dao.insertCategory(
              CategoryEntity(name = "Personal", colorIndex = 0, iconKey = "person", createdAt = now)
            )
            dao.insertCategory(
              CategoryEntity(name = "Work", colorIndex = 3, iconKey = "work", createdAt = now + 1)
            )
            dao.insertCategory(
              CategoryEntity(
                name = "Errands",
                colorIndex = 2,
                iconKey = "shopping",
                createdAt = now + 2,
              )
            )
          }
        }
      }
    }
  }
}

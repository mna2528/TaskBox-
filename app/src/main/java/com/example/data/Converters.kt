package com.example.data

import androidx.room.TypeConverter

class Converters {
  @TypeConverter
  fun fromTaskStatus(status: TaskStatus): String = status.name

  @TypeConverter
  fun toTaskStatus(value: String?): TaskStatus = TaskStatus.fromName(value)

  @TypeConverter
  fun fromRecurrenceInterval(recurrence: RecurrenceInterval): String = recurrence.name

  @TypeConverter
  fun toRecurrenceInterval(value: String?): RecurrenceInterval =
    RecurrenceInterval.fromName(value)
}

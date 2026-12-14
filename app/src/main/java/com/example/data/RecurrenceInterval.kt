package com.example.data

enum class RecurrenceInterval(val label: String) {
  NONE("Does not repeat"),
  DAILY("Daily"),
  WEEKLY("Weekly"),
  MONTHLY("Monthly");

  companion object {
    fun fromName(name: String?): RecurrenceInterval {
      return entries.firstOrNull { it.name == name } ?: NONE
    }
  }
}

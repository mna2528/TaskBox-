package com.example.data

enum class TaskStatus(val label: String) {
  NONE("Active"),
  WAITING_FOR_ME("Waiting for me"),
  WAITING_FOR_SOMEONE_ELSE("Waiting for someone else"),
  NOT_ABLE_TO_EXECUTE("Not able to execute");

  companion object {
    fun fromName(name: String?): TaskStatus {
      return entries.firstOrNull { it.name == name } ?: NONE
    }
  }
}

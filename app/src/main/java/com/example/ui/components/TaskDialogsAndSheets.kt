package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.CategoryEntity
import com.example.data.RecurrenceInterval
import com.example.data.SubCategoryEntity
import com.example.data.TaskEntity
import com.example.data.TaskStatus
import com.example.ui.theme.CategoryIcons
import com.example.ui.theme.TaskColorPalette
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryEditorDialog(
  existingCategory: CategoryEntity? = null,
  onDismiss: () -> Unit,
  onSave: (name: String, colorIndex: Int, iconKey: String) -> Unit,
  onDelete: (() -> Unit)? = null,
) {
  var name by remember(existingCategory) { mutableStateOf(existingCategory?.name ?: "") }
  var colorIndex by remember(existingCategory) {
    mutableIntStateOf(existingCategory?.colorIndex ?: 0)
  }
  var iconKey by remember(existingCategory) {
    mutableStateOf(existingCategory?.iconKey ?: "folder")
  }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  if (showDeleteConfirm && onDelete != null) {
    DeleteCategoryConfirmDialog(
      categoryName = existingCategory?.name.orEmpty(),
      onDismiss = { showDeleteConfirm = false },
      onConfirm = {
        showDeleteConfirm = false
        onDelete()
      },
    )
    return
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text =
          if (existingCategory == null) stringResource(R.string.create_category_title)
          else stringResource(R.string.edit_category_title),
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(stringResource(R.string.category_name_label)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("category_name_input"),
        )

        Text(
          text = stringResource(R.string.category_color_label),
          style = MaterialTheme.typography.labelLarge,
        )
        ColorSwatchRow(
          selectedIndex = colorIndex,
          onSelect = { colorIndex = it },
        )

        Text(
          text = stringResource(R.string.category_icon_label),
          style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val selectedSwatch = TaskColorPalette.getSwatch(colorIndex)
          CategoryIcons.options.forEach { option ->
            val isSelected = option.key == iconKey
            Surface(
              shape = RoundedCornerShape(12.dp),
              color =
                if (isSelected) selectedSwatch.accent.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surfaceVariant,
              border =
                if (isSelected) BorderStroke(1.5.dp, selectedSwatch.accent)
                else null,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { iconKey = option.key }
                  .testTag("category_icon_${option.key}"),
            ) {
              Box(
                modifier = Modifier.padding(10.dp),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = option.icon,
                  contentDescription = option.label,
                  tint =
                    if (isSelected) selectedSwatch.accent
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (existingCategory != null && onDelete != null) {
          TextButton(
            onClick = { showDeleteConfirm = true },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.testTag("delete_category_button"),
          ) {
            Text(stringResource(R.string.delete))
          }
        }
        Button(
          onClick = { onSave(name, colorIndex, iconKey) },
          enabled = name.isNotBlank(),
          modifier = Modifier.testTag("save_category_button"),
        ) {
          Text(stringResource(R.string.save))
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.testTag("cancel_category_button")) {
        Text(stringResource(R.string.cancel))
      }
    },
  )
}

@Composable
fun DeleteCategoryConfirmDialog(
  categoryName: String,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Delete category?") },
    text = {
      Text("This removes \"$categoryName\" along with all sub-categories and tasks inside it.")
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.testTag("confirm_delete_category_button"),
      ) {
        Text(stringResource(R.string.delete))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
    },
  )
}

@Composable
fun SubCategoryEditorDialog(
  existingSubCategory: SubCategoryEntity? = null,
  onDismiss: () -> Unit,
  onSave: (name: String) -> Unit,
  onDelete: (() -> Unit)? = null,
) {
  var name by remember(existingSubCategory) { mutableStateOf(existingSubCategory?.name ?: "") }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  if (showDeleteConfirm && onDelete != null) {
    DeleteSubCategoryConfirmDialog(
      subCategoryName = existingSubCategory?.name.orEmpty(),
      onDismiss = { showDeleteConfirm = false },
      onConfirm = {
        showDeleteConfirm = false
        onDelete()
      },
    )
    return
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text =
          if (existingSubCategory == null) stringResource(R.string.create_subcategory_title)
          else stringResource(R.string.edit_subcategory_title),
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text(stringResource(R.string.subcategory_name_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("subcategory_name_input"),
      )
    },
    confirmButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (existingSubCategory != null && onDelete != null) {
          TextButton(
            onClick = { showDeleteConfirm = true },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.testTag("delete_subcategory_button"),
          ) {
            Text(stringResource(R.string.delete))
          }
        }
        Button(
          onClick = { onSave(name) },
          enabled = name.isNotBlank(),
          modifier = Modifier.testTag("save_subcategory_button"),
        ) {
          Text(stringResource(R.string.save))
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
    },
  )
}

@Composable
fun DeleteSubCategoryConfirmDialog(
  subCategoryName: String,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Delete sub-category?") },
    text = { Text("This deletes \"$subCategoryName\" and all tasks inside it.") },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.testTag("confirm_delete_subcategory_button"),
      ) {
        Text(stringResource(R.string.delete))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
    },
  )
}

@Composable
fun DeleteTaskConfirmDialog(
  taskName: String,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.delete_task_title)) },
    text = { Text("Are you sure you want to delete \"$taskName\"?") },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.testTag("confirm_delete_task_button"),
      ) {
        Text(stringResource(R.string.delete))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorSheet(
  existingTask: TaskEntity? = null,
  defaultColorIndex: Int = 0,
  availableSubCategories: List<SubCategoryEntity> = emptyList(),
  initialSubCategoryId: Long? = null,
  onDismiss: () -> Unit,
  onSave: (
    name: String,
    isCompleted: Boolean,
    description: String,
    dueDate: Long?,
    status: TaskStatus,
    statusDescription: String,
    colorIndex: Int,
    subCategoryId: Long?,
    reminderEnabled: Boolean,
    reminderTimeMillis: Long?,
    recurrence: RecurrenceInterval,
  ) -> Unit,
  onDelete: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var name by remember(existingTask) { mutableStateOf(existingTask?.name ?: "") }
  var isCompleted by remember(existingTask) { mutableStateOf(existingTask?.isCompleted ?: false) }
  var description by remember(existingTask) { mutableStateOf(existingTask?.description ?: "") }
  var dueDate by remember(existingTask) { mutableStateOf(existingTask?.dueDate) }
  var status by remember(existingTask) { mutableStateOf(existingTask?.status ?: TaskStatus.NONE) }
  var statusDescription by remember(existingTask) {
    mutableStateOf(existingTask?.statusDescription ?: "")
  }
  var colorIndex by remember(existingTask, defaultColorIndex) {
    mutableIntStateOf(existingTask?.colorIndex ?: defaultColorIndex)
  }
  var selectedSubCategoryId by remember(existingTask, initialSubCategoryId) {
    mutableStateOf(existingTask?.subCategoryId ?: initialSubCategoryId)
  }

  var reminderEnabled by remember(existingTask) {
    mutableStateOf(existingTask?.reminderEnabled ?: false)
  }
  var reminderTimeMillis by remember(existingTask) {
    mutableStateOf(existingTask?.reminderTimeMillis)
  }
  var recurrence by remember(existingTask) {
    mutableStateOf(existingTask?.recurrence ?: RecurrenceInterval.NONE)
  }

  var showDueDatePicker by remember { mutableStateOf(false) }
  var showReminderDatePicker by remember { mutableStateOf(false) }
  var showReminderTimePicker by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var showNotificationPermissionHint by remember { mutableStateOf(false) }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      showNotificationPermissionHint = !granted
    }

  val selectedSwatch = TaskColorPalette.getSwatch(colorIndex)
  val isDark = isSystemInDarkTheme()

  if (showDeleteConfirm && onDelete != null) {
    DeleteTaskConfirmDialog(
      taskName = existingTask?.name ?: name,
      onDismiss = { showDeleteConfirm = false },
      onConfirm = {
        showDeleteConfirm = false
        onDelete()
      },
    )
  }

  if (showDueDatePicker) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dueDate)
    DatePickerDialog(
      onDismissRequest = { showDueDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            dueDate = datePickerState.selectedDateMillis
            showDueDatePicker = false
          }
        ) {
          Text(stringResource(R.string.save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showDueDatePicker = false }) {
          Text(stringResource(R.string.cancel))
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  if (showReminderDatePicker) {
    val currentReminderLocal = reminderTimeMillis ?: defaultReminderMillis(dueDate)
    val initialUtcDate = localMillisToUtcMidnight(currentReminderLocal)
    val reminderDatePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcDate)
    DatePickerDialog(
      onDismissRequest = { showReminderDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            val pickedUtc = reminderDatePickerState.selectedDateMillis
            if (pickedUtc != null) {
              reminderTimeMillis =
                combineUtcDateWithLocalTime(pickedUtc, currentReminderLocal)
            }
            showReminderDatePicker = false
          }
        ) {
          Text(stringResource(R.string.save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showReminderDatePicker = false }) {
          Text(stringResource(R.string.cancel))
        }
      },
    ) {
      DatePicker(state = reminderDatePickerState)
    }
  }

  if (showReminderTimePicker) {
    val cal =
      Calendar.getInstance().apply {
        timeInMillis = reminderTimeMillis ?: defaultReminderMillis(dueDate)
      }
    val timePickerState =
      rememberTimePickerState(
        initialHour = cal.get(Calendar.HOUR_OF_DAY),
        initialMinute = cal.get(Calendar.MINUTE),
      )
    AlertDialog(
      onDismissRequest = { showReminderTimePicker = false },
      title = { Text(stringResource(R.string.reminder_time_label)) },
      text = { TimePicker(state = timePickerState) },
      confirmButton = {
        TextButton(
          onClick = {
            val baseCal =
              Calendar.getInstance().apply {
                timeInMillis = reminderTimeMillis ?: defaultReminderMillis(dueDate)
                set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                set(Calendar.MINUTE, timePickerState.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
              }
            reminderTimeMillis = baseCal.timeInMillis
            showReminderTimePicker = false
          }
        ) {
          Text(stringResource(R.string.save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showReminderTimePicker = false }) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Header row
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier.size(12.dp).clip(CircleShape).background(selectedSwatch.accent)
          )
          Text(
            text =
              if (existingTask == null) stringResource(R.string.create_task_title)
              else stringResource(R.string.edit_task_title),
            style = MaterialTheme.typography.titleLarge,
          )
        }

        if (existingTask != null && onDelete != null) {
          IconButton(
            onClick = { showDeleteConfirm = true },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_task_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = stringResource(R.string.delete),
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }

      // Mandatory Task Name + Checkbox row
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Checkbox(
          checked = isCompleted,
          onCheckedChange = { isCompleted = it },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("task_sheet_checkbox"),
          colors = CheckboxDefaults.colors(checkedColor = selectedSwatch.accent),
        )
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(stringResource(R.string.task_name_label)) },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("task_name_input"),
        )
      }

      // Task Entered Date banner
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text =
              if (existingTask != null) {
                "${stringResource(R.string.task_entered_label)}: ${formatTimestamp(existingTask.enteredAt)}"
              } else {
                "${stringResource(R.string.task_entered_label)}: ${formatTimestamp(System.currentTimeMillis())}"
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Color Code Picker
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = stringResource(R.string.task_color_label),
          style = MaterialTheme.typography.labelLarge,
        )
        ColorSwatchRow(
          selectedIndex = colorIndex,
          onSelect = { colorIndex = it },
        )
      }

      // Sub-category assignment if sub-categories exist
      if (availableSubCategories.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Location",
            style = MaterialTheme.typography.labelLarge,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = selectedSubCategoryId == null,
              onClick = { selectedSubCategoryId = null },
              label = { Text("Direct in category") },
            )
            availableSubCategories.forEach { sub ->
              FilterChip(
                selected = selectedSubCategoryId == sub.id,
                onClick = { selectedSubCategoryId = sub.id },
                label = { Text(sub.name) },
              )
            }
          }
        }
      }

      // Optional Description
      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text(stringResource(R.string.task_description_label)) },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth().testTag("task_description_input"),
      )

      // Optional Due Date
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = stringResource(R.string.task_due_date_label),
          style = MaterialTheme.typography.labelLarge,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { showDueDatePicker = true },
            modifier = Modifier.weight(1f).testTag("pick_due_date_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.CalendarToday,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = dueDate?.let { formatDateShort(it) } ?: stringResource(R.string.no_due_date)
            )
          }
          if (dueDate != null) {
            IconButton(
              onClick = { dueDate = null },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_due_date_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.clear_due_date),
              )
            }
          }
        }
      }

      // Optional Reminder Notification section
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint =
                  if (reminderEnabled) selectedSwatch.accent
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = stringResource(R.string.reminder_toggle_label),
                style = MaterialTheme.typography.labelLarge,
              )
            }
            Switch(
              checked = reminderEnabled,
              onCheckedChange = { enabled ->
                reminderEnabled = enabled
                if (enabled) {
                  if (reminderTimeMillis == null) {
                    reminderTimeMillis = defaultReminderMillis(dueDate)
                  }
                  if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                      ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                      ) != PackageManager.PERMISSION_GRANTED
                  ) {
                    notificationPermissionLauncher.launch(
                      Manifest.permission.POST_NOTIFICATIONS
                    )
                  }
                } else {
                  showNotificationPermissionHint = false
                }
              },
              modifier = Modifier.testTag("reminder_switch"),
            )
          }

          AnimatedVisibility(visible = reminderEnabled) {
            val activeReminder = reminderTimeMillis ?: defaultReminderMillis(dueDate)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                OutlinedButton(
                  onClick = { showReminderDatePicker = true },
                  modifier = Modifier.weight(1f).testTag("reminder_date_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CalendarToday,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(formatLocalDateShort(activeReminder))
                }
                OutlinedButton(
                  onClick = { showReminderTimePicker = true },
                  modifier = Modifier.weight(1f).testTag("reminder_time_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.AccessTime,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(formatLocalTimeShort(activeReminder))
                }
              }

              if (showNotificationPermissionHint) {
                Text(
                  text = stringResource(R.string.reminder_permission_note),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }
      }

      // Optional Recurring Task section
      val isRecurring = recurrence != RecurrenceInterval.NONE
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Rounded.Repeat,
                contentDescription = null,
                tint =
                  if (isRecurring) selectedSwatch.accent
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = stringResource(R.string.recurring_toggle_label),
                style = MaterialTheme.typography.labelLarge,
              )
            }
            Switch(
              checked = isRecurring,
              onCheckedChange = { enabled ->
                recurrence =
                  if (enabled) {
                    if (recurrence == RecurrenceInterval.NONE) RecurrenceInterval.DAILY
                    else recurrence
                  } else {
                    RecurrenceInterval.NONE
                  }
              },
              modifier = Modifier.testTag("recurring_switch"),
            )
          }

          AnimatedVisibility(visible = isRecurring) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                listOf(
                    RecurrenceInterval.DAILY,
                    RecurrenceInterval.WEEKLY,
                    RecurrenceInterval.MONTHLY,
                  )
                  .forEach { interval ->
                    FilterChip(
                      selected = recurrence == interval,
                      onClick = { recurrence = interval },
                      label = { Text(interval.label) },
                      modifier = Modifier.testTag("recurrence_${interval.name}"),
                    )
                  }
              }
              Text(
                text = stringResource(R.string.recurring_helper),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Optional Status & Nested Status Description ("why it is so")
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = stringResource(R.string.task_status_label),
            style = MaterialTheme.typography.labelLarge,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            TaskStatus.entries.forEach { option ->
              val isSelected = status == option
              val (bg, fg, icon) = statusVisuals(option, isDark)
              FilterChip(
                selected = isSelected,
                onClick = { status = option },
                label = { Text(option.label) },
                leadingIcon =
                  if (option != TaskStatus.NONE) {
                    {
                      Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  } else null,
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor =
                      if (option == TaskStatus.NONE) MaterialTheme.colorScheme.primaryContainer
                      else bg,
                    selectedLabelColor =
                      if (option == TaskStatus.NONE) MaterialTheme.colorScheme.onPrimaryContainer
                      else fg,
                    selectedLeadingIconColor = fg,
                  ),
                modifier = Modifier.testTag("status_chip_${option.name}"),
              )
            }
          }

          AnimatedVisibility(visible = status != TaskStatus.NONE) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              Spacer(modifier = Modifier.height(2.dp))
              OutlinedTextField(
                value = statusDescription,
                onValueChange = { statusDescription = it },
                label = { Text(stringResource(R.string.status_reason_label)) },
                placeholder = { Text(stringResource(R.string.status_reason_hint)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("status_reason_input"),
              )
            }
          }
        }
      }

      // Action buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier.weight(1f).height(50.dp),
        ) {
          Text(stringResource(R.string.cancel))
        }
        Button(
          onClick = {
            val resolvedReminderMillis =
              if (reminderEnabled) reminderTimeMillis ?: defaultReminderMillis(dueDate) else null
            onSave(
              name,
              isCompleted,
              description,
              dueDate,
              status,
              if (status == TaskStatus.NONE) "" else statusDescription,
              colorIndex,
              selectedSubCategoryId,
              reminderEnabled,
              resolvedReminderMillis,
              recurrence,
            )
          },
          enabled = name.isNotBlank(),
          modifier = Modifier.weight(1f).height(50.dp).testTag("save_task_button"),
        ) {
          Text(stringResource(R.string.save))
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSwatchRow(
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
) {
  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    TaskColorPalette.swatches.forEach { swatch ->
      val isSelected = swatch.index == selectedIndex
      Box(
        modifier =
          Modifier.size(36.dp)
            .clip(CircleShape)
            .background(swatch.accent)
            .then(
              if (isSelected) {
                Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
              } else {
                Modifier
              }
            )
            .clickable { onSelect(swatch.index) }
            .testTag("color_swatch_${swatch.index}"),
        contentAlignment = Alignment.Center,
      ) {
        if (isSelected) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = swatch.name,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

private fun defaultReminderMillis(dueUtcMillis: Long?): Long {
  val now = System.currentTimeMillis()
  if (dueUtcMillis != null) {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      timeInMillis = dueUtcMillis
    }
    val localAt9Am = Calendar.getInstance().apply {
      set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
      set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
      set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
      set(Calendar.HOUR_OF_DAY, 9)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    if (localAt9Am.timeInMillis > now) {
      return localAt9Am.timeInMillis
    }
  }
  return Calendar.getInstance().apply {
    timeInMillis = now
    add(Calendar.HOUR_OF_DAY, 1)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis
}

private fun localMillisToUtcMidnight(localMillis: Long): Long {
  val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
  return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    set(Calendar.YEAR, localCal.get(Calendar.YEAR))
    set(Calendar.MONTH, localCal.get(Calendar.MONTH))
    set(Calendar.DAY_OF_MONTH, localCal.get(Calendar.DAY_OF_MONTH))
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis
}

private fun combineUtcDateWithLocalTime(utcDateMillis: Long, currentLocalMillis: Long): Long {
  val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    timeInMillis = utcDateMillis
  }
  val timeCal = Calendar.getInstance().apply { timeInMillis = currentLocalMillis }
  return Calendar.getInstance().apply {
    set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
    set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
    set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
    set(Calendar.HOUR_OF_DAY, timeCal.get(Calendar.HOUR_OF_DAY))
    set(Calendar.MINUTE, timeCal.get(Calendar.MINUTE))
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis
}

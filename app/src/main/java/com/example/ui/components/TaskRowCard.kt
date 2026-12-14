package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RecurrenceInterval
import com.example.data.TaskEntity
import com.example.data.TaskStatus
import com.example.ui.theme.TaskColorPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskRowCard(
  task: TaskEntity,
  onToggleCompleted: (Boolean) -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  categoryBreadcrumb: String? = null,
  onDelete: (() -> Unit)? = null,
) {
  val isDark = isSystemInDarkTheme()
  val swatch = TaskColorPalette.getSwatch(task.colorIndex)
  val cardContainer =
    if (task.isCompleted) {
      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    } else {
      MaterialTheme.colorScheme.surface
    }
  val borderColor =
    if (task.isCompleted) {
      MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    } else {
      swatch.accent.copy(alpha = if (isDark) 0.4f else 0.25f)
    }

  val isOverdue =
    task.dueDate != null && !task.isCompleted && isDateBeforeToday(task.dueDate)

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.medium)
        .clickable(onClick = onClick)
        .testTag("task_card_${task.id}"),
    shape = MaterialTheme.shapes.medium,
    color = cardContainer,
    border = BorderStroke(1.dp, borderColor),
    tonalElevation = if (task.isCompleted) 0.dp else 1.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Color code indicator strip
      Box(
        modifier =
          Modifier.width(7.dp)
            .fillMaxHeight()
            .background(
              if (task.isCompleted) swatch.accent.copy(alpha = 0.35f) else swatch.accent
            )
      )

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Checkbox(
          checked = task.isCompleted,
          onCheckedChange = onToggleCompleted,
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("task_checkbox_${task.id}"),
          colors =
            CheckboxDefaults.colors(
              checkedColor = swatch.accent,
              uncheckedColor = swatch.accent.copy(alpha = 0.8f),
            ),
        )

        Spacer(modifier = Modifier.width(4.dp))

        Column(modifier = Modifier.weight(1f).padding(top = 10.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier =
                Modifier.size(8.dp)
                  .clip(CircleShape)
                  .background(swatch.accent.copy(alpha = if (task.isCompleted) 0.4f else 1f))
            )
            Text(
              text = task.name,
              style = MaterialTheme.typography.titleSmall,
              color =
                if (task.isCompleted) {
                  MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                } else {
                  MaterialTheme.colorScheme.onSurface
                },
              textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
          }

          val hasReminderBadge =
            task.reminderEnabled && task.reminderTimeMillis != null && !task.isCompleted
          val hasRecurrenceBadge = task.recurrence != RecurrenceInterval.NONE

          val hasBadges =
            categoryBreadcrumb != null ||
              task.status != TaskStatus.NONE ||
              task.dueDate != null ||
              task.description.isNotBlank() ||
              hasReminderBadge ||
              hasRecurrenceBadge

          if (hasBadges) {
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              if (categoryBreadcrumb != null) {
                MetaChip(
                  text = categoryBreadcrumb,
                  icon = Icons.Rounded.Folder,
                  containerColor = MaterialTheme.colorScheme.surfaceVariant,
                  contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              if (task.status != TaskStatus.NONE) {
                val (statusBg, statusFg, statusIcon) = statusVisuals(task.status, isDark)
                MetaChip(
                  text = task.status.label,
                  icon = statusIcon,
                  containerColor = statusBg,
                  contentColor = statusFg,
                )
              }

              if (task.dueDate != null) {
                val dueBg =
                  if (isOverdue) {
                    MaterialTheme.colorScheme.secondaryContainer
                  } else {
                    MaterialTheme.colorScheme.surfaceVariant
                  }
                val dueFg =
                  if (isOverdue) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  }
                MetaChip(
                  text = formatDateShort(task.dueDate),
                  icon = Icons.Rounded.CalendarToday,
                  containerColor = dueBg,
                  contentColor = dueFg,
                )
              }

              if (hasRecurrenceBadge) {
                MetaChip(
                  text = task.recurrence.label,
                  icon = Icons.Rounded.Repeat,
                  containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f),
                  contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                )
              }

              if (hasReminderBadge) {
                MetaChip(
                  text = formatReminderShort(task.reminderTimeMillis!!),
                  icon = Icons.Rounded.NotificationsActive,
                  containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                  contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }

              if (task.description.isNotBlank()) {
                MetaChip(
                  text = "Note",
                  icon = Icons.AutoMirrored.Rounded.Notes,
                  containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                  contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          if (task.status != TaskStatus.NONE && task.statusDescription.isNotBlank()) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
              text = "Reason: ${task.statusDescription}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (onDelete != null) {
          IconButton(
            onClick = onDelete,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("delete_task_icon_${task.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = stringResource(R.string.delete),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MetaChip(
  text: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  containerColor: Color,
  contentColor: Color,
) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = containerColor,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

fun statusVisuals(
  status: TaskStatus,
  isDark: Boolean,
): Triple<Color, Color, androidx.compose.ui.graphics.vector.ImageVector> {
  return when (status) {
    TaskStatus.WAITING_FOR_ME ->
      Triple(
        if (isDark) Color(0xFF423115) else Color(0xFFFEF3C7),
        if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E),
        Icons.Rounded.HourglassTop,
      )
    TaskStatus.WAITING_FOR_SOMEONE_ELSE ->
      Triple(
        if (isDark) Color(0xFF1D2C4D) else Color(0xFFDBEAFE),
        if (isDark) Color(0xFF93C5FD) else Color(0xFF1E40AF),
        Icons.Rounded.Schedule,
      )
    TaskStatus.NOT_ABLE_TO_EXECUTE ->
      Triple(
        if (isDark) Color(0xFF4C1D24) else Color(0xFFFEE2E2),
        if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B),
        Icons.Rounded.Block,
      )
    TaskStatus.NONE ->
      Triple(
        if (isDark) Color(0xFF252E3A) else Color(0xFFF1F5F9),
        if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
        Icons.Rounded.Schedule,
      )
  }
}

fun formatDateShort(utcMillis: Long): String {
  val formatter = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
  formatter.timeZone = TimeZone.getTimeZone("UTC")
  return formatter.format(Date(utcMillis))
}

fun formatLocalDateShort(epochMillis: Long): String {
  val formatter = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
  return formatter.format(Date(epochMillis))
}

fun formatLocalTimeShort(epochMillis: Long): String {
  val formatter = SimpleDateFormat("h:mm a", Locale.getDefault())
  return formatter.format(Date(epochMillis))
}

fun formatReminderShort(epochMillis: Long): String {
  val formatter = SimpleDateFormat("MMM d · h:mm a", Locale.getDefault())
  return formatter.format(Date(epochMillis))
}

fun formatTimestamp(epochMillis: Long): String {
  val formatter = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
  return formatter.format(Date(epochMillis))
}

fun isDateBeforeToday(dueUtcMillis: Long): Boolean {
  val localCal = Calendar.getInstance()
  val todayUtcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    set(Calendar.YEAR, localCal.get(Calendar.YEAR))
    set(Calendar.MONTH, localCal.get(Calendar.MONTH))
    set(Calendar.DAY_OF_MONTH, localCal.get(Calendar.DAY_OF_MONTH))
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }
  return dueUtcMillis < todayUtcCal.timeInMillis
}

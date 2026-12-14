package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AnalyticsTimelineFilter
import com.example.data.CategoryAnalyticsItem
import com.example.data.ColorAnalyticsItem
import com.example.data.DueHorizonStats
import com.example.data.StatusAnalyticsItem
import com.example.data.SubCategoryAnalyticsItem
import com.example.data.TaskAnalyticsUiState
import com.example.data.TaskStatus
import com.example.data.TimelineBucket
import com.example.ui.components.statusVisuals
import com.example.ui.theme.CategoryIcons
import com.example.ui.theme.TaskColorPalette
import kotlin.math.roundToInt

@Composable
fun AnalyticsContent(
  state: TaskAnalyticsUiState,
  onSelectFilter: (AnalyticsTimelineFilter) -> Unit,
  onOpenExport: () -> Unit,
  onOpenCategory: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Analytics",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "${state.totalTasks} tasks tracked locally",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        FilledTonalButton(
          onClick = onOpenExport,
          modifier = Modifier.testTag("analytics_export_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.FileDownload,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Export")
        }
      }
    }

    // Timeline filter row
    item {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AnalyticsTimelineFilter.entries.forEach { filter ->
          FilterChip(
            selected = state.filter == filter,
            onClick = { onSelectFilter(filter) },
            label = { Text(filter.label) },
            modifier = Modifier.testTag("analytics_filter_${filter.name}"),
          )
        }
      }
    }

    if (state.totalTasks == 0 && state.categoryBreakdown.isEmpty()) {
      item {
        EmptyAnalyticsCard()
      }
    } else {
      // KPI Overview Grid
      item {
        KpiOverviewSection(state)
      }

      // Timeline Activity Bar Chart
      item {
        TimelineActivitySection(
          filter = state.filter,
          buckets = state.activityTimeline,
        )
      }

      // Due Date Horizon Timeline
      item {
        DueHorizonSection(dueHorizon = state.dueHorizon, totalTasks = state.totalTasks)
      }

      // Status Breakdown
      item {
        StatusBreakdownSection(
          items = state.statusBreakdown,
          totalTasks = state.totalTasks,
        )
      }

      // Category Analytics
      if (state.categoryBreakdown.isNotEmpty()) {
        item {
          Text(
            text = "By Category",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 4.dp),
          )
        }

        items(state.categoryBreakdown, key = { "cat_stat_${it.category.id}" }) { catItem ->
          CategoryAnalyticsCard(
            item = catItem,
            onClick = { onOpenCategory(catItem.category.id) },
          )
        }
      }

      // Sub-category Analytics
      if (state.subCategoryBreakdown.isNotEmpty()) {
        item {
          Text(
            text = "By Sub-category",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 4.dp),
          )
        }

        items(state.subCategoryBreakdown, key = { "sub_stat_${it.subCategory.id}" }) { subItem ->
          SubCategoryAnalyticsCard(item = subItem)
        }
      }

      // Color Code Analytics
      if (state.colorBreakdown.isNotEmpty()) {
        item {
          ColorBreakdownSection(items = state.colorBreakdown, totalTasks = state.totalTasks)
        }
      }
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }
}

@Composable
private fun EmptyAnalyticsCard() {
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Analytics,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(44.dp),
      )
      Text("No task data in this range", style = MaterialTheme.typography.titleMedium)
      Text(
        text = "Add tasks inside your category boxes or switch the timeline filter above to All Time.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun KpiOverviewSection(state: TaskAnalyticsUiState) {
  val pct = (state.completionRate * 100f).roundToInt()
  val primaryColor = MaterialTheme.colorScheme.primary
  val trackColor = MaterialTheme.colorScheme.surfaceVariant
  val tertiaryColor = MaterialTheme.colorScheme.tertiary
  val secondaryColor = MaterialTheme.colorScheme.secondary

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Completion Rate Card with Ring
      Surface(
        modifier = Modifier.weight(1f),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val stroke = 6.dp.toPx()
              drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
              )
              drawArc(
                color = tertiaryColor,
                startAngle = -90f,
                sweepAngle = 360f * state.completionRate,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
              )
            }
            Text(
              text = "$pct%",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
            )
          }

          Column {
            Text(
              text = "Completion",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "${state.completedTasks} / ${state.totalTasks}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${state.pendingTasks} pending",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Due & Overdue Card
      Surface(
        modifier = Modifier.weight(1f),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.CalendarToday,
              contentDescription = null,
              tint = if (state.dueHorizon.overdueCount > 0) secondaryColor else primaryColor,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Urgency",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = "${state.dueHorizon.overdueCount} overdue",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color =
              if (state.dueHorizon.overdueCount > 0) secondaryColor
              else MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              "${state.dueHorizon.dueTodayCount} today · ${state.dueHorizon.dueNext7DaysCount} next 7d",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // Other analytics strip: Reminders, Recurring, Notes
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      MiniStatTile(
        icon = Icons.Rounded.NotificationsActive,
        label = "Active Reminders",
        value = "${state.reminderTasksCount}",
        tint = primaryColor,
        modifier = Modifier.weight(1f),
      )
      MiniStatTile(
        icon = Icons.Rounded.Repeat,
        label = "Recurring",
        value = "${state.recurringTasksCount}",
        tint = tertiaryColor,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun MiniStatTile(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  value: String,
  tint: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(20.dp),
      )
      Column {
        Text(
          text = value,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = label,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun TimelineActivitySection(
  filter: AnalyticsTimelineFilter,
  buckets: List<TimelineBucket>,
) {
  val pendingColor = MaterialTheme.colorScheme.primary
  val completedColor = MaterialTheme.colorScheme.tertiary
  val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
  val maxVal = (buckets.maxOfOrNull { it.total } ?: 0).coerceAtLeast(1)

  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Timeline Activity",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text =
              when (filter) {
                AnalyticsTimelineFilter.LAST_7_DAYS -> "Tasks entered by day (last 7 days)"
                AnalyticsTimelineFilter.LAST_30_DAYS,
                AnalyticsTimelineFilter.THIS_MONTH -> "Tasks entered in 6-day intervals"
                AnalyticsTimelineFilter.ALL_TIME -> "Tasks entered by month (last 6 months)"
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Legend
      Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        LegendDot(color = pendingColor, label = "Pending")
        LegendDot(color = completedColor, label = "Completed")
      }

      if (buckets.isNotEmpty()) {
        // Count labels above bars
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          buckets.forEach { bucket ->
            Text(
              text = "${bucket.total}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
          val count = buckets.size
          val slotWidth = size.width / count.toFloat()
          val barWidth = (slotWidth * 0.44f).coerceAtMost(34.dp.toPx())
          val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())

          // Baseline & mid guide
          drawLine(
            color = gridColor,
            start = Offset(0f, size.height),
            end = Offset(size.width, size.height),
            strokeWidth = 1.dp.toPx(),
          )
          drawLine(
            color = gridColor,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 1.dp.toPx(),
          )

          buckets.forEachIndexed { idx, bucket ->
            val centerX = slotWidth * idx + slotWidth / 2f
            val left = centerX - barWidth / 2f
            val totalHeight = (bucket.total.toFloat() / maxVal.toFloat()) * (size.height - 6.dp.toPx())
            val completedHeight =
              if (bucket.total > 0) totalHeight * (bucket.completedCount.toFloat() / bucket.total)
              else 0f
            val pendingHeight = totalHeight - completedHeight

            if (totalHeight > 0f) {
              if (completedHeight > 0f) {
                drawRoundRect(
                  color = completedColor,
                  topLeft = Offset(left, size.height - completedHeight),
                  size = Size(barWidth, completedHeight),
                  cornerRadius = corner,
                )
              }
              if (pendingHeight > 0f) {
                drawRoundRect(
                  color = pendingColor,
                  topLeft = Offset(left, size.height - totalHeight),
                  size = Size(barWidth, pendingHeight),
                  cornerRadius = corner,
                )
              }
            } else {
              drawRoundRect(
                color = gridColor,
                topLeft = Offset(left, size.height - 3.dp.toPx()),
                size = Size(barWidth, 3.dp.toPx()),
                cornerRadius = corner,
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          buckets.forEach { bucket ->
            Text(
              text = bucket.label,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LegendDot(color: Color, label: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun DueHorizonSection(dueHorizon: DueHorizonStats, totalTasks: Int) {
  val rows =
    listOf(
      Triple("Overdue", dueHorizon.overdueCount, MaterialTheme.colorScheme.secondary),
      Triple("Due Today", dueHorizon.dueTodayCount, Color(0xFFD97706)),
      Triple("Next 7 Days", dueHorizon.dueNext7DaysCount, MaterialTheme.colorScheme.primary),
      Triple("Later", dueHorizon.dueLaterCount, MaterialTheme.colorScheme.tertiary),
      Triple("No Due Date", dueHorizon.noDueDateCount, MaterialTheme.colorScheme.outline),
    )

  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "Schedule & Due Date Horizon",
        style = MaterialTheme.typography.titleMedium,
      )
      rows.forEach { (label, count, color) ->
        val frac = if (totalTasks > 0) count.toFloat() / totalTasks.toFloat() else 0f
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall)
            Text(
              text = "$count",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
          LinearProgressIndicator(
            progress = { frac },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun StatusBreakdownSection(
  items: List<StatusAnalyticsItem>,
  totalTasks: Int,
) {
  val isDark = isSystemInDarkTheme()

  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "By Status",
        style = MaterialTheme.typography.titleMedium,
      )

      // Segmented proportional bar
      if (totalTasks > 0) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .height(10.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
          items.filter { it.totalCount > 0 }.forEach { item ->
            val (_, fg, _) = statusVisuals(item.status, isDark)
            val barColor =
              if (item.status == TaskStatus.NONE) MaterialTheme.colorScheme.primary else fg
            Box(
              modifier =
                Modifier.weight(item.totalCount.toFloat())
                  .height(10.dp)
                  .background(barColor)
            )
          }
        }
      }

      items.forEach { item ->
        val (bg, fg, icon) = statusVisuals(item.status, isDark)
        val accent =
          if (item.status == TaskStatus.NONE) MaterialTheme.colorScheme.primary else fg
        val pct = (item.percentage * 100f).roundToInt()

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
            Box(
              modifier =
                Modifier.size(30.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .background(
                    if (item.status == TaskStatus.NONE)
                      MaterialTheme.colorScheme.primaryContainer
                    else bg
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp),
              )
            }
            Column {
              Text(text = item.status.label, style = MaterialTheme.typography.titleSmall)
              Text(
                text = "${item.pendingCount} pending · ${item.completedCount} done",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Text(
            text = "${item.totalCount} ($pct%)",
            style = MaterialTheme.typography.labelLarge,
            color = accent,
          )
        }
      }
    }
  }
}

@Composable
private fun CategoryAnalyticsCard(
  item: CategoryAnalyticsItem,
  onClick: () -> Unit,
) {
  val swatch = TaskColorPalette.getSwatch(item.category.colorIndex)
  val pct = (item.completionRate * 100f).roundToInt()

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .clickable(onClick = onClick)
        .testTag("analytics_category_${item.category.id}"),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, swatch.accent.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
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
          Box(
            modifier =
              Modifier.size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(swatch.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = CategoryIcons.iconFor(item.category.iconKey),
              contentDescription = null,
              tint = swatch.accent,
              modifier = Modifier.size(20.dp),
            )
          }
          Column {
            Text(
              text = item.category.name,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                "${item.directTaskCount} direct · ${item.subCategoryTaskCount} in ${item.subCategoryCount} sub-categories",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Text(
          text = "$pct% done",
          style = MaterialTheme.typography.labelLarge,
          color = swatch.accent,
        )
      }

      LinearProgressIndicator(
        progress = { item.completionRate },
        modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
        color = swatch.accent,
        trackColor = swatch.accent.copy(alpha = 0.15f),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "${item.totalCount} total · ${item.pendingCount} pending · ${item.completedCount} done",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (item.waitingOrBlockedCount > 0 || item.overdueCount > 0) {
          Text(
            text =
              buildString {
                if (item.waitingOrBlockedCount > 0) append("${item.waitingOrBlockedCount} waiting")
                if (item.waitingOrBlockedCount > 0 && item.overdueCount > 0) append(" · ")
                if (item.overdueCount > 0) append("${item.overdueCount} overdue")
              },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
          )
        }
      }
    }
  }
}

@Composable
private fun SubCategoryAnalyticsCard(item: SubCategoryAnalyticsItem) {
  val swatch = TaskColorPalette.getSwatch(item.categoryColorIndex)
  val pct = (item.completionRate * 100f).roundToInt()

  Surface(
    modifier =
      Modifier.fillMaxWidth().testTag("analytics_subcategory_${item.subCategory.id}"),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.FolderOpen,
            contentDescription = null,
            tint = swatch.accent,
            modifier = Modifier.size(18.dp),
          )
          Column {
            Text(
              text = item.subCategory.name,
              style = MaterialTheme.typography.titleSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "in ${item.categoryName}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Text(
          text = "$pct% (${item.completedCount}/${item.totalCount})",
          style = MaterialTheme.typography.labelMedium,
          color = swatch.accent,
        )
      }

      LinearProgressIndicator(
        progress = { item.completionRate },
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
        color = swatch.accent,
        trackColor = swatch.accent.copy(alpha = 0.14f),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "${item.pendingCount} pending",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (item.waitingOrBlockedCount > 0 || item.overdueCount > 0) {
          Text(
            text = "${item.waitingOrBlockedCount} waiting · ${item.overdueCount} overdue",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
          )
        }
      }
    }
  }
}

@Composable
private fun ColorBreakdownSection(
  items: List<ColorAnalyticsItem>,
  totalTasks: Int,
) {
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "By Color Code",
        style = MaterialTheme.typography.titleMedium,
      )
      items.forEach { item ->
        val swatch = TaskColorPalette.getSwatch(item.colorIndex)
        val frac = if (totalTasks > 0) item.totalCount.toFloat() / totalTasks.toFloat() else 0f
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier.size(14.dp).clip(CircleShape).background(swatch.accent)
          )
          Text(
            text = swatch.name,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(68.dp),
          )
          LinearProgressIndicator(
            progress = { frac },
            modifier = Modifier.weight(1f).height(7.dp).clip(CircleShape),
            color = swatch.accent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
          )
          Text(
            text = "${item.totalCount} (${item.pendingCount} open)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

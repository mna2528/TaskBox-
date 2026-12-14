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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CategoryEntity
import com.example.data.CategorySummary
import com.example.data.TaskEntity
import com.example.data.TaskStatus
import com.example.data.TaskWithContext
import com.example.ui.HomeStats
import com.example.ui.TaskBoxViewModel
import com.example.ui.components.CategoryEditorDialog
import com.example.ui.components.DeleteCategoryConfirmDialog
import com.example.ui.components.DeleteTaskConfirmDialog
import com.example.ui.components.ExportDataSheet
import com.example.ui.components.TaskEditorSheet
import com.example.ui.components.TaskRowCard
import com.example.ui.components.statusVisuals
import com.example.ui.theme.CategoryIcons
import com.example.ui.theme.TaskColorPalette

@Composable
fun HomeScreen(
  viewModel: TaskBoxViewModel,
  onOpenCategory: (Long) -> Unit,
) {
  val categories by viewModel.categorySummaries.collectAsStateWithLifecycle()
  val stats by viewModel.homeStats.collectAsStateWithLifecycle()
  val analyticsState by viewModel.analyticsState.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val selectedStatusFilter by viewModel.selectedStatusFilter.collectAsStateWithLifecycle()
  val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(Unit) {
    viewModel.snackbarEvents.collect { message -> snackbarHostState.showSnackbar(message) }
  }

  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var showExportSheet by remember { mutableStateOf(false) }

  var showAddCategoryDialog by remember { mutableStateOf(false) }
  var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
  var deletingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
  var editingTaskContext by remember { mutableStateOf<TaskWithContext?>(null) }
  var deletingTask by remember { mutableStateOf<TaskEntity?>(null) }

  val isSearching = searchQuery.isNotBlank() || selectedStatusFilter != null

  if (showExportSheet) {
    ExportDataSheet(
      totalCategories = categories.size,
      totalSubCategories = categories.sumOf { it.subCategoryCount },
      totalTasks = stats.pendingCount + stats.completedCount,
      onBuildJson = viewModel::buildJsonExport,
      onBuildCsv = viewModel::buildCsvExport,
      onBuildSummary = viewModel::buildPlainTextSummary,
      onExportCompleted = viewModel::emitMessage,
      onDismiss = { showExportSheet = false },
    )
  }

  if (showAddCategoryDialog) {
    CategoryEditorDialog(
      onDismiss = { showAddCategoryDialog = false },
      onSave = { name, colorIndex, iconKey ->
        viewModel.addCategory(name, colorIndex, iconKey)
        showAddCategoryDialog = false
      },
    )
  }

  editingCategory?.let { cat ->
    CategoryEditorDialog(
      existingCategory = cat,
      onDismiss = { editingCategory = null },
      onSave = { name, colorIndex, iconKey ->
        viewModel.updateCategory(cat.copy(name = name, colorIndex = colorIndex, iconKey = iconKey))
        editingCategory = null
      },
      onDelete = {
        viewModel.deleteCategory(cat.id)
        editingCategory = null
      },
    )
  }

  deletingCategory?.let { cat ->
    DeleteCategoryConfirmDialog(
      categoryName = cat.name,
      onDismiss = { deletingCategory = null },
      onConfirm = {
        viewModel.deleteCategory(cat.id)
        deletingCategory = null
      },
    )
  }

  deletingTask?.let { task ->
    DeleteTaskConfirmDialog(
      taskName = task.name,
      onDismiss = { deletingTask = null },
      onConfirm = {
        viewModel.deleteTask(task.id)
        deletingTask = null
      },
    )
  }

  editingTaskContext?.let { item ->
    val subCategories by
      remember(item.task.categoryId) {
          viewModel.observeSubCategoriesForCategory(item.task.categoryId)
        }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    TaskEditorSheet(
      existingTask = item.task,
      defaultColorIndex = item.task.colorIndex,
      availableSubCategories = subCategories,
      onDismiss = { editingTaskContext = null },
      onSave = {
        name,
        isCompleted,
        desc,
        dueDate,
        status,
        statusDesc,
        colorIdx,
        subCatId,
        reminderEnabled,
        reminderTimeMillis,
        recurrence ->
        viewModel.updateTask(
          item.task.copy(
            name = name,
            isCompleted = isCompleted,
            description = desc,
            dueDate = dueDate,
            status = status,
            statusDescription = statusDesc,
            colorIndex = colorIdx,
            subCategoryId = subCatId,
            reminderEnabled = reminderEnabled,
            reminderTimeMillis = reminderTimeMillis,
            recurrence = recurrence,
          )
        )
        editingTaskContext = null
      },
      onDelete = {
        viewModel.deleteTask(item.task.id)
        editingTaskContext = null
      },
    )
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    bottomBar = {
      NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
      ) {
        NavigationBarItem(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          icon = {
            Icon(
              imageVector =
                if (selectedTab == 0) Icons.Rounded.GridView else Icons.Outlined.GridView,
              contentDescription = null,
            )
          },
          label = { Text("Tasks") },
          modifier = Modifier.testTag("nav_tab_boxes"),
        )
        NavigationBarItem(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          icon = {
            Icon(
              imageVector =
                if (selectedTab == 1) Icons.Rounded.Analytics else Icons.Outlined.Analytics,
              contentDescription = null,
            )
          },
          label = { Text("Analytics") },
          modifier = Modifier.testTag("nav_tab_analytics"),
        )
      }
    },
  ) { innerPadding ->
    if (selectedTab == 0) {
      Column(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      ) {
        HomeHeaderAndSearch(
          stats = stats,
          searchQuery = searchQuery,
          selectedStatusFilter = selectedStatusFilter,
          onQueryChange = viewModel::updateSearchQuery,
          onToggleStatusFilter = viewModel::toggleStatusFilter,
          onClearAll = viewModel::clearSearchAndFilters,
          onOpenExport = { showExportSheet = true },
        )

        if (isSearching) {
          SearchResultsList(
            results = searchResults,
            onToggleTask = { id, checked -> viewModel.toggleTaskCompleted(id, checked) },
            onTaskClick = { editingTaskContext = it },
            onDeleteTask = { deletingTask = it },
            onClearSearch = viewModel::clearSearchAndFilters,
          )
        } else {
          CategoryBoxesGrid(
            categories = categories,
            onOpenCategory = onOpenCategory,
            onEditCategory = { editingCategory = it },
            onDeleteCategory = { deletingCategory = it },
            onAddCategoryClick = { showAddCategoryDialog = true },
          )
        }
      }
    } else {
      AnalyticsContent(
        state = analyticsState,
        onSelectFilter = viewModel::setAnalyticsFilter,
        onOpenExport = { showExportSheet = true },
        onOpenCategory = onOpenCategory,
        modifier = Modifier.padding(innerPadding),
      )
    }
  }
}

@Composable
private fun HomeHeaderAndSearch(
  stats: HomeStats,
  searchQuery: String,
  selectedStatusFilter: TaskStatus?,
  onQueryChange: (String) -> Unit,
  onToggleStatusFilter: (TaskStatus) -> Unit,
  onClearAll: () -> Unit,
  onOpenExport: () -> Unit,
) {
  val isDark = isSystemInDarkTheme()

  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.displaySmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "${stats.pendingCount} pending · ${stats.completedCount} done",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = stringResource(R.string.on_device_badge),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        IconButton(
          onClick = onOpenExport,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("home_export_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.FileDownload,
            contentDescription = "Export data",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    OutlinedTextField(
      value = searchQuery,
      onValueChange = onQueryChange,
      placeholder = {
        Text(
          text = stringResource(R.string.search_placeholder),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      },
      leadingIcon = {
        Icon(
          imageVector = Icons.Rounded.Search,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
      trailingIcon = {
        if (searchQuery.isNotEmpty() || selectedStatusFilter != null) {
          IconButton(
            onClick = onClearAll,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_search_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.clear_search),
            )
          }
        }
      },
      singleLine = true,
      shape = RoundedCornerShape(18.dp),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surface,
          unfocusedContainerColor = MaterialTheme.colorScheme.surface,
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
      modifier = Modifier.fillMaxWidth().testTag("home_search_bar"),
    )

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      val filterStatuses =
        listOf(
          Triple(TaskStatus.WAITING_FOR_ME, stats.waitingForMeCount, "Waiting for me"),
          Triple(
            TaskStatus.WAITING_FOR_SOMEONE_ELSE,
            stats.waitingForOthersCount,
            "Waiting for others",
          ),
          Triple(TaskStatus.NOT_ABLE_TO_EXECUTE, stats.unableCount, "Not able to execute"),
        )
      filterStatuses.forEach { (status, count, shortLabel) ->
        val isSelected = selectedStatusFilter == status
        val (bg, fg, icon) = statusVisuals(status, isDark)
        FilterChip(
          selected = isSelected,
          onClick = { onToggleStatusFilter(status) },
          label = { Text("$shortLabel ($count)") },
          leadingIcon = {
            Icon(
              imageVector = icon,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = bg,
              selectedLabelColor = fg,
              selectedLeadingIconColor = fg,
            ),
          modifier = Modifier.testTag("home_status_filter_${status.name}"),
        )
      }
    }
  }
}

@Composable
private fun CategoryBoxesGrid(
  categories: List<CategorySummary>,
  onOpenCategory: (Long) -> Unit,
  onEditCategory: (CategoryEntity) -> Unit,
  onDeleteCategory: (CategoryEntity) -> Unit,
  onAddCategoryClick: () -> Unit,
) {
  LazyVerticalGrid(
    columns = GridCells.Adaptive(minSize = 156.dp),
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
    horizontalArrangement = Arrangement.spacedBy(14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item(span = { GridItemSpan(maxLineSpan) }) {
      Text(
        text = stringResource(R.string.categories_heading),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(bottom = 2.dp),
      )
    }

    items(categories, key = { it.category.id }) { summary ->
      CategoryBoxCard(
        summary = summary,
        onClick = { onOpenCategory(summary.category.id) },
        onEditClick = { onEditCategory(summary.category) },
        onDeleteClick = { onDeleteCategory(summary.category) },
      )
    }

    item(key = "add_category_plus_box") {
      AddCategoryBox(onClick = onAddCategoryClick)
    }
  }
}

@Composable
private fun CategoryBoxCard(
  summary: CategorySummary,
  onClick: () -> Unit,
  onEditClick: () -> Unit,
  onDeleteClick: () -> Unit,
) {
  val isDark = isSystemInDarkTheme()
  val swatch = TaskColorPalette.getSwatch(summary.category.colorIndex)
  val cardTint = if (isDark) swatch.softDark else swatch.softLight
  val progress =
    if (summary.totalTasks > 0) summary.completedTasks.toFloat() / summary.totalTasks.toFloat()
    else 0f
  var showMenu by remember { mutableStateOf(false) }

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .aspectRatio(1f)
        .clip(MaterialTheme.shapes.large)
        .clickable(onClick = onClick)
        .testTag("category_box_${summary.category.id}"),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, swatch.accent.copy(alpha = if (isDark) 0.45f else 0.25f)),
    tonalElevation = 2.dp,
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(cardTint.copy(alpha = 0.65f), MaterialTheme.colorScheme.surface)
            )
          )
          .padding(16.dp)
    ) {
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Box(
            modifier =
              Modifier.size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(swatch.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = CategoryIcons.iconFor(summary.category.iconKey),
              contentDescription = null,
              tint = swatch.accent,
              modifier = Modifier.size(24.dp),
            )
          }

          Box {
            IconButton(
              onClick = { showMenu = true },
              modifier =
                Modifier.size(36.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("category_menu_button_${summary.category.id}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.more_options),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }
            DropdownMenu(
              expanded = showMenu,
              onDismissRequest = { showMenu = false },
            ) {
              DropdownMenuItem(
                text = { Text(stringResource(R.string.edit_category_title)) },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                onClick = {
                  showMenu = false
                  onEditClick()
                },
                modifier = Modifier.testTag("menu_edit_category_${summary.category.id}"),
              )
              DropdownMenuItem(
                text = {
                  Text(
                    text = stringResource(R.string.delete_category_action),
                    color = MaterialTheme.colorScheme.error,
                  )
                },
                leadingIcon = {
                  Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                  )
                },
                onClick = {
                  showMenu = false
                  onDeleteClick()
                },
                modifier = Modifier.testTag("menu_delete_category_${summary.category.id}"),
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = summary.category.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )

          val subInfo =
            buildString {
              append(
                if (summary.totalTasks == 0) "No tasks yet"
                else "${summary.pendingTasks} pending · ${summary.completedTasks} done"
              )
              if (summary.subCategoryCount > 0) {
                append(" · ${summary.subCategoryCount} sub")
              }
            }

          Text(
            text = subInfo,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )

          if (summary.totalTasks > 0) {
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
              progress = { progress },
              modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
              color = swatch.accent,
              trackColor = swatch.accent.copy(alpha = 0.16f),
            )
          }

          if (summary.waitingTasks > 0) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "${summary.waitingTasks} waiting / blocked",
              style = MaterialTheme.typography.labelSmall,
              color = swatch.accent,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AddCategoryBox(onClick: () -> Unit) {
  val strokeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
  val bgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .aspectRatio(1f)
        .clip(MaterialTheme.shapes.large)
        .background(bgColor)
        .clickable(onClick = onClick)
        .testTag("add_category_box"),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
      drawRoundRect(
        color = strokeColor,
        cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
        style =
          Stroke(
            width = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f),
          ),
      )
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.padding(16.dp),
    ) {
      Box(
        modifier =
          Modifier.size(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = stringResource(R.string.new_category_box),
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(28.dp),
        )
      }

      Text(
        text = stringResource(R.string.new_category_box),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
private fun SearchResultsList(
  results: List<TaskWithContext>,
  onToggleTask: (Long, Boolean) -> Unit,
  onTaskClick: (TaskWithContext) -> Unit,
  onDeleteTask: (TaskEntity) -> Unit,
  onClearSearch: () -> Unit,
) {
  if (results.isEmpty()) {
    Box(
      modifier = Modifier.fillMaxSize().padding(32.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.SearchOff,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(48.dp),
        )
        Text(
          text = stringResource(R.string.empty_search_title),
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = stringResource(R.string.empty_search_body),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onClearSearch) {
          Text(stringResource(R.string.clear_search))
        }
      }
    }
  } else {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${results.size} matching ${if (results.size == 1) "task" else "tasks"}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          TextButton(onClick = onClearSearch) { Text(stringResource(R.string.clear_search)) }
        }
      }

      items(results, key = { it.task.id }) { item ->
        val breadcrumb =
          if (item.subCategoryName != null) "${item.categoryName} › ${item.subCategoryName}"
          else item.categoryName

        TaskRowCard(
          task = item.task,
          categoryBreadcrumb = breadcrumb,
          onToggleCompleted = { checked -> onToggleTask(item.task.id, checked) },
          onClick = { onTaskClick(item) },
          onDelete = { onDeleteTask(item.task) },
        )
      }
    }
  }
}

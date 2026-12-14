package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.SubCategoryEntity
import com.example.data.SubCategorySection
import com.example.data.TaskEntity
import com.example.ui.TaskBoxViewModel
import com.example.ui.components.CategoryEditorDialog
import com.example.ui.components.DeleteCategoryConfirmDialog
import com.example.ui.components.DeleteSubCategoryConfirmDialog
import com.example.ui.components.DeleteTaskConfirmDialog
import com.example.ui.components.SubCategoryEditorDialog
import com.example.ui.components.TaskEditorSheet
import com.example.ui.components.TaskRowCard
import com.example.ui.theme.CategoryIcons
import com.example.ui.theme.TaskColorPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailScreen(
  categoryId: Long,
  viewModel: TaskBoxViewModel,
  onBack: () -> Unit,
) {
  val detail by
    remember(categoryId) { viewModel.observeCategoryDetail(categoryId) }
      .collectAsStateWithLifecycle(initialValue = null)

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(Unit) {
    viewModel.snackbarEvents.collect { message -> snackbarHostState.showSnackbar(message) }
  }

  var showAddSubCategoryDialog by remember { mutableStateOf(false) }
  var editingSubCategory by remember { mutableStateOf<SubCategoryEntity?>(null) }
  var deletingSubCategory by remember { mutableStateOf<SubCategoryEntity?>(null) }
  var showEditCategoryDialog by remember { mutableStateOf(false) }
  var showDeleteCategoryConfirm by remember { mutableStateOf(false) }

  var showCreateTaskSheet by remember { mutableStateOf(false) }
  var createTaskInitialSubCategoryId by remember { mutableStateOf<Long?>(null) }
  var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
  var deletingTask by remember { mutableStateOf<TaskEntity?>(null) }

  val collapsedSubCategories = remember { mutableStateMapOf<Long, Boolean>() }

  val currentDetail = detail

  if (currentDetail != null) {
    val swatch = TaskColorPalette.getSwatch(currentDetail.category.colorIndex)
    val subCategories = currentDetail.subCategories.map { it.subCategory }

    if (showEditCategoryDialog) {
      CategoryEditorDialog(
        existingCategory = currentDetail.category,
        onDismiss = { showEditCategoryDialog = false },
        onSave = { name, colorIndex, iconKey ->
          viewModel.updateCategory(
            currentDetail.category.copy(name = name, colorIndex = colorIndex, iconKey = iconKey)
          )
          showEditCategoryDialog = false
        },
        onDelete = {
          showEditCategoryDialog = false
          viewModel.deleteCategory(currentDetail.category.id)
          onBack()
        },
      )
    }

    if (showDeleteCategoryConfirm) {
      DeleteCategoryConfirmDialog(
        categoryName = currentDetail.category.name,
        onDismiss = { showDeleteCategoryConfirm = false },
        onConfirm = {
          showDeleteCategoryConfirm = false
          viewModel.deleteCategory(currentDetail.category.id)
          onBack()
        },
      )
    }

    if (showAddSubCategoryDialog) {
      SubCategoryEditorDialog(
        onDismiss = { showAddSubCategoryDialog = false },
        onSave = { name ->
          viewModel.addSubCategory(currentDetail.category.id, name)
          showAddSubCategoryDialog = false
        },
      )
    }

    editingSubCategory?.let { sub ->
      SubCategoryEditorDialog(
        existingSubCategory = sub,
        onDismiss = { editingSubCategory = null },
        onSave = { name ->
          viewModel.updateSubCategory(sub.copy(name = name))
          editingSubCategory = null
        },
        onDelete = {
          viewModel.deleteSubCategory(sub.id)
          editingSubCategory = null
        },
      )
    }

    deletingSubCategory?.let { sub ->
      DeleteSubCategoryConfirmDialog(
        subCategoryName = sub.name,
        onDismiss = { deletingSubCategory = null },
        onConfirm = {
          viewModel.deleteSubCategory(sub.id)
          deletingSubCategory = null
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

    if (showCreateTaskSheet) {
      TaskEditorSheet(
        existingTask = null,
        defaultColorIndex = currentDetail.category.colorIndex,
        availableSubCategories = subCategories,
        initialSubCategoryId = createTaskInitialSubCategoryId,
        onDismiss = { showCreateTaskSheet = false },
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
          viewModel.addTask(
            categoryId = currentDetail.category.id,
            subCategoryId = subCatId,
            name = name,
            isCompleted = isCompleted,
            description = desc,
            dueDate = dueDate,
            status = status,
            statusDescription = statusDesc,
            colorIndex = colorIdx,
            reminderEnabled = reminderEnabled,
            reminderTimeMillis = reminderTimeMillis,
            recurrence = recurrence,
          )
          showCreateTaskSheet = false
        },
      )
    }

    editingTask?.let { task ->
      TaskEditorSheet(
        existingTask = task,
        defaultColorIndex = task.colorIndex,
        availableSubCategories = subCategories,
        onDismiss = { editingTask = null },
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
            task.copy(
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
          editingTask = null
        },
        onDelete = {
          viewModel.deleteTask(task.id)
          editingTask = null
        },
      )
    }

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(swatch.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = CategoryIcons.iconFor(currentDetail.category.iconKey),
                  contentDescription = null,
                  tint = swatch.accent,
                  modifier = Modifier.size(20.dp),
                )
              }
              Text(
                text = currentDetail.category.name,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          },
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
              )
            }
          },
          actions = {
            IconButton(
              onClick = { showEditCategoryDialog = true },
              modifier =
                Modifier.minimumInteractiveComponentSize().testTag("edit_current_category_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.edit_category_title),
              )
            }
            IconButton(
              onClick = { showDeleteCategoryConfirm = true },
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("delete_current_category_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.delete_category_action),
                tint = MaterialTheme.colorScheme.error,
              )
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
            ),
        )
      },
    ) { innerPadding ->
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Button(
              onClick = {
                createTaskInitialSubCategoryId = null
                showCreateTaskSheet = true
              },
              colors = ButtonDefaults.buttonColors(containerColor = swatch.accent),
              modifier =
                Modifier.weight(1f).height(48.dp).testTag("add_direct_task_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.add_direct_task))
            }

            OutlinedButton(
              onClick = { showAddSubCategoryDialog = true },
              modifier =
                Modifier.weight(1f).height(48.dp).testTag("add_subcategory_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.CreateNewFolder,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.add_subcategory))
            }
          }
        }

        val isCompletelyEmpty =
          currentDetail.directTasks.isEmpty() && currentDetail.subCategories.isEmpty()

        if (isCompletelyEmpty) {
          item {
            Surface(
              shape = MaterialTheme.shapes.large,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            ) {
              Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.TaskAlt,
                  contentDescription = null,
                  tint = swatch.accent,
                  modifier = Modifier.size(44.dp),
                )
                Text(
                  text = stringResource(R.string.empty_category_title),
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = stringResource(R.string.empty_category_body),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        if (currentDetail.directTasks.isNotEmpty()) {
          item {
            Text(
              text = stringResource(R.string.direct_tasks_heading),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
              modifier = Modifier.padding(top = 4.dp),
            )
          }

          items(currentDetail.directTasks, key = { "direct_${it.id}" }) { task ->
            TaskRowCard(
              task = task,
              onToggleCompleted = { checked -> viewModel.toggleTaskCompleted(task.id, checked) },
              onClick = { editingTask = task },
              onDelete = { deletingTask = task },
            )
          }
        }

        if (currentDetail.subCategories.isNotEmpty()) {
          item {
            Text(
              text = stringResource(R.string.subcategories_heading),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
              modifier = Modifier.padding(top = 8.dp),
            )
          }

          items(currentDetail.subCategories, key = { "sub_${it.subCategory.id}" }) { section ->
            val isExpanded = !(collapsedSubCategories[section.subCategory.id] ?: false)
            SubCategoryBoxCard(
              section = section,
              accentColor = swatch.accent,
              isExpanded = isExpanded,
              onToggleExpand = {
                collapsedSubCategories[section.subCategory.id] = isExpanded
              },
              onAddTaskInside = {
                createTaskInitialSubCategoryId = section.subCategory.id
                showCreateTaskSheet = true
              },
              onEditSubCategory = { editingSubCategory = section.subCategory },
              onDeleteSubCategory = { deletingSubCategory = section.subCategory },
              onToggleTask = { taskId, checked ->
                viewModel.toggleTaskCompleted(taskId, checked)
              },
              onTaskClick = { editingTask = it },
              onDeleteTask = { deletingTask = it },
            )
          }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
      }
    }
  } else {
    Scaffold(
      modifier = Modifier.fillMaxSize(),
      contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.Center,
      ) {
        Text("Category not found", style = MaterialTheme.typography.bodyLarge)
      }
    }
  }
}

@Composable
private fun SubCategoryBoxCard(
  section: SubCategorySection,
  accentColor: Color,
  isExpanded: Boolean,
  onToggleExpand: () -> Unit,
  onAddTaskInside: () -> Unit,
  onEditSubCategory: () -> Unit,
  onDeleteSubCategory: () -> Unit,
  onToggleTask: (Long, Boolean) -> Unit,
  onTaskClick: (TaskEntity) -> Unit,
  onDeleteTask: (TaskEntity) -> Unit,
) {
  val isDark = isSystemInDarkTheme()
  val pendingCount = section.tasks.count { !it.isCompleted }
  var showMenu by remember { mutableStateOf(false) }

  Surface(
    shape = MaterialTheme.shapes.large,
    color =
      if (isDark) MaterialTheme.colorScheme.surface
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("subcategory_box_${section.subCategory.id}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggleExpand),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.FolderOpen,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(22.dp),
          )
          Column {
            Text(
              text = section.subCategory.name,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                if (section.tasks.isEmpty()) "No tasks yet"
                else "$pendingCount pending · ${section.tasks.size} total",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          TextButton(
            onClick = onAddTaskInside,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("add_task_in_sub_${section.subCategory.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Task")
          }

          Box {
            IconButton(
              onClick = { showMenu = true },
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("subcategory_menu_${section.subCategory.id}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.more_options),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }

            DropdownMenu(
              expanded = showMenu,
              onDismissRequest = { showMenu = false },
            ) {
              DropdownMenuItem(
                text = { Text(stringResource(R.string.edit_subcategory_title)) },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                onClick = {
                  showMenu = false
                  onEditSubCategory()
                },
                modifier = Modifier.testTag("menu_edit_sub_${section.subCategory.id}"),
              )
              DropdownMenuItem(
                text = {
                  Text(
                    text = stringResource(R.string.delete_subcategory_action),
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
                  onDeleteSubCategory()
                },
                modifier = Modifier.testTag("menu_delete_sub_${section.subCategory.id}"),
              )
            }
          }

          Icon(
            imageVector =
              if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = if (isExpanded) "Collapse" else "Expand",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      AnimatedVisibility(visible = isExpanded) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (section.tasks.isEmpty()) {
            Text(
              text = "Tap + Task to add an item inside ${section.subCategory.name}.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
          } else {
            section.tasks.forEach { task ->
              TaskRowCard(
                task = task,
                onToggleCompleted = { checked -> onToggleTask(task.id, checked) },
                onClick = { onTaskClick(task) },
                onDelete = { onDeleteTask(task) },
              )
            }
          }
        }
      }
    }
  }
}

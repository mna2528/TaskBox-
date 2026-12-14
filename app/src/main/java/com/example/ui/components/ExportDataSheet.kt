package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportDataSheet(
  totalCategories: Int,
  totalSubCategories: Int,
  totalTasks: Int,
  onBuildJson: () -> String,
  onBuildCsv: () -> String,
  onBuildSummary: () -> String,
  onExportCompleted: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

  val jsonSaveLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) {
        val success = runCatching {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(onBuildJson().toByteArray(Charsets.UTF_8))
          }
        }.isSuccess
        if (success) {
          onExportCompleted("Saved JSON backup")
          onDismiss()
        } else {
          onExportCompleted("Could not save JSON file")
        }
      }
    }

  val csvSaveLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
      if (uri != null) {
        val success = runCatching {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(onBuildCsv().toByteArray(Charsets.UTF_8))
          }
        }.isSuccess
        if (success) {
          onExportCompleted("Saved CSV spreadsheet")
          onDismiss()
        } else {
          onExportCompleted("Could not save CSV file")
        }
      }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Export Local Data",
        style = MaterialTheme.typography.titleLarge,
      )
      Text(
        text =
          "$totalCategories categories · $totalSubCategories sub-categories · $totalTasks tasks ready to export.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      ExportOptionCard(
        title = "Save JSON Backup (.json)",
        subtitle = "Full structured backup of categories, sub-categories, tasks, statuses & reminders",
        icon = Icons.Rounded.Code,
        onClick = { jsonSaveLauncher.launch("taskbox_backup_$dateStamp.json") },
        testTag = "export_json_button",
      )

      ExportOptionCard(
        title = "Save CSV Spreadsheet (.csv)",
        subtitle = "Open cleanly in Excel, Google Sheets, or LibreOffice Calc",
        icon = Icons.Rounded.TableChart,
        onClick = { csvSaveLauncher.launch("taskbox_tasks_$dateStamp.csv") },
        testTag = "export_csv_button",
      )

      ExportOptionCard(
        title = "Share Summary Text",
        subtitle = "Send a readable checklist summary via email, notes, or messaging",
        icon = Icons.Rounded.Share,
        onClick = {
          val sendIntent =
            Intent(Intent.ACTION_SEND).apply {
              type = "text/plain"
              putExtra(Intent.EXTRA_SUBJECT, "TaskBox Summary ($dateStamp)")
              putExtra(Intent.EXTRA_TEXT, onBuildSummary())
            }
          context.startActivity(Intent.createChooser(sendIntent, "Share TaskBox Summary"))
          onDismiss()
        },
        testTag = "share_summary_button",
      )

      Spacer(modifier = Modifier.height(4.dp))
      OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Text("Close")
      }
    }
  }
}

@Composable
private fun ExportOptionCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.medium)
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier =
          Modifier.size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Icon(
        imageVector = Icons.Rounded.FileDownload,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

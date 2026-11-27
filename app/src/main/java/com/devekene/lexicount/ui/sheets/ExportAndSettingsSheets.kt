package com.devekene.lexicount.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.TextSnippet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.devekene.lexicount.R
import com.devekene.lexicount.data.DocumentEntity
import com.devekene.lexicount.data.ExportFormat
import com.devekene.lexicount.data.SnapshotEntity
import com.devekene.lexicount.data.StarterTemplate
import com.devekene.lexicount.data.UserPreferences
import com.devekene.lexicount.domain.CountingRules
import com.devekene.lexicount.domain.EditorFontStyle
import com.devekene.lexicount.domain.ProjectCategory
import com.devekene.lexicount.domain.TextAnalyzer
import com.devekene.lexicount.domain.TextStatistics
import com.devekene.lexicount.ui.theme.TabularCounterStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportBottomSheet(
  document: DocumentEntity,
  statistics: TextStatistics,
  onDismiss: () -> Unit,
  onExportFormat: (format: ExportFormat, includeStats: Boolean, includeKeywords: Boolean) -> Unit,
  onShareSummary: () -> Unit,
  onCopyStatsSummary: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var includeStats by remember { mutableStateOf(true) }
  var includeKeywords by remember { mutableStateOf(true) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .navigationBarsPadding()
        .padding(bottom = 24.dp),
    ) {
      Text(
        text = stringResource(R.string.export_sheet_title),
        style = MaterialTheme.typography.headlineSmall,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = "${document.title} · ${TextAnalyzer.formatNumber(statistics.wordCount)} words",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(Modifier.height(16.dp))
      Card(
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = MaterialTheme.shapes.medium,
      ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
          RuleToggleRow(
            title = "Include Statistics Header",
            subtitle = "Embed word count, chars, read time & readability",
            checked = includeStats,
            onCheckedChange = { includeStats = it },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          RuleToggleRow(
            title = "Include Top Keywords",
            subtitle = "Append keyword frequency list in Markdown & HTML",
            checked = includeKeywords,
            onCheckedChange = { includeKeywords = it },
          )
        }
      }

      Spacer(Modifier.height(16.dp))
      Text(
        text = "SAVE DOCUMENT TO DEVICE",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )
      Spacer(Modifier.height(8.dp))

      val formatIcons = mapOf(
        ExportFormat.PDF to Icons.Outlined.PictureAsPdf,
        ExportFormat.MARKDOWN to Icons.Outlined.Description,
        ExportFormat.PLAIN_TEXT to Icons.Outlined.TextSnippet,
        ExportFormat.HTML to Icons.Outlined.Code,
        ExportFormat.CSV to Icons.Outlined.TableChart,
      )

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ExportFormat.entries.forEach { format ->
          ExportFormatRow(
            icon = formatIcons[format] ?: Icons.Outlined.Description,
            title = format.label,
            subtitle = format.description,
            testTag = "export_${format.extension}_btn",
            onClick = { onExportFormat(format, includeStats, includeKeywords) },
          )
        }
      }

      Spacer(Modifier.height(16.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onCopyStatsSummary,
          modifier = Modifier
            .weight(1f)
            .testTag("copy_stats_button"),
        ) {
          Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Copy Stats")
        }
        Button(
          onClick = onShareSummary,
          modifier = Modifier
            .weight(1f)
            .testTag("share_text_button"),
        ) {
          Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Share Draft")
        }
      }
    }
  }
}

@Composable
private fun ExportFormatRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  testTag: String,
  onClick: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier
      .fillMaxWidth()
      .testTag(testTag)
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(24.dp),
      )
      Spacer(Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RulesSettingsBottomSheet(
  preferences: UserPreferences,
  onDismiss: () -> Unit,
  onUpdateRules: ((CountingRules) -> CountingRules) -> Unit,
  onSelectFontStyle: (EditorFontStyle) -> Unit,
  onSelectFontSize: (Float) -> Unit,
  onUpdateDailyTarget: (Int) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val rules = preferences.countingRules

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .navigationBarsPadding()
        .padding(bottom = 28.dp),
    ) {
      Text(
        text = stringResource(R.string.rules_sheet_title),
        style = MaterialTheme.typography.headlineSmall,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = "Customize word boundaries, academic exclusions, and writing ergonomics.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(Modifier.height(16.dp))
      Text(
        text = "WORD COUNTING RULES",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )
      Spacer(Modifier.height(8.dp))

      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.medium,
      ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
          RuleToggleRow(
            title = "Exclude References / Bibliography",
            subtitle = "Stop primary word count at References or Works Cited heading",
            checked = rules.excludeReferencesSection,
            onCheckedChange = { v -> onUpdateRules { it.copy(excludeReferencesSection = v) } },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          RuleToggleRow(
            title = "Exclude In-Text Citations",
            subtitle = "Ignore APA/MLA (Author, 2024) and IEEE [1] brackets",
            checked = rules.excludeParentheticalCitations,
            onCheckedChange = { v -> onUpdateRules { it.copy(excludeParentheticalCitations = v) } },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          RuleToggleRow(
            title = "Split Hyphenated Words",
            subtitle = "Count \"well-known\" as 2 words instead of 1",
            checked = rules.splitHyphenatedWords,
            onCheckedChange = { v -> onUpdateRules { it.copy(splitHyphenatedWords = v) } },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          RuleToggleRow(
            title = "Count Standalone Numbers",
            subtitle = "Include digits like \"2026\" or \"42\" in word count",
            checked = rules.countNumbersAsWords,
            onCheckedChange = { v -> onUpdateRules { it.copy(countNumbersAsWords = v) } },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          RuleToggleRow(
            title = "Exclude URLs & Markdown Symbols",
            subtitle = "Ignore web links and formatting characters (#, **, >)",
            checked = rules.excludeUrls && rules.excludeMarkdownSyntax,
            onCheckedChange = { v ->
              onUpdateRules { it.copy(excludeUrls = v, excludeMarkdownSyntax = v) }
            },
          )
        }
      }

      Spacer(Modifier.height(18.dp))
      Text(
        text = "PACE & DAILY TARGET",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )
      Spacer(Modifier.height(8.dp))

      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.medium,
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Reading Speed", style = MaterialTheme.typography.titleSmall)
            Text(
              "${rules.readingWpm} wpm",
              style = TabularCounterStyle.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Slider(
            value = rules.readingWpm.toFloat(),
            onValueChange = { v -> onUpdateRules { it.copy(readingWpm = v.roundToInt()) } },
            valueRange = 140f..350f,
            steps = 20,
          )

          Spacer(Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Speaking Speed", style = MaterialTheme.typography.titleSmall)
            Text(
              "${rules.speakingWpm} wpm",
              style = TabularCounterStyle.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Slider(
            value = rules.speakingWpm.toFloat(),
            onValueChange = { v -> onUpdateRules { it.copy(speakingWpm = v.roundToInt()) } },
            valueRange = 80f..200f,
            steps = 11,
          )

          Spacer(Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Daily Word Target", style = MaterialTheme.typography.titleSmall)
            Text(
              "${TextAnalyzer.formatNumber(preferences.dailyWordTarget)} words",
              style = TabularCounterStyle.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.tertiary,
            )
          }
          Slider(
            value = preferences.dailyWordTarget.toFloat(),
            onValueChange = { v ->
              val snapped = ((v / 100f).roundToInt() * 100).coerceIn(200, 5000)
              onUpdateDailyTarget(snapped)
            },
            valueRange = 200f..5000f,
            steps = 47,
          )
        }
      }

      Spacer(Modifier.height(18.dp))
      Text(
        text = "EDITOR TYPOGRAPHY",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )
      Spacer(Modifier.height(8.dp))

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        EditorFontStyle.entries.forEach { style ->
          FilterChip(
            selected = preferences.editorFontStyle == style,
            onClick = { onSelectFontStyle(style) },
            label = { Text(style.label) },
          )
        }
      }

      Spacer(Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Editor Text Size", style = MaterialTheme.typography.titleSmall)
        Text(
          "${preferences.editorFontSizeSp.roundToInt()} sp",
          style = TabularCounterStyle,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Slider(
        value = preferences.editorFontSizeSp,
        onValueChange = onSelectFontSize,
        valueRange = 13f..23f,
        steps = 9,
      )
    }
  }
}

@Composable
private fun RuleToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onCheckedChange(!checked) }
      .padding(vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(text = title, style = MaterialTheme.typography.titleSmall)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SnapshotsBottomSheet(
  snapshots: List<SnapshotEntity>,
  onDismiss: () -> Unit,
  onSaveCheckpoint: (String) -> Unit,
  onRestoreSnapshot: (SnapshotEntity) -> Unit,
  onDeleteSnapshot: (Long) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var label by remember { mutableStateOf("") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .navigationBarsPadding()
        .padding(bottom = 24.dp),
    ) {
      Text("Revision Checkpoints", style = MaterialTheme.typography.headlineSmall)
      Spacer(Modifier.height(4.dp))
      Text(
        "Capture a snapshot before major edits so you can compare counts or restore anytime.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(Modifier.height(14.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = label,
          onValueChange = { label = it },
          label = { Text("Checkpoint label") },
          placeholder = { Text("e.g., First draft complete") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        Button(
          onClick = {
            onSaveCheckpoint(label.ifBlank { "Checkpoint #${snapshots.size + 1}" })
            label = ""
          },
          modifier = Modifier.testTag("save_checkpoint_button"),
        ) {
          Icon(Icons.Outlined.BookmarkAdded, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Save")
        }
      }

      Spacer(Modifier.height(16.dp))
      if (snapshots.isEmpty()) {
        Text(
          text = "No checkpoints saved for this draft yet.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 20.dp),
        )
      } else {
        Column(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
          snapshots.forEach { snap ->
            val dateStr = remember(snap.createdAt) {
              SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()).format(Date(snap.createdAt))
            }
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(snap.label, style = MaterialTheme.typography.titleSmall)
                  Text(
                    "${TextAnalyzer.formatNumber(snap.wordCount)} words · ${TextAnalyzer.formatNumber(snap.charCount)} chars · $dateStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(onClick = { onRestoreSnapshot(snap) }) {
                  Icon(
                    Icons.Outlined.Restore,
                    contentDescription = "Restore checkpoint",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
                IconButton(onClick = { onDeleteSnapshot(snap.id) }) {
                  Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete checkpoint",
                    tint = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectEditorDialog(
  dialogTitle: String,
  initialTitle: String,
  initialCategory: ProjectCategory,
  initialWordGoal: Int,
  showTemplates: Boolean,
  confirmLabel: String,
  onDismiss: () -> Unit,
  onConfirm: (title: String, category: ProjectCategory, goal: Int, template: StarterTemplate) -> Unit,
) {
  var title by remember { mutableStateOf(initialTitle) }
  var category by remember { mutableStateOf(initialCategory) }
  var goalText by remember { mutableStateOf(initialWordGoal.toString()) }
  var selectedTemplate by remember { mutableStateOf(StarterTemplate.BLANK) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(dialogTitle, style = MaterialTheme.typography.headlineSmall) },
    text = {
      Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.verticalScroll(rememberScrollState()),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Project Title") },
          placeholder = { Text("e.g., Ethics of Urban AI") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("project_title_input"),
        )

        OutlinedTextField(
          value = goalText,
          onValueChange = { input -> goalText = input.filter { it.isDigit() } },
          label = { Text("Target Word Goal") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("project_goal_input"),
        )

        Text("Project Category", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ProjectCategory.entries.forEach { item ->
            FilterChip(
              selected = category == item,
              onClick = { category = item },
              label = { Text(item.shortLabel) },
            )
          }
        }

        if (showTemplates) {
          Text("Starter Structure", style = MaterialTheme.typography.labelLarge)
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StarterTemplate.entries.forEach { tpl ->
              FilterChip(
                selected = selectedTemplate == tpl,
                onClick = {
                  selectedTemplate = tpl
                  if (tpl != StarterTemplate.BLANK) {
                    category = tpl.category
                    goalText = tpl.defaultGoal.toString()
                  }
                },
                label = { Text(tpl.title) },
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val goal = goalText.toIntOrNull()?.coerceIn(50, 500000) ?: 1000
          onConfirm(title.ifBlank { "Untitled Draft" }, category, goal, selectedTemplate)
        },
        modifier = Modifier.testTag("confirm_project_dialog_btn"),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}

package com.devekene.lexicount.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.devekene.lexicount.R
import com.devekene.lexicount.data.DocumentEntity
import com.devekene.lexicount.data.DocumentExporter
import com.devekene.lexicount.data.ExportFormat
import com.devekene.lexicount.domain.TextAnalyzer
import com.devekene.lexicount.domain.TextStatistics
import com.devekene.lexicount.ui.screens.InsightsScreen
import com.devekene.lexicount.ui.screens.ProjectsScreen
import com.devekene.lexicount.ui.screens.WriteScreen
import com.devekene.lexicount.ui.sheets.ExportBottomSheet
import com.devekene.lexicount.ui.sheets.RulesSettingsBottomSheet
import com.devekene.lexicount.ui.sheets.SnapshotsBottomSheet
import com.devekene.lexicount.ui.theme.LexiCountTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab(
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  WRITE(R.string.nav_write, Icons.Filled.EditNote, Icons.Outlined.EditNote, "nav_write"),
  PROJECTS(R.string.nav_projects, Icons.Filled.FolderCopy, Icons.Outlined.FolderCopy, "nav_projects"),
  INSIGHTS(R.string.nav_insights, Icons.Filled.Insights, Icons.Outlined.Insights, "nav_insights"),
}

private data class PendingExportJob(
  val document: DocumentEntity,
  val stats: TextStatistics,
  val format: ExportFormat,
  val includeStats: Boolean,
  val includeKeywords: Boolean,
)

@Composable
fun LexiCountApp(
  viewModel: LexiViewModel = viewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  var currentTab by remember { mutableStateOf(AppTab.WRITE) }
  var exportTarget by remember { mutableStateOf<Pair<DocumentEntity, TextStatistics>?>(null) }
  var showRulesSheet by remember { mutableStateOf(false) }
  var showSnapshotsSheet by remember { mutableStateOf(false) }
  var pendingExportJob by remember { mutableStateOf<PendingExportJob?>(null) }

  if (currentTab != AppTab.WRITE) {
    BackHandler { currentTab = AppTab.WRITE }
  }

  val exportSuccessMsg = stringResource(R.string.export_success)
  val exportErrorMsg = stringResource(R.string.error_export_failed)
  val importErrorMsg = stringResource(R.string.error_import_failed)
  val copiedMsg = stringResource(R.string.copied_to_clipboard)

  fun handleCreateDocumentResult(uri: android.net.Uri?) {
    val job = pendingExportJob
    pendingExportJob = null
    if (uri == null || job == null) return
    scope.launch {
      val bytes = withContext(Dispatchers.Default) {
        when (job.format) {
          ExportFormat.PDF -> DocumentExporter.buildPdfBytes(
            document = job.document,
            stats = job.stats,
            includeStats = job.includeStats,
          )
          ExportFormat.MARKDOWN -> DocumentExporter.buildMarkdown(
            document = job.document,
            stats = job.stats,
            includeStats = job.includeStats,
            includeKeywords = job.includeKeywords,
          ).toByteArray(Charsets.UTF_8)
          ExportFormat.PLAIN_TEXT -> DocumentExporter.buildPlainText(
            document = job.document,
            stats = job.stats,
            includeStats = job.includeStats,
          ).toByteArray(Charsets.UTF_8)
          ExportFormat.HTML -> DocumentExporter.buildHtml(
            document = job.document,
            stats = job.stats,
            includeStats = job.includeStats,
            includeKeywords = job.includeKeywords,
          ).toByteArray(Charsets.UTF_8)
          ExportFormat.CSV -> DocumentExporter.buildCsv(
            document = job.document,
            stats = job.stats,
          ).toByteArray(Charsets.UTF_8)
        }
      }
      val result = withContext(Dispatchers.IO) {
        DocumentExporter.writeBytesToUri(context, uri, bytes)
      }
      snackbarHostState.showSnackbar(
        if (result.isSuccess) exportSuccessMsg else exportErrorMsg
      )
    }
  }

  val pdfExportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument(ExportFormat.PDF.mimeType),
    onResult = ::handleCreateDocumentResult,
  )
  val mdExportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument(ExportFormat.MARKDOWN.mimeType),
    onResult = ::handleCreateDocumentResult,
  )
  val txtExportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument(ExportFormat.PLAIN_TEXT.mimeType),
    onResult = ::handleCreateDocumentResult,
  )
  val htmlExportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument(ExportFormat.HTML.mimeType),
    onResult = ::handleCreateDocumentResult,
  )
  val csvExportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument(ExportFormat.CSV.mimeType),
    onResult = ::handleCreateDocumentResult,
  )

  val importLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
    onResult = { uri ->
      if (uri != null) {
        scope.launch {
          val readResult = withContext(Dispatchers.IO) {
            DocumentExporter.readTextFromUri(context, uri)
          }
          readResult.onSuccess { (fileName, text) ->
            viewModel.importTextAsProject(fileName, text) {
              currentTab = AppTab.WRITE
            }
            snackbarHostState.showSnackbar("Imported \"$fileName\"")
          }.onFailure {
            snackbarHostState.showSnackbar(importErrorMsg)
          }
        }
      }
    },
  )

  fun triggerImport() {
    importLauncher.launch(arrayOf("text/plain", "text/markdown", "text/*"))
  }

  fun openExportForCurrentDraft() {
    scope.launch {
      viewModel.flushPendingSave()
      exportTarget = viewModel.currentSnapshotDocument() to state.statistics
    }
  }

  LexiCountTheme {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useRail = maxWidth >= 600.dp
      val showNavigation = !(state.isFocusMode && currentTab == AppTab.WRITE)

      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
          AnimatedVisibility(visible = showNavigation && !useRail) {
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
              AppTab.entries.forEach { tab ->
                val selected = currentTab == tab
                NavigationBarItem(
                  selected = selected,
                  onClick = { currentTab = tab },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = stringResource(tab.labelRes),
                    )
                  },
                  label = { Text(stringResource(tab.labelRes)) },
                  modifier = Modifier.testTag(tab.testTag),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          AnimatedVisibility(visible = showNavigation && useRail) {
            NavigationRail(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxHeight(),
            ) {
              Spacer(Modifier.weight(0.15f))
              AppTab.entries.forEach { tab ->
                val selected = currentTab == tab
                NavigationRailItem(
                  selected = selected,
                  onClick = { currentTab = tab },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = stringResource(tab.labelRes),
                    )
                  },
                  label = { Text(stringResource(tab.labelRes)) },
                  modifier = Modifier.testTag(tab.testTag),
                )
              }
              Spacer(Modifier.weight(1f))
            }
          }

          when (currentTab) {
            AppTab.WRITE -> WriteScreen(
              state = state,
              onTitleChange = viewModel::onTitleChanged,
              onContentChange = viewModel::onContentChanged,
              onSelectionChange = viewModel::onSelectionChanged,
              onCategoryChange = viewModel::updateActiveDocumentCategory,
              onWordGoalChange = viewModel::updateActiveDocumentWordGoal,
              onUndo = viewModel::undo,
              onRedo = viewModel::redo,
              onToggleFocusMode = viewModel::toggleFocusMode,
              onToggleFindReplace = viewModel::toggleFindReplace,
              onFindQueryChange = viewModel::updateFindQuery,
              onReplaceQueryChange = viewModel::updateReplaceQuery,
              onToggleCaseSensitive = viewModel::toggleFindCaseSensitive,
              onReplaceNext = {
                if (!viewModel.replaceNext()) {
                  scope.launch { snackbarHostState.showSnackbar("No matching text found") }
                }
              },
              onReplaceAll = {
                val replaced = viewModel.replaceAll()
                scope.launch { snackbarHostState.showSnackbar("Replaced $replaced occurrence(s)") }
              },
              onOpenExport = ::openExportForCurrentDraft,
              onOpenRules = { showRulesSheet = true },
              onOpenSnapshots = { showSnapshotsSheet = true },
              onImportFile = ::triggerImport,
              onInsertTemplate = viewModel::insertTemplateIntoCurrent,
              onClearDraft = viewModel::clearEditorContent,
              modifier = Modifier.weight(1f),
            )

            AppTab.PROJECTS -> ProjectsScreen(
              state = state,
              onOpenProject = { doc ->
                viewModel.openDocument(doc)
                currentTab = AppTab.WRITE
              },
              onCreateProject = { title, cat, goal, template ->
                viewModel.createNewProject(title, cat, goal, template) {
                  currentTab = AppTab.WRITE
                }
              },
              onEditProjectDetails = viewModel::updateProjectDetails,
              onTogglePin = viewModel::togglePinProject,
              onDuplicateProject = { doc ->
                viewModel.duplicateProject(doc)
                scope.launch { snackbarHostState.showSnackbar("Duplicated \"${doc.title}\"") }
              },
              onDeleteProject = { doc ->
                viewModel.deleteProject(doc)
                scope.launch {
                  val res = snackbarHostState.showSnackbar(
                    message = "Deleted \"${doc.title}\"",
                    actionLabel = "Undo",
                    duration = SnackbarDuration.Short,
                  )
                  if (res == SnackbarResult.ActionPerformed) {
                    viewModel.undoDeleteProject()
                  }
                }
              },
              onExportProject = { doc ->
                scope.launch {
                  val stats = withContext(Dispatchers.Default) {
                    TextAnalyzer.analyze(doc.content, state.preferences.countingRules)
                  }
                  exportTarget = doc to stats
                }
              },
              onOpenSnapshotsForProject = { doc ->
                viewModel.openDocument(doc)
                showSnapshotsSheet = true
              },
              onImportFile = ::triggerImport,
              onSearchQueryChange = viewModel::setSearchQuery,
              onCategoryFilterChange = viewModel::setCategoryFilter,
              onSortOrderChange = viewModel::setSortOrder,
              modifier = Modifier.weight(1f),
            )

            AppTab.INSIGHTS -> InsightsScreen(
              state = state,
              onOpenExport = ::openExportForCurrentDraft,
              onOpenRules = { showRulesSheet = true },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      exportTarget?.let { (doc, stats) ->
        ExportBottomSheet(
          document = doc,
          statistics = stats,
          onDismiss = { exportTarget = null },
          onExportFormat = { format, includeStats, includeKeywords ->
            exportTarget = null
            pendingExportJob = PendingExportJob(
              document = doc,
              stats = stats,
              format = format,
              includeStats = includeStats,
              includeKeywords = includeKeywords,
            )
            val fileName = DocumentExporter.sanitizedFileName(doc.title, format)
            when (format) {
              ExportFormat.PDF -> pdfExportLauncher.launch(fileName)
              ExportFormat.MARKDOWN -> mdExportLauncher.launch(fileName)
              ExportFormat.PLAIN_TEXT -> txtExportLauncher.launch(fileName)
              ExportFormat.HTML -> htmlExportLauncher.launch(fileName)
              ExportFormat.CSV -> csvExportLauncher.launch(fileName)
            }
          },
          onShareSummary = {
            exportTarget = null
            val textToShare = DocumentExporter.buildPlainText(doc, stats, includeStats = true)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
              type = "text/plain"
              putExtra(Intent.EXTRA_SUBJECT, doc.title)
              putExtra(Intent.EXTRA_TEXT, textToShare)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Share Draft"))
          },
          onCopyStatsSummary = {
            exportTarget = null
            val summary = DocumentExporter.buildShareSummary(doc, stats)
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("LexiCount Summary", summary))
            scope.launch { snackbarHostState.showSnackbar(copiedMsg) }
          },
        )
      }

      if (showRulesSheet) {
        RulesSettingsBottomSheet(
          preferences = state.preferences,
          onDismiss = { showRulesSheet = false },
          onUpdateRules = viewModel::updateCountingRules,
          onSelectFontStyle = viewModel::setEditorFontStyle,
          onSelectFontSize = viewModel::setEditorFontSize,
          onUpdateDailyTarget = viewModel::setDailyWordTarget,
        )
      }

      if (showSnapshotsSheet) {
        SnapshotsBottomSheet(
          snapshots = state.snapshots,
          onDismiss = { showSnapshotsSheet = false },
          onSaveCheckpoint = { label ->
            viewModel.saveCheckpoint(label)
            scope.launch { snackbarHostState.showSnackbar("Checkpoint saved") }
          },
          onRestoreSnapshot = { snap ->
            viewModel.restoreSnapshot(snap)
            showSnapshotsSheet = false
            currentTab = AppTab.WRITE
            scope.launch { snackbarHostState.showSnackbar("Restored \"${snap.label}\"") }
          },
          onDeleteSnapshot = viewModel::deleteSnapshot,
        )
      }
    }
  }
}

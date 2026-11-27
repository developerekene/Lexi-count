package com.devekene.lexicount.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devekene.lexicount.R
import com.devekene.lexicount.data.DocumentEntity
import com.devekene.lexicount.data.StarterTemplate
import com.devekene.lexicount.domain.ProjectCategory
import com.devekene.lexicount.domain.ProjectSortOrder
import com.devekene.lexicount.domain.TextAnalyzer
import com.devekene.lexicount.ui.LexiUiState
import com.devekene.lexicount.ui.components.GoalProgressBar
import com.devekene.lexicount.ui.sheets.ProjectEditorDialog
import com.devekene.lexicount.ui.theme.TabularCounterStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProjectsScreen(
  state: LexiUiState,
  onOpenProject: (DocumentEntity) -> Unit,
  onCreateProject: (title: String, category: ProjectCategory, goal: Int, template: StarterTemplate) -> Unit,
  onEditProjectDetails: (id: Long, title: String, category: ProjectCategory, goal: Int) -> Unit,
  onTogglePin: (DocumentEntity) -> Unit,
  onDuplicateProject: (DocumentEntity) -> Unit,
  onDeleteProject: (DocumentEntity) -> Unit,
  onExportProject: (DocumentEntity) -> Unit,
  onOpenSnapshotsForProject: (DocumentEntity) -> Unit,
  onImportFile: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onCategoryFilterChange: (ProjectCategory?) -> Unit,
  onSortOrderChange: (ProjectSortOrder) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showNewDialog by remember { mutableStateOf(false) }
  var editingDoc by remember { mutableStateOf<DocumentEntity?>(null) }
  var showSortMenu by remember { mutableStateOf(false) }

  val totalWords = remember(state.documents) {
    state.documents.sumOf { it.lastWordCount }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 820.dp),
    ) {
      // Top Studio Header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = "Writing Projects",
            style = MaterialTheme.typography.headlineMedium,
          )
          Text(
            text = "${state.documents.size} drafts · ${TextAnalyzer.formatNumber(totalWords)} total words",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          IconButton(
            onClick = onImportFile,
            modifier = Modifier.testTag("projects_import_btn"),
          ) {
            Icon(Icons.Outlined.FolderOpen, contentDescription = "Import file")
          }
          Box {
            IconButton(
              onClick = { showSortMenu = true },
              modifier = Modifier.testTag("projects_sort_btn"),
            ) {
              Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = "Sort projects")
            }
            DropdownMenu(
              expanded = showSortMenu,
              onDismissRequest = { showSortMenu = false },
            ) {
              ProjectSortOrder.entries.forEach { order ->
                DropdownMenuItem(
                  text = {
                    Text(
                      order.label,
                      fontWeight = if (state.sortOrder == order) FontWeight.Bold else FontWeight.Normal,
                    )
                  },
                  onClick = {
                    onSortOrderChange(order)
                    showSortMenu = false
                  },
                )
              }
            }
          }
        }
      }

      // Search Bar
      OutlinedTextField(
        value = state.searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text("Search essays, chapters, or notes…") },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        trailingIcon = {
          if (state.searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(Icons.Outlined.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .testTag("projects_search_input"),
      )

      Spacer(Modifier.height(10.dp))

      // Category Filter Chips
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = state.selectedCategoryFilter == null,
          onClick = { onCategoryFilterChange(null) },
          label = { Text("All (${state.documents.size})") },
        )
        ProjectCategory.entries.forEach { cat ->
          val count = state.documents.count { it.category == cat.name }
          FilterChip(
            selected = state.selectedCategoryFilter == cat,
            onClick = {
              onCategoryFilterChange(if (state.selectedCategoryFilter == cat) null else cat)
            },
            label = { Text("${cat.shortLabel} ($count)") },
          )
        }
      }

      Spacer(Modifier.height(8.dp))

      if (state.filteredDocuments.isEmpty()) {
        // Editorial Empty State with Generated Desk Artwork
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_writing_desk),
            contentDescription = "Writing desk illustration",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxWidth(0.78f)
              .height(176.dp)
              .clip(MaterialTheme.shapes.large),
          )
          Spacer(Modifier.height(20.dp))
          Text(
            text = if (state.documents.isEmpty()) {
              stringResource(R.string.empty_projects_title)
            } else {
              "No Matching Projects"
            },
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(8.dp))
          Text(
            text = if (state.documents.isEmpty()) {
              stringResource(R.string.empty_projects_subtitle)
            } else {
              "Try clearing your search or switching category filters."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(20.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { showNewDialog = true }) {
              Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("New Project")
            }
            OutlinedButton(onClick = onImportFile) {
              Text("Import File")
            }
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 6.dp,
            bottom = 96.dp,
          ),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(state.filteredDocuments, key = { it.id }) { doc ->
            ProjectCard(
              document = doc,
              isActive = doc.id == state.activeDocument?.id,
              onOpen = { onOpenProject(doc) },
              onTogglePin = { onTogglePin(doc) },
              onEditDetails = { editingDoc = doc },
              onDuplicate = { onDuplicateProject(doc) },
              onDelete = { onDeleteProject(doc) },
              onExport = { onExportProject(doc) },
              onOpenSnapshots = { onOpenSnapshotsForProject(doc) },
            )
          }
        }
      }
    }

    FloatingActionButton(
      onClick = { showNewDialog = true },
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(20.dp)
        .testTag("new_project_fab"),
    ) {
      Icon(Icons.Outlined.Add, contentDescription = "Create new writing project")
    }
  }

  if (showNewDialog) {
    ProjectEditorDialog(
      dialogTitle = "New Writing Project",
      initialTitle = "",
      initialCategory = ProjectCategory.ACADEMIC,
      initialWordGoal = 1500,
      showTemplates = true,
      confirmLabel = "Create",
      onDismiss = { showNewDialog = false },
      onConfirm = { title, cat, goal, template ->
        onCreateProject(title, cat, goal, template)
        showNewDialog = false
      },
    )
  }

  editingDoc?.let { target ->
    ProjectEditorDialog(
      dialogTitle = "Edit Project Details",
      initialTitle = target.title,
      initialCategory = ProjectCategory.fromStorage(target.category),
      initialWordGoal = target.wordGoal,
      showTemplates = false,
      confirmLabel = "Save",
      onDismiss = { editingDoc = null },
      onConfirm = { title, cat, goal, _ ->
        onEditProjectDetails(target.id, title, cat, goal)
        editingDoc = null
      },
    )
  }
}

@Composable
private fun ProjectCard(
  document: DocumentEntity,
  isActive: Boolean,
  onOpen: () -> Unit,
  onTogglePin: () -> Unit,
  onEditDetails: () -> Unit,
  onDuplicate: () -> Unit,
  onDelete: () -> Unit,
  onExport: () -> Unit,
  onOpenSnapshots: () -> Unit,
) {
  val category = ProjectCategory.fromStorage(document.category)
  var showMenu by remember { mutableStateOf(false) }

  val categoryBg = when (category) {
    ProjectCategory.ACADEMIC -> MaterialTheme.colorScheme.primaryContainer
    ProjectCategory.CREATIVE -> MaterialTheme.colorScheme.tertiaryContainer
    ProjectCategory.NOTES -> MaterialTheme.colorScheme.secondaryContainer
  }
  val categoryFg = when (category) {
    ProjectCategory.ACADEMIC -> MaterialTheme.colorScheme.onPrimaryContainer
    ProjectCategory.CREATIVE -> MaterialTheme.colorScheme.onTertiaryContainer
    ProjectCategory.NOTES -> MaterialTheme.colorScheme.onSecondaryContainer
  }

  val updatedText = remember(document.updatedAt) {
    SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()).format(Date(document.updatedAt))
  }

  Card(
    colors = CardDefaults.cardColors(
      containerColor = if (isActive) {
        MaterialTheme.colorScheme.surfaceContainer
      } else {
        MaterialTheme.colorScheme.surfaceContainerLow
      },
    ),
    border = BorderStroke(
      width = if (isActive) 1.5.dp else 1.dp,
      color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
    ),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("project_card_${document.id}")
      .clickable(onClick = onOpen),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = categoryBg,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = category.shortLabel,
            style = MaterialTheme.typography.labelSmall,
            color = categoryFg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        if (isActive) {
          Spacer(Modifier.width(8.dp))
          Surface(
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = "Active",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
        Spacer(Modifier.weight(1f))
        IconButton(
          onClick = onTogglePin,
          modifier = Modifier.size(40.dp),
        ) {
          Icon(
            imageVector = if (document.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
            contentDescription = if (document.isPinned) "Unpin project" else "Pin project",
            tint = if (document.isPinned) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
        Box {
          IconButton(
            onClick = { showMenu = true },
            modifier = Modifier.size(40.dp),
          ) {
            Icon(Icons.Outlined.MoreVert, contentDescription = "Project options")
          }
          DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
          ) {
            DropdownMenuItem(
              text = { Text("Edit Title & Goal") },
              leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
              onClick = {
                showMenu = false
                onEditDetails()
              },
            )
            DropdownMenuItem(
              text = { Text("Checkpoints") },
              leadingIcon = { Icon(Icons.Outlined.BookmarkAdded, contentDescription = null) },
              onClick = {
                showMenu = false
                onOpenSnapshots()
              },
            )
            DropdownMenuItem(
              text = { Text("Export") },
              leadingIcon = { Icon(Icons.Outlined.IosShare, contentDescription = null) },
              onClick = {
                showMenu = false
                onExport()
              },
            )
            DropdownMenuItem(
              text = { Text("Duplicate") },
              leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
              onClick = {
                showMenu = false
                onDuplicate()
              },
            )
            DropdownMenuItem(
              text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
              leadingIcon = {
                Icon(
                  Icons.Outlined.DeleteOutline,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                )
              },
              onClick = {
                showMenu = false
                onDelete()
              },
            )
          }
        }
      }

      Spacer(Modifier.height(8.dp))
      Text(
        text = document.title,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (document.content.isNotBlank()) {
        Spacer(Modifier.height(4.dp))
        Text(
          text = document.content.replace('\n', ' ').trim(),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(Modifier.height(12.dp))
      GoalProgressBar(current = document.lastWordCount, goal = document.wordGoal)
      Spacer(Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${TextAnalyzer.formatNumber(document.lastWordCount)} / ${TextAnalyzer.formatNumber(document.wordGoal)} words",
          style = TabularCounterStyle.copy(fontSize = 12.sp),
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = updatedText,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

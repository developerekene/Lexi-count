package com.devekene.lexicount.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.devekene.lexicount.data.DocumentEntity
import com.devekene.lexicount.data.LexiDatabase
import com.devekene.lexicount.data.PreferencesRepository
import com.devekene.lexicount.data.SnapshotEntity
import com.devekene.lexicount.data.StarterTemplate
import com.devekene.lexicount.data.UserPreferences
import com.devekene.lexicount.data.WritingActivityEntity
import com.devekene.lexicount.data.WritingRepository
import com.devekene.lexicount.domain.CountingRules
import com.devekene.lexicount.domain.EditorFontStyle
import com.devekene.lexicount.domain.ProjectCategory
import com.devekene.lexicount.domain.ProjectSortOrder
import com.devekene.lexicount.domain.SelectionStatistics
import com.devekene.lexicount.domain.TextAnalyzer
import com.devekene.lexicount.domain.TextStatistics
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DailyBarPoint(
  val dateIso: String,
  val dayLabel: String,
  val wordsWritten: Int,
  val isToday: Boolean,
)

data class FindReplaceState(
  val isVisible: Boolean = false,
  val query: String = "",
  val replacement: String = "",
  val caseSensitive: Boolean = false,
  val matchCount: Int = 0,
)

data class LexiUiState(
  val isLoading: Boolean = true,
  val activeDocument: DocumentEntity? = null,
  val editorTitle: String = "",
  val editorContent: String = "",
  val statistics: TextStatistics = TextStatistics(),
  val selectionStats: SelectionStatistics? = null,
  val documents: List<DocumentEntity> = emptyList(),
  val filteredDocuments: List<DocumentEntity> = emptyList(),
  val snapshots: List<SnapshotEntity> = emptyList(),
  val weeklyActivity: List<DailyBarPoint> = emptyList(),
  val todayWordsWritten: Int = 0,
  val currentStreakDays: Int = 0,
  val preferences: UserPreferences = UserPreferences(),
  val searchQuery: String = "",
  val selectedCategoryFilter: ProjectCategory? = null,
  val sortOrder: ProjectSortOrder = ProjectSortOrder.RECENT,
  val isFocusMode: Boolean = false,
  val findReplace: FindReplaceState = FindReplaceState(),
  val canUndo: Boolean = false,
  val canRedo: Boolean = false,
  val lastDeletedDocument: DocumentEntity? = null,
)

@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class LexiViewModel(application: Application) : AndroidViewModel(application) {

  private val dao = LexiDatabase.getInstance(application).lexiDao()
  private val repository = WritingRepository(dao)
  private val prefsRepository = PreferencesRepository(application)

  private val activeDocIdFlow = MutableStateFlow(-1L)
  private val editorTitleFlow = MutableStateFlow("")
  private val editorContentFlow = MutableStateFlow("")
  private val selectionStatsFlow = MutableStateFlow<SelectionStatistics?>(null)
  private val searchQueryFlow = MutableStateFlow("")
  private val categoryFilterFlow = MutableStateFlow<ProjectCategory?>(null)
  private val sortOrderFlow = MutableStateFlow(ProjectSortOrder.RECENT)
  private val focusModeFlow = MutableStateFlow(false)
  private val findVisibleFlow = MutableStateFlow(false)
  private val findQueryFlow = MutableStateFlow("")
  private val replaceQueryFlow = MutableStateFlow("")
  private val findCaseSensitiveFlow = MutableStateFlow(false)
  private val lastDeletedDocFlow = MutableStateFlow<DocumentEntity?>(null)

  private val undoStack = ArrayDeque<String>()
  private val redoStack = ArrayDeque<String>()
  private val canUndoFlow = MutableStateFlow(false)
  private val canRedoFlow = MutableStateFlow(false)
  private var lastUndoSnapshot = ""

  private val preferencesState = prefsRepository.preferencesFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = UserPreferences(),
  )

  private val activeDocEntityFlow = activeDocIdFlow
    .flatMapLatest { id ->
      if (id <= 0L) flowOf(null) else repository.observeDocument(id)
    }

  private val snapshotsFlow = activeDocIdFlow
    .flatMapLatest { id ->
      if (id <= 0L) flowOf(emptyList()) else repository.observeSnapshots(id)
    }

  private val statisticsFlow: StateFlow<TextStatistics> = combine(
    editorContentFlow,
    preferencesState.map { it.countingRules }.distinctUntilChanged(),
  ) { content, rules ->
    TextAnalyzer.analyze(content, rules)
  }
    .flowOn(Dispatchers.Default)
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = TextStatistics(),
    )

  private val findReplaceFlow = combine(
    findVisibleFlow,
    findQueryFlow,
    replaceQueryFlow,
    findCaseSensitiveFlow,
    editorContentFlow,
  ) { visible, query, replacement, caseSensitive, content ->
    val matches = if (visible && query.isNotEmpty()) {
      countOccurrences(content, query, caseSensitive)
    } else 0
    FindReplaceState(
      isVisible = visible,
      query = query,
      replacement = replacement,
      caseSensitive = caseSensitive,
      matchCount = matches,
    )
  }.flowOn(Dispatchers.Default)

  private val filteredDocsFlow = combine(
    repository.allDocuments,
    searchQueryFlow,
    categoryFilterFlow,
    sortOrderFlow,
  ) { docs, query, category, sort ->
    val trimmed = query.trim().lowercase()
    val filtered = docs.filter { doc ->
      val matchesCategory = category == null || doc.category == category.name
      val matchesQuery = trimmed.isEmpty() ||
        doc.title.lowercase().contains(trimmed) ||
        doc.content.lowercase().contains(trimmed)
      matchesCategory && matchesQuery
    }
    when (sort) {
      ProjectSortOrder.RECENT -> filtered.sortedWith(
        compareByDescending<DocumentEntity> { it.isPinned }.thenByDescending { it.updatedAt }
      )
      ProjectSortOrder.WORD_COUNT -> filtered.sortedWith(
        compareByDescending<DocumentEntity> { it.isPinned }.thenByDescending { it.lastWordCount }
      )
      ProjectSortOrder.TITLE -> filtered.sortedWith(
        compareByDescending<DocumentEntity> { it.isPinned }.thenBy { it.title.lowercase() }
      )
    }
  }

  private val activitySummaryFlow = repository.recentActivity.map { rows ->
    buildWeeklySummary(rows)
  }

  val uiState: StateFlow<LexiUiState> = combine(
    activeDocEntityFlow,
    editorTitleFlow,
    editorContentFlow,
    statisticsFlow,
    selectionStatsFlow,
    repository.allDocuments,
    filteredDocsFlow,
    snapshotsFlow,
    activitySummaryFlow,
    preferencesState,
    searchQueryFlow,
    categoryFilterFlow,
    sortOrderFlow,
    focusModeFlow,
    findReplaceFlow,
    canUndoFlow,
    canRedoFlow,
    lastDeletedDocFlow,
  ) { values ->
    @Suppress("UNCHECKED_CAST")
    val activeDoc = values[0] as DocumentEntity?
    val title = values[1] as String
    val content = values[2] as String
    val stats = values[3] as TextStatistics
    val selStats = values[4] as SelectionStatistics?
    val allDocs = values[5] as List<DocumentEntity>
    val filteredDocs = values[6] as List<DocumentEntity>
    val snaps = values[7] as List<SnapshotEntity>
    val activitySummary = values[8] as Triple<List<DailyBarPoint>, Int, Int>
    val prefs = values[9] as UserPreferences
    val search = values[10] as String
    val catFilter = values[11] as ProjectCategory?
    val sort = values[12] as ProjectSortOrder
    val focus = values[13] as Boolean
    val findState = values[14] as FindReplaceState
    val canUndo = values[15] as Boolean
    val canRedo = values[16] as Boolean
    val lastDeleted = values[17] as DocumentEntity?

    LexiUiState(
      isLoading = activeDoc == null && allDocs.isEmpty(),
      activeDocument = activeDoc,
      editorTitle = title,
      editorContent = content,
      statistics = stats,
      selectionStats = selStats,
      documents = allDocs,
      filteredDocuments = filteredDocs,
      snapshots = snaps,
      weeklyActivity = activitySummary.first,
      todayWordsWritten = activitySummary.second,
      currentStreakDays = activitySummary.third,
      preferences = prefs,
      searchQuery = search,
      selectedCategoryFilter = catFilter,
      sortOrder = sort,
      isFocusMode = focus,
      findReplace = findState,
      canUndo = canUndo,
      canRedo = canRedo,
      lastDeletedDocument = lastDeleted,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = LexiUiState(),
  )

  init {
    viewModelScope.launch {
      val prefs = prefsRepository.preferencesFlow.first()
      val preferredId = prefs.activeDocumentId
      val allDocs = repository.allDocuments.first()
      val targetDoc = allDocs.firstOrNull { it.id == preferredId }
        ?: allDocs.firstOrNull()
        ?: run {
          val newId = repository.ensureInitialDocument()
          dao.getDocumentById(newId)
        }
      if (targetDoc != null) {
        loadDocumentIntoEditor(targetDoc)
      }
    }

    // Debounced auto-save to Room while editing
    viewModelScope.launch {
      combine(editorTitleFlow, editorContentFlow) { t, c -> t to c }
        .debounce(450)
        .collect { (title, content) ->
          val current = activeDocEntityFlow.first() ?: return@collect
          if (current.title != title || current.content != content) {
            val rules = preferencesState.value.countingRules
            val stats = TextAnalyzer.analyze(content, rules)
            repository.saveDocumentEdits(
              document = current,
              newTitle = title,
              newContent = content,
              newWordCount = stats.wordCount,
              newCharCount = stats.charCountWithSpaces,
            )
          }
        }
    }
  }

  private fun loadDocumentIntoEditor(doc: DocumentEntity) {
    activeDocIdFlow.value = doc.id
    editorTitleFlow.value = doc.title
    editorContentFlow.value = doc.content
    selectionStatsFlow.value = null
    undoStack.clear()
    redoStack.clear()
    lastUndoSnapshot = doc.content
    canUndoFlow.value = false
    canRedoFlow.value = false
    viewModelScope.launch {
      prefsRepository.setActiveDocumentId(doc.id)
    }
  }

  fun onTitleChanged(newTitle: String) {
    editorTitleFlow.value = newTitle
  }

  fun onContentChanged(newContent: String) {
    val previous = editorContentFlow.value
    if (previous != newContent) {
      if (kotlin.math.abs(newContent.length - lastUndoSnapshot.length) >= 8 ||
        newContent.endsWith(" ") && !previous.endsWith(" ") ||
        newContent.endsWith("\n") && !previous.endsWith("\n")
      ) {
        pushUndoState(lastUndoSnapshot)
        lastUndoSnapshot = newContent
      }
      redoStack.clear()
      canRedoFlow.value = false
      editorContentFlow.value = newContent
    }
  }

  private fun pushUndoState(state: String) {
    if (undoStack.lastOrNull() == state) return
    if (undoStack.size >= 40) undoStack.removeFirst()
    undoStack.addLast(state)
    canUndoFlow.value = undoStack.isNotEmpty()
  }

  fun undo() {
    val current = editorContentFlow.value
    if (undoStack.isEmpty()) return
    val prev = undoStack.removeLast()
    redoStack.addLast(current)
    lastUndoSnapshot = prev
    editorContentFlow.value = prev
    canUndoFlow.value = undoStack.isNotEmpty()
    canRedoFlow.value = redoStack.isNotEmpty()
  }

  fun redo() {
    if (redoStack.isEmpty()) return
    val current = editorContentFlow.value
    val next = redoStack.removeLast()
    undoStack.addLast(current)
    lastUndoSnapshot = next
    editorContentFlow.value = next
    canUndoFlow.value = undoStack.isNotEmpty()
    canRedoFlow.value = redoStack.isNotEmpty()
  }

  fun onSelectionChanged(selectedText: String?) {
    if (selectedText.isNullOrEmpty()) {
      selectionStatsFlow.value = null
    } else {
      val rules = preferencesState.value.countingRules
      selectionStatsFlow.value = TextAnalyzer.analyzeSelection(selectedText, rules)
    }
  }

  fun clearEditorContent() {
    val current = editorContentFlow.value
    if (current.isNotEmpty()) {
      pushUndoState(current)
      lastUndoSnapshot = ""
      redoStack.clear()
      canRedoFlow.value = false
      editorContentFlow.value = ""
    }
  }

  fun insertTemplateIntoCurrent(template: StarterTemplate) {
    val current = editorContentFlow.value
    pushUndoState(current)
    val nextContent = if (current.isBlank()) template.sampleBody else "$current\n\n${template.sampleBody}"
    lastUndoSnapshot = nextContent
    editorContentFlow.value = nextContent
    viewModelScope.launch {
      val doc = activeDocEntityFlow.first() ?: return@launch
      repository.updateDocumentMetadata(
        id = doc.id,
        category = template.category,
        wordGoal = template.defaultGoal,
      )
    }
  }

  fun openDocument(doc: DocumentEntity) {
    viewModelScope.launch {
      flushPendingSave()
      loadDocumentIntoEditor(doc)
    }
  }

  fun createNewProject(
    title: String,
    category: ProjectCategory,
    wordGoal: Int,
    template: StarterTemplate = StarterTemplate.BLANK,
    onCreated: () -> Unit = {},
  ) {
    viewModelScope.launch {
      flushPendingSave()
      val newId = repository.createDocument(
        title = title,
        category = category,
        wordGoal = wordGoal,
        initialContent = template.sampleBody,
        rules = preferencesState.value.countingRules,
      )
      dao.getDocumentById(newId)?.let { loadDocumentIntoEditor(it) }
      onCreated()
    }
  }

  fun importTextAsProject(fileName: String, content: String, onImported: () -> Unit = {}) {
    viewModelScope.launch {
      flushPendingSave()
      val newId = repository.createDocument(
        title = fileName,
        category = ProjectCategory.ACADEMIC,
        wordGoal = 1500,
        initialContent = content,
        rules = preferencesState.value.countingRules,
      )
      dao.getDocumentById(newId)?.let { loadDocumentIntoEditor(it) }
      onImported()
    }
  }

  fun updateActiveDocumentCategory(category: ProjectCategory) {
    val id = activeDocIdFlow.value
    if (id <= 0L) return
    viewModelScope.launch {
      repository.updateDocumentMetadata(id = id, category = category)
    }
  }

  fun updateActiveDocumentWordGoal(goal: Int) {
    val id = activeDocIdFlow.value
    if (id <= 0L) return
    viewModelScope.launch {
      repository.updateDocumentMetadata(id = id, wordGoal = goal)
    }
  }

  fun updateProjectDetails(id: Long, title: String, category: ProjectCategory, wordGoal: Int) {
    viewModelScope.launch {
      repository.updateDocumentMetadata(
        id = id,
        title = title,
        category = category,
        wordGoal = wordGoal,
      )
      if (id == activeDocIdFlow.value) {
        editorTitleFlow.value = title.ifBlank { "Untitled Draft" }
      }
    }
  }

  fun togglePinProject(doc: DocumentEntity) {
    viewModelScope.launch {
      repository.updateDocumentMetadata(id = doc.id, isPinned = !doc.isPinned)
    }
  }

  fun duplicateProject(doc: DocumentEntity) {
    viewModelScope.launch {
      flushPendingSave()
      val copyId = repository.duplicateDocument(doc.id) ?: return@launch
      dao.getDocumentById(copyId)?.let { loadDocumentIntoEditor(it) }
    }
  }

  fun deleteProject(doc: DocumentEntity) {
    viewModelScope.launch {
      lastDeletedDocFlow.value = doc
      repository.deleteDocument(doc.id)
      if (doc.id == activeDocIdFlow.value) {
        val remaining = repository.allDocuments.first()
        val next = remaining.firstOrNull() ?: run {
          val freshId = repository.ensureInitialDocument()
          dao.getDocumentById(freshId)
        }
        if (next != null) {
          loadDocumentIntoEditor(next)
        }
      }
    }
  }

  fun undoDeleteProject() {
    val deleted = lastDeletedDocFlow.value ?: return
    lastDeletedDocFlow.value = null
    viewModelScope.launch {
      val restoredId = repository.restoreDocument(deleted)
      dao.getDocumentById(restoredId)?.let { loadDocumentIntoEditor(it) }
    }
  }

  fun saveCheckpoint(label: String) {
    viewModelScope.launch {
      flushPendingSave()
      val current = activeDocEntityFlow.first() ?: return@launch
      val stats = statisticsFlow.value
      repository.createSnapshot(
        document = current.copy(content = editorContentFlow.value),
        label = label,
        wordCount = stats.wordCount,
        charCount = stats.charCountWithSpaces,
      )
    }
  }

  fun restoreSnapshot(snapshot: SnapshotEntity) {
    pushUndoState(editorContentFlow.value)
    lastUndoSnapshot = snapshot.content
    editorContentFlow.value = snapshot.content
    redoStack.clear()
    canRedoFlow.value = false
  }

  fun deleteSnapshot(snapshotId: Long) {
    viewModelScope.launch {
      repository.deleteSnapshot(snapshotId)
    }
  }

  fun setSearchQuery(query: String) {
    searchQueryFlow.value = query
  }

  fun setCategoryFilter(category: ProjectCategory?) {
    categoryFilterFlow.value = category
  }

  fun setSortOrder(order: ProjectSortOrder) {
    sortOrderFlow.value = order
  }

  fun toggleFocusMode(enabled: Boolean) {
    focusModeFlow.value = enabled
  }

  fun toggleFindReplace(visible: Boolean) {
    findVisibleFlow.value = visible
  }

  fun updateFindQuery(query: String) {
    findQueryFlow.value = query
  }

  fun updateReplaceQuery(replacement: String) {
    replaceQueryFlow.value = replacement
  }

  fun toggleFindCaseSensitive() {
    findCaseSensitiveFlow.value = !findCaseSensitiveFlow.value
  }

  fun replaceNext(): Boolean {
    val query = findQueryFlow.value
    if (query.isEmpty()) return false
    val content = editorContentFlow.value
    val ignoreCase = !findCaseSensitiveFlow.value
    val idx = content.indexOf(query, ignoreCase = ignoreCase)
    if (idx < 0) return false

    pushUndoState(content)
    val replacement = replaceQueryFlow.value
    val updated = content.substring(0, idx) + replacement + content.substring(idx + query.length)
    lastUndoSnapshot = updated
    editorContentFlow.value = updated
    return true
  }

  fun replaceAll(): Int {
    val query = findQueryFlow.value
    if (query.isEmpty()) return 0
    val content = editorContentFlow.value
    val ignoreCase = !findCaseSensitiveFlow.value
    val count = countOccurrences(content, query, !ignoreCase)
    if (count == 0) return 0

    pushUndoState(content)
    val updated = content.replace(query, replaceQueryFlow.value, ignoreCase = ignoreCase)
    lastUndoSnapshot = updated
    editorContentFlow.value = updated
    return count
  }

  fun updateCountingRules(transform: (CountingRules) -> CountingRules) {
    viewModelScope.launch {
      prefsRepository.updateCountingRules(transform)
    }
  }

  fun setEditorFontStyle(style: EditorFontStyle) {
    viewModelScope.launch {
      prefsRepository.setEditorFontStyle(style)
    }
  }

  fun setEditorFontSize(sizeSp: Float) {
    viewModelScope.launch {
      prefsRepository.setEditorFontSize(sizeSp)
    }
  }

  fun setDailyWordTarget(target: Int) {
    viewModelScope.launch {
      prefsRepository.setDailyWordTarget(target)
    }
  }

  suspend fun flushPendingSave() {
    val current = activeDocEntityFlow.first() ?: return
    val title = editorTitleFlow.value
    val content = editorContentFlow.value
    if (current.title != title || current.content != content) {
      val stats = TextAnalyzer.analyze(content, preferencesState.value.countingRules)
      repository.saveDocumentEdits(
        document = current,
        newTitle = title,
        newContent = content,
        newWordCount = stats.wordCount,
        newCharCount = stats.charCountWithSpaces,
      )
    }
  }

  private fun countOccurrences(text: String, query: String, caseSensitive: Boolean): Int {
    if (query.isEmpty()) return 0
    var count = 0
    var index = 0
    val ignoreCase = !caseSensitive
    while (true) {
      val found = text.indexOf(query, startIndex = index, ignoreCase = ignoreCase)
      if (found < 0) break
      count++
      index = found + query.length
    }
    return count
  }

  private fun buildWeeklySummary(
    rows: List<WritingActivityEntity>,
  ): Triple<List<DailyBarPoint>, Int, Int> {
    val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
    val byDate = rows.associateBy { it.dateIso }

    val cal = Calendar.getInstance()
    val todayIso = isoFmt.format(cal.time)
    val points = mutableListOf<DailyBarPoint>()

    for (offset in 6 downTo 0) {
      val dayCal = Calendar.getInstance()
      dayCal.add(Calendar.DAY_OF_YEAR, -offset)
      val iso = isoFmt.format(dayCal.time)
      val label = dayFmt.format(dayCal.time).take(3)
      val words = byDate[iso]?.wordsWritten ?: 0
      points.add(
        DailyBarPoint(
          dateIso = iso,
          dayLabel = label,
          wordsWritten = words,
          isToday = iso == todayIso,
        )
      )
    }

    val todayWords = byDate[todayIso]?.wordsWritten ?: 0

    // Compute streak backwards from today (or yesterday if today is 0 so streak stays motivating)
    var streak = 0
    val streakCal = Calendar.getInstance()
    val firstCheckIso = isoFmt.format(streakCal.time)
    if ((byDate[firstCheckIso]?.wordsWritten ?: 0) == 0) {
      streakCal.add(Calendar.DAY_OF_YEAR, -1)
    }
    while (true) {
      val iso = isoFmt.format(streakCal.time)
      val count = byDate[iso]?.wordsWritten ?: 0
      if (count > 0) {
        streak++
        streakCal.add(Calendar.DAY_OF_YEAR, -1)
      } else {
        break
      }
    }

    return Triple(points, todayWords, streak)
  }

  fun currentSnapshotDocument(): DocumentEntity {
    val active = uiState.value.activeDocument
    return (active ?: DocumentEntity(
      title = editorTitleFlow.value.ifBlank { "Untitled Draft" },
      content = editorContentFlow.value,
      category = ProjectCategory.ACADEMIC.name,
    )).copy(
      title = editorTitleFlow.value.ifBlank { "Untitled Draft" },
      content = editorContentFlow.value,
      updatedAt = Date().time,
    )
  }
}

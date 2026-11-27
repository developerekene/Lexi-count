package com.devekene.lexicount.data

import com.devekene.lexicount.domain.CountingRules
import com.devekene.lexicount.domain.ProjectCategory
import com.devekene.lexicount.domain.TextAnalyzer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow

enum class StarterTemplate(
  val title: String,
  val description: String,
  val category: ProjectCategory,
  val defaultGoal: Int,
  val sampleBody: String,
) {
  BLANK(
    title = "Blank Document",
    description = "Clean canvas with no preset structure",
    category = ProjectCategory.NOTES,
    defaultGoal = 500,
    sampleBody = "",
  ),
  APA_ESSAY(
    title = "Academic Essay Outline",
    description = "Structured sections for thesis, arguments, and references",
    category = ProjectCategory.ACADEMIC,
    defaultGoal = 1500,
    sampleBody = """# Essay Title

## Abstract
Summarize your central research question, methodology, and primary conclusion in 150–250 words.

## Introduction
Introduce the broader context and narrow toward your thesis statement.

## Literature Review & Analysis
Develop key claims supported by peer-reviewed evidence (Author, Year).

## Conclusion
Synthesize your findings and articulate their implications for future inquiry.

## References
""",
  ),
  CREATIVE_SCENE(
    title = "Creative Story Scene",
    description = "Chapter header with narrative and dialogue scaffolding",
    category = ProjectCategory.CREATIVE,
    defaultGoal = 2000,
    sampleBody = """# Chapter One

Set the sensory atmosphere—light, sound, and immediate tension.

"Open with dialogue that reveals character intent," she said, glancing toward the rain-streaked window.

Build the turning point of the scene before closing on a resonant beat.
""",
  ),
}

class WritingRepository(private val dao: LexiDao) {

  val allDocuments: Flow<List<DocumentEntity>> = dao.observeAllDocuments()
  val recentActivity: Flow<List<WritingActivityEntity>> = dao.observeRecentActivity(14)

  fun observeDocument(id: Long): Flow<DocumentEntity?> = dao.observeDocumentById(id)

  fun observeSnapshots(documentId: Long): Flow<List<SnapshotEntity>> =
    dao.observeSnapshots(documentId)

  suspend fun ensureInitialDocument(): Long {
    val existing = dao.getMostRecentDocument()
    if (existing != null) return existing.id
    return dao.insertDocument(
      DocumentEntity(
        title = "Untitled Draft",
        content = "",
        category = ProjectCategory.ACADEMIC.name,
        wordGoal = 1000,
      )
    )
  }

  suspend fun createDocument(
    title: String,
    category: ProjectCategory,
    wordGoal: Int,
    initialContent: String = "",
    rules: CountingRules = CountingRules(),
  ): Long {
    val stats = TextAnalyzer.analyze(initialContent, rules)
    val now = System.currentTimeMillis()
    return dao.insertDocument(
      DocumentEntity(
        title = title.ifBlank { "Untitled Draft" },
        content = initialContent,
        category = category.name,
        wordGoal = wordGoal.coerceAtLeast(50),
        lastWordCount = stats.wordCount,
        lastCharCount = stats.charCountWithSpaces,
        createdAt = now,
        updatedAt = now,
      )
    )
  }

  suspend fun saveDocumentEdits(
    document: DocumentEntity,
    newTitle: String,
    newContent: String,
    newWordCount: Int,
    newCharCount: Int,
  ) {
    val wordDelta = (newWordCount - document.lastWordCount).coerceAtLeast(0)
    val updated = document.copy(
      title = newTitle.ifBlank { "Untitled Draft" },
      content = newContent,
      lastWordCount = newWordCount,
      lastCharCount = newCharCount,
      updatedAt = System.currentTimeMillis(),
    )
    dao.updateDocument(updated)
    if (wordDelta > 0) {
      recordWordsWritten(wordDelta)
    }
  }

  suspend fun updateDocumentMetadata(
    id: Long,
    title: String? = null,
    category: ProjectCategory? = null,
    wordGoal: Int? = null,
    isPinned: Boolean? = null,
  ) {
    val current = dao.getDocumentById(id) ?: return
    dao.updateDocument(
      current.copy(
        title = title?.ifBlank { "Untitled Draft" } ?: current.title,
        category = category?.name ?: current.category,
        wordGoal = wordGoal?.coerceAtLeast(50) ?: current.wordGoal,
        isPinned = isPinned ?: current.isPinned,
        updatedAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun duplicateDocument(sourceId: Long): Long? {
    val src = dao.getDocumentById(sourceId) ?: return null
    val now = System.currentTimeMillis()
    return dao.insertDocument(
      src.copy(
        id = 0L,
        title = "${src.title} (Copy)",
        isPinned = false,
        createdAt = now,
        updatedAt = now,
      )
    )
  }

  suspend fun deleteDocument(id: Long) {
    dao.deleteDocumentById(id)
  }

  suspend fun restoreDocument(document: DocumentEntity): Long {
    return dao.insertDocument(document.copy(id = 0L, updatedAt = System.currentTimeMillis()))
  }

  suspend fun createSnapshot(document: DocumentEntity, label: String, wordCount: Int, charCount: Int) {
    dao.insertSnapshot(
      SnapshotEntity(
        documentId = document.id,
        label = label.ifBlank { "Checkpoint" },
        content = document.content,
        wordCount = wordCount,
        charCount = charCount,
      )
    )
  }

  suspend fun deleteSnapshot(id: Long) {
    dao.deleteSnapshotById(id)
  }

  private suspend fun recordWordsWritten(deltaWords: Int) {
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val existing = dao.getActivityForDate(today)
    val updated = if (existing == null) {
      WritingActivityEntity(
        dateIso = today,
        wordsWritten = deltaWords,
        sessionsCount = 1,
        updatedAt = System.currentTimeMillis(),
      )
    } else {
      existing.copy(
        wordsWritten = existing.wordsWritten + deltaWords,
        sessionsCount = existing.sessionsCount + 1,
        updatedAt = System.currentTimeMillis(),
      )
    }
    dao.upsertActivity(updated)
  }
}

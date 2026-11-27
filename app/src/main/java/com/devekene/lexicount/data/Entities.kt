package com.devekene.lexicount.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "documents")
data class DocumentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val content: String,
  val category: String,
  val wordGoal: Int = 1000,
  val isPinned: Boolean = false,
  val lastWordCount: Int = 0,
  val lastCharCount: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "document_snapshots",
  foreignKeys = [
    ForeignKey(
      entity = DocumentEntity::class,
      parentColumns = ["id"],
      childColumns = ["documentId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("documentId")],
)
data class SnapshotEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val documentId: Long,
  val label: String,
  val content: String,
  val wordCount: Int,
  val charCount: Int,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "writing_activity")
data class WritingActivityEntity(
  @PrimaryKey val dateIso: String,
  val wordsWritten: Int = 0,
  val sessionsCount: Int = 0,
  val updatedAt: Long = System.currentTimeMillis(),
)

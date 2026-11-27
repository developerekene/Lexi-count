package com.devekene.lexicount.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LexiDao {
  @Query("SELECT * FROM documents ORDER BY isPinned DESC, updatedAt DESC")
  fun observeAllDocuments(): Flow<List<DocumentEntity>>

  @Query("SELECT * FROM documents WHERE id = :id")
  fun observeDocumentById(id: Long): Flow<DocumentEntity?>

  @Query("SELECT * FROM documents WHERE id = :id")
  suspend fun getDocumentById(id: Long): DocumentEntity?

  @Query("SELECT COUNT(*) FROM documents")
  suspend fun getDocumentCount(): Int

  @Query("SELECT * FROM documents ORDER BY isPinned DESC, updatedAt DESC LIMIT 1")
  suspend fun getMostRecentDocument(): DocumentEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDocument(document: DocumentEntity): Long

  @Update
  suspend fun updateDocument(document: DocumentEntity)

  @Query("DELETE FROM documents WHERE id = :id")
  suspend fun deleteDocumentById(id: Long)

  @Query("SELECT * FROM document_snapshots WHERE documentId = :documentId ORDER BY createdAt DESC")
  fun observeSnapshots(documentId: Long): Flow<List<SnapshotEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSnapshot(snapshot: SnapshotEntity): Long

  @Query("DELETE FROM document_snapshots WHERE id = :id")
  suspend fun deleteSnapshotById(id: Long)

  @Query("SELECT * FROM writing_activity ORDER BY dateIso DESC LIMIT :limit")
  fun observeRecentActivity(limit: Int = 14): Flow<List<WritingActivityEntity>>

  @Query("SELECT * FROM writing_activity WHERE dateIso = :dateIso")
  suspend fun getActivityForDate(dateIso: String): WritingActivityEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertActivity(activity: WritingActivityEntity)
}

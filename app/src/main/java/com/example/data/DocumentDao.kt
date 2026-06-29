package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    @Query("SELECT COUNT(*) FROM documents")
    suspend fun getDocumentCount(): Int

    @Query("SELECT * FROM documents WHERE isInTrash = 0 ORDER BY updatedAt DESC")
    fun getAllActiveDocuments(): Flow<List<Document>>

    @Query("SELECT * FROM documents WHERE isInTrash = 1 ORDER BY updatedAt DESC")
    fun getAllTrashDocuments(): Flow<List<Document>>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    fun getDocumentById(id: Int): Flow<Document?>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun getDocumentByIdSuspend(id: Int): Document?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: Document): Long

    @Update
    suspend fun updateDocument(document: Document): Int

    @Delete
    suspend fun deleteDocument(document: Document): Int

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteDocumentById(id: Int)

    // Snapshots (History Versions)
    @Query("SELECT * FROM document_snapshots WHERE documentId = :documentId ORDER BY timestamp DESC")
    fun getSnapshotsForDocument(documentId: Int): Flow<List<DocumentSnapshot>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: DocumentSnapshot): Long

    @Query("DELETE FROM document_snapshots WHERE documentId = :documentId")
    suspend fun deleteSnapshotsForDocument(documentId: Int)
}

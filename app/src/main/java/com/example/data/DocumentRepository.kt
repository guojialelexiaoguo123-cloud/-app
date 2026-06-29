package com.example.data

import kotlinx.coroutines.flow.Flow

class DocumentRepository(private val documentDao: DocumentDao) {
    val activeDocuments: Flow<List<Document>> = documentDao.getAllActiveDocuments()
    val trashDocuments: Flow<List<Document>> = documentDao.getAllTrashDocuments()

    fun getDocumentById(id: Int): Flow<Document?> = documentDao.getDocumentById(id)

    suspend fun getDocumentByIdSuspend(id: Int): Document? = documentDao.getDocumentByIdSuspend(id)

    suspend fun insertDocument(document: Document): Long {
        return documentDao.insertDocument(document)
    }

    suspend fun updateDocument(document: Document): Int {
        return documentDao.updateDocument(document)
    }

    suspend fun deleteDocument(document: Document): Int {
        return documentDao.deleteDocument(document)
    }

    suspend fun deleteDocumentById(id: Int) {
        documentDao.deleteDocumentById(id)
    }

    // Snapshots
    fun getSnapshotsForDocument(documentId: Int): Flow<List<DocumentSnapshot>> {
        return documentDao.getSnapshotsForDocument(documentId)
    }

    suspend fun createSnapshot(documentId: Int, content: String): Long {
        val snapshot = DocumentSnapshot(documentId = documentId, content = content)
        return documentDao.insertSnapshot(snapshot)
    }

    suspend fun deleteSnapshotsForDocument(documentId: Int) {
        documentDao.deleteSnapshotsForDocument(documentId)
    }
}

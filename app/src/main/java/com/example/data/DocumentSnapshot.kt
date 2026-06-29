package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "document_snapshots")
data class DocumentSnapshot(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val documentId: Int,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

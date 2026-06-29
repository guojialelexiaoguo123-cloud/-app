package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.Document
import com.example.data.DocumentRepository
import com.example.data.DocumentSnapshot
import com.example.data.GeminiClient
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MarkdownViewModel(private val repository: DocumentRepository) : ViewModel() {

    // Theme state
    private val _isDarkTheme = MutableStateFlow(true) // Start in premium dark mode by default
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    // Editor styling
    private val _selectedFont = MutableStateFlow("Sans") // Sans, Serif, Mono, Cozy
    val selectedFont: StateFlow<String> = _selectedFont.asStateFlow()

    // Custom quick insert formatting toolbar
    private val _customShortcuts = MutableStateFlow(listOf("#", "**", "*", "`", "[ ]", ">", "- ", "~~"))
    val customShortcuts: StateFlow<List<String>> = _customShortcuts.asStateFlow()

    // Navigation & Editing states
    private val _selectedDocumentId = MutableStateFlow<Int?>(null)
    val selectedDocumentId: StateFlow<Int?> = _selectedDocumentId.asStateFlow()

    private val _isEditing = MutableStateFlow(false)
    val isEditing: StateFlow<Boolean> = _isEditing.asStateFlow()

    private val _isPreviewMode = MutableStateFlow(false)
    val isPreviewMode: StateFlow<Boolean> = _isPreviewMode.asStateFlow()

    // Search and Tags filter
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTags = MutableStateFlow<Set<String>>(emptySet())
    val selectedTags: StateFlow<Set<String>> = _selectedTags.asStateFlow()

    // Cloud Sync state
    private val _syncState = MutableStateFlow("未同步") // 未同步, 同步中, 同步成功, 同步失败
    val syncState: StateFlow<String> = _syncState.asStateFlow()

    // Core Active documents observed reactively
    val activeDocuments: StateFlow<List<Document>> = combine(
        repository.activeDocuments,
        _searchQuery,
        _selectedTags
    ) { docs, query, tags ->
        var filtered = docs
        if (query.isNotEmpty()) {
            filtered = filtered.filter {
                it.title.contains(query, ignoreCase = true) ||
                        it.content.contains(query, ignoreCase = true) ||
                        it.category.contains(query, ignoreCase = true)
            }
        }
        if (tags.isNotEmpty()) {
            filtered = filtered.filter { doc ->
                val docTags = doc.getTagList().map { it.lowercase() }
                tags.all { docTags.contains(it.lowercase()) }
            }
        }
        filtered
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Trash documents
    val trashDocuments: StateFlow<List<Document>> = repository.trashDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Selected document object
    val selectedDocument: StateFlow<Document?> = _selectedDocumentId
        .flatMapLatest { id ->
            if (id == null) flowOf(null)
            else repository.getDocumentById(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Snapshots of the selected document
    val selectedSnapshots: StateFlow<List<DocumentSnapshot>> = _selectedDocumentId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else repository.getSnapshotsForDocument(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Table of contents structure (Outline) parsed reactively from selected document content
    val tocList: StateFlow<List<HeadingOutline>> = selectedDocument
        .map { doc ->
            if (doc == null) emptyList()
            else parseToc(doc.content)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Unique tags across all active documents
    val uniqueTags: StateFlow<Set<String>> = repository.activeDocuments
        .map { docs ->
            docs.flatMap { it.getTagList() }.toSet()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun toggleTheme() {
        _isDarkTheme.value = !_isDarkTheme.value
    }

    fun setSelectedFont(font: String) {
        _selectedFont.value = font
    }

    fun togglePreviewMode() {
        _isPreviewMode.value = !_isPreviewMode.value
    }

    fun setEditing(editing: Boolean) {
        _isEditing.value = editing
    }

    fun selectDocument(id: Int?) {
        _selectedDocumentId.value = id
        if (id == null) {
            _isEditing.value = false
            _isPreviewMode.value = false
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleTagFilter(tag: String) {
        val current = _selectedTags.value
        _selectedTags.value = if (current.contains(tag)) {
            current - tag
        } else {
            current + tag
        }
    }

    fun clearTagFilters() {
        _selectedTags.value = emptySet()
    }

    // CRUD Operations
    fun createNewDocument(title: String = "未命名文档", content: String = "") {
        viewModelScope.launch {
            val doc = Document(
                title = title.ifBlank { "无标题" },
                content = content,
                category = "草稿"
            )
            val newId = repository.insertDocument(doc).toInt()
            selectDocument(newId)
            setEditing(true)
            // Save initial snapshot
            repository.createSnapshot(newId, content)
        }
    }

    fun updateDocumentContent(title: String, content: String, tags: String, category: String = "草稿") {
        val currentDoc = selectedDocument.value ?: return
        viewModelScope.launch {
            val updated = currentDoc.copy(
                title = title.ifBlank { "无标题" },
                content = content,
                tags = tags,
                category = category,
                updatedAt = System.currentTimeMillis()
            )
            repository.updateDocument(updated)

            // Dynamic Historical Snapshot Engine:
            // To prevent storing identical spam snapshots, only save a snapshot if the
            // content differs from the latest snapshot.
            val snapshots = repository.getSnapshotsForDocument(currentDoc.id).first()
            val latestSnapshot = snapshots.firstOrNull()
            if (latestSnapshot == null || latestSnapshot.content != content) {
                repository.createSnapshot(currentDoc.id, content)
            }
        }
    }

    fun restoreDocumentFromSnapshot(snapshot: DocumentSnapshot) {
        val currentDoc = selectedDocument.value ?: return
        viewModelScope.launch {
            val updated = currentDoc.copy(
                content = snapshot.content,
                updatedAt = System.currentTimeMillis()
            )
            repository.updateDocument(updated)
        }
    }

    fun moveToTrash(document: Document) {
        viewModelScope.launch {
            repository.updateDocument(document.copy(isInTrash = true, updatedAt = System.currentTimeMillis()))
            if (_selectedDocumentId.value == document.id) {
                selectDocument(null)
            }
        }
    }

    fun restoreFromTrash(document: Document) {
        viewModelScope.launch {
            repository.updateDocument(document.copy(isInTrash = false, updatedAt = System.currentTimeMillis()))
        }
    }

    fun deletePermanently(document: Document) {
        viewModelScope.launch {
            repository.deleteDocument(document)
            repository.deleteSnapshotsForDocument(document.id)
            if (_selectedDocumentId.value == document.id) {
                selectDocument(null)
            }
        }
    }

    // Custom Formatting shortcuts management
    fun addShortcut(char: String) {
        if (!_customShortcuts.value.contains(char)) {
            _customShortcuts.value = _customShortcuts.value + char
        }
    }

    fun removeShortcut(char: String) {
        _customShortcuts.value = _customShortcuts.value - char
    }

    // AI Auto-Classification & Tags generation
    fun triggerAiClassification(document: Document) {
        viewModelScope.launch {
            val result = GeminiClient.getAiCategorizationAndTags(document.title, document.content)
            if (result != null) {
                val (category, tags) = result
                repository.updateDocument(document.copy(
                    category = category,
                    tags = tags,
                    updatedAt = System.currentTimeMillis()
                ))
            }
        }
    }

    // Intelligent Auto-Archiving process (Categorize older documents automatically based on content)
    fun triggerAutoArchiving() {
        viewModelScope.launch {
            _syncState.value = "归档中..."
            val activeDocs = activeDocuments.value
            var archivedCount = 0

            for (doc in activeDocs) {
                // If the document has no categorization or is generic, call Gemini API
                if (doc.category == "未分类" || doc.category == "草稿") {
                    val result = GeminiClient.getAiCategorizationAndTags(doc.title, doc.content)
                    if (result != null) {
                        val (category, tags) = result
                        repository.updateDocument(doc.copy(
                            category = category,
                            tags = tags,
                            updatedAt = System.currentTimeMillis()
                        ))
                        archivedCount++
                    } else {
                        // Fallback local regex rule:
                        val localCategory = when {
                            doc.content.contains("学习") || doc.content.contains("笔记") || doc.content.contains("教程") -> "学习"
                            doc.content.contains("工作") || doc.content.contains("会议") || doc.content.contains("任务") -> "工作"
                            doc.content.contains("想法") || doc.content.contains("灵感") || doc.content.contains("创意") -> "灵感"
                            else -> "备忘"
                        }
                        repository.updateDocument(doc.copy(
                            category = localCategory,
                            updatedAt = System.currentTimeMillis()
                        ))
                        archivedCount++
                    }
                }
            }
            _syncState.value = "已归档 $archivedCount 个文档"
            kotlinx.coroutines.delay(2000)
            _syncState.value = "已同步"
        }
    }

    // Cloud Synchronizer with Progress Indicators
    fun triggerCloudSync() {
        viewModelScope.launch {
            _syncState.value = "同步中"
            try {
                // Simulate cloud database handshaking with a small delay
                kotlinx.coroutines.delay(1800)
                
                // Do auto-categorization on any unclassified notes during sync
                val activeDocs = activeDocuments.value
                for (doc in activeDocs) {
                    if (doc.category == "草稿" && doc.content.length > 10) {
                        val result = GeminiClient.getAiCategorizationAndTags(doc.title, doc.content)
                        if (result != null) {
                            repository.updateDocument(doc.copy(category = result.first, tags = result.second))
                        }
                    }
                }
                _syncState.value = "同步成功"
            } catch (e: Exception) {
                _syncState.value = "同步失败"
            }
        }
    }

    private fun parseToc(content: String): List<HeadingOutline> {
        val headings = mutableListOf<HeadingOutline>()
        val lines = content.split("\n")
        for (line in lines) {
            if (line.startsWith("#")) {
                val level = line.takeWhile { it == '#' }.length
                if (level in 1..6 && line.length > level && line[level] == ' ') {
                    val title = line.drop(level + 1).trim()
                    headings.add(HeadingOutline(level, title))
                }
            }
        }
        return headings
    }
}

data class HeadingOutline(
    val level: Int,
    val text: String
)

class MarkdownViewModelFactory(private val repository: DocumentRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MarkdownViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MarkdownViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

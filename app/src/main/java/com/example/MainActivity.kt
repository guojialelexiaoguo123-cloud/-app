package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.data.AppDatabase
import com.example.data.Document
import com.example.data.DocumentRepository
import com.example.ui.screens.MainScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MarkdownViewModel
import com.example.ui.viewmodel.MarkdownViewModelFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Setup edge-to-edge
        enableEdgeToEdge()

        // Setup Room Database & Repository
        val database = AppDatabase.getDatabase(this)
        val repository = DocumentRepository(database.documentDao())

        // Insert startup guide sample markdown on first launch
        lifecycleScope.launch {
            val databaseEmpty = database.documentDao().getDocumentCount() == 0
            if (databaseEmpty) {
                insertStarterGuide(repository)
            }
        }

        // Create ViewModel
        val factory = MarkdownViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, factory)[MarkdownViewModel::class.java]

        setContent {
            val isDark by viewModel.isDarkTheme.collectAsState()
            
            MyApplicationTheme(darkTheme = isDark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = androidx.compose.ui.graphics.Color.Transparent
                ) {
                    MainScreen(viewModel = viewModel)
                }
            }
        }
    }

    private suspend fun insertStarterGuide(repository: DocumentRepository) {
        val guide = Document(
            title = "欢迎使用 GlassMD 编辑器",
            content = """
# 欢迎来到 GlassMD 🎨

GlassMD 是一款极简、优雅的 **MIUIX 液态玻璃风格** Markdown 编辑器。在这里，您可以体验到最流畅的文字创作，最直观的语法高亮，以及多样的自定义功能。

---

## ✨ 核心特性

- **液态玻璃 UI**: 灵动背景微光，柔和磨砂玻璃卡片与圆润 MIUIX 转角。
- **实时语法高亮**: 在编辑面板键入 markdown 符号时，即可自动且安全地呈现颜色和大小区别。
- **大纲目录导航**: 点击左上角大纲按钮，即可在智能标题目录中自由穿梭。
- **智能自动归档**: 配合强大的 AI 引擎或本地分类，自动为笔记赋予标签与分类。
- **PDF 极速导出**: 点击上方 "导出 PDF" 按钮，一键排版，快速分享高保真文档。
- **极致离线缓存**: 所有数据保存在本地 Room 数据库中，即便没有网络也绝对安全。

---

## 🛠️ Markdown 快速入门

### 1. 标题 (Headers)
使用 `#` 标记标题，支持 1-6 级标题：
# 一级标题
## 二级标题
### 三级标题

### 2. 文本强调
- **粗体**: 使用 `**粗体文字**` 
- *斜体*: 使用 `*斜体文字*`
- ~~删除线~~: 使用 `~~删除线内容~~`

### 3. 区块引用 (Blockquotes)
> 这是一个优雅的区块引用，通常用于突出重点警句。

### 4. 无序列表 (Lists)
- 探索新想法
- 设计液态微光效果
- 导出一份干净的 PDF 文档
            """.trimIndent(),
            category = "学习",
            tags = "入门,Markdown,教程"
        )
        val docId = repository.insertDocument(guide).toInt()
        repository.createSnapshot(docId, guide.content)
    }
}

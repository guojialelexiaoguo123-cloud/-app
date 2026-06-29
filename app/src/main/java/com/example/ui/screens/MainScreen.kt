package com.example.ui.screens

import android.text.format.DateFormat
import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Document
import com.example.data.DocumentSnapshot
import com.example.ui.components.GlassmorphicCard
import com.example.ui.editor.MarkdownVisualTransformation
import com.example.ui.editor.PdfExporter
import com.example.ui.viewmodel.HeadingOutline
import com.example.ui.viewmodel.MarkdownViewModel
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MarkdownViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val activeDocs by viewModel.activeDocuments.collectAsStateWithLifecycle()
    val trashDocs by viewModel.trashDocuments.collectAsStateWithLifecycle()
    val selectedDoc by viewModel.selectedDocument.collectAsStateWithLifecycle()
    val snapshots by viewModel.selectedSnapshots.collectAsStateWithLifecycle()
    val tocList by viewModel.tocList.collectAsStateWithLifecycle()
    val uniqueTags by viewModel.uniqueTags.collectAsStateWithLifecycle()
    val selectedTags by viewModel.selectedTags.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val selectedFont by viewModel.selectedFont.collectAsStateWithLifecycle()
    val isEditing by viewModel.isEditing.collectAsStateWithLifecycle()
    val isPreviewMode by viewModel.isPreviewMode.collectAsStateWithLifecycle()
    val shortcuts by viewModel.customShortcuts.collectAsStateWithLifecycle()

    var showTrashSheet by remember { mutableStateOf(false) }
    var showShortcutsDialog by remember { mutableStateOf(false) }
    var showFontDialog by remember { mutableStateOf(false) }
    var showTocDrawer by remember { mutableStateOf(false) }

    // Liquid Glass palette colors
    val themePrimary = if (isDark) Color(0xFF64B5F6) else Color(0xFF1E88E5)
    val themeSecondary = if (isDark) Color(0xFF81C784) else Color(0xFF43A047)
    val appBg = if (isDark) Color(0xFF0C0C0E) else Color(0xFFF6F8FA)
    val textPrimary = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    // Setup typography matching the user preference
    val textFontFamily = when (selectedFont) {
        "Serif" -> FontFamily.Serif
        "Mono" -> FontFamily.Monospace
        else -> FontFamily.SansSerif
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(appBg)
            .drawBehind {
                // Background Liquid Glass Glowing Orbs
                if (isDark) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x1F1E88E5), Color.Transparent),
                            center = Offset(size.width * 0.1f, size.height * 0.2f),
                            radius = size.width * 0.6f
                        ),
                        center = Offset(size.width * 0.1f, size.height * 0.2f),
                        radius = size.width * 0.6f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x1343A047), Color.Transparent),
                            center = Offset(size.width * 0.8f, size.height * 0.7f),
                            radius = size.width * 0.5f
                        ),
                        center = Offset(size.width * 0.8f, size.height * 0.7f),
                        radius = size.width * 0.5f
                    )
                } else {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x1564B5F6), Color.Transparent),
                            center = Offset(size.width * 0.2f, size.height * 0.1f),
                            radius = size.width * 0.6f
                        ),
                        center = Offset(size.width * 0.2f, size.height * 0.1f),
                        radius = size.width * 0.6f
                    )
                }
            }
    ) {
        val isMobile = maxWidth < 720.dp
        val scope = rememberCoroutineScope()
        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

        @Composable
        fun LeftPanel(panelModifier: Modifier) {
            Box(
                modifier = panelModifier
            ) {
                GlassmorphicCard(
                    modifier = Modifier.fillMaxSize(),
                    isDark = isDark
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        // Header / Title
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.EditNote,
                                    contentDescription = null,
                                    tint = themePrimary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "GlassMD",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary,
                                    fontFamily = FontFamily.SansSerif
                                )
                            }
                            // Theme toggle button
                            IconButton(
                                onClick = { viewModel.toggleTheme() },
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        if (isDark) Color(0x1AFFFFFF) else Color(0x0D000000),
                                        CircleShape
                                    )
                                    .testTag("theme_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = "切换主题",
                                    tint = if (isDark) Color(0xFFFFD54F) else Color(0xFF37474F)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Full-text Search Bar
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            placeholder = { Text("搜索文档、内容或分类...", fontSize = 14.sp) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                        Icon(Icons.Filled.Clear, contentDescription = "清除搜索", modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = themePrimary,
                                unfocusedBorderColor = if (isDark) Color(0x1AFFFFFF) else Color(0x1F000000)
                            ),
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 14.sp, color = textPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Smart tag cloud / Tag filter
                        if (uniqueTags.isNotEmpty()) {
                            Text(
                                text = "标签过滤",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = textSecondary,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 100.dp)
                                    .verticalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                uniqueTags.forEach { tag ->
                                    val isSelected = selectedTags.contains(tag)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSelected) themePrimary.copy(alpha = 0.25f)
                                                else if (isDark) Color(0x11FFFFFF)
                                                else Color(0x0A000000)
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (isSelected) themePrimary else Color.Transparent,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable { viewModel.toggleTagFilter(tag) }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "#$tag",
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) themePrimary else textSecondary
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        // Utility Actions (Sync & Auto-Archiving)
                        Text(
                            text = "云端与整理",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = textSecondary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Cloud Sync button
                            Button(
                                onClick = { viewModel.triggerCloudSync() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = themePrimary.copy(alpha = 0.15f),
                                    contentColor = themePrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sync_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudSync,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (syncState == "同步中") "同步中..." else "云同步",
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            // Auto archiving button
                            Button(
                                onClick = { viewModel.triggerAutoArchiving() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = themeSecondary.copy(alpha = 0.15f),
                                    contentColor = themeSecondary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("archive_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Inventory,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "智能归档", fontSize = 12.sp)
                                }
                            }
                        }

                        // Sync Status Pill
                        if (syncState.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            syncState.contains("成功") || syncState == "已同步" -> themeSecondary.copy(alpha = 0.1f)
                                            syncState.contains("失败") -> Color.Red.copy(alpha = 0.1f)
                                            else -> themePrimary.copy(alpha = 0.1f)
                                        }
                                    )
                                    .padding(vertical = 4.dp, horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = syncState,
                                    fontSize = 11.sp,
                                    color = when {
                                        syncState.contains("成功") || syncState == "已同步" -> themeSecondary
                                        syncState.contains("失败") -> Color.Red
                                        else -> themePrimary
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        // Sidebar Bottom: Trash bin and styling controls
                        HorizontalDivider(color = if (isDark) Color(0x1AFFFFFF) else Color(0x1F000000), modifier = Modifier.padding(vertical = 12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { showFontDialog = true },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Filled.FontDownload, contentDescription = "字体设置", tint = textPrimary)
                                }
                                IconButton(
                                    onClick = { showShortcutsDialog = true },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Filled.Keyboard, contentDescription = "快捷键设置", tint = textPrimary)
                                }
                            }

                            // Recycle Bin trigger
                            Button(
                                onClick = { showTrashSheet = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.Red.copy(alpha = 0.1f),
                                    contentColor = if (isDark) Color(0xFFEF5350) else Color(0xFFD32F2F)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("垃圾桶", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        @Composable
        fun CentralPanel(panelModifier: Modifier) {
            Column(
                modifier = panelModifier
                    .fillMaxHeight()
                    .padding(vertical = 16.dp, horizontal = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isMobile) {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Filled.Menu, contentDescription = "菜单", tint = textPrimary)
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = "所有文档 (${activeDocs.size})",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                    }

                    // NEW DOCUMENT button
                    IconButton(
                        onClick = { viewModel.createNewDocument() },
                        modifier = Modifier
                            .size(36.dp)
                            .background(themePrimary, CircleShape)
                            .testTag("create_document_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "新建文档", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Notes lazy list
                if (activeDocs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Outlined.EditNote,
                                contentDescription = null,
                                tint = textSecondary.copy(alpha = 0.4f),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("无匹配文档", fontSize = 14.sp, color = textSecondary)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(activeDocs, key = { it.id }) { doc ->
                            val isSelected = selectedDoc?.id == doc.id
                            
                            GlassmorphicCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.selectDocument(doc.id) }
                                    .testTag("doc_item_${doc.id}"),
                                cornerRadius = 18.dp,
                                isDark = isDark,
                                borderWidth = if (isSelected) 2.dp else 1.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isSelected) themePrimary.copy(alpha = 0.08f) else Color.Transparent)
                                        .padding(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = doc.title,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textPrimary,
                                            maxLines = 1,
                                            modifier = Modifier.weight(1f)
                                        )

                                        // Category Badge
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    when (doc.category) {
                                                        "工作" -> Color(0xFFCE93D8).copy(alpha = 0.2f)
                                                        "学习" -> Color(0xFF90CAF9).copy(alpha = 0.2f)
                                                        "生活" -> Color(0xFFA5D6A7).copy(alpha = 0.2f)
                                                        "灵感" -> Color(0xFFF48FB1).copy(alpha = 0.2f)
                                                        else -> Color(0xFFB0BEC5).copy(alpha = 0.2f)
                                                    }
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = doc.category,
                                                fontSize = 10.sp,
                                                color = when (doc.category) {
                                                    "工作" -> if (isDark) Color(0xFFE1BEE7) else Color(0xFF7B1FA2)
                                                    "学习" -> if (isDark) Color(0xFFBBDEFB) else Color(0xFF1976D2)
                                                    "生活" -> if (isDark) Color(0xFFC8E6C9) else Color(0xFF388E3C)
                                                    "灵感" -> if (isDark) Color(0xFFF8BBD0) else Color(0xFFC2185B)
                                                    else -> if (isDark) Color(0xFFECEFF1) else Color(0xFF455A64)
                                                },
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = if (doc.content.isBlank()) "空文档" else doc.content,
                                        fontSize = 12.sp,
                                        color = textSecondary,
                                        maxLines = 2,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Display tags for this item
                                    val docTags = doc.getTagList()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            docTags.take(3).forEach { tag ->
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(if (isDark) Color(0x11FFFFFF) else Color(0x0A000000))
                                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                                ) {
                                                    Text(text = "#$tag", fontSize = 9.sp, color = textSecondary)
                                                }
                                            }
                                        }

                                        // Actions inside card
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Call AI classification specifically for this document
                                            IconButton(
                                                onClick = { viewModel.triggerAiClassification(doc) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.AutoAwesome,
                                                    contentDescription = "AI智能归档",
                                                    tint = themeSecondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            
                                            // Move to Trash
                                            IconButton(
                                                onClick = { viewModel.moveToTrash(doc) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.Delete,
                                                    contentDescription = "移至垃圾桶",
                                                    tint = Color.Red.copy(alpha = 0.6f),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        @Composable
        fun RightPanel(panelModifier: Modifier) {
            Box(
                modifier = panelModifier
            ) {
                GlassmorphicCard(
                    modifier = Modifier.fillMaxSize(),
                    isDark = isDark
                ) {
                    if (selectedDoc == null) {
                        // Empty Editor Slate
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Outlined.EditCalendar,
                                    contentDescription = null,
                                    tint = textSecondary.copy(alpha = 0.3f),
                                    modifier = Modifier.size(80.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "选择或创建一个文档开始编辑",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "支持 Markdown 高亮、双屏预览与极速PDF导出",
                                    fontSize = 12.sp,
                                    color = textSecondary
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = { viewModel.createNewDocument() },
                                    colors = ButtonDefaults.buttonColors(containerColor = themePrimary)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("新建文档")
                                }
                            }
                        }
                    } else {
                        // Active Document Panel
                        val document = selectedDoc!!
                        var docTitle by remember(document.id) { mutableStateOf(document.title) }
                        var docTags by remember(document.id) { mutableStateOf(document.tags) }
                        var docCategory by remember(document.id) { mutableStateOf(document.category) }
                        var docContentState = remember { mutableStateOf(TextFieldValue(document.content)) }

                        // Keep the composable content state updated if document changes externally
                        LaunchedEffect(document.id) {
                            docContentState.value = TextFieldValue(document.content)
                        }

                        // Auto save content changes dynamically
                        val onContentChange: (TextFieldValue) -> Unit = { newTFV ->
                            docContentState.value = newTFV
                            viewModel.updateDocumentContent(docTitle, newTFV.text, docTags, docCategory)
                        }

                        val onTitleChange: (String) -> Unit = { newTitle ->
                            docTitle = newTitle
                            viewModel.updateDocumentContent(newTitle, docContentState.value.text, docTags, docCategory)
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                        ) {
                            // Top Control bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Left side: Outline/TOC Toggle
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isMobile) {
                                        IconButton(
                                            onClick = { viewModel.selectDocument(null) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ArrowBack,
                                                contentDescription = "返回列表",
                                                tint = textPrimary
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    IconButton(
                                        onClick = { showTocDrawer = !showTocDrawer },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.FormatListNumbered,
                                            contentDescription = "查看大纲目录",
                                            tint = if (showTocDrawer) themePrimary else textPrimary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isPreviewMode) "阅读预览" else "专注编辑",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textSecondary
                                    )
                                }

                                // Right side: Formatting tools, PDF export, Preview toggle
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Live history versions snap
                                    if (snapshots.isNotEmpty()) {
                                        Box {
                                            var showSnapshotsDropdown by remember { mutableStateOf(false) }
                                            IconButton(onClick = { showSnapshotsDropdown = true }) {
                                                Icon(Icons.Filled.History, contentDescription = "历史版本", tint = themePrimary)
                                            }
                                            DropdownMenu(
                                                expanded = showSnapshotsDropdown,
                                                onDismissRequest = { showSnapshotsDropdown = false },
                                                modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                                            ) {
                                                Text(
                                                    text = " 历史版本 (${snapshots.size})",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = textSecondary,
                                                    modifier = Modifier.padding(8.dp)
                                                )
                                                HorizontalDivider()
                                                snapshots.take(5).forEach { snap ->
                                                    DropdownMenuItem(
                                                        text = {
                                                            Column {
                                                                Text(
                                                                    text = DateFormat.format("MM-dd HH:mm:ss", snap.timestamp).toString(),
                                                                    fontSize = 13.sp,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                                Text(
                                                                    text = if (snap.content.length > 20) snap.content.take(20) + "..." else snap.content,
                                                                    fontSize = 11.sp,
                                                                    color = textSecondary
                                                                )
                                                            }
                                                        },
                                                        onClick = {
                                                            viewModel.restoreDocumentFromSnapshot(snap)
                                                            showSnapshotsDropdown = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // EXPORT TO PDF button
                                    Button(
                                        onClick = { PdfExporter.exportToPdfAndShare(context, document) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = themePrimary.copy(alpha = 0.15f),
                                            contentColor = themePrimary
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("export_pdf_button")
                                    ) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("导出PDF", fontSize = 12.sp)
                                    }

                                    // Preview / Edit toggles
                                    IconButton(
                                        onClick = { viewModel.togglePreviewMode() },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(
                                                if (isPreviewMode) themePrimary.copy(alpha = 0.2f) else Color.Transparent,
                                                CircleShape
                                            )
                                    ) {
                                        Icon(
                                            imageVector = if (isPreviewMode) Icons.Filled.Edit else Icons.Filled.Visibility,
                                            contentDescription = "切换预览模式",
                                            tint = if (isPreviewMode) themePrimary else textPrimary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Metadata row (Title & Category input)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Borderless Title Input
                                BasicTextField(
                                    value = docTitle,
                                    onValueChange = { onTitleChange(it) },
                                    textStyle = TextStyle(
                                        color = textPrimary,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.SansSerif
                                    ),
                                    cursorBrush = SolidColor(themePrimary),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("editor_title_input"),
                                    decorationBox = { innerTextField ->
                                        if (docTitle.isEmpty()) {
                                            Text(
                                                "在此输入标题...",
                                                color = textSecondary.copy(alpha = 0.5f),
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        innerTextField()
                                    }
                                )

                                // Category Dropdown Selection
                                Box {
                                    var expandedCategory by remember { mutableStateOf(false) }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isDark) Color(0x1AFFFFFF) else Color(0x0D000000))
                                            .clickable { expandedCategory = true }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(text = docCategory, fontSize = 12.sp, color = textPrimary, fontWeight = FontWeight.Bold)
                                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = textSecondary, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = expandedCategory,
                                        onDismissRequest = { expandedCategory = false }
                                    ) {
                                        listOf("工作", "学习", "生活", "灵感", "备忘", "草稿").forEach { cat ->
                                            DropdownMenuItem(
                                                text = { Text(cat) },
                                                onClick = {
                                                    docCategory = cat
                                                    viewModel.updateDocumentContent(docTitle, docContentState.value.text, docTags, cat)
                                                    expandedCategory = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // Tags Input field
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = textSecondary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                BasicTextField(
                                    value = docTags,
                                    onValueChange = {
                                        docTags = it
                                        viewModel.updateDocumentContent(docTitle, docContentState.value.text, it, docCategory)
                                    },
                                    textStyle = TextStyle(color = themePrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    cursorBrush = SolidColor(themePrimary),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    decorationBox = { innerTextField ->
                                        if (docTags.isEmpty()) {
                                            Text("添加标签（英文逗号分隔）...", color = textSecondary.copy(alpha = 0.5f), fontSize = 12.sp)
                                        }
                                        innerTextField()
                                    }
                                )
                            }

                            Divider(color = if (isDark) Color(0x12FFFFFF) else Color(0x0A000000), modifier = Modifier.padding(vertical = 8.dp))

                            // Outline TOC Panel Overlay
                            AnimatedVisibility(
                                visible = showTocDrawer,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isDark) Color(0x1FFFFFFF) else Color(0x0A000000))
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("智能目录大纲", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = themePrimary)
                                        IconButton(onClick = { showTocDrawer = false }, modifier = Modifier.size(16.dp)) {
                                            Icon(Icons.Filled.Close, contentDescription = "关闭", modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    if (tocList.isEmpty()) {
                                        Text("未检测到大纲标题 (使用 # 定义标题)", fontSize = 11.sp, color = textSecondary)
                                    } else {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            tocList.forEach { heading ->
                                                Text(
                                                    text = "${"  ".repeat(heading.level - 1)}• ${heading.text}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = textPrimary,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(if (isDark) Color(0x11FFFFFF) else Color(0x0D000000))
                                                        .clickable {
                                                            // Highlight or jump to heading
                                                            val idx = docContentState.value.text.indexOf(heading.text)
                                                            if (idx != -1) {
                                                                docContentState.value = TextFieldValue(
                                                                    text = docContentState.value.text,
                                                                    selection = androidx.compose.ui.text.TextRange(idx, idx + heading.text.length)
                                                                )
                                                            }
                                                        }
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Content Panel
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(vertical = 8.dp)
                            ) {
                                if (isPreviewMode) {
                                    // Markdown Preview Renderer (Clean styled layout)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                    ) {
                                        MarkdownPreview(
                                            content = docContentState.value.text,
                                            fontFamily = textFontFamily,
                                            textColor = textPrimary,
                                            accentColor = themePrimary
                                        )
                                    }
                                } else {
                                    // Plain markdown visual text editor with Real-Time formatting!
                                    BasicTextField(
                                        value = docContentState.value,
                                        onValueChange = onContentChange,
                                        textStyle = TextStyle(
                                            color = textPrimary,
                                            fontSize = 14.sp,
                                            fontFamily = textFontFamily,
                                            lineHeight = 22.sp
                                        ),
                                        cursorBrush = SolidColor(themePrimary),
                                        visualTransformation = MarkdownVisualTransformation(
                                            primaryColor = themePrimary,
                                            secondaryColor = themeSecondary,
                                            isDark = isDark
                                        ),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("editor_content_input")
                                            .verticalScroll(rememberScrollState()),
                                        decorationBox = { innerTextField ->
                                            if (docContentState.value.text.isEmpty()) {
                                                Text(
                                                    "使用 Markdown 语法进行创作 (# 标题, **粗体**, *斜体*, - 列表...)",
                                                    color = textSecondary.copy(alpha = 0.5f),
                                                    fontSize = 14.sp,
                                                    fontFamily = textFontFamily
                                                )
                                            }
                                            innerTextField()
                                        }
                                    )
                                }
                            }

                            // Customizable Formatting Shortcuts toolbar
                            if (!isPreviewMode) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .background(if (isDark) Color(0x12FFFFFF) else Color(0x08000000), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        shortcuts.forEach { action ->
                                            Button(
                                                onClick = {
                                                    val tfv = docContentState.value
                                                    val selStart = tfv.selection.start
                                                    val selEnd = tfv.selection.end
                                                    val text = tfv.text

                                                    // Format insertion rule
                                                    val newText = when (action) {
                                                        "**" -> text.substring(0, selStart) + "**" + text.substring(selStart, selEnd) + "**" + text.substring(selEnd)
                                                        "*" -> text.substring(0, selStart) + "*" + text.substring(selStart, selEnd) + "*" + text.substring(selEnd)
                                                        "~~" -> text.substring(0, selStart) + "~~" + text.substring(selStart, selEnd) + "~~" + text.substring(selEnd)
                                                        "`" -> text.substring(0, selStart) + "`" + text.substring(selStart, selEnd) + "`" + text.substring(selEnd)
                                                        else -> text.substring(0, selStart) + action + text.substring(selStart)
                                                    }
                                                    
                                                    val insertOffset = action.length
                                                    val newSelection = if (selStart == selEnd) {
                                                        androidx.compose.ui.text.TextRange(selStart + insertOffset)
                                                    } else {
                                                        androidx.compose.ui.text.TextRange(selStart, selEnd + insertOffset * 2)
                                                    }
                                                    
                                                    onContentChange(TextFieldValue(newText, newSelection))
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isDark) Color(0x22FFFFFF) else Color(0x14000000),
                                                    contentColor = textPrimary
                                                ),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.height(30.dp)
                                            ) {
                                                Text(text = action, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        // Plus edit shortcuts
                                        IconButton(
                                            onClick = { showShortcutsDialog = true },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Filled.Settings, contentDescription = "管理快捷键", tint = themePrimary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        
        // --- Responsive Adaptive Rendering ---
        if (isMobile) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = Color.Transparent,
                        drawerTonalElevation = 0.dp,
                        windowInsets = WindowInsets(0),
                        modifier = Modifier.width(300.dp)
                    ) {
                        LeftPanel(Modifier.width(300.dp).padding(12.dp))
                    }
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    if (selectedDoc == null) {
                        CentralPanel(Modifier.fillMaxSize())
                    } else {
                        RightPanel(Modifier.fillMaxSize())
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                LeftPanel(Modifier.width(320.dp).padding(16.dp))
                CentralPanel(Modifier.width(360.dp))
                RightPanel(Modifier.weight(1f))
            }
        }

        // --- Bottom Sheet / Modal Dialogs ---

        // Dialog: Custom Fonts configuration
        if (showFontDialog) {
            AlertDialog(
                onDismissRequest = { showFontDialog = false },
                title = { Text("自定义编辑字体风格") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("Sans" to "系统无衬线 (现代、简洁)", "Serif" to "优雅衬线 (复古、沉浸)", "Mono" to "等宽字体 (适合代码与技术)")
                            .forEach { (fontKey, label) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selectedFont == fontKey) themePrimary.copy(alpha = 0.15f) else Color.Transparent)
                                        .clickable {
                                            viewModel.setSelectedFont(fontKey)
                                            showFontDialog = false
                                        }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selectedFont == fontKey,
                                        onClick = {
                                            viewModel.setSelectedFont(fontKey)
                                            showFontDialog = false
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = label, color = textPrimary, fontSize = 14.sp)
                                }
                            }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showFontDialog = false }) { Text("关闭") }
                }
            )
        }

        // Dialog: Customizable Keyboard shortcuts manager
        if (showShortcutsDialog) {
            var newShortcutText by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showShortcutsDialog = false },
                title = { Text("管理自定义快捷辅助栏") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("点击快捷键以从工具栏移除:", fontSize = 12.sp, color = textSecondary)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            shortcuts.forEach { char ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Red.copy(alpha = 0.1f))
                                        .border(1.dp, Color.Red.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                        .clickable { viewModel.removeShortcut(char) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(char, color = Color.Red, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.Filled.Close, contentDescription = "移除", tint = Color.Red, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        Text("添加新快捷字符 (例如: `[ ]`, `->`, `### `):", fontSize = 12.sp, color = textSecondary)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newShortcutText,
                                onValueChange = { newShortcutText = it },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                placeholder = { Text("添加...") },
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (newShortcutText.isNotBlank()) {
                                        viewModel.addShortcut(newShortcutText)
                                        newShortcutText = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = themePrimary)
                            ) {
                                Text("添加")
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showShortcutsDialog = false }) { Text("完成") }
                }
            )
        }

        // Dialog / Bottom Sheet: Recycle Bin (Trash Can) Manager
        if (showTrashSheet) {
            AlertDialog(
                onDismissRequest = { showTrashSheet = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = Color.Red)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("垃圾桶")
                    }
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 400.dp)
                    ) {
                        if (trashDocs.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("垃圾桶空空如也", color = textSecondary, fontSize = 14.sp)
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(trashDocs) { doc ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isDark) Color(0x0AFFFFFF) else Color(0x05000000))
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(doc.title, fontWeight = FontWeight.Bold, color = textPrimary, fontSize = 14.sp)
                                            Text(
                                                if (doc.content.isBlank()) "空文档" else doc.content,
                                                maxLines = 1,
                                                color = textSecondary,
                                                fontSize = 12.sp
                                            )
                                        }

                                        Row {
                                            // Restore item
                                            IconButton(onClick = { viewModel.restoreFromTrash(doc) }) {
                                                Icon(Icons.Filled.Restore, contentDescription = "还原文档", tint = themeSecondary)
                                            }
                                            // Permanently delete item
                                            IconButton(onClick = { viewModel.deletePermanently(doc) }) {
                                                Icon(Icons.Filled.DeleteForever, contentDescription = "彻底删除", tint = Color.Red)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showTrashSheet = false }) { Text("关闭") }
                }
            )
        }
    }
}

// Markdown Preview Render Engine
@Composable
fun MarkdownPreview(
    content: String,
    fontFamily: FontFamily,
    textColor: Color,
    accentColor: Color
) {
    val lines = content.split("\n")
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (content.isBlank()) {
            Text("预览面板为空。开始在编辑面板中键入一些 markdown 内容吧！", fontStyle = FontStyle.Italic, color = textColor.copy(alpha = 0.5f))
        }

        for (line in lines) {
            val lineTrim = line.trim()
            if (lineTrim.isEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                continue
            }

            // Headings
            if (lineTrim.startsWith("#")) {
                val level = lineTrim.takeWhile { it == '#' }.length
                if (level in 1..6 && lineTrim.length > level && lineTrim[level] == ' ') {
                    val headingText = lineTrim.drop(level + 1)
                    val size = when (level) {
                        1 -> 24.sp
                        2 -> 20.sp
                        3 -> 18.sp
                        else -> 15.sp
                    }
                    Column(modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)) {
                        Text(
                            text = headingText,
                            fontSize = size,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily,
                            color = accentColor
                        )
                        if (level <= 2) {
                            HorizontalDivider(
                                color = accentColor.copy(alpha = 0.3f),
                                thickness = 1.dp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                    continue
                }
            }

            // Blockquotes
            if (lineTrim.startsWith(">")) {
                val quoteText = lineTrim.drop(1).trim()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .drawBehind {
                            drawLine(
                                color = accentColor,
                                start = Offset(0f, 0f),
                                end = Offset(0f, size.height),
                                strokeWidth = 10f
                            )
                        }
                        .background(accentColor.copy(alpha = 0.05f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = quoteText,
                        fontStyle = FontStyle.Italic,
                        color = textColor.copy(alpha = 0.8f),
                        fontFamily = fontFamily,
                        fontSize = 13.sp
                    )
                }
                continue
            }

            // Bullet Lists
            if (lineTrim.startsWith("- ") || lineTrim.startsWith("* ")) {
                val bulletText = lineTrim.drop(2)
                Row(
                    modifier = Modifier.padding(start = 12.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = parseInlineMarkdown(bulletText),
                        color = textColor,
                        fontFamily = fontFamily,
                        fontSize = 13.sp
                    )
                }
                continue
            }

            // Code Blocks (fenced)
            if (lineTrim.startsWith("```")) {
                continue // Just skip the markdown fences inside preview
            }

            // Plain Paragraph line
            Text(
                text = parseInlineMarkdown(line),
                color = textColor,
                fontFamily = fontFamily,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }
    }
}

// Simple parser for inline elements like bold (**), italic (*), and inline code (`)
fun parseInlineMarkdown(text: String): AnnotatedString {
    val builder = buildAnnotatedString {
        var cursor = 0
        val len = text.length

        while (cursor < len) {
            val boldIdx = text.indexOf("**", cursor)
            val italicIdx = text.indexOf("*", cursor)
            val codeIdx = text.indexOf("`", cursor)

            // Find whichever markdown symbol comes first
            val nextMark = listOf(
                if (boldIdx != -1) boldIdx else Int.MAX_VALUE,
                if (italicIdx != -1) italicIdx else Int.MAX_VALUE,
                if (codeIdx != -1) codeIdx else Int.MAX_VALUE
            ).minOrNull() ?: Int.MAX_VALUE

            if (nextMark == Int.MAX_VALUE) {
                // No more markers found
                append(text.substring(cursor))
                break
            }

            // Append leading normal text
            append(text.substring(cursor, nextMark))
            cursor = nextMark

            when (cursor) {
                boldIdx -> {
                    val closingBold = text.indexOf("**", cursor + 2)
                    if (closingBold != -1) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(text.substring(cursor + 2, closingBold))
                        }
                        cursor = closingBold + 2
                    } else {
                        append("**")
                        cursor += 2
                    }
                }
                italicIdx -> {
                    val closingItalic = text.indexOf("*", cursor + 1)
                    if (closingItalic != -1) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(text.substring(cursor + 1, closingItalic))
                        }
                        cursor = closingItalic + 1
                    } else {
                        append("*")
                        cursor += 1
                    }
                }
                codeIdx -> {
                    val closingCode = text.indexOf("`", cursor + 1)
                    if (closingCode != -1) {
                        withStyle(
                            SpanStyle(
                                color = Color(0xFFE65100),
                                fontFamily = FontFamily.Monospace,
                                background = Color(0x1F000000)
                            )
                        ) {
                            append(text.substring(cursor + 1, closingCode))
                        }
                        cursor = closingCode + 1
                    } else {
                        append("`")
                        cursor += 1
                    }
                }
                else -> {
                    append(text[cursor].toString())
                    cursor++
                }
            }
        }
    }
    return builder
}

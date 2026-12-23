package com.purepaper.writer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.purepaper.writer.data.db.BookEntity
import com.purepaper.writer.data.db.ChapterEntity
import com.purepaper.writer.data.prefs.ChapterSortMode
import com.purepaper.writer.ui.theme.LocalPaperPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val BookCoverColors = listOf(
    0xFF8C6D46L, // Warm bronze
    0xFF4A7856L, // Sage green
    0xFF3A6EA5L, // Slate blue
    0xFFA15C56L, // Terracotta
    0xFF6B5B7BL, // Muted plum
    0xFF555555L, // Charcoal
)

@Composable
fun DrawerContent(
    books: List<BookEntity>,
    activeBookId: String?,
    chapters: List<ChapterEntity>,
    activeChapterId: String?,
    sortMode: ChapterSortMode,
    onSelectBook: (String) -> Unit,
    onSelectChapter: (ChapterEntity) -> Unit,
    onCreateBook: (title: String, description: String, category: String, color: Long) -> Unit,
    onUpdateBook: (BookEntity) -> Unit,
    onDeleteBook: (String) -> Unit,
    onCreateChapter: () -> Unit,
    onDeleteChapter: (ChapterEntity) -> Unit,
    onToggleChapterPin: (ChapterEntity) -> Unit,
    onMoveChapterOrder: (index: Int, moveUp: Boolean) -> Unit,
    onMoveChapterToBook: (ChapterEntity, String) -> Unit,
    onChangeSortMode: (ChapterSortMode) -> Unit,
    onOpenSearchAll: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = LocalPaperPalette.current
    var showNewBookDialog by remember { mutableStateOf(false) }
    var editingBook by remember { mutableStateOf<BookEntity?>(null) }
    var movingChapter by remember { mutableStateOf<ChapterEntity?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }

    val activeBook = books.firstOrNull { it.id == activeBookId }

    ModalDrawerSheet(
        drawerContainerColor = palette.surface,
        drawerContentColor = palette.ink,
        modifier = Modifier.width(316.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MenuBook, null, tint = palette.accent, modifier = Modifier.size(21.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("素纸写作", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = palette.ink)
                }
                Row {
                    IconButton(onClick = onOpenSearchAll, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Search, "全局搜索", tint = palette.inkSecondary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Settings, "设置与备份", tint = palette.inkSecondary, modifier = Modifier.size(20.dp))
                    }
                }
            }

            HorizontalDivider(color = palette.divider, thickness = 0.6.dp)

            // Split view: Books rail + Chapter list (Pure Writer inspired!)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // Books Column
                Column(
                    modifier = Modifier
                        .width(116.dp)
                        .fillMaxHeight()
                        .background(palette.background.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("作品", fontSize = 11.5.sp, color = palette.inkSecondary, fontWeight = FontWeight.Medium)
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "新建作品",
                            tint = palette.accent,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .clickable { showNewBookDialog = true }
                        )
                    }

                    LazyColumn(modifier = Modifier.weight(1f)) {
                        itemsIndexed(books, key = { _, b -> b.id }) { _, book ->
                            val selected = book.id == activeBookId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (selected) palette.surface else Color.Transparent)
                                    .clickable { onSelectBook(book.id) }
                                    .padding(horizontal = 10.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 4.dp, height = 22.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (selected) Color(book.coverColor) else Color(book.coverColor).copy(alpha = 0.35f))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = book.title,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) palette.ink else palette.inkSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 16.sp
                                    )
                                    if (book.category.isNotBlank()) {
                                        Text(
                                            text = book.category,
                                            fontSize = 10.sp,
                                            color = palette.inkHint,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (activeBook != null) {
                        HorizontalDivider(color = palette.divider, thickness = 0.5.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingBook = activeBook }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Edit, null, tint = palette.inkSecondary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("管理作品", fontSize = 11.5.sp, color = palette.inkSecondary)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .width(0.6.dp)
                        .fillMaxHeight()
                        .background(palette.divider)
                )

                // Chapters Column
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "章节 (${chapters.size})",
                            fontSize = 11.5.sp,
                            color = palette.inkSecondary,
                            fontWeight = FontWeight.Medium
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box {
                                IconButton(onClick = { showSortMenu = true }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Sort, "排序", tint = palette.inkSecondary, modifier = Modifier.size(16.dp))
                                }
                                DropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false },
                                    containerColor = palette.surfaceElevated
                                ) {
                                    ChapterSortMode.entries.forEach { mode ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = mode.displayName + if (sortMode == mode) " ✓" else "",
                                                    fontSize = 13.sp,
                                                    color = if (sortMode == mode) palette.accent else palette.ink
                                                )
                                            },
                                            onClick = {
                                                onChangeSortMode(mode)
                                                showSortMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = onCreateChapter, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Add, "新建章节", tint = palette.accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    LazyColumn(modifier = Modifier.weight(1f)) {
                        itemsIndexed(chapters, key = { _, c -> c.id }) { idx, chapter ->
                            val selected = chapter.id == activeChapterId
                            var menuExpanded by remember { mutableStateOf(false) }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (selected) palette.accentSoft else Color.Transparent)
                                    .clickable { onSelectChapter(chapter) }
                                    .padding(start = 12.dp, end = 4.dp, top = 9.dp, bottom = 9.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (chapter.isPinned) {
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = "已置顶",
                                            tint = palette.accent,
                                            modifier = Modifier
                                                .size(13.dp)
                                                .padding(end = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = chapter.title.ifBlank { "未命名章节" },
                                        fontSize = 13.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) palette.accent else palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box {
                                        IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(26.dp)) {
                                            Icon(Icons.Rounded.MoreVert, "更多操作", tint = palette.inkHint, modifier = Modifier.size(15.dp))
                                        }
                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false },
                                            containerColor = palette.surfaceElevated
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text(if (chapter.isPinned) "取消置顶" else "置顶章节", fontSize = 13.sp) },
                                                leadingIcon = { Icon(Icons.Rounded.PushPin, null, modifier = Modifier.size(16.dp)) },
                                                onClick = { menuExpanded = false; onToggleChapterPin(chapter) }
                                            )
                                            if (idx > 0) {
                                                DropdownMenuItem(
                                                    text = { Text("上移", fontSize = 13.sp) },
                                                    leadingIcon = { Icon(Icons.Rounded.ArrowUpward, null, modifier = Modifier.size(16.dp)) },
                                                    onClick = { menuExpanded = false; onMoveChapterOrder(idx, true) }
                                                )
                                            }
                                            if (idx < chapters.lastIndex) {
                                                DropdownMenuItem(
                                                    text = { Text("下移", fontSize = 13.sp) },
                                                    leadingIcon = { Icon(Icons.Rounded.ArrowDownward, null, modifier = Modifier.size(16.dp)) },
                                                    onClick = { menuExpanded = false; onMoveChapterOrder(idx, false) }
                                                )
                                            }
                                            if (books.size > 1) {
                                                DropdownMenuItem(
                                                    text = { Text("移动到其他作品", fontSize = 13.sp) },
                                                    leadingIcon = { Icon(Icons.Rounded.DriveFileMove, null, modifier = Modifier.size(16.dp)) },
                                                    onClick = { menuExpanded = false; movingChapter = chapter }
                                                )
                                            }
                                            DropdownMenuItem(
                                                text = { Text("删除章节", fontSize = 13.sp, color = palette.danger) },
                                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = palette.danger, modifier = Modifier.size(16.dp)) },
                                                onClick = { menuExpanded = false; onDeleteChapter(chapter) }
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(end = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${chapter.wordCount} 字",
                                        fontSize = 11.sp,
                                        color = palette.inkHint
                                    )
                                    Text(
                                        text = dateFmt.format(Date(chapter.updatedAt)),
                                        fontSize = 10.5.sp,
                                        color = palette.inkHint
                                    )
                                }
                            }
                            HorizontalDivider(color = palette.divider.copy(alpha = 0.4f), thickness = 0.4.dp)
                        }
                    }

                    // Bottom quick create chapter bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onCreateChapter)
                            .padding(vertical = 12.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = palette.accent, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("新建章节", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = palette.accent)
                    }
                }
            }
        }
    }

    if (showNewBookDialog) {
        BookEditDialog(
            titleLabel = "新建作品",
            initialBook = null,
            onDismiss = { showNewBookDialog = false },
            onConfirm = { title, desc, cat, color ->
                onCreateBook(title, desc, cat, color)
                showNewBookDialog = false
            },
            onDelete = null
        )
    }

    editingBook?.let { book ->
        BookEditDialog(
            titleLabel = "编辑作品",
            initialBook = book,
            onDismiss = { editingBook = null },
            onConfirm = { title, desc, cat, color ->
                onUpdateBook(book.copy(title = title, description = desc, category = cat, coverColor = color))
                editingBook = null
            },
            onDelete = {
                onDeleteBook(book.id)
                editingBook = null
            }
        )
    }

    movingChapter?.let { ch ->
        AlertDialog(
            onDismissRequest = { movingChapter = null },
            containerColor = palette.surfaceElevated,
            title = { Text("移动《${ch.title.ifBlank { "未命名" }}》到", fontSize = 16.sp, color = palette.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    books.filter { it.id != ch.bookId }.forEach { target ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onMoveChapterToBook(ch, target.id)
                                    movingChapter = null
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(target.coverColor))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(target.title, fontSize = 14.sp, color = palette.ink)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { movingChapter = null }) {
                    Text("取消", color = palette.inkSecondary)
                }
            }
        )
    }
}

@Composable
private fun BookEditDialog(
    titleLabel: String,
    initialBook: BookEntity?,
    onDismiss: () -> Unit,
    onConfirm: (title: String, description: String, category: String, color: Long) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val palette = LocalPaperPalette.current
    var title by remember { mutableStateOf(initialBook?.title ?: "") }
    var description by remember { mutableStateOf(initialBook?.description ?: "") }
    var category by remember { mutableStateOf(initialBook?.category ?: "随笔") }
    var selectedColor by remember { mutableLongStateOf(initialBook?.coverColor ?: BookCoverColors.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        title = { Text(titleLabel, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = palette.ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("作品名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("分类标签（如：长篇/随笔/日记）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("简介（可选）") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BookCoverColors.forEach { color ->
                        val isSelected = selectedColor == color
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(color))
                                .border(
                                    width = if (isSelected) 2.5.dp else 0.dp,
                                    color = if (isSelected) palette.ink else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = color }
                        )
                    }
                }
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("删除作品", color = palette.danger)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("取消", color = palette.inkSecondary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title.ifBlank { "未命名作品" }, description, category, selectedColor) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
            ) {
                Text("保存")
            }
        }
    )
}

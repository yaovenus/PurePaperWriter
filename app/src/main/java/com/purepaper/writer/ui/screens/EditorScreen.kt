package com.purepaper.writer.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.purepaper.writer.data.prefs.WriterSettings
import com.purepaper.writer.ui.components.EditorToolbar
import com.purepaper.writer.ui.components.FindReplaceBar
import com.purepaper.writer.ui.components.MarkdownPreview
import com.purepaper.writer.ui.state.EditorUiState
import com.purepaper.writer.ui.state.SaveStatus
import com.purepaper.writer.ui.theme.LocalPaperPalette
import com.purepaper.writer.ui.theme.fontFamilyFor
import kotlin.math.roundToInt

@Composable
fun EditorScreen(
    state: EditorUiState,
    settings: WriterSettings,
    bookTitle: String,
    onOpenDrawer: () -> Unit,
    onTitleChange: (String) -> Unit,
    onContentChange: (TextFieldValue) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onInsertSnippet: (String, String) -> Unit,
    onInsertLinePrefix: (String) -> Unit,
    onInsertTimestamp: () -> Unit,
    onTogglePreview: () -> Unit,
    onToggleFocus: () -> Unit,
    onToggleTypewriter: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenSettings: () -> Unit,
    onLockNow: () -> Unit,
    onOpenFind: () -> Unit,
    onCloseFind: () -> Unit,
    onFindQueryChange: (String) -> Unit,
    onReplaceQueryChange: (String) -> Unit,
    onToggleFindIgnoreCase: () -> Unit,
    onPrevMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onReplaceOne: () -> Unit,
    onReplaceAll: () -> Unit,
) {
    val palette = LocalPaperPalette.current
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var showOverflowMenu by remember { mutableStateOf(false) }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    val fontFamily = fontFamilyFor(settings.fontChoice)

    // Smooth typewriter cursor centering
    LaunchedEffect(
        state.contentValue.selection.end,
        settings.typewriterMode,
        textLayoutResult,
        viewportHeightPx
    ) {
        if (!settings.typewriterMode || state.isPreviewMode) return@LaunchedEffect
        val layout = textLayoutResult ?: return@LaunchedEffect
        if (viewportHeightPx <= 0) return@LaunchedEffect
        val offset = state.contentValue.selection.end.coerceIn(0, layout.layoutInput.text.length)
        val cursorRect = layout.getCursorRect(offset)
        val target = (cursorRect.center.y - viewportHeightPx * 0.42f)
            .roundToInt()
            .coerceIn(0, scrollState.maxValue)
        if (kotlin.math.abs(target - scrollState.value) > 24) {
            scrollState.animateScrollTo(target)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Minimalist Top App Bar (hidden in focus mode)
            AnimatedVisibility(visible = !state.isFocusMode) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onOpenDrawer) {
                            Icon(Icons.Rounded.Menu, "打开目录", tint = palette.ink)
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onOpenDrawer)
                                .padding(horizontal = 2.dp)
                        ) {
                            Text(
                                text = bookTitle.ifBlank { "素纸写作" },
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.inkSecondary,
                                maxLines = 1
                            )
                        }

                        IconButton(onClick = onOpenHistory, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Rounded.History, "时光机历史", tint = palette.inkSecondary, modifier = Modifier.size(20.dp))
                        }

                        IconButton(onClick = onTogglePreview, modifier = Modifier.size(38.dp)) {
                            Icon(
                                imageVector = if (state.isPreviewMode) Icons.Rounded.Edit else Icons.Rounded.Visibility,
                                contentDescription = if (state.isPreviewMode) "返回编辑" else "Markdown 预览",
                                tint = if (state.isPreviewMode) palette.accent else palette.inkSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(onClick = onOpenAppearance, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Rounded.Palette, "纸感与排版", tint = palette.inkSecondary, modifier = Modifier.size(20.dp))
                        }

                        Box {
                            IconButton(onClick = { showOverflowMenu = true }, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Rounded.MoreVert, "更多", tint = palette.inkSecondary, modifier = Modifier.size(20.dp))
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false },
                                containerColor = palette.surfaceElevated
                            ) {
                                DropdownMenuItem(
                                    text = { Text("专注模式", fontSize = 13.5.sp) },
                                    leadingIcon = { Icon(Icons.Rounded.Fullscreen, null, modifier = Modifier.size(18.dp)) },
                                    onClick = { showOverflowMenu = false; onToggleFocus() }
                                )
                                DropdownMenuItem(
                                    text = { Text("查找与替换", fontSize = 13.5.sp) },
                                    leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp)) },
                                    onClick = { showOverflowMenu = false; onOpenFind() }
                                )
                                DropdownMenuItem(
                                    text = { Text("分享本章纯文本", fontSize = 13.5.sp) },
                                    leadingIcon = { Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        val shareText = buildString {
                                            if (state.title.isNotBlank()) append(state.title).append("\n\n")
                                            append(state.contentValue.text)
                                        }
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, state.title)
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "分享章节"))
                                    }
                                )
                                if (settings.appLockEnabled) {
                                    DropdownMenuItem(
                                        text = { Text("立即锁定应用", fontSize = 13.5.sp) },
                                        leadingIcon = { Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(18.dp)) },
                                        onClick = { showOverflowMenu = false; onLockNow() }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("备份、同步与设置", fontSize = 13.5.sp) },
                                    leadingIcon = { Icon(Icons.Rounded.Settings, null, modifier = Modifier.size(18.dp)) },
                                    onClick = { showOverflowMenu = false; onOpenSettings() }
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = palette.divider.copy(alpha = 0.55f), thickness = 0.5.dp)
                }
            }

            // Inline Find & Replace bar
            AnimatedVisibility(visible = state.showFindBar && !state.isPreviewMode) {
                FindReplaceBar(
                    findQuery = state.findQuery,
                    replaceQuery = state.replaceQuery,
                    ignoreCase = state.findIgnoreCase,
                    matchCount = state.findMatches.size,
                    activeMatchIndex = state.activeMatchIndex,
                    onFindQueryChange = onFindQueryChange,
                    onReplaceQueryChange = onReplaceQueryChange,
                    onToggleIgnoreCase = onToggleFindIgnoreCase,
                    onPrevMatch = onPrevMatch,
                    onNextMatch = onNextMatch,
                    onReplaceOne = onReplaceOne,
                    onReplaceAll = onReplaceAll,
                    onClose = onCloseFind
                )
            }

            // Main Paper Canvas (Editor or Live Markdown Preview)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { viewportHeightPx = it.height }
            ) {
                if (state.isPreviewMode) {
                    MarkdownPreview(
                        title = state.title,
                        markdown = state.contentValue.text,
                        settings = settings
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(
                                horizontal = settings.horizontalPaddingDp.dp,
                                vertical = if (state.isFocusMode) 36.dp else 18.dp
                            )
                    ) {
                        // Chapter Title
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (state.title.isEmpty()) {
                                Text(
                                    text = "章节标题",
                                    fontFamily = fontFamily,
                                    fontSize = (settings.fontSizeSp + 6f).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.inkHint
                                )
                            }
                            BasicTextField(
                                value = state.title,
                                onValueChange = onTitleChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = fontFamily,
                                    fontSize = (settings.fontSizeSp + 6f).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.ink
                                ),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .width(32.dp)
                                .height(1.dp)
                                .background(palette.divider)
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        // Body Canvas
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (state.contentValue.text.isEmpty()) {
                                Text(
                                    text = "落笔即是开始……",
                                    fontFamily = fontFamily,
                                    fontSize = settings.fontSizeSp.sp,
                                    color = palette.inkHint,
                                    lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp
                                )
                            }
                            BasicTextField(
                                value = state.contentValue,
                                onValueChange = onContentChange,
                                textStyle = TextStyle(
                                    fontFamily = fontFamily,
                                    fontSize = settings.fontSizeSp.sp,
                                    color = palette.ink,
                                    lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp
                                ),
                                cursorBrush = SolidColor(palette.accent),
                                onTextLayout = { textLayoutResult = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Generous bottom breathing space for typewriter comfort
                        Spacer(modifier = Modifier.height(if (settings.typewriterMode) 360.dp else 180.dp))
                    }
                }
            }

            // Subtle bottom status bar (word count + zero-data-loss save indicator)
            if (settings.showWordCountInEditor && !state.isFocusMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.background)
                        .padding(horizontal = 18.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(onClick = onOpenHistory)
                            .padding(vertical = 2.dp, horizontal = 2.dp)
                    ) {
                        val dotColor = when (state.saveStatus) {
                            SaveStatus.SAVED -> palette.success
                            SaveStatus.SAVING -> palette.accent
                            SaveStatus.IDLE -> palette.inkHint
                        }
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (state.saveStatus) {
                                SaveStatus.SAVED -> "已保存"
                                SaveStatus.SAVING -> "保存中…"
                                SaveStatus.IDLE -> "就绪"
                            },
                            fontSize = 11.sp,
                            color = palette.inkHint
                        )
                        if (settings.typewriterMode && !state.isPreviewMode) {
                            Text(
                                text = "  ·  打字机",
                                fontSize = 11.sp,
                                color = palette.accent
                            )
                        }
                    }

                    Text(
                        text = "${state.wordCount} 字",
                        fontSize = 11.5.sp,
                        color = palette.inkSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(onClick = onOpenStats)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Quick Insert Toolbar above keyboard
            if (settings.showQuickToolbar && !state.isPreviewMode && !state.isFocusMode) {
                EditorToolbar(
                    canUndo = state.canUndo,
                    canRedo = state.canRedo,
                    typewriterMode = settings.typewriterMode,
                    onUndo = onUndo,
                    onRedo = onRedo,
                    onInsertSnippet = onInsertSnippet,
                    onInsertLinePrefix = onInsertLinePrefix,
                    onInsertTimestamp = onInsertTimestamp,
                    onOpenFind = onOpenFind,
                    onToggleTypewriter = onToggleTypewriter
                )
            }
        }

        // Unobtrusive floating exit button in Focus Mode
        AnimatedVisibility(
            visible = state.isFocusMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 12.dp, end = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.surface.copy(alpha = 0.78f))
                    .clickable(onClick = onToggleFocus)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.FullscreenExit, "退出专注", tint = palette.inkSecondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${state.wordCount} 字", fontSize = 11.5.sp, color = palette.inkSecondary)
                }
            }
        }
    }
}

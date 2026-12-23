package com.purepaper.writer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.purepaper.writer.ui.theme.LocalPaperPalette

/**
 * Pure Writer inspired bottom quick-insert toolbar docked seamlessly above the soft keyboard.
 */
@Composable
fun EditorToolbar(
    canUndo: Boolean,
    canRedo: Boolean,
    typewriterMode: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onInsertSnippet: (prefix: String, suffix: String) -> Unit,
    onInsertLinePrefix: (prefix: String) -> Unit,
    onInsertTimestamp: () -> Unit,
    onOpenFind: () -> Unit,
    onToggleTypewriter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPaperPalette.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.surface)
    ) {
        HorizontalDivider(color = palette.divider, thickness = 0.6.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Undo / Redo
            IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "撤销",
                    tint = if (canUndo) palette.ink else palette.inkHint.copy(alpha = 0.5f),
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = "重做",
                    tint = if (canRedo) palette.ink else palette.inkHint.copy(alpha = 0.5f),
                    modifier = Modifier.size(19.dp)
                )
            }

            ToolbarDivider()

            // Classic Chinese writing punctuation
            QuickChip("「」") { onInsertSnippet("「", "」") }
            QuickChip("“”") { onInsertSnippet("“", "”") }
            QuickChip("（）") { onInsertSnippet("（", "）") }
            QuickChip("——") { onInsertSnippet("——", "") }
            QuickChip("……") { onInsertSnippet("……", "") }
            QuickChip("　　", label = "缩进") { onInsertLinePrefix("　　") }

            ToolbarDivider()

            // Markdown shortcuts
            QuickChip("#", bold = true) { onInsertLinePrefix("# ") }
            QuickChip("H2") { onInsertLinePrefix("## ") }
            QuickChip("B", bold = true) { onInsertSnippet("**", "**") }
            QuickChip("I", mono = true) { onInsertSnippet("*", "*") }
            QuickChip("S") { onInsertSnippet("~~", "~~") }
            QuickChip("<>", mono = true) { onInsertSnippet("`", "`") }
            IconButton(onClick = { onInsertLinePrefix("> ") }, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.FormatQuote,
                    contentDescription = "引用",
                    tint = palette.inkSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            QuickChip("• 列表") { onInsertLinePrefix("- ") }
            QuickChip("☐") { onInsertLinePrefix("- [ ] ") }
            QuickChip("---") { onInsertSnippet("\n---\n", "") }
            QuickChip("[]( )") { onInsertSnippet("[", "](https://)") }

            ToolbarDivider()

            // Utilities
            IconButton(onClick = onInsertTimestamp, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = "插入时间",
                    tint = palette.inkSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onOpenFind, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "查找替换",
                    tint = palette.inkSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onToggleTypewriter, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.CenterFocusStrong,
                    contentDescription = "打字机模式",
                    tint = if (typewriterMode) palette.accent else palette.inkSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickChip(
    text: String,
    label: String = text,
    bold: Boolean = false,
    mono: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalPaperPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.5.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            color = palette.ink
        )
    }
}

@Composable
private fun ToolbarDivider() {
    val palette = LocalPaperPalette.current
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .size(width = 0.8.dp, height = 18.dp)
            .background(palette.divider)
    )
}

package com.purepaper.writer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.purepaper.writer.ui.theme.LocalPaperPalette

@Composable
fun FindReplaceBar(
    findQuery: String,
    replaceQuery: String,
    ignoreCase: Boolean,
    matchCount: Int,
    activeMatchIndex: Int,
    onFindQueryChange: (String) -> Unit,
    onReplaceQueryChange: (String) -> Unit,
    onToggleIgnoreCase: () -> Unit,
    onPrevMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onReplaceOne: () -> Unit,
    onReplaceAll: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPaperPalette.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompactInput(
                    value = findQuery,
                    onValueChange = onFindQueryChange,
                    placeholder = "查找内容…",
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (findQuery.isEmpty()) "0/0" else if (matchCount == 0) "0/0" else "${activeMatchIndex + 1}/$matchCount",
                    fontSize = 11.5.sp,
                    color = palette.inkSecondary,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (!ignoreCase) palette.accentSoft else palette.background)
                        .border(0.6.dp, if (!ignoreCase) palette.accent else palette.divider, RoundedCornerShape(5.dp))
                        .clickable(onClick = onToggleIgnoreCase)
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Aa",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (!ignoreCase) palette.accent else palette.inkSecondary
                    )
                }
                IconButton(onClick = onPrevMatch, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowUp, "上一个", tint = palette.ink, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onNextMatch, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "下一个", tint = palette.ink, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, "关闭查找", tint = palette.inkSecondary, modifier = Modifier.size(18.dp))
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompactInput(
                    value = replaceQuery,
                    onValueChange = onReplaceQueryChange,
                    placeholder = "替换为…",
                    modifier = Modifier.weight(1f)
                )
                SmallActionChip("替换", enabled = matchCount > 0, onClick = onReplaceOne)
                SmallActionChip("全部替换", enabled = matchCount > 0, onClick = onReplaceAll)
            }
        }
        HorizontalDivider(color = palette.divider, thickness = 0.6.dp)
    }
}

@Composable
private fun CompactInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPaperPalette.current
    Box(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(palette.surfaceElevated)
            .border(0.6.dp, palette.divider, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(placeholder, fontSize = 13.sp, color = palette.inkHint)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(fontSize = 13.sp, color = palette.ink),
            cursorBrush = SolidColor(palette.accent),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SmallActionChip(label: String, enabled: Boolean, onClick: () -> Unit) {
    val palette = LocalPaperPalette.current
    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (enabled) palette.accentSoft else palette.background)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (enabled) palette.accent else palette.inkHint
        )
    }
}

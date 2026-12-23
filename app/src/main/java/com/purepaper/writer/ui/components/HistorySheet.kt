package com.purepaper.writer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.purepaper.writer.data.db.SnapshotEntity
import com.purepaper.writer.domain.TextStats
import com.purepaper.writer.ui.theme.LocalPaperPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorySheet(
    currentContent: String,
    snapshots: List<SnapshotEntity>,
    onCreateSnapshot: () -> Unit,
    onRestoreSnapshot: (String) -> Unit,
    onDeleteSnapshot: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPaperPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedSnapshot by remember { mutableStateOf<SnapshotEntity?>(null) }
    val fmt = remember { SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceElevated,
        contentColor = palette.ink
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.History, null, tint = palette.accent, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("时光机 · 历史版本", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = palette.ink)
                }
                TextButton(onClick = onCreateSnapshot) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp), tint = palette.accent)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("立即存档", color = palette.accent, fontSize = 13.sp)
                }
            }

            Text(
                text = "每次显著编辑自动留档，恢复前也会先备份当前稿件。",
                fontSize = 12.sp,
                color = palette.inkSecondary,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            if (snapshots.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("暂无历史快照，开始写作后会自动记录", color = palette.inkHint, fontSize = 13.5.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(snapshots, key = { it.id }) { snap ->
                        val isSelected = selectedSnapshot?.id == snap.id
                        val diff = remember(snap.content, currentContent) {
                            TextStats.summarizeDiff(snap.content, currentContent)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) palette.accentSoft else palette.surface)
                                .border(
                                    width = if (isSelected) 1.dp else 0.5.dp,
                                    color = if (isSelected) palette.accent else palette.divider,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedSnapshot = if (isSelected) null else snap }
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(palette.accent)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = fmt.format(Date(snap.createdAt)),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.ink
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = snap.reason,
                                        fontSize = 11.sp,
                                        color = palette.inkSecondary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(palette.background)
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                                Text(
                                    text = "${snap.wordCount} 字",
                                    fontSize = 12.sp,
                                    color = palette.inkSecondary
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = snap.content.replace('\n', ' ').ifBlank { "（空内容）" },
                                fontSize = 12.5.sp,
                                color = palette.inkSecondary,
                                maxLines = if (isSelected) 8 else 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 18.sp
                            )

                            if (isSelected) {
                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(color = palette.divider, thickness = 0.5.dp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val deltaStr = when {
                                        diff.netWordDelta > 0 -> "当前比此版本多 ${diff.netWordDelta} 字"
                                        diff.netWordDelta < 0 -> "当前比此版本少 ${-diff.netWordDelta} 字"
                                        else -> "与当前版本字数相同"
                                    }
                                    Text(deltaStr, fontSize = 11.5.sp, color = palette.inkSecondary)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                onDeleteSnapshot(snap.id)
                                                selectedSnapshot = null
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, "删除快照", tint = palette.danger, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Button(
                                            onClick = {
                                                onRestoreSnapshot(snap.id)
                                                onDismiss()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("恢复此版本", fontSize = 12.5.sp)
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
}

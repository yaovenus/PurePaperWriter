package com.purepaper.writer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.purepaper.writer.domain.TextStats
import com.purepaper.writer.ui.theme.LocalPaperPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsSheet(
    content: String,
    bookTotalWords: Int,
    chapterCount: Int,
    todayWords: Int,
    dailyGoal: Int,
    onDailyGoalChange: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPaperPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val stats = remember(content) { TextStats.analyze(content) }
    val progress = (todayWords.toFloat() / dailyGoal.coerceAtLeast(1)).coerceIn(0f, 1f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceElevated,
        contentColor = palette.ink
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("字数与写作统计", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = palette.ink)

            // Daily Goal card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surface)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text("今日已写", fontSize = 13.sp, color = palette.inkSecondary)
                    Text(
                        text = "$todayWords / $dailyGoal 字",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = palette.accent,
                    trackColor = palette.divider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("每日目标", fontSize = 12.sp, color = palette.inkSecondary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Slider(
                        value = dailyGoal.toFloat(),
                        onValueChange = { onDailyGoalChange(((it / 100).toInt() * 100).coerceAtLeast(100)) },
                        valueRange = 200f..5000f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.divider
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Metrics Grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("当前字数", "${stats.wordCount}", Modifier.weight(1f))
                StatCard("预计阅读", "${stats.readingMinutes} 分钟", Modifier.weight(1f))
                StatCard("段落数", "${stats.paragraphCount}", Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("汉字字符", "${stats.cjkCharCount}", Modifier.weight(1f))
                StatCard("英文单词", "${stats.latinWordCount}", Modifier.weight(1f))
                StatCard("不含空格", "${stats.charCountNoSpaces}", Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("字符总数", "${stats.charCountWithSpaces}", Modifier.weight(1f))
                StatCard("本书章节", "$chapterCount 章", Modifier.weight(1f))
                StatCard("本书总字", "$bookTotalWords", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalPaperPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surface)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = palette.ink)
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, fontSize = 11.5.sp, color = palette.inkSecondary)
    }
}

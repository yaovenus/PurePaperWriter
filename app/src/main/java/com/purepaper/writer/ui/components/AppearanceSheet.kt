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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.purepaper.writer.data.prefs.EditorFontChoice
import com.purepaper.writer.data.prefs.PaperThemeId
import com.purepaper.writer.data.prefs.WriterSettings
import com.purepaper.writer.ui.theme.LocalPaperPalette
import com.purepaper.writer.ui.theme.fontFamilyFor
import com.purepaper.writer.ui.theme.paletteFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceSheet(
    settings: WriterSettings,
    onSelectTheme: (PaperThemeId) -> Unit,
    onSelectFont: (EditorFontChoice) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineHeightChange: (Float) -> Unit,
    onParagraphSpacingChange: (Float) -> Unit,
    onHorizontalPaddingChange: (Float) -> Unit,
    onFirstLineIndentChange: (Boolean) -> Unit,
    onTypewriterModeChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onShowWordCountChange: (Boolean) -> Unit,
    onShowQuickToolbarChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPaperPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceElevated,
        contentColor = palette.ink
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("纸感与排版", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = palette.ink)

            // Theme selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PaperThemeId.entries.forEach { themeId ->
                    val p = paletteFor(themeId)
                    val selected = settings.themeId == themeId
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (selected) 2.dp else 0.8.dp,
                                color = if (selected) palette.accent else palette.divider,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .background(p.background)
                            .clickable { onSelectTheme(themeId) }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(p.accent)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = themeId.displayName,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = p.ink
                        )
                    }
                }
            }

            // Font family
            Text("字体", fontSize = 13.sp, color = palette.inkSecondary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditorFontChoice.entries.forEach { choice ->
                    val selected = settings.fontChoice == choice
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) palette.accentSoft else palette.surface)
                            .border(
                                width = if (selected) 1.dp else 0.6.dp,
                                color = if (selected) palette.accent else palette.divider,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { onSelectFont(choice) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = choice.displayName,
                            fontFamily = fontFamilyFor(choice),
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) palette.accent else palette.ink
                        )
                    }
                }
            }

            // Typography sliders
            LabeledSlider("字号", "${settings.fontSizeSp.toInt()} sp", settings.fontSizeSp, 13f..26f, onFontSizeChange)
            LabeledSlider("行距", String.format("%.2fx", settings.lineHeightMultiplier), settings.lineHeightMultiplier, 1.3f..2.3f, onLineHeightChange)
            LabeledSlider("段距", "${settings.paragraphSpacingDp.toInt()} dp", settings.paragraphSpacingDp, 4f..24f, onParagraphSpacingChange)
            LabeledSlider("页边距", "${settings.horizontalPaddingDp.toInt()} dp", settings.horizontalPaddingDp, 12f..44f, onHorizontalPaddingChange)

            HorizontalDivider(color = palette.divider, thickness = 0.6.dp)

            SettingSwitchRow("首行缩进（预览/排版）", settings.firstLineIndent, onFirstLineIndentChange)
            SettingSwitchRow("打字机模式（光标居中）", settings.typewriterMode, onTypewriterModeChange)
            SettingSwitchRow("写作时保持屏幕常亮", settings.keepScreenOn, onKeepScreenOnChange)
            SettingSwitchRow("显示底部字数与保存状态", settings.showWordCountInEditor, onShowWordCountChange)
            SettingSwitchRow("显示快捷符号工具栏", settings.showQuickToolbar, onShowQuickToolbarChange)
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    val palette = LocalPaperPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 13.sp, color = palette.inkSecondary)
            Text(valueText, fontSize = 13.sp, color = palette.ink, fontWeight = FontWeight.Medium)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.divider
            )
        )
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalPaperPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 14.sp, color = palette.ink)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.surfaceElevated,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.inkHint,
                uncheckedTrackColor = palette.surface
            )
        )
    }
}

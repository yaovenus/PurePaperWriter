package com.purepaper.writer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.purepaper.writer.data.prefs.WriterSettings
import com.purepaper.writer.domain.InlineSpan
import com.purepaper.writer.domain.MarkdownBlock
import com.purepaper.writer.domain.MarkdownParser
import com.purepaper.writer.ui.theme.LocalPaperPalette
import com.purepaper.writer.ui.theme.PaperPalette
import com.purepaper.writer.ui.theme.fontFamilyFor

@Composable
fun MarkdownPreview(
    title: String,
    markdown: String,
    settings: WriterSettings,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPaperPalette.current
    val fontFamily = fontFamilyFor(settings.fontChoice)
    val baseSize = settings.fontSizeSp
    val lineHeight = (baseSize * settings.lineHeightMultiplier).sp
    val blocks = remember(markdown) { MarkdownParser.parse(markdown) }

    SelectionContainer {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(palette.background)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = settings.horizontalPaddingDp.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(settings.paragraphSpacingDp.dp)
        ) {
            if (title.isNotBlank() && !markdown.trimStart().startsWith("# ")) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = fontFamily,
                        fontSize = (baseSize + 7f).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.ink,
                        lineHeight = (baseSize * 1.4f + 7f).sp
                    )
                )
                HorizontalDivider(
                    color = palette.divider.copy(alpha = 0.6f),
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            if (blocks.isEmpty()) {
                Text(
                    text = "暂无内容可预览",
                    color = palette.inkHint,
                    fontSize = baseSize.sp,
                    fontFamily = fontFamily
                )
            } else {
                blocks.forEach { block ->
                    MarkdownBlockView(
                        block = block,
                        palette = palette,
                        fontFamily = fontFamily,
                        baseSize = baseSize,
                        lineHeight = lineHeight,
                        firstLineIndent = settings.firstLineIndent
                    )
                }
            }
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
private fun MarkdownBlockView(
    block: MarkdownBlock,
    palette: PaperPalette,
    fontFamily: FontFamily,
    baseSize: Float,
    lineHeight: androidx.compose.ui.unit.TextUnit,
    firstLineIndent: Boolean,
) {
    when (block) {
        is MarkdownBlock.Heading -> {
            val scale = when (block.level) {
                1 -> 1.45f
                2 -> 1.28f
                3 -> 1.15f
                else -> 1.05f
            }
            Text(
                text = buildInlineAnnotated(block.text, palette),
                style = TextStyle(
                    fontFamily = fontFamily,
                    fontSize = (baseSize * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink,
                    lineHeight = (baseSize * scale * 1.38f).sp
                ),
                modifier = Modifier.padding(top = if (block.level <= 2) 10.dp else 6.dp, bottom = 2.dp)
            )
        }

        is MarkdownBlock.Paragraph -> {
            val prefix = if (firstLineIndent && !block.text.startsWith("　")) "　　" else ""
            Text(
                text = buildInlineAnnotated(prefix + block.text, palette),
                style = TextStyle(
                    fontFamily = fontFamily,
                    fontSize = baseSize.sp,
                    color = palette.ink,
                    lineHeight = lineHeight
                )
            )
        }

        is MarkdownBlock.Quote -> {
            val accentColor = palette.accent
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
                    .background(palette.surface.copy(alpha = 0.7f))
                    .drawBehind {
                        drawLine(
                            color = accentColor,
                            start = Offset(0f, 0f),
                            end = Offset(0f, size.height),
                            strokeWidth = 3.dp.toPx()
                        )
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = buildInlineAnnotated(block.lines.joinToString("\n"), palette),
                    style = TextStyle(
                        fontFamily = fontFamily,
                        fontSize = (baseSize - 0.5f).sp,
                        color = palette.inkSecondary,
                        lineHeight = lineHeight
                    )
                )
            }
        }

        is MarkdownBlock.BulletItem -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = (block.indent * 16 + 6).dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "•",
                    color = palette.accent,
                    fontSize = baseSize.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = buildInlineAnnotated(block.text, palette),
                    style = TextStyle(
                        fontFamily = fontFamily,
                        fontSize = baseSize.sp,
                        color = palette.ink,
                        lineHeight = lineHeight
                    )
                )
            }
        }

        is MarkdownBlock.OrderedItem -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = (block.indent * 16 + 4).dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "${block.number}.",
                    color = palette.accent,
                    fontSize = baseSize.sp,
                    fontFamily = fontFamily,
                    modifier = Modifier.padding(end = 6.dp)
                )
                Text(
                    text = buildInlineAnnotated(block.text, palette),
                    style = TextStyle(
                        fontFamily = fontFamily,
                        fontSize = baseSize.sp,
                        color = palette.ink,
                        lineHeight = lineHeight
                    )
                )
            }
        }

        is MarkdownBlock.TaskItem -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (block.checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                    contentDescription = null,
                    tint = if (block.checked) palette.accent else palette.inkHint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = buildInlineAnnotated(block.text, palette),
                    style = TextStyle(
                        fontFamily = fontFamily,
                        fontSize = baseSize.sp,
                        color = if (block.checked) palette.inkSecondary else palette.ink,
                        textDecoration = if (block.checked) TextDecoration.LineThrough else TextDecoration.None,
                        lineHeight = lineHeight
                    )
                )
            }
        }

        is MarkdownBlock.CodeBlock -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.codeBackground)
                    .border(0.5.dp, palette.divider, RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                if (block.language.isNotBlank()) {
                    Text(
                        text = block.language,
                        fontSize = 11.sp,
                        color = palette.inkHint,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                Text(
                    text = block.code,
                    fontSize = (baseSize - 2.5f).coerceAtLeast(12f).sp,
                    color = palette.ink,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = ((baseSize - 2.5f).coerceAtLeast(12f) * 1.55f).sp,
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                )
            }
        }

        is MarkdownBlock.Table -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .border(0.5.dp, palette.divider, RoundedCornerShape(6.dp))
                    .clip(RoundedCornerShape(6.dp))
            ) {
                Row(modifier = Modifier.background(palette.surface)) {
                    block.headers.forEach { cell ->
                        Text(
                            text = buildInlineAnnotated(cell, palette),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (baseSize - 1f).sp,
                            color = palette.ink,
                            modifier = Modifier
                                .width(120.dp)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
                HorizontalDivider(color = palette.divider)
                block.rows.forEachIndexed { idx, row ->
                    Row(
                        modifier = Modifier.background(
                            if (idx % 2 == 0) palette.background else palette.surface.copy(alpha = 0.45f)
                        )
                    ) {
                        row.forEach { cell ->
                            Text(
                                text = buildInlineAnnotated(cell, palette),
                                fontSize = (baseSize - 1.5f).sp,
                                color = palette.ink,
                                modifier = Modifier
                                    .width(120.dp)
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        MarkdownBlock.HorizontalRule -> {
            HorizontalDivider(
                color = palette.divider,
                thickness = 1.dp,
                modifier = Modifier.padding(vertical = 10.dp)
            )
        }
    }
}

private fun buildInlineAnnotated(text: String, palette: PaperPalette): AnnotatedString {
    val spans = MarkdownParser.parseInline(text)
    return buildAnnotatedString {
        spans.forEach { span ->
            when (span) {
                is InlineSpan.Plain -> append(span.text)
                is InlineSpan.Bold -> {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(span.text)
                    pop()
                }
                is InlineSpan.Italic -> {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(span.text)
                    pop()
                }
                is InlineSpan.BoldItalic -> {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic))
                    append(span.text)
                    pop()
                }
                is InlineSpan.Strike -> {
                    pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = palette.inkSecondary))
                    append(span.text)
                    pop()
                }
                is InlineSpan.Code -> {
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = palette.codeBackground,
                            fontSize = 14.sp
                        )
                    )
                    append(" ${span.text} ")
                    pop()
                }
                is InlineSpan.Link -> {
                    pushStyle(
                        SpanStyle(
                            color = palette.accent,
                            textDecoration = TextDecoration.Underline
                        )
                    )
                    append(span.label)
                    pop()
                }
            }
        }
    }
}

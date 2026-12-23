package com.purepaper.writer

import com.purepaper.writer.domain.InlineSpan
import com.purepaper.writer.domain.MarkdownBlock
import com.purepaper.writer.domain.MarkdownParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {
    @Test
    fun parsesCoreMarkdownBlocks() {
        val md = """
            # 标题一

            正文段落包含 **加粗** 与 `代码`。

            > 引用文字

            - [x] 已完成
            - [ ] 待办

            - 列表项

            1. 有序一

            | 列A | 列B |
            | --- | --- |
            | 1 | 2 |

            ---

            ```kotlin
            val x = 1
            ```
        """.trimIndent()

        val blocks = MarkdownParser.parse(md)
        assertTrue(blocks[0] is MarkdownBlock.Heading)
        assertTrue(blocks[1] is MarkdownBlock.Paragraph)
        assertTrue(blocks[2] is MarkdownBlock.Quote)
        assertTrue(blocks[3] is MarkdownBlock.TaskItem && (blocks[3] as MarkdownBlock.TaskItem).checked)
        assertTrue(blocks[4] is MarkdownBlock.TaskItem && !(blocks[4] as MarkdownBlock.TaskItem).checked)
        assertTrue(blocks[5] is MarkdownBlock.BulletItem)
        assertTrue(blocks[6] is MarkdownBlock.OrderedItem)
        assertTrue(blocks[7] is MarkdownBlock.Table)
        assertTrue(blocks[8] is MarkdownBlock.HorizontalRule)
        assertTrue(blocks[9] is MarkdownBlock.CodeBlock)
    }

    @Test
    fun parsesInlineSpans() {
        val spans = MarkdownParser.parseInline("普通 **粗体** *斜体* ~~删除~~ `code` [链接](https://example.com)")
        assertTrue(spans.any { it == InlineSpan.Bold("粗体") })
        assertTrue(spans.any { it == InlineSpan.Italic("斜体") })
        assertTrue(spans.any { it == InlineSpan.Strike("删除") })
        assertTrue(spans.any { it == InlineSpan.Code("code") })
        assertTrue(spans.any { it == InlineSpan.Link("链接", "https://example.com") })
    }

    @Test
    fun exportsStyledHtmlAndEscapesSpecialChars() {
        val html = MarkdownParser.toHtml("# 标题\n\n<script>alert(1)</script>", "测试")
        assertTrue(html.contains("<h1>标题</h1>"))
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"))
        assertEquals(false, html.contains("<script>"))
    }
}

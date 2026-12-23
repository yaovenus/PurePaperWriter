package com.purepaper.writer.domain

sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class Quote(val lines: List<String>) : MarkdownBlock
    data class BulletItem(val text: String, val indent: Int = 0) : MarkdownBlock
    data class OrderedItem(val number: Int, val text: String, val indent: Int = 0) : MarkdownBlock
    data class TaskItem(val checked: Boolean, val text: String) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock
    data object HorizontalRule : MarkdownBlock
}

sealed interface InlineSpan {
    data class Plain(val text: String) : InlineSpan
    data class Bold(val text: String) : InlineSpan
    data class Italic(val text: String) : InlineSpan
    data class BoldItalic(val text: String) : InlineSpan
    data class Strike(val text: String) : InlineSpan
    data class Code(val text: String) : InlineSpan
    data class Link(val label: String, val url: String) : InlineSpan
}

/**
 * Lightweight, zero-dependency Markdown AST parser tailored for instant native Compose preview
 * and clean HTML export.
 */
object MarkdownParser {
    private val headingRegex = Regex("^(#{1,6})\\s+(.+)$")
    private val orderedRegex = Regex("^(\\s*)(\\d+)[.)]\\s+(.+)$")
    private val bulletRegex = Regex("^(\\s*)[-*+]\\s+(.+)$")
    private val taskRegex = Regex("^\\s*[-*+]\\s+\\[([ xX])]\\s+(.+)$")
    private val hrRegex = Regex("^\\s*([-*_])(\\s*\\1){2,}\\s*$")
    private val tableSeparatorRegex = Regex("^\\s*\\|?\\s*:?-+:?\\s*(\\|\\s*:?-+:?\\s*)+\\|?\\s*$")

    fun parse(markdown: String): List<MarkdownBlock> {
        val lines = markdown.replace("\r\n", "\n").split('\n')
        val blocks = mutableListOf<MarkdownBlock>()
        var i = 0

        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()

            if (trimmed.isEmpty()) {
                i++
                continue
            }

            // Fenced code block
            if (trimmed.startsWith("```")) {
                val lang = trimmed.removePrefix("```").trim()
                val codeLines = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    codeLines.add(lines[i])
                    i++
                }
                if (i < lines.size) i++ // consume closing fence
                blocks.add(MarkdownBlock.CodeBlock(lang, codeLines.joinToString("\n")))
                continue
            }

            // Heading
            val headingMatch = headingRegex.matchEntire(trimmed)
            if (headingMatch != null) {
                blocks.add(MarkdownBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2].trim()))
                i++
                continue
            }

            // Horizontal rule
            if (hrRegex.matches(line)) {
                blocks.add(MarkdownBlock.HorizontalRule)
                i++
                continue
            }

            // Table (header + separator)
            if (trimmed.contains('|') && i + 1 < lines.size && tableSeparatorRegex.matches(lines[i + 1])) {
                val headers = splitTableRow(line)
                val rows = mutableListOf<List<String>>()
                i += 2
                while (i < lines.size && lines[i].trim().contains('|') && lines[i].isNotBlank()) {
                    rows.add(splitTableRow(lines[i]))
                    i++
                }
                blocks.add(MarkdownBlock.Table(headers, rows))
                continue
            }

            // Blockquote
            if (trimmed.startsWith(">")) {
                val quoteLines = mutableListOf<String>()
                while (i < lines.size && lines[i].trim().startsWith(">")) {
                    quoteLines.add(lines[i].trim().removePrefix(">").trimStart())
                    i++
                }
                blocks.add(MarkdownBlock.Quote(quoteLines))
                continue
            }

            // Task list item (must be checked before bullet list)
            val taskMatch = taskRegex.matchEntire(line)
            if (taskMatch != null) {
                val checked = taskMatch.groupValues[1].equals("x", ignoreCase = true)
                blocks.add(MarkdownBlock.TaskItem(checked, taskMatch.groupValues[2]))
                i++
                continue
            }

            // Bullet list
            val bulletMatch = bulletRegex.matchEntire(line)
            if (bulletMatch != null) {
                blocks.add(MarkdownBlock.BulletItem(bulletMatch.groupValues[2], bulletMatch.groupValues[1].length / 2))
                i++
                continue
            }

            // Ordered list
            val orderedMatch = orderedRegex.matchEntire(line)
            if (orderedMatch != null) {
                val num = orderedMatch.groupValues[2].toIntOrNull() ?: 1
                blocks.add(MarkdownBlock.OrderedItem(num, orderedMatch.groupValues[3], orderedMatch.groupValues[1].length / 2))
                i++
                continue
            }

            // Paragraph (collect consecutive plain lines)
            val paraLines = mutableListOf<String>()
            while (i < lines.size) {
                val cur = lines[i]
                val curTrim = cur.trim()
                if (curTrim.isEmpty() ||
                    curTrim.startsWith("```") ||
                    curTrim.startsWith(">") ||
                    headingRegex.matches(curTrim) ||
                    hrRegex.matches(cur) ||
                    taskRegex.matches(cur) ||
                    bulletRegex.matches(cur) ||
                    orderedRegex.matches(cur)
                ) {
                    break
                }
                paraLines.add(cur)
                i++
            }
            blocks.add(MarkdownBlock.Paragraph(paraLines.joinToString("\n")))
        }

        return blocks
    }

    fun parseInline(text: String): List<InlineSpan> {
        val spans = mutableListOf<InlineSpan>()
        val buffer = StringBuilder()
        var i = 0

        fun flushPlain() {
            if (buffer.isNotEmpty()) {
                spans.add(InlineSpan.Plain(buffer.toString()))
                buffer.clear()
            }
        }

        while (i < text.length) {
            // Inline code `...`
            if (text[i] == '`') {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    flushPlain()
                    spans.add(InlineSpan.Code(text.substring(i + 1, end)))
                    i = end + 1
                    continue
                }
            }

            // Link [label](url)
            if (text[i] == '[') {
                val closeBracket = text.indexOf(']', i + 1)
                if (closeBracket > i && closeBracket + 1 < text.length && text[closeBracket + 1] == '(') {
                    val closeParen = text.indexOf(')', closeBracket + 2)
                    if (closeParen > closeBracket + 2) {
                        flushPlain()
                        val label = text.substring(i + 1, closeBracket)
                        val url = text.substring(closeBracket + 2, closeParen)
                        spans.add(InlineSpan.Link(label, url))
                        i = closeParen + 1
                        continue
                    }
                }
            }

            // Bold + italic ***...***
            if (text.startsWith("***", i)) {
                val end = text.indexOf("***", i + 3)
                if (end > i + 3) {
                    flushPlain()
                    spans.add(InlineSpan.BoldItalic(text.substring(i + 3, end)))
                    i = end + 3
                    continue
                }
            }

            // Bold **...**
            if (text.startsWith("**", i)) {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    flushPlain()
                    spans.add(InlineSpan.Bold(text.substring(i + 2, end)))
                    i = end + 2
                    continue
                }
            }

            // Strikethrough ~~...~~
            if (text.startsWith("~~", i)) {
                val end = text.indexOf("~~", i + 2)
                if (end > i + 2) {
                    flushPlain()
                    spans.add(InlineSpan.Strike(text.substring(i + 2, end)))
                    i = end + 2
                    continue
                }
            }

            // Italic *...*
            if (text[i] == '*' && !text.startsWith("**", i)) {
                val end = text.indexOf('*', i + 1)
                if (end > i + 1) {
                    flushPlain()
                    spans.add(InlineSpan.Italic(text.substring(i + 1, end)))
                    i = end + 1
                    continue
                }
            }

            buffer.append(text[i])
            i++
        }
        flushPlain()
        return spans
    }

    fun toHtml(markdown: String, title: String = "导出文档"): String {
        val blocks = parse(markdown)
        val body = StringBuilder()
        var i = 0
        while (i < blocks.size) {
            when (val b = blocks[i]) {
                is MarkdownBlock.Heading -> {
                    val tag = "h${b.level.coerceIn(1, 6)}"
                    body.append("<$tag>${inlineToHtml(b.text)}</$tag>\n")
                }
                is MarkdownBlock.Paragraph -> {
                    val lines = b.text.split('\n').joinToString("<br>") { inlineToHtml(it) }
                    body.append("<p>$lines</p>\n")
                }
                is MarkdownBlock.Quote -> {
                    val inner = b.lines.joinToString("<br>") { inlineToHtml(it) }
                    body.append("<blockquote>$inner</blockquote>\n")
                }
                is MarkdownBlock.BulletItem -> {
                    body.append("<ul>")
                    while (i < blocks.size && blocks[i] is MarkdownBlock.BulletItem) {
                        val item = blocks[i] as MarkdownBlock.BulletItem
                        body.append("<li>${inlineToHtml(item.text)}</li>")
                        i++
                    }
                    body.append("</ul>\n")
                    continue
                }
                is MarkdownBlock.OrderedItem -> {
                    body.append("<ol>")
                    while (i < blocks.size && blocks[i] is MarkdownBlock.OrderedItem) {
                        val item = blocks[i] as MarkdownBlock.OrderedItem
                        body.append("<li>${inlineToHtml(item.text)}</li>")
                        i++
                    }
                    body.append("</ol>\n")
                    continue
                }
                is MarkdownBlock.TaskItem -> {
                    val mark = if (b.checked) "☑" else "☐"
                    body.append("<p class=\"task\">$mark ${inlineToHtml(b.text)}</p>\n")
                }
                is MarkdownBlock.CodeBlock -> {
                    body.append("<pre><code>${escapeHtml(b.code)}</code></pre>\n")
                }
                is MarkdownBlock.Table -> {
                    body.append("<table><thead><tr>")
                    b.headers.forEach { body.append("<th>${inlineToHtml(it)}</th>") }
                    body.append("</tr></thead><tbody>")
                    b.rows.forEach { row ->
                        body.append("<tr>")
                        row.forEach { body.append("<td>${inlineToHtml(it)}</td>") }
                        body.append("</tr>")
                    }
                    body.append("</tbody></table>\n")
                }
                MarkdownBlock.HorizontalRule -> body.append("<hr>\n")
            }
            i++
        }

        return """
            <!DOCTYPE html>
            <html lang="zh-CN">
            <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <title>${escapeHtml(title)}</title>
            <style>
              body { max-width: 720px; margin: 40px auto; padding: 0 24px; background: #fbf7f0; color: #2c2825; font-family: -apple-system, "Noto Serif CJK SC", Georgia, serif; line-height: 1.85; font-size: 17px; }
              h1, h2, h3 { color: #1f1b18; line-height: 1.4; }
              blockquote { border-left: 3px solid #8c6d46; margin: 16px 0; padding: 4px 16px; color: #5c534a; background: #f4efe6; }
              pre { background: #f0e9dd; padding: 14px; border-radius: 6px; overflow-x: auto; font-size: 14px; }
              code { background: #f0e9dd; padding: 2px 5px; border-radius: 3px; font-family: monospace; }
              pre code { background: none; padding: 0; }
              table { border-collapse: collapse; width: 100%; margin: 16px 0; }
              th, td { border: 1px solid #d7cdbe; padding: 8px 12px; text-align: left; }
              th { background: #f0e9dd; }
              hr { border: none; border-top: 1px solid #d7cdbe; margin: 28px 0; }
              a { color: #8c6d46; }
            </style>
            </head>
            <body>
            $body
            </body>
            </html>
        """.trimIndent()
    }

    private fun inlineToHtml(text: String): String {
        return parseInline(text).joinToString("") { span ->
            when (span) {
                is InlineSpan.Plain -> escapeHtml(span.text)
                is InlineSpan.Bold -> "<strong>${escapeHtml(span.text)}</strong>"
                is InlineSpan.Italic -> "<em>${escapeHtml(span.text)}</em>"
                is InlineSpan.BoldItalic -> "<strong><em>${escapeHtml(span.text)}</em></strong>"
                is InlineSpan.Strike -> "<del>${escapeHtml(span.text)}</del>"
                is InlineSpan.Code -> "<code>${escapeHtml(span.text)}</code>"
                is InlineSpan.Link -> "<a href=\"${escapeHtml(span.url)}\">${escapeHtml(span.label)}</a>"
            }
        }
    }

    private fun splitTableRow(row: String): List<String> {
        return row.trim().trim('|').split('|').map { it.trim() }
    }

    private fun escapeHtml(raw: String): String {
        return raw
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }
}

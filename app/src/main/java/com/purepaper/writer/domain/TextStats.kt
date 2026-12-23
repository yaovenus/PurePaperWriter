package com.purepaper.writer.domain

import kotlin.math.ceil

data class DetailedTextStats(
    val wordCount: Int,
    val cjkCharCount: Int,
    val latinWordCount: Int,
    val charCountWithSpaces: Int,
    val charCountNoSpaces: Int,
    val paragraphCount: Int,
    val lineCount: Int,
    val readingMinutes: Int,
)

object TextStats {
    /**
     * Counts Chinese/Japanese/Korean characters individually plus whitespace-separated
     * Latin/number tokens — the standard word counting method used by Chinese writing apps.
     */
    fun countWords(text: String): Int {
        if (text.isEmpty()) return 0
        var cjk = 0
        var latinWords = 0
        var inWord = false

        for (ch in text) {
            if (isCjkChar(ch)) {
                cjk++
                if (inWord) {
                    latinWords++
                    inWord = false
                }
            } else if (ch.isLetterOrDigit() || ch == '_' || ch == '\'' || ch == '-') {
                inWord = true
            } else {
                if (inWord) {
                    latinWords++
                    inWord = false
                }
            }
        }
        if (inWord) latinWords++
        return cjk + latinWords
    }

    fun analyze(text: String): DetailedTextStats {
        if (text.isEmpty()) {
            return DetailedTextStats(
                wordCount = 0,
                cjkCharCount = 0,
                latinWordCount = 0,
                charCountWithSpaces = 0,
                charCountNoSpaces = 0,
                paragraphCount = 0,
                lineCount = 0,
                readingMinutes = 0
            )
        }

        var cjk = 0
        var latinWords = 0
        var inWord = false
        var noSpaces = 0

        for (ch in text) {
            if (!ch.isWhitespace()) noSpaces++
            if (isCjkChar(ch)) {
                cjk++
                if (inWord) {
                    latinWords++
                    inWord = false
                }
            } else if (ch.isLetterOrDigit() || ch == '_' || ch == '\'' || ch == '-') {
                inWord = true
            } else {
                if (inWord) {
                    latinWords++
                    inWord = false
                }
            }
        }
        if (inWord) latinWords++

        val lines = text.split('\n')
        val paragraphs = lines.count { it.isNotBlank() }
        val totalWords = cjk + latinWords
        // Average Chinese reading speed ~350 words/min
        val readingMinutes = if (totalWords == 0) 0 else ceil(totalWords / 350.0).toInt().coerceAtLeast(1)

        return DetailedTextStats(
            wordCount = totalWords,
            cjkCharCount = cjk,
            latinWordCount = latinWords,
            charCountWithSpaces = text.length,
            charCountNoSpaces = noSpaces,
            paragraphCount = paragraphs,
            lineCount = lines.size,
            readingMinutes = readingMinutes
        )
    }

    fun isCjkChar(ch: Char): Boolean {
        val code = ch.code
        return (code in 0x4E00..0x9FFF) || // CJK Unified Ideographs
            (code in 0x3400..0x4DBF) ||    // CJK Extension A
            (code in 0x3040..0x309F) ||    // Hiragana
            (code in 0x30A0..0x30FF) ||    // Katakana
            (code in 0xAC00..0xD7AF) ||    // Hangul Syllables
            (code in 0xF900..0xFAFF)       // CJK Compatibility Ideographs
    }

    data class DiffSummary(
        val addedChars: Int,
        val removedChars: Int,
        val netWordDelta: Int,
        val addedLines: Int,
        val removedLines: Int,
    )

    fun summarizeDiff(oldText: String, newText: String): DiffSummary {
        val oldLines = oldText.lines()
        val newLines = newText.lines()
        val oldCounts = oldLines.groupingBy { it }.eachCount().toMutableMap()
        var addedLines = 0
        for (line in newLines) {
            val remaining = oldCounts[line] ?: 0
            if (remaining > 0) {
                oldCounts[line] = remaining - 1
            } else {
                addedLines++
            }
        }
        val removedLines = oldCounts.values.sum()

        val deltaLen = newText.length - oldText.length
        return DiffSummary(
            addedChars = if (deltaLen > 0) deltaLen else 0,
            removedChars = if (deltaLen < 0) -deltaLen else 0,
            netWordDelta = countWords(newText) - countWords(oldText),
            addedLines = addedLines,
            removedLines = removedLines
        )
    }
}

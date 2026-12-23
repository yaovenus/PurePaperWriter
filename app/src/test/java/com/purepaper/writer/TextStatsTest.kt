package com.purepaper.writer

import com.purepaper.writer.domain.TextStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextStatsTest {
    @Test
    fun countsMixedChineseAndEnglishWords() {
        val text = "你好世界 Hello world 2026年！"
        // CJK: 你好世界 (4) + 年 (1) = 5; Latin/number: Hello, world, 2026 = 3 => 8
        assertEquals(8, TextStats.countWords(text))
    }

    @Test
    fun analyzesEmptyText() {
        val stats = TextStats.analyze("")
        assertEquals(0, stats.wordCount)
        assertEquals(0, stats.paragraphCount)
        assertEquals(0, stats.readingMinutes)
    }

    @Test
    fun analyzesDetailedStats() {
        val text = "第一段内容。\n\nSecond paragraph with words."
        val stats = TextStats.analyze(text)
        assertEquals(2, stats.paragraphCount)
        assertEquals(5, stats.cjkCharCount)
        assertEquals(4, stats.latinWordCount)
        assertEquals(9, stats.wordCount)
        assertTrue(stats.readingMinutes >= 1)
    }

    @Test
    fun summarizesDiffCorrectly() {
        val diff = TextStats.summarizeDiff("第一行\n第二行", "第一行\n第二行修改\n第三行")
        assertEquals(2, diff.addedLines)
        assertEquals(1, diff.removedLines)
        assertTrue(diff.netWordDelta > 0)
    }
}

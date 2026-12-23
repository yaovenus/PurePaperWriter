package com.purepaper.writer

import com.purepaper.writer.domain.FindReplaceEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class FindReplaceEngineTest {
    @Test
    fun findsCaseInsensitiveAndSensitiveMatches() {
        val text = "Hello hello HELLO"
        assertEquals(3, FindReplaceEngine.findAll(text, "hello", ignoreCase = true).size)
        assertEquals(1, FindReplaceEngine.findAll(text, "hello", ignoreCase = false).size)
    }

    @Test
    fun replacesSingleAndAllMatches() {
        val text = "甲乙丙，甲乙丁"
        val matches = FindReplaceEngine.findAll(text, "甲乙")
        assertEquals(2, matches.size)
        assertEquals("XY丙，甲乙丁", FindReplaceEngine.replaceOne(text, matches.first(), "XY"))
        val all = FindReplaceEngine.replaceAll(text, "甲乙", "XY")
        assertEquals("XY丙，XY丁", all.text)
        assertEquals(2, all.replacedCount)
    }
}

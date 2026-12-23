package com.purepaper.writer.domain

data class MatchRange(val start: Int, val endExclusive: Int)

data class ReplaceResult(
    val text: String,
    val replacedCount: Int,
)

object FindReplaceEngine {
    fun findAll(
        text: String,
        query: String,
        ignoreCase: Boolean = true,
    ): List<MatchRange> {
        if (query.isEmpty() || text.isEmpty()) return emptyList()
        val matches = mutableListOf<MatchRange>()
        var index = 0
        while (index <= text.length - query.length) {
            val found = text.indexOf(query, startIndex = index, ignoreCase = ignoreCase)
            if (found < 0) break
            matches.add(MatchRange(found, found + query.length))
            index = found + query.length.coerceAtLeast(1)
        }
        return matches
    }

    fun replaceOne(
        text: String,
        match: MatchRange,
        replacement: String,
    ): String {
        if (match.start < 0 || match.endExclusive > text.length || match.start > match.endExclusive) {
            return text
        }
        return text.replaceRange(match.start, match.endExclusive, replacement)
    }

    fun replaceAll(
        text: String,
        query: String,
        replacement: String,
        ignoreCase: Boolean = true,
    ): ReplaceResult {
        val matches = findAll(text, query, ignoreCase)
        if (matches.isEmpty()) return ReplaceResult(text, 0)
        val sb = StringBuilder()
        var cursor = 0
        for (m in matches) {
            sb.append(text, cursor, m.start)
            sb.append(replacement)
            cursor = m.endExclusive
        }
        sb.append(text, cursor, text.length)
        return ReplaceResult(sb.toString(), matches.size)
    }
}

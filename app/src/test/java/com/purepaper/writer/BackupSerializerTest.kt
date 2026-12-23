package com.purepaper.writer

import com.purepaper.writer.data.backup.BackupSerializer
import com.purepaper.writer.data.db.BookEntity
import com.purepaper.writer.data.db.ChapterEntity
import com.purepaper.writer.data.db.SnapshotEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupSerializerTest {
    @Test
    fun roundTripsFullArchiveWithSnapshots() {
        val book = BookEntity(id = "b1", title = "长篇测试", category = "小说")
        val chapter = ChapterEntity(id = "c1", bookId = "b1", title = "第一章", content = "正文内容", wordCount = 4)
        val snap = SnapshotEntity(id = "s1", chapterId = "c1", title = "第一章", content = "旧版内容", wordCount = 4)

        val json = BackupSerializer.serialize(listOf(book), listOf(chapter), listOf(snap), includeSnapshots = true)
        val parsed = BackupSerializer.deserialize(json)
        assertTrue(parsed.isSuccess)

        val (books, chapters, snapshots) = BackupSerializer.toEntities(parsed.getOrThrow())
        assertEquals(1, books.size)
        assertEquals("长篇测试", books[0].title)
        assertEquals(1, chapters.size)
        assertEquals("正文内容", chapters[0].content)
        assertEquals(1, snapshots.size)
        assertEquals("旧版内容", snapshots[0].content)
    }

    @Test
    fun exportsBookMarkdown() {
        val chapters = listOf(
            ChapterEntity(id = "c1", bookId = "b1", title = "序章", content = "你好"),
            ChapterEntity(id = "c2", bookId = "b1", title = "第一章", content = "世界")
        )
        val md = BackupSerializer.exportBookMarkdown("我的书", chapters)
        assertTrue(md.contains("# 我的书"))
        assertTrue(md.contains("## 序章"))
        assertTrue(md.contains("## 第一章"))
    }
}

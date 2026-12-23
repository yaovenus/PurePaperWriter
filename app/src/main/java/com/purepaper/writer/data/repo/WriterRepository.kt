package com.purepaper.writer.data.repo

import com.purepaper.writer.data.db.BookEntity
import com.purepaper.writer.data.db.ChapterEntity
import com.purepaper.writer.data.db.DailyStatEntity
import com.purepaper.writer.data.db.PurePaperDatabase
import com.purepaper.writer.data.db.SnapshotEntity
import com.purepaper.writer.domain.TextStats
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs

class WriterRepository(private val db: PurePaperDatabase) {
    private val bookDao = db.bookDao()
    private val chapterDao = db.chapterDao()
    private val snapshotDao = db.snapshotDao()
    private val dailyStatDao = db.dailyStatDao()

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun observeBooks(): Flow<List<BookEntity>> = bookDao.observeAll()
    fun observeChapters(bookId: String): Flow<List<ChapterEntity>> = chapterDao.observeByBook(bookId)
    fun observeAllChapters(): Flow<List<ChapterEntity>> = chapterDao.observeAll()
    fun observeChapter(chapterId: String): Flow<ChapterEntity?> = chapterDao.observeById(chapterId)
    fun observeSnapshots(chapterId: String): Flow<List<SnapshotEntity>> = snapshotDao.observeByChapter(chapterId)
    fun observeTodayStat(): Flow<DailyStatEntity?> = dailyStatDao.observeByDate(todayKey())
    fun observeRecentStats(): Flow<List<DailyStatEntity>> = dailyStatDao.observeRecent()

    suspend fun getAllBooks(): List<BookEntity> = bookDao.getAll()
    suspend fun getBookById(id: String): BookEntity? = bookDao.getById(id)
    suspend fun getChaptersByBook(bookId: String): List<ChapterEntity> = chapterDao.getByBook(bookId)
    suspend fun getAllChapters(): List<ChapterEntity> = chapterDao.getAll()
    suspend fun getChapterById(id: String): ChapterEntity? = chapterDao.getById(id)
    suspend fun getAllSnapshots(): List<SnapshotEntity> = snapshotDao.getAll()
    suspend fun searchChapters(query: String): List<ChapterEntity> =
        if (query.isBlank()) emptyList() else chapterDao.search(query.trim())

    suspend fun ensureSeedData(): Pair<BookEntity, ChapterEntity> {
        val existingBooks = bookDao.getAll()
        if (existingBooks.isNotEmpty()) {
            val firstBook = existingBooks.first()
            val chapters = chapterDao.getByBook(firstBook.id)
            if (chapters.isNotEmpty()) return firstBook to chapters.first()
            val chapter = createChapter(firstBook.id, "未命名章节", "")
            return firstBook to chapter
        }

        val welcomeBook = BookEntity(
            title = "随笔与手记",
            description = "打开即写，灵感不落空。",
            category = "随笔",
            coverColor = 0xFF8C6D46L,
            isPinned = true,
            sortOrder = 0
        )
        bookDao.upsert(welcomeBook)

        val guideContent = """
            # 欢迎来到素纸写作

            这是一个为长文创作者打造的极简写作空间：**打开即写、毫秒级自动保存、永不丢稿**。

            ## 核心特性速览

            - **绝对防丢稿**：每次停顿都会自动存入本地数据库（WAL 事务日志），并定期生成「时光机」历史快照，随时回溯任意版本。
            - **沉浸纸感**：提供「素纸米白 / 纯白经典 / 护眼豆沙 / 深夜墨灰」四套纸感主题，可自由调整字体、字号、行距、页边距与首行缩进。
            - **打字机与专注模式**：开启打字机模式让光标始终保持在舒适视线中央；专注模式隐藏所有干扰元素。
            - **Markdown 与预览**：底部工具栏一键插入常用标点与格式，右上角可随时切换原生实时预览。
            - **自由导出与备份**：支持导出 `.txt`、`.md`、精美 `.html` 或全库 `.json` 备份。
            - **隐私与同步**：支持 PIN + 生物识别应用锁，以及 WebDAV 云端同步。

            > 写作从来不是为了取悦屏幕，而是把思绪安静地落在一张素净的纸上。

            ---

            ### 小试牛刀

            试着在下方写下你今天的第一个想法：

            - [x] 选择一本喜欢的纸感主题
            - [ ] 设定今天的写作字数目标
            - [ ] 开启你的第一篇作品
        """.trimIndent()

        val welcomeChapter = ChapterEntity(
            bookId = welcomeBook.id,
            title = "欢迎使用素纸写作",
            content = guideContent,
            wordCount = TextStats.countWords(guideContent),
            isPinned = true,
            sortOrder = 0
        )
        chapterDao.upsert(welcomeChapter)
        createSnapshot(welcomeChapter.id, welcomeChapter.title, welcomeChapter.content, "初始欢迎稿")

        val draftChapter = ChapterEntity(
            bookId = welcomeBook.id,
            title = "第一章 初稿",
            content = "",
            wordCount = 0,
            sortOrder = 1
        )
        chapterDao.upsert(draftChapter)

        return welcomeBook to welcomeChapter
    }

    suspend fun createBook(
        title: String,
        description: String = "",
        category: String = "随笔",
        coverColor: Long = 0xFF8C6D46L,
    ): BookEntity {
        val books = bookDao.getAll()
        val book = BookEntity(
            title = title.ifBlank { "未命名作品" },
            description = description,
            category = category.ifBlank { "默认" },
            coverColor = coverColor,
            sortOrder = (books.maxOfOrNull { it.sortOrder } ?: -1) + 1
        )
        bookDao.upsert(book)
        return book
    }

    suspend fun updateBook(book: BookEntity) {
        bookDao.upsert(book.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteBook(bookId: String) {
        bookDao.deleteById(bookId)
    }

    suspend fun createChapter(
        bookId: String,
        title: String = "未命名章节",
        content: String = "",
    ): ChapterEntity {
        val order = chapterDao.nextSortOrder(bookId)
        val chapter = ChapterEntity(
            bookId = bookId,
            title = title.ifBlank { "未命名章节" },
            content = content,
            wordCount = TextStats.countWords(content),
            sortOrder = order
        )
        chapterDao.upsert(chapter)
        bookDao.touch(bookId)
        return chapter
    }

    suspend fun restoreChapterEntity(chapter: ChapterEntity) {
        chapterDao.upsert(chapter)
        bookDao.touch(chapter.bookId)
    }

    suspend fun saveChapter(
        chapterId: String,
        bookId: String,
        title: String,
        content: String,
        cursorPos: Int,
        previousWordCount: Int,
        forceSnapshot: Boolean = false,
        snapshotReason: String = "自动快照",
    ): Int {
        val now = System.currentTimeMillis()
        val newWordCount = TextStats.countWords(content)

        chapterDao.saveContent(
            id = chapterId,
            title = title,
            content = content,
            wordCount = newWordCount,
            cursorPos = cursorPos.coerceIn(0, content.length),
            updatedAt = now
        )
        bookDao.touch(bookId, now)

        // Track daily words written (only positive delta counts toward daily goal)
        val delta = newWordCount - previousWordCount
        if (delta > 0) {
            val key = todayKey()
            val existing = dailyStatDao.getByDate(key)
            dailyStatDao.upsert(
                DailyStatEntity(
                    dateKey = key,
                    wordsWritten = (existing?.wordsWritten ?: 0) + delta,
                    updatedAt = now
                )
            )
        }

        // Auto-snapshot logic for Time Machine (zero data loss)
        if (content.isNotEmpty() || forceSnapshot) {
            val latest = snapshotDao.getLatest(chapterId)
            val shouldSnapshot = forceSnapshot ||
                latest == null ||
                (latest.content != content && (
                    (now - latest.createdAt >= 30_000L) ||
                        (abs(content.length - latest.content.length) >= 60)
                    ))
            if (shouldSnapshot && (latest == null || latest.content != content || latest.title != title || forceSnapshot)) {
                createSnapshot(chapterId, title, content, snapshotReason)
            }
        }

        return newWordCount
    }

    suspend fun createSnapshot(
        chapterId: String,
        title: String,
        content: String,
        reason: String = "手动快照",
    ) {
        snapshotDao.insert(
            SnapshotEntity(
                chapterId = chapterId,
                title = title,
                content = content,
                wordCount = TextStats.countWords(content),
                reason = reason
            )
        )
        snapshotDao.pruneOld(chapterId, keepCount = 80)
    }

    suspend fun restoreSnapshot(chapterId: String, snapshotId: String): ChapterEntity? {
        val current = chapterDao.getById(chapterId) ?: return null
        val target = snapshotDao.getById(snapshotId) ?: return null
        // Always save current content before restoring so nothing is ever lost.
        createSnapshot(current.id, current.title, current.content, "恢复前自动备份")
        val updated = current.copy(
            title = target.title,
            content = target.content,
            wordCount = target.wordCount,
            updatedAt = System.currentTimeMillis()
        )
        chapterDao.upsert(updated)
        bookDao.touch(updated.bookId, updated.updatedAt)
        return updated
    }

    suspend fun deleteSnapshot(snapshotId: String) {
        snapshotDao.deleteById(snapshotId)
    }

    suspend fun deleteChapter(chapterId: String) {
        chapterDao.deleteById(chapterId)
    }

    suspend fun setChapterPinned(chapterId: String, pinned: Boolean) {
        chapterDao.setPinned(chapterId, pinned)
    }

    suspend fun moveChapterToBook(chapterId: String, targetBookId: String) {
        chapterDao.moveToBook(chapterId, targetBookId)
        bookDao.touch(targetBookId)
    }

    suspend fun swapChapterOrder(a: ChapterEntity, b: ChapterEntity) {
        val orderA = a.sortOrder
        val orderB = if (b.sortOrder == orderA) orderA + 1 else b.sortOrder
        chapterDao.setSortOrder(a.id, orderB)
        chapterDao.setSortOrder(b.id, orderA)
    }

    suspend fun upsertImportedData(
        books: List<BookEntity>,
        chapters: List<ChapterEntity>,
        snapshots: List<SnapshotEntity>,
        preferNewerTimestamp: Boolean = false,
    ): Triple<Int, Int, Int> {
        var bookCount = 0
        var chapterCount = 0
        var snapshotCount = 0

        for (b in books) {
            val existing = bookDao.getById(b.id)
            if (existing == null || !preferNewerTimestamp || b.updatedAt > existing.updatedAt) {
                bookDao.upsert(b)
                bookCount++
            }
        }
        for (c in chapters) {
            val existing = chapterDao.getById(c.id)
            if (existing == null) {
                chapterDao.upsert(c)
                chapterCount++
            } else if (!preferNewerTimestamp || c.updatedAt > existing.updatedAt) {
                // Keep a local safety snapshot before overwriting an existing chapter
                if (existing.content != c.content && existing.content.isNotEmpty()) {
                    createSnapshot(existing.id, existing.title, existing.content, "同步/导入前备份")
                }
                chapterDao.upsert(c)
                chapterCount++
            }
        }
        for (s in snapshots) {
            if (snapshotDao.getById(s.id) == null) {
                snapshotDao.insert(s)
                snapshotCount++
            }
        }
        return Triple(bookCount, chapterCount, snapshotCount)
    }

    fun todayKey(): String = LocalDate.now().format(dateFormatter)
}

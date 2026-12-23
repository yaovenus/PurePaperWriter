package com.purepaper.writer.data.backup

import com.purepaper.writer.data.db.BookEntity
import com.purepaper.writer.data.db.ChapterEntity
import com.purepaper.writer.data.db.SnapshotEntity
import com.purepaper.writer.domain.MarkdownParser
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupArchive(
    val schemaVersion: Int = 1,
    val app: String = "PurePaperWriter",
    val exportedAt: Long = System.currentTimeMillis(),
    val books: List<BackupBook> = emptyList(),
    val chapters: List<BackupChapter> = emptyList(),
    val snapshots: List<BackupSnapshot> = emptyList(),
)

@Serializable
data class BackupBook(
    val id: String,
    val title: String,
    val description: String = "",
    val category: String = "默认",
    val coverColor: Long = 0xFF8C6D46L,
    val isPinned: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

@Serializable
data class BackupChapter(
    val id: String,
    val bookId: String,
    val title: String,
    val content: String = "",
    val wordCount: Int = 0,
    val isPinned: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val lastCursorPos: Int = 0,
)

@Serializable
data class BackupSnapshot(
    val id: String,
    val chapterId: String,
    val title: String,
    val content: String,
    val wordCount: Int,
    val reason: String = "自动快照",
    val createdAt: Long = 0L,
)

object BackupSerializer {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun serialize(
        books: List<BookEntity>,
        chapters: List<ChapterEntity>,
        snapshots: List<SnapshotEntity>,
        includeSnapshots: Boolean = true,
    ): String {
        val archive = BackupArchive(
            books = books.map {
                BackupBook(
                    id = it.id,
                    title = it.title,
                    description = it.description,
                    category = it.category,
                    coverColor = it.coverColor,
                    isPinned = it.isPinned,
                    sortOrder = it.sortOrder,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt
                )
            },
            chapters = chapters.map {
                BackupChapter(
                    id = it.id,
                    bookId = it.bookId,
                    title = it.title,
                    content = it.content,
                    wordCount = it.wordCount,
                    isPinned = it.isPinned,
                    sortOrder = it.sortOrder,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                    lastCursorPos = it.lastCursorPos
                )
            },
            snapshots = if (includeSnapshots) {
                snapshots.map {
                    BackupSnapshot(
                        id = it.id,
                        chapterId = it.chapterId,
                        title = it.title,
                        content = it.content,
                        wordCount = it.wordCount,
                        reason = it.reason,
                        createdAt = it.createdAt
                    )
                }
            } else {
                emptyList()
            }
        )
        return json.encodeToString(archive)
    }

    fun deserialize(rawJson: String): Result<BackupArchive> = runCatching {
        val archive = json.decodeFromString<BackupArchive>(rawJson)
        require(archive.schemaVersion >= 1) { "不支持的备份文件版本" }
        archive
    }

    fun toEntities(archive: BackupArchive): Triple<List<BookEntity>, List<ChapterEntity>, List<SnapshotEntity>> {
        val books = archive.books.map {
            BookEntity(
                id = it.id,
                title = it.title,
                description = it.description,
                category = it.category,
                coverColor = it.coverColor,
                isPinned = it.isPinned,
                sortOrder = it.sortOrder,
                createdAt = it.createdAt,
                updatedAt = it.updatedAt
            )
        }
        val chapters = archive.chapters.map {
            ChapterEntity(
                id = it.id,
                bookId = it.bookId,
                title = it.title,
                content = it.content,
                wordCount = it.wordCount,
                isPinned = it.isPinned,
                sortOrder = it.sortOrder,
                createdAt = it.createdAt,
                updatedAt = it.updatedAt,
                lastCursorPos = it.lastCursorPos
            )
        }
        val snapshots = archive.snapshots.map {
            SnapshotEntity(
                id = it.id,
                chapterId = it.chapterId,
                title = it.title,
                content = it.content,
                wordCount = it.wordCount,
                reason = it.reason,
                createdAt = it.createdAt
            )
        }
        return Triple(books, chapters, snapshots)
    }

    fun exportChapterTxt(title: String, content: String): String {
        return buildString {
            if (title.isNotBlank()) {
                append(title.trim())
                append("\n\n")
            }
            append(content)
        }
    }

    fun exportChapterMarkdown(title: String, content: String): String {
        val trimmed = content.trimStart()
        return if (trimmed.startsWith("# ") || title.isBlank()) {
            content
        } else {
            "# ${title.trim()}\n\n$content"
        }
    }

    fun exportChapterHtml(title: String, content: String): String {
        return MarkdownParser.toHtml(exportChapterMarkdown(title, content), title)
    }

    fun exportBookTxt(bookTitle: String, chapters: List<ChapterEntity>): String {
        return buildString {
            append(bookTitle)
            append("\n")
            append("=".repeat(bookTitle.length.coerceAtLeast(12)))
            append("\n\n")
            chapters.forEachIndexed { idx, ch ->
                append(ch.title.ifBlank { "第 ${idx + 1} 章" })
                append("\n\n")
                append(ch.content)
                append("\n\n")
                if (idx < chapters.lastIndex) append("----------\n\n")
            }
        }
    }

    fun exportBookMarkdown(bookTitle: String, chapters: List<ChapterEntity>): String {
        return buildString {
            append("# $bookTitle\n\n")
            chapters.forEachIndexed { idx, ch ->
                append("## ${ch.title.ifBlank { "第 ${idx + 1} 章" }}\n\n")
                append(ch.content)
                append("\n\n---\n\n")
            }
        }
    }

    fun exportBookHtml(bookTitle: String, chapters: List<ChapterEntity>): String {
        return MarkdownParser.toHtml(exportBookMarkdown(bookTitle, chapters), bookTitle)
    }
}

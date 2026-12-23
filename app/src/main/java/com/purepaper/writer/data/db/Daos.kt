package com.purepaper.writer.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY is_pinned DESC, sort_order ASC, updated_at DESC")
    fun observeAll(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books ORDER BY is_pinned DESC, sort_order ASC, updated_at DESC")
    suspend fun getAll(): List<BookEntity>

    @Query("SELECT * FROM books WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BookEntity?

    @Query("SELECT COUNT(*) FROM books")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(book: BookEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(books: List<BookEntity>)

    @Update
    suspend fun update(book: BookEntity)

    @Delete
    suspend fun delete(book: BookEntity)

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE books SET updated_at = :timestamp WHERE id = :bookId")
    suspend fun touch(bookId: String, timestamp: Long = System.currentTimeMillis())
}

@Dao
interface ChapterDao {
    @Query("SELECT * FROM chapters WHERE book_id = :bookId ORDER BY is_pinned DESC, sort_order ASC, updated_at DESC")
    fun observeByBook(bookId: String): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters ORDER BY updated_at DESC")
    fun observeAll(): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters ORDER BY book_id ASC, sort_order ASC, updated_at DESC")
    suspend fun getAll(): List<ChapterEntity>

    @Query("SELECT * FROM chapters WHERE book_id = :bookId ORDER BY is_pinned DESC, sort_order ASC, updated_at DESC")
    suspend fun getByBook(bookId: String): List<ChapterEntity>

    @Query("SELECT * FROM chapters WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ChapterEntity?

    @Query("SELECT * FROM chapters WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ChapterEntity?>

    @Query("SELECT * FROM chapters WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' ORDER BY updated_at DESC")
    suspend fun search(query: String): List<ChapterEntity>

    @Query("SELECT COALESCE(MAX(sort_order), -1) + 1 FROM chapters WHERE book_id = :bookId")
    suspend fun nextSortOrder(bookId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(chapter: ChapterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(chapters: List<ChapterEntity>)

    @Query("UPDATE chapters SET title = :title, content = :content, word_count = :wordCount, last_cursor_pos = :cursorPos, updated_at = :updatedAt WHERE id = :id")
    suspend fun saveContent(
        id: String,
        title: String,
        content: String,
        wordCount: Int,
        cursorPos: Int,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM chapters WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE chapters SET is_pinned = :pinned, updated_at = :updatedAt WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE chapters SET sort_order = :sortOrder WHERE id = :id")
    suspend fun setSortOrder(id: String, sortOrder: Int)

    @Query("UPDATE chapters SET book_id = :targetBookId, updated_at = :updatedAt WHERE id = :id")
    suspend fun moveToBook(id: String, targetBookId: String, updatedAt: Long = System.currentTimeMillis())
}

@Dao
interface SnapshotDao {
    @Query("SELECT * FROM snapshots WHERE chapter_id = :chapterId ORDER BY created_at DESC LIMIT 80")
    fun observeByChapter(chapterId: String): Flow<List<SnapshotEntity>>

    @Query("SELECT * FROM snapshots WHERE chapter_id = :chapterId ORDER BY created_at DESC LIMIT 1")
    suspend fun getLatest(chapterId: String): SnapshotEntity?

    @Query("SELECT * FROM snapshots ORDER BY created_at DESC")
    suspend fun getAll(): List<SnapshotEntity>

    @Query("SELECT * FROM snapshots WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snapshot: SnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(snapshots: List<SnapshotEntity>)

    @Query("DELETE FROM snapshots WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query(
        """
        DELETE FROM snapshots WHERE chapter_id = :chapterId AND id NOT IN (
            SELECT id FROM snapshots WHERE chapter_id = :chapterId ORDER BY created_at DESC LIMIT :keepCount
        )
        """
    )
    suspend fun pruneOld(chapterId: String, keepCount: Int = 80)
}

@Dao
interface DailyStatDao {
    @Query("SELECT * FROM daily_stats WHERE dateKey = :dateKey LIMIT 1")
    fun observeByDate(dateKey: String): Flow<DailyStatEntity?>

    @Query("SELECT * FROM daily_stats WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getByDate(dateKey: String): DailyStatEntity?

    @Query("SELECT * FROM daily_stats ORDER BY dateKey DESC LIMIT 30")
    fun observeRecent(): Flow<List<DailyStatEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stat: DailyStatEntity)
}

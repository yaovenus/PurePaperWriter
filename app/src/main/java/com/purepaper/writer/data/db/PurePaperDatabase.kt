package com.purepaper.writer.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BookEntity::class,
        ChapterEntity::class,
        SnapshotEntity::class,
        DailyStatEntity::class,
    ],
    version = 1,
    exportSchema = true
)
abstract class PurePaperDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun chapterDao(): ChapterDao
    abstract fun snapshotDao(): SnapshotDao
    abstract fun dailyStatDao(): DailyStatDao

    companion object {
        @Volatile
        private var INSTANCE: PurePaperDatabase? = null

        fun getInstance(context: Context): PurePaperDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PurePaperDatabase::class.java,
                    "purepaper_writer.db"
                )
                    // WAL mode ensures atomic, crash-safe writes for zero data loss.
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

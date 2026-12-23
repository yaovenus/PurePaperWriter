package com.purepaper.writer

import android.app.Application
import com.purepaper.writer.data.db.PurePaperDatabase
import com.purepaper.writer.data.prefs.SettingsRepository
import com.purepaper.writer.data.repo.WriterRepository
import com.purepaper.writer.data.sync.WebDavClient

class PurePaperApp : Application() {
    val database: PurePaperDatabase by lazy { PurePaperDatabase.getInstance(this) }
    val repository: WriterRepository by lazy { WriterRepository(database) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
    val webDavClient: WebDavClient by lazy { WebDavClient() }
}

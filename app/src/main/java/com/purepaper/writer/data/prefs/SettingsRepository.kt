package com.purepaper.writer.data.prefs

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.purepaper.writer.domain.PinHasher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.writerDataStore: DataStore<Preferences> by preferencesDataStore(name = "purepaper_settings")

enum class PaperThemeId(val displayName: String) {
    WARM_PAPER("素纸米白"),
    PURE_WHITE("纯白经典"),
    SAGE_EYE_CARE("护眼豆沙"),
    NIGHT_INK("深夜墨灰");

    companion object {
        fun fromName(name: String?): PaperThemeId =
            entries.firstOrNull { it.name == name } ?: WARM_PAPER
    }
}

enum class EditorFontChoice(val displayName: String) {
    SERIF("衬线宋体"),
    SANS("无衬线黑体"),
    MONO("等宽字体");

    companion object {
        fun fromName(name: String?): EditorFontChoice =
            entries.firstOrNull { it.name == name } ?: SERIF
    }
}

enum class ChapterSortMode(val displayName: String) {
    MANUAL("手动排序"),
    UPDATED_DESC("最近修改"),
    CREATED_DESC("最新创建"),
    TITLE_ASC("标题排序"),
    WORD_COUNT_DESC("字数排序");

    companion object {
        fun fromName(name: String?): ChapterSortMode =
            entries.firstOrNull { it.name == name } ?: MANUAL
    }
}

enum class AutoLockTimeout(val displayName: String, val millis: Long) {
    IMMEDIATE("离开立即锁定", 0L),
    ONE_MINUTE("1 分钟后锁定", 60_000L),
    FIVE_MINUTES("5 分钟后锁定", 300_000L);

    companion object {
        fun fromName(name: String?): AutoLockTimeout =
            entries.firstOrNull { it.name == name } ?: IMMEDIATE
    }
}

data class WriterSettings(
    val themeId: PaperThemeId = PaperThemeId.WARM_PAPER,
    val fontChoice: EditorFontChoice = EditorFontChoice.SERIF,
    val fontSizeSp: Float = 17f,
    val lineHeightMultiplier: Float = 1.85f,
    val paragraphSpacingDp: Float = 10f,
    val horizontalPaddingDp: Float = 24f,
    val firstLineIndent: Boolean = false,
    val typewriterMode: Boolean = false,
    val dimInactiveParagraphs: Boolean = false,
    val keepScreenOn: Boolean = true,
    val showWordCountInEditor: Boolean = true,
    val showQuickToolbar: Boolean = true,
    val chapterSortMode: ChapterSortMode = ChapterSortMode.MANUAL,
    val dailyGoalWords: Int = 1000,
    val lastBookId: String? = null,
    val lastChapterId: String? = null,
    // App lock
    val appLockEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val biometricEnabled: Boolean = false,
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.IMMEDIATE,
    val hideInRecents: Boolean = false,
    // WebDAV
    val webDavUrl: String = "",
    val webDavUsername: String = "",
    val webDavPasswordEncrypted: String = "",
    val webDavRemotePath: String = "/PurePaper/",
    val lastSyncTime: Long = 0L,
)

/**
 * Encrypts sensitive credentials (e.g., WebDAV password) using Android Keystore AES-256-GCM.
 */
object KeystoreCrypto {
    private const val KEY_ALIAS = "purepaper_webdav_aes_key"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    fun encrypt(plain: String): String {
        if (plain.isEmpty()) return ""
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + ciphertext.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(ciphertext, 0, combined, 1 + iv.size, ciphertext.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrDefault("")
    }

    fun decrypt(encoded: String): String {
        if (encoded.isEmpty()) return ""
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            val ivLen = combined[0].toInt() and 0xFF
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val ciphertext = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrDefault("")
    }
}

class SettingsRepository(private val context: Context) {
    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val FONT_CHOICE = stringPreferencesKey("font_choice")
        val FONT_SIZE = floatPreferencesKey("font_size")
        val LINE_HEIGHT = floatPreferencesKey("line_height")
        val PARA_SPACING = floatPreferencesKey("para_spacing")
        val H_PADDING = floatPreferencesKey("h_padding")
        val FIRST_LINE_INDENT = booleanPreferencesKey("first_line_indent")
        val TYPEWRITER = booleanPreferencesKey("typewriter_mode")
        val DIM_INACTIVE = booleanPreferencesKey("dim_inactive")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val SHOW_WORD_COUNT = booleanPreferencesKey("show_word_count")
        val SHOW_TOOLBAR = booleanPreferencesKey("show_quick_toolbar")
        val SORT_MODE = stringPreferencesKey("chapter_sort_mode")
        val DAILY_GOAL = intPreferencesKey("daily_goal_words")
        val LAST_BOOK_ID = stringPreferencesKey("last_book_id")
        val LAST_CHAPTER_ID = stringPreferencesKey("last_chapter_id")

        val APP_LOCK = booleanPreferencesKey("app_lock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC = booleanPreferencesKey("biometric_enabled")
        val AUTO_LOCK_TIMEOUT = stringPreferencesKey("auto_lock_timeout")
        val HIDE_RECENTS = booleanPreferencesKey("hide_in_recents")

        val WEBDAV_URL = stringPreferencesKey("webdav_url")
        val WEBDAV_USER = stringPreferencesKey("webdav_user")
        val WEBDAV_PASS = stringPreferencesKey("webdav_pass_enc")
        val WEBDAV_PATH = stringPreferencesKey("webdav_path")
        val LAST_SYNC = longPreferencesKey("last_sync_time")
    }

    val settingsFlow: Flow<WriterSettings> = context.writerDataStore.data.map { p ->
        WriterSettings(
            themeId = PaperThemeId.fromName(p[Keys.THEME_ID]),
            fontChoice = EditorFontChoice.fromName(p[Keys.FONT_CHOICE]),
            fontSizeSp = p[Keys.FONT_SIZE] ?: 17f,
            lineHeightMultiplier = p[Keys.LINE_HEIGHT] ?: 1.85f,
            paragraphSpacingDp = p[Keys.PARA_SPACING] ?: 10f,
            horizontalPaddingDp = p[Keys.H_PADDING] ?: 24f,
            firstLineIndent = p[Keys.FIRST_LINE_INDENT] ?: false,
            typewriterMode = p[Keys.TYPEWRITER] ?: false,
            dimInactiveParagraphs = p[Keys.DIM_INACTIVE] ?: false,
            keepScreenOn = p[Keys.KEEP_SCREEN_ON] ?: true,
            showWordCountInEditor = p[Keys.SHOW_WORD_COUNT] ?: true,
            showQuickToolbar = p[Keys.SHOW_TOOLBAR] ?: true,
            chapterSortMode = ChapterSortMode.fromName(p[Keys.SORT_MODE]),
            dailyGoalWords = p[Keys.DAILY_GOAL] ?: 1000,
            lastBookId = p[Keys.LAST_BOOK_ID],
            lastChapterId = p[Keys.LAST_CHAPTER_ID],
            appLockEnabled = p[Keys.APP_LOCK] ?: false,
            pinHash = p[Keys.PIN_HASH] ?: "",
            pinSalt = p[Keys.PIN_SALT] ?: "",
            biometricEnabled = p[Keys.BIOMETRIC] ?: false,
            autoLockTimeout = AutoLockTimeout.fromName(p[Keys.AUTO_LOCK_TIMEOUT]),
            hideInRecents = p[Keys.HIDE_RECENTS] ?: false,
            webDavUrl = p[Keys.WEBDAV_URL] ?: "",
            webDavUsername = p[Keys.WEBDAV_USER] ?: "",
            webDavPasswordEncrypted = p[Keys.WEBDAV_PASS] ?: "",
            webDavRemotePath = p[Keys.WEBDAV_PATH] ?: "/PurePaper/",
            lastSyncTime = p[Keys.LAST_SYNC] ?: 0L,
        )
    }

    suspend fun setTheme(themeId: PaperThemeId) = edit { it[Keys.THEME_ID] = themeId.name }
    suspend fun setFont(font: EditorFontChoice) = edit { it[Keys.FONT_CHOICE] = font.name }
    suspend fun setFontSize(size: Float) = edit { it[Keys.FONT_SIZE] = size.coerceIn(13f, 28f) }
    suspend fun setLineHeight(mult: Float) = edit { it[Keys.LINE_HEIGHT] = mult.coerceIn(1.3f, 2.4f) }
    suspend fun setParagraphSpacing(dp: Float) = edit { it[Keys.PARA_SPACING] = dp.coerceIn(2f, 28f) }
    suspend fun setHorizontalPadding(dp: Float) = edit { it[Keys.H_PADDING] = dp.coerceIn(12f, 48f) }
    suspend fun setFirstLineIndent(enabled: Boolean) = edit { it[Keys.FIRST_LINE_INDENT] = enabled }
    suspend fun setTypewriterMode(enabled: Boolean) = edit { it[Keys.TYPEWRITER] = enabled }
    suspend fun setDimInactiveParagraphs(enabled: Boolean) = edit { it[Keys.DIM_INACTIVE] = enabled }
    suspend fun setKeepScreenOn(enabled: Boolean) = edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    suspend fun setShowWordCount(enabled: Boolean) = edit { it[Keys.SHOW_WORD_COUNT] = enabled }
    suspend fun setShowQuickToolbar(enabled: Boolean) = edit { it[Keys.SHOW_TOOLBAR] = enabled }
    suspend fun setChapterSortMode(mode: ChapterSortMode) = edit { it[Keys.SORT_MODE] = mode.name }
    suspend fun setDailyGoal(words: Int) = edit { it[Keys.DAILY_GOAL] = words.coerceIn(100, 50_000) }

    suspend fun setLastSelection(bookId: String?, chapterId: String?) = edit {
        if (bookId != null) it[Keys.LAST_BOOK_ID] = bookId else it.remove(Keys.LAST_BOOK_ID)
        if (chapterId != null) it[Keys.LAST_CHAPTER_ID] = chapterId else it.remove(Keys.LAST_CHAPTER_ID)
    }

    suspend fun setPin(pin: String) {
        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hash(pin, salt)
        edit {
            it[Keys.PIN_SALT] = salt
            it[Keys.PIN_HASH] = hash
            it[Keys.APP_LOCK] = true
        }
    }

    suspend fun disableAppLock() = edit {
        it[Keys.APP_LOCK] = false
        it[Keys.BIOMETRIC] = false
        it[Keys.PIN_HASH] = ""
        it[Keys.PIN_SALT] = ""
    }

    suspend fun setBiometricEnabled(enabled: Boolean) = edit { it[Keys.BIOMETRIC] = enabled }
    suspend fun setAutoLockTimeout(timeout: AutoLockTimeout) = edit { it[Keys.AUTO_LOCK_TIMEOUT] = timeout.name }
    suspend fun setHideInRecents(hide: Boolean) = edit { it[Keys.HIDE_RECENTS] = hide }

    suspend fun saveWebDavConfig(url: String, username: String, rawPassword: String?, remotePath: String) = edit {
        it[Keys.WEBDAV_URL] = url.trim()
        it[Keys.WEBDAV_USER] = username.trim()
        if (rawPassword != null) {
            it[Keys.WEBDAV_PASS] = KeystoreCrypto.encrypt(rawPassword)
        }
        val cleanPath = remotePath.trim().let { p ->
            when {
                p.isEmpty() -> "/PurePaper/"
                !p.startsWith("/") -> "/$p"
                else -> p
            }
        }.let { if (it.endsWith("/")) it else "$it/" }
        it[Keys.WEBDAV_PATH] = cleanPath
    }

    suspend fun setLastSyncTime(time: Long) = edit { it[Keys.LAST_SYNC] = time }

    fun decryptWebDavPassword(encrypted: String): String = KeystoreCrypto.decrypt(encrypted)

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.writerDataStore.edit(block)
    }
}

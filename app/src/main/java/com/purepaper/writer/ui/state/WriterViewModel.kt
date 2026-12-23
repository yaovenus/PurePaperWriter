package com.purepaper.writer.ui.state

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.purepaper.writer.data.backup.BackupSerializer
import com.purepaper.writer.data.db.BookEntity
import com.purepaper.writer.data.db.ChapterEntity
import com.purepaper.writer.data.db.DailyStatEntity
import com.purepaper.writer.data.db.SnapshotEntity
import com.purepaper.writer.data.prefs.AutoLockTimeout
import com.purepaper.writer.data.prefs.ChapterSortMode
import com.purepaper.writer.data.prefs.EditorFontChoice
import com.purepaper.writer.data.prefs.PaperThemeId
import com.purepaper.writer.data.prefs.SettingsRepository
import com.purepaper.writer.data.prefs.WriterSettings
import com.purepaper.writer.data.repo.WriterRepository
import com.purepaper.writer.data.sync.WebDavClient
import com.purepaper.writer.data.sync.WebDavConfig
import com.purepaper.writer.domain.FindReplaceEngine
import com.purepaper.writer.domain.MatchRange
import com.purepaper.writer.domain.PinHasher
import com.purepaper.writer.domain.TextStats
import com.purepaper.writer.domain.UndoRedoStack
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SaveStatus { SAVED, SAVING, IDLE }

data class EditorUiState(
    val isReady: Boolean = false,
    val activeBookId: String? = null,
    val activeChapterId: String? = null,
    val title: String = "",
    val contentValue: TextFieldValue = TextFieldValue(""),
    val wordCount: Int = 0,
    val saveStatus: SaveStatus = SaveStatus.IDLE,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isPreviewMode: Boolean = false,
    val isFocusMode: Boolean = false,
    val showFindBar: Boolean = false,
    val findQuery: String = "",
    val replaceQuery: String = "",
    val findIgnoreCase: Boolean = true,
    val findMatches: List<MatchRange> = emptyList(),
    val activeMatchIndex: Int = -1,
    val lastSavedAt: Long = 0L,
    val isSyncing: Boolean = false,
    val syncMessage: String? = null,
)

class WriterViewModel(
    private val repo: WriterRepository,
    private val settingsRepo: SettingsRepository,
    private val webDavClient: WebDavClient,
) : ViewModel() {

    private val _editorState = MutableStateFlow(EditorUiState())
    val editorState: StateFlow<EditorUiState> = _editorState.asStateFlow()

    val settings: StateFlow<WriterSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, WriterSettings())

    val books: StateFlow<List<BookEntity>> = repo.observeBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allChapters: StateFlow<List<ChapterEntity>> = repo.observeAllChapters()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayStat: StateFlow<DailyStatEntity?> = repo.observeTodayStat()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val recentStats: StateFlow<List<DailyStatEntity>> = repo.observeRecentStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeBookId = MutableStateFlow<String?>(null)
    private val _activeChapterId = MutableStateFlow<String?>(null)

    @Suppress("OPT_IN_USAGE")
    val activeChapters: StateFlow<List<ChapterEntity>> = combine(
        _activeBookId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repo.observeChapters(id)
        },
        settings
    ) { chapters, s ->
        sortChapters(chapters, s.chapterSortMode)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @Suppress("OPT_IN_USAGE")
    val activeSnapshots: StateFlow<List<SnapshotEntity>> = _activeChapterId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repo.observeSnapshots(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<ChapterEntity>>(emptyList())
    val searchResults: StateFlow<List<ChapterEntity>> = _searchResults.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvent = _toastEvent.asSharedFlow()

    private val _deletedChapterUndo = MutableSharedFlow<ChapterEntity>(extraBufferCapacity = 4)
    val deletedChapterUndo = _deletedChapterUndo.asSharedFlow()

    private val undoRedo = UndoRedoStack()
    private var saveJob: Job? = null
    private var lastPersistedWordCount = 0
    private var hasInitialized = false
    private var lastBackgroundedAt = 0L

    init {
        initialize()
    }

    private fun initialize() {
        viewModelScope.launch {
            val currentSettings = settingsRepo.settingsFlow.first()
            if (currentSettings.appLockEnabled && currentSettings.pinHash.isNotEmpty()) {
                _isLocked.value = true
            }

            val (seedBook, seedChapter) = repo.ensureSeedData()
            val targetBook = currentSettings.lastBookId?.let { repo.getBookById(it) } ?: seedBook
            val targetChapter = currentSettings.lastChapterId?.let { repo.getChapterById(it) }
                ?: repo.getChaptersByBook(targetBook.id).firstOrNull()
                ?: seedChapter

            loadChapterIntoEditor(targetChapter.bookId, targetChapter)
            hasInitialized = true
        }
    }

    fun onAppBackgrounded() {
        flushSaveImmediately()
        lastBackgroundedAt = System.currentTimeMillis()
    }

    fun onAppForegrounded() {
        val s = settings.value
        if (s.appLockEnabled && s.pinHash.isNotEmpty() && lastBackgroundedAt > 0L) {
            val elapsed = System.currentTimeMillis() - lastBackgroundedAt
            if (elapsed >= s.autoLockTimeout.millis) {
                _isLocked.value = true
            }
        }
    }

    fun verifyPin(pin: String): Boolean {
        val s = settings.value
        val ok = PinHasher.verify(pin, s.pinSalt, s.pinHash)
        if (ok) {
            _isLocked.value = false
            lastBackgroundedAt = 0L
        }
        return ok
    }

    fun unlockWithBiometric() {
        _isLocked.value = false
        lastBackgroundedAt = 0L
    }

    fun lockNow() {
        if (settings.value.appLockEnabled && settings.value.pinHash.isNotEmpty()) {
            flushSaveImmediately()
            _isLocked.value = true
        }
    }

    private suspend fun loadChapterIntoEditor(bookId: String, chapter: ChapterEntity) {
        _activeBookId.value = bookId
        _activeChapterId.value = chapter.id
        settingsRepo.setLastSelection(bookId, chapter.id)

        val cursor = chapter.lastCursorPos.coerceIn(0, chapter.content.length)
        undoRedo.reset(chapter.content, cursor)
        lastPersistedWordCount = chapter.wordCount

        _editorState.value = _editorState.value.copy(
            isReady = true,
            activeBookId = bookId,
            activeChapterId = chapter.id,
            title = chapter.title,
            contentValue = TextFieldValue(chapter.content, TextRange(cursor)),
            wordCount = TextStats.countWords(chapter.content),
            saveStatus = SaveStatus.SAVED,
            canUndo = false,
            canRedo = false,
            lastSavedAt = chapter.updatedAt,
            findMatches = if (_editorState.value.showFindBar && _editorState.value.findQuery.isNotEmpty()) {
                FindReplaceEngine.findAll(
                    chapter.content,
                    _editorState.value.findQuery,
                    _editorState.value.findIgnoreCase
                )
            } else {
                emptyList()
            },
            activeMatchIndex = -1,
        )
    }

    fun selectBook(bookId: String) {
        viewModelScope.launch {
            flushSaveInternal()
            val chapters = sortChapters(repo.getChaptersByBook(bookId), settings.value.chapterSortMode)
            val target = chapters.firstOrNull() ?: repo.createChapter(bookId, "第一章", "")
            loadChapterIntoEditor(bookId, target)
        }
    }

    fun selectChapter(chapter: ChapterEntity) {
        if (chapter.id == _editorState.value.activeChapterId) return
        viewModelScope.launch {
            flushSaveInternal()
            val fresh = repo.getChapterById(chapter.id) ?: chapter
            loadChapterIntoEditor(fresh.bookId, fresh)
        }
    }

    fun onTitleChanged(newTitle: String) {
        _editorState.value = _editorState.value.copy(
            title = newTitle,
            saveStatus = SaveStatus.SAVING
        )
        scheduleAutoSave()
    }

    fun onContentChanged(newValue: TextFieldValue, forceUndoBoundary: Boolean = false) {
        val current = _editorState.value
        val textChanged = newValue.text != current.contentValue.text

        if (textChanged) {
            undoRedo.record(newValue.text, newValue.selection.end, forceBoundary = forceUndoBoundary)
        }

        val matches = if (current.showFindBar && current.findQuery.isNotEmpty()) {
            FindReplaceEngine.findAll(newValue.text, current.findQuery, current.findIgnoreCase)
        } else {
            emptyList()
        }

        _editorState.value = current.copy(
            contentValue = newValue,
            wordCount = if (textChanged) TextStats.countWords(newValue.text) else current.wordCount,
            saveStatus = if (textChanged) SaveStatus.SAVING else current.saveStatus,
            canUndo = undoRedo.canUndo,
            canRedo = undoRedo.canRedo,
            findMatches = matches,
            activeMatchIndex = if (matches.isEmpty()) -1 else current.activeMatchIndex.coerceIn(0, matches.lastIndex)
        )

        if (textChanged) {
            scheduleAutoSave()
        }
    }

    fun performUndo() {
        val snap = undoRedo.undo() ?: return
        applyTextFromHistory(snap.text, snap.cursor)
    }

    fun performRedo() {
        val snap = undoRedo.redo() ?: return
        applyTextFromHistory(snap.text, snap.cursor)
    }

    private fun applyTextFromHistory(text: String, cursor: Int) {
        val safeCursor = cursor.coerceIn(0, text.length)
        _editorState.value = _editorState.value.copy(
            contentValue = TextFieldValue(text, TextRange(safeCursor)),
            wordCount = TextStats.countWords(text),
            saveStatus = SaveStatus.SAVING,
            canUndo = undoRedo.canUndo,
            canRedo = undoRedo.canRedo,
        )
        scheduleAutoSave()
    }

    fun insertSnippet(prefix: String, suffix: String = "", placeholder: String = "") {
        val current = _editorState.value.contentValue
        val text = current.text
        val start = current.selection.min.coerceIn(0, text.length)
        val end = current.selection.max.coerceIn(0, text.length)
        val selected = text.substring(start, end)
        val inner = if (selected.isNotEmpty()) selected else placeholder
        val insertion = prefix + inner + suffix
        val newText = text.replaceRange(start, end, insertion)
        val newCursor = if (selected.isNotEmpty() && suffix.isEmpty()) {
            start + insertion.length
        } else {
            start + prefix.length + inner.length
        }
        val finalSelection = if (selected.isEmpty() && placeholder.isNotEmpty()) {
            TextRange(start + prefix.length, start + prefix.length + placeholder.length)
        } else {
            TextRange(if (selected.isEmpty()) start + prefix.length else newCursor)
        }
        onContentChanged(TextFieldValue(newText, finalSelection), forceUndoBoundary = true)
    }

    fun insertLinePrefix(prefix: String) {
        val current = _editorState.value.contentValue
        val text = current.text
        val cursor = current.selection.start.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', startIndex = (cursor - 1).coerceAtLeast(0)).let {
            if (it == -1 || cursor == 0) 0 else it + 1
        }
        val newText = text.substring(0, lineStart) + prefix + text.substring(lineStart)
        val newCursor = cursor + prefix.length
        onContentChanged(TextFieldValue(newText, TextRange(newCursor)), forceUndoBoundary = true)
    }

    fun insertTimestamp() {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        insertSnippet(stamp)
    }

    private fun scheduleAutoSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(250L)
            flushSaveInternal()
        }
    }

    fun flushSaveImmediately() {
        if (!hasInitialized) return
        saveJob?.cancel()
        viewModelScope.launch {
            flushSaveInternal()
        }
    }

    private suspend fun flushSaveInternal() {
        val st = _editorState.value
        val chapterId = st.activeChapterId ?: return
        val bookId = st.activeBookId ?: return
        val savedWordCount = repo.saveChapter(
            chapterId = chapterId,
            bookId = bookId,
            title = st.title,
            content = st.contentValue.text,
            cursorPos = st.contentValue.selection.end,
            previousWordCount = lastPersistedWordCount
        )
        lastPersistedWordCount = savedWordCount
        _editorState.value = _editorState.value.copy(
            wordCount = savedWordCount,
            saveStatus = SaveStatus.SAVED,
            lastSavedAt = System.currentTimeMillis()
        )
    }

    fun createManualSnapshot(reason: String = "手动保存快照") {
        viewModelScope.launch {
            val st = _editorState.value
            val chapterId = st.activeChapterId ?: return@launch
            flushSaveInternal()
            repo.createSnapshot(chapterId, st.title, st.contentValue.text, reason)
            _toastEvent.tryEmit("已创建时光机快照")
        }
    }

    fun restoreSnapshot(snapshotId: String) {
        viewModelScope.launch {
            val st = _editorState.value
            val chapterId = st.activeChapterId ?: return@launch
            flushSaveInternal()
            val restored = repo.restoreSnapshot(chapterId, snapshotId) ?: return@launch
            loadChapterIntoEditor(restored.bookId, restored)
            _toastEvent.tryEmit("已恢复到所选版本（原稿已自动备份）")
        }
    }

    fun deleteSnapshot(snapshotId: String) {
        viewModelScope.launch {
            repo.deleteSnapshot(snapshotId)
        }
    }

    // Modes
    fun togglePreviewMode() {
        flushSaveImmediately()
        _editorState.value = _editorState.value.copy(isPreviewMode = !_editorState.value.isPreviewMode)
    }

    fun toggleFocusMode() {
        _editorState.value = _editorState.value.copy(isFocusMode = !_editorState.value.isFocusMode)
    }

    fun exitFocusMode() {
        _editorState.value = _editorState.value.copy(isFocusMode = false)
    }

    // Find & Replace
    fun openFindBar() {
        _editorState.value = _editorState.value.copy(showFindBar = true)
        recomputeMatches()
    }

    fun closeFindBar() {
        _editorState.value = _editorState.value.copy(
            showFindBar = false,
            findMatches = emptyList(),
            activeMatchIndex = -1
        )
    }

    fun onFindQueryChanged(query: String) {
        _editorState.value = _editorState.value.copy(findQuery = query, activeMatchIndex = 0)
        recomputeMatches()
    }

    fun onReplaceQueryChanged(query: String) {
        _editorState.value = _editorState.value.copy(replaceQuery = query)
    }

    fun toggleFindIgnoreCase() {
        _editorState.value = _editorState.value.copy(findIgnoreCase = !_editorState.value.findIgnoreCase)
        recomputeMatches()
    }

    private fun recomputeMatches() {
        val st = _editorState.value
        val matches = if (st.findQuery.isNotEmpty()) {
            FindReplaceEngine.findAll(st.contentValue.text, st.findQuery, st.findIgnoreCase)
        } else {
            emptyList()
        }
        val activeIdx = if (matches.isEmpty()) -1 else st.activeMatchIndex.coerceIn(0, matches.lastIndex)
        _editorState.value = st.copy(findMatches = matches, activeMatchIndex = activeIdx)
        if (activeIdx >= 0) {
            selectMatch(matches[activeIdx])
        }
    }

    fun nextMatch() {
        val st = _editorState.value
        if (st.findMatches.isEmpty()) return
        val next = (st.activeMatchIndex + 1) % st.findMatches.size
        _editorState.value = st.copy(activeMatchIndex = next)
        selectMatch(st.findMatches[next])
    }

    fun prevMatch() {
        val st = _editorState.value
        if (st.findMatches.isEmpty()) return
        val prev = if (st.activeMatchIndex <= 0) st.findMatches.lastIndex else st.activeMatchIndex - 1
        _editorState.value = st.copy(activeMatchIndex = prev)
        selectMatch(st.findMatches[prev])
    }

    private fun selectMatch(range: MatchRange) {
        val cur = _editorState.value.contentValue
        val safeEnd = range.endExclusive.coerceIn(0, cur.text.length)
        val safeStart = range.start.coerceIn(0, safeEnd)
        _editorState.value = _editorState.value.copy(
            contentValue = cur.copy(selection = TextRange(safeStart, safeEnd))
        )
    }

    fun replaceCurrentMatch() {
        val st = _editorState.value
        if (st.activeMatchIndex !in st.findMatches.indices) return
        val match = st.findMatches[st.activeMatchIndex]
        val newText = FindReplaceEngine.replaceOne(st.contentValue.text, match, st.replaceQuery)
        val newCursor = (match.start + st.replaceQuery.length).coerceIn(0, newText.length)
        onContentChanged(TextFieldValue(newText, TextRange(newCursor)), forceUndoBoundary = true)
        recomputeMatches()
    }

    fun replaceAllMatches() {
        val st = _editorState.value
        if (st.findQuery.isEmpty()) return
        val result = FindReplaceEngine.replaceAll(
            st.contentValue.text,
            st.findQuery,
            st.replaceQuery,
            st.findIgnoreCase
        )
        if (result.replacedCount == 0) {
            _toastEvent.tryEmit("未找到匹配内容")
            return
        }
        viewModelScope.launch {
            st.activeChapterId?.let {
                repo.createSnapshot(it, st.title, st.contentValue.text, "批量替换前自动备份")
            }
            onContentChanged(
                TextFieldValue(result.text, TextRange(0)),
                forceUndoBoundary = true
            )
            recomputeMatches()
            _toastEvent.tryEmit("已替换 ${result.replacedCount} 处（已自动备份原稿）")
        }
    }

    // Book & Chapter Management
    fun createBook(title: String, description: String, category: String, coverColor: Long) {
        viewModelScope.launch {
            flushSaveInternal()
            val book = repo.createBook(title, description, category, coverColor)
            val firstChapter = repo.createChapter(book.id, "第一章", "")
            loadChapterIntoEditor(book.id, firstChapter)
            _toastEvent.tryEmit("已创建作品《${book.title}》")
        }
    }

    fun updateBook(book: BookEntity) {
        viewModelScope.launch { repo.updateBook(book) }
    }

    fun deleteBook(bookId: String) {
        viewModelScope.launch {
            if (books.value.size <= 1) {
                _toastEvent.tryEmit("至少保留一本作品")
                return@launch
            }
            repo.deleteBook(bookId)
            if (_activeBookId.value == bookId) {
                val fallback = repo.getAllBooks().firstOrNull() ?: repo.ensureSeedData().first
                val ch = repo.getChaptersByBook(fallback.id).firstOrNull()
                    ?: repo.createChapter(fallback.id, "第一章", "")
                loadChapterIntoEditor(fallback.id, ch)
            }
            _toastEvent.tryEmit("已删除作品")
        }
    }

    fun createChapter(bookId: String? = _activeBookId.value, title: String = "未命名章节") {
        val targetBook = bookId ?: return
        viewModelScope.launch {
            flushSaveInternal()
            val ch = repo.createChapter(targetBook, title, "")
            loadChapterIntoEditor(targetBook, ch)
        }
    }

    fun deleteChapter(chapter: ChapterEntity) {
        viewModelScope.launch {
            val siblings = repo.getChaptersByBook(chapter.bookId)
            if (siblings.size <= 1) {
                _toastEvent.tryEmit("至少保留一个章节")
                return@launch
            }
            repo.deleteChapter(chapter.id)
            _deletedChapterUndo.tryEmit(chapter)
            if (_activeChapterId.value == chapter.id) {
                val next = repo.getChaptersByBook(chapter.bookId).firstOrNull()
                if (next != null) {
                    loadChapterIntoEditor(next.bookId, next)
                }
            }
        }
    }

    fun undoDeleteChapter(chapter: ChapterEntity) {
        viewModelScope.launch {
            repo.restoreChapterEntity(chapter)
            loadChapterIntoEditor(chapter.bookId, chapter)
        }
    }

    fun toggleChapterPin(chapter: ChapterEntity) {
        viewModelScope.launch {
            repo.setChapterPinned(chapter.id, !chapter.isPinned)
        }
    }

    fun moveChapterToBook(chapter: ChapterEntity, targetBookId: String) {
        viewModelScope.launch {
            if (chapter.bookId == targetBookId) return@launch
            repo.moveChapterToBook(chapter.id, targetBookId)
            if (_activeChapterId.value == chapter.id) {
                _activeBookId.value = targetBookId
                _editorState.value = _editorState.value.copy(activeBookId = targetBookId)
                settingsRepo.setLastSelection(targetBookId, chapter.id)
            }
            _toastEvent.tryEmit("已移动章节")
        }
    }

    fun moveChapterOrder(index: Int, moveUp: Boolean) {
        val list = activeChapters.value
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (index !in list.indices || targetIndex !in list.indices) return
        viewModelScope.launch {
            repo.swapChapterOrder(list[index], list[targetIndex])
            if (settings.value.chapterSortMode != ChapterSortMode.MANUAL) {
                settingsRepo.setChapterSortMode(ChapterSortMode.MANUAL)
            }
        }
    }

    // Global Search
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            _searchResults.value = repo.searchChapters(query)
        }
    }

    // Appearance & Settings
    fun setTheme(themeId: PaperThemeId) = viewModelScope.launch { settingsRepo.setTheme(themeId) }
    fun setFont(font: EditorFontChoice) = viewModelScope.launch { settingsRepo.setFont(font) }
    fun setFontSize(size: Float) = viewModelScope.launch { settingsRepo.setFontSize(size) }
    fun setLineHeight(mult: Float) = viewModelScope.launch { settingsRepo.setLineHeight(mult) }
    fun setParagraphSpacing(dp: Float) = viewModelScope.launch { settingsRepo.setParagraphSpacing(dp) }
    fun setHorizontalPadding(dp: Float) = viewModelScope.launch { settingsRepo.setHorizontalPadding(dp) }
    fun setFirstLineIndent(enabled: Boolean) = viewModelScope.launch { settingsRepo.setFirstLineIndent(enabled) }
    fun setTypewriterMode(enabled: Boolean) = viewModelScope.launch { settingsRepo.setTypewriterMode(enabled) }
    fun setDimInactive(enabled: Boolean) = viewModelScope.launch { settingsRepo.setDimInactiveParagraphs(enabled) }
    fun setKeepScreenOn(enabled: Boolean) = viewModelScope.launch { settingsRepo.setKeepScreenOn(enabled) }
    fun setShowWordCount(enabled: Boolean) = viewModelScope.launch { settingsRepo.setShowWordCount(enabled) }
    fun setShowQuickToolbar(enabled: Boolean) = viewModelScope.launch { settingsRepo.setShowQuickToolbar(enabled) }
    fun setChapterSortMode(mode: ChapterSortMode) = viewModelScope.launch { settingsRepo.setChapterSortMode(mode) }
    fun setDailyGoal(words: Int) = viewModelScope.launch { settingsRepo.setDailyGoal(words) }

    // App Lock
    fun setupPin(pin: String) = viewModelScope.launch {
        settingsRepo.setPin(pin)
        _toastEvent.tryEmit("应用锁已开启")
    }

    fun disableAppLock() = viewModelScope.launch {
        settingsRepo.disableAppLock()
        _isLocked.value = false
        _toastEvent.tryEmit("应用锁已关闭")
    }

    fun setBiometricEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setBiometricEnabled(enabled)
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) = viewModelScope.launch {
        settingsRepo.setAutoLockTimeout(timeout)
    }

    fun setHideInRecents(hide: Boolean) = viewModelScope.launch {
        settingsRepo.setHideInRecents(hide)
    }

    // Export / Import
    suspend fun buildCurrentChapterExport(format: String): Pair<String, String> {
        flushSaveInternal()
        val st = _editorState.value
        val safeTitle = st.title.ifBlank { "未命名" }.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        return when (format) {
            "md" -> "$safeTitle.md" to BackupSerializer.exportChapterMarkdown(st.title, st.contentValue.text)
            "html" -> "$safeTitle.html" to BackupSerializer.exportChapterHtml(st.title, st.contentValue.text)
            else -> "$safeTitle.txt" to BackupSerializer.exportChapterTxt(st.title, st.contentValue.text)
        }
    }

    suspend fun buildCurrentBookExport(format: String): Pair<String, String> {
        flushSaveInternal()
        val bookId = _activeBookId.value
        val book = bookId?.let { repo.getBookById(it) }
        val bookTitle = book?.title ?: "导出作品"
        val chapters = if (bookId != null) {
            sortChapters(repo.getChaptersByBook(bookId), settings.value.chapterSortMode)
        } else emptyList()
        val safeTitle = bookTitle.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        return when (format) {
            "md" -> "$safeTitle.md" to BackupSerializer.exportBookMarkdown(bookTitle, chapters)
            "html" -> "$safeTitle.html" to BackupSerializer.exportBookHtml(bookTitle, chapters)
            else -> "$safeTitle.txt" to BackupSerializer.exportBookTxt(bookTitle, chapters)
        }
    }

    suspend fun buildJsonBackup(includeSnapshots: Boolean = true): String {
        flushSaveInternal()
        return BackupSerializer.serialize(
            books = repo.getAllBooks(),
            chapters = repo.getAllChapters(),
            snapshots = if (includeSnapshots) repo.getAllSnapshots() else emptyList(),
            includeSnapshots = includeSnapshots
        )
    }

    fun importTextChapter(fileName: String, content: String) {
        viewModelScope.launch {
            val bookId = _activeBookId.value ?: return@launch
            val rawTitle = fileName.substringBeforeLast('.').ifBlank { "导入章节" }
            val ch = repo.createChapter(bookId, rawTitle, content)
            loadChapterIntoEditor(bookId, ch)
            _toastEvent.tryEmit("已导入章节《$rawTitle》")
        }
    }

    fun importJsonBackup(rawJson: String) {
        viewModelScope.launch {
            BackupSerializer.deserialize(rawJson)
                .onSuccess { archive ->
                    val (b, c, s) = BackupSerializer.toEntities(archive)
                    val (bc, cc, sc) = repo.upsertImportedData(b, c, s, preferNewerTimestamp = false)
                    _toastEvent.tryEmit("恢复完成：$bc 本作品，$cc 个章节，$sc 条历史快照")
                }
                .onFailure {
                    _toastEvent.tryEmit("导入失败：${it.message ?: "无效的备份文件"}")
                }
        }
    }

    // WebDAV Sync
    fun saveWebDavConfig(url: String, username: String, rawPassword: String?, remotePath: String) {
        viewModelScope.launch {
            settingsRepo.saveWebDavConfig(url, username, rawPassword, remotePath)
            _toastEvent.tryEmit("WebDAV 配置已保存")
        }
    }

    private fun currentWebDavConfig(overridePassword: String? = null): WebDavConfig {
        val s = settings.value
        val pwd = overridePassword ?: settingsRepo.decryptWebDavPassword(s.webDavPasswordEncrypted)
        return WebDavConfig(
            serverUrl = s.webDavUrl,
            username = s.webDavUsername,
            password = pwd,
            remotePath = s.webDavRemotePath
        )
    }

    fun testWebDavConnection(url: String, username: String, passwordInput: String?, remotePath: String) {
        viewModelScope.launch {
            settingsRepo.saveWebDavConfig(url, username, passwordInput, remotePath)
            _editorState.value = _editorState.value.copy(isSyncing = true, syncMessage = "正在测试连接...")
            val cfg = WebDavConfig(
                serverUrl = url,
                username = username,
                password = passwordInput ?: settingsRepo.decryptWebDavPassword(settings.value.webDavPasswordEncrypted),
                remotePath = remotePath
            )
            val res = webDavClient.testConnection(cfg)
            _editorState.value = _editorState.value.copy(
                isSyncing = false,
                syncMessage = res.getOrElse { "连接失败：${it.message}" }
            )
        }
    }

    fun uploadToWebDav() {
        viewModelScope.launch {
            _editorState.value = _editorState.value.copy(isSyncing = true, syncMessage = "正在上传备份...")
            val json = buildJsonBackup(includeSnapshots = true)
            val res = webDavClient.uploadBackup(currentWebDavConfig(), json)
            if (res.isSuccess) {
                val now = System.currentTimeMillis()
                settingsRepo.setLastSyncTime(now)
                _editorState.value = _editorState.value.copy(
                    isSyncing = false,
                    syncMessage = "上传成功，所有作品与历史快照已同步至云端"
                )
            } else {
                _editorState.value = _editorState.value.copy(
                    isSyncing = false,
                    syncMessage = "上传失败：${res.exceptionOrNull()?.message}"
                )
            }
        }
    }

    fun downloadFromWebDav() {
        viewModelScope.launch {
            _editorState.value = _editorState.value.copy(isSyncing = true, syncMessage = "正在从云端拉取...")
            val res = webDavClient.downloadBackup(currentWebDavConfig())
            res.onSuccess { rawJson ->
                BackupSerializer.deserialize(rawJson)
                    .onSuccess { archive ->
                        val (b, c, s) = BackupSerializer.toEntities(archive)
                        val (bc, cc, sc) = repo.upsertImportedData(b, c, s, preferNewerTimestamp = true)
                        settingsRepo.setLastSyncTime(System.currentTimeMillis())
                        // Reload active chapter if updated
                        _activeChapterId.value?.let { id ->
                            repo.getChapterById(id)?.let { ch -> loadChapterIntoEditor(ch.bookId, ch) }
                        }
                        _editorState.value = _editorState.value.copy(
                            isSyncing = false,
                            syncMessage = "同步完成：更新 $bc 本作品、$cc 个章节、$sc 条快照"
                        )
                    }
                    .onFailure {
                        _editorState.value = _editorState.value.copy(
                            isSyncing = false,
                            syncMessage = "云端备份解析失败：${it.message}"
                        )
                    }
            }.onFailure {
                _editorState.value = _editorState.value.copy(
                    isSyncing = false,
                    syncMessage = "拉取失败：${it.message}"
                )
            }
        }
    }

    private fun sortChapters(chapters: List<ChapterEntity>, mode: ChapterSortMode): List<ChapterEntity> {
        val comparator: Comparator<ChapterEntity> = when (mode) {
            ChapterSortMode.MANUAL -> compareByDescending<ChapterEntity> { it.isPinned }.thenBy { it.sortOrder }.thenByDescending { it.updatedAt }
            ChapterSortMode.UPDATED_DESC -> compareByDescending<ChapterEntity> { it.isPinned }.thenByDescending { it.updatedAt }
            ChapterSortMode.CREATED_DESC -> compareByDescending<ChapterEntity> { it.isPinned }.thenByDescending { it.createdAt }
            ChapterSortMode.TITLE_ASC -> compareByDescending<ChapterEntity> { it.isPinned }.thenBy { it.title }
            ChapterSortMode.WORD_COUNT_DESC -> compareByDescending<ChapterEntity> { it.isPinned }.thenByDescending { it.wordCount }
        }
        return chapters.sortedWith(comparator)
    }

    fun emitToast(message: String) {
        _toastEvent.tryEmit(message)
    }

    override fun onCleared() {
        saveJob?.cancel()
        super.onCleared()
    }

    class Factory(
        private val repo: WriterRepository,
        private val settingsRepo: SettingsRepository,
        private val webDavClient: WebDavClient,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WriterViewModel(repo, settingsRepo, webDavClient) as T
        }
    }
}

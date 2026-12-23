package com.purepaper.writer

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.purepaper.writer.ui.components.AppearanceSheet
import com.purepaper.writer.ui.components.DrawerContent
import com.purepaper.writer.ui.components.HistorySheet
import com.purepaper.writer.ui.components.LockScreen
import com.purepaper.writer.ui.components.StatsSheet
import com.purepaper.writer.ui.screens.EditorScreen
import com.purepaper.writer.ui.screens.SearchAllScreen
import com.purepaper.writer.ui.screens.SettingsScreen
import com.purepaper.writer.ui.state.WriterViewModel
import com.purepaper.writer.ui.theme.PurePaperTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ActiveScreen { EDITOR, SETTINGS, SEARCH_ALL }

class MainActivity : FragmentActivity() {

    private val viewModel: WriterViewModel by viewModels {
        val app = application as PurePaperApp
        WriterViewModel.Factory(app.repository, app.settingsRepository, app.webDavClient)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsState()
            val isLocked by viewModel.isLocked.collectAsState()

            // Apply Keep Screen On & FLAG_SECURE privacy dynamically
            LaunchedEffect(settings.keepScreenOn) {
                if (settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
            LaunchedEffect(settings.hideInRecents) {
                if (settings.hideInRecents) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            PurePaperTheme(themeId = settings.themeId) {
                if (isLocked) {
                    val canBio = settings.biometricEnabled && isBiometricAvailable()
                    LockScreen(
                        biometricAvailable = canBio,
                        onVerifyPin = { pin -> viewModel.verifyPin(pin) },
                        onRequestBiometric = { promptBiometric() }
                    )
                    LaunchedEffect(canBio) {
                        if (canBio) promptBiometric()
                    }
                } else {
                    WriterAppShell(
                        viewModel = viewModel,
                        biometricSupported = isBiometricAvailable(),
                        onWriteUri = { uri, content -> writeTextToUri(uri, content) },
                        onReadUri = { uri -> readTextFromUri(uri) },
                        onQueryFileName = { uri -> queryDisplayName(uri) }
                    )
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppBackgrounded()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppForegrounded()
    }

    private fun isBiometricAvailable(): Boolean {
        val manager = BiometricManager.from(this)
        return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun promptBiometric() {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    viewModel.unlockWithBiometric()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("解锁素纸写作")
            .setSubtitle("请验证指纹或面容")
            .setNegativeButtonText("使用密码")
            .build()
        prompt.authenticate(info)
    }

    private suspend fun writeTextToUri(uri: Uri, content: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(content.toByteArray(Charsets.UTF_8))
                    stream.flush()
                } ?: error("无法打开输出文件")
            }
        }

    private suspend fun readTextFromUri(uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: error("无法读取文件内容")
            }
        }

    private fun queryDisplayName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx) ?: "导入章节"
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "导入章节"
    }
}

@Composable
private fun WriterAppShell(
    viewModel: WriterViewModel,
    biometricSupported: Boolean,
    onWriteUri: suspend (Uri, String) -> Result<Unit>,
    onReadUri: suspend (Uri) -> Result<String>,
    onQueryFileName: (Uri) -> String,
) {
    val state by viewModel.editorState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val books by viewModel.books.collectAsState()
    val chapters by viewModel.activeChapters.collectAsState()
    val snapshots by viewModel.activeSnapshots.collectAsState()
    val todayStat by viewModel.todayStat.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeScreen by remember { mutableStateOf(ActiveScreen.EDITOR) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showStatsSheet by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }

    // Pending SAF export payload
    var pendingExportContent by remember { mutableStateOf<String?>(null) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val payload = pendingExportContent
        pendingExportContent = null
        if (uri != null && payload != null) {
            scope.launch {
                onWriteUri(uri, payload)
                    .onSuccess { viewModel.emitToast("导出成功") }
                    .onFailure { viewModel.emitToast("导出失败：${it.message}") }
            }
        }
    }

    val importTextLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val name = onQueryFileName(uri)
                onReadUri(uri)
                    .onSuccess { viewModel.importTextChapter(name, it) }
                    .onFailure { viewModel.emitToast("读取失败：${it.message}") }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                onReadUri(uri)
                    .onSuccess { viewModel.importJsonBackup(it) }
                    .onFailure { viewModel.emitToast("读取失败：${it.message}") }
            }
        }
    }

    // Toast / Snackbar collector
    LaunchedEffect(Unit) {
        viewModel.toastEvent.collect { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    // Undo delete chapter snackbar
    LaunchedEffect(Unit) {
        viewModel.deletedChapterUndo.collect { deleted ->
            val res = snackbarHostState.showSnackbar(
                message = "已删除《${deleted.title.ifBlank { "未命名章节" }}》",
                actionLabel = "撤销",
                duration = SnackbarDuration.Long
            )
            if (res == SnackbarResult.ActionPerformed) {
                viewModel.undoDeleteChapter(deleted)
            }
        }
    }

    BackHandler(enabled = activeScreen != ActiveScreen.EDITOR || state.isFocusMode || drawerState.isOpen) {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            state.isFocusMode -> viewModel.exitFocusMode()
            activeScreen != ActiveScreen.EDITOR -> activeScreen = ActiveScreen.EDITOR
        }
    }

    val activeBook = books.firstOrNull { it.id == state.activeBookId }
    val bookTotalWords = chapters.sumOf { it.wordCount }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            when (activeScreen) {
                ActiveScreen.EDITOR -> {
                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        gesturesEnabled = !state.isFocusMode,
                        drawerContent = {
                            DrawerContent(
                                books = books,
                                activeBookId = state.activeBookId,
                                chapters = chapters,
                                activeChapterId = state.activeChapterId,
                                sortMode = settings.chapterSortMode,
                                onSelectBook = { viewModel.selectBook(it) },
                                onSelectChapter = {
                                    viewModel.selectChapter(it)
                                    scope.launch { drawerState.close() }
                                },
                                onCreateBook = { t, d, c, col -> viewModel.createBook(t, d, c, col) },
                                onUpdateBook = { viewModel.updateBook(it) },
                                onDeleteBook = { viewModel.deleteBook(it) },
                                onCreateChapter = {
                                    viewModel.createChapter()
                                    scope.launch { drawerState.close() }
                                },
                                onDeleteChapter = { viewModel.deleteChapter(it) },
                                onToggleChapterPin = { viewModel.toggleChapterPin(it) },
                                onMoveChapterOrder = { idx, up -> viewModel.moveChapterOrder(idx, up) },
                                onMoveChapterToBook = { ch, targetBook -> viewModel.moveChapterToBook(ch, targetBook) },
                                onChangeSortMode = { viewModel.setChapterSortMode(it) },
                                onOpenSearchAll = {
                                    scope.launch { drawerState.close() }
                                    activeScreen = ActiveScreen.SEARCH_ALL
                                },
                                onOpenSettings = {
                                    scope.launch { drawerState.close() }
                                    activeScreen = ActiveScreen.SETTINGS
                                }
                            )
                        }
                    ) {
                        EditorScreen(
                            state = state,
                            settings = settings,
                            bookTitle = activeBook?.title ?: "素纸写作",
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                            onTitleChange = { viewModel.onTitleChanged(it) },
                            onContentChange = { viewModel.onContentChanged(it) },
                            onUndo = { viewModel.performUndo() },
                            onRedo = { viewModel.performRedo() },
                            onInsertSnippet = { p, s -> viewModel.insertSnippet(p, s) },
                            onInsertLinePrefix = { viewModel.insertLinePrefix(it) },
                            onInsertTimestamp = { viewModel.insertTimestamp() },
                            onTogglePreview = { viewModel.togglePreviewMode() },
                            onToggleFocus = { viewModel.toggleFocusMode() },
                            onToggleTypewriter = { viewModel.setTypewriterMode(!settings.typewriterMode) },
                            onOpenHistory = { showHistorySheet = true },
                            onOpenStats = { showStatsSheet = true },
                            onOpenAppearance = { showAppearanceSheet = true },
                            onOpenSettings = { activeScreen = ActiveScreen.SETTINGS },
                            onLockNow = { viewModel.lockNow() },
                            onOpenFind = { viewModel.openFindBar() },
                            onCloseFind = { viewModel.closeFindBar() },
                            onFindQueryChange = { viewModel.onFindQueryChanged(it) },
                            onReplaceQueryChange = { viewModel.onReplaceQueryChanged(it) },
                            onToggleFindIgnoreCase = { viewModel.toggleFindIgnoreCase() },
                            onPrevMatch = { viewModel.prevMatch() },
                            onNextMatch = { viewModel.nextMatch() },
                            onReplaceOne = { viewModel.replaceCurrentMatch() },
                            onReplaceAll = { viewModel.replaceAllMatches() }
                        )
                    }
                }

                ActiveScreen.SETTINGS -> {
                    SettingsScreen(
                        settings = settings,
                        isSyncing = state.isSyncing,
                        syncMessage = state.syncMessage,
                        biometricSupported = biometricSupported,
                        onExportChapter = { format ->
                            scope.launch {
                                val (name, content) = viewModel.buildCurrentChapterExport(format)
                                pendingExportContent = content
                                createDocumentLauncher.launch(name)
                            }
                        },
                        onExportBook = { format ->
                            scope.launch {
                                val (name, content) = viewModel.buildCurrentBookExport(format)
                                pendingExportContent = content
                                createDocumentLauncher.launch(name)
                            }
                        },
                        onExportJsonBackup = {
                            scope.launch {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                                pendingExportContent = viewModel.buildJsonBackup(includeSnapshots = true)
                                createDocumentLauncher.launch("purepaper_backup_$stamp.json")
                            }
                        },
                        onImportTextChapter = {
                            importTextLauncher.launch(arrayOf("text/plain", "text/markdown", "*/*"))
                        },
                        onImportJsonBackup = {
                            importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        onSaveWebDav = { u, user, p, path -> viewModel.saveWebDavConfig(u, user, p, path) },
                        onTestWebDav = { u, user, p, path -> viewModel.testWebDavConnection(u, user, p, path) },
                        onUploadWebDav = { viewModel.uploadToWebDav() },
                        onDownloadWebDav = { viewModel.downloadFromWebDav() },
                        onSetupPin = { viewModel.setupPin(it) },
                        onDisableLock = { viewModel.disableAppLock() },
                        onBiometricChange = { viewModel.setBiometricEnabled(it) },
                        onAutoLockTimeoutChange = { viewModel.setAutoLockTimeout(it) },
                        onHideInRecentsChange = { viewModel.setHideInRecents(it) },
                        onBack = { activeScreen = ActiveScreen.EDITOR }
                    )
                }

                ActiveScreen.SEARCH_ALL -> {
                    SearchAllScreen(
                        query = searchQuery,
                        results = searchResults,
                        books = books,
                        onQueryChange = { viewModel.updateSearchQuery(it) },
                        onSelectChapter = {
                            viewModel.selectChapter(it)
                            activeScreen = ActiveScreen.EDITOR
                        },
                        onBack = { activeScreen = ActiveScreen.EDITOR }
                    )
                }
            }
        }
    }

    if (showHistorySheet) {
        HistorySheet(
            currentContent = state.contentValue.text,
            snapshots = snapshots,
            onCreateSnapshot = { viewModel.createManualSnapshot() },
            onRestoreSnapshot = { viewModel.restoreSnapshot(it) },
            onDeleteSnapshot = { viewModel.deleteSnapshot(it) },
            onDismiss = { showHistorySheet = false }
        )
    }

    if (showStatsSheet) {
        StatsSheet(
            content = state.contentValue.text,
            bookTotalWords = bookTotalWords,
            chapterCount = chapters.size,
            todayWords = todayStat?.wordsWritten ?: 0,
            dailyGoal = settings.dailyGoalWords,
            onDailyGoalChange = { viewModel.setDailyGoal(it) },
            onDismiss = { showStatsSheet = false }
        )
    }

    if (showAppearanceSheet) {
        AppearanceSheet(
            settings = settings,
            onSelectTheme = { viewModel.setTheme(it) },
            onSelectFont = { viewModel.setFont(it) },
            onFontSizeChange = { viewModel.setFontSize(it) },
            onLineHeightChange = { viewModel.setLineHeight(it) },
            onParagraphSpacingChange = { viewModel.setParagraphSpacing(it) },
            onHorizontalPaddingChange = { viewModel.setHorizontalPadding(it) },
            onFirstLineIndentChange = { viewModel.setFirstLineIndent(it) },
            onTypewriterModeChange = { viewModel.setTypewriterMode(it) },
            onKeepScreenOnChange = { viewModel.setKeepScreenOn(it) },
            onShowWordCountChange = { viewModel.setShowWordCount(it) },
            onShowQuickToolbarChange = { viewModel.setShowQuickToolbar(it) },
            onDismiss = { showAppearanceSheet = false }
        )
    }
}

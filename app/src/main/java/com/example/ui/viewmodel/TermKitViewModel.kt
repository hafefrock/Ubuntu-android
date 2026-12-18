package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CommandHistoryEntity
import com.example.data.local.QuickSnippetEntity
import com.example.data.local.TermKitDatabase
import com.example.data.local.TermuxPackageEntity
import com.example.data.local.TermuxReleaseEntity
import com.example.data.local.TerminalPreferences
import com.example.data.local.TerminalSettings
import com.example.data.remote.MirrorCheckResult
import com.example.data.remote.ReleaseAssetItem
import com.example.data.remote.TermuxCommitItem
import com.example.data.remote.TermuxRemoteService
import com.example.data.repository.TermuxRepository
import com.example.terminal.AnsiParser
import com.example.terminal.CursorStyle
import com.example.terminal.ShellEngine
import com.example.terminal.TerminalLine
import com.example.terminal.TerminalLineKind
import com.example.terminal.TerminalSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

enum class PackageFilter(val label: String) {
    ALL("Semua"),
    TRACKED("Dipantau"),
    UPGRADABLE("Pembaruan")
}

data class UpdatesUiState(
    val isCheckingReleases: Boolean = false,
    val isLoadingCommits: Boolean = false,
    val isCheckingMirrors: Boolean = false,
    val commits: List<TermuxCommitItem> = emptyList(),
    val mirrors: List<MirrorCheckResult> = emptyList(),
    val errorMessage: String? = null,
    val lastFeedback: String? = null
)

data class PackagesUiState(
    val searchQuery: String = "",
    val selectedFilter: PackageFilter = PackageFilter.ALL,
    val selectedSection: String? = null,
    val isSyncing: Boolean = false,
    val syncMessage: String = "",
    val errorMessage: String? = null
)

class TermKitViewModel(application: Application) : AndroidViewModel(application) {
    private val database = TermKitDatabase.getInstance(application)
    private val preferences = TerminalPreferences(application)
    private val remoteService = TermuxRemoteService()
    val repository = TermuxRepository(
        packageDao = database.packageDao(),
        historyDao = database.historyDao(),
        releaseDao = database.releaseDao(),
        snippetDao = database.snippetDao(),
        preferences = preferences,
        remoteService = remoteService
    )
    val shellEngine = ShellEngine(application, repository)

    private val lineIdCounter = AtomicLong(1L)
    private var sessionCounter = 1
    private val runningJobs = mutableMapOf<String, Job>()
    private var historyNavIndex: Int = -1

    private val _isSettingsLoaded = MutableStateFlow(false)
    val isSettingsLoaded: StateFlow<Boolean> = _isSettingsLoaded.asStateFlow()

    val settings: StateFlow<TerminalSettings> = repository.settings
        .onEach { _isSettingsLoaded.value = true }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TerminalSettings()
        )

    val packages: StateFlow<List<TermuxPackageEntity>> = repository.packages.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val trackedCount: StateFlow<Int> = repository.trackedCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 0
    )

    val upgradableCount: StateFlow<Int> = repository.upgradableCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 0
    )

    val history: StateFlow<List<CommandHistoryEntity>> = repository.history.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val releases: StateFlow<List<TermuxReleaseEntity>> = repository.releases.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val snippets: StateFlow<List<QuickSnippetEntity>> = repository.snippets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _sessions = MutableStateFlow<List<TerminalSession>>(emptyList())
    val sessions: StateFlow<List<TerminalSession>> = _sessions.asStateFlow()

    private val _activeSessionId = MutableStateFlow("")
    val activeSessionId: StateFlow<String> = _activeSessionId.asStateFlow()

    private val _commandInput = MutableStateFlow("")
    val commandInput: StateFlow<String> = _commandInput.asStateFlow()

    private val _ctrlActive = MutableStateFlow(false)
    val ctrlActive: StateFlow<Boolean> = _ctrlActive.asStateFlow()

    private val _altActive = MutableStateFlow(false)
    val altActive: StateFlow<Boolean> = _altActive.asStateFlow()

    private val _packagesUi = MutableStateFlow(PackagesUiState())
    val packagesUi: StateFlow<PackagesUiState> = _packagesUi.asStateFlow()

    private val _updatesUi = MutableStateFlow(UpdatesUiState())
    val updatesUi: StateFlow<UpdatesUiState> = _updatesUi.asStateFlow()

    private val _toastEvent = MutableStateFlow<String?>(null)
    val toastEvent: StateFlow<String?> = _toastEvent.asStateFlow()

    init {
        val first = createSessionObject("Sesi 1")
        _sessions.value = listOf(first)
        _activeSessionId.value = first.id
    }

    private fun createSessionObject(title: String): TerminalSession {
        val currentSettings = settings.value
        val bannerLines = shellEngine.welcomeBanner(currentSettings).map { (txt, kind) ->
            TerminalLine(id = lineIdCounter.incrementAndGet(), text = txt, kind = kind)
        }
        return TerminalSession(
            title = title,
            workingDir = shellEngine.homeDir.absolutePath,
            envVars = shellEngine.defaultEnvVars(),
            lines = bannerLines
        )
    }

    fun clearToast() {
        _toastEvent.value = null
    }

    fun createNewSession() {
        sessionCounter++
        val newSession = createSessionObject("Sesi $sessionCounter")
        _sessions.update { it + newSession }
        _activeSessionId.value = newSession.id
        _commandInput.value = ""
        historyNavIndex = -1
    }

    fun selectSession(sessionId: String) {
        if (_sessions.value.any { it.id == sessionId }) {
            _activeSessionId.value = sessionId
            historyNavIndex = -1
        }
    }

    fun renameSession(sessionId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        _sessions.update { list ->
            list.map { if (it.id == sessionId) it.copy(title = clean.take(18)) else it }
        }
    }

    fun closeSession(sessionId: String) {
        shellEngine.stopSession(sessionId)
        runningJobs.remove(sessionId)?.cancel()
        val current = _sessions.value
        if (current.size <= 1) {
            val reset = createSessionObject("Sesi 1")
            _sessions.value = listOf(reset)
            _activeSessionId.value = reset.id
            return
        }
        val remaining = current.filterNot { it.id == sessionId }
        _sessions.value = remaining
        if (_activeSessionId.value == sessionId) {
            _activeSessionId.value = remaining.last().id
        }
    }

    fun updateCommandInput(value: String) {
        if (_ctrlActive.value && value.length > _commandInput.value.length) {
            val addedChar = value.last().lowercaseChar()
            _ctrlActive.value = false
            handleCtrlShortcut(addedChar)
            return
        }
        _commandInput.value = value
        historyNavIndex = -1
    }

    fun toggleCtrl() {
        _ctrlActive.update { !it }
    }

    fun toggleAlt() {
        _altActive.update { !it }
    }

    fun handleCtrlShortcut(key: Char) {
        when (key) {
            'c' -> {
                val active = activeSessionOrNull() ?: return
                if (active.isRunning) {
                    stopActiveSession()
                } else if (_commandInput.value.isNotEmpty()) {
                    appendLine(active.id, "${shellEngine.formatPromptPath(active.workingDir)} \$ ${_commandInput.value}^C", TerminalLineKind.WARNING)
                    _commandInput.value = ""
                }
            }
            'l' -> clearActiveTerminal()
            'd' -> {
                if (_commandInput.value.isNotEmpty()) {
                    _commandInput.value = ""
                } else {
                    _toastEvent.value = "Gunakan perintah 'exit' untuk menutup sesi"
                }
            }
            'u' -> _commandInput.value = ""
            else -> {
                _toastEvent.value = "CTRL+${key.uppercaseChar()}"
            }
        }
    }

    fun navigateHistory(up: Boolean) {
        val items = history.value.map { it.command }.distinct()
        if (items.isEmpty()) return
        if (up) {
            val next = (historyNavIndex + 1).coerceAtMost(items.lastIndex)
            historyNavIndex = next
            _commandInput.value = items[next]
        } else {
            val next = historyNavIndex - 1
            if (next < 0) {
                historyNavIndex = -1
                _commandInput.value = ""
            } else {
                historyNavIndex = next
                _commandInput.value = items[next]
            }
        }
    }

    fun clearActiveTerminal() {
        val id = _activeSessionId.value
        _sessions.update { list ->
            list.map { if (it.id == id) it.copy(lines = emptyList()) else it }
        }
    }

    fun stopActiveSession() {
        val id = _activeSessionId.value
        shellEngine.stopSession(id)
        runningJobs.remove(id)?.cancel()
        appendLine(id, "^C — Proses dihentikan oleh pengguna.", TerminalLineKind.WARNING)
        _sessions.update { list ->
            list.map {
                if (it.id == id) it.copy(isRunning = false, currentCommand = "", lastExitCode = 130) else it
            }
        }
    }

    fun submitCommand(overrideCommand: String? = null) {
        val raw = (overrideCommand ?: _commandInput.value).trim()
        val session = activeSessionOrNull() ?: return
        if (overrideCommand == null) {
            _commandInput.value = ""
        }
        _ctrlActive.value = false
        _altActive.value = false
        historyNavIndex = -1

        val promptPrefix = if (settings.value.sendTerminalToUbuntu) {
            "root@${settings.value.activeDistro}:~ #"
        } else {
            "${shellEngine.formatPromptPath(session.workingDir)} $"
        }
        appendLine(session.id, "$promptPrefix $raw", TerminalLineKind.PROMPT)
        if (raw.isEmpty()) return

        val isLocalOnly = raw == "clear" || raw == "cls" || raw == "help" || raw == "history" ||
            raw == "exit" || raw.startsWith("termux-") || raw.startsWith("pkg ")
        if (settings.value.sendTerminalToUbuntu && !isLocalOnly) {
            val distro = settings.value.activeDistro.ifBlank { "ubuntu" }
            val safe = raw.replace("'", "'\"'\"'")
            val bridgeCmd = "proot-distro login $distro -- sh -c '$safe'"
            when (val res = com.example.terminal.TermuxBridge.sendCommand(getApplication(), bridgeCmd)) {
                is com.example.terminal.BridgeResult.Success -> {
                    appendLine(session.id, "\u001B[32m[✓]\u001B[0m Dikirim ke $distro (via Termux).", TerminalLineKind.SUCCESS)
                }
                is com.example.terminal.BridgeResult.NeedsSetup -> {
                    appendLine(session.id, "\u001B[33m[!]\u001B[0m ${res.message}", TerminalLineKind.WARNING)
                }
                is com.example.terminal.BridgeResult.Error -> {
                    appendLine(session.id, "E: ${res.message}", TerminalLineKind.STDERR)
                }
            }
            viewModelScope.launch {
                repository.logCommand(raw, "$distro:~", 0, 0L)
            }
            return
        }

        if (session.isRunning) {
            appendLine(session.id, "Tunggu perintah sebelumnya selesai atau tekan CTRL+C.", TerminalLineKind.WARNING)
            return
        }

        _sessions.update { list ->
            list.map {
                if (it.id == session.id) it.copy(isRunning = true, currentCommand = raw) else it
            }
        }

        val startMs = System.currentTimeMillis()
        val job = viewModelScope.launch {
            val result = shellEngine.execute(
                session = session,
                rawInput = raw,
                settings = settings.value,
                emit = { lineText, kind ->
                    appendLine(session.id, lineText, kind)
                }
            )
            val durationMs = System.currentTimeMillis() - startMs
            repository.logCommand(raw, session.workingDir, result.exitCode, durationMs)

            if (result.clearRequested) {
                clearActiveTerminal()
            }
            if (result.exitSessionRequested) {
                closeSession(session.id)
                return@launch
            }
            _sessions.update { list ->
                list.map { s ->
                    if (s.id == session.id) {
                        s.copy(
                            workingDir = result.newWorkingDir ?: s.workingDir,
                            envVars = result.newEnvVars ?: s.envVars,
                            aliases = result.newAliases ?: s.aliases,
                            isRunning = false,
                            currentCommand = "",
                            lastExitCode = result.exitCode
                        )
                    } else s
                }
            }
            runningJobs.remove(session.id)
        }
        runningJobs[session.id] = job
    }

    fun activeSessionPlainText(): String {
        val active = activeSessionOrNull() ?: return ""
        return active.lines.joinToString("\n") { AnsiParser.stripAnsi(it.text) }
    }

    fun activeSessionOrNull(): TerminalSession? =
        _sessions.value.firstOrNull { it.id == _activeSessionId.value } ?: _sessions.value.firstOrNull()

    private fun appendLine(sessionId: String, text: String, kind: TerminalLineKind) {
        val splitLines = text.split('\n')
        val newEntries = splitLines.map { line ->
            TerminalLine(id = lineIdCounter.incrementAndGet(), text = line, kind = kind)
        }
        _sessions.update { list ->
            list.map { session ->
                if (session.id == sessionId) {
                    val combined = (session.lines + newEntries).takeLast(600)
                    session.copy(lines = combined)
                } else session
            }
        }
    }

    // --- Packages Screen ---

    fun updatePackageSearch(query: String) {
        _packagesUi.update { it.copy(searchQuery = query) }
    }

    fun selectPackageFilter(filter: PackageFilter) {
        _packagesUi.update { it.copy(selectedFilter = filter) }
    }

    fun selectPackageSection(section: String?) {
        _packagesUi.update { it.copy(selectedSection = section) }
    }

    fun syncPackagesFromTermux() {
        if (_packagesUi.value.isSyncing) return
        viewModelScope.launch {
            _packagesUi.update {
                it.copy(isSyncing = true, syncMessage = "Menghubungkan ke repositori Termux...", errorMessage = null)
            }
            val currentSettings = settings.value
            val result = repository.syncTermuxPackageIndex(
                preferredMirror = currentSettings.mirrorUrl,
                architecture = currentSettings.architecture,
                onProgress = { msg ->
                    _packagesUi.update { it.copy(syncMessage = msg) }
                }
            )
            result.fold(
                onSuccess = { info ->
                    _packagesUi.update {
                        it.copy(
                            isSyncing = false,
                            syncMessage = "Sinkron ${info.totalPackages} paket (${info.architecture}) selesai",
                            errorMessage = null
                        )
                    }
                    _toastEvent.value = "${info.totalPackages} paket Termux tersinkronisasi"
                },
                onFailure = { err ->
                    _packagesUi.update {
                        it.copy(
                            isSyncing = false,
                            syncMessage = "",
                            errorMessage = err.localizedMessage ?: "Gagal menyinkronkan indeks Termux"
                        )
                    }
                }
            )
        }
    }

    fun toggleTrackPackage(pkg: TermuxPackageEntity) {
        viewModelScope.launch {
            val next = !pkg.isTracked
            repository.setPackageTracked(pkg.name, next)
            _toastEvent.value = if (next) {
                "${pkg.name} ditambahkan ke daftar pantau"
            } else {
                "${pkg.name} dihapus dari daftar pantau"
            }
        }
    }

    fun upgradeAllTracked() {
        viewModelScope.launch {
            val updated = repository.upgradeAllTrackedPackages()
            _toastEvent.value = if (updated > 0) {
                "$updated paket terpantau diperbarui ke versi terbaru"
            } else {
                "Semua paket terpantau sudah terbaru"
            }
        }
    }

    // --- Updates Screen ---

    fun refreshTermuxUpdates() {
        viewModelScope.launch {
            _updatesUi.update { it.copy(isCheckingReleases = true, errorMessage = null, lastFeedback = null) }
            val result = repository.refreshTermuxReleases()
            result.fold(
                onSuccess = { list ->
                    val latestTag = list.firstOrNull()?.tagName.orEmpty()
                    _updatesUi.update {
                        it.copy(
                            isCheckingReleases = false,
                            errorMessage = null,
                            lastFeedback = if (latestTag.isNotBlank()) "Rilis terbaru: $latestTag" else "Data rilis diperbarui"
                        )
                    }
                },
                onFailure = { err ->
                    _updatesUi.update {
                        it.copy(
                            isCheckingReleases = false,
                            errorMessage = err.localizedMessage ?: "Gagal memeriksa rilis Termux dari GitHub"
                        )
                    }
                }
            )
        }
        loadRecentCommits()
        checkMirrors()
    }

    fun loadRecentCommits() {
        viewModelScope.launch {
            _updatesUi.update { it.copy(isLoadingCommits = true) }
            val result = repository.fetchRecentPackageCommits()
            _updatesUi.update { state ->
                state.copy(
                    isLoadingCommits = false,
                    commits = result.getOrDefault(state.commits)
                )
            }
        }
    }

    fun checkMirrors() {
        viewModelScope.launch {
            _updatesUi.update { it.copy(isCheckingMirrors = true) }
            val results = repository.checkAllMirrors()
            _updatesUi.update { it.copy(isCheckingMirrors = false, mirrors = results) }
        }
    }

    fun parseReleaseAssets(assetsJson: String): List<ReleaseAssetItem> =
        repository.parseAssets(assetsJson)

    // --- Settings & Snippets ---

    fun setTheme(themeId: String) = viewModelScope.launch { preferences.setTheme(themeId) }
    fun setFontSize(sizeSp: Float) = viewModelScope.launch { preferences.setFontSize(sizeSp) }
    fun setCursorStyle(style: CursorStyle) = viewModelScope.launch { preferences.setCursorStyle(style) }
    fun setShowExtraKeys(show: Boolean) = viewModelScope.launch { preferences.setShowExtraKeys(show) }
    fun setHapticFeedback(enabled: Boolean) = viewModelScope.launch { preferences.setHapticFeedback(enabled) }
    fun setArchitecture(arch: String) = viewModelScope.launch { preferences.setArchitecture(arch) }
    fun setMirrorUrl(url: String) = viewModelScope.launch { preferences.setMirrorUrl(url) }
    fun setActiveDistro(distro: String) = viewModelScope.launch { preferences.setActiveDistro(distro) }
    fun setSendTerminalToUbuntu(enabled: Boolean) = viewModelScope.launch { preferences.setSendTerminalToUbuntu(enabled) }
    fun setUiMode(mode: String) = viewModelScope.launch { preferences.setUiMode(mode) }
    fun setUbuntuInstalled(installed: Boolean) = viewModelScope.launch { preferences.setUbuntuInstalled(installed) }
    fun setPermissionOnboardingDone(done: Boolean) = viewModelScope.launch { preferences.setPermissionOnboardingDone(done) }

    private val _isDesktopPoweredOn = MutableStateFlow(false)
    val isDesktopPoweredOn: StateFlow<Boolean> = _isDesktopPoweredOn.asStateFlow()

    fun setDesktopPoweredOn(on: Boolean) {
        _isDesktopPoweredOn.value = on
    }

    fun addSnippet(title: String, command: String, category: String) {
        if (title.isBlank() || command.isBlank()) return
        viewModelScope.launch {
            repository.addSnippet(title, command, category)
            _toastEvent.value = "Cuplikan perintah disimpan"
        }
    }

    fun deleteSnippet(id: Long) {
        viewModelScope.launch {
            repository.deleteSnippet(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _toastEvent.value = "Riwayat perintah dibersihkan"
        }
    }

    fun formatPromptPath(workingDir: String): String = shellEngine.formatPromptPath(workingDir)

    override fun onCleared() {
        super.onCleared()
        runningJobs.values.forEach { it.cancel() }
        _sessions.value.forEach { shellEngine.stopSession(it.id) }
    }
}

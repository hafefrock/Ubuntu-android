package com.ubuntu.android.ui.viewmodel

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ubuntu.android.data.local.ActiveTermuxTask
import com.ubuntu.android.data.local.CommandHistoryEntity
import com.ubuntu.android.data.local.QuickSnippetEntity
import com.ubuntu.android.data.local.TermKitDatabase
import com.ubuntu.android.data.local.TermuxPackageEntity
import com.ubuntu.android.data.local.TermuxReleaseEntity
import com.ubuntu.android.data.local.TerminalPreferences
import com.ubuntu.android.data.local.TerminalSettings
import com.ubuntu.android.data.remote.MirrorCheckResult
import com.ubuntu.android.data.remote.ReleaseAssetItem
import com.ubuntu.android.data.remote.TermuxCommitItem
import com.ubuntu.android.data.remote.TermuxRemoteService
import com.ubuntu.android.data.repository.TermuxRepository
import com.ubuntu.android.terminal.AnsiParser
import com.ubuntu.android.terminal.BridgeResult
import com.ubuntu.android.terminal.CursorStyle
import com.ubuntu.android.terminal.ProotEvent
import com.ubuntu.android.terminal.ProotRuntime
import com.ubuntu.android.terminal.ShellEngine
import com.ubuntu.android.terminal.TerminalLine
import com.ubuntu.android.terminal.TerminalLineKind
import com.ubuntu.android.terminal.TerminalSession
import com.ubuntu.android.ui.os.CuratedUbuntuApps
import com.ubuntu.android.ui.os.InstalledUbuntuApp
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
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

/**
 * NOTE ON ARCHITECTURE (2026-12-18): this ViewModel used to dispatch every Ubuntu/apt
 * action to the separate Termux app via Intent `RUN_COMMAND`, with results coming back
 * asynchronously through an `am start` callback into MainActivity (see git history for
 * the old TermuxBridge-based implementation). That dependency has been removed:
 * Ubuntu now runs directly inside this app's own process tree via [ProotRuntime], so
 * every function below executes synchronously inside a coroutine and reports its own
 * result — no more waiting on a deep-link callback. [ActiveTermuxTask] bookkeeping in
 * TerminalPreferences is still reused as-is purely as a generic "something is running,
 * show the loading overlay" signal, so existing UI screens keep working unchanged.
 */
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
    private val prootRuntime = ProotRuntime(application)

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

    private val _openGuiDesktopEvent = MutableStateFlow(0)
    val openGuiDesktopEvent: StateFlow<Int> = _openGuiDesktopEvent.asStateFlow()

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
        prootRuntime.killAll()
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

        val isLocalOnly = raw == "clear" || raw == "cls" || raw == "help" || raw == "history" || raw == "exit"
        if (settings.value.sendTerminalToUbuntu && !isLocalOnly) {
            val distro = settings.value.activeDistro.ifBlank { "ubuntu" }
            if (!prootRuntime.isProotAvailable()) {
                appendLine(session.id, "[!] Biner proot belum ada di jniLibs. Build ulang APK setelah workflow build-proot selesai.", TerminalLineKind.WARNING)
                return
            }
            if (!prootRuntime.isDistroInstalled(distro)) {
                appendLine(session.id, "[!] Distro '$distro' belum terpasang. Pasang dulu dari layar Power.", TerminalLineKind.WARNING)
                return
            }
            if (session.isRunning) {
                appendLine(session.id, "Tunggu perintah sebelumnya selesai atau tekan CTRL+C.", TerminalLineKind.WARNING)
                return
            }
            _sessions.update { list ->
                list.map { if (it.id == session.id) it.copy(isRunning = true, currentCommand = raw) else it }
            }
            val startMs = System.currentTimeMillis()
            val job = viewModelScope.launch {
                var exitCode = 0
                prootRuntime.exec(distro, raw).collect { event ->
                    when (event) {
                        is ProotEvent.Stdout -> appendLine(session.id, event.line, TerminalLineKind.STDOUT)
                        is ProotEvent.Stderr -> appendLine(session.id, event.line, TerminalLineKind.STDERR)
                        is ProotEvent.Exit -> exitCode = event.code
                        is ProotEvent.Failed -> {
                            appendLine(session.id, "E: ${event.message}", TerminalLineKind.STDERR)
                            exitCode = -1
                        }
                        is ProotEvent.Progress -> appendLine(session.id, event.message, TerminalLineKind.SYSTEM)
                    }
                }
                val durationMs = System.currentTimeMillis() - startMs
                repository.logCommand(raw, "$distro:~ (proot, tanpa Termux)", exitCode, durationMs)
                _sessions.update { list ->
                    list.map { s ->
                        if (s.id == session.id) s.copy(isRunning = false, currentCommand = "", lastExitCode = exitCode) else s
                    }
                }
                runningJobs.remove(session.id)
            }
            runningJobs[session.id] = job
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

    /** Official Canonical "ubuntu-base" rootfs tarballs, picked by the device's own ABI. */
    private fun pickRootfsUrlFor(distro: String): String {
        val is64 = Build.SUPPORTED_64_BIT_ABIS.isNotEmpty()
        return if (is64) {
            "https://cdimage.ubuntu.com/ubuntu-base/releases/22.04.5/release/ubuntu-base-22.04.5-base-arm64.tar.gz"
        } else {
            "https://cdimage.ubuntu.com/ubuntu-base/releases/22.04.5/release/ubuntu-base-22.04.5-base-armhf.tar.gz"
        }
    }

    /**
     * Installs the rootfs directly inside this app's own storage via [ProotRuntime] —
     * no Termux, no `proot-distro`, no `am start` callback. Progress is reported live
     * through the [ActiveTermuxTask] bookkeeping so the existing loading overlay keeps
     * working unchanged.
     */
    fun startUbuntuInstallTask(distro: String): BridgeResult {
        val safeDistro = distro.ifBlank { "ubuntu" }
        val distroLabel = safeDistro.replaceFirstChar { it.uppercase() }

        if (!prootRuntime.isProotAvailable()) {
            return BridgeResult.Error(
                "Biner proot belum ada di aplikasi (app/src/main/jniLibs). Jalankan workflow " +
                    "'Build proot binaries' di GitHub Actions lalu build ulang APK."
            )
        }
        if (prootRuntime.isDistroInstalled(safeDistro)) {
            return BridgeResult.Success("$distroLabel sudah terpasang")
        }

        val taskId = UUID.randomUUID().toString().take(8)
        val task = ActiveTermuxTask(
            id = taskId,
            label = "Memasang $distroLabel…",
            type = "install_os",
            startedAtMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            preferences.setActiveTask(task)
            val rootfsUrl = pickRootfsUrlFor(safeDistro)
            var succeeded = false
            var failureMessage: String? = null
            prootRuntime.installDistro(safeDistro, rootfsUrl).collect { event ->
                when (event) {
                    is ProotEvent.Progress -> preferences.setActiveTask(task.copy(label = event.message))
                    is ProotEvent.Exit -> succeeded = event.code == 0
                    is ProotEvent.Failed -> failureMessage = event.message
                    else -> {}
                }
            }
            preferences.setActiveTask(null)
            if (succeeded) {
                preferences.setUbuntuInstalled(true)
                _toastEvent.value = "$distroLabel terpasang langsung di dalam aplikasi (tanpa Termux)."
            } else {
                _toastEvent.value = failureMessage ?: "Gagal memasang $distroLabel."
            }
        }
        return BridgeResult.Success("Memasang $distroLabel secara mandiri di dalam aplikasi…")
    }

    /** Mirrors what the old [completeTermuxTask] did for a finished tracked task, minus
     *  the package-sync branch (handled separately by [syncInstalledPackagesFromTermux]). */
    private suspend fun finalizeTrackedTask(task: ActiveTermuxTask, succeeded: Boolean): String {
        val label = task.label.removeSuffix("…")
        if (succeeded) {
            val pkgId = task.pkgId
            val pkgName = task.pkgName
            when {
                task.type == "install_pkg" && !pkgId.isNullOrBlank() && !pkgName.isNullOrBlank() -> {
                    preferences.upsertInstalledUbuntuApp(
                        InstalledUbuntuApp(
                            id = pkgId,
                            name = pkgName,
                            aptPackage = task.aptPackage ?: pkgId,
                            launchCommand = task.launchCommand ?: pkgId,
                            category = task.pkgCategory ?: "Kustom",
                            isCustom = task.pkgIsCustom,
                            isGui = task.pkgIsGui
                        )
                    )
                }
                task.type == "remove_pkg" && !pkgId.isNullOrBlank() -> {
                    preferences.removeInstalledUbuntuApp(pkgId)
                }
                task.type == "install_gui" -> {
                    preferences.setGuiDesktopInstalled(true)
                    _openGuiDesktopEvent.update { it + 1 }
                }
            }
        }
        return when {
            succeeded && task.type == "install_gui" -> "Desktop GUI Ubuntu siap! Membuka jendela Layar GUI…"
            succeeded && task.type == "install_pkg" -> "${task.pkgName ?: label} terpasang! Kini muncul di Taskbar & Menu Start."
            succeeded && task.type == "remove_pkg" -> "${task.pkgName ?: label} dihapus dari daftar aplikasi."
            succeeded -> "Selesai: $label"
            else -> "$label gagal. Buka Terminal untuk melihat detail errornya."
        }
    }

    fun startTrackedTermuxTask(
        label: String,
        type: String,
        command: String,
        pkgMeta: InstalledUbuntuApp? = null
    ): BridgeResult {
        if (!prootRuntime.isProotAvailable()) {
            return BridgeResult.Error("Biner proot belum tersedia di aplikasi.")
        }
        val distro = settings.value.activeDistro.ifBlank { "ubuntu" }
        if (!prootRuntime.isDistroInstalled(distro)) {
            return BridgeResult.Error("Distro '$distro' belum terpasang. Pasang dulu dari layar Power.")
        }

        val taskId = UUID.randomUUID().toString().take(8)
        val task = ActiveTermuxTask(
            id = taskId,
            label = label,
            type = type,
            startedAtMs = System.currentTimeMillis(),
            pkgId = pkgMeta?.id,
            pkgName = pkgMeta?.name,
            aptPackage = pkgMeta?.aptPackage,
            launchCommand = pkgMeta?.launchCommand,
            pkgCategory = pkgMeta?.category,
            pkgIsCustom = pkgMeta?.isCustom ?: false,
            pkgIsGui = pkgMeta?.isGui ?: false
        )
        viewModelScope.launch {
            preferences.setActiveTask(task)
            var exitCode = -1
            var failureMessage: String? = null
            prootRuntime.exec(distro, command).collect { event ->
                when (event) {
                    is ProotEvent.Exit -> exitCode = event.code
                    is ProotEvent.Failed -> failureMessage = event.message
                    else -> {}
                }
            }
            val succeeded = failureMessage == null && exitCode == 0
            val feedback = finalizeTrackedTask(task, succeeded)
            preferences.setActiveTask(null)
            _toastEvent.value = failureMessage ?: feedback
        }
        return BridgeResult.Success("Dijalankan langsung di dalam aplikasi (tanpa Termux)…")
    }

    fun syncInstalledPackagesFromTermux(): BridgeResult {
        if (!prootRuntime.isProotAvailable()) {
            return BridgeResult.Error("Biner proot belum tersedia di aplikasi.")
        }
        val safeDistro = settings.value.activeDistro.ifBlank { "ubuntu" }
        if (!prootRuntime.isDistroInstalled(safeDistro)) {
            return BridgeResult.Error("Distro '$safeDistro' belum terpasang.")
        }
        val checkPairs = CuratedUbuntuApps.all.joinToString(" ") { entry ->
            val primaryPkg = entry.aptPackage.split(" ").first()
            "${entry.id}:$primaryPkg"
        }
        val cmd = "out=\"\"; for p in $checkPairs; do id=\${p%%:*}; pkg=\${p#*:}; " +
            "dpkg -s \"\$pkg\" >/dev/null 2>&1 && out=\"\${out}\${id},\"; done; printf \"%s\" \"\$out\""

        val taskId = UUID.randomUUID().toString().take(8)
        val task = ActiveTermuxTask(
            id = taskId,
            label = "Memeriksa paket terpasang di $safeDistro…",
            type = "sync_pkgs",
            startedAtMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            preferences.setActiveTask(task)
            val output = StringBuilder()
            var failureMessage: String? = null
            prootRuntime.exec(safeDistro, cmd).collect { event ->
                when (event) {
                    is ProotEvent.Stdout -> output.append(event.line)
                    is ProotEvent.Failed -> failureMessage = event.message
                    else -> {}
                }
            }
            preferences.setActiveTask(null)
            if (failureMessage != null) {
                _toastEvent.value = failureMessage
                return@launch
            }
            val ids = output.toString().split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            val matched = CuratedUbuntuApps.all.filter { it.id in ids }.map { it.toInstalled() }
            preferences.syncCuratedUbuntuApps(matched)
            _toastEvent.value = "${matched.size} aplikasi Ubuntu terdeteksi & disinkronkan"
        }
        return BridgeResult.Success("Memeriksa paket terpasang di $safeDistro…")
    }

    private fun buildStartGuiShellSnippet(): String =
        "mkdir -p ~/.vnc && " +
        "printf '#!/bin/sh\\nunset SESSION_MANAGER\\nunset DBUS_SESSION_BUS_ADDRESS\\nexec dbus-launch --exit-with-session startxfce4\\n' > ~/.vnc/xstartup && " +
        "chmod +x ~/.vnc/xstartup && " +
        "([ -e /tmp/.X1-lock ] || vncserver :1 -geometry 1280x720 -localhost yes -SecurityTypes None) && " +
        "(pgrep -f 'websockify.*6080' >/dev/null 2>&1 || nohup websockify --web=/usr/share/novnc 127.0.0.1:6080 127.0.0.1:5901 >/tmp/novnc.log 2>&1 &)"

    fun installAndStartGuiDesktop(): BridgeResult {
        val inner = "export DEBIAN_FRONTEND=noninteractive && apt update && " +
            "apt install -y xfce4 xfce4-goodies dbus-x11 tigervnc-standalone-server novnc python3-websockify procps && " +
            buildStartGuiShellSnippet()
        return startTrackedTermuxTask(
            label = "Memasang Desktop GUI Ubuntu (XFCE + noVNC)…",
            type = "install_gui",
            command = inner
        )
    }

    fun startGuiDesktopServer(): BridgeResult {
        if (!prootRuntime.isProotAvailable()) return BridgeResult.Error("Biner proot belum tersedia.")
        val safeDistro = settings.value.activeDistro.ifBlank { "ubuntu" }
        if (!prootRuntime.isDistroInstalled(safeDistro)) {
            return BridgeResult.Error("Distro '$safeDistro' belum terpasang.")
        }
        viewModelScope.launch {
            prootRuntime.exec(safeDistro, buildStartGuiShellSnippet()).collect { }
        }
        return BridgeResult.Success("Menjalankan server GUI di dalam aplikasi…")
    }

    fun stopGuiDesktopServer(): BridgeResult {
        if (!prootRuntime.isProotAvailable()) return BridgeResult.Error("Biner proot belum tersedia.")
        val safeDistro = settings.value.activeDistro.ifBlank { "ubuntu" }
        val inner = "vncserver -kill :1 2>/dev/null || true; pkill -f 'websockify.*6080' 2>/dev/null || true"
        viewModelScope.launch {
            prootRuntime.exec(safeDistro, inner).collect { }
        }
        return BridgeResult.Success("Server GUI dihentikan.")
    }

    fun launchUbuntuApp(app: InstalledUbuntuApp): BridgeResult {
        if (!prootRuntime.isProotAvailable()) return BridgeResult.Error("Biner proot belum tersedia.")
        val distro = settings.value.activeDistro.ifBlank { "ubuntu" }
        if (!prootRuntime.isDistroInstalled(distro)) {
            return BridgeResult.Error("Distro '$distro' belum terpasang.")
        }
        if (app.isGui) {
            val guiInner = "(pgrep -f 'websockify.*6080' >/dev/null 2>&1 || (${buildStartGuiShellSnippet()})) && " +
                "DISPLAY=:1 nohup ${app.launchCommand} >/tmp/gui_app.log 2>&1 &"
            viewModelScope.launch {
                prootRuntime.exec(distro, guiInner).collect { }
                _openGuiDesktopEvent.update { it + 1 }
            }
            return BridgeResult.Success("Membuka ${app.name} di Desktop GUI…")
        }

        val session = activeSessionOrNull()
        if (session != null) {
            submitCommand(app.launchCommand)
        } else {
            viewModelScope.launch { prootRuntime.exec(distro, app.launchCommand).collect { } }
        }
        return BridgeResult.Success("Menjalankan ${app.name}…")
    }

    /** Kept for compatibility with any lingering Intent-callback entry points; the new
     *  install/track functions above finalize their own task synchronously and no
     *  longer rely on this being invoked externally. */
    fun completeTermuxTask(
        taskId: String?,
        exitCode: Int?,
        syncedPkgIds: String? = null
    ) {
        val current = settings.value.activeTask
        val succeeded = exitCode == null || exitCode == 0

        if (syncedPkgIds != null && succeeded) {
            val ids = syncedPkgIds.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            val matched = CuratedUbuntuApps.all.filter { it.id in ids }.map { it.toInstalled() }
            viewModelScope.launch {
                preferences.syncCuratedUbuntuApps(matched)
                preferences.setActiveTask(null)
            }
            _toastEvent.value = "${matched.size} aplikasi Ubuntu terdeteksi & disinkronkan"
            return
        }

        val matches = current != null && (taskId.isNullOrBlank() || current.id == taskId)
        if (matches || current != null && taskId == null) {
            viewModelScope.launch {
                val feedback = if (current != null) finalizeTrackedTask(current, succeeded) else null
                preferences.setActiveTask(null)
                _toastEvent.value = feedback
            }
        } else if (!taskId.isNullOrBlank()) {
            viewModelScope.launch { preferences.setActiveTask(null) }
        }
    }

    fun dismissActiveTask() {
        viewModelScope.launch {
            preferences.setActiveTask(null)
            _toastEvent.value = "Loading ditutup."
        }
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
        prootRuntime.killAll()
    }
}

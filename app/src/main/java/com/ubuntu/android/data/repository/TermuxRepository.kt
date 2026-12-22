package com.ubuntu.android.data.repository

import com.ubuntu.android.data.local.CommandHistoryDao
import com.ubuntu.android.data.local.CommandHistoryEntity
import com.ubuntu.android.data.local.QuickSnippetDao
import com.ubuntu.android.data.local.QuickSnippetEntity
import com.ubuntu.android.data.local.TermuxMirrors
import com.ubuntu.android.data.local.TermuxPackageDao
import com.ubuntu.android.data.local.TermuxPackageEntity
import com.ubuntu.android.data.local.TermuxReleaseDao
import com.ubuntu.android.data.local.TermuxReleaseEntity
import com.ubuntu.android.data.local.TerminalPreferences
import com.ubuntu.android.data.remote.AptPackagesParser
import com.ubuntu.android.data.remote.MirrorCheckResult
import com.ubuntu.android.data.remote.ReleaseAssetItem
import com.ubuntu.android.data.remote.TermuxCommitItem
import com.ubuntu.android.data.remote.TermuxRemoteService
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class PackageSyncResult(
    val mirrorUsed: String,
    val architecture: String,
    val totalPackages: Int,
    val upgradableCount: Int,
    val elapsedMs: Long
)

class TermuxRepository(
    private val packageDao: TermuxPackageDao,
    private val historyDao: CommandHistoryDao,
    private val releaseDao: TermuxReleaseDao,
    private val snippetDao: QuickSnippetDao,
    private val preferences: TerminalPreferences,
    private val remoteService: TermuxRemoteService
) {
    private val assetsListAdapter by lazy {
        val type = Types.newParameterizedType(List::class.java, ReleaseAssetItem::class.java)
        remoteService.moshi.adapter<List<ReleaseAssetItem>>(type)
    }

    val packages: Flow<List<TermuxPackageEntity>> = packageDao.observeAll()
    val trackedCount: Flow<Int> = packageDao.observeTrackedCount()
    val upgradableCount: Flow<Int> = packageDao.observeUpgradableCount()
    val history: Flow<List<CommandHistoryEntity>> = historyDao.observeRecent()
    val releases: Flow<List<TermuxReleaseEntity>> = releaseDao.observeAll()
    val snippets: Flow<List<QuickSnippetEntity>> = snippetDao.observeAll()
    val settings = preferences.settings

    suspend fun getPackageCount(): Int = packageDao.count()
    suspend fun getPackage(name: String): TermuxPackageEntity? = packageDao.getByName(name)
    suspend fun searchPackages(query: String, limit: Int = 40): List<TermuxPackageEntity> =
        packageDao.search(query, limit)

    suspend fun getUpgradablePackages(): List<TermuxPackageEntity> = packageDao.getUpgradable()

    suspend fun getRecentHistory(): List<CommandHistoryEntity> = historyDao.getRecent()

    suspend fun logCommand(command: String, workingDir: String, exitCode: Int, durationMs: Long) {
        if (command.isBlank()) return
        historyDao.insert(
            CommandHistoryEntity(
                command = command,
                workingDir = workingDir,
                exitCode = exitCode,
                durationMs = durationMs
            )
        )
    }

    suspend fun clearHistory() {
        historyDao.clearAll()
    }

    suspend fun addSnippet(title: String, command: String, category: String) {
        snippetDao.insert(
            QuickSnippetEntity(
                title = title.trim(),
                command = command.trim(),
                category = category.trim().ifBlank { "Umum" }
            )
        )
    }

    suspend fun deleteSnippet(id: Long) {
        snippetDao.deleteById(id)
    }

    suspend fun setPackageTracked(name: String, tracked: Boolean) {
        val pkg = packageDao.getByName(name) ?: return
        packageDao.updateTracking(
            name = name,
            tracked = tracked,
            trackedVersion = if (tracked) pkg.version else null
        )
    }

    suspend fun upgradeAllTrackedPackages(): Int = packageDao.upgradeAllTracked()

    suspend fun syncTermuxPackageIndex(
        preferredMirror: String,
        architecture: String,
        onProgress: (String) -> Unit = {}
    ): Result<PackageSyncResult> = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val mirrorCandidates = buildList {
            add(preferredMirror)
            TermuxMirrors.options.map { it.url }.forEach { if (it != preferredMirror) add(it) }
        }

        var lastError: Exception? = null
        for (mirror in mirrorCandidates) {
            try {
                onProgress("Menghubungkan ke $mirror ($architecture)...")
                val rawIndex = remoteService.fetchAptPackagesIndex(mirror, architecture)
                onProgress("Memproses daftar paket Termux...")
                val existingMap = packageDao.getAll().associateBy { it.name }
                val parsed = AptPackagesParser.parse(
                    rawText = rawIndex,
                    fallbackArch = architecture,
                    existingMap = existingMap
                )
                if (parsed.isEmpty()) {
                    throw IllegalStateException("Indeks paket kosong dari $mirror")
                }
                packageDao.upsertAll(parsed)
                val now = System.currentTimeMillis()
                preferences.recordPackageSync(now)
                val upgradable = parsed.count { it.hasUpdate }
                return@withContext Result.success(
                    PackageSyncResult(
                        mirrorUsed = mirror,
                        architecture = architecture,
                        totalPackages = parsed.size,
                        upgradableCount = upgradable,
                        elapsedMs = now - start
                    )
                )
            } catch (e: Exception) {
                lastError = e
                onProgress("Gagal di $mirror, mencoba mirror cadangan...")
            }
        }
        Result.failure(lastError ?: IllegalStateException("Semua mirror Termux tidak dapat dijangkau"))
    }

    suspend fun refreshTermuxReleases(): Result<List<TermuxReleaseEntity>> = withContext(Dispatchers.IO) {
        runCatching {
            val remoteReleases = remoteService.gitHubApi.getTermuxAppReleases(perPage = 12)
            val now = System.currentTimeMillis()
            val entities = remoteReleases.map { dto ->
                val assets = dto.assets.map {
                    ReleaseAssetItem(
                        name = it.name,
                        sizeBytes = it.size,
                        downloadCount = it.downloadCount,
                        downloadUrl = it.browserDownloadUrl
                    )
                }
                TermuxReleaseEntity(
                    tagName = dto.tagName,
                    name = dto.name?.takeIf { it.isNotBlank() } ?: dto.tagName,
                    body = dto.body?.trim().orEmpty(),
                    htmlUrl = dto.htmlUrl,
                    publishedAt = dto.publishedAt.orEmpty(),
                    isPrerelease = dto.prerelease,
                    assetsJson = assetsListAdapter.toJson(assets),
                    fetchedAt = now
                )
            }
            if (entities.isNotEmpty()) {
                releaseDao.upsertAll(entities)
                preferences.recordReleaseCheck(now, entities.first().tagName)
            }
            entities
        }
    }

    suspend fun fetchRecentPackageCommits(): Result<List<TermuxCommitItem>> = withContext(Dispatchers.IO) {
        runCatching {
            remoteService.gitHubApi.getRecentPackageCommits(perPage = 15).map { wrapper ->
                val firstLine = wrapper.commit.message.lineSequence().firstOrNull().orEmpty().trim()
                TermuxCommitItem(
                    sha = wrapper.sha.take(7),
                    title = firstLine.ifBlank { "Pembaruan paket Termux" },
                    author = wrapper.commit.author.name,
                    date = wrapper.commit.author.date,
                    htmlUrl = wrapper.htmlUrl
                )
            }
        }
    }

    suspend fun checkAllMirrors(): List<MirrorCheckResult> = coroutineScope {
        TermuxMirrors.options.map { option ->
            async { remoteService.probeMirror(option.label, option.url) }
        }.awaitAll()
    }

    suspend fun httpGetText(url: String, headersOnly: Boolean = false): Pair<Int, String> =
        remoteService.httpGetText(url, headersOnly)

    fun parseAssets(assetsJson: String): List<ReleaseAssetItem> =
        runCatching { assetsListAdapter.fromJson(assetsJson).orEmpty() }.getOrDefault(emptyList())

    suspend fun getLatestCachedRelease(): TermuxReleaseEntity? = releaseDao.getLatest()
}

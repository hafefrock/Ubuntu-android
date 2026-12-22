package com.ubuntu.android.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TermuxPackageDao {
    @Query("SELECT * FROM termux_packages ORDER BY name ASC")
    fun observeAll(): Flow<List<TermuxPackageEntity>>

    @Query("SELECT * FROM termux_packages ORDER BY name ASC")
    suspend fun getAll(): List<TermuxPackageEntity>

    @Query("SELECT * FROM termux_packages WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): TermuxPackageEntity?

    @Query("SELECT COUNT(*) FROM termux_packages")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM termux_packages WHERE isTracked = 1")
    fun observeTrackedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM termux_packages WHERE isTracked = 1 AND trackedVersion IS NOT NULL AND trackedVersion != version")
    fun observeUpgradableCount(): Flow<Int>

    @Query("SELECT * FROM termux_packages WHERE isTracked = 1 AND trackedVersion IS NOT NULL AND trackedVersion != version ORDER BY name ASC")
    suspend fun getUpgradable(): List<TermuxPackageEntity>

    @Query("SELECT * FROM termux_packages WHERE name LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' ORDER BY name ASC LIMIT :limit")
    suspend fun search(query: String, limit: Int = 50): List<TermuxPackageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(packages: List<TermuxPackageEntity>)

    @Query("UPDATE termux_packages SET isTracked = :tracked, trackedVersion = :trackedVersion WHERE name = :name")
    suspend fun updateTracking(name: String, tracked: Boolean, trackedVersion: String?)

    @Query("UPDATE termux_packages SET trackedVersion = version WHERE isTracked = 1 AND trackedVersion IS NOT NULL AND trackedVersion != version")
    suspend fun upgradeAllTracked(): Int

    @Query("DELETE FROM termux_packages WHERE isTracked = 0")
    suspend fun clearUntracked()
}

@Dao
interface CommandHistoryDao {
    @Query("SELECT * FROM command_history ORDER BY timestamp DESC LIMIT 100")
    fun observeRecent(): Flow<List<CommandHistoryEntity>>

    @Query("SELECT * FROM command_history ORDER BY timestamp DESC LIMIT 50")
    suspend fun getRecent(): List<CommandHistoryEntity>

    @Insert
    suspend fun insert(entry: CommandHistoryEntity)

    @Query("DELETE FROM command_history")
    suspend fun clearAll()
}

@Dao
interface TermuxReleaseDao {
    @Query("SELECT * FROM termux_releases ORDER BY publishedAt DESC")
    fun observeAll(): Flow<List<TermuxReleaseEntity>>

    @Query("SELECT * FROM termux_releases ORDER BY publishedAt DESC LIMIT 1")
    suspend fun getLatest(): TermuxReleaseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(releases: List<TermuxReleaseEntity>)

    @Query("DELETE FROM termux_releases")
    suspend fun clearAll()
}

@Dao
interface QuickSnippetDao {
    @Query("SELECT * FROM quick_snippets ORDER BY category ASC, title ASC")
    fun observeAll(): Flow<List<QuickSnippetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snippet: QuickSnippetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(snippets: List<QuickSnippetEntity>)

    @Query("DELETE FROM quick_snippets WHERE id = :id")
    suspend fun deleteById(id: Long)
}

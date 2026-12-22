package com.ubuntu.android.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "termux_packages")
data class TermuxPackageEntity(
    @PrimaryKey
    val name: String,
    val version: String,
    val architecture: String,
    val section: String,
    val maintainer: String,
    val installedSizeKb: Long,
    val homepage: String,
    val filename: String,
    val depends: String,
    val description: String,
    val isTracked: Boolean = false,
    val trackedVersion: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val hasUpdate: Boolean
        get() = isTracked && trackedVersion != null && trackedVersion != version
}

@Entity(tableName = "command_history")
data class CommandHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val command: String,
    val workingDir: String,
    val exitCode: Int,
    val durationMs: Long,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "termux_releases")
data class TermuxReleaseEntity(
    @PrimaryKey
    val tagName: String,
    val name: String,
    val body: String,
    val htmlUrl: String,
    val publishedAt: String,
    val isPrerelease: Boolean,
    val assetsJson: String,
    val fetchedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quick_snippets")
data class QuickSnippetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val command: String,
    val category: String,
    val createdAt: Long = System.currentTimeMillis()
)

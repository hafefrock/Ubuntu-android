package com.ubuntu.android.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GitHubReleaseDto(
    @Json(name = "tag_name") val tagName: String,
    @Json(name = "name") val name: String? = null,
    @Json(name = "body") val body: String? = null,
    @Json(name = "html_url") val htmlUrl: String,
    @Json(name = "published_at") val publishedAt: String? = null,
    @Json(name = "prerelease") val prerelease: Boolean = false,
    @Json(name = "assets") val assets: List<GitHubAssetDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GitHubAssetDto(
    @Json(name = "name") val name: String,
    @Json(name = "size") val size: Long,
    @Json(name = "download_count") val downloadCount: Long = 0,
    @Json(name = "browser_download_url") val browserDownloadUrl: String,
    @Json(name = "content_type") val contentType: String? = null
)

@JsonClass(generateAdapter = true)
data class GitHubCommitWrapperDto(
    @Json(name = "sha") val sha: String,
    @Json(name = "html_url") val htmlUrl: String,
    @Json(name = "commit") val commit: GitHubCommitDetailDto
)

@JsonClass(generateAdapter = true)
data class GitHubCommitDetailDto(
    @Json(name = "message") val message: String,
    @Json(name = "author") val author: GitHubCommitAuthorDto
)

@JsonClass(generateAdapter = true)
data class GitHubCommitAuthorDto(
    @Json(name = "name") val name: String,
    @Json(name = "date") val date: String
)

data class TermuxCommitItem(
    val sha: String,
    val title: String,
    val author: String,
    val date: String,
    val htmlUrl: String
)

data class MirrorCheckResult(
    val label: String,
    val url: String,
    val isReachable: Boolean,
    val statusCode: Int,
    val latencyMs: Long,
    val error: String? = null
)

data class ReleaseAssetItem(
    val name: String,
    val sizeBytes: Long,
    val downloadCount: Long,
    val downloadUrl: String
) {
    val archLabel: String
        get() = when {
            name.contains("arm64-v8a") -> "arm64-v8a"
            name.contains("armeabi-v7a") -> "armeabi-v7a"
            name.contains("x86_64") -> "x86_64"
            name.contains("x86") -> "x86"
            name.contains("universal") -> "universal"
            else -> "asset"
        }

    val variantLabel: String
        get() = when {
            name.contains("github-debug") -> "GitHub Debug"
            name.contains("apt-android-7") -> "Android 7+"
            name.contains("apt-android-5") -> "Android 5/6"
            name.endsWith(".apk") -> "APK"
            else -> "File"
        }
}

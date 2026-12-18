package com.example.data.local

import android.content.Context
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.terminal.CursorStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "termkit_prefs")

data class TerminalSettings(
    val themeId: String = "ubuntu",
    val fontSizeSp: Float = 13.5f,
    val cursorStyle: CursorStyle = CursorStyle.BLOCK,
    val showExtraKeys: Boolean = true,
    val hapticFeedback: Boolean = true,
    val architecture: String = defaultDeviceArch(),
    val mirrorUrl: String = TermuxMirrors.OFFICIAL,
    val lastPackageSyncMs: Long = 0L,
    val lastReleaseCheckMs: Long = 0L,
    val lastKnownTermuxTag: String = "",
    val activeDistro: String = "ubuntu",
    val sendTerminalToUbuntu: Boolean = true,
    val uiMode: String = "desktop",
    val ubuntuInstalled: Boolean = false,
    val permissionOnboardingDone: Boolean = false
) {
    companion object {
        fun defaultDeviceArch(): String {
            val abi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
            return when {
                abi.contains("arm64") -> "aarch64"
                abi.contains("armeabi") -> "arm"
                abi.contains("x86_64") -> "x86_64"
                abi.contains("x86") -> "i686"
                else -> "aarch64"
            }
        }
    }
}

object TermuxMirrors {
    const val OFFICIAL = "https://packages.termux.dev/apt/termux-main"
    const val CFS = "https://packages-cf.termux.dev/apt/termux-main"
    const val GRIMLER = "https://grimler.se/termux/termux-main"

    val options = listOf(
        MirrorOption("Utama (packages.termux.dev)", OFFICIAL, "Global"),
        MirrorOption("Cloudflare (packages-cf.termux.dev)", CFS, "CDN Cepat"),
        MirrorOption("Grimler (grimler.se)", GRIMLER, "Eropa")
    )

    val architectures = listOf("aarch64", "arm", "x86_64", "i686")
}

data class MirrorOption(
    val label: String,
    val url: String,
    val region: String
)

class TerminalPreferences(private val context: Context) {
    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val CURSOR_STYLE = stringPreferencesKey("cursor_style")
        val SHOW_EXTRA_KEYS = booleanPreferencesKey("show_extra_keys")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val ARCHITECTURE = stringPreferencesKey("architecture")
        val MIRROR_URL = stringPreferencesKey("mirror_url")
        val LAST_PACKAGE_SYNC = longPreferencesKey("last_package_sync")
        val LAST_RELEASE_CHECK = longPreferencesKey("last_release_check")
        val LAST_KNOWN_TAG = stringPreferencesKey("last_known_tag")
        val ACTIVE_DISTRO = stringPreferencesKey("active_distro")
        val SEND_TO_UBUNTU = booleanPreferencesKey("send_to_ubuntu")
        val UI_MODE = stringPreferencesKey("ui_mode")
        val UBUNTU_INSTALLED = booleanPreferencesKey("ubuntu_installed")
        val PERMISSION_ONBOARDING_DONE = booleanPreferencesKey("permission_onboarding_done")
    }

    val settings: Flow<TerminalSettings> = context.dataStore.data.map { prefs ->
        val cursorRaw = prefs[Keys.CURSOR_STYLE] ?: CursorStyle.BLOCK.name
        val cursor = runCatching { CursorStyle.valueOf(cursorRaw) }.getOrDefault(CursorStyle.BLOCK)
        TerminalSettings(
            themeId = prefs[Keys.THEME_ID] ?: "ubuntu",
            fontSizeSp = (prefs[Keys.FONT_SIZE_SP] ?: 13.5f).coerceIn(10f, 22f),
            cursorStyle = cursor,
            showExtraKeys = prefs[Keys.SHOW_EXTRA_KEYS] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            architecture = prefs[Keys.ARCHITECTURE] ?: TerminalSettings.defaultDeviceArch(),
            mirrorUrl = prefs[Keys.MIRROR_URL] ?: TermuxMirrors.OFFICIAL,
            lastPackageSyncMs = prefs[Keys.LAST_PACKAGE_SYNC] ?: 0L,
            lastReleaseCheckMs = prefs[Keys.LAST_RELEASE_CHECK] ?: 0L,
            lastKnownTermuxTag = prefs[Keys.LAST_KNOWN_TAG] ?: "",
            activeDistro = prefs[Keys.ACTIVE_DISTRO] ?: "ubuntu",
            sendTerminalToUbuntu = prefs[Keys.SEND_TO_UBUNTU] ?: true,
            uiMode = prefs[Keys.UI_MODE] ?: "desktop",
            ubuntuInstalled = prefs[Keys.UBUNTU_INSTALLED] ?: false,
            permissionOnboardingDone = prefs[Keys.PERMISSION_ONBOARDING_DONE] ?: false
        )
    }

    suspend fun setTheme(themeId: String) {
        context.dataStore.edit { it[Keys.THEME_ID] = themeId }
    }

    suspend fun setFontSize(sizeSp: Float) {
        context.dataStore.edit { it[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(10f, 22f) }
    }

    suspend fun setCursorStyle(style: CursorStyle) {
        context.dataStore.edit { it[Keys.CURSOR_STYLE] = style.name }
    }

    suspend fun setShowExtraKeys(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_EXTRA_KEYS] = show }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setArchitecture(arch: String) {
        context.dataStore.edit { it[Keys.ARCHITECTURE] = arch }
    }

    suspend fun setMirrorUrl(url: String) {
        context.dataStore.edit { it[Keys.MIRROR_URL] = url }
    }

    suspend fun recordPackageSync(timestampMs: Long) {
        context.dataStore.edit { it[Keys.LAST_PACKAGE_SYNC] = timestampMs }
    }

    suspend fun recordReleaseCheck(timestampMs: Long, latestTag: String) {
        context.dataStore.edit {
            it[Keys.LAST_RELEASE_CHECK] = timestampMs
            if (latestTag.isNotBlank()) {
                it[Keys.LAST_KNOWN_TAG] = latestTag
            }
        }
    }

    suspend fun setActiveDistro(distro: String) {
        context.dataStore.edit { it[Keys.ACTIVE_DISTRO] = distro }
    }

    suspend fun setSendTerminalToUbuntu(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SEND_TO_UBUNTU] = enabled }
    }

    suspend fun setUiMode(mode: String) {
        context.dataStore.edit { it[Keys.UI_MODE] = mode }
    }

    suspend fun setUbuntuInstalled(installed: Boolean) {
        context.dataStore.edit { it[Keys.UBUNTU_INSTALLED] = installed }
    }

    suspend fun setPermissionOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[Keys.PERMISSION_ONBOARDING_DONE] = done }
    }
}

package com.ubuntu.android.terminal

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat

data class TermuxAppStatus(
    val isInstalled: Boolean,
    val versionName: String?,
    val hasRunCommandPermission: Boolean
)

sealed class BridgeResult {
    data class Success(val message: String) : BridgeResult()
    data class NeedsSetup(
        val message: String,
        val command: String,
        val needsPermission: Boolean = false
    ) : BridgeResult()
    data class Error(val message: String) : BridgeResult()
}

/**
 * Connects Ubuntu Mobile directly to an installed official Termux app (com.termux)
 * and manages HTTPS downloads into the system Downloads directory via DownloadManager.
 */
object TermuxBridge {
    const val TERMUX_PACKAGE = "com.termux"
    const val ACTION_RUN_COMMAND = "com.termux.RUN_COMMAND"
    const val PERMISSION_RUN_COMMAND = "com.termux.permission.RUN_COMMAND"
    const val EXTRA_COMMAND_PATH = "com.termux.RUN_COMMAND_PATH"
    const val EXTRA_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS"
    const val EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
    const val EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"
    const val EXTRA_SESSION_ACTION = "com.termux.RUN_COMMAND_SESSION_ACTION"
    const val TERMUX_HOME = "/data/data/com.termux/files/home"
    const val TERMUX_BASH = "/data/data/com.termux/files/usr/bin/bash"

    fun getStatus(context: Context): TermuxAppStatus {
        val pm = context.packageManager
        val info = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(TERMUX_PACKAGE, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(TERMUX_PACKAGE, 0)
            }
        }.getOrNull()

        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            PERMISSION_RUN_COMMAND
        ) == PackageManager.PERMISSION_GRANTED

        return TermuxAppStatus(
            isInstalled = info != null,
            versionName = info?.versionName,
            hasRunCommandPermission = hasPerm
        )
    }

    fun openTermuxApp(context: Context): BridgeResult {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(TERMUX_PACKAGE)
            ?: return BridgeResult.Error("Aplikasi Termux belum terpasang di perangkat ini.")
        return runCatching {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            BridgeResult.Success("Membuka aplikasi Termux...")
        }.getOrElse {
            BridgeResult.Error("Gagal membuka Termux: ${it.localizedMessage}")
        }
    }

    fun buildTrackedCommand(
        packageName: String,
        taskId: String,
        command: String
    ): String = "$command ; __tk_ec=\$? ; " +
        "am start -n $packageName/com.ubuntu.android.MainActivity " +
        "--ez task_done true --es task_id $taskId --ei exit_code \$__tk_ec"

    fun sendCommand(
        context: Context,
        command: String,
        background: Boolean = false,
        openTermuxAfter: Boolean = !background
    ): BridgeResult {
        val status = getStatus(context)
        if (!status.isInstalled) {
            copyToClipboard(context, command)
            return BridgeResult.NeedsSetup(
                message = "Termux belum terpasang. Perintah sudah disalin ke papan klip.",
                command = command,
                needsPermission = false
            )
        }

        if (!status.hasRunCommandPermission) {
            copyToClipboard(context, command)
            return BridgeResult.NeedsSetup(
                message = "Izinkan aplikasi ini menjalankan perintah di Termux terlebih dahulu.",
                command = command,
                needsPermission = true
            )
        }

        val intent = Intent(ACTION_RUN_COMMAND).apply {
            setClassName(TERMUX_PACKAGE, "com.termux.app.RunCommandService")
            putExtra(EXTRA_COMMAND_PATH, TERMUX_BASH)
            putExtra(EXTRA_ARGUMENTS, arrayOf("-lc", command))
            putExtra(EXTRA_WORKDIR, TERMUX_HOME)
            putExtra(EXTRA_BACKGROUND, background)
            putExtra(EXTRA_SESSION_ACTION, if (background) "3" else "0")
        }

        return try {
            try {
                context.startService(intent)
            } catch (e: IllegalStateException) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    throw e
                }
            }
            if (openTermuxAfter) {
                openTermuxApp(context)
            }
            BridgeResult.Success("Perintah dikirim ke Termux")
        } catch (e: SecurityException) {
            copyToClipboard(context, command)
            BridgeResult.NeedsSetup(
                message = "Termux menolak akses. Pastikan 'allow-external-apps = true' aktif di ~/.termux/termux.properties (perintah sudah disalin).",
                command = command,
                needsPermission = !status.hasRunCommandPermission
            )
        } catch (e: Exception) {
            copyToClipboard(context, command)
            BridgeResult.NeedsSetup(
                message = "Tidak bisa mengirim langsung (${e.localizedMessage}). Perintah sudah disalin ke papan klip.",
                command = command,
                needsPermission = false
            )
        }
    }

    fun downloadFileToDownloads(
        context: Context,
        url: String,
        fileName: String,
        description: String
    ): Result<Long> = runCatching {
        val uri = Uri.parse(url)
        require(uri.scheme.equals("https", ignoreCase = true)) {
            "Hanya tautan HTTPS yang diizinkan untuk unduhan."
        }
        val safeName = fileName
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .take(120)
            .ifBlank { "ubuntu_mobile_download" }

        val request = DownloadManager.Request(uri)
            .setTitle(safeName)
            .setDescription(description)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "UbuntuMobile/$safeName")
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)

        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            ?: throw IllegalStateException("DownloadManager tidak tersedia")
        dm.enqueue(request)
    }

    private fun copyToClipboard(context: Context, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("Ubuntu Mobile Command", text))
    }
}

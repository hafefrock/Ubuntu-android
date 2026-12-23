package com.ubuntu.android.ui.os

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class InstalledUbuntuApp(
    val id: String,
    val name: String,
    val aptPackage: String,
    val launchCommand: String,
    val category: String = "Kustom",
    val isCustom: Boolean = false,
    val isGui: Boolean = false,
    val installedAtMs: Long = System.currentTimeMillis()
)

data class UbuntuAppEntry(
    val id: String,
    val name: String,
    val aptPackage: String,
    val category: String,
    val summary: String,
    val icon: ImageVector,
    val tint: Color,
    val launchCommand: String,
    val isGui: Boolean = false
) {
    fun toInstalled(): InstalledUbuntuApp = InstalledUbuntuApp(
        id = id,
        name = name,
        aptPackage = aptPackage,
        launchCommand = launchCommand,
        category = category,
        isCustom = false,
        isGui = isGui
    )
}

object CuratedUbuntuApps {
    val all: List<UbuntuAppEntry> = listOf(
        // GUI Desktop apps (launch directly inside embedded Layar GUI Ubuntu!)
        UbuntuAppEntry("xfce4-terminal", "XFCE Terminal", "xfce4-terminal", "GUI Desktop", "Terminal grafis Ubuntu", Icons.Outlined.Terminal, Color(0xFF4ADE80), "xfce4-terminal", isGui = true),
        UbuntuAppEntry("thunar", "Thunar Files", "thunar", "GUI Desktop", "Manajer file grafis XFCE", Icons.Outlined.Folder, Color(0xFFFBBF24), "thunar", isGui = true),
        UbuntuAppEntry("mousepad", "Mousepad", "mousepad", "GUI Desktop", "Editor teks grafis ringan", Icons.Outlined.EditNote, Color(0xFFA78BFA), "mousepad", isGui = true),
        UbuntuAppEntry("firefox", "Firefox", "firefox", "GUI Desktop", "Browser web desktop", Icons.Outlined.Language, Color(0xFFFF7A45), "firefox", isGui = true),
        UbuntuAppEntry("gimp", "GIMP", "gimp", "GUI Desktop", "Editor gambar desktop", Icons.Outlined.Brush, Color(0xFF60CDFF), "gimp", isGui = true),
        // CLI apps
        UbuntuAppEntry("python3", "Python 3", "python3 python3-pip python3-venv", "Developer", "Python, pip, & venv", Icons.Outlined.Code, Color(0xFF38BDF8), "python3"),
        UbuntuAppEntry("nodejs", "Node.js", "nodejs npm", "Developer", "Runtime JS & npm", Icons.Outlined.Code, Color(0xFF4ADE80), "node"),
        UbuntuAppEntry("git", "Git & Build", "git curl wget build-essential", "Developer", "Git, gcc, curl, wget", Icons.Outlined.Terminal, Color(0xFFFBBF24), "git --version"),
        UbuntuAppEntry("neovim", "Neovim", "neovim", "Developer", "Editor teks terminal", Icons.Outlined.Terminal, Color(0xFF34D399), "nvim"),
        UbuntuAppEntry("nano", "Nano Editor", "nano", "Developer", "Editor teks mudah", Icons.Outlined.EditNote, Color(0xFFA78BFA), "nano"),
        UbuntuAppEntry("sqlite", "SQLite 3", "sqlite3", "Developer", "Database lokal ringan", Icons.Outlined.Code, Color(0xFF60CDFF), "sqlite3 --version"),
        UbuntuAppEntry("htop", "htop", "htop fastfetch", "Utilitas", "Monitor CPU & RAM", Icons.Outlined.Terminal, Color(0xFF60CDFF), "htop"),
        UbuntuAppEntry("tmux", "tmux", "tmux", "Utilitas", "Multiplexer sesi", Icons.Outlined.Terminal, Color(0xFFD8B4FE), "tmux"),
        UbuntuAppEntry("openssh", "OpenSSH", "openssh-client", "Jaringan", "Koneksi SSH jarak jauh", Icons.Outlined.Language, Color(0xFF93C5FD), "ssh -V"),
        UbuntuAppEntry("ffmpeg", "FFmpeg", "ffmpeg", "Multimedia", "Olah audio & video", Icons.Outlined.Movie, Color(0xFFFB7185), "ffmpeg -version")
    )

    fun byId(id: String): UbuntuAppEntry? = all.firstOrNull { it.id == id }

    fun iconFor(app: InstalledUbuntuApp): ImageVector =
        byId(app.id)?.icon ?: Icons.Outlined.Terminal

    fun tintFor(app: InstalledUbuntuApp): Color =
        byId(app.id)?.tint ?: UbuntuBrandColors.Orange
}

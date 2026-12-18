package com.example.ui.os

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class OsAppId(
    val title: String,
    val shortLabel: String,
    val icon: ImageVector,
    val tint: Color,
    val showOnDesktop: Boolean = true,
    val pinnedOnTaskbar: Boolean = true
) {
    FILES(
        title = "File Saya",
        shortLabel = "File",
        icon = Icons.Rounded.Folder,
        tint = Color(0xFFFBBF24)
    ),
    TERMINAL(
        title = "Terminal",
        shortLabel = "Terminal",
        icon = Icons.Rounded.Terminal,
        tint = Color(0xFF4ADE80)
    ),
    SOFTWARE(
        title = "Aplikasi Ubuntu",
        shortLabel = "Aplikasi",
        icon = Icons.Rounded.Apps,
        tint = Color(0xFFE95420)
    ),
    ANDROID_APPS(
        title = "Aplikasi Android",
        shortLabel = "Android",
        icon = Icons.Rounded.Android,
        tint = Color(0xFF3DDC84)
    ),
    CONNECTION(
        title = "Koneksi Termux",
        shortLabel = "Koneksi",
        icon = Icons.Rounded.Link,
        tint = Color(0xFFD8B4FE)
    ),
    SETTINGS(
        title = "Setelan",
        shortLabel = "Setelan",
        icon = Icons.Rounded.Settings,
        tint = Color(0xFF94A3B8),
        showOnDesktop = false
    )
}

data class OsWindowState(
    val appId: OsAppId,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val zOrder: Int = 1,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
)

object UbuntuBrandColors {
    val AubergineDeep = Color(0xFF121417)
    val AubergineGlass = Color(0xF0202020)
    val TaskbarGlass = Color(0xE81C1C1C)
    val SidebarDark = Color(0xFF1A1A1A)
    val TitleBarFocused = Color(0xFF232323)
    val TitleBarUnfocused = Color(0xFF1B1B1B)
    val WindowBody = Color(0xFF1E1E1E)
    val TerminalBlack = Color(0xFF0C0C0C)
    val Orange = Color(0xFFE95420)
    val WinBlue = Color(0xFF60CDFF)
    val CloseRed = Color(0xFFC42B1C)
    val WindowBorderInactive = Color(0x33FFFFFF)
    val WindowBorderFocused = Color(0x55FFFFFF)
    val Hairline = Color(0x1FFFFFFF)
    val HoverFill = Color(0x14FFFFFF)
    val SelectedFill = Color(0x22FFFFFF)
    val DesktopShadow = Color(0xDD000000)
}

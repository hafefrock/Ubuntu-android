package com.ubuntu.android.ui.os

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Monitor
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
    GUI_DESKTOP(
        title = "Layar GUI Ubuntu",
        shortLabel = "Layar GUI",
        icon = Icons.Rounded.Monitor,
        tint = Color(0xFFFF7A45)
    ),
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
    val AubergineDeep = Color(0xFF0F1419)
    val AubergineGlass = Color(0xEB202020)
    val TaskbarGlass = Color(0xDE1C1C1C)
    val SidebarDark = Color(0xFF1D1D1D)
    val TitleBarFocused = Color(0xFF202020)
    val TitleBarUnfocused = Color(0xFF191919)
    val WindowBody = Color(0xFF181818)
    val TerminalBlack = Color(0xFF0C0C0C)
    val Orange = Color(0xFFE95420)
    val WinBlue = Color(0xFF60CDFF)
    val CloseRed = Color(0xFFC42B1C)
    val WindowBorderInactive = Color(0x22FFFFFF)
    val WindowBorderFocused = Color(0x42FFFFFF)
    val Hairline = Color(0x1CFFFFFF)
    val HoverFill = Color(0x18FFFFFF)
    val SelectedFill = Color(0x2860CDFF)
    val DesktopShadow = Color(0xE0000000)
}

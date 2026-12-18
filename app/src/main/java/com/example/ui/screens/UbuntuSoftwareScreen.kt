package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TerminalSettings
import com.example.terminal.BridgeResult
import com.example.terminal.TermuxBridge
import com.example.ui.os.UbuntuBrandColors
import com.example.ui.theme.JetBrainsMonoFamily

private data class UbuntuAppEntry(
    val id: String,
    val name: String,
    val aptPackage: String,
    val category: String,
    val summary: String,
    val icon: ImageVector,
    val tint: Color,
    val launchCommand: String
)

private val curatedUbuntuApps = listOf(
    UbuntuAppEntry("python3", "Python 3", "python3 python3-pip python3-venv", "Developer", "Python, pip, & venv", Icons.Outlined.Code, Color(0xFF38BDF8), "python3"),
    UbuntuAppEntry("nodejs", "Node.js", "nodejs npm", "Developer", "Runtime JS & npm", Icons.Outlined.Code, Color(0xFF4ADE80), "node"),
    UbuntuAppEntry("git", "Git & Build Tools", "git curl wget build-essential", "Developer", "Git, gcc, curl, wget", Icons.Outlined.Terminal, Color(0xFFFBBF24), "git --version"),
    UbuntuAppEntry("neovim", "Neovim", "neovim", "Developer", "Editor teks terminal", Icons.Outlined.Terminal, Color(0xFF34D399), "nvim"),
    UbuntuAppEntry("sqlite", "SQLite 3", "sqlite3", "Developer", "Database lokal ringan", Icons.Outlined.Code, Color(0xFF60CDFF), "sqlite3 --version"),
    UbuntuAppEntry("htop", "htop", "htop fastfetch", "Utilitas", "Monitor CPU & RAM", Icons.Outlined.Terminal, Color(0xFF60CDFF), "htop"),
    UbuntuAppEntry("tmux", "tmux", "tmux", "Utilitas", "Multiplexer sesi", Icons.Outlined.Terminal, Color(0xFFD8B4FE), "tmux"),
    UbuntuAppEntry("openssh", "OpenSSH", "openssh-client", "Jaringan", "Koneksi SSH jarak jauh", Icons.Outlined.Language, Color(0xFF93C5FD), "ssh -V"),
    UbuntuAppEntry("ffmpeg", "FFmpeg", "ffmpeg", "Multimedia", "Olah audio & video", Icons.Outlined.Movie, Color(0xFFFB7185), "ffmpeg -version")
)

@Composable
fun UbuntuSoftwareScreen(
    settings: TerminalSettings,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val distro = settings.activeDistro.ifBlank { "ubuntu" }
    val categories = listOf("Semua", "Developer", "Utilitas", "Jaringan", "Multimedia")

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Semua") }

    val filtered = remember(query, selectedCategory) {
        val q = query.trim()
        curatedUbuntuApps.filter { app ->
            (selectedCategory == "Semua" || app.category == selectedCategory) &&
                (q.isEmpty() || app.name.contains(q, ignoreCase = true) ||
                    app.aptPackage.contains(q, ignoreCase = true) ||
                    app.summary.contains(q, ignoreCase = true))
        }
    }

    fun sendDistroCmd(innerCmd: String) {
        val wrapped = "proot-distro login $distro -- sh -c '$innerCmd'"
        when (val res = TermuxBridge.sendCommand(context, wrapped)) {
            is BridgeResult.Success -> Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
            is BridgeResult.NeedsSetup -> Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
            is BridgeResult.Error -> Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(UbuntuBrandColors.WindowBody)
    ) {
        val twoColumn = maxWidth >= 460.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Left Category Sidebar on desktop/landscape
            if (twoColumn) {
                Column(
                    modifier = Modifier
                        .width(136.dp)
                        .fillMaxHeight()
                        .background(UbuntuBrandColors.SidebarDark)
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Kategori",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF8C8C8C),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    categories.forEach { cat ->
                        val selected = selectedCategory == cat
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (selected) UbuntuBrandColors.SelectedFill else Color.Transparent)
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(14.dp)
                                        .background(UbuntuBrandColors.Orange, RoundedCornerShape(2.dp))
                                )
                            }
                            Text(
                                text = cat,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                color = if (selected) Color(0xFFF3F3F3) else Color(0xFFBBBBBB)
                            )
                        }
                    }
                }
                VerticalDivider(color = UbuntuBrandColors.Hairline)
            }

            // Right Search + Table List Pane
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                // Slim search bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(UbuntuBrandColors.TitleBarFocused)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFF141414),
                        border = BorderStroke(1.dp, UbuntuBrandColors.Hairline),
                        modifier = Modifier.weight(1f).heightIn(min = 34.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = Color(0xFF9C9C9C), modifier = Modifier.size(16.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Cari paket APT di $distro…",
                                        fontSize = 12.sp,
                                        color = Color(0xFF8C8C8C),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = Color(0xFFF3F3F3), fontSize = 12.sp),
                                    cursorBrush = SolidColor(UbuntuBrandColors.Orange),
                                    modifier = Modifier.fillMaxWidth().testTag("ubuntu_software_search")
                                )
                            }
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Hapus", tint = Color(0xFF9C9C9C), modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }

                if (!twoColumn) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(UbuntuBrandColors.SidebarDark)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        categories.forEach { cat ->
                            val selected = selectedCategory == cat
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable { selectedCategory = cat }
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) UbuntuBrandColors.Orange else Color(0xFFA8A8A8)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = UbuntuBrandColors.Hairline)

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().testTag("ubuntu_software_list")
                ) {
                    val customPkg = query.trim().lowercase().replace(Regex("[^a-z0-9.+-]"), "")
                    if (customPkg.isNotBlank() && filtered.none { it.aptPackage == customPkg }) {
                        item(key = "custom_apt_install") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(UbuntuBrandColors.Orange.copy(alpha = 0.08f))
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pasang \"$customPkg\"",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp,
                                        color = Color(0xFFF3F3F3)
                                    )
                                    Text(
                                        text = "apt install -y $customPkg",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = Color(0xFF9C9C9C)
                                    )
                                }
                                TextButton(onClick = { sendDistroCmd("apt update && apt install -y $customPkg") }) {
                                    Text("Pasang", color = UbuntuBrandColors.Orange, fontSize = 12.sp)
                                }
                            }
                            HorizontalDivider(color = UbuntuBrandColors.Hairline)
                        }
                    }

                    items(items = filtered, key = { it.id }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(start = 14.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(app.icon, contentDescription = null, tint = app.tint, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.name,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFF3F3F3),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = app.summary,
                                    fontSize = 10.sp,
                                    color = Color(0xFF9C9C9C),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(
                                onClick = { sendDistroCmd("apt update && apt install -y ${app.aptPackage}") },
                                modifier = Modifier.testTag("install_ubuntu_app_${app.id}")
                            ) {
                                Text("Pasang", color = UbuntuBrandColors.Orange, fontSize = 11.sp)
                            }
                            IconButton(onClick = { sendDistroCmd(app.launchCommand) }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Buka ${app.name}", tint = Color(0xFFDCDCDC), modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { sendDistroCmd("apt remove -y ${app.aptPackage}") },
                                modifier = Modifier.testTag("remove_ubuntu_app_${app.id}")
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus ${app.name}", tint = Color(0xFF8C8C8C), modifier = Modifier.size(16.dp))
                            }
                        }
                        HorizontalDivider(color = Color(0x12FFFFFF))
                    }
                }
            }
        }
    }
}

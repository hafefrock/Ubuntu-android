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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.ui.os.CuratedUbuntuApps
import com.example.ui.os.InstalledUbuntuApp
import com.example.ui.os.UbuntuAppEntry
import com.example.ui.os.UbuntuBrandColors
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun UbuntuSoftwareScreen(
    settings: TerminalSettings,
    onStartTrackedTask: ((label: String, type: String, command: String, pkgMeta: InstalledUbuntuApp?) -> BridgeResult)? = null,
    onSyncInstalledApps: (() -> BridgeResult)? = null,
    onLaunchUbuntuApp: ((InstalledUbuntuApp) -> BridgeResult)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val distro = settings.activeDistro.ifBlank { "ubuntu" }
    val installedApps = settings.installedUbuntuApps
    val installedIds = remember(installedApps) { installedApps.map { it.id }.toSet() }
    val categories = remember(installedApps.size) {
        listOf("Semua", "GUI Desktop", "Terpasang (${installedApps.size})", "Developer", "Utilitas", "Jaringan", "Multimedia")
    }

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Semua") }

    val customInstalled = remember(installedApps, query) {
        val q = query.trim()
        installedApps.filter { app ->
            app.isCustom && (q.isEmpty() || app.name.contains(q, ignoreCase = true) ||
                app.aptPackage.contains(q, ignoreCase = true))
        }
    }

    val filteredCurated = remember(query, selectedCategory, installedIds) {
        val q = query.trim()
        CuratedUbuntuApps.all.filter { app ->
            val catMatch = when {
                selectedCategory == "Semua" -> true
                selectedCategory.startsWith("Terpasang") -> app.id in installedIds
                else -> app.category == selectedCategory
            }
            catMatch && (q.isEmpty() || app.name.contains(q, ignoreCase = true) ||
                app.aptPackage.contains(q, ignoreCase = true) ||
                app.summary.contains(q, ignoreCase = true))
        }
    }

    val showCustomInstalled = selectedCategory == "Semua" || selectedCategory.startsWith("Terpasang")

    fun sendDistroCmd(
        innerCmd: String,
        trackedLabel: String? = null,
        taskType: String = "install_pkg",
        pkgMeta: InstalledUbuntuApp? = null
    ) {
        val safeInner = innerCmd.replace("'", "'\"'\"'")
        val wrapped = "proot-distro login $distro -- sh -c '$safeInner'"
        val res = if (trackedLabel != null && onStartTrackedTask != null) {
            onStartTrackedTask(trackedLabel, taskType, wrapped, pkgMeta)
        } else {
            TermuxBridge.sendCommand(context, wrapped, background = false, openTermuxAfter = true)
        }
        when (res) {
            is BridgeResult.Success -> Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
            is BridgeResult.NeedsSetup -> Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
            is BridgeResult.Error -> Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
        }
    }

    fun launchApp(app: InstalledUbuntuApp) {
        val res = onLaunchUbuntuApp?.invoke(app) ?: TermuxBridge.sendCommand(
            context,
            "proot-distro login $distro -- sh -c '${app.launchCommand}'",
            background = false,
            openTermuxAfter = true
        )
        if (res is BridgeResult.NeedsSetup) {
            Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
        } else if (res is BridgeResult.Error) {
            Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(UbuntuBrandColors.WindowBody)
    ) {
        val twoColumn = maxWidth >= 460.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (twoColumn) {
                Column(
                    modifier = Modifier
                        .width(148.dp)
                        .fillMaxHeight()
                        .background(UbuntuBrandColors.SidebarDark)
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Kategori",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFB9A6B2),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    categories.forEach { cat ->
                        val selected = selectedCategory == cat ||
                            (selectedCategory.startsWith("Terpasang") && cat.startsWith("Terpasang"))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) UbuntuBrandColors.SelectedFill else Color.Transparent)
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(14.dp)
                                        .background(UbuntuBrandColors.Orange, RoundedCornerShape(2.dp))
                                )
                            }
                            Text(
                                text = cat,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) Color(0xFFF6F2F4) else Color(0xFFB9A6B2),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                VerticalDivider(color = UbuntuBrandColors.Hairline)
            }

            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                // Search + Sync installed packages bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(UbuntuBrandColors.TitleBarFocused)
                        .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF190E16),
                        border = BorderStroke(1.dp, UbuntuBrandColors.Hairline),
                        modifier = Modifier.weight(1f).heightIn(min = 36.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = Color(0xFFB9A6B2), modifier = Modifier.size(16.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Cari / ketik nama paket APT…",
                                        fontSize = 12.sp,
                                        color = Color(0xFF9C8996),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = Color(0xFFF6F2F4), fontSize = 12.sp),
                                    cursorBrush = SolidColor(UbuntuBrandColors.Orange),
                                    modifier = Modifier.fillMaxWidth().testTag("ubuntu_software_search")
                                )
                            }
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Hapus", tint = Color(0xFFB9A6B2), modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }

                    if (onSyncInstalledApps != null) {
                        IconButton(
                            onClick = {
                                val res = onSyncInstalledApps()
                                when (res) {
                                    is BridgeResult.Success -> Toast.makeText(context, "Memeriksa paket terpasang di Termux…", Toast.LENGTH_SHORT).show()
                                    is BridgeResult.NeedsSetup -> Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                                    is BridgeResult.Error -> Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.testTag("sync_ubuntu_apps_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = "Sinkronkan paket terpasang dari Termux",
                                tint = UbuntuBrandColors.Orange,
                                modifier = Modifier.size(20.dp)
                            )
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
                            val selected = selectedCategory == cat ||
                                (selectedCategory.startsWith("Terpasang") && cat.startsWith("Terpasang"))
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
                                    color = if (selected) UbuntuBrandColors.Orange else Color(0xFFB9A6B2)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = UbuntuBrandColors.Hairline)

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().testTag("ubuntu_software_list")
                ) {
                    // Info banner explaining where installed Ubuntu apps show up
                    item(key = "info_banner") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(UbuntuBrandColors.Orange.copy(alpha = 0.08f))
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = UbuntuBrandColors.Orange,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Paket yang terpasang otomatis muncul di Taskbar, Desktop & Menu Start.",
                                fontSize = 11.sp,
                                color = Color(0xFFE6D9E1),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        HorizontalDivider(color = UbuntuBrandColors.Hairline)
                    }

                    // Custom APT package install option when typing in search bar
                    val customPkg = query.trim().lowercase().replace(Regex("[^a-z0-9.+-]"), "")
                    if (customPkg.isNotBlank() &&
                        filteredCurated.none { it.aptPackage == customPkg || it.id == customPkg } &&
                        customInstalled.none { it.id == customPkg }
                    ) {
                        item(key = "custom_apt_install") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(UbuntuBrandColors.SelectedFill.copy(alpha = 0.5f))
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pasang \"$customPkg\"",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFF6F2F4)
                                    )
                                    Text(
                                        text = "apt install -y $customPkg",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = Color(0xFFB9A6B2)
                                    )
                                }
                                Button(
                                    onClick = {
                                        val meta = InstalledUbuntuApp(
                                            id = customPkg,
                                            name = customPkg.replaceFirstChar { it.uppercase() },
                                            aptPackage = customPkg,
                                            launchCommand = customPkg,
                                            category = "Kustom",
                                            isCustom = true
                                        )
                                        sendDistroCmd(
                                            innerCmd = "apt update && apt install -y $customPkg",
                                            trackedLabel = "Mengunduh & memasang $customPkg…",
                                            taskType = "install_pkg",
                                            pkgMeta = meta
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = UbuntuBrandColors.Orange, contentColor = Color.White),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.heightIn(min = 40.dp)
                                ) {
                                    Text("Pasang", fontSize = 11.sp)
                                }
                            }
                            HorizontalDivider(color = UbuntuBrandColors.Hairline)
                        }
                    }

                    // Custom installed packages section
                    if (showCustomInstalled && customInstalled.isNotEmpty()) {
                        items(items = customInstalled, key = { "custom_${it.id}" }) { app ->
                            UbuntuSoftwareRow(
                                name = app.name,
                                summary = "Paket kustom: ${app.aptPackage}",
                                icon = Icons.Outlined.Terminal,
                                tint = UbuntuBrandColors.Orange,
                                isInstalled = true,
                                isGui = app.isGui,
                                tagId = "custom_${app.id}",
                                onInstall = {},
                                onLaunch = { launchApp(app) },
                                onRemove = {
                                    sendDistroCmd(
                                        innerCmd = "apt remove -y ${app.aptPackage}",
                                        trackedLabel = "Menghapus ${app.name}…",
                                        taskType = "remove_pkg",
                                        pkgMeta = app
                                    )
                                }
                            )
                            HorizontalDivider(color = Color(0x16FFFFFF))
                        }
                    }

                    // Empty state for Terpasang tab
                    if (filteredCurated.isEmpty() && (!showCustomInstalled || customInstalled.isEmpty())) {
                        item(key = "empty_state") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (selectedCategory.startsWith("Terpasang")) {
                                        "Belum ada paket terpasang. Pasang paket di tab Semua atau tekan ikon Sinkron di kanan atas."
                                    } else {
                                        "Tidak ada paket yang cocok dengan \"$query\"."
                                    },
                                    fontSize = 12.sp,
                                    color = Color(0xFFB9A6B2)
                                )
                            }
                        }
                    }

                    items(items = filteredCurated, key = { it.id }) { app: UbuntuAppEntry ->
                        val isInstalled = app.id in installedIds
                        val meta = app.toInstalled()
                        UbuntuSoftwareRow(
                            name = app.name,
                            summary = app.summary,
                            icon = app.icon,
                            tint = app.tint,
                            isInstalled = isInstalled,
                            isGui = app.isGui,
                            tagId = app.id,
                            onInstall = {
                                sendDistroCmd(
                                    innerCmd = "apt update && apt install -y ${app.aptPackage}",
                                    trackedLabel = "Mengunduh & memasang ${app.name}…",
                                    taskType = "install_pkg",
                                    pkgMeta = meta
                                )
                            },
                            onLaunch = { launchApp(meta) },
                            onRemove = {
                                sendDistroCmd(
                                    innerCmd = "apt remove -y ${app.aptPackage}",
                                    trackedLabel = "Menghapus ${app.name}…",
                                    taskType = "remove_pkg",
                                    pkgMeta = meta
                                )
                            }
                        )
                        HorizontalDivider(color = Color(0x16FFFFFF))
                    }
                }
            }
        }
    }
}

@Composable
private fun UbuntuSoftwareRow(
    name: String,
    summary: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    isInstalled: Boolean,
    isGui: Boolean = false,
    tagId: String,
    onInstall: () -> Unit,
    onLaunch: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = name,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF6F2F4),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isGui) {
                    Surface(
                        color = Color(0xFF38BDF8).copy(alpha = 0.22f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "GUI",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF93C5FD),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                if (isInstalled) {
                    Surface(
                        color = Color(0xFF4E9A06).copy(alpha = 0.25f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "Terpasang",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF9EE86F),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Text(
                text = summary,
                fontSize = 10.sp,
                color = Color(0xFFB9A6B2),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isInstalled) {
            Button(
                onClick = onLaunch,
                colors = ButtonDefaults.buttonColors(
                    containerColor = UbuntuBrandColors.Orange,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("open_ubuntu_app_$tagId")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text("Buka", fontSize = 11.sp)
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("remove_ubuntu_app_$tagId")
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus $name", tint = Color(0xFFB9A6B2), modifier = Modifier.size(16.dp))
            }
        } else {
            TextButton(
                onClick = onInstall,
                modifier = Modifier.testTag("install_ubuntu_app_$tagId")
            ) {
                Text("Pasang", color = UbuntuBrandColors.Orange, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            IconButton(onClick = onLaunch) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Jalankan $name", tint = Color(0xFFB9A6B2), modifier = Modifier.size(16.dp))
            }
        }
    }
}

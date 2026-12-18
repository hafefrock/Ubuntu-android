package com.example.ui.os

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StartMenuOverlay(
    activeDistro: String,
    isTermuxInstalled: Boolean,
    openWindowCount: Int,
    installedUbuntuApps: List<InstalledUbuntuApp> = emptyList(),
    onOpenApp: (OsAppId) -> Unit,
    onLaunchUbuntuApp: (InstalledUbuntuApp) -> Unit = {},
    onRunUbuntuCommand: (String) -> Unit,
    onUpdateOs: () -> Unit = {},
    onCloseAllWindows: () -> Unit,
    onSwitchToMobile: () -> Unit,
    onOpenTermux: () -> Unit,
    onPowerOff: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }

    val filteredSystemApps = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) OsAppId.entries
        else OsAppId.entries.filter {
            it.title.lowercase().contains(q) || it.shortLabel.lowercase().contains(q)
        }
    }

    val filteredUbuntuApps = remember(query, installedUbuntuApps) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) installedUbuntuApps
        else installedUbuntuApps.filter {
            it.name.lowercase().contains(q) || it.aptPackage.lowercase().contains(q)
        }
    }

    val submitQuery: () -> Unit = {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            val matchedSys = OsAppId.entries.firstOrNull {
                it.shortLabel.equals(trimmed, ignoreCase = true) ||
                    it.title.equals(trimmed, ignoreCase = true)
            }
            val matchedPkg = installedUbuntuApps.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) ||
                    it.id.equals(trimmed, ignoreCase = true)
            }
            when {
                matchedSys != null -> onOpenApp(matchedSys)
                matchedPkg != null -> onLaunchUbuntuApp(matchedPkg)
                else -> onRunUbuntuCommand(trimmed)
            }
            query = ""
            onDismiss()
        }
    }

    Surface(
        modifier = modifier
            .widthIn(max = 500.dp)
            .fillMaxWidth()
            .shadow(28.dp, RoundedCornerShape(10.dp))
            .testTag("start_menu_overlay"),
        shape = RoundedCornerShape(10.dp),
        color = UbuntuBrandColors.AubergineGlass,
        border = BorderStroke(1.dp, UbuntuBrandColors.WindowBorderInactive)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                // Windows 11 pill search bar
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF141414),
                    border = BorderStroke(1.dp, Color(0x30FFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 40.dp)
                            .padding(start = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = UbuntuBrandColors.WinBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Cari aplikasi, atau ketik perintah $activeDistro…",
                                    color = Color(0xFF9A9A9A),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(color = Color(0xFFF3F3F3), fontSize = 12.sp),
                                cursorBrush = SolidColor(UbuntuBrandColors.WinBlue),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = { submitQuery() }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("start_menu_search")
                            )
                        }
                        if (query.isNotBlank()) {
                            IconButton(
                                onClick = submitQuery,
                                modifier = Modifier.testTag("start_menu_send_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Jalankan perintah",
                                    tint = UbuntuBrandColors.WinBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Pinned Windows-style Grid
                if (filteredSystemApps.isNotEmpty()) {
                    Text(
                        text = "Disematkan",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFF3F3F3)
                    )
                    Spacer(Modifier.height(8.dp))
                    val cols = 4
                    filteredSystemApps.chunked(cols).forEach { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            rowApps.forEach { app ->
                                StartAppTile(
                                    label = app.shortLabel,
                                    icon = app.icon,
                                    tint = app.tint,
                                    tag = "start_app_${app.name.lowercase()}",
                                    modifier = Modifier.weight(1f)
                                ) {
                                    onOpenApp(app)
                                    onDismiss()
                                }
                            }
                            repeat(cols - rowApps.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Real Installed Ubuntu Packages Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Aplikasi Ubuntu (${activeDistro.replaceFirstChar { it.uppercase() }})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFF3F3F3),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${installedUbuntuApps.size} terpasang",
                        fontSize = 10.sp,
                        color = Color(0xFFA8A8A8)
                    )
                }
                Spacer(Modifier.height(6.dp))

                if (filteredUbuntuApps.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0x14FFFFFF),
                        border = BorderStroke(1.dp, UbuntuBrandColors.Hairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                if (query.isNotBlank()) {
                                    submitQuery()
                                } else {
                                    onOpenApp(OsAppId.SOFTWARE)
                                    onDismiss()
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = null,
                                tint = UbuntuBrandColors.Orange,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (query.isNotBlank()) {
                                    "Jalankan \"$query\" di $activeDistro"
                                } else {
                                    "Belum ada paket Ubuntu terpasang. Klik untuk membuka Aplikasi Ubuntu."
                                },
                                fontSize = 11.sp,
                                color = Color(0xFFD6D6D6)
                            )
                        }
                    }
                } else {
                    val cols = 4
                    filteredUbuntuApps.chunked(cols).forEach { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            rowApps.forEach { app ->
                                StartAppTile(
                                    label = app.name,
                                    icon = CuratedUbuntuApps.iconFor(app),
                                    tint = CuratedUbuntuApps.tintFor(app),
                                    tag = "drawer_ubuntu_app_${app.id}",
                                    modifier = Modifier.weight(1f)
                                ) {
                                    onLaunchUbuntuApp(app)
                                    onDismiss()
                                }
                            }
                            repeat(cols - rowApps.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Windows 11 Recommended / Quick Actions
                Text(
                    text = "Disarankan",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF3F3F3)
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StartRecItem(
                        icon = Icons.Rounded.PlayArrow,
                        title = "Masuk Ubuntu",
                        sub = "Termux Shell",
                        tag = "start_quick_login",
                        modifier = Modifier.weight(1f)
                    ) {
                        onRunUbuntuCommand("proot-distro login $activeDistro")
                        onDismiss()
                    }
                    StartRecItem(
                        icon = Icons.Rounded.SystemUpdateAlt,
                        title = "Update OS",
                        sub = "apt upgrade",
                        tag = "start_quick_update",
                        modifier = Modifier.weight(1f)
                    ) {
                        onUpdateOs()
                        onDismiss()
                    }
                    if (openWindowCount > 0) {
                        StartRecItem(
                            icon = Icons.Rounded.CloseFullscreen,
                            title = "Tutup Semua",
                            sub = "$openWindowCount jendela",
                            tag = "start_quick_close_all",
                            modifier = Modifier.weight(1f)
                        ) {
                            onCloseAllWindows()
                            onDismiss()
                        }
                    }
                }
            }

            HorizontalDivider(color = UbuntuBrandColors.Hairline)

            // Windows 11 Start Footer Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF171717))
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(UbuntuBrandColors.Orange),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "U",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column {
                        Text(
                            text = activeDistro.replaceFirstChar { it.uppercase() },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFF3F3F3),
                            lineHeight = 14.sp
                        )
                        Text(
                            text = if (isTermuxInstalled) "Mesin Ubuntu siap" else "Termux belum ada",
                            fontSize = 10.sp,
                            color = if (isTermuxInstalled) Color(0xFF6CCB5F) else Color(0xFFFCE100),
                            lineHeight = 12.sp
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            onSwitchToMobile()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("start_switch_mobile_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Smartphone,
                            contentDescription = "Beralih ke Mode Mobile",
                            tint = Color(0xFFE0E0E0),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            onOpenTermux()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("start_open_termux_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = "Buka aplikasi Termux",
                            tint = Color(0xFFE0E0E0),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            onPowerOff()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("start_power_off_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = "Layar tombol power",
                            tint = Color(0xFFE0E0E0),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StartAppTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = Color(0xFFF3F3F3),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StartRecItem(
    icon: ImageVector,
    title: String,
    sub: String,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0x10FFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = UbuntuBrandColors.WinBlue,
            modifier = Modifier.size(16.dp)
        )
        Column {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFF3F3F3),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 13.sp
            )
            Text(
                text = sub,
                fontSize = 9.sp,
                color = Color(0xFFA8A8A8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 11.sp
            )
        }
    }
}

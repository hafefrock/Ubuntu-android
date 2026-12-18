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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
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
    onOpenApp: (OsAppId) -> Unit,
    onRunUbuntuCommand: (String) -> Unit,
    onCloseAllWindows: () -> Unit,
    onSwitchToMobile: () -> Unit,
    onOpenTermux: () -> Unit,
    onPowerOff: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }

    val filteredApps = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) OsAppId.entries
        else OsAppId.entries.filter {
            it.title.lowercase().contains(q) || it.shortLabel.lowercase().contains(q)
        }
    }

    val submitQuery: () -> Unit = {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            val matched = OsAppId.entries.firstOrNull {
                it.shortLabel.equals(trimmed, ignoreCase = true) ||
                    it.title.equals(trimmed, ignoreCase = true)
            }
            if (matched != null) onOpenApp(matched) else onRunUbuntuCommand(trimmed)
            query = ""
            onDismiss()
        }
    }

    Surface(
        modifier = modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .shadow(28.dp, RoundedCornerShape(8.dp))
            .testTag("start_menu_overlay"),
        shape = RoundedCornerShape(8.dp),
        color = UbuntuBrandColors.AubergineGlass,
        border = BorderStroke(1.dp, UbuntuBrandColors.WindowBorderInactive)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                // Windows 11-style slim search bar
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xFF141414),
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 38.dp)
                            .padding(start = 10.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = Color(0xFFA8A8A8),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Cari aplikasi atau jalankan perintah di $activeDistro…",
                                    color = Color(0xFF8C8C8C),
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
                                cursorBrush = SolidColor(UbuntuBrandColors.Orange),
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
                                    tint = UbuntuBrandColors.Orange,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "Disematkan",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF3F3F3)
                )
                Spacer(Modifier.height(8.dp))

                // Compact Windows 11-style icon grid
                if (filteredApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(UbuntuBrandColors.HoverFill)
                            .clickable(onClick = submitQuery)
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Jalankan \"$query\" di $activeDistro",
                            fontSize = 12.sp,
                            color = Color(0xFFDCDCDC),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val cols = 3
                    val rows = filteredApps.chunked(cols)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        rows.forEach { rowApps ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                rowApps.forEach { app ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 60.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable {
                                                onOpenApp(app)
                                                onDismiss()
                                            }
                                            .padding(vertical = 6.dp, horizontal = 2.dp)
                                            .testTag("start_app_${app.name.lowercase()}"),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = app.icon,
                                            contentDescription = app.title,
                                            tint = app.tint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = app.shortLabel,
                                            fontSize = 10.sp,
                                            color = Color(0xFFE6E6E6),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                repeat(cols - rowApps.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Aksi Cepat",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF3F3F3)
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StartRecItem(
                        icon = Icons.Rounded.PlayArrow,
                        title = "Masuk Ubuntu",
                        sub = "proot-distro login",
                        tag = "start_quick_login",
                        modifier = Modifier.weight(1f)
                    ) {
                        onRunUbuntuCommand("proot-distro login $activeDistro")
                        onDismiss()
                    }
                    StartRecItem(
                        icon = Icons.Rounded.SystemUpdateAlt,
                        title = "Update OS",
                        sub = "apt update & upgrade",
                        tag = "start_quick_update",
                        modifier = Modifier.weight(1f)
                    ) {
                        onRunUbuntuCommand("proot-distro login $activeDistro -- apt update && apt upgrade -y")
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

            // Windows 11-style Acrylic Bottom Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF171717))
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Profile indicator
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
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
                            text = "Ubuntu",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFF3F3F3),
                            lineHeight = 14.sp
                        )
                        Text(
                            text = if (isTermuxInstalled) "Termux terhubung" else "Termux belum ada",
                            fontSize = 10.sp,
                            color = if (isTermuxInstalled) Color(0xFF6CCB5F) else Color(0xFFFCE100),
                            lineHeight = 12.sp
                        )
                    }
                }

                // Mode Mobile & Open Termux icon buttons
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
                            tint = Color(0xFFDCDCDC),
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
                            tint = Color(0xFFDCDCDC),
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
                            tint = UbuntuBrandColors.Orange,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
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
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = UbuntuBrandColors.Orange,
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
                color = Color(0xFF9C9C9C),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 11.sp
            )
        }
    }
}

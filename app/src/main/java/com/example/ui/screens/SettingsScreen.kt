package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.CommandHistoryEntity
import com.example.data.local.QuickSnippetEntity
import com.example.data.local.TerminalSettings
import com.example.terminal.CursorStyle
import com.example.ui.os.UbuntuBrandColors
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTerminalScheme
import com.example.ui.theme.TerminalSchemes
import kotlin.math.roundToInt

private enum class SettingsSection(val label: String, val icon: ImageVector) {
    DISPLAY("Tampilan", Icons.Outlined.DesktopWindows),
    TERMINAL("Terminal", Icons.Outlined.Terminal),
    SNIPPETS("Cuplikan", Icons.Outlined.Code),
    HISTORY("Riwayat", Icons.Outlined.History)
}

@Composable
fun SettingsScreen(
    settings: TerminalSettings,
    snippets: List<QuickSnippetEntity>,
    history: List<CommandHistoryEntity>,
    workspacePath: String,
    onSelectTheme: (String) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onCursorStyleChange: (CursorStyle) -> Unit,
    onShowExtraKeysChange: (Boolean) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onArchChange: (String) -> Unit,
    onMirrorChange: (String) -> Unit,
    onAddSnippet: (String, String, String) -> Unit,
    onDeleteSnippet: (Long) -> Unit,
    onRunInTerminal: (String) -> Unit,
    onClearHistory: () -> Unit,
    onUiModeChange: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scheme = LocalTerminalScheme.current
    var activeSection by remember { mutableStateOf(SettingsSection.DISPLAY) }
    var showAddSnippetDialog by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newCommand by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf("Ubuntu") }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(UbuntuBrandColors.WindowBody)
    ) {
        val twoColumn = maxWidth >= 460.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Left Windows 11 Settings Sidebar
            if (twoColumn) {
                Column(
                    modifier = Modifier
                        .width(150.dp)
                        .fillMaxHeight()
                        .background(UbuntuBrandColors.SidebarDark)
                        .padding(vertical = 10.dp, horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Setelan",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF8C8C8C),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    SettingsSection.entries.forEach { section ->
                        val selected = activeSection == section
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (selected) UbuntuBrandColors.SelectedFill else Color.Transparent)
                                .clickable { activeSection = section }
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(14.dp)
                                        .background(UbuntuBrandColors.Orange, RoundedCornerShape(2.dp))
                                )
                            }
                            Icon(
                                imageVector = section.icon,
                                contentDescription = null,
                                tint = if (selected) Color(0xFFF3F3F3) else Color(0xFFA8A8A8),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = section.label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                color = if (selected) Color(0xFFF3F3F3) else Color(0xFFA8A8A8)
                            )
                        }
                    }
                }
                VerticalDivider(color = UbuntuBrandColors.Hairline)
            }

            // Right Detail Pane
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                if (!twoColumn) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(UbuntuBrandColors.SidebarDark)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SettingsSection.entries.forEach { section ->
                            val selected = activeSection == section
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable { activeSection = section }
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = section.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) UbuntuBrandColors.Orange else Color(0xFFA8A8A8)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = UbuntuBrandColors.Hairline)
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().testTag("settings_list")
                ) {
                    item {
                        Text(
                            text = activeSection.label,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF3F3F3),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                        )
                        HorizontalDivider(color = UbuntuBrandColors.Hairline)
                    }

                    when (activeSection) {
                        SettingsSection.DISPLAY -> {
                            item {
                                WinSettingBlock("Mode Tampilan") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val isDesktop = settings.uiMode != "mobile"
                                        WinSegmentBtn("Desktop (Windows)", isDesktop, "ui_mode_desktop", Modifier.weight(1f)) {
                                            onUiModeChange("desktop")
                                        }
                                        WinSegmentBtn("Mobile (HP)", !isDesktop, "ui_mode_mobile", Modifier.weight(1f)) {
                                            onUiModeChange("mobile")
                                        }
                                    }
                                }
                                HorizontalDivider(color = Color(0x14FFFFFF))
                            }
                            item {
                                WinSettingBlock("Tema Warna") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        TerminalSchemes.all.forEach { option ->
                                            val selected = option.id == settings.themeId
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = if (selected) UbuntuBrandColors.SelectedFill else Color(0xFF262626),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) option.accent else UbuntuBrandColors.Hairline
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .clickable { onSelectTheme(option.id) }
                                                    .testTag("theme_option_${option.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Box(Modifier.size(9.dp).clip(CircleShape).background(option.accent))
                                                    Text(
                                                        text = option.name,
                                                        fontSize = 11.sp,
                                                        color = if (selected) Color(0xFFF3F3F3) else Color(0xFFB5B5B5)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = Color(0x14FFFFFF))
                            }
                            item {
                                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                                    Text(
                                        text = "Distro aktif: ${settings.activeDistro}  •  HOME: $workspacePath",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = Color(0xFF9C9C9C),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        SettingsSection.TERMINAL -> {
                            item {
                                WinSettingBlock("Ukuran Font (${settings.fontSizeSp.roundToInt()} sp)") {
                                    Slider(
                                        value = settings.fontSizeSp,
                                        onValueChange = onFontSizeChange,
                                        valueRange = 10f..22f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = UbuntuBrandColors.Orange,
                                            activeTrackColor = UbuntuBrandColors.Orange
                                        ),
                                        modifier = Modifier.testTag("font_size_slider")
                                    )
                                }
                                HorizontalDivider(color = Color(0x14FFFFFF))
                            }
                            item {
                                WinSettingBlock("Gaya Kursor") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        CursorStyle.entries.forEach { style ->
                                            WinSegmentBtn(
                                                label = style.label,
                                                selected = settings.cursorStyle == style,
                                                tag = "cursor_style_${style.name.lowercase()}",
                                                modifier = Modifier.weight(1f)
                                            ) { onCursorStyleChange(style) }
                                        }
                                    }
                                }
                                HorizontalDivider(color = Color(0x14FFFFFF))
                            }
                            item {
                                WinSwitchRow("Tombol Ekstra Terminal", "ESC, CTRL, ALT, TAB, panah", settings.showExtraKeys, onShowExtraKeysChange)
                                HorizontalDivider(color = Color(0x14FFFFFF))
                                WinSwitchRow("Getar Tombol Ekstra", "Umpan balik haptik", settings.hapticFeedback, onHapticChange)
                            }
                        }

                        SettingsSection.SNIPPETS -> {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 18.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${snippets.size} perintah cepat",
                                        fontSize = 11.sp,
                                        color = Color(0xFF9C9C9C),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { showAddSnippetDialog = true },
                                        modifier = Modifier.testTag("add_snippet_button")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_snippet), tint = UbuntuBrandColors.Orange, modifier = Modifier.size(18.dp))
                                    }
                                }
                                HorizontalDivider(color = Color(0x14FFFFFF))
                            }
                            items(items = snippets, key = { "snippet_${it.id}" }) { snippet ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 18.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(snippet.title, fontSize = 12.sp, color = Color(0xFFF3F3F3), maxLines = 1)
                                        Text(snippet.command, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = Color(0xFF9C9C9C), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { onRunInTerminal(snippet.command) }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.cd_run_snippet), tint = UbuntuBrandColors.Orange, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { onDeleteSnippet(snippet.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_snippet), tint = Color(0xFF8C8C8C), modifier = Modifier.size(16.dp))
                                    }
                                }
                                HorizontalDivider(color = Color(0x12FFFFFF))
                            }
                        }

                        SettingsSection.HISTORY -> {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${history.size} perintah tercatat", fontSize = 11.sp, color = Color(0xFF9C9C9C), modifier = Modifier.weight(1f))
                                    if (history.isNotEmpty()) {
                                        TextButton(onClick = onClearHistory, modifier = Modifier.testTag("clear_history_button")) {
                                            Text("Hapus Semua", fontSize = 11.sp, color = scheme.error)
                                        }
                                    }
                                }
                                HorizontalDivider(color = Color(0x14FFFFFF))
                            }
                            if (history.isEmpty()) {
                                item {
                                    Text(
                                        text = "Belum ada riwayat perintah.",
                                        fontSize = 12.sp,
                                        color = Color(0xFF8C8C8C),
                                        modifier = Modifier.padding(18.dp)
                                    )
                                }
                            } else {
                                items(items = history.take(15), key = { "hist_${it.id}" }) { entry ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onRunInTerminal(entry.command) }
                                            .padding(horizontal = 18.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = entry.command,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.sp,
                                            color = Color(0xFFE6E6E6),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    HorizontalDivider(color = Color(0x12FFFFFF))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSnippetDialog) {
        AlertDialog(
            onDismissRequest = { showAddSnippetDialog = false },
            containerColor = UbuntuBrandColors.TitleBarFocused,
            shape = RoundedCornerShape(8.dp),
            title = { Text("Tambah Cuplikan", fontSize = 15.sp, color = Color(0xFFF3F3F3)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, label = { Text("Judul") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("snippet_title_input"))
                    OutlinedTextField(value = newCommand, onValueChange = { newCommand = it }, label = { Text("Perintah") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("snippet_command_input"))
                    OutlinedTextField(value = newCategory, onValueChange = { newCategory = it }, label = { Text("Kategori") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddSnippet(newTitle, newCommand, newCategory)
                        newTitle = ""
                        newCommand = ""
                        showAddSnippetDialog = false
                    },
                    modifier = Modifier.testTag("save_snippet_button")
                ) {
                    Text("Simpan", color = UbuntuBrandColors.Orange)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSnippetDialog = false }) {
                    Text("Batal", color = Color(0xFFA8A8A8))
                }
            }
        )
    }
}

@Composable
private fun WinSettingBlock(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFFB5B5B5)
        )
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun WinSegmentBtn(
    label: String,
    selected: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (selected) UbuntuBrandColors.Orange.copy(alpha = 0.2f) else Color(0xFF262626),
        border = BorderStroke(1.dp, if (selected) UbuntuBrandColors.Orange else UbuntuBrandColors.Hairline),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                color = if (selected) Color(0xFFF3F3F3) else Color(0xFFB5B5B5),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WinSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .padding(horizontal = 18.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 12.sp, color = Color(0xFFF3F3F3))
            Text(text = subtitle, fontSize = 10.sp, color = Color(0xFF9C9C9C))
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF141414),
                checkedTrackColor = UbuntuBrandColors.Orange
            )
        )
    }
}

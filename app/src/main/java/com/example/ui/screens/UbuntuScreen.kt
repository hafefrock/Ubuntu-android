package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.terminal.BridgeResult
import com.example.terminal.TermuxBridge
import com.example.ui.os.InstalledUbuntuApp
import com.example.ui.os.UbuntuBrandColors
import com.example.ui.theme.JetBrainsMonoFamily

private data class DistroPreset(
    val alias: String,
    val label: String,
    val updateCmd: String
)

private val distroPresets = listOf(
    DistroPreset("ubuntu", "Ubuntu", "apt update && apt upgrade -y"),
    DistroPreset("debian", "Debian", "apt update && apt upgrade -y"),
    DistroPreset("alpine", "Alpine", "apk update && apk upgrade"),
    DistroPreset("archlinux", "Arch Linux", "pacman -Syu --noconfirm"),
    DistroPreset("fedora", "Fedora", "dnf upgrade -y")
)

@Composable
fun UbuntuScreen(
    activeDistro: String = "ubuntu",
    onSelectDistro: (String) -> Unit = {},
    onOpenUpdatesTab: () -> Unit,
    onRunInTerminal: (String) -> Unit,
    onStartTrackedTask: ((label: String, type: String, command: String, pkgMeta: InstalledUbuntuApp?) -> BridgeResult)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val selected = remember(activeDistro) {
        distroPresets.firstOrNull { it.alias == activeDistro } ?: distroPresets.first()
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    var showSetupDialog by remember { mutableStateOf(false) }
    var bridgeStatus by remember { mutableStateOf(TermuxBridge.getStatus(context)) }
    var pendingCommand by remember { mutableStateOf<String?>(null) }
    var pendingTracked by remember { mutableStateOf<Pair<String, String>?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                bridgeStatus = TermuxBridge.getStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun dispatchCommand(command: String, trackedLabel: String? = null, taskType: String = "task") {
        val res = if (trackedLabel != null && onStartTrackedTask != null) {
            onStartTrackedTask(trackedLabel, taskType, command, null)
        } else {
            TermuxBridge.sendCommand(context, command, background = false, openTermuxAfter = true)
        }
        when (res) {
            is BridgeResult.Success -> Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
            is BridgeResult.NeedsSetup -> {
                Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                showSetupDialog = true
            }
            is BridgeResult.Error -> Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        bridgeStatus = TermuxBridge.getStatus(context)
        val cmd = pendingCommand
        val tracked = pendingTracked
        pendingCommand = null
        pendingTracked = null
        if (granted) {
            if (cmd != null) {
                dispatchCommand(cmd, tracked?.first, tracked?.second ?: "task")
            } else {
                Toast.makeText(context, "Izin Termux aktif! Perintah siap dikirim otomatis.", Toast.LENGTH_SHORT).show()
            }
        } else {
            showSetupDialog = true
        }
    }

    fun sendToTermux(command: String, trackedLabel: String? = null, taskType: String = "task") {
        bridgeStatus = TermuxBridge.getStatus(context)
        if (bridgeStatus.isInstalled && !bridgeStatus.hasRunCommandPermission) {
            pendingCommand = command
            pendingTracked = trackedLabel?.let { it to taskType }
            permissionLauncher.launch(TermuxBridge.PERMISSION_RUN_COMMAND)
            return
        }
        dispatchCommand(command, trackedLabel, taskType)
    }

    fun copyText(text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Ubuntu Mobile", text))
        Toast.makeText(context, "Disalin: $text", Toast.LENGTH_SHORT).show()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(UbuntuBrandColors.WindowBody)
    ) {
        val twoColumn = maxWidth >= 460.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Left Distro Sidebar
            if (twoColumn) {
                Column(
                    modifier = Modifier
                        .width(146.dp)
                        .fillMaxHeight()
                        .background(UbuntuBrandColors.SidebarDark)
                        .padding(vertical = 10.dp, horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Distro Linux",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF8C8C8C),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    distroPresets.forEach { preset ->
                        val isSelected = preset.alias == selected.alias
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isSelected) UbuntuBrandColors.SelectedFill else Color.Transparent)
                                .clickable { onSelectDistro(preset.alias) }
                                .padding(horizontal = 8.dp)
                                .testTag("distro_chip_${preset.alias}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(14.dp)
                                        .background(UbuntuBrandColors.Orange, RoundedCornerShape(2.dp))
                                )
                            }
                            Text(
                                text = preset.label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                                color = if (isSelected) Color(0xFFF3F3F3) else Color(0xFFA8A8A8)
                            )
                        }
                    }
                }
                VerticalDivider(color = UbuntuBrandColors.Hairline)
            }

            // Right Detail Panel
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("ubuntu_hub_list")
            ) {
                if (!twoColumn) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(UbuntuBrandColors.SidebarDark)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            distroPresets.forEach { preset ->
                                val isSelected = preset.alias == selected.alias
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable { onSelectDistro(preset.alias) }
                                        .padding(horizontal = 10.dp)
                                        .testTag("distro_chip_${preset.alias}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = preset.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSelected) UbuntuBrandColors.Orange else Color(0xFFA8A8A8)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = UbuntuBrandColors.Hairline)
                    }
                }

                // Header Status Row
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (bridgeStatus.isInstalled) Color(0xFF6CCB5F) else Color(0xFFFCE100))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selected.label} — ${if (bridgeStatus.isInstalled) "Termux Terhubung" else "Perlu Termux"}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFF3F3F3)
                            )
                            Text(
                                text = bridgeStatus.versionName?.let { "Termux v$it  •  proot-distro" }
                                    ?: "Pasang aplikasi Termux asli terlebih dahulu",
                                fontSize = 11.sp,
                                color = Color(0xFF9C9C9C)
                            )
                        }
                        TextButton(
                            onClick = {
                                if (bridgeStatus.isInstalled) {
                                    val res = TermuxBridge.openTermuxApp(context)
                                    if (res is BridgeResult.Error) {
                                        Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    onOpenUpdatesTab()
                                }
                            },
                            modifier = Modifier.testTag("open_termux_btn")
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = UbuntuBrandColors.WinBlue, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (bridgeStatus.isInstalled) "Buka" else "Unduh", color = UbuntuBrandColors.WinBlue, fontSize = 11.sp)
                        }
                    }
                    HorizontalDivider(color = UbuntuBrandColors.Hairline)
                }

                // Compact Desktop Action Controls
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Kontrol ${selected.label}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFB5B5B5)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { sendToTermux("proot-distro login ${selected.alias}") },
                                colors = ButtonDefaults.buttonColors(containerColor = UbuntuBrandColors.Orange, contentColor = Color.White),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("launch_distro_btn")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Masuk", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    sendToTermux(
                                        command = "pkg update -y && pkg install -y proot-distro && proot-distro install ${selected.alias}",
                                        trackedLabel = "Mengunduh & memasang ${selected.label}…",
                                        taskType = "install_os"
                                    )
                                },
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, UbuntuBrandColors.Hairline),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("install_distro_btn")
                            ) {
                                Text("Pasang", color = Color(0xFFE6E6E6), fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    sendToTermux(
                                        command = "proot-distro login ${selected.alias} -- bash -lc '${selected.updateCmd}'",
                                        trackedLabel = "Memperbarui ${selected.label}…",
                                        taskType = "update_os"
                                    )
                                },
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, UbuntuBrandColors.Hairline),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("update_distro_btn")
                            ) {
                                Text("Update", color = Color(0xFFE6E6E6), fontSize = 12.sp)
                            }
                        }
                    }
                    HorizontalDivider(color = UbuntuBrandColors.Hairline)
                }

                // Minimal Permission Row
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = Color(0xFF9C9C9C), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Izin Eksternal Termux", fontSize = 12.sp, color = Color(0xFFF3F3F3))
                            Text(
                                text = when {
                                    bridgeStatus.isInstalled && bridgeStatus.hasRunCommandPermission ->
                                        "RUN_COMMAND aktif • allow-external-apps = true"
                                    bridgeStatus.isInstalled ->
                                        "Perlu izin RUN_COMMAND & allow-external-apps = true"
                                    else ->
                                        "allow-external-apps = true"
                                },
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = if (bridgeStatus.hasRunCommandPermission) Color(0xFF6CCB5F) else Color(0xFF9C9C9C)
                            )
                        }
                        if (bridgeStatus.isInstalled && !bridgeStatus.hasRunCommandPermission) {
                            Button(
                                onClick = { permissionLauncher.launch(TermuxBridge.PERMISSION_RUN_COMMAND) },
                                colors = ButtonDefaults.buttonColors(containerColor = UbuntuBrandColors.Orange, contentColor = Color.White),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .padding(end = 6.dp)
                                    .testTag("grant_termux_perm_btn")
                            ) {
                                Text("Izinkan", fontSize = 11.sp)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF262626),
                            border = BorderStroke(1.dp, UbuntuBrandColors.Hairline),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable {
                                    copyText("mkdir -p ~/.termux && echo 'allow-external-apps = true' >> ~/.termux/termux.properties && termux-reload-settings")
                                }
                                .testTag("copy_termux_perm_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = Color(0xFFDCDCDC), modifier = Modifier.size(14.dp))
                                Text("Salin", fontSize = 11.sp, color = Color(0xFFE6E6E6))
                            }
                        }
                    }
                    HorizontalDivider(color = UbuntuBrandColors.Hairline)
                }

                // Termux 'ubuntu-ui' command shortcut row
                item {
                    val pkgName = context.packageName
                    val aliasSetupCmd = remember(pkgName) {
                        "grep -q 'alias ubuntu-ui=' ~/.bashrc 2>/dev/null || echo 'alias ubuntu-ui=\"am start -n $pkgName/com.example.MainActivity --es mode desktop --ez booted true\"' >> ~/.bashrc; source ~/.bashrc"
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Terminal, contentDescription = null, tint = UbuntuBrandColors.Orange, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Pintasan Perintah 'ubuntu-ui' di Termux", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFFF3F3F3))
                                Text("Ketik ubuntu-ui di Termux untuk membuka aplikasi ini (tidak bentrok dengan perintah desktop asli)", fontSize = 10.sp, color = Color(0xFF9C9C9C))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF141414),
                            border = BorderStroke(1.dp, UbuntuBrandColors.Hairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "am start -n $pkgName/com.example.MainActivity --es mode desktop",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = Color(0xFF60CDFF),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { sendToTermux(aliasSetupCmd) },
                                colors = ButtonDefaults.buttonColors(containerColor = UbuntuBrandColors.Orange, contentColor = Color.White),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("install_termux_shortcut_btn")
                            ) {
                                Text("Pasang di Termux", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { copyText(aliasSetupCmd) },
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, UbuntuBrandColors.Hairline),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("copy_termux_shortcut_btn")
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = Color(0xFFDCDCDC), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Salin", fontSize = 11.sp, color = Color(0xFFE6E6E6))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSetupDialog) {
        AlertDialog(
            onDismissRequest = { showSetupDialog = false },
            containerColor = UbuntuBrandColors.TitleBarFocused,
            shape = RoundedCornerShape(8.dp),
            title = { Text("Aktifkan Koneksi Termux", fontSize = 15.sp, color = Color(0xFFF3F3F3)) },
            text = {
                Text(
                    text = "Jalankan perintah ini di aplikasi Termux agar Ubuntu Desktop bisa mengirim perintah:\n\necho 'allow-external-apps = true' >> ~/.termux/termux.properties\ntermux-reload-settings",
                    fontSize = 12.sp,
                    color = Color(0xFFB5B5B5)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    copyText("mkdir -p ~/.termux && echo 'allow-external-apps = true' >> ~/.termux/termux.properties && termux-reload-settings")
                    showSetupDialog = false
                }) { Text("Salin", color = UbuntuBrandColors.Orange) }
            },
            dismissButton = {
                TextButton(onClick = { showSetupDialog = false }) { Text("Tutup", color = Color(0xFFA8A8A8)) }
            }
        )
    }
}

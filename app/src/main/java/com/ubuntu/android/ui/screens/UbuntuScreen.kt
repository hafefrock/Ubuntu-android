package com.ubuntu.android.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ubuntu.android.terminal.BridgeResult
import com.ubuntu.android.ui.os.InstalledUbuntuApp
import com.ubuntu.android.ui.os.UbuntuBrandColors

private data class DistroPreset(
    val alias: String,
    val label: String,
    val updateCmd: String,
    /** Only "ubuntu" is actually installable right now: [com.ubuntu.android.terminal.ProotRuntime]
     *  only knows how to fetch an Ubuntu rootfs, so the other presets stay visual-only until
     *  per-distro rootfs URLs are added. */
    val supported: Boolean
)

private val distroPresets = listOf(
    DistroPreset("ubuntu", "Ubuntu", "apt update && apt upgrade -y", supported = true),
    DistroPreset("debian", "Debian", "apt update && apt upgrade -y", supported = false),
    DistroPreset("alpine", "Alpine", "apk update && apk upgrade", supported = false),
    DistroPreset("archlinux", "Arch Linux", "pacman -Syu --noconfirm", supported = false),
    DistroPreset("fedora", "Fedora", "dnf upgrade -y", supported = false)
)

/**
 * Note (2026-12-27): this screen used to dispatch every action to the separate Termux app
 * (proot-distro login/install, RUN_COMMAND permission flow, clipboard fallback). That has
 * been replaced: "Masuk", "Pasang" and "Update" now call straight into this app's own
 * [com.ubuntu.android.terminal.ProotRuntime] via the ViewModel, with no Termux involved.
 */
@Composable
fun UbuntuScreen(
    activeDistro: String = "ubuntu",
    onSelectDistro: (String) -> Unit = {},
    onOpenUpdatesTab: () -> Unit,
    onRunInTerminal: (String) -> Unit,
    onStartTrackedTask: ((label: String, type: String, command: String, pkgMeta: InstalledUbuntuApp?) -> BridgeResult)? = null,
    onStartInstall: ((String) -> BridgeResult)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val selected = remember(activeDistro) {
        distroPresets.firstOrNull { it.alias == activeDistro } ?: distroPresets.first()
    }
    var isInstalling by remember { mutableStateOf(false) }

    fun showResult(res: BridgeResult) {
        val msg = when (res) {
            is BridgeResult.Success -> res.message
            is BridgeResult.NeedsSetup -> res.message
            is BridgeResult.Error -> res.message
        }
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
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
                                .background(if (selected.supported) Color(0xFF6CCB5F) else Color(0xFFFCE100))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selected.label} — ${if (selected.supported) "Jalan mandiri di aplikasi" else "Belum didukung"}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFF3F3F3)
                            )
                            Text(
                                text = if (selected.supported) {
                                    "Ubuntu berjalan langsung di dalam aplikasi lewat proot, tanpa Termux"
                                } else {
                                    "Baru Ubuntu yang bisa dipasang & dijalankan saat ini"
                                },
                                fontSize = 11.sp,
                                color = Color(0xFF9C9C9C)
                            )
                        }
                    }
                    HorizontalDivider(color = UbuntuBrandColors.Hairline)
                }

                if (selected.supported) {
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
                                    onClick = {
                                        onRunInTerminal("cd ~ && pwd")
                                    },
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
                                        if (!isInstalling && onStartInstall != null) {
                                            isInstalling = true
                                            val res = onStartInstall(selected.alias)
                                            showResult(res)
                                            if (res is BridgeResult.Error) isInstalling = false
                                        }
                                    },
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, UbuntuBrandColors.Hairline),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("install_distro_btn")
                                ) {
                                    Text(
                                        text = if (isInstalling) "Memasang…" else "Pasang",
                                        color = Color(0xFFE6E6E6),
                                        fontSize = 12.sp
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (onStartTrackedTask != null) {
                                            val res = onStartTrackedTask(
                                                "Memperbarui ${selected.label}…",
                                                "update_os",
                                                selected.updateCmd,
                                                null
                                            )
                                            showResult(res)
                                        }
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
                } else {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = Color(0xFF9C9C9C), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "${selected.label} belum punya rootfs yang bisa diunduh di aplikasi ini. Pilih Ubuntu untuk memasang & menjalankan Linux secara mandiri.",
                                fontSize = 11.sp,
                                color = Color(0xFF9C9C9C),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider(color = UbuntuBrandColors.Hairline)
                    }
                }
            }
        }
    }
}

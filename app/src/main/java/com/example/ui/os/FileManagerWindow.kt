package com.example.ui.os

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTerminalScheme
import java.io.File

private data class QuickFolder(
    val label: String,
    val icon: ImageVector,
    val dir: File
)

@Composable
fun FileManagerContent(
    rootDir: File,
    modifier: Modifier = Modifier
) {
    val scheme = LocalTerminalScheme.current
    val context = LocalContext.current
    var currentDir by remember(rootDir) { mutableStateOf(rootDir) }
    var viewingFile by remember { mutableStateOf<File?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var showNewDialog by remember { mutableStateOf<String?>(null) }
    var newItemName by remember { mutableStateOf("") }

    val quickFolders = remember(rootDir) {
        val docs = File(rootDir, "Dokumen")
        val downloads = File(rootDir, "Unduhan")
        listOf(
            QuickFolder("Home", Icons.Outlined.Home, rootDir),
            QuickFolder("Dokumen", Icons.Outlined.Description, docs),
            QuickFolder("Unduhan", Icons.Outlined.Download, downloads)
        )
    }

    val entries = remember(currentDir, refreshTick) {
        currentDir.listFiles()
            ?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
            .orEmpty()
    }

    val breadcrumb = remember(currentDir, rootDir) {
        val rel = when {
            currentDir.absolutePath == rootDir.absolutePath -> ""
            currentDir.absolutePath.startsWith(rootDir.absolutePath + "/") ->
                currentDir.absolutePath.removePrefix(rootDir.absolutePath + "/")
            else -> currentDir.absolutePath
        }
        if (rel.isEmpty()) "Ubuntu  ›  Home"
        else "Ubuntu  ›  Home  ›  " + rel.replace("/", "  ›  ")
    }

    val navigateTo: (File) -> Unit = { target ->
        if (!target.exists()) target.mkdirs()
        viewingFile = null
        currentDir = target
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(UbuntuBrandColors.WindowBody)
    ) {
        // Windows 11 File Explorer Slim Command & Address Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(UbuntuBrandColors.TitleBarFocused)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (viewingFile != null) {
                        viewingFile = null
                    } else if (currentDir.absolutePath != rootDir.absolutePath) {
                        currentDir.parentFile?.let { currentDir = it }
                    }
                },
                enabled = viewingFile != null || currentDir.absolutePath != rootDir.absolutePath,
                modifier = Modifier.testTag("fm_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = Color(0xFFDCDCDC),
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(
                onClick = {
                    viewingFile = null
                    if (currentDir.absolutePath != rootDir.absolutePath) {
                        currentDir.parentFile?.let { currentDir = it }
                    }
                },
                enabled = currentDir.absolutePath != rootDir.absolutePath
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowUpward,
                    contentDescription = "Naik satu folder",
                    tint = Color(0xFFDCDCDC),
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(onClick = { refreshTick++ }) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Muat ulang",
                    tint = Color(0xFFDCDCDC),
                    modifier = Modifier.size(16.dp)
                )
            }

            // Crisp Address Bar
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color(0xFF141414),
                border = BorderStroke(1.dp, UbuntuBrandColors.Hairline),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 30.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = viewingFile?.let { "$breadcrumb  ›  ${it.name}" } ?: breadcrumb,
                        fontSize = 11.sp,
                        color = Color(0xFFE0E0E0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = {
                    newItemName = ""
                    showNewDialog = "folder"
                },
                modifier = Modifier.testTag("fm_new_folder_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CreateNewFolder,
                    contentDescription = "Folder baru",
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = {
                    newItemName = ""
                    showNewDialog = "file"
                },
                modifier = Modifier.testTag("fm_new_file_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.NoteAdd,
                    contentDescription = "File baru",
                    tint = UbuntuBrandColors.WinBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        HorizontalDivider(color = UbuntuBrandColors.Hairline)

        // Two-Column Explorer Body
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val showSidebar = maxWidth >= 460.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (showSidebar) {
                    Column(
                        modifier = Modifier
                            .width(140.dp)
                            .fillMaxHeight()
                            .background(UbuntuBrandColors.SidebarDark)
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Akses Cepat",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF8C8C8C),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        quickFolders.forEach { qf ->
                            val active = currentDir.absolutePath == qf.dir.absolutePath && viewingFile == null
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (active) UbuntuBrandColors.SelectedFill else Color.Transparent)
                                    .clickable { navigateTo(qf.dir) }
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (active) {
                                    Box(
                                        modifier = Modifier
                                            .width(2.5.dp)
                                            .height(14.dp)
                                            .background(UbuntuBrandColors.Orange, RoundedCornerShape(2.dp))
                                    )
                                }
                                Icon(
                                    imageVector = qf.icon,
                                    contentDescription = null,
                                    tint = if (active) UbuntuBrandColors.WinBlue else Color(0xFFBBBBBB),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = qf.label,
                                    fontSize = 12.sp,
                                    color = if (active) Color(0xFFF3F3F3) else Color(0xFFBBBBBB),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    VerticalDivider(color = UbuntuBrandColors.Hairline)
                }

                // Right Table / Viewer Pane
                val opened = viewingFile
                if (opened != null) {
                    val textContent = remember(opened) {
                        runCatching { opened.readText().take(8000) }
                            .getOrElse { "(Tidak dapat membaca isi file)" }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(Color(0xFF141414))
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp)
                    ) {
                        Text(
                            text = textContent,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            color = Color(0xFFE6E6E6)
                        )
                    }
                } else {
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        // Windows Table Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF1A1A1A))
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Nama",
                                fontSize = 11.sp,
                                color = Color(0xFF9C9C9C),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Jenis",
                                fontSize = 11.sp,
                                color = Color(0xFF9C9C9C),
                                modifier = Modifier.width(68.dp)
                            )
                            Text(
                                text = "Ukuran",
                                fontSize = 11.sp,
                                color = Color(0xFF9C9C9C),
                                modifier = Modifier.width(64.dp)
                            )
                            Spacer(Modifier.width(40.dp))
                        }
                        HorizontalDivider(color = UbuntuBrandColors.Hairline)

                        if (entries.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Folder ini kosong.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF8C8C8C)
                                )
                            }
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(items = entries, key = { it.absolutePath }) { file ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                if (file.isDirectory) currentDir = file
                                                else viewingFile = file
                                            }
                                            .padding(start = 14.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (file.isDirectory) Icons.Outlined.Folder else Icons.Outlined.Description,
                                            contentDescription = null,
                                            tint = if (file.isDirectory) Color(0xFFFBBF24) else UbuntuBrandColors.WinBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = file.name,
                                            fontSize = 12.sp,
                                            color = Color(0xFFF0F0F0),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (file.isDirectory) "Folder" else "File",
                                            fontSize = 11.sp,
                                            color = Color(0xFF9C9C9C),
                                            modifier = Modifier.width(68.dp)
                                        )
                                        Text(
                                            text = if (file.isDirectory) "—" else formatBytes(file.length()),
                                            fontSize = 11.sp,
                                            color = Color(0xFF9C9C9C),
                                            modifier = Modifier.width(64.dp)
                                        )
                                        IconButton(
                                            onClick = {
                                                val ok = runCatching { file.deleteRecursively() }.getOrDefault(false)
                                                Toast.makeText(
                                                    context,
                                                    if (ok) "Dihapus: ${file.name}" else "Gagal menghapus",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                refreshTick++
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Hapus ${file.name}",
                                                tint = Color(0xFF9C9C9C),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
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

    if (showNewDialog != null) {
        val isFolder = showNewDialog == "folder"
        AlertDialog(
            onDismissRequest = { showNewDialog = null },
            containerColor = UbuntuBrandColors.TitleBarFocused,
            shape = RoundedCornerShape(8.dp),
            title = {
                Text(
                    text = if (isFolder) "Folder Baru" else "File Baru",
                    fontSize = 15.sp,
                    color = scheme.textPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = newItemName,
                    onValueChange = { newItemName = it },
                    singleLine = true,
                    placeholder = { Text(if (isFolder) "nama_folder" else "catatan.txt") },
                    modifier = Modifier.fillMaxWidth().testTag("fm_new_name_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val safe = newItemName.trim().replace(Regex("[/\\\\]"), "")
                        if (safe.isNotEmpty()) {
                            val target = File(currentDir, safe)
                            val ok = runCatching {
                                if (isFolder) target.mkdirs() else target.createNewFile()
                            }.getOrDefault(false)
                            if (!ok) Toast.makeText(context, "Gagal membuat item", Toast.LENGTH_SHORT).show()
                            refreshTick++
                        }
                        showNewDialog = null
                    },
                    modifier = Modifier.testTag("fm_create_confirm_btn")
                ) {
                    Text("Buat", color = UbuntuBrandColors.Orange)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewDialog = null }) {
                    Text("Batal", color = Color(0xFFA8A8A8))
                }
            }
        )
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
    else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
}

package com.ubuntu.android.ui.os

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class InstalledAndroidApp(
    val packageName: String,
    val label: String
)

private object AppIconMemoryCache {
    // Cap memory usage: max 48 small icons (<= 96x96px ARGB_8888 ≈ ~1.7 MB peak)
    private val cache = LruCache<String, ImageBitmap>(48)

    fun get(packageName: String): ImageBitmap? = cache.get(packageName)

    fun put(packageName: String, bitmap: ImageBitmap) {
        cache.put(packageName, bitmap)
    }

    fun clear() {
        cache.evictAll()
    }
}

@Composable
fun AndroidAppsContent(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val pm = remember(context) { context.packageManager }
    var query by remember { mutableStateOf("") }
    var refreshKey by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var apps by remember { mutableStateOf<List<InstalledAndroidApp>>(emptyList()) }

    LaunchedEffect(refreshKey) {
        isLoading = true
        apps = withContext(Dispatchers.IO) {
            queryInstalledApps(pm, context.packageName)
        }
        isLoading = false
    }

    val filtered = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) apps
        else apps.filter {
            it.label.contains(q, ignoreCase = true) ||
                it.packageName.contains(q, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(UbuntuBrandColors.WindowBody)
    ) {
        // Slim Windows 11 search & refresh toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(UbuntuBrandColors.TitleBarFocused)
                .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color(0xFF141414),
                border = BorderStroke(1.dp, UbuntuBrandColors.Hairline),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 36.dp)
            ) {
                Row(
                    modifier = Modifier.padding(start = 10.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = Color(0xFF9C9C9C),
                        modifier = Modifier.size(16.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Cari aplikasi Android terpasang…",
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("android_apps_search")
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.testTag("android_apps_clear_search")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Hapus pencarian",
                                tint = Color(0xFF9C9C9C),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (!isLoading) {
                Text(
                    text = "${filtered.size}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFA8A8A8)
                )
            }

            IconButton(
                onClick = {
                    AppIconMemoryCache.clear()
                    refreshKey += 1
                },
                modifier = Modifier.testTag("android_apps_refresh_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Muat ulang daftar aplikasi",
                    tint = Color(0xFFDCDCDC),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        HorizontalDivider(color = UbuntuBrandColors.Hairline)

        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = UbuntuBrandColors.Orange,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = "Memuat aplikasi Android…",
                            fontSize = 12.sp,
                            color = Color(0xFFA8A8A8)
                        )
                    }
                }
            }

            filtered.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Android,
                            contentDescription = null,
                            tint = Color(0xFF3DDC84).copy(alpha = 0.7f),
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (query.isBlank()) "Tidak ada aplikasi Android terdeteksi" else "Tidak ditemukan \"$query\"",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFE6E6E6),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Aplikasi dijalankan langsung oleh Android tanpa menambah beban RAM.",
                            fontSize = 11.sp,
                            color = Color(0xFF9C9C9C),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 84.dp),
                    contentPadding = PaddingValues(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("android_apps_grid")
                ) {
                    items(
                        items = filtered,
                        key = { it.packageName }
                    ) { app ->
                        AndroidAppTile(
                            app = app,
                            pm = pm,
                            onClick = {
                                val launchIntent = pm.getLaunchIntentForPackage(app.packageName)
                                if (launchIntent != null) {
                                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    runCatching { context.startActivity(launchIntent) }
                                        .onFailure {
                                            Toast.makeText(
                                                context,
                                                "Gagal membuka ${app.label}",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                } else {
                                    Toast.makeText(
                                        context,
                                        "${app.label} tidak bisa dibuka langsung",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                    }
                }

                // Subtle 1-line footer explaining zero extra RAM overhead
                HorizontalDivider(color = UbuntuBrandColors.Hairline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(UbuntuBrandColors.SidebarDark)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Android,
                        contentDescription = null,
                        tint = Color(0xFF3DDC84),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Mode hemat RAM: membuka aplikasi bawaan HP langsung.",
                        fontSize = 10.sp,
                        color = Color(0xFF9C9C9C),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AndroidAppTile(
    app: InstalledAndroidApp,
    pm: PackageManager,
    onClick: () -> Unit
) {
    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = AppIconMemoryCache.get(app.packageName),
        key1 = app.packageName
    ) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                loadSmallIconBitmap(pm, app.packageName, 96)?.also {
                    AppIconMemoryCache.put(app.packageName, it)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .testTag("android_app_tile_${app.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF2B2B2B)),
            contentAlignment = Alignment.Center
        ) {
            val bmp = iconBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(34.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Android,
                    contentDescription = app.label,
                    tint = Color(0xFF3DDC84),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = app.label,
            fontSize = 11.sp,
            color = Color(0xFFE6E6E6),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun queryInstalledApps(
    pm: PackageManager,
    selfPackage: String
): List<InstalledAndroidApp> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(intent, 0)
    }
    return resolved
        .mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == selfPackage) return@mapNotNull null
            val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
            InstalledAndroidApp(packageName = pkg, label = label)
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}

private fun loadSmallIconBitmap(
    pm: PackageManager,
    packageName: String,
    sizePx: Int
): ImageBitmap? {
    return runCatching {
        val drawable: Drawable = pm.getApplicationIcon(packageName)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        bitmap.asImageBitmap()
    }.getOrNull()
}

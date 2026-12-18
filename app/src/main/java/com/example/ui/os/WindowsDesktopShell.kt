package com.example.ui.os

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.terminal.BridgeResult
import com.example.terminal.TermuxBridge
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WindowsDesktopShell(
    activeDistro: String,
    installedUbuntuApps: List<InstalledUbuntuApp> = emptyList(),
    openGuiDesktopNonce: Int = 0,
    onLaunchUbuntuApp: (InstalledUbuntuApp) -> BridgeResult = { BridgeResult.Error("Belum terhubung") },
    onUpdateOs: () -> Unit = {},
    onSwitchToMobile: () -> Unit,
    onRunInTerminal: (String) -> Unit,
    onPowerOff: () -> Unit = {},
    appContent: @Composable (OsAppId) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    var windows by remember { mutableStateOf<List<OsWindowState>>(emptyList()) }
    var nextZOrder by remember { mutableIntStateOf(1) }
    var startMenuOpen by remember { mutableStateOf(false) }

    var termuxStatus by remember { mutableStateOf(TermuxBridge.getStatus(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                termuxStatus = TermuxBridge.getStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var currentTimeMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var batteryPct by remember { mutableIntStateOf(readBatteryPercent(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTimeMs = System.currentTimeMillis()
            batteryPct = readBatteryPercent(context)
            delay(15_000L)
        }
    }
    val clockTime = remember(currentTimeMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(currentTimeMs))
    }
    val clockDate = remember(currentTimeMs) {
        SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(currentTimeMs))
    }

    val openOrFocusApp: (OsAppId) -> Unit = { appId ->
        val existing = windows.firstOrNull { it.appId == appId }
        val newZ = nextZOrder
        nextZOrder += 1
        windows = if (existing != null) {
            windows.map {
                if (it.appId == appId) it.copy(isMinimized = false, zOrder = newZ) else it
            }
        } else {
            val cascadeIndex = windows.size % 4
            val offsetPx = with(density) { (cascadeIndex * 16).dp.toPx() }
            windows + OsWindowState(
                appId = appId,
                isMinimized = false,
                isMaximized = false,
                zOrder = newZ,
                offsetX = offsetPx,
                offsetY = offsetPx
            )
        }
    }

    val focusWindow: (OsAppId) -> Unit = { appId ->
        val newZ = nextZOrder
        nextZOrder += 1
        windows = windows.map {
            if (it.appId == appId) it.copy(zOrder = newZ, isMinimized = false) else it
        }
    }

    val toggleTaskbarApp: (OsAppId) -> Unit = { appId ->
        val topVisible = windows.filterNot { it.isMinimized }.maxByOrNull { it.zOrder }
        val existing = windows.firstOrNull { it.appId == appId }
        when {
            existing == null -> openOrFocusApp(appId)
            existing.isMinimized -> focusWindow(appId)
            topVisible?.appId == appId -> {
                windows = windows.map {
                    if (it.appId == appId) it.copy(isMinimized = true) else it
                }
            }
            else -> focusWindow(appId)
        }
        startMenuOpen = false
    }

    LaunchedEffect(openGuiDesktopNonce) {
        if (openGuiDesktopNonce > 0) {
            openOrFocusApp(OsAppId.GUI_DESKTOP)
            startMenuOpen = false
        }
    }

    val launchUbuntuPkg: (InstalledUbuntuApp) -> Unit = { pkg ->
        when (val res = onLaunchUbuntuApp(pkg)) {
            is BridgeResult.Success -> Toast.makeText(
                context,
                if (pkg.isGui) "Membuka ${pkg.name} di Layar GUI…" else "Membuka ${pkg.name} di Termux…",
                Toast.LENGTH_SHORT
            ).show()
            is BridgeResult.NeedsSetup -> Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
            is BridgeResult.Error -> Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
        }
    }

    val topVisibleAppId = remember(windows) {
        windows.filterNot { it.isMinimized }.maxByOrNull { it.zOrder }?.appId
    }

    BackHandler(enabled = startMenuOpen || topVisibleAppId != null) {
        if (startMenuOpen) {
            startMenuOpen = false
        } else if (topVisibleAppId != null) {
            windows = windows.map {
                if (it.appId == topVisibleAppId) it.copy(isMinimized = true) else it
            }
        }
    }

    val runUbuntuCommand: (String) -> Unit = { cmd ->
        openOrFocusApp(OsAppId.TERMINAL)
        onRunInTerminal(cmd)
    }

    Box(modifier = modifier.fillMaxSize().background(UbuntuBrandColors.AubergineDeep)) {
        // Wallpaper with gentle dark vignette for crisp icon contrast
        Image(
            painter = painterResource(id = R.drawable.win_ubuntu_wallpaper_1797613303201),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x28000000), Color(0x14000000), Color(0x45000000))
                    )
                )
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Desktop workspace area
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                val desktopWidthDp = maxWidth
                val desktopHeightDp = maxHeight
                val maxDragXPx = with(density) { (desktopWidthDp - 120.dp).coerceAtLeast(40.dp).toPx() }
                val maxDragYPx = with(density) { (desktopHeightDp - 72.dp).coerceAtLeast(40.dp).toPx() }

                // Left column: core OS shortcuts (including Layar GUI Ubuntu!)
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 10.dp, top = 10.dp, bottom = 10.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OsAppId.entries.filter { it.showOnDesktop }.forEach { app ->
                        DesktopShortcutIcon(
                            label = app.shortLabel,
                            icon = app.icon,
                            tint = app.tint,
                            tag = "desktop_icon_${app.name.lowercase()}",
                            onClick = {
                                startMenuOpen = false
                                openOrFocusApp(app)
                            }
                        )
                    }
                }

                // Right column: installed real Ubuntu packages
                if (installedUbuntuApps.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 10.dp, top = 10.dp, bottom = 10.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        installedUbuntuApps.forEach { pkg ->
                            DesktopShortcutIcon(
                                label = pkg.name,
                                icon = CuratedUbuntuApps.iconFor(pkg),
                                tint = CuratedUbuntuApps.tintFor(pkg),
                                tag = "desktop_ubuntu_app_${pkg.id}",
                                onClick = {
                                    startMenuOpen = false
                                    launchUbuntuPkg(pkg)
                                }
                            )
                        }
                    }
                }

                // Floating / Maximized Windows sorted by zOrder
                val visibleWindows = remember(windows) {
                    windows.filterNot { it.isMinimized }.sortedBy { it.zOrder }
                }
                val defaultWinWidth = min(desktopWidthDp * 0.88f, 780.dp).coerceAtLeast(260.dp)
                val defaultWinHeight = min(desktopHeightDp * 0.88f, 440.dp).coerceAtLeast(210.dp)
                val baseXPx = with(density) { ((desktopWidthDp - defaultWinWidth) / 2f).coerceAtLeast(0.dp).toPx() }
                val baseYPx = with(density) { ((desktopHeightDp - defaultWinHeight) / 2f).coerceAtLeast(0.dp).toPx() }

                visibleWindows.forEach { win ->
                    key(win.appId) {
                        val isFocused = win.appId == topVisibleAppId
                        val frameModifier = if (win.isMaximized) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier
                                .offset {
                                    val x = (baseXPx + win.offsetX).coerceIn(-maxDragXPx * 0.5f, maxDragXPx)
                                    val y = (baseYPx + win.offsetY).coerceIn(-baseYPx, maxDragYPx)
                                    IntOffset(x.roundToInt(), y.roundToInt())
                                }
                                .size(width = defaultWinWidth, height = defaultWinHeight)
                        }

                        OsWindowFrame(
                            window = win,
                            isFocused = isFocused,
                            onFocus = {
                                startMenuOpen = false
                                focusWindow(win.appId)
                            },
                            onDrag = { dx, dy ->
                                windows = windows.map {
                                    if (it.appId == win.appId) {
                                        val nextX = (it.offsetX + dx).coerceIn(-maxDragXPx, maxDragXPx)
                                        val nextY = (it.offsetY + dy).coerceIn(-baseYPx, maxDragYPx)
                                        it.copy(offsetX = nextX, offsetY = nextY)
                                    } else {
                                        it
                                    }
                                }
                            },
                            onMinimize = {
                                windows = windows.map {
                                    if (it.appId == win.appId) it.copy(isMinimized = true) else it
                                }
                            },
                            onToggleMaximize = {
                                windows = windows.map {
                                    if (it.appId == win.appId) it.copy(isMaximized = !it.isMaximized) else it
                                }
                            },
                            onClose = {
                                windows = windows.filterNot { it.appId == win.appId }
                            },
                            modifier = frameModifier
                        ) {
                            appContent(win.appId)
                        }
                    }
                }

                // Scrim behind Start Menu
                if (startMenuOpen) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { startMenuOpen = false }
                            )
                    )
                }

                // Classic Windows 11 Start Menu rising from bottom center
                androidx.compose.animation.AnimatedVisibility(
                    visible = startMenuOpen,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 8 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 8 }),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    StartMenuOverlay(
                        activeDistro = activeDistro,
                        isTermuxInstalled = termuxStatus.isInstalled,
                        openWindowCount = windows.size,
                        installedUbuntuApps = installedUbuntuApps,
                        onOpenApp = openOrFocusApp,
                        onLaunchUbuntuApp = launchUbuntuPkg,
                        onRunUbuntuCommand = runUbuntuCommand,
                        onUpdateOs = onUpdateOs,
                        onCloseAllWindows = { windows = emptyList() },
                        onSwitchToMobile = onSwitchToMobile,
                        onOpenTermux = {
                            val res = TermuxBridge.openTermuxApp(context)
                            if (res is BridgeResult.Error) {
                                Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                            }
                        },
                        onPowerOff = onPowerOff,
                        onDismiss = { startMenuOpen = false }
                    )
                }
            }

            // Classic Windows 11 Bottom Centered Taskbar
            HorizontalDivider(thickness = 1.dp, color = UbuntuBrandColors.Hairline)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(UbuntuBrandColors.TaskbarGlass)
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp)
            ) {
                // Left compact Ubuntu engine indicator
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            startMenuOpen = false
                            openOrFocusApp(OsAppId.CONNECTION)
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("taskbar_termux_status"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (termuxStatus.isInstalled) Color(0xFF6CCB5F) else Color(0xFFFCE100))
                    )
                    Text(
                        text = activeDistro.replaceFirstChar { it.uppercase() },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFE0E0E0),
                        maxLines = 1
                    )
                }

                // Centered Windows 11 Start button + Pinned apps + Installed Ubuntu apps
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 84.dp)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // 4-Square Windows 11 Start Logo
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (startMenuOpen) Color(0x28FFFFFF) else Color.Transparent)
                            .clickable { startMenuOpen = !startMenuOpen }
                            .testTag("taskbar_start_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        WindowsStartLogo()
                    }

                    OsAppId.entries.filter { it.pinnedOnTaskbar }.forEach { app ->
                        val winState = windows.firstOrNull { it.appId == app }
                        val isOpen = winState != null
                        val isActive = isOpen && !winState.isMinimized && topVisibleAppId == app
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isActive) Color(0x22FFFFFF) else Color.Transparent)
                                .clickable { toggleTaskbarApp(app) }
                                .testTag("taskbar_app_${app.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = app.icon,
                                contentDescription = app.title,
                                tint = app.tint,
                                modifier = Modifier.size(21.dp)
                            )
                            if (isOpen) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 5.dp)
                                        .width(if (isActive) 16.dp else 6.dp)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (isActive) UbuntuBrandColors.WinBlue else Color(0xFF9C9C9C))
                                )
                            }
                        }
                    }

                    if (installedUbuntuApps.isNotEmpty()) {
                        VerticalDivider(
                            color = UbuntuBrandColors.Hairline,
                            modifier = Modifier.height(22.dp).padding(horizontal = 2.dp)
                        )
                        installedUbuntuApps.take(5).forEach { pkg ->
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        startMenuOpen = false
                                        launchUbuntuPkg(pkg)
                                    }
                                    .testTag("taskbar_ubuntu_app_${pkg.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CuratedUbuntuApps.iconFor(pkg),
                                    contentDescription = pkg.name,
                                    tint = CuratedUbuntuApps.tintFor(pkg),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                // Right Windows 11 system tray
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onSwitchToMobile() }
                            .testTag("taskbar_mode_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Smartphone,
                            contentDescription = "Beralih ke Mode Mobile",
                            tint = Color(0xFFE0E0E0),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Wifi,
                        contentDescription = "Jaringan",
                        tint = Color(0xFFE0E0E0),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.BatteryFull,
                        contentDescription = "Baterai $batteryPct%",
                        tint = Color(0xFFE0E0E0),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.padding(end = 2.dp)
                    ) {
                        Text(
                            text = clockTime,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFF3F3F3),
                            lineHeight = 12.sp
                        )
                        Text(
                            text = clockDate,
                            fontSize = 9.sp,
                            color = Color(0xFFB5B5B5),
                            lineHeight = 11.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onPowerOff() }
                            .testTag("taskbar_power_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = "Kembali ke layar power",
                            tint = Color(0xFFE0E0E0),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WindowsStartLogo() {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(Modifier.size(8.dp).background(Color(0xFF60CDFF), RoundedCornerShape(1.dp)))
            Box(Modifier.size(8.dp).background(Color(0xFF42B8F5), RoundedCornerShape(1.dp)))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(Modifier.size(8.dp).background(Color(0xFF289CE8), RoundedCornerShape(1.dp)))
            Box(Modifier.size(8.dp).background(Color(0xFF0078D4), RoundedCornerShape(1.dp)))
        }
    }
}

@Composable
private fun DesktopShortcutIcon(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(68.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x66161616)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            style = TextStyle(
                shadow = Shadow(
                    color = UbuntuBrandColors.DesktopShadow,
                    offset = Offset(0f, 1.5f),
                    blurRadius = 4f
                )
            )
        )
    }
}

private fun readBatteryPercent(context: android.content.Context): Int {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    return if (level >= 0 && scale > 0) (level * 100f / scale).roundToInt() else 100
}

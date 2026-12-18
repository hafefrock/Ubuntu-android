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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
    onSwitchToMobile: () -> Unit,
    onRunInTerminal: (String) -> Unit,
    onPowerOff: () -> Unit = {},
    appContent: @Composable (OsAppId) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    var windows by remember { mutableStateOf<List<OsWindowState>>(emptyList()) }
    var nextZOrder by remember { mutableIntStateOf(1) }
    var startMenuOpen by remember { mutableStateOf(false) }

    val termuxStatus = remember { TermuxBridge.getStatus(context) }

    // Live clock, date, and real Android battery level
    var currentTimeMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var batteryPct by remember { mutableIntStateOf(readBatteryPercent(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTimeMs = System.currentTimeMillis()
            batteryPct = readBatteryPercent(context)
            delay(15_000L)
        }
    }
    val timeText = remember(currentTimeMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(currentTimeMs))
    }
    val dateText = remember(currentTimeMs) {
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
        // Windows 11 Dark Bloom × Ubuntu wallpaper
        Image(
            painter = painterResource(id = R.drawable.win_ubuntu_wallpaper_1797613303201),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Desktop Workspace Area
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

                // Classic compact left desktop shortcuts
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 8.dp, top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    OsAppId.entries.filter { it.showOnDesktop }.forEach { app ->
                        DesktopShortcutIcon(
                            app = app,
                            onClick = {
                                startMenuOpen = false
                                openOrFocusApp(app)
                            }
                        )
                    }
                }

                // Floating / Maximized Windows sorted by zOrder
                val visibleWindows = remember(windows) {
                    windows.filterNot { it.isMinimized }.sortedBy { it.zOrder }
                }
                val defaultWinWidth = min(desktopWidthDp * 0.86f, 760.dp).coerceAtLeast(280.dp)
                val defaultWinHeight = min(desktopHeightDp * 0.88f, 440.dp).coerceAtLeast(220.dp)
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

                // Windows 11-style Centered Start Menu above taskbar
                androidx.compose.animation.AnimatedVisibility(
                    visible = startMenuOpen,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 6 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 6 }),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    StartMenuOverlay(
                        activeDistro = activeDistro,
                        isTermuxInstalled = termuxStatus.isInstalled,
                        openWindowCount = windows.size,
                        onOpenApp = openOrFocusApp,
                        onRunUbuntuCommand = runUbuntuCommand,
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

            // Windows 11 Centered Taskbar (Acrylic dark charcoal)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(UbuntuBrandColors.TaskbarGlass)
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(color = UbuntuBrandColors.Hairline)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 6.dp)
                ) {
                    // Left compact badge ("Ubuntu")
                    Text(
                        text = "Ubuntu",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFB5B5B5),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 6.dp)
                    )

                    // Center: Windows 11 4-square Start emblem + pinned/open app icons
                    Row(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Windows 11-inspired crisp 4-tile Start Button
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (startMenuOpen) UbuntuBrandColors.SelectedFill
                                    else Color.Transparent
                                )
                                .clickable { startMenuOpen = !startMenuOpen }
                                .testTag("taskbar_start_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Box(Modifier.size(8.dp).background(UbuntuBrandColors.Orange, RoundedCornerShape(1.dp)))
                                    Box(Modifier.size(8.dp).background(UbuntuBrandColors.WinBlue, RoundedCornerShape(1.dp)))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Box(Modifier.size(8.dp).background(UbuntuBrandColors.WinBlue.copy(alpha = 0.85f), RoundedCornerShape(1.dp)))
                                    Box(Modifier.size(8.dp).background(UbuntuBrandColors.Orange.copy(alpha = 0.85f), RoundedCornerShape(1.dp)))
                                }
                            }
                        }

                        OsAppId.entries.filter { it.pinnedOnTaskbar }.forEach { app ->
                            val winState = windows.firstOrNull { it.appId == app }
                            val isOpen = winState != null
                            val isFocused = topVisibleAppId == app
                            val isMinimized = winState?.isMinimized == true

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        when {
                                            isFocused -> UbuntuBrandColors.SelectedFill
                                            isOpen -> UbuntuBrandColors.HoverFill
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable { toggleTaskbarApp(app) }
                                    .testTag("taskbar_app_${app.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = app.icon,
                                    contentDescription = app.title,
                                    tint = if (isMinimized) app.tint.copy(alpha = 0.6f) else app.tint,
                                    modifier = Modifier.size(20.dp)
                                )
                                if (isOpen) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 4.dp)
                                            .width(if (isFocused) 16.dp else 6.dp)
                                            .height(2.5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isFocused) UbuntuBrandColors.Orange
                                                else Color(0x99FFFFFF)
                                            )
                                    )
                                }
                            }
                        }
                    }

                    // Right System Tray: HP toggle, Termux/Net, real Battery %, 2-line Clock/Date
                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onSwitchToMobile() }
                                .padding(horizontal = 8.dp)
                                .testTag("taskbar_mode_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Smartphone,
                                contentDescription = "Beralih ke Mode Mobile",
                                tint = Color(0xFFDCDCDC),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { openOrFocusApp(OsAppId.CONNECTION) }
                                .padding(horizontal = 6.dp)
                                .testTag("taskbar_termux_status"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (termuxStatus.isInstalled) Color(0xFF6CCB5F)
                                        else Color(0xFFFCE100)
                                    )
                            )
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = "Koneksi Termux",
                                tint = Color(0xFFDCDCDC),
                                modifier = Modifier.size(14.dp)
                            )
                            Icon(
                                imageVector = Icons.Rounded.BatteryFull,
                                contentDescription = "Baterai $batteryPct%",
                                tint = Color(0xFFDCDCDC),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$batteryPct%",
                                fontSize = 10.sp,
                                color = Color(0xFFDCDCDC)
                            )
                            Spacer(Modifier.width(4.dp))
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = timeText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFF3F3F3),
                                    lineHeight = 12.sp
                                )
                                Text(
                                    text = dateText,
                                    fontSize = 9.sp,
                                    color = Color(0xFFB5B5B5),
                                    lineHeight = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopShortcutIcon(
    app: OsAppId,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(66.dp)
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 3.dp)
            .testTag("desktop_icon_${app.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = app.icon,
            contentDescription = app.title,
            tint = app.tint,
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = app.shortLabel,
            fontSize = 10.sp,
            fontWeight = FontWeight.Normal,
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

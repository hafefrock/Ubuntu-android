package com.example.ui.os

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.terminal.BridgeResult
import com.example.terminal.TermuxBridge
import com.example.ui.theme.LocalTerminalScheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MobileUbuntuShell(
    activeDistro: String,
    installedUbuntuApps: List<InstalledUbuntuApp> = emptyList(),
    openGuiDesktopNonce: Int = 0,
    onLaunchUbuntuApp: (InstalledUbuntuApp) -> BridgeResult = { BridgeResult.Error("Belum terhubung") },
    onSwitchToDesktop: () -> Unit,
    onRunInTerminal: (String) -> Unit,
    appContent: @Composable (OsAppId) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = LocalTerminalScheme.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var activeApp by remember { mutableStateOf<OsAppId?>(null) }
    var quickCmd by remember { mutableStateOf("") }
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
    LaunchedEffect(Unit) {
        while (true) {
            currentTimeMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val timeText = remember(currentTimeMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(currentTimeMs))
    }
    val dateText = remember(currentTimeMs) {
        SimpleDateFormat("EEEE, d MMM", Locale.forLanguageTag("id-ID")).format(Date(currentTimeMs))
    }

    LaunchedEffect(openGuiDesktopNonce) {
        if (openGuiDesktopNonce > 0) {
            activeApp = OsAppId.GUI_DESKTOP
        }
    }

    BackHandler(enabled = activeApp != null) {
        activeApp = null
    }

    val submitQuickCmd: () -> Unit = {
        val cmd = quickCmd.trim()
        if (cmd.isNotEmpty()) {
            activeApp = OsAppId.TERMINAL
            onRunInTerminal(cmd)
            quickCmd = ""
        }
    }

    Box(modifier = modifier.fillMaxSize().background(UbuntuBrandColors.AubergineDeep)) {
        if (activeApp == null) {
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
                            listOf(
                                Color.Black.copy(alpha = 0.35f),
                                Color.Black.copy(alpha = 0.15f),
                                Color.Black.copy(alpha = 0.55f)
                            )
                        )
                    )
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Slim top bar: Ubuntu + active screen title + Termux dot + Mode Desktop pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (activeApp == null) Color.Black.copy(alpha = 0.28f)
                        else scheme.surface
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeApp != null) {
                    IconButton(
                        onClick = { activeApp = null },
                        modifier = Modifier.testTag("mobile_back_home_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali ke Beranda",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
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
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ubuntu",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = activeApp?.title ?: "Beranda",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Termux status dot
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { activeApp = OsAppId.CONNECTION }
                        .testTag("mobile_termux_status"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (termuxStatus.isInstalled) scheme.success else scheme.warning)
                    )
                }

                // 1-tap switch to Mode Desktop
                Surface(
                    shape = RoundedCornerShape(50),
                    color = UbuntuBrandColors.Orange.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, UbuntuBrandColors.Orange.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onSwitchToDesktop)
                        .testTag("mobile_switch_desktop_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DesktopWindows,
                            contentDescription = "Beralih ke Mode Desktop",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Desktop",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }

            if (activeApp != null) {
                HorizontalDivider(color = scheme.border.copy(alpha = 0.65f))
            }

            // Main content: Home launcher or full-screen active app (no bottom bar)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                val app = activeApp
                if (app != null) {
                    appContent(app)
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Clock & Date hero
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = timeText,
                                fontSize = 54.sp,
                                fontWeight = FontWeight.Light,
                                color = Color.White,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    shadow = Shadow(
                                        color = UbuntuBrandColors.DesktopShadow,
                                        offset = Offset(0f, 3f),
                                        blurRadius = 10f
                                    )
                                )
                            )
                            Text(
                                text = dateText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                            ) {
                                Text(
                                    text = "${activeDistro.replaceFirstChar { it.uppercase() }} • ${if (termuxStatus.isInstalled) "Termux Terhubung" else "Termux Belum Ada"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        // 3x2 thumb-friendly app grid
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            val rows = OsAppId.entries.chunked(3)
                            rows.forEach { rowApps ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowApps.forEach { item ->
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable { activeApp = item }
                                                .padding(vertical = 10.dp)
                                                .testTag("mobile_app_${item.name.lowercase()}"),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(Color.Black.copy(alpha = 0.42f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = item.icon,
                                                    contentDescription = item.title,
                                                    tint = item.tint,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = item.shortLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                    repeat(3 - rowApps.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        // Installed Ubuntu APT apps row on Mobile Home
                        if (installedUbuntuApps.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Terpasang di ${activeDistro.replaceFirstChar { it.uppercase() }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    installedUbuntuApps.forEach { pkg ->
                                        Column(
                                            modifier = Modifier
                                                .width(68.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    val res = onLaunchUbuntuApp(pkg)
                                                    if (res is BridgeResult.NeedsSetup || res is BridgeResult.Error) {
                                                        val msg = when (res) {
                                                            is BridgeResult.NeedsSetup -> res.message
                                                            is BridgeResult.Error -> res.message
                                                            else -> ""
                                                        }
                                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                                .padding(vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color.Black.copy(alpha = 0.45f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = CuratedUbuntuApps.iconFor(pkg),
                                                    contentDescription = pkg.name,
                                                    tint = CuratedUbuntuApps.tintFor(pkg),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = pkg.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Quick Ubuntu command bar
                        OutlinedTextField(
                            value = quickCmd,
                            onValueChange = { quickCmd = it },
                            placeholder = {
                                Text(
                                    text = "Kirim perintah cepat ke Ubuntu…",
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Terminal,
                                    contentDescription = null,
                                    tint = UbuntuBrandColors.Orange,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                if (quickCmd.isNotBlank()) {
                                    IconButton(
                                        onClick = submitQuickCmd,
                                        modifier = Modifier.testTag("mobile_quick_send_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Jalankan perintah",
                                            tint = UbuntuBrandColors.Orange,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { submitQuickCmd() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = UbuntuBrandColors.Orange,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                                focusedContainerColor = Color.Black.copy(alpha = 0.50f),
                                unfocusedContainerColor = Color.Black.copy(alpha = 0.38f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = UbuntuBrandColors.Orange
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mobile_quick_cmd_input")
                        )
                    }
                }
            }

        }
    }
}

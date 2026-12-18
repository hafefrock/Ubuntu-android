package com.example.ui.os

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.terminal.BridgeResult
import com.example.terminal.TermuxBridge
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun UbuntuPowerScreen(
    activeDistro: String,
    ubuntuInstalled: Boolean,
    onPowerOn: () -> Unit,
    onMarkInstalled: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val pkgName = context.packageName
    val distroLabel = activeDistro.replaceFirstChar { it.uppercase() }

    // Re-check Termux installation status every time user returns to this app
    var termuxStatus by remember { mutableStateOf(TermuxBridge.getStatus(context)) }
    var setupNotice by remember { mutableStateOf<String?>(null) }
    var pendingClipboardCmd by remember { mutableStateOf<String?>(null) }
    var isBooting by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                termuxStatus = TermuxBridge.getStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Complete one-shot setup command: enables external apps, installs proot-distro + Ubuntu,
    // adds `desktop` alias, and immediately launches back into this app when finished!
    val fullInstallCmd = remember(activeDistro, pkgName) {
        "mkdir -p ~/.termux && " +
            "(grep -q 'allow-external-apps' ~/.termux/termux.properties 2>/dev/null || echo 'allow-external-apps = true' >> ~/.termux/termux.properties) && " +
            "termux-reload-settings && " +
            "pkg update -y && pkg install -y proot-distro && " +
            "proot-distro install $activeDistro ; " +
            "(grep -q 'alias ubuntu-ui=' ~/.bashrc 2>/dev/null || echo 'alias ubuntu-ui=\"am start -n $pkgName/com.example.MainActivity --es mode desktop --ez booted true\"' >> ~/.bashrc) && " +
            "am start -n $pkgName/com.example.MainActivity --es mode desktop --ez booted true"
    }

    val startBootCmd = remember(activeDistro, pkgName) {
        "proot-distro login $activeDistro -- bash -lc 'echo Ubuntu siap' ; " +
            "am start -n $pkgName/com.example.MainActivity --es mode desktop --ez booted true"
    }

    var pendingAction by remember { mutableStateOf<String?>(null) }

    val executeInstall: () -> Unit = {
        isBooting = true
        when (val res = TermuxBridge.sendCommand(context, fullInstallCmd, background = false)) {
            is BridgeResult.Success -> {
                Toast.makeText(
                    context,
                    "Memasang $distroLabel di Termux. Desktop akan terbuka otomatis saat selesai.",
                    Toast.LENGTH_LONG
                ).show()
            }
            is BridgeResult.NeedsSetup -> {
                isBooting = false
                setupNotice = if (res.needsPermission) {
                    "Izin RUN_COMMAND ditolak. Aktifkan di Pengaturan Aplikasi → Izin, atau salin perintah di bawah ke Termux."
                } else {
                    "Perintah pemasangan sudah disalin. Buka Termux lalu tempel & tekan Enter — desktop akan otomatis terbuka saat selesai."
                }
                pendingClipboardCmd = fullInstallCmd
            }
            is BridgeResult.Error -> {
                isBooting = false
                setupNotice = res.message
                pendingClipboardCmd = fullInstallCmd
            }
        }
    }

    val executeBoot: () -> Unit = {
        isBooting = true
        when (val res = TermuxBridge.sendCommand(context, startBootCmd, background = true)) {
            is BridgeResult.Success -> onPowerOn()
            is BridgeResult.NeedsSetup -> {
                isBooting = false
                // Still open desktop if Termux blocks background run, with clear tip
                if (res.needsPermission) {
                    setupNotice = "Izin RUN_COMMAND belum aktif. Aktifkan izin Termux atau tekan Masuk ke Desktop."
                    pendingClipboardCmd = fullInstallCmd
                } else {
                    onPowerOn()
                }
            }
            is BridgeResult.Error -> {
                isBooting = false
                onPowerOn()
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        termuxStatus = TermuxBridge.getStatus(context)
        val action = pendingAction
        pendingAction = null
        if (granted) {
            when (action) {
                "install" -> executeInstall()
                "boot" -> executeBoot()
            }
        } else {
            setupNotice = "Izin RUN_COMMAND belum diberikan. Aktifkan di Setelan HP → Aplikasi → TermKit → Izin, atau salin perintah sekali ini ke Termux."
            pendingClipboardCmd = fullInstallCmd
        }
    }

    val ringColor = when {
        !termuxStatus.isInstalled -> Color(0xFFFCE100)
        !termuxStatus.hasRunCommandPermission -> Color(0xFFFCE100)
        ubuntuInstalled -> Color(0xFF6CCB5F)
        else -> UbuntuBrandColors.Orange
    }

    val buttonLabel = when {
        !termuxStatus.isInstalled -> "Pasang Termux"
        !termuxStatus.hasRunCommandPermission -> "Izinkan & Hubungkan"
        ubuntuInstalled -> "Nyalakan $distroLabel"
        else -> "Pasang & Nyalakan $distroLabel"
    }

    val statusSubtitle = when {
        !termuxStatus.isInstalled -> "Termux belum terpasang di perangkat ini"
        !termuxStatus.hasRunCommandPermission -> "Termux terdeteksi • Ketuk untuk memberi izin kirim perintah otomatis"
        ubuntuInstalled -> "Termux terhubung • Siap masuk desktop"
        else -> "Termux terhubung • Ketuk untuk memasang proot-distro & $distroLabel"
    }

    val pulseTransition = rememberInfiniteTransition(label = "power_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val handlePowerTap: () -> Unit = {
        setupNotice = null
        pendingClipboardCmd = null
        termuxStatus = TermuxBridge.getStatus(context)

        when {
            !termuxStatus.isInstalled -> {
                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://github.com/termux/termux-app/releases/latest")
                )
                context.startActivity(intent)
            }
            !termuxStatus.hasRunCommandPermission -> {
                pendingAction = if (ubuntuInstalled) "boot" else "install"
                permissionLauncher.launch(TermuxBridge.PERMISSION_RUN_COMMAND)
            }
            !ubuntuInstalled -> executeInstall()
            else -> executeBoot()
        }
    }

    Box(modifier = modifier.fillMaxSize().background(UbuntuBrandColors.AubergineDeep)) {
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
                    Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.25f),
                            Color.Black.copy(alpha = 0.72f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top subtle brand
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(ringColor)
                )
                Text(
                    text = "Ubuntu",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF3F3F3),
                    letterSpacing = 0.5.sp
                )
            }

            // Center glowing PC Power Button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    // Ambient breathing ring
                    Box(
                        modifier = Modifier
                            .size(134.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(ringColor.copy(alpha = 0.14f))
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color(0xE01A1A1A),
                        border = BorderStroke(2.dp, ringColor),
                        modifier = Modifier
                            .size(112.dp)
                            .clip(CircleShape)
                            .clickable(onClick = handlePowerTap)
                            .testTag("ubuntu_power_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = buttonLabel,
                                tint = ringColor,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isBooting && !ubuntuInstalled) "Menghubungkan ke Termux…" else buttonLabel,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = statusSubtitle,
                        fontSize = 12.sp,
                        color = Color(0xFFB5B5B5),
                        textAlign = TextAlign.Center
                    )
                }

                // Inline helper shown only if Termux permission/manual paste is needed
                AnimatedVisibility(visible = setupNotice != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = UbuntuBrandColors.AubergineGlass,
                        border = BorderStroke(1.dp, UbuntuBrandColors.WindowBorderInactive),
                        modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = setupNotice.orEmpty(),
                                fontSize = 11.sp,
                                color = Color(0xFFE0E0E0),
                                lineHeight = 16.sp
                            )
                            pendingClipboardCmd?.let { cmd ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            copyToClipboard(context, cmd)
                                            val open = TermuxBridge.openTermuxApp(context)
                                            if (open is BridgeResult.Error) {
                                                Toast.makeText(context, open.message, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = UbuntuBrandColors.Orange,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Salin & Buka Termux", fontSize = 11.sp)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            copyToClipboard(context, cmd)
                                            Toast.makeText(context, "Perintah disalin", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(4.dp),
                                        border = BorderStroke(1.dp, UbuntuBrandColors.Hairline),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = Color(0xFFDCDCDC), modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                            Text(
                                text = "Otomatis terbuka kembali setelah selesai",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = Color(0xFF9C9C9C)
                            )
                        }
                    }
                }
            }

            // Subtle skip action to enter the desktop directly (useful in preview or offline)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onPowerOn,
                    modifier = Modifier.testTag("power_skip_to_desktop_btn")
                ) {
                    Text(
                        text = "Masuk ke Desktop",
                        fontSize = 12.sp,
                        color = Color(0xFFB5B5B5)
                    )
                }
                if (termuxStatus.isInstalled && !ubuntuInstalled) {
                    Text(text = "•", color = Color(0xFF555555))
                    TextButton(
                        onClick = {
                            onMarkInstalled()
                            onPowerOn()
                        }
                    ) {
                        Text(
                            text = "Sudah Terpasang",
                            fontSize = 12.sp,
                            color = UbuntuBrandColors.WinBlue
                        )
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Ubuntu Setup", text))
}

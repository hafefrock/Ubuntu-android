package com.ubuntu.android.ui.os

import android.widget.Toast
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.ubuntu.android.R
import com.ubuntu.android.terminal.BridgeResult

/**
 * Note (2026-12-27): this screen used to boot into Ubuntu by asking the separate Termux
 * app to run `proot-distro login`, gated behind Termux's own install/permission status.
 * That entire flow is gone now that Ubuntu runs directly inside this app's own process via
 * [com.ubuntu.android.terminal.ProotRuntime]: [onStartInstall] (wired to
 * TermKitViewModel.startUbuntuInstallTask) does the real install work, and once
 * [ubuntuInstalled] is true there is nothing left to "boot" — proot runs commands on demand,
 * so pressing power just opens the desktop.
 */
@Composable
fun UbuntuPowerScreen(
    activeDistro: String,
    ubuntuInstalled: Boolean,
    onPowerOn: () -> Unit,
    onMarkInstalled: () -> Unit,
    onStartInstall: (String) -> BridgeResult,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val distroLabel = activeDistro.replaceFirstChar { it.uppercase() }
    var isInstalling by remember { mutableStateOf(false) }

    val handlePowerTap: () -> Unit = {
        if (ubuntuInstalled) {
            onPowerOn()
        } else if (!isInstalling) {
            isInstalling = true
            when (val res = onStartInstall(activeDistro)) {
                is BridgeResult.Success -> {
                    Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                }
                is BridgeResult.Error -> {
                    isInstalling = false
                    Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                }
                is BridgeResult.NeedsSetup -> {
                    isInstalling = false
                    Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val ringColor = if (ubuntuInstalled) Color(0xFF6CCB5F) else UbuntuBrandColors.Orange
    val buttonLabel = when {
        ubuntuInstalled -> "Nyalakan $distroLabel"
        isInstalling -> "Memasang $distroLabel…"
        else -> "Pasang & Nyalakan $distroLabel"
    }
    val statusSubtitle = when {
        ubuntuInstalled -> "Terpasang mandiri di aplikasi • Siap masuk desktop"
        isInstalling -> "Mengunduh & mengekstrak rootfs, lihat progres di atas layar"
        else -> "Ketuk untuk mengunduh & memasang $distroLabel langsung di dalam aplikasi"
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

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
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
                        text = buttonLabel,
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
            }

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
                if (!ubuntuInstalled) {
                    Text(text = "•", color = Color(0xFF555555))
                    TextButton(
                        onClick = {
                            onMarkInstalled()
                            onPowerOn()
                        },
                        modifier = Modifier.testTag("power_already_installed_btn")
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

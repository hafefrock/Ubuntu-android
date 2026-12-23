package com.ubuntu.android.ui.os

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ubuntu.android.R
import com.ubuntu.android.terminal.TermuxBridge

private data class PermissionChecklistState(
    val termuxInstalled: Boolean,
    val runCommandGranted: Boolean,
    val notificationsGranted: Boolean,
    val batteryUnrestricted: Boolean
)

@Composable
fun PermissionCenterScreen(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var state by remember { mutableStateOf(readPermissionState(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                state = readPermissionState(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val singlePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        state = readPermissionState(context)
    }

    val multiPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        state = readPermissionState(context)
    }

    val grantableMissing = remember(state) {
        buildList {
            if (state.termuxInstalled && !state.runCommandGranted) {
                add(TermuxBridge.PERMISSION_RUN_COMMAND)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !state.notificationsGranted) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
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
                            Color.Black.copy(alpha = 0.35f),
                            Color.Black.copy(alpha = 0.78f)
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = UbuntuBrandColors.AubergineGlass,
                border = BorderStroke(1.dp, UbuntuBrandColors.WindowBorderInactive),
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .testTag("permission_center_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(UbuntuBrandColors.Orange.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = UbuntuBrandColors.Orange,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pusat Izin Awal",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFF3F3F3)
                            )
                            Text(
                                text = "Hanya tampil sekali saat pemasangan pertama",
                                fontSize = 11.sp,
                                color = Color(0xFFA8A8A8)
                            )
                        }
                    }

                    HorizontalDivider(color = UbuntuBrandColors.Hairline)

                    // 1. Termux RUN_COMMAND
                    PermissionRowItem(
                        icon = Icons.Rounded.Terminal,
                        title = "Perintah Termux (RUN_COMMAND)",
                        subtitle = when {
                            !state.termuxInstalled -> "Termux belum terpasang (bisa dipasang nanti)"
                            state.runCommandGranted -> "Aktif — perintah dapat dikirim otomatis"
                            else -> "Wajib agar tombol Power langsung terhubung ke Termux"
                        },
                        isGranted = state.runCommandGranted,
                        actionLabel = if (state.termuxInstalled) "Izinkan" else null,
                        tag = "perm_row_termux_btn",
                        onAction = {
                            singlePermLauncher.launch(TermuxBridge.PERMISSION_RUN_COMMAND)
                        }
                    )

                    // 2. Notifications (Android 13+)
                    PermissionRowItem(
                        icon = Icons.Rounded.Notifications,
                        title = "Notifikasi Status",
                        subtitle = if (state.notificationsGranted) {
                            "Aktif"
                        } else {
                            "Opsional untuk info proses latar belakang (Android 13+)"
                        },
                        isGranted = state.notificationsGranted,
                        actionLabel = if (!state.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) "Izinkan" else null,
                        tag = "perm_row_notif_btn",
                        onAction = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                singlePermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )

                    // 3. Battery optimization (zero-permission Settings shortcut)
                    PermissionRowItem(
                        icon = Icons.Rounded.BatteryChargingFull,
                        title = "Baterai Tidak Dibatasi (Ubuntu Mobile)",
                        subtitle = if (state.batteryUnrestricted) {
                            "Aktif — sistem tidak mudah menutup aplikasi"
                        } else {
                            "Pilih Tidak Dibatasi di setelan baterai Android"
                        },
                        isGranted = state.batteryUnrestricted,
                        actionLabel = if (!state.batteryUnrestricted) "Atur" else null,
                        tag = "perm_row_battery_btn",
                        onAction = { openBatterySettings(context) }
                    )

                    // 4. Termux App Info shortcut (only shown when Termux installed)
                    if (state.termuxInstalled) {
                        PermissionRowItem(
                            icon = Icons.Rounded.Tune,
                            title = "Setelan Aplikasi Termux",
                            subtitle = "Atur baterai Termux ke Tidak Dibatasi agar Ubuntu tidak mati",
                            isGranted = false,
                            neutralBadge = "Opsional",
                            actionLabel = "Buka",
                            tag = "perm_row_termux_info_btn",
                            onAction = { openAppDetails(context, TermuxBridge.TERMUX_PACKAGE) }
                        )
                    }

                    Spacer(Modifier.height(2.dp))

                    // Bottom primary & continue buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (grantableMissing.isNotEmpty()) {
                            Button(
                                onClick = {
                                    multiPermLauncher.launch(grantableMissing.toTypedArray())
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = UbuntuBrandColors.Orange,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("perm_grant_all_btn")
                            ) {
                                Text(
                                    text = "Izinkan Semua (${grantableMissing.size})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onComplete,
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, UbuntuBrandColors.Hairline),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("perm_continue_btn")
                            ) {
                                Text("Lanjut", fontSize = 12.sp, color = Color(0xFFE6E6E6))
                            }
                        } else {
                            Button(
                                onClick = onComplete,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = UbuntuBrandColors.Orange,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("perm_continue_btn")
                            ) {
                                Text(
                                    text = "Selesai & Lanjut",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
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
private fun PermissionRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isGranted: Boolean,
    actionLabel: String?,
    tag: String,
    neutralBadge: String? = null,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF161616))
            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isGranted) Color(0xFF6CCB5F) else UbuntuBrandColors.WinBlue,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFF3F3F3),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = Color(0xFF9C9C9C),
                lineHeight = 13.sp
            )
        }
        when {
            isGranted -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Aktif",
                        tint = Color(0xFF6CCB5F),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Aktif",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF6CCB5F)
                    )
                }
            }
            actionLabel != null -> {
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, UbuntuBrandColors.Hairline),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(tag)
                ) {
                    if (neutralBadge != null) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = Color(0xFFE6E6E6),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = actionLabel,
                        fontSize = 11.sp,
                        color = Color(0xFFF3F3F3)
                    )
                }
            }
        }
    }
}

private fun readPermissionState(context: Context): PermissionChecklistState {
    val termux = TermuxBridge.getStatus(context)
    val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val batteryOk = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false

    return PermissionChecklistState(
        termuxInstalled = termux.isInstalled,
        runCommandGranted = termux.hasRunCommandPermission,
        notificationsGranted = notifGranted,
        batteryUnrestricted = batteryOk
    )
}

private fun openBatterySettings(context: Context) {
    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        openAppDetails(context, context.packageName)
    }
}

private fun openAppDetails(context: Context, packageName: String) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null)
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

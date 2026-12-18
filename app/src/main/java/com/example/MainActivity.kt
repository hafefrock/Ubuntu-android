package com.example

import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.os.AndroidAppsContent
import com.example.ui.os.FileManagerContent
import com.example.ui.os.MobileUbuntuShell
import com.example.ui.os.OsAppId
import com.example.ui.os.PermissionCenterScreen
import com.example.ui.os.UbuntuBrandColors
import com.example.ui.os.UbuntuPowerScreen
import com.example.ui.os.WindowsDesktopShell
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TerminalScreen
import com.example.ui.screens.UbuntuScreen
import com.example.ui.screens.UbuntuSoftwareScreen
import com.example.ui.theme.LocalTerminalScheme
import com.example.ui.theme.TermKitTheme
import com.example.ui.viewmodel.TermKitViewModel

private data class LaunchRequest(
    val mode: String? = null,
    val distro: String? = null,
    val booted: Boolean = false
)

class MainActivity : ComponentActivity() {
    private var pendingLaunch by mutableStateOf<LaunchRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        captureLaunchIntent(intent)
        setContent {
            val viewModel: TermKitViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isPoweredOn by viewModel.isDesktopPoweredOn.collectAsStateWithLifecycle()
            val view = LocalView.current

            LaunchedEffect(pendingLaunch) {
                pendingLaunch?.let { req ->
                    if (req.mode == "desktop" || req.mode == "mobile") {
                        viewModel.setUiMode(req.mode)
                    }
                    if (!req.distro.isNullOrBlank()) {
                        viewModel.setActiveDistro(req.distro)
                    }
                    if (req.booted) {
                        viewModel.setUbuntuInstalled(true)
                        viewModel.setPermissionOnboardingDone(true)
                    }
                    // Launching from Termux shortcut jumps straight into the open desktop
                    viewModel.setDesktopPoweredOn(true)
                    pendingLaunch = null
                }
            }

            LaunchedEffect(settings.uiMode, isPoweredOn, view) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (isPoweredOn && settings.uiMode == "mobile") {
                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    controller.show(WindowInsetsCompat.Type.systemBars())
                } else {
                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                }
            }
            TermKitTheme(schemeId = settings.themeId) {
                UbuntuOsRootApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureLaunchIntent(intent)
    }

    private fun captureLaunchIntent(incoming: Intent?) {
        if (incoming == null) return
        val data = incoming.data
        val modeExtra = incoming.getStringExtra("mode")?.lowercase()
        val modeUri = data?.getQueryParameter("mode")?.lowercase()
            ?: when (data?.host?.lowercase()) {
                "desktop" -> "desktop"
                "mobile", "hp" -> "mobile"
                else -> null
            }
        val mode = modeExtra ?: modeUri ?: if (data?.scheme == "ubuntu-desktop") "desktop" else null
        val distro = incoming.getStringExtra("distro")?.lowercase()
            ?: data?.getQueryParameter("distro")?.lowercase()
        val booted = incoming.getBooleanExtra("booted", false) ||
            data?.getQueryParameter("booted") == "true"

        if (mode != null || !distro.isNullOrBlank() || booted) {
            pendingLaunch = LaunchRequest(mode = mode, distro = distro, booted = booted)
        }
    }
}

@Composable
private fun UbuntuOsRootApp(viewModel: TermKitViewModel) {
    val scheme = LocalTerminalScheme.current
    val context = LocalContext.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isSettingsLoaded by viewModel.isSettingsLoaded.collectAsStateWithLifecycle()
    val isPoweredOn by viewModel.isDesktopPoweredOn.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
    val commandInput by viewModel.commandInput.collectAsStateWithLifecycle()
    val ctrlActive by viewModel.ctrlActive.collectAsStateWithLifecycle()
    val altActive by viewModel.altActive.collectAsStateWithLifecycle()
    val snippets by viewModel.snippets.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val toastEvent by viewModel.toastEvent.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastEvent) {
        toastEvent?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val appContent: @Composable (OsAppId) -> Unit = { appId ->
        when (appId) {
            OsAppId.FILES -> FileManagerContent(
                rootDir = viewModel.shellEngine.homeDir
            )

            OsAppId.TERMINAL -> TerminalScreen(
                sessions = sessions,
                activeSessionId = activeSessionId,
                commandInput = commandInput,
                ctrlActive = ctrlActive,
                altActive = altActive,
                settings = settings,
                snippets = snippets,
                formatPromptPath = viewModel::formatPromptPath,
                onSelectSession = viewModel::selectSession,
                onNewSession = viewModel::createNewSession,
                onCloseSession = viewModel::closeSession,
                onRenameSession = viewModel::renameSession,
                onInputChange = viewModel::updateCommandInput,
                onSubmitCommand = viewModel::submitCommand,
                onStopProcess = viewModel::stopActiveSession,
                onClearTerminal = viewModel::clearActiveTerminal,
                onToggleCtrl = viewModel::toggleCtrl,
                onToggleAlt = viewModel::toggleAlt,
                onToggleUbuntuMode = viewModel::setSendTerminalToUbuntu,
                onNavigateHistory = viewModel::navigateHistory,
                onGetPlainOutput = viewModel::activeSessionPlainText,
                onShowMessage = { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            )

            OsAppId.SOFTWARE -> UbuntuSoftwareScreen(
                settings = settings
            )

            OsAppId.ANDROID_APPS -> AndroidAppsContent()

            OsAppId.CONNECTION -> UbuntuScreen(
                activeDistro = settings.activeDistro,
                onSelectDistro = viewModel::setActiveDistro,
                onOpenUpdatesTab = {
                    val intent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/termux/termux-app/releases/latest")
                    )
                    context.startActivity(intent)
                },
                onRunInTerminal = viewModel::submitCommand
            )

            OsAppId.SETTINGS -> SettingsScreen(
                settings = settings,
                snippets = snippets,
                history = history,
                workspacePath = viewModel.shellEngine.homeDir.absolutePath,
                onSelectTheme = viewModel::setTheme,
                onFontSizeChange = viewModel::setFontSize,
                onCursorStyleChange = viewModel::setCursorStyle,
                onShowExtraKeysChange = viewModel::setShowExtraKeys,
                onHapticChange = viewModel::setHapticFeedback,
                onArchChange = viewModel::setArchitecture,
                onMirrorChange = viewModel::setMirrorUrl,
                onAddSnippet = viewModel::addSnippet,
                onDeleteSnippet = viewModel::deleteSnippet,
                onRunInTerminal = viewModel::submitCommand,
                onClearHistory = viewModel::clearHistory,
                onUiModeChange = viewModel::setUiMode
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            !isSettingsLoaded -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(UbuntuBrandColors.AubergineDeep)
            )

            !settings.permissionOnboardingDone && !isPoweredOn -> PermissionCenterScreen(
                onComplete = { viewModel.setPermissionOnboardingDone(true) }
            )

            !isPoweredOn -> UbuntuPowerScreen(
                activeDistro = settings.activeDistro,
                ubuntuInstalled = settings.ubuntuInstalled,
                onPowerOn = { viewModel.setDesktopPoweredOn(true) },
                onMarkInstalled = { viewModel.setUbuntuInstalled(true) }
            )

            settings.uiMode == "mobile" -> MobileUbuntuShell(
                activeDistro = settings.activeDistro,
                onSwitchToDesktop = { viewModel.setUiMode("desktop") },
                onRunInTerminal = viewModel::submitCommand,
                appContent = appContent
            )

            else -> WindowsDesktopShell(
                activeDistro = settings.activeDistro,
                onSwitchToMobile = { viewModel.setUiMode("mobile") },
                onRunInTerminal = viewModel::submitCommand,
                onPowerOff = { viewModel.setDesktopPoweredOn(false) },
                appContent = appContent
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 72.dp, start = 16.dp, end = 16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = scheme.surfaceElevated,
                contentColor = scheme.textPrimary
            )
        }
    }
}

package com.ubuntu.android.ui.os

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Build
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.ubuntu.android.terminal.BridgeResult
import com.ubuntu.android.terminal.TermuxBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private const val NOVNC_HOST = "127.0.0.1"
private const val NOVNC_PORT = 6080
private const val NOVNC_PROBE_URL = "http://127.0.0.1:6080/vnc.html"
private const val NOVNC_EMBED_URL = "http://127.0.0.1:6080/vnc.html?autoconnect=true&resize=scale&reconnect=true"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GuiDesktopContent(
    activeDistro: String,
    guiDesktopInstalled: Boolean,
    onInstallAndStartGui: () -> BridgeResult,
    onStartGuiServer: () -> BridgeResult,
    onStopGuiServer: () -> BridgeResult,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isServerOnline by remember { mutableStateOf(false) }
    var isChecking by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    suspend fun probeOnce(): Boolean {
        isChecking = true
        val alive = isLoopbackNoVncReachable()
        isServerOnline = alive
        isChecking = false
        return alive
    }

    LaunchedEffect(Unit) {
        while (true) {
            val alive = isLoopbackNoVncReachable()
            isServerOnline = alive
            delay(if (alive) 8_000L else 2_500L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    fun handleResult(res: BridgeResult, successHint: String) {
        when (res) {
            is BridgeResult.Success -> Toast.makeText(context, successHint, Toast.LENGTH_SHORT).show()
            is BridgeResult.NeedsSetup -> Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
            is BridgeResult.Error -> Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF141414))
    ) {
        // Slim local display control bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(UbuntuBrandColors.TitleBarFocused)
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isServerOnline) Color(0xFF4ADE80) else Color(0xFFFBBF24))
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isServerOnline) {
                        "Desktop GUI Aktif (${activeDistro.replaceFirstChar { it.uppercase() }})"
                    } else {
                        "Layar GUI Lokal ($NOVNC_HOST:$NOVNC_PORT)"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF6F2F4),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isChecking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 1.8.dp,
                    color = UbuntuBrandColors.Orange
                )
                Spacer(Modifier.width(6.dp))
            }
            IconButton(
                onClick = {
                    scope.launch {
                        val alive = probeOnce()
                        if (alive) {
                            reloadNonce += 1
                            webViewRef?.loadUrl(NOVNC_EMBED_URL)
                        }
                    }
                },
                modifier = Modifier.testTag("gui_refresh_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Muat ulang layar GUI",
                    tint = Color(0xFFE6D9E1),
                    modifier = Modifier.size(18.dp)
                )
            }
            if (isServerOnline) {
                IconButton(
                    onClick = {
                        val res = onStopGuiServer()
                        handleResult(res, "Menghentikan server GUI lokal…")
                        isServerOnline = false
                    },
                    modifier = Modifier.testTag("gui_stop_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = "Hentikan server GUI",
                        tint = Color(0xFFFF8A65),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = UbuntuBrandColors.Hairline)

        if (isServerOnline) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.setGeolocationEnabled(false)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            settings.safeBrowsingEnabled = true
                        }
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                return !isAllowedLoopbackUri(request?.url)
                            }
                        }
                        loadUrl(NOVNC_EMBED_URL)
                        webViewRef = this
                    }
                },
                update = { view ->
                    if (reloadNonce > 0 && view.url != NOVNC_EMBED_URL) {
                        view.loadUrl(NOVNC_EMBED_URL)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("gui_novnc_webview")
            )
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF232830), Color(0xFF141414))
                        )
                    )
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = Color(0xD8202020),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, UbuntuBrandColors.WindowBorderInactive),
                    modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(UbuntuBrandColors.Orange.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Monitor,
                                contentDescription = null,
                                tint = UbuntuBrandColors.Orange,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = "Layar GUI Ubuntu Bawaan",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF6F2F4),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Menjalankan desktop XFCE dan aplikasi Linux grafis (Firefox, GIMP, Thunar, Mousepad) langsung di dalam jendela ini lewat jembatan lokal 127.0.0.1:6080 — tanpa perlu aplikasi VNC terpisah.",
                            fontSize = 11.5.sp,
                            color = Color(0xFFCBB9C5),
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )

                        Spacer(Modifier.height(4.dp))

                        Button(
                            onClick = {
                                val res = if (guiDesktopInstalled) {
                                    onStartGuiServer()
                                } else {
                                    onInstallAndStartGui()
                                }
                                handleResult(
                                    res,
                                    if (guiDesktopInstalled) "Menyalakan desktop GUI lokal…"
                                    else "Memasang komponen GUI di Termux…"
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = UbuntuBrandColors.Orange,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("gui_primary_action_btn")
                        ) {
                            Icon(
                                imageVector = if (guiDesktopInstalled) Icons.Rounded.PlayArrow else Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (guiDesktopInstalled) "Jalankan Desktop GUI" else "Pasang & Jalankan Desktop GUI",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (guiDesktopInstalled) {
                                OutlinedButton(
                                    onClick = {
                                        val res = onInstallAndStartGui()
                                        handleResult(res, "Memeriksa & memasang ulang komponen GUI…")
                                    },
                                    border = BorderStroke(1.dp, UbuntuBrandColors.Hairline),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("Pasang Ulang", fontSize = 11.sp, color = Color(0xFFE6D9E1), maxLines = 1)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val res = TermuxBridge.openTermuxApp(context)
                                    if (res is BridgeResult.Error) {
                                        Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                border = BorderStroke(1.dp, UbuntuBrandColors.Hairline),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("gui_open_termux_btn")
                            ) {
                                Icon(Icons.Rounded.Terminal, contentDescription = null, tint = Color(0xFFE6D9E1), modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Termux", fontSize = 11.sp, color = Color(0xFFE6D9E1), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun isAllowedLoopbackUri(uri: Uri?): Boolean {
    if (uri == null) return false
    val scheme = uri.scheme?.lowercase() ?: return false
    val host = uri.host?.lowercase() ?: return false
    val port = uri.port
    return scheme == "http" && (host == NOVNC_HOST || host == "localhost") && (port == NOVNC_PORT || port == -1)
}

private suspend fun isLoopbackNoVncReachable(): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val conn = (URL(NOVNC_PROBE_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 700
            readTimeout = 700
            instanceFollowRedirects = false
        }
        try {
            conn.responseCode in 200..399
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(false)
}

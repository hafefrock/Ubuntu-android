package com.ubuntu.android.ui.os

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun OsWindowFrame(
    window: OsWindowState,
    isFocused: Boolean,
    onFocus: () -> Unit,
    onDrag: (dx: Float, dy: Float) -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val cornerRadius = if (window.isMaximized) 0.dp else 8.dp
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = if (isFocused) {
        UbuntuBrandColors.WindowBorderFocused
    } else {
        UbuntuBrandColors.WindowBorderInactive
    }
    val elevation = if (window.isMaximized) 0.dp else if (isFocused) 24.dp else 8.dp
    val titleBarColor = if (isFocused) {
        UbuntuBrandColors.TitleBarFocused
    } else {
        UbuntuBrandColors.TitleBarUnfocused
    }

    Surface(
        modifier = modifier
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFocus
            )
            .testTag("window_${window.appId.name.lowercase()}"),
        shape = shape,
        color = UbuntuBrandColors.WindowBody,
        border = if (window.isMaximized) null else BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Classic Windows 11 Mica Title Bar (48dp height for touch accessibility)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(titleBarColor)
                    .pointerInput(window.appId, window.isMaximized) {
                        if (!window.isMaximized) {
                            detectDragGestures(
                                onDragStart = { onFocus() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onDrag(dragAmount.x, dragAmount.y)
                                }
                            )
                        }
                    }
                    .padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = window.appId.icon,
                    contentDescription = null,
                    tint = window.appId.tint,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = window.appId.title,
                    fontSize = 12.sp,
                    fontWeight = if (isFocused) FontWeight.Medium else FontWeight.Normal,
                    color = if (isFocused) Color(0xFFF3F3F3) else Color(0xFF9C9C9C),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // Windows 11 style flat caption buttons (48x48 touch targets)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(onClick = onMinimize)
                        .testTag("win_min_${window.appId.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Minimize,
                        contentDescription = "Perkecil jendela ${window.appId.title}",
                        tint = if (isFocused) Color(0xFFE0E0E0) else Color(0xFF8C8C8C),
                        modifier = Modifier.size(15.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(onClick = onToggleMaximize)
                        .testTag("win_max_${window.appId.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (window.isMaximized) {
                            Icons.Rounded.FilterNone
                        } else {
                            Icons.Rounded.CropSquare
                        },
                        contentDescription = if (window.isMaximized) {
                            "Pulihkan ukuran jendela ${window.appId.title}"
                        } else {
                            "Perbesar jendela ${window.appId.title}"
                        },
                        tint = if (isFocused) Color(0xFFE0E0E0) else Color(0xFF8C8C8C),
                        modifier = Modifier.size(13.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(if (isFocused) UbuntuBrandColors.CloseRed else Color.Transparent)
                        .clickable(onClick = onClose)
                        .testTag("win_close_${window.appId.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup jendela ${window.appId.title}",
                        tint = if (isFocused) Color.White else Color(0xFF9C9C9C),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = UbuntuBrandColors.Hairline)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                content()
            }
        }
    }
}

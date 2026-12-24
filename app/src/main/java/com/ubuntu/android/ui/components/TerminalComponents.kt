package com.ubuntu.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ubuntu.android.R
import com.ubuntu.android.terminal.AnsiParser
import com.ubuntu.android.terminal.DefaultExtraKeys
import com.ubuntu.android.terminal.ExtraKeySpec
import com.ubuntu.android.terminal.ExtraKeyType
import com.ubuntu.android.terminal.TerminalLine
import com.ubuntu.android.terminal.TerminalLineKind
import com.ubuntu.android.terminal.TerminalSession
import com.ubuntu.android.ui.theme.JetBrainsMonoFamily
import com.ubuntu.android.ui.theme.LocalTerminalScheme

@Composable
fun SessionTabsRow(
    sessions: List<TerminalSession>,
    activeSessionId: String,
    onSelect: (String) -> Unit,
    onNew: () -> Unit,
    onClose: (String) -> Unit,
    onLongPressRename: (TerminalSession) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = LocalTerminalScheme.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(scheme.surface)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        sessions.forEach { session ->
            val isActive = session.id == activeSessionId
            val bgColor by animateColorAsState(
                targetValue = if (isActive) scheme.surfaceElevated else Color.Transparent,
                animationSpec = spring(),
                label = "sessionTabBg"
            )
            val borderColor by animateColorAsState(
                targetValue = if (isActive) scheme.accent.copy(alpha = 0.65f) else scheme.border.copy(alpha = 0.5f),
                animationSpec = spring(),
                label = "sessionTabBorder"
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = bgColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        if (isActive) onLongPressRename(session) else onSelect(session.id)
                    }
                    .testTag("session_tab_${session.title.lowercase().replace(" ", "_")}")
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = if (sessions.size > 1) 4.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    session.isRunning -> scheme.warning
                                    isActive -> scheme.accent
                                    else -> scheme.textSecondary.copy(alpha = 0.45f)
                                }
                            )
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = session.title,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isActive) scheme.textPrimary else scheme.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (sessions.size > 1) {
                        IconButton(
                            onClick = { onClose(session.id) },
                            modifier = Modifier.testTag("close_session_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_close_session),
                                tint = scheme.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        IconButton(
            onClick = onNew,
            modifier = Modifier.testTag("new_session_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_new_session),
                tint = scheme.accent
            )
        }
    }
}

@Composable
fun ExtraKeysBar(
    ctrlActive: Boolean,
    altActive: Boolean,
    hapticEnabled: Boolean,
    onKeyPress: (ExtraKeySpec) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = LocalTerminalScheme.current
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(scheme.surface)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DefaultExtraKeys.row.forEach { key ->
            val isActive = (key.type == ExtraKeyType.MODIFIER_CTRL && ctrlActive) ||
                (key.type == ExtraKeyType.MODIFIER_ALT && altActive)
            val isModifier = key.type == ExtraKeyType.MODIFIER_CTRL || key.type == ExtraKeyType.MODIFIER_ALT
            val bg = when {
                isActive -> scheme.accent
                isModifier -> scheme.surfaceElevated
                else -> scheme.background.copy(alpha = 0.7f)
            }
            val fg = when {
                isActive -> scheme.background
                isModifier -> scheme.accent
                else -> scheme.textPrimary
            }
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = bg,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isActive) scheme.accent else scheme.border.copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .widthIn(min = 48.dp)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .clickable {
                        if (hapticEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onKeyPress(key)
                    }
                    .testTag("extra_key_${key.label.lowercase()}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = key.label,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = if (isModifier || isActive) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp,
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun AnsiOutputLine(
    line: TerminalLine,
    fontSizeSp: Float,
    modifier: Modifier = Modifier
) {
    val scheme = LocalTerminalScheme.current
    val baseColor = when (line.kind) {
        TerminalLineKind.BANNER -> scheme.textPrimary
        TerminalLineKind.PROMPT -> scheme.accent
        TerminalLineKind.STDOUT -> scheme.textPrimary
        TerminalLineKind.STDERR -> scheme.error
        TerminalLineKind.SYSTEM -> scheme.accentSecondary
        TerminalLineKind.SUCCESS -> scheme.success
        TerminalLineKind.WARNING -> scheme.warning
    }
    val annotated = remember(line.text, baseColor, scheme.id) {
        AnsiParser.parse(line.text, baseColor, scheme.ansi16)
    }
    Text(
        text = annotated,
        fontFamily = JetBrainsMonoFamily,
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp * 1.38f).sp,
        fontWeight = if (line.kind == TerminalLineKind.PROMPT) FontWeight.SemiBold else FontWeight.Normal,
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector = Icons.Rounded.Terminal,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scheme = LocalTerminalScheme.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            color = scheme.accent.copy(alpha = 0.12f),
            shape = CircleShape,
            border = BorderStroke(1.dp, scheme.accent.copy(alpha = 0.3f)),
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = scheme.accent,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = scheme.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.textSecondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            Surface(
                color = scheme.accent,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onAction)
                    .testTag("empty_state_action_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.background
                    )
                }
            }
        }
    }
}

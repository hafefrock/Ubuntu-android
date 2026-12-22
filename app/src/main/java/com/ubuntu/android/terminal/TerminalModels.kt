package com.ubuntu.android.terminal

import java.util.UUID

enum class CursorStyle(val label: String) {
    BLOCK("Blok"),
    UNDERLINE("Garis Bawah"),
    BAR("Batang")
}

enum class TerminalLineKind {
    BANNER,
    PROMPT,
    STDOUT,
    STDERR,
    SYSTEM,
    SUCCESS,
    WARNING
}

data class TerminalLine(
    val id: Long,
    val text: String,
    val kind: TerminalLineKind = TerminalLineKind.STDOUT,
    val timestampMs: Long = System.currentTimeMillis()
)

data class TerminalSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val workingDir: String,
    val envVars: Map<String, String>,
    val aliases: Map<String, String> = emptyMap(),
    val lines: List<TerminalLine> = emptyList(),
    val isRunning: Boolean = false,
    val currentCommand: String = "",
    val lastExitCode: Int? = null
)

enum class ExtraKeyType {
    MODIFIER_CTRL,
    MODIFIER_ALT,
    ESC,
    TAB,
    HOME,
    END,
    UP,
    DOWN,
    LEFT,
    RIGHT,
    INSERT
}

data class ExtraKeySpec(
    val label: String,
    val type: ExtraKeyType,
    val value: String = label
)

object DefaultExtraKeys {
    val row: List<ExtraKeySpec> = listOf(
        ExtraKeySpec("ESC", ExtraKeyType.ESC),
        ExtraKeySpec("CTRL", ExtraKeyType.MODIFIER_CTRL),
        ExtraKeySpec("ALT", ExtraKeyType.MODIFIER_ALT),
        ExtraKeySpec("TAB", ExtraKeyType.TAB),
        ExtraKeySpec("↑", ExtraKeyType.UP),
        ExtraKeySpec("↓", ExtraKeyType.DOWN),
        ExtraKeySpec("←", ExtraKeyType.LEFT),
        ExtraKeySpec("→", ExtraKeyType.RIGHT),
        ExtraKeySpec("HOME", ExtraKeyType.HOME),
        ExtraKeySpec("END", ExtraKeyType.END),
        ExtraKeySpec("|", ExtraKeyType.INSERT, "|"),
        ExtraKeySpec("/", ExtraKeyType.INSERT, "/"),
        ExtraKeySpec("-", ExtraKeyType.INSERT, "-"),
        ExtraKeySpec("~", ExtraKeyType.INSERT, "~"),
        ExtraKeySpec(":", ExtraKeyType.INSERT, ":"),
        ExtraKeySpec(";", ExtraKeyType.INSERT, ";"),
        ExtraKeySpec("&", ExtraKeyType.INSERT, "&"),
        ExtraKeySpec(">", ExtraKeyType.INSERT, ">"),
        ExtraKeySpec("$", ExtraKeyType.INSERT, "$"),
        ExtraKeySpec("\"", ExtraKeyType.INSERT, "\"")
    )
}

package com.ubuntu.android.terminal

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration

/**
 * Parses ANSI SGR escape sequences (`\u001B[...m`) into a styled Compose [AnnotatedString]
 * while honoring the active terminal color scheme.
 */
object AnsiParser {
    private val ansiRegex = Regex("\u001B\\[([0-9;]*)m")

    fun parse(
        input: String,
        defaultColor: Color,
        ansi16: List<Color>
    ): AnnotatedString {
        if (!input.contains('\u001B')) {
            return AnnotatedString(input, SpanStyle(color = defaultColor))
        }
        return buildAnnotatedString {
            var currentColor = defaultColor
            var currentBg: Color? = null
            var isBold = false
            var isDim = false
            var isItalic = false
            var isUnderline = false
            var lastIndex = 0

            fun appendStyled(segment: String) {
                if (segment.isEmpty()) return
                val color = if (isDim) currentColor.copy(alpha = 0.65f) else currentColor
                pushStyle(
                    SpanStyle(
                        color = color,
                        background = currentBg ?: Color.Unspecified,
                        fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (isItalic) FontStyle.Italic else FontStyle.Normal,
                        textDecoration = if (isUnderline) TextDecoration.Underline else TextDecoration.None
                    )
                )
                append(segment)
                pop()
            }

            ansiRegex.findAll(input).forEach { match ->
                appendStyled(input.substring(lastIndex, match.range.first))
                val codesStr = match.groupValues[1]
                val codes = if (codesStr.isBlank()) listOf(0) else codesStr.split(';').mapNotNull { it.toIntOrNull() }
                var i = 0
                while (i < codes.size) {
                    when (val code = codes[i]) {
                        0 -> {
                            currentColor = defaultColor
                            currentBg = null
                            isBold = false
                            isDim = false
                            isItalic = false
                            isUnderline = false
                        }
                        1 -> isBold = true
                        2 -> isDim = true
                        3 -> isItalic = true
                        4 -> isUnderline = true
                        22 -> {
                            isBold = false
                            isDim = false
                        }
                        23 -> isItalic = false
                        24 -> isUnderline = false
                        in 30..37 -> currentColor = ansi16.getOrElse(code - 30) { defaultColor }
                        39 -> currentColor = defaultColor
                        in 40..47 -> currentBg = ansi16.getOrElse(code - 40) { Color.Transparent }
                        49 -> currentBg = null
                        in 90..97 -> currentColor = ansi16.getOrElse(code - 90 + 8) { defaultColor }
                        in 100..107 -> currentBg = ansi16.getOrElse(code - 100 + 8) { Color.Transparent }
                        38 -> {
                            if (i + 2 < codes.size && codes[i + 1] == 5) {
                                currentColor = color256(codes[i + 2], ansi16)
                                i += 2
                            }
                        }
                        48 -> {
                            if (i + 2 < codes.size && codes[i + 1] == 5) {
                                currentBg = color256(codes[i + 2], ansi16)
                                i += 2
                            }
                        }
                    }
                    i++
                }
                lastIndex = match.range.last + 1
            }
            appendStyled(input.substring(lastIndex))
        }
    }

    private fun color256(index: Int, ansi16: List<Color>): Color {
        if (index in 0..15) return ansi16.getOrElse(index) { Color.White }
        if (index in 16..231) {
            val n = index - 16
            val r = n / 36
            val g = (n % 36) / 6
            val b = n % 6
            val levels = intArrayOf(0, 95, 135, 175, 215, 255)
            return Color(levels[r], levels[g], levels[b])
        }
        val gray = (8 + (index - 232) * 10).coerceIn(0, 255)
        return Color(gray, gray, gray)
    }

    fun stripAnsi(input: String): String = ansiRegex.replace(input, "")
}

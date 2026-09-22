package com.example.appstore.ui.theme

import androidx.compose.ui.graphics.Color

enum class TerminalThemeOption(
    val id: String,
    val title: String,
    val description: String
) {
    DARK("dark", "Dark Matrix", "High-contrast dark canvas for low-light environments"),
    LIGHT("light", "Light Paper", "Clean high-contrast light canvas for bright daylight")
}

data class TerminalColorScheme(
    val id: String,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val border: Color,
    val text: Color,
    val textMuted: Color,
    val command: Color,
    val header: Color,
    val success: Color,
    val error: Color,
    val warning: Color,
    val sandboxInfo: Color,
    val prompt: Color,
    val accessoryKeyBg: Color,
    val accessoryKeyText: Color,
    val topBarBg: Color,
    val cursorColor: Color
)

object TerminalThemes {
    val DarkScheme = TerminalColorScheme(
        id = "dark",
        isDark = true,
        background = Color(0xFF090D13),
        surface = Color(0xFF111720),
        border = Color(0xFF262D38),
        text = Color(0xFFC9D1D9),
        textMuted = Color(0xFF8B949E),
        command = Color(0xFF58A6FF),
        header = Color(0xFFE3B341),
        success = Color(0xFF3FB950),
        error = Color(0xFFF85149),
        warning = Color(0xFFD29922),
        sandboxInfo = Color(0xFFBC8CFF),
        prompt = Color(0xFF3FB950),
        accessoryKeyBg = Color(0xFF182230),
        accessoryKeyText = Color(0xFFF0F6FC),
        topBarBg = Color(0xFF111720),
        cursorColor = Color(0xFF58A6FF)
    )

    val LightScheme = TerminalColorScheme(
        id = "light",
        isDark = false,
        background = Color(0xFFF6F8FA),
        surface = Color(0xFFFFFFFF),
        border = Color(0xFFD0D7DE),
        text = Color(0xFF1F2328),
        textMuted = Color(0xFF656D76),
        command = Color(0xFF0969DA),
        header = Color(0xFF9A6700),
        success = Color(0xFF1A7F37),
        error = Color(0xFFCF222E),
        warning = Color(0xFF9A6700),
        sandboxInfo = Color(0xFF8250DF),
        prompt = Color(0xFF1A7F37),
        accessoryKeyBg = Color(0xFFE8EEF5),
        accessoryKeyText = Color(0xFF1F2328),
        topBarBg = Color(0xFFEAEFF5),
        cursorColor = Color(0xFF0969DA)
    )

    fun getScheme(themeId: String): TerminalColorScheme {
        return if (themeId.equals("light", ignoreCase = true)) {
            LightScheme
        } else {
            DarkScheme
        }
    }
}

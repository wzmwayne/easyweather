package com.easyweather.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.easyweather.shared.model.ThemeMode

@Composable
fun EasyWeatherTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (mode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        else -> true
    }
    val black = mode == ThemeMode.BLACK
    val background = when {
        black -> Color.Black
        dark -> Color(0xFF121212)
        else -> Color(0xFFF4F5F7)
    }
    val surface = when {
        black -> Color(0xFF0B0B0B)
        dark -> Color(0xFF1B1B1D)
        else -> Color.White
    }
    val scheme = if (dark) {
        darkColorScheme(
            primary = Color(0xFF7AAEFF),
            onPrimary = Color(0xFF00204A),
            secondary = Color(0xFF9CC0FF),
            background = background,
            onBackground = Color(0xFFE9E9EC),
            surface = surface,
            onSurface = Color(0xFFE9E9EC),
            surfaceVariant = if (black) Color(0xFF141414) else Color(0xFF252528),
            onSurfaceVariant = Color(0xFFB9B9BF),
            surfaceContainerLowest = if (black) Color.Black else Color(0xFF131315),
            surfaceContainerLow = surface,
            surfaceContainer = if (black) Color(0xFF101010) else Color(0xFF202023),
            surfaceContainerHigh = if (black) Color(0xFF161616) else Color(0xFF26262A),
            surfaceContainerHighest = if (black) Color(0xFF1C1C1C) else Color(0xFF2E2E33),
            outline = Color(0xFF4A4A50),
            outlineVariant = Color(0xFF333338),
            error = Color(0xFFFF8A80),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF2F6BFF),
            background = background,
            onBackground = Color(0xFF1A1A1A),
            surface = surface,
            onSurface = Color(0xFF1A1A1A),
            surfaceVariant = Color(0xFFEDEFF3),
            onSurfaceVariant = Color(0xFF5A5F66),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color.White,
            surfaceContainer = Color(0xFFF7F8FA),
            surfaceContainerHigh = Color(0xFFEFF1F4),
            surfaceContainerHighest = Color(0xFFE7EAEE),
            outline = Color(0xFFC7CBD1),
            outlineVariant = Color(0xFFDDE0E4),
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

fun weatherText(code: Int): String {
    return when (code) {
        0 -> "晴"
        1 -> "晴间多云"
        2 -> "多云"
        3 -> "阴"
        45, 48 -> "雾"
        51, 53, 55 -> "毛毛雨"
        56, 57 -> "冻毛毛雨"
        61 -> "小雨"
        63 -> "中雨"
        65 -> "大雨"
        66, 67 -> "冻雨"
        68 -> "雨夹雪"
        71 -> "小雪"
        73 -> "中雪"
        75 -> "大雪"
        77 -> "雪粒"
        79 -> "冰粒"
        80 -> "阵雨"
        81 -> "强阵雨"
        82 -> "暴雨"
        83 -> "阵雨"
        84 -> "强阵雨"
        85 -> "阵雪"
        86 -> "强阵雪"
        95 -> "雷阵雨"
        96, 99 -> "雷阵雨伴冰雹"
        else -> "未知"
    }
}

fun weatherSymbol(code: Int, isDay: Boolean): String {
    return when (code) {
        0 -> if (isDay) "☀" else "☾"
        1, 2 -> if (isDay) "⛅" else "☁"
        3 -> "☁"
        45, 48 -> "≡"
        51, 53, 55, 56, 57 -> "☂"
        61, 63, 65, 66, 67, 80, 81, 82, 83, 84 -> "☂"
        68 -> "❄"
        71, 73, 75, 77, 79, 85, 86 -> "❄"
        95, 96, 99 -> "⚡"
        else -> "☁"
    }
}

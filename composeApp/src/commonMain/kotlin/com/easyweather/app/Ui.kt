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
    val background = when {
        mode == ThemeMode.BLACK -> Color.Black
        dark -> Color(0xFF121212)
        else -> Color(0xFFF4F5F7)
    }
    val surface = when {
        mode == ThemeMode.BLACK -> Color(0xFF0A0A0A)
        dark -> Color(0xFF1C1C1E)
        else -> Color.White
    }
    val scheme = if (dark) {
        darkColorScheme(
            primary = Color(0xFF7AAEFF),
            background = background,
            surface = surface,
            surfaceVariant = surface,
            onBackground = Color(0xFFECECEC),
            onSurface = Color(0xFFECECEC),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF2F6BFF),
            background = background,
            surface = surface,
            surfaceVariant = surface,
            onBackground = Color(0xFF1A1A1A),
            onSurface = Color(0xFF1A1A1A),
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
        71 -> "小雪"
        73 -> "中雪"
        75 -> "大雪"
        77 -> "雪粒"
        80 -> "阵雨"
        81 -> "强阵雨"
        82 -> "暴雨"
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
        61, 63, 65, 66, 67, 80, 81, 82 -> "☂"
        71, 73, 75, 77, 85, 86 -> "❄"
        95, 96, 99 -> "⚡"
        else -> "☁"
    }
}

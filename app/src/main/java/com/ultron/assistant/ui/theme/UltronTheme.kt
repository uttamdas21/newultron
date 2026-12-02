package com.ultron.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val HudBgTop = Color(0xFF030812)
val HudBgMid = Color(0xFF071324)
val HudBgBottom = Color(0xFF030A16)
val HudCardBg = Color(0xCC0B1C30)
val HudCardSoftBg = Color(0x990A1829)
val HudCardBorder = Color(0xFF1A3E60)
val HudCyan = Color(0xFF2CE8F5)
val HudCyanBright = Color(0xFF66F4FF)
val HudCyanDim = Color(0xFF0F6B82)
val HudSlateArc = Color(0xFF2F3F52)
val HudAmberArc = Color(0xFFBA7C39)
val HudBlueAccent = Color(0xFF1B76E3)
val HudOnlineGreen = Color(0xFF34D399)
val HudErrorRed = Color(0xFFEF4444)
val HudTextPrimary = Color(0xFFEAF6FF)
val HudTextSecondary = Color(0xFF93AFC6)
val HudTextMuted = Color(0xFF5D7A94)
val HudNavBg = Color(0xF0071525)

private val UltronDarkScheme = darkColorScheme(
    primary = HudCyan,
    secondary = HudBlueAccent,
    tertiary = HudAmberArc,
    background = HudBgTop,
    surface = HudCardBg,
    onPrimary = Color(0xFF00141C),
    onSecondary = Color.White,
    onBackground = HudTextPrimary,
    onSurface = HudTextPrimary,
    error = HudErrorRed
)

val UltronTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        color = HudTextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        color = HudTextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = HudTextPrimary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        color = HudTextSecondary
    )
)

@Composable
fun UltronTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = UltronDarkScheme,
        typography = UltronTypography,
        content = content
    )
}

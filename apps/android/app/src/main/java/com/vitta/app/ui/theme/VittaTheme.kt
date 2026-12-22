package com.vitta.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.vitta.app.data.local.ThemeMode

object VittaColors {
    val Paper = Color(0xFFF7F5F0)
    val Ink = Color(0xFF14110F)
    val Orange = Color(0xFFFF4D1F)
    val Blue = Color(0xFF2B3BFF)
    val BlueDark = Color(0xFF4D6BFF)
    val Volt = Color(0xFFD7FF3E)
    val Positive = Color(0xFF15803D)
    val PositiveDark = Color(0xFF4ADE80)
    val PositiveBgLight = Color(0xFFEAF7EE)
    val PositiveBgDark = Color(0xFF13281B)
    val ErrorLight = Color(0xFFB3261E)
    val ErrorDark = Color(0xFFF2B8B5)
    val ErrorBgLight = Color(0xFFFCEEEE)
    val ErrorBgDark = Color(0xFF2B1817)
    val WarningBgLight = Color(0xFFFEF3C7)
    val WarningBgDark = Color(0xFF2D2411)
    val WarningFgLight = Color(0xFF92400E)
    val WarningFgDark = Color(0xFFFCD34D)
    val OnBrandLight = Color(0xFFFFFFFF)
}

private val VittaLightColorScheme = lightColorScheme(
    primary = Color(0xFFFF4D1F),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF2B3BFF),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFFD7FF3E),
    onTertiary = Color(0xFF14110F),
    background = Color(0xFFF7F5F0),
    onBackground = Color(0xFF14110F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14110F),
    surfaceVariant = Color(0xFFEFECE5),
    onSurfaceVariant = Color(0xFF6A645C),
    outline = Color(0x1A14110F),
    outlineVariant = Color(0x1214110F),
    error = VittaColors.ErrorLight,
    onError = Color(0xFFFFFFFF)
)

private val VittaDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF4D1F),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF4D6BFF),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFFD7FF3E),
    onTertiary = Color(0xFF14110F),
    background = Color(0xFF0F0E0D),
    onBackground = Color(0xFFF4EFE6),
    surface = Color(0xFF181715),
    onSurface = Color(0xFFF4EFE6),
    surfaceVariant = Color(0xFF23211E),
    onSurfaceVariant = Color(0xFFA39D94),
    outline = Color(0x1FF4EFE6),
    outlineVariant = Color(0x14F4EFE6),
    error = VittaColors.ErrorDark,
    onError = Color(0xFF14110F)
)

private val VittaTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun isVittaDarkTheme(themeMode: ThemeMode): Boolean {
    return when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
}

@Composable
fun VittaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) VittaDarkColorScheme else VittaLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = VittaTypography,
        content = content
    )
}

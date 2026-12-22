package com.vitta.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object VittaColors {
    val Paper = Color(0xFFF4EFE6)
    val Ink = Color(0xFF14110F)
    val Orange = Color(0xFFFF4D1F)
    val Blue = Color(0xFF2B3BFF)
    val Volt = Color(0xFFD7FF3E)
    val MonoMuted = Color(0xFFD9D3C8)
    val SurfaceCard = Color(0xFFFFFFFF)
    val MutedText = Color(0xFF625B52)
    val Error = Color(0xFFB3261E)
}

private val VittaLightColorScheme = lightColorScheme(
    primary = VittaColors.Orange,
    onPrimary = VittaColors.Paper,
    secondary = VittaColors.Blue,
    onSecondary = VittaColors.Paper,
    tertiary = VittaColors.Volt,
    onTertiary = VittaColors.Ink,
    background = VittaColors.Paper,
    onBackground = VittaColors.Ink,
    surface = VittaColors.SurfaceCard,
    onSurface = VittaColors.Ink,
    surfaceVariant = VittaColors.MonoMuted,
    onSurfaceVariant = VittaColors.MutedText,
    outline = VittaColors.MonoMuted,
    error = VittaColors.Error,
    onError = VittaColors.Paper
)

private val VittaTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 34.sp,
        lineHeight = 36.sp,
        letterSpacing = (-1.0).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.6).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun VittaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VittaLightColorScheme,
        typography = VittaTypography,
        content = content
    )
}

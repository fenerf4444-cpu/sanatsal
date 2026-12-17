package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SunflowerColorScheme =
  darkColorScheme(
    primary = SunlitGold,
    onPrimary = EspressoInk,
    secondary = WarmAmber,
    onSecondary = EspressoInk,
    tertiary = VintageCrimson,
    onTertiary = CreamPaper,
    background = StarryNightBlue,
    onBackground = CreamPaper,
    surface = TwilightCard,
    onSurface = CreamPaper,
    surfaceVariant = TwilightGlass,
    onSurfaceVariant = SoftCreamText,
  )

@Composable
fun SunflowerDriveTheme(content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = SunflowerColorScheme, typography = Typography, content = content)
}

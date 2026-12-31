package com.chieunh.hanzitablet.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CrimsonPrimary = Color(0xFFB91C1C)
val CrimsonDark = Color(0xFF991B1B)
val CrimsonSoft = Color(0xFFFEE2E2)
val JadeGreen = Color(0xFF15803D)
val JadeSoft = Color(0xFFDCFCE7)
val AmberHint = Color(0xFFB45309)
val AmberSoft = Color(0xFFFEF3C7)
val InkBlack = Color(0xFF18181B)
val PaperBg = Color(0xFFFAF6F0)
val CardSurface = Color(0xFFFFFFFF)

private val AppLightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonSoft,
    onPrimaryContainer = CrimsonDark,
    secondary = Color(0xFF334155),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = JadeGreen,
    onTertiary = Color.White,
    tertiaryContainer = JadeSoft,
    onTertiaryContainer = Color(0xFF14532D),
    background = PaperBg,
    onBackground = InkBlack,
    surface = CardSurface,
    onSurface = InkBlack,
    surfaceVariant = Color(0xFFF1ECE4),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1)
)

@Composable
fun HanziTabletTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppLightColorScheme,
        content = content
    )
}

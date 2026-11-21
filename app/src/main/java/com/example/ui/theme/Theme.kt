package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val LocaFairLightColorScheme = lightColorScheme(
    primary = Navy800,
    onPrimary = Color.White,
    primaryContainer = Navy100,
    onPrimaryContainer = Navy900,
    secondary = Teal600,
    onSecondary = Color.White,
    secondaryContainer = Teal100,
    onSecondaryContainer = Teal700,
    tertiary = Amber600,
    onTertiary = Color.White,
    tertiaryContainer = Amber100,
    onTertiaryContainer = Amber800,
    error = Red600,
    onError = Color.White,
    errorContainer = Red100,
    onErrorContainer = Red800,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline
)

private val LocaFairDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Navy900,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = Navy50,
    secondary = DarkSecondary,
    onSecondary = Navy900,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = Teal100,
    tertiary = Color(0xFFFBBF24),
    onTertiary = Navy900,
    tertiaryContainer = Color(0xFF451A03),
    onTertiaryContainer = Amber100,
    error = Color(0xFFF87171),
    onError = Navy900,
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = Red100,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline
)

val LocaFairShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LocaFairTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (isDark) LocaFairDarkColorScheme else LocaFairLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LocaFairTypography,
        shapes = LocaFairShapes,
        content = content
    )
}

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

private val PalmLightColorScheme = lightColorScheme(
    primary = PalmForest,
    onPrimary = PalmCremaBright,
    primaryContainer = PalmMintContainer,
    onPrimaryContainer = PalmForest,
    secondary = PalmEmerald,
    onSecondary = Color.White,
    secondaryContainer = PalmSuccessContainer,
    onSecondaryContainer = PalmForest,
    tertiary = PalmCrema,
    onTertiary = Color.White,
    tertiaryContainer = PalmCremaContainer,
    onTertiaryContainer = PalmForest,
    background = PalmSageBg,
    onBackground = PalmInk,
    surface = PalmCardWhite,
    onSurface = PalmInk,
    surfaceVariant = PalmSurfaceAlt,
    onSurfaceVariant = PalmMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = PalmSurfaceAlt,
    surfaceContainer = Color(0xFFEEEADF),
    surfaceContainerHigh = Color(0xFFE4E0D3),
    outline = PalmBorder,
    outlineVariant = Color(0xFFEAE6DA),
    error = PalmDanger,
    onError = Color.White,
    errorContainer = PalmDangerContainer,
    onErrorContainer = PalmDanger
)

private val PalmDarkColorScheme = darkColorScheme(
    primary = PalmDarkPrimary,
    onPrimary = PalmDarkOnPrimary,
    primaryContainer = PalmForestMid,
    onPrimaryContainer = PalmCremaBright,
    secondary = PalmDarkSecondary,
    onSecondary = PalmDarkOnPrimary,
    secondaryContainer = PalmDarkCardHigh,
    onSecondaryContainer = PalmCremaBright,
    tertiary = PalmCrema,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF362E1D),
    onTertiaryContainer = PalmCremaBright,
    background = PalmDarkBg,
    onBackground = PalmDarkOnBg,
    surface = PalmDarkSurface,
    onSurface = PalmDarkOnBg,
    surfaceVariant = PalmDarkCard,
    onSurfaceVariant = PalmDarkMuted,
    surfaceContainerLowest = Color(0xFF0A110A),
    surfaceContainerLow = PalmDarkCard,
    surfaceContainer = PalmDarkCard,
    surfaceContainerHigh = PalmDarkCardHigh,
    outline = PalmDarkBorder,
    outlineVariant = Color(0xFF253A25),
    error = Color(0xFFFF897A),
    onError = Color(0xFF3E0A05),
    errorContainer = Color(0xFF531E18),
    onErrorContainer = Color(0xFFFFB8AF)
)

val PalmShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PalmMetricTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) PalmDarkColorScheme else PalmLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PalmTypography,
        shapes = PalmShapes,
        content = content
    )
}

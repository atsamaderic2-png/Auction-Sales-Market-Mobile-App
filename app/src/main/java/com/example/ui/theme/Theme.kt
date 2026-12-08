package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = GoldBright,
    onPrimary = EmeraldDeep,
    primaryContainer = EmeraldRich,
    onPrimaryContainer = GoldBright,
    secondary = EmeraldMedium,
    onSecondary = Color.White,
    secondaryContainer = ObsidianSurfaceVariant,
    onSecondaryContainer = EmeraldSoft,
    tertiary = GoldPrimary,
    onTertiary = EmeraldDeep,
    background = ObsidianBackground,
    onBackground = TextOnDark,
    surface = ObsidianSurface,
    onSurface = TextOnDark,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = TextMutedOnDark,
    outline = Color(0xFF2D5950),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF3F0000)
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDeep,
    secondary = GoldPrimary,
    onSecondary = Color.White,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = GoldOnContainer,
    tertiary = EmeraldMedium,
    onTertiary = Color.White,
    background = IvoryBackground,
    onBackground = TextOnLight,
    surface = IvorySurface,
    onSurface = TextOnLight,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = TextMutedOnLight,
    outline = Color(0xFFC4CEC9),
    error = StatusDanger,
    onError = Color.White
)

@Composable
fun AuctionMarketTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}

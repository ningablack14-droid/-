package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val HorrorDarkColorScheme = darkColorScheme(
    primary = EmberAmber,
    onPrimary = ObsidianVoid,
    primaryContainer = StoneSurface,
    onPrimaryContainer = LanternGold,
    secondary = MoonlightSlate,
    onSecondary = ObsidianVoid,
    secondaryContainer = CharcoalMist,
    onSecondaryContainer = AgedPlaster,
    tertiary = BloodCrimson,
    onTertiary = WeatheredParchment,
    background = ObsidianVoid,
    onBackground = AgedPlaster,
    surface = CharcoalMist,
    onSurface = WeatheredParchment,
    surfaceVariant = StoneSurface,
    onSurfaceVariant = AgedPlaster,
    error = BloodCrimson,
    onError = WeatheredParchment,
    outline = MoonlightSlate.copy(alpha = 0.35f)
)

@Composable
fun AbandonedHouseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HorrorDarkColorScheme,
        typography = AppTypography,
        content = content
    )
}

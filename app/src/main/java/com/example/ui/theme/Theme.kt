package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AtlasDarkColorScheme = darkColorScheme(
    primary = RacingCrimson,
    onPrimary = InkLight,
    primaryContainer = CockpitElevated,
    onPrimaryContainer = InkLight,
    secondary = InstrumentAmber,
    onSecondary = AsphaltDark,
    secondaryContainer = CarbonSurface,
    onSecondaryContainer = InkLight,
    tertiary = GaugeCyan,
    onTertiary = AsphaltDark,
    background = AsphaltDark,
    onBackground = InkLight,
    surface = CarbonSurface,
    onSurface = InkLight,
    surfaceVariant = CockpitElevated,
    onSurfaceVariant = InkDim,
    outline = PanelBorder,
    error = RedlineGlow,
    onError = InkLight,
)

@Composable
fun AtlasDriveTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = AtlasDarkColorScheme,
        typography = AtlasTypography,
        content = content,
    )
}

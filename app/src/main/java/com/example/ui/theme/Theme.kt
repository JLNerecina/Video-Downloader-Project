package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CustomColorScheme = darkColorScheme(
    primary = NeonCyan,                  // Light Purple #D0BCFF
    onPrimary = PurpleOrchid,            // Deep Purple #381E72 inside buttons/highlights
    primaryContainer = SurfaceDark,      // #2B2930
    onPrimaryContainer = IceWhite,       // #E6E1E5
    secondary = VibrantAqua,             // Light Lavender White #E8DFFF
    onSecondary = PurpleOrchid,
    tertiary = PurpleOrchid,             // #381E72
    background = DarkBackground,         // #1C1B1F
    onBackground = IceWhite,             // #E6E1E5
    surface = SurfaceDark,               // #2B2930
    onSurface = IceWhite,                // #E6E1E5
    surfaceVariant = SurfaceDark,        // #2B2930
    onSurfaceVariant = SlateGray         // #938F99
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force our premium theater dark theme
    dynamicColor: Boolean = false, // Disable to preserve our glowing branding
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CustomColorScheme,
        typography = Typography,
        content = content
    )
}

package com.example.videodownloader.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val VideoDownloaderColorScheme = darkColorScheme(
    primary = AppPalette.Primary,
    onPrimary = AppPalette.OnPrimary,
    secondary = AppPalette.Secondary,
    onSecondary = AppPalette.OnPrimary,
    background = AppPalette.Black,
    onBackground = AppPalette.Text,
    surface = AppPalette.Card,
    onSurface = AppPalette.Text,
    surfaceVariant = AppPalette.SurfaceVariant,
    onSurfaceVariant = AppPalette.Muted,
    outline = AppPalette.Border,
    error = AppPalette.Danger,
    onError = AppPalette.OnPrimary
)

@Composable
fun VideoDownloaderTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VideoDownloaderColorScheme,
        typography = Typography,
        content = content
    )
}
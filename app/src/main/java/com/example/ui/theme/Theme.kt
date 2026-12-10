package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AntiGemColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = ObsidianBg,
    primaryContainer = EmeraldDim,
    onPrimaryContainer = EmeraldBright,
    secondary = CyanAccent,
    onSecondary = ObsidianBg,
    tertiary = VioletAccent,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianBorder,
    error = RoseError,
    onError = ObsidianBg
)

@Composable
fun AntiGemTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AntiGemColorScheme,
        typography = AntiGemTypography,
        content = content
    )
}

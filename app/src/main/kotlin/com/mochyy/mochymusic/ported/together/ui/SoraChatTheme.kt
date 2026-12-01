package com.mochyy.mochymusic.ported.together.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import com.mochyy.mochymusic.ui.screens.muzo.MuzoColors

private val SoraChatColors = darkColorScheme(
    primary = MuzoColors.Text,
    onPrimary = MuzoColors.OnPrimary,
    primaryContainer = MuzoColors.Selected,
    onPrimaryContainer = MuzoColors.Text,
    secondary = MuzoColors.Selected,
    onSecondary = MuzoColors.Text,
    secondaryContainer = MuzoColors.Raised,
    onSecondaryContainer = MuzoColors.Text,
    tertiary = MuzoColors.Selected,
    onTertiary = MuzoColors.Text,
    tertiaryContainer = MuzoColors.Raised,
    onTertiaryContainer = MuzoColors.Text,
    background = MuzoColors.Surface,
    onBackground = MuzoColors.Text,
    surface = MuzoColors.Surface,
    onSurface = MuzoColors.Text,
    surfaceVariant = MuzoColors.Raised,
    onSurfaceVariant = MuzoColors.Muted,
    surfaceContainerLowest = MuzoColors.Field,
    surfaceContainerLow = MuzoColors.Raised,
    surfaceContainer = MuzoColors.Raised,
    surfaceContainerHigh = MuzoColors.Raised,
    surfaceContainerHighest = MuzoColors.Raised,
    outline = MuzoColors.Muted,
    outlineVariant = MuzoColors.Divider,
    error = MuzoColors.Danger,
    onError = MuzoColors.OnPrimary,
    scrim = MuzoColors.Scrim,
)

@Composable
internal fun SoraChatTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = SoraChatColors, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes, content = content)
}

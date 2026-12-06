package com.lockstep.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LockStepDarkScheme = darkColorScheme(
    primary = AmberPrimary,
    onPrimary = AmberOnPrimary,
    primaryContainer = AmberContainer,
    onPrimaryContainer = AmberPrimary,
    secondary = CyanSecondary,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = CyanSecondary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = SlateOutline,
    error = CrimsonAlert,
    errorContainer = CrimsonContainer,
    onErrorContainer = TextPrimary
)

@Composable
fun LockStepTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LockStepDarkScheme,
        typography = LockStepTypography,
        content = content
    )
}

package com.bannerkill.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary              = Green800,
    onPrimary            = Color.White,
    primaryContainer     = GreenContainer,
    onPrimaryContainer   = OnGreenContainer,
    secondary            = Green800,
    onSecondary          = Color.White,
    secondaryContainer   = GreenContainer,
    onSecondaryContainer = OnGreenContainer,
    background           = BackgroundLight,
    onBackground         = OnBackgroundLight,
    surface              = SurfaceLight,
    onSurface            = OnBackgroundLight,
    surfaceVariant       = SurfaceVariantLight,
    onSurfaceVariant     = OnSurfaceVariantLight,
    outline              = OutlineLight,
)

private val DarkColors = darkColorScheme(
    primary              = Green400,
    onPrimary            = Color(0xFF003300),
    primaryContainer     = GreenContainerDark,
    onPrimaryContainer   = OnGreenContainerDark,
    secondary            = Green400,
    onSecondary          = Color(0xFF003300),
    secondaryContainer   = GreenContainerDark,
    onSecondaryContainer = OnGreenContainerDark,
    background           = BackgroundDark,
    onBackground         = OnBackgroundDark,
    surface              = SurfaceDark,
    onSurface            = OnBackgroundDark,
    surfaceVariant       = SurfaceVariantDark,
    onSurfaceVariant     = OnSurfaceVariantDark,
    outline              = OutlineDark,
)

@Composable
fun BannerKillTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}

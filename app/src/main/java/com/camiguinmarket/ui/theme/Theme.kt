package com.camiguinmarket.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val IslandLightColors = lightColorScheme(
    primary = IslandTeal,
    onPrimary = White,
    primaryContainer = IslandLagoon,
    onPrimaryContainer = IslandDeep,
    secondary = IslandCoral,
    onSecondary = White,
    secondaryContainer = Color(0xFFFFEDD5),
    onSecondaryContainer = IslandSunset,
    tertiary = IslandEmerald,
    background = IslandSand,
    onBackground = Slate900,
    surface = White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate700,
    outline = Slate200,
    error = Rose600,
)

@Composable
fun CamiguinMarketTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = IslandLightColors,
        typography = CamiguinTypography,
        content = content,
    )
}

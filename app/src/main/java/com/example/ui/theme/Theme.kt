package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AncientObsidianColorScheme = darkColorScheme(
    primary = Amber400,
    onPrimary = ObsidianVoid,
    secondary = Emerald500,
    onSecondary = ObsidianVoid,
    tertiary = TerracottaBronze,
    background = ObsidianVoid,
    onBackground = Slate100,
    surface = Slate900,
    onSurface = Slate100,
    surfaceVariant = Slate800,
    onSurfaceVariant = Slate300,
    outline = Slate700,
    error = Rose600,
    onError = Color.White
)

@Composable
fun HexIslandFrontierTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AncientObsidianColorScheme,
        typography = Typography,
        content = content
    )
}

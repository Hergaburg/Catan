package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CandlelitTavernColorScheme = darkColorScheme(
    primary = Amber400,
    onPrimary = Slate950,
    secondary = BronzeGoldTrim,
    onSecondary = Slate950,
    tertiary = TerracottaBronze,
    onTertiary = Slate100,
    background = ObsidianVoid,
    onBackground = Slate100,
    surface = ObsidianMattePanel,
    onSurface = Slate100,
    surfaceVariant = ObsidianMatteRaised,
    onSurfaceVariant = Slate300,
    outline = BronzeHairline,
    error = Rose500,
    onError = Color.White
)

@Composable
fun HexIslandFrontierTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CandlelitTavernColorScheme,
        typography = Typography,
        content = content
    )
}

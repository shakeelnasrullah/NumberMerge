package com.techbro.numbermerge.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val GameColorScheme = darkColorScheme(
    primary = AccentGreen,
    onPrimary = TileText,
    secondary = GemCyan,
    onSecondary = TileText,
    tertiary = CrownGold,
    onTertiary = TileTextDark,
    background = Background,
    onBackground = TileText,
    surface = SurfaceDark,
    onSurface = TileText,
    surfaceVariant = SurfaceDark,
    onSurfaceVariant = MutedText,
    error = DangerRed,
    onError = TileText,
    outline = SurfaceDarkBorder
)

/**
 * The game is always dark: the reference design is pure black with saturated tiles and
 * dynamic color would break the palette.
 */
@Composable
fun NumberMergeTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GameColorScheme,
        typography = Typography,
        content = content
    )
}

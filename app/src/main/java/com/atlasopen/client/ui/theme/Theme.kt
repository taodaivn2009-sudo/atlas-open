package com.atlasopen.client.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AtlasBg = Color(0xFF0B0F17)
val AtlasSurface = Color(0xFF141A26)
val AtlasSurfaceHigh = Color(0xFF1E2636)
val AtlasAccent = Color(0xFF38BDF8)
val AtlasSecondary = Color(0xFF818CF8)
val AtlasEmerald = Color(0xFF34D399)
val AtlasDanger = Color(0xFFF87171)
val AtlasTextPrimary = Color(0xFFF1F5F9)
val AtlasTextSecondary = Color(0xFF94A3B8)

private val AtlasDarkColors = darkColorScheme(
    primary = AtlasAccent,
    onPrimary = Color(0xFF031522),
    secondary = AtlasSecondary,
    onSecondary = Color.White,
    tertiary = AtlasEmerald,
    background = AtlasBg,
    onBackground = AtlasTextPrimary,
    surface = AtlasSurface,
    onSurface = AtlasTextPrimary,
    surfaceVariant = AtlasSurfaceHigh,
    onSurfaceVariant = AtlasTextSecondary,
    error = AtlasDanger
)

@Composable
fun AtlasOpenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AtlasDarkColors,
        content = content
    )
}

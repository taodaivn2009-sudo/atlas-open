package com.atlasopen.client.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AtlasBg = Color(0xFF14161A)
val AtlasSurface = Color(0xFF1E2026)
val AtlasSurfaceHigh = Color(0xFF2B2E36)
val AtlasAccent = Color(0xFF5865F2) // Atlas signature royal blue
val AtlasSecondary = Color(0xFF7289DA)
val AtlasEmerald = Color(0xFF34D399)
val AtlasDanger = Color(0xFFEF4444)
val AtlasTextPrimary = Color(0xFFF3F4F6)
val AtlasTextSecondary = Color(0xFF9CA3AF)

private val AtlasDarkColors = darkColorScheme(
    primary = AtlasAccent,
    onPrimary = Color.White,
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

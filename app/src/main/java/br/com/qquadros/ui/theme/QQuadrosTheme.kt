package br.com.qquadros.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BrandPrimary = Color(0xFF1769AA)
private val BrandSecondary = Color(0xFF00A389)
private val BrandSurface = Color(0xFFF7F9FC)
private val DarkSurface = Color(0xFF172333)

private val LightColors = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = Color.White,
    secondary = BrandSecondary,
    onSecondary = Color.White,
    surface = BrandSurface,
    onSurface = Color(0xFF182A40),
    background = Color.White,
    onBackground = Color(0xFF182A40),
    error = Color(0xFFD32F2F)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4FA3D8),
    onPrimary = Color(0xFF0A1622),
    secondary = Color(0xFF33C9A8),
    onSecondary = Color(0xFF0A1622),
    surface = DarkSurface,
    onSurface = Color(0xFFE2E7EF),
    background = DarkSurface,
    onBackground = Color(0xFFE2E7EF),
    error = Color(0xFFEF5350)
)

@Composable
fun QQuadrosTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}

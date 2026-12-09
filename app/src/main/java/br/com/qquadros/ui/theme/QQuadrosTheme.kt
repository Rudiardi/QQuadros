package br.com.qquadros.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val Ink = Color(0xFF14132A)
private val Muted = Color(0xFF7A7D96)
private val Indigo = Color(0xFF1A114B)
private val Violet = Color(0xFF5A31F4)
private val Amber = Color(0xFFFFC107)
private val Green = Color(0xFF10B981)
private val Canvas = Color(0xFFF8F9FC)
private val Line = Color(0xFFECEEF5)

private val LightColors = lightColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE8FF),
    onPrimaryContainer = Indigo,
    secondary = Amber,
    onSecondary = Indigo,
    secondaryContainer = Color(0xFFFFF4CC),
    onSecondaryContainer = Color(0xFF5B4300),
    tertiary = Green,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDDF8EE),
    onTertiaryContainer = Color(0xFF075B40),
    background = Canvas,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF1F0F8),
    onSurfaceVariant = Muted,
    outline = Color(0xFFD9DCE8),
    outlineVariant = Line,
    error = Color(0xFFDC4545)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB9A7FF),
    onPrimary = Color(0xFF24105F),
    primaryContainer = Color(0xFF382477),
    onPrimaryContainer = Color(0xFFE9E1FF),
    secondary = Amber,
    onSecondary = Indigo,
    tertiary = Color(0xFF6EE7B7),
    onTertiary = Color(0xFF003B29),
    background = Color(0xFF11101B),
    onBackground = Color(0xFFF1F0F8),
    surface = Color(0xFF191827),
    onSurface = Color(0xFFF1F0F8),
    surfaceVariant = Color(0xFF262438),
    onSurfaceVariant = Color(0xFFB0AEC4),
    outline = Color(0xFF49465F),
    outlineVariant = Color(0xFF343147),
    error = Color(0xFFFF6B6B)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val AppTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold),
        headlineLarge = base.headlineLarge.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold),
        headlineMedium = base.headlineMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.copy(fontFamily = FontFamily.SansSerif),
        bodyMedium = base.bodyMedium.copy(fontFamily = FontFamily.SansSerif),
        bodySmall = base.bodySmall.copy(fontFamily = FontFamily.SansSerif),
        labelLarge = base.labelLarge.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium),
        labelSmall = base.labelSmall.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium)
    )
}

@Composable
fun QQuadrosTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}

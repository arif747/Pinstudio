package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = StudioEmerald,
    onPrimary = Color.White,
    primaryContainer = StudioEmeraldLight,
    onPrimaryContainer = StudioEmeraldDark,
    secondary = ActionPurple,
    onSecondary = Color.White,
    tertiary = ActionBlue,
    onTertiary = Color.White,
    background = StudioSurfaceLight,
    onBackground = StudioSlate,
    surface = StudioCardLight,
    onSurface = StudioSlate,
    surfaceVariant = DraftingBoardLight,
    onSurfaceVariant = StudioSlateMuted,
    outline = StudioBorderLight,
    error = ActionCoral,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF10B981),
    onPrimary = Color(0xFF022C22),
    primaryContainer = Color(0xFF065F46),
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = Color(0xFFA78BFA),
    onSecondary = Color(0xFF1E1B4B),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF082F49),
    background = StudioSurfaceDark,
    onBackground = Color(0xFFF1F5F9),
    surface = StudioCardDark,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = DraftingBoardDark,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = StudioBorderDark,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp)
)

@Composable
fun PinStudioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}

package com.eventqr.app.core.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Colors read from the SDD wireframes. */
object Eq {
    val Indigo = Color(0xFF1E1B5C)
    val Violet = Color(0xFF5B2EC9)
    val Background = Color(0xFFF3F4FA)
    val Border = Color(0xFFE5E7F0)
    val FieldBorder = Color(0xFFD5D8E5)
    val Ink = Color(0xFF111827)
    val Muted = Color(0xFF4B5563)
    val InfoBg = Color(0xFFE8F0FE)
    val InfoBorder = Color(0xFFC9DDF9)
    val InfoInk = Color(0xFF1E3A8A)
    val WarnBg = Color(0xFFFFF4E8)
    val WarnBorder = Color(0xFFF8D3A8)
    val WarnInk = Color(0xFF7C2D12)
    val ErrorBg = Color(0xFFFEF2F2)
    val ErrorBorder = Color(0xFFFCA5A5)
    val ErrorInk = Color(0xFF991B1B)
    val Tile = Color(0xFFF4F5FB)
    val Track = Color(0xFFE5E7EB)
    val Disabled = Color(0xFFD5D9E5)
    val Gradient = Brush.horizontalGradient(listOf(Indigo, Violet))
}

private val colors = lightColorScheme(
    primary = Eq.Violet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Eq.Indigo,
    secondary = Eq.Indigo,
    background = Eq.Background,
    onBackground = Eq.Ink,
    surface = Color.White,
    onSurface = Eq.Ink,
    surfaceVariant = Eq.Tile,
    onSurfaceVariant = Eq.Muted,
    outline = Eq.FieldBorder,
    outlineVariant = Eq.Border,
    error = Color(0xFFB91C1C),
    errorContainer = Eq.ErrorBg,
    onErrorContainer = Eq.ErrorInk,
)

@Composable
fun EventQrTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = colors,
    shapes = Shapes(
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(14.dp),
        large = RoundedCornerShape(16.dp),
        extraLarge = RoundedCornerShape(20.dp),
    ),
    content = content,
)

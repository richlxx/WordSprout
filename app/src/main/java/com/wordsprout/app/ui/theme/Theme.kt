package com.wordsprout.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LeafGreen = Color(0xFF3AA655)
val LeafGreenDark = Color(0xFF1F7A38)
val LeafGreenLight = Color(0xFFE3F5E8)
val SunnyYellow = Color(0xFFFFB300)
val SunnyLight = Color(0xFFFFF1D0)
val SunnyInk = Color(0xFF7A5200)
val SkyBlue = Color(0xFF55B8E8)
val SkyLight = Color(0xFFE3F3FC)
val Cream = Color(0xFFFFFBF2)
val Ink = Color(0xFF2E332B)
val SoftGray = Color(0xFF8A9188)
val Coral = Color(0xFFE85D3F)
val CoralLight = Color(0xFFFCE9E4)

private val LightColors = lightColorScheme(
    primary = LeafGreen,
    onPrimary = Color.White,
    primaryContainer = LeafGreenLight,
    onPrimaryContainer = LeafGreenDark,
    secondary = SunnyYellow,
    onSecondary = Color.White,
    secondaryContainer = SunnyLight,
    onSecondaryContainer = SunnyInk,
    tertiary = SkyBlue,
    onTertiary = Color.White,
    tertiaryContainer = SkyLight,
    onTertiaryContainer = Color(0xFF0B4A66),
    background = Cream,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF3F1E9),
    onSurfaceVariant = SoftGray,
    error = Coral,
    errorContainer = CoralLight,
    outline = Color(0xFFD8D5C9),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

@Composable
fun WordSproutTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        shapes = AppShapes,
        content = content,
    )
}

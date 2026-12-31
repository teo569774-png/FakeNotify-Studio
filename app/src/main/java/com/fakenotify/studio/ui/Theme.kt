package com.fakenotify.studio.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

val NeonGreen = Color(0xFF39FF14)
val NeonPurple = Color(0xFFB026FF)
val Bg = Color(0xFF0A0A0F)
val Surface1 = Color(0xFF14141C)
val Surface2 = Color(0xFF1C1C28)
val LineColor = Color(0xFF3A3A50)
val TextDim = Color(0xFFA0A0B8)
val TextMain = Color(0xFFE6E6F0)

private val HackerColors = darkColorScheme(
    primary = NeonGreen,
    onPrimary = Color.Black,
    secondary = NeonPurple,
    onSecondary = Color.White,
    background = Bg,
    onBackground = TextMain,
    surface = Surface1,
    onSurface = TextMain,
    surfaceVariant = Surface2,
    onSurfaceVariant = TextDim,
    outline = LineColor
)

private val base = Typography()
private val HackerTypography = Typography(
    headlineMedium = base.headlineMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Monospace),
    titleMedium = base.titleMedium.copy(fontFamily = FontFamily.Monospace),
    labelLarge = base.labelLarge.copy(fontFamily = FontFamily.Monospace)
)

@Composable
fun FakeNotifyTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = HackerColors, typography = HackerTypography, content = content)
}

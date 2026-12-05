package com.biriri.paints.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object BiririPalette {
    val Background = Color(0xFF000000)
    val Panel = Color(0xFF0D0914)
    val Selected = Color(0xFF211432)
    val Divider = Color(0xFF30233F)
    val Accent = Color(0xFF9565EA)
    val AccentBright = Color(0xFFC5A8FF)
    val Text = Color(0xFFF4EFFA)
    val Muted = Color(0xFF9B90A8)
    val Canvas = Color(0xFFFFFDFF)
    val Ink = Color(0xFF17121F)
}

private val BiririColorScheme = darkColorScheme(
    primary = BiririPalette.Accent,
    onPrimary = BiririPalette.Background,
    secondary = BiririPalette.AccentBright,
    onSecondary = BiririPalette.Background,
    tertiary = Color(0xFFB58AFF),
    background = BiririPalette.Background,
    onBackground = BiririPalette.Text,
    surface = BiririPalette.Panel,
    onSurface = BiririPalette.Text,
    surfaceVariant = BiririPalette.Selected,
    onSurfaceVariant = BiririPalette.Muted,
    outline = BiririPalette.Divider
)

private val BiririTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        letterSpacing = 0.5.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp
    )
)

@Composable
fun BiririTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BiririColorScheme,
        typography = BiririTypography,
        content = content
    )
}

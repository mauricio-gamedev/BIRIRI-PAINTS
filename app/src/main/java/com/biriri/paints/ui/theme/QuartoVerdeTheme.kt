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

object QuartoVerde {
    val Background = Color(0xFF32362C)
    val Surface = Color(0xFF3F4A3C)
    val Teal = Color(0xFF426354)
    val Moss = Color(0xFF597B68)
    val Sage = Color(0xFF7E9582)
    val Mist = Color(0xFFC2D2C5)
    val Paper = Color(0xFFE3ECE3)
    val Accent = Color(0xFFA9D36A)
    val Warm = Color(0xFFD9783C)
    val Glass = Color(0x8C32362C)
}

private val QuartoVerdeScheme = darkColorScheme(
    primary = QuartoVerde.Accent,
    onPrimary = QuartoVerde.Background,
    secondary = QuartoVerde.Teal,
    onSecondary = QuartoVerde.Paper,
    tertiary = QuartoVerde.Warm,
    background = QuartoVerde.Background,
    onBackground = QuartoVerde.Paper,
    surface = QuartoVerde.Surface,
    onSurface = QuartoVerde.Paper,
    outline = QuartoVerde.Sage
)

private val QuartoVerdeTypography = Typography(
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
fun QuartoVerdeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = QuartoVerdeScheme,
        typography = QuartoVerdeTypography,
        content = content
    )
}

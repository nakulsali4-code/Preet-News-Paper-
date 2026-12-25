package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = RoyalNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = RoyalNavyDark,
    secondary = AmberGold,
    onSecondary = SlateText,
    secondaryContainer = AmberSoft,
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = EmeraldGreen,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldSoft,
    onTertiaryContainer = EmeraldDark,
    error = CrimsonRed,
    onError = Color.White,
    errorContainer = CrimsonSoft,
    onErrorContainer = Color(0xFF7F1D1D),
    background = SlateBg,
    onBackground = SlateText,
    surface = SlateCard,
    onSurface = SlateText,
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = SlateMuted,
    outline = SlateBorder,
    outlineVariant = Color(0xFFE2E8F0)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PreetNewsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}

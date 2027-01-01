package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppThemeMode
import com.example.data.BottomBarStyle
import com.example.data.HeaderStyle
import com.example.data.UserSettings

fun effectivePrimaryColor(settings: UserSettings): Color = Color(settings.effectiveAccentHex())

fun scaffoldBgColor(settings: UserSettings): Color = when (settings.themeMode) {
    AppThemeMode.LIGHT -> SlateBg
    AppThemeMode.SOFT_CREAM -> Color(0xFFFDF8EE)
    AppThemeMode.DARK -> Color(0xFF0B1120)
}

fun cardBgColor(settings: UserSettings): Color = when (settings.themeMode) {
    AppThemeMode.LIGHT -> Color.White
    AppThemeMode.SOFT_CREAM -> Color(0xFFFFFCF5)
    AppThemeMode.DARK -> Color(0xFF162032)
}

fun headerBrush(settings: UserSettings): Brush {
    val accent = effectivePrimaryColor(settings)
    return when (settings.headerStyle) {
        HeaderStyle.RAINBOW -> Brush.horizontalGradient(colors = RichRainbowColors)
        HeaderStyle.THEME_COLOR -> Brush.horizontalGradient(
            listOf(lerp(accent, Color.Black, 0.25f), accent, lerp(accent, Color.White, 0.14f))
        )
        HeaderStyle.DARK_GLASS -> Brush.horizontalGradient(
            listOf(Color(0xFF020617), Color(0xFF0F172A), Color(0xFF1E293B))
        )
        HeaderStyle.GOLD_ROYAL -> Brush.horizontalGradient(
            listOf(Color(0xFF78350F), Color(0xFFB45309), Color(0xFFD97706))
        )
        HeaderStyle.EMERALD_WAVE -> Brush.horizontalGradient(
            listOf(Color(0xFF064E3B), Color(0xFF047857), Color(0xFF0F766E))
        )
        HeaderStyle.SUNSET_GLOW -> Brush.horizontalGradient(
            listOf(Color(0xFF9A3412), Color(0xFFEA580C), Color(0xFFBE185D))
        )
    }
}

fun bottomBarContainerColor(settings: UserSettings): Color {
    val accent = effectivePrimaryColor(settings)
    return when (settings.bottomBarStyle) {
        BottomBarStyle.CLEAN_WHITE -> if (settings.themeMode == AppThemeMode.DARK) Color(0xFF111827) else Color.White
        BottomBarStyle.SOFT_TINT -> if (settings.themeMode == AppThemeMode.DARK) {
            lerp(Color(0xFF0F172A), accent, 0.28f)
        } else {
            lerp(Color.White, accent, 0.10f)
        }
        BottomBarStyle.MATCH_THEME -> accent
        BottomBarStyle.DARK_BAR -> Color(0xFF0F172A)
    }
}

fun bottomBarSelectedColor(settings: UserSettings): Color = when (settings.bottomBarStyle) {
    BottomBarStyle.MATCH_THEME, BottomBarStyle.DARK_BAR -> Color.White
    else -> if (settings.themeMode == AppThemeMode.DARK) {
        lerp(effectivePrimaryColor(settings), Color.White, 0.35f)
    } else effectivePrimaryColor(settings)
}

fun bottomBarUnselectedColor(settings: UserSettings): Color = when (settings.bottomBarStyle) {
    BottomBarStyle.MATCH_THEME, BottomBarStyle.DARK_BAR -> Color.White.copy(alpha = 0.72f)
    else -> if (settings.themeMode == AppThemeMode.DARK) Color(0xFF94A3B8) else SlateMuted
}

fun bottomBarIndicatorColor(settings: UserSettings): Color {
    val accent = effectivePrimaryColor(settings)
    return when (settings.bottomBarStyle) {
        BottomBarStyle.MATCH_THEME -> Color.White.copy(alpha = 0.24f)
        BottomBarStyle.DARK_BAR -> accent.copy(alpha = 0.45f)
        else -> if (settings.themeMode == AppThemeMode.DARK) accent.copy(alpha = 0.32f) else accent.copy(alpha = 0.16f)
    }
}

private fun buildTypography(boldMode: Boolean): Typography {
    if (!boldMode) return Typography
    return Typography.copy(
        bodyLarge = Typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
        bodyMedium = Typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        bodySmall = Typography.bodySmall.copy(fontWeight = FontWeight.Medium),
        labelLarge = Typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
        labelMedium = Typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        labelSmall = Typography.labelSmall.copy(fontWeight = FontWeight.Bold)
    )
}

private fun buildShapes(settings: UserSettings): Shapes {
    val base = settings.cardCornerStyle.radiusDp
    return Shapes(
        small = RoundedCornerShape((base * 0.6f).toInt().coerceAtLeast(4).dp),
        medium = RoundedCornerShape((base * 0.85f).toInt().coerceAtLeast(6).dp),
        large = RoundedCornerShape(base.dp),
        extraLarge = RoundedCornerShape((base + 6).dp)
    )
}

@Composable
fun PreetNewsTheme(
    settings: UserSettings = UserSettings(),
    content: @Composable () -> Unit
) {
    val primary = effectivePrimaryColor(settings)
    val primaryDark = lerp(primary, Color.Black, 0.28f)
    val primarySoft = lerp(Color.White, primary, 0.14f)

    val colorScheme = when (settings.themeMode) {
        AppThemeMode.DARK -> darkColorScheme(
            primary = lerp(primary, Color.White, 0.28f),
            onPrimary = Color(0xFF090D16),
            primaryContainer = lerp(Color(0xFF0F172A), primary, 0.42f),
            onPrimaryContainer = Color.White,
            secondary = AmberGold,
            onSecondary = SlateText,
            secondaryContainer = Color(0xFF451A03),
            onSecondaryContainer = AmberSoft,
            tertiary = Color(0xFF34D399),
            onTertiary = Color(0xFF022C22),
            tertiaryContainer = Color(0xFF064E3B),
            onTertiaryContainer = EmeraldSoft,
            error = Color(0xFFF87171),
            onError = Color(0xFF450A0A),
            errorContainer = Color(0xFF7F1D1D),
            onErrorContainer = CrimsonSoft,
            background = Color(0xFF0B1120),
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF162032),
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = Color(0xFF1E293B),
            onSurfaceVariant = Color(0xFFCBD5E1),
            outline = Color(0xFF334155),
            outlineVariant = Color(0xFF1E293B)
        )
        AppThemeMode.SOFT_CREAM -> lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = lerp(Color(0xFFFFF8EB), primary, 0.16f),
            onPrimaryContainer = primaryDark,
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
            background = Color(0xFFFDF8EE),
            onBackground = Color(0xFF1C1917),
            surface = Color(0xFFFFFCF5),
            onSurface = Color(0xFF1C1917),
            surfaceVariant = Color(0xFFF5EBDC),
            onSurfaceVariant = Color(0xFF57534E),
            outline = Color(0xFFD6C9B6),
            outlineVariant = Color(0xFFE7DDD0)
        )
        AppThemeMode.LIGHT -> lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primarySoft,
            onPrimaryContainer = primaryDark,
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
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildTypography(settings.boldTextMode),
        shapes = buildShapes(settings),
        content = content
    )
}

package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.domain.AppLanguage
import com.example.domain.AppThemeMode

private val DayColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = DesertGold,
    onSecondary = Color.White,
    secondaryContainer = DesertGoldContainer,
    onSecondaryContainer = OnDesertGoldContainer,
    tertiary = SlateNavy,
    onTertiary = Color.White,
    tertiaryContainer = SlateNavyContainer,
    onTertiaryContainer = OnSlateNavyContainer,
    background = DayBackground,
    onBackground = DayOnSurface,
    surface = DaySurface,
    onSurface = DayOnSurface,
    surfaceVariant = DaySurfaceVariant,
    onSurfaceVariant = DayOnSurfaceVariant,
    outline = DayOutline,
    error = StatusRejected,
    onError = Color.White,
)

private val NightColorScheme = darkColorScheme(
    primary = NightPrimary,
    onPrimary = Color(0xFF003828),
    primaryContainer = Color(0xFF0A4D38),
    onPrimaryContainer = EmeraldContainer,
    secondary = NightSecondary,
    onSecondary = Color(0xFF3F2600),
    secondaryContainer = Color(0xFF5A3B00),
    onSecondaryContainer = DesertGoldContainer,
    tertiary = Color(0xFF93C5FD),
    onTertiary = Color(0xFF0B2545),
    background = NightBackground,
    onBackground = NightOnSurface,
    surface = NightSurface,
    onSurface = NightOnSurface,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightOnSurfaceVariant,
    outline = NightOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
)

private val SunlightColorScheme = lightColorScheme(
    primary = SunPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB7F4D8),
    onPrimaryContainer = Color.Black,
    secondary = SunSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDF9E),
    onSecondaryContainer = Color.Black,
    tertiary = Color(0xFF0F294A),
    onTertiary = Color.White,
    background = SunBackground,
    onBackground = SunOnSurface,
    surface = SunSurface,
    onSurface = SunOnSurface,
    surfaceVariant = SunSurfaceVariant,
    onSurfaceVariant = SunOnSurface,
    outline = SunOutline,
    error = Color(0xFFB91C1C),
    onError = Color.White,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun AlRifAlMasryTheme(
    themeMode: AppThemeMode = AppThemeMode.DAY,
    language: AppLanguage = AppLanguage.AR,
    content: @Composable () -> Unit,
) {
    val scheme = when (themeMode) {
        AppThemeMode.DAY -> DayColorScheme
        AppThemeMode.NIGHT -> NightColorScheme
        AppThemeMode.SUNLIGHT -> SunlightColorScheme
    }
    val direction = if (language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

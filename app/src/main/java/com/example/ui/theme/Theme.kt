package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.AppThemeMode

data class AlRifVisualConfig(
    val themeMode: AppThemeMode = AppThemeMode.DAY,
    val reduceMotion: Boolean = false,
    val fontScale: Float = 1.0f,
) {
    val isSunlight: Boolean get() = themeMode == AppThemeMode.SUNLIGHT
    val cardBorderWidth: Dp get() = if (isSunlight) 2.dp else 1.dp

    @Composable
    fun cardBorder(): BorderStroke = BorderStroke(
        width = cardBorderWidth,
        color = MaterialTheme.colorScheme.outline,
    )
}

val LocalAlRifVisualConfig = staticCompositionLocalOf { AlRifVisualConfig() }

val DayColorScheme: ColorScheme = lightColorScheme(
    primary = DayPrimary,
    onPrimary = Color.White,
    primaryContainer = DayPrimaryContainer,
    onPrimaryContainer = DayOnPrimaryContainer,
    secondary = DaySecondary,
    onSecondary = Color.White,
    secondaryContainer = DaySecondaryContainer,
    onSecondaryContainer = DayOnSecondaryContainer,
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
    errorContainer = StatusRejectedBg,
    onErrorContainer = StatusRejected,
)

val NightColorScheme: ColorScheme = darkColorScheme(
    primary = NightPrimary,
    onPrimary = NightOnPrimary,
    primaryContainer = Color(0xFF422F05),
    onPrimaryContainer = Color(0xFFFFEBC7),
    secondary = NightSecondary,
    onSecondary = NightOnSecondary,
    secondaryContainer = Color(0xFF0A3D38),
    onSecondaryContainer = Color(0xFFCFF5EE),
    tertiary = Color(0xFF93C5FD),
    onTertiary = Color(0xFF0B2545),
    background = NightBackground,
    onBackground = NightOnSurface,
    surface = NightSurface,
    onSurface = NightOnSurface,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightOnSurfaceVariant,
    outline = NightOutline,
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5C1515),
    onErrorContainer = Color(0xFFFEE2E2),
)

val SunlightColorScheme: ColorScheme = lightColorScheme(
    primary = SunPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7FF),
    onPrimaryContainer = Color.Black,
    secondary = SunSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color.Black,
    tertiary = Color(0xFF000000),
    onTertiary = Color.White,
    background = SunBackground,
    onBackground = SunOnSurface,
    surface = SunSurface,
    onSurface = SunOnSurface,
    surfaceVariant = SunSurfaceVariant,
    onSurfaceVariant = SunOnSurface,
    outline = SunOutline,
    error = Color(0xFF990000),
    onError = Color.White,
    errorContainer = Color(0xFFFFD6D6),
    onErrorContainer = Color.Black,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

fun colorSchemeFor(mode: AppThemeMode): ColorScheme = when (mode) {
    AppThemeMode.DAY -> DayColorScheme
    AppThemeMode.NIGHT -> NightColorScheme
    AppThemeMode.SUNLIGHT -> SunlightColorScheme
}

@Composable
fun AlRifAlMasryTheme(
    themeMode: AppThemeMode = AppThemeMode.DAY,
    language: AppLanguage = AppLanguage.AR,
    reduceMotion: Boolean = false,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    val scheme = colorSchemeFor(themeMode)
    val direction = if (language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
    val currentDensity = LocalDensity.current
    val effectiveScale = (currentDensity.fontScale * fontScale).coerceIn(1.0f, 2.2f)
    val config = AlRifVisualConfig(
        themeMode = themeMode,
        reduceMotion = reduceMotion,
        fontScale = fontScale,
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides direction,
        LocalAlRifVisualConfig provides config,
        LocalDensity provides Density(density = currentDensity.density, fontScale = effectiveScale),
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

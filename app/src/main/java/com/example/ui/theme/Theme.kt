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
import androidx.compose.runtime.Immutable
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

@Immutable
data class AlRifSemanticColors(
    val approvedFg: Color,
    val approvedBg: Color,
    val partialFg: Color,
    val partialBg: Color,
    val rejectedFg: Color,
    val rejectedBg: Color,
    val infoFg: Color,
    val infoBg: Color,
    val layerForm: Color,
    val layerG1: Color,
    val layerG2: Color,
    val trackBg: Color,
    val accentGold: Color,
)

private val NightSemanticColors = AlRifSemanticColors(
    approvedFg = DarkStatusApproved,
    approvedBg = DarkStatusApprovedBg,
    partialFg = DarkStatusPartial,
    partialBg = DarkStatusPartialBg,
    rejectedFg = DarkStatusRejected,
    rejectedBg = DarkStatusRejectedBg,
    infoFg = DarkStatusPending,
    infoBg = DarkStatusPendingBg,
    layerForm = FormOrange,
    layerG1 = SubbaseG1Gold,
    layerG2 = SubbaseG2Green,
    trackBg = Color(0xFF22314F),
    accentGold = CreatorGold,
)

private val DaySemanticColors = AlRifSemanticColors(
    approvedFg = StatusApproved,
    approvedBg = StatusApprovedBg,
    partialFg = StatusPartial,
    partialBg = StatusPartialBg,
    rejectedFg = StatusRejected,
    rejectedBg = StatusRejectedBg,
    infoFg = StatusPending,
    infoBg = StatusPendingBg,
    layerForm = Color(0xFFC2410C),
    layerG1 = Color(0xFF92400E),
    layerG2 = Color(0xFF15803D),
    trackBg = Color(0xFFE2E8F0),
    accentGold = Color(0xFFB45309),
)

private val SunlightSemanticColors = AlRifSemanticColors(
    approvedFg = Color(0xFF005522),
    approvedBg = Color(0xFFD9F9E6),
    partialFg = Color(0xFF663300),
    partialBg = Color(0xFFFEF3C7),
    rejectedFg = Color(0xFF880000),
    rejectedBg = Color(0xFFFFD6D6),
    infoFg = Color(0xFF003399),
    infoBg = Color(0xFFDCE7FF),
    layerForm = Color(0xFF9A3412),
    layerG1 = Color(0xFF78350F),
    layerG2 = Color(0xFF005522),
    trackBg = Color(0xFFCBD5E1),
    accentGold = Color(0xFF78350F),
)

data class AlRifVisualConfig(
    val themeMode: AppThemeMode = AppThemeMode.NIGHT,
    val reduceMotion: Boolean = false,
    val fontScale: Float = 1.0f,
) {
    val isDark: Boolean get() = themeMode == AppThemeMode.NIGHT
    val isSunlight: Boolean get() = themeMode == AppThemeMode.SUNLIGHT
    val cardBorderWidth: Dp get() = if (isSunlight) 2.dp else 1.dp

    val semanticColors: AlRifSemanticColors
        get() = when (themeMode) {
            AppThemeMode.NIGHT -> NightSemanticColors
            AppThemeMode.DAY -> DaySemanticColors
            AppThemeMode.SUNLIGHT -> SunlightSemanticColors
        }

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
    primaryContainer = Color(0xFF1B3566),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = NightSecondary,
    onSecondary = NightOnSecondary,
    secondaryContainer = Color(0xFF0F3B26),
    onSecondaryContainer = Color(0xFFBBF7D0),
    tertiary = CreatorGold,
    onTertiary = Color(0xFF211800),
    tertiaryContainer = Color(0xFF3E3007),
    onTertiaryContainer = Color(0xFFFEF08A),
    background = NightBackground,
    onBackground = NightOnSurface,
    surface = NightSurface,
    onSurface = NightOnSurface,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightOnSurfaceVariant,
    outline = NightOutline,
    error = DarkStatusRejected,
    onError = Color(0xFF3B090C),
    errorContainer = DarkStatusRejectedBg,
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
    themeMode: AppThemeMode = AppThemeMode.NIGHT,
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

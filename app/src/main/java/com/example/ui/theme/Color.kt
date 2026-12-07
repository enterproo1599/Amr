package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

// Minya Roads Engineering Dark Navy Theme — Night Mode (Default, aligned with Minya_Roads_App.html)
val NightBackground = Color(0xFF0B1220)
val NightSurface = Color(0xFF131D33)
val NightSurfaceVariant = Color(0xFF19253F)
val NightPrimary = Color(0xFF60A5FA)       // Crisp Engineering Sky Blue (>= 6.5:1 on #0B1220)
val NightOnPrimary = Color(0xFF07152B)
val NightSecondary = Color(0xFF22C55E)     // Subbase 2 Emerald Green
val NightOnSecondary = Color(0xFF042210)
val NightOnSurface = Color(0xFFE8EDF7)
val NightOnSurfaceVariant = Color(0xFF9CB0D1)
val NightOutline = Color(0xFF26344F)

// High-Contrast Crisp Day Mode (Clean Engineering Light Slate + Deep Royal Blue)
val DayBackground = Color(0xFFF3F6FB)
val DaySurface = Color(0xFFFFFFFF)
val DaySurfaceVariant = Color(0xFFE6ECF5)
val DayPrimary = Color(0xFF1D4ED8)         // >= 6.5:1 on White
val DayPrimaryContainer = Color(0xFFDBEAFE)
val DayOnPrimaryContainer = Color(0xFF0F295C)
val DaySecondary = Color(0xFF047857)       // Deep Emerald (>= 5.4:1 on White)
val DaySecondaryContainer = Color(0xFFD1FAE5)
val DayOnSecondaryContainer = Color(0xFF042F22)
val DayOnSurface = Color(0xFF0F172A)       // Deep Ink Navy
val DayOnSurfaceVariant = Color(0xFF334155)
val DayOutline = Color(0xFFCBD5E1)

// Semantic Engineering Accents (preserved for compatibility + chart branding)
val EmeraldPrimary = DaySecondary
val DesertGold = Color(0xFFD97706)
val CreatorGold = Color(0xFFFFD700)
val FormOrange = Color(0xFFFF8000)
val SubbaseG1Gold = Color(0xFFFFD700)
val SubbaseG2Green = Color(0xFF22C55E)
val SlateNavy = Color(0xFF1E3A5F)
val SlateNavyContainer = Color(0xFFD6E4F5)
val OnSlateNavyContainer = Color(0xFF0C1E35)

// Sunlight High-Contrast Mode (Direct desert sun e-reader legibility >= 7:1, 2dp solid borders)
val SunBackground = Color(0xFFFFFFFF)
val SunSurface = Color(0xFFFFFFFF)
val SunSurfaceVariant = Color(0xFFF1F5F9)
val SunPrimary = Color(0xFF003399)         // Deep Cobalt (> 11:1 contrast on White)
val SunSecondary = Color(0xFF000000)
val SunOnSurface = Color(0xFF000000)
val SunOutline = Color(0xFF000000)

// Base Light-Mode Status Tokens (kept exported for tests & light contexts)
val StatusApproved = Color(0xFF146C34)
val StatusApprovedBg = Color(0xFFDCFCE7)
val StatusPartial = Color(0xFFA14D00)
val StatusPartialBg = Color(0xFFFEF3C7)
val StatusRejected = Color(0xFFB91C1C)
val StatusRejectedBg = Color(0xFFFEE2E2)
val StatusPending = Color(0xFF1D4ED8)
val StatusPendingBg = Color(0xFFDBEAFE)

// Dark-Mode High-Contrast Status Tokens
val DarkStatusApproved = Color(0xFF4ADE80)
val DarkStatusApprovedBg = Color(0xFF113322)
val DarkStatusPartial = Color(0xFFFBBF24)
val DarkStatusPartialBg = Color(0xFF3B2A0B)
val DarkStatusRejected = Color(0xFFF87171)
val DarkStatusRejectedBg = Color(0xFF3F151A)
val DarkStatusPending = Color(0xFF60A5FA)
val DarkStatusPendingBg = Color(0xFF172B4D)

object ContrastMath {
    fun relativeLuminance(color: Color): Double {
        fun linearize(c: Float): Double {
            val d = c.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)
    }

    fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }
}

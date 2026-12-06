package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

// "Desert Road at Dawn" Brand & Field Tokens — Night Mode
val NightBackground = Color(0xFF0B1220)
val NightSurface = Color(0xFF121B2E)
val NightSurfaceVariant = Color(0xFF1A263E)
val NightPrimary = Color(0xFFE3B04B)       // Warm Desert Gold
val NightOnPrimary = Color(0xFF1A1100)
val NightSecondary = Color(0xFF2FC7B8)     // Oasis Teal
val NightOnSecondary = Color(0xFF002420)
val NightOnSurface = Color(0xFFEAF0FA)
val NightOnSurfaceVariant = Color(0xFFA8B6CE)
val NightOutline = Color(0xFF334155)

// "Desert Road at Dawn" — Day Mode (Warm Paper + High Contrast Ink Navy)
val DayBackground = Color(0xFFFAF7F0)      // Warm Paper
val DaySurface = Color(0xFFFFFFFF)
val DaySurfaceVariant = Color(0xFFEFECE3)
val DayPrimary = Color(0xFF9A6300)         // Darkened Desert Gold (>= 4.5:1 on Paper/White)
val DayPrimaryContainer = Color(0xFFFFEBC7)
val DayOnPrimaryContainer = Color(0xFF3A2200)
val DaySecondary = Color(0xFF0B6E63)       // Deep Oasis Teal (>= 5.8:1 on White)
val DaySecondaryContainer = Color(0xFFCFF5EE)
val DayOnSecondaryContainer = Color(0xFF042D28)
val DayOnSurface = Color(0xFF0F172A)       // Ink Navy
val DayOnSurfaceVariant = Color(0xFF475569)
val DayOutline = Color(0xFFCBD5E1)

// Semantic Engineering Accents (also referenced across charts/badges)
val EmeraldPrimary = DaySecondary
val DesertGold = DayPrimary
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

// Status Tokens (WCAG AA compliant foreground/container pairs)
val StatusApproved = Color(0xFF146C34)
val StatusApprovedBg = Color(0xFFDCFCE7)
val StatusPartial = Color(0xFFA14D00)
val StatusPartialBg = Color(0xFFFEF3C7)
val StatusRejected = Color(0xFFB91C1C)
val StatusRejectedBg = Color(0xFFFEE2E2)
val StatusPending = Color(0xFF1D4ED8)
val StatusPendingBg = Color(0xFFDBEAFE)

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

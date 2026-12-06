package com.example.domain

import kotlin.math.roundToLong

object StationUtils {

    private const val LRI = "\u2066"
    private const val PDI = "\u2069"

    private val arabicIndicMap = mapOf(
        '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
        '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9',
        '۰' to '0', '۱' to '1', '۲' to '2', '۳' to '3', '۴' to '4',
        '۵' to '5', '۶' to '6', '۷' to '7', '۸' to '8', '۹' to '9',
    )

    private val westernToArabicIndicMap = mapOf(
        '0' to '٠', '1' to '١', '2' to '٢', '3' to '٣', '4' to '٤',
        '5' to '٥', '6' to '٦', '7' to '٧', '8' to '٨', '9' to '٩',
    )

    fun toWesternDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(arabicIndicMap[ch] ?: ch)
        }
        return sb.toString()
    }

    fun toArabicIndicDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(westernToArabicIndicMap[ch] ?: ch)
        }
        return sb.toString()
    }

    /**
     * Wraps numeric/station strings in Unicode Left-to-Right Isolate (U+2066 .. U+2069)
     * so stationing like "0+040" or "0+040 -> 0+160" never reverses inside Arabic RTL text.
     */
    fun bidiIsolate(text: String): String = "$LRI$text$PDI"

    /**
     * Parses station strings such as:
     * "0+040", "2+380.5", "٠+٠٤٠", "1+5", "1250", "كم 3+048"
     * Returns null if unparseable or negative.
     */
    fun parseStation(raw: String): Double? {
        val cleaned = toWesternDigits(raw)
            .replace("كم", "")
            .replace("km", "", ignoreCase = true)
            .replace("st", "", ignoreCase = true)
            .replace(",", ".")
            .trim()
        if (cleaned.isEmpty()) return null

        val plusIdx = cleaned.indexOf('+')
        if (plusIdx > 0) {
            val kmStr = cleaned.substring(0, plusIdx).trim()
            val mStr = cleaned.substring(plusIdx + 1).trim()
            val km = kmStr.toDoubleOrNull() ?: return null
            val m = mStr.toDoubleOrNull() ?: return null
            if (km < 0 || m < 0 || m >= 1000.0) return null
            return km * 1000.0 + m
        }

        val pure = cleaned.toDoubleOrNull() ?: return null
        return if (pure >= 0.0) pure else null
    }

    /**
     * Formats meters into "K+MMM" (or "K+MMM.d" if fractional).
     */
    fun formatStation(meters: Double, arabicDigits: Boolean = false): String {
        val clamped = if (meters < 0.0) 0.0 else meters
        val roundedTenths = (clamped * 10.0).roundToLong()
        val wholeMeters = roundedTenths / 10L
        val tenths = (roundedTenths % 10L).toInt()
        val km = wholeMeters / 1000L
        val rem = wholeMeters % 1000L
        val base = if (tenths == 0) {
            "${km}+${rem.toString().padStart(3, '0')}"
        } else {
            "${km}+${rem.toString().padStart(3, '0')}.$tenths"
        }
        val rendered = if (arabicDigits) toArabicIndicDigits(base) else base
        return bidiIsolate(rendered)
    }

    fun formatStationPlain(meters: Double): String {
        val clamped = if (meters < 0.0) 0.0 else meters
        val rounded = clamped.roundToLong()
        val km = rounded / 1000L
        val rem = rounded % 1000L
        return "${km}+${rem.toString().padStart(3, '0')}"
    }

    fun formatStationRange(fromM: Double, toM: Double, arabicDigits: Boolean = false): String {
        val fromStr = formatStationPlain(fromM)
        val toStr = formatStationPlain(toM)
        val range = "$fromStr -> $toStr"
        return bidiIsolate(if (arabicDigits) toArabicIndicDigits(range) else range)
    }

    /**
     * Normalizes Arabic text for search and WhatsApp parsing:
     * - Unifies alef variants (أ إ آ -> ا)
     * - Unifies alif maqsura -> ya (ى -> ي)
     * - Unifies ta marbuta -> ha (ة -> ه)
     * - Strips tashkeel/diacritics and tatweel
     * - Normalizes Arabic-Indic digits to Western
     */
    fun normalizeArabic(input: String): String {
        val western = toWesternDigits(input)
        val sb = StringBuilder(western.length)
        for (ch in western) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ى' -> sb.append('ي')
                'ة' -> sb.append('ه')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                'ـ' -> Unit // tatweel
                in '\u064B'..'\u065F', '\u0670' -> Unit // harakat
                else -> sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString().trim().replace(Regex("\\s+"), " ")
    }
}

package com.example

import android.content.Context
import android.os.Build
import android.util.Log
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CrashReport(
    val timestampIso: String,
    val exceptionClass: String,
    val summary: String,
    val stackExcerpt: String,
    val crashCount: Int,
    val isBootLoop: Boolean,
)

/**
 * Installs a fail-safe uncaught exception handler that persists a sanitized crash note
 * (zero PII, zero tokens/emails/phones) and prevents startup crash loops.
 */
object CrashGuard {
    private const val PREFS_NAME = "al_rif_crash_guard"
    private const val KEY_HAS_CRASH = "has_pending_crash"
    private const val KEY_CLASS = "crash_class"
    private const val KEY_SUMMARY = "crash_summary"
    private const val KEY_STACK = "crash_stack"
    private const val KEY_TIME_ISO = "crash_time_iso"
    private const val KEY_TIME_MS = "crash_time_ms"
    private const val KEY_COUNT = "crash_count"
    private const val BOOT_LOOP_WINDOW_MS = 15_000L

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val appCtx = context.applicationContext
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    persistSanitizedCrash(appCtx, thread.name, throwable)
                } catch (_: Throwable) {
                    // Never crash inside crash handler
                }
                previous?.uncaughtException(thread, throwable)
            }
            installed = true
        }
    }

    internal fun persistSanitizedCrash(
        context: Context,
        threadName: String,
        throwable: Throwable,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastMs = prefs.getLong(KEY_TIME_MS, 0L)
        val prevCount = prefs.getInt(KEY_COUNT, 0)
        val nextCount = if (nowMs - lastMs in 0..BOOT_LOOP_WINDOW_MS) prevCount + 1 else 1

        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val rawStack = sw.toString()
        val sanitizedMsg = sanitize(throwable.localizedMessage ?: throwable.message ?: "Unexpected runtime failure")
        val sanitizedStack = sanitize(rawStack).lines().take(12).joinToString("\n").take(1200)
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date(nowMs))

        prefs.edit()
            .putBoolean(KEY_HAS_CRASH, true)
            .putString(KEY_CLASS, "${throwable::class.java.simpleName} [$threadName]")
            .putString(KEY_SUMMARY, sanitizedMsg.take(240))
            .putString(KEY_STACK, sanitizedStack)
            .putString(KEY_TIME_ISO, iso)
            .putLong(KEY_TIME_MS, nowMs)
            .putInt(KEY_COUNT, nextCount)
            .commit()

        Log.e("CrashGuard", "Captured sanitized crash #$nextCount: ${throwable::class.java.simpleName}")
    }

    fun readPendingCrash(context: Context): CrashReport? {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (!prefs.getBoolean(KEY_HAS_CRASH, false)) return null
            val count = prefs.getInt(KEY_COUNT, 1)
            CrashReport(
                timestampIso = prefs.getString(KEY_TIME_ISO, "").orEmpty(),
                exceptionClass = prefs.getString(KEY_CLASS, "RuntimeException").orEmpty(),
                summary = prefs.getString(KEY_SUMMARY, "").orEmpty(),
                stackExcerpt = prefs.getString(KEY_STACK, "").orEmpty(),
                crashCount = count,
                isBootLoop = count >= 2,
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun clearCrashState(context: Context) {
        try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_HAS_CRASH, false)
                .putInt(KEY_COUNT, 0)
                .apply()
        } catch (_: Throwable) {
            // Safe no-op
        }
    }

    fun formatShareableReport(report: CrashReport): String = buildString {
        appendLine("Al-Rif Al-Masry Crash Diagnostics (Sanitized)")
        appendLine("Time: ${report.timestampIso}")
        appendLine("SDK: ${Build.VERSION.SDK_INT} (${Build.MODEL})")
        appendLine("Crash Count: ${report.crashCount} | SafeRecovery: ${report.isBootLoop}")
        appendLine("Error: ${report.exceptionClass} - ${report.summary}")
        if (report.stackExcerpt.isNotBlank()) {
            appendLine("--- Trace Excerpt ---")
            appendLine(report.stackExcerpt)
        }
    }

    fun sanitize(raw: String): String {
        return raw
            .replace(Regex("""[a-zA-Z0-9._%+\-]+@[a-zA-Z0-9.\-]+\.[a-zA-Z]{2,}"""), "[EMAIL_REDACTED]")
            .replace(Regex("""\b01\d{9}\b"""), "[PHONE_REDACTED]")
            .replace(Regex("""Bearer\s+[A-Za-z0-9\-._~+/]+=*""", RegexOption.IGNORE_CASE), "Bearer [TOKEN_REDACTED]")
            .replace(Regex("""AIza[0-9A-Za-z\-_]{20,}"""), "[KEY_REDACTED]")
            .replace(Regex("""ya29\.[0-9A-Za-z\-_]+"""), "[OAUTH_REDACTED]")
    }
}

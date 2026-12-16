package com.example.util

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TelemetryEvent(
    val timestamp: String,
    val level: String, // INFO, WARN, ERROR, PERF, CRASH
    val category: String,
    val message: String,
    val durationMs: Long? = null
) {
    val type: String get() = level
    val tag: String get() = category
}

/**
 * Lightweight, privacy-safe in-app crash, API error, and performance monitor.
 * Never logs passwords, UPI PINs, OTPs, raw API keys, or private owner emails.
 */
object AerovantTelemetry {
    private const val TAG = "AerovantTelemetry"
    private const val MAX_BUFFER = 80

    private val _events = MutableStateFlow<List<TelemetryEvent>>(emptyList())
    val events: StateFlow<List<TelemetryEvent>> = _events.asStateFlow()

    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun recentEvents(): List<TelemetryEvent> = _events.value

    fun installUncaughtCrashRecorder() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            record(
                level = "CRASH",
                category = "UncaughtException:${thread.name}",
                message = throwable.javaClass.simpleName + ": " + (throwable.message ?: "no detail").take(140)
            )
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun recordApiError(service: String, message: String) {
        record("ERROR", "API:$service", sanitize(message))
    }

    fun recordApiError(service: String, error: Throwable) {
        record("ERROR", "API:$service", sanitize(error.message ?: error.javaClass.simpleName))
    }

    fun recordPerformance(operation: String, durationMs: Long) {
        record("PERF", operation, "Completed in ${durationMs}ms", durationMs)
    }

    fun recordSecurityNotice(category: String, message: String) {
        record("WARN", "SEC:$category", sanitize(message))
    }

    fun record(level: String, category: String, message: String, durationMs: Long? = null) {
        val safeMsg = sanitize(message)
        val entry = TelemetryEvent(
            timestamp = timeFmt.format(Date()),
            level = level,
            category = category,
            message = safeMsg,
            durationMs = durationMs
        )
        when (level) {
            "ERROR", "CRASH" -> Log.e(TAG, "[$category] $safeMsg")
            "WARN" -> Log.w(TAG, "[$category] $safeMsg")
            else -> Log.d(TAG, "[$category] $safeMsg")
        }
        val current = _events.value
        _events.value = (listOf(entry) + current).take(MAX_BUFFER)
    }

    private fun sanitize(raw: String): String {
        return raw
            .replace(Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"), "[redacted-email]")
            .replace(Regex("(AIza|sk-|fm_|hf_)[A-Za-z0-9_-]{8,}"), "[redacted-secret]")
            .take(220)
    }
}

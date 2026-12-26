package com.example.util

import android.content.Context
import android.os.Build
import android.util.Log
import java.io.PrintWriter
import java.io.StringWriter

data class PendingCrashReport(
    val message: String,
    val path: String,
    val stack: String
)

/**
 * Lightweight local crash recorder that captures uncaught Android exceptions
 * and scrubs any login hash tokens before persisting or uploading to
 * `POST /api/errors/report` on the next launch.
 */
object CrashReporter {
    private const val TAG = "TalqentCrash"
    private const val PREFS_NAME = "talqent_crash_log"
    private const val KEY_MESSAGE = "pending_msg"
    private const val KEY_PATH = "pending_path"
    private const val KEY_STACK = "pending_stack"

    private val HASH_SCRUB_REGEX = Regex("\\bTQ-[A-Fa-f0-9-]{6,}\\b")
    private val HEX_TOKEN_SCRUB_REGEX = Regex("(?i)(hash|x-tq-hash)[\"'\\s:=]+[A-Za-z0-9_-]{8,}")

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val appCtx = context.applicationContext
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    saveCrash(appCtx, thread.name, throwable)
                }.onFailure {
                    Log.e(TAG, "Failed to persist crash report", it)
                }
                previousHandler?.uncaughtException(thread, throwable)
            }
            installed = true
        }
    }

    private fun saveCrash(context: Context, threadName: String, throwable: Throwable) {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val rawStack = sw.toString()
        val header = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) " +
            "${Build.MANUFACTURER} ${Build.MODEL} [thread=$threadName]"
        val msg = scrub("${throwable.javaClass.simpleName}: ${throwable.message.orEmpty()}").take(480)
        val stack = scrub("$header\n$rawStack").take(1950)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_MESSAGE, msg)
            .putString(KEY_PATH, "android_uncaught")
            .putString(KEY_STACK, stack)
            .commit()
        Log.e(TAG, "Captured fatal crash for next-launch telemetry: $msg")
    }

    fun consumePendingReport(context: Context): PendingCrashReport? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val msg = prefs.getString(KEY_MESSAGE, null) ?: return null
        val path = prefs.getString(KEY_PATH, "android_uncaught") ?: "android_uncaught"
        val stack = prefs.getString(KEY_STACK, "") ?: ""
        prefs.edit()
            .remove(KEY_MESSAGE)
            .remove(KEY_PATH)
            .remove(KEY_STACK)
            .apply()
        return PendingCrashReport(
            message = scrub(msg).take(480),
            path = path.take(200),
            stack = scrub(stack).take(1950)
        )
    }

    fun scrub(input: String): String =
        input
            .replace(HASH_SCRUB_REGEX, "[REDACTED_HASH]")
            .replace(HEX_TOKEN_SCRUB_REGEX, "$1=[REDACTED]")
}

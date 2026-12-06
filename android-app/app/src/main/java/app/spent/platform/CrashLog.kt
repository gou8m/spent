package app.spent.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import app.spent.BuildConfig
import java.io.File
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Remembers the last crash on the phone, nothing more. It is never sent anywhere by itself: "Report a problem" in
 * Settings opens an email with it in the message, which the person can read and change before sending.
 */
object CrashLog {
    private const val FILE = "last-crash.txt"
    private const val MAX_CHARS = 6000

    fun install(context: Context) {
        val file = File(context.filesDir, FILE)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { file.writeText("${Instant.now()} on ${thread.name}\n${error.stackTraceToString().take(MAX_CHARS)}") }
            previous?.uncaughtException(thread, error)
        }
    }

    /** The last crash, if it happened in the past week. */
    private fun lastCrash(context: Context): String? {
        val file = File(context.filesDir, FILE)
        if (!file.exists() || System.currentTimeMillis() - file.lastModified() > TimeUnit.DAYS.toMillis(7)) return null
        return runCatching { file.readText() }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    /** An email to support: what the person writes, then the app and phone details and the last crash. */
    fun reportIntent(context: Context): Intent {
        val body = buildString {
            append("What happened?\n\n\n\n")
            append("---- Details below help us fix it. You can delete them. ----\n")
            append("App ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · Android ${Build.VERSION.RELEASE} · ${Build.MANUFACTURER} ${Build.MODEL}\n")
            lastCrash(context)?.let { append("\nLast crash:\n").append(it).append('\n') }
        }
        return Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf("help@spentonline.in"))
            putExtra(Intent.EXTRA_SUBJECT, "Spent ${BuildConfig.VERSION_NAME}: problem report")
            putExtra(Intent.EXTRA_TEXT, body)
        }
    }
}

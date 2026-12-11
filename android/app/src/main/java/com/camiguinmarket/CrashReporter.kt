package com.camiguinmarket

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Captures uncaught exceptions to a file so the user can copy the full stack trace
 * and share it for debugging. The file is read on the next app launch.
 */
object CrashReporter {

    private const val FILE_NAME = "crash_log.txt"
    private const val TAG = "CamiguinCrash"

    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            val text = "App version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
                "Thread: ${thread.name}\n\n${sw}"
            // Write to every accessible location so at least one survives.
            val targets = listOf(
                File(context.filesDir, FILE_NAME),
                File(context.cacheDir, FILE_NAME),
                context.getExternalFilesDir(null)?.let { File(it, FILE_NAME) },
            ).filterNotNull()
            for (file in targets) {
                try {
                    file.parentFile?.mkdirs()
                    file.writeText(text)
                    file.outputStream().use { it.flush(); it.fd.sync() }
                } catch (error: Throwable) {
                    Log.e(TAG, "Failed to write crash log to ${file.absolutePath}", error)
                }
            }
            Log.e(TAG, text)
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun lastCrash(context: Context): String? {
        val candidates = listOf(
            File(context.filesDir, FILE_NAME),
            File(context.cacheDir, FILE_NAME),
            context.getExternalFilesDir(null)?.let { File(it, FILE_NAME) },
        ).filterNotNull()
        for (file in candidates) {
            if (file.exists()) {
                val text = runCatching { file.readText() }.getOrNull()
                if (!text.isNullOrBlank()) return text
            }
        }
        return null
    }

    fun clear(context: Context) {
        val candidates = listOf(
            File(context.filesDir, FILE_NAME),
            File(context.cacheDir, FILE_NAME),
            context.getExternalFilesDir(null)?.let { File(it, FILE_NAME) },
        ).filterNotNull()
        for (file in candidates) {
            runCatching { file.delete() }
        }
    }

    fun copyToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("Crash log", text))
    }
}
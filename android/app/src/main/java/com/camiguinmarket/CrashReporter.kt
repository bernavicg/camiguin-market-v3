package com.camiguinmarket

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
            try {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val text = "Thread: ${thread.name}\n\n${sw}"
                File(context.filesDir, FILE_NAME).writeText(text)
                Log.e(TAG, text)
            } catch (error: Throwable) {
                Log.e(TAG, "Failed to write crash log", error)
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun lastCrash(context: Context): String? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return null
        return runCatching { file.readText() }.getOrNull()
    }

    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE_NAME).delete() }
    }

    fun copyToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("Crash log", text))
    }
}
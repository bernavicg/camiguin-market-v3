package com.camiguinmarket

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import java.io.PrintWriter
import java.io.StringWriter

object CrashReporter {

    private const val PREFS = "crash_reporter"
    private const val KEY = "last_crash"
    private const val TAG = "CamiguinCrash"

    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            val text = "App version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
                "Thread: ${thread.name}\n\n${sw}"
            try {
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putString(KEY, text).commit()
            } catch (e: Throwable) {
                Log.e(TAG, "prefs write failed", e)
            }
            Log.e(TAG, text)
            try {
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    android.widget.Toast.makeText(context, "Crash captured! Reopen app to see log.", android.widget.Toast.LENGTH_LONG).show()
                }
            } catch (e: Throwable) { }
            try { previous?.uncaughtException(thread, throwable) } catch (e: Throwable) { }
        }
    }

    fun lastCrash(context: Context): String? = try {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
    } catch (e: Throwable) { null }

    fun hasReport(context: Context): Boolean = !lastCrash(context).isNullOrBlank()

    fun clear(context: Context) {
        try {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).commit()
        } catch (e: Throwable) { }
    }

    fun copyToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("Crash log", text))
    }
}
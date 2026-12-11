package com.camiguinmarket

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

object CrashReporter {

    private const val PREFS = "crash_reporter"
    private const val KEY = "last_crash"
    private const val STEP_KEY = "last_step"
    private const val FILE_NAME = "crash_log.txt"
    private const val TAG = "CamiguinCrash"

    @Volatile private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun step(context: Context? = null, name: String) {
        val ctx = context ?: appContext ?: return
        try {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(STEP_KEY, name).commit()
        } catch (e: Throwable) {
            Log.e(TAG, "step write failed", e)
        }
    }

    fun lastStep(context: Context? = null): String? {
        val ctx = context ?: appContext
        return try {
            ctx?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.getString(STEP_KEY, null)
        } catch (e: Throwable) { null }
    }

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
            val targets = listOf(
                File(context.filesDir, FILE_NAME),
                File(context.cacheDir, FILE_NAME),
                context.getExternalFilesDir(null)?.let { File(it, FILE_NAME) },
            ).filterNotNull()
            for (file in targets) {
                try {
                    file.parentFile?.mkdirs()
                    file.writeText(text)
                } catch (e: Throwable) {
                    Log.e(TAG, "file write failed: ${file.absolutePath}", e)
                }
            }
            Log.e(TAG, text)
            try {
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    android.widget.Toast.makeText(context, "Crash captured! Reopen app to see log.", android.widget.Toast.LENGTH_LONG).show()
                }
            } catch (e: Throwable) {
                Log.e(TAG, "toast failed", e)
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun lastCrash(context: Context): String? {
        try {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val v = prefs.getString(KEY, null)
            if (!v.isNullOrBlank()) return v
        } catch (e: Throwable) {
            Log.e(TAG, "prefs read failed", e)
        }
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
        try {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().remove(KEY).remove(STEP_KEY).commit()
        } catch (e: Throwable) {
            Log.e(TAG, "prefs clear failed", e)
        }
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
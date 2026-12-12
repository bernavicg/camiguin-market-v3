package com.camiguinmarket

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import java.net.HttpURLConnection
import java.net.URL
import java.io.File
import java.io.FileOutputStream
import java.io.PrintWriter
import java.io.StringWriter

object CrashReporter {

    private const val PREFS = "crash_reporter"
    private const val KEY = "last_crash"
    private const val STEP_KEY = "last_step"
    private const val HEARTBEAT_KEY = "last_heartbeat"
    private const val RUNNING_KEY = "running"
    private const val SENT_KEY = "crash_sent"
    private const val FILE_NAME = "crash_log.txt"
    private const val TAG = "CamiguinCrash"

    @Volatile private var appContext: Context? = null
    @Volatile private var heartbeatThread: Thread? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun step(context: Context? = null, name: String) {
        val ctx = context ?: appContext ?: return
        try {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(STEP_KEY, name)
                .putLong(HEARTBEAT_KEY, System.currentTimeMillis())
                .commit()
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
            writeCrash(context, text)
            // Best-effort synchronous upload so the report reaches the server even if
            // the process is killed before the next launch.
            uploadSync(context, text)
            try {
                previous?.uncaughtException(thread, throwable)
            } catch (e: Throwable) {
                Log.e(TAG, "previous handler failed", e)
            }
        }
    }

    fun startHeartbeat(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        try {
            val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            // If a previous run did not clear the running flag, it died abruptly.
            if (prefs.getBoolean(RUNNING_KEY, false)) {
                val lastBeat = prefs.getLong(HEARTBEAT_KEY, 0L)
                val step = prefs.getString(STEP_KEY, null)
                if (prefs.getString(KEY, null).isNullOrBlank()) {
                    val text = "App version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
                        "Abrupt termination (possible ANR, native crash, or killed process).\n" +
                        "Last heartbeat: $lastBeat\n" +
                        "Last step before termination: ${step ?: "(none)"}\n"
                    writeCrash(ctx, text, overwrite = false)
                }
            }
            prefs.edit().putBoolean(RUNNING_KEY, true).putLong(HEARTBEAT_KEY, System.currentTimeMillis()).commit()
        } catch (e: Throwable) {
            Log.e(TAG, "heartbeat start failed", e)
        }

        // Best-effort: upload any pending crash report to the server so it survives reinstalls.
        reportToServer(ctx)

        heartbeatThread?.interrupt()
        val t = Thread {
            while (!Thread.currentThread().isInterrupted) {
                try {
                    ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                        .edit().putLong(HEARTBEAT_KEY, System.currentTimeMillis()).commit()
                    Thread.sleep(2_000L)
                } catch (e: InterruptedException) {
                    break
                } catch (e: Throwable) {
                    Log.e(TAG, "heartbeat write failed", e)
                }
            }
        }.apply { isDaemon = true; name = "CamiguinHeartbeat" }
        heartbeatThread = t
        t.start()
    }

    fun markCleanExit(context: Context? = null) {
        val ctx = (context ?: appContext) ?: return
        try {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(RUNNING_KEY, false).commit()
        } catch (e: Throwable) {
            Log.e(TAG, "clean exit write failed", e)
        }
    }

    private fun writeCrash(context: Context, text: String, overwrite: Boolean = true) {
        try {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (overwrite || prefs.getString(KEY, null).isNullOrBlank()) {
                prefs.edit().putString(KEY, text).putBoolean(SENT_KEY, false).commit()
            }
        } catch (e: Throwable) {
            Log.e(TAG, "prefs write failed", e)
        }
        val externalDir = try { context.getExternalFilesDir(null) } catch (e: Throwable) { null }
        val targets = listOfNotNull(
            File(context.filesDir, FILE_NAME),
            File(context.cacheDir, FILE_NAME),
            externalDir?.let { File(it, FILE_NAME) },
        )
        for (file in targets) {
            try {
                file.parentFile?.mkdirs()
                if (overwrite || !file.exists() || file.readText().isBlank()) {
                    FileOutputStream(file).use { out ->
                        out.write(text.toByteArray(Charsets.UTF_8))
                        out.flush()
                        out.fd.sync()
                    }
                }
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
    }

    fun lastCrash(context: Context): String? {
        try {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val v = prefs.getString(KEY, null)
            if (!v.isNullOrBlank()) return v
        } catch (e: Throwable) {
            Log.e(TAG, "prefs read failed", e)
        }
        val externalDir = try { context.getExternalFilesDir(null) } catch (e: Throwable) { null }
        val candidates = listOfNotNull(
            File(context.filesDir, FILE_NAME),
            File(context.cacheDir, FILE_NAME),
            externalDir?.let { File(it, FILE_NAME) },
        )
        for (file in candidates) {
            if (file.exists()) {
                val text = runCatching { file.readText() }.getOrNull()
                if (!text.isNullOrBlank()) return text
            }
        }
        return null
    }

    fun hasReport(context: Context): Boolean =
        lastCrash(context) != null || lastStep(context) != null

    fun clear(context: Context) {
        try {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().remove(KEY).remove(STEP_KEY).remove(HEARTBEAT_KEY).remove(SENT_KEY).putBoolean(RUNNING_KEY, false).commit()
        } catch (e: Throwable) {
            Log.e(TAG, "prefs clear failed", e)
        }
        val externalDir = try { context.getExternalFilesDir(null) } catch (e: Throwable) { null }
        val candidates = listOfNotNull(
            File(context.filesDir, FILE_NAME),
            File(context.cacheDir, FILE_NAME),
            externalDir?.let { File(it, FILE_NAME) },
        )
        for (file in candidates) {
            runCatching { file.delete() }
        }
    }

    /** Synchronous best-effort upload. Blocks up to ~6s. Safe to call on a dying thread. */
    fun uploadSync(context: Context, report: String) {
        val workerUrl = BuildConfig.MEDIA_WORKER_URL
        if (workerUrl.isBlank() || report.isBlank()) return
        var conn: HttpURLConnection? = null
        try {
            val url = URL(workerUrl.trimEnd('/') + "/crash")
            conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 3_000
            conn.readTimeout = 3_000
            conn.setRequestProperty("Content-Type", "text/plain; charset=utf-8")
            conn.outputStream.use { it.write(report.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code in 200..299) {
                try { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(SENT_KEY, true).commit() } catch (e: Throwable) { }
                Log.i(TAG, "crash report uploaded sync ($code)")
            } else {
                Log.w(TAG, "crash upload sync failed: HTTP $code")
            }
        } catch (e: Throwable) {
            Log.e(TAG, "crash upload sync error", e)
        } finally {
            conn?.disconnect()
        }
    }

    fun reportToServer(context: Context) {
        val ctx = context.applicationContext
        val report = lastCrash(ctx) ?: return
        if (report.isBlank()) return
        try {
            val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (prefs.getBoolean(SENT_KEY, false)) return
        } catch (e: Throwable) { }
        val workerUrl = BuildConfig.MEDIA_WORKER_URL
        if (workerUrl.isBlank()) return
        Thread {
            var conn: HttpURLConnection? = null
            try {
                val url = URL(workerUrl.trimEnd('/') + "/crash")
                conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.connectTimeout = 15_000
                conn.readTimeout = 15_000
                conn.setRequestProperty("Content-Type", "text/plain; charset=utf-8")
                conn.outputStream.use { it.write(report.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                if (code in 200..299) {
                    try { ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(SENT_KEY, true).commit() } catch (e: Throwable) { }
                    Log.i(TAG, "crash report uploaded ($code)")
                } else {
                    Log.w(TAG, "crash upload failed: HTTP $code")
                }
            } catch (e: Throwable) {
                Log.e(TAG, "crash upload error", e)
            } finally {
                conn?.disconnect()
            }
        }.apply { isDaemon = true; name = "CamiguinCrashUpload" }.start()
    }

    fun copyToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("Crash log", text))
    }
}
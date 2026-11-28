package com.sdust.erke.miuix

import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 轻量文件日志 + 崩溃捕获。
 *
 * 日志同时写入：
 *  - logcat（tag=ErkeMiuix）
 *  - 应用内部 files/logs/app.log、files/logs/crash.log
 *  - 外部应用目录 Android/data/<包名>/files/logs/（文件管理器可直接取出）
 */
object AppLog {
    const val TAG = "ErkeMiuix"
    private const val PREFS = "erke_debug"
    private const val KEY_PENDING = "pending_crash"
    private const val MAX_BYTES = 256 * 1024

    @Volatile
    private var app: Context? = null

    fun init(context: Context) {
        app = context.applicationContext
        runCatching {
            logDir(context).mkdirs()
            extLogDir(context)?.mkdirs()
        }
        i("==== AppLog initialized, app=${context.packageName} ====")
    }

    fun i(message: String) {
        Log.i(TAG, message)
        append("I", message)
    }

    fun w(message: String) {
        Log.w(TAG, message)
        append("W", message)
    }

    fun e(message: String, tr: Throwable? = null) {
        Log.e(TAG, message, tr)
        append("E", message + (tr?.let { "\n" + Log.getStackTraceString(it) } ?: ""))
    }

    private fun logDir(context: Context): File = File(context.filesDir, "logs")

    fun extLogDir(context: Context): File? =
        try {
            context.getExternalFilesDir("logs")
        } catch (_: Throwable) {
            null
        }

    fun appFile(context: Context): File = File(logDir(context), "app.log")

    fun crashFile(context: Context): File = File(logDir(context), "crash.log")

    fun crashPath(context: Context): String =
        (extLogDir(context)?.let { File(it, "crash.log").absolutePath })
            ?: crashFile(context).absolutePath

    fun logPath(context: Context): String =
        (extLogDir(context)?.let { File(it, "app.log").absolutePath })
            ?: appFile(context).absolutePath

    @Synchronized
    private fun append(level: String, message: String) {
        val context = app ?: return
        val line = "${timestamp()} [$level] [${Thread.currentThread().name}] $message\n"
        try {
            val f = appFile(context)
            if (f.length() > MAX_BYTES) f.writeText("")
            f.appendText(line)
        } catch (_: Throwable) {
        }
        try {
            extLogDir(context)?.let { dir ->
                val f = File(dir, "app.log")
                if (f.length() > MAX_BYTES) f.writeText("")
                f.appendText(line)
            }
        } catch (_: Throwable) {
        }
    }

    fun writeCrash(context: Context, thread: Thread, tr: Throwable) {
        val text = buildString {
            appendLine("===== CRASH ${timestamp()} =====")
            appendLine("thread: ${thread.name}")
            appendLine("device: ${Build.MANUFACTURER} ${Build.MODEL} / Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("app: ${context.packageName} ${versionName(context)} (${versionCode(context)})")
            appendLine("----- stack trace -----")
            appendLine(Log.getStackTraceString(tr))
        }
        try {
            logDir(context).mkdirs()
            crashFile(context).writeText(text)
        } catch (_: Throwable) {
        }
        try {
            extLogDir(context)?.let { dir ->
                dir.mkdirs()
                File(dir, "crash.log").writeText(text)
            }
        } catch (_: Throwable) {
        }
        try {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_PENDING, true).commit()
        } catch (_: Throwable) {
        }
        Log.e(TAG, text)
    }

    fun readAll(context: Context): String {
        val sb = StringBuilder()
        try {
            val crash = crashFile(context)
            if (crash.exists()) {
                sb.append("===== crash.log =====\n")
                sb.append(crash.readText())
                sb.append("\n\n")
            }
        } catch (_: Throwable) {
        }
        try {
            val f = appFile(context)
            if (f.exists()) {
                val text = f.readText()
                sb.append("===== app.log (tail) =====\n")
                sb.append(if (text.length > MAX_BYTES) text.takeLast(MAX_BYTES) else text)
            }
        } catch (_: Throwable) {
        }
        if (sb.isEmpty()) sb.append("暂无日志")
        return sb.toString()
    }

    fun hasPendingCrash(context: Context): Boolean =
        try {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_PENDING, false)
        } catch (_: Throwable) {
            false
        }

    fun clearPending(context: Context) {
        try {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_PENDING, false).apply()
        } catch (_: Throwable) {
        }
    }

    fun clear(context: Context) {
        runCatching { crashFile(context).delete() }
        runCatching { appFile(context).delete() }
        runCatching { extLogDir(context)?.listFiles()?.forEach { it.delete() } }
        clearPending(context)
        Log.i(TAG, "logs cleared")
    }

    private fun timestamp(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.CHINA).format(Date())

    private fun versionName(context: Context): String =
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
        } catch (_: Throwable) {
            "?"
        }

    private fun versionCode(context: Context): Long =
        try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= 28) info.longVersionCode
            else @Suppress("DEPRECATION") info.versionCode.toLong()
        } catch (_: Throwable) {
            -1L
        }
}

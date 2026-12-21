package com.example

import android.content.Context
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashReporter {
    private const val FILE_NAME = "last_crash_report.txt"
    private const val TAG = "AHMED_GLASS_CRASH"

    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val writer = StringWriter()
                error.printStackTrace(PrintWriter(writer))
                val report = buildString {
                    appendLine("AHMED GLASS crash report")
                    appendLine("Time: " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))
                    appendLine("Thread: " + thread.name)
                    appendLine("Android: " + android.os.Build.VERSION.RELEASE)
                    appendLine("Device: " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL)
                    appendLine()
                    append(writer.toString())
                }
                File(context.filesDir, FILE_NAME).writeText(report)
                Log.e(TAG, "Fatal crash report saved.", error)
            } catch (writeError: Throwable) {
                Log.e(TAG, "Could not save fatal crash report.", writeError)
            } finally {
                previous?.uncaughtException(thread, error)
            }
        }
    }

    fun readAndClear(context: Context): String? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return null
        return try {
            file.readText().also { file.delete() }
        } catch (_: Exception) {
            null
        }
    }
}

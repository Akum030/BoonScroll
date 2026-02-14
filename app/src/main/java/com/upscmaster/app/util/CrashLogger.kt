package com.upscmaster.app.util

import android.content.Context
import android.content.SharedPreferences
import java.io.PrintWriter
import java.io.StringWriter

object CrashLogger {
    private const val PREFS_NAME = "zenith_crash_log"
    private const val KEY_CRASH = "last_crash"
    private const val KEY_TIME = "crash_time"

    fun logCrash(context: Context, throwable: Throwable) {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val log = sw.toString()

        prefs(context).edit()
            .putString(KEY_CRASH, log)
            .putLong(KEY_TIME, System.currentTimeMillis())
            .commit()
    }

    fun getCrashLog(context: Context): String? = prefs(context).getString(KEY_CRASH, null)

    fun hasCrash(context: Context): Boolean = !getCrashLog(context).isNullOrBlank()

    fun clearCrash(context: Context) {
        prefs(context).edit().remove(KEY_CRASH).remove(KEY_TIME).commit()
    }

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}

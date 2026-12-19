package io.github.vol17a17

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Small persistent debug log for the volume panel. Writes to
 * filesDir/vol17.log (rotated at 512 KiB) and mirrors to logcat.
 */
object VolLog {
    private const val FILE_NAME = "vol17.log"
    private const val MAX_BYTES = 512L * 1024L

    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun d(tag: String, message: String) {
        Log.d("Vol17/$tag", message)
        append("D/$tag: $message")
    }

    fun i(tag: String, message: String) {
        Log.i("Vol17/$tag", message)
        append("I/$tag: $message")
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        if (throwable != null) {
            Log.e("Vol17/$tag", message, throwable)
        } else {
            Log.e("Vol17/$tag", message)
        }
        append("E/$tag: $message" + (throwable?.stackTraceToString()?.let { "\n$it" } ?: ""))
    }

    @Synchronized
    private fun append(text: String) {
        val context = appContext ?: return
        try {
            val file = File(context.filesDir, FILE_NAME)
            if (file.exists() && file.length() > MAX_BYTES) {
                val old = File(context.filesDir, "$FILE_NAME.old")
                if (old.exists()) old.delete()
                file.renameTo(old)
            }
            val time = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
            file.appendText("$time $text\n")
        } catch (_: Throwable) {
        }
    }
}

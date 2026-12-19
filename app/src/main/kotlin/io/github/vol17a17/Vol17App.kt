package io.github.vol17a17

import android.app.Application

class Vol17App : Application() {
    override fun onCreate() {
        super.onCreate()
        VolLog.init(this)
        VolLog.i("App", "process start")
        installCrashLogger()
    }

    private fun installCrashLogger() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            VolLog.e(
                "Crash",
                "thread=${thread.name} type=${throwable.javaClass.name} message=${throwable.message}",
                throwable,
            )
            previous?.uncaughtException(thread, throwable)
        }
    }
}

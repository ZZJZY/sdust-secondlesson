package com.sdust.erke.miuix

import android.app.Application

class ErkeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLog.init(this)
        Accounts.applyStartupRules(this)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                AppLog.writeCrash(this, thread, throwable)
            } catch (_: Throwable) {
            }
            previous?.uncaughtException(thread, throwable)
        }
        AppLog.i("Application ready, sdk=${android.os.Build.VERSION.SDK_INT}")
    }
}

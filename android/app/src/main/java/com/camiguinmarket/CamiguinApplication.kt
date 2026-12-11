package com.camiguinmarket

import android.app.Application

class CamiguinApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashReporter.init(this)
        CrashReporter.install(this)
        CrashReporter.startHeartbeat(this)
    }
}
package com.camiguinmarket

import android.app.Application

class CamiguinApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashReporter.init(this)
        CrashReporter.step(this, "app:onCreate")
        CrashReporter.install(this)
        CrashReporter.step(this, "app:installed handler")
        CrashReporter.startHeartbeat(this)
        CrashReporter.step(this, "app:heartbeat started")
    }
}
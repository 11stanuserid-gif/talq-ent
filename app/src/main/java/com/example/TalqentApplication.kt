package com.example

import android.app.Application
import com.example.util.CrashReporter

class TalqentApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashReporter.install(this)
    }
}

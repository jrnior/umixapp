package com.example.umix

import android.app.Application
import com.example.umix.data.FirebaseRuntime

class UmixApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseRuntime.init(this)
    }
}

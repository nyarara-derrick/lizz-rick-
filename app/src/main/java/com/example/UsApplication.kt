package com.example

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp

class UsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching {
            FirebaseApp.initializeApp(this)
        }.onFailure { ex ->
            Log.e("UsApplication", "FirebaseApp.initializeApp failed on startup", ex)
        }
    }
}

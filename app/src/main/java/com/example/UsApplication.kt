package com.example

import android.app.Application
import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp

class UsApplication : Application() {
    companion object {
        @Volatile
        private var cachedAppContext: Context? = null

        fun ensureInitialized(context: Context): Context {
            val resolved = (context as? Application)
                ?: context.applicationContext
                ?: cachedAppContext
                ?: context
            if (cachedAppContext == null || resolved is Application) {
                cachedAppContext = resolved
            }
            return resolved
        }

        fun appContextOrNull(): Context? = cachedAppContext
    }

    override fun onCreate() {
        super.onCreate()
        cachedAppContext = applicationContext ?: this
        runCatching {
            FirebaseApp.initializeApp(this)
        }.onFailure { ex ->
            Log.e("UsApplication", "FirebaseApp.initializeApp failed on startup", ex)
        }
    }
}

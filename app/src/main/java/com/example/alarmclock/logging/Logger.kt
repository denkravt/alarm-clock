package com.example.alarmclock.logging

import android.content.Context
import android.util.Log
import com.example.alarmclock.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics

object Logger {
    private var crashlytics: FirebaseCrashlytics? = null

    fun initialize(context: Context) {
        val app = FirebaseApp.initializeApp(context)
        crashlytics = if (app != null) FirebaseCrashlytics.getInstance() else null
    }

    fun d(tag: String, message: String) {
        if (BuildConfig.DEBUG) {
            Log.d(tag, message)
        }
        crashlytics?.log("$tag: $message")
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        Log.e(tag, message, throwable)
        crashlytics?.log("$tag: $message")
        if (throwable != null) {
            crashlytics?.recordException(throwable)
        }
    }

    fun recordException(throwable: Throwable) {
        crashlytics?.recordException(throwable)
    }
}

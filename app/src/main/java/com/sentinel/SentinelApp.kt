package com.sentinel

import android.app.Application
import android.util.Log

/**
 * Application class for Sentinel.
 * Handles global initialization and lifecycle management.
 */
class SentinelApp : Application() {

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Sentinel application starting")

        // Initialize any global components here
        // TensorFlow Lite and OpenCV native libraries will be loaded
        // when the DetectionEngine is initialized
    }

    override fun onTerminate() {
        Log.d(TAG, "Sentinel application terminating")
        super.onTerminate()
    }

    companion object {
        private const val TAG = "SentinelApp"
    }
}
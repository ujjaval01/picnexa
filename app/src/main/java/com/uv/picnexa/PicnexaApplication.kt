package com.uv.picnexa

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * PICNEXA Application Class
 *
 * Entry point for Hilt dependency injection.
 */
@HiltAndroidApp
class PicnexaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize any global configuration here
    }
}
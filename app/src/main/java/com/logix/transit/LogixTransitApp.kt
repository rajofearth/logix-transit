package com.logix.transit

import android.app.Application
import org.maplibre.android.MapLibre

class LogixTransitApp : Application() {
    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
    }
}

package com.tripwallet.app

import android.app.Application
import com.tripwallet.app.data.AppContainer
import com.tripwallet.app.data.DefaultAppContainer

class TripJarApp : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}


package com.tripwallet.app.data

import android.content.Context

interface AppContainer {
    val repository: AppRepository
}

class DefaultAppContainer(private val context: Context) : AppContainer {
    private val database: TripJarDatabase by lazy {
        TripJarDatabase.getDatabase(context)
    }

    override val repository: AppRepository by lazy {
        AppRepository(database)
    }
}

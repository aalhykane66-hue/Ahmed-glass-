package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.repository.GlassRepository
import com.example.data.transfer.DataTransferManager

class AhmedGlassApplication : Application() {

    val database: AppDatabase by lazy {
        AppDatabase.getInstance(this)
    }

    val repository: GlassRepository by lazy {
        GlassRepository(database.glassCompatibilityDao())
    }

    val dataTransferManager: DataTransferManager by lazy {
        DataTransferManager(database)
    }
}

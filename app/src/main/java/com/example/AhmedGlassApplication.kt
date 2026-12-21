package com.example

import android.app.Application
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.repository.GlassRepository
import com.example.data.transfer.DataTransferManager
import com.example.data.cloud.FirestoreCatalogSync
import com.example.data.cloud.FirestoreCatalogPublisher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AhmedGlassApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase by lazy {
        AppDatabase.getInstance(this)
    }

    val repository: GlassRepository by lazy {
        GlassRepository(database.glassCompatibilityDao())
    }

    val dataTransferManager: DataTransferManager by lazy {
        DataTransferManager(database)
    }

    val catalogPublisher: FirestoreCatalogPublisher by lazy {
        FirestoreCatalogPublisher(database)
    }

    override fun onCreate() {
        super.onCreate()
        CrashReporter.install(this)
        applicationScope.launch {
            try {
                FirestoreCatalogSync(database).downloadPublishedCatalog()
                    .onSuccess { downloadedModels ->
                        Log.i(
                            "AHMED_GLASS_SYNC",
                            "Cloud catalog sync completed. Downloaded $downloadedModels phone models."
                        )
                    }
                    .onFailure { error ->
                        Log.w(
                            "AHMED_GLASS_SYNC",
                            "Cloud catalog sync failed; existing local data was preserved.",
                            error
                        )
                    }
            } catch (error: Exception) {
                Log.w(
                    "AHMED_GLASS_SYNC",
                    "Cloud services are unavailable; continuing with the local database.",
                    error
                )
            }
        }
    }
}

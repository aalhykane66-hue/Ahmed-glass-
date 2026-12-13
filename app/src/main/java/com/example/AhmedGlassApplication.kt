package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.repository.GlassRepository
import com.example.data.transfer.DataTransferManager
import com.example.data.sync.SharedDatabaseSync
import com.example.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AhmedGlassApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val isFirstAdminInstall = BuildConfig.ADMIN_MODE &&
                database.glassCompatibilityDao().getAllPhonesOnce().isEmpty()
            if (!BuildConfig.ADMIN_MODE || isFirstAdminInstall) {
                SharedDatabaseSync(this@AhmedGlassApplication, database).refresh()
            }
        }
    }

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

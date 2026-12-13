package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.BuildConfig

@Database(
    entities = [CompatibilityGroupEntity::class, PhoneModelEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun glassCompatibilityDao(): GlassCompatibilityDao

    companion object {
        const val DATABASE_NAME = "ahmed_glass_db"

        /**
         * Explicit migration framework ready for future schema upgrades
         * without risking destructive fallback or shop data loss.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Reserved for future schema additions while preserving all existing records.
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): AppDatabase {
            lateinit var dbInstance: AppDatabase
            dbInstance = Room.databaseBuilder(
                appContext,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .addMigrations(MIGRATION_1_2)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        if (BuildConfig.ADMIN_MODE) {
                            CoroutineScope(Dispatchers.IO).launch {
                                val dao = dbInstance.glassCompatibilityDao()
                                val now = System.currentTimeMillis()
                                dao.insertGroupsReplace(DemoDataset.createDemoGroups(now))
                                dao.insertPhonesReplace(DemoDataset.createDemoPhones(now))
                            }
                        }
                    }
                })
                .build()
            return dbInstance
        }
    }
}

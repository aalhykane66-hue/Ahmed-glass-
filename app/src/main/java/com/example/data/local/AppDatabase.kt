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

@Database(
    entities = [CompatibilityGroupEntity::class, PhoneModelEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun glassCompatibilityDao(): GlassCompatibilityDao

    companion object {
        const val DATABASE_NAME = "ahmed_glass_db"

        // Preserve all existing rows while removing the old global unique constraint.
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS index_phone_models_identity_key")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_phone_models_identity_key ON phone_models(identity_key)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE compatibility_groups ADD COLUMN carton_number INTEGER NOT NULL DEFAULT 0")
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
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            val dao = dbInstance.glassCompatibilityDao()
                            val now = System.currentTimeMillis()
                            dao.insertGroupsReplace(DemoDataset.createDemoGroups(now))
                            dao.insertPhonesReplace(DemoDataset.createDemoPhones(now))
                        }
                    }
                })
                .build()
            return dbInstance
        }
    }
}

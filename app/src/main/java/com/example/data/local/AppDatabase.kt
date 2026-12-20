package com.example.data.local

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.example.data.transfer.DataTransferManager
import com.example.util.SearchNormalizer

@Database(
    entities = [CompatibilityGroupEntity::class, PhoneModelEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun glassCompatibilityDao(): GlassCompatibilityDao

    companion object {
        const val DATABASE_NAME = "ahmed_glass_db"
        private const val APPROVED_CARTONS_ASSET = "cartons_inventory-v2.json"
        private const val EXPECTED_MODEL_ENTRIES = 1148
        private const val EXPECTED_GROUPS = 60
        private const val SEED_PREFERENCES = "ahmed_glass_seed_state"
        private const val KEY_APPROVED_CARTONS_IMPORTED = "cartons_inventory_v2_imported"
        private const val TAG = "AhmedGlassDatabase"

        /**
         * Explicit migration framework ready for future schema upgrades
         * without risking destructive fallback or shop data loss.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS index_phone_models_identity_key")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_phone_models_identity_key ON phone_models(identity_key)")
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
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                            val preferences = appContext.getSharedPreferences(SEED_PREFERENCES, Context.MODE_PRIVATE)
                            if (preferences.getBoolean(KEY_APPROVED_CARTONS_IMPORTED, false)) return@launch

                            try {
                                val dao = dbInstance.glassCompatibilityDao()
                                // Rebuild identity/search keys using the current normalizer.
                                // The plus sign is significant in model names such as Redmi K40 Pro+.
                                dao.getAllPhonesOnce().forEach { phone ->
                                    val refreshed = phone.copy(
                                        normalizedBrand = SearchNormalizer.normalizeSpaced(phone.brand),
                                        normalizedModel = SearchNormalizer.normalizeSpaced(phone.modelName),
                                        identityKey = SearchNormalizer.buildIdentityKey(phone.brand, phone.modelName),
                                        searchBlob = SearchNormalizer.buildSearchBlob(phone.brand, phone.modelName, phone.aliases)
                                    )
                                    if (refreshed != phone) dao.updatePhone(refreshed)
                                }

                                val transferManager = DataTransferManager(dbInstance)
                                val preview = appContext.assets.open(APPROVED_CARTONS_ASSET).use { input ->
                                    transferManager.parseAndValidateJson(input).getOrThrow()
                                }
                                require(preview.invalidRows.isEmpty()) {
                                    "Approved cartons JSON contains ${preview.invalidRows.size} invalid rows."
                                }
                                require(preview.totalRowsRead == EXPECTED_MODEL_ENTRIES) {
                                    "Expected $EXPECTED_MODEL_ENTRIES model entries, found ${preview.totalRowsRead}."
                                }
                                require(preview.standaloneGroups.size == EXPECTED_GROUPS) {
                                    "Expected $EXPECTED_GROUPS compatibility groups, found ${preview.standaloneGroups.size}."
                                }

                                // The user approved this inventory as the complete replacement for the old database.
                                // Clear and import inside one Room transaction so a failed import rolls back safely.
                                val result = transferManager.commitImport(
                                    preview,
                                    DuplicateStrategy.SKIP,
                                    replaceExisting = true
                                ).getOrThrow()
                                require(result.invalidCount == 0) { "Import reported ${result.invalidCount} invalid rows." }
                                preferences.edit().putBoolean(KEY_APPROVED_CARTONS_IMPORTED, true).apply()
                                Log.i(TAG, "Approved cartons imported: ${result.insertedModels} added, ${result.skippedDuplicates} already present, ${result.createdGroups} groups created.")
                            } catch (error: Exception) {
                                Log.e(TAG, "Could not import approved cartons inventory. The import flag remains unset so it can retry on next launch.", error)
                            }
                        }
                    }
                })
                .build()
            return dbInstance
        }
    }
}

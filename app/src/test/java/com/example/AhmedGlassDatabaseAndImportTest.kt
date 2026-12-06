package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.DuplicateStrategy
import com.example.data.repository.GlassRepository
import com.example.data.transfer.DataTransferManager
import com.example.util.SearchNormalizer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AhmedGlassDatabaseAndImportTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: GlassRepository
    private lateinit var transferManager: DataTransferManager

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = GlassRepository(db.glassCompatibilityDao())
        transferManager = DataTransferManager(db)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `search normalizer handles arabic letters spaces and case`() {
        assertEquals(
            SearchNormalizer.normalizeCompact("Galaxy  A54-5G"),
            SearchNormalizer.normalizeCompact("galaxy a54 5g")
        )
        assertEquals(
            SearchNormalizer.normalizeCompact("أحمد جلاس ١٢"),
            SearchNormalizer.normalizeCompact("احمد جلاس 12")
        )
    }

    @Test
    fun `repository prevents duplicate models and finds compatible siblings`() = runBlocking {
        val groupId = repository.saveGroup(
            existingId = null,
            code = "G-TEST-1",
            name = "مجموعة اختبار",
            screenSizeInch = "6.5",
            dimensionsMm = "155x72",
            glassShape = "مسطح",
            notes = ""
        ).getOrThrow()

        val firstPhone = repository.savePhone(
            existingId = null,
            brand = "Samsung",
            modelName = "Galaxy Test A1",
            aliases = "تست 1, A1",
            groupId = groupId,
            isVerified = true,
            verificationNote = "مجرب"
        )
        assertTrue(firstPhone.isSuccess)

        val duplicate = repository.savePhone(
            existingId = null,
            brand = "samsung",
            modelName = "galaxy-test a1",
            aliases = "",
            groupId = groupId,
            isVerified = false,
            verificationNote = ""
        )
        assertTrue(duplicate.isFailure)

        val searchResults = repository.searchPhones("تست1").first()
        assertEquals(1, searchResults.size)
        assertEquals("G-TEST-1", searchResults.first().group?.code)
    }

    @Test
    fun `csv import validates rows detects duplicates and exports backup cleanly`() = runBlocking {
        val csv = """
            brand,model_name,aliases,group_code,group_name,verified
            Xiaomi,Redmi Test 10,ريدمي 10,X-10,مجموعة 10,true
            Xiaomi,Redmi Test 10,ريدمي 10,X-10,مجموعة 10,true
            ,Missing Brand,,X-10,مجموعة 10,false
            Realme,Realme Test 11,ريلمي 11,,,true
        """.trimIndent()

        val preview = transferManager.parseAndValidateCsv(
            ByteArrayInputStream(csv.toByteArray(Charsets.UTF_8))
        ).getOrThrow()

        assertEquals(2, preview.newModels.size)
        assertEquals(1, preview.duplicateInFileCount)
        assertEquals(1, preview.invalidRows.size)

        val execution = transferManager.commitImport(preview, DuplicateStrategy.SKIP).getOrThrow()
        assertEquals(2, execution.insertedModels)
        assertEquals(1, execution.createdGroups)

        val stats = repository.observeStats().first()
        assertEquals(2, stats.totalModels)
        // Only Xiaomi had a group_code; Realme had empty group_code so verified was forced false!
        assertEquals(1, stats.verifiedModels)
        assertEquals(1, stats.unverifiedModels)

        val backupBytes = ByteArrayOutputStream()
        val backupCounts = transferManager.exportFullBackup(backupBytes).getOrThrow()
        assertEquals(1 to 2, backupCounts)

        val parsedBackup = transferManager.parseAndValidateBackup(
            ByteArrayInputStream(backupBytes.toByteArray())
        ).getOrThrow()
        assertNotNull(parsedBackup)
        assertEquals(2, parsedBackup.modelCount)
        assertEquals(1, parsedBackup.groupCount)
    }
}

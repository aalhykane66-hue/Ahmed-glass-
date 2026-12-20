package com.example.data.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.sqlite.db.SimpleSQLiteQuery
import com.example.data.local.CompatibilityGroupEntity
import com.example.data.local.DatabaseStats
import com.example.data.local.DemoDataset
import com.example.data.local.GlassCompatibilityDao
import com.example.data.local.GroupWithCounts
import com.example.data.local.PhoneModelEntity
import com.example.data.local.PhoneWithGroup
import com.example.data.local.VerificationFilter
import com.example.util.SearchNormalizer
import kotlinx.coroutines.flow.Flow

class GlassRepository(
    private val dao: GlassCompatibilityDao
) {

    fun observeStats(): Flow<DatabaseStats> = dao.observeStats()

    fun observeDistinctBrands(): Flow<List<String>> = dao.observeDistinctBrands()

    fun observePhoneWithGroup(phoneId: Long): Flow<PhoneWithGroup?> =
        dao.observePhoneWithGroup(phoneId)

    fun observePhonesInGroup(groupId: Long): Flow<List<PhoneModelEntity>> =
        dao.observePhonesInGroup(groupId)

    fun observeGroupById(groupId: Long): Flow<CompatibilityGroupEntity?> =
        dao.observeGroupById(groupId)

    fun searchPhones(
        query: String,
        brandFilter: String? = null,
        verificationFilter: VerificationFilter = VerificationFilter.ALL,
        limit: Int = 2000
    ): Flow<List<PhoneWithGroup>> {
        val tokens = SearchNormalizer.tokenizeQuery(query)
        val whereClauses = mutableListOf<String>()
        val args = mutableListOf<Any>()

        for (token in tokens) {
            whereClauses.add("search_blob LIKE '%' || ? || '%'")
            args.add(token)
        }

        if (!brandFilter.isNullOrBlank()) {
            whereClauses.add("normalized_brand = ?")
            args.add(SearchNormalizer.normalizeSpaced(brandFilter))
        }

        when (verificationFilter) {
            VerificationFilter.ALL -> Unit
            VerificationFilter.VERIFIED_ONLY ->
                whereClauses.add("(group_id IS NOT NULL AND is_verified = 1)")
            VerificationFilter.UNVERIFIED_ONLY ->
                whereClauses.add("(group_id IS NULL OR is_verified = 0)")
            VerificationFilter.UNASSIGNED_ONLY ->
                whereClauses.add("group_id IS NULL")
        }

        val whereSql = if (whereClauses.isEmpty()) "" else "WHERE ${whereClauses.joinToString(" AND ")}"
        val sql = """
            SELECT * FROM phone_models
            $whereSql
            ORDER BY is_demo ASC, is_verified DESC, brand ASC, model_name ASC
            LIMIT ?
        """.trimIndent()
        args.add(limit)

        return dao.searchPhonesRaw(SimpleSQLiteQuery(sql, args.toTypedArray()))
    }

    fun searchGroups(
        query: String,
        limit: Int = 150
    ): Flow<List<GroupWithCounts>> {
        val tokens = SearchNormalizer.tokenizeQuery(query)
        val whereClauses = mutableListOf<String>()
        val args = mutableListOf<Any>()

        for (token in tokens) {
            whereClauses.add("g.search_blob LIKE '%' || ? || '%'")
            args.add(token)
        }

        val whereSql = if (whereClauses.isEmpty()) "" else "WHERE ${whereClauses.joinToString(" AND ")}"
        val sql = """
            SELECT g.*,
                   COUNT(p.id) AS total_phones,
                   COALESCE(SUM(CASE WHEN p.id IS NOT NULL AND p.is_verified = 1 THEN 1 ELSE 0 END), 0) AS verified_phones,
                   COALESCE(SUM(CASE WHEN p.id IS NOT NULL AND p.is_verified = 0 THEN 1 ELSE 0 END), 0) AS unverified_phones
            FROM compatibility_groups g
            LEFT JOIN phone_models p ON p.group_id = g.id
            $whereSql
            GROUP BY g.id
            ORDER BY g.is_demo ASC, total_phones DESC, g.code ASC
            LIMIT ?
        """.trimIndent()
        args.add(limit)

        return dao.searchGroupsWithCountsRaw(SimpleSQLiteQuery(sql, args.toTypedArray()))
    }

    suspend fun findDuplicatePhone(
        brand: String,
        modelName: String,
        groupId: Long?,
        excludeId: Long? = null
    ): PhoneModelEntity? {
        val key = SearchNormalizer.buildIdentityKey(brand, modelName)
        if (key == "::") return null
        return dao.getOtherPhoneByIdentityKeyAndGroup(key, groupId, excludeId ?: -1L)
    }

    suspend fun findDuplicateGroup(code: String, excludeId: Long? = null): CompatibilityGroupEntity? {
        val normCode = SearchNormalizer.normalizeCompact(code)
        if (normCode.isEmpty()) return null
        val existing = dao.getGroupByNormalizedCode(normCode) ?: return null
        return if (excludeId != null && existing.id == excludeId) null else existing
    }

    suspend fun savePhone(
        existingId: Long? = null,
        brand: String,
        modelName: String,
        aliases: String,
        groupId: Long?,
        isVerified: Boolean,
        verificationNote: String
    ): Result<Long> {
        val cleanBrand = brand.trim()
        val cleanModel = modelName.trim()
        val cleanAliases = aliases.trim()
        val cleanNote = verificationNote.trim()

        if (cleanBrand.isEmpty() || cleanModel.isEmpty()) {
            return Result.failure(IllegalArgumentException("يرجى إدخال الشركة المصنعة واسم الموديل."))
        }

        val identityKey = SearchNormalizer.buildIdentityKey(cleanBrand, cleanModel)
        val duplicate = dao.getOtherPhoneByIdentityKeyAndGroup(identityKey, groupId, existingId ?: -1L)
        if (duplicate != null) {
            return Result.failure(IllegalStateException("يوجد موديل مطابق مسجل مسبقاً في مجموعة التوافق نفسها."))
        }
        val effectiveVerified = if (groupId == null) false else isVerified
        val now = System.currentTimeMillis()
        val blob = SearchNormalizer.buildSearchBlob(cleanBrand, cleanModel, cleanAliases)

        return try {
            if (existingId == null) {
                val entity = PhoneModelEntity(
                    brand = cleanBrand,
                    normalizedBrand = SearchNormalizer.normalizeSpaced(cleanBrand),
                    modelName = cleanModel,
                    normalizedModel = SearchNormalizer.normalizeSpaced(cleanModel),
                    aliases = cleanAliases,
                    identityKey = identityKey,
                    searchBlob = blob,
                    groupId = groupId,
                    isVerified = effectiveVerified,
                    verificationNote = cleanNote,
                    isDemo = false,
                    createdAt = now,
                    updatedAt = now
                )
                val insertedId = dao.insertPhone(entity)
                Result.success(insertedId)
            } else {
                val current = dao.getPhoneWithGroup(existingId)?.phone
                    ?: return Result.failure(IllegalStateException("تعذر العثور على الموديل المطلوب تعديله."))
                val updated = current.copy(
                    brand = cleanBrand,
                    normalizedBrand = SearchNormalizer.normalizeSpaced(cleanBrand),
                    modelName = cleanModel,
                    normalizedModel = SearchNormalizer.normalizeSpaced(cleanModel),
                    aliases = cleanAliases,
                    identityKey = identityKey,
                    searchBlob = blob,
                    groupId = groupId,
                    isVerified = effectiveVerified,
                    verificationNote = cleanNote,
                    isDemo = false,
                    updatedAt = now
                )
                dao.updatePhone(updated)
                Result.success(existingId)
            }
        } catch (_: SQLiteConstraintException) {
            Result.failure(IllegalStateException("يوجد موديل مطابق مسجل مسبقاً في قاعدة البيانات."))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("حدث خطأ أثناء حفظ الموديل: ${e.localizedMessage ?: "خطأ غير معروف"}"))
        }
    }

    suspend fun togglePhoneVerification(phoneId: Long): Result<Unit> {
        return try {
            val current = dao.getPhoneWithGroup(phoneId)?.phone
                ?: return Result.failure(IllegalStateException("الموديل غير موجود."))
            if (current.groupId == null) {
                return Result.failure(IllegalStateException("لا يمكن تأكيد التوافق قبل ربط الموديل بمجموعة توافق."))
            }
            dao.updatePhone(
                current.copy(
                    isVerified = !current.isVerified,
                    updatedAt = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("تعذر تحديث حالة التحقق: ${e.localizedMessage}"))
        }
    }

    suspend fun deletePhone(phoneId: Long): Result<Unit> {
        return try {
            dao.deletePhoneById(phoneId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("تعذر حذف الموديل: ${e.localizedMessage}"))
        }
    }

    suspend fun saveGroup(
        existingId: Long? = null,
        code: String,
        name: String,
        screenSizeInch: String,
        dimensionsMm: String,
        glassShape: String,
        notes: String
    ): Result<Long> {
        val cleanCode = code.trim()
        val cleanName = name.trim()
        if (cleanCode.isEmpty() || cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("يرجى إدخال كود المجموعة واسمها."))
        }

        val normCode = SearchNormalizer.normalizeCompact(cleanCode)
        val duplicate = dao.getGroupByNormalizedCode(normCode)
        if (duplicate != null && duplicate.id != existingId) {
            return Result.failure(IllegalStateException("كود المجموعة «${duplicate.code}» مستخدم بالفعل."))
        }

        val now = System.currentTimeMillis()
        val cleanSize = screenSizeInch.trim()
        val cleanDim = dimensionsMm.trim()
        val cleanShape = glassShape.trim()
        val cleanNotes = notes.trim()
        val blob = SearchNormalizer.buildSearchBlob(
            cleanCode,
            cleanName,
            "$cleanSize $cleanDim $cleanShape"
        )

        return try {
            if (existingId == null) {
                val entity = CompatibilityGroupEntity(
                    code = cleanCode,
                    normalizedCode = normCode,
                    name = cleanName,
                    normalizedName = SearchNormalizer.normalizeSpaced(cleanName),
                    screenSizeInch = cleanSize,
                    dimensionsMm = cleanDim,
                    glassShape = cleanShape,
                    notes = cleanNotes,
                    searchBlob = blob,
                    isDemo = false,
                    createdAt = now,
                    updatedAt = now
                )
                val id = dao.insertGroup(entity)
                Result.success(id)
            } else {
                val current = dao.getGroupById(existingId)
                    ?: return Result.failure(IllegalStateException("المجموعة غير موجودة."))
                dao.updateGroup(
                    current.copy(
                        code = cleanCode,
                        normalizedCode = normCode,
                        name = cleanName,
                        normalizedName = SearchNormalizer.normalizeSpaced(cleanName),
                        screenSizeInch = cleanSize,
                        dimensionsMm = cleanDim,
                        glassShape = cleanShape,
                        notes = cleanNotes,
                        searchBlob = blob,
                        isDemo = false,
                        updatedAt = now
                    )
                )
                Result.success(existingId)
            }
        } catch (_: SQLiteConstraintException) {
            Result.failure(IllegalStateException("كود المجموعة مسجل مسبقاً."))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("حدث خطأ أثناء حفظ المجموعة: ${e.localizedMessage ?: "خطأ غير معروف"}"))
        }
    }

    suspend fun deleteGroupSafely(groupId: Long): Result<Unit> {
        return try {
            dao.deleteGroupSafely(groupId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("تعذر حذف المجموعة: ${e.localizedMessage}"))
        }
    }

    suspend fun clearAllData(): Result<Unit> {
        return try {
            dao.clearAllData()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("تعذر حذف جميع البيانات: ${e.localizedMessage}"))
        }
    }

    suspend fun clearDemoData(): Result<Unit> {
        return try {
            dao.clearDemoData()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("تعذر حذف البيانات التجريبية: ${e.localizedMessage}"))
        }
    }

    suspend fun restoreDemoDataIfEmpty(): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val groups = DemoDataset.createDemoGroups(now)
            for (group in groups) {
                if (dao.getGroupByNormalizedCode(group.normalizedCode) == null) {
                    dao.insertGroup(group.copy(id = 0))
                }
            }
            val groupMap = dao.getAllGroupsOnce().associateBy { it.normalizedCode }
            val demoGroupCodes = mapOf(1L to "demo61n", 2L to "demo66p", 3L to "demo67c")
            for (phone in DemoDataset.createDemoPhones(now)) {
                if (dao.getPhoneByIdentityKey(phone.identityKey) == null) {
                    val mappedGroupId = phone.groupId?.let { oldId ->
                        demoGroupCodes[oldId]?.let { code -> groupMap[code]?.id }
                    }
                    dao.insertPhone(phone.copy(id = 0, groupId = mappedGroupId))
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("تعذر استعادة البيانات التجريبية: ${e.localizedMessage}"))
        }
    }
}

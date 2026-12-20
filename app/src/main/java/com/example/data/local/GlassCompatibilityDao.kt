package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow

@Dao
interface GlassCompatibilityDao {

    @Transaction
    @RawQuery(observedEntities = [PhoneModelEntity::class, CompatibilityGroupEntity::class])
    fun searchPhonesRaw(query: SupportSQLiteQuery): Flow<List<PhoneWithGroup>>

    @Transaction
    @Query("SELECT * FROM phone_models WHERE id = :phoneId LIMIT 1")
    fun observePhoneWithGroup(phoneId: Long): Flow<PhoneWithGroup?>

    @Transaction
    @Query("SELECT * FROM phone_models WHERE id = :phoneId LIMIT 1")
    suspend fun getPhoneWithGroup(phoneId: Long): PhoneWithGroup?

    @Transaction
    @Query(
        """
        SELECT * FROM phone_models
        WHERE group_id = :groupId
        ORDER BY is_verified DESC, brand ASC, model_name ASC
        """
    )
    fun observePhonesInGroup(groupId: Long): Flow<List<PhoneModelEntity>>

    @Query("SELECT * FROM phone_models ORDER BY brand ASC, model_name ASC")
    suspend fun getAllPhonesOnce(): List<PhoneModelEntity>

    @Query("SELECT * FROM compatibility_groups ORDER BY code ASC")
    suspend fun getAllGroupsOnce(): List<CompatibilityGroupEntity>

    @Query("SELECT * FROM compatibility_groups WHERE id = :groupId LIMIT 1")
    fun observeGroupById(groupId: Long): Flow<CompatibilityGroupEntity?>

    @Query("SELECT * FROM compatibility_groups WHERE id = :groupId LIMIT 1")
    suspend fun getGroupById(groupId: Long): CompatibilityGroupEntity?

    @Query("SELECT * FROM compatibility_groups WHERE normalized_code = :normalizedCode LIMIT 1")
    suspend fun getGroupByNormalizedCode(normalizedCode: String): CompatibilityGroupEntity?

    @Query("SELECT * FROM phone_models WHERE identity_key = :identityKey LIMIT 1")
    suspend fun getPhoneByIdentityKey(identityKey: String): PhoneModelEntity?

    @Query("SELECT * FROM phone_models WHERE identity_key = :identityKey AND group_id IS :groupId LIMIT 1")
    suspend fun getPhoneByIdentityKeyAndGroup(identityKey: String, groupId: Long?): PhoneModelEntity?

    @Query("SELECT * FROM phone_models WHERE identity_key = :identityKey AND group_id IS :groupId AND id != :excludeId LIMIT 1")
    suspend fun getOtherPhoneByIdentityKeyAndGroup(
        identityKey: String,
        groupId: Long?,
        excludeId: Long
    ): PhoneModelEntity?

    @Query("SELECT DISTINCT brand FROM phone_models ORDER BY brand ASC LIMIT 100")
    fun observeDistinctBrands(): Flow<List<String>>

    @RawQuery(observedEntities = [CompatibilityGroupEntity::class, PhoneModelEntity::class])
    fun searchGroupsWithCountsRaw(query: SupportSQLiteQuery): Flow<List<GroupWithCounts>>

    @Query(
        """
        SELECT 
            (SELECT COUNT(DISTINCT identity_key) FROM phone_models) AS total_models,
            (SELECT COUNT(*) FROM compatibility_groups) AS total_groups,
            (SELECT COUNT(DISTINCT identity_key) FROM phone_models WHERE group_id IS NOT NULL AND is_verified = 1) AS verified_models,
            (SELECT COUNT(DISTINCT identity_key) FROM phone_models WHERE group_id IS NULL OR is_verified = 0) AS unverified_models,
            (SELECT COUNT(DISTINCT identity_key) FROM phone_models WHERE group_id IS NULL) AS unassigned_models,
            (SELECT COUNT(DISTINCT identity_key) FROM phone_models WHERE is_demo = 1) AS demo_models,
            (SELECT COUNT(*) FROM compatibility_groups WHERE is_demo = 1) AS demo_groups
        """
    )
    fun observeStats(): Flow<DatabaseStats>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGroup(group: CompatibilityGroupEntity): Long

    @Update
    suspend fun updateGroup(group: CompatibilityGroupEntity)

    @Query("DELETE FROM compatibility_groups WHERE id = :groupId")
    suspend fun deleteGroupById(groupId: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPhone(phone: PhoneModelEntity): Long

    @Update
    suspend fun updatePhone(phone: PhoneModelEntity)

    @Query("DELETE FROM phone_models WHERE id = :phoneId")
    suspend fun deletePhoneById(phoneId: Long)

    @Query("UPDATE phone_models SET group_id = NULL, is_verified = 0, updated_at = :now WHERE group_id = :groupId")
    suspend fun unlinkPhonesFromGroup(groupId: Long, now: Long = System.currentTimeMillis())

    @Transaction
    suspend fun deleteGroupSafely(groupId: Long) {
        unlinkPhonesFromGroup(groupId)
        deleteGroupById(groupId)
    }

    @Query("DELETE FROM phone_models WHERE is_demo = 1")
    suspend fun deleteDemoPhones()

    @Query("DELETE FROM compatibility_groups WHERE is_demo = 1")
    suspend fun deleteDemoGroups()

    @Transaction
    suspend fun clearDemoData() {
        deleteDemoPhones()
        deleteDemoGroups()
    }

    @Query("DELETE FROM phone_models")
    suspend fun deleteAllPhones()

    @Query("DELETE FROM compatibility_groups")
    suspend fun deleteAllGroups()

    @Transaction
    suspend fun clearAllData() {
        deleteAllPhones()
        deleteAllGroups()
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroupsReplace(groups: List<CompatibilityGroupEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhonesReplace(phones: List<PhoneModelEntity>)

    @Transaction
    suspend fun replaceAllDatabaseData(
        groups: List<CompatibilityGroupEntity>,
        phones: List<PhoneModelEntity>
    ) {
        deleteAllPhones()
        deleteAllGroups()
        if (groups.isNotEmpty()) {
            insertGroupsReplace(groups)
        }
        if (phones.isNotEmpty()) {
            insertPhonesReplace(phones)
        }
    }
}

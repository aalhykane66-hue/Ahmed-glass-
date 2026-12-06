package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Relation

data class PhoneWithGroup(
    @Embedded val phone: PhoneModelEntity,
    @Relation(
        parentColumn = "group_id",
        entityColumn = "id"
    )
    val group: CompatibilityGroupEntity?
)

data class GroupWithCounts(
    @Embedded val group: CompatibilityGroupEntity,
    @ColumnInfo(name = "total_phones")
    val totalPhones: Int,
    @ColumnInfo(name = "verified_phones")
    val verifiedPhones: Int,
    @ColumnInfo(name = "unverified_phones")
    val unverifiedPhones: Int
)

data class DatabaseStats(
    @ColumnInfo(name = "total_models")
    val totalModels: Int = 0,
    @ColumnInfo(name = "total_groups")
    val totalGroups: Int = 0,
    @ColumnInfo(name = "verified_models")
    val verifiedModels: Int = 0,
    @ColumnInfo(name = "unverified_models")
    val unverifiedModels: Int = 0,
    @ColumnInfo(name = "unassigned_models")
    val unassignedModels: Int = 0,
    @ColumnInfo(name = "demo_models")
    val demoModels: Int = 0,
    @ColumnInfo(name = "demo_groups")
    val demoGroups: Int = 0
)

enum class VerificationFilter {
    ALL,
    VERIFIED_ONLY,
    UNVERIFIED_ONLY,
    UNASSIGNED_ONLY
}

enum class DuplicateStrategy {
    SKIP,
    UPDATE
}

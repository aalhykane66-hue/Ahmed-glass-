package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "phone_models",
    foreignKeys = [
        ForeignKey(
            entity = CompatibilityGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["group_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        // A model may have several independent carton/group memberships.
        Index(value = ["identity_key"]),
        Index(value = ["normalized_brand"]),
        Index(value = ["normalized_model"]),
        Index(value = ["group_id"]),
        Index(value = ["is_verified"]),
        Index(value = ["search_blob"])
    ]
)
data class PhoneModelEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val brand: String,
    @ColumnInfo(name = "normalized_brand")
    val normalizedBrand: String,
    @ColumnInfo(name = "model_name")
    val modelName: String,
    @ColumnInfo(name = "normalized_model")
    val normalizedModel: String,
    val aliases: String = "",
    @ColumnInfo(name = "identity_key")
    val identityKey: String,
    @ColumnInfo(name = "search_blob")
    val searchBlob: String,
    @ColumnInfo(name = "group_id")
    val groupId: Long? = null,
    @ColumnInfo(name = "is_verified")
    val isVerified: Boolean = false,
    @ColumnInfo(name = "verification_note")
    val verificationNote: String = "",
    @ColumnInfo(name = "is_demo")
    val isDemo: Boolean = false,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "compatibility_groups",
    indices = [
        Index(value = ["normalized_code"], unique = true),
        Index(value = ["normalized_name"]),
        Index(value = ["search_blob"])
    ]
)
data class CompatibilityGroupEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val code: String,
    @ColumnInfo(name = "carton_number", defaultValue = "0")
    val cartonNumber: Int = 0,
    @ColumnInfo(name = "normalized_code")
    val normalizedCode: String,
    val name: String,
    @ColumnInfo(name = "normalized_name")
    val normalizedName: String,
    @ColumnInfo(name = "screen_size_inch")
    val screenSizeInch: String = "",
    @ColumnInfo(name = "dimensions_mm")
    val dimensionsMm: String = "",
    @ColumnInfo(name = "glass_shape")
    val glassShape: String = "",
    val notes: String = "",
    @ColumnInfo(name = "search_blob")
    val searchBlob: String,
    @ColumnInfo(name = "is_demo")
    val isDemo: Boolean = false,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

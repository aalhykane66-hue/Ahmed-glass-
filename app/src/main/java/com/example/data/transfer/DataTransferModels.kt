package com.example.data.transfer

import com.example.data.local.CompatibilityGroupEntity
import com.example.data.local.PhoneModelEntity

enum class ImportFormat {
    CSV,
    JSON
}

data class ParsedGroupInput(
    val code: String,
    val name: String,
    val cartonNumber: Int = 0,
    val screenSizeInch: String = "",
    val dimensionsMm: String = "",
    val glassShape: String = "",
    val notes: String = "",
    val isDemo: Boolean = false
)

data class ParsedPhoneInput(
    val rowNumber: Int,
    val brand: String,
    val modelName: String,
    val aliases: String = "",
    val groupCode: String = "",
    val groupName: String = "",
    val cartonNumber: Int = 0,
    val screenSizeInch: String = "",
    val dimensionsMm: String = "",
    val glassShape: String = "",
    val isVerified: Boolean = false,
    val verificationNote: String = "",
    val isDemo: Boolean = false
)

data class ImportValidationError(
    val rowNumber: Int,
    val reason: String
)

data class ImportPreview(
    val format: ImportFormat,
    val totalRowsRead: Int,
    val newModels: List<ParsedPhoneInput>,
    val duplicateExistingModels: List<ParsedPhoneInput>,
    val duplicateInFileCount: Int,
    val standaloneGroups: List<ParsedGroupInput>,
    val invalidRows: List<ImportValidationError>
) {
    val hasValidRecords: Boolean
        get() = newModels.isNotEmpty() || duplicateExistingModels.isNotEmpty() || standaloneGroups.isNotEmpty()
}

data class ImportExecutionResult(
    val insertedModels: Int,
    val updatedModels: Int,
    val skippedDuplicates: Int,
    val createdGroups: Int,
    val invalidCount: Int
)

data class BackupPreview(
    val schemaVersion: Int,
    val createdAt: Long,
    val groupCount: Int,
    val modelCount: Int,
    val verifiedCount: Int,
    val groups: List<CompatibilityGroupEntity>,
    val phones: List<PhoneModelEntity>
)

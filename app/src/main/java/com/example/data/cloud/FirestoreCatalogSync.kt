package com.example.data.cloud

import com.example.data.local.AppDatabase
import com.example.data.local.CompatibilityGroupEntity
import com.example.data.local.PhoneModelEntity
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Downloads the published read-only catalog into Room.
 *
 * Firestore document IDs must be the numeric Room IDs. Collections:
 * - compatibility_groups
 * - phone_models
 *
 * A failed or empty download never erases the local database.
 */
class FirestoreCatalogSync(
    private val database: AppDatabase,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    suspend fun downloadPublishedCatalog(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val groupsSnapshot = Tasks.await(
                firestore.collection("compatibility_groups").get()
            )
            val phonesSnapshot = Tasks.await(
                firestore.collection("phone_models").get()
            )

            val groups = groupsSnapshot.documents.mapNotNull { document ->
                val id = document.id.toLongOrNull() ?: return@mapNotNull null
                val data = document.data ?: return@mapNotNull null
                CompatibilityGroupEntity(
                    id = id,
                    code = data.string("code"),
                    normalizedCode = data.string("normalized_code"),
                    name = data.string("name"),
                    normalizedName = data.string("normalized_name"),
                    screenSizeInch = data.string("screen_size_inch"),
                    dimensionsMm = data.string("dimensions_mm"),
                    glassShape = data.string("glass_shape"),
                    notes = data.string("notes"),
                    searchBlob = data.string("search_blob"),
                    isDemo = false,
                    createdAt = data.long("created_at"),
                    updatedAt = data.long("updated_at")
                )
            }

            val phones = phonesSnapshot.documents.mapNotNull { document ->
                val id = document.id.toLongOrNull() ?: return@mapNotNull null
                val data = document.data ?: return@mapNotNull null
                PhoneModelEntity(
                    id = id,
                    brand = data.string("brand"),
                    normalizedBrand = data.string("normalized_brand"),
                    modelName = data.string("model_name"),
                    normalizedModel = data.string("normalized_model"),
                    aliases = data.string("aliases"),
                    identityKey = data.string("identity_key"),
                    searchBlob = data.string("search_blob"),
                    groupId = data["group_id"].asLongOrNull(),
                    isVerified = data["is_verified"] as? Boolean ?: false,
                    verificationNote = data.string("verification_note"),
                    isDemo = false,
                    createdAt = data.long("created_at"),
                    updatedAt = data.long("updated_at")
                )
            }

            require(groups.size >= 44 && phones.isNotEmpty()) {
                "Firestore catalog is incomplete (" + groups.size + " compatibility groups, " + phones.size + " models); expected at least 44 groups (one or more per carton) and at least one model; local database was not changed."
            }
            require(groupsSnapshot.documents.size == groups.size && phonesSnapshot.documents.size == phones.size) {
                "Firestore catalog contains malformed documents; local database was not changed."
            }
            require(groups.map { it.id }.distinct().size == groups.size) {
                "Firestore catalog contains duplicate compatibility-group IDs; local database was not changed."
            }
            require(groups.all { it.code.isNotBlank() && it.name.isNotBlank() && it.normalizedCode.isNotBlank() }) {
                "Firestore catalog contains an incomplete compatibility group; local database was not changed."
            }
            val validGroupIds = groups.map { it.id }.toHashSet()
            require(phones.all { phone -> phone.groupId != null && phone.groupId in validGroupIds && phone.isVerified }) {
                "Every catalog model must be verified and linked to exactly one existing compatibility group; local database was not changed."
            }
            require(phones.map { it.identityKey + "::" + it.groupId }.distinct().size == phones.size) {
                "Firestore catalog contains duplicate model entries inside the same compatibility group; local database was not changed."
            }

            database.glassCompatibilityDao().replaceAllDatabaseData(groups, phones)
            phones.size
        }
    }

    private fun Map<String, Any>.string(key: String): String =
        this[key] as? String ?: ""

    private fun Map<String, Any>.long(key: String): Long =
        (this[key] as? Number)?.toLong() ?: 0L

    private fun Any?.asLongOrNull(): Long? = (this as? Number)?.toLong()
}

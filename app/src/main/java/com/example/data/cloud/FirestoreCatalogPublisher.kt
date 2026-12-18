package com.example.data.cloud

import com.example.data.local.AppDatabase
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Publishes the complete local catalog. Call only after checking the signed-in
 * Firebase Authentication UID against the configured admin UID.
 */
class FirestoreCatalogPublisher(
    private val database: AppDatabase,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    suspend fun publishCatalog(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val dao = database.glassCompatibilityDao()
            val groups = dao.getAllGroupsOnce().filterNot { it.isDemo }
            val phones = dao.getAllPhonesOnce().filterNot { it.isDemo }

            require(groups.isNotEmpty() && phones.isNotEmpty()) {
                "Local catalog is empty; refusing to publish an empty catalog."
            }

            publishCollection(
                collectionName = "compatibility_groups",
                documents = groups.associate { g ->
                    g.id.toString() to mapOf(
                        "code" to g.code,
                        "carton_number" to g.cartonNumber,
                        "normalized_code" to g.normalizedCode,
                        "name" to g.name,
                        "normalized_name" to g.normalizedName,
                        "screen_size_inch" to g.screenSizeInch,
                        "dimensions_mm" to g.dimensionsMm,
                        "glass_shape" to g.glassShape,
                        "notes" to g.notes,
                        "search_blob" to g.searchBlob,
                        "created_at" to g.createdAt,
                        "updated_at" to g.updatedAt
                    )
                }
            )

            publishCollection(
                collectionName = "phone_models",
                documents = phones.associate { p ->
                    p.id.toString() to mapOf(
                        "brand" to p.brand,
                        "normalized_brand" to p.normalizedBrand,
                        "model_name" to p.modelName,
                        "normalized_model" to p.normalizedModel,
                        "aliases" to p.aliases,
                        "identity_key" to p.identityKey,
                        "search_blob" to p.searchBlob,
                        "group_id" to p.groupId,
                        "is_verified" to p.isVerified,
                        "verification_note" to p.verificationNote,
                        "created_at" to p.createdAt,
                        "updated_at" to p.updatedAt
                    )
                }
            )
            phones.size
        }
    }

    private fun publishCollection(
        collectionName: String,
        documents: Map<String, Map<String, Any?>>
    ) {
        val collection = firestore.collection(collectionName)
        val existing = Tasks.await(collection.get()).documents
        val desiredIds = documents.keys
        val stale = existing.filter { it.id !in desiredIds }

        // Firestore batches are limited to 500 writes. Use small batches.
        documents.entries.chunked(400).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { (id, data) ->
                batch.set(collection.document(id), data)
            }
            Tasks.await(batch.commit())
        }

        stale.chunked(400).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { document -> batch.delete(document.reference) }
            Tasks.await(batch.commit())
        }
    }
}

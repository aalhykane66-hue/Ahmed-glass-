package com.example.data.sync

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.CompatibilityGroupEntity
import com.example.data.local.PhoneModelEntity
import com.example.util.SearchNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Customer editions read the shared public database and never upload or edit it. */
class SharedDatabaseSync(context: Context, private val database: AppDatabase) {
    private val preferences = context.getSharedPreferences("shared_database_sync", Context.MODE_PRIVATE)

    suspend fun refresh(): Result<Boolean> = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(DATABASE_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 45_000
                setRequestProperty("Accept", "application/json")
                preferences.getString(KEY_ETAG, null)?.let { setRequestProperty("If-None-Match", it) }
            }
            if (connection.responseCode == HttpURLConnection.HTTP_NOT_MODIFIED) {
                return@withContext Result.success(false)
            }
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("Shared database request failed: HTTP " + connection.responseCode)
            }

            val root = JSONObject(connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
            val groupsArray = root.optJSONArray("groups")
                ?: throw IllegalArgumentException("Shared database has no groups array.")
            val modelsArray = root.optJSONArray("models")
                ?: throw IllegalArgumentException("Shared database has no models array.")
            if (groupsArray.length() == 0 || modelsArray.length() == 0) {
                throw IllegalArgumentException("Shared database is empty; existing local data was kept.")
            }

            val groups = ArrayList<CompatibilityGroupEntity>(groupsArray.length())
            val groupIds = HashMap<String, Long>(groupsArray.length())
            for (index in 0 until groupsArray.length()) {
                val item = groupsArray.optJSONObject(index)
                    ?: throw IllegalArgumentException("Invalid compatibility group record.")
                val code = item.optString("code").trim()
                if (code.isEmpty()) continue
                val id = index.toLong() + 1L
                val name = item.optString("name", code).ifBlank { code }
                val size = item.optString("screen_size_inch")
                val dimensions = item.optString("dimensions_mm")
                val shape = item.optString("glass_shape")
                groups.add(CompatibilityGroupEntity(
                    id = id,
                    code = code,
                    normalizedCode = SearchNormalizer.normalizeCompact(code),
                    name = name,
                    normalizedName = SearchNormalizer.normalizeSpaced(name),
                    screenSizeInch = size,
                    dimensionsMm = dimensions,
                    glassShape = shape,
                    notes = item.optString("notes"),
                    searchBlob = SearchNormalizer.buildSearchBlob(code, name, dimensions),
                    isDemo = false
                ))
                groupIds[SearchNormalizer.normalizeCompact(code)] = id
            }

            val phones = ArrayList<PhoneModelEntity>(modelsArray.length())
            val seenModels = HashSet<String>(modelsArray.length())
            for (index in 0 until modelsArray.length()) {
                val item = modelsArray.optJSONObject(index)
                    ?: throw IllegalArgumentException("Invalid phone model record.")
                val brand = item.optString("brand").trim()
                val modelName = item.optString("model_name", item.optString("modelName")).trim()
                if (brand.isEmpty() || modelName.isEmpty()) continue
                val identity = SearchNormalizer.buildIdentityKey(brand, modelName)
                if (!seenModels.add(identity)) continue
                val groupCode = item.optString("group_code", item.optString("groupCode")).trim()
                val groupId = groupIds[SearchNormalizer.normalizeCompact(groupCode)]
                val aliases = item.optString("aliases")
                phones.add(PhoneModelEntity(
                    id = index.toLong() + 1L,
                    brand = brand,
                    normalizedBrand = SearchNormalizer.normalizeSpaced(brand),
                    modelName = modelName,
                    normalizedModel = SearchNormalizer.normalizeSpaced(modelName),
                    aliases = aliases,
                    identityKey = identity,
                    searchBlob = SearchNormalizer.buildSearchBlob(brand, modelName, aliases),
                    groupId = groupId,
                    isVerified = groupId != null && item.optBoolean("is_verified", false),
                    verificationNote = item.optString("verification_note", item.optString("notes")),
                    isDemo = false
                ))
            }
            if (groups.isEmpty() || phones.isEmpty()) {
                throw IllegalArgumentException("Shared database validation failed; existing local data was kept.")
            }

            database.glassCompatibilityDao().replaceAllDatabaseData(groups, phones)
            connection.getHeaderField("ETag")?.let { preferences.edit().putString(KEY_ETAG, it).apply() }
            Result.success(true)
        } catch (error: Exception) {
            Result.failure(error)
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        private const val KEY_ETAG = "etag"
        const val DATABASE_URL = "https://raw.githubusercontent.com/aalhykane66-hue/Ahmed-glass-/main/database/global_compatibility.json"
    }
}

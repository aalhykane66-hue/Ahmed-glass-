package com.example.data.sync

import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.local.CompatibilityGroupEntity
import com.example.data.local.PhoneModelEntity
import com.example.util.SearchNormalizer
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Downloads the owner-published snapshot and applies it only after full validation.
 * Room's @Transaction replacement keeps the previous database intact if a write fails.
 */
class RemoteDatabaseSyncManager(
    private val database: AppDatabase
) {
    suspend fun syncIfAvailable(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
        val config = downloadJson(CONFIG_URL)
        require(config.optInt("schema_version", 0) == 1) { "Unsupported remote config version" }

        val dbConfig = config.getJSONObject("database")
        require(dbConfig.optString("format") == EXPORT_FORMAT) { "Unexpected database format" }
        require(dbConfig.optString("compression") == "gzip") { "Unsupported database compression" }

        val databaseUrl = dbConfig.getString("url")
        require(databaseUrl.startsWith(DATASET_URL_PREFIX)) { "Untrusted database URL" }

        val payload = downloadGzipJson(databaseUrl)
        val snapshot = parseAndValidate(
            payload = payload,
            minModels = dbConfig.optInt("expected_minimum_models", 502),
            minGroups = dbConfig.optInt("expected_minimum_groups", 45)
        )

        // Single Room transaction: no partial snapshot can become visible.
        database.glassCompatibilityDao().replaceAllDatabaseData(snapshot.first, snapshot.second)
        Log.i(TAG, "Central database updated: ${snapshot.second.size} models, ${snapshot.first.size} groups")
        snapshot.second.size
        }.onFailure {
            // A failed fetch/validation/write leaves the current local database untouched.
            Log.w(TAG, "Central update skipped; retaining local database", it)
        }
    }

    private fun parseAndValidate(
        payload: String,
        minModels: Int,
        minGroups: Int
    ): Pair<List<CompatibilityGroupEntity>, List<PhoneModelEntity>> {
        val root = JSONObject(payload)
        require(root.optString("format") == EXPORT_FORMAT) { "Invalid export format" }
        require(root.optInt("version", 0) == 1) { "Unsupported export version" }

        val groupsJson = root.getJSONArray("groups")
        val modelsJson = root.getJSONArray("models")
        require(groupsJson.length() >= minGroups) { "Remote groups are incomplete" }
        require(modelsJson.length() >= minModels) { "Remote models are incomplete" }

        val groups = ArrayList<CompatibilityGroupEntity>(groupsJson.length())
        val groupIdsByCode = HashMap<String, Long>(groupsJson.length())
        val groupCodes = HashSet<String>()
        val now = System.currentTimeMillis()

        for (index in 0 until groupsJson.length()) {
            val item = groupsJson.getJSONObject(index)
            val code = item.optString("code").trim()
            val name = item.optString("name").trim()
            require(code.isNotEmpty() && name.isNotEmpty()) { "A group has missing code/name" }
            val normalizedCode = SearchNormalizer.normalizeCompact(code)
            require(groupCodes.add(normalizedCode)) { "Duplicate group code: $code" }

            val id = index + 1L
            groupIdsByCode[code] = id
            val size = item.optString("screen_size_inch", "")
            val dimensions = item.optString("dimensions_mm", "")
            val shape = item.optString("glass_shape", "")
            groups += CompatibilityGroupEntity(
                id = id,
                code = code,
                normalizedCode = normalizedCode,
                name = name,
                normalizedName = SearchNormalizer.normalizeSpaced(name),
                screenSizeInch = size,
                dimensionsMm = dimensions,
                glassShape = shape,
                notes = item.optString("notes", ""),
                searchBlob = SearchNormalizer.buildSearchBlob(code, name, "$size $dimensions $shape"),
                isDemo = false,
                createdAt = now,
                updatedAt = now
            )
        }

        val phones = ArrayList<PhoneModelEntity>(modelsJson.length())
        val identityKeys = HashSet<String>()
        for (index in 0 until modelsJson.length()) {
            val item = modelsJson.getJSONObject(index)
            val brand = item.optString("brand").trim()
            val modelName = item.optString("model_name").trim()
            require(brand.isNotEmpty() && modelName.isNotEmpty()) { "A phone record has missing brand/model" }

            val identity = SearchNormalizer.buildIdentityKey(brand, modelName)
            require(identityKeys.add(identity)) { "Duplicate phone model: $brand $modelName" }

            val groupCode = item.optString("group_code").trim()
            val groupId = groupIdsByCode[groupCode]
                ?: throw IllegalArgumentException("Unknown group code '$groupCode' for $brand $modelName")
            val aliases = item.optString("aliases", "")
            phones += PhoneModelEntity(
                id = index + 1L,
                brand = brand,
                normalizedBrand = SearchNormalizer.normalizeSpaced(brand),
                modelName = modelName,
                normalizedModel = SearchNormalizer.normalizeSpaced(modelName),
                aliases = aliases,
                identityKey = identity,
                searchBlob = SearchNormalizer.buildSearchBlob(brand, modelName, aliases),
                groupId = groupId,
                isVerified = item.optBoolean("is_verified", false),
                verificationNote = item.optString("verification_note", ""),
                isDemo = false,
                createdAt = now,
                updatedAt = now
            )
        }

        require(groups.size == groupCodes.size && phones.size == identityKeys.size) {
            "Remote snapshot contains duplicate records"
        }
        return groups to phones
    }

    private fun downloadJson(url: String): JSONObject = JSONObject(downloadText(url, gzip = false))

    private fun downloadGzipJson(url: String): String = downloadText(url, gzip = true)

    private fun downloadText(url: String, gzip: Boolean): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            useCaches = false
            setRequestProperty("Accept", if (gzip) "application/gzip" else "application/json")
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            val status = connection.responseCode
            require(status in 200..299) { "Remote server returned HTTP $status" }
            val raw = connection.inputStream
            val decoded = if (gzip) GZIPInputStream(raw) else raw
            return BufferedReader(InputStreamReader(decoded, Charsets.UTF_8)).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val TAG = "AHMED_GLASS_SYNC"
        private const val EXPORT_FORMAT = "ahmed_glass_export"
        private const val CONFIG_URL =
            "https://raw.githubusercontent.com/aalhykane66-hue/Ahmed-glass-/central-updates-foundation/database/remote-config.json"
        private const val DATASET_URL_PREFIX =
            "https://raw.githubusercontent.com/aalhykane66-hue/Ahmed-glass-/central-updates-foundation/"
    }
}

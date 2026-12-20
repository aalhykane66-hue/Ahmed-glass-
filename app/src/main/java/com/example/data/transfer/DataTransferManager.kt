package com.example.data.transfer

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.CompatibilityGroupEntity
import com.example.data.local.DuplicateStrategy
import com.example.data.local.PhoneModelEntity
import com.example.util.SearchNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedWriter
import java.io.InputStream
import java.io.OutputStream
import java.io.OutputStreamWriter

class DataTransferManager(
    private val database: AppDatabase
) {
    private val dao = database.glassCompatibilityDao()

    suspend fun parseAndValidateCsv(inputStream: InputStream): Result<ImportPreview> =
        withContext(Dispatchers.IO) {
            try {
                val text = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    .removePrefix("\uFEFF")
                val rows = parseCsvRows(text)
                if (rows.isEmpty()) {
                    return@withContext Result.failure(IllegalArgumentException("ملف CSV فارغ ولا يحتوي على بيانات."))
                }

                val headers = rows.first().map { normalizeHeader(it) }
                val idxBrand = findColumnIndex(headers, "brand", "الشركه", "الماركه", "العلامهالتجاريه")
                val idxModel = findColumnIndex(headers, "modelname", "model", "الموديل", "اسماموديل", "اسماالموديل", "اسمالموديل")
                if (idxBrand == -1 || idxModel == -1) {
                    return@withContext Result.failure(
                        IllegalArgumentException("لم يتم العثور على أعمدة الشركة (brand) والموديل (model_name) في ترويسة ملف CSV.")
                    )
                }

                val idxAliases = findColumnIndex(headers, "aliases", "alias", "الاسماءالبديله", "البدائل")
                val idxGroupCode = findColumnIndex(headers, "groupcode", "code", "كودالمجموعه", "كودالاسكرينه", "المجموعه")
                val idxGroupName = findColumnIndex(headers, "groupname", "اسمامجموعه", "اسمالمجموعه")
                val idxSize = findColumnIndex(headers, "screensizeinch", "screensize", "حجمالشاشه")
                val idxDim = findColumnIndex(headers, "dimensionsmm", "dimensions", "الابعاد")
                val idxShape = findColumnIndex(headers, "glassshape", "shape", "الشكل", "نوعالقصه")
                val idxVerified = findColumnIndex(headers, "isverified", "verified", "مؤكد", "حالهالتاكيد")
                val idxNote = findColumnIndex(headers, "verificationnote", "notes", "note", "ملاحظات")

                val parsedInputs = mutableListOf<ParsedPhoneInput>()
                val invalidRows = mutableListOf<ImportValidationError>()

                for (i in 1 until rows.size) {
                    val cols = rows[i]
                    if (cols.all { it.isBlank() }) continue
                    val rowNumber = i + 1
                    val brand = cols.getOrNull(idxBrand)?.trim().orEmpty()
                    val model = cols.getOrNull(idxModel)?.trim().orEmpty()

                    if (brand.isEmpty() || model.isEmpty()) {
                        invalidRows.add(
                            ImportValidationError(
                                rowNumber = rowNumber,
                                reason = "الشركة المصنعة أو اسم الموديل فارغ."
                            )
                        )
                        continue
                    }

                    val groupCode = cols.getOrNull(idxGroupCode)?.trim().orEmpty()
                    val rawVerified = cols.getOrNull(idxVerified)?.trim().orEmpty()
                    val isVerified = groupCode.isNotEmpty() && parseBooleanFlag(rawVerified)

                    parsedInputs.add(
                        ParsedPhoneInput(
                            rowNumber = rowNumber,
                            brand = brand,
                            modelName = model,
                            aliases = cols.getOrNull(idxAliases)?.trim().orEmpty(),
                            groupCode = groupCode,
                            groupName = cols.getOrNull(idxGroupName)?.trim().orEmpty(),
                            screenSizeInch = cols.getOrNull(idxSize)?.trim().orEmpty(),
                            dimensionsMm = cols.getOrNull(idxDim)?.trim().orEmpty(),
                            glassShape = cols.getOrNull(idxShape)?.trim().orEmpty(),
                            isVerified = isVerified,
                            verificationNote = cols.getOrNull(idxNote)?.trim().orEmpty(),
                            isDemo = false
                        )
                    )
                }

                Result.success(
                    buildImportPreview(
                        format = ImportFormat.CSV,
                        totalRowsRead = parsedInputs.size + invalidRows.size,
                        parsedInputs = parsedInputs,
                        standaloneGroups = emptyList(),
                        invalidRows = invalidRows
                    )
                )
            } catch (e: Exception) {
                Result.failure(
                    IllegalStateException("تعذر قراءة ملف CSV: ${e.localizedMessage ?: "صيغة غير صالحة"}")
                )
            }
        }

    suspend fun parseAndValidateJson(inputStream: InputStream): Result<ImportPreview> =
        withContext(Dispatchers.IO) {
            try {
                val text = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
                if (text.isEmpty()) {
                    return@withContext Result.failure(IllegalArgumentException("ملف JSON فارغ."))
                }

                val standaloneGroups = mutableListOf<ParsedGroupInput>()
                val parsedInputs = mutableListOf<ParsedPhoneInput>()
                val modelsArray: JSONArray

                if (text.startsWith("[")) {
                    modelsArray = JSONArray(text)
                } else {
                    val root = JSONObject(text)
                    val cartonsArray = root.optJSONArray("cartons")
                    if (cartonsArray != null) {
                        var totalRowsRead = 0
                        val invalidRows = mutableListOf<ImportValidationError>()
                        for (cartonIndex in 0 until cartonsArray.length()) {
                            val carton = cartonsArray.optJSONObject(cartonIndex)
                            if (carton == null) {
                                invalidRows.add(ImportValidationError(cartonIndex + 1, "بيانات كارتون غير صالحة."))
                                continue
                            }
                            val cartonNumber = carton.optInt("carton_number", 0)
                            val cartonGroups = carton.optJSONObject("groups")
                            if (cartonNumber <= 0 || cartonGroups == null) {
                                invalidRows.add(ImportValidationError(cartonIndex + 1, "رقم الكارتون أو مجموعاته مفقودة."))
                                continue
                            }
                            val groupKeys = cartonGroups.keys()
                            while (groupKeys.hasNext()) {
                                val groupLabel = groupKeys.next().trim().uppercase()
                                if (groupLabel !in setOf("A", "B", "ALL")) {
                                    invalidRows.add(ImportValidationError(cartonIndex + 1, "تصنيف مجموعة غير مدعوم في الكارتون $cartonNumber: $groupLabel"))
                                    continue
                                }
                                val modelNames = cartonGroups.optJSONArray(groupLabel)
                                if (modelNames == null) {
                                    invalidRows.add(ImportValidationError(cartonIndex + 1, "قائمة موديلات المجموعة $groupLabel غير صالحة في الكارتون $cartonNumber."))
                                    continue
                                }
                                val groupCode = "C$cartonNumber-$groupLabel"
                                val groupName = "الكارتون رقم $cartonNumber - $groupLabel"
                                standaloneGroups.add(
                                    ParsedGroupInput(
                                        code = groupCode,
                                        name = groupName,
                                        screenSizeInch = "",
                                        dimensionsMm = "",
                                        glassShape = "",
                                        notes = "مصدر المجموعة: cartons_inventory"
                                    )
                                )
                                for (modelIndex in 0 until modelNames.length()) {
                                    totalRowsRead++
                                    val fullName = modelNames.optString(modelIndex, "").trim()
                                    val splitAt = fullName.indexOfFirst { it.isWhitespace() }
                                    if (splitAt <= 0 || splitAt >= fullName.lastIndex) {
                                        invalidRows.add(
                                            ImportValidationError(
                                                rowNumber = totalRowsRead,
                                                reason = "اسم موديل غير صالح في الكارتون $cartonNumber ($groupLabel): $fullName"
                                            )
                                        )
                                        continue
                                    }
                                    val brand = fullName.substring(0, splitAt).trim()
                                    val modelName = fullName.substring(splitAt + 1).trim()
                                    parsedInputs.add(
                                        ParsedPhoneInput(
                                            rowNumber = totalRowsRead,
                                            brand = brand,
                                            modelName = modelName,
                                            aliases = "",
                                            groupCode = groupCode,
                                            groupName = groupName,
                                            screenSizeInch = "",
                                            dimensionsMm = "",
                                            glassShape = "",
                                            isVerified = true,
                                            verificationNote = "مطابقة معتمدة حسب قاعدة بيانات الكراتين",
                                            isDemo = false
                                        )
                                    )
                                }
                            }
                        }
                        return@withContext Result.success(
                            buildImportPreview(
                                format = ImportFormat.JSON,
                                totalRowsRead = totalRowsRead,
                                parsedInputs = parsedInputs,
                                standaloneGroups = standaloneGroups,
                                invalidRows = invalidRows
                            )
                        )
                    }
                    val groupsArray = root.optJSONArray("groups")
                    if (groupsArray != null) {
                        for (i in 0 until groupsArray.length()) {
                            val obj = groupsArray.optJSONObject(i) ?: continue
                            val code = obj.optString("code", "").trim()
                            val name = obj.optString("name", "").trim().ifEmpty { code }
                            if (code.isNotEmpty()) {
                                standaloneGroups.add(
                                    ParsedGroupInput(
                                        code = code,
                                        name = name,
                                        screenSizeInch = obj.optString("screen_size_inch", obj.optString("screenSizeInch", "")).trim(),
                                        dimensionsMm = obj.optString("dimensions_mm", obj.optString("dimensionsMm", "")).trim(),
                                        glassShape = obj.optString("glass_shape", obj.optString("glassShape", "")).trim(),
                                        notes = obj.optString("notes", "").trim(),
                                        isDemo = false
                                    )
                                )
                            }
                        }
                    }
                    modelsArray = root.optJSONArray("models")
                        ?: root.optJSONArray("phones")
                        ?: JSONArray()
                }

                val groupByCode = standaloneGroups.associateBy { SearchNormalizer.normalizeCompact(it.code) }
                val invalidRows = mutableListOf<ImportValidationError>()

                for (i in 0 until modelsArray.length()) {
                    val obj = modelsArray.optJSONObject(i)
                    val rowNum = i + 1
                    if (obj == null) {
                        invalidRows.add(ImportValidationError(rowNum, "عنصر JSON غير صالح."))
                        continue
                    }

                    val brand = obj.optString("brand", "").trim()
                    val modelName = obj.optString("model_name", obj.optString("modelName", obj.optString("model", ""))).trim()
                    if (brand.isEmpty() || modelName.isEmpty()) {
                        invalidRows.add(ImportValidationError(rowNum, "الشركة المصنعة أو اسم الموديل مفقود."))
                        continue
                    }

                    val groupCode = obj.optString("group_code", obj.optString("groupCode", "")).trim()
                    val linkedGroup = groupByCode[SearchNormalizer.normalizeCompact(groupCode)]
                    val rawVerified = obj.opt("is_verified") ?: obj.opt("verified") ?: false
                    val verifiedFlag = when (rawVerified) {
                        is Boolean -> rawVerified
                        is Number -> rawVerified.toInt() != 0
                        else -> parseBooleanFlag(rawVerified.toString())
                    }

                    parsedInputs.add(
                        ParsedPhoneInput(
                            rowNumber = rowNum,
                            brand = brand,
                            modelName = modelName,
                            aliases = obj.optString("aliases", "").trim(),
                            groupCode = groupCode,
                            groupName = obj.optString("group_name", linkedGroup?.name ?: "").trim(),
                            screenSizeInch = obj.optString("screen_size_inch", linkedGroup?.screenSizeInch ?: "").trim(),
                            dimensionsMm = obj.optString("dimensions_mm", linkedGroup?.dimensionsMm ?: "").trim(),
                            glassShape = obj.optString("glass_shape", linkedGroup?.glassShape ?: "").trim(),
                            isVerified = groupCode.isNotEmpty() && verifiedFlag,
                            verificationNote = obj.optString("verification_note", obj.optString("notes", "")).trim(),
                            isDemo = false
                        )
                    )
                }

                if (parsedInputs.isEmpty() && standaloneGroups.isEmpty() && invalidRows.isEmpty()) {
                    return@withContext Result.failure(IllegalArgumentException("لم يتم العثور على موديلات أو مجموعات داخل ملف JSON."))
                }

                Result.success(
                    buildImportPreview(
                        format = ImportFormat.JSON,
                        totalRowsRead = modelsArray.length(),
                        parsedInputs = parsedInputs,
                        standaloneGroups = standaloneGroups,
                        invalidRows = invalidRows
                    )
                )
            } catch (e: Exception) {
                Result.failure(
                    IllegalStateException("ملف JSON غير صالح: ${e.localizedMessage ?: "خطأ في التحليل"}")
                )
            }
        }

    suspend fun commitImport(
        preview: ImportPreview,
        duplicateStrategy: DuplicateStrategy,
        replaceExisting: Boolean = false
    ): Result<ImportExecutionResult> = withContext(Dispatchers.IO) {
        try {
            var inserted = 0
            var updated = 0
            var skipped = preview.duplicateInFileCount
            var createdGroups = 0

            database.withTransaction {
                if (replaceExisting) {
                    dao.clearAllData()
                }
                val now = System.currentTimeMillis()
                val existingGroups = dao.getAllGroupsOnce()
                    .associateBy { it.normalizedCode }
                    .toMutableMap()

                suspend fun ensureGroup(
                    code: String,
                    name: String,
                    screenSize: String,
                    dimensions: String,
                    glassShape: String,
                    notes: String
                ): Long? {
                    val cleanCode = code.trim()
                    if (cleanCode.isEmpty()) return null
                    val normCode = SearchNormalizer.normalizeCompact(cleanCode)
                    val found = existingGroups[normCode]
                    if (found != null) return found.id

                    val displayName = name.trim().ifEmpty { "مجموعة $cleanCode" }
                    val newGroup = CompatibilityGroupEntity(
                        code = cleanCode,
                        normalizedCode = normCode,
                        name = displayName,
                        normalizedName = SearchNormalizer.normalizeSpaced(displayName),
                        screenSizeInch = screenSize,
                        dimensionsMm = dimensions,
                        glassShape = glassShape,
                        notes = notes,
                        searchBlob = SearchNormalizer.buildSearchBlob(
                            cleanCode,
                            displayName,
                            "$screenSize $dimensions $glassShape"
                        ),
                        isDemo = false,
                        createdAt = now,
                        updatedAt = now
                    )
                    val newId = dao.insertGroup(newGroup)
                    existingGroups[normCode] = newGroup.copy(id = newId)
                    createdGroups++
                    return newId
                }

                for (group in preview.standaloneGroups) {
                    ensureGroup(
                        code = group.code,
                        name = group.name,
                        screenSize = group.screenSizeInch,
                        dimensions = group.dimensionsMm,
                        glassShape = group.glassShape,
                        notes = group.notes
                    )
                }

                val modelsToInsert = if (replaceExisting) {
                    preview.newModels + preview.duplicateExistingModels
                } else {
                    preview.newModels
                }

                val entitiesToInsert = ArrayList<PhoneModelEntity>(modelsToInsert.size)
                for (item in modelsToInsert) {
                    val groupId = ensureGroup(
                        code = item.groupCode,
                        name = item.groupName,
                        screenSize = item.screenSizeInch,
                        dimensions = item.dimensionsMm,
                        glassShape = item.glassShape,
                        notes = ""
                    )
                    entitiesToInsert.add(
                        PhoneModelEntity(
                            brand = item.brand,
                            normalizedBrand = SearchNormalizer.normalizeSpaced(item.brand),
                            modelName = item.modelName,
                            normalizedModel = SearchNormalizer.normalizeSpaced(item.modelName),
                            aliases = item.aliases,
                            identityKey = SearchNormalizer.buildIdentityKey(item.brand, item.modelName),
                            searchBlob = SearchNormalizer.buildSearchBlob(item.brand, item.modelName, item.aliases),
                            groupId = groupId,
                            isVerified = if (groupId != null) item.isVerified else false,
                            verificationNote = item.verificationNote,
                            isDemo = false,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                }
                if (entitiesToInsert.isNotEmpty()) {
                    dao.insertPhonesReplace(entitiesToInsert)
                    inserted += entitiesToInsert.size
                }

                if (duplicateStrategy == DuplicateStrategy.UPDATE && !replaceExisting) {
                    for (item in preview.duplicateExistingModels) {
                        val key = SearchNormalizer.buildIdentityKey(item.brand, item.modelName)
                        val groupId = if (item.groupCode.isNotEmpty()) {
                            ensureGroup(
                                code = item.groupCode,
                                name = item.groupName,
                                screenSize = item.screenSizeInch,
                                dimensions = item.dimensionsMm,
                                glassShape = item.glassShape,
                                notes = ""
                            )
                        } else {
                            null
                        }
                        val existing = dao.getPhoneByIdentityKeyAndGroup(key, groupId) ?: continue
                        dao.updatePhone(
                            existing.copy(
                                brand = item.brand,
                                normalizedBrand = SearchNormalizer.normalizeSpaced(item.brand),
                                modelName = item.modelName,
                                normalizedModel = SearchNormalizer.normalizeSpaced(item.modelName),
                                aliases = item.aliases.ifEmpty { existing.aliases },
                                searchBlob = SearchNormalizer.buildSearchBlob(
                                    item.brand,
                                    item.modelName,
                                    item.aliases.ifEmpty { existing.aliases }
                                ),
                                groupId = groupId,
                                isVerified = if (groupId != null) item.isVerified else false,
                                verificationNote = item.verificationNote.ifEmpty { existing.verificationNote },
                                isDemo = false,
                                updatedAt = now
                            )
                        )
                        updated++
                    }
                } else if (!replaceExisting) {
                    skipped += preview.duplicateExistingModels.size
                }
            }

            Result.success(
                ImportExecutionResult(
                    insertedModels = inserted,
                    updatedModels = updated,
                    skippedDuplicates = skipped,
                    createdGroups = createdGroups,
                    invalidCount = preview.invalidRows.size
                )
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("فشل حفظ البيانات المستوردة وتم التراجع لحماية قاعدة البيانات: ${e.localizedMessage}")
            )
        }
    }

    suspend fun exportCsv(outputStream: OutputStream): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val groupsById = dao.getAllGroupsOnce().associateBy { it.id }
            val phones = dao.getAllPhonesOnce()

            BufferedWriter(OutputStreamWriter(outputStream, Charsets.UTF_8)).use { writer ->
                writer.write("\uFEFF")
                writer.write("brand,model_name,aliases,group_code,group_name,screen_size_inch,dimensions_mm,glass_shape,is_verified,verification_note")
                writer.newLine()

                for (phone in phones) {
                    val group = phone.groupId?.let { groupsById[it] }
                    val row = listOf(
                        phone.brand,
                        phone.modelName,
                        phone.aliases,
                        group?.code.orEmpty(),
                        group?.name.orEmpty(),
                        group?.screenSizeInch.orEmpty(),
                        group?.dimensionsMm.orEmpty(),
                        group?.glassShape.orEmpty(),
                        if (phone.groupId != null && phone.isVerified) "true" else "false",
                        phone.verificationNote
                    ).joinToString(",") { escapeCsv(it) }
                    writer.write(row)
                    writer.newLine()
                }
            }
            Result.success(phones.size)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("فشل تصدير ملف CSV: ${e.localizedMessage}"))
        }
    }

    suspend fun exportJson(outputStream: OutputStream): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val groups = dao.getAllGroupsOnce()
            val groupsById = groups.associateBy { it.id }
            val phones = dao.getAllPhonesOnce()

            val groupsJson = JSONArray()
            for (group in groups) {
                groupsJson.put(
                    JSONObject().apply {
                        put("code", group.code)
                        put("name", group.name)
                        put("screen_size_inch", group.screenSizeInch)
                        put("dimensions_mm", group.dimensionsMm)
                        put("glass_shape", group.glassShape)
                        put("notes", group.notes)
                    }
                )
            }

            val modelsJson = JSONArray()
            for (phone in phones) {
                val groupCode = phone.groupId?.let { groupsById[it]?.code }.orEmpty()
                modelsJson.put(
                    JSONObject().apply {
                        put("brand", phone.brand)
                        put("model_name", phone.modelName)
                        put("aliases", phone.aliases)
                        put("group_code", groupCode)
                        put("is_verified", phone.groupId != null && phone.isVerified)
                        put("verification_note", phone.verificationNote)
                    }
                )
            }

            val root = JSONObject().apply {
                put("format", "ahmed_glass_export")
                put("version", 1)
                put("exported_at", System.currentTimeMillis())
                put("groups", groupsJson)
                put("models", modelsJson)
            }

            outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(root.toString(2))
            }
            Result.success(phones.size)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("فشل تصدير ملف JSON: ${e.localizedMessage}"))
        }
    }

    suspend fun exportFullBackup(outputStream: OutputStream): Result<Pair<Int, Int>> =
        withContext(Dispatchers.IO) {
            try {
                val groups = dao.getAllGroupsOnce()
                val phones = dao.getAllPhonesOnce()

                val groupsArray = JSONArray()
                for (g in groups) {
                    groupsArray.put(
                        JSONObject().apply {
                            put("id", g.id)
                            put("code", g.code)
                            put("name", g.name)
                            put("screen_size_inch", g.screenSizeInch)
                            put("dimensions_mm", g.dimensionsMm)
                            put("glass_shape", g.glassShape)
                            put("notes", g.notes)
                            put("is_demo", g.isDemo)
                            put("created_at", g.createdAt)
                            put("updated_at", g.updatedAt)
                        }
                    )
                }

                val phonesArray = JSONArray()
                for (p in phones) {
                    phonesArray.put(
                        JSONObject().apply {
                            put("id", p.id)
                            put("brand", p.brand)
                            put("model_name", p.modelName)
                            put("aliases", p.aliases)
                            put("group_id", p.groupId ?: JSONObject.NULL)
                            put("is_verified", p.isVerified)
                            put("verification_note", p.verificationNote)
                            put("is_demo", p.isDemo)
                            put("created_at", p.createdAt)
                            put("updated_at", p.updatedAt)
                        }
                    )
                }

                val root = JSONObject().apply {
                    put("format", BACKUP_FORMAT_TAG)
                    put("schema_version", 1)
                    put("created_at", System.currentTimeMillis())
                    put("groups", groupsArray)
                    put("models", phonesArray)
                }

                outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write(root.toString(2))
                }
                Result.success(groups.size to phones.size)
            } catch (e: Exception) {
                Result.failure(IllegalStateException("فشل إنشاء النسخة الاحتياطية: ${e.localizedMessage}"))
            }
        }

    suspend fun parseAndValidateBackup(inputStream: InputStream): Result<BackupPreview> =
        withContext(Dispatchers.IO) {
            try {
                val text = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
                val root = JSONObject(text)
                val format = root.optString("format", "")
                if (format != BACKUP_FORMAT_TAG) {
                    return@withContext Result.failure(
                        IllegalArgumentException("هذا الملف ليس نسخة احتياطية صالحة من تطبيق AHMED GLASS.")
                    )
                }
                val schemaVersion = root.optInt("schema_version", 0)
                if (schemaVersion <= 0 || schemaVersion > 1) {
                    return@withContext Result.failure(
                        IllegalArgumentException("إصدار النسخة الاحتياطية غير مدعوم ($schemaVersion).")
                    )
                }

                val groupsArray = root.optJSONArray("groups") ?: JSONArray()
                val modelsArray = root.optJSONArray("models") ?: JSONArray()

                val groups = mutableListOf<CompatibilityGroupEntity>()
                val seenGroupCodes = HashSet<String>()
                val validGroupIds = HashSet<Long>()

                for (i in 0 until groupsArray.length()) {
                    val obj = groupsArray.optJSONObject(i)
                        ?: return@withContext Result.failure(IllegalArgumentException("سجل مجموعة تالف داخل النسخة الاحتياطية."))
                    val id = obj.optLong("id", 0L)
                    val code = obj.optString("code", "").trim()
                    val name = obj.optString("name", "").trim()
                    if (id <= 0L || code.isEmpty() || name.isEmpty()) {
                        return@withContext Result.failure(IllegalArgumentException("بيانات مجموعة ناقصة في النسخة الاحتياطية."))
                    }
                    val normCode = SearchNormalizer.normalizeCompact(code)
                    if (!seenGroupCodes.add(normCode)) continue

                    val size = obj.optString("screen_size_inch", "")
                    val dim = obj.optString("dimensions_mm", "")
                    val shape = obj.optString("glass_shape", "")
                    validGroupIds.add(id)
                    groups.add(
                        CompatibilityGroupEntity(
                            id = id,
                            code = code,
                            normalizedCode = normCode,
                            name = name,
                            normalizedName = SearchNormalizer.normalizeSpaced(name),
                            screenSizeInch = size,
                            dimensionsMm = dim,
                            glassShape = shape,
                            notes = obj.optString("notes", ""),
                            searchBlob = SearchNormalizer.buildSearchBlob(code, name, "$size $dim $shape"),
                            isDemo = obj.optBoolean("is_demo", false),
                            createdAt = obj.optLong("created_at", System.currentTimeMillis()),
                            updatedAt = obj.optLong("updated_at", System.currentTimeMillis())
                        )
                    )
                }

                val phones = mutableListOf<PhoneModelEntity>()
                val seenIdentityKeys = HashSet<String>()
                for (i in 0 until modelsArray.length()) {
                    val obj = modelsArray.optJSONObject(i)
                        ?: return@withContext Result.failure(IllegalArgumentException("سجل هاتف تالف داخل النسخة الاحتياطية."))
                    val brand = obj.optString("brand", "").trim()
                    val modelName = obj.optString("model_name", "").trim()
                    if (brand.isEmpty() || modelName.isEmpty()) {
                        return@withContext Result.failure(IllegalArgumentException("بيانات هاتف ناقصة في النسخة الاحتياطية."))
                    }
                    val identityKey = SearchNormalizer.buildIdentityKey(brand, modelName)
                    val rawGroupId = if (obj.isNull("group_id")) null else obj.optLong("group_id", -1L).takeIf { it > 0L }
                    val safeGroupId = if (rawGroupId != null && validGroupIds.contains(rawGroupId)) rawGroupId else null
                    if (!seenIdentityKeys.add(identityKey + "::" + (safeGroupId?.toString() ?: "unassigned"))) continue
                    val aliases = obj.optString("aliases", "")

                    phones.add(
                        PhoneModelEntity(
                            id = obj.optLong("id", 0L).coerceAtLeast(0L),
                            brand = brand,
                            normalizedBrand = SearchNormalizer.normalizeSpaced(brand),
                            modelName = modelName,
                            normalizedModel = SearchNormalizer.normalizeSpaced(modelName),
                            aliases = aliases,
                            identityKey = identityKey,
                            searchBlob = SearchNormalizer.buildSearchBlob(brand, modelName, aliases),
                            groupId = safeGroupId,
                            isVerified = safeGroupId != null && obj.optBoolean("is_verified", false),
                            verificationNote = obj.optString("verification_note", ""),
                            isDemo = obj.optBoolean("is_demo", false),
                            createdAt = obj.optLong("created_at", System.currentTimeMillis()),
                            updatedAt = obj.optLong("updated_at", System.currentTimeMillis())
                        )
                    )
                }

                Result.success(
                    BackupPreview(
                        schemaVersion = schemaVersion,
                        createdAt = root.optLong("created_at", System.currentTimeMillis()),
                        groupCount = groups.size,
                        modelCount = phones.size,
                        verifiedCount = phones.count { it.groupId != null && it.isVerified },
                        groups = groups,
                        phones = phones
                    )
                )
            } catch (e: Exception) {
                Result.failure(
                    IllegalStateException("تعذر قراءة النسخة الاحتياطية: ${e.localizedMessage ?: "ملف غير صالح"}")
                )
            }
        }

    suspend fun restoreBackup(preview: BackupPreview): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.replaceAllDatabaseData(preview.groups, preview.phones)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("فشل استعادة النسخة الاحتياطية وتم الإبقاء على البيانات الحالية: ${e.localizedMessage}")
            )
        }
    }

    private suspend fun buildImportPreview(
        format: ImportFormat,
        totalRowsRead: Int,
        parsedInputs: List<ParsedPhoneInput>,
        standaloneGroups: List<ParsedGroupInput>,
        invalidRows: List<ImportValidationError>
    ): ImportPreview {
        val existingGroupsById = dao.getAllGroupsOnce().associateBy { it.id }
        val existingKeys = dao.getAllPhonesOnce().map { phone ->
            val groupCode = phone.groupId?.let { existingGroupsById[it]?.normalizedCode }.orEmpty()
            phone.identityKey + "::" + groupCode
        }.toHashSet()

        val seenInFile = HashSet<String>()
        val newModels = mutableListOf<ParsedPhoneInput>()
        val duplicateExisting = mutableListOf<ParsedPhoneInput>()
        var duplicateInFileCount = 0

        for (item in parsedInputs) {
            val key = SearchNormalizer.buildIdentityKey(item.brand, item.modelName)
            val scopedKey = key + "::" + SearchNormalizer.normalizeCompact(item.groupCode)
            if (!seenInFile.add(scopedKey)) {
                duplicateInFileCount++
                continue
            }
            if (existingKeys.contains(scopedKey)) {
                duplicateExisting.add(item)
            } else {
                newModels.add(item)
            }
        }

        return ImportPreview(
            format = format,
            totalRowsRead = totalRowsRead,
            newModels = newModels,
            duplicateExistingModels = duplicateExisting,
            duplicateInFileCount = duplicateInFileCount,
            standaloneGroups = standaloneGroups,
            invalidRows = invalidRows
        )
    }

    private fun parseBooleanFlag(value: String): Boolean {
        return when (value.trim().lowercase()) {
            "1", "true", "yes", "y", "verified", "نعم", "مؤكد", "صحيح" -> true
            else -> false
        }
    }

    private fun normalizeHeader(header: String): String {
        return SearchNormalizer.normalizeCompact(header)
    }

    private fun findColumnIndex(headers: List<String>, vararg aliases: String): Int {
        for (alias in aliases) {
            val idx = headers.indexOf(alias)
            if (idx != -1) return idx
        }
        return -1
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        if (!needsQuotes) return value
        return "\"${value.replace("\"", "\"\"")}\""
    }

    private fun parseCsvRows(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentCell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < input.length && input[i + 1] == '"') {
                        currentCell.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    currentCell.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(currentCell.toString())
                        currentCell.clear()
                    }
                    '\r' -> {
                        if (i + 1 < input.length && input[i + 1] == '\n') i++
                        currentRow.add(currentCell.toString())
                        currentCell.clear()
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(currentCell.toString())
                        currentCell.clear()
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> currentCell.append(ch)
                }
            }
            i++
        }
        if (currentCell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentCell.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }

    companion object {
        const val BACKUP_FORMAT_TAG = "ahmed_glass_backup"
    }
}

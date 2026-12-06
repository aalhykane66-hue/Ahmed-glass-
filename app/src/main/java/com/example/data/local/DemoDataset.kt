package com.example.data.local

import com.example.util.SearchNormalizer

/**
 * Clearly labeled demonstration dataset for first-launch showcase only.
 * Every record has isDemo = true and explicit Arabic labels indicating that
 * compatibility entries are illustrative examples, NOT verified real-world claims.
 */
object DemoDataset {

    fun createDemoGroups(now: Long): List<CompatibilityGroupEntity> {
        return listOf(
            group(
                id = 1L,
                code = "DEMO-61-N",
                name = "مجموعة تجريبية 1 — شاشة 6.1 بوصة (مثال توضيحي)",
                screenSizeInch = "6.1",
                dimensionsMm = "144.0 × 69.0 مم (تجريبي)",
                glassShape = "مسطح 2.5D - حواف دائرية (مثال)",
                notes = "بيانات تجريبية توضيحية فقط — أضف أو استورد بيانات المحل الفعلية.",
                now = now
            ),
            group(
                id = 2L,
                code = "DEMO-66-P",
                name = "مجموعة تجريبية 2 — شاشة 6.6 بوصة ثقب علوي (مثال توضيحي)",
                screenSizeInch = "6.6",
                dimensionsMm = "157.5 × 73.5 مم (تجريبي)",
                glassShape = "مسطح - ثقب كاميرا علوي مركزي (مثال)",
                notes = "بيانات تجريبية توضيحية فقط — لا تعتمد عليها للبيع الفعلي.",
                now = now
            ),
            group(
                id = 3L,
                code = "DEMO-67-C",
                name = "مجموعة تجريبية 3 — شاشة 6.67 بوصة (مثال توضيحي)",
                screenSizeInch = "6.67",
                dimensionsMm = "160.2 × 72.8 مم (تجريبي)",
                glassShape = "حواف دقيقة - ثقب علوي (مثال)",
                notes = "بيانات تجريبية توضيحية لتجربة البحث العكسي.",
                now = now
            )
        )
    }

    fun createDemoPhones(now: Long): List<PhoneModelEntity> {
        return listOf(
            phone(
                brand = "Apple (تجريبي)",
                modelName = "iPhone Demo 15",
                aliases = "ايفون 15 تجريبي, Apple Demo 15, مثال",
                groupId = 1L,
                isVerified = true,
                verificationNote = "سجل تجريبي مؤكد للتوضيح فقط",
                now = now
            ),
            phone(
                brand = "Apple (تجريبي)",
                modelName = "iPhone Demo 14",
                aliases = "ايفون 14 تجريبي, Apple Demo 14",
                groupId = 1L,
                isVerified = false,
                verificationNote = "سجل تجريبي غير مؤكد — مثال على حالة قيد المراجعة",
                now = now
            ),
            phone(
                brand = "Samsung (تجريبي)",
                modelName = "Galaxy Demo A54",
                aliases = "سامسونج A54 تجريبي, SM-DEMO-A54, جالاكسي تجريبي",
                groupId = 2L,
                isVerified = true,
                verificationNote = "سجل تجريبي مؤكد للتوضيح فقط",
                now = now
            ),
            phone(
                brand = "Samsung (تجريبي)",
                modelName = "Galaxy Demo A34",
                aliases = "سامسونج A34 تجريبي, جالاكسي A34",
                groupId = 2L,
                isVerified = false,
                verificationNote = "سجل تجريبي غير مؤكد للتوضيح",
                now = now
            ),
            phone(
                brand = "Xiaomi (تجريبي)",
                modelName = "Redmi Note Demo 12",
                aliases = "شاومي ريدمي 12 تجريبي, ريدمي نوت تجريبي",
                groupId = 3L,
                isVerified = true,
                verificationNote = "سجل تجريبي مؤكد للتوضيح فقط",
                now = now
            ),
            phone(
                brand = "Poco (تجريبي)",
                modelName = "Poco Demo X5",
                aliases = "بوكو X5 تجريبي, شاومي بوكو",
                groupId = 3L,
                isVerified = false,
                verificationNote = "سجل تجريبي غير مؤكد للتوضيح",
                now = now
            ),
            phone(
                brand = "Oppo (تجريبي)",
                modelName = "Reno Demo 10",
                aliases = "اوبو رينو 10 تجريبي",
                groupId = null,
                isVerified = false,
                verificationNote = "هاتف تجريبي بدون مجموعة توافق بعد",
                now = now
            )
        )
    }

    private fun group(
        id: Long,
        code: String,
        name: String,
        screenSizeInch: String,
        dimensionsMm: String,
        glassShape: String,
        notes: String,
        now: Long
    ): CompatibilityGroupEntity {
        val blob = SearchNormalizer.buildSearchBlob(code, name, "$screenSizeInch $dimensionsMm $glassShape")
        return CompatibilityGroupEntity(
            id = id,
            code = code,
            normalizedCode = SearchNormalizer.normalizeCompact(code),
            name = name,
            normalizedName = SearchNormalizer.normalizeSpaced(name),
            screenSizeInch = screenSizeInch,
            dimensionsMm = dimensionsMm,
            glassShape = glassShape,
            notes = notes,
            searchBlob = blob,
            isDemo = true,
            createdAt = now,
            updatedAt = now
        )
    }

    private fun phone(
        brand: String,
        modelName: String,
        aliases: String,
        groupId: Long?,
        isVerified: Boolean,
        verificationNote: String,
        now: Long
    ): PhoneModelEntity {
        return PhoneModelEntity(
            brand = brand,
            normalizedBrand = SearchNormalizer.normalizeSpaced(brand),
            modelName = modelName,
            normalizedModel = SearchNormalizer.normalizeSpaced(modelName),
            aliases = aliases,
            identityKey = SearchNormalizer.buildIdentityKey(brand, modelName),
            searchBlob = SearchNormalizer.buildSearchBlob(brand, modelName, aliases),
            groupId = groupId,
            isVerified = isVerified,
            verificationNote = verificationNote,
            isDemo = true,
            createdAt = now,
            updatedAt = now
        )
    }
}

package com.example.ui.viewmodel

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CompatibilityGroupEntity
import com.example.data.cloud.FirestoreCatalogPublisher
import com.google.firebase.auth.FirebaseAuth
import com.example.data.local.DatabaseStats
import com.example.data.local.DuplicateStrategy
import com.example.data.local.GroupWithCounts
import com.example.data.local.PhoneModelEntity
import com.example.data.local.PhoneWithGroup
import com.example.data.local.VerificationFilter
import com.example.data.repository.GlassRepository
import com.example.data.transfer.BackupPreview
import com.example.data.transfer.DataTransferManager
import com.example.data.transfer.ImportFormat
import com.example.data.transfer.ImportPreview
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val AHMED_GLASS_ADMIN_UID = "2cNiYYCLXjarU3ugEP9XEkyBKFy2"

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: GlassRepository,
    private val dataTransferManager: DataTransferManager,
    private val catalogPublisher: FirestoreCatalogPublisher? = null
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchFilter = MutableStateFlow(VerificationFilter.ALL)
    val searchFilter: StateFlow<VerificationFilter> = _searchFilter.asStateFlow()

    private val _groupSearchQuery = MutableStateFlow("")
    val groupSearchQuery: StateFlow<String> = _groupSearchQuery.asStateFlow()

    private val _manageQuery = MutableStateFlow("")
    val manageQuery: StateFlow<String> = _manageQuery.asStateFlow()

    private val _manageBrandFilter = MutableStateFlow<String?>(null)
    val manageBrandFilter: StateFlow<String?> = _manageBrandFilter.asStateFlow()

    private val _manageVerificationFilter = MutableStateFlow(VerificationFilter.ALL)
    val manageVerificationFilter: StateFlow<VerificationFilter> = _manageVerificationFilter.asStateFlow()

    private val _selectedPhoneId = MutableStateFlow<Long?>(null)
    val selectedPhoneId: StateFlow<Long?> = _selectedPhoneId.asStateFlow()

    private val _selectedGroupId = MutableStateFlow<Long?>(null)
    val selectedGroupId: StateFlow<Long?> = _selectedGroupId.asStateFlow()

    private val _importPreview = MutableStateFlow<ImportPreview?>(null)
    val importPreview: StateFlow<ImportPreview?> = _importPreview.asStateFlow()

    private val _backupPreview = MutableStateFlow<BackupPreview?>(null)
    val backupPreview: StateFlow<BackupPreview?> = _backupPreview.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val stats: StateFlow<DatabaseStats> = repository.observeStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DatabaseStats())

    val brands: StateFlow<List<String>> = repository.observeDistinctBrands()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchResults: StateFlow<List<PhoneWithGroup>> = combine(
        _searchQuery.debounce(80),
        _searchFilter
    ) { query, filter -> query to filter }
        .flatMapLatest { (query, filter) ->
            repository.searchPhones(query = query, verificationFilter = filter, limit = 150)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val groupResults: StateFlow<List<GroupWithCounts>> = _groupSearchQuery
        .debounce(80)
        .flatMapLatest { query -> repository.searchGroups(query = query, limit = 150) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allGroupsForPicker: StateFlow<List<GroupWithCounts>> = repository.searchGroups(query = "", limit = 500)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val managePhones: StateFlow<List<PhoneWithGroup>> = combine(
        _manageQuery.debounce(80),
        _manageBrandFilter,
        _manageVerificationFilter
    ) { query, brand, filter -> Triple(query, brand, filter) }
        .flatMapLatest { (query, brand, filter) ->
            repository.searchPhones(
                query = query,
                brandFilter = brand,
                verificationFilter = filter,
                limit = 200
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedPhoneDetail: StateFlow<PhoneWithGroup?> = _selectedPhoneId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else repository.observePhoneWithGroup(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val compatibleSiblings: StateFlow<List<PhoneModelEntity>> = selectedPhoneDetail
        .flatMapLatest { detail ->
            val groupId = detail?.group?.id
            if (groupId == null) flowOf(emptyList()) else repository.observePhonesInGroup(groupId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedGroupDetail: StateFlow<CompatibilityGroupEntity?> = _selectedGroupId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else repository.observeGroupById(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedGroupPhones: StateFlow<List<PhoneModelEntity>> = _selectedGroupId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.observePhonesInGroup(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onSearchQueryChange(value: String) {
        _searchQuery.value = value
    }

    fun onSearchFilterChange(filter: VerificationFilter) {
        _searchFilter.value = filter
    }

    fun onGroupSearchQueryChange(value: String) {
        _groupSearchQuery.value = value
    }

    fun onManageQueryChange(value: String) {
        _manageQuery.value = value
    }

    fun onManageBrandFilterChange(brand: String?) {
        _manageBrandFilter.value = brand
    }

    fun onManageVerificationFilterChange(filter: VerificationFilter) {
        _manageVerificationFilter.value = filter
    }

    fun selectPhone(phoneId: Long?) {
        _selectedPhoneId.value = phoneId
    }

    fun selectGroup(groupId: Long?) {
        _selectedGroupId.value = groupId
    }

    suspend fun checkDuplicatePhone(
        brand: String,
        modelName: String,
        groupId: Long?,
        excludeId: Long?
    ): PhoneModelEntity? {
        return repository.findDuplicatePhone(brand, modelName, groupId, excludeId)
    }

    suspend fun checkDuplicateGroup(
        code: String,
        excludeId: Long?
    ): CompatibilityGroupEntity? {
        return repository.findDuplicateGroup(code, excludeId)
    }

    fun savePhone(
        existingId: Long?,
        brand: String,
        modelName: String,
        aliases: String,
        groupId: Long?,
        isVerified: Boolean,
        verificationNote: String,
        onSuccess: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.savePhone(
                existingId = existingId,
                brand = brand,
                modelName = modelName,
                aliases = aliases,
                groupId = groupId,
                isVerified = isVerified,
                verificationNote = verificationNote
            )
            result.fold(
                onSuccess = { savedId ->
                    onSuccess(savedId)
                    publishCatalogIfAdmin()
                },
                onFailure = { error ->
                    emitMessage(error.message ?: "تعذر حفظ الموديل")
                }
            )
        }
    }

    fun togglePhoneVerification(phoneId: Long) {
        viewModelScope.launch {
            repository.togglePhoneVerification(phoneId).fold(
                onSuccess = {
                    emitMessage("تم تحديث حالة التوافق")
                    publishCatalogIfAdmin()
                },
                onFailure = { emitMessage(it.message ?: "تعذر التحديث") }
            )
        }
    }

    fun deletePhone(phoneId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deletePhone(phoneId).fold(
                onSuccess = {
                    if (_selectedPhoneId.value == phoneId) _selectedPhoneId.value = null
                    emitMessage("تم حذف الموديل")
                    onDeleted()
                    publishCatalogIfAdmin()
                },
                onFailure = { emitMessage(it.message ?: "تعذر حذف الموديل") }
            )
        }
    }

    fun saveGroup(
        existingId: Long?,
        code: String,
        name: String,
        screenSizeInch: String,
        dimensionsMm: String,
        glassShape: String,
        notes: String,
        onSuccess: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveGroup(
                existingId = existingId,
                code = code,
                name = name,
                screenSizeInch = screenSizeInch,
                dimensionsMm = dimensionsMm,
                glassShape = glassShape,
                notes = notes
            ).fold(
                onSuccess = { id ->
                    emitMessage(if (existingId == null) "تم إنشاء مجموعة التوافق" else "تم تحديث مجموعة التوافق")
                    onSuccess(id)
                    publishCatalogIfAdmin()
                },
                onFailure = { emitMessage(it.message ?: "تعذر حفظ المجموعة") }
            )
        }
    }

    fun deleteGroupSafely(groupId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteGroupSafely(groupId).fold(
                onSuccess = {
                    if (_selectedGroupId.value == groupId) _selectedGroupId.value = null
                    emitMessage("تم حذف المجموعة وفك ارتباط موديلاتها بأمان")
                    onDeleted()
                    publishCatalogIfAdmin()
                },
                onFailure = { emitMessage(it.message ?: "تعذر حذف المجموعة") }
            )
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData().fold(
                onSuccess = {
                    _selectedPhoneId.value = null
                    _selectedGroupId.value = null
                    emitMessage("تم حذف جميع الموديلات والمجموعات نهائياً")
                    publishCatalogIfAdmin()
                },
                onFailure = { emitMessage(it.message ?: "تعذر حذف جميع البيانات") }
            )
        }
    }

    fun clearDemoData() {
        viewModelScope.launch {
            repository.clearDemoData().fold(
                onSuccess = { emitMessage("تم مسح جميع البيانات التجريبية بنجاح") },
                onFailure = { emitMessage(it.message ?: "تعذر مسح البيانات التجريبية") }
            )
        }
    }

    fun restoreDemoData() {
        viewModelScope.launch {
            repository.restoreDemoDataIfEmpty().fold(
                onSuccess = { emitMessage("تمت إضافة الأمثلة التجريبية للتوضيح") },
                onFailure = { emitMessage(it.message ?: "تعذر إضافة البيانات التجريبية") }
            )
        }
    }

    fun inspectImportFile(contentResolver: ContentResolver, uri: Uri, format: ImportFormat) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val stream = contentResolver.openInputStream(uri)
                if (stream == null) {
                    emitMessage("تعذر فتح الملف المحدد.")
                    return@launch
                }
                val result = stream.use {
                    when (format) {
                        ImportFormat.CSV -> dataTransferManager.parseAndValidateCsv(it)
                        ImportFormat.JSON -> dataTransferManager.parseAndValidateJson(it)
                    }
                }
                result.fold(
                    onSuccess = { preview -> _importPreview.value = preview },
                    onFailure = { emitMessage(it.message ?: "ملف غير صالح للاستيراد") }
                )
            } catch (e: Exception) {
                emitMessage("خطأ في قراءة الملف: ${e.localizedMessage ?: "غير معروف"}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun dismissImportPreview() {
        _importPreview.value = null
    }

    fun confirmImport(strategy: DuplicateStrategy) {
        val preview = _importPreview.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                dataTransferManager.commitImport(preview, strategy).fold(
                    onSuccess = { res ->
                        _importPreview.value = null
                        emitMessage(
                            "تم الاستيراد: ${res.insertedModels} جديد، ${res.updatedModels} محدّث، ${res.skippedDuplicates} مكرر متخطى، ${res.createdGroups} مجموعة جديدة."
                        )
                        publishCatalogIfAdmin()
                    },
                    onFailure = { emitMessage(it.message ?: "فشل حفظ البيانات المستوردة") }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportCsv(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val out = contentResolver.openOutputStream(uri)
                if (out == null) {
                    emitMessage("تعذر إنشاء ملف CSV في المسار المحدد.")
                    return@launch
                }
                out.use { dataTransferManager.exportCsv(it) }.fold(
                    onSuccess = { count -> emitMessage("تم تصدير $count موديل بصيغة CSV بنجاح") },
                    onFailure = { emitMessage(it.message ?: "فشل التصدير") }
                )
            } catch (e: Exception) {
                emitMessage("تعذر التصدير: ${e.localizedMessage}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportJson(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val out = contentResolver.openOutputStream(uri)
                if (out == null) {
                    emitMessage("تعذر إنشاء ملف JSON في المسار المحدد.")
                    return@launch
                }
                out.use { dataTransferManager.exportJson(it) }.fold(
                    onSuccess = { count -> emitMessage("تم تصدير $count موديل بصيغة JSON بنجاح") },
                    onFailure = { emitMessage(it.message ?: "فشل التصدير") }
                )
            } catch (e: Exception) {
                emitMessage("تعذر التصدير: ${e.localizedMessage}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportFullBackup(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val out = contentResolver.openOutputStream(uri)
                if (out == null) {
                    emitMessage("تعذر حفظ ملف النسخة الاحتياطية.")
                    return@launch
                }
                out.use { dataTransferManager.exportFullBackup(it) }.fold(
                    onSuccess = { (groups, phones) ->
                        emitMessage("تم حفظ نسخة احتياطية كاملة ($groups مجموعة و $phones موديل)")
                    },
                    onFailure = { emitMessage(it.message ?: "فشل النسخ الاحتياطي") }
                )
            } catch (e: Exception) {
                emitMessage("تعذر إنشاء النسخة الاحتياطية: ${e.localizedMessage}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun inspectBackupFile(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val stream = contentResolver.openInputStream(uri)
                if (stream == null) {
                    emitMessage("تعذر فتح ملف النسخة الاحتياطية.")
                    return@launch
                }
                stream.use { dataTransferManager.parseAndValidateBackup(it) }.fold(
                    onSuccess = { preview -> _backupPreview.value = preview },
                    onFailure = { emitMessage(it.message ?: "ملف نسخة احتياطية غير صالح") }
                )
            } catch (e: Exception) {
                emitMessage("خطأ في قراءة النسخة الاحتياطية: ${e.localizedMessage}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun dismissBackupPreview() {
        _backupPreview.value = null
    }

    fun confirmRestoreBackup() {
        val preview = _backupPreview.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                dataTransferManager.restoreBackup(preview).fold(
                    onSuccess = {
                        _backupPreview.value = null
                        _selectedPhoneId.value = null
                        _selectedGroupId.value = null
                        emitMessage("تمت استعادة قاعدة البيانات بنجاح (${preview.modelCount} موديل)")
                        publishCatalogIfAdmin()
                    },
                    onFailure = { emitMessage(it.message ?: "فشل استعادة النسخة الاحتياطية") }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    private suspend fun publishCatalogIfAdmin() {
        if (FirebaseAuth.getInstance().currentUser?.uid != AHMED_GLASS_ADMIN_UID) {
            emitMessage("تم الحفظ محلياً، لكن يلزم تسجيل دخول المدير لنشر التحديث.")
            return
        }
        val publisher = catalogPublisher
        if (publisher == null) {
            emitMessage("تعذر النشر: خدمة Firebase غير مهيأة.")
            return
        }
        publisher.publishCatalog().fold(
            onSuccess = { count -> emitMessage("تم نشر التحديث إلى Firebase بنجاح (${count} موديل).") },
            onFailure = { error -> emitMessage("تم الحفظ محلياً لكن فشل النشر: ${error.message ?: "تحقق من الاتصال والصلاحيات"}.") }
        )
    }

    private suspend fun emitMessage(message: String) {
        _messages.emit(message)
    }

    class Factory(
        private val repository: GlassRepository,
        private val dataTransferManager: DataTransferManager,
        private val catalogPublisher: FirestoreCatalogPublisher? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, dataTransferManager, catalogPublisher) as T
        }
    }
}

package com.example.ui.screens

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import com.example.AhmedGlassApplication
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class AssistantMessage(val role: String, val text: String)

data class AssistantUiState(
    val messages: List<AssistantMessage> = emptyList(),
    val modelReady: Boolean = false,
    val modelDownloaded: Boolean = false,
    val loadingModel: Boolean = false,
    val downloading: Boolean = false,
    val downloadProgress: Int = 0,
    val busy: Boolean = false,
    val streamingText: String = "",
    val error: String? = null
)

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    companion object {
        private const val MODEL_FILE_NAME = "gemma-4-E2B-it.litertlm"
        private const val MODEL_URL =
            "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm"
        private const val PREFS_NAME = "ahmed_ai_local_chat"
        private const val HISTORY_KEY = "messages"
        private const val SYSTEM_INSTRUCTION =
            "أنت مساعد أحمد الذكي داخل تطبيق AHMED GLASS. أجب باللغة العربية وباللهجة العراقية عندما يناسب السياق. كن دقيقاً وواضحاً وودوداً. إذا لم تعرف معلومة فقل ذلك ولا تخترع. أنت تعمل محلياً دون اتصال بالإنترنت ولا تدّعِ أنك بحثت في الإنترنت أو اطلعت على قاعدة بيانات التطبيق ما لم تُمرر لك بياناتها صراحة. ساعد المستخدم في الأسئلة العامة واستخدم سياق المحادثة السابقة."
    }

    private val app = application
    private val engineExecutor = Executors.newSingleThreadExecutor()
    private val engineDispatcher = engineExecutor.asCoroutineDispatcher()
    private val engineScope = CoroutineScope(SupervisorJob() + engineDispatcher)
    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val modelFile: File
        get() {
            val directory = app.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(app.filesDir, "ai_models").apply { mkdirs() }
            return File(directory, MODEL_FILE_NAME)
        }

    private var engine: Engine? = null
    private var conversation: Conversation? = null
    private val preferences = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(AssistantUiState(messages = readHistory()))
    val state: StateFlow<AssistantUiState> = _state.asStateFlow()

    init {
        // Do not initialize the native LiteRT engine during app startup.
        // Native GPU delegate initialization can terminate the process on some devices.
        // Loading is now an explicit action from the assistant screen.
        val downloaded = modelFile.exists() && modelFile.length() > 1_000_000_000L
        _state.update { it.copy(modelDownloaded = downloaded) }
    }

    fun downloadModel() {
        if (_state.value.downloading || _state.value.loadingModel || _state.value.modelReady) return
        downloadScope.launch {
            try {
                _state.update { it.copy(downloading = true, downloadProgress = 0, error = null) }
                val destination = app.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: throw IllegalStateException("مساحة تنزيل التطبيق غير متاحة على هذا الجهاز.")
                val target = File(destination, MODEL_FILE_NAME)
                if (target.exists()) target.delete()

                val manager = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                val request = DownloadManager.Request(Uri.parse(MODEL_URL))
                    .setTitle("تنزيل نموذج مساعد أحمد")
                    .setDescription("Gemma 4 E2B • حوالي 2.6 GB • عبر Wi-Fi")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                    .setAllowedOverMetered(false)
                    .setAllowedOverRoaming(false)
                    .setDestinationInExternalFilesDir(
                        app,
                        Environment.DIRECTORY_DOWNLOADS,
                        MODEL_FILE_NAME
                    )
                val id = manager.enqueue(request)
                var completed = false
                while (!completed) {
                    delay(900)
                    val cursor = manager.query(DownloadManager.Query().setFilterById(id))
                    cursor?.use {
                        if (!it.moveToFirst()) throw IllegalStateException("تعذر العثور على مهمة التنزيل.")
                        val status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        val downloaded = it.getLong(
                            it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                        )
                        val total = it.getLong(
                            it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                        )
                        val percent = if (total > 0L) {
                            ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                        } else 0
                        _state.update { old -> old.copy(downloadProgress = percent) }
                        when (status) {
                            DownloadManager.STATUS_SUCCESSFUL -> completed = true
                            DownloadManager.STATUS_FAILED -> {
                                val reason = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                                throw IllegalStateException("فشل تنزيل النموذج (رمز $reason). تحقق من الاتصال والمساحة.")
                            }
                        }
                    } ?: throw IllegalStateException("تعذر متابعة تنزيل النموذج.")
                }
                if (!target.exists() || target.length() < 1_000_000_000L) {
                    throw IllegalStateException("ملف النموذج غير مكتمل. أعد المحاولة عبر Wi-Fi.")
                }
                _state.update {
                    it.copy(downloading = false, downloadProgress = 100, modelDownloaded = true)
                }
            } catch (error: Exception) {
                _state.update {
                    it.copy(downloading = false, error = error.message ?: "تعذر تنزيل النموذج.")
                }
            }
        }
    }

    fun loadModel() {
        if (_state.value.loadingModel || _state.value.modelReady) return
        if (!modelFile.exists() || modelFile.length() < 1_000_000_000L) {
            _state.update { it.copy(error = "ملف النموذج غير موجود أو غير مكتمل. نزّله أولاً.") }
            return
        }
        engineScope.launch {
            _state.update { it.copy(loadingModel = true, error = null) }
            try {
                val loaded = try {
                    Engine(
                        EngineConfig(
                            modelPath = modelFile.absolutePath,
                            backend = Backend.GPU(),
                            cacheDir = app.cacheDir.absolutePath
                        )
                    ).also { it.initialize() }
                } catch (_: Exception) {
                    Engine(
                        EngineConfig(
                            modelPath = modelFile.absolutePath,
                            backend = Backend.CPU(),
                            cacheDir = app.cacheDir.absolutePath
                        )
                    ).also { it.initialize() }
                }
                engine = loaded
                conversation = loaded.createConversation(
                    ConversationConfig(
                        systemInstruction = Contents.of(SYSTEM_INSTRUCTION),
                        initialMessages = _state.value.messages.takeLast(20).map {
                            if (it.role == "user") Message.user(it.text) else Message.model(it.text)
                        }
                    )
                )
                _state.update { it.copy(modelReady = true, loadingModel = false, error = null) }
            } catch (error: Exception) {
                conversation?.close()
                conversation = null
                engine?.close()
                engine = null
                _state.update {
                    it.copy(
                        modelReady = false,
                        loadingModel = false,
                        error = error.message ?: "تعذر تشغيل نموذج الذكاء الاصطناعي."
                    )
                }
            }
        }
    }

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || !_state.value.modelReady || _state.value.busy) return
        engineScope.launch {
            val updated = _state.value.messages + AssistantMessage("user", text)
            _state.update {
                it.copy(messages = updated, busy = true, streamingText = "", error = null)
            }
            saveHistory(updated)
            val response = StringBuilder()
            try {
                if (updated.size > 40) {
                    val previousConversation = conversation
                    conversation = engine?.createConversation(
                        ConversationConfig(
                            systemInstruction = Contents.of(SYSTEM_INSTRUCTION),
                            initialMessages = updated.dropLast(1).takeLast(20).map {
                                if (it.role == "user") Message.user(it.text) else Message.model(it.text)
                            }
                        )
                    )
                    previousConversation?.close()
                }
                val databaseContext = buildDatabaseContext(text)
                val prompt = when {
                    databaseContext != null -> "$databaseContext\n\nسؤال المستخدم: $text"
                    isCompatibilityQuestion(text) ->
                        "لم أعثر على موديل مطابق في قاعدة البيانات المحلية الحالية. لا تخمّن توافقاً من خارج البيانات. سؤال المستخدم: $text"
                    else -> text
                }
                checkNotNull(conversation).sendMessageAsync(prompt).collect { chunk ->
                    response.append(chunk.toString())
                    _state.update { it.copy(streamingText = response.toString()) }
                }
                val completed = updated + AssistantMessage("assistant", response.toString())
                _state.update { it.copy(messages = completed, busy = false, streamingText = "") }
                saveHistory(completed)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update {
                    it.copy(
                        busy = false,
                        streamingText = "",
                        error = error.message ?: "تعذر إنشاء الرد."
                    )
                }
            }
        }
    }

    fun clearConversation() {
        engineScope.launch {
            conversation?.close()
            conversation = engine?.createConversation(
                ConversationConfig(systemInstruction = Contents.of(SYSTEM_INSTRUCTION))
            )
            _state.update { it.copy(messages = emptyList(), streamingText = "", error = null) }
            saveHistory(emptyList())
        }
    }

    private suspend fun buildDatabaseContext(question: String): String? {
        val dao = (app as AhmedGlassApplication).database.glassCompatibilityDao()
        val phones = dao.getAllPhonesOnce()
        val groups = dao.getAllGroupsOnce()
        val normalizedQuestion = normalizeDigits(question.lowercase())
        val compactQuestion = compactForMatch(normalizedQuestion)

        val mentioned = phones.filter { phone ->
            val candidates = buildList {
                add(phone.modelName)
                add("${phone.brand} ${phone.modelName}")
                addAll(phone.aliases.split(',', ';', '/', '|'))
            }
            candidates.any { candidate ->
                val compactCandidate = compactForMatch(candidate)
                compactCandidate.length >= 3 && compactQuestion.contains(compactCandidate)
            }
        }

        val cartonNumbers = Regex(
            """(?:الكارتون|كارتون|كارتونة|carton)\s*(?:رقم)?\s*#?([0-9]+)""",
            RegexOption.IGNORE_CASE
        ).findAll(normalizedQuestion).mapNotNull { it.groupValues.getOrNull(1)?.toIntOrNull() }
            .distinct().toList()
        val cartonGroups = if (cartonNumbers.isEmpty()) {
            emptyList()
        } else {
            groups.filter { group ->
                cartonNumbers.any { number ->
                    group.code.equals("C$number-A", true) ||
                        group.code.equals("C$number-B", true) ||
                        group.code.equals("C$number-ALL", true)
                }
            }
        }

        val matchedGroupIds = (mentioned.mapNotNull { it.groupId } + cartonGroups.map { it.id }).toSet()
        if (mentioned.isEmpty() && cartonGroups.isEmpty()) return null

        val relevantPhones = (
            phones.filter { it.groupId != null && it.groupId in matchedGroupIds } +
                mentioned.filter { it.groupId == null }
            ).distinctBy { it.id }
        val groupById = groups.associateBy { it.id }
        val phonesByGroup = relevantPhones.groupBy { it.groupId }

        return buildString {
            appendLine("بيانات مرجعية مستخرجة مباشرة من قاعدة بيانات AHMED GLASS المحلية:")
            cartonNumbers.forEach { cartonNumber ->
                val groupsInCarton = cartonGroups.filter { it.code.startsWith("C$cartonNumber-", true) }
                if (groupsInCarton.isEmpty()) {
                    appendLine("لم يتم العثور على الكارتون رقم $cartonNumber في قاعدة البيانات.")
                } else {
                    val totalInCarton = groupsInCarton.sumOf { phonesByGroup[it.id]?.size ?: 0 }
                    appendLine("الكارتون رقم $cartonNumber يحتوي على $totalInCarton إدخال موديل موزعة على ${groupsInCarton.size} مجموعة:")
                    groupsInCarton.forEach { group ->
                        val members = phonesByGroup[group.id].orEmpty()
                        appendLine("مجموعة ${group.code.substringAfterLast('-')} (${members.size} موديل):")
                        members.forEach { phone ->
                            val verification = if (phone.isVerified) "مؤكد" else "غير مؤكد"
                            appendLine("- ${phone.brand} ${phone.modelName} (حالة التسجيل: $verification)")
                        }
                    }
                }
            }

            relevantPhones.groupBy { it.groupId }.forEach { (groupId, members) ->
                if (groupId == null) {
                    appendLine("موديلات مذكورة في السؤال لكنها غير مربوطة بمجموعة توافق:")
                    members.forEach { phone -> appendLine("- ${phone.brand} ${phone.modelName}") }
                } else if (cartonGroups.none { it.id == groupId }) {
                    val group = groupById[groupId]
                    appendLine("مجموعة التوافق ${group?.code ?: groupId} - ${group?.name.orEmpty()} (${members.size} موديل):")
                    members.forEach { phone ->
                        val verification = if (phone.isVerified) "مؤكد" else "غير مؤكد"
                        appendLine("- ${phone.brand} ${phone.modelName} (حالة التسجيل: $verification)")
                    }
                }
            }
            appendLine("قاعدة مهمة: التوافق يكون فقط بين الموديلات الموجودة داخل مجموعة التوافق نفسها. المجموعات المختلفة غير متوافقة مع بعضها حتى لو كانت ضمن الكارتونة نفسها.")
            appendLine("لا تستنتج توافقاً بين مجموعتين مختلفتين، ولا تضف موديلات غير موجودة في البيانات أعلاه.")
        }
    }

    private fun normalizeDigits(value: String): String = buildString {
        value.forEach { char ->
            append(
                when (char) {
                    '٠' -> '0'
                    '١' -> '1'
                    '٢' -> '2'
                    '٣' -> '3'
                    '٤' -> '4'
                    '٥' -> '5'
                    '٦' -> '6'
                    '٧' -> '7'
                    '٨' -> '8'
                    '٩' -> '9'
                    else -> char
                }
            )
        }
    }

    private fun isCompatibilityQuestion(question: String): Boolean {
        val value = question.lowercase()
        return listOf(
            "توافق", "متوافق", "الكارتون", "كارتون", "كارتونة",
            "الگلاس", "گلاس", "glass", "compatible", "compatibility"
        ).any { value.contains(it) }
    }

    private fun compactForMatch(value: String): String =
        value.lowercase().filter { it.isLetterOrDigit() }

    private fun readHistory(): List<AssistantMessage> = try {
        val json = JSONArray(preferences.getString(HISTORY_KEY, "[]"))
        buildList {
            for (index in 0 until json.length()) {
                val item = json.getJSONObject(index)
                add(AssistantMessage(item.optString("role"), item.optString("text")))
            }
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun saveHistory(messages: List<AssistantMessage>) {
        val json = JSONArray()
        messages.takeLast(80).forEach { item ->
            json.put(JSONObject().put("role", item.role).put("text", item.text))
        }
        preferences.edit().putString(HISTORY_KEY, json.toString()).apply()
    }

    override fun onCleared() {
        downloadScope.cancel()
        engineScope.launch {
            conversation?.close()
            conversation = null
            engine?.close()
            engine = null
        }.invokeOnCompletion {
            engineScope.cancel()
            engineDispatcher.close()
            engineExecutor.shutdown()
        }
        super.onCleared()
    }
}

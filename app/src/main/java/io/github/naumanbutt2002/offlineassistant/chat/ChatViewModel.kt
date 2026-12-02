package io.github.naumanbutt2002.offlineassistant.chat

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Debug
import android.os.SystemClock
import androidx.core.content.edit
import androidx.core.content.getSystemService
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.llm.GenerationEvent
import io.github.naumanbutt2002.offlineassistant.llm.LlmConfig
import io.github.naumanbutt2002.offlineassistant.llm.LlmEngine
import io.github.naumanbutt2002.offlineassistant.llm.LlmException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = LlmEngine.create(application)
    private val store = ModelStore(application)
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(ChatUiState(settings = readSettings()))
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    val adbPushPath: String get() = store.adbPushPath

    private var loadJob: Job? = null
    private var generationJob: Job? = null
    private var importJob: Job? = null
    private var nextMessageId = 0L

    init {
        viewModelScope.launch {
            val deviceRam = withContext(Dispatchers.IO) {
                store.deletePartialImports()
                deviceTotalRamBytes()
            }
            _state.update { it.copy(deviceRamBytes = deviceRam) }
            refreshModels(autoLoad = true)
        }
    }

    /** Called when the screen resumes, e.g. after the user ran `adb push` while the app was open. */
    fun onResume() {
        if (_state.value.modelState == ModelState.NoModel && importJob?.isActive != true) {
            viewModelScope.launch { refreshModels(autoLoad = true) }
        }
    }

    fun rescanModels() {
        viewModelScope.launch { refreshModels(autoLoad = _state.value.modelState == ModelState.NoModel) }
    }

    private suspend fun refreshModels(autoLoad: Boolean) {
        val models = withContext(Dispatchers.IO) { store.scan() }
        _state.update { it.copy(models = models) }
        if (!autoLoad) return
        val lastUsed = prefs.getString(KEY_LAST_MODEL, null)
        // The list is newest first, so with several models and none remembered, the newest wins.
        val pick = models.firstOrNull { it.path == lastUsed } ?: models.firstOrNull()
        if (pick != null) {
            load(pick)
        } else {
            _state.update { it.copy(modelState = ModelState.NoModel) }
        }
    }

    fun selectModel(model: ModelFile) {
        val current = _state.value.modelState
        if (current.model?.path == model.path && current !is ModelState.Failed) return
        load(model)
    }

    fun retryLoad() {
        _state.value.modelState.model?.let(::load)
    }

    private fun load(model: ModelFile) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            cancelGeneration()
            _state.update { it.copy(modelState = ModelState.Loading(model, SystemClock.elapsedRealtime())) }
            val settings = _state.value.settings
            val newState = try {
                val stats = engine.load(model.path, LlmConfig(contextSize = settings.contextSize, threads = settings.threads))
                prefs.edit { putString(KEY_LAST_MODEL, model.path) }
                ModelState.Ready(model, stats, ramAfterLoadBytes = withContext(Dispatchers.IO) { processPssBytes() })
            } catch (e: LlmException) {
                ModelState.Failed(model, e.message ?: getString(R.string.error_load_generic))
            }
            _state.update { it.copy(modelState = newState) }
        }
    }

    fun importModel(uri: Uri) {
        if (importJob?.isActive == true) return
        importJob = viewModelScope.launch {
            try {
                val model = store.import(uri) { progress -> _state.update { it.copy(import = progress) } }
                _state.update { it.copy(import = null) }
                refreshModels(autoLoad = false)
                load(model)
            } catch (e: CancellationException) {
                throw e
            } catch (e: ModelImportException) {
                showNotice(e.message)
            } catch (e: Exception) {
                showNotice(getString(R.string.import_error_failed, e.message ?: e.javaClass.simpleName))
            } finally {
                _state.update { it.copy(import = null) }
            }
        }
    }

    fun cancelImport() {
        importJob?.cancel()
    }

    fun setThreads(threads: Int) = updateSettings(_state.value.settings.copy(threads = threads))

    fun setContextSize(contextSize: Int) = updateSettings(_state.value.settings.copy(contextSize = contextSize))

    private fun updateSettings(settings: EngineSettings) {
        if (settings == _state.value.settings) return
        prefs.edit {
            putInt(KEY_THREADS, settings.threads)
            putInt(KEY_CONTEXT_SIZE, settings.contextSize)
        }
        _state.update { it.copy(settings = settings) }
        _state.value.modelState.model?.let(::load)
    }

    fun send(text: String) {
        val prompt = text.trim()
        val current = _state.value
        if (prompt.isEmpty() || !current.canSend) return

        val conversation = buildConversation(current.messages, prompt)
        val question = UiMessage(nextMessageId++, Author.USER, prompt)
        val replyId = nextMessageId++
        _state.update {
            it.copy(
                messages = it.messages + question + UiMessage(replyId, Author.ASSISTANT, "", isStreaming = true),
                isGenerating = true,
            )
        }

        generationJob = viewModelScope.launch {
            val peakPss = AtomicLong(0)
            val sampler = launch(Dispatchers.IO) {
                while (isActive) {
                    peakPss.accumulateAndGet(processPssBytes()) { a, b -> maxOf(a, b) }
                    delay(RAM_SAMPLE_INTERVAL_MS)
                }
            }
            val reply = StringBuilder()
            var done: GenerationEvent.Done? = null
            var error: String? = null
            try {
                engine.generate(conversation).collect { event ->
                    when (event) {
                        is GenerationEvent.Token -> {
                            reply.append(event.text)
                            updateMessage(replyId) { it.copy(text = reply.toString()) }
                        }
                        is GenerationEvent.Done -> done = event
                    }
                }
            } catch (e: LlmException) {
                error = e.message ?: getString(R.string.error_generate_generic)
            } finally {
                withContext(NonCancellable) {
                    sampler.cancelAndJoin()
                    peakPss.accumulateAndGet(withContext(Dispatchers.IO) { processPssBytes() }) { a, b -> maxOf(a, b) }
                }
                updateMessage(replyId) {
                    it.copy(
                        isStreaming = false,
                        stats = done?.stats,
                        peakRamBytes = peakPss.get(),
                        stoppedByUser = done?.stoppedByUser == true,
                        hitTokenLimit = done?.hitTokenLimit == true,
                        // No Done and no error: cancelled by a model reload.
                        error = error ?: if (done == null) getString(R.string.error_interrupted) else null,
                    )
                }
                _state.update { it.copy(isGenerating = false) }
            }
        }
    }

    fun stop() {
        engine.stop()
    }

    fun newChat() {
        viewModelScope.launch {
            cancelGeneration()
            _state.update { it.copy(messages = emptyList()) }
        }
    }

    fun noticeShown() {
        _state.update { it.copy(notice = null) }
    }

    private suspend fun cancelGeneration() {
        engine.stop()
        generationJob?.cancelAndJoin()
    }

    private fun updateMessage(id: Long, transform: (UiMessage) -> UiMessage) {
        _state.update { state ->
            state.copy(messages = state.messages.map { if (it.id == id) transform(it) else it })
        }
    }

    private fun showNotice(message: String?) {
        _state.update { it.copy(notice = message) }
    }

    private fun readSettings() = EngineSettings(
        threads = prefs.getInt(KEY_THREADS, EngineSettings().threads),
        contextSize = prefs.getInt(KEY_CONTEXT_SIZE, EngineSettings().contextSize),
    )

    private fun getString(resId: Int, vararg args: Any): String = getApplication<Application>().getString(resId, *args)

    private fun deviceTotalRamBytes(): Long? {
        val activityManager = getApplication<Application>().getSystemService<ActivityManager>() ?: return null
        return ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo).totalMem
    }

    override fun onCleared() {
        // viewModelScope is already cancelled here, and unload() must still run to free ~1 GB of native memory.
        engine.stop()
        CoroutineScope(Dispatchers.Default).launch { engine.unload() }
    }

    private companion object {
        const val PREFS_NAME = "chat"
        const val KEY_LAST_MODEL = "last_model_path"
        const val KEY_THREADS = "threads"
        const val KEY_CONTEXT_SIZE = "context_size"
        const val RAM_SAMPLE_INTERVAL_MS = 500L

        /** Proportional set size of this process (Java + native heap, mapped model pages), in bytes. Blocking. */
        fun processPssBytes(): Long = Debug.MemoryInfo().also(Debug::getMemoryInfo).totalPss * 1024L
    }
}

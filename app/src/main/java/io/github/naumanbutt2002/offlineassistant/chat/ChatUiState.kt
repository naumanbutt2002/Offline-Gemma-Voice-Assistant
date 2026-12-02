package io.github.naumanbutt2002.offlineassistant.chat

import io.github.naumanbutt2002.offlineassistant.llm.LlmConfig
import io.github.naumanbutt2002.offlineassistant.llm.GenerationStats
import io.github.naumanbutt2002.offlineassistant.llm.LoadStats

data class ChatUiState(
    val modelState: ModelState = ModelState.Scanning,
    val models: List<ModelFile> = emptyList(),
    val messages: List<UiMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val import: ImportProgress? = null,
    val settings: EngineSettings = EngineSettings(),
    val deviceRamBytes: Long? = null,
    /** One-off message for a snackbar; cleared with [ChatViewModel.noticeShown]. */
    val notice: String? = null,
) {
    val canSend: Boolean get() = modelState is ModelState.Ready && !isGenerating
}

sealed interface ModelState {
    data object Scanning : ModelState
    data object NoModel : ModelState

    /** [startedAtMs] is `SystemClock.elapsedRealtime()` when loading began. */
    data class Loading(val model: ModelFile, val startedAtMs: Long) : ModelState
    data class Ready(val model: ModelFile, val stats: LoadStats, val ramAfterLoadBytes: Long) : ModelState
    data class Failed(val model: ModelFile, val message: String) : ModelState
}

val ModelState.model: ModelFile?
    get() = when (this) {
        is ModelState.Loading -> model
        is ModelState.Ready -> model
        is ModelState.Failed -> model
        ModelState.Scanning, ModelState.NoModel -> null
    }

data class ModelFile(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val lastModified: Long,
    /** True if copied in with "Import model", false if pushed with adb into external app storage. */
    val imported: Boolean,
)

data class ImportProgress(val fileName: String, val copiedBytes: Long, val totalBytes: Long) {
    val fraction: Float? get() = if (totalBytes > 0) (copiedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else null
}

data class EngineSettings(val threads: Int = LlmConfig.AUTO_THREADS, val contextSize: Int = 2048) {
    companion object {
        /** [LlmConfig.AUTO_THREADS] (0) is shown as "Auto". */
        val THREAD_OPTIONS = listOf(LlmConfig.AUTO_THREADS, 1, 2, 4)
        val CONTEXT_OPTIONS = listOf(1024, 2048, 4096)
    }
}

enum class Author { USER, ASSISTANT }

data class UiMessage(
    val id: Long,
    val author: Author,
    val text: String,
    val isStreaming: Boolean = false,
    val stats: GenerationStats? = null,
    /** Highest process PSS sampled while this reply was generated. */
    val peakRamBytes: Long? = null,
    val stoppedByUser: Boolean = false,
    val hitTokenLimit: Boolean = false,
    val error: String? = null,
)

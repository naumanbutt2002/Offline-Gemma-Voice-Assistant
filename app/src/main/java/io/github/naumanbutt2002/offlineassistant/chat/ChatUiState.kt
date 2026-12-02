package io.github.naumanbutt2002.offlineassistant.chat

import io.github.naumanbutt2002.offlineassistant.llm.LlmConfig
import io.github.naumanbutt2002.offlineassistant.llm.GenerationStats
import io.github.naumanbutt2002.offlineassistant.llm.LoadStats
import io.github.naumanbutt2002.offlineassistant.ui.theme.ThemeMode

data class ChatUiState(
    val modelState: ModelState = ModelState.Scanning,
    val models: List<ModelFile> = emptyList(),
    val messages: List<UiMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val import: ImportProgress? = null,
    val settings: EngineSettings = EngineSettings(),
    val deviceRamBytes: Long? = null,
    /** Thread count "Auto" resolves to on this phone; null until read. */
    val autoThreads: Int? = null,
    val appearance: Appearance = Appearance(),
    /** One-off message for a snackbar; cleared with [ChatViewModel.noticeShown]. */
    val notice: String? = null,
) {
    val canSend: Boolean get() = modelState is ModelState.Ready && !isGenerating
}

sealed interface ModelState {
    data object Scanning : ModelState
    data object NoModel : ModelState

    /**
     * [startedAtMs] is `SystemClock.elapsedRealtime()` when loading began. [progress] is llama.cpp's
     * weight-loading progress (0..1), null before the first report; at 1 the context is being created.
     */
    data class Loading(val model: ModelFile, val startedAtMs: Long, val progress: Float? = null) : ModelState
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

/** Name for people: "gemma-3-1b-it-Q4_K_M.gguf" becomes "Gemma 3 1B". */
val ModelFile.displayName: String get() = ModelNames.displayName(name)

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

data class Appearance(val themeMode: ThemeMode = ThemeMode.SYSTEM, val wallpaperColors: Boolean = false)

enum class Author { USER, ASSISTANT }

data class UiMessage(
    val id: Long,
    val author: Author,
    val text: String,
    val isStreaming: Boolean = false,
    /** While streaming: text pieces received so far and when the first arrived (elapsedRealtime), for a live tok/s. */
    val liveTokens: Int = 0,
    val firstTokenAtMs: Long? = null,
    val stats: GenerationStats? = null,
    /** Highest process PSS sampled while this reply was generated. */
    val peakRamBytes: Long? = null,
    val stoppedByUser: Boolean = false,
    val hitTokenLimit: Boolean = false,
    val error: String? = null,
    /** Model and settings this reply was generated with; kept so later reloads don't relabel it. */
    val setup: ReplySetup? = null,
)

data class ReplySetup(val modelName: String, val modelFileName: String, val threads: Int, val contextSize: Int)

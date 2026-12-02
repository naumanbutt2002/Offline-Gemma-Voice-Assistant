package io.github.naumanbutt2002.offlineassistant.llm

import android.content.Context
import io.github.naumanbutt2002.offlineassistant.llm.internal.LlamaEngine
import kotlinx.coroutines.flow.Flow

/** Who said a chat message. Gemma has no system role; the engine folds SYSTEM into the first user turn. */
enum class Role { SYSTEM, USER, ASSISTANT }

data class ChatMessage(val role: Role, val text: String)

/** Runtime settings. Defaults target a 4 GB budget phone (Helio G85 / Unisoc T7250 class). */
data class LlmConfig(
    val contextSize: Int = 2048,
    /** CPU threads; [AUTO_THREADS] picks them from the core layout (see [CpuThreads]). */
    val threads: Int = AUTO_THREADS,
    val maxNewTokens: Int = 512,
    val temperature: Float = 0.7f,
    val topK: Int = 64,
    val topP: Float = 0.95f,
    val useMmap: Boolean = true,
) {
    companion object {
        const val AUTO_THREADS = 0
    }
}

/** Measured once per model load. */
data class LoadStats(
    val loadMs: Long,
    val modelDescription: String,
    val modelSizeBytes: Long,
    val parameterCount: Long,
    val contextSize: Int,
    val threads: Int,
    /** llama_print_system_info(): which CPU features (NEON, DOTPROD, I8MM...) the runtime uses. */
    val systemInfo: String,
)

/** Measured for every reply. All times are wall-clock milliseconds. */
data class GenerationStats(
    /** Tokens in the full formatted prompt for this turn. */
    val promptTokens: Int,
    /** Prompt tokens already in the KV cache from earlier turns, so not evaluated again. */
    val reusedTokens: Int,
    /** Time to evaluate the new (non-reused) prompt tokens. */
    val promptMs: Long,
    /** From generate() being called to the first token's text being available. */
    val timeToFirstTokenMs: Long,
    val generatedTokens: Int,
    /** Time spent sampling + decoding generated tokens (excludes prompt evaluation). */
    val decodeMs: Long,
) {
    val tokensPerSecond: Double
        get() = if (decodeMs <= 0 || generatedTokens == 0) 0.0 else generatedTokens * 1000.0 / decodeMs

    val promptTokensPerSecond: Double
        get() {
            val evaluated = promptTokens - reusedTokens
            return if (promptMs <= 0 || evaluated <= 0) 0.0 else evaluated * 1000.0 / promptMs
        }
}

sealed interface GenerationEvent {
    /** A piece of reply text (one token, or several bytes completing a UTF-8 character). Never empty. */
    data class Token(val text: String) : GenerationEvent

    /** Always the last event of a successful generation. */
    data class Done(val stats: GenerationStats, val stoppedByUser: Boolean, val hitTokenLimit: Boolean) : GenerationEvent
}

/**
 * On-device LLM. One model loaded at a time. All native work runs on one dedicated background thread,
 * so every method is safe to call from the main thread.
 */
interface LlmEngine {
    val isLoaded: Boolean

    /**
     * Loads a GGUF file from a local path. Unloads any previous model first. Throws [LlmException] on failure.
     * [onProgress] gets llama.cpp's weight-loading progress from 0 to 1, on the engine thread, possibly
     * many times per second; after 1 the engine still creates the context before returning.
     */
    suspend fun load(modelPath: String, config: LlmConfig = LlmConfig(), onProgress: (Float) -> Unit = {}): LoadStats

    /**
     * Streams a reply to the last USER message in [messages] (the full conversation so far, oldest first).
     * Prompt tokens shared with the previous turn are reused from the KV cache.
     * If the conversation does not fit in the context, the oldest turns (never the SYSTEM message
     * or the last USER message) are dropped.
     * Cancelling the collecting coroutine stops generation; [stop] stops it and still emits [GenerationEvent.Done].
     * Throws [LlmException] if no model is loaded or decoding fails.
     */
    fun generate(messages: List<ChatMessage>): Flow<GenerationEvent>

    /** Asks the running generation to finish after the current token. No-op when idle. */
    fun stop()

    /** Frees the model and context, unless [load] was called again after this call. */
    suspend fun unload()

    companion object {
        @Volatile
        private var instance: LlmEngine? = null

        /**
         * Returns the process-wide engine. llama.cpp state lives in native globals, so there is exactly one
         * engine (and one native thread) per process; a new ViewModel after `unload()` reuses it.
         */
        fun create(context: Context): LlmEngine =
            instance ?: synchronized(this) {
                instance ?: LlamaEngine(context.applicationContext).also { instance = it }
            }
    }
}

class LlmException(message: String) : Exception(message)

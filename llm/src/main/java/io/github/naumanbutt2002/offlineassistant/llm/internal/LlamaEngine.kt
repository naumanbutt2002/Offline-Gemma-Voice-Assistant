package io.github.naumanbutt2002.offlineassistant.llm.internal

import android.content.Context
import android.util.Log
import io.github.naumanbutt2002.offlineassistant.llm.ChatMessage
import io.github.naumanbutt2002.offlineassistant.llm.CpuThreads
import io.github.naumanbutt2002.offlineassistant.llm.GenerationEvent
import io.github.naumanbutt2002.offlineassistant.llm.GenerationStats
import io.github.naumanbutt2002.offlineassistant.llm.LlmConfig
import io.github.naumanbutt2002.offlineassistant.llm.LlmEngine
import io.github.naumanbutt2002.offlineassistant.llm.LlmException
import io.github.naumanbutt2002.offlineassistant.llm.LoadStats
import io.github.naumanbutt2002.offlineassistant.llm.Role
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * [LlmEngine] on llama.cpp. All native calls run on one dedicated thread ([dispatcher]); [mutex] makes
 * load / generate / unload mutually exclusive, so only one generation runs at a time.
 */
internal class LlamaEngine(context: Context) : LlmEngine {

    private val nativeLibDir: String = context.applicationInfo.nativeLibraryDir

    private val dispatcher = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "llm-native").apply { isDaemon = true }
    }.asCoroutineDispatcher()

    private val mutex = Mutex()

    /** Confined to [dispatcher]. */
    private var nativeReady = false
    private var config: LlmConfig = LlmConfig()

    @Volatile
    private var loaded = false

    private val stopRequested = AtomicBoolean(false)
    private val generationIds = AtomicLong(0)
    private val loadRequests = AtomicLong(0)

    /** Id of the running generation, 0 when idle. */
    private val activeGeneration = AtomicLong(0)

    override val isLoaded: Boolean get() = loaded

    override suspend fun load(modelPath: String, config: LlmConfig, onProgress: (Float) -> Unit): LoadStats {
        loadRequests.incrementAndGet()
        stop() // don't wait for a running reply to finish
        return mutex.withLock {
            withContext(dispatcher) {
                ensureNative()
                if (loaded) {
                    LlamaNative.nativeUnload()
                    loaded = false
                }
                val file = File(modelPath)
                if (!file.isFile || !file.canRead()) throw LlmException("Model file not readable: $modelPath")
                val threads = if (config.threads == LlmConfig.AUTO_THREADS) {
                    CpuThreads.recommended()
                } else {
                    config.threads.coerceIn(1, Runtime.getRuntime().availableProcessors().coerceAtLeast(1))
                }
                val contextSize = config.contextSize.coerceAtLeast(MIN_CONTEXT)

                val start = System.nanoTime()
                val rc = LlamaNative.nativeLoad(
                    modelPath,
                    config.useMmap,
                    contextSize,
                    threads,
                    config.temperature,
                    config.topK,
                    config.topP,
                    LoadProgressListener(onProgress),
                )
                val loadMs = (System.nanoTime() - start) / 1_000_000
                when (rc) {
                    LlamaNative.LOAD_OK -> Unit
                    LlamaNative.LOAD_ERR_MODEL -> throw LlmException("Could not load model (corrupt or unsupported GGUF?): $modelPath")
                    LlamaNative.LOAD_ERR_CONTEXT -> throw LlmException("Could not create a context of $contextSize tokens (out of memory?)")
                    LlamaNative.LOAD_ERR_SAMPLER -> throw LlmException("Could not create the sampler")
                    else -> throw LlmException("Model load failed (code $rc)")
                }
                this@LlamaEngine.config = config
                loaded = true
                LoadStats(
                    loadMs = loadMs,
                    modelDescription = LlamaNative.nativeModelDescription(),
                    modelSizeBytes = LlamaNative.nativeModelSize(),
                    parameterCount = LlamaNative.nativeModelParams(),
                    contextSize = LlamaNative.nativeContextSize(),
                    threads = threads,
                    systemInfo = LlamaNative.nativeSystemInfo(),
                ).also { Log.i(TAG, "Loaded in ${it.loadMs} ms: $it") }
            }
        }
    }

    override fun generate(messages: List<ChatMessage>): Flow<GenerationEvent> = flow {
        val startNs = System.nanoTime()
        mutex.withLock {
            if (!loaded) throw LlmException("No model loaded")
            if (messages.none { it.role == Role.USER }) throw LlmException("No user message to reply to")
            val cfg = config

            val id = generationIds.incrementAndGet()
            stopRequested.set(false)
            activeGeneration.set(id)
            try {
                val roles = Array(messages.size) { messages[it].role.wireName() }
                val contents = Array(messages.size) { messages[it].text.toByteArray(Charsets.UTF_8) }
                val out = LongArray(LlamaNative.STAT_COUNT)

                val prepRc = LlamaNative.nativePrepare(id, roles, contents, cfg.maxNewTokens, out)
                val promptTokens = out[LlamaNative.STAT_PROMPT_TOKENS].toInt()
                val reusedTokens = out[LlamaNative.STAT_REUSED_TOKENS].toInt()
                val promptMs = out[LlamaNative.STAT_PROMPT_US] / 1000
                if (out[LlamaNative.STAT_DROPPED_MESSAGES] > 0) {
                    Log.i(TAG, "Dropped ${out[LlamaNative.STAT_DROPPED_MESSAGES]} old message(s) to fit the context")
                }

                if (prepRc == LlamaNative.PREP_ABORTED) {
                    currentCoroutineContext().ensureActive()
                    val elapsed = (System.nanoTime() - startNs) / 1_000_000
                    emit(
                        GenerationEvent.Done(
                            GenerationStats(promptTokens, reusedTokens, promptMs, elapsed, 0, 0),
                            stoppedByUser = true,
                            hitTokenLimit = false,
                        ),
                    )
                    return@withLock
                }
                if (prepRc != LlamaNative.PREP_OK) throw LlmException(prepareError(prepRc))

                val status = IntArray(1)
                var generated = 0
                var firstPieceNs = -1L
                var stoppedByUser = false
                var hitTokenLimit = false
                val decodeStartNs = System.nanoTime()
                var decodeEndNs = decodeStartNs

                while (true) {
                    currentCoroutineContext().ensureActive()
                    if (stopRequested.get()) {
                        stoppedByUser = true
                        break
                    }
                    val bytes = LlamaNative.nativeNextToken(status)
                    decodeEndNs = System.nanoTime()
                    when (status[0]) {
                        LlamaNative.TOK_PIECE -> {
                            generated++
                            val text = bytes?.toString(Charsets.UTF_8).orEmpty()
                            if (text.isNotEmpty()) {
                                if (firstPieceNs < 0) firstPieceNs = decodeEndNs
                                emit(GenerationEvent.Token(text))
                            }
                        }
                        LlamaNative.TOK_EMPTY -> generated++
                        LlamaNative.TOK_EOG -> break
                        LlamaNative.TOK_LIMIT, LlamaNative.TOK_CONTEXT_FULL -> {
                            hitTokenLimit = true
                            break
                        }
                        LlamaNative.TOK_ABORTED -> {
                            stoppedByUser = true
                            break
                        }
                        else -> throw LlmException("Decoding failed after $generated tokens")
                    }
                }

                val endNs = System.nanoTime()
                val stats = GenerationStats(
                    promptTokens = promptTokens,
                    reusedTokens = reusedTokens,
                    promptMs = promptMs,
                    timeToFirstTokenMs = ((if (firstPieceNs >= 0) firstPieceNs else endNs) - startNs) / 1_000_000,
                    generatedTokens = generated,
                    decodeMs = (decodeEndNs - decodeStartNs) / 1_000_000,
                )
                emit(GenerationEvent.Done(stats, stoppedByUser = stoppedByUser, hitTokenLimit = hitTokenLimit))
            } finally {
                activeGeneration.compareAndSet(id, 0)
            }
        }
    }.flowOn(dispatcher)

    override fun stop() {
        stopRequested.set(true)
        val id = activeGeneration.get()
        // Also interrupts a long prompt evaluation; this native call only stores an atomic and is thread-safe.
        if (id != 0L && LlamaNative.isLibraryLoaded) LlamaNative.nativeRequestAbort(id)
    }

    override suspend fun unload() {
        // The engine is shared by the whole process: a load() requested after this call (a new screen
        // reopening the chat) wins, so a late unload from a destroyed screen never frees its model.
        val requestedAt = loadRequests.get()
        stop()
        mutex.withLock {
            withContext(dispatcher) {
                if (loaded && loadRequests.get() == requestedAt) {
                    LlamaNative.nativeUnload()
                    loaded = false
                }
            }
        }
    }

    /** Runs on [dispatcher]. */
    private fun ensureNative() {
        if (nativeReady) return
        try {
            LlamaNative.loadLibrary()
            LlamaNative.nativeInit(nativeLibDir)
        } catch (e: UnsatisfiedLinkError) {
            throw LlmException("Native library failed to load: ${e.message}")
        }
        if (LlamaNative.nativeBackendCount() == 0) {
            throw LlmException("No llama.cpp CPU backend found in $nativeLibDir")
        }
        nativeReady = true
    }

    private companion object {
        const val TAG = "OfflineLLM"
        const val MIN_CONTEXT = 256

        fun Role.wireName(): String = when (this) {
            Role.SYSTEM -> "system"
            Role.USER -> "user"
            Role.ASSISTANT -> "assistant"
        }

        fun prepareError(code: Int): String = when (code) {
            LlamaNative.PREP_ERR_NOT_LOADED -> "No model loaded"
            LlamaNative.PREP_ERR_TEMPLATE -> "The model's chat template is not supported"
            LlamaNative.PREP_ERR_TOO_LONG -> "The message is too long for the context window"
            LlamaNative.PREP_ERR_DECODE -> "Prompt evaluation failed"
            LlamaNative.PREP_ERR_TOKENIZE -> "Tokenization failed"
            LlamaNative.PREP_ERR_BAD_ARGS -> "Invalid conversation"
            else -> "Prompt preparation failed (code $code)"
        }
    }
}

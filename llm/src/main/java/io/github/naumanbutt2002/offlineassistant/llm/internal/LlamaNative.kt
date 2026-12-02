package io.github.naumanbutt2002.offlineassistant.llm.internal

/**
 * JNI surface of liboffline_llm.so (see src/main/cpp/llm_jni.cpp).
 *
 * Every function except [nativeRequestAbort] must be called from the engine's single native thread.
 * Text is passed as UTF-8 byte arrays because JNI strings use "modified UTF-8", which breaks emoji.
 */
internal object LlamaNative {

    // nativeLoad results
    const val LOAD_OK = 0
    const val LOAD_ERR_MODEL = 1
    const val LOAD_ERR_CONTEXT = 2
    const val LOAD_ERR_SAMPLER = 3

    // nativePrepare results
    const val PREP_OK = 0
    const val PREP_ABORTED = 1
    const val PREP_ERR_NOT_LOADED = -1
    const val PREP_ERR_TEMPLATE = -2
    const val PREP_ERR_TOO_LONG = -3
    const val PREP_ERR_DECODE = -4
    const val PREP_ERR_TOKENIZE = -5
    const val PREP_ERR_BAD_ARGS = -6

    // nativeNextToken status (status[0])
    const val TOK_PIECE = 0
    const val TOK_EMPTY = 1
    const val TOK_EOG = 2
    const val TOK_LIMIT = 3
    const val TOK_CONTEXT_FULL = 4
    const val TOK_ABORTED = 5
    const val TOK_ERROR = -1

    // nativePrepare outStats indices
    const val STAT_PROMPT_TOKENS = 0
    const val STAT_REUSED_TOKENS = 1
    const val STAT_PROMPT_US = 2
    const val STAT_DROPPED_MESSAGES = 3
    const val STAT_COUNT = 4

    @Volatile
    private var libraryLoaded = false

    /** Loads liboffline_llm.so (and, through the dynamic linker, llama/ggml/c++_shared). Idempotent. */
    @Synchronized
    fun loadLibrary() {
        if (libraryLoaded) return
        System.loadLibrary("offline_llm")
        libraryLoaded = true
    }

    val isLibraryLoaded: Boolean get() = libraryLoaded

    /** Routes llama.cpp logs to logcat, loads the ggml CPU backend variants from [nativeLibDir], inits llama. */
    @JvmStatic external fun nativeInit(nativeLibDir: String)

    /** Number of registered ggml backends (0 means no CPU backend could be loaded). */
    @JvmStatic external fun nativeBackendCount(): Int

    /** Frees any loaded model, then loads [path] and creates the context and sampler. Returns LOAD_*. */
    @JvmStatic external fun nativeLoad(
        path: String,
        useMmap: Boolean,
        nCtx: Int,
        nThreads: Int,
        temperature: Float,
        topK: Int,
        topP: Float,
        progressListener: LoadProgressListener?,
    ): Int

    @JvmStatic external fun nativeModelDescription(): String
    @JvmStatic external fun nativeModelSize(): Long
    @JvmStatic external fun nativeModelParams(): Long
    @JvmStatic external fun nativeContextSize(): Int
    @JvmStatic external fun nativeSystemInfo(): String

    /** Thread-safe: aborts prompt evaluation / decoding of generation [generationId] if it is the active one. */
    @JvmStatic external fun nativeRequestAbort(generationId: Long)

    /**
     * Formats [roles]/[contents] (parallel arrays; roles are "system", "user" or "assistant"; contents are
     * UTF-8) with the model's chat template, fits it into the context, reuses the cached prefix and
     * evaluates the rest. Fills [outStats] (size [STAT_COUNT]). Returns PREP_*.
     */
    @JvmStatic external fun nativePrepare(
        generationId: Long,
        roles: Array<String>,
        contents: Array<ByteArray>,
        maxNewTokens: Int,
        outStats: LongArray,
    ): Int

    /** Samples the next token. Writes TOK_* to status[0]; returns the UTF-8 bytes when the status is TOK_PIECE. */
    @JvmStatic external fun nativeNextToken(status: IntArray): ByteArray?

    /** Forgets the KV cache (the next prompt is evaluated from scratch). */
    @JvmStatic external fun nativeClearCache()

    /** Frees model, context and sampler. */
    @JvmStatic external fun nativeUnload()
}

/** Called from native code (on the engine thread) with model-load progress from 0 to 1. */
internal fun interface LoadProgressListener {
    fun onProgress(progress: Float)
}

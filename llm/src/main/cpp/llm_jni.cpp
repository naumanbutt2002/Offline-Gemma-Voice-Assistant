// JNI bridge between io.github.naumanbutt2002.offlineassistant.llm.internal.LlamaNative and llama.cpp.
//
// Threading: every function except nativeRequestAbort() must be called from ONE thread (the Kotlin
// engine uses a single-thread dispatcher). nativeRequestAbort() only stores an atomic and may be
// called from any thread.
//
// Text crosses the boundary as UTF-8 byte arrays, not jstring: JNI's NewStringUTF/GetStringUTFChars
// use "modified UTF-8", which mangles 4-byte characters such as emoji.

#include <android/log.h>
#include <jni.h>

#include <algorithm>
#include <atomic>
#include <cstdint>
#include <cstring>
#include <string>
#include <vector>

#include "common.h"
#include "ggml-backend.h"
#include "llama.h"
#include "sampling.h"

#define LOG_TAG "OfflineLLM"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

#define JNI_FN(name) Java_io_github_naumanbutt2002_offlineassistant_llm_internal_LlamaNative_##name

namespace {

// ---- Status / error codes (mirrored in LlamaNative.kt) ---------------------------------------

// nativeLoad
constexpr jint LOAD_OK = 0;
constexpr jint LOAD_ERR_MODEL = 1;
constexpr jint LOAD_ERR_CONTEXT = 2;
constexpr jint LOAD_ERR_SAMPLER = 3;

// nativePrepare
constexpr jint PREP_OK = 0;
constexpr jint PREP_ERR_NOT_LOADED = -1;
constexpr jint PREP_ERR_TEMPLATE = -2;
constexpr jint PREP_ERR_TOO_LONG = -3;
constexpr jint PREP_ERR_DECODE = -4;
constexpr jint PREP_ERR_TOKENIZE = -5;
constexpr jint PREP_ERR_BAD_ARGS = -6;
constexpr jint PREP_ABORTED = 1;

// nativeNextToken (written to status[0])
constexpr jint TOK_PIECE = 0;          // returned bytes are a non-empty, complete UTF-8 piece
constexpr jint TOK_EMPTY = 1;          // a token was generated but has no complete text yet (partial UTF-8)
constexpr jint TOK_EOG = 2;            // end of generation token sampled (not part of the output)
constexpr jint TOK_LIMIT = 3;          // maxNewTokens reached
constexpr jint TOK_CONTEXT_FULL = 4;   // KV cache full
constexpr jint TOK_ABORTED = 5;        // nativeRequestAbort() hit during decode
constexpr jint TOK_ERROR = -1;

// nativePrepare out stats indices
constexpr int STAT_PROMPT_TOKENS = 0;
constexpr int STAT_REUSED_TOKENS = 1;
constexpr int STAT_PROMPT_US = 2;
constexpr int STAT_DROPPED_MESSAGES = 3;
constexpr int STAT_COUNT = 4;

constexpr int N_BATCH = 512;
// Micro-batch for the compute graph. Gemma 3 has a 262k vocabulary, and llama.cpp reserves its compute
// buffer for the worst case of logits over a whole micro-batch: 512 costs ~527 MiB, 128 about a quarter.
constexpr int N_UBATCH = 128;

// ---- State --------------------------------------------------------------------------------

llama_model * g_model = nullptr;
llama_context * g_ctx = nullptr;
common_sampler * g_sampler = nullptr;
common_params_sampling g_sparams;  // kept so each reply can get a fresh sampler
common_batch g_batch;

// Exact mirror of the tokens held in the KV cache for sequence 0 (position i == index i).
std::vector<llama_token> g_kv_tokens;

// Per-reply state.
int g_max_new_tokens = 0;
int g_n_generated = 0;
llama_token g_pending = LLAMA_TOKEN_NULL;  // sampled, returned to Kotlin, not yet decoded
std::string g_utf8_cache;                   // bytes of an incomplete UTF-8 character

// Abort: a generation id is aborted when g_abort_id == g_active_id (ids are > 0).
std::atomic<int64_t> g_active_id{0};
std::atomic<int64_t> g_abort_id{0};

bool g_initialized = false;

bool abort_requested() {
    const int64_t active = g_active_id.load(std::memory_order_relaxed);
    return active != 0 && g_abort_id.load(std::memory_order_relaxed) == active;
}

bool abort_callback(void * /*data*/) {
    return abort_requested();
}

// ---- Logging --------------------------------------------------------------------------------

int g_last_log_prio = ANDROID_LOG_INFO;

void log_callback(ggml_log_level level, const char * text, void * /*user*/) {
    int prio;
    switch (level) {
        case GGML_LOG_LEVEL_ERROR: prio = ANDROID_LOG_ERROR; break;
        case GGML_LOG_LEVEL_WARN:  prio = ANDROID_LOG_WARN;  break;
        case GGML_LOG_LEVEL_INFO:  prio = ANDROID_LOG_INFO;  break;
        case GGML_LOG_LEVEL_CONT:  prio = g_last_log_prio;   break;
        case GGML_LOG_LEVEL_DEBUG:
        default:                   prio = ANDROID_LOG_DEBUG; break;
    }
    if (level != GGML_LOG_LEVEL_CONT) g_last_log_prio = prio;
    if (prio < ANDROID_LOG_INFO || text == nullptr) return;
    // Skip the progress dots and bare newlines llama.cpp prints while loading.
    if (level == GGML_LOG_LEVEL_CONT && (text[0] == '.' || text[0] == '\n') && strlen(text) <= 2) return;
    __android_log_write(prio, LOG_TAG, text);
}

// ---- Helpers --------------------------------------------------------------------------------

int64_t now_us() { return ggml_time_us(); }

// Forwards llama.cpp's model-load progress (0..1) to a Kotlin LoadProgressListener. Runs on the
// thread that called nativeLoad, so the JNIEnv from that call is valid here.
struct ProgressBridge {
    JNIEnv * env;
    jobject listener;
    jmethodID on_progress;
};

bool progress_callback(float progress, void * user_data) {
    auto * bridge = static_cast<ProgressBridge *>(user_data);
    bridge->env->CallVoidMethod(bridge->listener, bridge->on_progress, static_cast<jfloat>(progress));
    if (bridge->env->ExceptionCheck()) {
        bridge->env->ExceptionClear();  // a failing listener must not abort the load
    }
    return true;
}

std::string jbytes_to_string(JNIEnv * env, jbyteArray arr) {
    if (arr == nullptr) return {};
    const jsize n = env->GetArrayLength(arr);
    std::string s(static_cast<size_t>(n), '\0');
    if (n > 0) env->GetByteArrayRegion(arr, 0, n, reinterpret_cast<jbyte *>(&s[0]));
    return s;
}

std::string jstring_to_string(JNIEnv * env, jstring str) {
    if (str == nullptr) return {};
    const char * chars = env->GetStringUTFChars(str, nullptr);
    std::string s(chars ? chars : "");
    if (chars) env->ReleaseStringUTFChars(str, chars);
    return s;
}

jbyteArray to_jbytes(JNIEnv * env, const std::string & s) {
    jbyteArray arr = env->NewByteArray(static_cast<jsize>(s.size()));
    if (arr != nullptr && !s.empty()) {
        env->SetByteArrayRegion(arr, 0, static_cast<jsize>(s.size()), reinterpret_cast<const jbyte *>(s.data()));
    }
    return arr;
}

// Moves every complete UTF-8 character from the front of `cache` into the result. An incomplete
// character at the end stays in `cache` for the next token. Invalid bytes become U+FFFD so they
// never block the stream.
std::string take_complete_utf8(std::string & cache) {
    static const char kReplacement[] = "\xEF\xBF\xBD";
    std::string out;
    out.reserve(cache.size());
    const auto * b = reinterpret_cast<const unsigned char *>(cache.data());
    const size_t n = cache.size();
    size_t i = 0;
    while (i < n) {
        const unsigned char c = b[i];
        size_t len;
        if (c < 0x80) len = 1;
        else if ((c & 0xE0) == 0xC0) len = 2;
        else if ((c & 0xF0) == 0xE0) len = 3;
        else if ((c & 0xF8) == 0xF0) len = 4;
        else { out += kReplacement; i += 1; continue; }  // stray continuation byte or invalid lead

        bool valid = true;
        bool incomplete = false;
        for (size_t k = 1; k < len; ++k) {
            if (i + k >= n) { incomplete = true; break; }
            if ((b[i + k] & 0xC0) != 0x80) { valid = false; break; }
        }
        if (!valid) { out += kReplacement; i += 1; continue; }
        if (incomplete) break;  // keep the tail for the next token
        out.append(cache, i, len);
        i += len;
    }
    cache.erase(0, i);
    return out;
}

std::string token_to_piece(llama_token token) {
    const llama_vocab * vocab = llama_model_get_vocab(g_model);
    std::string piece(32, '\0');
    // special = false: control tokens (e.g. <start_of_turn>) render as nothing.
    int32_t n = llama_token_to_piece(vocab, token, &piece[0], static_cast<int32_t>(piece.size()), 0, false);
    if (n < 0) {
        piece.resize(static_cast<size_t>(-n));
        n = llama_token_to_piece(vocab, token, &piece[0], static_cast<int32_t>(piece.size()), 0, false);
    }
    piece.resize(n > 0 ? static_cast<size_t>(n) : 0);
    return piece;
}

bool tokenize(const std::string & text, std::vector<llama_token> & out) {
    const llama_vocab * vocab = llama_model_get_vocab(g_model);
    // add_special = true: exactly one BOS for the whole prompt. parse_special = true: the template's
    // <start_of_turn>/<end_of_turn> markers become control tokens.
    int32_t n_max = static_cast<int32_t>(text.size()) + 8;
    out.resize(static_cast<size_t>(n_max));
    int32_t n = llama_tokenize(vocab, text.data(), static_cast<int32_t>(text.size()), out.data(), n_max, true, true);
    if (n == INT32_MIN) return false;
    if (n < 0) {
        out.resize(static_cast<size_t>(-n));
        n = llama_tokenize(vocab, text.data(), static_cast<int32_t>(text.size()), out.data(), -n, true, true);
        if (n < 0) return false;
    }
    out.resize(static_cast<size_t>(n));
    return true;
}

struct Msg {
    std::string role;
    std::string content;
};

bool format_chat(const std::vector<Msg> & msgs, std::string & out) {
    const char * tmpl = llama_model_chat_template(g_model, nullptr);
    if (tmpl == nullptr) {
        LOGW("model has no chat template, falling back to gemma");
        tmpl = "gemma";
    }
    std::vector<llama_chat_message> chat;
    chat.reserve(msgs.size());
    size_t total = 0;
    for (const auto & m : msgs) {
        chat.push_back({m.role.c_str(), m.content.c_str()});
        total += m.role.size() + m.content.size();
    }
    std::vector<char> buf(total * 2 + 256);
    int32_t n = llama_chat_apply_template(tmpl, chat.data(), chat.size(), true, buf.data(), static_cast<int32_t>(buf.size()));
    if (n < 0) return false;
    if (static_cast<size_t>(n) > buf.size()) {
        buf.resize(static_cast<size_t>(n));
        n = llama_chat_apply_template(tmpl, chat.data(), chat.size(), true, buf.data(), static_cast<int32_t>(buf.size()));
        if (n < 0) return false;
    }
    out.assign(buf.data(), static_cast<size_t>(n));
    return true;
}

// Removes KV entries at positions >= keep and shrinks the mirror. Clears everything if a partial
// removal is not supported.
void kv_truncate(size_t keep) {
    llama_memory_t mem = llama_get_memory(g_ctx);
    if (!llama_memory_seq_rm(mem, 0, static_cast<llama_pos>(keep), -1)) {
        LOGW("partial KV removal failed, clearing the cache");
        llama_memory_clear(mem, false);
        keep = 0;
    }
    if (g_kv_tokens.size() > keep) g_kv_tokens.resize(keep);
}

// Decodes one token at the end of the KV cache with logits. Returns llama_process' result.
int32_t decode_one(llama_token token) {
    g_batch.clear();
    g_batch.add(token, static_cast<llama_pos>(g_kv_tokens.size()), 0, true);
    const int32_t rc = llama_process(g_ctx, LLAMA_PROCESS_TYPE_DECODE, g_batch.get());
    if (rc == 0) g_kv_tokens.push_back(token);
    return rc;
}

void reset_reply_state() {
    g_n_generated = 0;
    g_pending = LLAMA_TOKEN_NULL;
    g_utf8_cache.clear();
}

void free_all() {
    if (g_sampler) { common_sampler_free(g_sampler); g_sampler = nullptr; }
    g_batch = common_batch();
    if (g_ctx) { llama_free(g_ctx); g_ctx = nullptr; }
    if (g_model) { llama_model_free(g_model); g_model = nullptr; }
    g_kv_tokens.clear();
    reset_reply_state();
}

}  // namespace

// ================================================================================================
// JNI
// ================================================================================================

extern "C" JNIEXPORT void JNICALL
JNI_FN(nativeInit)(JNIEnv * env, jclass, jstring jNativeLibDir) {
    if (g_initialized) return;
    llama_log_set(log_callback, nullptr);

    const std::string dir = jstring_to_string(env, jNativeLibDir);
    LOGI("loading ggml backends from %s", dir.c_str());
    // Picks the best libggml-cpu-android_*.so variant for this CPU (needs the .so files extracted
    // to nativeLibraryDir, i.e. legacy JNI packaging).
    ggml_backend_load_all_from_path(dir.c_str());
    llama_backend_init();

    for (size_t i = 0; i < ggml_backend_reg_count(); ++i) {
        LOGI("backend registered: %s", ggml_backend_reg_name(ggml_backend_reg_get(i)));
    }
    if (ggml_backend_reg_count() == 0) {
        LOGE("no ggml backend could be loaded from %s", dir.c_str());
    }
    g_initialized = true;
}

extern "C" JNIEXPORT jint JNICALL
JNI_FN(nativeBackendCount)(JNIEnv *, jclass) {
    return static_cast<jint>(ggml_backend_reg_count());
}

extern "C" JNIEXPORT jint JNICALL
JNI_FN(nativeLoad)(JNIEnv * env, jclass, jstring jPath, jboolean useMmap, jint nCtx, jint nThreads,
                   jfloat temperature, jint topK, jfloat topP, jobject progressListener) {
    free_all();

    const std::string path = jstring_to_string(env, jPath);

    llama_model_params mparams = llama_model_default_params();
    mparams.n_gpu_layers = 0;
    mparams.load_mode = useMmap ? LLAMA_LOAD_MODE_MMAP : LLAMA_LOAD_MODE_NONE;

    ProgressBridge bridge{env, progressListener, nullptr};
    if (progressListener != nullptr) {
        jclass cls = env->GetObjectClass(progressListener);
        bridge.on_progress = env->GetMethodID(cls, "onProgress", "(F)V");
        env->DeleteLocalRef(cls);
        if (bridge.on_progress != nullptr) {
            mparams.progress_callback = progress_callback;
            mparams.progress_callback_user_data = &bridge;
        } else {
            env->ExceptionClear();
        }
    }

    LOGI("loading model %s (mmap=%d, n_ctx=%d, threads=%d)", path.c_str(), (int) useMmap, nCtx, nThreads);
    g_model = llama_model_load_from_file(path.c_str(), mparams);
    if (g_model == nullptr) {
        LOGE("llama_model_load_from_file failed");
        return LOAD_ERR_MODEL;
    }

    llama_context_params cparams = llama_context_default_params();
    cparams.n_ctx = static_cast<uint32_t>(nCtx > 0 ? nCtx : 2048);
    cparams.n_batch = N_BATCH;
    cparams.n_ubatch = N_UBATCH;
    cparams.n_seq_max = 1;
    cparams.n_threads = nThreads > 0 ? nThreads : 4;
    cparams.n_threads_batch = cparams.n_threads;
    cparams.swa_full = true;  // full-size SWA cache so prompt-prefix reuse is always valid (Gemma 3 uses SWA)
    cparams.no_perf = true;
    cparams.abort_callback = abort_callback;
    cparams.abort_callback_data = nullptr;

    g_ctx = llama_init_from_model(g_model, cparams);
    if (g_ctx == nullptr) {
        LOGE("llama_init_from_model failed");
        free_all();
        return LOAD_ERR_CONTEXT;
    }
    g_batch = common_batch(g_ctx);

    common_params_sampling & sparams = g_sparams;
    sparams = common_params_sampling();
    sparams.temp = temperature;
    sparams.top_k = topK;
    sparams.top_p = topP;
    g_sampler = common_sampler_init(g_model, sparams);
    if (g_sampler == nullptr) {
        LOGE("common_sampler_init failed");
        free_all();
        return LOAD_ERR_SAMPLER;
    }

    LOGI("model loaded: n_ctx=%u, n_ctx_train=%d, swa=%d",
         llama_n_ctx(g_ctx), llama_model_n_ctx_train(g_model), llama_model_n_swa(g_model));
    return LOAD_OK;
}

extern "C" JNIEXPORT jstring JNICALL
JNI_FN(nativeModelDescription)(JNIEnv * env, jclass) {
    if (g_model == nullptr) return env->NewStringUTF("");
    char buf[256] = {0};
    llama_model_desc(g_model, buf, sizeof(buf));
    // Keep it plain ASCII for NewStringUTF.
    for (char & c : buf) if (static_cast<unsigned char>(c) >= 0x80) c = '?';
    return env->NewStringUTF(buf);
}

extern "C" JNIEXPORT jlong JNICALL
JNI_FN(nativeModelSize)(JNIEnv *, jclass) {
    return g_model ? static_cast<jlong>(llama_model_size(g_model)) : 0;
}

extern "C" JNIEXPORT jlong JNICALL
JNI_FN(nativeModelParams)(JNIEnv *, jclass) {
    return g_model ? static_cast<jlong>(llama_model_n_params(g_model)) : 0;
}

extern "C" JNIEXPORT jint JNICALL
JNI_FN(nativeContextSize)(JNIEnv *, jclass) {
    return g_ctx ? static_cast<jint>(llama_n_ctx(g_ctx)) : 0;
}

extern "C" JNIEXPORT jstring JNICALL
JNI_FN(nativeSystemInfo)(JNIEnv * env, jclass) {
    return env->NewStringUTF(llama_print_system_info());
}

extern "C" JNIEXPORT void JNICALL
JNI_FN(nativeRequestAbort)(JNIEnv *, jclass, jlong generationId) {
    g_abort_id.store(generationId, std::memory_order_relaxed);
}

// Formats the conversation, fits it into the context, reuses the cached prefix, evaluates the rest.
// outStats: [promptTokens, reusedTokens, promptMicros, droppedMessages].
extern "C" JNIEXPORT jint JNICALL
JNI_FN(nativePrepare)(JNIEnv * env, jclass, jlong generationId, jobjectArray jRoles, jobjectArray jContents,
                      jint maxNewTokens, jlongArray jOutStats) {
    g_active_id.store(generationId, std::memory_order_relaxed);
    reset_reply_state();

    if (g_model == nullptr || g_ctx == nullptr || g_sampler == nullptr) return PREP_ERR_NOT_LOADED;
    if (jRoles == nullptr || jContents == nullptr) return PREP_ERR_BAD_ARGS;
    const jsize n_msgs = env->GetArrayLength(jRoles);
    if (n_msgs == 0 || n_msgs != env->GetArrayLength(jContents)) return PREP_ERR_BAD_ARGS;

    std::vector<Msg> msgs;
    msgs.reserve(static_cast<size_t>(n_msgs));
    for (jsize i = 0; i < n_msgs; ++i) {
        auto jr = static_cast<jstring>(env->GetObjectArrayElement(jRoles, i));
        auto jc = static_cast<jbyteArray>(env->GetObjectArrayElement(jContents, i));
        Msg m{jstring_to_string(env, jr), jbytes_to_string(env, jc)};
        env->DeleteLocalRef(jr);
        env->DeleteLocalRef(jc);
        if (m.role != "system" && m.role != "user" && m.role != "assistant") return PREP_ERR_BAD_ARGS;
        msgs.push_back(std::move(m));
    }

    int last_user = -1;
    for (int i = static_cast<int>(msgs.size()) - 1; i >= 0; --i) {
        if (msgs[static_cast<size_t>(i)].role == "user") { last_user = i; break; }
    }
    if (last_user < 0) return PREP_ERR_BAD_ARGS;

    const int n_ctx = static_cast<int>(llama_n_ctx(g_ctx));
    g_max_new_tokens = std::max(1, static_cast<int>(maxNewTokens));
    int budget = n_ctx - g_max_new_tokens;
    if (budget < n_ctx / 4) {
        LOGW("maxNewTokens=%d leaves too little prompt room in n_ctx=%d", g_max_new_tokens, n_ctx);
        budget = n_ctx / 4;
    }

    // ---- format + fit -----------------------------------------------------------------------
    std::string prompt;
    std::vector<llama_token> tokens;
    int dropped = 0;
    while (true) {
        if (!format_chat(msgs, prompt)) {
            LOGE("llama_chat_apply_template failed");
            return PREP_ERR_TEMPLATE;
        }
        if (!tokenize(prompt, tokens)) {
            LOGE("tokenization failed");
            return PREP_ERR_TOKENIZE;
        }
        if (static_cast<int>(tokens.size()) <= budget) break;

        // Drop the oldest non-system message before the last user turn; take its answer with it.
        int idx = -1;
        for (int i = 0; i < last_user; ++i) {
            if (msgs[static_cast<size_t>(i)].role != "system") { idx = i; break; }
        }
        if (idx < 0) {
            LOGE("prompt does not fit: %zu tokens, budget %d", tokens.size(), budget);
            return PREP_ERR_TOO_LONG;
        }
        int count = 1;
        if (msgs[static_cast<size_t>(idx)].role == "user" && idx + 1 < last_user &&
            msgs[static_cast<size_t>(idx + 1)].role == "assistant") {
            count = 2;
        }
        msgs.erase(msgs.begin() + idx, msgs.begin() + idx + count);
        last_user -= count;
        dropped += count;
    }
    if (dropped > 0) LOGI("dropped %d old message(s) to fit the context", dropped);

    // ---- prefix reuse ------------------------------------------------------------------------
    size_t n_reuse = 0;
    const size_t max_common = std::min(tokens.size(), g_kv_tokens.size());
    while (n_reuse < max_common && tokens[n_reuse] == g_kv_tokens[n_reuse]) ++n_reuse;
    if (n_reuse == tokens.size()) --n_reuse;  // always evaluate at least one token to get logits
    if (n_reuse < g_kv_tokens.size()) kv_truncate(n_reuse);
    n_reuse = g_kv_tokens.size();

    // ---- evaluate the rest -------------------------------------------------------------------
    const int64_t t0 = now_us();
    jint result = PREP_OK;
    for (size_t i = n_reuse; i < tokens.size(); i += N_BATCH) {
        if (abort_requested()) { result = PREP_ABORTED; break; }
        const size_t n = std::min(static_cast<size_t>(N_BATCH), tokens.size() - i);
        g_batch.clear();
        for (size_t j = 0; j < n; ++j) {
            const size_t pos = i + j;
            g_batch.add(tokens[pos], static_cast<llama_pos>(pos), 0, pos == tokens.size() - 1);
        }
        const int32_t rc = llama_process(g_ctx, LLAMA_PROCESS_TYPE_DECODE, g_batch.get());
        if (rc != 0) {
            // Drop whatever part of this batch made it into memory so the mirror stays exact.
            kv_truncate(g_kv_tokens.size());
            if (rc == 2) { result = PREP_ABORTED; break; }
            LOGE("llama_process failed (%d) at prompt token %zu", rc, i);
            result = PREP_ERR_DECODE;
            break;
        }
        g_kv_tokens.insert(g_kv_tokens.end(), tokens.begin() + static_cast<long>(i),
                           tokens.begin() + static_cast<long>(i + n));
    }
    const int64_t prompt_us = now_us() - t0;

    if (jOutStats != nullptr && env->GetArrayLength(jOutStats) >= STAT_COUNT) {
        jlong stats[STAT_COUNT];
        stats[STAT_PROMPT_TOKENS] = static_cast<jlong>(tokens.size());
        stats[STAT_REUSED_TOKENS] = static_cast<jlong>(n_reuse);
        stats[STAT_PROMPT_US] = static_cast<jlong>(prompt_us);
        stats[STAT_DROPPED_MESSAGES] = dropped;
        env->SetLongArrayRegion(jOutStats, 0, STAT_COUNT, stats);
    }
    if (result != PREP_OK) return result;

    LOGI("prompt: %zu tokens, %zu reused, %zu evaluated in %.1f ms",
         tokens.size(), n_reuse, tokens.size() - n_reuse, prompt_us / 1000.0);

    // Fresh sampler state per reply; feed it the recent prompt for penalty-style samplers.
    // A new sampler with a new seed per reply: common_sampler_reset() re-seeds with the same seed,
    // which made "Try again" repeat the previous answer word for word.
    g_sparams.seed = static_cast<uint32_t>(now_us());
    common_sampler * fresh = common_sampler_init(g_model, g_sparams);
    if (fresh != nullptr) {
        common_sampler_free(g_sampler);
        g_sampler = fresh;
    } else {
        common_sampler_reset(g_sampler);
    }
    const size_t n_hist = std::min(tokens.size(), static_cast<size_t>(64));
    for (size_t i = tokens.size() - n_hist; i < tokens.size(); ++i) {
        common_sampler_accept(g_sampler, tokens[i], false);
    }
    return PREP_OK;
}

// Generates the next token. The previously returned token is decoded lazily here, so a piece reaches
// Kotlin as soon as it is sampled. Returns the UTF-8 bytes of the piece (or null) and writes the
// status to status[0].
extern "C" JNIEXPORT jbyteArray JNICALL
JNI_FN(nativeNextToken)(JNIEnv * env, jclass, jintArray jStatus) {
    auto set_status = [&](jint s) {
        if (jStatus != nullptr && env->GetArrayLength(jStatus) > 0) env->SetIntArrayRegion(jStatus, 0, 1, &s);
    };
    if (g_model == nullptr || g_ctx == nullptr || g_sampler == nullptr) { set_status(TOK_ERROR); return nullptr; }

    const int n_ctx = static_cast<int>(llama_n_ctx(g_ctx));

    if (g_pending != LLAMA_TOKEN_NULL) {
        if (static_cast<int>(g_kv_tokens.size()) >= n_ctx) { set_status(TOK_CONTEXT_FULL); return nullptr; }
        const llama_token tok = g_pending;
        g_pending = LLAMA_TOKEN_NULL;
        const int32_t rc = decode_one(tok);
        if (rc != 0) {
            kv_truncate(g_kv_tokens.size());
            if (rc == 2) { set_status(TOK_ABORTED); return nullptr; }
            if (rc == 1) { set_status(TOK_CONTEXT_FULL); return nullptr; }
            LOGE("llama_process failed (%d) for generated token", rc);
            set_status(TOK_ERROR);
            return nullptr;
        }
    }

    if (g_n_generated >= g_max_new_tokens) { set_status(TOK_LIMIT); return nullptr; }
    // The sampled token will need a KV slot before the following one can be sampled.
    if (static_cast<int>(g_kv_tokens.size()) >= n_ctx) { set_status(TOK_CONTEXT_FULL); return nullptr; }

    const llama_token tok = common_sampler_sample(g_sampler, g_ctx, -1);
    common_sampler_accept(g_sampler, tok, true);

    if (llama_vocab_is_eog(llama_model_get_vocab(g_model), tok)) {
        // Not decoded and not shown: the next prompt re-adds the turn end from the template.
        set_status(TOK_EOG);
        return nullptr;
    }

    g_pending = tok;
    ++g_n_generated;

    g_utf8_cache += token_to_piece(tok);
    const std::string text = take_complete_utf8(g_utf8_cache);
    if (text.empty()) { set_status(TOK_EMPTY); return nullptr; }
    set_status(TOK_PIECE);
    return to_jbytes(env, text);
}

extern "C" JNIEXPORT void JNICALL
JNI_FN(nativeClearCache)(JNIEnv *, jclass) {
    if (g_ctx) llama_memory_clear(llama_get_memory(g_ctx), false);
    g_kv_tokens.clear();
    reset_reply_state();
}

extern "C" JNIEXPORT void JNICALL
JNI_FN(nativeUnload)(JNIEnv *, jclass) {
    free_all();
    LOGI("model unloaded");
}

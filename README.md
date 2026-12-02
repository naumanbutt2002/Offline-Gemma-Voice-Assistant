<p align="center">
  <img src="assets/readme/hero.webp" alt="Offline Assistant: an AI assistant that never goes online" width="100%">
</p>

<h1 align="center">Offline Assistant: an on-device AI chat for Android</h1>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-Apache--2.0-blue.svg" alt="License: Apache-2.0"></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.2"></a>
  <a href="https://developer.android.com/compose"><img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose"></a>
  <a href="#build-from-source"><img src="https://img.shields.io/badge/platform-Android%208%2B%20%C2%B7%20arm64-3DDC84?logo=android&logoColor=white" alt="Android 8+, arm64"></a>
  <a href="#privacy-you-can-verify"><img src="https://img.shields.io/badge/INTERNET%20permission-none-success" alt="No INTERNET permission"></a>
  <a href="#how-it-works"><img src="https://img.shields.io/badge/LLM-llama.cpp%20via%20JNI-0B6E5F" alt="llama.cpp via JNI"></a>
  <a href="#engineering-highlights"><img src="https://img.shields.io/badge/tests-59-brightgreen" alt="59 unit tests"></a>
</p>

<p align="center">
  <b>Chat with Gemma 3 1B running on the phone itself.</b> Replies stream token by token from llama.cpp, built with
  the NDK and called over JNI, <b>on the phone's own CPU</b>.<br>
  No account, no cloud, no API key. The app has no internet permission, so nothing you type can leave the phone.
</p>

<p align="center">
  <a href="#demo">Demo</a> ·
  <a href="#features">Features</a> ·
  <a href="#how-it-works">How it works</a> ·
  <a href="#privacy-you-can-verify">Privacy</a> ·
  <a href="#performance">Performance</a> ·
  <a href="#architecture">Architecture</a> ·
  <a href="#build-from-source">Build</a>
</p>

> Every screenshot and the demo below are from the current Android build, running on an arm64 Android 16
> emulator with 4 GB of RAM. Measured numbers, with the device each one came from, are in
> [BENCHMARKS.md](BENCHMARKS.md).

## Demo

<table>
  <tr>
    <td width="44%" align="center">
      <img src="assets/readme/demo.gif" alt="Tapping a suggestion: the reply streams with a live tokens-per-second pill, then the reply details sheet shows the measured numbers" width="100%">
    </td>
    <td>
      <h3>Recorded in airplane mode</h3>
      <ol>
        <li><b>Ask</b>: tap a suggestion (or type anything, in English or Hindi).</li>
        <li><b>Watch it think on the phone</b>: the reply streams in with a live <i>tok/s</i> pill.</li>
        <li><b>See the numbers</b>: under the reply, time to first word, speed and peak memory;
            tap them for the full measurement.</li>
      </ol>
      <p>The airplane icon is on in the status bar the whole time. The screen recorder was running too and
      shares the CPU, so the speed in the GIF (18 tok/s) is lower than in the screenshots (about 28 tok/s).
      This prompt was still cached from an earlier run, which is why the first word took 0.2 s.</p>
    </td>
  </tr>
</table>

## Screenshots

<p align="center">
  <img src="assets/readme/chat.webp" width="24%" alt="A two-turn chat: the follow-up reuses the cached conversation">
  <img src="assets/readme/streaming.webp" width="24%" alt="A reply streaming with a live tokens-per-second pill and a stop button">
  <img src="assets/readme/details.webp" width="24%" alt="Reply details: first word after, speed, prompt and reply tokens, peak memory, setup">
  <img src="assets/readme/chat-dark.webp" width="24%" alt="A Hindi story in the dark theme">
</p>
<p align="center">
  <img src="assets/readme/welcome.webp" width="24%" alt="First run: choose a model file, or adb push it">
  <img src="assets/readme/loading.webp" width="24%" alt="Loading the model with real progress from llama.cpp">
  <img src="assets/readme/settings.webp" width="24%" alt="Settings: model, CPU threads, conversation memory, theme">
  <img src="assets/readme/privacy.webp" width="24%" alt="Privacy sheet: no internet permission, backup off, chats not stored">
</p>

## Why Offline Assistant

<table>
  <tr>
    <td width="33%" valign="top">
      <h3>📵 Provably offline</h3>
      The APK has <b>no <code>INTERNET</code> permission</b>, and Android backup and device transfer are off. It
      can't send anything, and you can check that yourself in one command.
    </td>
    <td width="33%" valign="top">
      <h3>🧠 A real LLM on the phone</h3>
      Gemma 3 1B (Q4_K_M, 806 MB) runs through llama.cpp, compiled with the NDK for arm64 and called over a small
      JNI layer. No cloud fallback, no hidden API.
    </td>
    <td width="33%" valign="top">
      <h3>📏 Honest numbers</h3>
      Every reply shows what it cost on <i>this</i> phone: time to first word, tokens per second, prompt tokens
      reused from the cache and peak memory.
    </td>
  </tr>
</table>

## Features

- **Streaming chat**: replies appear token by token, with a stop button, copy, and try again (with a fresh random
  seed, so you get a new answer).
- **Multi-turn memory**: earlier turns stay in llama.cpp's KV cache, so a follow-up only evaluates the new tokens.
  The oldest turns are dropped when the conversation outgrows the context.
- **English and Hindi**: the model answers in the language you write in. Devanagari renders with the system's
  Noto Sans Devanagari.
- **Reply details**: time to first word, decode speed, prompt tokens (and how many were reused), reply tokens,
  peak app memory, threads and context, with a *Copy stats* button for benchmark notes.
- **First-run flow**: import a `.gguf` with the system file picker (or `adb push` it), then see the import
  progress and the real load progress reported by llama.cpp. Load errors come with a clear next step, such as
  retrying with a smaller context.
- **Auto CPU threads**: uses the phone's fast cores and leaves two free for the UI (see
  [Engineering highlights](#engineering-highlights) for why that matters so much).
- **Settings**: switch, import or delete models, CPU threads, conversation memory (1K/2K/4K tokens), System /
  Light / Dark theme, optional wallpaper colours on Android 12+, open-source licences.
- **Designed, not defaulted**: its own "Ink & Teal" look (warm paper, ink, one teal accent, saffron only while
  the model is writing), bundled Inter / Space Grotesk / JetBrains Mono, edge-to-edge, 48 dp touch targets,
  TalkBack labels.

## How it works

```mermaid
flowchart LR
  UI["📱 Compose UI<br/>chat · first run · settings"] --> VM["⚙️ ChatViewModel<br/>StateFlow"]
  VM -->|load, generate, stop| ENG["🧩 LlmEngine<br/>Kotlin, one native thread"]
  ENG -->|JNI| NATIVE["🔧 llm_jni.cpp<br/>chat template · KV reuse · UTF-8"]
  NATIVE --> LLAMA["🦙 llama.cpp and ggml<br/>arm64 CPU kernels"]
  LLAMA -->|mmap| MODEL[("💾 Gemma 3 1B<br/>Q4_K_M GGUF file")]
  ENG -->|tokens and stats| VM
```

1. **Format**: the conversation goes through the model's own chat template (Gemma folds the system prompt into the
   first user turn) and is tokenized once, with exactly one BOS token.
2. **Reuse**: the new prompt is compared with the tokens already in the KV cache, and only the part that changed
   is evaluated. In a typical follow-up, 79 of 98 prompt tokens came straight from the cache.
3. **Generate**: tokens are sampled (temperature 0.7, top-k 64, top-p 0.95) and streamed to Kotlin as UTF-8 byte
   arrays. Half-finished multi-byte characters wait for the next token, so Hindi and emoji never break.
4. **Measure**: the engine times prompt evaluation, the first token and decoding; the app samples its own memory
   (PSS) while the reply is written.

## Privacy you can verify

<table>
  <tr>
    <td width="30%" align="center"><img src="assets/readme/privacy.webp" width="100%" alt="Privacy sheet"></td>
    <td valign="top">

- The app has **no `INTERNET` permission**, so Android does not let it go online at all.
- Android backup and device-to-device transfer are turned off, so chats and models are never copied to the cloud
  or to a new phone.
- Chats live in memory only and are cleared when the app closes. Nothing is written to storage except the model
  files you import.
- No analytics, no crash reporting, no account.
- The model is a file you choose. The app never downloads anything.

Check it yourself on any build:

```bash
./gradlew :app:assembleRelease
scripts/bench.sh permissions app/build/outputs/apk/release/app-release.apk
# lists the permissions and fails if android.permission.INTERNET is there
```

</td>
  </tr>
</table>

## Performance

Development emulator, **not a benchmark**: Android 16, arm64, 4 vCPUs, 4 GB RAM, on an Apple M1 Pro laptop. Real
phone numbers go into [BENCHMARKS.md](BENCHMARKS.md) with the phone named.

| Measure | Result |
|---|---|
| First word after tapping send (41-token prompt) | 0.9–1.2 s |
| First word after a follow-up (prompt mostly cached) | 0.5–0.6 s |
| Decode speed, Auto threads (2) | about 27–30 tok/s |
| App memory with the model loaded (PSS) | about 1.4–1.5 GB |
| Model load, warm / first launch | 0.9–3 s / 12 s |
| Release APK (model not included) | 9.7 MB |

## Architecture

- **`llm/`**: an Android library with a small public contract (`LlmEngine`: `load`, `generate` as a `Flow`,
  `stop`, `unload`) over the JNI layer (`llm_jni.cpp`) and llama.cpp as a git submodule. All native calls run on
  one dedicated thread; llama.cpp state is process-wide, so there is exactly one engine per process.
- **`app/`**: Jetpack Compose and Material 3 with Navigation Compose. One `ChatViewModel` owns model discovery,
  import, loading, generation and settings; the screens (`ui/chat`, `ui/firstrun`, `ui/settings`) are stateless
  over its `StateFlow`.
- **No network code anywhere**, and no INTERNET permission in the manifest.

## Engineering highlights

| | |
|---|---|
| 🧵 **Threads that don't fight the UI** | llama.cpp's threads wait for each other after every layer, so one preempted thread stalls them all. On a 4-vCPU emulator, 4 threads ran at **1.8 tok/s** and 2 threads at **23.6 tok/s**. "Auto" uses the fast cores only (budget chips like the Helio G85 have two) and leaves two cores free. |
| ♻️ **KV-cache prompt reuse** | Each turn re-formats the whole chat but evaluates only the tokens that changed, with a token-exact mirror of the cache. Gemma 3's sliding-window cache is kept full-size so reuse is always valid. |
| 🧠 **Memory on a budget** | A 128-token micro-batch cuts llama.cpp's compute buffer from 527 MiB to 132 MiB (Gemma 3's vocabulary has 262k entries); the model is memory-mapped, not copied. |
| 🔤 **UTF-8 safe streaming** | Text crosses JNI as bytes, not Java's modified UTF-8, and incomplete characters wait for the next token. |
| 📶 **Real load progress** | llama.cpp's progress callback is bridged through JNI to the loading screen; R8 keep rules protect the callback in release builds. |
| 🎲 **"Try again" that tries again** | Each reply gets a fresh sampler seed; resetting the old sampler re-seeded it identically and repeated the last answer. |
| 🧪 **Tested** | 59 JVM unit tests: thread selection, stats maths, model names, licence list, first-run logic, reply formatting, Markdown rendering. |

## Tech stack

| Layer | Choice |
|---|---|
| Language | Kotlin 2.2, C++17 |
| UI | Jetpack Compose, Material 3, Navigation Compose, core-splashscreen |
| On-device LLM | [llama.cpp](https://github.com/ggml-org/llama.cpp) (git submodule), NDK 28, CMake, OpenMP |
| Model | Gemma 3 1B IT, GGUF Q4_K_M (not bundled) |
| Fonts | Inter, Space Grotesk, JetBrains Mono (SIL OFL, bundled) |
| Build | Gradle 9.3, AGP 8.13, minSdk 26, arm64-v8a |

## Build from source

```bash
git clone --recurse-submodules https://github.com/naumanbutt2002/Offline-Gemma-Voice-Assistant.git
cd Offline-Gemma-Voice-Assistant
./gradlew :app:assembleDebug        # the first build compiles llama.cpp (several minutes)
./gradlew :app:testDebugUnitTest :llm:testDebugUnitTest
```

Needs Android SDK 36, NDK 28.2.13676358 and CMake 3.22.1 (install them from the SDK Manager). The Gradle wrapper
runs on the JDK bundled with Android Studio.

The model is not in the APK. Download `gemma-3-1b-it-Q4_K_M.gguf` (for example from
[ggml-org/gemma-3-1b-it-GGUF](https://huggingface.co/ggml-org/gemma-3-1b-it-GGUF)), then import it in the app, or
push it during development:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
scripts/bench.sh push gemma-3-1b-it-Q4_K_M.gguf
```

Use a real arm64 phone or an arm64 emulator with **at least 4 GB of RAM**: with 2 GB the system swaps and replies
crawl.

## About the author

Built by **Muhammad Nauman**, a Flutter and native mobile developer (Kotlin, Swift) who builds privacy-first apps
and on-device AI features. [GitHub](https://github.com/naumanbutt2002)

## License

[Apache License 2.0](LICENSE) © 2026 Muhammad Nauman. See [NOTICE](NOTICE) for third-party terms. Model weights are
not part of this repository and keep their own licence
([Gemma Terms of Use](https://ai.google.dev/gemma/terms)).

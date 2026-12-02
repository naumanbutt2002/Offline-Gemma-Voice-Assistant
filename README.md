# Offline Gemma Voice Assistant (Android)

An Android assistant that runs **entirely on the phone**. Replies come from Gemma 3 1B running locally
through [llama.cpp](https://github.com/ggml-org/llama.cpp), built with the NDK and called over JNI.
There is no cloud, no account, and no `INTERNET` permission in the app manifest.

## What it does

- Text chat with Gemma 3 1B running on the phone's CPU, with replies streamed token by token and a stop button
- Multi-turn conversations: the earlier turns stay in llama.cpp's KV cache, so a follow-up question only
  evaluates the new tokens
- English and Hindi text (the model answers in the language you write in)
- A stats line under every reply: time to first token, tokens per second, prompt tokens (and how many were
  cached), and the app's peak RAM
- CPU threads chosen from the phone's core layout (the fast cores only, leaving two cores for the UI)
- Model import from the system file picker, or `adb push` for development
- Android backup turned off, so chats are never copied off the device

Measured numbers, with the device each one came from, are in [BENCHMARKS.md](BENCHMARKS.md).

## Stack

- Kotlin, Jetpack Compose, minSdk 26, arm64-v8a only
- llama.cpp as a git submodule in `third_party/llama.cpp`, compiled with the NDK for arm64 CPUs
- Gemma 3 1B IT, GGUF Q4_K_M (about 0.8 GB, not bundled in the APK)

## Build

```bash
git clone --recurse-submodules https://github.com/naumanbutt2002/Offline-Gemma-Voice-Assistant.git
cd Offline-Gemma-Voice-Assistant
./gradlew :app:assembleDebug
```

Needs Android SDK 36, NDK 28.2.13676358 and CMake 3.22.1 (install them from the SDK Manager).
The Gradle wrapper (9.3.1) runs on the JDK bundled with Android Studio.

The model is not in the APK. Download `gemma-3-1b-it-Q4_K_M.gguf` (for example from
[ggml-org/gemma-3-1b-it-GGUF](https://huggingface.co/ggml-org/gemma-3-1b-it-GGUF)), then either import it
in the app (Settings → Import .gguf model) or push it during development:

```bash
scripts/bench.sh push gemma-3-1b-it-Q4_K_M.gguf
```

## License

Apache 2.0. Model weights are not part of this repository and keep their own licenses
(Gemma: [Gemma Terms of Use](https://ai.google.dev/gemma/terms)).

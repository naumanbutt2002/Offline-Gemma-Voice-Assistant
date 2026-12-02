# Offline Gemma Voice Assistant (Android)

An Android assistant that runs **entirely on the phone**. Replies come from Gemma 3 1B running locally
through [llama.cpp](https://github.com/ggml-org/llama.cpp), built with the NDK and called over JNI.
There is no cloud, no account, and no `INTERNET` permission in the app manifest.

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

## License

Apache 2.0. Model weights are not part of this repository and keep their own licenses
(Gemma: [Gemma Terms of Use](https://ai.google.dev/gemma/terms)).

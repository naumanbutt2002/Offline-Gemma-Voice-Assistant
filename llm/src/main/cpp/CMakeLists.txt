cmake_minimum_required(VERSION 3.22.1)

project(offline_llm VERSION 1.0.0 LANGUAGES C CXX)

set(CMAKE_C_STANDARD 11)
set(CMAKE_C_STANDARD_REQUIRED ON)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# --------------------------------------------------------------------------
# llama.cpp (ggml + llama + llama-common), built from the vendored sources.
# The LLAMA_*/GGML_* options come from llm/build.gradle.kts.
# --------------------------------------------------------------------------

if (DEFINED ANDROID_ABI AND NOT ANDROID_ABI STREQUAL "arm64-v8a")
    message(FATAL_ERROR "offline_llm only supports arm64-v8a, got ${ANDROID_ABI}")
endif()

# OpenMP thread pool for the CPU backend. The NDK's libomp.so is packaged as a shared library that
# libggml-base.so and every libggml-cpu-*.so variant depend on, so it must stay in the APK.
set(GGML_OPENMP ON)

# KleidiAI kernels make Q4_0 matmuls faster on arm64, but enabling them makes CMake download the
# KleidiAI sources from GitHub at configure time. The project builds fully offline, so it is opt-in:
# pass -DOFFLINE_LLM_KLEIDIAI=ON to enable it.
option(OFFLINE_LLM_KLEIDIAI "Build ggml-cpu with ARM KleidiAI kernels (downloads KleidiAI at configure time)" OFF)
set(GGML_CPU_KLEIDIAI ${OFFLINE_LLM_KLEIDIAI})

get_filename_component(LLAMA_SRC "${CMAKE_CURRENT_LIST_DIR}/../../../../third_party/llama.cpp" ABSOLUTE)
if (NOT EXISTS "${LLAMA_SRC}/CMakeLists.txt")
    message(FATAL_ERROR "llama.cpp not found at ${LLAMA_SRC}")
endif()

add_subdirectory(${LLAMA_SRC} build-llama)

# --------------------------------------------------------------------------
# JNI library
# --------------------------------------------------------------------------

add_library(offline_llm SHARED llm_jni.cpp)

target_compile_options(offline_llm PRIVATE -Wall -Wextra -Wno-unused-parameter)

target_link_libraries(offline_llm
        llama
        llama-common
        android
        log)

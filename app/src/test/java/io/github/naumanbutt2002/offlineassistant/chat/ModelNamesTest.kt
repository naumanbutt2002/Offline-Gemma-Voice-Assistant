package io.github.naumanbutt2002.offlineassistant.chat

import org.junit.Assert.assertEquals
import org.junit.Test

class ModelNamesTest {
    @Test
    fun gemmaFileNames() {
        assertEquals("Gemma 3 1B", ModelNames.displayName("gemma-3-1b-it-Q4_K_M.gguf"))
        assertEquals("Gemma 3 1B", ModelNames.displayName("gemma-3-1b-it-qat-q4_0.gguf"))
        assertEquals("Gemma 3 270M", ModelNames.displayName("gemma-3-270m-it-Q8_0.gguf"))
    }

    @Test
    fun otherNames() {
        assertEquals("Qwen2.5 0.5B", ModelNames.displayName("Qwen2.5-0.5B-Instruct-Q4_K_M.gguf"))
        assertEquals("Model", ModelNames.displayName("model.gguf"))
        assertEquals("Q4_K_M.gguf", ModelNames.displayName("Q4_K_M.gguf"))
    }
}

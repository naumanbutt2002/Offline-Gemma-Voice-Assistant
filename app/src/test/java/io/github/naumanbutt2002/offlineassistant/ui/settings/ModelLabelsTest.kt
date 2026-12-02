package io.github.naumanbutt2002.offlineassistant.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ModelLabelsTest {
    @Test
    fun quantizationFromFileName() {
        assertEquals("Q4_K_M", ModelLabels.quantization("gemma-3-1b-it-Q4_K_M.gguf"))
        assertEquals("Q4_0", ModelLabels.quantization("gemma-3-1b-it-qat-q4_0.gguf"))
        assertEquals("Q8_0", ModelLabels.quantization("gemma-3-270m-it-Q8_0.gguf"))
        assertEquals("Q4_K_M", ModelLabels.quantization("Qwen2.5-0.5B-Instruct-Q4_K_M.gguf"))
        assertEquals("IQ4_XS", ModelLabels.quantization("Llama-3.2-1B-Instruct-IQ4_XS.gguf"))
        assertEquals("F16", ModelLabels.quantization("phi-2.f16.gguf"))
        assertEquals("BF16", ModelLabels.quantization("model-BF16.gguf"))
        assertEquals("Q4_K_M", ModelLabels.quantization("gemma_3_1b_it_q4_k_m.gguf"))
    }

    @Test
    fun noQuantizationInName() {
        assertNull(ModelLabels.quantization("model.gguf"))
        assertNull(ModelLabels.quantization("qwen2-chat.gguf"))
        assertNull(ModelLabels.quantization("gemma-3-1b-it.gguf", description = "gemma3 1B"))
    }

    @Test
    fun quantizationFromDescription() {
        assertEquals("Q4_K_M", ModelLabels.quantization("model.gguf", "gemma3 1B Q4_K - Medium"))
        assertEquals("Q3_K_S", ModelLabels.quantization("model.gguf", "llama 1B Q3_K - Small"))
        assertEquals("Q8_0", ModelLabels.quantization("model.gguf", "gemma3 1B Q8_0"))
        assertEquals("IQ4_NL", ModelLabels.quantization("model.gguf", "qwen2 0.5B IQ4_NL - 4.5 bpw"))
        assertEquals("F16", ModelLabels.quantization("model.gguf", "gemma3 270M F16"))
    }

    @Test
    fun fileNameWinsOverDescription() {
        assertEquals("Q4_0", ModelLabels.quantization("gemma-3-1b-it-qat-q4_0.gguf", "gemma3 1B Q4_K - Medium"))
    }

    @Test
    fun contextLabels() {
        assertEquals("1K", ModelLabels.contextLabel(1024))
        assertEquals("2K", ModelLabels.contextLabel(2048))
        assertEquals("4K", ModelLabels.contextLabel(4096))
        assertEquals("512", ModelLabels.contextLabel(512))
        assertEquals("1536", ModelLabels.contextLabel(1536))
    }

    @Test
    fun joinPartsSkipsBlanks() {
        assertEquals("Q4_K_M · 806 MB · 1.00 B params", ModelLabels.joinParts("Q4_K_M", "806 MB", "1.00 B params"))
        assertEquals("806 MB", ModelLabels.joinParts(null, "806 MB", ""))
    }
}

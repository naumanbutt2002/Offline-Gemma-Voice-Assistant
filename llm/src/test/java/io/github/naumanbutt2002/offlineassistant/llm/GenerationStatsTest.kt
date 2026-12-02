package io.github.naumanbutt2002.offlineassistant.llm

import org.junit.Assert.assertEquals
import org.junit.Test

class GenerationStatsTest {

    private fun stats(
        promptTokens: Int = 100,
        reusedTokens: Int = 0,
        promptMs: Long = 1000,
        generatedTokens: Int = 50,
        decodeMs: Long = 5000,
    ) = GenerationStats(promptTokens, reusedTokens, promptMs, timeToFirstTokenMs = 0, generatedTokens, decodeMs)

    @Test
    fun tokensPerSecond() {
        assertEquals(10.0, stats(generatedTokens = 50, decodeMs = 5000).tokensPerSecond, 1e-9)
    }

    @Test
    fun tokensPerSecondIsZeroWithoutTimeOrTokens() {
        assertEquals(0.0, stats(decodeMs = 0).tokensPerSecond, 0.0)
        assertEquals(0.0, stats(generatedTokens = 0).tokensPerSecond, 0.0)
    }

    @Test
    fun promptSpeedCountsOnlyEvaluatedTokens() {
        // 120 prompt tokens, 100 reused from the KV cache: 20 evaluated in 200 ms.
        assertEquals(100.0, stats(promptTokens = 120, reusedTokens = 100, promptMs = 200).promptTokensPerSecond, 1e-9)
    }

    @Test
    fun promptSpeedIsZeroWhenNothingEvaluated() {
        assertEquals(0.0, stats(promptTokens = 100, reusedTokens = 100, promptMs = 10).promptTokensPerSecond, 0.0)
        assertEquals(0.0, stats(promptMs = 0).promptTokensPerSecond, 0.0)
    }
}

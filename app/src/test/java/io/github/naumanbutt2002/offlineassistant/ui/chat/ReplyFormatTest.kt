package io.github.naumanbutt2002.offlineassistant.ui.chat

import io.github.naumanbutt2002.offlineassistant.llm.GenerationStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReplyFormatTest {

    private val gb = 1_000_000_000L

    /** The mockup's sample reply: 0.60 s, 19 tokens at 24.7 tok/s, prompt 98 with 79 reused. */
    private fun stats(
        promptTokens: Int = 98,
        reusedTokens: Int = 79,
        generatedTokens: Int = 19,
        decodeMs: Long = 769,
    ) = GenerationStats(
        promptTokens = promptTokens,
        reusedTokens = reusedTokens,
        promptMs = 120,
        timeToFirstTokenMs = 600,
        generatedTokens = generatedTokens,
        decodeMs = decodeMs,
    )

    @Test
    fun `no live speed before the first token`() {
        assertNull(ReplyFormat.liveTokensPerSecond(liveTokens = 0, firstTokenAtMs = null, nowMs = 10_000))
    }

    @Test
    fun `no live speed with a single token`() {
        assertNull(ReplyFormat.liveTokensPerSecond(liveTokens = 1, firstTokenAtMs = 1_000, nowMs = 3_000))
    }

    @Test
    fun `no live speed in the first moments after the first token`() {
        assertNull(ReplyFormat.liveTokensPerSecond(liveTokens = 3, firstTokenAtMs = 1_000, nowMs = 1_100))
    }

    @Test
    fun `live speed counts the tokens after the first over the time since it`() {
        // 25 tokens: the first starts the clock, 24 more in 1 s.
        assertEquals(24.0, ReplyFormat.liveTokensPerSecond(liveTokens = 25, firstTokenAtMs = 5_000, nowMs = 6_000)!!, 1e-9)
    }

    @Test
    fun `live speed drops while the model stalls`() {
        val before = ReplyFormat.liveTokensPerSecond(liveTokens = 11, firstTokenAtMs = 0, nowMs = 1_000)!!
        val stalled = ReplyFormat.liveTokensPerSecond(liveTokens = 11, firstTokenAtMs = 0, nowMs = 2_000)!!
        assertEquals(10.0, before, 1e-9)
        assertEquals(5.0, stalled, 1e-9)
    }

    @Test
    fun `tokens per second has one decimal and a dot`() {
        assertEquals("24.7", ReplyFormat.tokensPerSecond(24.71))
        assertEquals("0.0", ReplyFormat.tokensPerSecond(0.0))
    }

    @Test
    fun `memory figures`() {
        assertEquals("1.42", ReplyFormat.gigabytes((1.42 * gb).toLong()))
        assertEquals("4.1 GB", ReplyFormat.deviceMemory(4_123_000_000L))
    }

    @Test
    fun `stats line matches the mockup`() {
        assertEquals("0.60 s · 24.7 tok/s · 1.42 GB", ReplyFormat.statsLine(stats(), peakRamBytes = (1.42 * gb).toLong()))
    }

    @Test
    fun `stats line adds the note and skips unmeasured memory`() {
        assertEquals("0.60 s · 24.7 tok/s · stopped", ReplyFormat.statsLine(stats(), peakRamBytes = null, note = "stopped"))
        assertEquals("0.60 s · 24.7 tok/s", ReplyFormat.statsLine(stats(), peakRamBytes = 0, note = " "))
    }

    @Test
    fun `copy numbers has every figure from the details sheet`() {
        val text = ReplyFormat.copyNumbers(
            modelName = "Gemma 3 1B",
            modelFileName = "gemma-3-1b-it-Q4_K_M.gguf",
            stats = stats(),
            peakRamBytes = (1.42 * gb).toLong(),
            deviceRamBytes = 4_100_000_000L,
            stoppedByUser = false,
            hitTokenLimit = false,
            threads = 2,
            contextSize = 2048,
        )
        assertEquals(
            """
            Gemma 3 1B (gemma-3-1b-it-Q4_K_M.gguf)
            First word after: 0.60 s
            Speed: 24.7 tok/s
            Prompt: 98 tokens (79 reused)
            Reply: 19 tokens (finished on its own)
            Peak app memory: 1.42 GB of 4.1 GB
            Setup: 2 threads, 2048 context
            """.trimIndent(),
            text,
        )
    }

    @Test
    fun `copy numbers for a stopped reply with missing measurements`() {
        val text = ReplyFormat.copyNumbers(
            modelName = "Gemma 3 1B",
            modelFileName = null,
            stats = stats(reusedTokens = 0, generatedTokens = 1),
            peakRamBytes = null,
            deviceRamBytes = 4_100_000_000L,
            stoppedByUser = true,
            hitTokenLimit = false,
            threads = 1,
            contextSize = 1024,
        )
        assertEquals(
            """
            Gemma 3 1B
            First word after: 0.60 s
            Speed: 1.3 tok/s
            Prompt: 98 tokens
            Reply: 1 token (stopped by you)
            Setup: 1 thread, 1024 context
            """.trimIndent(),
            text,
        )
    }

    @Test
    fun `copy numbers names the token limit and omits unknown setup and device memory`() {
        val text = ReplyFormat.copyNumbers(
            modelName = "Gemma 3 1B",
            modelFileName = "",
            stats = stats(),
            peakRamBytes = (1.42 * gb).toLong(),
            deviceRamBytes = null,
            stoppedByUser = false,
            hitTokenLimit = true,
            threads = null,
            contextSize = null,
        )
        assertEquals(
            """
            Gemma 3 1B
            First word after: 0.60 s
            Speed: 24.7 tok/s
            Prompt: 98 tokens (79 reused)
            Reply: 19 tokens (hit the token limit)
            Peak app memory: 1.42 GB
            """.trimIndent(),
            text,
        )
    }
}

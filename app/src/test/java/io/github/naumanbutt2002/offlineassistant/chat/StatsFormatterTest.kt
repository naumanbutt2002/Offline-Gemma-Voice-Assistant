package io.github.naumanbutt2002.offlineassistant.chat

import io.github.naumanbutt2002.offlineassistant.llm.GenerationStats
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsFormatterTest {

    private val gb = 1_000_000_000L
    private val mb = 1_000_000L

    private fun stats(
        promptTokens: Int = 46,
        reusedTokens: Int = 30,
        timeToFirstTokenMs: Long = 1240,
        generatedTokens: Int = 112,
        decodeMs: Long = 13_494,
    ) = GenerationStats(
        promptTokens = promptTokens,
        reusedTokens = reusedTokens,
        promptMs = 410,
        timeToFirstTokenMs = timeToFirstTokenMs,
        generatedTokens = generatedTokens,
        decodeMs = decodeMs,
    )

    @Test
    fun `reply line has all measured values`() {
        assertEquals(
            "TTFT 1.24 s · 8.3 tok/s · 112 tok · prompt 46 tok (30 cached) · RAM 1.02 GB",
            StatsFormatter.reply(stats(), peakRamBytes = (1.02 * gb).toLong()),
        )
    }

    @Test
    fun `reply line omits cache note when nothing was reused`() {
        assertEquals(
            "TTFT 1.24 s · 8.3 tok/s · 112 tok · prompt 46 tok · RAM 0.85 GB",
            StatsFormatter.reply(stats(reusedTokens = 0), peakRamBytes = (0.85 * gb).toLong()),
        )
    }

    @Test
    fun `reply line marks stopped and token limit, and skips unknown RAM`() {
        assertEquals(
            "TTFT 0.90 s · 10.0 tok/s · 20 tok · prompt 46 tok (30 cached) · stopped",
            StatsFormatter.reply(
                stats(timeToFirstTokenMs = 900, generatedTokens = 20, decodeMs = 2000),
                peakRamBytes = null,
                stoppedByUser = true,
            ),
        )
        assertEquals(
            "TTFT 1.24 s · 8.3 tok/s · 112 tok · prompt 46 tok (30 cached) · token limit",
            StatsFormatter.reply(stats(), peakRamBytes = 0, hitTokenLimit = true),
        )
    }

    @Test
    fun `zero generated tokens gives zero speed`() {
        assertEquals(
            "TTFT 0.00 s · 0.0 tok/s · 0 tok · prompt 46 tok (30 cached) · stopped",
            StatsFormatter.reply(
                stats(timeToFirstTokenMs = 0, generatedTokens = 0, decodeMs = 0),
                peakRamBytes = null,
                stoppedByUser = true,
            ),
        )
    }

    @Test
    fun `load summary`() {
        assertEquals(
            "Loaded in 2.14 s · RAM 0.86 GB · device 3.7 GB",
            StatsFormatter.loadSummary(2140, (0.86 * gb).toLong(), (3.7 * gb).toLong()),
        )
        assertEquals("Loaded in 0.50 s", StatsFormatter.loadSummary(500, null, null))
    }

    @Test
    fun `import progress with and without a known total`() {
        assertEquals("312 MB of 806 MB · 38%", StatsFormatter.importProgress(312 * mb, 806 * mb))
        assertEquals("806 MB of 806 MB · 100%", StatsFormatter.importProgress(806 * mb, 806 * mb))
        assertEquals("40 MB", StatsFormatter.importProgress(40 * mb, -1))
    }

    @Test
    fun `file sizes switch to GB at one gigabyte`() {
        assertEquals("0 MB", StatsFormatter.fileSize(0))
        assertEquals("806 MB", StatsFormatter.fileSize(806 * mb))
        assertEquals("1.50 GB", StatsFormatter.fileSize(gb + gb / 2))
    }

    @Test
    fun `parameter counts`() {
        assertEquals("1.00 B", StatsFormatter.parameterCount(999_885_952 + 114_048))
        assertEquals("1.00 B", StatsFormatter.parameterCount(999_885_952)) // Gemma 3 1B
        assertEquals("270 M", StatsFormatter.parameterCount(270_000_000))
        assertEquals("12 K", StatsFormatter.parameterCount(12_000))
        assertEquals("999", StatsFormatter.parameterCount(999))
    }

    @Test
    fun `seconds and memory`() {
        assertEquals("1.24 s", StatsFormatter.seconds(1240))
        assertEquals("12.35 s", StatsFormatter.seconds(12_346))
        assertEquals("1.00 GB", StatsFormatter.memory(gb))
    }
}

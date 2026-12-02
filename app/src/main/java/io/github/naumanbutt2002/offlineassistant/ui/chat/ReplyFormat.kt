package io.github.naumanbutt2002.offlineassistant.ui.chat

import io.github.naumanbutt2002.offlineassistant.chat.StatsFormatter
import io.github.naumanbutt2002.offlineassistant.llm.GenerationStats
import java.util.Locale

/** Pure formatting for the chat screen's numbers. Units match [StatsFormatter] (decimal GB). */
object ReplyFormat {

    private const val SEPARATOR = " · "
    private const val GB = 1_000_000_000.0

    /** No live speed until this many text pieces have arrived: one piece says nothing about a rate. */
    const val MIN_LIVE_TOKENS = 2

    /** Nor before this much time has passed since the first piece, so two quick pieces don't read as 500 tok/s. */
    const val MIN_LIVE_WINDOW_MS = 250L

    /**
     * Live writing speed while a reply streams. The first piece starts the clock, so the rate is the
     * pieces after it over the time since it arrived. Null while there is not enough to measure.
     */
    fun liveTokensPerSecond(liveTokens: Int, firstTokenAtMs: Long?, nowMs: Long): Double? {
        if (firstTokenAtMs == null || liveTokens < MIN_LIVE_TOKENS) return null
        val elapsedMs = nowMs - firstTokenAtMs
        if (elapsedMs < MIN_LIVE_WINDOW_MS) return null
        return (liveTokens - 1) * 1000.0 / elapsedMs
    }

    /** `24.7` */
    fun tokensPerSecond(value: Double): String = format("%.1f", value)

    /** `1.42`: memory in GB without the unit, as [StatsFormatter.memory] rounds it. */
    fun gigabytes(bytes: Long): String = format("%.2f", bytes / GB)

    /** `4.1 GB`: a phone's total RAM, the way spec sheets round it. */
    fun deviceMemory(bytes: Long): String = "${format("%.1f", bytes / GB)} GB"

    /**
     * The quiet line under a finished reply: `0.60 s · 24.7 tok/s · 1.42 GB`, plus [note]
     * ("stopped", "token limit") when there is one.
     */
    fun statsLine(stats: GenerationStats, peakRamBytes: Long?, note: String? = null): String = buildList {
        add(StatsFormatter.seconds(stats.timeToFirstTokenMs))
        add("${tokensPerSecond(stats.tokensPerSecond)} tok/s")
        if (peakRamBytes != null && peakRamBytes > 0) add(StatsFormatter.memory(peakRamBytes))
        if (!note.isNullOrBlank()) add(note)
    }.joinToString(SEPARATOR)

    /**
     * Plain-text summary for "Copy numbers": everything on the reply details sheet plus the model, so
     * it can be pasted into a benchmark note or bug report as is.
     */
    fun copyNumbers(
        modelName: String,
        modelFileName: String?,
        stats: GenerationStats,
        peakRamBytes: Long?,
        deviceRamBytes: Long?,
        stoppedByUser: Boolean,
        hitTokenLimit: Boolean,
        threads: Int?,
        contextSize: Int?,
    ): String = buildList {
        add(if (modelFileName.isNullOrBlank()) modelName else "$modelName ($modelFileName)")
        add("First word after: ${StatsFormatter.seconds(stats.timeToFirstTokenMs)}")
        add("Speed: ${tokensPerSecond(stats.tokensPerSecond)} tok/s")
        add(
            if (stats.reusedTokens > 0) "Prompt: ${tokens(stats.promptTokens)} (${stats.reusedTokens} reused)"
            else "Prompt: ${tokens(stats.promptTokens)}",
        )
        val ending = when {
            stoppedByUser -> "stopped by you"
            hitTokenLimit -> "hit the token limit"
            else -> "finished on its own"
        }
        add("Reply: ${tokens(stats.generatedTokens)} ($ending)")
        if (peakRamBytes != null && peakRamBytes > 0) {
            val device = if (deviceRamBytes != null && deviceRamBytes > 0) " of ${deviceMemory(deviceRamBytes)}" else ""
            add("Peak app memory: ${StatsFormatter.memory(peakRamBytes)}$device")
        }
        if (threads != null && contextSize != null) {
            add("Setup: ${if (threads == 1) "1 thread" else "$threads threads"}, $contextSize context")
        }
    }.joinToString("\n")

    private fun tokens(count: Int) = if (count == 1) "1 token" else "$count tokens"

    private fun format(pattern: String, value: Double) = String.format(Locale.US, pattern, value)
}

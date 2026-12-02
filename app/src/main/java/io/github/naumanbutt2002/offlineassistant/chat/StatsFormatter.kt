package io.github.naumanbutt2002.offlineassistant.chat

import io.github.naumanbutt2002.offlineassistant.llm.GenerationStats
import java.util.Locale

/**
 * Formats measured numbers for display. Sizes use decimal units (1 GB = 10⁹ bytes), the same as
 * phone spec sheets and `scripts/bench.sh`.
 */
object StatsFormatter {

    private const val SEPARATOR = " · "
    private const val MB = 1_000_000.0
    private const val GB = 1_000_000_000.0

    /** `TTFT 1.24 s · 8.3 tok/s · 112 tok · prompt 46 tok (30 cached) · RAM 1.02 GB · stopped` */
    fun reply(
        stats: GenerationStats,
        peakRamBytes: Long?,
        stoppedByUser: Boolean = false,
        hitTokenLimit: Boolean = false,
    ): String = buildList {
        add("TTFT ${seconds(stats.timeToFirstTokenMs)}")
        add("${format("%.1f", stats.tokensPerSecond)} tok/s")
        add("${stats.generatedTokens} tok")
        add(
            if (stats.reusedTokens > 0) "prompt ${stats.promptTokens} tok (${stats.reusedTokens} cached)"
            else "prompt ${stats.promptTokens} tok",
        )
        if (peakRamBytes != null && peakRamBytes > 0) add("RAM ${memory(peakRamBytes)}")
        if (stoppedByUser) add("stopped")
        if (hitTokenLimit) add("token limit")
    }.joinToString(SEPARATOR)

    /** `Loaded in 2.14 s · RAM 0.86 GB · device 3.7 GB` */
    fun loadSummary(loadMs: Long, ramBytes: Long?, deviceRamBytes: Long?): String = buildList {
        add("Loaded in ${seconds(loadMs)}")
        if (ramBytes != null && ramBytes > 0) add("RAM ${memory(ramBytes)}")
        if (deviceRamBytes != null && deviceRamBytes > 0) add("device ${format("%.1f", deviceRamBytes / GB)} GB")
    }.joinToString(SEPARATOR)

    /** `312 MB of 806 MB · 38%`, or just the copied amount when the total is unknown. */
    fun importProgress(copiedBytes: Long, totalBytes: Long): String {
        if (totalBytes <= 0) return fileSize(copiedBytes)
        val percent = (copiedBytes * 100 / totalBytes).coerceIn(0, 100)
        return "${fileSize(copiedBytes)} of ${fileSize(totalBytes)}$SEPARATOR$percent%"
    }

    fun seconds(ms: Long): String = "${format("%.2f", ms / 1000.0)} s"

    /** Memory with two decimals in GB, e.g. `1.02 GB`. */
    fun memory(bytes: Long): String = "${format("%.2f", bytes / GB)} GB"

    /** File sizes: whole MB below 1 GB (`806 MB`), otherwise GB with two decimals (`1.23 GB`). */
    fun fileSize(bytes: Long): String =
        if (bytes < GB) "${format("%.0f", bytes / MB)} MB" else "${format("%.2f", bytes / GB)} GB"

    /** `1.00 B`, `270 M`, `999 K`. */
    fun parameterCount(count: Long): String = when {
        count >= 999_500_000 -> "${format("%.2f", count / 1e9)} B"
        count >= 1_000_000 -> "${format("%.0f", count / 1e6)} M"
        count >= 1_000 -> "${format("%.0f", count / 1e3)} K"
        else -> count.toString()
    }

    private fun format(pattern: String, value: Double) = String.format(Locale.US, pattern, value)
}

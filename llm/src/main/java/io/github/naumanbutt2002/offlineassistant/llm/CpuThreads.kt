package io.github.naumanbutt2002.offlineassistant.llm

import java.io.File

/**
 * Picks the llama.cpp thread count for this phone.
 *
 * llama.cpp's threads wait for each other after every layer, so one slow or preempted thread stalls them all.
 * Measured on a 4-vCPU emulator: 4 threads ran at 1.8 tok/s, 2 threads at 23.6 tok/s, because the UI thread
 * kept taking a core. So: use only the fast cores (budget chips like Helio G85 / Unisoc T7250 have 2 fast
 * Cortex-A75 and 6 slow A55), always leave 2 cores for the UI and the system, and never use more than 4.
 */
object CpuThreads {
    private const val MAX_THREADS = 4
    private const val CORES_LEFT_FREE = 2
    private val CPU_DIR = Regex("cpu[0-9]+")

    /** Recommended thread count for this device. */
    fun recommended(): Int {
        // Every core the kernel knows, not just the online ones: phones park cores, and the online
        // ones are not always the lowest-numbered.
        val cpuDirs = File("/sys/devices/system/cpu").listFiles { f -> CPU_DIR.matches(f.name) }.orEmpty()
        val freqs = cpuDirs.mapNotNull { dir ->
            runCatching { File(dir, "cpufreq/cpuinfo_max_freq").readText().trim().toLong() }.getOrNull()
        }
        return recommend(freqs, maxOf(cpuDirs.size, Runtime.getRuntime().availableProcessors()))
    }

    /**
     * @param maxFreqsKhz max frequency of each core (empty or partial when unreadable)
     * @param cpuCount number of cores
     */
    fun recommend(maxFreqsKhz: List<Long>, cpuCount: Int): Int {
        val cores = cpuCount.coerceAtLeast(1)
        val known = maxFreqsKhz.filter { it > 0 }
        val fastCores = if (known.size == cores && known.distinct().size > 1) {
            // Everything above the slowest cluster counts as fast (prime + big cores on 3-cluster chips).
            known.count { it > known.min() }
        } else {
            cores
        }
        return minOf(fastCores, cores - CORES_LEFT_FREE, MAX_THREADS).coerceAtLeast(1)
    }
}

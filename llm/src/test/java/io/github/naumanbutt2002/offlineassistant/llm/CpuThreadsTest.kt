package io.github.naumanbutt2002.offlineassistant.llm

import org.junit.Assert.assertEquals
import org.junit.Test

class CpuThreadsTest {
    @Test
    fun helioG85UsesItsTwoFastCores() {
        // 2x Cortex-A75 @ 2.0 GHz + 6x Cortex-A55 @ 1.8 GHz
        val freqs = List(6) { 1_800_000L } + List(2) { 2_000_000L }
        assertEquals(2, CpuThreads.recommend(freqs, 8))
    }

    @Test
    fun threeClusterFlagshipIsCappedAtFour() {
        // 3x little + 4x big + 1x prime
        val freqs = List(3) { 2_000_000L } + List(4) { 2_800_000L } + listOf(3_200_000L)
        assertEquals(4, CpuThreads.recommend(freqs, 8))
    }

    @Test
    fun equalCoresLeaveTwoFree() {
        assertEquals(2, CpuThreads.recommend(List(4) { 2_000_000L }, 4))
        assertEquals(4, CpuThreads.recommend(List(8) { 2_000_000L }, 8))
    }

    @Test
    fun unreadableFrequenciesFallBackToCoreCount() {
        assertEquals(2, CpuThreads.recommend(emptyList(), 4))
        assertEquals(4, CpuThreads.recommend(listOf(1_800_000L), 8))
    }

    @Test
    fun neverBelowOne() {
        assertEquals(1, CpuThreads.recommend(emptyList(), 2))
        assertEquals(1, CpuThreads.recommend(emptyList(), 1))
    }
}

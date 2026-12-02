package io.github.naumanbutt2002.offlineassistant.ui.firstrun

import io.github.naumanbutt2002.offlineassistant.chat.ChatUiState
import io.github.naumanbutt2002.offlineassistant.chat.EngineSettings
import io.github.naumanbutt2002.offlineassistant.chat.ImportProgress
import io.github.naumanbutt2002.offlineassistant.chat.ModelFile
import io.github.naumanbutt2002.offlineassistant.chat.ModelState
import io.github.naumanbutt2002.offlineassistant.llm.LlmConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FirstRunLogicTest {

    private val model = ModelFile("/models/gemma.gguf", "gemma.gguf", 806_000_000, 0, imported = true)
    private val loading = ModelState.Loading(model, startedAtMs = 1_000, progress = 0.4f)

    @Test
    fun `a running import wins over every model state`() {
        val import = ImportProgress("gemma.gguf", 10, 100)
        assertEquals(FirstRunPage.Importing(import), firstRunPage(ChatUiState(modelState = ModelState.NoModel, import = import)))
        assertEquals(FirstRunPage.Importing(import), firstRunPage(ChatUiState(modelState = loading, import = import)))
    }

    @Test
    fun `model states map to their pages`() {
        val failed = ModelState.Failed(model, "out of memory")
        assertEquals(FirstRunPage.Splash, firstRunPage(ChatUiState(modelState = ModelState.Scanning)))
        assertEquals(FirstRunPage.Welcome, firstRunPage(ChatUiState(modelState = ModelState.NoModel)))
        assertEquals(FirstRunPage.Loading(loading), firstRunPage(ChatUiState(modelState = loading)))
        assertEquals(FirstRunPage.LoadError(failed), firstRunPage(ChatUiState(modelState = failed)))
    }

    @Test
    fun `load percent rounds down and stays in range`() {
        assertNull(loadPercent(null))
        assertEquals(0, loadPercent(0f))
        assertEquals(64, loadPercent(0.649f))
        assertEquals(99, loadPercent(0.999f))
        assertEquals(100, loadPercent(1f))
        assertEquals(100, loadPercent(1.2f))
        assertEquals(0, loadPercent(-0.1f))
    }

    @Test
    fun `import percent is null when the size is unknown`() {
        assertEquals(38, importPercent(ImportProgress("a.gguf", 312, 806)))
        assertNull(importPercent(ImportProgress("a.gguf", 312, 0)))
    }

    @Test
    fun `weights are active until llama_cpp reports 1, then threads are`() {
        val before = loadingSteps(null)
        assertEquals(StepState.DONE, before.fileFound)
        assertEquals(StepState.ACTIVE, before.weights)
        assertEquals(StepState.PENDING, before.threads)

        assertEquals(LoadingSteps(StepState.DONE, StepState.ACTIVE, StepState.PENDING), loadingSteps(0.99f))
        assertEquals(LoadingSteps(StepState.DONE, StepState.DONE, StepState.ACTIVE), loadingSteps(1f))
    }

    @Test
    fun `auto threads resolve to the phone's count`() {
        assertEquals(4, resolvedThreads(EngineSettings(threads = LlmConfig.AUTO_THREADS), autoThreads = 4))
        assertNull(resolvedThreads(EngineSettings(threads = LlmConfig.AUTO_THREADS), autoThreads = null))
        assertEquals(2, resolvedThreads(EngineSettings(threads = 2), autoThreads = 4))
    }

    @Test
    fun `smaller context sizes are listed largest first`() {
        assertEquals(listOf(2048, 1024), smallerContextSizes(4096))
        assertEquals(listOf(1024), smallerContextSizes(2048))
        assertTrue(smallerContextSizes(1024).isEmpty())
        assertEquals(listOf(2048, 1024), smallerContextSizes(3000))
    }

    @Test
    fun `quick retry offers one step smaller`() {
        assertEquals(2048, nextSmallerContextSize(4096))
        assertEquals(1024, nextSmallerContextSize(2048))
        assertNull(nextSmallerContextSize(1024))
        assertNull(nextSmallerContextSize(512))
    }

    @Test
    fun `elapsed time has one decimal`() {
        assertEquals("0.0 s", formatElapsed(0))
        assertEquals("3.2 s", formatElapsed(3_240))
        assertEquals("12.0 s", formatElapsed(11_990))
        assertEquals("0.0 s", formatElapsed(-50))
    }
}

package io.github.naumanbutt2002.offlineassistant.ui.firstrun

import io.github.naumanbutt2002.offlineassistant.chat.ChatUiState
import io.github.naumanbutt2002.offlineassistant.chat.EngineSettings
import io.github.naumanbutt2002.offlineassistant.chat.ImportProgress
import io.github.naumanbutt2002.offlineassistant.chat.ModelState
import io.github.naumanbutt2002.offlineassistant.llm.LlmConfig
import java.util.Locale

/*
 * Pure decisions behind the first-run screens, kept free of Compose so they can be unit tested.
 */

/**
 * The page shown on Home while the chat is not ready. Each page carries the data it renders, so a
 * page that is animating out keeps drawing its own state instead of the next page's.
 */
internal sealed interface FirstRunPage {
    data object Splash : FirstRunPage
    data object Welcome : FirstRunPage
    data class Importing(val progress: ImportProgress) : FirstRunPage
    data class Loading(val loading: ModelState.Loading) : FirstRunPage
    data class LoadError(val failed: ModelState.Failed) : FirstRunPage
}

/** A running import always wins: it is started from Welcome, Load error or Settings and loads the model after. */
internal fun firstRunPage(state: ChatUiState): FirstRunPage {
    state.import?.let { return FirstRunPage.Importing(it) }
    return when (val modelState = state.modelState) {
        ModelState.NoModel -> FirstRunPage.Welcome
        is ModelState.Loading -> FirstRunPage.Loading(modelState)
        is ModelState.Failed -> FirstRunPage.LoadError(modelState)
        // Ready is never routed here without an import; Scanning lasts a few ms under the system splash.
        ModelState.Scanning, is ModelState.Ready -> FirstRunPage.Splash
    }
}

/** Whole percent for llama.cpp's load progress, rounded down so 100% only shows once weights are in. */
internal fun loadPercent(progress: Float?): Int? = progress?.let { (it * 100).toInt().coerceIn(0, 100) }

/** Whole percent copied, or null when the source size is unknown. */
internal fun importPercent(progress: ImportProgress): Int? = progress.fraction?.let { (it * 100).toInt().coerceIn(0, 100) }

internal enum class StepState { DONE, ACTIVE, PENDING }

/** The three rows on the loading card. */
internal data class LoadingSteps(val fileFound: StepState, val weights: StepState, val threads: StepState)

/** Weights load until llama.cpp reports 1; after that the context (and its CPU threads) is set up. */
internal fun loadingSteps(progress: Float?): LoadingSteps {
    val weightsDone = progress != null && progress >= 1f
    return LoadingSteps(
        fileFound = StepState.DONE,
        weights = if (weightsDone) StepState.DONE else StepState.ACTIVE,
        threads = if (weightsDone) StepState.ACTIVE else StepState.PENDING,
    )
}

/** Thread count the engine will use, or null while "Auto" has not been resolved for this phone yet. */
internal fun resolvedThreads(settings: EngineSettings, autoThreads: Int?): Int? =
    if (settings.threads == LlmConfig.AUTO_THREADS) autoThreads else settings.threads

/** Context sizes below [current], largest first (`4096` gives `[2048, 1024]`). */
internal fun smallerContextSizes(current: Int, options: List<Int> = EngineSettings.CONTEXT_OPTIONS): List<Int> =
    options.filter { it < current }.sortedDescending()

/** The one-step-smaller context offered by "Use … tokens and retry", or null when there is none. */
internal fun nextSmallerContextSize(current: Int, options: List<Int> = EngineSettings.CONTEXT_OPTIONS): Int? =
    smallerContextSizes(current, options).firstOrNull()

/** Seconds since loading began, one decimal: `3.2 s`. Negative clock skew shows as `0.0 s`. */
internal fun formatElapsed(elapsedMs: Long): String =
    String.format(Locale.US, "%.1f s", elapsedMs.coerceAtLeast(0) / 1000.0)

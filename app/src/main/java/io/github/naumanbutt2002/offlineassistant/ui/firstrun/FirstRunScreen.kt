package io.github.naumanbutt2002.offlineassistant.ui.firstrun

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.chat.ChatUiState
import io.github.naumanbutt2002.offlineassistant.chat.ChatViewModel
import io.github.naumanbutt2002.offlineassistant.ui.components.BrandMark
import kotlinx.coroutines.launch

private const val ENTER_MS = 220
private const val EXIT_MS = 120

/**
 * Home while the chat is not ready: welcome (no model), importing, loading and load error, chosen
 * by [firstRunPage]. Also owns the file picker, the resume rescan for `adb push`, and the snackbar
 * for [ChatUiState.notice].
 */
@Composable
fun FirstRunScreen(state: ChatUiState, viewModel: ChatViewModel, onOpenSettings: () -> Unit) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val animationsEnabled = rememberAnimationsEnabled()
    val showMessage: (String) -> Unit = { message -> scope.launch { snackbarHostState.showSnackbar(message) } }

    val noPickerMessage = stringResource(R.string.firstrun_no_file_picker)
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::importModel)
    }
    val chooseFile: () -> Unit = {
        try {
            // .gguf has no registered MIME type, so any file is offered; the import checks the header.
            importLauncher.launch(arrayOf("*/*"))
        } catch (_: ActivityNotFoundException) {
            showMessage(noPickerMessage)
        }
    }

    // Picks up a model pushed with adb while the app was in the background.
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose {}
    }
    LaunchedEffect(state.notice) {
        val notice = state.notice ?: return@LaunchedEffect
        // Clear it at once: if this screen leaves while the snackbar shows, no other screen repeats it.
        viewModel.noticeShown()
        snackbarHostState.showSnackbar(notice)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        val page = firstRunPage(state)
        val slidePx = with(LocalDensity.current) { 16.dp.roundToPx() }
        // The first page fades up too (e.g. coming back from the chat after a settings change),
        // except the splash stand-in, which must match the system splash it replaces.
        val entered = remember { MutableTransitionState(!animationsEnabled || page is FirstRunPage.Splash).apply { targetState = true } }

        AnimatedVisibility(
            visibleState = entered,
            enter = fadeIn(tween(ENTER_MS)) + slideInVertically(tween(ENTER_MS)) { slidePx },
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(padding),
        ) {
            AnimatedContent(
                targetState = page,
                // Progress updates keep the same page; only a change of page animates.
                contentKey = { it::class },
                transitionSpec = {
                    if (animationsEnabled) {
                        (fadeIn(tween(ENTER_MS, delayMillis = EXIT_MS / 2)) + slideInVertically(tween(ENTER_MS)) { slidePx })
                            .togetherWith(fadeOut(tween(EXIT_MS)))
                            .using(null)
                    } else {
                        (EnterTransition.None togetherWith ExitTransition.None).using(null)
                    }
                },
                label = "firstRunPage",
            ) { current ->
                // The splash stand-in centres on the whole window like the system splash; pages keep clear of the bars.
                val pageModifier = Modifier.fillMaxSize().padding(padding)
                when (current) {
                    FirstRunPage.Splash -> SplashStandIn()
                    FirstRunPage.Welcome -> Box(pageModifier) {
                        WelcomePage(
                            adbPushPath = viewModel.adbPushPath,
                            animationsEnabled = animationsEnabled,
                            onChooseFile = chooseFile,
                            onMessage = showMessage,
                        )
                    }
                    is FirstRunPage.Importing -> Box(pageModifier) {
                        ImportingPage(current.progress, onCancel = viewModel::cancelImport)
                    }
                    is FirstRunPage.Loading -> Box(pageModifier) {
                        LoadingPage(
                            loading = current.loading,
                            threads = resolvedThreads(state.settings, state.autoThreads),
                            animationsEnabled = animationsEnabled,
                        )
                    }
                    is FirstRunPage.LoadError -> Box(pageModifier) {
                        LoadErrorPage(
                            failed = current.failed,
                            contextSize = state.settings.contextSize,
                            onRetry = viewModel::retryLoad,
                            // Saving a new context size reloads the model.
                            onUseContextSize = viewModel::setContextSize,
                            onChooseFile = chooseFile,
                            onOpenSettings = onOpenSettings,
                        )
                    }
                }
            }
        }
    }
}

/** While the model folders are scanned (a few ms, mostly under the system splash): paper and the mark. */
@Composable
private fun SplashStandIn() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        BrandMark(size = 56.dp)
    }
}

package io.github.naumanbutt2002.offlineassistant.ui.chat

import android.content.ClipData
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.stringResource
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.chat.ChatUiState
import io.github.naumanbutt2002.offlineassistant.chat.ChatViewModel
import io.github.naumanbutt2002.offlineassistant.chat.ModelState
import io.github.naumanbutt2002.offlineassistant.chat.UiMessage
import io.github.naumanbutt2002.offlineassistant.chat.ReplySetup
import io.github.naumanbutt2002.offlineassistant.chat.displayName
import io.github.naumanbutt2002.offlineassistant.chat.model
import io.github.naumanbutt2002.offlineassistant.ui.markdownToAnnotatedString
import kotlinx.coroutines.launch

/**
 * The chat (mockups 05–08, 10): top bar, the conversation or the suggestions, the composer, and the
 * reply details and privacy sheets. Shown while the model is ready.
 */
@Composable
fun ChatScreen(state: ChatUiState, viewModel: ChatViewModel, onOpenSettings: () -> Unit) {
    ChatContent(
        state = state,
        onSend = viewModel::send,
        onStop = viewModel::stop,
        onRetry = viewModel::retry,
        onNewChat = viewModel::newChat,
        onNoticeShown = viewModel::noticeShown,
        onOpenSettings = onOpenSettings,
    )
}

/** Stateless body of [ChatScreen], so it can be previewed without a ViewModel. */
@Composable
internal fun ChatContent(
    state: ChatUiState,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    onRetry: (replyId: Long) -> Unit,
    onNewChat: () -> Unit,
    onNoticeShown: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val ready = state.modelState as? ModelState.Ready
    val modelName = state.modelState.model?.displayName.orEmpty()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()
    val copiedMessage = stringResource(R.string.chat_copied)
    val copyLabel = stringResource(R.string.chat_copy_reply)

    var draft by rememberSaveable { mutableStateOf("") }
    var detailsForId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showPrivacy by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.notice) {
        val notice = state.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(notice)
        onNoticeShown()
    }

    val copyReply: (UiMessage) -> Unit = { message ->
        // Copy what the reader sees: Markdown markers removed, bullets kept.
        val plain = markdownToAnnotatedString(message.text, Color.Unspecified).text
        scope.launch {
            clipboard.setClipEntry(ClipData.newPlainText(copyLabel, plain).toClipEntry())
            // Android 13+ confirms copies itself; a second confirmation would be noise.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(copiedMessage)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        // Each bar handles its own insets: status bar on top, keyboard and navigation bar under the composer.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            ChatTopBar(
                modelName = modelName,
                hasMessages = state.messages.isNotEmpty(),
                onShowPrivacy = { showPrivacy = true },
                onNewChat = {
                    detailsForId = null
                    onNewChat()
                },
                onOpenSettings = onOpenSettings,
            )
        },
        bottomBar = {
            Composer(
                text = draft,
                onTextChange = { draft = it },
                isGenerating = state.isGenerating,
                canSend = state.canSend,
                onSend = {
                    if (state.canSend && draft.isNotBlank()) {
                        onSend(draft)
                        draft = ""
                    }
                },
                onStop = onStop,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            if (state.messages.isEmpty()) {
                EmptyChat(enabled = state.canSend, onSuggestion = onSend)
            } else {
                MessageList(
                    messages = state.messages,
                    modelName = modelName,
                    isGenerating = state.isGenerating,
                    reducedMotion = reducedMotion,
                    onCopy = copyReply,
                    onRetry = { onRetry(it.id) },
                    onShowDetails = { detailsForId = it.id },
                )
            }
        }
    }

    val detailsMessage = detailsForId?.let { id -> state.messages.firstOrNull { it.id == id } }
    val detailsStats = detailsMessage?.stats
    if (detailsMessage != null && detailsStats != null) {
        ReplyDetailsSheet(
            message = detailsMessage,
            stats = detailsStats,
            setup = detailsMessage.setup ?: ReplySetup(
                modelName = modelName,
                modelFileName = state.modelState.model?.name.orEmpty(),
                threads = ready?.stats?.threads ?: 0,
                contextSize = ready?.stats?.contextSize ?: 0,
            ),
            deviceRamBytes = state.deviceRamBytes,
            onDismiss = { detailsForId = null },
        )
    } else if (detailsForId != null) {
        // The reply is gone (new chat, retry): forget it so a later reply with the same id can't reopen the sheet.
        LaunchedEffect(Unit) { detailsForId = null }
    }

    if (showPrivacy) {
        PrivacySheet(ready = ready, onDismiss = { showPrivacy = false })
    }
}

/** True when the system's animator duration scale is 0 (Settings › Accessibility › Remove animations). */
@Composable
private fun rememberReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

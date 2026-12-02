package io.github.naumanbutt2002.offlineassistant.ui.chat

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.naumanbutt2002.offlineassistant.chat.Author
import io.github.naumanbutt2002.offlineassistant.chat.ChatUiState
import io.github.naumanbutt2002.offlineassistant.chat.ModelFile
import io.github.naumanbutt2002.offlineassistant.chat.ModelState
import io.github.naumanbutt2002.offlineassistant.chat.UiMessage
import io.github.naumanbutt2002.offlineassistant.llm.GenerationStats
import io.github.naumanbutt2002.offlineassistant.llm.LoadStats
import io.github.naumanbutt2002.offlineassistant.ui.theme.OfflineAssistantTheme
import io.github.naumanbutt2002.offlineassistant.ui.theme.ThemeMode

// Sample values from the mockups (emulator run).

private val previewModel = ModelFile(
    path = "/data/gemma-3-1b-it-Q4_K_M.gguf",
    name = "gemma-3-1b-it-Q4_K_M.gguf",
    sizeBytes = 806_000_000,
    lastModified = 0,
    imported = true,
)

private val previewReady = ModelState.Ready(
    model = previewModel,
    stats = LoadStats(
        loadMs = 2_140,
        modelDescription = "gemma3 1B Q4_K - Medium",
        modelSizeBytes = 806_000_000,
        parameterCount = 999_885_952,
        contextSize = 2048,
        threads = 2,
        systemInfo = "NEON = 1",
    ),
    ramAfterLoadBytes = 860_000_000,
)

private fun reply(id: Long, text: String, ttftMs: Long, decodeMs: Long, tokens: Int) = UiMessage(
    id = id,
    author = Author.ASSISTANT,
    text = text,
    stats = GenerationStats(
        promptTokens = 98,
        reusedTokens = 79,
        promptMs = 120,
        timeToFirstTokenMs = ttftMs,
        generatedTokens = tokens,
        decodeMs = decodeMs,
    ),
    peakRamBytes = 1_420_000_000,
)

private val firstTurn = listOf(
    UiMessage(0, Author.USER, "Why is the sky blue?"),
    reply(
        1,
        "The sky is blue because of a phenomenon called **Rayleigh scattering**. Sunlight is made of all colors, " +
            "but blue light is scattered more by the tiny particles in the air than other colors.",
        ttftMs = 1_330,
        decodeMs = 2_000,
        tokens = 45,
    ),
    UiMessage(2, Author.USER, "Explain it in one sentence for a child."),
)

private fun previewState(messages: List<UiMessage>, generating: Boolean = false) = ChatUiState(
    modelState = previewReady,
    messages = messages,
    isGenerating = generating,
    deviceRamBytes = 4_100_000_000,
)

@Composable
private fun PreviewChat(state: ChatUiState, themeMode: ThemeMode = ThemeMode.LIGHT) {
    OfflineAssistantTheme(themeMode = themeMode) {
        ChatContent(
            state = state,
            onSend = {},
            onStop = {},
            onRetry = {},
            onNewChat = {},
            onNoticeShown = {},
            onOpenSettings = {},
        )
    }
}

@Preview(name = "05 Ready", widthDp = 390, heightDp = 844)
@Composable
private fun ChatEmptyPreview() = PreviewChat(previewState(emptyList()))

@Preview(name = "06 Streaming", widthDp = 390, heightDp = 844)
@Composable
private fun ChatStreamingPreview() = PreviewChat(
    previewState(
        firstTurn + UiMessage(
            id = 3,
            author = Author.ASSISTANT,
            text = "The sky is blue because sunlight has colors, and blue light bounces",
            isStreaming = true,
            liveTokens = 14,
            firstTokenAtMs = 0,
        ),
        generating = true,
    ),
)

@Preview(name = "07 Answered", widthDp = 390, heightDp = 844)
@Composable
private fun ChatAnsweredPreview() = PreviewChat(
    previewState(
        firstTurn + reply(
            3,
            "The sky is blue because sunlight has colors, and blue light bounces around more than other colors!",
            ttftMs = 600,
            decodeMs = 769,
            tokens = 19,
        ),
    ),
)

@Preview(name = "10 Dark, Hindi", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ChatDarkHindiPreview() = PreviewChat(
    previewState(
        listOf(
            UiMessage(0, Author.USER, "मुझे एक छोटी कहानी सुनाओ"),
            reply(
                1,
                "ठीक है, यहाँ एक छोटी कहानी है:\n\nएक छोटे से गाँव में, एक गरीब किसान रहता था। वह बहुत मेहनती था, " +
                    "लेकिन उसके पास बहुत कम पैसे थे।\n\n**तो, क्या आपको कहानी पसंद आई?**",
                ttftMs = 810,
                decodeMs = 3_000,
                tokens = 91,
            ),
        ),
    ),
    themeMode = ThemeMode.DARK,
)

@Preview(name = "360 dp, 1.5× font", widthDp = 360, heightDp = 740, fontScale = 1.5f)
@Composable
private fun ChatLargeFontPreview() = PreviewChat(
    previewState(
        firstTurn + reply(3, "Sunlight has many colors, and the air scatters blue the most.", 600, 769, 19)
            .copy(stoppedByUser = true),
    ),
)

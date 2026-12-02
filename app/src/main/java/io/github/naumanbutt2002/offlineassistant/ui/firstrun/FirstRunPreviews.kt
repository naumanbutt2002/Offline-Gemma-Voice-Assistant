package io.github.naumanbutt2002.offlineassistant.ui.firstrun

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import io.github.naumanbutt2002.offlineassistant.chat.ImportProgress
import io.github.naumanbutt2002.offlineassistant.chat.ModelFile
import io.github.naumanbutt2002.offlineassistant.chat.ModelState
import io.github.naumanbutt2002.offlineassistant.ui.theme.OfflineAssistantTheme
import io.github.naumanbutt2002.offlineassistant.ui.theme.ThemeMode

/* Previews with the mockups' sample values: light, dark, 360 dp at 1.5x font. */

private val sampleModel = ModelFile(
    path = "/data/user/0/io.github.naumanbutt2002.offlineassistant/files/models/gemma-3-1b-it-Q4_K_M.gguf",
    name = "gemma-3-1b-it-Q4_K_M.gguf",
    sizeBytes = 806_058_240,
    lastModified = 0,
    imported = true,
)

@Composable
private fun PreviewFrame(content: @Composable () -> Unit) {
    OfflineAssistantTheme(themeMode = ThemeMode.SYSTEM) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content() }
    }
}

@Preview(name = "Welcome", widthDp = 390, heightDp = 844, showBackground = true)
@Preview(name = "Welcome dark", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Welcome 360 dp, 1.5x", widthDp = 360, heightDp = 740, fontScale = 1.5f)
@Composable
private fun WelcomePreview() = PreviewFrame {
    WelcomePage(
        adbPushPath = "/sdcard/Android/data/io.github.naumanbutt2002.offlineassistant/files/models/",
        animationsEnabled = false,
        onChooseFile = {},
        onMessage = {},
    )
}

@Preview(name = "Importing", widthDp = 390, heightDp = 844, showBackground = true)
@Preview(name = "Importing dark", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ImportingPreview() = PreviewFrame {
    ImportingPage(ImportProgress("gemma-3-1b-it-Q4_K_M.gguf", 312_000_000, 806_058_240), onCancel = {})
}

@Preview(name = "Loading", widthDp = 390, heightDp = 844, showBackground = true)
@Preview(name = "Loading dark", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Loading 360 dp, 1.5x", widthDp = 360, heightDp = 740, fontScale = 1.5f)
@Composable
private fun LoadingPreview() = PreviewFrame {
    LoadingPage(ModelState.Loading(sampleModel, startedAtMs = 0, progress = 0.64f), threads = 2, animationsEnabled = false)
}

@Preview(name = "Load error", widthDp = 390, heightDp = 844, showBackground = true)
@Preview(name = "Load error dark", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Load error 360 dp, 1.5x", widthDp = 360, heightDp = 740, fontScale = 1.5f)
@Composable
private fun LoadErrorPreview() = PreviewFrame {
    LoadErrorPage(
        failed = ModelState.Failed(sampleModel, "Could not create a context of 4096 tokens (out of memory?)"),
        contextSize = 4096,
        onRetry = {},
        onUseContextSize = {},
        onChooseFile = {},
        onOpenSettings = {},
    )
}

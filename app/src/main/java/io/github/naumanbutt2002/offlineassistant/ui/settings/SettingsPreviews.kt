package io.github.naumanbutt2002.offlineassistant.ui.settings

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.naumanbutt2002.offlineassistant.chat.ChatUiState
import io.github.naumanbutt2002.offlineassistant.chat.ModelFile
import io.github.naumanbutt2002.offlineassistant.chat.ModelState
import io.github.naumanbutt2002.offlineassistant.llm.LoadStats
import io.github.naumanbutt2002.offlineassistant.ui.theme.OfflineAssistantTheme
import io.github.naumanbutt2002.offlineassistant.ui.theme.ThemeMode

private val previewModel = ModelFile(
    path = "/data/models/gemma-3-1b-it-Q4_K_M.gguf",
    name = "gemma-3-1b-it-Q4_K_M.gguf",
    sizeBytes = 806_058_912,
    lastModified = 0,
    imported = true,
)

private val previewState = ChatUiState(
    modelState = ModelState.Ready(
        previewModel,
        LoadStats(
            loadMs = 1460,
            modelDescription = "gemma3 1B Q4_K - Medium",
            modelSizeBytes = 762_490_880,
            parameterCount = 999_885_952,
            contextSize = 2048,
            threads = 2,
            systemInfo = "CPU : NEON = 1 | ARM_FMA = 1 | FP16_VA = 1 | DOTPROD = 1 | LLAMAFILE = 1 | OPENMP = 1 | REPACK = 1 |",
        ),
        ramAfterLoadBytes = 1_020_000_000,
    ),
    models = listOf(
        previewModel,
        ModelFile("/data/models/gemma-3-270m-it-Q8_0.gguf", "gemma-3-270m-it-Q8_0.gguf", 291_000_000, 0, imported = false),
    ),
    autoThreads = 2,
)

@Composable
private fun SettingsPreviewContent(themeMode: ThemeMode) {
    OfflineAssistantTheme(themeMode = themeMode) {
        Column(
            Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            ModelSection(previewState, onSelect = {}, onDelete = {}, onRetry = {}, onImport = {})
            PerformanceSection(previewState, onThreads = {}, onContextSize = {})
            AppearanceSection(previewState, onThemeMode = {}, onWallpaperColors = {})
            PrivacySection()
            AboutSection(versionName = "0.2.0", onOpenLicenses = {}, onOpenSource = {})
        }
    }
}

@Preview(name = "Settings · light", widthDp = 360, heightDp = 1500)
@Composable
private fun SettingsLightPreview() = SettingsPreviewContent(ThemeMode.LIGHT)

@Preview(name = "Settings · dark", widthDp = 360, heightDp = 1500, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsDarkPreview() = SettingsPreviewContent(ThemeMode.DARK)

@Preview(name = "Settings · 1.5x font", widthDp = 360, heightDp = 1900, fontScale = 1.5f)
@Composable
private fun SettingsLargeFontPreview() = SettingsPreviewContent(ThemeMode.LIGHT)

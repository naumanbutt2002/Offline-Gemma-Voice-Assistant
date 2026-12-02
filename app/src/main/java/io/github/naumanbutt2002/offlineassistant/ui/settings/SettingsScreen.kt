package io.github.naumanbutt2002.offlineassistant.ui.settings

import android.content.ActivityNotFoundException
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.chat.ChatUiState
import io.github.naumanbutt2002.offlineassistant.chat.ChatViewModel
import io.github.naumanbutt2002.offlineassistant.chat.EngineSettings
import io.github.naumanbutt2002.offlineassistant.chat.ModelFile
import io.github.naumanbutt2002.offlineassistant.chat.StatsFormatter
import io.github.naumanbutt2002.offlineassistant.chat.displayName
import io.github.naumanbutt2002.offlineassistant.chat.model
import io.github.naumanbutt2002.offlineassistant.llm.LlmConfig
import io.github.naumanbutt2002.offlineassistant.ui.components.SegmentedChoice
import io.github.naumanbutt2002.offlineassistant.ui.theme.AppTheme
import io.github.naumanbutt2002.offlineassistant.ui.theme.ThemeMode
import kotlinx.coroutines.launch

private const val SOURCE_CODE_URL = "https://github.com/naumanbutt2002/Offline-Gemma-Voice-Assistant"

/** Settings: model, performance, appearance, privacy and about, as cards on one scrolling screen. */
@Composable
fun SettingsScreen(
    state: ChatUiState,
    viewModel: ChatViewModel,
    onBack: () -> Unit,
    onOpenLicenses: () -> Unit,
    onImportStarted: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()
    val scrolled by remember { derivedStateOf { scrollState.value > 0 } }
    val noFilePicker = stringResource(R.string.prefs_no_file_picker)
    val noBrowser = stringResource(R.string.prefs_no_browser, SOURCE_CODE_URL)

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.importModel(uri)
            onImportStarted()
        }
    }

    // Path of the model waiting for delete confirmation; a path so it survives rotation.
    var pendingDeletePath by rememberSaveable { mutableStateOf<String?>(null) }
    val pendingDelete = pendingDeletePath?.let { path -> state.models.firstOrNull { it.path == path } }

    // Messages from the view model (e.g. a delete that failed) while this screen is in front.
    LaunchedEffect(state.notice) {
        val notice = state.notice ?: return@LaunchedEffect
        // Shown in the screen's scope: clearing the notice restarts this effect and would cancel it.
        scope.launch { snackbarHostState.showSnackbar(notice) }
        viewModel.noticeShown()
    }

    Scaffold(
        topBar = { SettingsTopBar(stringResource(R.string.prefs_title), onBack, scrolled = scrolled) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier
                    .widthIn(max = SettingsMaxWidth)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                ModelSection(
                    state = state,
                    onSelect = viewModel::selectModel,
                    onDelete = { pendingDeletePath = it.path },
                    onRetry = viewModel::retryLoad,
                    onImport = {
                        try {
                            importLauncher.launch(arrayOf("*/*"))
                        } catch (_: ActivityNotFoundException) {
                            scope.launch { snackbarHostState.showSnackbar(noFilePicker) }
                        }
                    },
                )
                PerformanceSection(state, onThreads = viewModel::setThreads, onContextSize = viewModel::setContextSize)
                AppearanceSection(state, onThemeMode = viewModel::setThemeMode, onWallpaperColors = viewModel::setWallpaperColors)
                PrivacySection()
                AboutSection(
                    versionName = remember(context) { context.appVersionName() },
                    onOpenLicenses = onOpenLicenses,
                    onOpenSource = {
                        if (!context.openInBrowser(SOURCE_CODE_URL)) {
                            scope.launch { snackbarHostState.showSnackbar(noBrowser) }
                        }
                    },
                )
            }
        }
    }

    if (pendingDelete != null) {
        DeleteModelDialog(
            model = pendingDelete,
            inUse = state.modelState.model?.path == pendingDelete.path,
            onConfirm = {
                pendingDeletePath = null
                viewModel.deleteModel(pendingDelete)
            },
            onDismiss = { pendingDeletePath = null },
        )
    }
}

@Composable
internal fun PerformanceSection(state: ChatUiState, onThreads: (Int) -> Unit, onContextSize: (Int) -> Unit) {
    val autoLabel = state.autoThreads?.let { stringResource(R.string.prefs_threads_auto_count, it) }
        ?: stringResource(R.string.prefs_threads_auto)
    val contextLabels = EngineSettings.CONTEXT_OPTIONS.associateWith {
        stringResource(R.string.prefs_memory_option, ModelLabels.contextLabel(it))
    }
    SettingsSection(
        stringResource(R.string.prefs_section_performance),
        contentPadding = PaddingValues(16.dp),
        verticalSpacing = 18.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ControlLabel(stringResource(R.string.prefs_threads))
            SegmentedChoice(
                options = EngineSettings.THREAD_OPTIONS,
                selected = state.settings.threads,
                onSelect = onThreads,
                label = { if (it == LlmConfig.AUTO_THREADS) autoLabel else it.toString() },
            )
            HelperText(stringResource(R.string.prefs_threads_help))
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ControlLabel(stringResource(R.string.prefs_memory))
            SegmentedChoice(
                options = EngineSettings.CONTEXT_OPTIONS,
                selected = state.settings.contextSize,
                onSelect = onContextSize,
                label = { contextLabels[it] ?: it.toString() },
            )
            HelperText(stringResource(R.string.prefs_memory_help))
        }
    }
}

@Composable
internal fun AppearanceSection(state: ChatUiState, onThemeMode: (ThemeMode) -> Unit, onWallpaperColors: (Boolean) -> Unit) {
    val themeLabels = mapOf(
        ThemeMode.SYSTEM to stringResource(R.string.prefs_theme_system),
        ThemeMode.LIGHT to stringResource(R.string.prefs_theme_light),
        ThemeMode.DARK to stringResource(R.string.prefs_theme_dark),
    )
    val showWallpaper = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    SettingsSection(
        stringResource(R.string.prefs_section_appearance),
        contentPadding = if (showWallpaper) PaddingValues(top = 16.dp, bottom = 4.dp) else PaddingValues(vertical = 16.dp),
        verticalSpacing = 6.dp,
    ) {
        SegmentedChoice(
            options = ThemeMode.entries,
            selected = state.appearance.themeMode,
            onSelect = onThemeMode,
            label = { themeLabels.getValue(it) },
            modifier = Modifier.padding(horizontal = RowPadding),
        )
        if (showWallpaper) {
            val checked = state.appearance.wallpaperColors
            CardRow(
                minHeight = 64.dp,
                modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onWallpaperColors),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        stringResource(R.string.prefs_wallpaper),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    HelperText(stringResource(R.string.prefs_wallpaper_subtitle))
                }
                Switch(
                    checked = checked,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(uncheckedTrackColor = AppTheme.colors.track),
                )
            }
        }
    }
}

@Composable
internal fun PrivacySection() {
    // All three are true by construction: no INTERNET permission, allowBackup="false" with
    // data-extraction rules excluding everything, and chats live only in memory.
    val items = listOf(
        R.string.prefs_privacy_no_internet,
        R.string.prefs_privacy_no_backup,
        R.string.prefs_privacy_chats_cleared,
    )
    SettingsSection(stringResource(R.string.prefs_section_privacy)) {
        items.forEachIndexed { index, item ->
            if (index > 0) CardDivider()
            CardRow {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(
                    stringResource(item),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
internal fun AboutSection(versionName: String?, onOpenLicenses: () -> Unit, onOpenSource: () -> Unit) {
    SettingsSection(stringResource(R.string.prefs_section_about)) {
        if (versionName != null) {
            CardRow {
                Text(
                    stringResource(R.string.prefs_version),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(versionName, style = AppTheme.mono.copy(fontSize = 12.5.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            CardDivider()
        }
        NavigationRow(stringResource(R.string.prefs_licences), Icons.AutoMirrored.Rounded.NavigateNext, onClick = onOpenLicenses)
        CardDivider()
        NavigationRow(
            stringResource(R.string.prefs_source_code),
            Icons.AutoMirrored.Rounded.OpenInNew,
            onClick = onOpenSource,
            onClickLabel = stringResource(R.string.prefs_open_in_browser),
        )
    }
}

@Composable
private fun DeleteModelDialog(model: ModelFile, inUse: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
        title = { Text(stringResource(R.string.prefs_delete_title, model.displayName), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.prefs_delete_body, model.name, StatsFormatter.fileSize(model.sizeBytes)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (inUse) {
                    Text(stringResource(R.string.prefs_delete_body_in_use), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(stringResource(R.string.prefs_delete_confirm), style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.prefs_cancel), style = MaterialTheme.typography.labelLarge)
            }
        },
        containerColor = AppTheme.colors.card,
        iconContentColor = MaterialTheme.colorScheme.error,
    )
}

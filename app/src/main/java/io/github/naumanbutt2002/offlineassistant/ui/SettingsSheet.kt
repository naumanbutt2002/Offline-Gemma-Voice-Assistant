package io.github.naumanbutt2002.offlineassistant.ui

import io.github.naumanbutt2002.offlineassistant.llm.LlmConfig
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.chat.ChatUiState
import io.github.naumanbutt2002.offlineassistant.chat.EngineSettings
import io.github.naumanbutt2002.offlineassistant.chat.ModelFile
import io.github.naumanbutt2002.offlineassistant.chat.ModelState
import io.github.naumanbutt2002.offlineassistant.chat.StatsFormatter
import io.github.naumanbutt2002.offlineassistant.chat.model

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    state: ChatUiState,
    adbPushPath: String,
    onDismiss: () -> Unit,
    onOpened: () -> Unit,
    onImport: () -> Unit,
    onSelectModel: (ModelFile) -> Unit,
    onThreadsChange: (Int) -> Unit,
    onContextSizeChange: (Int) -> Unit,
) {
    LaunchedEffect(Unit) { onOpened() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )

            SectionTitle(stringResource(R.string.settings_model))
            ModelList(state.models, selectedPath = state.modelState.model?.path, onSelect = onSelectModel)
            OutlinedButton(onClick = onImport, enabled = state.import == null, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.action_import))
            }
            Text(
                stringResource(R.string.settings_adb_hint, adbPushPath),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            (state.modelState as? ModelState.Ready)?.let { ModelInfo(it) }

            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            SectionTitle(stringResource(R.string.settings_performance))
            val autoLabel = stringResource(R.string.settings_threads_auto)
            ChoiceRow(
                label = stringResource(R.string.settings_threads),
                options = EngineSettings.THREAD_OPTIONS,
                selected = state.settings.threads,
                onSelect = onThreadsChange,
                optionLabel = { if (it == LlmConfig.AUTO_THREADS) autoLabel else it.toString() },
            )
            ChoiceRow(
                label = stringResource(R.string.settings_context),
                options = EngineSettings.CONTEXT_OPTIONS,
                selected = state.settings.contextSize,
                onSelect = onContextSizeChange,
            )
            Text(
                stringResource(R.string.settings_reload_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 2.dp).size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.settings_privacy_body), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun ModelList(models: List<ModelFile>, selectedPath: String?, onSelect: (ModelFile) -> Unit) {
    if (models.isEmpty()) {
        Text(
            stringResource(R.string.settings_no_models),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    Column(Modifier.selectableGroup()) {
        models.forEach { model ->
            val selected = model.path == selectedPath
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .selectable(selected = selected, onClick = { onSelect(model) }, role = Role.RadioButton),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selected, onClick = null)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        model.name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        stringResource(
                            if (model.imported) R.string.settings_model_imported else R.string.settings_model_adb,
                            StatsFormatter.fileSize(model.sizeBytes),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelInfo(ready: ModelState.Ready) {
    val stats = ready.stats
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        InfoRow(stringResource(R.string.info_description), stats.modelDescription)
        InfoRow(stringResource(R.string.info_size), StatsFormatter.fileSize(stats.modelSizeBytes))
        InfoRow(stringResource(R.string.info_params), StatsFormatter.parameterCount(stats.parameterCount))
        InfoRow(stringResource(R.string.info_context), stats.contextSize.toString())
        InfoRow(stringResource(R.string.info_threads), stats.threads.toString())
        InfoRow(stringResource(R.string.info_load_time), StatsFormatter.seconds(stats.loadMs))
        InfoRow(stringResource(R.string.info_ram), StatsFormatter.memory(ready.ramAfterLoadBytes))
        Text(
            stringResource(R.string.info_cpu),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SelectionContainer {
            Text(stats.systemInfo, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.4f),
        )
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.6f))
    }
}

@Composable
private fun ChoiceRow(
    label: String,
    options: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
    optionLabel: (Int) -> String = { it.toString() },
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                ) {
                    Text(optionLabel(option))
                }
            }
        }
    }
}

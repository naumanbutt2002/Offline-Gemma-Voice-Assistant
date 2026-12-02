package io.github.naumanbutt2002.offlineassistant.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.chat.ChatUiState
import io.github.naumanbutt2002.offlineassistant.chat.ModelFile
import io.github.naumanbutt2002.offlineassistant.chat.ModelState
import io.github.naumanbutt2002.offlineassistant.chat.StatsFormatter
import io.github.naumanbutt2002.offlineassistant.chat.displayName
import io.github.naumanbutt2002.offlineassistant.chat.model
import io.github.naumanbutt2002.offlineassistant.ui.theme.AppTheme

/**
 * The MODEL card: the model in use (or loading, or failed) with expandable details, the other
 * models on the phone as radio rows with a delete button each, and the import row.
 */
@Composable
internal fun ModelSection(
    state: ChatUiState,
    onSelect: (ModelFile) -> Unit,
    onDelete: (ModelFile) -> Unit,
    onRetry: () -> Unit,
    onImport: () -> Unit,
) {
    val modelState = state.modelState
    val current = modelState.model
    val others = state.models.filter { it.path != current?.path }

    SettingsSection(stringResource(R.string.prefs_section_model), contentPadding = PaddingValues(bottom = 6.dp)) {
        if (current != null) {
            CurrentModelHeader(current, modelState, onRetry)
            CardDivider()
            ModelDetails(current, modelState as? ModelState.Ready, onDelete = { onDelete(current) })
        } else {
            NoModelHeader(scanning = modelState == ModelState.Scanning)
        }

        if (others.isNotEmpty()) {
            CardDivider()
            Text(
                stringResource(R.string.prefs_other_models),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = RowPadding, end = RowPadding, top = 12.dp, bottom = 2.dp),
            )
            Column(Modifier.selectableGroup()) {
                others.forEach { model ->
                    OtherModelRow(model, onSelect = { onSelect(model) }, onDelete = { onDelete(model) })
                }
            }
        }

        CardDivider()
        val import = state.import
        val importLabel = when {
            import != null -> stringResource(R.string.prefs_importing, import.fileName)
            state.models.isEmpty() -> stringResource(R.string.prefs_import_first)
            else -> stringResource(R.string.prefs_import_another)
        }
        CardRow(onClick = onImport, enabled = import == null, minHeight = 56.dp, modifier = Modifier.alpha(if (import == null) 1f else 0.5f)) {
            Icon(Icons.Outlined.UploadFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(
                importLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ModelTile() {
    Box(
        Modifier
            .size(40.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
    }
}

private val MetaStyle @Composable get() = AppTheme.mono.copy(fontSize = 11.5.sp, lineHeight = 16.sp)

@Composable
private fun CurrentModelHeader(model: ModelFile, modelState: ModelState, onRetry: () -> Unit) {
    val ready = modelState as? ModelState.Ready
    val quant = ModelLabels.quantization(model.name, ready?.stats?.modelDescription)
    val params = ready?.stats?.parameterCount?.takeIf { it > 0 }
        ?.let { stringResource(R.string.prefs_model_params, StatsFormatter.parameterCount(it)) }
    val meta = ModelLabels.joinParts(quant, StatsFormatter.fileSize(model.sizeBytes), params)

    val (status, statusColor) = when (modelState) {
        is ModelState.Ready ->
            stringResource(R.string.prefs_model_in_use, StatsFormatter.seconds(modelState.stats.loadMs)) to
                MaterialTheme.colorScheme.primary
        is ModelState.Loading -> {
            val percent = modelState.progress?.let { (it * 100).toInt().coerceIn(0, 100) }
            (if (percent != null) stringResource(R.string.prefs_model_loading_percent, percent) else stringResource(R.string.prefs_model_loading)) to
                MaterialTheme.colorScheme.onSurfaceVariant
        }
        is ModelState.Failed -> stringResource(R.string.prefs_model_failed) to MaterialTheme.colorScheme.error
        ModelState.Scanning, ModelState.NoModel -> "" to Color.Unspecified
    }

    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = RowPadding, end = RowPadding, top = 16.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        ModelTile()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(model.displayName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(meta, style = MetaStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (status.isNotEmpty()) {
                    Text(status, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = statusColor)
                }
                if (modelState is ModelState.Failed) {
                    Text(modelState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (modelState is ModelState.Failed) {
                TextButton(
                    onClick = onRetry,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.prefs_model_retry), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun NoModelHeader(scanning: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = RowPadding, end = RowPadding, top = 16.dp, bottom = 14.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        ModelTile()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (scanning) {
                Text(stringResource(R.string.prefs_model_scanning), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(stringResource(R.string.prefs_model_none_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(stringResource(R.string.prefs_model_none_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** "Details" toggle; expanded it shows the measured load numbers, the file, CPU features and delete. */
@Composable
private fun ModelDetails(model: ModelFile, ready: ModelState.Ready?, onDelete: () -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val stateLabel = stringResource(if (expanded) R.string.prefs_expanded else R.string.prefs_collapsed)
    CardRow(
        onClick = { expanded = !expanded },
        onClickLabel = stringResource(if (expanded) R.string.prefs_model_details_hide else R.string.prefs_model_details_show),
        modifier = Modifier.semantics { stateDescription = stateLabel },
    ) {
        Text(
            stringResource(R.string.prefs_model_details),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Icon(
            if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
    }
    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = RowPadding, end = RowPadding, top = 2.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (ready != null) {
                val stats = ready.stats
                DetailRow(stringResource(R.string.prefs_detail_model), stats.modelDescription)
                DetailRow(stringResource(R.string.prefs_detail_context), pluralStringResource(R.plurals.prefs_detail_context_value, stats.contextSize, stats.contextSize))
                DetailRow(stringResource(R.string.prefs_detail_threads), stats.threads.toString())
                if (ready.ramAfterLoadBytes > 0) {
                    DetailRow(stringResource(R.string.prefs_detail_ram), StatsFormatter.memory(ready.ramAfterLoadBytes))
                }
            }
            DetailRow(stringResource(R.string.prefs_detail_file), model.name, mono = true)
            DetailRow(
                stringResource(R.string.prefs_detail_source),
                stringResource(if (model.imported) R.string.prefs_source_imported else R.string.prefs_source_adb),
            )
            if (ready != null && ready.stats.systemInfo.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DetailLabel(stringResource(R.string.prefs_detail_cpu))
                    SelectionContainer {
                        Text(ready.stats.systemInfo.trim(), style = AppTheme.mono, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            TextButton(
                onClick = onDelete,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(
                    stringResource(R.string.prefs_model_delete_current),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun DetailLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}

/** Label on the left (40 %), value on the right; both wrap at large font sizes. */
@Composable
private fun DetailRow(label: String, value: String, mono: Boolean = false) {
    Row(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailLabel(label, Modifier.weight(0.4f))
        Text(
            value,
            style = if (mono) AppTheme.mono else MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.6f),
        )
    }
}

@Composable
private fun OtherModelRow(model: ModelFile, onSelect: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .selectable(selected = false, onClick = onSelect, role = Role.RadioButton)
                .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The whole row is the click target; the radio only shows the state.
            RadioButton(selected = false, onClick = null, modifier = Modifier.size(48.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    model.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    ModelLabels.joinParts(ModelLabels.quantization(model.name), StatsFormatter.fileSize(model.sizeBytes)),
                    style = MetaStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = onDelete, modifier = Modifier.padding(end = 4.dp)) {
            Icon(
                Icons.Outlined.Delete,
                contentDescription = stringResource(R.string.prefs_delete_model_cd, model.displayName),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

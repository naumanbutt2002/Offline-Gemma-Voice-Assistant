package io.github.naumanbutt2002.offlineassistant.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.chat.ModelState
import io.github.naumanbutt2002.offlineassistant.chat.StatsFormatter
import io.github.naumanbutt2002.offlineassistant.chat.displayName
import io.github.naumanbutt2002.offlineassistant.ui.components.SectionHeader
import io.github.naumanbutt2002.offlineassistant.ui.theme.AppTheme

/**
 * Opened from the "On-device" pill: what running on the phone means. Every line is a fact the app
 * enforces: the manifest has no INTERNET permission, backup and device transfer are off, and
 * messages only live in the ViewModel's memory.
 */
@Composable
internal fun PrivacySheet(ready: ModelState.Ready?, onDismiss: () -> Unit) {
    ChatSheet(onDismiss = onDismiss) { close ->
        SheetHeader(title = stringResource(R.string.chat_privacy_title))
        if (ready != null) {
            Text(
                stringResource(R.string.chat_privacy_body, ready.model.displayName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            CheckRow(stringResource(R.string.chat_privacy_no_internet), stringResource(R.string.chat_privacy_no_internet_note))
            CheckRow(stringResource(R.string.chat_privacy_no_backup), stringResource(R.string.chat_privacy_no_backup_note))
            CheckRow(stringResource(R.string.chat_privacy_not_saved), stringResource(R.string.chat_privacy_not_saved_note))
        }
        if (ready != null) {
            SheetTile(Modifier.fillMaxWidth()) {
                SectionHeader(stringResource(R.string.chat_privacy_model), modifier = Modifier.padding(bottom = 2.dp))
                Text(ready.model.name, style = AppTheme.mono, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    stringResource(
                        R.string.chat_privacy_model_facts,
                        StatsFormatter.fileSize(ready.model.sizeBytes),
                        StatsFormatter.seconds(ready.stats.loadMs),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        InkButton(stringResource(R.string.chat_done), onClick = close, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun CheckRow(title: String, note: String) {
    Row(
        Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            Icons.Rounded.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(20.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

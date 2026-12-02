package io.github.naumanbutt2002.offlineassistant.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.chat.ImportProgress
import io.github.naumanbutt2002.offlineassistant.chat.ModelState
import io.github.naumanbutt2002.offlineassistant.chat.StatsFormatter
import kotlinx.coroutines.delay

/** Centered, scrollable column for the full-screen states, so they still fit in landscape. */
@Composable
private fun CenteredContent(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 480.dp).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
private fun BadgeIcon(icon: ImageVector, tint: Color, container: Color) {
    Surface(shape = CircleShape, color = container, modifier = Modifier.size(72.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(36.dp))
        }
    }
}

@Composable
fun NoModelView(adbPushPath: String, importEnabled: Boolean, onImport: () -> Unit, onRescan: () -> Unit) {
    CenteredContent {
        BadgeIcon(Icons.Outlined.Memory, MaterialTheme.colorScheme.onPrimaryContainer, MaterialTheme.colorScheme.primaryContainer)
        Text(
            stringResource(R.string.no_model_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(R.string.no_model_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Button(onClick = onImport, enabled = importEnabled, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.action_import))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.no_model_adb),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.fillMaxWidth(),
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            SelectionContainer {
                Text(
                    stringResource(R.string.adb_command, adbPushPath),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
        TextButton(onClick = onRescan) {
            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.action_check_again))
        }
    }
}

@Composable
private fun elapsedSeconds(startedAtMs: Long): Long {
    val seconds by produceState((SystemClock.elapsedRealtime() - startedAtMs) / 1000, startedAtMs) {
        while (true) {
            value = (SystemClock.elapsedRealtime() - startedAtMs) / 1000
            delay(250)
        }
    }
    return seconds
}

@Composable
fun LoadingView(loading: ModelState.Loading) {
    val seconds = elapsedSeconds(loading.startedAtMs)
    CenteredContent {
        CircularProgressIndicator(Modifier.size(56.dp))
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.loading_title), style = MaterialTheme.typography.titleLarge)
        Text(
            loading.model.name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.loading_elapsed, seconds),
            style = MaterialTheme.typography.titleMedium,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            stringResource(R.string.loading_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun FailedView(message: String, onRetry: () -> Unit, onImport: () -> Unit) {
    CenteredContent {
        BadgeIcon(Icons.Outlined.ErrorOutline, MaterialTheme.colorScheme.onErrorContainer, MaterialTheme.colorScheme.errorContainer)
        Text(
            stringResource(R.string.load_failed_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        SelectionContainer {
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onImport) { Text(stringResource(R.string.action_import_short)) }
            Button(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
        }
    }
}

@Composable
fun EmptyChatView(onSuggestion: (String) -> Unit) {
    CenteredContent {
        BadgeIcon(Icons.Rounded.AutoAwesome, MaterialTheme.colorScheme.onPrimaryContainer, MaterialTheme.colorScheme.primaryContainer)
        Text(
            stringResource(R.string.empty_chat_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(R.string.empty_chat_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        stringArrayResource(R.array.suggestions).forEach { suggestion ->
            OutlinedCard(onClick = { onSuggestion(suggestion) }, modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(suggestion, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/** A slim strip under the header for work that runs next to the conversation. */
@Composable
private fun Banner(
    title: String,
    detail: String?,
    action: (@Composable () -> Unit)? = null,
    error: Boolean = false,
    progress: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Surface(color = if (error) colors.errorContainer else colors.secondaryContainer) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (detail != null) {
                        Text(detail, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
                action?.invoke()
            }
            if (progress != null) {
                Spacer(Modifier.height(8.dp))
                Box(Modifier.padding(end = 8.dp)) { progress() }
            }
        }
    }
}

@Composable
fun ImportBanner(progress: ImportProgress, onCancel: () -> Unit) {
    Banner(
        title = stringResource(R.string.importing, progress.fileName),
        detail = StatsFormatter.importProgress(progress.copiedBytes, progress.totalBytes),
        action = { TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) } },
        progress = {
            val fraction = progress.fraction
            if (fraction != null) {
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
    )
}

@Composable
fun LoadingBanner(loading: ModelState.Loading) {
    Banner(
        title = stringResource(R.string.reloading, loading.model.name),
        detail = stringResource(R.string.loading_elapsed, elapsedSeconds(loading.startedAtMs)),
        progress = { LinearProgressIndicator(Modifier.fillMaxWidth()) },
    )
}

@Composable
fun ErrorBanner(message: String, onRetry: () -> Unit) {
    Banner(
        title = stringResource(R.string.load_failed_title),
        detail = message,
        error = true,
        action = { TextButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) } },
    )
}

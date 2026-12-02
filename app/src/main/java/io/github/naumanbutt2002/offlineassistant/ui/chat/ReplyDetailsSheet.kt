package io.github.naumanbutt2002.offlineassistant.ui.chat

import android.content.ClipData
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.chat.StatsFormatter
import io.github.naumanbutt2002.offlineassistant.chat.ReplySetup
import io.github.naumanbutt2002.offlineassistant.chat.UiMessage
import io.github.naumanbutt2002.offlineassistant.llm.GenerationStats
import io.github.naumanbutt2002.offlineassistant.ui.components.SecondaryButton
import io.github.naumanbutt2002.offlineassistant.ui.theme.GroteskFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val COPIED_FEEDBACK_MS = 2_000L

/** Mockup 08: every number measured for one reply, as tiles, with "Copy numbers" and "Done". */
@Composable
internal fun ReplyDetailsSheet(
    message: UiMessage,
    stats: GenerationStats,
    setup: ReplySetup,
    deviceRamBytes: Long?,
    onDismiss: () -> Unit,
) {
    ChatSheet(onDismiss = onDismiss) { close ->
        SheetHeader(
            title = stringResource(R.string.chat_details_title),
            subtitle = stringResource(R.string.chat_details_subtitle),
            onClose = close,
        )
        DetailsGrid(message, stats, setup, deviceRamBytes)
        DetailsButtons(
            copyText = {
                ReplyFormat.copyNumbers(
                    modelName = setup.modelName,
                    modelFileName = setup.modelFileName,
                    stats = stats,
                    peakRamBytes = message.peakRamBytes,
                    deviceRamBytes = deviceRamBytes,
                    stoppedByUser = message.stoppedByUser,
                    hitTokenLimit = message.hitTokenLimit,
                    threads = setup.threads.takeIf { it > 0 },
                    contextSize = setup.contextSize.takeIf { it > 0 },
                )
            },
            onDone = close,
        )
    }
}

@Composable
private fun DetailsGrid(message: UiMessage, stats: GenerationStats, setup: ReplySetup, deviceRamBytes: Long?) {
    val primary = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TileRow(
            {
                MeasureTile(
                    label = stringResource(R.string.chat_details_first_word),
                    value = StatsFormatter.seconds(stats.timeToFirstTokenMs),
                    note = stringResource(R.string.chat_details_first_word_note),
                    valueColor = primary,
                    modifier = it,
                )
            },
            {
                MeasureTile(
                    label = stringResource(R.string.chat_details_speed),
                    value = ReplyFormat.tokensPerSecond(stats.tokensPerSecond),
                    unit = stringResource(R.string.chat_details_speed_unit),
                    note = stringResource(R.string.chat_details_speed_note),
                    valueColor = primary,
                    modifier = it,
                )
            },
        )
        TileRow(
            {
                MeasureTile(
                    label = stringResource(R.string.chat_details_prompt),
                    value = stats.promptTokens.toString(),
                    unit = pluralStringResource(R.plurals.chat_details_tokens_unit, stats.promptTokens),
                    note = if (stats.reusedTokens > 0) {
                        pluralStringResource(R.plurals.chat_details_reused, stats.reusedTokens, stats.reusedTokens)
                    } else {
                        stringResource(R.string.chat_details_none_reused)
                    },
                    modifier = it,
                )
            },
            {
                MeasureTile(
                    label = stringResource(R.string.chat_details_reply),
                    value = stats.generatedTokens.toString(),
                    unit = pluralStringResource(R.plurals.chat_details_tokens_unit, stats.generatedTokens),
                    note = stringResource(
                        when {
                            message.stoppedByUser -> R.string.chat_details_reply_stopped
                            message.hitTokenLimit -> R.string.chat_details_reply_limit
                            else -> R.string.chat_details_reply_finished
                        },
                    ),
                    modifier = it,
                )
            },
        )
        TileRow(
            {
                val peak = message.peakRamBytes?.takeIf { bytes -> bytes > 0 }
                MeasureTile(
                    label = stringResource(R.string.chat_details_memory),
                    value = peak?.let(ReplyFormat::gigabytes) ?: stringResource(R.string.chat_details_not_measured),
                    unit = if (peak != null) stringResource(R.string.chat_details_memory_unit) else null,
                    note = deviceRamBytes?.takeIf { bytes -> bytes > 0 && peak != null }
                        ?.let { bytes -> stringResource(R.string.chat_details_memory_of_device, ReplyFormat.deviceMemory(bytes)) },
                    modifier = it,
                )
            },
            {
                if (setup.threads > 0) {
                    SheetTile(it) {
                        TileLabel(stringResource(R.string.chat_details_setup))
                        Text(
                            pluralStringResource(R.plurals.chat_details_threads, setup.threads, setup.threads) +
                                "\n" + stringResource(R.string.chat_details_context, setup.contextSize),
                            style = TextStyle(fontFamily = GroteskFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
                        )
                    }
                }
            },
        )
    }
}

/** Two equal-width tiles of equal height. */
@Composable
private fun TileRow(start: @Composable (Modifier) -> Unit, end: @Composable (Modifier) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        start(Modifier.weight(1f).fillMaxHeight())
        end(Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun MeasureTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    note: String? = null,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    SheetTile(modifier) {
        TileLabel(label)
        Text(
            buildAnnotatedString {
                append(value)
                if (unit != null) {
                    append(' ')
                    withStyle(SpanStyle(fontSize = 15.sp)) { append(unit) }
                }
            },
            style = MaterialTheme.typography.headlineSmall,
            color = valueColor,
        )
        if (note != null) {
            Text(
                note,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TileLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun DetailsButtons(copyText: () -> String, onDone: () -> Unit) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    // The sheet covers the screen's snackbar, so the button itself confirms the copy.
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_FEEDBACK_MS)
            copied = false
        }
    }
    val label = stringResource(R.string.chat_copy_numbers)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SecondaryButton(
            text = if (copied) stringResource(R.string.chat_copied) else label,
            icon = if (copied) Icons.Rounded.Check else ChatIcons.Copy,
            onClick = {
                val text = copyText()
                scope.launch {
                    clipboard.setClipEntry(ClipData.newPlainText(label, text).toClipEntry())
                    copied = true
                }
            },
            modifier = Modifier.weight(1f),
        )
        InkButton(stringResource(R.string.chat_done), onClick = onDone, modifier = Modifier.weight(1f))
    }
}

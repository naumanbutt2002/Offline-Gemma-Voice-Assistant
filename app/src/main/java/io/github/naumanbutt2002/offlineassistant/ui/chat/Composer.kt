package io.github.naumanbutt2002.offlineassistant.ui.chat

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.ui.theme.AppTheme

private const val MAX_LINES = 5

/**
 * The message field in a 28 dp card with a round send button that turns into an ink stop button
 * while a reply is written, and the "can be wrong" caption. Sits above the keyboard and nav bar.
 */
@Composable
internal fun Composer(
    text: String,
    onTextChange: (String) -> Unit,
    isGenerating: Boolean,
    canSend: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val fieldEnabled = !isGenerating
    val sendEnabled = canSend && text.isNotBlank()
    val highlighted = fieldEnabled && (focused || text.isNotEmpty())
    val borderColor by animateColorAsState(
        if (highlighted) MaterialTheme.colorScheme.primary else AppTheme.colors.cardBorder,
        animationSpec = tween(150),
        label = "composerBorder",
    )
    val placeholder = stringResource(if (isGenerating) R.string.chat_message_replying else R.string.chat_message_placeholder)

    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            // safeDrawing includes the keyboard (ime) and the navigation bar.
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = AppTheme.colors.card,
            border = BorderStroke(if (highlighted) 1.5.dp else 1.dp, borderColor),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                Modifier
                    .heightIn(min = 60.dp)
                    .padding(start = 20.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    color = if (fieldEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BasicTextField(
                    value = text,
                    onValueChange = onTextChange,
                    enabled = fieldEnabled,
                    textStyle = textStyle,
                    maxLines = MAX_LINES,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    interactionSource = interactionSource,
                    modifier = Modifier
                        .weight(1f)
                        .align(Alignment.CenterVertically)
                        .padding(vertical = 6.dp)
                        // Label only while empty: on an editable node it would hide the typed text from TalkBack.
                        .semantics { if (text.isEmpty()) contentDescription = placeholder },
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (text.isEmpty()) {
                                Text(placeholder, style = textStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant), maxLines = 1)
                            }
                            innerTextField()
                        }
                    },
                )
                Crossfade(targetState = isGenerating, animationSpec = tween(150), label = "sendStop") { generating ->
                    if (generating) {
                        StopButton(onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onStop()
                        })
                    } else {
                        SendButton(enabled = sendEnabled, onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onSend()
                        })
                    }
                }
            }
        }
        Text(
            stringResource(R.string.chat_disclaimer),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SendButton(enabled: Boolean, onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(48.dp),
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        ),
    ) {
        Icon(Icons.Rounded.ArrowUpward, contentDescription = stringResource(R.string.chat_send), modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun StopButton(onClick: () -> Unit) {
    val description = stringResource(R.string.chat_stop)
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .semantics { contentDescription = description },
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
        ),
    ) {
        // Rounded square, as in the mockup: Material's Stop glyph has sharp corners.
        Box(
            Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(2.5.dp))
                .background(MaterialTheme.colorScheme.onSecondary),
        )
    }
}

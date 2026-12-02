package io.github.naumanbutt2002.offlineassistant.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.chat.Author
import io.github.naumanbutt2002.offlineassistant.chat.StatsFormatter
import io.github.naumanbutt2002.offlineassistant.chat.UiMessage

@Composable
fun MessageItem(message: UiMessage) {
    when (message.author) {
        Author.USER -> UserMessage(message.text)
        Author.ASSISTANT -> AssistantMessage(message)
    }
}

@Composable
private fun UserMessage(text: String) {
    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 4.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 48.dp)
            .wrapContentWidth(Alignment.End),
    ) {
        SelectionContainer {
            Text(
                text,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun AssistantMessage(message: UiMessage) {
    Row(Modifier.fillMaxWidth().padding(end = 24.dp), verticalAlignment = Alignment.Top) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(32.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = stringResource(R.string.assistant),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            if (message.isStreaming || message.text.isNotEmpty()) MessageBubble(message)
            val stats = message.stats
            when {
                message.error != null -> Text(
                    message.error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                )
                stats != null -> Text(
                    StatsFormatter.reply(stats, message.peakRamBytes, message.stoppedByUser, message.hitTokenLimit),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun MessageBubble(message: UiMessage) {
    Surface(
        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            if (message.isStreaming && message.text.isEmpty()) {
                TypingIndicator()
            } else {
                ReplyText(message.text, showCursor = message.isStreaming)
            }
        }
    }
}

@Composable
private fun ReplyText(text: String, showCursor: Boolean) {
    val colors = MaterialTheme.colorScheme
    val body = remember(text, colors.surfaceContainerHighest) {
        markdownToAnnotatedString(text, codeBackground = colors.surfaceContainerHighest)
    }
    val content = if (showCursor) {
        val cursorAlpha by rememberInfiniteTransition(label = "cursor").animateFloat(
            initialValue = 1f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 500), RepeatMode.Reverse),
            label = "cursorAlpha",
        )
        buildAnnotatedString {
            append(body)
            withStyle(SpanStyle(color = colors.primary.copy(alpha = cursorAlpha))) { append(" ▍") }
        }
    } else {
        body
    }
    SelectionContainer {
        Text(content, style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
    }
}

@Composable
private fun TypingIndicator() {
    val description = stringResource(R.string.typing)
    val transition = rememberInfiniteTransition(label = "typing")
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(vertical = 8.dp)
            .semantics { contentDescription = description },
    ) {
        repeat(3) { index ->
            val dotAlpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 450, delayMillis = index * 150),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "dot$index",
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(8.dp).alpha(dotAlpha),
            ) {}
        }
    }
}

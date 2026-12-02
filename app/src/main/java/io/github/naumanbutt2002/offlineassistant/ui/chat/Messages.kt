package io.github.naumanbutt2002.offlineassistant.ui.chat

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.chat.Author
import io.github.naumanbutt2002.offlineassistant.chat.UiMessage
import io.github.naumanbutt2002.offlineassistant.ui.components.BrandMark
import io.github.naumanbutt2002.offlineassistant.ui.markdownToAnnotatedString
import io.github.naumanbutt2002.offlineassistant.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** Scroll offset past the last item's top: the list clamps it to "bottom of the last item at the bottom". */
private const val END_OFFSET = 1_000_000
private const val LIVE_SPEED_REFRESH_MS = 500L
private const val CURSOR_ID = "cursor"

/** Still counts as "at the latest message" this close to the end (a token or two of growth). */
private val FOLLOW_SLACK = 48.dp

/**
 * The conversation, oldest first and anchored to the bottom. While the reader is at the end the list
 * follows a growing reply; once they scroll up it stays put and offers a "jump to latest" button.
 * Sending (a new last message) always returns to the end.
 */
@Composable
internal fun MessageList(
    messages: List<UiMessage>,
    modelName: String,
    isGenerating: Boolean,
    reducedMotion: Boolean,
    onCopy: (UiMessage) -> Unit,
    onRetry: (UiMessage) -> Unit,
    onShowDetails: (UiMessage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var follow by rememberSaveable { mutableStateOf(true) }
    var followedLastId by rememberSaveable { mutableStateOf<Long?>(null) }
    val currentMessages by rememberUpdatedState(messages)
    val slackPx = with(LocalDensity.current) { FOLLOW_SLACK.toPx() }

    // Follow: new last message, more reply text, the stats row appearing, or the keyboard resizing the list.
    LaunchedEffect(listState) {
        snapshotFlow {
            val last = currentMessages.lastOrNull()
            FollowKey(
                count = currentMessages.size,
                lastId = last?.id,
                lastLength = last?.text?.length ?: 0,
                lastDone = last?.isStreaming == false,
                viewportHeight = listState.layoutInfo.viewportSize.height,
            )
        }.collect { key ->
            if (key.lastId != followedLastId) {
                followedLastId = key.lastId
                follow = true
            }
            if (follow && key.count > 0 && !listState.isScrollInProgress) {
                listState.requestScrollToItem(key.count - 1, END_OFFSET)
            }
        }
    }
    // A drag by the reader stops following; where the scroll comes to rest decides whether to resume.
    LaunchedEffect(listState) {
        var dragged = false
        launch {
            listState.interactionSource.interactions.collect { interaction ->
                if (interaction is DragInteraction.Start) {
                    dragged = true
                    follow = false
                }
            }
        }
        snapshotFlow { listState.isScrollInProgress }.collectLatest { scrolling ->
            if (!scrolling && dragged) {
                dragged = false
                follow = listState.distanceToEnd() <= slackPx
            }
        }
    }
    val showJump by remember { derivedStateOf { !follow && listState.canScrollForward } }
    val latestId = messages.lastOrNull()?.id

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.Bottom),
        ) {
            items(messages, key = { it.id }, contentType = { it.author }) { message ->
                val itemModifier = Modifier.animateItem(fadeInSpec = tween(200), placementSpec = null, fadeOutSpec = null)
                when (message.author) {
                    Author.USER -> UserMessage(message.text, itemModifier)
                    Author.ASSISTANT -> {
                        val isLatest = message.id == latestId
                        AssistantMessage(
                            message = message,
                            modelName = message.setup?.modelName ?: modelName,
                            isLatest = isLatest,
                            canRetry = isLatest && !isGenerating,
                            reducedMotion = reducedMotion,
                            onCopy = { onCopy(message) },
                            onRetry = { onRetry(message) },
                            onShowDetails = { onShowDetails(message) },
                            modifier = itemModifier,
                        )
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = showJump,
            enter = fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.8f),
            exit = fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.8f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
        ) {
            Surface(
                onClick = {
                    follow = true
                    scope.launch {
                        val lastIndex = currentMessages.lastIndex
                        if (lastIndex < 0) return@launch
                        if (!reducedMotion) listState.animateScrollToItem(lastIndex)
                        listState.requestScrollToItem(lastIndex, END_OFFSET)
                    }
                },
                shape = CircleShape,
                color = AppTheme.colors.card,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, AppTheme.colors.cardBorder),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.ArrowDownward,
                        contentDescription = stringResource(R.string.chat_jump_to_latest),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

private data class FollowKey(
    val count: Int,
    val lastId: Long?,
    val lastLength: Int,
    val lastDone: Boolean,
    val viewportHeight: Int,
)

/** Pixels between the end of the content and the bottom of the viewport; large if the last item is off screen. */
private fun LazyListState.distanceToEnd(): Float {
    val info = layoutInfo
    val last = info.visibleItemsInfo.lastOrNull() ?: return 0f
    if (last.index < info.totalItemsCount - 1) return Float.MAX_VALUE
    val contentEnd = last.offset + last.size
    val viewportEnd = info.viewportEndOffset - info.afterContentPadding
    return (contentEnd - viewportEnd).coerceAtLeast(0).toFloat()
}

/** Right-aligned bubble, at most 80 % of the width, with the small corner bottom-end (mockups 06, 07). */
@Composable
private fun UserMessage(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Box(Modifier.fillMaxWidth(0.8f), contentAlignment = Alignment.CenterEnd) {
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 6.dp, bottomStart = 20.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                SelectionContainer {
                    Text(
                        text,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 16.sp,
                            lineHeight = if (text.hasDevanagari()) 1.6.em else 1.45.em,
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}

/** Full-width reply without a bubble: label row, text, then the stats line or the error (mockups 06, 07, 10). */
@Composable
private fun AssistantMessage(
    message: UiMessage,
    modelName: String,
    isLatest: Boolean,
    canRetry: Boolean,
    reducedMotion: Boolean,
    onCopy: () -> Unit,
    onRetry: () -> Unit,
    onShowDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BrandMark(size = 22.dp)
            Text(
                modelName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = inkSoft(),
            )
            if (message.isStreaming) LiveSpeedPill(message.liveTokens, message.firstTokenAtMs)
        }
        when {
            message.isStreaming && message.text.isEmpty() -> TypingIndicator(reducedMotion)
            message.text.isNotEmpty() -> ReplyText(message.text, showCursor = message.isStreaming, reducedMotion = reducedMotion)
            message.error == null -> Text(
                stringResource(if (message.stoppedByUser) R.string.chat_reply_empty_stopped else R.string.chat_reply_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val stats = message.stats
        when {
            message.isStreaming -> Unit
            message.error != null -> ReplyError(message.error, canRetry, onRetry)
            stats != null -> {
                val note = when {
                    message.stoppedByUser -> stringResource(R.string.chat_stats_stopped)
                    message.hitTokenLimit -> stringResource(R.string.chat_stats_token_limit)
                    else -> null
                }
                ReplyActions(
                    statsLine = ReplyFormat.statsLine(stats, message.peakRamBytes, note),
                    showActions = isLatest && canRetry,
                    onCopy = onCopy,
                    onRetry = onRetry,
                    onShowDetails = onShowDetails,
                )
            }
        }
    }
}

/** Markdown reply text; while streaming, a teal block cursor follows the last character. */
@Composable
private fun ReplyText(text: String, showCursor: Boolean, reducedMotion: Boolean) {
    val codeBackground = MaterialTheme.colorScheme.surfaceContainerHighest
    val body = remember(text, codeBackground) { markdownToAnnotatedString(text, codeBackground) }
    val content = if (showCursor) {
        remember(body) {
            buildAnnotatedString {
                append(body)
                // Zero-width space: copying while streaming adds nothing visible.
                appendInlineContent(CURSOR_ID, "​")
            }
        }
    } else {
        body
    }
    val inlineContent = if (showCursor) {
        mapOf(
            CURSOR_ID to InlineTextContent(
                Placeholder(width = 0.73.em, height = 1.1.em, placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter),
            ) { BlinkingCursor(reducedMotion) },
        )
    } else {
        emptyMap()
    }
    SelectionContainer {
        Text(
            content,
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = if (text.hasDevanagari()) 1.75.em else 1.55.em),
            color = MaterialTheme.colorScheme.onSurface,
            inlineContent = inlineContent,
        )
    }
}

/** 9 × 18 teal block (3 dp gap before it) that blinks; steady when the system turns animations off. */
@Composable
private fun BlinkingCursor(reducedMotion: Boolean) {
    val color = MaterialTheme.colorScheme.primary
    val alpha = if (reducedMotion) {
        null
    } else {
        rememberInfiniteTransition(label = "cursor").animateFloat(
            initialValue = 1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                keyframes {
                    durationMillis = 1060
                    1f at 0
                    1f at 529
                    0f at 530
                    0f at 1059
                },
            ),
            label = "cursorAlpha",
        )
    }
    Box(
        Modifier
            .fillMaxSize()
            .padding(start = 3.dp)
            .graphicsLayer { this.alpha = alpha?.value ?: 1f }
            .clip(RoundedCornerShape(2.dp))
            .background(color),
    )
}

/** Three dots before the first word. Static when animations are off. */
@Composable
private fun TypingIndicator(reducedMotion: Boolean) {
    val description = stringResource(R.string.chat_typing)
    val dotColor = MaterialTheme.colorScheme.onSurfaceVariant
    val transition = if (reducedMotion) null else rememberInfiniteTransition(label = "typing")
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .heightIn(min = 26.dp)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        repeat(3) { index ->
            val dotAlpha = transition?.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 450, delayMillis = index * 150),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "dot$index",
            )
            Box(
                Modifier
                    .size(8.dp)
                    .graphicsLayer { alpha = dotAlpha?.value ?: 0.6f }
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
    }
}

/**
 * Saffron pill with the live writing speed, refreshed twice a second from the pieces received so far.
 * Nothing until there is enough to measure. Not a live region: TalkBack reads it only when focused.
 */
@Composable
private fun LiveSpeedPill(liveTokens: Int, firstTokenAtMs: Long?) {
    val tokens by rememberUpdatedState(liveTokens)
    val firstAt by rememberUpdatedState(firstTokenAtMs)
    val rate by produceState<Double?>(initialValue = null) {
        while (true) {
            value = ReplyFormat.liveTokensPerSecond(tokens, firstAt, SystemClock.elapsedRealtime())
            delay(LIVE_SPEED_REFRESH_MS)
        }
    }
    val current = rate ?: return
    val formatted = ReplyFormat.tokensPerSecond(current)
    val description = stringResource(R.string.chat_live_speed_description, formatted)
    Row(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .padding(horizontal = 9.dp, vertical = 3.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiary),
        )
        Text(
            stringResource(R.string.chat_live_speed, formatted),
            style = AppTheme.mono.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
            color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
    }
}

/**
 * Copy and Try again (latest finished reply only), then the quiet stats line that opens Reply
 * details. Outdented 10 dp so the icons' ripples line up with the text edge, as in the mockup.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReplyActions(
    statsLine: String,
    showActions: Boolean,
    onCopy: () -> Unit,
    onRetry: () -> Unit,
    onShowDetails: () -> Unit,
) {
    val detailsLabel = stringResource(R.string.chat_reply_details)
    FlowRow(
        Modifier.outdentStart(10.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (showActions) {
            ReplyIconButton(ChatIcons.Copy, stringResource(R.string.chat_copy_reply), onCopy)
            ReplyIconButton(ChatIcons.Retry, stringResource(R.string.chat_try_again), onRetry)
        }
        TextButton(
            onClick = onShowDetails,
            modifier = Modifier
                .heightIn(min = if (showActions) 44.dp else 40.dp)
                .semantics { contentDescription = "$detailsLabel. $statsLine" },
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 10.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
        ) {
            Text(statsLine, style = AppTheme.mono)
            if (showActions) {
                Spacer(Modifier.width(6.dp))
                Icon(ChatIcons.Info, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun ReplyIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(44.dp),
        colors = IconButtonDefaults.iconButtonColors(contentColor = inkSoft()),
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun ReplyError(error: String, canRetry: Boolean, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(error, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        if (canRetry) {
            TextButton(
                onClick = onRetry,
                modifier = Modifier.outdentStart(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
            ) {
                Icon(ChatIcons.Retry, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.chat_try_again), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Secondary ink between onSurface and onSurfaceVariant (#3D4146 light, #C4C8CD dark in the mockups). */
@Composable
private fun inkSoft(): Color = lerp(MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.onSurfaceVariant, 0.5f)

/** Like a negative start margin: takes [amount] more width and starts that much earlier (mirrored in RTL). */
private fun Modifier.outdentStart(amount: Dp): Modifier = layout { measurable, constraints ->
    val px = amount.roundToPx()
    val widened = if (constraints.hasBoundedWidth) constraints.copy(maxWidth = constraints.maxWidth + px) else constraints
    val placeable = measurable.measure(widened)
    val width = (placeable.width - px).coerceAtLeast(0)
    layout(width, placeable.height) { placeable.placeRelative(-px, 0) }
}

/** Devanagari needs taller lines than Latin text (mockup 10 uses 1.6–1.75). */
private fun String.hasDevanagari(): Boolean = any { it in 'ऀ'..'ॿ' }

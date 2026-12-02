package io.github.naumanbutt2002.offlineassistant.ui.chat

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.ui.theme.AppTheme

private data class Suggestion(
    @param:StringRes val label: Int,
    @param:StringRes val text: Int,
    @param:StringRes val prompt: Int,
    val languageTag: String? = null,
)

private val SUGGESTIONS = listOf(
    Suggestion(R.string.chat_suggestion_explain_label, R.string.chat_suggestion_explain_text, R.string.chat_suggestion_explain_prompt),
    Suggestion(R.string.chat_suggestion_write_label, R.string.chat_suggestion_write_text, R.string.chat_suggestion_write_prompt),
    Suggestion(R.string.chat_suggestion_tips_label, R.string.chat_suggestion_tips_text, R.string.chat_suggestion_tips_prompt),
    Suggestion(R.string.chat_suggestion_hindi_label, R.string.chat_suggestion_hindi_text, R.string.chat_suggestion_hindi_prompt, "hi"),
)

/**
 * Mockup 05: heading and a 2 × 2 grid of suggestions anchored to the bottom, just above the
 * composer. Scrolls when a large font makes it taller than the screen.
 */
@Composable
internal fun EmptyChat(enabled: Boolean, onSuggestion: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxSize()
            // The scroll keeps fillMaxSize's minimum height, so Bottom still anchors short content.
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp, alignment = Alignment.Bottom),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.chat_empty_title),
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.chat_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SUGGESTIONS.chunked(2).forEach { row ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    row.forEach { suggestion ->
                        val prompt = stringResource(suggestion.prompt)
                        SuggestionCard(
                            suggestion = suggestion,
                            enabled = enabled,
                            onClick = { onSuggestion(prompt) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionCard(suggestion: Suggestion, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val locale = suggestion.languageTag?.let { LocaleList(it) }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 92.dp),
        shape = MaterialTheme.shapes.medium,
        color = AppTheme.colors.card,
        border = BorderStroke(1.dp, AppTheme.colors.cardBorder),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(suggestion.label),
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, lineHeight = 16.sp, localeList = locale),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                stringResource(suggestion.text),
                style = MaterialTheme.typography.bodyMedium.copy(
                    lineHeight = if (locale != null) 22.5.sp else 20.sp,
                    localeList = locale,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

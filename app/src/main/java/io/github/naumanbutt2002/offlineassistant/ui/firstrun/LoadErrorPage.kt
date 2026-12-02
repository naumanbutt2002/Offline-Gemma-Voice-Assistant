package io.github.naumanbutt2002.offlineassistant.ui.firstrun

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.chat.ModelState
import io.github.naumanbutt2002.offlineassistant.ui.components.PrimaryButton
import io.github.naumanbutt2002.offlineassistant.ui.components.SecondaryButton
import io.github.naumanbutt2002.offlineassistant.ui.components.SectionHeader
import io.github.naumanbutt2002.offlineassistant.ui.theme.AppTheme

/** Context sizes at or below this have nothing smaller to offer, so the quick retry is hidden. */
private const val SMALLEST_USEFUL_CONTEXT = 1024

/** 04 · llama.cpp refused the file or ran out of memory. */
@Composable
internal fun LoadErrorPage(
    failed: ModelState.Failed,
    contextSize: Int,
    onRetry: () -> Unit,
    onUseContextSize: (Int) -> Unit,
    onChooseFile: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val smaller = smallerContextSizes(contextSize)
    val quickRetryContext = nextSmallerContextSize(contextSize)?.takeIf { contextSize > SMALLEST_USEFUL_CONTEXT }

    FirstRunPageColumn {
        BrandRow(
            // Settings sits up here so the three actions below stay as designed.
            // The 48 dp target overhangs a 32 dp slot, so the row keeps the mark's height as in the mockup.
            trailing = {
                Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    IconButton(onClick = onOpenSettings, modifier = Modifier.requiredSize(48.dp)) {
                        Icon(
                            Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.firstrun_settings),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
        )
        Spacer(Modifier.height(48.dp))

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.errorContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                stringResource(R.string.firstrun_error_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                // Announced when a load in progress turns into this page.
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
            )
            Surface(
                color = AppTheme.colors.card,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, AppTheme.colors.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SelectionContainer {
                    Text(
                        failed.message,
                        style = AppTheme.mono.copy(fontSize = 12.5.sp, lineHeight = 19.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader(stringResource(R.string.firstrun_error_tips))
            val tips = buildList {
                add(stringResource(R.string.firstrun_tip_memory))
                when (smaller.size) {
                    0 -> Unit
                    1 -> add(stringResource(R.string.firstrun_tip_context_one, smaller[0]))
                    else -> add(stringResource(R.string.firstrun_tip_context_two, smaller[0], smaller[1]))
                }
                add(stringResource(R.string.firstrun_tip_file))
            }
            tips.forEachIndexed { index, tip -> TipRow(index + 1, tip) }
        }

        // margin-top: auto in the mockup: actions sit at the bottom when there is room.
        FlexibleGap(min = 24.dp)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(
                text = stringResource(R.string.firstrun_error_retry),
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth(),
            )
            if (quickRetryContext != null) {
                SecondaryButton(
                    text = stringResource(R.string.firstrun_error_smaller_context, quickRetryContext),
                    onClick = { onUseContextSize(quickRetryContext) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            TextButton(
                onClick = onChooseFile,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
            ) {
                Text(
                    stringResource(R.string.firstrun_error_choose_file),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }
}

@Composable
private fun TipRow(number: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            number.toString(),
            style = AppTheme.mono.copy(fontSize = 15.sp, lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

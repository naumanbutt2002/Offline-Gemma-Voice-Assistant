package io.github.naumanbutt2002.offlineassistant.ui.firstrun

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.chat.ImportProgress
import io.github.naumanbutt2002.offlineassistant.chat.StatsFormatter
import io.github.naumanbutt2002.offlineassistant.ui.components.AppCard
import io.github.naumanbutt2002.offlineassistant.ui.components.AppProgressBar
import io.github.naumanbutt2002.offlineassistant.ui.components.PrivacyNote
import io.github.naumanbutt2002.offlineassistant.ui.components.SecondaryButton
import io.github.naumanbutt2002.offlineassistant.ui.theme.AppTheme

private val SectionGap = 28.dp

/** 02 · Copying the picked file into private storage; the model loads right after. */
@Composable
internal fun ImportingPage(progress: ImportProgress, onCancel: () -> Unit) {
    FirstRunPageColumn {
        BrandRow()
        FlexibleGap(min = SectionGap)

        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .size(72.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.FileDownload,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(Modifier.height(SectionGap))

        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.firstrun_importing_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                progress.fileName,
                style = AppTheme.mono.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                // Long names keep their start and the ".gguf" end.
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis,
            )
        }
        Spacer(Modifier.height(SectionGap))

        ImportProgressCard(progress)
        Spacer(Modifier.height(SectionGap))

        SecondaryButton(
            text = stringResource(R.string.firstrun_importing_cancel),
            onClick = onCancel,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )

        FlexibleGap(min = SectionGap)
        PrivacyNote(
            AnnotatedString(stringResource(R.string.firstrun_importing_privacy)),
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun ImportProgressCard(progress: ImportProgress) {
    val percent = importPercent(progress)
    val progressLabel = stringResource(R.string.firstrun_importing_progress)
    AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp), verticalSpacing = 12.dp) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (percent != null) {
                Text(
                    stringResource(R.string.firstrun_importing_percent, percent),
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, lineHeight = 36.sp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            Text(
                if (progress.totalBytes > 0) {
                    stringResource(
                        R.string.firstrun_importing_amount,
                        StatsFormatter.fileSize(progress.copiedBytes),
                        StatsFormatter.fileSize(progress.totalBytes),
                    )
                } else {
                    StatsFormatter.fileSize(progress.copiedBytes)
                },
                style = AppTheme.mono.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = if (percent != null) TextAlign.End else TextAlign.Start,
                modifier = Modifier
                    .weight(1f)
                    .alignByBaseline(),
            )
        }
        // The indicator reports its own range (progressBarRangeInfo); this names it for TalkBack.
        AppProgressBar(progress.fraction, Modifier.semantics { contentDescription = progressLabel })
        Text(
            stringResource(R.string.firstrun_importing_body),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 21.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

package io.github.naumanbutt2002.offlineassistant.ui.firstrun

import android.content.ClipData
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.ui.components.AppCard
import io.github.naumanbutt2002.offlineassistant.ui.components.PrimaryButton
import io.github.naumanbutt2002.offlineassistant.ui.components.PrivacyNote
import io.github.naumanbutt2002.offlineassistant.ui.components.SectionHeader
import io.github.naumanbutt2002.offlineassistant.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 01 · No model yet: what the app is, the recommended file, the picker, and the adb folder. */
@Composable
internal fun WelcomePage(
    adbPushPath: String,
    animationsEnabled: Boolean,
    onChooseFile: () -> Unit,
    onMessage: (String) -> Unit,
) {
    FirstRunPageColumn {
        BrandRow()
        Spacer(Modifier.height(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.firstrun_welcome_title),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.firstrun_welcome_body),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(20.dp))
        RecommendedModelCard(onChooseFile)
        Spacer(Modifier.height(20.dp))
        DeveloperSection(adbPushPath, animationsEnabled, onMessage)
        // margin-top: auto in the mockup: the note sits at the bottom when there is room.
        FlexibleGap(min = 20.dp)
        PrivacyNote(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)) {
                    append(stringResource(R.string.firstrun_privacy_lead))
                }
                append(' ')
                append(stringResource(R.string.firstrun_privacy_rest))
            },
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun RecommendedModelCard(onChooseFile: () -> Unit) {
    AppCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
        SectionHeader(stringResource(R.string.firstrun_recommended_label), color = MaterialTheme.colorScheme.primary)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.firstrun_recommended_name),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 26.sp),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                stringResource(R.string.firstrun_recommended_file),
                style = AppTheme.mono,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            stringResource(R.string.firstrun_recommended_body),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 21.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PrimaryButton(
            text = stringResource(R.string.firstrun_choose_file),
            onClick = onChooseFile,
            icon = Icons.Outlined.UploadFile,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** "For developers: adb push": collapsible, shows the folder the app rescans on every resume. */
@Composable
private fun DeveloperSection(adbPushPath: String, animationsEnabled: Boolean, onMessage: (String) -> Unit) {
    // Collapsed by default: most people pick a file; developers find the folder one tap away.
    var expanded by rememberSaveable { mutableStateOf(false) }
    val stateText = stringResource(if (expanded) R.string.firstrun_dev_expanded else R.string.firstrun_dev_collapsed)
    val actionLabel = stringResource(if (expanded) R.string.firstrun_dev_collapse else R.string.firstrun_dev_expand)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(6.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Button, onClickLabel = actionLabel) { expanded = !expanded }
                    .semantics { stateDescription = stateText }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Terminal, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(
                    stringResource(R.string.firstrun_dev_title),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = if (animationsEnabled) fadeIn(tween(200)) + expandVertically(tween(200)) else fadeIn(tween(0)),
                exit = if (animationsEnabled) fadeOut(tween(150)) + shrinkVertically(tween(150)) else fadeOut(tween(0)),
            ) {
                AdbPathBox(adbPushPath, onMessage, Modifier.padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 8.dp))
            }
        }
    }
}

@Composable
private fun AdbPathBox(adbPushPath: String, onMessage: (String) -> Unit, modifier: Modifier = Modifier) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }
    val copiedText = stringResource(R.string.firstrun_path_copied)
    val clipLabel = stringResource(R.string.firstrun_dev_title)
    LaunchedEffect(copied) {
        if (copied) {
            delay(2_000)
            copied = false
        }
    }

    Surface(
        color = AppTheme.colors.card,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, AppTheme.colors.cardBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(start = 14.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SelectionContainer(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(
                    adbPushPath,
                    style = AppTheme.mono.copy(fontSize = 11.5.sp, lineHeight = 17.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(
                onClick = {
                    scope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(clipLabel, adbPushPath)))
                        copied = true
                        // Android 13+ confirms clipboard writes itself; older versions get a snackbar.
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) onMessage(copiedText)
                    }
                },
                colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.primary),
            ) {
                AnimatedContent(
                    targetState = copied,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(150)) },
                    label = "copyIcon",
                ) { isCopied ->
                    Icon(
                        if (isCopied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(
                            if (isCopied) R.string.firstrun_path_copied else R.string.firstrun_copy_path,
                        ),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

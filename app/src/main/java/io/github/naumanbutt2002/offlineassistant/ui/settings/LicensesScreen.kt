package io.github.naumanbutt2002.offlineassistant.ui.settings

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/** Licence text per asset path; a null value means the file could not be read. */
private typealias LicenseTexts = Map<String, String?>

/** The open-source projects bundled in the APK, each expandable to its full licence text. */
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()
    val scrolled by remember { derivedStateOf { scrollState.value > 0 } }
    val noBrowser = stringResource(R.string.prefs_no_browser, OpenSourceLicenses.GEMMA_TERMS_URL)

    // About 15 KB in all, read once off the main thread.
    val texts by produceState<LicenseTexts?>(initialValue = null, context) {
        value = withContext(Dispatchers.IO) { readLicenseTexts(context.applicationContext) }
    }
    var expandedPath by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = { SettingsTopBar(stringResource(R.string.prefs_licences_title), onBack, scrolled = scrolled) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier
                    .widthIn(max = SettingsMaxWidth)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                Text(
                    stringResource(R.string.prefs_licences_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                SettingsSection(stringResource(R.string.prefs_licences_section_app)) {
                    OpenSourceLicenses.entries.forEachIndexed { index, entry ->
                        if (index > 0) CardDivider()
                        LicenseItem(
                            entry = entry,
                            texts = texts,
                            expanded = expandedPath == entry.assetPath,
                            onToggle = { expandedPath = if (expandedPath == entry.assetPath) null else entry.assetPath },
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSection(stringResource(R.string.prefs_licences_section_model)) {
                        CardRow(
                            onClick = {
                                if (!context.openInBrowser(OpenSourceLicenses.GEMMA_TERMS_URL)) {
                                    scope.launch { snackbarHostState.showSnackbar(noBrowser) }
                                }
                            },
                            onClickLabel = stringResource(R.string.prefs_open_in_browser),
                            minHeight = 64.dp,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                ItemTitle(stringResource(R.string.prefs_gemma_title))
                                HelperText(stringResource(R.string.prefs_gemma_terms))
                            }
                            Icon(
                                Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    HelperText(stringResource(R.string.prefs_gemma_note), Modifier.padding(horizontal = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun ItemTitle(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun LicenseItem(entry: LicenseEntry, texts: LicenseTexts?, expanded: Boolean, onToggle: () -> Unit) {
    val stateLabel = stringResource(if (expanded) R.string.prefs_expanded else R.string.prefs_collapsed)
    Column(Modifier.fillMaxWidth()) {
        CardRow(
            onClick = onToggle,
            onClickLabel = stringResource(if (expanded) R.string.prefs_licence_hide else R.string.prefs_licence_show),
            minHeight = 64.dp,
            modifier = Modifier.semantics { stateDescription = stateLabel },
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ItemTitle(entry.name)
                HelperText(ModelLabels.joinParts(stringResource(entry.purpose), entry.licence))
            }
            Icon(
                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Surface(
                color = AppTheme.colors.track,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = RowPadding, end = RowPadding, bottom = 12.dp),
            ) {
                val body = when {
                    texts == null -> stringResource(R.string.prefs_licence_loading)
                    else -> texts[entry.assetPath] ?: stringResource(R.string.prefs_licence_error)
                }
                SelectionContainer {
                    Text(
                        body,
                        style = AppTheme.mono.copy(fontSize = 11.5.sp, lineHeight = 17.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
    }
}

/** Blocking; call on [Dispatchers.IO]. */
private fun readLicenseTexts(context: Context): LicenseTexts =
    OpenSourceLicenses.entries.associate { entry ->
        entry.assetPath to try {
            context.assets.open(entry.assetPath).bufferedReader().use { LicenseText.reflow(it.readText()) }
        } catch (_: IOException) {
            null
        }
    }

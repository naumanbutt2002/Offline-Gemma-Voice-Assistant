package io.github.naumanbutt2002.offlineassistant.ui.firstrun

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.ui.components.BrandMark

/** Screen margin from the design system; every first-run page uses it. */
internal val ScreenMargin = 20.dp

/** Widest the content gets on tablets and in landscape, so lines stay readable. */
private val MaxContentWidth = 520.dp

/**
 * Full-height, scrollable page column. Content that does not fit (360 dp wide, 200% font) scrolls
 * instead of being clipped; when it fits, the column is exactly the viewport tall, so
 * `Spacer(Modifier.weight(1f))` still pushes footers to the bottom as in the mockups.
 */
@Composable
internal fun FirstRunPageColumn(
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = MaxContentWidth)
                .fillMaxSize()
                // verticalScroll keeps the viewport height as the minimum, so weights split the spare room.
                .verticalScroll(rememberScrollState())
                .padding(start = ScreenMargin, end = ScreenMargin, top = 24.dp, bottom = 28.dp),
            horizontalAlignment = horizontalAlignment,
            content = content,
        )
    }
}

/** Top-left mark and app name; [trailing] sits at the far end (the error page puts Settings there). */
@Composable
internal fun BrandRow(modifier: Modifier = Modifier, trailing: (@Composable RowScope.() -> Unit)? = null) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .heightIn(min = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandMark(size = 32.dp)
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = trailing != null),
        )
        if (trailing != null) trailing()
    }
}

/** Flexible gap: shares the room left over on tall screens, collapses to [min] when content scrolls. */
@Composable
internal fun ColumnScope.FlexibleGap(min: Dp = 0.dp, weight: Float = 1f) {
    // Two spacers: a weighted child gets 0 when the content overflows, whatever its own minimum.
    if (min > 0.dp) Spacer(Modifier.height(min))
    Spacer(Modifier.weight(weight))
}

/**
 * False when the system animator duration scale is 0 ("Remove animations" in accessibility, or
 * animations off in developer options). Finite Compose animations already jump to their end then;
 * this also stops endless ones (the indeterminate ring) and skips enter transitions outright.
 * Re-read on every resume, since the setting can change while the app is in the background.
 */
@Composable
internal fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(animationsEnabled(context)) }
    LifecycleResumeEffect(context) {
        enabled = animationsEnabled(context)
        onPauseOrDispose {}
    }
    return enabled
}

private fun animationsEnabled(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f

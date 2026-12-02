package io.github.naumanbutt2002.offlineassistant.ui.firstrun

import android.os.SystemClock
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.naumanbutt2002.offlineassistant.R
import io.github.naumanbutt2002.offlineassistant.chat.ModelState
import io.github.naumanbutt2002.offlineassistant.chat.StatsFormatter
import io.github.naumanbutt2002.offlineassistant.chat.displayName
import io.github.naumanbutt2002.offlineassistant.ui.components.AppCard
import io.github.naumanbutt2002.offlineassistant.ui.components.BrandMark
import io.github.naumanbutt2002.offlineassistant.ui.theme.AppTheme
import kotlinx.coroutines.delay

private val RingSize = 112.dp
private val RingStroke = 6.dp

/**
 * 03 · llama.cpp is reading the weights. [threads] is the CPU thread count the context will use,
 * or null while "Auto" has not been resolved yet.
 */
@Composable
internal fun LoadingPage(loading: ModelState.Loading, threads: Int?, animationsEnabled: Boolean) {
    val percent = loadPercent(loading.progress)
    val steps = loadingSteps(loading.progress)
    val size = StatsFormatter.fileSize(loading.model.sizeBytes)

    FirstRunPageColumn(horizontalAlignment = Alignment.CenterHorizontally) {
        FlexibleGap(min = 8.dp)
        LoadingRing(loading.progress, animationsEnabled)
        Spacer(Modifier.height(32.dp))

        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                stringResource(R.string.firstrun_loading_title, loading.model.displayName),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            LoadingStatusLine(percent, loading.startedAtMs)
            Text(
                stringResource(R.string.firstrun_loading_body, size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 290.dp),
            )
        }
        Spacer(Modifier.height(32.dp))

        AppCard(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
            verticalSpacing = 0.dp,
        ) {
            val divider = MaterialTheme.colorScheme.surfaceContainerHigh
            StepRow(steps.fileFound, stringResource(R.string.firstrun_step_file_found), trailing = size, animationsEnabled)
            HorizontalDivider(color = divider)
            StepRow(
                steps.weights,
                stringResource(R.string.firstrun_step_weights),
                trailing = percent?.let { stringResource(R.string.firstrun_step_percent, it) },
                animationsEnabled,
            )
            HorizontalDivider(color = divider)
            StepRow(
                steps.threads,
                if (threads != null) {
                    pluralStringResource(R.plurals.firstrun_step_threads, threads, threads)
                } else {
                    stringResource(R.string.firstrun_step_threads_auto)
                },
                trailing = null,
                animationsEnabled,
            )
        }

        FlexibleGap(min = 28.dp)
        Text(
            stringResource(R.string.firstrun_loading_footnote),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** `64% · 3.2 s`, ticking. Kept in its own scope so only this line recomposes ten times a second. */
@Composable
private fun LoadingStatusLine(percent: Int?, startedAtMs: Long) {
    val elapsedMs by produceState(SystemClock.elapsedRealtime() - startedAtMs, startedAtMs) {
        while (true) {
            value = SystemClock.elapsedRealtime() - startedAtMs
            delay(100)
        }
    }
    val elapsed = formatElapsed(elapsedMs)
    Text(
        if (percent != null) {
            stringResource(R.string.firstrun_loading_status, percent, elapsed)
        } else {
            stringResource(R.string.firstrun_loading_status_starting, elapsed)
        },
        style = AppTheme.mono.copy(fontSize = 13.sp, lineHeight = 18.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

/**
 * Ring around the brand mark: determinate once llama.cpp reports progress, a turning quarter arc
 * before that. With animations off the quarter arc stands still.
 */
@Composable
private fun LoadingRing(progress: Float?, animationsEnabled: Boolean) {
    val label = stringResource(R.string.firstrun_loading_progress)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val arcColor = MaterialTheme.colorScheme.primary
    val sweep by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f) * 360f,
        animationSpec = tween(250),
        label = "ringSweep",
    )
    val rotation: State<Float> = if (progress == null && animationsEnabled) {
        rememberInfiniteTransition(label = "ringSpin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(1_100, easing = LinearEasing)),
            label = "ringRotation",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Box(
        Modifier
            .size(RingSize)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = if (progress == null) {
                    ProgressBarRangeInfo.Indeterminate
                } else {
                    ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(RingSize)) {
            val strokePx = RingStroke.toPx()
            // Stroke centred 6 dp in from the edge: radius 50 in a 112 box, as in the mockup.
            val inset = strokePx
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            drawCircle(trackColor, radius = arcSize.minDimension / 2, style = Stroke(strokePx))
            if (progress == null) {
                drawArc(
                    arcColor,
                    startAngle = -90f + rotation.value,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(strokePx, cap = StrokeCap.Round),
                )
            } else if (sweep > 0f) {
                drawArc(
                    arcColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(strokePx, cap = StrokeCap.Round),
                )
            }
        }
        BrandMark(size = 56.dp)
    }
}

@Composable
private fun StepRow(state: StepState, label: String, trailing: String?, animationsEnabled: Boolean) {
    val stateText = stringResource(
        when (state) {
            StepState.DONE -> R.string.firstrun_step_done
            StepState.ACTIVE -> R.string.firstrun_step_active
            StepState.PENDING -> R.string.firstrun_step_pending
        },
    )
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(vertical = 10.dp)
            .semantics(mergeDescendants = true) { stateDescription = stateText },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            when (state) {
                StepState.DONE -> Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                StepState.ACTIVE -> ActiveDot(animationsEnabled)
                StepState.PENDING -> Box(
                    Modifier
                        .size(10.dp)
                        .border(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), CircleShape),
                )
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (state == StepState.ACTIVE) FontWeight.Medium else FontWeight.Normal,
            ),
            color = if (state == StepState.PENDING) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Text(trailing, style = AppTheme.mono, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Saffron marks the one live step; it breathes gently unless animations are off. */
@Composable
private fun ActiveDot(animationsEnabled: Boolean) {
    val dot = Modifier
        .size(10.dp)
        .background(MaterialTheme.colorScheme.tertiary, CircleShape)
    if (animationsEnabled) {
        val alpha by rememberInfiniteTransition(label = "dotPulse").animateFloat(
            initialValue = 1f,
            targetValue = 0.45f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "dotAlpha",
        )
        Box(Modifier.graphicsLayer { this.alpha = alpha }.then(dot))
    } else {
        Box(dot)
    }
}

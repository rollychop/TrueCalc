package com.brohit.truecalc.ui.components.chart

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.brohit.truecalc.ui.components.kit.TcDot
import com.brohit.truecalc.ui.components.kit.TcPanel
import com.brohit.truecalc.ui.components.kit.TcSectionLabel
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.theme.numberLarge
import com.brohit.truecalc.ui.theme.forValue
import com.brohit.truecalc.ui.theme.numberMedium
import kotlin.math.PI
import kotlin.math.min

/*
 * TrueCalc chart kit: flat Canvas charts, hairline axes, Geist Mono numbers, series colours from
 * `TcTheme.colors.chart` (ink, signal, sage, clay, slate). No third-party chart library.
 * Every chart tolerates empty, zero, negative-where-meaningless and non-finite data.
 */

/** One part of a whole (donut slice, stacked bar segment, legend row). */
@Immutable
data class ChartSlice(val label: String, val value: Double, val color: Color)

/** A labelled range on a [ScaleGauge] (e.g. a BMI category). */
@Immutable
data class GaugeBand(val label: String, val start: Double, val end: Double, val color: Color)

/** One line of a [LineChart]; [fill] adds a soft vertical gradient under the line. */
@Immutable
data class LineSeries(
    val label: String,
    val points: List<Double>,
    val color: Color,
    val fill: Boolean = false,
)

internal fun List<ChartSlice>.drawable(): List<ChartSlice> =
    filter { it.value.isFinite() && it.value > 0.0 }

/**
 * Thick ring of [slices] with 2dp gaps between them, drawn in once with a short sweep.
 * [centerLabel] / [centerValue] sit inside the ring (value in Geist Mono). Not interactive.
 */
@Composable
fun DonutChart(
    slices: List<ChartSlice>,
    modifier: Modifier = Modifier,
    centerLabel: String? = null,
    centerValue: String? = null,
) {
    val colors = TcTheme.colors
    val scheme = MaterialTheme.colorScheme
    val inPreview = LocalInspectionMode.current
    val progress = remember { Animatable(if (inPreview) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) progress.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
    }
    val parts = slices.drawable()
    val total = parts.sumOf { it.value }
    val donutLabel = stringResource(R.string.chart_donut)
    val description = buildString {
        append(donutLabel)
        if (centerLabel != null && centerValue != null) append(", $centerLabel $centerValue")
        if (total > 0) parts.forEach { append(", ${it.label} ${percent(it.value / total)}") }
    }

    Box(
        modifier = modifier
            .widthIn(max = 200.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val strokeWidth = size.minDimension * 0.15f
            val diameter = size.minDimension - strokeWidth
            if (diameter <= 0f) return@Canvas
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)
            val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            if (total <= 0.0) {
                drawArc(colors.hairline, 0f, 360f, false, topLeft, arcSize, style = stroke)
                return@Canvas
            }
            val radius = diameter / 2f
            val gapDegrees = if (parts.size > 1) (2.dp.toPx() / radius) * (180f / PI.toFloat()) else 0f
            val sweepLimit = -90f + 360f * progress.value
            var start = -90f
            parts.forEach { slice ->
                val sweep = (slice.value / total * 360.0).toFloat()
                val from = start + gapDegrees / 2f
                val to = min(start + sweep - gapDegrees / 2f, sweepLimit)
                if (to > from) {
                    drawArc(slice.color, from, to - from, false, topLeft, arcSize, style = stroke)
                }
                start += sweep
            }
        }
        if (centerLabel != null || centerValue != null) {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (centerLabel != null) {
                    Text(
                        text = centerLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
                if (centerValue != null) {
                    Text(
                        text = centerValue,
                        style = MaterialTheme.typography.numberLarge,
                        color = scheme.onSurface,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** One rounded 4dp horizontal bar split into [slices] with 2dp gaps; legend below. */
@Composable
fun StackedBar(
    slices: List<ChartSlice>,
    modifier: Modifier = Modifier,
    valueFormatter: (Double) -> String = { it.toString() },
    showLegend: Boolean = true,
    /** Key only (dots + labels), for when the values are already listed in rows below. */
    legendValues: Boolean = true,
) {
    val colors = TcTheme.colors
    val parts = slices.drawable()
    val total = parts.sumOf { it.value }
    val stackedBarLabel = stringResource(R.string.chart_stacked_bar)
    val description = buildString {
        append(stackedBarLabel)
        if (total > 0) parts.forEach { append(", ${it.label} ${percent(it.value / total)}") }
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .semantics { contentDescription = description }
        ) {
            if (total <= 0.0) {
                drawRect(colors.hairline)
                return@Canvas
            }
            val gap = 2.dp.toPx()
            val available = (size.width - gap * (parts.size - 1)).coerceAtLeast(0f)
            var x = 0f
            parts.forEach { slice ->
                val w = (slice.value / total * available).toFloat()
                drawRect(slice.color, Offset(x, 0f), Size(w, size.height))
                x += w + gap
            }
        }
        if (showLegend) {
            if (legendValues) ChartLegend(slices = slices, valueFormatter = valueFormatter)
            else SeriesLegend(items = slices.filter { it.value > 0 }.map { it.label to it.color })
        }
    }
}

/** Legend rows: colour dot, label, value (Geist Mono) right-aligned. */
@Composable
fun ChartLegend(
    slices: List<ChartSlice>,
    modifier: Modifier = Modifier,
    valueFormatter: (Double) -> String = { it.toString() },
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        slices.forEach { slice ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 32.dp)
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                TcDot(color = slice.color)
                Text(
                    text = slice.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val shown = if (slice.value.isFinite()) valueFormatter(slice.value) else "-"
                Text(
                    text = shown,
                    style = MaterialTheme.typography.numberMedium.forValue(shown),
                    color = scheme.onSurface,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

/** Dot + label pairs in one row, for multi-series charts (no values). */
@Composable
internal fun SeriesLegend(items: List<Pair<String, Color>>, modifier: Modifier = Modifier) {
    if (items.isEmpty()) return
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { (label, color) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                TcDot(color = color)
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * A muted section heading followed by a flat panel (16dp padding) holding a chart or table.
 * Keeps the heading tight to its panel inside spaced screen columns.
 */
@Composable
fun ChartSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        TcSectionLabel(text = title)
        TcPanel(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(Spacing.l),
        ) {
            content()
        }
    }
}

internal fun percent(fraction: Double): String {
    if (!fraction.isFinite()) return "0%"
    val p = fraction * 100
    return if (p >= 10 || p == 0.0) "${Math.round(p)}%" else "${Math.round(p * 10) / 10.0}%"
}

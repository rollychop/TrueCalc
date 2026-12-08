package com.brohit.truecalc.ui.components.chart

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.theme.numberSmall
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

private val ChartHeight = 180.dp

/** A "nice" linear axis covering zero and the data. */
internal data class AxisScale(val min: Double, val max: Double, val step: Double) {
    val ticks: List<Double>
        get() {
            val count = ((max - min) / step).roundToInt().coerceIn(1, 10)
            return (0..count).map { min + it * step }
        }
    val span: Double get() = max - min
}

internal fun niceScale(dataMin: Double, dataMax: Double, targetSteps: Int = 3): AxisScale {
    var lo = min(0.0, dataMin)
    var hi = max(0.0, dataMax)
    if (!lo.isFinite() || !hi.isFinite()) {
        lo = 0.0; hi = 1.0
    }
    if (hi - lo <= 0.0) hi = lo + 1.0
    val raw = (hi - lo) / targetSteps
    val magnitude = 10.0.pow(floor(log10(raw)))
    val normalized = raw / magnitude
    val nice = when {
        normalized <= 1.0 -> 1.0
        normalized <= 2.0 -> 2.0
        normalized <= 2.5 -> 2.5
        normalized <= 5.0 -> 5.0
        else -> 10.0
    } * magnitude
    val niceLo = floor(lo / nice) * nice
    val niceHi = ceil(hi / nice) * nice
    return if (nice.isFinite() && nice > 0 && niceHi > niceLo) AxisScale(niceLo, niceHi, nice)
    else AxisScale(lo, hi, (hi - lo).takeIf { it > 0 } ?: 1.0)
}

/** Plot rectangle plus the measured y labels. */
private class AxisFrame(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val scale: AxisScale,
) {
    val width get() = right - left
    val height get() = bottom - top
    fun y(value: Double): Float =
        bottom - ((value - scale.min) / scale.span * height).toFloat()
}

/** Draws hairline gridlines with y labels to their left and returns the plot frame. */
private fun DrawScope.drawYAxis(
    measurer: TextMeasurer,
    scale: AxisScale,
    style: TextStyle,
    gridColor: Color,
    yFormatter: (Double) -> String,
    xLabelHeight: Float,
): AxisFrame {
    val labels = scale.ticks.map { it to measurer.measure(yFormatter(it), style, maxLines = 1) }
    val labelWidth = labels.maxOfOrNull { it.second.size.width }?.toFloat() ?: 0f
    val gap = 8.dp.toPx()
    val halfLabel = (labels.firstOrNull()?.second?.size?.height ?: 0) / 2f
    val frame = AxisFrame(
        left = labelWidth + gap,
        top = halfLabel,
        right = size.width,
        bottom = size.height - xLabelHeight - 6.dp.toPx(),
        scale = scale,
    )
    val stroke = 1.dp.toPx()
    labels.forEach { (value, layout) ->
        val y = frame.y(value)
        drawLine(gridColor, Offset(frame.left, y), Offset(frame.right, y), strokeWidth = stroke)
        drawText(
            layout,
            topLeft = Offset(frame.left - gap - layout.size.width, y - layout.size.height / 2f),
        )
    }
    return frame
}

/**
 * Sparse x labels: as many as fit without overlap, always including the last one.
 * [positions] gives the centre x of every label.
 */
private fun DrawScope.drawXLabels(
    layouts: List<TextLayoutResult>,
    positions: List<Float>,
    frame: AxisFrame,
) {
    if (layouts.isEmpty()) return
    val widest = layouts.maxOf { it.size.width }.toFloat()
    val slot = widest + 8.dp.toPx()
    val fit = max(1, (frame.width / slot).toInt())
    val step = max(1, ceil(layouts.size / fit.toDouble()).toInt())
    val y = frame.bottom + 6.dp.toPx()
    var i = layouts.lastIndex
    while (i >= 0) {
        val layout = layouts[i]
        val w = layout.size.width.toFloat()
        val x = (positions[i] - w / 2f).coerceIn(0f, max(0f, size.width - w))
        drawText(layout, topLeft = Offset(x, y))
        i -= step
    }
}

/**
 * Line chart with hairline gridlines, y labels on the left ([yFormatter], Geist Mono) and sparse
 * x labels. Series with [LineSeries.fill] get a 20% to 0% gradient of their colour underneath.
 * All series share the x grid (index i of every series sits at xLabels[i]).
 */
@Composable
fun LineChart(
    series: List<LineSeries>,
    xLabels: List<String>,
    modifier: Modifier = Modifier,
    yFormatter: (Double) -> String = { it.toString() },
) {
    val colors = TcTheme.colors
    val labelStyle = MaterialTheme.typography.numberSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val measurer = rememberTextMeasurer()
    val clean = remember(series) {
        series.map { s -> s.copy(points = s.points.map { if (it.isFinite()) it else 0.0 }) }
    }
    val count = clean.maxOfOrNull { it.points.size } ?: 0
    val res = LocalContext.current.resources
    val description = remember(clean, xLabels) {
        buildString {
            append(res.getString(R.string.chart_line))
            clean.filter { it.points.isNotEmpty() }.forEach {
                append(", ")
                append(res.getString(R.string.chart_line_series, it.label, yFormatter(it.points.first()), yFormatter(it.points.last())))
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(ChartHeight)
                .semantics { contentDescription = description }
        ) {
            val all = clean.flatMap { it.points }
            val scale = if (all.isEmpty()) niceScale(0.0, 1.0) else niceScale(all.min(), all.max())
            val xLayouts = xLabels.map { measurer.measure(it, labelStyle, maxLines = 1) }
            val xLabelHeight = (xLayouts.firstOrNull() ?: measurer.measure("0", labelStyle)).size.height.toFloat()
            val frame = drawYAxis(measurer, scale, labelStyle, colors.hairline, yFormatter, xLabelHeight)
            if (count == 0 || frame.width <= 0f || frame.height <= 0f) return@Canvas

            fun x(i: Int): Float =
                if (count == 1) frame.left + frame.width / 2f
                else frame.left + i * frame.width / (count - 1)

            val labelPositions = xLayouts.indices.map { j ->
                when {
                    xLabels.size == count -> x(j)
                    xLabels.size == 1 -> frame.left + frame.width / 2f
                    else -> frame.left + j * frame.width / (xLabels.size - 1)
                }
            }
            drawXLabels(xLayouts, labelPositions, frame)

            val strokeWidth = 2.dp.toPx()
            clean.forEach { s ->
                if (s.points.isEmpty()) return@forEach
                if (s.points.size == 1) {
                    drawCircle(s.color, radius = strokeWidth * 1.5f, center = Offset(x(0), frame.y(s.points[0])))
                    return@forEach
                }
                val line = Path().apply {
                    s.points.forEachIndexed { i, v ->
                        if (i == 0) moveTo(x(i), frame.y(v)) else lineTo(x(i), frame.y(v))
                    }
                }
                if (s.fill) {
                    val area = Path().apply {
                        addPath(line)
                        lineTo(x(s.points.lastIndex), frame.bottom)
                        lineTo(x(0), frame.bottom)
                        close()
                    }
                    drawPath(
                        area,
                        brush = Brush.verticalGradient(
                            colors = listOf(s.color.copy(alpha = 0.2f), s.color.copy(alpha = 0f)),
                            startY = frame.top,
                            endY = frame.bottom,
                        ),
                    )
                }
                drawPath(
                    line,
                    color = s.color,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
        if (series.size > 1) SeriesLegend(series.map { it.label to it.color })
    }
}

/**
 * Stacked columns: each entry of [columns] is one column whose values stack bottom-up in
 * [colors] order. Rounded top, gaps between columns, sparse x labels, compact y labels,
 * legend from [seriesLabels]. Negative / non-finite values count as zero.
 */
@Composable
fun StackedColumnChart(
    columns: List<List<Double>>,
    colors: List<Color>,
    xLabels: List<String>,
    modifier: Modifier = Modifier,
    seriesLabels: List<String> = emptyList(),
) {
    val tc = TcTheme.colors
    val labelStyle = MaterialTheme.typography.numberSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val measurer = rememberTextMeasurer()
    val clean = remember(columns) {
        columns.map { col -> col.map { if (it.isFinite() && it > 0) it else 0.0 } }
    }
    fun colorAt(i: Int): Color =
        colors.getOrNull(i) ?: tc.chart.getOrElse(i % tc.chart.size) { tc.hairline }

    val res = LocalContext.current.resources
    val description = remember(clean, xLabels, seriesLabels) {
        if (clean.isEmpty()) {
            res.getString(R.string.chart_column_desc, clean.size)
        } else {
            val last = clean.last()
            res.getString(
                R.string.chart_column_desc_last,
                clean.size,
                last.mapIndexed { i, v -> "${seriesLabels.getOrElse(i) { res.getString(R.string.chart_series_n, i + 1) }} ${ChartFormat.compact(v)}" }
                    .joinToString(),
            )
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(ChartHeight)
                .semantics { contentDescription = description }
        ) {
            val maxTotal = clean.maxOfOrNull { it.sum() } ?: 0.0
            val scale = niceScale(0.0, maxTotal)
            val xLayouts = xLabels.map { measurer.measure(it, labelStyle, maxLines = 1) }
            val xLabelHeight = (xLayouts.firstOrNull() ?: measurer.measure("0", labelStyle)).size.height.toFloat()
            val frame = drawYAxis(measurer, scale, labelStyle, tc.hairline, ChartFormat::compact, xLabelHeight)
            val n = clean.size
            if (n == 0 || frame.width <= 0f || frame.height <= 0f) return@Canvas

            val slot = frame.width / n
            val colWidth = min(slot * 0.62f, 28.dp.toPx())
            val segmentGap = if (colWidth > 4.dp.toPx()) 1.dp.toPx() else 0f
            fun centre(i: Int) = frame.left + slot * i + slot / 2f

            clean.forEachIndexed { i, col ->
                val cx = centre(i)
                val left = cx - colWidth / 2f
                var base = frame.bottom
                val lastNonZero = col.indexOfLast { it > 0 }
                col.forEachIndexed { s, v ->
                    if (v <= 0) return@forEachIndexed
                    val h = (v / scale.span * frame.height).toFloat()
                    val top = base - h
                    val bottom = if (s == 0) base else base - segmentGap
                    if (bottom > top) {
                        val radius = if (s == lastNonZero) min(3.dp.toPx(), min(colWidth / 2f, bottom - top)) else 0f
                        val path = Path().apply {
                            addRoundRect(
                                RoundRect(
                                    left = left,
                                    top = top,
                                    right = left + colWidth,
                                    bottom = bottom,
                                    topLeftCornerRadius = CornerRadius(radius, radius),
                                    topRightCornerRadius = CornerRadius(radius, radius),
                                    bottomRightCornerRadius = CornerRadius.Zero,
                                    bottomLeftCornerRadius = CornerRadius.Zero,
                                )
                            )
                        }
                        drawPath(path, colorAt(s))
                    }
                    base = top
                }
            }

            val positions = xLayouts.indices.map { j ->
                if (xLabels.size == n) centre(j)
                else if (xLabels.size == 1) frame.left + frame.width / 2f
                else centre(((j.toFloat() / (xLabels.size - 1)) * (n - 1)).roundToInt())
            }
            drawXLabels(xLayouts, positions, frame)
            // Baseline hairline over the column feet.
            drawLine(tc.hairline, Offset(frame.left, frame.bottom), Offset(frame.right, frame.bottom), 1.dp.toPx())
        }
        if (seriesLabels.isNotEmpty()) {
            SeriesLegend(seriesLabels.mapIndexed { i, label -> label to colorAt(i) })
        }
    }
}

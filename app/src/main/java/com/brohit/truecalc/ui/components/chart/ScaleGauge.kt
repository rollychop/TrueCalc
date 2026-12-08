package com.brohit.truecalc.ui.components.chart

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.theme.numberSmall
import kotlin.math.max

/**
 * Horizontal banded scale (e.g. BMI categories) with a needle marker at [value], clamped to the
 * bands' range. [valueLabel] (Geist Mono) sits above the marker; band labels sit under the bands.
 */
@Composable
fun ScaleGauge(
    bands: List<GaugeBand>,
    value: Double,
    modifier: Modifier = Modifier,
    valueLabel: String? = null,
) {
    val colors = TcTheme.colors
    val scheme = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val bandStyle = MaterialTheme.typography.labelSmall.copy(color = scheme.onSurfaceVariant)
    val valueStyle = MaterialTheme.typography.numberSmall.copy(
        color = scheme.onSurface,
        fontWeight = FontWeight.Medium,
    )
    val density = LocalDensity.current
    val valueHeight = if (valueLabel != null) with(density) { valueStyle.lineHeight.toDp() } + Spacing.xxs else 0.dp
    val bandLabelHeight = with(density) { bandStyle.lineHeight.toDp() }
    val markerHeight = 7.dp
    val barHeight = 10.dp
    val totalHeight = valueHeight + markerHeight + Spacing.xxs + barHeight + Spacing.xs + bandLabelHeight

    val sorted = remember(bands) {
        bands.filter { it.start.isFinite() && it.end.isFinite() && it.end > it.start }.sortedBy { it.start }
    }
    val current = sorted.firstOrNull { value >= it.start && value < it.end }
        ?: if (sorted.isNotEmpty() && value >= sorted.last().end) sorted.last()
        else sorted.firstOrNull()
    val scaleLabel = stringResource(R.string.chart_scale)
    val scaleValueLabel = valueLabel?.let { stringResource(R.string.chart_scale_value, it) }
    val description = buildString {
        append(scaleLabel)
        if (scaleValueLabel != null) append(", ").append(scaleValueLabel)
        if (current != null && value.isFinite()) append(", ${current.label}")
    }

    Canvas(
        modifier
            .fillMaxWidth()
            .height(totalHeight)
            .semantics { contentDescription = description }
    ) {
        val barTop = valueHeight.toPx() + markerHeight.toPx() + Spacing.xxs.toPx()
        val barH = barHeight.toPx()
        val barBottom = barTop + barH
        val corner = 4.dp.toPx()
        if (sorted.isEmpty()) {
            drawRoundRect(colors.hairline, Offset(0f, barTop), Size(size.width, barH), CornerRadius(corner, corner))
            return@Canvas
        }
        val lo = sorted.first().start
        val hi = sorted.maxOf { it.end }
        val span = (hi - lo).takeIf { it > 0 } ?: 1.0
        fun xOf(v: Double): Float = ((v.coerceIn(lo, hi) - lo) / span * size.width).toFloat()

        val gap = 2.dp.toPx()
        val clip = Path().apply {
            addRoundRect(RoundRect(0f, barTop, size.width, barBottom, CornerRadius(corner, corner)))
        }
        val labelTop = barBottom + Spacing.xs.toPx()
        clipPath(clip) {
            sorted.forEachIndexed { i, band ->
                val left = xOf(band.start) + if (i > 0) gap / 2f else 0f
                val right = xOf(band.end) - if (i < sorted.lastIndex) gap / 2f else 0f
                if (right > left) drawRect(band.color, Offset(left, barTop), Size(right - left, barH))
            }
        }
        sorted.forEach { band ->
            val left = xOf(band.start)
            val right = xOf(band.end)
            val width = max(0, (right - left - gap).toInt())
            if (width <= 0) return@forEach
            // Narrow bands: step the label down (to 70%) before falling back to an ellipsis.
            var style = bandStyle
            var layout = measurer.measure(band.label, style, maxLines = 1, softWrap = false)
            var scale = 1f
            while (layout.size.width > width && scale > 0.7f) {
                scale -= 0.1f
                style = bandStyle.copy(fontSize = bandStyle.fontSize * scale)
                layout = measurer.measure(band.label, style, maxLines = 1, softWrap = false)
            }
            if (layout.size.width > width) {
                layout = measurer.measure(
                    band.label,
                    style,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    constraints = Constraints(maxWidth = width),
                )
            }
            drawText(layout, topLeft = Offset((left + right) / 2f - layout.size.width / 2f, labelTop))
        }

        if (value.isFinite()) {
            val mx = xOf(value)
            val markerTop = valueHeight.toPx()
            val half = 5.dp.toPx()
            val triangle = Path().apply {
                moveTo(mx - half, markerTop)
                lineTo(mx + half, markerTop)
                lineTo(mx, barTop - 1.dp.toPx())
                close()
            }
            drawPath(triangle, scheme.onSurface)
            // Needle across the bar with a panel-coloured halo so it reads on any band colour.
            drawLine(colors.panel, Offset(mx, barTop), Offset(mx, barBottom), 4.dp.toPx(), StrokeCap.Round)
            drawLine(scheme.onSurface, Offset(mx, barTop), Offset(mx, barBottom), 2.dp.toPx(), StrokeCap.Round)

            if (valueLabel != null) {
                val layout = measurer.measure(valueLabel, valueStyle, maxLines = 1)
                val w = layout.size.width.toFloat()
                drawText(layout, topLeft = Offset((mx - w / 2f).coerceIn(0f, max(0f, size.width - w)), 0f))
            }
        }
    }
}

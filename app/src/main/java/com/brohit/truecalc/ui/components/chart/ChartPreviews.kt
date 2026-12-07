package com.brohit.truecalc.ui.components.chart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.brohit.truecalc.ui.components.kit.TcPanel
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.theme.TrueCalcTheme

@Composable
private fun ChartPreviewFrame(content: @Composable () -> Unit) {
    TrueCalcTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(Modifier.padding(Spacing.l)) {
                TcPanel(contentPadding = PaddingValues(Spacing.l)) { content() }
            }
        }
    }
}

@Preview(showBackground = true, name = "Donut")
@Composable
private fun DonutChartPreview() = ChartPreviewFrame {
    val c = TcTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        DonutChart(
            slices = listOf(
                ChartSlice("Principal", 1_000_000.0, c.chartInk),
                ChartSlice("Interest", 1_316_052.0, c.chartSignal),
                ChartSlice("Charges", 20_000.0, c.chartSage),
            ),
            centerLabel = "Interest",
            centerValue = "56%",
        )
        DonutChart(slices = emptyList(), centerLabel = "Empty", centerValue = "-")
    }
}

@Preview(showBackground = true, name = "Stacked bar")
@Composable
private fun StackedBarPreview() = ChartPreviewFrame {
    val c = TcTheme.colors
    StackedBar(
        slices = listOf(
            ChartSlice("Invested", 100_000.0, c.chartInk),
            ChartSlice("Interest", 41_478.0, c.chartSignal),
        ),
        valueFormatter = ChartFormat::rupees,
    )
}

@Preview(showBackground = true, name = "Scale gauge")
@Composable
private fun ScaleGaugePreview() = ChartPreviewFrame {
    val c = TcTheme.colors
    ScaleGauge(
        bands = listOf(
            GaugeBand("Under", 10.0, 18.5, c.chartSlate),
            GaugeBand("Normal", 18.5, 25.0, c.chartSage),
            GaugeBand("Over", 25.0, 30.0, c.chartSignal),
            GaugeBand("Obese", 30.0, 40.0, c.chartClay),
        ),
        value = 23.4,
        valueLabel = "23.4",
    )
}

@Preview(showBackground = true, name = "Line chart")
@Composable
private fun LineChartPreview() = ChartPreviewFrame {
    val c = TcTheme.colors
    val years = (0..10).toList()
    LineChart(
        series = listOf(
            LineSeries("Invested", years.map { 100_000.0 }, c.chartInk),
            LineSeries("Value", years.map { 100_000.0 * Math.pow(1.08, it.toDouble()) }, c.chartSignal, fill = true),
        ),
        xLabels = years.map { "${it}y" },
        yFormatter = ChartFormat::rupeesCompact,
    )
}

@Preview(showBackground = true, name = "Stacked columns")
@Composable
private fun StackedColumnChartPreview() = ChartPreviewFrame {
    val c = TcTheme.colors
    StackedColumnChart(
        columns = (1..20).map { listOf(20_000.0 + it * 3_000.0, 95_000.0 - it * 3_000.0) },
        colors = listOf(c.chartInk, c.chartSignal),
        xLabels = (1..20).map { "${it}y" },
        seriesLabels = listOf("Principal", "Interest"),
    )
}

@Preview(showBackground = true, name = "Legend")
@Composable
private fun ChartLegendPreview() = ChartPreviewFrame {
    val c = TcTheme.colors
    ChartLegend(
        slices = listOf(
            ChartSlice("Principal", 1_000_000.0, c.chartInk),
            ChartSlice("Interest", 1_316_052.0, c.chartSignal),
        ),
        valueFormatter = ChartFormat::rupees,
    )
}

@Preview(showBackground = true, name = "Data table")
@Composable
private fun DataTablePreview() = ChartPreviewFrame {
    DataTable(
        headers = listOf("Year", "Principal", "Interest", "Balance"),
        rows = (1..12).map { y ->
            listOf("$y", ChartFormat.amount(30_000.0 + y * 2_500), ChartFormat.amount(90_000.0 - y * 2_500), ChartFormat.amount(1_000_000.0 - y * 80_000))
        },
    )
}

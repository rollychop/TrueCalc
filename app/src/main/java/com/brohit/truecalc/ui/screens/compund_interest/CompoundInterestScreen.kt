package com.brohit.truecalc.ui.screens.compund_interest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.core.TextUtils.toFixed2INR
import com.brohit.truecalc.domain.calc.CalcFormat
import com.brohit.truecalc.domain.calc.CompoundingFrequency
import com.brohit.truecalc.domain.calc.InterestCalc
import com.brohit.truecalc.domain.model.InvestmentResultState
import com.brohit.truecalc.ui.components.chart.ChartData
import com.brohit.truecalc.ui.components.chart.ChartFormat
import com.brohit.truecalc.ui.components.chart.ChartLegend
import com.brohit.truecalc.ui.components.chart.ChartSection
import com.brohit.truecalc.ui.components.chart.ChartSlice
import com.brohit.truecalc.ui.components.chart.DataTable
import com.brohit.truecalc.ui.components.chart.DonutChart
import com.brohit.truecalc.ui.components.chart.LineChart
import com.brohit.truecalc.ui.components.chart.LineSeries
import com.brohit.truecalc.ui.components.chart.StackedBar
import com.brohit.truecalc.ui.components.tool.BreakdownRow
import com.brohit.truecalc.ui.components.tool.BreakdownSection
import com.brohit.truecalc.ui.components.tool.InputSection
import com.brohit.truecalc.ui.components.tool.MoreOptions
import com.brohit.truecalc.ui.components.tool.NumberField
import com.brohit.truecalc.ui.components.tool.OptionPicker
import com.brohit.truecalc.ui.components.tool.ResultHero
import com.brohit.truecalc.ui.components.tool.ToolInfo
import com.brohit.truecalc.ui.components.tool.ToolPreviewColumn
import com.brohit.truecalc.ui.components.tool.ToolPreviews
import com.brohit.truecalc.ui.components.tool.ToolScreen
import com.brohit.truecalc.ui.components.tool.UnitToggle
import com.brohit.truecalc.ui.navigation.AppNavigator
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.tools.ToolRegistry

/** Compound interest, simple interest and fixed deposit share this screen. */
@Composable
fun CompoundInterestScreen(
    navigator: AppNavigator,
    viewModel: CompoundInterestViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val inputState = viewModel.inputState
    val tool = ToolRegistry.forRoute(Route.Calculator.CompoundInterest(inputState.calculationType))
        ?: checkNotNull(ToolRegistry.byId("compound_interest"))

    ToolScreen(
        tool = tool,
        navigator = navigator,
        onReset = viewModel::reset,
        shareText = state.shareText,
    ) {
        CompoundInterestContent(inputState = inputState, state = state)
    }
}

/** Short labels for the calculation switcher. */
private fun shortLabel(type: String): String = when (type) {
    CalculationType.COMPOUND -> "Compound"
    CalculationType.SIMPLE -> "Simple"
    CalculationType.FIXED -> "FD"
    else -> type
}

@Composable
fun CompoundInterestContent(
    inputState: CompoundInterestInputState,
    state: InvestmentResultState,
) {
    val type = inputState.calculationType
    val timeUnit = if (inputState.isTimeInYears) "years" else "months"

    InputSection {
        UnitToggle(
            options = CalculationType.entries,
            selected = type,
            onSelect = inputState::onCalculationTypeChange,
            label = ::shortLabel,
        )
        NumberField(
            state = inputState.principal,
            label = if (type == CalculationType.FIXED) "Deposit amount" else "Principal amount",
            currency = true,
        )
        NumberField(
            state = inputState.interestRate,
            label = "Interest rate (p.a.)",
            suffix = "%",
        )
        NumberField(
            state = inputState.time,
            label = "Time period",
            suffix = timeUnit,
            imeAction = ImeAction.Done,
        )
        UnitToggle(
            options = listOf(true, false),
            selected = inputState.isTimeInYears,
            onSelect = { inputState.isTimeInYears = it },
            label = { if (it) "Years" else "Months" },
        )
    }

    if (type != CalculationType.SIMPLE) {
        val frequencyTitle =
            if (type == CalculationType.FIXED) "Interest payout frequency" else "Compounding frequency"
        MoreOptions(
            summary = inputState.compoundingFrequency.getLabelFor(type) +
                    if (type == CalculationType.FIXED) " payout" else " compounding",
        ) {
            OptionPicker(
                label = frequencyTitle,
                options = CompoundingFrequency.entries,
                selected = inputState.compoundingFrequency,
                onSelect = { inputState.compoundingFrequency = it },
                optionLabel = { it.getLabelFor(type) },
            )
        }
    }

    ResultHero(
        label = if (type == CalculationType.FIXED) "Maturity amount" else "Final amount",
        value = if (state.hasResult) state.finalAmount else null,
        caption = if (state.hasResult) "Interest earned ${state.interestEarned}" else null,
        emptyText = "Enter amount, rate and time to see the result",
    )

    if (state.hasResult) {
        val colors = TcTheme.colors
        val slices = listOf(
            ChartSlice("Total invested", state.principal, colors.chartInk),
            ChartSlice("Interest earned", state.interest, colors.chartSignal),
        )
        BreakdownSection(
            rows = listOf(
                BreakdownRow(
                    if (type == CalculationType.FIXED) "Maturity amount" else "Final amount",
                    state.finalAmount,
                    emphasized = true,
                ),
            ),
            chart = {
                if (type == CalculationType.SIMPLE) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.l),
                    ) {
                        DonutChart(
                            slices = slices,
                            centerLabel = "Interest",
                            centerValue = sharePercent(state.interest, state.amount),
                        )
                        ChartLegend(slices = slices, valueFormatter = { it.toFixed2INR() })
                    }
                } else {
                    StackedBar(slices = slices, valueFormatter = { it.toFixed2INR() })
                }
            },
        )
        GrowthDetails(state = state, showLine = type != CalculationType.SIMPLE)
    }

    when (type) {
        CalculationType.SIMPLE -> ToolInfo(
            formula = "Interest = P × R × T\nAmount = P + Interest",
            notes = "P is the principal, R the annual rate ÷ 100 and T the time in years " +
                    "(months ÷ 12). Interest is earned only on the principal.",
        )

        else -> ToolInfo(
            formula = "A = P × (1 + R/n)^(n × T)",
            notes = "P is the principal, R the annual rate ÷ 100, n how many times a year interest " +
                    "is compounded and T the time in years (months ÷ 12). Interest = A − P.",
        )
    }
}

/** [part] as a percentage of [whole], e.g. "29.3%". */
private fun sharePercent(part: Double, whole: Double): String =
    if (whole > 0 && part.isFinite()) CalcFormat.number(part / whole * 100, 1) + "%" else "-"

/** Growth line (compound and FD only) and the year-by-year table. */
@Composable
private fun GrowthDetails(state: InvestmentResultState, showLine: Boolean) {
    if (state.growth.isEmpty()) return
    val colors = TcTheme.colors

    if (showLine) {
        val line = remember(state.growth, state.principal) {
            val sampled = ChartData.sample(state.growth, 60)
            Triple(
                List(sampled.size + 1) { state.principal },
                listOf(state.principal) + sampled.map { it.balance },
                listOf("0y") + sampled.map { CalcFormat.number(it.years, 1) + "y" },
            )
        }
        ChartSection(title = "Growth over time") {
            LineChart(
                series = listOf(
                    LineSeries("Invested", line.first, colors.chartInk),
                    LineSeries("Value", line.second, colors.chartSignal, fill = true),
                ),
                xLabels = line.third,
                yFormatter = ChartFormat::rupeesCompact,
            )
        }
    }

    val rows = remember(state.growth) {
        state.growth.map {
            listOf(
                CalcFormat.number(it.years, 2),
                ChartFormat.amount(it.periodInterest),
                ChartFormat.amount(it.balance),
            )
        }
    }
    ChartSection(title = "Year by year") {
        DataTable(headers = listOf("Year", "Interest", "Balance"), rows = rows)
    }
}

@ToolPreviews
@Composable
private fun CompoundInterestContentPreview() {
    val inputState = CompoundInterestInputState(CalculationType.FIXED).apply {
        principal.updateText("100000")
        interestRate.updateText("7")
        time.updateText("5")
    }
    ToolPreviewColumn {
        CompoundInterestContent(
            inputState = inputState,
            state = InvestmentResultState(
                amount = 141478.30,
                interest = 41478.30,
                principal = 100000.0,
                growth = InterestCalc.yearlyGrowth(100000.0, 7.0, 5.0, CompoundingFrequency.Quarterly),
            ),
        )
    }
}

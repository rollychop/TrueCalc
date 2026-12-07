package com.brohit.truecalc.ui.screens.emi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.core.TextUtils.toFixed2INR
import com.brohit.truecalc.data.data_source.local.room.entity.FixedCharge
import com.brohit.truecalc.domain.calc.CalcFormat
import com.brohit.truecalc.domain.calc.EmiCalc
import com.brohit.truecalc.ui.components.chart.ChartData
import com.brohit.truecalc.ui.components.chart.ChartFormat
import com.brohit.truecalc.ui.components.chart.ChartLegend
import com.brohit.truecalc.ui.components.chart.ChartSection
import com.brohit.truecalc.ui.components.chart.ChartSlice
import com.brohit.truecalc.ui.components.chart.DataTable
import com.brohit.truecalc.ui.components.chart.DonutChart
import com.brohit.truecalc.ui.components.chart.LineChart
import com.brohit.truecalc.ui.components.chart.LineSeries
import com.brohit.truecalc.ui.components.chart.StackedColumnChart
import com.brohit.truecalc.ui.components.kit.TcButton
import com.brohit.truecalc.ui.components.kit.TcButtonStyle
import com.brohit.truecalc.ui.components.tool.BreakdownRow
import com.brohit.truecalc.ui.components.tool.BreakdownSection
import com.brohit.truecalc.ui.components.tool.InputSection
import com.brohit.truecalc.ui.components.tool.MoreOptions
import com.brohit.truecalc.ui.components.tool.NumberField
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

@Composable
fun EmiCalculatorScreen(
    navigator: AppNavigator,
    viewModel: EmiCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val fixedCharges by viewModel.allFixedCharges.collectAsStateWithLifecycle()

    ToolScreen(
        tool = checkNotNull(ToolRegistry.forRoute(Route.Calculator.Emi())),
        navigator = navigator,
        onReset = viewModel::reset,
        shareText = state.shareText,
    ) {
        EmiCalculatorContent(
            inputState = viewModel.inputState,
            state = state,
            fixedCharges = fixedCharges,
            onManageCharges = { navigator.navigate(Route.EmiSettings) },
        )
    }
}

/** Inputs, result and details of the EMI tool (everything inside the [ToolScreen] frame). */
@Composable
fun EmiCalculatorContent(
    inputState: EmiCalculatorInputState,
    state: EmiCalculatorState,
    fixedCharges: List<FixedCharge>,
    onManageCharges: () -> Unit,
) {
    val termUnit = if (inputState.isTermInYears) "years" else "months"

    InputSection {
        NumberField(
            state = inputState.principal,
            label = "Loan amount",
            currency = true,
            decimal = false, // the principal validator accepts whole rupees only
        )
        NumberField(
            state = inputState.interestRate,
            label = "Interest rate (p.a.)",
            suffix = "%",
        )
        NumberField(
            state = inputState.term,
            label = "Loan tenure",
            suffix = termUnit,
            decimal = false,
            imeAction = ImeAction.Done,
        )
        UnitToggle(
            options = listOf(true, false),
            selected = inputState.isTermInYears,
            onSelect = { inputState.isTermInYears = it },
            label = { if (it) "Years" else "Months" },
        )
    }

    MoreOptions(
        title = "Fixed charges",
        summary = if (fixedCharges.isEmpty()) "None added" else "${fixedCharges.size} added to the loan",
    ) {
        if (fixedCharges.isEmpty()) {
            Text(
                text = "Processing fees, insurance or stamp duty are added to the loan amount.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                fixedCharges.forEach { charge ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = charge.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (charge.isPercentage) "${charge.amount}%" else "₹${charge.amount}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
        TcButton(
            text = "Manage charges",
            onClick = onManageCharges,
            style = TcButtonStyle.Quiet,
            icon = Icons.Rounded.Tune,
            modifier = Modifier.align(Alignment.End),
        )
    }

    ResultHero(
        label = "Monthly EMI",
        value = if (state.hasResult) state.monthlyPayment else null,
        caption = if (state.hasResult) "for ${inputState.term.text} $termUnit" else null,
        emptyText = "Enter loan amount, rate and tenure to see your EMI",
    )

    if (state.hasResult) {
        val colors = TcTheme.colors
        val slices = buildList {
            add(ChartSlice("Principal", state.principalAmount, colors.chartInk))
            add(ChartSlice("Interest", state.ti, colors.chartSignal))
            if (state.tc > 0) add(ChartSlice("Charges", state.tc, colors.chartSage))
        }
        val rows = buildList {
            if (fixedCharges.isNotEmpty()) {
                add(BreakdownRow("Effective interest rate", state.effectiveInterestRate))
            }
            add(BreakdownRow("Total payment", state.totalPaid, emphasized = true))
        }
        BreakdownSection(
            rows = rows,
            chart = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.l),
                ) {
                    DonutChart(
                        slices = slices,
                        centerLabel = "Interest",
                        centerValue = sharePercent(state.ti, state.tp),
                    )
                    ChartLegend(slices = slices, valueFormatter = { it.toFixed2INR() })
                }
            },
        )
        EmiSchedule(state)
    }

    ToolInfo(
        formula = "EMI = P × r × (1 + r)ⁿ ÷ ((1 + r)ⁿ − 1)",
        notes = "P is the loan amount plus fixed charges, r the monthly rate (annual rate ÷ 12 ÷ 100) " +
                "and n the tenure in months. The effective interest rate is the rate at which " +
                "this EMI would repay only the amount you receive.",
    )
}

/** [part] as a percentage of [whole], e.g. "56.8%". */
private fun sharePercent(part: Double, whole: Double): String =
    if (whole > 0 && part.isFinite()) CalcFormat.number(part / whole * 100, 1) + "%" else "-"

/** Balance line, yearly principal/interest split and the amortization table. */
@Composable
private fun EmiSchedule(state: EmiCalculatorState) {
    if (state.yearly.isEmpty()) return
    val colors = TcTheme.colors
    val loan = state.principalAmount + state.tc

    val balance = remember(state.yearly, state.monthly, loan) {
        if (state.monthly.isNotEmpty()) {
            Pair(
                listOf(loan) + state.monthly.map { it.balance },
                listOf("0m") + state.monthly.map { "${it.month}m" },
            )
        } else {
            val sampled = ChartData.sample(state.yearly, 60)
            Pair(
                listOf(loan) + sampled.map { it.balance },
                listOf("0y") + sampled.map { "${it.year}y" },
            )
        }
    }
    ChartSection(title = "Balance over time") {
        LineChart(
            series = listOf(LineSeries("Balance", balance.first, colors.chartInk, fill = true)),
            xLabels = balance.second,
            yFormatter = ChartFormat::rupeesCompact,
        )
    }

    val split = remember(state.yearly) {
        val buckets = ChartData.buckets(state.yearly, 30)
        Pair(
            buckets.map { year -> listOf(year.sumOf { it.principalPart }, year.sumOf { it.interestPart }) },
            buckets.map { "${it.last().year}y" },
        )
    }
    ChartSection(title = "Yearly split") {
        StackedColumnChart(
            columns = split.first,
            colors = listOf(colors.chartInk, colors.chartSignal),
            xLabels = split.second,
            seriesLabels = listOf("Principal", "Interest"),
        )
    }

    val tableRows = remember(state.yearly) {
        state.yearly.map {
            listOf(
                "${it.year}",
                ChartFormat.amount(it.principalPart),
                ChartFormat.amount(it.interestPart),
                ChartFormat.amount(it.balance),
            )
        }
    }
    ChartSection(title = "Amortization") {
        DataTable(
            headers = listOf("Year", "Principal", "Interest", "Balance"),
            rows = tableRows,
        )
    }
}

@ToolPreviews
@Composable
private fun EmiCalculatorContentPreview() {
    val inputState = EmiCalculatorInputState().apply {
        principal.updateText("1000000")
        interestRate.updateText("10")
        term.updateText("20")
    }
    ToolPreviewColumn {
        EmiCalculatorContent(
            inputState = inputState,
            state = EmiCalculatorState(
                mp = 9652.15,
                tp = 2316516.0,
                ti = 1316316.0,
                tc = 200.0,
                eir = 10.0,
                yearly = EmiCalc.yearlySchedule(1_000_200.0, 10.0, 240),
            ),
            fixedCharges = listOf(FixedCharge(0, "Stamp duty", 200.0, false)),
            onManageCharges = {},
        )
    }
}

package com.brohit.truecalc.ui.screens.sip

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.core.TextUtils.toFixed2INR
import com.brohit.truecalc.domain.calc.CalcFormat
import com.brohit.truecalc.domain.calc.SipCalc
import com.brohit.truecalc.domain.calc.SipMode
import com.brohit.truecalc.ui.components.chart.ChartData
import com.brohit.truecalc.ui.components.chart.ChartFormat
import com.brohit.truecalc.ui.components.chart.ChartSection
import com.brohit.truecalc.ui.components.chart.ChartSlice
import com.brohit.truecalc.ui.components.chart.DataTable
import com.brohit.truecalc.ui.components.chart.StackedBar
import com.brohit.truecalc.ui.components.chart.StackedColumnChart
import com.brohit.truecalc.ui.components.tool.BreakdownRow
import com.brohit.truecalc.ui.components.tool.BreakdownSection
import com.brohit.truecalc.ui.components.tool.InputSection
import com.brohit.truecalc.ui.components.tool.NumberField
import com.brohit.truecalc.ui.components.tool.ResultHero
import com.brohit.truecalc.ui.components.tool.ToolInfo
import com.brohit.truecalc.ui.components.tool.ToolPreviewColumn
import com.brohit.truecalc.ui.components.tool.ToolPreviews
import com.brohit.truecalc.ui.components.tool.ToolScreen
import com.brohit.truecalc.ui.components.tool.UnitToggle
import com.brohit.truecalc.ui.navigation.AppNavigator
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.tools.ToolRegistry

@Composable
fun SipScreen(
    navigator: AppNavigator,
    viewModel: SipViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ToolScreen(
        tool = checkNotNull(ToolRegistry.forRoute(Route.Calculator.Sip())),
        navigator = navigator,
        onReset = viewModel::reset,
        shareText = state.shareText,
    ) {
        SipContent(inputState = viewModel.inputState, state = state)
    }
}

/** Inputs, result and growth of the SIP tool (everything inside the [ToolScreen] frame). */
@Composable
fun SipContent(inputState: SipInputState, state: SipState) {
    val isSip = inputState.mode == SipMode.SIP

    InputSection {
        UnitToggle(
            options = SipMode.entries,
            selected = inputState.mode,
            onSelect = { inputState.mode = it },
            label = { if (it == SipMode.SIP) "Monthly SIP" else "Lumpsum" },
        )
        NumberField(
            state = inputState.amount,
            label = if (isSip) "Monthly investment" else "Total investment",
            currency = true,
        )
        NumberField(
            state = inputState.rate,
            label = "Expected return (p.a.)",
            suffix = "%",
        )
        NumberField(
            state = inputState.years,
            label = "Time period",
            suffix = "years",
            decimal = false,
            imeAction = if (isSip) ImeAction.Next else ImeAction.Done,
        )
        if (isSip) {
            NumberField(
                state = inputState.stepUp,
                label = "Annual step-up (optional)",
                suffix = "%",
                supportingText = "Raise the SIP by this much every year",
                imeAction = ImeAction.Done,
            )
        }
    }

    val years = inputState.years.text
    ResultHero(
        label = "Future value",
        value = if (state.hasResult) state.futureValue else null,
        caption = if (state.hasResult) "after $years years, gains ${state.gains}" else null,
        emptyText = if (isSip) {
            "Enter the monthly amount, expected return and period to see your SIP's value"
        } else {
            "Enter the amount, expected return and period to see its value"
        },
    )

    if (state.hasResult) {
        val colors = TcTheme.colors
        val rows = buildList {
            add(BreakdownRow("Invested", state.invested))
            add(BreakdownRow("Estimated gains", state.gains))
            if (state.stepUpPercent > 0) {
                val lastYear = state.result.yearly.size
                add(
                    BreakdownRow(
                        "Monthly SIP in year $lastYear",
                        SipCalc.installmentForYear(state.monthly, state.stepUpPercent, lastYear).toFixed2INR(),
                    )
                )
            }
            add(BreakdownRow("Future value", state.futureValue, emphasized = true))
        }
        BreakdownSection(
            rows = rows,
            chart = {
                StackedBar(
                    slices = listOf(
                        ChartSlice("Invested", state.result.invested, colors.chartInk),
                        ChartSlice("Gains", state.result.gains, colors.chartSignal),
                    ),
                    legendValues = false,
                )
            },
        )
        SipGrowth(state)
    }

    ToolInfo(
        formula = if (isSip) {
            "FV = P × ((1 + i)ⁿ − 1) ÷ i × (1 + i)"
        } else {
            "FV = P × (1 + R)ᵗ"
        },
        notes = if (isSip) {
            "P is the monthly investment, i the expected annual return ÷ 12 ÷ 100 and n the " +
                    "number of months. Each installment is invested at the start of the month " +
                    "and compounds monthly. With a step-up, the installment rises by that % " +
                    "every 12 months. Returns are assumed constant; actual fund returns vary."
        } else {
            "P is the amount invested once, R the expected annual return ÷ 100 and t the " +
                    "years, compounded yearly. Returns are assumed constant; actual fund " +
                    "returns vary."
        },
    )
}

/** Invested vs gains per year and the year-by-year table. */
@Composable
private fun SipGrowth(state: SipState) {
    val growth = state.result.yearly
    if (growth.isEmpty()) return
    val colors = TcTheme.colors

    val columns = remember(growth) {
        val sampled = ChartData.sample(growth, 30)
        Pair(
            sampled.map { listOf(it.invested, it.interest) },
            sampled.map { CalcFormat.number(it.years, 0) + "y" },
        )
    }
    ChartSection(title = "Invested and gains") {
        StackedColumnChart(
            columns = columns.first,
            colors = listOf(colors.chartInk, colors.chartSignal),
            xLabels = columns.second,
            seriesLabels = listOf("Invested", "Gains"),
        )
    }

    val stepUp = state.stepUpPercent > 0
    val rows = remember(growth, stepUp, state.monthly) {
        growth.map {
            buildList {
                add(CalcFormat.number(it.years, 0))
                if (stepUp) {
                    add(ChartFormat.amount(SipCalc.installmentForYear(state.monthly, state.stepUpPercent, it.years.toInt())))
                }
                add(ChartFormat.amount(it.invested))
                add(ChartFormat.amount(it.interest))
                add(ChartFormat.amount(it.balance))
            }
        }
    }
    ChartSection(title = "Year by year") {
        DataTable(
            headers = if (stepUp) {
                listOf("Year", "SIP", "Invested", "Gains", "Value")
            } else {
                listOf("Year", "Invested", "Gains", "Value")
            },
            rows = rows,
        )
    }
}

@ToolPreviews
@Composable
private fun SipContentPreview() {
    val inputState = SipInputState().apply {
        amount.updateText("10000")
        rate.updateText("12")
        years.updateText("10")
        stepUp.updateText("10")
    }
    ToolPreviewColumn {
        SipContent(
            inputState = inputState,
            state = SipState(
                result = SipCalc.sip(10_000.0, 12.0, 10, 10.0),
                stepUpPercent = 10.0,
                monthly = 10_000.0,
            ),
        )
    }
}

@ToolPreviews
@Composable
private fun SipContentEmptyPreview() {
    ToolPreviewColumn {
        SipContent(inputState = SipInputState(), state = SipState())
    }
}

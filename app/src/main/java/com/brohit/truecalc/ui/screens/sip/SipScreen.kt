package com.brohit.truecalc.ui.screens.sip

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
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
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current

    InputSection {
        UnitToggle(
            options = SipMode.entries,
            selected = inputState.mode,
            onSelect = { inputState.mode = it },
            label = { resources.getString(if (it == SipMode.SIP) R.string.sip_monthly else R.string.sip_lumpsum) },
        )
        NumberField(
            state = inputState.amount,
            label = stringResource(if (isSip) R.string.sip_monthly_investment else R.string.sip_total_investment),
            currency = true,
        )
        NumberField(
            state = inputState.rate,
            label = stringResource(R.string.sip_expected_return),
            suffix = "%",
        )
        NumberField(
            state = inputState.years,
            label = stringResource(R.string.sip_time_period),
            suffix = stringResource(R.string.unit_years),
            decimal = false,
            imeAction = if (isSip) ImeAction.Next else ImeAction.Done,
        )
        if (isSip) {
            NumberField(
                state = inputState.stepUp,
                label = stringResource(R.string.sip_stepup),
                suffix = "%",
                supportingText = stringResource(R.string.sip_stepup_help),
                imeAction = ImeAction.Done,
            )
        }
    }

    val years = inputState.years.text
    ResultHero(
        label = stringResource(R.string.sip_future_value),
        value = if (state.hasResult) state.futureValue else null,
        caption = if (state.hasResult) stringResource(R.string.sip_caption, years, state.gains) else null,
        emptyText = stringResource(if (isSip) R.string.sip_empty_sip else R.string.sip_empty_lump),
    )

    if (state.hasResult) {
        val colors = TcTheme.colors
        val rows = buildList {
            add(BreakdownRow(stringResource(R.string.sip_invested), state.invested))
            add(BreakdownRow(stringResource(R.string.sip_gains_est), state.gains))
            if (state.stepUpPercent > 0) {
                val lastYear = state.result.yearly.size
                add(
                    BreakdownRow(
                        stringResource(R.string.sip_monthly_in_year, lastYear),
                        SipCalc.installmentForYear(state.monthly, state.stepUpPercent, lastYear).toFixed2INR(),
                    )
                )
            }
            add(BreakdownRow(stringResource(R.string.sip_future_value), state.futureValue, emphasized = true))
        }
        BreakdownSection(
            rows = rows,
            chart = {
                StackedBar(
                    slices = listOf(
                        ChartSlice(stringResource(R.string.sip_invested), state.result.invested, colors.chartInk),
                        ChartSlice(stringResource(R.string.sip_gains), state.result.gains, colors.chartSignal),
                    ),
                    legendValues = false,
                )
            },
        )
        SipGrowth(state)
    }

    ToolInfo(
        formula = stringResource(if (isSip) R.string.sip_formula_sip else R.string.sip_formula_lump),
        notes = stringResource(if (isSip) R.string.sip_notes_sip else R.string.sip_notes_lump),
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
    ChartSection(title = stringResource(R.string.sip_chart_invested_gains)) {
        StackedColumnChart(
            columns = columns.first,
            colors = listOf(colors.chartInk, colors.chartSignal),
            xLabels = columns.second,
            seriesLabels = listOf(stringResource(R.string.sip_invested), stringResource(R.string.sip_gains)),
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
    ChartSection(title = stringResource(R.string.sip_year_by_year)) {
        DataTable(
            headers = if (stepUp) {
                listOf(
                    stringResource(R.string.sip_col_year), stringResource(R.string.sip_col_sip),
                    stringResource(R.string.sip_invested), stringResource(R.string.sip_gains),
                    stringResource(R.string.sip_col_value),
                )
            } else {
                listOf(
                    stringResource(R.string.sip_col_year), stringResource(R.string.sip_invested),
                    stringResource(R.string.sip_gains), stringResource(R.string.sip_col_value),
                )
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

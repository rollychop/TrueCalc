package com.brohit.truecalc.ui.screens.recurring_deposit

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
import com.brohit.truecalc.domain.calc.CompoundingFrequency
import com.brohit.truecalc.domain.calc.RecurringDepositCalc
import com.brohit.truecalc.domain.calc.RecurringInterval
import com.brohit.truecalc.domain.model.InvestmentResultState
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
import com.brohit.truecalc.ui.screens.compund_interest.CalculationType
import com.brohit.truecalc.ui.screens.compund_interest.getLabelFor
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.tools.ToolRegistry

@Composable
fun RecurringDepositScreen(
    navigator: AppNavigator,
    viewModel: RecurringDepositViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ToolScreen(
        tool = checkNotNull(ToolRegistry.forRoute(Route.Calculator.RecurringDeposit())),
        navigator = navigator,
        onReset = viewModel::reset,
        shareText = state.shareText,
    ) {
        RecurringDepositContent(inputState = viewModel.inputState, state = state)
    }
}

@Composable
fun RecurringDepositContent(
    inputState: RecurringDepositInputState,
    state: InvestmentResultState,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val timeUnit = if (inputState.isTimeInYears) stringResource(R.string.unit_years) else stringResource(R.string.unit_months)
    val yearsTitle = stringResource(R.string.unit_years_title)
    val monthsTitle = stringResource(R.string.unit_months_title)

    InputSection {
        NumberField(
            state = inputState.principal,
            label = stringResource(R.string.rd_installment_amount),
            currency = true,
        )
        OptionPicker(
            label = stringResource(R.string.rd_installment_freq),
            options = RecurringInterval.entries,
            selected = inputState.recurringInterval,
            onSelect = { inputState.recurringInterval = it },
            optionLabel = { resources.getString(it.labelRes()) },
        )
        NumberField(
            state = inputState.interestRate,
            label = stringResource(R.string.emi_interest_rate_pa),
            suffix = "%",
        )
        NumberField(
            state = inputState.time,
            label = stringResource(R.string.ci_time_period),
            suffix = timeUnit,
            imeAction = ImeAction.Done,
        )
        UnitToggle(
            options = listOf(true, false),
            selected = inputState.isTimeInYears,
            onSelect = { inputState.isTimeInYears = it },
            label = { if (it) yearsTitle else monthsTitle },
        )
    }

    MoreOptions(
        summary = stringResource(R.string.ci_summary_compounding, stringResource(inputState.compoundingFrequency.getLabelFor(CalculationType.FIXED))),
    ) {
        OptionPicker(
            label = stringResource(R.string.ci_compounding_freq_title),
            options = CompoundingFrequency.entries,
            selected = inputState.compoundingFrequency,
            onSelect = { inputState.compoundingFrequency = it },
            optionLabel = { resources.getString(it.getLabelFor(CalculationType.FIXED)) },
        )
    }

    ResultHero(
        label = stringResource(R.string.ci_maturity_amount),
        value = if (state.hasResult) state.finalAmount else null,
        caption = if (state.hasResult) stringResource(R.string.ci_interest_earned_caption, state.interestEarned) else null,
        emptyText = stringResource(R.string.rd_empty),
    )

    if (state.hasResult) {
        val colors = TcTheme.colors
        BreakdownSection(
            rows = listOf(BreakdownRow(stringResource(R.string.ci_maturity_amount), state.finalAmount, emphasized = true)),
            chart = {
                StackedBar(
                    slices = listOf(
                        ChartSlice(stringResource(R.string.ci_total_invested), state.principal, colors.chartInk),
                        ChartSlice(stringResource(R.string.ci_interest_earned), state.interest, colors.chartSignal),
                    ),
                    valueFormatter = { it.toFixed2INR() },
                )
            },
        )
        DepositGrowth(state)
    }

    ToolInfo(
        formula = stringResource(R.string.rd_formula),
        notes = stringResource(R.string.rd_notes),
    )
}

/** Invested vs interest per year and the year-by-year table. */
@Composable
private fun DepositGrowth(state: InvestmentResultState) {
    if (state.growth.isEmpty()) return
    val colors = TcTheme.colors

    val columns = remember(state.growth) {
        val sampled = ChartData.sample(state.growth, 30)
        Pair(
            sampled.map { listOf(it.invested, it.interest) },
            sampled.map { CalcFormat.number(it.years, 1) + "y" },
        )
    }
    ChartSection(title = stringResource(R.string.rd_invested_and_interest)) {
        StackedColumnChart(
            columns = columns.first,
            colors = listOf(colors.chartInk, colors.chartSignal),
            xLabels = columns.second,
            seriesLabels = listOf(stringResource(R.string.ci_invested), stringResource(R.string.label_interest)),
        )
    }

    val rows = remember(state.growth) {
        state.growth.map {
            listOf(
                CalcFormat.number(it.years, 2),
                ChartFormat.amount(it.invested),
                ChartFormat.amount(it.interest),
                ChartFormat.amount(it.balance),
            )
        }
    }
    ChartSection(title = stringResource(R.string.ci_year_by_year)) {
        DataTable(
            headers = listOf(
                stringResource(R.string.label_year),
                stringResource(R.string.ci_invested),
                stringResource(R.string.label_interest),
                stringResource(R.string.label_balance),
            ),
            rows = rows,
        )
    }
}

@ToolPreviews
@Composable
private fun RecurringDepositContentPreview() {
    val inputState = RecurringDepositInputState().apply {
        principal.updateText("1000")
        interestRate.updateText("7.5")
        time.updateText("1")
    }
    ToolPreviewColumn {
        RecurringDepositContent(
            inputState = inputState,
            state = InvestmentResultState(
                amount = 12498.0,
                interest = 498.0,
                principal = 12000.0,
                growth = RecurringDepositCalc.yearlyGrowth(
                    1000.0, 7.5, 5.0, RecurringInterval.MONTHLY, CompoundingFrequency.Quarterly
                ),
            ),
        )
    }
}

@ToolPreviews
@Composable
private fun RecurringDepositContentEmptyPreview() {
    ToolPreviewColumn {
        RecurringDepositContent(
            inputState = RecurringDepositInputState(),
            state = InvestmentResultState(),
        )
    }
}

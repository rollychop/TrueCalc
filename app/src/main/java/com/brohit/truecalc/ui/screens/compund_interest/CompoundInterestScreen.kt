package com.brohit.truecalc.ui.screens.compund_interest

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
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
private fun shortLabel(context: android.content.Context, type: String): String = when (type) {
    CalculationType.COMPOUND -> context.getString(R.string.ci_short_compound)
    CalculationType.SIMPLE -> context.getString(R.string.ci_short_simple)
    CalculationType.FIXED -> context.getString(R.string.ci_short_fd)
    else -> type
}

@Composable
fun CompoundInterestContent(
    inputState: CompoundInterestInputState,
    state: InvestmentResultState,
) {
    val type = inputState.calculationType
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val timeUnit = if (inputState.isTimeInYears) stringResource(R.string.unit_years) else stringResource(R.string.unit_months)
    val yearsTitle = stringResource(R.string.unit_years_title)
    val monthsTitle = stringResource(R.string.unit_months_title)

    InputSection {
        UnitToggle(
            options = CalculationType.entries,
            selected = type,
            onSelect = inputState::onCalculationTypeChange,
            label = { shortLabel(context, it) },
        )
        NumberField(
            state = inputState.principal,
            label = if (type == CalculationType.FIXED) stringResource(R.string.ci_deposit_amount) else stringResource(R.string.ci_principal_amount),
            currency = true,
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

    if (type != CalculationType.SIMPLE) {
        // Fixed deposits here are cumulative: the frequency is how often interest compounds, not a payout.
        val frequencyTitle = stringResource(R.string.ci_compounding_freq_title)
        MoreOptions(
            summary = stringResource(
                R.string.ci_summary_compounding,
                stringResource(inputState.compoundingFrequency.getLabelFor(type)),
            ),
        ) {
            OptionPicker(
                label = frequencyTitle,
                options = CompoundingFrequency.entries,
                selected = inputState.compoundingFrequency,
                onSelect = { inputState.compoundingFrequency = it },
                optionLabel = { resources.getString(it.getLabelFor(type)) },
            )
        }
    }

    ResultHero(
        label = if (type == CalculationType.FIXED) stringResource(R.string.ci_maturity_amount) else stringResource(R.string.ci_final_amount),
        value = if (state.hasResult) state.finalAmount else null,
        caption = if (state.hasResult) stringResource(R.string.ci_interest_earned_caption, state.interestEarned) else null,
        emptyText = stringResource(R.string.ci_empty),
    )

    if (state.hasResult) {
        val colors = TcTheme.colors
        val slices = listOf(
            ChartSlice(stringResource(R.string.ci_total_invested), state.principal, colors.chartInk),
            ChartSlice(stringResource(R.string.ci_interest_earned), state.interest, colors.chartSignal),
        )
        BreakdownSection(
            rows = listOf(
                BreakdownRow(
                    if (type == CalculationType.FIXED) stringResource(R.string.ci_maturity_amount) else stringResource(R.string.ci_final_amount),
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
                            centerLabel = stringResource(R.string.label_interest),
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
            formula = stringResource(R.string.ci_simple_formula),
            notes = stringResource(R.string.ci_simple_notes),
        )

        CalculationType.FIXED -> ToolInfo(
            formula = stringResource(R.string.ci_compound_formula),
            notes = stringResource(R.string.ci_compound_notes) + "\n\n" + stringResource(R.string.ci_fd_cumulative_note),
        )

        else -> ToolInfo(
            formula = stringResource(R.string.ci_compound_formula),
            notes = stringResource(R.string.ci_compound_notes),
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
        ChartSection(title = stringResource(R.string.ci_growth_over_time)) {
            LineChart(
                series = listOf(
                    LineSeries(stringResource(R.string.ci_invested), line.first, colors.chartInk),
                    LineSeries(stringResource(R.string.ci_value), line.second, colors.chartSignal, fill = true),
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
    ChartSection(title = stringResource(R.string.ci_year_by_year)) {
        DataTable(
            headers = listOf(
                stringResource(R.string.label_year),
                stringResource(R.string.label_interest),
                stringResource(R.string.label_balance),
            ),
            rows = rows,
        )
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

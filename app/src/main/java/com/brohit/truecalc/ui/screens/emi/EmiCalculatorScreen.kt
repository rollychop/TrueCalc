package com.brohit.truecalc.ui.screens.emi

import androidx.compose.ui.res.pluralStringResource
import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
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
import com.brohit.truecalc.domain.calc.EmiPrepayment
import com.brohit.truecalc.domain.calc.EmiPrepaymentCalc
import com.brohit.truecalc.domain.calc.EmiPrepaymentResult
import com.brohit.truecalc.domain.calc.EmiYearRow
import com.brohit.truecalc.domain.calc.PrepaymentFrequency
import com.brohit.truecalc.domain.calc.PrepaymentMode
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
import com.brohit.truecalc.ui.components.chart.StackedColumnChart
import com.brohit.truecalc.ui.components.kit.TcButton
import com.brohit.truecalc.ui.components.kit.TcButtonStyle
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
    val termUnit = if (inputState.isTermInYears) stringResource(R.string.unit_years) else stringResource(R.string.unit_months)

    val yearsTitle = stringResource(R.string.unit_years_title)
    val monthsTitle = stringResource(R.string.unit_months_title)

    InputSection {
        NumberField(
            state = inputState.principal,
            label = stringResource(R.string.emi_loan_amount),
            currency = true,
            decimal = false, // the principal validator accepts whole rupees only
        )
        NumberField(
            state = inputState.interestRate,
            label = stringResource(R.string.emi_interest_rate_pa),
            suffix = "%",
        )
        NumberField(
            state = inputState.term,
            label = stringResource(R.string.emi_tenure),
            suffix = termUnit,
            decimal = false,
            imeAction = ImeAction.Done,
        )
        UnitToggle(
            options = listOf(true, false),
            selected = inputState.isTermInYears,
            onSelect = { inputState.isTermInYears = it },
            label = { if (it) yearsTitle else monthsTitle },
        )
    }

    MoreOptions(
        title = stringResource(R.string.emi_fixed_charges),
        summary = if (fixedCharges.isEmpty()) stringResource(R.string.emi_none_added) else pluralStringResource(R.plurals.emi_charges_added, fixedCharges.size, fixedCharges.size),
    ) {
        if (fixedCharges.isEmpty()) {
            Text(
                text = stringResource(R.string.emi_charges_hint),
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
            text = stringResource(R.string.emi_manage_charges),
            onClick = onManageCharges,
            style = TcButtonStyle.Quiet,
            icon = Icons.Rounded.Tune,
            modifier = Modifier.align(Alignment.End),
        )
    }

    PrepaymentOptions(inputState)

    // In reduce-EMI mode the readout shows the EMI after the first prepayment.
    val reducedEmi = state.prepayment?.takeIf { it.mode == PrepaymentMode.REDUCE_EMI }
    ResultHero(
        label = stringResource(if (reducedEmi != null) R.string.emi_new_monthly else R.string.emi_monthly),
        value = when {
            !state.hasResult -> null
            reducedEmi != null -> reducedEmi.emiAfterFirstPrepayment.toFixed2INR()
            else -> state.monthlyPayment
        },
        caption = when {
            !state.hasResult -> null
            reducedEmi != null -> stringResource(R.string.emi_caption_was, state.monthlyPayment, inputState.term.text, termUnit)
            else -> stringResource(if (inputState.isTermInYears) R.string.emi_caption_years else R.string.emi_caption_months, inputState.term.text)
        },
        emptyText = stringResource(R.string.emi_empty),
    )

    if (state.hasResult) {
        val colors = TcTheme.colors
        val slices = buildList {
            add(ChartSlice(stringResource(R.string.label_principal), state.principalAmount, colors.chartInk))
            add(ChartSlice(stringResource(R.string.label_interest), state.ti, colors.chartSignal))
            if (state.tc > 0) add(ChartSlice(stringResource(R.string.label_charges), state.tc, colors.chartSage))
        }
        val rows = buildList {
            if (fixedCharges.isNotEmpty()) {
                add(BreakdownRow(stringResource(R.string.emi_effective_rate), state.effectiveInterestRate))
            }
            add(BreakdownRow(stringResource(R.string.label_total_payment), state.totalPaid, emphasized = true))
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
                        centerLabel = stringResource(R.string.label_interest),
                        centerValue = sharePercent(state.ti, state.tp),
                    )
                    ChartLegend(slices = slices, valueFormatter = { it.toFixed2INR() })
                }
            },
        )
        state.prepayment?.let { PrepaymentResultSection(it, state) }
        EmiSchedule(state)
    }

    ToolInfo(
        formula = stringResource(R.string.emi_formula),
        notes = stringResource(R.string.emi_formula_notes),
    )
}

/** Optional one-time and recurring prepayment, and what to do with it. */
@Composable
private fun PrepaymentOptions(inputState: EmiCalculatorInputState) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val plan = inputState.prepaymentPlan()
    val summary = when {
        plan == null -> stringResource(R.string.pp_none)
        inputState.prepayMode == PrepaymentMode.REDUCE_TENURE -> stringResource(R.string.pp_reduce_tenure)
        else -> stringResource(R.string.pp_reduce_emi)
    }
    MoreOptions(
        title = stringResource(R.string.pp_title),
        summary = summary,
        initiallyExpanded = plan != null,
    ) {
        NumberField(
            state = inputState.prepayOnce,
            label = stringResource(R.string.pp_one_time),
            currency = true,
        )
        NumberField(
            state = inputState.prepayOnceMonth,
            label = stringResource(R.string.pp_paid_in_month),
            placeholder = EmiCalculatorInputState.DEFAULT_PREPAY_MONTH.toString(),
            suffix = stringResource(R.string.pp_of_the_loan),
            decimal = false,
            supportingText = stringResource(R.string.pp_month1),
        )
        NumberField(
            state = inputState.prepayExtra,
            label = stringResource(R.string.pp_regular_extra),
            currency = true,
        )
        OptionPicker(
            label = stringResource(R.string.pp_extra_every),
            options = PrepaymentFrequency.entries,
            selected = inputState.prepayExtraFrequency,
            onSelect = { inputState.prepayExtraFrequency = it },
            optionLabel = { resources.getString(if (it == PrepaymentFrequency.MONTHLY) R.string.pp_month else R.string.pp_year) },
        )
        NumberField(
            state = inputState.prepayExtraStartMonth,
            label = stringResource(R.string.pp_starts_in),
            placeholder = inputState.prepayExtraFrequency.everyMonths.toString(),
            suffix = stringResource(R.string.pp_of_the_loan),
            decimal = false,
            imeAction = ImeAction.Done,
        )
        OptionPicker(
            label = stringResource(R.string.pp_use_to),
            options = PrepaymentMode.entries,
            selected = inputState.prepayMode,
            onSelect = { inputState.prepayMode = it },
            optionLabel = { resources.getString(if (it == PrepaymentMode.REDUCE_TENURE) R.string.pp_reduce_tenure else R.string.pp_reduce_emi) },
        )
    }
}

/** Interest saved, new tenure / EMI and the with-vs-without comparison. */
@Composable
private fun PrepaymentResultSection(result: EmiPrepaymentResult, state: EmiCalculatorState) {
    val colors = TcTheme.colors
    val rows = buildList {
        add(BreakdownRow(stringResource(R.string.pp_interest_saved), result.interestSaved.toFixed2INR(), emphasized = true))
        if (result.mode == PrepaymentMode.REDUCE_EMI) {
            add(BreakdownRow(stringResource(R.string.pp_new_emi), result.emiAfterFirstPrepayment.toFixed2INR()))
            if (result.finalEmi < result.emiAfterFirstPrepayment - 0.005) {
                add(BreakdownRow(stringResource(R.string.pp_emi_after_last), result.finalEmi.toFixed2INR()))
            }
        }
        add(BreakdownRow(stringResource(R.string.pp_closes_in), CalcFormat.tenure(result.months)))
        if (result.monthsSaved > 0) add(BreakdownRow(stringResource(R.string.pp_time_saved), CalcFormat.tenure(result.monthsSaved)))
        add(BreakdownRow(stringResource(R.string.pp_total_prepaid), result.totalPrepaid.toFixed2INR()))
        add(BreakdownRow(stringResource(R.string.pp_interest_without), result.originalInterest.toFixed2INR()))
        add(BreakdownRow(stringResource(R.string.pp_interest_with), result.totalInterest.toFixed2INR()))
    }
    BreakdownSection(
        title = stringResource(R.string.pp_with),
        rows = rows,
        chart = {
            StackedBar(
                slices = listOf(
                    ChartSlice(stringResource(R.string.pp_interest_paid), result.totalInterest, colors.chartSignal),
                    ChartSlice(stringResource(R.string.pp_interest_saved), result.interestSaved, colors.chartSage),
                ),
                legendValues = false,
            )
        },
    )

    val loan = state.principalAmount + state.tc
    val balance = remember(state.yearly, state.prepaymentYearly, loan) {
        val without = state.yearly
        val withPrepay = state.prepaymentYearly
        val years = without.size
        val sampled = ChartData.sample((0 until years).toList(), 60)
        Triple(
            listOf(loan) + sampled.map { without[it].balance },
            listOf(loan) + sampled.map { withPrepay.getOrNull(it)?.balance ?: 0.0 },
            listOf("0y") + sampled.map { "${it + 1}y" },
        )
    }
    ChartSection(title = stringResource(R.string.pp_balance_chart)) {
        LineChart(
            series = listOf(
                LineSeries(stringResource(R.string.pp_without_series), balance.first, colors.chartInk),
                LineSeries(stringResource(R.string.pp_with_series), balance.second, colors.chartSignal, fill = true),
            ),
            xLabels = balance.third,
            yFormatter = ChartFormat::rupeesCompact,
        )
    }

    val tableRows = remember(state.yearly, state.prepaymentYearly) {
        comparisonRows(state.yearly, state.prepaymentYearly)
    }
    ChartSection(title = stringResource(R.string.pp_amort_with)) {
        DataTable(
            headers = listOf(
                stringResource(R.string.label_year), stringResource(R.string.pp_col_prepaid),
                stringResource(R.string.label_interest), stringResource(R.string.label_balance),
                stringResource(R.string.pp_col_without),
            ),
            rows = tableRows,
        )
    }
}

/**
 * One row per year with prepayment (prepaid, interest, closing balance) next to the closing
 * balance without prepayment.
 */
private fun comparisonRows(without: List<EmiYearRow>, withPrepay: List<EmiYearRow>): List<List<String>> =
    withPrepay.map { row ->
        listOf(
            "${row.year}",
            ChartFormat.compact(row.prepayment),
            ChartFormat.compact(row.interestPart),
            ChartFormat.compact(row.balance),
            ChartFormat.compact(without.getOrNull(row.year - 1)?.balance ?: 0.0),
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
    ChartSection(title = stringResource(R.string.emi_balance_over_time)) {
        LineChart(
            series = listOf(LineSeries(stringResource(R.string.label_balance), balance.first, colors.chartInk, fill = true)),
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
    ChartSection(title = stringResource(R.string.emi_yearly_split)) {
        StackedColumnChart(
            columns = split.first,
            colors = listOf(colors.chartInk, colors.chartSignal),
            xLabels = split.second,
            seriesLabels = listOf(stringResource(R.string.label_principal), stringResource(R.string.label_interest)),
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
    ChartSection(title = stringResource(if (state.prepayment != null) R.string.emi_amortization_without else R.string.emi_amortization)) {
        DataTable(
            headers = listOf(
                stringResource(R.string.label_year),
                stringResource(R.string.label_principal),
                stringResource(R.string.label_interest),
                stringResource(R.string.label_balance),
            ),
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
        prepayExtra.updateText("50000")
        prepayExtraFrequency = PrepaymentFrequency.YEARLY
    }
    val previewPrepayment = checkNotNull(
        EmiPrepaymentCalc.calculate(
            1_000_200.0, 10.0, 240,
            EmiPrepayment(recurringAmount = 50_000.0, recurringFrequency = PrepaymentFrequency.YEARLY),
        )
    )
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
                prepayment = previewPrepayment,
                prepaymentYearly = EmiCalc.yearlySchedule(previewPrepayment.schedule),
            ),
            fixedCharges = listOf(FixedCharge(0, "Stamp duty", 200.0, false)),
            onManageCharges = {},
        )
    }
}

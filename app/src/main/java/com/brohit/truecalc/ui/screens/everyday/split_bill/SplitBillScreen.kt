package com.brohit.truecalc.ui.screens.everyday.split_bill

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.core.TextUtils.toFixed2INR
import com.brohit.truecalc.ui.components.chart.ChartSlice
import com.brohit.truecalc.ui.components.chart.StackedBar
import com.brohit.truecalc.ui.components.tool.BreakdownRow
import com.brohit.truecalc.ui.components.tool.BreakdownSection
import com.brohit.truecalc.ui.components.tool.ChipSelector
import com.brohit.truecalc.ui.components.tool.InputSection
import com.brohit.truecalc.ui.components.tool.MoreOptions
import com.brohit.truecalc.ui.components.tool.NumberField
import com.brohit.truecalc.ui.components.tool.ResultHero
import com.brohit.truecalc.ui.components.tool.SwitchRow
import com.brohit.truecalc.ui.components.tool.ToolInfo
import com.brohit.truecalc.ui.components.tool.ToolPreviewColumn
import com.brohit.truecalc.ui.components.tool.ToolPreviews
import com.brohit.truecalc.ui.components.tool.ToolScreen
import com.brohit.truecalc.ui.navigation.AppNavigator
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.tools.ToolRegistry

@Composable
fun SplitBillScreen(
    navigator: AppNavigator,
    viewModel: SplitBillViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ToolScreen(
        tool = checkNotNull(ToolRegistry.forRoute(Route.Calculator.SplitBill())),
        navigator = navigator,
        onReset = viewModel::reset,
        shareText = state.shareText,
    ) {
        SplitBillContent(inputState = viewModel.inputState, state = state)
    }
}

@Composable
fun SplitBillContent(
    inputState: SplitBillInputState,
    state: SplitBillResultState,
) {
    InputSection {
        NumberField(state = inputState.bill, label = stringResource(R.string.sb_bill_amount), currency = true)
        NumberField(state = inputState.people, label = stringResource(R.string.sb_people), decimal = false, suffix = stringResource(R.string.unit_people))
        ChipSelector(
            label = stringResource(R.string.sb_tip),
            presets = TipPresets,
            state = inputState.tip,
            presetLabel = { "$it%" },
            customFieldLabel = stringResource(R.string.sb_custom_tip),
            suffix = "%",
        )
    }

    MoreOptions(summary = if (inputState.roundUp) stringResource(R.string.sb_summary_round) else stringResource(R.string.sb_summary_exact)) {
        SwitchRow(
            label = stringResource(R.string.sb_round_up),
            checked = inputState.roundUp,
            onCheckedChange = { inputState.roundUp = it },
            supportingText = stringResource(R.string.sb_round_help),
        )
    }

    ResultHero(
        label = stringResource(R.string.sb_each_pays),
        value = state.perPerson,
        caption = state.caption,
        emptyText = state.emptyText,
    )

    if (state.perPerson != null) {
        val colors = TcTheme.colors
        BreakdownSection(
            rows = state.rows,
            // Only worth a bar when there is a tip to compare against the bill.
            chart = if (state.tipAmount > 0.0 && state.billAmount > 0.0) {
                {
                    StackedBar(
                        slices = listOf(
                            ChartSlice(stringResource(R.string.sb_bill), state.billAmount, colors.chartInk),
                            ChartSlice(stringResource(R.string.sb_tip), state.tipAmount, colors.chartSignal),
                        ),
                        valueFormatter = { it.toFixed2INR() },
                        legendValues = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else null,
        )
    }

    ToolInfo(
        formula = stringResource(R.string.sb_formula),
        notes = stringResource(R.string.sb_notes),
    )
}

@ToolPreviews
@Composable
private fun SplitBillContentPreview() {
    val inputState = SplitBillInputState().apply {
        bill.updateText("2000")
        people.updateText("4")
        tip.updateText("10")
    }
    ToolPreviewColumn {
        SplitBillContent(
            inputState = inputState,
            state = SplitBillResultState(
                perPerson = "₹550.00",
                caption = "Total ₹2,200.00 incl. ₹200.00 tip, split 4 ways",
                rows = listOf(
                    BreakdownRow("Bill", "₹2,000.00"),
                    BreakdownRow("Tip (10%)", "₹200.00"),
                    BreakdownRow("Each person pays", "₹550.00", emphasized = true),
                ),
                billAmount = 2000.0,
                tipAmount = 200.0,
            ),
        )
    }
}

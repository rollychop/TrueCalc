package com.brohit.truecalc.ui.screens.everyday.date

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.domain.calc.DateCalcMode
import com.brohit.truecalc.domain.calc.DateUnit
import com.brohit.truecalc.ui.components.tool.BreakdownRow
import com.brohit.truecalc.ui.components.tool.BreakdownSection
import com.brohit.truecalc.ui.components.tool.DateField
import com.brohit.truecalc.ui.components.tool.InputSection
import com.brohit.truecalc.ui.components.tool.MoreOptions
import com.brohit.truecalc.ui.components.tool.NumberField
import com.brohit.truecalc.ui.components.tool.ResultHero
import com.brohit.truecalc.ui.components.tool.SwitchRow
import com.brohit.truecalc.ui.components.tool.ToolInfo
import com.brohit.truecalc.ui.components.tool.ToolPreviewColumn
import com.brohit.truecalc.ui.components.tool.ToolPreviews
import com.brohit.truecalc.ui.components.tool.ToolScreen
import com.brohit.truecalc.ui.components.tool.UnitToggle
import com.brohit.truecalc.ui.navigation.AppNavigator
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.tools.ToolRegistry
import java.time.LocalDate

@Composable
fun DateCalculatorScreen(
    navigator: AppNavigator,
    viewModel: DateCalculatorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ToolScreen(
        tool = checkNotNull(ToolRegistry.forRoute(Route.Calculator.DateCalc())),
        navigator = navigator,
        onReset = viewModel::reset,
        shareText = state.shareText,
    ) {
        DateCalculatorContent(inputState = viewModel.inputState, state = state)
    }
}

@Composable
fun DateCalculatorContent(
    inputState: DateCalculatorInputState,
    state: DateCalculatorResultState,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    InputSection {
        UnitToggle(
            options = DateCalcMode.entries,
            selected = inputState.mode,
            onSelect = { inputState.mode = it },
            label = { resources.getString(it.labelRes()) },
        )
        DateField(
            label = stringResource(R.string.dc_start_date),
            date = inputState.start,
            onDateChange = { inputState.start = it },
        )
        when (inputState.mode) {
            DateCalcMode.Between -> {
                DateField(
                    label = stringResource(R.string.dc_end_date),
                    date = inputState.end,
                    onDateChange = { inputState.end = it },
                )
            }
            DateCalcMode.AddSubtract -> {
                UnitToggle(
                    options = listOf(false, true),
                    selected = inputState.subtract,
                    onSelect = { inputState.subtract = it },
                    label = { resources.getString(if (it) R.string.dc_subtract else R.string.dc_add) },
                )
                NumberField(
                    state = inputState.amount,
                    label = stringResource(R.string.label_amount),
                    decimal = false,
                    suffix = stringResource(inputState.unit.labelRes()).lowercase(),
                    imeAction = ImeAction.Done,
                )
                UnitToggle(
                    options = DateUnit.entries,
                    selected = inputState.unit,
                    onSelect = { inputState.unit = it },
                    label = { resources.getString(it.labelRes()) },
                )
            }
        }
    }

    if (inputState.mode == DateCalcMode.Between) {
        MoreOptions(summary = if (inputState.includeEndDate) stringResource(R.string.dc_end_included) else stringResource(R.string.dc_end_not_counted)) {
            SwitchRow(
                label = stringResource(R.string.dc_include_end),
                checked = inputState.includeEndDate,
                onCheckedChange = { inputState.includeEndDate = it },
                supportingText = stringResource(R.string.dc_include_end_help),
            )
        }
    }

    ResultHero(
        label = state.heroLabel,
        value = state.heroValue,
        caption = state.caption,
        emptyText = state.emptyText,
    )

    if (state.heroValue != null) {
        BreakdownSection(rows = state.rows, title = stringResource(R.string.pct_details))
    }

    ToolInfo(
        formula = when (inputState.mode) {
            DateCalcMode.Between -> stringResource(R.string.dc_formula_between)
            DateCalcMode.AddSubtract -> stringResource(R.string.dc_formula_add)
        },
        notes = when (inputState.mode) {
            DateCalcMode.Between -> stringResource(R.string.dc_notes_between)
            DateCalcMode.AddSubtract -> stringResource(R.string.dc_notes_add)
        },
    )
}

@ToolPreviews
@Composable
private fun DateCalculatorContentPreview() {
    val inputState = DateCalculatorInputState().apply {
        start = LocalDate.of(2026, 1, 1)
        end = LocalDate.of(2026, 12, 31)
    }
    ToolPreviewColumn {
        DateCalculatorContent(
            inputState = inputState,
            state = DateCalculatorResultState(
                heroValue = "364 days",
                caption = "Thu, 1 Jan 2026 to Thu, 31 Dec 2026",
                rows = listOf(
                    BreakdownRow("Weeks and days", "52 weeks, 0 days"),
                    BreakdownRow("Working days (Mon–Fri)", "260 days", emphasized = true),
                ),
            ),
        )
    }
}

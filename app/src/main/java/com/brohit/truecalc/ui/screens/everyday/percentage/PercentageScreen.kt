package com.brohit.truecalc.ui.screens.everyday.percentage

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.domain.calc.CalcFormat
import com.brohit.truecalc.domain.calc.ChangeDirection
import com.brohit.truecalc.domain.calc.PercentageMode
import com.brohit.truecalc.ui.components.chart.ChartSlice
import com.brohit.truecalc.ui.components.chart.StackedBar
import com.brohit.truecalc.ui.components.tool.BreakdownRow
import com.brohit.truecalc.ui.components.tool.BreakdownSection
import com.brohit.truecalc.ui.components.tool.InputSection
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
import com.brohit.truecalc.ui.theme.Sizes
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.theme.numberMedium
import com.brohit.truecalc.ui.tools.ToolRegistry

@Composable
fun PercentageScreen(
    navigator: AppNavigator,
    viewModel: PercentageViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ToolScreen(
        tool = checkNotNull(ToolRegistry.forRoute(Route.Calculator.Percentage())),
        navigator = navigator,
        onReset = viewModel::reset,
        shareText = state.shareText,
    ) {
        PercentageContent(inputState = viewModel.inputState, state = state)
    }
}

@Composable
fun PercentageContent(
    inputState: PercentageInputState,
    state: PercentageResultState,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val labels = inputState.mode.fieldLabels()
    InputSection {
        OptionPicker(
            label = stringResource(R.string.pct_calculate),
            options = PercentageMode.entries,
            selected = inputState.mode,
            onSelect = { inputState.mode = it },
            optionLabel = { resources.getString(it.labelRes()) },
        )
        NumberField(state = inputState.first, label = stringResource(labels.first), suffix = labels.firstSuffix)
        NumberField(
            state = inputState.second,
            label = stringResource(labels.second),
            suffix = labels.secondSuffix,
            imeAction = ImeAction.Done,
        )
        if (inputState.mode == PercentageMode.ApplyChange) {
            UnitToggle(
                options = ChangeDirection.entries,
                selected = inputState.direction,
                onSelect = { inputState.direction = it },
                label = { resources.getString(it.labelRes()) },
            )
        }
    }

    ResultHero(
        label = state.label,
        value = state.value,
        caption = state.caption,
        emptyText = state.emptyText,
    )

    if (state.value != null && state.rows.isNotEmpty()) {
        BreakdownSection(
            rows = state.rows,
            title = stringResource(R.string.pct_details),
            chart = percentageChart(state),
        )
    }

    ToolInfo(
        formula = when (inputState.mode) {
            PercentageMode.PercentOf -> stringResource(R.string.pct_formula_percent_of)
            PercentageMode.WhatPercent -> stringResource(R.string.pct_formula_what)
            PercentageMode.Change -> stringResource(R.string.pct_formula_change)
            PercentageMode.ApplyChange -> stringResource(R.string.pct_formula_apply)
        },
        notes = stringResource(R.string.pct_notes),
    )
}

/** Part/remainder bar for share questions, before/after line for change questions. */
@Composable
private fun percentageChart(state: PercentageResultState): (@Composable () -> Unit)? {
    val part = state.part
    val whole = state.whole
    val before = state.before
    val after = state.after
    val change = state.changeText
    val colors = TcTheme.colors
    return when {
        part != null && whole != null -> {
            {
                StackedBar(
                    slices = listOf(
                        ChartSlice(stringResource(R.string.pct_part), part, colors.chartInk),
                        ChartSlice(stringResource(R.string.pct_remainder), (whole - part).coerceAtLeast(0.0), colors.chartSage),
                    ),
                    valueFormatter = { CalcFormat.number(it, maxDecimals = 4) },
                    legendValues = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        before != null && after != null && change != null -> {
            { ChangeSummary(before = before, after = after, change = change, sign = state.changeSign) }
        }
        else -> null
    }
}

@Composable
private fun ChangeSummary(before: String, after: String, change: String, sign: Int) {
    val colors = TcTheme.colors
    val scheme = MaterialTheme.colorScheme
    val tint = when {
        sign > 0 -> colors.positive
        sign < 0 -> colors.negative
        else -> scheme.onSurfaceVariant
    }
    val direction = when {
        sign > 0 -> stringResource(R.string.pct_change_increase)
        sign < 0 -> stringResource(R.string.pct_change_decrease)
        else -> stringResource(R.string.pct_no_change)
    }
    val changeDescription = stringResource(R.string.pct_change_cd, before, after, direction, change)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = changeDescription
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        LabelledNumber(label = stringResource(R.string.pct_before), value = before, modifier = Modifier.weight(1f))
        LabelledNumber(label = stringResource(R.string.pct_after), value = after, modifier = Modifier.weight(1f))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(
                imageVector = when {
                    sign > 0 -> Icons.Rounded.ArrowUpward
                    sign < 0 -> Icons.Rounded.ArrowDownward
                    else -> Icons.Rounded.Remove
                },
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(Sizes.icon),
            )
            Text(text = change, style = MaterialTheme.typography.numberMedium, color = tint)
        }
    }
}

@Composable
private fun LabelledNumber(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.numberMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@ToolPreviews
@Composable
private fun PercentageContentPreview() {
    val inputState = PercentageInputState().apply {
        mode = PercentageMode.Change
        first.updateText("80")
        second.updateText("100")
    }
    ToolPreviewColumn {
        PercentageContent(
            inputState = inputState,
            state = PercentageResultState(
                label = "Change from 80 to 100",
                value = "+25%",
                caption = "Increase",
                rows = listOf(BreakdownRow("Difference", "+20"), BreakdownRow("New value as % of old", "125%")),
                before = "80",
                after = "100",
                changeText = "+25%",
                changeSign = 1,
            ),
        )
    }
}

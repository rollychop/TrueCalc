package com.brohit.truecalc.ui.screens.everyday.discount

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.core.TextUtils.toFixed2INR
import com.brohit.truecalc.ui.components.chart.ChartSlice
import com.brohit.truecalc.ui.components.chart.StackedBar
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
import com.brohit.truecalc.ui.navigation.AppNavigator
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.tools.ToolRegistry

@Composable
fun DiscountScreen(
    navigator: AppNavigator,
    viewModel: DiscountViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ToolScreen(
        tool = checkNotNull(ToolRegistry.forRoute(Route.Calculator.Discount())),
        navigator = navigator,
        onReset = viewModel::reset,
        shareText = state.shareText,
    ) {
        DiscountContent(inputState = viewModel.inputState, state = state)
    }
}

@Composable
fun DiscountContent(
    inputState: DiscountInputState,
    state: DiscountResultState,
) {
    InputSection {
        NumberField(state = inputState.price, label = stringResource(R.string.disc_original_price), currency = true)
        NumberField(
            state = inputState.discount,
            label = stringResource(R.string.disc_discount),
            suffix = stringResource(R.string.disc_off_suffix),
            imeAction = ImeAction.Done,
        )
    }

    val extras = listOfNotNull(
        inputState.secondDiscount.text.takeIf { it.isNotBlank() }?.let { stringResource(R.string.disc_extra_chip, it) },
        inputState.flatOff.text.takeIf { it.isNotBlank() }?.let { stringResource(R.string.disc_flat_chip, it) },
    )
    MoreOptions(
        title = stringResource(R.string.disc_extra_title),
        summary = extras.joinToString(", ").ifEmpty { stringResource(R.string.disc_extra_summary_empty) },
    ) {
        NumberField(
            state = inputState.secondDiscount,
            label = stringResource(R.string.disc_extra_label),
            suffix = "%",
            supportingText = stringResource(R.string.disc_extra_help),
        )
        NumberField(
            state = inputState.flatOff,
            label = stringResource(R.string.disc_flat_label),
            currency = true,
            supportingText = stringResource(R.string.disc_flat_help),
            imeAction = ImeAction.Done,
        )
    }

    ResultHero(
        label = stringResource(R.string.disc_final_price),
        value = state.finalPrice,
        caption = state.finalPrice?.let { stringResource(R.string.disc_caption, state.saved, state.effectivePercent) },
        emptyText = state.emptyText,
    )

    if (state.finalPrice != null) {
        val colors = TcTheme.colors
        BreakdownSection(
            rows = state.rows,
            chart = if (state.finalAmount + state.savedAmount > 0.0) {
                {
                    StackedBar(
                        slices = listOf(
                            ChartSlice(stringResource(R.string.disc_you_pay), state.finalAmount, colors.chartInk),
                            ChartSlice(stringResource(R.string.disc_you_save), state.savedAmount, colors.chartSignal),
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
        formula = stringResource(R.string.disc_formula),
        notes = stringResource(R.string.disc_notes),
    )
}

@ToolPreviews
@Composable
private fun DiscountContentPreview() {
    val inputState = DiscountInputState().apply {
        price.updateText("1000")
        discount.updateText("20")
        secondDiscount.updateText("10")
    }
    ToolPreviewColumn {
        DiscountContent(
            inputState = inputState,
            state = DiscountResultState(
                finalPrice = "₹720.00",
                saved = "₹280.00",
                effectivePercent = "28%",
                rows = listOf(
                    BreakdownRow("Original price", "₹1,000.00"),
                    BreakdownRow("Discount (20%)", "− ₹200.00"),
                    BreakdownRow("Extra discount (10%)", "− ₹80.00"),
                    BreakdownRow("Final price", "₹720.00", emphasized = true),
                ),
                finalAmount = 720.0,
                savedAmount = 280.0,
            ),
        )
    }
}

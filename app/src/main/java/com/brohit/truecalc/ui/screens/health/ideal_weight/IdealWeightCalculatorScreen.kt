package com.brohit.truecalc.ui.screens.health.ideal_weight

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.domain.calc.BmiCalc
import com.brohit.truecalc.domain.calc.Gender
import com.brohit.truecalc.ui.components.chart.DataTable
import com.brohit.truecalc.ui.components.tool.InputSection
import com.brohit.truecalc.ui.components.tool.NumberField
import com.brohit.truecalc.ui.components.tool.OptionPicker
import com.brohit.truecalc.ui.components.tool.ResultHero
import com.brohit.truecalc.ui.components.tool.ToolInfo
import com.brohit.truecalc.ui.components.tool.ToolPreviewColumn
import com.brohit.truecalc.ui.components.tool.ToolPreviews
import com.brohit.truecalc.ui.components.tool.ToolScreen
import com.brohit.truecalc.ui.navigation.AppNavigator
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.screens.health.labelRes
import com.brohit.truecalc.ui.tools.ToolRegistry

@Composable
fun IdealWeightCalculatorScreen(
    navigator: AppNavigator,
    viewModel: IdealWeightCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ToolScreen(
        tool = checkNotNull(ToolRegistry.forRoute(Route.Calculator.IdealWeight())),
        navigator = navigator,
        onReset = viewModel::reset,
        shareText = state.shareText,
    ) {
        IdealWeightCalculatorContent(inputState = viewModel.inputState, state = state)
    }
}

@Composable
fun IdealWeightCalculatorContent(
    inputState: IdealWeightInputState,
    state: IdealWeightResultState,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    InputSection {
        NumberField(
            state = inputState.height,
            label = stringResource(R.string.health_height),
            suffix = "cm",
            imeAction = ImeAction.Done,
        )
        OptionPicker(
            label = stringResource(R.string.health_gender),
            options = Gender.entries.map { it.label },
            selected = inputState.gender,
            onSelect = { inputState.gender = it },
            optionLabel = { resources.getString(Gender.fromLabel(it).labelRes()) },
        )
    }

    val hasResult = state.idealWeight.isNotEmpty()
    val healthyBmiLabel = stringResource(R.string.iw_healthy_bmi, BmiCalc.HEALTHY_MIN, BmiCalc.HEALTHY_MAX)
    ResultHero(
        label = stringResource(R.string.iw_ideal),
        value = if (hasResult) "${state.idealWeight} kg" else null,
        caption = when {
            !hasResult -> null
            state.belowFormulaRange -> stringResource(R.string.iw_caption_bmi)
            else -> stringResource(R.string.iw_caption)
        },
        emptyText = stringResource(R.string.iw_empty),
    )

    if (hasResult && state.formulas.isNotEmpty()) {
        InputSection(title = stringResource(R.string.iw_compare)) {
            DataTable(
                headers = listOf(stringResource(R.string.iw_formula_header), "kg"),
                rows = state.formulas.map { (name, kg) -> listOf(name, kg) } +
                        listOfNotNull(
                            state.healthyRange?.let {
                                listOf(healthyBmiLabel, it)
                            }
                        ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    ToolInfo(
        formula = stringResource(R.string.iw_formula),
        notes = stringResource(R.string.iw_notes),
    )
}

@ToolPreviews
@Composable
private fun IdealWeightCalculatorContentPreview() {
    val inputState = IdealWeightInputState().apply { height.updateText("180") }
    ToolPreviewColumn {
        IdealWeightCalculatorContent(
            inputState = inputState,
            state = IdealWeightResultState(
                idealWeight = "75.0",
                formulas = listOf(
                    "Devine (1974)" to "75.0",
                    "Robinson (1983)" to "72.6",
                    "Miller (1983)" to "71.5",
                    "Hamwi (1964)" to "77.3",
                ),
                healthyRange = "59.9 – 80.7",
            ),
        )
    }
}

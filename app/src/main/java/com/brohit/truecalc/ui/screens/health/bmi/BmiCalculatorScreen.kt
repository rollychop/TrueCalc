package com.brohit.truecalc.ui.screens.health.bmi

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.domain.calc.BmiCalc
import com.brohit.truecalc.domain.calc.BmiCategory
import com.brohit.truecalc.ui.components.chart.GaugeBand
import com.brohit.truecalc.ui.components.chart.ScaleGauge
import com.brohit.truecalc.ui.components.kit.TcDot
import com.brohit.truecalc.ui.components.tool.BreakdownRow
import com.brohit.truecalc.ui.components.tool.BreakdownSection
import com.brohit.truecalc.ui.components.tool.InputSection
import com.brohit.truecalc.ui.components.tool.NumberField
import com.brohit.truecalc.ui.components.tool.ResultHero
import com.brohit.truecalc.ui.components.tool.ToolInfo
import com.brohit.truecalc.ui.components.tool.ToolPreviewColumn
import com.brohit.truecalc.ui.components.tool.ToolPreviews
import com.brohit.truecalc.ui.components.tool.ToolScreen
import com.brohit.truecalc.ui.navigation.AppNavigator
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.screens.health.labelRes
import com.brohit.truecalc.ui.tools.ToolRegistry

@Composable
fun BMICalculatorScreen(
    navigator: AppNavigator,
    viewModel: BMICalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ToolScreen(
        tool = checkNotNull(ToolRegistry.forRoute(Route.Calculator.Bmi())),
        navigator = navigator,
        onReset = viewModel::reset,
        shareText = state.shareText,
    ) {
        BmiCalculatorContent(inputState = viewModel.inputState, state = state)
    }
}

@Composable
fun BmiCalculatorContent(
    inputState: BMIInputState,
    state: BMIResultState,
) {
    InputSection {
        NumberField(state = inputState.weight, label = stringResource(R.string.health_weight), suffix = "kg")
        NumberField(
            state = inputState.height,
            label = stringResource(R.string.health_height),
            suffix = "cm",
            imeAction = ImeAction.Done,
        )
    }

    val hasResult = state.bmiValue.isNotEmpty()
    ResultHero(
        label = stringResource(R.string.bmi_your),
        value = state.bmiValue.ifEmpty { null },
        caption = if (hasResult) {
            stringResource(R.string.bmi_healthy_range, BmiCalc.HEALTHY_MIN, BmiCalc.HEALTHY_MAX)
        } else null,
        emptyText = stringResource(R.string.bmi_empty),
        supporting = state.bmiCategory?.let { category -> { BmiCategoryLabel(category) } },
    )

    val bmi = state.bmiValue.toDoubleOrNull()
    val healthyWeightLabel = stringResource(R.string.bmi_healthy_weight)
    if (hasResult && bmi != null) {
        BreakdownSection(
            title = stringResource(R.string.bmi_for_height),
            rows = listOfNotNull(
                state.healthyWeightRange?.let { BreakdownRow(healthyWeightLabel, it) },
            ),
            chart = {
                ScaleGauge(
                    bands = bmiBands(),
                    value = bmi.coerceIn(BMI_SCALE_MIN, BMI_SCALE_MAX),
                    valueLabel = state.bmiValue,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
        )
    }

    ToolInfo(
        formula = stringResource(R.string.bmi_formula),
        notes = stringResource(R.string.bmi_notes),
    )
}

/** Display range of the BMI scale. */
private const val BMI_SCALE_MIN = 12.0
private const val BMI_SCALE_MAX = 40.0

/** Upper bound of the overweight band; matches [BmiCalc.categoryOf]. */
private const val OVERWEIGHT_MAX = 29.9

/** Chart colour for a category, shared by the gauge bands and the label dot. */
@Composable
private fun categoryColor(category: BmiCategory): Color {
    val colors = TcTheme.colors
    return when (category) {
        BmiCategory.Underweight -> colors.chartSlate
        BmiCategory.Normal -> colors.chartSage
        BmiCategory.Overweight -> colors.chartSignal
        BmiCategory.Obesity -> colors.chartClay
    }
}

/** The four WHO bands, with the same thresholds as [BmiCalc.categoryOf]. */
@Composable
private fun bmiBands(): List<GaugeBand> = listOf(
    GaugeBand(stringResource(R.string.bmi_underweight), BMI_SCALE_MIN, BmiCalc.HEALTHY_MIN, categoryColor(BmiCategory.Underweight)),
    GaugeBand(stringResource(R.string.bmi_band_healthy), BmiCalc.HEALTHY_MIN, BmiCalc.HEALTHY_MAX, categoryColor(BmiCategory.Normal)),
    GaugeBand(stringResource(R.string.bmi_overweight), BmiCalc.HEALTHY_MAX, OVERWEIGHT_MAX, categoryColor(BmiCategory.Overweight)),
    GaugeBand(stringResource(R.string.bmi_band_obese), OVERWEIGHT_MAX, BMI_SCALE_MAX, categoryColor(BmiCategory.Obesity)),
)

/** Calm category label: a colour dot matching the gauge band, then the name. */
@Composable
private fun BmiCategoryLabel(category: BmiCategory) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        TcDot(color = categoryColor(category))
        Text(text = stringResource(category.labelRes()), style = MaterialTheme.typography.labelLarge)
    }
}

@ToolPreviews
@Composable
private fun BmiCalculatorContentPreview() {
    val inputState = BMIInputState().apply {
        weight.updateText("70")
        height.updateText("175")
    }
    ToolPreviewColumn {
        BmiCalculatorContent(
            inputState = inputState,
            state = BMIResultState(
                bmiValue = "22.86",
                category = BmiCategory.Normal.label,
                bmiCategory = BmiCategory.Normal,
                healthyWeightRange = "56.7 – 76.3 kg",
            ),
        )
    }
}

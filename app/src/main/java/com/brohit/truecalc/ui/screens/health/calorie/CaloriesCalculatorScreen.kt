package com.brohit.truecalc.ui.screens.health.calorie

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.domain.calc.ActivityLevel
import com.brohit.truecalc.domain.calc.Gender
import com.brohit.truecalc.ui.components.chart.ChartSlice
import com.brohit.truecalc.ui.components.chart.DataTable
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
import com.brohit.truecalc.ui.navigation.AppNavigator
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.screens.health.labelRes
import com.brohit.truecalc.ui.tools.ToolRegistry

@Composable
fun CaloriesCalculatorScreen(
    navigator: AppNavigator,
    viewModel: CaloriesCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ToolScreen(
        tool = checkNotNull(ToolRegistry.forRoute(Route.Calculator.Calorie())),
        navigator = navigator,
        onReset = viewModel::reset,
        shareText = state.shareText,
    ) {
        CaloriesCalculatorContent(inputState = viewModel.inputState, state = state)
    }
}

@Composable
fun CaloriesCalculatorContent(
    inputState: CaloriesInputState,
    state: CaloriesResultState,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    InputSection {
        NumberField(state = inputState.age, label = stringResource(R.string.health_age), suffix = stringResource(R.string.unit_years), decimal = false)
        OptionPicker(
            label = stringResource(R.string.health_gender),
            options = Gender.entries.map { it.label },
            selected = inputState.gender,
            onSelect = { inputState.gender = it },
            optionLabel = { resources.getString(Gender.fromLabel(it).labelRes()) },
        )
        NumberField(state = inputState.height, label = stringResource(R.string.health_height), suffix = "cm")
        NumberField(state = inputState.weight, label = stringResource(R.string.health_weight), suffix = "kg")
        OptionPicker(
            label = stringResource(R.string.cal_activity_level),
            options = ActivityLevel.entries.map { it.label },
            selected = inputState.activityLevel,
            onSelect = { inputState.activityLevel = it },
            optionLabel = { resources.getString(ActivityLevel.fromLabel(it).labelRes()) },
        )
    }

    val hasResult = state.caloriesNeeded.isNotEmpty()
    ResultHero(
        label = stringResource(R.string.cal_maintenance),
        value = if (hasResult) "${state.caloriesNeeded} kcal" else null,
        caption = if (hasResult) stringResource(R.string.cal_caption) else null,
        emptyText = stringResource(R.string.cal_empty),
    )

    if (hasResult) {
        BreakdownSection(
            rows = listOf(
                BreakdownRow(stringResource(R.string.cal_bmr_row), "${state.bmrValue} kcal"),
                BreakdownRow(
                    stringResource(R.string.cal_activity_factor, resources.getString(ActivityLevel.fromLabel(inputState.activityLevel).labelRes()).lowercase()),
                    state.activityFactor?.let { "× $it" } ?: "–",
                ),
                BreakdownRow(stringResource(R.string.cal_maintenance), "${state.caloriesNeeded} kcal", emphasized = true),
            ),
            chart = if (state.bmr > 0.0 && state.calories >= state.bmr) {
                {
                    val colors = TcTheme.colors
                    StackedBar(
                        slices = listOf(
                            ChartSlice(stringResource(R.string.cal_bmr), state.bmr, colors.chartInk),
                            ChartSlice(stringResource(R.string.cal_activity), state.calories - state.bmr, colors.chartSage),
                        ),
                        valueFormatter = { "%.0f kcal".format(it) },
                        legendValues = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else null,
        )

        if (state.calories > 0.0) {
            InputSection(title = stringResource(R.string.cal_daily_goals)) {
                DataTable(
                    headers = listOf(stringResource(R.string.cal_goal), stringResource(R.string.cal_kcal_per_day_header)),
                    rows = calorieGoals(context, state.calories),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    ToolInfo(
        formula = stringResource(R.string.cal_formula),
        notes = stringResource(R.string.cal_notes),
    )
}

/** Common goals as offsets from maintenance; about 7,700 kcal per kg of body weight. */
private val CalorieGoals = listOf(
    R.string.cal_goal_lose_05 to -500,
    R.string.cal_goal_lose_025 to -250,
    R.string.cal_goal_maintain to 0,
    R.string.cal_goal_gain_025 to 250,
    R.string.cal_goal_gain_05 to 500,
)

private fun calorieGoals(context: android.content.Context, maintenance: Double): List<List<String>> =
    CalorieGoals.map { (goal, offset) ->
        listOf(context.getString(goal), "%.0f".format((maintenance + offset).coerceAtLeast(0.0)))
    }

@ToolPreviews
@Composable
private fun CaloriesCalculatorContentPreview() {
    val inputState = CaloriesInputState().apply {
        age.updateText("30")
        height.updateText("175")
        weight.updateText("70")
    }
    ToolPreviewColumn {
        CaloriesCalculatorContent(
            inputState = inputState,
            state = CaloriesResultState(
                bmrValue = "1648.75",
                caloriesNeeded = "1979",
                activityFactor = 1.2,
                bmr = 1648.75,
                calories = 1978.5,
            ),
        )
    }
}

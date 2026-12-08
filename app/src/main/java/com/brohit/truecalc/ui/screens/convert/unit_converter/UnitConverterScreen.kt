package com.brohit.truecalc.ui.screens.convert.unit_converter

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.domain.calc.UnitCategory
import com.brohit.truecalc.domain.calc.UnitConverter
import com.brohit.truecalc.ui.components.kit.TcIconButton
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
import com.brohit.truecalc.ui.theme.Sizes
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.tools.ToolRegistry

@Composable
fun UnitConverterScreen(
    navigator: AppNavigator,
    viewModel: UnitConverterViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ToolScreen(
        tool = checkNotNull(ToolRegistry.forRoute(Route.Calculator.UnitConverter())),
        navigator = navigator,
        onReset = viewModel::reset,
        shareText = state.shareText,
    ) {
        UnitConverterContent(inputState = viewModel.inputState, state = state)
    }
}

@Composable
fun UnitConverterContent(
    inputState: UnitConverterInputState,
    state: UnitConverterResultState,
) {
    val category = inputState.category
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    InputSection {
        OptionPicker(
            label = stringResource(R.string.uc_category),
            options = UnitCategory.entries,
            selected = category,
            onSelect = inputState::selectCategory,
            optionLabel = { resources.getString(it.labelRes()) },
            chipThreshold = UnitCategory.entries.size,
        )
        NumberField(
            state = inputState.value,
            label = stringResource(R.string.pct_field_value),
            suffix = inputState.from.symbol,
            allowNegative = category == UnitCategory.Temperature,
            imeAction = ImeAction.Done,
        )
        OptionPicker(
            label = stringResource(R.string.uc_from),
            options = category.units,
            selected = inputState.from,
            onSelect = { inputState.from = it },
            optionLabel = { it.pickerLabel() },
            chipThreshold = 0,
        )
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .border(Sizes.hairline, TcTheme.colors.hairline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                TcIconButton(
                    icon = Icons.Rounded.SwapVert,
                    contentDescription = stringResource(R.string.uc_swap_cd),
                    onClick = inputState::swap,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        OptionPicker(
            label = stringResource(R.string.uc_to),
            options = category.units,
            selected = inputState.to,
            onSelect = { inputState.to = it },
            optionLabel = { it.pickerLabel() },
            chipThreshold = 0,
        )
    }

    ResultHero(
        label = state.label,
        value = state.value,
        caption = listOfNotNull(state.caption, unitReference(inputState)).joinToString(". "),
        emptyText = stringResource(R.string.uc_empty),
    )

    if (state.value != null) {
        BreakdownSection(rows = state.allUnits, title = stringResource(R.string.uc_all_units))
    }

    ToolInfo(
        formula = when (category) {
            UnitCategory.Temperature -> stringResource(R.string.uc_formula_temperature)
            else -> stringResource(R.string.uc_formula_generic, stringResource(baseUnitNameRes(category)))
        },
        notes = categoryNotes(category),
    )
}

/** "1 km = 0.62137119 mi" for the selected pair; null while the pair is mid-switch or identical. */
private fun unitReference(inputState: UnitConverterInputState): String? {
    val from = inputState.from
    val to = inputState.to
    val units = inputState.category.units
    if (from == to || from !in units || to !in units) return null
    val one = UnitConverter.convert(1.0, from, to)
    return "1 ${from.symbol} = ${UnitConverter.format(one)} ${to.symbol}"
}

@androidx.annotation.StringRes
private fun baseUnitNameRes(category: UnitCategory): Int = when (category) {
    UnitCategory.Length -> R.string.uc_base_length
    UnitCategory.Weight -> R.string.uc_base_weight
    UnitCategory.Temperature -> R.string.uc_base_temperature
    UnitCategory.Area -> R.string.uc_base_area
    UnitCategory.Volume -> R.string.uc_base_volume
    UnitCategory.Speed -> R.string.uc_base_speed
    UnitCategory.Data -> R.string.uc_base_data
    UnitCategory.Time -> R.string.uc_base_time
}

@androidx.compose.runtime.Composable
private fun categoryNotes(category: UnitCategory): String = when (category) {
    UnitCategory.Length -> stringResource(R.string.uc_notes_length)
    UnitCategory.Weight -> stringResource(R.string.uc_notes_weight)
    UnitCategory.Temperature -> stringResource(R.string.uc_notes_temperature)
    UnitCategory.Area -> stringResource(R.string.uc_notes_area, UnitConverter.format(UnitConverter.BIGHA_SQ_FT))
    UnitCategory.Volume -> stringResource(R.string.uc_notes_volume)
    UnitCategory.Speed -> stringResource(R.string.uc_notes_speed)
    UnitCategory.Data -> stringResource(R.string.uc_notes_data)
    UnitCategory.Time -> stringResource(R.string.uc_notes_time)
}

@ToolPreviews
@Composable
private fun UnitConverterContentPreview() {
    val inputState = UnitConverterInputState()
    ToolPreviewColumn {
        UnitConverterContent(
            inputState = inputState,
            state = UnitConverterResultState(
                label = "1 km =",
                value = "0.62137119 mi",
                caption = "Mile",
                allUnits = listOf(
                    BreakdownRow("Metre (m)", "1,000 m"),
                    BreakdownRow("Mile (mi)", "0.62137119 mi", emphasized = true),
                ),
            ),
        )
    }
}

package com.brohit.truecalc.ui.screens.health.ideal_weight

import androidx.compose.ui.res.stringResource
import com.brohit.truecalc.R
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.brohit.truecalc.domain.HistoryManager
import com.brohit.truecalc.domain.calc.BmiCalc
import com.brohit.truecalc.domain.calc.Gender
import com.brohit.truecalc.domain.calc.IdealWeightCalc
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.screens.health.labelRes
import com.brohit.truecalc.ui.utils.StringProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json
import javax.inject.Inject

@HiltViewModel
class IdealWeightCalculatorViewModel @Inject constructor(
    private val historyManager: HistoryManager,
    private val strings: StringProvider,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val inputState = IdealWeightInputState()
    
    init {
        val route: Route.Calculator.IdealWeight = savedStateHandle.toRoute()
        val restorationJson = route.restorationJson
        if (!restorationJson.isNullOrEmpty()) {
            try {
                val data = Json.decodeFromString<Map<String, String>>(restorationJson)
                inputState.height.updateText(data["height"] ?: "")
                data["gender"]?.let { inputState.gender = it }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    /** Clears the inputs back to their defaults. */
    fun reset() = inputState.reset()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val stateFlow: StateFlow<IdealWeightResultState> = run {
        val height = snapshotFlow { inputState.height.text }
        val gender = snapshotFlow { inputState.gender }

        combine(height, gender) { heightText, gender ->
            heightText to gender
        }.mapLatest { (heightText, gender) ->
            val result = calculateIdealWeight(heightText, gender)
            if (result.idealWeight.isNotEmpty()) {
                logCalculation(heightText, gender, result)
            }
            result
        }.flowOn(Dispatchers.Default)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), IdealWeightResultState())

    val state: StateFlow<IdealWeightResultState> = stateFlow

    private fun logCalculation(height: String, gender: String, result: IdealWeightResultState) {
        historyManager.log(
            route = Route.Calculator.IdealWeight(),
            name = "Ideal Weight Calculator",
            inputs = mapOf(
                strings.get(R.string.health_height) to "$height cm",
                strings.get(R.string.health_gender) to strings.get(Gender.fromLabel(gender).labelRes())
            ),
            results = mapOf(
                // Under 5 ft the result is the healthy BMI weight range, not an ideal weight (#17).
                strings.get(if (result.belowFormulaRange) R.string.bmi_healthy_weight else R.string.iw_label) to
                    "${result.idealWeight} kg"
            ),
            restorationInputs = mapOf(
                "height" to height,
                "gender" to gender
            )
        )
    }

    private fun calculateIdealWeight(
        heightText: String,
        gender: String
    ): IdealWeightResultState {
        val sex = Gender.fromLabel(gender)
        val heightCm = heightText.toDoubleOrNull() ?: return IdealWeightResultState()
        val healthy = BmiCalc.healthyWeightRange(heightCm)
            ?.let { "%.1f – %.1f".format(it.start, it.endInclusive) }
        // The formulas stop at 5 ft: below that, the healthy BMI weight range is the answer (#17).
        if (IdealWeightCalc.isBelowFormulaRange(heightCm) && healthy != null) {
            return IdealWeightResultState(
                idealWeight = healthy,
                shareText = strings.get(R.string.iw_share_bmi, healthy, heightText),
                healthyRange = healthy,
                belowFormulaRange = true,
            )
        }
        val idealWeight = IdealWeightCalc.calculate(heightCm, sex) ?: return IdealWeightResultState()
        // One decimal: the formulas are estimates, two would suggest false precision.
        val value = "%.1f".format(idealWeight)
        val formulas = IdealWeightCalc.compare(heightCm, sex)
            .map { (formula, kg) -> formula.label to "%.1f".format(kg) }
        return IdealWeightResultState(
            idealWeight = value,
            shareText = strings.get(R.string.iw_share, value, heightText),
            formulas = formulas,
            healthyRange = healthy,
        )
    }
}

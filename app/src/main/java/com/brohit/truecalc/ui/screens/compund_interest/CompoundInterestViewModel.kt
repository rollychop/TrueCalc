package com.brohit.truecalc.ui.screens.compund_interest

import androidx.compose.ui.res.stringResource
import com.brohit.truecalc.R
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.brohit.truecalc.domain.HistoryManager
import com.brohit.truecalc.domain.calc.CompoundingFrequency
import com.brohit.truecalc.domain.calc.GrowthRow
import com.brohit.truecalc.domain.calc.InterestCalc
import com.brohit.truecalc.domain.calc.InterestResult
import com.brohit.truecalc.domain.model.InvestmentResultState
import com.brohit.truecalc.ui.navigation.Route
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


@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CompoundInterestViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val historyManager: HistoryManager,
    private val strings: StringProvider,
) : ViewModel() {

    private val route: Route.Calculator.CompoundInterest = savedStateHandle.toRoute()
    private val calculationType: String = route.calculationType
    val inputState = CompoundInterestInputState(calculationType)
    
    init {
        val restorationJson = route.restorationJson
        if (!restorationJson.isNullOrEmpty()) {
            try {
                val data = Json.decodeFromString<Map<String, String>>(restorationJson)
                inputState.principal.updateText(data["principal"] ?: "")
                inputState.interestRate.updateText(data["rate"] ?: "")
                inputState.time.updateText(data["time"] ?: "")
                inputState.isTimeInYears = data["isTimeInYears"]?.toBoolean() ?: true
                data["frequency"]?.let { freqName ->
                    inputState.compoundingFrequency = CompoundingFrequency.valueOf(freqName)
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    /** Clears the inputs back to their defaults. */
    fun reset() = inputState.reset()

    private val stateFlow: StateFlow<InvestmentResultState> = kotlin.run {
        val type = snapshotFlow { inputState.calculationType }
        val rate = snapshotFlow { inputState.interestRate.text }
        val principal = snapshotFlow { inputState.principal.text }
        val time = snapshotFlow { inputState.time.text }
        val isTimeInYears = snapshotFlow { inputState.isTimeInYears }
        val compoundingFrequency = snapshotFlow { inputState.compoundingFrequency }

        combine<Any, CompoundInterestInput>(
            type, principal, rate, time, isTimeInYears, compoundingFrequency
        ) { ar ->
            CompoundInterestInput(
                type = ar[0] as String,
                principal = ar[1] as String,
                rate = ar[2] as String,
                time = ar[3] as String,
                isTimeInYears = ar[4] as Boolean,
                compoundingFrequency = ar[5] as CompoundingFrequency
            )
        }.mapLatest { input ->
            val result = calculateCompoundInterest(input)
            if (result.amount > 0) {
                logCalculation(input, result)
            }
            result
        }
            .flowOn(Dispatchers.Default)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), InvestmentResultState())
    val state: StateFlow<InvestmentResultState> = stateFlow

    private fun logCalculation(input: CompoundInterestInput, result: InvestmentResultState) {
        historyManager.log(
            route = Route.Calculator.CompoundInterest(input.type),
            name = input.type,
            inputs = mapOf(
                strings.get(R.string.label_principal) to "₹${input.principal}",
                strings.get(R.string.label_interest_rate) to "${input.rate}%",
                strings.get(R.string.label_time) to strings.get(
                    if (input.isTimeInYears) R.string.fmt_years else R.string.fmt_months, input.time
                ),
                strings.get(R.string.label_frequency) to strings.get(input.compoundingFrequency.getLabelFor(input.type))
            ),
            results = mapOf(
                strings.get(R.string.ci_final_amount) to result.finalAmount,
                strings.get(R.string.ci_interest_earned) to result.interestEarned,
                strings.get(R.string.ci_total_invested) to result.totalInvestment
            ),
            restorationInputs = mapOf(
                "principal" to input.principal,
                "rate" to input.rate,
                "time" to input.time,
                "isTimeInYears" to input.isTimeInYears.toString(),
                "frequency" to input.compoundingFrequency.name
            )
        )
    }

    private fun calculateCompoundInterest(input: CompoundInterestInput): InvestmentResultState {
        val result = when (input.type) {
            CalculationType.COMPOUND -> InterestCalc.compound(
                input.principal, input.rate, input.time, input.isTimeInYears, input.compoundingFrequency
            )

            CalculationType.FIXED -> InterestCalc.fixedDeposit(
                input.principal, input.rate, input.time, input.isTimeInYears, input.compoundingFrequency
            )

            CalculationType.SIMPLE -> InterestCalc.simple(
                input.principal, input.rate, input.time, input.isTimeInYears
            )

            else -> InterestResult.Empty
        }
        val state = InvestmentResultState(
            amount = result.amount,
            interest = result.interest,
            principal = result.principal
        )
        return if (state.hasResult) {
            state.copy(shareText = shareTextFor(input, state), growth = growthFor(input))
        } else state
    }

    /** Year-by-year growth for the charts (runs on Dispatchers.Default with the rest of the flow). */
    private fun growthFor(input: CompoundInterestInput): List<GrowthRow> {
        val p = input.principal.toDoubleOrNull() ?: return emptyList()
        val r = input.rate.toDoubleOrNull() ?: return emptyList()
        val t = input.time.toDoubleOrNull() ?: return emptyList()
        val years = InterestCalc.toYears(t, input.isTimeInYears)
        return when (input.type) {
            CalculationType.SIMPLE -> InterestCalc.yearlyGrowth(p, r, years)
            CalculationType.COMPOUND, CalculationType.FIXED ->
                InterestCalc.yearlyGrowth(p, r, years, input.compoundingFrequency)
            else -> emptyList()
        }
    }

    private fun shareTextFor(input: CompoundInterestInput, state: InvestmentResultState): String {
        val typeName = strings.get(
            when (input.type) {
                CalculationType.SIMPLE -> R.string.tool_simple_interest_name
                CalculationType.FIXED -> R.string.tool_fixed_deposit_name
                else -> R.string.tool_compound_interest_name
            }
        )
        val years = input.isTimeInYears
        return if (input.type == CalculationType.SIMPLE) {
            strings.get(
                if (years) R.string.ci_share_simple_years else R.string.ci_share_simple_months,
                typeName, state.totalInvestment, input.rate, input.time, state.finalAmount, state.interestEarned,
            )
        } else {
            strings.get(
                if (years) R.string.ci_share_freq_years else R.string.ci_share_freq_months,
                typeName, state.totalInvestment, input.rate,
                strings.get(input.compoundingFrequency.getLabelFor(input.type)).lowercase(),
                input.time, state.finalAmount, state.interestEarned,
            )
        }
    }
}


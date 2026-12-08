package com.brohit.truecalc.ui.screens.sip

import androidx.compose.ui.res.stringResource
import com.brohit.truecalc.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.brohit.truecalc.core.TextUtils.toFixed2INR
import com.brohit.truecalc.domain.HistoryManager
import com.brohit.truecalc.domain.calc.CalcFormat
import com.brohit.truecalc.domain.calc.SipCalc
import com.brohit.truecalc.domain.calc.SipMode
import com.brohit.truecalc.domain.calc.SipResult
import com.brohit.truecalc.domain.model.TextFieldState
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.utils.StringProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json
import javax.inject.Inject

class SipInputState {
    var mode by mutableStateOf(SipMode.SIP)

    val amount = TextFieldState(
        validator = { (CalcFormat.parse(it) ?: 0.0) > 0.0 },
        maxChar = 15,
    )

    val rate = TextFieldState(
        validator = { CalcFormat.parse(it)?.let { r -> r in 0.0..100.0 } == true },
        maxChar = 6,
    )

    val years = TextFieldState(
        validator = { it.toIntOrNull() in 1..SipCalc.MAX_YEARS },
        maxChar = 2,
    )

    /** Optional annual step-up %; blank means none. */
    val stepUp = TextFieldState(
        validator = { it.isBlank() || CalcFormat.parse(it)?.let { s -> s in 0.0..100.0 } == true },
        maxChar = 5,
    )

    fun reset() {
        mode = SipMode.SIP
        amount.reset()
        rate.reset()
        years.reset()
        stepUp.reset()
    }
}

/** A snapshot of the inputs; [valid] is false when any field fails its validator. */
data class SipInput(
    val mode: SipMode,
    val amount: String,
    val rate: String,
    val years: String,
    val stepUp: String,
    val valid: Boolean,
)

data class SipState(
    val mode: SipMode = SipMode.SIP,
    val result: SipResult = SipResult.Empty,
    /** Annual step-up % in effect (0 when none or in lumpsum mode). */
    val stepUpPercent: Double = 0.0,
    /** Monthly SIP in the first year (0 in lumpsum mode). */
    val monthly: Double = 0.0,
    /** Text for the Share action; null until there is a valid result. */
    val shareText: String? = null,
) {
    val hasResult: Boolean get() = result.futureValue > 0 && result.futureValue.isFinite()

    val futureValue: String get() = result.futureValue.toFixed2INR()
    val invested: String get() = result.invested.toFixed2INR()
    val gains: String get() = result.gains.toFixed2INR()
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SipViewModel @Inject constructor(
    private val historyManager: HistoryManager,
    private val strings: StringProvider,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val inputState = SipInputState()

    init {
        val route: Route.Calculator.Sip = savedStateHandle.toRoute()
        val restorationJson = route.restorationJson
        if (!restorationJson.isNullOrEmpty()) {
            try {
                val data = Json.decodeFromString<Map<String, String>>(restorationJson)
                data["mode"]?.let { name -> SipMode.entries.firstOrNull { it.name == name } }
                    ?.let { inputState.mode = it }
                inputState.amount.updateText(data["amount"] ?: "")
                inputState.rate.updateText(data["rate"] ?: "")
                inputState.years.updateText(data["years"] ?: "")
                inputState.stepUp.updateText(data["stepUp"] ?: "")
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    fun reset() = inputState.reset()

    val state: StateFlow<SipState> = snapshotFlow {
        with(inputState) {
            SipInput(
                mode = mode,
                amount = amount.text,
                rate = rate.text,
                years = years.text,
                stepUp = stepUp.text,
                valid = amount.isValid && rate.isValid && years.isValid &&
                        (mode == SipMode.LUMPSUM || stepUp.isValid),
            )
        }
    }
        .mapLatest { input ->
            val state = calculate(input)
            if (state.hasResult) logCalculation(input, state)
            state
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), SipState())

    private fun calculate(input: SipInput): SipState {
        if (!input.valid) return SipState(mode = input.mode)
        val result = SipCalc.calculate(input.mode, input.amount, input.rate, input.years, input.stepUp)
        val isSip = input.mode == SipMode.SIP
        val state = SipState(
            mode = input.mode,
            result = result,
            stepUpPercent = if (isSip) CalcFormat.parse(input.stepUp) ?: 0.0 else 0.0,
            monthly = if (isSip) CalcFormat.parse(input.amount) ?: 0.0 else 0.0,
        )
        return if (state.hasResult) state.copy(shareText = shareTextFor(input, state)) else state
    }

    private fun describe(input: SipInput, state: SipState): String {
        val amount = CalcFormat.parse(input.amount)?.toFixed2INR() ?: "₹${input.amount}"
        val years = strings.plural(R.plurals.n_years, input.years.toIntOrNull() ?: 0, input.years)
        return when (input.mode) {
            SipMode.SIP ->
                if (state.stepUpPercent > 0) {
                    strings.get(R.string.sip_share_sip_step, amount, CalcFormat.number(state.stepUpPercent), input.rate, years)
                } else {
                    strings.get(R.string.sip_share_sip, amount, input.rate, years)
                }
            SipMode.LUMPSUM -> strings.get(R.string.sip_share_lump, amount, input.rate, years)
        }
    }

    private fun shareTextFor(input: SipInput, state: SipState): String =
        strings.get(R.string.sip_share, describe(input, state), state.futureValue, state.invested, state.gains)

    private fun logCalculation(input: SipInput, state: SipState) {
        historyManager.log(
            route = Route.Calculator.Sip(),
            name = strings.get(R.string.tool_sip_name),
            inputs = buildMap {
                put(strings.get(R.string.sip_hist_type), strings.get(if (input.mode == SipMode.SIP) R.string.sip_monthly else R.string.sip_lumpsum))
                put(strings.get(if (input.mode == SipMode.SIP) R.string.sip_hist_monthly_amt else R.string.sip_hist_amount), "₹${input.amount}")
                put(strings.get(R.string.sip_hist_return), "${input.rate}%")
                put(strings.get(R.string.sip_hist_period), strings.get(R.string.fmt_years, input.years))
                if (state.stepUpPercent > 0) put(strings.get(R.string.sip_hist_stepup), "${input.stepUp}%")
            },
            results = mapOf(
                strings.get(R.string.sip_future_value) to state.futureValue,
                strings.get(R.string.sip_invested) to state.invested,
                strings.get(R.string.sip_gains) to state.gains,
            ),
            restorationInputs = buildMap {
                put("mode", input.mode.name)
                put("amount", input.amount)
                put("rate", input.rate)
                put("years", input.years)
                if (input.mode == SipMode.SIP && input.stepUp.isNotBlank()) put("stepUp", input.stepUp)
            },
        )
    }
}

package com.brohit.truecalc.ui.screens.everyday.discount

import androidx.compose.ui.res.stringResource
import com.brohit.truecalc.R
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.brohit.truecalc.core.TextUtils.toFixed2INR
import com.brohit.truecalc.domain.HistoryManager
import com.brohit.truecalc.domain.calc.CalcFormat
import com.brohit.truecalc.domain.calc.DiscountCalc
import com.brohit.truecalc.ui.components.tool.BreakdownRow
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

@HiltViewModel
class DiscountViewModel @Inject constructor(
    private val historyManager: HistoryManager,
    private val strings: StringProvider,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val inputState = DiscountInputState()

    init {
        val route: Route.Calculator.Discount = savedStateHandle.toRoute()
        val restorationJson = route.restorationJson
        if (!restorationJson.isNullOrEmpty()) {
            try {
                val data = Json.decodeFromString<Map<String, String>>(restorationJson)
                inputState.price.updateText(data["price"] ?: "")
                inputState.discount.updateText(data["discount"] ?: "")
                inputState.secondDiscount.updateText(data["secondDiscount"] ?: "")
                inputState.flatOff.updateText(data["flatOff"] ?: "")
            } catch (e: Exception) {
                // Ignore malformed history
            }
        }
    }

    fun reset() = inputState.reset()

    private data class Inputs(val price: String, val discount: String, val second: String, val flat: String)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<DiscountResultState> =
        snapshotFlow {
            Inputs(
                inputState.price.text,
                inputState.discount.text,
                inputState.secondDiscount.text,
                inputState.flatOff.text,
            )
        }
            .mapLatest { inputs ->
                val result = calculate(inputs)
                if (result.finalPrice != null) log(inputs, result)
                result
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), DiscountResultState(emptyText = strings.get(R.string.disc_empty)))

    private fun pct(value: Double): String = CalcFormat.number(value, maxDecimals = 2) + "%"

    private fun calculate(inputs: Inputs): DiscountResultState {
        if (inputs.price.isBlank() || inputs.discount.isBlank()) {
            return DiscountResultState(emptyText = strings.get(R.string.disc_empty))
        }
        val r = DiscountCalc.calculate(inputs.price, inputs.discount, inputs.second, inputs.flat)
            ?: return DiscountResultState(emptyText = strings.get(R.string.disc_range))
        val rows = buildList {
            add(BreakdownRow(strings.get(R.string.disc_original_price), r.originalPrice.toFixed2INR()))
            add(BreakdownRow(strings.get(R.string.disc_row_discount, inputs.discount), "− " + r.firstDiscountAmount.toFixed2INR()))
            if (r.secondDiscountAmount > 0.0) {
                add(BreakdownRow(strings.get(R.string.disc_row_extra, inputs.second), "− " + r.secondDiscountAmount.toFixed2INR()))
            }
            if (r.flatAmount > 0.0) {
                add(BreakdownRow(strings.get(R.string.disc_row_flat), "− " + r.flatAmount.toFixed2INR()))
            }
            add(BreakdownRow(strings.get(R.string.disc_you_save), r.saved.toFixed2INR()))
            add(BreakdownRow(strings.get(R.string.disc_row_effective), pct(r.effectivePercent)))
            add(BreakdownRow(strings.get(R.string.disc_final_price), r.finalPrice.toFixed2INR(), emphasized = true))
        }
        val finalText = r.finalPrice.toFixed2INR()
        return DiscountResultState(
            finalPrice = finalText,
            saved = r.saved.toFixed2INR(),
            effectivePercent = pct(r.effectivePercent),
            rows = rows,
            shareText = strings.get(
                R.string.disc_share, r.originalPrice.toFixed2INR(), pct(r.effectivePercent), finalText, r.saved.toFixed2INR()
            ),
            finalAmount = r.finalPrice,
            savedAmount = r.saved,
        )
    }

    private fun log(inputs: Inputs, result: DiscountResultState) {
        historyManager.log(
            route = Route.Calculator.Discount(),
            name = "Discount",
            inputs = buildMap {
                put(strings.get(R.string.label_price), "₹${inputs.price}")
                put(strings.get(R.string.disc_discount), "${inputs.discount}%")
                if (inputs.second.isNotBlank()) put(strings.get(R.string.disc_extra_label), "${inputs.second}%")
                if (inputs.flat.isNotBlank()) put(strings.get(R.string.disc_row_flat), "₹${inputs.flat}")
            },
            results = mapOf(
                strings.get(R.string.disc_final_price) to result.finalPrice.orEmpty(),
                strings.get(R.string.disc_you_save) to result.saved,
                strings.get(R.string.disc_row_effective) to result.effectivePercent,
            ),
            restorationInputs = mapOf(
                "price" to inputs.price,
                "discount" to inputs.discount,
                "secondDiscount" to inputs.second,
                "flatOff" to inputs.flat,
            ),
        )
    }
}

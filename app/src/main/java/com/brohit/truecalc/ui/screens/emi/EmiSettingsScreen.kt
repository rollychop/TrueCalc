package com.brohit.truecalc.ui.screens.emi

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.capitalize
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.intl.LocaleList
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.core.TextUtils.toFixed2INR
import com.brohit.truecalc.data.data_source.local.room.entity.FixedCharge
import com.brohit.truecalc.domain.model.TextFieldState
import com.brohit.truecalc.domain.model.rememberTextFieldState
import com.brohit.truecalc.ui.components.kit.TcButton
import com.brohit.truecalc.ui.components.kit.TcButtonStyle
import com.brohit.truecalc.ui.components.kit.TcDivider
import com.brohit.truecalc.ui.components.kit.TcIconButton
import com.brohit.truecalc.ui.components.kit.TcPanel
import com.brohit.truecalc.ui.components.kit.TcRow
import com.brohit.truecalc.ui.components.kit.TcSectionLabel
import com.brohit.truecalc.ui.components.kit.TcTopBar
import com.brohit.truecalc.ui.components.tool.InputSection
import com.brohit.truecalc.ui.components.tool.NumberField
import com.brohit.truecalc.ui.components.tool.ToolFieldFrame
import com.brohit.truecalc.ui.components.tool.ToolFieldLabel
import com.brohit.truecalc.ui.components.tool.UnitToggle
import com.brohit.truecalc.ui.navigation.AppNavigator
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.numberMedium
import kotlinx.coroutines.launch

@Composable
fun EmiSettingsScreen(
    navigator: AppNavigator,
    viewModel: EmiCalculatorViewModel = hiltViewModel()
) {
    val fixedCharges by viewModel.allFixedCharges.collectAsStateWithLifecycle(emptyList())
    val chargeName = rememberTextFieldState()
    val chargeAmount = rememberTextFieldState()
    var isPercentage by rememberSaveable { mutableStateOf(false) }
    // Only the id is saved; the charge itself comes from the (restored) list.
    var editingChargeId by rememberSaveable { mutableStateOf<Int?>(null) }
    val editingCharge = editingChargeId?.let { id -> fixedCharges.firstOrNull { it.id == id } }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun clearForm() {
        editingChargeId = null
        chargeName.reset()
        chargeAmount.reset()
        isPercentage = false
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current

    fun deleteWithUndo(charge: FixedCharge) {
        if (editingChargeId == charge.id) clearForm()
        viewModel.deleteFixedCharge(charge)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = resources.getString(R.string.emi_charge_deleted, charge.name),
                actionLabel = resources.getString(R.string.action_undo),
            )
            // Upsert with the same id puts it back where it was.
            if (result == SnackbarResult.ActionPerformed) viewModel.insertFixedCharges(charge)
        }
    }

    val amount = chargeAmount.text.toDoubleOrNull()
    val canSave = chargeName.text.isNotBlank() && amount != null
    val isEditing = editingChargeId != null

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TcTopBar(title = stringResource(R.string.emi_charges_title), onBack = { navigator.navigateUp() })
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, top = Spacing.xs, bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.s)
        ) {
            item(key = "form") {
                val percentLabel = stringResource(R.string.emi_charge_pct)
                val fixedLabel = stringResource(R.string.emi_charge_fixed)
                InputSection(title = if (isEditing) stringResource(R.string.emi_charge_edit) else stringResource(R.string.emi_charge_add_title)) {
                    ChargeNameField(state = chargeName)

                    UnitToggle(
                        options = listOf(false, true),
                        selected = isPercentage,
                        onSelect = { isPercentage = it },
                        label = { if (it) percentLabel else fixedLabel },
                    )

                    NumberField(
                        state = chargeAmount,
                        label = if (isPercentage) stringResource(R.string.label_rate) else stringResource(R.string.label_amount),
                        currency = !isPercentage,
                        suffix = if (isPercentage) "%" else null,
                        imeAction = ImeAction.Done,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isEditing) {
                            TcButton(text = stringResource(R.string.action_cancel), onClick = ::clearForm, style = TcButtonStyle.Quiet)
                        }
                        TcButton(
                            text = if (isEditing) stringResource(R.string.emi_charge_update) else stringResource(R.string.emi_charge_add),
                            enabled = canSave,
                            onClick = {
                                val value = amount ?: return@TcButton
                                val name = chargeName.text.trim().capitalize(LocaleList.current)
                                val editing = editingCharge
                                if (editing == null) {
                                    viewModel.insertFixedCharges(
                                        FixedCharge(name = name, amount = value, isPercentage = isPercentage)
                                    )
                                } else {
                                    viewModel.updateFixedCharge(
                                        editing.copy(name = name, amount = value, isPercentage = isPercentage)
                                    )
                                }
                                clearForm()
                            }
                        )
                    }
                }
            }

            item(key = "list") {
                Column(Modifier.fillMaxWidth()) {
                    TcSectionLabel(text = if (fixedCharges.isEmpty()) stringResource(R.string.emi_no_charges) else stringResource(R.string.emi_added_charges))
                    if (fixedCharges.isNotEmpty()) {
                        TcPanel(modifier = Modifier.fillMaxWidth()) {
                            fixedCharges.forEachIndexed { index, charge ->
                                if (index > 0) TcDivider()
                                FixedChargeItem(
                                    charge = charge,
                                    onEdit = {
                                        chargeName.updateText(it.name)
                                        chargeAmount.updateText(formatAmountForEditing(it.amount))
                                        isPercentage = it.isPercentage
                                        editingChargeId = it.id
                                    },
                                    onDelete = ::deleteWithUndo,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Free-text field for the charge name, drawn in the same well as [NumberField]. */
@Composable
private fun ChargeNameField(state: TextFieldState) {
    val scheme = MaterialTheme.colorScheme
    val chargeNameLabel = stringResource(R.string.emi_charge_name)
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        ToolFieldLabel(stringResource(R.string.emi_charge_name))
        BasicTextField(
            value = state.text,
            onValueChange = { state.updateText(it) },
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = chargeNameLabel },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
            cursorBrush = SolidColor(scheme.primary),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
            interactionSource = interactionSource,
            decorationBox = { innerTextField ->
                ToolFieldFrame(focused = focused, endPadding = Spacing.m) {
                    Box(Modifier.weight(1f)) {
                        if (state.text.isEmpty()) {
                            Text(
                                text = stringResource(R.string.emi_charge_name_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        innerTextField()
                    }
                }
            },
        )
    }
}

/** "500.0" → "500", "2.5" → "2.5", so editing doesn't show a stray ".0". */
private fun formatAmountForEditing(amount: Double): String =
    if (amount % 1.0 == 0.0) amount.toLong().toString() else amount.toString()

@Composable
fun FixedChargeItem(
    charge: FixedCharge,
    onEdit: (FixedCharge) -> Unit,
    onDelete: (FixedCharge) -> Unit
) {
    TcRow(
        title = charge.name,
        subtitle = if (charge.isPercentage) stringResource(R.string.emi_charge_of_loan) else stringResource(R.string.emi_charge_fixed),
        trailing = {
            Text(
                text = if (charge.isPercentage) "${formatAmountForEditing(charge.amount)}%"
                else charge.amount.toFixed2INR(),
                style = MaterialTheme.typography.numberMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TcIconButton(
                icon = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.emi_charge_edit_cd, charge.name),
                onClick = { onEdit(charge) },
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TcIconButton(
                icon = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.emi_charge_delete_cd, charge.name),
                onClick = { onDelete(charge) },
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
}

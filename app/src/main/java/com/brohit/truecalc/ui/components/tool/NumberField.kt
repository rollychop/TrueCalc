package com.brohit.truecalc.ui.components.tool

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brohit.truecalc.common.NumberInput
import com.brohit.truecalc.domain.model.TextFieldState
import com.brohit.truecalc.ui.components.kit.TcIconButton
import com.brohit.truecalc.ui.theme.Sizes
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.theme.numberLarge

/** Border width of a focused field (unfocused fields use [Sizes.hairline]). */
private val FocusedBorder: Dp = 1.5.dp

/** Geist Mono input text, a step below [numberLarge]. */
@Composable
internal fun fieldNumberStyle(): TextStyle =
    MaterialTheme.typography.numberLarge.copy(fontSize = 18.sp, lineHeight = 24.sp)

/**
 * The recessed well every tool field draws: background-coloured, small corners, hairline border
 * that turns ink (and thicker) when [focused], error colour when [isError]. 48dp min height.
 */
@Composable
internal fun ToolFieldFrame(
    modifier: Modifier = Modifier,
    focused: Boolean = false,
    isError: Boolean = false,
    enabled: Boolean = true,
    startPadding: Dp = Spacing.m,
    endPadding: Dp = Spacing.xs,
    content: @Composable RowScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = TcTheme.colors
    val shape = MaterialTheme.shapes.small
    val borderColor = when {
        isError -> scheme.error
        focused -> scheme.primary
        else -> colors.hairline
    }
    val borderWidth = if (focused || isError) FocusedBorder else Sizes.hairline
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.row)
            .clip(shape)
            .background(if (enabled) scheme.background else scheme.background.copy(alpha = 0.5f))
            .border(borderWidth, borderColor, shape)
            .padding(start = startPadding, end = endPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        content = content,
    )
}

/** Small label above a tool field. */
@Composable
internal fun ToolFieldLabel(text: String, isError: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Spacing.xxs),
    )
}

/** Helper / error line under a tool field. */
@Composable
internal fun ToolFieldHelper(text: String, isError: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Spacing.xxs),
    )
}

/**
 * Numeric input bound to a [TextFieldState]; the app's only number field.
 *
 * - Decimal keyboard by default ([decimal] = false for whole numbers); input is filtered to
 *   digits and a single '.', and a ',' typed by locale keyboards becomes '.'.
 * - [currency] shows "₹ 12,34,567.50" with Indian grouping via
 *   [IndianGroupingVisualTransformation], allowing up to [CURRENCY_DECIMALS] decimals (paise);
 *   pass [decimal] = false for whole rupees. [prefix] is ignored then because the
 *   transformation draws the ₹ itself.
 * - [suffix] for units ("%", "yrs", "kg"). Inline error from [TextFieldState.getError], else
 *   [supportingText]. Trailing clear button while non-empty.
 * - [allowNegative] keeps a single leading '-' (e.g. temperatures) and shows a "±" button,
 *   since many numeric keyboards have no minus key; off by default.
 */
@Composable
fun NumberField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    prefix: String? = null,
    suffix: String? = null,
    currency: Boolean = false,
    decimal: Boolean = true,
    supportingText: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    enabled: Boolean = true,
    allowNegative: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val prefixColor = scheme.onSurfaceVariant
    val visualTransformation: VisualTransformation = remember(currency, prefixColor) {
        if (currency) IndianGroupingVisualTransformation(prefixColor = prefixColor) else VisualTransformation.None
    }
    val allowDecimal = decimal
    val maxDecimals = if (currency) CURRENCY_DECIMALS else Int.MAX_VALUE
    val signToggle = allowNegative && !currency
    val isError = state.showErrors()
    val errorText = state.getError()?.takeIf { it.isNotBlank() }
    val helper = errorText ?: supportingText
    val invalidValueText = stringResource(R.string.field_invalid_value)

    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val textColor = if (enabled) scheme.onSurface else scheme.onSurface.copy(alpha = 0.38f)
    val textStyle = fieldNumberStyle().copy(color = textColor)
    val affixStyle = MaterialTheme.typography.bodyLarge

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        ToolFieldLabel(label, isError)
        BasicTextField(
            value = state.text,
            onValueChange = { raw ->
                val filtered = NumberInput.filter(
                    raw, allowDecimal, signToggle, maxDecimals,
                    previous = state.text,
                    decimalComma = java.text.DecimalFormatSymbols.getInstance().decimalSeparator == ',',
                )
                if (filtered != null) state.updateText(filtered)
            },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState ->
                    state.onFocusChange(focusState.isFocused)
                    if (!focusState.isFocused) state.enableShowErrors()
                }
                .semantics {
                    contentDescription = label
                    if (isError) error(errorText ?: invalidValueText)
                },
            enabled = enabled,
            singleLine = true,
            textStyle = textStyle,
            cursorBrush = SolidColor(scheme.primary),
            visualTransformation = visualTransformation,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (allowDecimal) KeyboardType.Decimal else KeyboardType.Number,
                imeAction = imeAction,
            ),
            keyboardActions = keyboardActions,
            interactionSource = interactionSource,
            decorationBox = { innerTextField ->
                ToolFieldFrame(
                    focused = focused,
                    isError = isError,
                    enabled = enabled,
                    startPadding = if (signToggle) Spacing.xxs else Spacing.m,
                    endPadding = if (state.text.isNotEmpty() && enabled) Spacing.xxs else Spacing.m,
                ) {
                    if (signToggle) {
                        SignToggle(
                            enabled = enabled,
                            onClick = { state.updateText(NumberInput.toggleSign(state.text)) },
                        )
                    }
                    if (!currency && prefix != null) {
                        Text(prefix, style = affixStyle, color = scheme.onSurfaceVariant)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = Spacing.s),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (state.text.isEmpty() && placeholder != null) {
                            Text(
                                text = placeholder,
                                style = textStyle,
                                color = scheme.onSurfaceVariant.copy(alpha = 0.7f),
                                maxLines = 1,
                            )
                        }
                        innerTextField()
                    }
                    if (suffix != null) {
                        Text(suffix, style = affixStyle, color = scheme.onSurfaceVariant, maxLines = 1)
                    }
                    if (state.text.isNotEmpty() && enabled) {
                        // Invisible (but still laid out) in share images, so the field doesn't shift.
                        androidx.compose.foundation.layout.Box(
                            Modifier.alpha(if (LocalShareCapture.current) 0f else 1f)
                        ) {
                            TcIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.field_clear_cd, label),
                                onClick = { state.updateText("") },
                                tint = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
        )
        if (helper != null) {
            ToolFieldHelper(helper, isError = isError && errorText != null)
        }
    }
}

@Composable
private fun SignToggle(enabled: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val toggleSignLabel = stringResource(R.string.field_toggle_sign)
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = toggleSignLabel, onClick = onClick)
            .semantics { contentDescription = toggleSignLabel },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "±",
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) scheme.onSurface else scheme.onSurface.copy(alpha = 0.38f),
        )
    }
}

/** Decimal places allowed in [NumberField]'s currency mode (paise). */
const val CURRENCY_DECIMALS = 2

@ToolPreviews
@Composable
private fun NumberFieldPreview() {
    ToolPreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            NumberField(
                state = TextFieldState().apply { updateText("1000000.5") },
                label = "Loan amount",
                currency = true,
            )
            NumberField(
                state = TextFieldState().apply { updateText("-40") },
                label = "Temperature",
                suffix = "°C",
                allowNegative = true,
            )
            NumberField(
                state = TextFieldState().apply { updateText("8.5") },
                label = "Interest rate",
                suffix = "% p.a.",
            )
            NumberField(
                state = TextFieldState(),
                label = "Weight",
                placeholder = "e.g. 70",
                suffix = "kg",
                supportingText = "Between 20 and 300 kg",
                imeAction = ImeAction.Done,
            )
        }
    }
}

package com.brohit.truecalc.ui.screens.everyday.calculator

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.brohit.truecalc.domain.calc.AngleUnit
import com.brohit.truecalc.domain.calc.CalcKey
import com.brohit.truecalc.domain.calc.CalcKeyKind
import com.brohit.truecalc.domain.calc.CalculatorEditor
import com.brohit.truecalc.domain.calc.CalculatorLayouts
import com.brohit.truecalc.ui.components.kit.TcButton
import com.brohit.truecalc.ui.components.kit.TcButtonStyle
import com.brohit.truecalc.ui.components.kit.TcDivider
import com.brohit.truecalc.ui.components.kit.TcIconButton
import com.brohit.truecalc.ui.components.kit.TcRow
import com.brohit.truecalc.ui.components.tool.ToolInfo
import com.brohit.truecalc.ui.components.tool.ToolPreviews
import com.brohit.truecalc.ui.components.tool.ToolScreen
import com.brohit.truecalc.ui.components.tool.UnitToggle
import com.brohit.truecalc.ui.navigation.AppNavigator
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.theme.Sizes
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.theme.TrueCalcTheme
import com.brohit.truecalc.ui.theme.numberDisplay
import com.brohit.truecalc.ui.theme.numberLarge
import com.brohit.truecalc.ui.tools.ToolRegistry

@Composable
fun CalculatorScreen(
    navigator: AppNavigator,
    viewModel: CalculatorViewModel = hiltViewModel(),
) {
    ToolScreen(
        tool = checkNotNull(ToolRegistry.forRoute(Route.Calculator.Basic())),
        navigator = navigator,
        onReset = viewModel::reset,
        shareText = viewModel.shareText,
        scrollable = false,
    ) {
        CalculatorContent(
            expression = viewModel.expression,
            preview = viewModel.preview,
            error = viewModel.error?.let { stringResource(it.messageRes()) },
            scientific = viewModel.scientific,
            angleUnit = viewModel.angleUnit,
            tape = viewModel.tape,
            onKey = viewModel::onKey,
            onScientificChange = viewModel::onScientificChange,
            onTapeEntryClick = viewModel::useTapeEntry,
            onClearTape = viewModel::clearTape,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * Stateless calculator: mode toggle and tape button, the readout, and a keypad that fills the
 * remaining height (4 columns basic, 5 scientific).
 */
@Composable
fun CalculatorContent(
    expression: String,
    preview: String?,
    error: String?,
    scientific: Boolean,
    angleUnit: AngleUnit,
    tape: List<TapeEntry>,
    onKey: (CalcKey) -> Unit,
    onScientificChange: (Boolean) -> Unit,
    onTapeEntryClick: (TapeEntry) -> Unit,
    onClearTape: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showTape by rememberSaveable { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            UnitToggle(
                options = listOf(false, true),
                selected = scientific,
                onSelect = onScientificChange,
                label = { resources.getString(if (it) R.string.calc_scientific else R.string.calc_basic) },
                modifier = Modifier.weight(1f),
            )
            TcIconButton(
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                contentDescription = stringResource(R.string.calc_tape_cd),
                onClick = { showTape = true },
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }

        CalculatorDisplay(
            expression = expression,
            preview = preview,
            error = error,
            angleLabel = if (scientific) angleUnit.label else null,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )

        Keypad(
            rows = if (scientific) CalculatorLayouts.scientific else CalculatorLayouts.basic,
            angleUnit = angleUnit,
            onKey = onKey,
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (scientific) KeypadWeightScientific else KeypadWeightBasic),
        )
    }

    if (showTape) {
        TapeSheet(
            tape = tape,
            onDismiss = { showTape = false },
            onEntryClick = {
                onTapeEntryClick(it)
                showTape = false
            },
            onClear = onClearTape,
        )
    }
}

/** Keypad share of the height relative to the display (weight 1). */
private const val KeypadWeightBasic = 2.6f
private const val KeypadWeightScientific = 3.6f

/** The readout: an inverted ink strip with the expression and a live "= result" line. */
@Composable
private fun CalculatorDisplay(
    expression: String,
    preview: String?,
    error: String?,
    angleLabel: String?,
    modifier: Modifier = Modifier,
) {
    val colors = TcTheme.colors
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(colors.readout)
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.Bottom),
        horizontalAlignment = Alignment.End,
    ) {
        if (angleLabel != null) {
            Text(
                text = angleLabel,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onReadoutMuted,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        val shown = CalculatorEditor.displayText(expression).ifEmpty { "0" }
        val expressionDescription = stringResource(R.string.calc_expression_cd, shown)
        // End-aligned; a long expression scrolls, and reverse scrolling keeps its end in view.
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Text(
                text = shown,
                style = MaterialTheme.typography.numberDisplay,
                color = if (expression.isEmpty()) colors.onReadoutMuted else colors.onReadout,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .horizontalScroll(rememberScrollState(), reverseScrolling = true)
                    .semantics { contentDescription = expressionDescription },
            )
        }
        val secondary = error ?: preview?.let { "= $it" }
        Text(
            text = secondary.orEmpty(),
            // Errors read as text, not as a number.
            style = if (error != null) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.numberLarge,
            // The negative token is tuned for light panels; lift it towards the readout ink for contrast.
            color = if (error != null) lerp(colors.negative, colors.onReadout, 0.45f) else colors.onReadoutMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Keypad(
    rows: List<List<CalcKey>>,
    angleUnit: AngleUnit,
    onKey: (CalcKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                row.forEach { key ->
                    KeypadKey(
                        key = key,
                        label = if (key == CalcKey.AngleToggle) angleUnit.label else key.label,
                        onClick = { onKey(key) },
                        onLongClick = if (key == CalcKey.Backspace) {
                            { onKey(CalcKey.Clear) }
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

/** How a key looks, by kind. [border] null = no hairline edge. */
@Immutable
private data class KeyStyle(
    val container: Color,
    val content: Color,
    val border: Color?,
    val text: TextStyle,
)

@Composable
private fun keyStyle(kind: CalcKeyKind): KeyStyle {
    val scheme = MaterialTheme.colorScheme
    val colors = TcTheme.colors
    val type = MaterialTheme.typography
    return when (kind) {
        CalcKeyKind.Digit -> KeyStyle(colors.panel, scheme.onSurface, colors.hairline, type.numberLarge)
        CalcKeyKind.Operator -> KeyStyle(scheme.surfaceContainerHigh, scheme.primary, null, type.numberLarge)
        CalcKeyKind.Function -> KeyStyle(Color.Transparent, scheme.onSurface, colors.hairline, type.labelLarge)
        CalcKeyKind.Control -> KeyStyle(scheme.surfaceContainerHighest, scheme.primary, null, type.titleMedium)
        // The only amber on this screen.
        CalcKeyKind.Equals -> KeyStyle(colors.signal, colors.onSignal, null, type.numberLarge)
    }
}

/** Custom key: flat tile, hairline edge where it helps, slight press-in scale and a key haptic. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeypadKey(
    key: CalcKey,
    label: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val style = keyStyle(key.kind)
    val shape = MaterialTheme.shapes.small
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val keyDescription = keyDescription(androidx.compose.ui.platform.LocalContext.current, key, label)
    val scale by animateFloatAsState(targetValue = if (pressed) 0.96f else 1f, label = "keyScale")
    val isBackspace = key == CalcKey.Backspace

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(style.container)
            .then(
                if (style.border != null) Modifier.border(Sizes.hairline, style.border, shape)
                else Modifier
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = style.content),
                role = Role.Button,
                onClickLabel = if (isBackspace) stringResource(R.string.calc_delete) else null,
                onLongClickLabel = if (onLongClick != null) stringResource(R.string.calc_clear_all) else null,
                // combinedClickable performs the long-press haptic itself.
                onLongClick = onLongClick,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    onClick()
                },
            )
            .then(
                if (isBackspace) Modifier
                else Modifier.semantics { contentDescription = keyDescription }
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isBackspace) {
            Icon(
                Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = stringResource(R.string.calc_backspace_cd),
                tint = style.content,
                modifier = Modifier.size(Sizes.icon),
            )
        } else {
            Text(
                text = label,
                style = style.text,
                color = style.content,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** Spoken names for symbol keys. */
private fun keyDescription(context: android.content.Context, key: CalcKey, label: String): String = when (key) {
    CalcKey.Add -> context.getString(R.string.calc_key_plus)
    CalcKey.Subtract -> context.getString(R.string.calc_key_minus)
    CalcKey.Multiply -> context.getString(R.string.calc_key_multiply)
    CalcKey.Divide -> context.getString(R.string.calc_key_divide)
    CalcKey.Percent -> context.getString(R.string.calc_key_percent)
    CalcKey.Parens -> context.getString(R.string.calc_key_parens)
    CalcKey.Dot -> context.getString(R.string.calc_key_dot)
    CalcKey.Clear -> context.getString(R.string.calc_key_clear)
    CalcKey.Equals -> context.getString(R.string.calc_key_equals)
    CalcKey.Sqrt -> context.getString(R.string.calc_key_sqrt)
    CalcKey.Square -> context.getString(R.string.calc_key_square)
    CalcKey.Power -> context.getString(R.string.calc_key_power)
    CalcKey.Factorial -> context.getString(R.string.calc_key_factorial)
    CalcKey.Pi -> context.getString(R.string.calc_key_pi)
    CalcKey.E -> context.getString(R.string.calc_key_e)
    CalcKey.Ans -> context.getString(R.string.calc_key_ans)
    CalcKey.OpenParen -> context.getString(R.string.calc_key_open_paren)
    CalcKey.CloseParen -> context.getString(R.string.calc_key_close_paren)
    CalcKey.AngleToggle -> context.getString(
        if (label == AngleUnit.Degrees.label) R.string.calc_key_deg else R.string.calc_key_rad
    )
    else -> label
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TapeSheet(
    tape: List<TapeEntry>,
    onDismiss: () -> Unit,
    onEntryClick: (TapeEntry) -> Unit,
    onClear: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = TcTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.large.copy(bottomStart = CornerSize(0.dp), bottomEnd = CornerSize(0.dp)),
        containerColor = colors.panel,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.l, end = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.calc_tape),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            if (tape.isNotEmpty()) {
                TcButton(text = stringResource(R.string.calc_clear_tape), onClick = onClear, style = TcButtonStyle.Quiet)
            }
        }
        TcDivider()
        LazyColumn(
            modifier = Modifier.navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = Spacing.l),
        ) {
            if (tape.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.calc_tape_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.l),
                    )
                }
            }
            itemsIndexed(tape) { index, entry ->
                TcRow(
                    title = entry.result,
                    subtitle = CalculatorEditor.displayText(entry.expression),
                    onClick = { onEntryClick(entry) },
                    onClickLabel = stringResource(R.string.calc_use_result),
                    modifier = Modifier.padding(horizontal = Spacing.xs),
                )
                if (index != tape.lastIndex) TcDivider(inset = Spacing.l)
            }
            item {
                if (tape.isNotEmpty()) TcDivider()
                ToolInfo(
                    formula = stringResource(R.string.calc_formula),
                    notes = stringResource(R.string.calc_notes, CalculatorViewModel.MAX_TAPE),
                    modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
                )
            }
        }
    }
}

/** Fixed height so the full-height keypad lays out in previews. */
private val PreviewHeight = 720.dp

@Composable
private fun CalculatorPreviewFrame(content: @Composable () -> Unit) {
    TrueCalcTheme {
        Box(Modifier.background(MaterialTheme.colorScheme.background)) { content() }
    }
}

@ToolPreviews
@Composable
private fun CalculatorContentPreview() {
    CalculatorPreviewFrame {
        CalculatorContent(
            expression = "1234+56×7",
            preview = "1,626",
            error = null,
            scientific = false,
            angleUnit = AngleUnit.Degrees,
            tape = emptyList(),
            onKey = {},
            onScientificChange = {},
            onTapeEntryClick = {},
            onClearTape = {},
            modifier = Modifier
                .height(PreviewHeight)
                .padding(Spacing.l),
        )
    }
}

@ToolPreviews
@Composable
private fun CalculatorScientificPreview() {
    CalculatorPreviewFrame {
        CalculatorContent(
            expression = "2×sin(30)+√9",
            preview = "4",
            error = null,
            scientific = true,
            angleUnit = AngleUnit.Degrees,
            tape = emptyList(),
            onKey = {},
            onScientificChange = {},
            onTapeEntryClick = {},
            onClearTape = {},
            modifier = Modifier
                .height(PreviewHeight)
                .padding(Spacing.l),
        )
    }
}

@ToolPreviews
@Composable
private fun CalculatorErrorPreview() {
    CalculatorPreviewFrame {
        CalculatorContent(
            expression = "5÷0",
            preview = null,
            error = "Can't divide by zero",
            scientific = false,
            angleUnit = AngleUnit.Degrees,
            tape = emptyList(),
            onKey = {},
            onScientificChange = {},
            onTapeEntryClick = {},
            onClearTape = {},
            modifier = Modifier
                .height(PreviewHeight)
                .padding(Spacing.l),
        )
    }
}

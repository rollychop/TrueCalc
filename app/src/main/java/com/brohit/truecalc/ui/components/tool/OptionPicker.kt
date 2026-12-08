package com.brohit.truecalc.ui.components.tool

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.brohit.truecalc.ui.components.kit.TcChip
import com.brohit.truecalc.ui.components.kit.TcDivider
import com.brohit.truecalc.ui.components.kit.TcRow
import com.brohit.truecalc.ui.theme.Sizes
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import kotlinx.coroutines.launch

/**
 * Single choice from a list (replaces the old expandable selector / `DropdownMenu`).
 * Up to [chipThreshold] options render as a row of chips; more open a bottom sheet list from a
 * field-like row.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun <T> OptionPicker(
    label: String,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    optionLabel: (T) -> String = { it.toString() },
    chipThreshold: Int = 4,
) {
    val scheme = MaterialTheme.colorScheme
    if (options.size <= chipThreshold) {
        Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            ToolFieldLabel(label)
            FlowRow(
                modifier = Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                options.forEach { option ->
                    TcChip(
                        text = optionLabel(option),
                        selected = option == selected,
                        onClick = { onSelect(option) },
                    )
                }
            }
        }
    } else {
        var showSheet by rememberSaveable { mutableStateOf(false) }
        val selectedLabel = optionLabel(selected)
        val optionDescription = stringResource(R.string.option_selected_cd, label, selectedLabel)

        Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            ToolFieldLabel(label)
            ToolFieldFrame(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.option_choose_cd, label)) { showSheet = true }
                    .semantics { contentDescription = optionDescription },
                endPadding = Spacing.m,
            ) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(Sizes.icon),
                )
            }
        }

        if (showSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val scope = rememberCoroutineScope()
            ModalBottomSheet(
                onDismissRequest = { showSheet = false },
                sheetState = sheetState,
                shape = MaterialTheme.shapes.large.copy(
                    bottomStart = CornerSize(0.dp),
                    bottomEnd = CornerSize(0.dp),
                ),
                containerColor = TcTheme.colors.panel,
                contentColor = scheme.onSurface,
                tonalElevation = 0.dp,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                    modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
                )
                TcDivider()
                LazyColumn(modifier = Modifier.navigationBarsPadding().selectableGroup()) {
                    itemsIndexed(options) { index, option ->
                        val isSelected = option == selected
                        TcRow(
                            title = optionLabel(option),
                            modifier = Modifier
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = {
                                        onSelect(option)
                                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                                            showSheet = false
                                        }
                                    },
                                )
                                .padding(horizontal = Spacing.xs),
                            trailing = if (isSelected) {
                                {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = stringResource(R.string.action_selected),
                                        tint = scheme.primary,
                                        modifier = Modifier.size(Sizes.icon),
                                    )
                                }
                            } else null,
                        )
                        if (index != options.lastIndex) {
                            TcDivider(modifier = Modifier.padding(horizontal = Spacing.l))
                        }
                    }
                }
            }
        }
    }
}

@ToolPreviews
@Composable
private fun OptionPickerPreview() {
    ToolPreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            var gender by remember { mutableStateOf("Male") }
            OptionPicker(
                label = "Gender",
                options = listOf("Male", "Female"),
                selected = gender,
                onSelect = { gender = it },
            )
            var activity by remember { mutableStateOf("Sedentary") }
            OptionPicker(
                label = "Activity level",
                options = listOf("Sedentary", "Lightly active", "Moderately active", "Very active", "Extra active"),
                selected = activity,
                onSelect = { activity = it },
            )
        }
    }
}

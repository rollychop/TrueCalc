package com.brohit.truecalc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.brohit.truecalc.ui.components.kit.TcPanel
import com.brohit.truecalc.ui.components.kit.TcRow
import com.brohit.truecalc.ui.components.kit.TcSectionLabel
import com.brohit.truecalc.ui.theme.Sizes
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.theme.numberSmall

/**
 * A titled group of settings rows: a [TcSectionLabel] above a flat [TcPanel].
 * Separate the rows inside with `TcDivider()`.
 */
@Composable
fun SettingsGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        TcSectionLabel(text = title)
        TcPanel(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

/** Row with a trailing switch; the whole row toggles. */
@Composable
fun SettingsSwitchItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    icon: ImageVector? = null,
) {
    TcRow(
        title = title,
        subtitle = subtitle,
        modifier = Modifier.toggleable(
            value = checked,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
        leading = if (icon != null) { { SettingsIcon(icon) } } else null,
        trailing = { TcSwitch(checked = checked) },
    )
}

/** Tappable row, optionally with trailing content (e.g. a value or chevron). */
@Composable
fun SettingsClickableItem(
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClickLabel: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    TcRow(
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        onClickLabel = onClickLabel,
        leading = if (icon != null) { { SettingsIcon(icon) } } else null,
        trailing = if (trailingContent != null) { { trailingContent() } } else null,
    )
}

/** Read-only row with the value right-aligned in mono. */
@Composable
fun SettingsInfoItem(
    title: String,
    value: String,
    icon: ImageVector? = null,
) {
    TcRow(
        title = title,
        leading = if (icon != null) { { SettingsIcon(icon) } } else null,
        trailing = {
            Text(
                text = value,
                style = MaterialTheme.typography.numberSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        },
    )
}

/**
 * Inline segmented control (radio group semantics). Selected segment is ink-filled.
 * Use for small fixed option sets such as the theme mode.
 */
@Composable
fun <T> SettingsSegmentedItem(
    title: String,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = TcTheme.colors
    val shape = MaterialTheme.shapes.small
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = scheme.onSurface,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(Sizes.hairline, colors.hairline, shape)
                .padding(Spacing.xxs)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.row - Spacing.s)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(if (isSelected) scheme.primary else Color.Transparent)
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { onSelect(option) },
                        )
                        .padding(horizontal = Spacing.s),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) scheme.onPrimary else scheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Display-only switch (the row handles toggling) in the ink palette. */
@Composable
private fun TcSwitch(checked: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val colors = TcTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = null,
        colors = SwitchDefaults.colors(
            checkedThumbColor = scheme.onPrimary,
            checkedTrackColor = scheme.primary,
            checkedBorderColor = scheme.primary,
            uncheckedThumbColor = scheme.onSurfaceVariant,
            uncheckedTrackColor = colors.panel,
            uncheckedBorderColor = colors.hairline,
        ),
    )
}

@Composable
private fun SettingsIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(Sizes.icon),
    )
}

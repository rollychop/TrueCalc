package com.brohit.truecalc.ui.components.tool

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.brohit.truecalc.ui.theme.Spacing

/**
 * Segmented single choice for a small set of units or modes (Years/Months, kg/lb, cm/ft):
 * a recessed track with an ink pill that slides to the selected segment.
 */
@Composable
fun <T> UnitToggle(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: (T) -> String = { it.toString() },
) {
    val scheme = MaterialTheme.colorScheme
    val count = options.size.coerceAtLeast(1)
    val selectedIndex = options.indexOf(selected)
    val position by animateFloatAsState(
        targetValue = selectedIndex.coerceAtLeast(0).toFloat(),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 700f),
        label = "unitToggleIndicator",
    )
    val indicatorColor = scheme.primary
    val trackShape = MaterialTheme.shapes.small

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clip(trackShape)
            .background(scheme.surfaceContainerHigh)
            .padding(3.dp)
            .drawBehind {
                if (selectedIndex >= 0) {
                    val segment = size.width / count
                    val x = if (layoutDirection == LayoutDirection.Rtl) {
                        size.width - segment * (position + 1f)
                    } else {
                        segment * position
                    }
                    drawRoundRect(
                        color = indicatorColor,
                        topLeft = Offset(x, 0f),
                        size = Size(segment, size.height),
                        cornerRadius = CornerRadius(6.dp.toPx()),
                    )
                }
            }
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val textColor by animateColorAsState(
                targetValue = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                label = "unitToggleText",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 34.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) },
                    )
                    .padding(horizontal = Spacing.s, vertical = Spacing.xs),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@ToolPreviews
@Composable
private fun UnitTogglePreview() {
    ToolPreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            var years by remember { mutableStateOf(true) }
            UnitToggle(
                options = listOf(true, false),
                selected = years,
                onSelect = { years = it },
                label = { if (it) "Years" else "Months" },
            )
            var unit by remember { mutableStateOf("kg") }
            UnitToggle(options = listOf("kg", "lb", "st"), selected = unit, onSelect = { unit = it })
        }
    }
}

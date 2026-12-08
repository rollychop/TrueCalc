package com.brohit.truecalc.ui.components.tool

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.brohit.truecalc.ui.components.kit.TcDivider
import com.brohit.truecalc.ui.components.kit.TcPanel
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.forValue
import com.brohit.truecalc.ui.theme.numberMedium

/** One labelled value in a [BreakdownSection]. [emphasized] rows (totals) use stronger text. */
@Immutable
data class BreakdownRow(
    val label: String,
    val value: String,
    val emphasized: Boolean = false,
)

/**
 * Result details under the [ResultHero]: a flat panel with an optional muted [title], an
 * optional chart and label/value rows separated by hairlines.
 */
@Composable
fun BreakdownSection(
    rows: List<BreakdownRow>,
    modifier: Modifier = Modifier,
    title: String? = stringResource(R.string.breakdown_title),
    chart: (@Composable () -> Unit)? = null,
) {
    TcPanel(modifier = modifier.fillMaxWidth()) {
        if (title != null) {
            ToolSectionTitle(
                text = title,
                modifier = Modifier.padding(start = Spacing.l, end = Spacing.l, top = Spacing.m),
            )
        }
        if (chart != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.l, vertical = Spacing.m),
                contentAlignment = Alignment.Center,
            ) {
                chart()
            }
            if (rows.isNotEmpty()) TcDivider()
        }
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xxs)) {
            rows.forEachIndexed { index, row ->
                BreakdownRowItem(row)
                if (index != rows.lastIndex) {
                    TcDivider(modifier = Modifier.padding(horizontal = Spacing.l))
                }
            }
        }
    }
}

/** Builds plain rows from `label to value` pairs. */
fun breakdownRows(vararg rows: Pair<String, String>): List<BreakdownRow> =
    rows.map { (label, value) -> BreakdownRow(label, value) }

@Composable
private fun BreakdownRowItem(row: BreakdownRow) {
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = row.label,
            style = if (row.emphasized) typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            else typography.bodyMedium,
            color = if (row.emphasized) scheme.onSurface else scheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = row.value,
            style = (if (row.emphasized) typography.numberMedium.copy(fontWeight = FontWeight.SemiBold)
            else typography.numberMedium).forValue(row.value),
            color = scheme.onSurface,
            textAlign = TextAlign.End,
        )
    }
}

@ToolPreviews
@Composable
private fun BreakdownSectionPreview() {
    ToolPreviewSurface {
        BreakdownSection(
            rows = listOf(
                BreakdownRow("Principal", "₹10,00,000.00"),
                BreakdownRow("Total interest", "₹13,16,052.74"),
                BreakdownRow("Total payment", "₹23,16,052.74", emphasized = true),
            ),
        )
    }
}

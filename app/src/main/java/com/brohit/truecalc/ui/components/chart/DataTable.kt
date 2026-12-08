package com.brohit.truecalc.ui.components.chart

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.brohit.truecalc.ui.components.kit.TcButton
import com.brohit.truecalc.ui.components.kit.TcButtonStyle
import com.brohit.truecalc.ui.components.kit.TcDivider
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.numberSmall

/**
 * Compact table: first column left-aligned text, other columns right-aligned Geist Mono numbers,
 * hairline rules between rows. Shows [maxVisibleRows] rows with a quiet "Show all" toggle.
 * Not lazy: meant for use inside scrolling columns.
 */
@Composable
fun DataTable(
    headers: List<String>,
    rows: List<List<String>>,
    modifier: Modifier = Modifier,
    maxVisibleRows: Int = 8,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val limit = maxVisibleRows.coerceAtLeast(1)
    val collapsible = rows.size > limit
    val visible = if (expanded || !collapsible) rows else rows.take(limit)
    val columns = max(headers.size, rows.maxOfOrNull { it.size } ?: 0)
    if (columns == 0) return

    Column(modifier = modifier.fillMaxWidth()) {
        if (headers.isNotEmpty()) {
            TableRow(cells = headers, columns = columns, header = true)
            TcDivider()
        }
        visible.forEachIndexed { index, row ->
            TableRow(cells = row, columns = columns, header = false)
            if (index != visible.lastIndex) TcDivider()
        }
        if (collapsible) {
            TcDivider()
            TcButton(
                text = if (expanded) stringResource(R.string.table_show_less) else stringResource(R.string.table_show_all_rows, rows.size),
                onClick = { expanded = !expanded },
                style = TcButtonStyle.Quiet,
                modifier = Modifier.padding(top = Spacing.xs),
            )
        }
    }
}

private fun max(a: Int, b: Int) = if (a > b) a else b

@Composable
private fun TableRow(cells: List<String>, columns: Int, header: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp)
            .padding(vertical = Spacing.s)
            .semantics(mergeDescendants = true) { if (header) heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        for (c in 0 until columns) {
            val first = c == 0
            Text(
                text = cells.getOrElse(c) { "" },
                style = when {
                    header -> typography.labelMedium
                    first -> typography.bodyMedium
                    else -> typography.numberSmall
                },
                color = if (header) scheme.onSurfaceVariant else scheme.onSurface,
                textAlign = if (first) TextAlign.Start else TextAlign.End,
                modifier = Modifier.weight(if (first) 0.7f else 1f),
            )
        }
    }
}

package com.brohit.truecalc.ui.components.tool

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.brohit.truecalc.domain.model.TextFieldState
import com.brohit.truecalc.ui.components.kit.TcPanel
import com.brohit.truecalc.ui.theme.Spacing

/**
 * A tool section: a flat [TcPanel] with [Spacing.l] padding, [Spacing.m] between children and an
 * optional small muted title. Used for inputs.
 */
@Composable
fun InputSection(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    TcPanel(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(Spacing.l),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            if (title != null) {
                ToolSectionTitle(title)
            }
            content()
        }
    }
}

/** Small muted heading used at the top of tool panels. */
@Composable
internal fun ToolSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.semantics { heading() },
    )
}

@ToolPreviews
@Composable
private fun InputSectionPreview() {
    ToolPreviewSurface {
        InputSection(title = "Loan details") {
            NumberField(
                state = TextFieldState().apply { updateText("2500000") },
                label = "Loan amount",
                currency = true,
            )
            NumberField(state = TextFieldState(), label = "Interest rate", suffix = "%")
        }
    }
}

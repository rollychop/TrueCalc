package com.brohit.truecalc.ui.screens.search

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.brohit.truecalc.domain.calc.QuickAnswer
import com.brohit.truecalc.ui.components.kit.TcButton
import com.brohit.truecalc.ui.components.kit.TcButtonStyle
import com.brohit.truecalc.ui.components.tool.ResultHero
import com.brohit.truecalc.ui.components.tool.ToolPreviewSurface
import com.brohit.truecalc.ui.components.tool.ToolPreviews
import com.brohit.truecalc.ui.theme.Sizes
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.tools.ToolRegistry

/** Strength of the readout-text wash behind an understood-input chip. */
private const val ChipWashAlpha = 0.08f

/**
 * Ask result: the shared [ResultHero] readout with the question as understood, the answer, the
 * inputs that were read from the words as chips, and "Open in <tool>", which opens the tool
 * already filled in (the inputs are its `restorationJson`). Tapping a chip opens it too, to
 * change that value there.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AskAnswerCard(answer: QuickAnswer, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val toolName = ToolRegistry.byId(answer.toolId)?.let { stringResource(it.nameRes) }.orEmpty()
    ResultHero(
        label = answer.question,
        value = answer.answer,
        caption = toolName,
        modifier = modifier,
        supporting = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m), modifier = Modifier.padding(top = Spacing.s)) {
                if (answer.understood.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s),
                    ) {
                        answer.understood.forEach { (label, value) ->
                            UnderstoodChip(label = label, value = value, onClick = onOpen)
                        }
                    }
                }
                TcButton(
                    text = stringResource(R.string.search_open_in, toolName),
                    onClick = onOpen,
                    style = TcButtonStyle.Signal,
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                )
            }
        },
    )
}

/** One input as understood ("Rate 8.5%"), on the readout's dark strip. */
@Composable
private fun UnderstoodChip(label: String, value: String, onClick: () -> Unit) {
    val colors = TcTheme.colors
    val changeLabel = stringResource(R.string.ask_change_in_calc, label)
    val shape = MaterialTheme.shapes.small
    Row(
        modifier = Modifier
            .heightIn(min = Sizes.chip)
            .clip(shape)
            .background(colors.onReadout.copy(alpha = ChipWashAlpha))
            .border(Sizes.hairline, colors.onReadoutMuted, shape)
            .clickable(onClickLabel = changeLabel, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = colors.onReadoutMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = colors.onReadout,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@ToolPreviews
@Composable
private fun AskAnswerCardPreview() {
    ToolPreviewSurface {
        AskAnswerCard(
            answer = QuickAnswer(
                toolId = "emi",
                inputs = emptyMap(),
                question = "EMI on ₹25,00,000 at 8.5% for 20 years",
                answer = "₹21,695.58/month",
                understood = listOf("Loan" to "₹25,00,000", "Rate" to "8.5%", "Tenure" to "20 years"),
            ),
            onOpen = {},
        )
    }
}
